# Rhythm Architecture Guide

Technical documentation of Rhythm's app structure, design patterns and architectural decisions (version 5.7.521.1434).

## Dual-Mode Architecture

Rhythm uses a dual-mode architecture that supports both local and streaming playback experiences while sharing core infrastructure.

### Local Mode (`features/local`)
Focuses on device-based media using the Android `MediaStore` API. It handles local file indexing, metadata extraction from files and local playback state, with `data`, `di`, `domain` and `presentation` layers.

### Streaming Mode (`features/streaming`)
Provides the Go Mode pipeline for streaming servers (Subsonic-compatible servers such as Subsonic and Navidrome, plus Jellyfin). It keeps its own data repositories, dependency injection and ViewModels, while its browsing and playback UI is merged into the shared local UI. Nearby server discovery uses local network multicast.

### Shared Core
Both modes leverage the `shared` and `infrastructure` layers:
- **Shared Data**: Common domain models (Song, Album, Artist) ensure consistency. The Unified Library (`UnifiedLibraryMerger`) merges local and server tracks into shared views backed by Room FTS4 (`songs_fts`) with a 50,000-song library cap.
- **Playback Service**: A unified `MediaPlaybackService` extends `MediaLibraryService` and handles audio output through `RhythmPlayerEngine` regardless of whether the source is local or streaming.
- **Infrastructure**: Common utilities for networking, permissions, widgets and background workers are shared by both modes.

### Gradle Modules

| Module | Purpose |
| :--- | :--- |
| `:app` | Android application (`chromahub.rhythm.app`) |
| `:native-audio` | Android library (`chromahub.rhythm.nativeaudio`) with C++20 native audio code, Android NDK and CMake 3.22.1; ABIs `arm64-v8a`, `armeabi-v7a`, `x86_64` |
| `:macrobenchmark` | Macrobenchmark tests and baseline profiles |

### State Observation

Playback state is observed via `Player.Listener` attached to the ExoPlayer `Player` interface.

```kotlin
// Observe ExoPlayer state via MediaController
mediaController.addListener(object : Player.Listener {
    override fun onPlaybackStateChanged(state: Int) { ... }
    override fun onIsPlayingChanged(isPlaying: Boolean) { ... }
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { ... }
})

// In Compose, collect StateFlow from the ViewModel
@Composable
fun PlayerScreen() {
    val playbackState by viewModel.playbackState.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
}
```

---

## Audio Pipeline

### Engine and Service
- **`MediaPlaybackService`** (`infrastructure/service/MediaPlaybackService.kt`): foreground service extending `MediaLibraryService`; owns the `MediaLibrarySession`, media notification, audio focus, queue and playback state.
- **`RhythmPlayerEngine`** (`infrastructure/service/player/RhythmPlayerEngine.kt`): builds the Media3 ExoPlayer instance with a custom renderers factory enabling the FFmpeg decoder extension (`org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1`), native DSD extraction and the audio processor chain.
- **DSD support**: `infrastructure/audio/codec/DsdMedia3Extractor.kt` and `DsdPcmDecimator.kt` convert DSF and DSDIFF to Float32 PCM (up to DSD512).
- **AutoMix**: `AutoMixCamelotClassifier`, `TransitionController`, `SmartTransitionPlanner`, `DeckEqAudioProcessor`, `TrackAnalyzer` and `TagBpmReader` in the player package analyze BPM and Camelot key data and plan tempo-aware transitions with vocal clash avoidance.

### Effects and Processors
The processor chain is assembled from `infrastructure/audio` and related packages:

| Component | Package | Role |
| :--- | :--- | :--- |
| `ReplayGainAudioProcessor` | `infrastructure/service/player` | Album/track loudness normalization with ReplayGain cache |
| `RhythmBassBoostProcessor` | `infrastructure/audio` | Bass boost effect |
| `RhythmSpatializationProcessor` | `infrastructure/audio` | Virtualizer / Spatial Audio |
| `RhythmMonoAudioProcessor` | `infrastructure/audio` | Stereo-to-mono downmix |
| `RhythmParametricEqAudioProcessor` | `infrastructure/audio/peq` | 64-bit double-precision parametric EQ executing `ParametricEqProcessor`; `PeqModel.MAX_FILTERS = 20`; `PeqFitter` fits targets; `AutoEqController` loads the 6,032 AutoEQ profiles |
| `ViperAudioProcessor` | `infrastructure/audio/viper` | Rootless ViPER4Android DSP with 23 effects; configuration in `ViperAudioConfig`, persistence in `ViperSettingsRepository`, math helpers in `viper/dsp` (`BiquadFilter`, `FastConvolver`, `FftProcessor`, `WavIrParser`) |
| `RhythmDoubleDspPipeline` | `infrastructure/audio/dsp` | Double-precision DSP routing |
| `SampleRateCapAudioProcessor` | `infrastructure/audio/dsp` | Optional output sample-rate cap |
| `SurroundDownmixAudioProcessor` | `infrastructure/audio/dsp` | Multichannel surround downmix |
| `AdaptiveDynamicRangeCompression` | `infrastructure/service/player` | Adaptive dynamic range compression |
| `BitPerfectUsbAudioOutputProvider` | `infrastructure/audio/usb` | Bit-perfect USB routing using Android 14+ `setPreferredMixerAttributes` with `MIXER_BEHAVIOR_BIT_PERFECT` |
| `PostAmpAudioOutputProvider`, `PcmWideningAudioOutput` | `infrastructure/audio/usb` | Post-amp output handling and PCM widening |
| `UsbDacDescriptorProber`, `UsbBitPerfectPolicy` | `infrastructure/audio/usb` | UAC1/UAC2 descriptor probing and bit-perfect routing decisions |
| `SignalPathEvaluator` | `infrastructure/audio` | Evaluates the active signal path |
| `RhythmAudioSinkCoordinator` | `infrastructure/audio/dsp` | Coordinates audio sink and output provider selection |

While Bit-Perfect output is active, effects that would alter the bitstream are transiently bypassed.

### Haptics
`infrastructure/audio/haptics` contains `MusicHapticsController`, `MusicHapticsAnalyzer`, `MusicHapticsConfig` and `MusicHapticsTapProcessor` for Music Haptics and Rhythm Haptics.

---

## Network Layer

Networking uses Retrofit 3.0.0, OkHttp 5.5.1 and Gson 2.15.0 with a manual `NetworkClient`:
- **Lyrics providers**: LRCLib (line-by-line), Better Lyrics and Lyrically (word-by-word)
- **Artwork and metadata**: Deezer, YouTube Music, Spotify metadata search (metadata/artwork only), Wikipedia artist bios
- **Scrobbling** (`infrastructure/network/scrobble`): ListenBrainz, Libre.fm and Maloja through `MultiScrobblerManager`; scrobbles are queued in Room (`PendingScrobbleDao`, database v10) and dispatched by WorkManager
- **Discord Rich Presence** (`infrastructure/network/presence`): real implementation in the `github` flavor; no-op controller with `isSupported = false` in the `fdroid` flavor
- **Go Mode servers**: Subsonic-compatible APIs and Jellyfin clients with network boundary handling and circuit breakers
- **Updates**: GitHub Releases update checking in the GitHub flavor
- **External playback**: `ExternalPlaybackActivity` and `ExternalPlaybackBottomSheet` handle media opened from other apps

---

## Backup, Security and Privacy

### Backup Architecture (`core/domain/backup`)
- **`BackupArchive`**: `.rhythm` ZIP archive (`ARCHIVE_VERSION = 1`) containing `manifest.json`, `backup.json` and a SHA-256 payload digest
- **`BackupCrypto`**: passphrase encryption with PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM
- **`BackupRestoreSections`** (`AppSettings`): modular restore with `includeGeneralSettings`, `includeLibraryData` and `includeStatsAndRhythmGuard` (all `true` by default)
- **`KeystoreSecretBox`**: Android Keystore-backed encryption for streaming server credentials
- Raw JSON backups are also supported for file and clipboard restore
- Playlist interchange formats are defined in `PlaylistImportExportUtils.PlaylistExportFormat`: JSON, M3U, M3U8, PLS, XSPF; `M3uSyncWorker` performs two-way SAF `.m3u8` sync

### Permissions
Runtime permission requests use the AndroidX Activity Result API and Accompanist Permissions at the composable level.

```kotlin
@Composable
fun RequestAudioPermission() {
    val permissionState = rememberPermissionState(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            android.Manifest.permission.READ_MEDIA_AUDIO
        else
            android.Manifest.permission.READ_EXTERNAL_STORAGE
    )
    // Launch request with LaunchedEffect
}
```

### Data Privacy
- No analytics or tracking code
- All library, playlist and statistics data stored locally
- No server communication except for optional features the user enables
- Android 17+ local network access is used only for LAN streaming server discovery and connections

---

## Widgets Architecture (`infrastructure/widget/glance`)

| Widget | Class |
| :--- | :--- |
| Rhythm Music Widget | `RhythmMusicWidget` |
| Lyrics Widget | `RhythmLyricsWidget` |
| Cookie Widget | `RhythmCookieWidget` |
| Stats Widget | `RhythmStatsWidget` |

Supporting components: `GlanceWidgetBackground`, `GlanceShapeBitmaps`, `GlanceWidgetUpdater`, `RhythmWidgetWorker` (WorkManager) and the Quick Settings tile `RhythmTileService` (`infrastructure/service/RhythmTileService.kt`). Widget settings live under Settings → Home & Widgets → Widget Settings.

---

## Performance Optimization

- **Lazy Loading**: Lazy lists with stable keys for library screens
- **Image Caching**: Coil image loading and an adaptive cache evictor
- **Background Processing**: WorkManager for scans, widget refresh, backups and scrobble sync
- **Buffer Pooling**: Audio buffer pooling in the playback path
- **Debounced MediaStore Observer**: Library updates are debounced; quick scan is default with full scan on demand
- **Compose Optimization**: `remember`, `derivedStateOf`, stable keys
- **Memory and ANR Fixes**: Buffer pooling, ANR fixes, network circuit breakers and memory improvements landed across 5.6 and 5.7

---

## Dependency Injection

Rhythm uses manual DI (constructor injection plus service locator patterns in feature modules).

```kotlin
// A ViewModel receives a MediaController from MediaPlaybackService
// and interacts with it directly for playback control
class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private var mediaController: MediaController? = null
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    fun onConnected(controller: MediaController) {
        mediaController = controller
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
            }
        })
    }
}
```

---

## Build System

### Gradle Kotlin DSL

```kotlin
// app/build.gradle.kts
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
}
```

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

[libraries]
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-material3-android = { group = "androidx.compose.material3", name = "material3-android", version.ref = "material3" }
androidx-media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
```

Gradle wrapper: 9.9.3. Java bytecode target: 17. `compileSdk` is API 37 (minor API level 2).

---

## Design Patterns

### Repository Pattern
- Abstraction over data sources
- Testable business logic
- Single source of truth

### Observer Pattern
- StateFlow for reactive updates
- Lifecycle-aware collection in Compose

### Factory Pattern
- ViewModel creation
- Widget instantiation

### Singleton Pattern
- `AppSettings`
- Repository instances

---

## Further Reading

- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Android Architecture Guide](https://developer.android.com/topic/architecture)
- [Media3 Documentation](https://developer.android.com/guide/topics/media/media3)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- [Material Design 3](https://m3.material.io/)
- [Technology Stack](https://github.com/cromaguy/Rhythm/wiki/Technology-Stack)
- [API Documentation](https://github.com/cromaguy/Rhythm/wiki/API-Documentation)

---

**Questions?** Check the [Contributing Guide](https://github.com/cromaguy/Rhythm/wiki/Contributing) or ask in [Telegram](https://t.me/RhythmSupport) or [Discord](https://discord.gg/XjPyUYPQYc)!
