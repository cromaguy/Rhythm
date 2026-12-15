# Technology Stack

This document details the technical architecture and libraries used in Rhythm Music Player (version 5.7.521.1434).

## Core Technologies

### UI and Design

| Technology | Purpose |
| :--- | :--- |
| **Jetpack Compose** | Modern declarative UI toolkit for Android |
| **Material 3 Expressive (1.5.0)** | Material Design components and theming system |
| **Material Symbols Variable Font** | Custom icon font replacing deprecated material-icons-extended |
| **AndroidX Palette** | Dynamic color extraction from images |
| **Navigation Compose** | In-app navigation |
| **AndroidX Lifecycle** | ViewModel and lifecycle-aware state handling |

### Audio and Media

| Technology | Purpose |
| :--- | :--- |
| **Media3 ExoPlayer 1.11.1** | Media playback engine with gapless playback and Hi-Res mode |
| **FFmpeg Decoder 1.9.0+1** | Jellyfin `media3-ffmpeg-decoder` extension for ALAC/AIFF, EAC3-JOC, AC-3, AC-4 and WMA decoding (bundled in all builds) |
| **ViPER4Android (rootless)** | In-app DSP engine with 23 effects (`infrastructure/audio/viper`) |
| **64-bit Parametric EQ** | Double-precision parametric EQ with up to 20 filters (`infrastructure/audio/peq`) |
| **AutoEQ** | 6,032 headphone/speaker target profiles (MIT) |
| **Bit-Perfect USB** | UAC1/UAC2 DAC detection and Android 14+ `MIXER_BEHAVIOR_BIT_PERFECT` routing via `setPreferredMixerAttributes` |
| **native-audio module** | C++20 native audio library (`:native-audio`, NDK, CMake 3.22.1) |
| **DSP Processors** | Replay Gain, Bass Boost, Spatial Audio, Mono downmix, Sample Rate Cap, Surround Downmix, Adaptive Dynamic Range Compression, AutoMix deck EQ |
| **DSD** | Native DSF/DSDIFF extraction and decimation to Float32 PCM, up to DSD512 |
| **MediaStore API** | Android media content provider |
| **AudioFocus** | Audio focus management for calls and notifications |
| **Music Haptics** | Haptic audio feedback on supported devices |

### Data and Networking

| Technology | Purpose |
| :--- | :--- |
| **Room 2.8.5 + SQLite** | Library database with FTS4 full-text search (`songs_fts`) |
| **WorkManager 2.12.0** | Background scans, widget refresh, backups, scrobble sync, M3U8 sync |
| **Retrofit 3.0.0** | REST API definitions |
| **OkHttp 5.5.1** | HTTP client |
| **Gson 2.15.0** | JSON parsing |
| **Kotlin Coroutines 1.11.0 + Flow** | Async work and reactive state |
| **JAudioTagger 3.0.1 + TagLib 1.0.6** | Audio tag reading and writing |
| **AndroidX MediaRouter 1.9.0** | Output route observation |
| **Guava 33.8.0-android** | Supporting utility library |
| **LeakCanary (debug)** | Memory leak detection |

### Widgets

| Technology | Purpose |
| :--- | :--- |
| **Glance 1.2.0** | Reactive home screen widgets with Material 3 design |
| **WorkManager** | Background widget refresh (`RhythmWidgetWorker`) |
| **Quick Settings Tile** | `RhythmTileService` play/pause control |

### Programming Language

| Technology | Purpose |
| :--- | :--- |
| **Kotlin 2.5.0** | 100% Kotlin app codebase |
| **KSP 2.3.6** | Room and annotation processing |
| **C++20** | Native audio module (`:native-audio`) |

## Architecture

### Design Pattern

**MVVM (Model-View-ViewModel) + Clean Architecture**

```
+--------------------------------------------------+
|                    UI Layer                      |
|  +--------------------------------------------+  |
|  |   Composables (Screens and Components)     |  |
|  +--------------------------------------------+  |
|                     ^                            |
|  +--------------------------------------------+  |
|  |         ViewModels (StateFlow)             |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
                      ^
+--------------------------------------------------+
|                 Domain Layer                     |
|  +--------------------------------------------+  |
|  |      Use Cases (Business Logic)            |  |
|  +--------------------------------------------+  |
|  |     Repository Interfaces                  |  |
|  +--------------------------------------------+  |
|  |      Models (Data Entities)                |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
                      ^
+--------------------------------------------------+
|                  Data Layer                      |
|  +--------------------------------------------+  |
|  |    Repository Implementations              |  |
|  +--------------------------------------------+  |
|  |  Data Sources (Local and Remote)           |  |
|  |  - MediaStore                              |  |
|  |  - Room database (FTS4)                    |  |
|  |  - Lyrics providers (LRCLib, Better        |  |
|  |    Lyrics, Lyrically)                      |  |
|  |  - Artwork providers (Deezer, YouTube      |  |
|  |    Music, Spotify metadata search)         |  |
|  |  - Wikipedia                               |  |
|  |  - Go Mode servers (Subsonic, Navidrome,   |  |
|  |    Jellyfin)                               |  |
|  |  - Scrobblers (ListenBrainz, Libre.fm,     |  |
|  |    Maloja)                                 |  |
|  |  - Discord Rich Presence (GitHub flavor)   |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
```

### Project Structure

```
app/src/main/java/chromahub/rhythm/app/
├── activities/                  # Main Android activities (e.g. MainActivity.kt, ExternalPlaybackActivity.kt)
├── core/                        # Core shared business/domain logic
│   └── domain/
│       ├── backup/              # BackupArchive, BackupCrypto, .rhythm archives
│       ├── library/             # Library domain logic (Unified Library, duplicates)
│       ├── model/               # Core domain entities (Song, Album, Artist, Playlist)
│       ├── performance/         # Performance helpers
│       ├── playback/            # Playback policies
│       ├── playlist/            # Playlist domain logic
│       ├── repository/          # Core repository interfaces
│       ├── scan/                # Scanning policies
│       └── usecase/             # Core business use cases
├── features/                    # Feature modules
│   ├── local/                   # Local media playback feature (Clean Architecture)
│   │   ├── data/                # Local repositories, Room database, MediaStore integration
│   │   ├── di/                  # Local dependency injection configs
│   │   ├── domain/              # Local use cases and business logic
│   │   └── presentation/        # Local screens, ViewModels, themes, onboarding, settings
│   └── streaming/               # Streaming server client feature (Go Mode)
│       ├── data/                # Remote repositories and networking clients
│       ├── di/                  # Streaming dependency injection configs
│       ├── domain/              # Streaming use cases
│       └── presentation/        # Streaming screens and ViewModels
├── infrastructure/              # Base infrastructure layer
│   ├── audio/                   # Audio processors and effects
│   │   ├── codec/               # DSD extractor/decimator, AIFF extractor
│   │   ├── dsp/                 # RhythmDoubleDspPipeline, SampleRateCap, SurroundDownmix
│   │   ├── haptics/             # MusicHapticsController and analyzers
│   │   ├── peq/                 # Parametric EQ, PeqFitter, AutoEqController
│   │   ├── usb/                 # Bit-perfect USB output, DAC prober, policy
│   │   └── viper/               # ViperAudioProcessor, ViperAudioConfig, DSP helpers
│   ├── network/                 # Retrofit, OkHttp, REST API definitions
│   │   ├── presence/            # Discord Rich Presence (flavor-specific platform)
│   │   └── scrobble/            # ListenBrainz, Libre.fm, Maloja scrobblers
│   ├── provider/                # Content providers
│   ├── service/                 # MediaPlaybackService, RhythmTileService and player engine
│   │   └── player/              # RhythmPlayerEngine, AutoMix, ReplayGain, DSD
│   ├── widget/                  # Glance widgets (glance/ subpackage)
│   └── worker/                  # WorkManager workers (widget, scrobble, M3U8 sync)
├── shared/                      # Shared cross-cutting presentation/domain/data components
│   ├── data/                    # AppSettings, models, lyrics preferences
│   ├── domain/
│   └── presentation/            # Shared UI, themes, Rhythm Themes, settings screens
└── util/ & utils/               # General utilities and extension functions

native-audio/                    # C++20 native audio module (chromahub.rhythm.nativeaudio)
macrobenchmark/                  # Macrobenchmark and baseline profile module
```

## Libraries and Dependencies

### AndroidX and Jetpack

```kotlin
// Core
androidx.core:core-ktx:1.19.1
androidx.core:core-splashscreen:1.2.0
androidx.lifecycle:lifecycle-runtime-ktx:2.11.1
androidx.activity:activity-compose:1.13.0
androidx.appcompat:appcompat:1.8.0

// Compose (BOM 2026.12.00)
androidx.compose.ui:ui
androidx.compose.material3:material3-android:1.5.0
androidx.compose.animation:animation

// Navigation
androidx.navigation:navigation-compose:2.10.2

// Media
androidx.media3:media3-exoplayer:1.11.1
androidx.media3:media3-session:1.11.1
androidx.media3:media3-ui:1.11.1
androidx.mediarouter:mediarouter:1.9.0
org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1

// Widgets
androidx.glance:glance-appwidget:1.2.0
androidx.work:work-runtime-ktx:2.12.0

// Room Database
androidx.room:room-runtime:2.8.5
androidx.room:room-ktx:2.8.5

// Other
androidx.palette:palette-ktx:1.1.0
com.google.accompanist:accompanist-permissions:0.37.3
com.google.guava:guava:33.8.0-android
```

### Networking and Serialization

```kotlin
com.squareup.retrofit2:retrofit:3.0.0
com.squareup.retrofit2:converter-gson:3.0.0
com.squareup.okhttp3:okhttp:5.5.1
com.squareup.okhttp3:logging-interceptor:5.5.1
com.google.code.gson:gson:2.15.0
org.json:json:20260814
```

### Image Loading

```kotlin
// Coil for Compose
io.coil-kt:coil-compose:2.7.0
```

### Media Tags and Utilities

```kotlin
net.jthink:jaudiotagger:3.0.1
com.github.taglib:taglib:1.0.6
org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0
com.github.thelazydashboard:reorderables:3.1.0
androidx.documentfile:documentfile:1.1.0
```

## State Management

### StateFlow and Compose State

Rhythm uses Kotlin Flow and Compose state for reactive UI updates:

```kotlin
// ViewModel observes ExoPlayer state via MediaController
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private var mediaController: MediaController? = null

    private val _playbackState = MutableStateFlow(Player.STATE_IDLE)
    val playbackState: StateFlow<Int> = _playbackState.asStateFlow()

    fun connect(controller: MediaController) {
        mediaController = controller
        controller.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                _playbackState.value = state
            }
        })
    }
}
```

### Repository Pattern

Data access is abstracted through repositories:

```kotlin
interface MusicRepository {
    fun getSongs(): Flow<List<PlayableItem>>
    fun getAlbums(): Flow<List<AlbumItem>>
    fun getArtists(): Flow<List<ArtistItem>>
    fun getPlaylists(): Flow<List<PlaylistItem>>
    suspend fun getSongById(id: String): PlayableItem?
    suspend fun getAlbumById(id: String): AlbumItem?
    suspend fun searchSongs(query: String): List<PlayableItem>
}
```

## Audio Playback Architecture

### ExoPlayer Integration

```
+-------------------------------------------+
|         MediaPlaybackService              |
|   (Foreground MediaLibraryService)        |
|                                           |
|  +-------------------------------------+  |
|  |      RhythmPlayerEngine             |  |
|  |  - Media3 ExoPlayer 1.11.1          |  |
|  |  - FFmpeg decoder extension 1.9.0+1 |  |
|  |  - Native DSD extraction            |  |
|  |  - Gapless playback                 |  |
|  |  - Audio focus handling             |  |
|  +-------------------------------------+  |
|                                           |
|  +-------------------------------------+  |
|  |   MediaLibrarySession               |  |
|  |  - Playback state                   |  |
|  |  - Queue management                 |  |
|  |  - Media buttons and external control|  |
|  +-------------------------------------+  |
|                                           |
|  +-------------------------------------+  |
|  |   Media Notification                |  |
|  |  - Playback controls                |  |
|  |  - Album art and metadata           |  |
|  +-------------------------------------+  |
+-------------------------------------------+
                     ^
+-------------------------------------------+
|     UI (Player Composables)               |
|  - Observe playback state                 |
|  - Send playback commands                 |
|  - Display metadata and lyrics            |
+-------------------------------------------+
```

## Audio Processing Architecture

Rhythm chains audio effects through the `RhythmAudioProcessor` pipeline inside `RhythmPlayerEngine`:

```
+--------------------------------------------------+
|              RhythmPlayerEngine                  |
|  (infrastructure/service/player/)                |
|                                                  |
|  +--------------------------------------------+  |
|  |  Replay Gain (album/track)                 |  |
|  +--------------------------------------------+  |
|  |  ViPER4Android (ViperAudioProcessor)       |  |
|  |   - 23 effects, DDC, Convolver, Clarity    |  |
|  +--------------------------------------------+  |
|  |  10-band graphic EQ / 20-filter 64-bit PEQ |  |
|  |   - RhythmParametricEqAudioProcessor       |  |
|  |   - AutoEQ profiles (6,032)                |  |
|  +--------------------------------------------+  |
|  |  Bass Boost, Spatial Audio, Mono downmix   |  |
|  +--------------------------------------------+  |
|  |  RhythmDoubleDspPipeline                   |  |
|  |   - Sample Rate Cap, Surround Downmix      |  |
|  |   - Adaptive Dynamic Range Compression     |  |
|  +--------------------------------------------+  |
|  |  AutoMix deck EQ (transitions)             |  |
|  +--------------------------------------------+  |
|  |  Output stage                              |  |
|  |   - Default / Post-amp output provider     |  |
|  |   - Bit-Perfect USB output provider        |  |
|  |     (Android 14+ setPreferredMixerAttributes|  |
|  |      + MIXER_BEHAVIOR_BIT_PERFECT)         |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
```

- **Bit-Perfect mode**: Effects that alter the bitstream are bypassed while Bit-Perfect output is active.
- **DSD**: `DsdMedia3Extractor` and `DsdPcmDecimator` convert DSF/DSDIFF to Float32 PCM (up to DSD512).
- **AutoMix**: BPM and Camelot key analysis (`AutoMixCamelotClassifier`, `SmartTransitionPlanner`, `TransitionController`) plans tempo-aware track transitions.
- **native-audio**: C++20 module compiled with NDK and CMake 3.22.1 for ABIs `arm64-v8a`, `armeabi-v7a` and `x86_64`.

## Widget Architecture

### Glance Widgets

```kotlin
class RhythmMusicWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            RhythmMusicWidgetContent()
        }
    }
}

@Composable
fun RhythmMusicWidgetContent() {
    // Observe playback data via Glance state
    // Material 3 widget UI with play/pause, skip, track info, album art
}
```

### Background Updates

```kotlin
class RhythmWidgetWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Update widget data from current playback state
        GlanceAppWidgetManager(context)
            .getGlanceIds(RhythmMusicWidget::class.java)
            .forEach { glanceId ->
                RhythmMusicWidget().update(context, glanceId)
            }
        return Result.success()
    }
}
```

Widget classes: `RhythmMusicWidget`, `RhythmLyricsWidget`, `RhythmCookieWidget`, `RhythmStatsWidget`, plus `RhythmTileService` for Quick Settings.

## Build System

### Gradle Kotlin DSL

```kotlin
// app/build.gradle.kts
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    id("kotlin-parcelize")
}

android {
    namespace = "chromahub.rhythm.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "chromahub.rhythm.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 575211434
        versionName = "5.7.521.1434"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.addAll(
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
            )
        }
    }
}
```

Gradle wrapper: 9.9.3. Gradle JVM: JDK 21+.

### Version Catalog

```toml
# gradle/libs.versions.toml
[versions]
agp = "9.5.3"
kotlin = "2.5.0"
ksp = "2.3.6"
composeBom = "2026.12.00"
material3 = "1.5.0"
media3 = "1.11.1"
roomKtx = "2.8.5"
glance = "1.2.0"
workRuntimeKtx = "2.12.0"
coilCompose = "2.7.0"
retrofit = "3.0.0"
okhttp = "5.5.1"
gson = "2.15.0"

[libraries]
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-material3-android = { group = "androidx.compose.material3", name = "material3-android", version.ref = "material3" }
androidx-media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
```

### Modules

- `:app`: application module
- `:native-audio`: Android library, namespace `chromahub.rhythm.nativeaudio`, C++20, CMake 3.22.1
- `:macrobenchmark`: benchmark tests

### Flavors and Build Types

- Flavors: `fdroid` (suffix `-fdroid`) and `github` (suffix `-gh`)
- Build types: `release`, `debug` (`applicationIdSuffix ".debug"`, `versionNameSuffix "-debug"`), `benchmark`
- ABI splits: `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, plus universal APK
- Release: R8 minify + resource shrinking, lint `abortOnError = true`

## Testing

### Unit Tests
- ViewModel logic testing (JUnit 4)
- Repository and utility testing
- Use case testing

### UI and Instrumented Tests
- Compose UI testing (Espresso and Compose Test)
- Navigation and integration testing
- Macrobenchmark for baseline profiles (`:macrobenchmark`)

### Build and Run Tests
```bash
# Unit tests
./gradlew test

# Instrumented tests
./gradlew connectedAndroidTest
```

## Security and Privacy

- **No Analytics**: zero tracking or advertising code
- **Local Storage**: library, playlists and stats stay on device
- **Encrypted Backups**: `.rhythm` archives support passphrase encryption with PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM, with a SHA-256 manifest digest
- **Keystore**: streaming server credentials protected with `KeystoreSecretBox`
- **Minimal Permissions**: 19 declared permissions; no camera, microphone, location, contacts or photo-library permissions
- **FOSS Compliance**: fully open source under GPL-3.0
- **Reproducible Builds**: consistent APK generation when `CI=true` or `BUILD_REPRODUCIBLE=true`

## Performance Optimizations

- **Lazy Loading**: load library lists on demand with stable keys
- **Image Caching**: Coil image loading with an adaptive cache evictor
- **Background Processing**: WorkManager for scans, widget refresh, backups and sync
- **Buffer Pooling**: audio buffer pooling in playback
- **Debounced MediaStore Observer**: reduces scan churn
- **Quick Scan + Full Scan on Demand**: faster routine scans
- **Compose Optimization**: `remember`, `derivedStateOf`, stable keys
- **Network Resilience**: network boundary handling and circuit breakers for Go Mode

## CI/CD

- GitHub Actions workflows: `android.yml`, `nightly.yml`, `release.yml`, `weblate-sync.yml`
- Automated testing on push
- Release automation with signing and reproducible build support
- Code quality checks and linting
- Weblate translation sync

---

**Want to contribute?** Check the [Contributing Guide](https://github.com/cromaguy/Rhythm/wiki/Contributing)! Questions? Ask in [Telegram](https://t.me/RhythmSupport) or [Discord](https://discord.gg/XjPyUYPQYc).
