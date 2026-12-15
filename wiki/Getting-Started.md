# Getting Started with Rhythm

This guide helps you set up and start using Rhythm Music Player after installation.

## First-Time Setup (Onboarding)

Rhythm uses an adaptive onboarding tour. After the welcome screen and a few core steps, you choose how much setup you want:

| Path | What it covers |
| :--- | :--- |
| **Express** | Essentials only, then your music |
| **Guided** | Only what is still unset |
| **Complete** | Every topic and extra |

### Core Steps
1. **Welcome**: Introduction to Rhythm
2. **App Mode Choice**: Choose **Local** (device files) or **Go Mode** (streaming server via Subsonic/Navidrome/Jellyfin)
3. **Streaming Service Choice and Setup** (Go Mode only): Choose Jellyfin or Subsonic/Navidrome and enter server details
4. **Permissions**: Grant audio/storage, notification and optional permissions
5. **Rhythm Guard**: Set up hearing-safety defaults based on your age
6. **Updater**: Configure update preferences
7. **Tour Depth**: Pick Express, Guided or Complete

### Personalization and Feature Steps
- **Profile**: A single personalization screen covering audio output, lyrics, widgets and backup
- **Audio & Playback**: Hi-Res mode, output routing, sample-rate cap and playback behavior
- **Theming and Player Theme**: Material You colors, Rhythm Themes, player and mini-player themes
- **Gestures**: Player and library gesture controls
- **Media Scan**: Quick initial scan, with folder filters and allowed formats
- **Widgets**: Add Rhythm's Music, Cookie, Stats or Lyrics widgets, or the Quick Settings tile
- **Integrations**: API services (Deezer, YouTube Music, Spotify metadata search, Wikipedia), lyric providers, scrobbling (ListenBrainz, Libre.fm, Maloja) and Discord presence (GitHub flavor)
- **Rhythm Stats**: Explore listening insights and set up ReRhythm
- **Setup Finished**: Start your initial media scan and begin listening

You can replay the tour at any time from **Settings → Updates & Info → About → Replay Setup Tour**.

---

## Basic Usage

### Main Interface

#### Home Screen
- Your default landing tab (configurable in Library settings)
- Recently played, favorites and quick actions

#### Player Screen
- Album art with the current queue
- Playback controls: play/pause, skip, shuffle, repeat
- Progress bar for seeking
- Lyrics with synced line highlighting and word-by-word display when available
- Queue, bookmarks, equalizer/ViPER shortcuts and sleep timer in the menu

#### Library
Browse by:
- **Songs**: All tracks in your library with quality filter chips
- **Liked**: Favorite tracks
- **Playlists**: Your custom playlists
- **Albums**: Organized by album
- **Artists** and **Album Artists**
- **Dates**: Tracks by release date
- **Folders / Explorer**: Folder-based browsing
- **Go Library** (Go Mode): Tracks from connected servers
- **Unified Library** (Go Mode): Local and server tracks merged

#### Search
- Fast full-text search across songs, albums, artists, playlists and more
- Recent search history
- Separate **Settings Search** from the top of the Settings screen

---

## Playback Controls

### Basic Controls
- **Play/Pause**: Tap the center button or use the notification
- **Skip**: Next/previous track buttons
- **Shuffle**: Random playback including infinite shuffle
- **Repeat**: Off/One/All modes
- **Volume**: Device buttons or in-app controls

### Advanced Controls
- **Seek**: Drag the progress bar or tap a lyric line timestamp
- **Queue Management**: Add next, reorder tracks, save queue as playlist
- **Sleep Timer**: Auto-stop playback
- **Audio Output**: Switch between speaker, Bluetooth and USB routing
- **Speed Control**: Playback speed adjustment
- **Bookmarks**: Save and jump to positions in long tracks
- **Persist Queue**: Restore queue and position after restart

---

## Playlist Management

### Creating Playlists
1. Long-press any song
2. Select "Add to playlist"
3. Choose an existing playlist or create a new one
4. Name your playlist

### Managing Playlists
- **Reorder Songs**: Drag and drop tracks
- **Sort Options**: Sort using the available playlist sorting options
- **Multi-Select**: Remove multiple tracks
- **Grid View**: Visual playlist browsing
- **Import**: JSON, M3U and PLS files
- **Export**: JSON, M3U, M3U8, PLS and XSPF files
- **Two-Way M3U8 Sync**: Sync playlists with a `.m3u8` folder on shared storage
- **Playlist from Folder**: Create a playlist from the file system

---

## Customization

### Themes
- **Light Mode**, **Dark Mode** and **System** mode
- **Material You**: Dynamic colors from wallpaper (Android 12+)
- **Rhythm Themes**: Seasonal Doom (December 10 to 22) and Winter (December 23 to January 5, sparkles December 31 to January 2) packs, automatic or manual from Settings → Theme → Display Mode
- **Player and Mini-Player Themes** and custom color schemes

### Player Customization
- Progress bar style
- Album artwork corner radius
- Gesture controls
- Player button layout and extra controls
- Font selection (system or custom)

### Audio Settings
- **10-Band Equalizer**: Professional tone tuning with presets and import
- **64-Bit Parametric EQ**: Optional mode with up to 20 filters, param target tuner and ParametricEQ.txt import
- **AutoEQ Presets**: 6,032 device-optimized profiles
- **ViPER4Android**: Rootless DSP with Clarity, DDC, Convolver, Bass, Dynamic System and more (Settings → Audio & Effects → ViPER4Android)
- **Bit-Perfect USB**: Direct DAC routing on Android 14+ with USB DAC detection (Settings → Advanced → Experimental Features → Audio Output Routing → Bit-Perfect (Direct DAC))
- **Mono Audio**: Downmix stereo to mono for single-earpiece listening
- **Replay Gain**, **Crossfade** and **AutoMix**

---

## Home Screen Widgets

### Adding Widgets
1. Long-press the home screen
2. Tap "Widgets"
3. Find the Rhythm widgets
4. Drag a widget to the home screen
5. Resize as needed; long-press a widget to resize or open its settings

### Widget Types
- **Rhythm Music Widget**: Material 3 Glance widget with adaptive responsive sizes
- **Cookie Widget**: Expressive 12-sided cookie-shaped widget with configurable bottom corner actions
- **Stats Widget**: Listening statistics with selectable time range and bottom badge
- **Lyrics Widget**: Current song lyrics on the home screen

### Quick Settings Tile
Add **Rhythm** from the Quick Settings edit panel to get play/pause and current track info in the shade.

### Widget Features
- Real-time playback updates and controls
- Current track, artist, album art
- Background refresh via WorkManager
- Settings under Settings → Home & Widgets → Widget Settings

---

## Lyrics Features

### Viewing Lyrics
- Open lyrics from the player
- Tap the lyrics in the player to open the immersive full-screen lyric view (with "Tap Lyrics for Immersive View" enabled, on by default)
- Synced line-by-line highlighting, with word-by-word highlighting from providers or embedded word timing
- Word highlight styles: Sweep, Active Word and Step
- Auto-scroll with playback
- Tap a line to seek to that position
- Optional Show Translation and Show Romanization

### Lyrics Sources
1. **Online**: LRCLib, Better Lyrics and Lyrically
2. **Embedded**: Vorbis comments, MP4 atoms, TTML/ELRC and LRC metadata
3. **Local**: Sidecar `.lrc` and `.ttml` files
- **Priority**: API first, Embedded first or Local first
- **Auto Word Sync**: Off by default; when enabled, aligns each word from line timing when no word-by-word lyrics exist
- **Manual Sync**: In the immersive lyric view, nudge the timing in 0.5-second steps and use Reset Offset to return to zero; the lyrics editor also has plus or minus 100 ms and 500 ms offset controls

---

## Rhythm Stats and ReRhythm

Access listening statistics and recaps:
- **Total Listening Time** and play count
- **Most Played Songs**, Albums and Artists
- **Genre Distribution**
- **Playback Trends**: Daily, weekly and monthly breakdowns
- **ReRhythm**: A shareable recap with a playable mix and share card
- **Duplicate Finder**: Find and clean up lower-quality duplicate tracks

---

## Essential Settings

### Audio Settings
- **Gapless Playback**
- **Replay Gain**: Normalize loudness (album or track gain)
- **Crossfade** and **AutoMix Tempo Transitions**
- **Hi-Res Mode**, **Sample Rate Cap** and **Bit-Perfect USB** routing
- **Audio Focus** handling
- **Resume on Bluetooth**: Auto-play on device reconnect
- **Rhythm Guard**: Hearing protection limits

### Library Settings
- **Media Scan**: Quick scan or full scan on demand
- **Blacklist / Whitelist**: Include or exclude folders and songs
- **Allowed Formats**: Filter which formats are indexed
- **A–Z Scroll Bar**: Alphabetical fast-scrolling
- **Default Landing Tab** and **per-tab grid sizes**
- **Icon-only navigation**
- **Cache Management** and **Duplicate Finder**

### Behavior Settings
- **Auto-Resume** and **Persist Queue**
- **Auto-play on Launch** (opt-in)
- **Gesture Controls**
- **Settings Search**

---

## Go Mode

If you chose Go Mode or want to try it later:
1. Open Settings → Advanced → Experimental Features → Go Mode
2. Choose Subsonic/Navidrome or Jellyfin and enter your server details, or use nearby server discovery on your local network
3. Grant local network access if Android 17+ asks for it
4. Enable **Unified Library** to merge local and server tracks
5. Download tracks, albums or playlists with Rhythm Go Downloads for offline listening

---

## Backup and Restore

Open Settings → Data & Storage → Backup & Restore to:
- Create an encrypted `.rhythm` archive or a JSON backup
- Choose modular sections: General settings, Library data and Stats & Rhythm Guard
- Restore from file or clipboard

Create a backup before switching devices or clearing app data.

---

## Getting Help

### In-App Help
- Settings → Updates & Info → About (Report a Bug, Discord, Telegram support, Replay Setup Tour)
- Settings search for any option

### Community Support
- [Telegram Community](https://t.me/RhythmSupport)
- [Discord Server](https://discord.gg/XjPyUYPQYc)
- [GitHub Discussions](https://github.com/cromaguy/Rhythm/discussions)
- [Issue Tracker](https://github.com/cromaguy/Rhythm/issues)

### Documentation
- [Official Website](https://rhythmweb.vercel.app/)
- [Wiki](https://github.com/cromaguy/Rhythm/wiki)
- [FAQ](https://github.com/cromaguy/Rhythm/wiki/FAQ)

---

## Pro Tips

1. **Fast Queue Access**: Swipe up from the mini-player to open the queue
2. **Quick Actions**: Long-press songs, albums and playlists for context menus
3. **Batch Operations**: Multi-select in playlists and the library
4. **Media Keys**: Hardware and media key controls are supported
5. **Widget Shortcuts**: Add the Quick Settings tile for one-tap playback control
6. **Backup Regularly**: Export encrypted backups of settings and playlists
7. **Custom Filters**: Use Allowed Formats and blacklist/whitelist folder rules
8. **AutoEQ and ViPER**: Match an AutoEQ profile to your headphones, then refine with ViPER or the parametric EQ

---

**Ready to dive deeper?** Check out the [Features Overview](https://github.com/cromaguy/Rhythm/wiki/Features) for complete capabilities!
