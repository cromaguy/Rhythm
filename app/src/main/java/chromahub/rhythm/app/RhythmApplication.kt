/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import okhttp3.Dispatcher
import chromahub.rhythm.app.infrastructure.service.player.CacheStoragePolicy
import chromahub.rhythm.app.infrastructure.widget.glance.GlanceShapeBitmaps
import chromahub.rhythm.app.infrastructure.widget.glance.RhythmCookieWidget
import chromahub.rhythm.app.infrastructure.widget.glance.RhythmMusicWidget
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.util.ANRWatchdog
import chromahub.rhythm.app.util.CacheManager
import chromahub.rhythm.app.util.CrashReporter
import chromahub.rhythm.app.util.MediaUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Custom Application class for Rhythm Music Player.
 * Handles initialization of:
 * - AppSettings
 * - CrashReporter
 * - NetworkClient
 * - LeakCanary (debug builds)
 * - ANR Watchdog (debug builds)
 */
class RhythmApplication : Application(), ImageLoaderFactory {
    
    companion object {
        private const val TAG = "RhythmApplication"

        
        // Static reference to the application instance
        // Using a static reference is safe for Application class
        lateinit var instance: RhythmApplication
            private set

        internal const val TRIM_LEVEL_RUNNING_MODERATE = 5
        internal const val TRIM_LEVEL_RUNNING_LOW = 10
        internal const val TRIM_LEVEL_RUNNING_CRITICAL = 15

        internal fun shouldReleaseArtworkCachesOnTrim(level: Int): Boolean {
            return level >= TRIM_LEVEL_RUNNING_MODERATE
        }

        internal fun shouldTrimDiskCacheOnTrim(level: Int): Boolean {
            return level == TRIM_LEVEL_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
        }

        private val _isUiForeground = MutableStateFlow(false)
        val isUiForeground: StateFlow<Boolean> = _isUiForeground.asStateFlow()

        @Volatile
        var isForegroundTrackingActive: Boolean = false
            private set
    }
    
    private var startedActivityCount = 0
    private var anrWatchdog: ANRWatchdog? = null
    private var previousLaunchSession: chromahub.rhythm.app.util.diagnostics.SessionMarker.PreviousSession? = null

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        previousLaunchSession = chromahub.rhythm.app.util.diagnostics.SessionMarker.markLaunch(
            context = base,
            versionName = BuildConfig.VERSION_NAME
        )
    }
    
    override fun onCreate() {
        super.onCreate()
        
        instance = this
        registerActivityForegroundTracker()
        
        Log.d(TAG, "═══════════════════════════════════════════════════")
        Log.d(TAG, "RhythmApplication onCreate")
        Log.d(TAG, "Build Type: ${BuildConfig.BUILD_TYPE}")
        Log.d(TAG, "Version: ${BuildConfig.VERSION_NAME}")
        Log.d(TAG, "═══════════════════════════════════════════════════")
        
        // Initialize AppSettings early (singleton, uses application context)
        val settings = AppSettings.getInstance(applicationContext)
        Log.d(TAG, "✓ AppSettings initialized")

        // Apply the user's theme preference to the system configuration so the
        // system splash screen and window background match the app theme
        // (light in light mode, dark in dark mode) instead of always being dark.
        val nightMode = if (settings.useSystemTheme.value) {
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        } else if (settings.darkMode.value) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
        Log.d(TAG, "✓ Applied night mode: $nightMode")
        
        // Initialize CrashReporter
        CrashReporter.init(this)
        Log.d(TAG, "✓ CrashReporter initialized")
        
        // Initialize NetworkClient with AppSettings
        chromahub.rhythm.app.network.NetworkClient.initialize(
            AppSettings.getInstance(applicationContext)
        )
        Log.d(TAG, "✓ NetworkClient initialized")
        
        val previousSession = previousLaunchSession
        CoroutineScope(Dispatchers.IO).launch {
            chromahub.rhythm.app.util.diagnostics.ExitReasonReader.recordPendingExitReasons(
                context = applicationContext,
                appSettings = settings,
                previousSession = previousSession
            )
        }

        if (BuildConfig.DEBUG) {
            configureLeakCanary()
        }
        setStallMonitorEnabled(BuildConfig.DEBUG || settings.mainThreadStallMonitorEnabled.value)
        
        Log.d(TAG, "RhythmApplication initialization complete")
        
        // Trim caches on startup so storage stays within the user's chosen limit
        // even if the app was force-stopped (onDestroy trim never ran). Gated to
        // at most once per day so low-end devices don't walk the cache directories
        // on every single launch.
        val trimPrefs = getSharedPreferences("cache_trim", android.content.Context.MODE_PRIVATE)
        val lastTrimMs = trimPrefs.getLong("last_startup_trim_ms", 0L)
        val dayMs = 24L * 60 * 60 * 1000
        if (System.currentTimeMillis() - lastTrimMs >= dayMs) {
            trimPrefs.edit { putLong("last_startup_trim_ms", System.currentTimeMillis()) }
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    CacheManager.autoTrimCache(applicationContext, currentMaxCacheSize())
                } catch (e: Exception) {
                    Log.e(TAG, "Error during startup cache trim", e)
                }
            }
        }
    }

    /**
     * Returns the user-configured max cache size or a sane fallback if
     * settings are unavailable.
     */
    private fun currentMaxCacheSize(): Long {
        return try {
            AppSettings.getInstance(this).maxCacheSize.value
        } catch (e: Exception) {
            300L * 1024 * 1024
        }
    }

    /**
     * Bounded Coil ImageLoader used app-wide with on-demand audio artwork decoding.
     * The factory defaults keep the disk cache at ~2% of total disk space and the memory
     * cache at 25% of heap, which is far too large for an offline music app — bound both explicitly.
     */
    override fun newImageLoader(): ImageLoader {
        val imageOkHttpClient = chromahub.rhythm.app.features.streaming.data.provider.UserTrustManager
            .buildUserTrustingHttpClientBuilder()
            .dispatcher(Dispatcher().apply {
                maxRequests = 16
                maxRequestsPerHost = 4
            })
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageOkHttpClient)
            .components {
                add(chromahub.rhythm.app.util.coil.AudioArtworkKeyer())
                add(chromahub.rhythm.app.util.coil.StreamingArtworkKeyer())
                add(chromahub.rhythm.app.util.coil.StreamingArtworkStringKeyer())
                add(chromahub.rhythm.app.util.coil.AudioArtworkFetcher.Factory(applicationContext))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.15) // 15% of app heap (default is 25%)
                    .build()
            }
            .diskCache {
                val imageCacheDir = cacheDir.resolve("image_cache")
                val usableBytes = runCatching { StatFs(cacheDir.absolutePath).availableBytes }
                    .getOrDefault(CacheStoragePolicy.LOW_STORAGE_THRESHOLD_BYTES)
                val maxDiskBytes = CacheStoragePolicy.computeMaxCacheBytes(
                    usableSpaceBytes = usableBytes,
                    configuredMaxBytes = 128L * 1024L * 1024L
                )
                DiskCache.Builder()
                    .directory(imageCacheDir)
                    .maxSizeBytes(maxDiskBytes)
                    .build()
            }
            .crossfade(true)
            .build()
    }
    
    /**
     * Configure LeakCanary for optimal memory leak detection
     */
    private fun configureLeakCanary() {
        try {
            // LeakCanary 2.x auto-configures itself, but we can still apply debug-only tuning.
            // Reflection keeps main source free from debugImplementation class references.
            val debugConfigClass = Class.forName("chromahub.rhythm.app.debug.LeakCanaryDebugConfig")
            val applyMethod = debugConfigClass.getDeclaredMethod("applyKnownReferenceMatchers")
            applyMethod.invoke(null)

            Log.d(TAG, "✓ LeakCanary configured (auto-init + debug matcher tuning)")
        } catch (_: ClassNotFoundException) {
            Log.d(TAG, "✓ LeakCanary configured (auto-init)")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring LeakCanary", e)
        }
    }
    
    /**
     * Start ANR watchdog to monitor UI thread responsiveness
     */
    fun setStallMonitorEnabled(enabled: Boolean) {
        if (enabled) {
            if (anrWatchdog?.isAlive != true) {
                startANRWatchdog()
            }
        } else if (!BuildConfig.DEBUG) {
            anrWatchdog?.stopWatching()
            anrWatchdog = null
        }
    }

    /**
     * Start ANR/stall watchdog to monitor UI thread responsiveness and record stalls.
     */
    private fun startANRWatchdog() {
        try {
            val settings = AppSettings.getInstance(applicationContext)
            var lastRecordedStallAt = 0L
            anrWatchdog = ANRWatchdog(timeoutMs = 5000) { blockedMs, stackTrace ->
                val now = System.currentTimeMillis()
                if (now - lastRecordedStallAt < 30_000L) return@ANRWatchdog
                lastRecordedStallAt = now
                val detail = buildString {
                    appendLine("=== Main-Thread Stall Watchdog ===")
                    appendLine("Blocked for ${blockedMs}ms (threshold 5000ms)")
                    stackTrace.take(24).forEach { element ->
                        appendLine("    at $element")
                    }
                }.trim()
                settings.addCrashLogEntryWithTimestamp(now, detail)
            }.apply {
                start()
            }
            Log.d(TAG, "✓ ANR Watchdog started")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting ANR Watchdog", e)
        }
    }
    
    private fun registerActivityForegroundTracker() {
        isForegroundTrackingActive = true
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}

            override fun onActivityStarted(activity: Activity) {
                val wasForeground = startedActivityCount > 0
                startedActivityCount++
                if (!wasForeground) {
                    _isUiForeground.value = true
                    chromahub.rhythm.app.util.diagnostics.SessionMarker.updateBreadcrumb(
                        applicationContext,
                        "ui_foreground"
                    )
                }
            }

            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0 && _isUiForeground.value) {
                    _isUiForeground.value = false
                    chromahub.rhythm.app.util.diagnostics.SessionMarker.updateBreadcrumb(
                        applicationContext,
                        "ui_background"
                    )
                }
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    override fun onTerminate() {
        Log.d(TAG, "RhythmApplication onTerminate")
        
        // Stop ANR watchdog
        anrWatchdog?.stopWatching()
        anrWatchdog = null
        
        super.onTerminate()
    }
    
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        
        val levelName = when {
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "UI_HIDDEN"
            level == ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
            level == 5 -> "RUNNING_MODERATE"
            level == 10 -> "RUNNING_LOW"
            level == 15 -> "RUNNING_CRITICAL"
            level == 60 -> "MODERATE"
            level == 80 -> "COMPLETE"
            else -> "UNKNOWN($level)"
        }
        
        Log.w(TAG, "onTrimMemory: $levelName")

        if (shouldReleaseArtworkCachesOnTrim(level)) {
            releaseArtworkMemoryCaches()
        }

        if (shouldTrimDiskCacheOnTrim(level)) {
            Log.d(TAG, "Trimming disk cache for level=$levelName")
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    CacheManager.autoTrimCache(applicationContext, currentMaxCacheSize())
                } catch (e: Exception) {
                    Log.e(TAG, "Error during cache trim", e)
                }
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        Log.w(TAG, "onLowMemory: releasing artwork memory caches")
        releaseArtworkMemoryCaches()
    }

    private fun releaseArtworkMemoryCaches() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                Coil.imageLoader(applicationContext).memoryCache?.clear()
            } catch (e: Exception) {
                Log.w(TAG, "Error clearing Coil memory cache", e)
            }
            MediaUtils.clearRawArtworkCache()
            GlanceShapeBitmaps.clearCache()
            RhythmMusicWidget.clearArtCache()
            RhythmCookieWidget.clearArtCache()
        }
    }
}
