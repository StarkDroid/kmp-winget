![Winget Readme Banner](static/kmp-winget-git-banner.png)

# KMP WinGet Package Manager (Windows)

[![Latest release](https://img.shields.io/github/v/release/StarkDroid/kmp-winget?display_name=release&label=Latest%20release&color=blue)](https://github.com/StarkDroid/kmp-winget/releases/latest)
![GitHub Downloads (all assets, all releases)](https://img.shields.io/github/downloads/StarkDroid/kmp-winget/total)
[![License: AGPL-3.0](https://img.shields.io/badge/License-AGPL--3.0-blue.svg)](LICENSE)
[![Landing page](https://img.shields.io/badge/Website-starkdroid.github.io-0f766e)](https://starkdroid.github.io/kmp-winget/)
[![WinGet](https://img.shields.io/badge/WinGet-Trishiraj.KMPWinGet-0f766e)](https://github.com/StarkDroid/kmp-winget/tree/main/packaging/winget)
[![Scoop](https://img.shields.io/badge/Scoop-kmpwinget-0f766e)](https://github.com/StarkDroid/scoop-bucket)

A modern, high-performance Windows package manager built with **Kotlin Multiplatform (Compose Desktop)** and **Material Design 3 with an Islands Architecture**. It combines a direct WinGet CLI engine with native Win32/JNA integrations for a fast, clean package, driver, and system-maintenance workflow on Windows 10/11.

**Website:** https://starkdroid.github.io/kmp-winget/ · **Releases:** https://github.com/StarkDroid/kmp-winget/releases/latest

## 📦 Installation

### WinGet

```powershell
winget install --id Trishiraj.KMPWinGet -e
```

> The manifest is in review at [microsoft/winget-pkgs#497623](https://github.com/microsoft/winget-pkgs/pull/497623). If WinGet cannot find the package yet, use the direct installer below.

### Scoop

```powershell
scoop bucket add starkdroid https://github.com/StarkDroid/scoop-bucket
scoop install kmpwinget
```

### Direct download

Grab the `.msi` (recommended) or the `.exe` installer from the [latest release](https://github.com/StarkDroid/kmp-winget/releases/latest). A portable ZIP is published for Scoop and manual use.

Requirements: Windows 10 (1809+) or Windows 11, x64, and WinGet (preinstalled on modern Windows).

## 🖼️ Screenshots

| Dark Mode | Light Mode |
| :---: | :---: |
| ![Dark mode](static/Darkmode.png) | ![Light mode](static/Lightmode.png) |

**Device Drivers & Windows Update resolution**

![Device drivers](static/Drivers.png)

| Cleanup & Safety | System Telemetry | In-App Update |
| :---: | :---: | :---: |
| ![Cleanup](static/Cleanup.png) | ![System telemetry](static/System.png) | ![App update](static/Update.png) |

## ✨ Modern Features & Highlights

- 🏝️ **"Islands" Theme Layout**: Structured into clean, floating Island containers (Header Island, Nav & Controls Island, Main Table Island, System Tools Island) with layered surfaces, soft shadows, and a restrained Velocity Jade accent instead of per-category color noise.
- ✨ **Sliding Tab Underglow**: The selected navigation tab is highlighted by a single pill indicator that glides smoothly between tabs and keeps the soft underglow beam.
- ⚡ **High-Performance Direct Process Engine**: Direct non-blocking WinGet CLI execution with streamable output logs and a JNA Win32 Registry scanner for instantaneous initial load times (<30ms).
- 🔄 **Local & Non-WinGet App Updates**: Intelligent semantic version comparator and WinGet catalog resolver that automatically detects and triggers updates for apps installed via EXE, MSI, or Add/Remove Programs.
- 🧩 **Driver Store Management**: Enumerates installed driver packages with `pnputil`, groups them by device class, and removes obsolete driver packages on demand.
- 🪟 **In-App Driver Updates via Windows Update Agent**: Driver updates are resolved from the **Windows Update Agent (WUA)** driver catalog, downloaded, and installed from inside the app through an elevated helper with clear success/error results. WinGet is intentionally never used as a driver update source.
- 🗑️ **Safe & Batch Operations**: Multi-select mode with safety confirmation modals to upgrade or uninstall multiple applications in batch.
- 🧹 **Complete Uninstall**: The uninstall dialog offers to remove matching app-data folders (moved to the Recycle Bin) and an opt-in force-remove fallback for local packages whose registered uninstaller or WinGet entry refuses to run.
- 🔍 **Real-Time Search & Smart Filtering**: Instant debounced search by name, ID, publisher, with filters by source (`winget`, `msstore`, `local`) and multi-criteria sorting.
- 🧹 **System & Maintenance Dashboard**: Live CPU/RAM/network telemetry, real driver-store VRAM, live GPU utilization and temperature (Windows GPU counters + Intel IGCL), storage drive breakdown (C:, D:, etc.), one-click Windows Disk Cleanup launcher, and WinGet source/cache optimization.
- 🧼 **Dedicated Cleanup Page**: Scans application-data roots for folders that no longer match an installed app or driver, finds empty folder chains on a selected drive, and moves confirmed selections to the Recycle Bin with per-item Explorer reveal.
- 🗝️ **Registry Cleaning**: Finds broken registry references (orphaned uninstall entries, dead startup commands, stale SharedDLLs/MuiCache/App Paths entries), backs every entry up to a restorable `.reg` file first, then removes confirmed items.
- 🧷 **Leftover Driver Cleanup**: Finds Driver Store packages whose provider matches no installed application, including active virtual devices such as orphaned audio cables, plus driver services pointing at missing `.sys` files. Removing an item strips its device instances, deletes the package from the Driver Store, and backs up any referencing service keys to a restorable `.reg` file first.
- 🛡️ **Safety Scoring & Scan Progress**: Each cleanup candidate is tagged **Safe to Remove**, **Recently Used**, or **In Use** based on running-process usage and modification recency, with one-click selection of safe items, toggleable tag filters, and a live scan percentage.
- ⬆️ **In-App Updates & Changelog**: The header update button checks GitHub releases, shows the generated changelog, downloads the matching installer, and launches the update without leaving the app.
- 🌗 **Adaptive Material 3 Dark/Light Theming**: Clean single-switch theme toggle with smooth animation and native Windows title bar synchronization.
- 📜 **Live Operation Terminal**: Real-time live log drawer in operation dialogs to view stdout/stderr streaming from package management operations.
- 🚀 **PR-Aware Release Automation**: Every PR is treated as a release preview. CI regenerates the next version and changelog on each push and writes the exact block into the PR description; merging to `main` publishes the same changelog with `.msi`/`.exe` installers, a portable ZIP, WinGet and Scoop manifest updates, and SHA-256 checksums.

---

## 🏗️ Architecture & Best Practices

The app follows **Clean Architecture & MVI (Model-View-Intent)** principles with unidirectional data flow:

```mermaid
graph TD
    UI[Compose UI / Islands Theme Layout] -->|Intents| VM[MainViewModel - StateFlow]
    VM -->|Use Cases| UC[Domain UseCases]
    UC -->|Repository Interfaces| Repos[IPackageRepository / IDriverRepository / ISystemRepository / ICleanupRepository / IAppUpdateRepository]
    Repos -->|Data Sources| DS1[Direct WinGet Executor]
    Repos -->|Data Sources| DS2[Win32 Registry Scanner via JNA]
    Repos -->|Data Sources| DS3[Driver Store Scanner via pnputil]
    Repos -->|Data Sources| DS4[Windows Update Agent Driver Search]
    Repos -->|Data Sources| DS5[Windows Cleanup Scanner]
    Repos -->|Data Sources| DS6[Version Comparator Engine]
    Repos -->|Data Sources| DS7[GitHub Releases API]
    Repos -->|Data Sources| DS8[Rust Native Helper]
```

- **Domain Layer**: Clean business entities (`Package`, `DriverPackage`, `CleanupItem`, `AppUpdateInfo`, `PackageFilter`, `SystemStats`, `OperationResult`), domain services (`VersionComparator`, `PackageDeduplicator`), and use cases (`GetPackagesUseCase`, `UpgradePackageUseCase`, `UninstallPackageUseCase`, `BatchOperationUseCase`, `SystemToolsUseCase`, `GetDriversUseCase`, `UpdateDriverUseCase`, `CleanupUseCase`, `AppUpdateUseCase`).
- **Data Layer**: Direct process executor (`WinGetExecutor`), positional column parser (`WinGetParser`), JNA Win32 Registry scanner (`WindowsRegistryScanner`), Driver Store scanner (`WindowsDriverStoreScanner`), leftover driver scanner and remover (`WindowsDriverLeftoverScanner`, `WindowsDriverCleaner`), Windows Update Agent bridge (`WindowsUpdateDriverScanner` + Rust helper), cleanup scanner bridge (`WindowsCleanupHelper` + Rust helper), GitHub Releases API update checker (`AppUpdateRepositoryImpl`), and repositories with cache-first emissions.
- **Platform Layer**: Native Windows integrations (`WindowsNativeBridge` for DWM theming, `WindowsIconLoader`, `WindowsHelper` for the Rust sidecar, `WindowsDriverUpdateInstaller` for elevated WUA driver installs, `GpuUsageTelemetry` for Windows GPU counters, `IntelGpuTelemetry` for Intel temperature sensors, `WindowsFileActions` for Explorer reveal and Recycle Bin moves).
- **Native Helper**: A small Rust binary (`tools/kmpwinget-helper`) owns WUA COM calls and the drive-wide cleanup scanner. It streams JSON events, self-elevates for driver installs, and replaces the previous PowerShell dependency.
- **Presentation Layer**: Compose Multiplatform Desktop with Material 3 Islands theme, glowing tab underglow, and reactive ViewModel state flows.
- **Dependency Injection**: Koin 4.2.2 (`koin-compose-viewmodel`).

### Driver Update Source

WinGet is an application package manager and does not publish a driver catalog. Therefore:

- Installed drivers are enumerated from the Windows Driver Store with `pnputil /enum-drivers`.
- Available driver updates are searched through the **Windows Update Agent** (`Microsoft.Update.Session`, `Type='Driver'`).
- **Scan / Update** performs a fresh WUA check for that driver inside the app. If a newer package exists, the row updates to show **Update Driver**; clicking that action downloads and installs the package through WUA without leaving the app. If no update exists, the app reports that the driver is already current.
- Installation requires administrator rights and shows the standard Windows UAC prompt. The app never opens Windows Update settings and reports the WUA install result (including reboot requirements) in its own result dialog.

### In-App Updates & Changelog

- The header update button checks the latest GitHub release and shows the generated changelog.
- When a newer release exists, the app downloads its `.msi` (or `.exe`) asset and launches the installer, then closes so the update can complete.
- The app embeds `changelog.json`, generated from git history at build time.
- `.github/workflows/pr-changelog.yml` regenerates the version and changelog on every PR push and writes the exact block into the PR description.
- The release workflow uses the same `scripts/changelog.py` output, then appends installer checksums.

---

## 🚀 Getting Started

### Prerequisites
- Windows 10 (version 1809+) or Windows 11.
- [WinGet (Windows Package Manager CLI)](https://learn.microsoft.com/en-us/windows/package-manager/winget/) (pre-installed on modern Windows 10/11).
- JDK 17+.
- Rust stable toolchain with a Windows linker (Visual Studio Build Tools or the `stable-x86_64-pc-windows-gnu` toolchain). The Gradle build compiles the native helper automatically.

### Run Locally

```bash
# Clone the repository
git clone https://github.com/StarkDroid/kmp-winget
cd kmp-winget

# Run the desktop application
./gradlew run

# Without Visual Studio Build Tools, use the GNU Rust toolchain + MinGW:
# ./gradlew run -PrustToolchain=stable-x86_64-pc-windows-gnu
```

### Build Distribution (.exe / .msi)

```bash
./gradlew packageDistributionForCurrentOS
```

### Landing Page & Package Manifests

- `web/` contains the SvelteKit documentation and landing page (GitHub Pages). Run `npm install` and `npm run build` inside it to produce a static site in `web/build`.
- `packaging/winget/` contains the WinGet manifests; validate with `winget validate --manifest packaging/winget/Trishiraj/KMPWinGet/2.3.0`.
- `packaging/scoop/` contains the Scoop manifest published in [StarkDroid/scoop-bucket](https://github.com/StarkDroid/scoop-bucket).
- `scripts/generate_package_manifests.py` regenerates both manifests from a GitHub release (hashes come from the release asset digests).
- `PUBLISHING.md` is the launch and distribution playbook: channels, timing, copy and checklists.

```bash
python scripts/generate_package_manifests.py --version 2.3.0
```

---

## 🛠️ Tech Stack

- **Framework**: Kotlin Multiplatform (Compose Multiplatform 1.12.2 / Compose Desktop)
- **Language**: Kotlin 2.4.21
- **Build**: Gradle 9.3.1 (wrapper)
- **Native Windows Interop**: JNA 5.19.1 (`jna`, `jna-platform`; Win32 `dwmapi`, `Advapi32`, `IPHlpAPI`)
- **Dependency Injection**: Koin 4.2.2 (`koin-compose-viewmodel`)
- **State & Async**: Kotlin Coroutines 1.11.0 & StateFlow
- **Design System**: Material Design 3 with a floating Islands Layout, Velocity Jade accent, sliding tab underglow, and bounded large-screen UI scaling (1.0x–1.15x)

---

## 📄 License

Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](LICENSE) for the full text.
