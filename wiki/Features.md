# Rhythm Features Overview

Complete guide to all features and capabilities in Rhythm Music Player (version 5.7.521.1434).

---

## Audio Playback

### Media3 ExoPlayer Engine
- **Gapless Playback**: Seamless transitions between tracks
- **High-Resolution Audio**: Support for FLAC, ALAC, WAV, AIFF, APE and more
- **Hi-Res Mode**: Preserves native sample rates and bit depths with 32-bit float output, hardware offload when available and an optional sample-rate cap
- **Format Support**: MP3, AAC, Opus, Vorbis, FLAC, ALAC, WAV, AIFF, APE, WavPack, TAK, TTA, MIDI, AC-3, AC-4, EAC3-JOC (Dolby Atmos) via FFmpeg, WMA, DTS, DTS-HD MA, DTS:X and more
- **Native DSD**: DSF and DSDIFF files are converted to Float32 PCM by Rhythm's native DSD path, supporting up to DSD512
- **Bit-Perfect USB Output**: Native USB DAC detection (UAC1/UAC2) and Android 14+ bit-perfect routing through `setPreferredMixerAttributes` with `MIXER_BEHAVIOR_BIT_PERFECT`; choose it in Settings → Advanced → Experimental Features → Audio Output Routing → Bit-Perfect (Direct DAC)
- **Adaptive Dynamic Range Compression** and a post-amp output stage in the audio pipeline
- **Surround Downmix** processor for multichannel content
- **Smart Buffering**: Buffer pooling and optimized playback for smooth performance

### Advanced Playback Controls
- Play, Pause, Skip, Previous
- Seek with precision timeline
- Shuffle (including infinite shuffle) and Repeat modes (All, One, Off)
- Queue management with drag-and-drop reordering and album/artist context preservation
- Playback speed control
- Sleep timer with fade-out
- Restore queue and playback position after restart (Persist Queue)
- Optional auto-play on launch
- Repeated playback and track handoff fixes in 5.7

---

## Audio Enhancement

### 10-Band Graphic Equalizer
- **Frequency Bands**: 31Hz, 62Hz, 125Hz, 250Hz, 500Hz, 1kHz, 2kHz, 4kHz, 8kHz, 16kHz
- **Presets**: Flat, Rock, Pop, Jazz, Classical, Electronic, Hip Hop, Vocal, Bass Boost, Treble Boost, V-Shape, Harman and Custom
- **Custom Presets**: Create, rename, delete and reorder profiles
- **Real-time Processing**: Instant audio adjustments

### 64-Bit Parametric Equalizer
- Optional double-precision parametric EQ mode
- Up to **20 filters** (peak, low shelf, high shelf and related filter types)
- **Parametric Target Tuner** with bass shelf, tilt and RMS readouts
- **Import**: EqualizerAPO-style `ParametricEQ.txt`, FixedBandEQ text (AutoEQ), JSON and 10-band CSV files
- **RhythmDoubleDspPipeline** combines the graphic/parametric stages cleanly

### AutoEQ Integration
- **6,032 Device Profiles**: Optimized profiles for headphones and speakers from the AutoEQ project (MIT)
- **Device Management**: Save and organize profiles for connected audio devices
- **Profile Search**: Find presets by brand and model

### ViPER4Android DSP Engine
- **Rootless**: Runs inside Rhythm's audio pipeline with no root or separate ViPER app
- **23 Effects** grouped into sections: Output & Engine, Tone, Bass & Low-End, Clarity & Harmonics, Headphone Correction, Soundstage & Spatial, Dynamics & Loudness, and Output & Limiter
- **Highlights**: Playback Gain / AGC, FET compressor, FireEqualizer 10-band, ViPER DDC (headphone correction curves), ViPER Bass, Bass Mono, Psychoacoustic Bass, Spectrum Extension, ViPER Clarity (Natural, Ozone+ and X-HiFi modes), Tube Simulator (6N1J), AnalogX, Dynamic System, Convolver (WAV/IRS impulse responses with Studio Master, Warm Tube, Analog Tape and Acoustic Room presets), Field Surround, Differential Surround, Headphone Surround+, Stereo Imager, Cure Crossfeed, Reverberation, Speaker Optimization, Dynamic EQ, LUFS loudness, Multiband Compressor and Master Gate limiter
- **Profiles**: Save/load profiles to file and export/import JSON via clipboard
- **Auto-Switch Target Profile**: Switch profiles automatically for chosen output devices
- **DSP Interface Mode** and **Audio Engine Status** dialog showing engine status, pipeline, sampling rate, channels, output device, active effects and buffer size
- **Bit-Perfect Awareness**: Interfering effects are bypassed while Bit-Perfect output is active

### Replay Gain
- **Album Gain**: Maintains dynamic range within albums
- **Track Gain**: Normalizes perceived loudness per song
- **Preamp Settings**: Separate preamp gain for tagged and untagged tracks
- **Configured in**: Settings → Queue & Playback → Playback → Replay Gain

### Crossfade & AutoMix
- **Crossfade**: Blends the end of one track into the start of the next, with options for Repeat One and manual skips
- **AutoMix Tempo Transitions**: Uses BPM and Camelot key analysis to plan tempo-aware transitions between tracks, including vocal clash avoidance
- **Configured in**: Settings → Queue & Playback → Playback

### Other Effects
- **Bass Boost**: Enhance low frequencies
- **Spatial Audio**: Virtualizer effect
- **Mono Audio**: Downmix stereo to mono for single-earpiece listening, with a dedicated quick toggle
- **Rhythm Guard**: Age-aware defaults, configurable volume limits and safety alerts for hearing protection

---

## Synchronized Lyrics

### Multi-Source Lyrics
- **Online Providers**: LRCLib (line-by-line synced), Better Lyrics (word-by-word) and Lyrically (word-by-word); each can be enabled or disabled
- **Embedded Lyrics**: Read from Vorbis comments and MP4 atoms, including TTML/ELRC and LRC metadata
- **Local Sidecars**: `.lrc` and `.ttml` files next to your music
- **Source Priority**: API first, Embedded first or Local first in Settings → Audio & Effects → Lyrics
- **Translations**: Optional Show Translation when translated lyrics are available
- **Romanization**: Optional Show Romanization when romanized lines are available
- **Immersive View**: Tap the lyrics in the player to open the full-screen immersive lyric view (controlled by the "Tap Lyrics for Immersive View" option, on by default), with playback controls, translation and romanization toggles, a sync tuner and the lyrics editor
- **Voice-Aware Alignment**: Lyrics Alignment can follow the vocalist in duets and centres single-voice lyrics

### Word-by-Word Highlighting
- **Highlight Styles**: Sweep, Active Word and Step
- **Auto Word Sync**: Aligns each word from line timing when no word-by-word lyrics exist (off by default)
- **Karaoke Timestamps**: Parses syllable-level timing when present

### Playback and Controls
- Tap a lyric line to seek to that position
- Sync tuner in the immersive lyric view: nudge timing in 0.5-second steps and use Reset Offset to return to zero
- Built-in lyrics editor with offset controls (plus or minus 100 ms and 500 ms), saving edited lyrics and export to TTML or enhanced LRC
- Auto-scroll during playback
- Manual reload on demand
- Word highlighting jitter and lyric sync issues fixed in 5.7

---

## Library Management

### Smart Organization
- **Songs**: All tracks with sorting and quality-based filtering
- **Liked**: Favorite tracks
- **Playlists**: Custom and default playlists
- **Albums**: Album browsing with artwork and album sorting options
- **Artists**: Artist-based organization with album grouping
- **Album Artists**: Grouping by album artist rather than track artist
- **Dates**: Tracks organized by release date
- **Folders / Explorer**: File system browsing with folder-grouped Manage Folders
- **Go Library**: Tracks from connected streaming servers
- **Unified Library**: Merges local and server libraries into shared views

### Quality-Based Filter Chips
The Songs tab includes dynamic quality filter chips that appear only when matching tracks exist:
- **Lossless tiers**: Studio Master, Hi-Res Lossless, CD Quality, Lossless
- **Surround formats**: Dolby Atmos, Dolby Digital Plus, Dolby Digital, DTS, Dolby / Surround
- **Special**: DSD, Lossy, Mono
- **Bitrate**: High Quality (320kbps and above), Standard (128 to 319kbps)
- **Duration**: Short (under 3m), Medium (3 to 5m), Long (over 5m)

### Search and Navigation
- Instant full-text library search (Room FTS4)
- Multi-category search across songs, albums, artists and more
- Search queries index titles, artists, albums, playlists and key features
- **Settings Search**: Find any setting quickly from the Settings screen
- **A–Z Scroll Bar**: Drag along the letter strip to jump to items in Songs, Albums and Artists
- **Default Landing Tab** and **per-tab grid sizes** for customizing library density
- **Icon-only navigation** option
- Library supports up to 50,000 songs in the Unified Library path
- **Quick Scan** by default with full scan on demand
- Debounced MediaStore observer, media scanner whitelist boundary and scoped filtered playback in 5.7

### Library Hygiene
- **Duplicate Finder**: Compares codecs and cleans up lower-quality duplicate tracks
- **Blacklist / Whitelist**: Folder and song filters, plus folder hiding and pinned folders
- **Allowed Formats**: Include or exclude specific audio formats from scanning
- **Offline / Format Badges**: See at a glance which tracks are downloaded and what format they use
- **Emoji Playlist Names** supported

### Metadata Editing
- Edit song title, artist, album, genre
- Modify track number and year
- Album artwork editing (embed or fetch online)
- Batch metadata operations
- Tag writing powered by TagLib and JAudioTagger

---

## Playlists

### Playlist Management
- **Create/Edit/Delete** playlists
- **Drag & Drop Reordering**
- **Multi-Select** batch add/remove operations
- **Default Playlists** such as Recently Added and Most Played
- **Playlist Artwork** generated from songs
- **Playlist from Folder**
- **Save Queue as Playlist**

### Import / Export and Sync
- **Import**: JSON, M3U, PLS
- **Export**: JSON, M3U, M3U8, PLS, XSPF
- **Bulk Export**: Export all playlists at once
- **Two-Way M3U8 Sync**: Keep a `.m3u8` playlist folder on shared storage (SAF) in sync with Rhythm playlists through WorkManager

---

## Rhythms, Themes and Design

### Material 3 Expressive UI
- **Material 3 Expressive**: Adaptive shapes, fluid motion and refined components
- **Material You**: Automatic color extraction from wallpaper (Android 12+)
- **Light/Dark/System Modes**
- **Custom Color Schemes** and player/mini-player themes
- **Rhythm Themes**: Seasonal **Doom** pack (December 10 to 22, with glitch effects) and **Winter** pack (December 23 to January 5, with sparkles December 31 to January 2), set to auto or manual from Settings → Theme → Display Mode
- **Font Customization**: System fonts or custom fonts
- **Material Symbols**: Variable-weight icon font for crisp, scalable icons

### Responsive Layouts
- Edge-to-edge design with gesture navigation
- **Responsive Layouts** for phones, tablets and foldables, including two-pane tablet layouts
- **Posture-Aware Player**: Adapts to tabletop, book and separated-screen postures on foldables
- Split-screen and multi-window support
- Adaptive icons and dynamic shortcuts
- Revamped mini-player and motion (5.6) and widget clipping fix (5.7)

---

## Playback Statistics and ReRhythm

### Rhythm Stats
- **Overview**: Total play count, listening time, top genres
- **Songs**: Most played tracks
- **Albums**: Most played albums
- **Artists**: Favorite artists ranking
- **History**: Recent plays with timestamps
- Daily, weekly and monthly breakdowns and genre distribution

### ReRhythm
- Shareable listening recap built from your stats
- **Share ReRhythm** card via the share sheet
- **Play ReRhythm** mix from the recap hub

---

## Home Screen Widgets and Quick Settings

### Four Glance Widgets
- **Rhythm Music Widget**: Current track, artwork and playback controls with adaptive sizes
- **Cookie Widget**: 12-sided cookie-shaped background whose bottom corners can trigger skip, shuffle, repeat or favorite, or be hidden
- **Rhythm Stats Widget**: Listening stats on the home screen with selectable time range and bottom badge
- **Lyrics Widget**: Current song lyrics at a glance

All widgets are built with Jetpack Glance, use Material 3 dynamic theming, and support customizable corner radius and transparency. Sizes include 1×1, 2×1, 2×2, 3×2, 4×2, 3×3, 4×3, 5×4 and 1×2 vertical layouts.

### Quick Settings Tile
- **RhythmTileService**: Play/pause control and current track info from the Quick Settings shade

### Widget Settings
- Settings → Home & Widgets → Widget Settings
- Long-press a widget on the home screen to resize or open its settings

---

## External Playback

Opening audio files from other apps or a file manager surfaces Rhythm's external player UI (ExternalPlaybackActivity and bottom sheet), with preferences at Settings → External Playback → External Player Customization:
- **Isolated Preview Queue**: Play opened files without changing your main queue
- **Background Playback**: Keep playing after closing the sheet
- **Auto-Close on Finish**
- **Synced Lyrics** line, **Track Details** (format and audio specs) and **Waveform Seeker**
- Haptics and appearance controls

---

## Go Mode (Streaming)

Beyond local playback, Rhythm supports a streaming ecosystem through **Go Mode**:
- **Dual-Mode Architecture**: Switch between Local and Go (streaming) modes from onboarding or Settings
- **Server Integration**: Subsonic-compatible servers (Subsonic, Navidrome) and Jellyfin
- **Shared UI**: Streaming browsing and playback reuse the same library and player screens as local mode
- **Nearby Server Discovery**: Discover Subsonic-compatible servers on your local network without typing the address; on Android 17+ Rhythm asks for local network access
- **Unified Library**: Merge local and server tracks into shared views with FTS4 search
- **Rhythm Go Downloads**: Download tracks, albums and playlists for offline playback, with a "Download all" action for Go playlists and albums
- **Offline and Format Badges**: Clearly show downloaded tracks and their quality
- **Network Resilience**: Network boundary handling, circuit breakers and Android 17 local network support
- **Configure in**: Settings → Advanced → Experimental Features → Go Mode

---

## Online Integrations

### Artwork and Metadata
- **Deezer**: High-quality album artwork
- **YouTube Music**: Additional artwork and metadata lookup
- **Spotify Metadata Search**: Metadata/artwork search only; Rhythm does not stream from Spotify
- **Wikipedia**: Artist biographies

### Lyrics
- **LRCLib**: Community synced lyrics
- **Better Lyrics** and **Lyrically**: Word-by-word lyrics

### Scrobbling
- **ListenBrainz**, **Libre.fm** and **Maloja** (self-hosted)
- Scrobbles are queued locally (Room v10 `PendingScrobbleDao`) and sent via WorkManager when connectivity returns

### Discord Rich Presence
- Included in the **GitHub flavor only** (not in F-Droid builds)
- Shows current playback on Discord when enabled

### GitHub Updates
- Update checks and in-app APK installation in the GitHub flavor
- Configurable update notifications and polling

---

## Notifications

### Media Notification
- Play/pause, skip, previous and favorite controls
- Album artwork, metadata and seek bar
- Bluetooth metadata and output info
- Persistent background playback using a media playback foreground service

### Other Notifications
- Update availability alerts
- Scan, backup and download progress notifications

---

## Backup & Restore

### Backup Formats
- **`.rhythm` Archive**: ZIP-based archive with `manifest.json`, `backup.json` and a SHA-256 payload digest
- **JSON Backup**: Plain file or clipboard restore
- **Encrypted Backups**: Optional passphrase encryption using PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM

### Modular Sections
Choose what to include:
- **General settings**: Theme, player, UI, API and app preferences
- **Library data**: Playlists, favorites, blacklists/whitelists, pinned folders, lyric preferences
- **Stats & Rhythm Guard**: Play counts, listening stats, genres and Rhythm Guard settings

### Additional Data Tools
- Export playlists as JSON, M3U, M3U8, PLS or XSPF
- Two-way `.m3u8` playlist sync with a storage folder
- Streaming server credentials are stored with Android Keystore-backed encryption

---

## Music Haptics

Rhythm includes **Music Haptics** (`MusicHapticsController`) with customizable haptic feedback and Rhythm Haptics styles for supported devices.

---

## Audio Bookmarks

Bookmark positions inside tracks (useful for audiobooks, mixes and long recordings) and jump back from the player's bookmarks sheet.

---

## Onboarding

Rhythm's setup tour adapts to how much you want to configure:
- **Express**: Essentials only, then your music
- **Guided**: Only what is still unset
- **Complete**: Every topic and extra

Topics include Welcome, App Mode (Local or Go), Streaming Service and Setup (Go Mode), Permissions, Rhythm Guard, Updater, Tour depth, Profile personalization (output, lyrics, widgets, backup), Audio & Playback, Theming and Player Theme, Gestures, Media Scan, Widgets, Integrations (API services, scrobbling, Discord presence), Rhythm Stats and Setup Complete. Legacy notification and library steps are skipped for new users.

You can rerun the tour any time from Settings → Updates & Info → About → **Replay Setup Tour**.

---

## Settings and Customization

### Settings Search
- Full-text search across all settings screens

### Audio & Effects
- Equalizer, ViPER4Android, Replay Gain, crossfade, AutoMix, Hi-Res mode, sample-rate cap, output routing and Bit-Perfect options

### Queue & Playback
- Audio focus behavior, resume on device reconnect, gapless playback, crossfade and playback speed

### Library & Media
- Blacklist/whitelist folder modes
- Allowed Formats (MP3, FLAC, OGG, M4A, Opus, MP4/MKV audio, Dolby, DSD and more)
- Block or allow individual songs, clear all songs
- Library tab order, default landing tab, per-tab grid sizes, icon-only nav and Combine Discs
- Artwork source preferences
- Quick scan and full scan options

### Appearance
- Light/Dark/System theme, Material You, Rhythm Themes, player/mini-player themes, font selection, album artwork corner radius and home screen customization

### Advanced
- Settings search, backup and restore, Go Mode and experimental features
- Crash log history

---

## Privacy & Security

- No analytics or tracking
- No personal data collection
- Local-first storage of library, playlists and stats
- Optional internet features only
- Encrypted backups and Keystore-protected server credentials
- Minimal permission set: 19 declared permissions, no camera, microphone, location, contacts or photo-library access

---

## Accessibility and Gestures

### Playback and Library Gestures
- Swipe controls for volume and track skipping
- Double-tap actions (play/pause or like the current song, configurable)
- Long-press context menus
- Tap lyric timestamps to seek
- Pull-to-refresh rescan and swipe actions for quick playlist add
- Adjustable per-tab grid density

### Accessibility
- Screen reader support and content descriptions
- Large text support
- Haptic feedback controls, including Music Haptics
- Keyboard and media key support

---

## Maintenance

- Cache size limits with auto-trim
- Clear all cache or lyrics cache
- Storage usage monitoring
- Quick scan and on-demand full scan
- Duplicate Finder

---

**Want more details?** Check out:
- [Getting Started Guide](https://github.com/cromaguy/Rhythm/wiki/Getting-Started)
- [Audio Formats](https://github.com/cromaguy/Rhythm/wiki/Audio-Formats)
- [Technology Stack](https://github.com/cromaguy/Rhythm/wiki/Technology-Stack)
- [FAQ](https://github.com/cromaguy/Rhythm/wiki/FAQ)

**Have questions?** Join our [Telegram Community](https://t.me/RhythmSupport)!
