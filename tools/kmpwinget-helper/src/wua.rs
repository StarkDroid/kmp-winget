use serde::Serialize;
use windows::core::{BSTR, Interface, Result as WinResult};
use windows::Win32::System::Com::{
    CoCreateInstance, CoInitializeEx, CoUninitialize, CLSCTX_INPROC_SERVER,
    COINIT_MULTITHREADED,
};
use windows::Win32::System::UpdateAgent::{
    IUpdateCollection, IUpdateSession, IWindowsDriverUpdate, UpdateCollection,
    UpdateSession,
};

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DriverUpdate {
    pub title: String,
    pub version: Option<String>,
    pub date: Option<String>,
    pub update_id: Option<String>,
    pub revision: Option<i32>,
}

#[derive(Debug, Clone, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct InstallOutcome {
    pub success: bool,
    pub message: String,
    pub details: Option<String>,
    pub reboot_required: bool,
    pub log_output: String,
}

struct ComGuard;

impl Drop for ComGuard {
    fn drop(&mut self) {
        unsafe { CoUninitialize() };
    }
}

fn init_com() -> WinResult<ComGuard> {
    unsafe { CoInitializeEx(None, COINIT_MULTITHREADED).ok()? };
    Ok(ComGuard)
}

fn create_session() -> WinResult<IUpdateSession> {
    unsafe { CoCreateInstance(&UpdateSession, None, CLSCTX_INPROC_SERVER) }
}

pub fn search_driver_updates() -> WinResult<Vec<DriverUpdate>> {
    let _com = init_com()?;
    let session = create_session()?;
    let searcher = unsafe { session.CreateUpdateSearcher()? };
    let criteria = BSTR::from("IsInstalled=0 and Type='Driver'");
    let result = unsafe { searcher.Search(&criteria)? };
    let updates = unsafe { result.Updates()? };
    let count = unsafe { updates.Count()? };
    let mut found = Vec::new();

    for index in 0..count {
        let update = unsafe { updates.get_Item(index)? };
        let title = unsafe { update.Title()?.to_string() };
        if title.trim().is_empty() {
            continue;
        }
        let identity = unsafe { update.Identity()? };
        let update_id = unsafe { identity.UpdateID()?.to_string() };
        let revision = unsafe { identity.RevisionNumber()? };
        let (version, date) = match update.cast::<IWindowsDriverUpdate>() {
            Ok(driver) => {
                let date = unsafe { driver.DriverVerDate() }
                    .ok()
                    .and_then(ole_date_to_ymd);
                (extract_version(&title), date)
            }
            Err(_) => (extract_version(&title), None),
        };

        found.push(DriverUpdate {
            title: title.replace(['\t', '\r', '\n'], " "),
            version,
            date,
            update_id: if update_id.is_empty() {
                None
            } else {
                Some(update_id)
            },
            revision: Some(revision),
        });
    }

    found.sort_by(|a, b| a.title.cmp(&b.title));
    found.dedup_by(|a, b| a.update_id == b.update_id && a.revision == b.revision);
    Ok(found)
}

pub fn install_driver_update(update_id: &str, revision: i32) -> WinResult<InstallOutcome> {
    let _com = init_com()?;
    let session = create_session()?;
    let searcher = unsafe { session.CreateUpdateSearcher()? };

    let target = match find_update(&searcher, "IsInstalled=0 and Type='Driver'", update_id, revision)? {
        Some(update) => update,
        None => {
            if find_update(&searcher, "IsInstalled=1 and Type='Driver'", update_id, revision)?.is_some() {
                return Ok(InstallOutcome {
                    success: true,
                    message: "The driver update is already installed.".to_string(),
                    details: Some("Windows Update reports this package as installed.".to_string()),
                    reboot_required: false,
                    log_output: String::new(),
                });
            }
            return Ok(InstallOutcome {
                success: false,
                message: "The selected driver update is no longer offered by Windows Update."
                    .to_string(),
                details: Some(
                    "Refresh the driver list and try again. The update may have been superseded or withdrawn."
                        .to_string(),
                ),
                reboot_required: false,
                log_output: String::new(),
            });
        }
    };

    let collection: IUpdateCollection =
        unsafe { CoCreateInstance(&UpdateCollection, None, CLSCTX_INPROC_SERVER)? };
    unsafe { collection.Add(&target)? };

    let already_downloaded = unsafe { target.IsDownloaded()?.as_bool() };
    if !already_downloaded {
        let downloader = unsafe { session.CreateUpdateDownloader()? };
        unsafe { downloader.SetUpdates(&collection)? };
        let download = unsafe { downloader.Download()? };
        let code = unsafe { download.ResultCode()? }.0;
        if code != 2 && code != 3 {
            let hresult = unsafe { download.HResult()? };
            return Ok(InstallOutcome {
                success: false,
                message: "Driver update download failed.".to_string(),
                details: Some(format!(
                    "Windows Update download result code {code}, HRESULT 0x{:08X}.",
                    hresult as u32
                )),
                reboot_required: false,
                log_output: String::new(),
            });
        }
    }

    let installer = unsafe { session.CreateUpdateInstaller()? };
    unsafe { installer.SetUpdates(&collection)? };
    let install = unsafe { installer.Install()? };
    let code = unsafe { install.ResultCode()? }.0;
    let hresult = unsafe { install.HResult()? };
    let reboot_required = unsafe { install.RebootRequired() }
        .map(|value| value.as_bool())
        .unwrap_or(false);

    if code == 2 || code == 3 {
        Ok(InstallOutcome {
            success: true,
            message: "Driver update installed successfully.".to_string(),
            details: Some(if reboot_required {
                "A system restart is required to finish the installation.".to_string()
            } else {
                "Windows Update Agent completed the driver installation.".to_string()
            }),
            reboot_required,
            log_output: format!("ResultCode={code}"),
        })
    } else {
        Ok(InstallOutcome {
            success: false,
            message: "Driver update installation failed.".to_string(),
            details: Some(format!(
                "Windows Update install result code {code}, HRESULT 0x{:08X}.",
                hresult as u32
            )),
            reboot_required,
            log_output: format!("ResultCode={code}"),
        })
    }
}

fn find_update(
    searcher: &windows::Win32::System::UpdateAgent::IUpdateSearcher,
    criteria: &str,
    update_id: &str,
    revision: i32,
) -> WinResult<Option<windows::Win32::System::UpdateAgent::IUpdate>> {
    let criteria = BSTR::from(criteria);
    let result = unsafe { searcher.Search(&criteria)? };
    let updates = unsafe { result.Updates()? };
    let count = unsafe { updates.Count()? };

    for index in 0..count {
        let update = unsafe { updates.get_Item(index)? };
        let identity = match unsafe { update.Identity() } {
            Ok(identity) => identity,
            Err(_) => continue,
        };
        let id = unsafe { identity.UpdateID() }
            .map(|value| value.to_string())
            .unwrap_or_default();
        let rev = unsafe { identity.RevisionNumber() }.unwrap_or(-1);
        if id.eq_ignore_ascii_case(update_id) && rev == revision {
            return Ok(Some(update));
        }
    }

    Ok(None)
}

fn ole_date_to_ymd(value: f64) -> Option<String> {
    if !value.is_finite() || value <= 0.0 {
        return None;
    }
    // OLE Automation dates count days from 1899-12-30.
    let unix_seconds = ((value - 25569.0) * 86_400.0).round() as i64;
    let days = unix_seconds.div_euclid(86_400);
    let (year, month, day) = civil_from_days(days);
    if year < 1980 || year > 2200 {
        return None;
    }
    Some(format!("{year:04}-{month:02}-{day:02}"))
}

fn civil_from_days(days_since_epoch: i64) -> (i32, u32, u32) {
    // Howard Hinnant's civil_from_days algorithm.
    let z = days_since_epoch + 719_468;
    let era = if z >= 0 { z } else { z - 146_096 } / 146_097;
    let doe = z - era * 146_097;
    let yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365;
    let mut year = yoe + era * 400;
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    let mp = (5 * doy + 2) / 153;
    let day = doy - (153 * mp + 2) / 5 + 1;
    let month = mp + if mp < 10 { 3 } else { -9 };
    year += if month <= 2 { 1 } else { 0 };
    (year as i32, month as u32, day as u32)
}

fn extract_version(title: &str) -> Option<String> {
    let mut best: Option<String> = None;
    let mut current = String::new();

    for character in title.chars().chain(std::iter::once(' ')) {
        if character.is_ascii_digit() || character == '.' {
            current.push(character);
        } else {
            if current.contains('.') && current.matches('.').count() >= 1 {
                let trimmed = current.trim_matches('.').to_string();
                if trimmed.split('.').all(|part| !part.is_empty()) {
                    best = Some(trimmed);
                }
            }
            current.clear();
        }
    }

    best
}
