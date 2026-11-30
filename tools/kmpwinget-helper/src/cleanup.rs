use serde::Serialize;
use std::collections::HashSet;
use std::fs::{self, Metadata};
use std::io::Write;
use std::path::{Path, PathBuf};
use std::time::{Duration, Instant, SystemTime, UNIX_EPOCH};
use sysinfo::{ProcessesToUpdate, System};
use walkdir::WalkDir;

const TEMP_MIN_AGE: Duration = Duration::from_secs(24 * 60 * 60);
const TEMP_SAFE_DAYS: i64 = 7;
const EMPTY_SAFE_DAYS: i64 = 30;
const APP_DATA_SAFE_DAYS: i64 = 90;
const MAX_LEFTOVER_ITEMS: usize = 600;
const MAX_TEMP_ITEMS: usize = 400;
const MAX_EMPTY_ITEMS: usize = 3_000;
const MAX_VISITED: usize = 400_000;
const MAX_DEPTH: usize = 64;
const MAX_MEASURED_ENTRIES: usize = 150_000;
const FILE_ATTRIBUTE_REPARSE_POINT: u32 = 0x400;
const FILE_ATTRIBUTE_SYSTEM: u32 = 0x4;

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
struct CleanupItem {
    path: String,
    name: String,
    category: &'static str,
    root_label: String,
    size_bytes: u64,
    file_count: u32,
    folder_count: u32,
    last_modified_epoch_ms: Option<u64>,
    is_directory: bool,
    reason: &'static str,
    safety: &'static str,
    safety_reason: String,
}

struct ScanState {
    results: Vec<CleanupItem>,
    visited: usize,
    top_level_index: usize,
    top_level_count: usize,
    top_level_start: usize,
    progresses: Progress,
    processes: Vec<String>,
}

struct Progress {
    last_emit: Instant,
}

impl Progress {
    fn new() -> Self {
        Self {
            last_emit: Instant::now() - Duration::from_secs(1),
        }
    }

    fn emit(&mut self, percent: u32, status: &str, force: bool) {
        if !force && self.last_emit.elapsed() < Duration::from_millis(120) {
            return;
        }
        self.last_emit = Instant::now();
        let event = serde_json::json!({
            "event": "progress",
            "percent": percent.min(100),
            "status": status,
        });
        println!("{event}");
        let _ = std::io::stdout().flush();
    }
}

pub fn run(arguments: &[String]) -> i32 {
    let mode = match value_of(arguments, "--mode").as_deref() {
        Some("leftover") => "leftover",
        Some("empty") => "empty",
        _ => {
            emit_error("Missing or unsupported --mode for cleanup-scan.");
            return 1;
        }
    };

    let result = if mode == "leftover" {
        let active_names = match value_of(arguments, "--active-names") {
            Some(path) => read_active_names(&path),
            None => Vec::new(),
        };
        scan_leftover(&active_names)
    } else {
        let drive = match value_of(arguments, "--drive") {
            Some(path) => path,
            None => {
                emit_error("Missing --drive for empty folder scan.");
                return 1;
            }
        };
        scan_empty_folders(&drive)
    };

    match result {
        Ok(items) => {
            for item in items {
                let event = serde_json::json!({
                    "event": "item",
                    "item": item,
                });
                println!("{event}");
            }
            let event = serde_json::json!({ "event": "done" });
            println!("{event}");
            let _ = std::io::stdout().flush();
            0
        }
        Err(error) => {
            emit_error(&error);
            1
        }
    }
}

fn scan_leftover(active_names: &[String]) -> Result<Vec<CleanupItem>, String> {
    let matcher = Matcher::new(active_names);
    let skip_names = leftover_skip_names();
    let processes = running_process_paths();
    let roots = leftover_roots();
    let temp_roots = temp_roots();
    let total_segments = roots.len() + usize::from(!temp_roots.is_empty());
    let mut state = ScanState {
        results: Vec::new(),
        visited: 0,
        top_level_index: 0,
        top_level_count: 1,
        top_level_start: 0,
        progresses: Progress::new(),
        processes,
    };
    state
        .progresses
        .emit(0, "Preparing cleanup scan...", true);

    for (segment_index, (label, root)) in roots.iter().enumerate() {
        if !root.is_dir() {
            continue;
        }
        let children: Vec<PathBuf> = read_children(root);
        let total_children = children.len().max(1);
        for (child_index, child) in children.iter().enumerate() {
            let percent = segment_percent(segment_index, child_index, total_children, total_segments);
            state.progresses.emit(percent, &format!("Scanning {label}..."), false);

            if count_category(&state.results, "APP_DATA") >= MAX_LEFTOVER_ITEMS {
                continue;
            }
            let Some(metadata) = read_metadata(child) else {
                continue;
            };
            if !metadata.is_dir() || is_reparse(&metadata) || is_system(&metadata) {
                continue;
            }
            let Some(name) = child.file_name().and_then(|value| value.to_str()) else {
                continue;
            };
            let normalized = normalize_name(name);
            if normalized.is_empty()
                || skip_names.contains(&normalized)
                || matcher.matches(name)
            {
                continue;
            }

            state
                .progresses
                .emit(percent, &format!("Measuring {name}..."), false);
            let measurement = measure(child);
            let (safety, safety_reason) = assess_safety(
                child,
                "APP_DATA",
                measurement.newest_modified,
                &state.processes,
            );
            state.results.push(CleanupItem {
                path: child.to_string_lossy().to_string(),
                name: name.to_string(),
                category: "APP_DATA",
                root_label: label.clone(),
                size_bytes: measurement.size_bytes,
                file_count: measurement.file_count,
                folder_count: measurement.folder_count,
                last_modified_epoch_ms: measurement.newest_modified,
                is_directory: true,
                reason: "No installed application or driver matches this folder name.",
                safety,
                safety_reason,
            });
        }
    }

    if !temp_roots.is_empty() {
        scan_temp_entries(&temp_roots, roots.len(), total_segments, &mut state);
    }

    state
        .progresses
        .emit(97, "Finalizing results...", true);
    state.results.sort_by(|a, b| {
        b.size_bytes
            .cmp(&a.size_bytes)
            .then_with(|| a.category.cmp(b.category))
            .then_with(|| a.name.to_lowercase().cmp(&b.name.to_lowercase()))
    });
    Ok(state.results)
}

fn scan_temp_entries(
    roots: &[(String, PathBuf)],
    segment_index: usize,
    total_segments: usize,
    state: &mut ScanState,
) {
    let cutoff = SystemTime::now()
        .checked_sub(TEMP_MIN_AGE)
        .and_then(epoch_millis)
        .unwrap_or(0);

    for (label, root) in roots {
        if !root.is_dir() {
            continue;
        }
        let children = read_children(root);
        let total_children = children.len().max(1);
        for (child_index, child) in children.iter().enumerate() {
            let percent =
                segment_percent(segment_index, child_index, total_children, total_segments);
            state
                .progresses
                .emit(percent, &format!("Scanning {label}..."), false);

            if count_category(&state.results, "TEMP") >= MAX_TEMP_ITEMS {
                continue;
            }
            let Some(metadata) = read_metadata(child) else {
                continue;
            };
            if is_reparse(&metadata) {
                continue;
            }
            let modified = metadata.modified().ok().and_then(epoch_millis).unwrap_or(0);
            if modified > cutoff {
                continue;
            }
            let Some(name) = child.file_name().and_then(|value| value.to_str()) else {
                continue;
            };

            let measurement = if metadata.is_dir() {
                measure(child)
            } else {
                Measurement {
                    size_bytes: metadata.len(),
                    file_count: 1,
                    folder_count: 0,
                    newest_modified: Some(modified),
                }
            };
            let (safety, safety_reason) =
                assess_safety(child, "TEMP", measurement.newest_modified, &state.processes);
            state.results.push(CleanupItem {
                path: child.to_string_lossy().to_string(),
                name: name.to_string(),
                category: "TEMP",
                root_label: label.clone(),
                size_bytes: measurement.size_bytes,
                file_count: measurement.file_count,
                folder_count: measurement.folder_count,
                last_modified_epoch_ms: measurement.newest_modified,
                is_directory: metadata.is_dir(),
                reason: "Temporary item untouched for more than 24 hours.",
                safety,
                safety_reason,
            });
        }
    }
}

fn scan_empty_folders(drive: &str) -> Result<Vec<CleanupItem>, String> {
    let root = PathBuf::from(drive);
    if !root.is_dir() {
        return Err(format!("The selected drive is not available: {drive}"));
    }

    let processes = running_process_paths();
    let mut state = ScanState {
        results: Vec::new(),
        visited: 0,
        top_level_index: 0,
        top_level_count: 1,
        top_level_start: 0,
        progresses: Progress::new(),
        processes,
    };
    let top_level: Vec<PathBuf> = read_children(&root)
        .into_iter()
        .filter(|path| {
            let Some(name) = path.file_name().and_then(|value| value.to_str()) else {
                return false;
            };
            !is_ignored_metadata(name)
                && read_metadata(path)
                    .map(|value| value.is_dir() && !is_reparse(&value))
                    .unwrap_or(false)
        })
        .collect();

    state.top_level_count = top_level.len().max(1);
    state
        .progresses
        .emit(0, "Preparing drive scan...", true);

    for (index, child) in top_level.iter().enumerate() {
        state.top_level_index = index;
        state.top_level_start = state.visited;
        let label = child
            .file_name()
            .and_then(|value| value.to_str())
            .unwrap_or("drive");
        state.progresses.emit(
            ((index as f64 / state.top_level_count as f64) * 90.0) as u32,
            &format!("Searching {label}..."),
            true,
        );

        let (has_files, empty_count) = scan_empty_tree(child, 1, &mut state);
        if !has_files {
            add_empty_item(child, &root.to_string_lossy(), empty_count, &mut state);
        }

        state.progresses.emit(
            ((((index + 1) as f64) / state.top_level_count as f64) * 90.0) as u32,
            &format!("Scanned {} folders...", state.visited),
            true,
        );
    }

    state
        .progresses
        .emit(97, "Finalizing results...", true);
    state
        .results
        .sort_by(|a, b| a.path.to_lowercase().cmp(&b.path.to_lowercase()));
    state.results.truncate(MAX_EMPTY_ITEMS);
    Ok(state.results)
}

fn scan_empty_tree(directory: &Path, depth: usize, state: &mut ScanState) -> (bool, u32) {
    state.visited += 1;
    let percent = {
        let slot = 90.0 / state.top_level_count.max(1) as f64;
        let scanned = state.visited.saturating_sub(state.top_level_start) as f64;
        let fraction = 1.0 - (-scanned / 2_500.0).exp();
        (((state.top_level_index as f64 + fraction) * slot) as u32).min(90)
    };
    state.progresses.emit(
        percent,
        &format!("Searching {}...", directory.display()),
        false,
    );

    if state.results.len() >= MAX_EMPTY_ITEMS
        || state.visited > MAX_VISITED
        || depth > MAX_DEPTH
    {
        return (true, 0);
    }

    let Some(metadata) = read_metadata(directory) else {
        return (true, 0);
    };
    if is_reparse(&metadata)
        || is_system(&metadata)
        || should_skip_empty_directory(directory)
    {
        return (true, 0);
    }

    let children = read_children(directory);
    if children.is_empty() {
        return (false, 1);
    }

    let mut has_files = false;
    let mut empty_children: Vec<(PathBuf, u32)> = Vec::new();

    for child in children {
        let Some(name) = child.file_name().and_then(|value| value.to_str()) else {
            continue;
        };
        if is_ignored_metadata(name) {
            continue;
        }
        let Some(metadata) = read_metadata(&child) else {
            has_files = true;
            continue;
        };
        if is_reparse(&metadata) {
            has_files = true;
            continue;
        }
        if metadata.is_dir() {
            if is_system(&metadata) || should_skip_empty_directory(&child) {
                has_files = true;
                continue;
            }
            let (child_has_files, child_empty) = scan_empty_tree(&child, depth + 1, state);
            if child_has_files {
                has_files = true;
            } else {
                empty_children.push((child, child_empty));
            }
        } else {
            has_files = true;
        }
    }

    if !has_files {
        let count = 1 + empty_children.iter().map(|(_, value)| *value).sum::<u32>();
        return (false, count);
    }

    for (child, count) in empty_children {
        add_empty_item(&child, "", count, state);
    }
    (true, 0)
}

fn add_empty_item(
    path: &Path,
    drive_label: &str,
    empty_count: u32,
    state: &mut ScanState,
) {
    if state.results.len() >= MAX_EMPTY_ITEMS {
        return;
    }
    let Some(metadata) = read_metadata(path) else {
        return;
    };
    let modified = metadata.modified().ok().and_then(epoch_millis);
    let (safety, safety_reason) = assess_safety(path, "EMPTY_FOLDER", modified, &state.processes);
    state.results.push(CleanupItem {
        path: path.to_string_lossy().to_string(),
        name: path
            .file_name()
            .and_then(|value| value.to_str())
            .unwrap_or("folder")
            .to_string(),
        category: "EMPTY_FOLDER",
        root_label: drive_label.to_string(),
        size_bytes: 0,
        file_count: 0,
        folder_count: empty_count.max(1),
        last_modified_epoch_ms: modified,
        is_directory: true,
        reason: "This folder and all of its subfolders contain no files.",
        safety,
        safety_reason,
    });
}

struct Measurement {
    size_bytes: u64,
    file_count: u32,
    folder_count: u32,
    newest_modified: Option<u64>,
}

fn measure(root: &Path) -> Measurement {
    let mut size_bytes = 0u64;
    let mut file_count = 0u32;
    let mut folder_count = 0u32;
    let mut newest_modified: Option<u64> = None;
    let mut visited = 0usize;

    for entry in WalkDir::new(root)
        .follow_links(false)
        .into_iter()
        .filter_entry(|entry| {
            entry.depth() == 0
                || read_metadata(entry.path())
                    .map(|value| !is_reparse(&value) && !is_system(&value))
                    .unwrap_or(false)
        })
        .flatten()
    {
        if entry.depth() == 0 {
            continue;
        }
        if visited >= MAX_MEASURED_ENTRIES {
            break;
        }
        visited += 1;
        let Some(metadata) = read_metadata(entry.path()) else {
            continue;
        };
        if let Some(modified) = metadata.modified().ok().and_then(epoch_millis) {
            newest_modified = Some(newest_modified.map_or(modified, |old| old.max(modified)));
        }
        if metadata.is_dir() {
            folder_count += 1;
        } else {
            size_bytes = size_bytes.saturating_add(metadata.len());
            file_count += 1;
        }
    }

    Measurement {
        size_bytes,
        file_count,
        folder_count,
        newest_modified,
    }
}

fn assess_safety(
    path: &Path,
    category: &str,
    newest_modified: Option<u64>,
    processes: &[String],
) -> (&'static str, String) {
    if let Some(process) = process_using(path, processes) {
        return ("IN_USE", format!("Currently used by {process}."));
    }

    let now = now_millis();
    let Some(modified) = newest_modified else {
        return (
            "RECENTLY_USED",
            "Activity timestamps are unavailable. Review this item before removing it."
                .to_string(),
        );
    };
    let age_days = now.saturating_sub(modified) / 86_400_000;
    let safe_after = match category {
        "TEMP" => TEMP_SAFE_DAYS,
        "EMPTY_FOLDER" => EMPTY_SAFE_DAYS,
        _ => APP_DATA_SAFE_DAYS,
    };

    if age_days >= safe_after as u64 {
        (
            "SAFE",
            format!(
                "No running process uses this item and it has been inactive for {age_days} days."
            ),
        )
    } else if age_days <= 1 {
        (
            "RECENTLY_USED",
            "Modified in the last 24 hours. Review this item before removing it.".to_string(),
        )
    } else {
        (
            "RECENTLY_USED",
            format!("Last modified {age_days} days ago. Review this item before removing it."),
        )
    }
}

fn process_using(path: &Path, processes: &[String]) -> Option<String> {
    let normalized = normalize_path(&path.to_string_lossy());
    if normalized.is_empty() {
        return None;
    }
    processes.iter().find_map(|process| {
        if process == &normalized || process.starts_with(&format!("{normalized}\\")) {
            Some(
                Path::new(process)
                    .file_name()
                    .and_then(|value| value.to_str())
                    .unwrap_or(process)
                    .to_string(),
            )
        } else {
            None
        }
    })
}

fn running_process_paths() -> Vec<String> {
    let mut system = match System::new() {
        Ok(system) => system,
        Err(_) => return Vec::new(),
    };
    system.refresh_processes(ProcessesToUpdate::All, true);
    let mut paths: Vec<String> = system
        .processes()
        .values()
        .filter_map(|process| process.exe())
        .map(|path| normalize_path(&path.to_string_lossy()))
        .filter(|path| !path.is_empty())
        .collect();
    paths.sort();
    paths.dedup();
    paths
}

fn leftover_roots() -> Vec<(String, PathBuf)> {
    let mut roots: Vec<(String, PathBuf)> = Vec::new();
    let mut seen: HashSet<String> = HashSet::new();

    let mut add = |label: &str, value: Option<std::ffi::OsString>| {
        let Some(value) = value else {
            return;
        };
        let path = PathBuf::from(value);
        if !path.is_dir() {
            return;
        }
        let key = path.to_string_lossy().to_lowercase();
        if seen.insert(key) {
            roots.push((label.to_string(), path));
        }
    };

    add("Local AppData", std::env::var_os("LOCALAPPDATA"));
    add("Roaming AppData", std::env::var_os("APPDATA"));
    if let Some(local) = std::env::var_os("LOCALAPPDATA") {
        let local_low = PathBuf::from(local)
            .parent()
            .map(|parent| parent.join("LocalLow"));
        add("LocalLow", local_low.map(|path| path.into_os_string()));
    }
    add("ProgramData", std::env::var_os("ProgramData"));
    roots
}

fn temp_roots() -> Vec<(String, PathBuf)> {
    let mut roots: Vec<(String, PathBuf)> = Vec::new();
    let mut seen: HashSet<String> = HashSet::new();
    for variable in ["TEMP", "TMP"] {
        let Some(value) = std::env::var_os(variable) else {
            continue;
        };
        let path = PathBuf::from(value);
        if !path.is_dir() {
            continue;
        }
        let key = path.to_string_lossy().to_lowercase();
        if seen.insert(key) {
            roots.push(("User Temp".to_string(), path));
        }
    }
    roots
}

fn read_active_names(path: &str) -> Vec<String> {
    fs::read_to_string(path)
        .map(|contents| {
            contents
                .lines()
                .map(str::trim)
                .filter(|line| !line.is_empty())
                .map(ToOwned::to_owned)
                .collect()
        })
        .unwrap_or_default()
}

fn read_children(directory: &Path) -> Vec<PathBuf> {
    fs::read_dir(directory)
        .map(|entries| entries.flatten().map(|entry| entry.path()).collect())
        .unwrap_or_default()
}

fn read_metadata(path: &Path) -> Option<Metadata> {
    fs::symlink_metadata(path).ok()
}

fn is_reparse(metadata: &Metadata) -> bool {
    file_attributes(metadata) & FILE_ATTRIBUTE_REPARSE_POINT != 0
}

fn is_system(metadata: &Metadata) -> bool {
    file_attributes(metadata) & FILE_ATTRIBUTE_SYSTEM != 0
}

#[cfg(windows)]
fn file_attributes(metadata: &Metadata) -> u32 {
    use std::os::windows::fs::MetadataExt;
    metadata.file_attributes()
}

#[cfg(not(windows))]
fn file_attributes(_metadata: &Metadata) -> u32 {
    0
}

fn is_ignored_metadata(name: &str) -> bool {
    matches!(
        name.to_lowercase().as_str(),
        "desktop.ini" | "thumbs.db" | "ehthumbs.db" | ".ds_store"
    )
}

fn should_skip_empty_directory(path: &Path) -> bool {
    let Some(name) = path.file_name().and_then(|value| value.to_str()) else {
        return true;
    };
    let lower = name.to_lowercase();
    lower.starts_with('$') || empty_scan_protected_names().contains(lower.as_str())
}

fn leftover_skip_names() -> HashSet<String> {
    [
        "microsoft",
        "packages",
        "temp",
        "tmp",
        "programs",
        "virtualstore",
        "connecteddevicesplatform",
        "comms",
        "d3dscache",
        "placeholdertilelogofolder",
        "publishers",
        "activesync",
        "elevateddiagnostics",
        "application data",
        "history",
        "temporary internet files",
        "crashdumps",
        "package cache",
        "nuget",
        "npm",
        "npm-cache",
        "pip",
        "yarn",
        "pnpm",
        "pnpm-store",
        "m2",
        "gradle",
        "docker",
        "wsl",
        "windowsapps",
        "microsoft edge",
        "edge",
        "office",
        "onedrive",
        "cache",
        "logs",
        "log",
        "config",
        "configs",
        "settings",
        "resources",
        "assets",
        "bin",
        "lib",
        "libs",
        "share",
        "plugins",
        "extensions",
        "updates",
        "installer",
        "installers",
        "setup",
    ]
    .iter()
    .map(|value| normalize_name(value))
    .collect()
}

fn empty_scan_protected_names() -> &'static HashSet<&'static str> {
    use std::sync::OnceLock;
    static NAMES: OnceLock<HashSet<&'static str>> = OnceLock::new();
    NAMES.get_or_init(|| {
        [
            "windows",
            "system32",
            "syswow64",
            "winsxs",
            "servicing",
            "driverstore",
            "systemapps",
            "systemresources",
            "assembly",
            "microsoft.net",
            "$recycle.bin",
            "system volume information",
            "recovery",
            "boot",
            "efi",
            "perflogs",
            "config.msi",
            "msocache",
            "$windows.~bt",
            "$windows.~ws",
            "$sysreset",
            "microsoft",
            "windows defender",
            "windows nt",
            "internet explorer",
            "common files",
            "installshield installation information",
            "package cache",
            "packages",
            "temp",
            "tmp",
        ]
        .into_iter()
        .collect()
    })
}

struct Matcher {
    names: HashSet<String>,
    tokens: HashSet<String>,
}

impl Matcher {
    fn new(names: &[String]) -> Self {
        let normalized: HashSet<String> = names
            .iter()
            .map(|name| normalize_name(name))
            .filter(|name| name.len() >= 3)
            .collect();
        let tokens: HashSet<String> = names
            .iter()
            .flat_map(|name| tokenize(name))
            .filter(|token| token.len() >= 4 && !is_stop_word(token))
            .collect();
        Self {
            names: normalized,
            tokens,
        }
    }

    fn matches(&self, folder: &str) -> bool {
        let normalized = normalize_name(folder);
        if normalized.is_empty() {
            return false;
        }
        if normalized.len() >= 3
            && !is_stop_word(&normalized)
            && self.names.iter().any(|active| {
                active == &normalized
                    || (normalized.len() >= 4 && active.starts_with(&normalized))
                    || (normalized.len() >= 5 && active.contains(&normalized))
                    || (active.len() >= 4 && normalized.starts_with(active))
            })
        {
            return true;
        }

        tokenize(folder)
            .into_iter()
            .filter(|token| token.len() >= 4 && !is_stop_word(token))
            .any(|token| self.tokens.contains(&token))
    }
}

fn is_stop_word(value: &str) -> bool {
    matches!(
        value,
        "update"
            | "updates"
            | "installer"
            | "installers"
            | "install"
            | "setup"
            | "program"
            | "programs"
            | "system"
            | "systems"
            | "software"
            | "driver"
            | "drivers"
            | "service"
            | "services"
            | "common"
            | "data"
            | "cache"
            | "caches"
            | "temp"
            | "temporary"
            | "local"
            | "roaming"
            | "package"
            | "packages"
            | "tool"
            | "tools"
            | "app"
            | "apps"
            | "application"
            | "applications"
            | "client"
            | "edition"
            | "version"
            | "runtime"
            | "library"
            | "libraries"
            | "framework"
            | "support"
            | "assistant"
            | "helper"
            | "manager"
            | "launcher"
            | "media"
            | "player"
            | "viewer"
            | "reader"
            | "editor"
            | "browser"
            | "suite"
            | "office"
            | "corporation"
            | "company"
            | "limited"
            | "inc"
            | "llc"
            | "gmbh"
            | "technology"
            | "technologies"
            | "network"
            | "networks"
            | "security"
            | "developer"
            | "development"
            | "desktop"
            | "windows"
            | "x86"
            | "x64"
            | "bin"
            | "lib"
            | "libs"
            | "share"
            | "resources"
            | "assets"
            | "config"
            | "configs"
            | "settings"
            | "logs"
            | "log"
            | "plugins"
            | "extensions"
            | "crash"
            | "reports"
    )
}

fn normalize_name(value: &str) -> String {
    value
        .to_lowercase()
        .chars()
        .filter(|character| character.is_alphanumeric())
        .collect()
}

fn tokenize(value: &str) -> Vec<String> {
    value
        .to_lowercase()
        .split(|character: char| !character.is_ascii_alphanumeric())
        .filter(|token| !token.is_empty())
        .map(ToOwned::to_owned)
        .collect()
}

fn normalize_path(value: &str) -> String {
    value
        .to_lowercase()
        .replace('/', "\\")
        .trim_end_matches('\\')
        .to_string()
}

fn segment_percent(
    segment_index: usize,
    item_index: usize,
    item_count: usize,
    total_segments: usize,
) -> u32 {
    if total_segments == 0 {
        return 0;
    }
    let fraction =
        (segment_index as f64 + item_index as f64 / item_count.max(1) as f64)
            / total_segments as f64;
    ((fraction * 85.0) as u32).min(85)
}

fn count_category(items: &[CleanupItem], category: &str) -> usize {
    items.iter().filter(|item| item.category == category).count()
}

fn now_millis() -> u64 {
    epoch_millis(SystemTime::now()).unwrap_or(0)
}

fn epoch_millis(time: SystemTime) -> Option<u64> {
    time.duration_since(UNIX_EPOCH)
        .ok()
        .map(|duration| duration.as_millis() as u64)
}

fn value_of(arguments: &[String], key: &str) -> Option<String> {
    arguments
        .iter()
        .position(|argument| argument == key)
        .and_then(|index| arguments.get(index + 1))
        .cloned()
}

fn emit_error(message: &str) {
    let event = serde_json::json!({ "event": "error", "message": message });
    println!("{event}");
    let _ = std::io::stdout().flush();
}

