# API Documentation

Internal API reference for developers working with Rhythm's codebase. This covers the key packages, classes and patterns used in the project (version 5.7.521.1434).

> **Note:** For exact implementation details, always refer to the source code. This document provides a high-level overview of key architecture components.

---

## Overview

### App Version

| Field | Value |
| :--- | :--- |
| `versionCode` | `575211434` |
| `versionName` | `5.7.521.1434` |
| `RELEASE_DATE` | `2026-12-09` |
| `compileSdk` | `release(37) { minorApiLevel = 2 }` |
| `minSdk` | `26` |
| `targetSdk` | `37` |

### Key Packages

| Package | Purpose |
| :--- | :--- |
| `chromahub.rhythm.app.core.domain` | Domain interfaces, use cases and models |
| `chromahub.rhythm.app.core.domain.backup` | `.rhythm` backup archive and encryption |
| `chromahub.rhythm.app.features.local` | Local playback feature (data, di, domain, presentation) |
| `chromahub.rhythm.app.features.streaming` | Go Mode streaming feature (Subsonic/Navidrome, Jellyfin) |
| `chromahub.rhythm.app.shared` | Shared utilities, themes, navigation, settings screens |
| `chromahub.rhythm.app.infrastructure.audio` | Audio processors (`RhythmAudioProcessor` and effects) |
| `chromahub.rhythm.app.infrastructure.audio.peq` | 64-bit parametric EQ, `PeqFitter`, `AutoEqController` |
| `chromahub.rhythm.app.infrastructure.audio.viper` | Rootless ViPER4Android engine and DSP helpers |
| `chromahub.rhythm.app.infrastructure.audio.dsp` | Double DSP pipeline, sample-rate cap, surround downmix |
| `chromahub.rhythm.app.infrastructure.audio.usb` | Bit-perfect USB output, DAC prober and policy |
| `chromahub.rhythm.app.infrastructure.audio.codec` | DSD extractor/decimator, AIFF extractor |
| `chromahub.rhythm.app.infrastructure.audio.haptics` | Music Haptics controller and analyzers |
| `chromahub.rhythm.app.infrastructure.network` | Retrofit/OkHttp clients and API services |
| `chromahub.rhythm.app.infrastructure.network.scrobble` | ListenBrainz, Libre.fm, Maloja scrobblers |
| `chromahub.rhythm.app.infrastructure.network.presence` | Discord Rich Presence platform (flavor-specific) |
| `chromahub.rhythm.app.infrastructure.service` | `MediaPlaybackService`, `RhythmTileService` and helpers |
| `chromahub.rhythm.app.infrastructure.widget.glance` | Glance widgets and updater |
| `chromahub.rhythm.app.infrastructure.worker` | WorkManager workers |
| `chromahub.rhythm.nativeaudio` | Native C++20 audio library module (`:native-audio`) |

---

## Playback Service

### MediaPlaybackService

**File:** `infrastructure/service/MediaPlaybackService.kt`

Extends `MediaLibraryService` and manages:
- `MediaLibrarySession` for external control and media buttons
- The `Player` instance via `RhythmPlayerEngine`
- Media notification with playback controls
- Audio focus handling
- Queue and playback state
- Mono audio toggle, Rhythm Guard, playback telemetry and cache management

### RhythmPlayerEngine

**File:** `infrastructure/service/player/RhythmPlayerEngine.kt`

The core playback engine using Media3 ExoPlayer 1.11.1 with a custom renderers factory that enables the FFmpeg decoder extension (`org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1`) and chains Rhythm's audio processors:

```kotlin
val renderersFactory = object : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
        enableOffload: Boolean
    ): AudioSink {
        return DefaultAudioSink.Builder(context)
            .setAudioProcessorChain(audioProcessorChain)
            .build()
    }
}.apply {
    setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
}
```

### Audio Processor Chain

| Processor | Package | Notes |
| :--- | :--- | :--- |
| `ReplayGainAudioProcessor` | `infrastructure/service/player` | Album/track gain, preamp for tagged and untagged tracks |
| `ViperAudioProcessor` | `infrastructure/audio/viper` | 23 effects, sections from Output & Engine to Output & Limiter |
| `RhythmParametricEqAudioProcessor` | `infrastructure/audio/peq` | Executes 20-band 64-bit `ParametricEqProcessor`; `PeqModel.MAX_FILTERS = 20` |
| `RhythmBassBoostProcessor` | `infrastructure/audio` | Bass boost |
| `RhythmSpatializationProcessor` | `infrastructure/audio` | Spatial Audio / virtualizer |
| `RhythmMonoAudioProcessor` | `infrastructure/audio` | Stereo-to-mono downmix |
| `RhythmDoubleDspPipeline` | `infrastructure/audio/dsp` | Double-precision DSP routing |
| `SampleRateCapAudioProcessor` | `infrastructure/audio/dsp` | Optional sample-rate cap |
| `SurroundDownmixAudioProcessor` | `infrastructure/audio/dsp` | Multichannel downmix |
| `DeckEqAudioProcessor` | `infrastructure/service/player` | AutoMix deck EQ during transitions |
| `AdaptiveDynamicRangeCompression` | `infrastructure/service/player` | Adaptive dynamic range compression |

Output routing uses `BitPerfectUsbAudioOutputProvider`, `PostAmpAudioOutputProvider` and `PcmWideningAudioOutput` (`infrastructure/audio/usb`). `UsbDacDescriptorProber` detects UAC1/UAC2 DACs and `UsbBitPerfectPolicy` gates bit-perfect routing on Android 14+ (`setPreferredMixerAttributes` + `MIXER_BEHAVIOR_BIT_PERFECT`). `SignalPathEvaluator` reports the active signal path.

### PEQ and AutoEQ

- `PeqModel`: `PeqFilterType`, `PeqFilter`, `PeqSettings`, `PeqMath`, `ParametricEqText`, `MAX_FILTERS = 20`
- `PeqFitter`: fits filter sets to target curves
- `AutoEqController`: loads profiles from `assets/autoeq_profiles.json` (6,032 profiles)
- Import formats: FixedBandEQ text (AutoEQ), JSON, 10-band CSV, EqualizerAPO `ParametricEQ.txt`

### ViPER4Android

- `ViperAudioProcessor`: DSP engine (about 865 lines) with 23 effects counted by `countActiveEffects`
- `ViperAudioConfig`: effect parameter configuration
- `ViperSettingsRepository`: persistence and profile handling
- `viper/dsp`: `BiquadFilter`, `FastConvolver`, `FftProcessor`, `WavIrParser`
- `ViperSettingsScreen` (shared settings screens): profile save/load to file, JSON clipboard export/import, auto-switch target profile, DSP interface mode, engine status dialog

### AutoMix

- `AutoMixCamelotClassifier`: Camelot key classification
- `SmartTransitionPlanner` and `TransitionController`: transition planning and execution with vocal clash avoidance
- `TrackAnalyzer`, `TagBpmReader`, `QueueTimelinePolicy`, `RhythmShuffleOrder`

### Native Audio Module

`:native-audio` (`native-audio/build.gradle.kts`) is an Android library with namespace `chromahub.rhythm.nativeaudio`, C++20, CMake 3.22.1 and `abiFilters` `arm64-v8a`, `armeabi-v7a`, `x86_64`.

---

## Data Layer

### MusicRepository

**File:** `core/domain/repository/MusicRepository.kt`

```kotlin
interface MusicRepository {
    fun getSongs(): Flow<List<PlayableItem>>
    fun getAlbums(): Flow<List<AlbumItem>>
    fun getArtists(): Flow<List<ArtistItem>>
    fun getPlaylists(): Flow<List<PlaylistItem>>
    suspend fun getSongById(id: String): PlayableItem?
    suspend fun getAlbumById(id: String): AlbumItem?
    suspend fun getArtistById(id: String): ArtistItem?
    suspend fun getPlaylistById(id: String): PlaylistItem?
    suspend fun getSongsForAlbum(albumId: String): List<PlayableItem>
    suspend fun searchSongs(query: String): List<PlayableItem>
    suspend fun searchAlbums(query: String): List<AlbumItem>
    suspend fun searchArtists(query: String): List<ArtistItem>
    suspend fun searchPlaylists(query: String): List<PlaylistItem>
}
```

### Domain Models

All identifiers are `String` type. Core models are in `core/domain/model/`:

| Model | Key Fields |
| :--- | :--- |
| `PlayableItem` | `id: String`, `title: String`, `artist: String?`, `album: String?`, `albumId: String?`, `duration: Long`, `uri: String?` |
| `AlbumItem` | `id: String`, `title: String`, `artist: String?`, `year: Int?`, `artworkUri: Uri?` |
| `ArtistItem` | `id: String`, `name: String`, `albumCount: Int`, `trackCount: Int` |
| `PlaylistItem` | `id: String`, `name: String`, `dateCreated: Long`, `dateModified: Long` |

### Room Database

- Room 2.8.5, database version 10
- Full-text search table `songs_fts` (FTS4) for the Unified Library
- `PendingScrobbleDao` queues scrobbles for background dispatch
- `MAX_LIBRARY_SONGS = 50_000` for the Unified Library path
- `UnifiedLibraryMerger` merges local and server tracks; `DuplicateFinder` detects codec-level duplicates

### Settings

- `AppSettings` (`shared/data/model/AppSettings.kt`): preferences backed by `SharedPreferences` and exposed as `StateFlow`
- `BackupRestoreSections` (`AppSettings.kt`): `includeGeneralSettings`, `includeLibraryData`, `includeStatsAndRhythmGuard` (all default `true`) with `hasAtLeastOneSectionSelected`
- Library backup keys include playlists, favorites, blacklists/whitelists, pinned folders, lyric preferences and custom LRC files
- `KeystoreSecretBox`: Android Keystore-backed encryption for server credentials

### Backup API (`core/domain/backup`)

| Class | Role |
| :--- | :--- |
| `BackupArchive` | Reads/writes `.rhythm` archives (`ARCHIVE_VERSION = 1`), `manifest.json`, `backup.json`, SHA-256 payload digest |
| `BackupCrypto` | Passphrase encryption: PBKDF2-HMAC-SHA256 (210,000 iterations) + AES-256-GCM |
| `BackupRestoreSections` | Section selection for backup and restore |

### Playlists and Sync

- `PlaylistImportExportUtils.PlaylistExportFormat`: `JSON`, `M3U`, `M3U8`, `PLS`, `XSPF`
- `PlaylistImportExportUtils` import: JSON, M3U, PLS
- `M3uSyncWorker` / `M3uSubSyncWorker`: two-way SAF `.m3u8` sync via WorkManager

---

## Network APIs

Networking uses Retrofit 3.0.0, OkHttp 5.5.1 and Gson 2.15.0.

| Service | Purpose |
| :--- | :--- |
| LRCLib | Line-by-line synchronized lyrics |
| Better Lyrics | Word-by-word lyrics |
| Lyrically | Word-by-word lyrics |
| Deezer | Album artwork lookup |
| YouTube Music | Artwork and metadata lookup |
| Spotify metadata search | Metadata and artwork search only (no streaming) |
| Wikipedia | Artist biographies |
| ListenBrainz / Libre.fm / Maloja | Scrobbling via `MultiScrobblerManager` |
| Discord RPC (GitHub flavor) | Rich Presence via AIDL bridge (`com/discord/socialsdk/rpc`) |
| GitHub | Release/update checks |
| Subsonic-compatible / Jellyfin | Go Mode server libraries and streaming |

```kotlin
// LRCLib API for synchronized lyrics
interface LRCLibApiService {
    @GET("api/search")
    suspend fun searchLyrics(
        @Query("q") query: String
    ): Response<List<LyricsData>>
}

// Deezer API for artwork
interface DeezerApiService {
    @GET("search/track")
    suspend fun searchTrack(
        @Query("q") query: String
    ): Response<DeezerSearchResponse>
}
```

External playback is handled by `ExternalPlaybackActivity` and `ExternalPlaybackBottomSheet`, with `ExternalPreviewPlayerController` for the isolated preview queue.

---

## Widgets and Tile

### Glance Widgets

| Widget | Class |
| :--- | :--- |
| Music Player Widget | `RhythmMusicWidget : GlanceAppWidget()` |
| Lyrics Widget | `RhythmLyricsWidget : GlanceAppWidget()` |
| Cookie Widget | `RhythmCookieWidget : GlanceAppWidget()` |
| Stats Widget | `RhythmStatsWidget : GlanceAppWidget()` |

Supporting classes: `GlanceWidgetBackground`, `GlanceShapeBitmaps`, `GlanceWidgetUpdater`, `RhythmWidgetWorker` (a `CoroutineWorker`), and the Quick Settings tile `RhythmTileService` (`infrastructure/service/RhythmTileService.kt`). Widgets support previews from 1x1 through 5x4, plus a 1x2 vertical layout.

### Lyrics Views

`RhythmLyricsWidget` renders synced lyrics for the current track on the home screen. In the player, `FullScreenLyricsView` is an immersive full-screen overlay composable (not a separate Activity) hosted by `PlayerScreen` through its `showFullScreenLyrics` state. It opens via `onOpenFullScreenLyrics` when `tapLyricsToFullScreen` is enabled (the "Tap Lyrics for Immersive View" option, on by default) and provides tap-to-seek lines, translation and romanization toggles, a sync tuner dock (0.5-second nudges and Reset Offset), the lyrics editor (`LyricsEditorBottomSheet`) and playback controls. `LyricsInteractionPolicy` defines the touch-routing rules for the full-screen and synced lyric views.

---

## State Management

- **Playback State**: observed via `Player.Listener` on ExoPlayer's `Player` interface
- **UI State**: `StateFlow` in ViewModels, collected as Compose state via `collectAsState()`
- **Settings**: `AppSettings` class backed by `SharedPreferences` and exposed as `StateFlow`
- **Navigation**: Compose Navigation 2.10.2

---

## Build Configuration

### BuildConfig Flags

| Flag | Value / Purpose |
| :--- | :--- |
| `ENABLE_YOUTUBE_MUSIC` | `true` in both flavors; YouTube Music artwork/metadata lookup |
| `ENABLE_LYRICALLY_API` | `true` in both flavors; Lyrically lyrics provider |
| `ENABLE_DEEZER` | `true` in both flavors; Deezer artwork search |
| `ENABLE_LRCLIB` | `true` in both flavors; LRCLib synchronized lyrics |
| `ENABLE_BETTERLYRICS` | `true` in both flavors; Better Lyrics provider |
| `ENABLE_SPOTIFY_SEARCH` | `true` in both flavors; Spotify metadata/artwork search only |
| `ENABLE_WIKIPEDIA` | `true` in both flavors; Wikipedia artist bios |
| `FLAVOR` | Distribution channel (`fdroid` / `github`) |
| `IS_NIGHTLY` | `true` on nightly builds, `false` on stable |
| `RELEASE_DATE` | `"2026-12-09"` (overridable at build time) |
| `APPLE_MUSIC_FALLBACK_TOKEN` | Apple Music artwork token read from `APPLE_MUSIC_FALLBACK_TOKEN` env/local.properties (fallback token) |

Flavor-specific behavior:
- `BuildConfig.FLAVOR != "fdroid"` controls default update checking and update notifications (disabled by default on `fdroid`, enabled by default on `github`)
- Discord Rich Presence is implemented in `app/src/github/.../DiscordPresencePlatform.kt` with the AIDL bridge; `app/src/fdroid/.../DiscordPresencePlatform.kt` is a no-op with `isSupported = false`

### Dependency Versions

| Dependency | Version |
| :--- | :--- |
| AGP | `9.5.3` |
| Kotlin | `2.5.0` |
| KSP | `2.3.6` |
| Compose BOM | `2026.12.00` |
| Material3 | `1.5.0` |
| Media3 | `1.11.1` |
| FFmpeg Decoder | `1.9.0+1` (Jellyfin fork) |
| Gradle | `9.9.3` |
| Room | `2.8.5` |
| Glance | `1.2.0` |
| WorkManager | `2.12.0` |
| Coil | `2.7.0` |
| Retrofit | `3.0.0` |
| OkHttp | `5.5.1` |
| Gson | `2.15.0` |
| Navigation Compose | `2.10.2` |
| Lifecycle | `2.11.1` |
| Coroutines | `1.11.0` |
| JAudioTagger | `3.0.1` |
| TagLib | `1.0.6` |
| MediaRouter | `1.9.0` |

### Build Variants

- Flavors: `fdroid` (suffix `-fdroid`), `github` (suffix `-gh`)
- Build types: `release`, `debug` (`.debug` application ID suffix, `-debug` versionName suffix), `benchmark`
- ABI splits: `arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86` plus universal APK
- Release signing via `.config/keystore.properties` (`key_alias`, `key_password`, `store_password`, `store_file`)

---

## Further Reading

- [Architecture Guide](https://github.com/cromaguy/Rhythm/wiki/Architecture)
- [Technology Stack](https://github.com/cromaguy/Rhythm/wiki/Technology-Stack)
- [Contributing Guide](https://github.com/cromaguy/Rhythm/wiki/Contributing)
- [Build Instructions](https://github.com/cromaguy/Rhythm/wiki/Build-Instructions)

---

**Questions?** Check the [FAQ](https://github.com/cromaguy/Rhythm/wiki/FAQ) or ask in [Telegram](https://t.me/RhythmSupport) or [Discord](https://discord.gg/XjPyUYPQYc)!
