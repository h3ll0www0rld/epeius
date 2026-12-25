# Epeius Agent Guide

Agent-oriented map and rules for Epeius — a minimalist, **Android-only** Mihomo (`v1.19.35`) proxy client built with Kotlin, Jetpack Compose, and Material 3 Expressive.
For toolchain setup, full build commands, and device debugging, see [DEVELOPMENT.md](DEVELOPMENT.md).

## 1. Scope & Hard Boundaries

Forbidden out-of-scope features:
- **No Kotlin YAML parser/writer**: Kotlin handles raw text I/O and SAF import/export only; Go mutates `config.yaml` in place via `yaml.v3` `yaml.Node` (preserving comments and anchors).
- **No CMake**: Native `libmihomo.so` is compiled by `:core:buildGoCore` via Go `-buildmode=c-shared` + inline cgo.

## 2. Architecture & Codebase Map

Strict one-way module dependency: **`:app` -> `:service` -> `:core`**. Never add reverse dependencies.

- **`:app` (`com.epeius.app`, main process)**: Compose MD3E UI, SAF I/O, state presentation. Talks to `:service` strictly via AIDL (`IEpeiusService`). Only pure UI appearance prefs (dark mode, Dynamic Color, proxy column layout) live in `SharedPreferences`.
- **`:service` (`com.epeius.service`, `android:process=":service"`)**: `EpeiusVpnService` (`VpnService`, TUN fd, per-app filter, `protect(fd)`), `EpeiusControlService` (AIDL server), `CoreHost` (`getConnectionOwnerUid` + `:core` orchestration).
- **`:core` (`com.epeius.core`, native JNI)**: Go Modules dependency on `github.com/metacubex/mihomo` (`v1.19.35`), outputting `core/src/main/jniLibs/arm64-v8a/libmihomo.so` (16KB page aligned).

| Area | Key Paths |
| --- | --- |
| App navigation & VM | `app/src/main/java/com/epeius/app/ui/` (`EpeiusApp.kt`, `EpeiusRoutes.kt`, `EpeiusViewModel.kt`) |
| Runtime repo & IPC | `app/src/main/java/com/epeius/app/data/` (`ServiceCoreRuntimeRepository.kt`, `ServiceProxyActions.kt`) |
| Codecs & validator | `ConfigJsonCodec.kt`, `ConfigJsonParser.kt`, `ConfigJsonSerializer.kt`, `RuntimeJsonCodec.kt`, `DnsUrlCodec.kt`, `RuleCodec.kt`, `ConfigValidator.kt` |
| Shared UI helpers | `app/src/main/java/com/epeius/app/ui/components/` (`ExpressiveComponents.kt`, `ConfigDialogs.kt`, `ListEditorDialogs.kt`, `EntityPickerSheet.kt`, `InstrumentCards.kt`, `ErrorSnackbarEffect.kt`, `ConfigErrorDialog.kt`) |
| Top-level screens | `DashboardScreen.kt` + `DashboardCards.kt`; `ProxiesScreen.kt` + `ProxyListSections.kt`; `ActivityScreen.kt`; `SettingsScreen.kt` + `SettingsSearchIndex.kt` |
| Settings editors | `app/src/main/java/com/epeius/app/ui/screen/settings/sub/` (incl. `dns/`, `rules/`, `ProxyGroupEditorDialogs.kt`) |
| Service host | `service/src/main/java/com/epeius/service/` (`CoreHost.kt`, `DefaultConfig.kt`, `SystemDnsSync.kt`, `EpeiusVpnService.kt`) |
| Go core (host-testable) | `core/src/main/golang/` (`yaml_node.go`, `config_models.go`, `config_read.go`, `config_read_rules.go`, `config_write.go`, `config_entities.go`, `config_rules.go`, `log_filter.go`, `yaml_editor_test.go`) |
| Go/C core (`android`) | `main.go`, `jni.c`, `jni_callbacks.c`, `jni_bridge.h`, `runtime_models.go`, `runtime_core.go`, `runtime_query.go`, `runtime_providers.go`, `runtime_rule_providers.go`, `runtime_offline.go` |

## 3. Platform Baseline & Environment

| Item | Baseline |
| --- | --- |
| App ID / ABI | `com.epeius.app` / `arm64-v8a` only (`-Wl,-z,max-page-size=16384`) |
| SDK levels | `minSdk = 31`, `compileSdk = 37.2`, `targetSdk = 36` |
| Toolchain | AGP `9.5.3` + Gradle `9.9.4` + JDK `21` + Go `1.27.5` + NDK `r30` (`30.0.16248370`) |
| UI stack | Compose BOM `2026.12.00` + Material 3 Expressive (`material3:1.5.0`) |

> **AGP 9.x Built-in Kotlin:** Never add `org.jetbrains.kotlin.android` to any `build.gradle.kts` or `gradle/libs.versions.toml`; Compose modules apply only `org.jetbrains.kotlin.plugin.compose`.

## 4. Engineering Rules & Learned Invariants

- **File size hard cap (`<= 400` lines)**: Every `.kt`, `.go`, `.c`, and `.h` file under `app/src`, `service/src`, and `core/src` must be `<= 400` lines. Split cohesively by responsibility when a file exceeds 400 lines; do not grow monoliths.
- **Minimalist UI copy & no duplicate entry points**: Never add explanatory subtitles, feature descriptions, onboarding copy, or "unsupported" hints (`supportingText` shows only live status or concrete values; top-level settings rows use concise Chinese sub-setting names). Keep one entry point per feature across the four fixed tabs (`仪表盘` · `策略` · `活动` · `设置`), use `FontFamily.Default` with tabular numerals (`tnum`), and never expose a raw YAML text editor.
- **Android `VpnService` option applicability**: Before exposing any Mihomo setting, confirm in Mihomo/`sing-tun` source that it takes effect under non-root Android `VpnService` (pre-opened fd). Remove/hide inapplicable options (e.g., `tun.device`, `tun.gso`, `tun.route-address`, `tun.route-exclude-address`, `general.interface-name`, `general.routing-mark`, `general.inbound-mptcp`, `ntp.write-to-system`).
- **Controlled pickers & conditional visibility**: Never use free-text inputs for fixed Mihomo enums or entity references; use controlled choice dialogs or searchable `EntityPickerSheet` (disallowing non-existent nodes/providers). Dynamically hide dependent options when their prerequisite is unset or disabled.
- **Reuse shared UI & error handling**: Reuse `ErrorSnackbarEffect` for runtime errors, `RouteConfigIssuesAction` / `ConfigIssuesAction` / `NavSegmentedItem(issues = ...)` for config validation issues, and existing shared components (`ExpressiveComponents`, `ConfigDialogs`, `ListEditorDialogs`, `EntityPickerSheet`, `InstrumentCards`) instead of creating duplicate widgets or error flows.
- **Host-testable Go boundary**: Keep pure AST, parsing, rule, and filter logic in `.go` files **without** `//go:build android` so `CGO_ENABLED=0 go test ./...` exercises them on host. Place Android/JNI runtime code in `//go:build android` files (verified by `:core:buildGoCore`).

## 5. Git, Verification & Hygiene

- **Feature branch workflow**: Always create a new Git branch (e.g. `feat/<name>`) when adding a new feature; never develop new features directly on `main`.

- **Verify before finishing**: Run Go unit tests (`CGO_ENABLED=0 go test -v ./...` in `core/src/main/golang`), check every source file is `<= 400` lines, and run Gradle unit tests / debug APK build (see [DEVELOPMENT.md](DEVELOPMENT.md)).
- **Version bumps**: Keep tool and dependency versions synchronized across `gradle/libs.versions.toml`, `core/build.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties`, and `DEVELOPMENT.md`.
- **Never commit**: `build/`, `.gradle/`, `.kotlin/`, `core/src/main/jniLibs/**/*.so`, `local.properties`, or signing keys (`*.keystore`, `*.jks`).
