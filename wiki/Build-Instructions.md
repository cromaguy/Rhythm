# Rhythm Build Instructions

Complete guide to building Rhythm from source code. Whether you're contributing, customizing, or just curious, this guide gets you started.

---

## Prerequisites

### Required Software

#### 1. **Android Studio**
- **Version**: Latest stable release
- **Download**: [Android Studio](https://developer.android.com/studio)
- **Components**: Android SDK, SDK Tools, Platform Tools, NDK (Side by side), CMake

#### 2. **Java Development Kit (JDK)**
- **Version**: JDK 21 or newer (required for Gradle 9.9.3 and AGP 9.5.3)
- **Project bytecode target**: Java 17
- **Download**: [Oracle JDK 21](https://www.oracle.com/java/technologies/downloads/#java21) or [OpenJDK 21](https://adoptium.net/temurin/releases/?version=21)

#### 3. **Git**
- **Version**: 2.30 or newer
- **Download**: [Git](https://git-scm.com/downloads)

### Toolchain Versions

| Tool | Version |
| :--- | :--- |
| Gradle Wrapper | 9.9.3 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.5.0 |
| KSP | 2.3.6 |
| Compose BOM | 2026.12.00 |
| Media3 | 1.11.1 |
| JDK for Gradle | 21+ |
| Java/Kotlin bytecode target | 17 |
| compileSdk | API 37, minor API level 2 |
| minSdk | 26 (Android 8.0) |
| targetSdk | 37 (Android 17) |
| NDK (for `:native-audio`) | 28.2.13676358 (or a compatible side-by-side NDK) |
| CMake (for `:native-audio`) | 3.22.1 |

### System Requirements

**Minimum:**
- **RAM**: 8 GB
- **Storage**: 10 GB free space
- **OS**: Windows 10/11, macOS, or Linux

**Recommended:**
- **RAM**: 16 GB
- **Storage**: 20 GB free space (SSD recommended)
- **CPU**: Multi-core processor

---

## Quick Start

### 1. Clone the Repository

```bash
git clone https://github.com/cromaguy/Rhythm.git
cd Rhythm
```

### 2. Open in Android Studio

1. Launch **Android Studio**
2. Select **Open an Existing Project**
3. Navigate to the cloned `Rhythm` folder
4. Click **OK**

### 3. Sync Gradle

Android Studio will prompt to sync Gradle. If not:

1. Click **File → Sync Project with Gradle Files**
2. Wait for dependencies and the SDK components to download (first sync takes several minutes)

### 4. Run the App

1. Connect an Android device (Android 8.0+) via USB **or** create an emulator
2. Enable **Developer Options** and **USB Debugging** on your device
3. Click the **Run** button in Android Studio
4. Select your device/emulator
5. Wait for the build to complete

---

## Detailed Setup

### Step 1: Configure JDK in Android Studio

Ensure the correct JDK version (21+):

1. **File → Project Structure → SDK Location**
2. Under **JDK Location**, verify JDK 21 or newer is selected
3. If not, click **Download JDK** and select version 21

### Step 2: Configure Android SDK

Required SDK components in **Tools → SDK Manager**:

1. **SDK Platforms** tab:
   - Android API 37 (compileSdk; the project uses `release(37) { minorApiLevel = 2 }`)
   - Android 8.0 (API 26) platform if testing older devices
2. **SDK Tools** tab:
   - **Android SDK Build-Tools**: install the latest version required by AGP 9.5.3 (for example 36.0.0; accept Android Studio's prompt to install the exact revision AGP requests)
   - Android SDK Platform-Tools
   - Android SDK Command-line Tools
   - NDK (Side by side) 28.2.13676358 for the `:native-audio` C++ module
   - CMake 3.22.1
3. Click **Apply** and wait for downloads.

### Step 3: Configure Gradle Properties

`local.properties` is created automatically with `sdk.dir`. The project's `gradle.properties` already sets:

```properties
org.gradle.jvmargs=-Xmx8192m
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
```

You can raise `-Xmx` if your machine has more RAM, or lower it if memory is tight.

### Step 4: Verify Build Configuration

Check `app/build.gradle.kts`:

```kotlin
android {
    namespace = "chromahub.rhythm.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "chromahub.rhythm.app"
        minSdk = 26          // Android 8.0
        targetSdk = 37       // Android 17
        versionCode = 575211434
        versionName = "5.7.521.1434"
        buildConfigField("String", "RELEASE_DATE", "\"2026-12-09\"")
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
```

Additional configuration in the app module:
- Two product flavors on the `distribution` dimension: **`fdroid`** (versionNameSuffix `-fdroid`) and **`github`** (versionNameSuffix `-gh`)
- Debug builds add `applicationIdSuffix ".debug"` and `versionNameSuffix "-debug"`, so debug builds can be installed alongside release builds
- ABI splits for `arm64-v8a`, `armeabi-v7a`, `x86_64` and `x86` plus a universal APK
- Output filename pattern: `Rhythm-${versionName}-${variant.name}${abiSuffix}.apk`
- Release builds enable R8 minification and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) and disable dependency info in APKs/bundles
- Lint fails builds on errors (`abortOnError = true`)
- `settings.gradle.kts` includes `:app`, `:native-audio` and `:macrobenchmark`

### Step 5: Build Variants

#### Debug Build (Development)

```bash
# Specific flavor (recommended)
./gradlew assembleFdroidDebug
./gradlew assembleGithubDebug
```

- **Output**: `app/build/outputs/apk/fdroid/debug/` or `app/build/outputs/apk/github/debug/`
- **File naming**: `Rhythm-{versionName}-{variant.name}{-abi}.apk` (for example `Rhythm-5.7.521.1434-debug-githubDebug-arm64-v8a.apk` style, with `-debug` coming from the versionName suffix)
- **Features**: debugging enabled, logs enabled, `.debug` application ID suffix
- **Signing**: debug keystore (auto-generated)

#### Release Build (Production)

```bash
# Specific flavor (recommended)
./gradlew assembleFdroidRelease
./gradlew assembleGithubRelease
```

- **Output**: `app/build/outputs/apk/fdroid/release/` or `app/build/outputs/apk/github/release/`
- **Features**: R8 minify and resource shrinking enabled
- **Signing**: release keystore from `.config/keystore.properties` if present, otherwise falls back to the debug keystore

Variant differences are documented in [Build Variants](../docs/BUILD_VARIANTS.md).

---

## Release Build Setup

### Generate Signing Key

```bash
keytool -genkey -v -keystore rhythm-release-key.jks \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -alias rhythm-key
```

**Important**: Store this keystore securely and remember the passwords.

### Configure Signing

Create `.config/keystore.properties` (do NOT commit this file):

```properties
store_file=../rhythm-release-key.jks
store_password=YourStorePassword
key_alias=rhythm-key
key_password=YourKeyPassword
```

`app/build.gradle.kts` reads these exact snake_case property names through a `getProperties()` helper:

```kotlin
val signingProperties = getProperties(".config/keystore.properties")
val releaseSigning = if (signingProperties != null) {
    signingConfigs.create("release") {
        keyAlias = signingProperties.property("key_alias")
        keyPassword = signingProperties.property("key_password")
        storePassword = signingProperties.property("store_password")
        storeFile = rootProject.file(signingProperties.property("store_file"))
    }
} else {
    signingConfigs.getByName("debug")
}

release {
    signingConfig = releaseSigning
    isMinifyEnabled = true
    isShrinkResources = true
    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
}
```

### Build Signed Release APK

```bash
./gradlew assembleGithubRelease
# or
./gradlew assembleFdroidRelease
```

Output goes to `app/build/outputs/apk/github/release/` or `app/build/outputs/apk/fdroid/release/` with the pattern `Rhythm-{versionName}-{variant.name}{-abi}.apk`.

### Reproducible Builds

When `CI=true` or `BUILD_REPRODUCIBLE=true` is set, release tasks disable build timestamps (build reports) for reproducible output. You can also override the release date with `overrideReleaseDate` if the build script provides it.

---

## Command Line Build

### Using Gradle Wrapper (Recommended)

**Windows:**
```cmd
.\gradlew.bat clean assembleGithubDebug
```

**macOS/Linux:**
```bash
./gradlew clean assembleGithubDebug
```

### Common Gradle Tasks

```bash
# Clean build artifacts
./gradlew clean

# Build debug APK (specific flavor)
./gradlew assembleGithubDebug
./gradlew assembleFdroidDebug

# Build release APK (specific flavor)
./gradlew assembleGithubRelease
./gradlew assembleFdroidRelease

# All flavors at once
./gradlew assembleDebug
./gradlew assembleRelease

# Run unit tests
./gradlew test

# Run lint checks
./gradlew lint

# Install debug APK on connected device
./gradlew installGithubDebug
./gradlew installFdroidDebug
```

---

## Building for Testing

### Enable Developer Options

1. **Settings → About Phone**
2. Tap **Build Number** 7 times
3. Enter PIN/password if prompted
4. **Developer Options** is now available

### USB Debugging

1. **Settings → Developer Options**
2. Enable **USB Debugging**
3. Connect the device via USB
4. Accept the authorization dialog on the device

### Verify Device Connection

```bash
adb devices
```

Expected output:
```
List of devices attached
ABC123456789    device
```

### Install APK Manually

```bash
# Install the built flavor/ABI APK
adb install app/build/outputs/apk/github/debug/Rhythm-*.apk
```

Or simply use `./gradlew installGithubDebug`.

---

## Build Optimization

### Speed Up Builds

The project already enables parallel builds, build cache and configuration cache in `gradle.properties`. You can adjust the heap in `gradle.properties` if needed:

```properties
org.gradle.jvmargs=-Xmx8192m
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
```

### Troubleshoot Slow Builds

```bash
# Profile build performance
./gradlew assembleDebug --profile

# Scan report: build/reports/profile/
```

---

## Common Build Errors

### Error 1: SDK Not Found

**Error:**
```
SDK location not found. Define location with sdk.dir in the local.properties file
```

**Solution:** Create `local.properties`:
```properties
sdk.dir=/path/to/Android/Sdk
```

### Error 2: JDK Version Mismatch

**Error:**
```
Unsupported class file major version ...
```

**Solution:** Ensure JDK 21 or newer is configured in Android Studio (File → Project Structure → SDK Location) and that `JAVA_HOME` points to a JDK 21+ installation if building from the command line.

### Error 3: Out of Memory

**Error:**
```
OutOfMemoryError: Java heap space
```

**Solution:** Increase heap size in `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx8192m
```

### Error 4: Dependencies Not Found

**Error:**
```
Could not resolve all dependencies
```

**Solution:**
1. Check the internet connection
2. Sync Gradle: **File → Sync Project with Gradle Files**
3. Invalidate caches: **File → Invalidate Caches / Restart**

### Error 5: Build Tools Version

**Error:**
```
Failed to find Build Tools revision ...
```

**Solution:** Install the latest Build-Tools required by AGP 9.5.3 through SDK Manager (for example 36.0.0), or let Android Studio install the exact revision requested in the error message.

### Error 6: NDK or CMake Not Configured (for `:native-audio`)

**Error:**
```
NDK not configured
```
or a CMake version error while configuring the native module.

**Solution:**
1. Open **SDK Manager → SDK Tools**
2. Install **NDK (Side by side)** (for example 28.2.13676358)
3. Install **CMake** 3.22.1
4. Sync Gradle again. The `:native-audio` module builds C++20 code for `arm64-v8a`, `armeabi-v7a` and `x86_64`.

### Error 7: Lint Failure on Release Build

**Cause:** `lint` is configured with `abortOnError = true`.

**Solution:** Fix the reported lint errors, or run `./gradlew lintGithubRelease` to inspect the report at `app/build/reports/lint-results*.html`.

---

## Build Outputs

### Debug APK
- **Path**: `app/build/outputs/apk/{flavor}/debug/`
- **File**: `Rhythm-{versionName}-{variant.name}{-abi}.apk`
- **Signing**: Debug keystore
- **Debuggable**: Yes
- **Optimized**: No

### Release APK
- **Path**: `app/build/outputs/apk/{flavor}/release/`
- **File**: `Rhythm-{versionName}-{variant.name}{-abi}.apk` (one per ABI plus a universal APK)
- **Signing**: Release keystore from `.config/keystore.properties`
- **Debuggable**: No
- **Optimized**: Yes (R8 minify and resource shrinking)

### Build Reports
- **Lint**: `app/build/reports/lint-results.html`
- **Test**: `app/build/reports/tests/`
- **Profile**: `build/reports/profile/`

---

## Verify Build Integrity

### Check APK Signature

```bash
keytool -printcert -jarfile app-release.apk
```

### Inspect APK Contents

```bash
unzip -l app-release.apk
```

### APK Analyzer (Android Studio)

1. **Build → Analyze APK**
2. Select the APK file
3. Review size, resources and DEX files

---

## CI/CD Build

The repository includes GitHub Actions workflows:
- `android.yml`: Android build and checks
- `nightly.yml`: nightly builds
- `release.yml`: signed release builds with reproducible build support
- `weblate-sync.yml`: translation sync

Minimal GitHub Actions example:

```yaml
name: Build APK

on:
  push:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Build with Gradle
        run: ./gradlew assembleGithubDebug

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: app-debug
          path: app/build/outputs/apk/github/debug/*.apk
```

---

## Clean Build

### Full Clean

```bash
./gradlew clean
rm -rf .gradle
rm -rf build
rm -rf app/build
```

### Invalidate Caches (Android Studio)

**File → Invalidate Caches → Check all options → Invalidate and Restart**

---

## Additional Resources

- [Android Studio User Guide](https://developer.android.com/studio/intro)
- [Configure Your Build](https://developer.android.com/studio/build)
- [Build Variants](https://developer.android.com/studio/build/build-variants)
- [Sign Your App](https://developer.android.com/studio/publish/app-signing)
- [Gradle Documentation](https://docs.gradle.org/)
- [Build Variants Documentation](../docs/BUILD_VARIANTS.md)

---

## Need Help?

- **Telegram**: [Rhythm Support](https://t.me/RhythmSupport)
- **Discord**: [Rhythm Community](https://discord.gg/XjPyUYPQYc)
- **GitHub Issues**: [Report Build Problems](https://github.com/cromaguy/Rhythm/issues)
- **Contributing Guide**: [https://github.com/cromaguy/Rhythm/wiki/Contributing](https://github.com/cromaguy/Rhythm/wiki/Contributing)

---

**Happy Building!** If you encounter issues not covered here, please [open an issue](https://github.com/cromaguy/Rhythm/issues) so we can improve this guide.
