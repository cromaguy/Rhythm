# Frequently Asked Questions (FAQ)

Common questions about Rhythm Music Player. The current stable release is **5.7.521.1434** (December 9, 2026).

## Installation & Updates

### Where can I download Rhythm?

- **[Google Play open testing](https://play.google.com/store/apps/details?id=chromahub.rhythm.play)** (package `chromahub.rhythm.play`)
- **[F-Droid](https://f-droid.org/packages/chromahub.rhythm.app)** (official F-Droid repository)
- **[GitHub Releases](https://github.com/cromaguy/Rhythm/releases/latest)** (direct APK)
- **[IzzyOnDroid F-Droid Repo](https://apt.izzysoft.de/fdroid/index/apk/chromahub.rhythm.app)**
- **[Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/cromaguy/Rhythm/)**
- **[OpenAPK](https://www.openapk.net/rhythm/chromahub.rhythm.app/)**

### Is Rhythm available on Google Play?

Yes. Rhythm is available on Google Play through **open testing**. Open the testing link from the [Download page](https://rhythmweb.vercel.app/download), opt in with your Google account, and install Rhythm from Google Play. The Play package is `chromahub.rhythm.play`. The Play track is an open test, so updates arrive through the Play Store.

### How do I update Rhythm?

- **Google Play**: Updates arrive through the Play Store on the open testing track
- **F-Droid and IzzyOnDroid**: Automatic updates through the F-Droid app
- **Obtainium**: Automatic notifications and one-tap updates
- **GitHub Releases / manual**: Download the newest APK and install it over the existing app
- **In-app updater**: Available in the GitHub flavor (Settings → Updates & Info)

### Why can't I install the update?

If you get an "App not installed" error:
- **Different sources use different signatures.** APKs from GitHub/F-Droid and builds from Google Play are signed with different keys and also use different package names.
- Stick to one installation source. If switching sources, uninstall the old app first, then install fresh.

---

## Audio & Playback

### What audio formats does Rhythm support?

**Platform decoders:**
- Lossless: FLAC, ALAC, WAV, PCM, AIFF
- Lossy: MP3, AAC, Opus, Vorbis
- MIDI

**FFmpeg decoder (bundled in all builds):**
- Lossless: APE, WavPack, TAK, TTA, WMA Lossless
- Lossy: WMA
- Dolby: AC-3, EAC3-JOC (Dolby Atmos), AC-4

**Device-dependent / native support:**
- DTS, DTS-HD MA, DTS:X (requires compatible device decoders)
- DSD: DSF and DSDIFF are converted to Float32 PCM by Rhythm's native DSD path, with support up to DSD512
- ALAC/AIFF decoding through the FFmpeg decoder extension is enabled by default

**Full details:** [Audio Formats Guide](https://github.com/cromaguy/Rhythm/wiki/Audio-Formats)

### Why won't my music files play?

Common reasons:
1. **Unsupported format**: Convert to FLAC or MP3
2. **Corrupted file**: Try playing it in VLC to verify
3. **Missing permissions**: Grant storage/audio access
4. **Wrong file location**: Ensure files are in accessible folders
5. **Excluded format**: Check Settings → Library & Media → Media Scan → Allowed Formats

### Does Rhythm support gapless playback?

Yes. Gapless playback is supported for FLAC, MP3, AAC and Opus.

### What is Replay Gain?

Replay Gain normalizes the perceived loudness of your music. Choose **Album Gain** to maintain dynamic range within albums, or **Track Gain** for consistent loudness across all songs. Configure in Settings → Queue & Playback → Playback → Replay Gain.

### Does Rhythm support crossfade and AutoMix?

Yes. Standard track crossfade blends the end of one track into the start of the next with an adjustable duration. **AutoMix** goes further: it uses BPM and Camelot key data to plan tempo-aware transitions between tracks, with vocal clash avoidance, and stays separate from standard crossfade. Configure in Settings → Queue & Playback → Playback.

### Can I use the equalizer?

Yes. Rhythm includes:
- **10-band graphic tone equalizer** (31 Hz to 16 kHz) with presets including Flat, Rock, Pop, Jazz, Classical, Electronic, Hip Hop, Vocal, Bass Boost, Treble Boost, V-Shape, Harman and Custom
- **64-bit double-precision parametric EQ** as an optional mode, with up to 20 filters, a Parametric Target Tuner and ParametricEQ.txt import
- **6,032 AutoEQ profiles** for headphones and speakers (AutoEQ, MIT license)
- **Import** of FixedBandEQ text (AutoEQ), JSON, 10-band CSV and ParametricEQ.txt files
- **Effects**: Bass Boost, Spatial Audio (virtualizer) and Mono
- **ViPER4Android** rootless DSP engine: see the next question

### What is ViPER4Android in Rhythm?

Rhythm bundles a **rootless ViPER4Android** DSP engine that runs as part of Rhythm's audio pipeline; it does not need root or a separate ViPER app. It provides 23 effects across sections: Output & Engine, Tone, Bass & Low-End, Clarity & Harmonics, Headphone Correction (DDC profiles), Soundstage & Spatial, Dynamics & Loudness, and Output & Limiter. Highlights include Clarity (Natural, Ozone+ and X-HiFi modes), a convolver with WAV/IRS impulse responses and built-in presets, Dynamic System, FET compressor, spectrum extension, tube simulator, multiband compressor and a master gate limiter. Profiles can be saved to a file or exported/imported as JSON, and an Audio Engine Status dialog shows the active pipeline. Some effects are bypassed while Bit-Perfect output is active. Open it from the equalizer screen or Settings → Audio & Effects → ViPER4Android.

### Does Rhythm support USB DACs / bit-perfect playback?

Yes. Rhythm includes native USB DAC handling:
- **USB DAC detection** identifies UAC1/UAC2 DACs and applies bit-perfect policy decisions.
- **Bit-Perfect output** uses the Android 14+ `setPreferredMixerAttributes` API with `MIXER_BEHAVIOR_BIT_PERFECT` to request direct DAC routing. It is applied through Android's official audio APIs, so no custom user-space USB driver is used.
- Choose it under Settings → Advanced → Experimental Features → Audio Output Routing → **Bit-Perfect (Direct DAC)**. Effects that interfere with bit-perfect output are bypassed while it is active.
- DSD playback works up to DSD512 on compatible DACs.

### Can I edit song metadata?

Yes. Rhythm supports editing song title, artist, album, genre, track number, year and album artwork, including batch operations. Long-press a song and open its info to edit. Some files may be read-only or on storage that requires write access.

### Does Rhythm have an external playback screen?

Yes. Opening files from other apps or a file manager can show Rhythm's **External Playback** screen. Its options include an Isolated Preview Queue (play opened files without changing your main queue), Background Playback, Auto-Close on Finish, Synced Lyrics line, Track Details, Waveform Seeker and haptics. Customize it from Settings → External Playback.

---

## Lyrics

### Where do lyrics come from?

Rhythm supports three source categories:
1. **Online providers**: LRCLib (line-by-line synced), Better Lyrics (word-by-word) and Lyrically (word-by-word)
2. **Embedded**: lyrics stored in the audio file, including Vorbis comments and MP4 atoms, with TTML/ELRC and LRC support
3. **Local**: sidecar `.lrc` and `.ttml` files

You can set the source priority to **API first**, **Embedded first** or **Local first** in Settings → Audio & Effects → Lyrics, and enable or disable individual providers.

### How does word-by-word highlighting work?

When word-level timing is available, Rhythm highlights each word as it is sung. Choose the highlight style (Sweep, Active Word or Step) in lyrics settings. **Auto Word Sync** aligns each word from its line timing when no word-by-word lyrics exist; it is off by default. Synchronized karaoke syllable timestamps are parsed when present.

### Can lyrics be translated?

Yes. Enable **Show Translation** in lyrics settings to display translated lyrics when available.

### Lyrics are out of sync. How do I fix them?

Tap the lyrics in the player to open the immersive lyric view, then use the Sync controls to nudge the timing in 0.5-second steps; Reset Offset returns it to zero. For finer edits, the built-in lyrics editor includes plus or minus 100 ms and 500 ms offset buttons and saves the edited lyrics.

### Can I add my own lyrics?

Yes. Embed LRC or TTML lyrics in your audio files with a metadata editor, or place a matching `.lrc` or `.ttml` sidecar file next to the track. With **Local first** selected, Rhythm prefers those files.

---

## Library & Features

### Does Rhythm have a sleep timer?

Yes. Open it from the player menu. Playback stops when the timer ends.

### Can I create and manage playlists?

Yes. Rhythm supports creating, editing and deleting playlists, drag-and-drop reordering, multi-select removal, grid view and sorting. Import external playlists from JSON, M3U or PLS. Export playlists as JSON, M3U, M3U8, PLS or XSPF. A two-way `.m3u8` sync can keep a folder on shared storage in sync with your playlists.

### What is Unified Library?

Go Mode's **Unified Library** merges your local library with tracks from connected servers into shared Songs, Albums and Artists views. It includes full-text search (FTS4), duplicate detection and the usual filters. Enable it in Go Mode settings.

### What is the Duplicate Finder?

Rhythm can compare tracks by codec and identify lower-quality duplicate copies so you can keep the best version and delete the rest. Start it from the library stats/cleanup tools ("Find Duplicate Tracks").

### What is ReRhythm?

**ReRhythm** is Rhythm's listening recap. It builds a shareable recap from your listening statistics and offers a playable ReRhythm mix plus a share sheet for the recap card. Open it from Rhythm Stats.

### Are there audio bookmarks?

Yes. You can bookmark positions in long tracks (useful for audiobooks and mixes) and jump back to them from the player's bookmark sheet.

### Does Rhythm support Android Auto or Cast?

Rhythm does not currently provide a dedicated Android Auto interface or Google Cast output. It plays audio through Android's standard audio output, Bluetooth and USB routing.

### Does Rhythm support scrobbling?

Yes. Rhythm can scrobble to **ListenBrainz**, **Libre.fm** and **Maloja** (self-hosted). Scrobbles are queued locally in case the network is unavailable. Last.fm is not supported.

### Is there a widget?

Yes. Rhythm has **four Glance widgets** (Music, Cookie, Stats and Lyrics) plus a **Quick Settings tile**. Widgets support adaptive sizes, playback controls, album art, and customization such as corner radius and transparency. The Cookie widget's bottom corners can be assigned to skip, shuffle, repeat or favorite, or hidden. The Stats widget lets you choose its time range and bottom badge. Manage them in Settings → Home & Widgets → Widget Settings. See the [Widgets guide](https://github.com/cromaguy/Rhythm/wiki/Widgets).

### Can I customize the theme?

Yes:
- Light, Dark and System modes
- Material You dynamic colors (Android 12+)
- Custom color schemes, player themes and fonts
- **Rhythm Themes** seasonal packs: **Doom** (December 10 to 22) and **Winter** (December 23 to January 5, with sparkles December 31 to January 2), set to auto or chosen manually from Settings → Theme → Display Mode
- Material Symbols icon font

### Can I hide songs or folders?

Yes. Use the library's blacklist and whitelist modes for folders and songs, or hide folders from the folder browser. Changes are applied on the next scan.

### What is Rhythm Go?

Go Mode connects Rhythm to a streaming server: **Subsonic-compatible servers (Subsonic, Navidrome)** or **Jellyfin**. It offers:
- Shared library and player UI with local mode
- Nearby server discovery on your local network
- **Rhythm Go Downloads**: download tracks, albums and playlists for offline playback, with a "Download all" action for Go playlists/albums and offline badges/format chips
- Unified Library merging local and server tracks

Configure it during onboarding or in Settings → Advanced → Experimental Features.

### Does Rhythm work with folders?

Yes. The **Explorer** tab browses by folder structure. Manage Folders groups storage volumes/folders, and the scanner respects folder include/exclude rules. Quick scan is the default; run a full scan on demand from Settings → Library & Media → Media Scan.

### Is there a settings search?

Yes. Search across settings from the top of the Settings screen.

---

## Permissions & Privacy

### Why does Rhythm need storage permission?

To access and play your music files. On Android 13+ it requests `READ_MEDIA_AUDIO`; older versions use `READ_EXTERNAL_STORAGE`. Rhythm does not request photo or video library access.

### Does Rhythm collect my data?

**No analytics or tracking.** Rhythm does not include analytics, advertising or crash-reporting SDKs. Your library, playlists and statistics stay on your device. Internet is used only for features you enable:
- Online lyrics (LRCLib, Better Lyrics, Lyrically)
- Artwork and metadata search (Deezer, YouTube Music, Spotify metadata search, Wikipedia)
- Scrobbling (ListenBrainz, Libre.fm, Maloja) when configured
- Discord Rich Presence (GitHub flavor only, when enabled)
- GitHub update checks (GitHub flavor)
- Streaming server connections in Go Mode

### Why does Rhythm ask for local network access?

On Android 17 and newer, apps need local network permission to reach devices on your Wi-Fi. Rhythm uses it for nearby streaming server discovery and connecting to your Subsonic/Navidrome/Jellyfin server on your LAN. Nearby Wi-Fi device permissions are declared with `neverForLocation`.

### Can I use Rhythm completely offline?

Yes. Core functionality works without internet:
- Music playback and local library scanning
- Playlists, equalizer, ViPER4Android, AutoEQ
- Widgets, statistics, backups
- Rhythm Go downloaded tracks

Internet is only needed for the optional features listed above.

---

## Troubleshooting

### App keeps crashing. What should I do?

1. Update to the latest version
2. Clear app cache (not data)
3. Check free storage space
4. Restart the device
5. If it persists, report on [GitHub Issues](https://github.com/cromaguy/Rhythm/issues) with logs

### Music library is empty after scanning?

1. Grant audio/storage permission: Settings → Apps → Rhythm → Permissions
2. Check blacklist/whitelist: Rhythm Settings → Library & Media → Media Scan
3. Verify music location (standard folders like `/Music`)
4. Check **Allowed Formats** in Media Scan settings
5. Rescan: Settings → Library & Media → Media Scan

### Widget not updating?

1. Remove and re-add the widget
2. Set battery usage to Unrestricted: Settings → Apps → Rhythm → Battery
3. Grant notification permission
4. Open Rhythm once and start playback, then return home

### Bluetooth auto-play not working?

1. Enable Settings → Queue & Playback → Playback → Resume on Device Reconnect
2. Grant Bluetooth permissions
3. Ensure the device is paired
4. Check device-specific settings

---

## Backup & Data

### How do I back up my settings and playlists?

Open Settings → Data & Storage → Backup & Restore. Rhythm can create:
- **`.rhythm` archive**: a ZIP-style archive with a manifest and SHA-256 payload digest, optionally encrypted with a passphrase using PBKDF2-HMAC-SHA256 (210,000 iterations) and AES-256-GCM
- **JSON backup**: plain backup data for file or clipboard restore

Choose what to include with the modular sections: **General settings**, **Library data** (playlists, favorites, blacklists/whitelists, pinned folders, lyric preferences) and **Stats & Rhythm Guard**.

### Can I export my playlists for other players?

Yes. Export playlists as JSON, M3U, M3U8, PLS or XSPF, or enable two-way `.m3u8` sync with a folder on shared storage. See [Playlists and Sync](#can-i-create-and-manage-playlists).

### Will I lose data when updating?

No. Updates installed over the existing app preserve playlists, settings, statistics and metadata edits. Do not uninstall first.

### Can I transfer data to a new device?

1. Create a backup on the old device (Settings → Data & Storage → Backup & Restore)
2. Copy the backup file to the new device
3. Install Rhythm on the new device
4. Restore the backup from file

If you used a passphrase, you need the same passphrase on the new device.

---

## Contributing

### How can I contribute?

- Report bugs on [GitHub Issues](https://github.com/cromaguy/Rhythm/issues)
- Suggest features in [GitHub Discussions](https://github.com/cromaguy/Rhythm/discussions)
- Submit pull requests
- Help translate on [Weblate](https://hosted.weblate.org/engage/rhythm/) (the only supported translation path)
- Join the [Telegram community](https://t.me/RhythmSupport)

See the [Contributing Guide](https://github.com/cromaguy/Rhythm/wiki/Contributing) for details.

### Is the source code available?

Yes. Rhythm is fully open source under GPL-3.0: **[GitHub Repository](https://github.com/cromaguy/Rhythm)**.

### Can I fork and modify Rhythm?

Yes, under GPL-3.0 terms: keep it open source, credit the original project, and share modifications under the same license.

---

## Compatibility

### What Android version is required?

**Android 8.0+ (API 26).** The app targets Android 17 (API 37).

### Does Rhythm work on tablets and foldables?

Yes. Rhythm has multi-pane layouts for tablets, posture-aware player layouts for foldables (tabletop, book and separated-screen postures), and split-screen/multi-window support.

---

## Getting Help

### Where can I get support?

- **[Telegram Community](https://t.me/RhythmSupport)**: live help
- **[Discord Server](https://discord.gg/XjPyUYPQYc)**: community chat
- **[GitHub Discussions](https://github.com/cromaguy/Rhythm/discussions)**: Q&A forum
- **[GitHub Issues](https://github.com/cromaguy/Rhythm/issues)**: bug reports
- **[Wiki](https://github.com/cromaguy/Rhythm/wiki)**: documentation

### How do I report a bug?

1. Check if it is already reported: [GitHub Issues](https://github.com/cromaguy/Rhythm/issues)
2. If not, create a new issue with Android version, device model, Rhythm version, steps to reproduce and screenshots/logs if possible.

---

## Future Plans

### Will there be a desktop or iOS version?

Rhythm is Android-only. There is no iOS, web or desktop app.

### When is the next release?

Check [GitHub Releases](https://github.com/cromaguy/Rhythm/releases) for updates and follow development on [Telegram](https://t.me/RhythmSupport).

---

**Question not answered?** Ask in our [Telegram Community](https://t.me/RhythmSupport).
