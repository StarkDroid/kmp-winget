# Agent Instructions — KMP WinGet Package Manager

## General Guidelines
- Do not provide verbose summaries of changes or outputs at the end of every turn; keep responses concise, direct, and actionable unless explicitly requested.
- Adhere strictly to senior-level Kotlin, Compose Multiplatform, and Clean Architecture standards.
- Analyze the blast radius and system impact before modifying code; thoroughly validate and review implementations prior to finalizing.

---

## Git & GitHub Workflow Practices
- **Logical Staging & Commits**: Break down changes into granular, logical commit chunks scoped to individual functional and architectural layers (e.g., config, domain, data, presentation, UI).
- **Verified GPG Commits**: Always create signed commits (`git commit -S`) using the configured user GPG key so that commits show with the "Verified" badge on GitHub.
- **Commit Message Format**: Follow standard imperative style (e.g., `Add JNA dependencies and update build configuration`). Keep subject lines concise (≤50 characters), capitalized, without trailing punctuation, and omit bodies unless non-obvious context is required.
- **Pre-Commit Verification**: Always run full build checks (`./gradlew build`) and diagnostic scans before staging and committing.

---

## Project Overview & Tech Stack
- **What this project is**: KMP WinGet Package Manager — a native Windows desktop front end for the real `winget.exe` that also covers what WinGet alone cannot: local EXE/MSI apps from the registry, Windows Update Agent driver updates, safety-scored cleanup (files, registry, leftover drivers) and complete uninstall. One calm window for keeping a Windows 10/11 PC maintained.
- **Goals / non-goals**: Local-first and private (no accounts, no telemetry, no cloud); verified operations over optimistic ones (an update/uninstall only reports success when the installed state proves it); reversible destruction (Recycle Bin or `.reg` backups). It is deliberately *not* an app store for discovering new packages and *not* a general PC-cleansing suite — use WinGet search for discovery.
- **Project Type**: Kotlin Multiplatform Desktop Application targeting Windows 10 & 11.
- **UI Framework**: Compose Multiplatform 1.12.2 (Material 3 / Compose Desktop).
- **Language & Build**: Kotlin 2.4.21, Gradle 9.9.3 (wrapper).
- **Architecture**: Clean Architecture + MVI (Model-View-Intent) pattern with `StateFlow` and Coroutines.
- **Dependency Injection**: Koin 4.2.2 (`koin-compose-viewmodel`).
- **Native Windows Interop**: JNA 5.19.1 (`net.java.dev.jna:jna`, `jna-platform`) for Win32 API (`dwmapi.dll`, `Advapi32Util`, `IPHlpAPI`).

---

## Architecture & Module Structure
```
composeApp/src/
└── (domain/ in commonMain — pure Kotlin; everything else in desktopMain)
    └── kotlin/com/velocity/kmpwinget/
├── core/
│   ├── BuildConfig.kt                 # App version and build constants
│   └── Formatting.kt                  # Shared byte-size and date formatting
├── data/
│   ├── datasource/
│   │   ├── ProcessRunner.kt           # Shared process execution: exit codes, tree completion, kill-on-cancel
│   │   ├── WinGetExecutor.kt          # Direct WinGet CLI process runner (UTF-8, IO-streaming)
│   │   ├── WinGetParser.kt            # Positional column and fallback tokenizer for CLI output
│   │   ├── WindowsRegistryScanner.kt  # JNA Win32 Registry scanner for instant (<30ms) app discovery
│   │   ├── WindowsDriverStoreScanner.kt # pnputil /enum-drivers parser for installed drivers
│   │   ├── WindowsUpdateDriverScanner.kt # Windows Update Agent driver search
│   │   ├── WindowsCleanupScanner.kt   # In-process fallback scanner when the helper is unavailable
│   │   ├── WindowsRegistryCleaner.kt  # Targeted broken-reference registry scan with .reg backups
│   │   ├── WindowsDriverLeftoverScanner.kt # Driver Store, device and driver-service leftover scan
│   │   ├── WindowsDriverCleaner.kt    # Complete driver removal via pnputil with registry backups
│   │   ├── PackageIconResolver.kt     # Local icon resolution (ARP, shortcuts, WinGet/Scoop dirs)
│   │   └── WindowsHardwareMonitor.kt  # Live CPU/RAM/network telemetry via Win32 + JNA
│   └── repository/
│       ├── PackageRepositoryImpl.kt   # IPackageRepository implementation with caching & local update matching
│       ├── DriverRepositoryImpl.kt    # IDriverRepository implementation (Driver Store + WUA)
│       ├── CleanupRepositoryImpl.kt   # ICleanupRepository scanning and Recycle Bin deletion
│       └── SystemRepositoryImpl.kt    # ISystemRepository for disk space, cleanmgr, and diagnostics
├── domain/                            # commonMain: pure Kotlin, no platform APIs
│   ├── model/
│   │   ├── Package.kt                 # Core entity (supports local ARP & matched WinGet IDs)
│   │   ├── DriverPackage.kt           # Driver Store entity & DriverClass taxonomy
│   │   ├── Cleanup.kt                 # Cleanup modes, categories, items, and delete reports
│   │   ├── AppUpdate.kt               # GitHub release/update metadata and changelog
│   │   ├── PackageDetails.kt          # Rich details drawer payload
│   │   ├── UpdateTask.kt              # Background queue task and queue state
│   │   ├── OperationResult.kt         # Sealed hierarchy: Idle, Loading, Success, Error
│   │   ├── PackageFilter.kt           # NavigationTab, PackageSortOption, SourceFilterOption
│   │   └── SystemStats.kt             # Storage DriveInfo, telemetry & WinGet environment stats
│   ├── repository/
│   │   ├── IPackageRepository.kt
│   │   ├── IDriverRepository.kt
│   │   ├── ICleanupRepository.kt
│   │   ├── IAppUpdateRepository.kt
│   │   └── ISystemRepository.kt
│   ├── service/
│   │   ├── VersionComparator.kt       # Multi-part semantic version comparison engine
│   │   └── PackageDeduplicator.kt     # WinGet/ARP duplicate merging
│   └── usecase/
│       ├── GetPackagesUseCase.kt
│       ├── GetPackageDetailsUseCase.kt
│       ├── UpgradePackageUseCase.kt
│       ├── UninstallPackageUseCase.kt
│       ├── BatchOperationUseCase.kt
│       ├── GetDriversUseCase.kt
│       ├── UpdateDriverUseCase.kt
│       ├── CleanupUseCase.kt
│       ├── AppUpdateUseCase.kt
│       └── SystemToolsUseCase.kt
├── di/
│   └── Koin.kt                        # Dependency injection bindings
├── platform/
│   ├── WindowsNativeBridge.kt         # JNA DWM titlebar dark/light theme integration
│   ├── WindowsIconLoader.kt           # Native shell icon extraction (SHDefExtractIcon + GDI) for package rows
│   ├── WindowsFileVersionInfo.kt      # Native exe version-info reader (product names for icon matching)
│   ├── WindowsHelper.kt               # Locates and runs the Rust helper sidecar
│   ├── WindowsDriverUpdateInstaller.kt # Elevated WUA driver download and installation
│   ├── GpuUsageTelemetry.kt           # Windows GPU Engine performance counters
│   ├── IntelGpuTelemetry.kt           # Intel IGCL temperature sensors
│   └── WindowsFileActions.kt          # Explorer reveal and safe Recycle Bin moves
├── theme/
│   ├── Color.kt                       # Material 3 & Islands color definitions
│   ├── ColorScheme.kt                 # Light and Dark Material 3 color schemes
│   ├── IslandsTheme.kt                # Modifier.islandContainer, tabUnderglow, subtleIslandControl
│   ├── AppIcons.kt                    # Vendored HugeIcons stroke-rounded subset actually used (MIT)
│   ├── Theme.kt                       # AppTheme and ThemeState.isDarkMode toggle
│   └── Typography.kt                  # AppTypography (Lato fonts)
├── ui/
│   ├── MainScreen.kt                  # Main Islands layout
│   └── components/
│       ├── AppHeaderIsland.kt         # Top branding, disk cleanup trigger, dark/light switch
│       ├── NavControlsIsland.kt       # Glowing underglow tabs + search, filters, sorting
│       ├── PackageTableRow.kt         # Sleek table row for package list (not individual cards)
│       ├── DriversIsland.kt           # Device driver list, filters & actions
│       ├── DriverTableRow.kt          # Driver class badges and row controls
│       ├── CleanupIsland.kt           # Cleanup toolbar, progress, and results table
│       ├── CleanupTableRow.kt         # Cleanup item row, category badge & Explorer reveal
│       ├── BackgroundQueueIsland.kt   # Queued update progress panel
│       ├── SelectionBarIsland.kt      # Floating / embedded batch action bar
│       ├── SystemToolsIsland.kt       # Drive storage, telemetry & maintenance tools
│       ├── OperationDialog.kt         # Modal progress dialog with live terminal log drawer
│       ├── ConfirmUninstallDialog.kt  # Safe confirmation dialog for package removal
│       ├── ConfirmCleanupDialog.kt    # Recycle Bin confirmation for cleanup selections
│       ├── UpdateDialog.kt            # GitHub changelog and in-app app update dialog
│       └── EmptyStateView.kt          # Clean empty state representations
└── main.kt                            # Application entry point with native titlebar sync
```

The native sidecar lives outside the Kotlin source tree:

```
tools/kmpwinget-helper/                # Rust helper (WUA search/install, cleanup scan)
├── Cargo.toml
└── src/
    ├── main.rs                        # CLI commands and JSON event output
    ├── wua.rs                         # Windows Update Agent COM search/install
    ├── elevation.rs                   # ShellExecuteEx "runas" self-elevation
    └── cleanup.rs                     # Leftover app-data and empty-folder scanner
```

Shared release/changelog tooling lives in `scripts/`:

```
scripts/
├── changelog.py                       # Version + changelog generator (PR, build, release)
└── update_pr_body.py                  # Writes the exact changelog block into the PR body
```

---

## Core Invariants & Engineering Best Practices

### 1. Process Execution & WinGet
- **Direct CLI Execution**: Always invoke `winget.exe` directly via `ProcessBuilder` (never spawn PowerShell as an intermediary — except Scoop itself, which is a PowerShell app and only ever drives packages Scoop manages).
- **One Runner**: All external processes go through `ProcessRunner` (`data/datasource/`). It drains stdout/stderr concurrently (UTF-8; pass the console charset for `pnputil`), always returns the real exit code, and on cancellation/timeout kills the whole process tree. Never infer success from output text.
- **Tree Completion**: Installer/uninstaller launchers often exit while their wizard child keeps running. Mutating operations must wait for the recorded process tree to finish (`waitForProcessTree`) before reporting or starting the next operation.
- **Safety Flags**: Unattended WinGet upgrade/install/uninstall commands include `--disable-interactivity --accept-package-agreements --accept-source-agreements --silent`. Prepared interactive methods drop `--silent`/`--disable-interactivity` so the vendor wizard can be driven by the user.
- **Verified Completion**: An upgrade reports success only when the installed version afterwards satisfies the expected version (`isUpgradeVerified`); an uninstall only when the package is verifiably gone (`isPackageRemoved`: ARP entry absent and `winget list` no longer contains the ID). Exit code 0 from an installer is a hint, never proof - vendor installers routinely exit 0 without changing anything.
- **Prepared Update Method**: Before an update is shown, `PackageUpdatePlanner` prepares one concrete method per package and stores it on `Package.updatePlan`: Scoop-managed installs prepare `scoop update` with the resolved app directory and script; exact WinGet/MSStore identities prepare a WinGet upgrade, unless the catalogue display name fetched with `winget show` is not a confident match for the local product, in which case the prepared vendor installer is used; confidently matched local packages prepare `winget install --id <matchedId> --exact --silent`; unmatched local packages prepare the vendor installer when one exists, otherwise an interactive WinGet install by name. Preparation happens during package loading and local update resolution, never on click.
- **Prepared Execution Only**: Clicking Update executes only the prepared method from `Package.updatePlan`. Do not probe sources, validate availability, retry alternative sources, or escalate silent to interactive at click time. Post-run verification still determines success/failure; if the method did not verify, report an honest error naming the prepared method and the version that is still installed.
- **Catalog Update Validation**: Updates are validated against `winget show` metadata before they are offered. A catalog entry that explicitly marks a listing as a false positive is discarded; an entry that resolves to a different product is kept only when a real vendor updater executable exists and is otherwise discarded; and the catalog version must be newer than the installed version. Discarded updates clear `availableVersion` and the prepared plan so no failed update can be started.
- **Context-Safe Result Flows**: Mutating repository flows that emit from `operationMutex.withLock` or `ProcessRunner` callbacks must use `channelFlow` with `send`, never `flow` + `flowOn` with `emit` from callbacks (that violates Flow collector context and throws `Flow invariant is violated`).
- **Sequential Mutating Operations**: Upgrades, uninstalls and batch uninstalls are serialized by one `Mutex` in `PackageRepositoryImpl`. Batch uninstall waits for each package to finish (tree + verification) before starting the next; never parallelize installer processes.

### 2. Version Verification & Non-WinGet Packages
- **Source of Truth**: Always use `VersionComparator.isNewer(currentVersion, availableVersion)` to verify that an available version is strictly newer before marking `hasUpdate = true`.
- **Local Application Resolution**: When an app is detected from the Windows Registry (ARP entry) without WinGet metadata:
  - Query WinGet repository with a sanitized search name.
  - Check version validity with `VersionComparator`.
  - Attach `matchedWingetId` and `availableVersion` only on a *confident* match (`isConfidentNameMatch`): normalized name token sets must be equal and version families must agree. Substring matches are rejected — they silently upgrade to different product variants (the desktop "AMD Software" ARP entry must not be treated as "AMD Software: Cloud Edition").
  - When upgrading, the prepared method comes from `PackageUpdatePlanner` (see §1); it is verified against the installed version afterwards, with no click-time source probing.
- **Icon Resolution**: Icons are resolved natively and locally, never from the network: ARP `DisplayIcon` (resource indexes preserved), executables in the install directory, Start Menu shortcuts, WinGet/Scoop package dirs, MSIX logos read from `AppxManifest.xml` via the package repository registry, then a bounded Program Files pass that matches executable version-info product names. Loading goes through `WindowsIconLoader` (Shell32 `SHDefExtractIconW` + GDI32 via JNA, PNG via ImageIO); never shell out to another process for icons.

### 3. Driver Updates
- **Installed Drivers**: Enumerate the Windows Driver Store with `pnputil.exe /enum-drivers`; parse output with the system code page, not UTF-8.
- **Update Source of Truth**: Driver updates must come from the Windows Update Agent (`Microsoft.Update.Session`, `Type='Driver'`). Never infer driver updates from a WinGet search: WinGet is an application package manager and has no driver catalog.
- **Installation Surface**: Download and install the specific WUA driver package from inside the app using `WindowsDriverUpdateInstaller` and the Rust helper. It self-elevates with the standard UAC prompt and returns success/error, download, and reboot details. Never redirect the user to Windows Update settings, and never install without an explicit user action.
- **Version Checks**: Use `VersionComparator.isNewer` before marking `DriverPackage.hasUpdate`.

### 4. Window & Native Theming Rules
- **Window Configuration**: Use standard decorated `Window(resizable = true, state = state)` in `main.kt`.
- **Avoid Frame Errors**: Never call `window.background = Color(0, 0, 0, 0)` on decorated AWT `Frame` / `ComposeWindow`, as it throws `IllegalComponentStateException`.
- **Title Bar Synchronization**: Use `WindowsNativeBridge.applyTheme(window, isDarkMode)` from `platform/` to synchronize `DWMWA_USE_IMMERSIVE_DARK_MODE`, `DWMWA_CAPTION_COLOR`, and `DWMWA_TEXT_COLOR`.

### 5. UI/UX Design System
- **Islands Theme**: Follow the unified Islands layout where UI sections are grouped into distinct elevated containers (`islandContainer`), rather than wrapping each table row in an individual card.
- **Restrained Palette**: Use neutral surfaces plus a single "Velocity Jade" teal accent. Status color appears only for real semantics (update available, danger, cleanup safety dot); metadata such as source, category, and driver class stays neutral text instead of colored pills. Do not add decorative accents or per-category hues. Solid primary/destructive buttons must pair with `onPrimary` / `onDangerSolid` and keep at least a 4.5:1 text contrast ratio.
- **Large-Screen Scaling**: The app shell wraps content in `ResponsiveAppTheme`, which scales `LocalDensity` by window width so fonts, icons, spacing, and controls grow together on large monitors. Scaling is clamped between 1.0x (at 1000dp and below) and 1.15x (at 1800dp and above); never remove those bounds. Keep new UI in dp/sp (never raw pixels) so it scales automatically, and verify at 720x560, 960x800, and 1920x1080.
- **Tab Underglow**: Navigation tabs must maintain the luminous underglow beam (`Modifier.tabUnderglow`) when active.
- **Defensive Dialogs**: Always wrap dialog composables in explicit boolean/state checks in `MainScreen.kt` to prevent accidental uninitialized renders.
- **Responsive Tabs**: Below 700dp of available width, the navigation tab strip must stay on one line by hiding labels while keeping icons. Do not allow the strip to wrap into two rows; tabs should not display count badges.

### 6. Cleanup Safety Rules
- **Never Delete Permanently**: File cleanup actions must move items to the Recycle Bin via `WindowsFileActions.moveToTrash`. Do not bypass this with `File.deleteRecursively()`. Registry entries are the exception: they are exported to a restorable `.reg` backup before removal (see Registry Cleaning below).
- **Opt-In Only**: Leftover detection is heuristic (the package model has no install-location field), so every item must be explicitly selected and confirmed before deletion.
- **Safety Scoring**: Tag candidates as `SAFE`, `RECENTLY_USED`, or `IN_USE`. Combine running-process command paths with the newest modification timestamp inside the item; never use last-access time (Windows often disables it and traversal can update it). Use per-category thresholds (7 days for temp, 30 days for empty folders, 90 days for app data).
- **Safety Filters**: The tag chips filter the current list; clicking the active tag again clears the filter. Selection, select-all, and **Select safe** must operate only on the visible (filtered) items, and mode/drive changes must clear the tag filter.
- **Path Guards**: Skip reparse points, symbolic links, system directories, and known package caches. Refuse any path containing protected segments (`Windows`, `System32`, `WinSxS`, `DriverStore`, `$Recycle.Bin`, etc.).
- **Scan Robustness**: Run scans on `Dispatchers.IO`, check `coroutineContext.ensureActive()` so scans can be cancelled, report throttled progress with a percentage, and cap traversal depth/visited entries to avoid stack overflows and multi-minute hangs.
- **Helper Boundary**: Prefer the Rust helper for WUA and drive-wide cleanup work. It streams NDJSON events, is killed when the coroutine is cancelled, and must never require PowerShell. `WindowsCleanupScanner` is only a fallback for development builds without the helper binary.
- **Mode Isolation**: `CleanupMode.LEFTOVER_APPDATA` scans app-data roots against installed app/driver tokens; `CleanupMode.EMPTY_FOLDERS` walks only the selected drive and never descends into protected system trees.
- **Registry Cleaning**: `CleanupMode.REGISTRY_CLEANING` uses `WindowsRegistryCleaner` (JNA) against targeted roots only (Uninstall, Run, SharedDLLs, MuiCache, App Paths) — never a full-hive walk. Flag only references whose executable/folder is verifiably missing; blank `InstallLocation` on MSI entries is not evidence. Every removal exports a `.reg` backup under `%LOCALAPPDATA%\KMPWinGet\registry-backups` via `reg.exe export` before deleting, and nothing is changed when the backup fails. Machine-wide entries may need administrator rights; report those failures per item instead of retrying silently.
- **Leftover Drivers**: `CleanupMode.LEFTOVER_DRIVERS` lists only Driver Store packages whose provider matches no installed app, skipping Microsoft/inbox drivers (including `Microsoft Windows`-signed inbox packages) and packages bound to live, non virtual hardware. Safety is `IN_USE` for active root-enumerated (virtual) devices such as orphaned audio cables, `RECENTLY_USED` for disconnected devices or unbound packages newer than 90 days, and `SAFE` only for old unbound packages. Packages sharing one FileRepository folder are merged into a single item carrying every `oemNN.inf`. Removal goes through `pnputil /remove-device` for bound instances, then `pnputil /delete-driver <oem>.inf /uninstall` (never file APIs on `DriverStore`); residual driver service keys are backed up to `.reg` before deletion, stale services pointing at missing `.sys` files are listed separately, and missing administrator rights are reported per item.

### 7. Packaging & Native Helper Rules
- **No PowerShell**: Windows-specific work must use direct native APIs, native executables, JNA, or the Rust helper. Do not reintroduce `powershell.exe` for WUA or filesystem operations.
- **Helper Placement**: Build `tools/kmpwinget-helper` with Cargo and copy the binary into `build/appResources/windows/bin`. Compose only includes subdirectories named `common`, `windows`, `windows-x64`, etc.; do not place files directly at the resources root.
- **Runtime Resolution**: Resolve the helper through `compose.application.resources.dir/bin` first, then development build paths. Keep `WindowsCleanupScanner` only as a development fallback.
- **jlink Modules**: Keep `includeAllModules = false` and the explicit module list current. Re-run `suggestModules` or test `createDistributable` after adding libraries.
- **JVM Flags**: Keep `-Xms64m`, `-Xmx768m`, `-XX:+UseG1GC`, and `-Dfile.encoding=UTF-8` in the packaged launcher.
- **Signing**: Sign both the launcher and the helper binary in release builds. Never sign or ship an unsigned helper.
- **CI Toolchain**: GitHub Actions must install a Rust toolchain before Gradle packaging. Local builds without MSVC use `-PrustToolchain=stable-x86_64-pc-windows-gnu` with MinGW.

### 8. App Updates, Changelog & Telemetry Rules
- **Single Changelog Source**: `scripts/changelog.py` is the only version/changelog generator. The app build, PR workflow, and release workflow must all use it.
- **PR Release Preview**: Every PR is treated as the next release preview. `.github/workflows/pr-changelog.yml` must regenerate the block on every push and update the PR description between the `KMPWINGET_CHANGELOG_START/END` markers.
- **In-App Updates**: Check the latest GitHub release over HTTPS, prefer the `.msi` asset, then `.exe`; download to a temporary directory, launch the installer, and exit the app. Never auto-install without an explicit user click.
- **Embedded Fallback**: `changelog.json` is generated into desktop resources at build time and used when the app is already current or GitHub is unreachable.
- **GPU Telemetry**: GPU utilization comes from the Windows GPU Engine PDH counters; temperature is best-effort through Intel IGCL (or nullable for unsupported vendors). Never show a fabricated temperature; display `N/A` when unavailable.

### 9. Uninstall Completeness Rules
- **Uninstall Pipeline**: For local/ARP packages, run the registered `QuietUninstallString`/`UninstallString` first, then fall back to `winget uninstall`. WinGet/MSStore packages use `winget uninstall` directly. Translate MsiExec `/I` verbs to `/X` and append `/qn /norestart`.
- **App Data Consent**: The uninstall dialog must offer an unchecked "Also remove app data" option with a live preview (folder count and size). Removal happens only after a successful uninstall, only for folders whose normalized name matches the package name exactly or by a conservative prefix, and always through `WindowsFileActions.moveToTrash`.
- **Force-Remove Consent**: `forceRemoveOnFailure` is opt-in per uninstall. When the vendor uninstaller and WinGet both fail, delete the ARP registry entry and move the registered install folder to the Recycle Bin. Never touch protected paths (`Windows`, `System32`, `WinSxS`, `DriverStore`, drive roots, Program Files roots) and log every skipped path.
- **No Silent Force**: Never force-remove without the dialog checkbox and an explicit Uninstall click. Machine-wide registry edits need administrator rights, so report the failure instead of retrying silently.
- **App Data Scanner**: Match only immediate children of LocalAppData, Roaming, LocalLow, ProgramData, Documents, and Saved Games. Skip reparse points, system attributes, and known shared/cache folders; never match on publisher alone.
