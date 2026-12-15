# Rhythm Home Screen Widgets

Complete guide to setting up and customizing Rhythm's home screen widgets and Quick Settings tile.

---

## Widget Types

Rhythm offers **four Glance widgets** plus a **Quick Settings tile**:

### 1. Rhythm Music Widget
- **Purpose**: See what's playing and control music from the home screen
- **Features**: Album art, title, artist, play/pause and skip controls
- **Tap**: Opens the app

### 2. Cookie Widget
- **Purpose**: Expressive 12-sided cookie-shaped music widget
- **Bottom corners**: Configurable actions: skip, shuffle, repeat, favorite, or hide them
- **Sizes**: 2×2 and wider resized layouts

### 3. Rhythm Stats Widget
- **Purpose**: Listening statistics on the home screen
- **Customization**: Choose the time range and bottom badge it shows

### 4. Lyrics Widget
- **Purpose**: Display lyrics for the currently playing track
- **Layouts**: 3×2 and 4×3 previews
- **Updates**: Synced with playback

### Quick Settings Tile
- **Service**: `RhythmTileService`
- **Features**: Play/pause control and current track title in the Quick Settings shade

### Technology
- Built with **Jetpack Glance**
- Material 3 design with dynamic theming
- Adaptive responsive layouts
- Requirements: Android 8.0+ (API 26)

---

## Available Layouts

Rhythm's widget previews cover:

| Layout | Label |
| :--- | :--- |
| 1×1 | Compact |
| 2×1 | Horizontal Strip |
| 1×2 | Vertical |
| 2×2 | Small |
| 3×2 | Medium |
| 4×2 | Large |
| 3×3 | Extra Large |
| 4×3 | Extra Large Plus |
| 5×4 | Huge |

Lyrics previews include 3×2 and 4×3; the Cookie widget includes 2×2 and wide resized variants. Resize a placed widget to the size that fits your home screen and the layout adapts.

---

## Adding a Widget

### Android 12+
1. **Long-press** on an empty area of the home screen
2. Tap **Widgets**
3. Scroll to the **Rhythm** widgets
4. Choose Music, Cookie, Stats or Lyrics
5. **Drag** the widget to the home screen
6. **Resize** using the corner handles

### Android 8 to 11
1. **Long-press** on an empty home screen area
2. Tap **Widgets**
3. Find **Rhythm** in the widget list
4. **Long-press and drag** the widget to the home screen
5. **Resize** using the corner or edge handles

### Quick Settings Tile
1. Open the Quick Settings panel
2. Tap the edit (pencil) button
3. Drag **Rhythm** from the available tiles into your active tiles
4. Tap the tile to play or pause; it shows the current track when active

---

## Widget Customization

### General Widget Settings
Open **Settings → Home & Widgets → Widget Settings** in Rhythm, or **long-press a placed widget** on the home screen to resize it or open its settings.

#### Corner Radius
- Applies to Glance widgets
- Adjustable to match your home screen style

#### Transparency
- Controls widget background opacity
- Adapts to your wallpaper

#### Album Art and Metadata
- Show or hide album artwork
- Show or hide song title, artist and album information

### Widget-Specific Tips
- **Music widget**: Tap the widget to open the app; the buttons control playback
- **Cookie widget**: Pick what the cookie's bottom corners do: skip, shuffle, repeat, favorite, or hide them
- **Stats widget**: Choose the time range and bottom badge shown
- **Lyrics widget**: Displays synced lyrics for the current track

### Auto-Update Behavior
Widgets update when:
- The track changes
- Playback state changes (play/pause)
- Metadata or artwork changes
- Periodic WorkManager refresh runs

---

## Widget Controls

### Available Actions
- **Play/Pause**: Toggle playback
- **Skip Next / Previous**: Change tracks
- **Tap Widget**: Open Rhythm
- **Cookie corners**: Skip, shuffle, repeat or favorite (configurable)
- **Quick Settings tile**: Play/pause and current track

### Limitations
- No seek bar (widget size constraints)
- No volume control (use system or in-app controls)
- No queue management (open the app)

---

## Troubleshooting

### Widget Not Updating
**Solutions:**
1. Set battery usage to **Unrestricted**: Settings → Apps → Rhythm → Battery
2. Grant notification permission: Settings → Apps → Rhythm → Permissions → Notifications
3. Remove and re-add the widget
4. Open Rhythm once and start playback, then return home
5. Update Rhythm to the latest version

### Widget Shows "Loading" or Blank
**Possible causes:**
- The app was force-stopped
- Permissions were revoked
- Widget cache needs a refresh

**Solutions:**
1. Open Rhythm and play a song
2. Return home without force-stopping the app
3. Re-add the widget if it stays blank

### Widget Controls Not Working
- Ensure notification permission is granted
- Verify the app is not force-stopped
- Restart the device if the issue persists

### Widget Appears Stretched or Cropped
- Some launchers have widget sizing quirks
- Try a different widget size or the stock launcher
- Report launcher-specific issues on GitHub

---

## Best Practices

### Optimal Sizes
- **Phone Portrait**: 3×2 Medium or 4×2 Large
- **Phone Landscape**: 4×2 Large
- **Tablet**: 3×3 Extra Large or 4×3 Extra Large Plus
- **Foldable (Closed)**: 2×2 Small or 3×2 Medium
- **Foldable (Open)**: 4×3 or 5×4

### Battery
- Widgets update on playback events and scheduled WorkManager refresh
- No polling loop; updates happen only when needed
- Keep battery optimization unrestricted if updates are delayed

### Home Screen Tips
1. **Placement**: Put the widget where you glance most often
2. **Size**: Match the widget to your usage (controls vs. artwork)
3. **Theme**: Glance widgets adapt to Material You colors and Rhythm Themes
4. **Wallpaper**: Adjust transparency to complement your wallpaper
5. **Density**: Avoid overcrowding the home screen with multiple large widgets

---

## Feature Summary

| Feature | Rhythm Widgets |
| :--- | :--- |
| **Framework** | Jetpack Glance |
| **Widgets** | Music, Cookie, Stats, Lyrics |
| **Quick Settings Tile** | Yes (`RhythmTileService`) |
| **Material 3 Design** | Yes |
| **Dynamic Theming** | Yes |
| **Customizable Corners** | Yes |
| **Transparency Control** | Yes |
| **Album Art** | Yes |
| **Sizes** | Adaptive responsive layouts |

---

## Related Documentation

- [Getting Started](https://github.com/cromaguy/Rhythm/wiki/Getting-Started)
- [Features Overview](https://github.com/cromaguy/Rhythm/wiki/Features)
- [Troubleshooting](https://github.com/cromaguy/Rhythm/wiki/Troubleshooting)

---

**Need help?** Join our [Telegram Community](https://t.me/RhythmSupport) or [Discord Server](https://discord.gg/XjPyUYPQYc)!
