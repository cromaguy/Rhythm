# Permissions Guide

This guide explains every permission declared by Rhythm Music Player, why it is needed, and how it is used.

## Privacy First

Rhythm is **100% FOSS-compliant** and respects your privacy:
- No analytics, tracking or advertising SDKs
- No personal data collection
- No internet requirement for core playback
- Permissions are used solely for app functionality
- No background data transmission except features you explicitly enable

Rhythm's manifest declares 19 permissions. The complete list is documented below.

---

## Storage & Media

### Permissions
- `READ_MEDIA_AUDIO` (Android 13+)
- `READ_EXTERNAL_STORAGE` (Android 12 and below, `maxSdkVersion="32"`)
- `WRITE_EXTERNAL_STORAGE` (Android 9 and below, `maxSdkVersion="28"`)

### Why Needed
- Scan and index your music files
- Read audio metadata (title, artist, album, artwork)
- Access playlists stored on device
- Write metadata edits and exported playlists on older Android versions

### Where Used
- Media library scanning
- Music playback
- Album art and metadata display
- Playlist import/export and M3U8 sync

### Notes on Partial Access
Rhythm requests **audio-only** media access on Android 13+. It does not declare `READ_MEDIA_IMAGES` or `READ_MEDIA_VIDEO`, so Android's photo/video partial access selection does not apply. For custom artwork selection Rhythm uses the system Android Photo Picker, which grants access only to the single image you choose.

---

## Audio & Playback

### `MODIFY_AUDIO_SETTINGS`

**Why Needed:**
- Configure audio focus and output routing
- Apply equalizer, ViPER4Android and audio effects
- Switch between speaker, Bluetooth and USB outputs

**Can be disabled:** No, it is required for audio processing and playback routing.

### `WAKE_LOCK`

**Why Needed:** Keep the CPU awake while music plays with the screen off.

### `VIBRATE`

**Why Needed:** Haptic feedback and Music Haptics (Rhythm Haptics) on supported devices.

---

## Notifications & Background Playback

### Permissions
- `POST_NOTIFICATIONS` (Android 13+)
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK` (Android 14+)

**Why Needed:**
- Show the media notification with playback controls
- Keep playback running in the background and on the lock screen
- Show update, scan and backup progress notifications

**Can notifications be disabled?** Yes, but you lose playback controls in the notification shade and some alerts. Background playback uses a foreground service of type media playback.

---

## Network & Local Network

### Permissions
- `INTERNET`
- `ACCESS_NETWORK_STATE`
- `CHANGE_WIFI_MULTICAST_STATE`
- `NEARBY_WIFI_DEVICES` (Android 13+, declared with `neverForLocation`)
- `ACCESS_LOCAL_NETWORK` (Android 17+)

**Why Needed:**
- Fetch lyrics from online providers (LRCLib, Better Lyrics, Lyrically) when enabled
- Fetch artwork and metadata (Deezer, YouTube Music, Spotify metadata search, Wikipedia) when enabled
- Check for app updates from GitHub (GitHub flavor)
- Connect to streaming servers in Go Mode (Subsonic/Navidrome/Jellyfin)
- Discover nearby compatible servers on your local network via multicast discovery

**Android 17+ local network prompt:** Android 17 requires apps to ask for local network access before reaching devices on your Wi-Fi. Rhythm requests this when you use nearby server discovery or connect to a LAN streaming server. Nearby Wi-Fi device permissions are declared with `neverForLocation`, so they are not used to derive location.

**Data Usage:** Minimal; lyrics are a few KB and artwork tens to hundreds of KB per track. See the [Privacy section](#privacy-first).

**Can it be disabled?** Yes, via a firewall or by denying the permission, but online features and server mode stop working.

---

## Bluetooth

### Permissions
- `BLUETOOTH` (Android 11 and below)
- `BLUETOOTH_ADMIN` (Android 11 and below)
- `BLUETOOTH_CONNECT` (Android 12+)
- `BLUETOOTH_SCAN` (Android 12+, declared with `neverForLocation`)

**Why Needed:**
- Detect connected Bluetooth audio devices
- Resume playback when headphones/speakers reconnect
- Display the active output device
- Show Bluetooth metadata on the media notification

**Can it be disabled?** Yes, if you do not use Bluetooth or BLE audio devices.

---

## App Updates

### `REQUEST_INSTALL_PACKAGES` (`required="false"`)

**Why Needed:**
- Install APK updates downloaded from GitHub Releases inside the app

**Where Used:**
- In-app updater (GitHub flavor)
- Settings → Updates & Info

**Can it be disabled?** Yes. You can always update manually or through Google Play, F-Droid, IzzyOnDroid or Obtainium.

---

## Widgets and Quick Settings Tile

Rhythm provides four Glance widgets (Music, Cookie, Stats, Lyrics) and a Quick Settings tile (`RhythmTileService`). They are declared through `<receiver>` and `<service>` components in the manifest and do not require `BIND_APPWIDGET` or `UPDATE_APPWIDGET` permissions to be declared by the app. Widgets are updated through Android's app widget and Glance mechanisms plus a WorkManager worker for periodic refresh.

---

## Permissions NOT Requested

Rhythm does **not** declare:

- `MANAGE_EXTERNAL_STORAGE` (no broad all-files access)
- `READ_MEDIA_IMAGES` or `READ_MEDIA_VIDEO` (no photo/video library access)
- `ACCESS_MEDIA_LOCATION` (no GPS data from photos)
- `RECORD_AUDIO` (no microphone access)
- `CAMERA`
- `LOCATION` (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`)
- `CONTACTS`
- `PHONE` / `READ_SMS`

---

## Optional Network Services

Some optional features send limited data to third parties when you enable them:

| Feature | Data Sent | Where |
| :--- | :--- | :--- |
| Online lyrics | Song title, artist, album (when fetching) | LRCLib, Better Lyrics, Lyrically |
| Artwork and metadata lookup | Song/artist/album query | Deezer, YouTube Music, Spotify metadata search |
| Artist biographies | Artist name | Wikipedia |
| Scrobbling | Track, artist, album, timestamp | ListenBrainz, Libre.fm, or your own Maloja server |
| Discord Rich Presence | Current track info | Discord (GitHub flavor only, when enabled) |
| Update checks | Installed version info | GitHub (GitHub flavor) |
| Go Mode | Account and library requests | Your Subsonic/Navidrome/Jellyfin server |

Each feature is opt-in or disableable in Settings → Integrations / API Management and Settings → Advanced → Experimental Features. No listening data is uploaded in the background unless you configure one of these services.

---

## Managing Permissions

### During First Launch
1. Open Rhythm
2. Follow the onboarding tour (Express, Guided or Complete)
3. Grant permissions when prompted

### Manual Grant (Android Settings)
1. Open **Settings → Apps → Rhythm Music → Permissions**
2. Choose the permission category and allow it

### Revoking Permissions
1. **Settings → Apps → Rhythm Music → Permissions**
2. Select the permission and choose **Don't allow**

**Impact:**
- **Audio/Storage**: Library cannot be scanned or played
- **Notifications**: No playback controls in the shade
- **Internet / Local network**: No online features or server mode
- **Bluetooth**: No Bluetooth device detection or auto-resume

### Permission Reset
If permissions are in a bad state, you can clear app data and grant them again, but note this erases settings, playlists and statistics. Create a backup first.

---

## Permission Audit

### Using Android Permission Manager
1. **Settings → Privacy → Permission manager**
2. Pick a permission type
3. Find **Rhythm Music** in the list

### Using ADB
```bash
# List declared permissions for Rhythm
adb shell dumpsys package chromahub.rhythm.app | grep permission

# List runtime permission groups
adb shell pm list permissions -g
```

### Useful Tools
- **[App Manager](https://github.com/MuntashirAkon/AppManager)**: open-source permission auditor
- **[Exodus Privacy](https://reports.exodus-privacy.eu.org/)**: tracker reports

---

## Privacy Best Practices

1. Grant only permissions you need. Deny optional ones if you do not use those features.
2. Use a firewall (for example NetGuard, RethinkDNS or AFWall+) to block internet access for a fully offline setup.
3. Rhythm uses Scoped Storage on Android 11+, requesting audio media access rather than all-files access.
4. Keep backups encrypted with a passphrase when storing them outside your device.

---

## FAQ

### Why does Rhythm need internet access?
Only for optional features: online lyrics, artwork/metadata lookup, updates, scrobbling, Discord presence and Go Mode servers. Playback of local files works fully offline.

### Can I use Rhythm without granting notifications?
Yes, but playback controls will not appear in the notification shade.

### Does Rhythm access my photos?
No. Rhythm does not request photo or video permissions. Custom artwork selection uses the Android Photo Picker.

### Why Bluetooth permissions?
To detect connected Bluetooth headphones/speakers and auto-resume playback on reconnect.

### Is my listening data sent anywhere?
Not by default. Rhythm stores statistics locally. Data leaves the device only when you enable online lyrics, artwork lookup, scrobbling, Discord presence or a streaming server.

### Can I audit the code?
Yes. Rhythm is fully open source: [GitHub Repository](https://github.com/cromaguy/Rhythm).

---

## Related Documentation

- [Installation Guide](https://github.com/cromaguy/Rhythm/wiki/Installation-Guide)
- [Getting Started](https://github.com/cromaguy/Rhythm/wiki/Getting-Started)
- [Troubleshooting](https://github.com/cromaguy/Rhythm/wiki/Troubleshooting)
- [Security Policy](https://github.com/cromaguy/Rhythm/blob/main/docs/SECURITY.md)

---

**Still have questions?** Ask in our [Telegram Community](https://t.me/RhythmSupport) or [Discord Server](https://discord.gg/XjPyUYPQYc).
