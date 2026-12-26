# Epeius Environment & Development Setup

This guide covers the portable, cross-platform toolchain setup, build, test, and device debugging instructions for Epeius. For architecture boundaries, UI rules, and code conventions, see [AGENTS.md](AGENTS.md).

## 1. Prerequisites

| Component | Required / Baseline Version | Notes |
| --- | --- | --- |
| JDK | `21` (e.g. Eclipse Temurin 21) | Configure `JAVA_HOME` |
| Go | `1.27.5` (`go.mod` requires `1.24+`) | Configure `GOROOT` or ensure `go` is on `PATH` |
| Gradle | `9.9.4` | Provisioned automatically by `./gradlew` / `gradlew.bat` |
| AGP | `9.5.3` | Built-in Kotlin (do **not** apply `org.jetbrains.kotlin.android`) |
| Android Platform Tools | `platform-tools` | Provides `adb` |
| Android SDK Platform | `platforms;android-37.2` | `compileSdk` 37.2, required by Material 3 Expressive `material3:1.5.0` |
| Android Build-Tools | `build-tools;37.0.0` | SDK build tooling |
| Android NDK | `ndk;30.0.16248370` (r30) | Provides `aarch64-linux-android31-clang` for Go cgo cross-compilation |
| Target Device | Android 12+ (`minSdk = 31`, `targetSdk = 36`) | `arm64-v8a` ABI only |

## 2. Android SDK & Toolchain Configuration

### Install Android SDK Components

Using Android SDK Command-line Tools (`sdkmanager`):

```sh
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" "ndk;30.0.16248370"
```

### Configure `local.properties`

Create a `local.properties` file at the repository root (gitignored) pointing to your Android SDK directory:

```properties
sdk.dir=/path/to/Android/Sdk
```

On Windows, escape backslashes or use forward slashes (for example, `sdk.dir=D:/Android/Sdk`).

### Toolchain Discovery Order

Gradle and `:core:buildGoCore` (`core/build.gradle.kts`) resolve tools in the following order:

1. **Android SDK**: `sdk.dir` in `local.properties` → `ANDROID_HOME` → `ANDROID_SDK_ROOT`.
2. **Android NDK**: `ANDROID_NDK_HOME` → `ANDROID_NDK_ROOT` → `<sdk.dir>/ndk/30.0.16248370` (falling back to the highest versioned directory under `<sdk.dir>/ndk/`).
3. **Go**: `$GOROOT/bin/go` (`go.exe` on Windows) if `GOROOT` is set → `go` on `PATH`.
4. **JDK**: `JAVA_HOME` (JDK `21`).

### Network & Proxy (Optional)

In restricted network environments, configure standard tooling variables as needed:

- **HTTP/HTTPS**: `HTTP_PROXY` / `HTTPS_PROXY`
- **Go modules**: `GOPROXY`
- **Gradle**: system properties in `~/.gradle/gradle.properties` (`systemProp.http.proxyHost`, `systemProp.https.proxyHost`, etc.)

## 3. Building the Project

### Debug APK

- macOS / Linux:
  ```sh
  ./gradlew :app:assembleDebug
  ```
- Windows (Command Prompt / PowerShell):
  ```powershell
  .\gradlew.bat :app:assembleDebug
  ```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Native Go Core (`:core:buildGoCore`)

`:core:buildGoCore` runs automatically before `preBuild` and performs incremental cross-compilation without CMake:

- Working directory: `core/src/main/golang`
- Environment:
  - `GOOS=android`
  - `GOARCH=arm64`
  - `CGO_ENABLED=1`
  - `CC=<ndk>/toolchains/llvm/prebuilt/<host>/bin/aarch64-linux-android31-clang` (`.cmd` on Windows)
  - `CGO_LDFLAGS="-Wl,-z,max-page-size=16384"` (16KB page alignment)
- Command flags: `go build -trimpath -tags with_gvisor,cmfa -ldflags "-s -w" -buildmode=c-shared -o core/src/main/jniLibs/arm64-v8a/libmihomo.so .`
- Post-step: deletes the generated `libmihomo.h` header.

To rebuild only the native library:

```sh
./gradlew :core:buildGoCore
```

Append `--rerun-tasks` to force a clean rebuild.

### Release APK

```sh
./gradlew :app:assembleRelease
```

The output is unsigned unless local signing configuration is supplied.

## 4. Running Tests

### Go Unit Tests (Host-side, no NDK required)

- Bash / zsh:
  ```sh
  cd core/src/main/golang && CGO_ENABLED=0 go test -v ./...
  ```
- PowerShell:
  ```powershell
  Push-Location core/src/main/golang; $env:CGO_ENABLED="0"; go test -v ./...; Pop-Location
  ```

### Gradle Checks

```sh
./gradlew projects
./gradlew testDebugUnitTest
```

## 5. Installing & Debugging on a Device

Install the debug APK:

```sh
./gradlew :app:installDebug
```

Or install directly with `adb`:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Launch the main activity (debug builds use the `.debug` suffix to coexist with release):

```sh
adb shell am start -n com.epeius.app.debug/com.epeius.app.MainActivity
```

Epeius runs in two processes when inspecting logs or processes (`com.epeius.app.debug` for debug, `com.epeius.app` for release):

- `com.epeius.app.debug` / `com.epeius.app`: main UI process (`:app`)
- `com.epeius.app.debug:service` / `com.epeius.app:service`: isolated VPN, AIDL, and Mihomo core process (`:service` + `:core`)

## 6. Common Pitfalls & Repository Hygiene

- **AGP 9.x Built-in Kotlin**: Never add `org.jetbrains.kotlin.android` to any `build.gradle.kts` or `gradle/libs.versions.toml`; Compose modules only apply `org.jetbrains.kotlin.plugin.compose`.
- **Required SDK level**: `platforms/android-37.2` is mandatory for Material 3 Expressive (`material3:1.5.0`). Older SDK levels will fail compilation.
- **Untracked local and generated files**: Never commit `local.properties`, `core/src/main/jniLibs/**/*.so`, `build/`, `.gradle/`, `.kotlin/`, or signing keys (`*.keystore`, `*.jks`).
