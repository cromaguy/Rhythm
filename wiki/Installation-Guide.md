# Installation Guide

This guide covers the ways to download and install Rhythm Music Player on your Android device. The current stable release is **5.7.521.1434** (December 9, 2026).

## System Requirements

- **Android Version:** 8.0+ (API 26)
- **RAM:** 2 GB minimum (4 GB recommended)
- **Storage:** about 50 MB for the app plus space for your music library and media cache
- **Permissions:** Audio/storage access for music playback

---

## Installation Methods

### Method 1: Google Play (Open Testing)

Rhythm is available on Google Play through open testing.

1. Open the **Download** page on the [Rhythm website](https://rhythmweb.vercel.app/download) and select the Google Play open testing link, or open the Play Store listing directly.
2. Opt in to the open test with your Google account.
3. Install **Rhythm** from Google Play.

- **Package name:** `chromahub.rhythm.play`
- Updates arrive through the Play Store once installed.

> **Note:** The Play build uses its own package name and signing key. It cannot be installed over an APK from GitHub or F-Droid; uninstall one before switching.

---

### Method 2: F-Droid (Recommended for FOSS users)

[F-Droid](https://f-droid.org/) is the official app store for free and open-source Android apps.

1. **Install F-Droid**
   - Download from [f-droid.org](https://f-droid.org/)
   - Enable "Install unknown apps" for F-Droid if needed

2. **Install Rhythm**
   - Open F-Droid and search for "Rhythm", or visit the [package page](https://f-droid.org/packages/chromahub.rhythm.app)
   - Tap "Install"
   - Updates will be automatic

F-Droid builds use the `fdroid` flavor: every feature flag is enabled, automatic update checks are off by default, and Discord Rich Presence is not included. See [Build Variants](../docs/BUILD_VARIANTS.md).

> **Best for:** Users who prefer official FOSS app stores with automatic updates

---

### Method 3: Direct APK from GitHub Releases

1. **Download APK**
   - Visit the [Releases page](https://github.com/cromaguy/Rhythm/releases/latest)
   - Download the latest release APK for your device ABI (`arm64-v8a` for most modern phones, `armeabi-v7a` for older 32-bit devices, `x86_64`/`x86` for emulators and some tablets) or the universal APK

2. **Enable Unknown Sources**
   - Go to **Settings → Security → Install unknown apps**
   - Select your browser or file manager
   - Enable "Allow from this source"

3. **Install APK**
   - Open the downloaded APK file
   - Tap "Install" and wait for completion
   - Tap "Open" to launch Rhythm

GitHub builds use the `github` flavor and include the in-app GitHub updater and Discord Rich Presence, with update checks enabled by default.

> **Security Note:** GitHub APKs are signed with the project's official release keystore (`chromahub.rhythm.app`). Verify the signature with Android's package manager if you want to be sure.

---

### Method 4: Obtainium (Auto-Updates)

[Obtainium](https://github.com/ImranR98/Obtainium) is a universal app manager that provides automatic updates directly from GitHub.

1. **Install Obtainium**
   - Download from [F-Droid](https://f-droid.org/packages/dev.imranr.obtainium.fdroid/) or [GitHub](https://github.com/ImranR98/Obtainium/releases)

2. **Add Rhythm**
   - Open Obtainium
   - Tap the "+" button
   - Enter: `https://github.com/cromaguy/Rhythm/`
   - Or use this [direct link](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/cromaguy/Rhythm/)

3. **Install and Update**
   - Tap "Install" to download and install
   - Obtainium will notify you of future updates automatically

> **Best for:** Users who want seamless GitHub integration and automatic updates

---

### Method 5: F-Droid (IzzyOnDroid)

[IzzyOnDroid](https://apt.izzysoft.de/) is a trusted F-Droid repository for open-source apps.

1. **Setup F-Droid**
   - Install [F-Droid](https://f-droid.org/) if you don't have it
   - Open F-Droid → Settings → Repositories

2. **Add IzzyOnDroid Repository**
   - Tap "+" to add a new repository
   - Enter: `https://apt.izzysoft.de/fdroid/repo`
   - Enable the repository

3. **Install Rhythm**
   - Search for "Rhythm" in F-Droid or open the [IzzyOnDroid page](https://apt.izzysoft.de/fdroid/index/apk/chromahub.rhythm.app)
   - Tap "Install"
   - Updates will be automatic through F-Droid

> **Best for:** Privacy-conscious users who prefer FOSS app stores

---

### Method 6: OpenAPK

1. Visit the [OpenAPK Rhythm page](https://www.openapk.net/rhythm/chromahub.rhythm.app/)
2. Download the latest version
3. Install the APK file

---

## First Launch

After installation:

1. **Complete Onboarding**
   - Pick the setup depth: **Express** (essentials only), **Guided** (only what is still unset) or **Complete** (every topic and extra)
   - Choose Local or Go Mode, set up Rhythm Guard, permissions, personalization, theming, gestures, widgets and integrations as your path allows
   - You can replay the setup tour any time from Settings → Updates & Info → About → Replay Setup Tour

2. **Grant Permissions**
   - Audio/storage access for music scanning and playback
   - Notifications for playback controls
   - Optional: Bluetooth for wireless devices, local network for Go Mode server discovery

3. **Allow Initial Media Scan**
   - Rhythm runs a quick scan of your library; run a full scan on demand from Settings → Library & Media → Media Scan

4. **Start Listening**
   - Browse your library, create playlists and explore the player

---

## Updating Rhythm

### Google Play
- Open testing updates arrive through the Play Store

### F-Droid and IzzyOnDroid
- Automatic updates through the F-Droid app once the release is published there

### Obtainium
- Automatic notifications for new releases with one-tap installation

### GitHub Releases / In-App Updater
- GitHub flavor: Settings → Updates & Info checks GitHub Releases and can download and install new APKs

### Manual Updates
1. Download the new APK from [Releases](https://github.com/cromaguy/Rhythm/releases)
2. Install over the existing app (data is preserved)
3. No need to uninstall first as long as the signature and package match

---

## Installation Troubleshooting

### "App not installed" Error
- **Cause:** Signature or package mismatch, or a corrupted download
- **Solution:** If switching between Google Play, F-Droid and GitHub builds, uninstall the old version first and install fresh. Re-download the APK if the file is truncated.

### "Installation blocked" Error
- **Cause:** Unknown sources not enabled
- **Solution:** Enable "Install unknown apps" for your file manager or browser

### "Parsing error"
- **Cause:** Incomplete download or wrong architecture
- **Solution:** Re-download the APK and choose the correct ABI or the universal APK

### Update Won't Install
- **Cause:** Signature mismatch from mixing sources
- **Solution:** Stick to one installation method (Google Play, GitHub, F-Droid, IzzyOnDroid or Obtainium)

---

## Security Notes

- All builds are signed with the project's official keystore (or the Play signing key for Play releases)
- Google Play builds use package `chromahub.rhythm.play`; APK builds from GitHub, F-Droid and IzzyOnDroid use `chromahub.rhythm.app`
- F-Droid builds are built from source by F-Droid and verified; GitHub APKs come directly from the developer's release pipeline
- Never install Rhythm from unofficial sources
- Check the package names: `chromahub.rhythm.app` for APKs, `chromahub.rhythm.play` for Google Play

---

**Need help?** Join our [Telegram Community](https://t.me/RhythmSupport) or [open an issue](https://github.com/cromaguy/Rhythm/issues).
