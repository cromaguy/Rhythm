# Troubleshooting Guide

This guide covers common issues and solutions for Rhythm Music Player.

## Quick Diagnostics

Before diving into specific issues, try these general fixes:

1. **Restart the app**: Close completely and reopen
2. **Check permissions**: Settings → Apps → Rhythm → Permissions
3. **Update app**: Ensure you're on the latest version
4. **Clear cache**: Settings → Apps → Rhythm → Storage → Clear cache
5. **Rescan media**: Rhythm Settings → Library & Media → Media Scan

---

## Permission Issues

### Music Library Not Loading

**Symptoms:**
- Empty library after scanning
- "No songs found" message
- Can't play any music

**Solutions:**
1. **Grant storage permission manually:**
   - Android Settings → Apps → Rhythm → Permissions
   - Enable "Files and media" or "Storage"
   - Restart Rhythm

2. **Check audio media permission (Android 13+):**
   - Rhythm requests audio-only media access (`READ_MEDIA_AUDIO`)
   - Re-grant music and audio permission if it was denied

3. **Verify music location:**
   - Ensure music is in standard locations (`/Music`, `/Download`)
   - Check if folders are blacklisted in Rhythm settings

4. **Re-scan media:**
   - Rhythm → Settings → Library & Media → Media Scan
   - Rhythm runs a **quick scan** by default
   - Run a **full scan** on demand to pick up every change, and check that the folder or format is not filtered under Allowed Formats or blacklist/whitelist

### Go Mode Cannot Find or Connect to a Server

**Symptoms:**
- Nearby server discovery finds nothing
- Connection to a LAN Subsonic/Navidrome/Jellyfin server fails

**Solutions:**
1. **Local network permission (Android 17+):** Allow local network access when Rhythm prompts, or enable it in Settings → Apps → Rhythm → Permissions
2. **Wi-Fi network:** Ensure the phone and server are on the same network and the router does not isolate clients
3. **Server URL and credentials:** Re-check the address, port and account details in Go Mode setup
4. **Enter the address manually:** If multicast discovery is blocked, enter the server URL by hand

### Notification Controls Not Working

**Symptoms:**
- No playback controls in notification
- Notification doesn't appear

**Solutions:**
1. **Grant notification permission:**
   - Settings → Apps → Rhythm → Permissions
   - Enable "Notifications"

2. **Check notification settings:**
   - Ensure notifications aren't blocked
   - Check Do Not Disturb settings

3. **Restart foreground service:**
   - Stop playback completely
   - Close app
   - Reopen and start playing

---

## Playback Problems

### Music Won't Play

**Symptoms:**
- Song appears to load but no audio
- Playback immediately stops
- Error message appears

**Solutions:**
1. **Check audio format:**
   - See [Audio Formats Guide](https://github.com/cromaguy/Rhythm/wiki/Audio-Formats)
   - Unsupported formats won't play
   - Convert to FLAC or MP3

2. **Verify file integrity:**
   - Try playing in another app (VLC)
   - Re-download if corrupted

3. **Check audio output:**
   - Ensure volume isn't muted
   - Try different output device
   - Disconnect/reconnect Bluetooth

4. **Clear audio cache:**
   - Settings → Apps → Rhythm → Storage
   - Clear cache (not data)

### Audio Stuttering/Glitches

**Symptoms:**
- Crackling or popping sounds
- Intermittent pauses
- Audio cuts out

**Solutions:**
1. **Reduce background processes:**
   - Close other apps
   - Disable battery optimization for Rhythm

2. **Check storage space:**
   - Ensure sufficient free space (500MB+)
   - Clear cache if needed

3. **Disable audio effects temporarily:**
   - Turn off the equalizer, Bass Boost and Spatial Audio
   - Disable ViPER4Android or its heavier effects such as Convolver, Multiband Compressor and Dynamic System
   - If Bit-Perfect output is enabled, note that effects are bypassed automatically while it is active

4. **Try different audio buffer:**
   - Some devices need larger buffers
   - Check device manufacturer settings

### Gapless Playback Not Working

**Symptoms:**
- Brief silence between tracks
- Album tracks don't flow seamlessly

**Solutions:**
1. **Check format compatibility:**
   - Gapless works best with FLAC, MP3, AAC
   - Some formats don't support gapless

2. **Verify album metadata:**
   - Ensure tracks are tagged as same album
   - Check track numbers are sequential

3. **Update ExoPlayer:**
   - Update to latest Rhythm version
   - ExoPlayer improvements in newer releases

---

## Metadata & Artwork Issues

### Album Art Not Showing

**Symptoms:**
- Generic placeholder instead of album art
- Some albums show art, others don't

**Solutions:**
1. **Check embedded artwork:**
   - Use MP3Tag or similar to verify art is embedded
   - Embed artwork if missing

2. **Enable online artwork:**
   - Rhythm → Settings → Notifications & Services → API Management
   - Enable the artwork/metadata providers you want (Deezer, YouTube Music, Spotify metadata search)
   - Spotify and YouTube Music are used for metadata and artwork lookup only; Rhythm does not stream from them

3. **Clear image cache:**
   - Settings → Apps → Rhythm → Storage → Clear cache
   - Rescan media library

4. **Check file permissions:**
   - Ensure Rhythm has audio access permission granted
   - Rescan media library in Settings

### Incorrect Metadata

**Symptoms:**
- Wrong song title, artist, or album
- Missing information
- Can't edit metadata

**Solutions:**
1. **Edit metadata in Rhythm:**
   - Long-press song → Song info → Edit
   - Update title, artist, album, etc.
   - Requires storage write permission

2. **Use desktop metadata editor:**
   - **Windows/Mac:** [Mp3tag](https://www.mp3tag.de/)
   - **Cross-platform:** [MusicBrainz Picard](https://picard.musicbrainz.org/)
   - Re-scan library after editing

3. **Check file encoding:**
   - Ensure UTF-8 encoding for tags
   - Special characters may cause issues

4. **Batch edit:**
   - Use MusicBrainz Picard for auto-tagging
   - Match files to online database

### Can't Edit Metadata

**Symptoms:**
- Edit option greyed out
- Changes don't save
- "Permission denied" error

**Solutions:**
1. **Grant write permission:**
   - Android Settings → Apps → Rhythm → Permissions
   - Ensure storage write access granted

2. **Check file location:**
   - Files on SD card may require special permissions
   - Try moving to internal storage

3. **Verify file permissions:**
   - Some files may be read-only
   - Check file properties in file manager

---

## Lyrics Issues

### Lyrics Not Loading

**Symptoms:**
- "No lyrics found" message
- Lyrics screen is blank

**Solutions:**
1. **Enable lyrics sources:**
   - Rhythm → Settings → Audio & Effects → Lyrics
   - Enable the online providers you want: LRCLib (line-by-line), Better Lyrics and Lyrically (word-by-word)
   - Embedded and local sidecar lyrics (`.lrc`, `.ttml`) can also be enabled

2. **Check source priority:**
   - Set the priority to API first, Embedded first or Local first depending on where your lyrics live

3. **Check internet connection:**
   - Online providers require internet
   - Verify the connection is active

4. **Check embedded lyrics:**
   - Use MP3Tag to verify lyrics are embedded (LRC, TTML/ELRC, Vorbis comments or MP4 atoms)
   - For local lyrics, place a matching `.lrc` or `.ttml` file next to the track

5. **Auto Word Sync:**
   - Word-by-word alignment from line timing is off by default. Enable Auto Word Sync in lyrics settings if line-synced lyrics should highlight word by word

### Lyrics Out of Sync

**Symptoms:**
- Lyrics appear too early/late
- Highlighting doesn't match audio

**Solutions:**
1. **Adjust sync offset:**
   - Tap the lyrics in the player to open the immersive lyric view
   - Use the Sync minus and plus buttons to nudge the timing in 0.5-second steps
   - Use Reset Offset to return the timing to zero
   - For finer adjustment, open the lyrics editor and use its offset controls

2. **Try different source:**
   - Change the source priority or enable another provider
   - Some sources have better timing; word-by-word providers (Better Lyrics, Lyrically) carry word timing while LRCLib is line-by-line

3. **Edit .lrc file:**
   - Use LRC editor to fix timestamps
   - Save corrected version

---

## Update & Installation Issues

### Update Won't Install

**Symptoms:**
- "App not installed" error
- Installation blocked
- "Package conflicts" error

**Solutions:**
1. **Check signature match:**
   - Updates from different sources have different signatures
   - Uninstall and clean install if switching sources

2. **Enable unknown sources:**
   - Settings → Security → Install unknown apps
   - Enable for your browser/file manager

3. **Clear download cache:**
   - Delete old APK files
   - Re-download update

4. **Sufficient storage:**
   - Ensure 100MB+ free space
   - Clear unnecessary files

### Auto-Update Not Working

**Symptoms:**
- No update notifications
- Update check fails

**Solutions:**
1. **Check your distribution channel:**
   - **Google Play open testing:** updates arrive through the Play Store
   - **F-Droid and IzzyOnDroid:** updates arrive through the F-Droid app
   - **GitHub flavor (GitHub Releases, Obtainium, IzzyOnDroid builds if github-based):** in-app updater checks GitHub Releases. Automatic update checks are off by default in the F-Droid flavor, so enable them under Settings → Updates & Info → Updates if you use that build

2. **Verify internet access:**
   - GitHub access is required for the in-app updater
   - Check firewall/VPN settings

3. **Manual check:**
   - Settings → Updates & Info → About → Check for Updates
   - Download the new APK from GitHub Releases if needed

---

## Widget Issues

### Widget Not Updating

**Symptoms:**
- Widget shows old song
- Play/pause button doesn't work
- Widget appears frozen

**Solutions:**
1. **Restart widget:**
   - Remove widget from home screen
   - Re-add widget

2. **Check battery optimization:**
   - Settings → Apps → Rhythm → Battery
   - Set to "Unrestricted" or "Not optimized"

3. **Verify widget permissions:**
   - Widget requires notification access
   - Grant in app permissions

4. **Update WorkManager:**
   - Update to latest Rhythm version
   - Widget updates improved in recent releases

### Widget Shows Wrong Size

**Symptoms:**
- Widget appears stretched or cropped
- Controls cut off

**Solutions:**
1. **Resize widget:**
   - Long-press widget → Resize handles
   - Drag to correct size

2. **Try different layout:**
   - Remove and re-add the widget
   - Choose a size the widget supports (1x1, 2x1, 1x2 vertical, 2x2, 3x2, 4x2, 3x3, 4x3 or 5x4)
   - Long-press the widget to resize or open its settings

3. **Launcher compatibility:**
   - Some launchers have widget sizing issues
   - Try a different launcher

---

## Bluetooth & Audio Output

### Auto-Play on Bluetooth Connect Not Working

**Symptoms:**
- Music doesn't resume when connecting Bluetooth
- No auto-play behavior

**Solutions:**
1. **Enable auto-resume:**
   - Rhythm → Settings → Queue & Playback → Playback
   - Enable "Resume on Device Reconnect"

2. **Grant Bluetooth permission:**
   - Settings → Apps → Rhythm → Permissions
   - Enable Bluetooth access

3. **Check device pairing:**
   - Ensure Bluetooth device is properly paired
   - Reconnect if needed

### Audio Routing Issues

**Symptoms:**
- Sound plays from wrong speaker
- Can't switch to Bluetooth
- Audio output stuck

**Solutions:**
1. **Select output via the system volume panel:**
   - Open the Android volume panel and tap the output icon
   - Choose the Bluetooth device

2. **Restart Bluetooth:**
   - Turn Bluetooth off and on
   - Reconnect device

3. **Clear audio cache:**
   - Restart Rhythm
   - Disconnect all Bluetooth devices
   - Reconnect desired device

### USB DAC Support & Bit-Perfect Output

**Symptoms:**
- USB DAC is connected but no Android USB permission dialog appears
- Bit-Perfect option is missing or effects seem disabled
- DSD or hi-res files are not playing at full quality

**Explanation & Verification:**
1. **USB DAC detection:** Rhythm's `UsbDacDescriptorProber` detects UAC1/UAC2 USB DACs connected to the device, and `UsbBitPerfectPolicy` decides whether bit-perfect routing is available. Open Settings → Advanced → Experimental Features → **Audio Output Routing** and select **Bit-Perfect (Direct DAC)** (or the system/default routing option) for the connected DAC.
2. **Native routing, no popup:** Rhythm routes audio to USB DACs through Android's standard audio path and the Android 14+ `setPreferredMixerAttributes` API with `MIXER_BEHAVIOR_BIT_PERFECT`. Because this relies on official system APIs rather than a custom user-space USB driver, no USB permission popup is expected.
3. **Effects are bypassed in Bit-Perfect:** While bit-perfect output is active, equalizer/ViPER effects that would alter the bitstream are temporarily bypassed. Switch to a normal routing mode if you want DSP effects on the USB output.
4. **Verify playback:** Check your DAC's hardware sample-rate LED or indicator, and confirm the track format in Track Details.
5. **DSD:** Rhythm's native DSD path converts DSF and DSDIFF to Float32 PCM up to DSD512; actual rate depends on the DAC and the Android device's USB audio support.

---

## Backup & Restore

### Backup Fails

**Symptoms:**
- "Backup failed" error
- No backup file created

**Solutions:**
1. **Check at least one section is selected:**
   - In Backup & Restore, choose General settings, Library data or Stats & Rhythm Guard (all are on by default)

2. **Check storage access:**
   - Verify the destination folder exists and is writable
   - When saving a `.rhythm` archive or JSON backup through the system file picker, pick a folder you can write to

3. **Sufficient storage:**
   - Ensure adequate free space; backups contain settings, playlists and optionally stats

4. **Try a different location:**
   - Use internal storage instead of SD card
   - Some folders may have restrictions

### Restore Doesn't Work

**Symptoms:**
- Playlists don't appear after restore
- Settings not restored
- "Invalid backup file" error

**Solutions:**
1. **Verify backup file:**
   - Ensure the `.rhythm` archive or JSON file is intact; `.rhythm` archives include `manifest.json` with a SHA-256 payload digest that Rhythm checks
   - Check file size is reasonable

2. **Passphrase:**
   - Encrypted `.rhythm` archives use PBKDF2-HMAC-SHA256 (210,000 iterations) key derivation with AES-256-GCM
   - Enter the exact passphrase used when the backup was created

3. **Sections selected:**
   - Check that the sections you want (General settings, Library data, Stats & Rhythm Guard) were included in the backup

4. **Restart after restore:**
   - Rhythm asks you to restart the app to apply all restored changes

5. **Manual fallback:**
   - Export playlists as JSON, M3U, M3U8, PLS or XSPF files
   - Import them one by one

---

## Advanced Troubleshooting

### Complete App Reset

If nothing else works:

1. **Backup important data:**
   - Open Rhythm → Settings → Data & Storage → Backup & Restore
   - Create an encrypted `.rhythm` backup or JSON backup with all sections enabled
   - Optionally export all playlists as well

2. **Clear app data:**
   - Settings → Apps → Rhythm → Storage
   - Clear cache → Clear data

3. **Reinstall app:**
   - Uninstall Rhythm completely
   - Download a fresh build from Google Play, GitHub Releases or F-Droid
   - Install and set up again, then restore your backup

**Warning:** This erases all app data, playlists, and settings!

### Logcat Debug (Advanced)

For developers or persistent issues:

```bash
# Capture Rhythm logs
adb logcat | grep "chromahub.rhythm"

# Save to file
adb logcat -d > rhythm_log.txt

# Filter for errors only
adb logcat *:E | grep "chromahub.rhythm"
```

Share logs in [GitHub Issues](https://github.com/cromaguy/Rhythm/issues) for debugging.

---

## Still Need Help?

### Community Support
- **[Telegram Group](https://t.me/RhythmSupport)**: Live community help
- **[Discord Server](https://discord.gg/XjPyUYPQYc)**: Community chat
- **[GitHub Discussions](https://github.com/cromaguy/Rhythm/discussions)**: Q&A forum

### Bug Reports
- **[GitHub Issues](https://github.com/cromaguy/Rhythm/issues)**: Report bugs

### Include This Information
When asking for help, provide:
- Android version (e.g., Android 14)
- Device model (e.g., Pixel 7)
- Rhythm version (Settings → Updates & Info → About)
- Detailed description of issue
- Steps to reproduce
- Screenshots/logs if possible

---

**Pro tip:** Check [FAQ](https://github.com/cromaguy/Rhythm/wiki/FAQ) for quick answers to common questions!
