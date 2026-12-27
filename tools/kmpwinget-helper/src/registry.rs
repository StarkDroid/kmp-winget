use std::path::PathBuf;
use std::time::{SystemTime, UNIX_EPOCH};
use windows::core::HSTRING;
use windows::Win32::Foundation::{ERROR_FILE_NOT_FOUND, ERROR_SUCCESS};
use windows::Win32::System::Registry::{
    RegDeleteKeyW, RegDeleteTreeW, HKEY, HKEY_CURRENT_USER, HKEY_LOCAL_MACHINE,
};

const ALLOWED_KEY_PREFIXES: &[(&str, &str)] = &[
    ("HKLM", "software\\microsoft\\windows\\currentversion\\uninstall\\"),
    (
        "HKLM",
        "software\\wow6432node\\microsoft\\windows\\currentversion\\uninstall\\",
    ),
    ("HKCU", "software\\microsoft\\windows\\currentversion\\uninstall\\"),
];

pub fn run(arguments: &[String]) -> i32 {
    let hive_name = value_of(arguments, "--hive").unwrap_or_default();
    let (hive_id, hive) = match hive_name.to_ascii_uppercase().as_str() {
        "HKLM" | "HKEY_LOCAL_MACHINE" => ("HKLM", HKEY_LOCAL_MACHINE),
        "HKCU" | "HKEY_CURRENT_USER" => ("HKCU", HKEY_CURRENT_USER),
        _ => {
            print_result(
                arguments,
                false,
                "Unsupported registry hive for registry-delete.",
            );
            return 1;
        }
    };

    let key = value_of(arguments, "--key").unwrap_or_default();
    if !is_allowed_key(hive_id, &key) {
        print_result(
            arguments,
            false,
            "Refusing to delete a registry key outside the uninstall roots.",
        );
        return 1;
    }

    let elevated = arguments.iter().any(|argument| argument == "--elevated");
    if hive_id == "HKLM" && !elevated {
        return run_elevated(hive_id, &key);
    }

    delete_key(arguments, hive, &key)
}

fn run_elevated(hive_id: &str, key: &str) -> i32 {
    let result_file = unique_result_path();
    let child_arguments = vec![
        "registry-delete".to_string(),
        "--elevated".to_string(),
        "--hive".to_string(),
        hive_id.to_string(),
        "--key".to_string(),
        key.to_string(),
        "--result".to_string(),
        result_file.to_string_lossy().to_string(),
    ];

    match crate::elevation::run_elevated(&child_arguments) {
        Ok(exit_code) => match std::fs::read_to_string(&result_file) {
            Ok(contents) if !contents.trim().is_empty() => {
                let _ = std::fs::remove_file(&result_file);
                print!("{contents}");
                if exit_code == 0 { 0 } else { 1 }
            }
            _ => {
                let _ = std::fs::remove_file(&result_file);
                print_json(&serde_json::json!({
                    "success": false,
                    "message": if exit_code == 0 {
                        "The elevated helper returned no result."
                    } else {
                        "The elevated helper could not remove the uninstall entry."
                    },
                }));
                1
            }
        },
        Err(error) => {
            print_json(&serde_json::json!({
                "success": false,
                "message": error,
            }));
            1
        }
    }
}

fn delete_key(arguments: &[String], hive: HKEY, key: &str) -> i32 {
    let key_wide = HSTRING::from(key);

    let tree_status = unsafe { RegDeleteTreeW(hive, &key_wide) };
    if tree_status != ERROR_SUCCESS && tree_status != ERROR_FILE_NOT_FOUND {
        print_result(
            arguments,
            false,
            &format!(
                "Windows could not remove the uninstall entry (error {}).",
                tree_status.0
            ),
        );
        return 1;
    }

    let key_status = unsafe { RegDeleteKeyW(hive, &key_wide) };
    if key_status != ERROR_SUCCESS && key_status != ERROR_FILE_NOT_FOUND {
        print_result(
            arguments,
            false,
            &format!(
                "Windows could not remove the uninstall entry (error {}).",
                key_status.0
            ),
        );
        return 1;
    }

    print_result(arguments, true, "Removed the uninstall entry.");
    0
}

fn is_allowed_key(hive: &str, key: &str) -> bool {
    if key.is_empty() || key.contains('\0') || key.ends_with('\\') {
        return false;
    }
    let lowered = key.to_ascii_lowercase();
    ALLOWED_KEY_PREFIXES
        .iter()
        .any(|(allowed_hive, prefix)| {
            *allowed_hive == hive && lowered.starts_with(prefix) && lowered.len() > prefix.len()
        })
}

fn value_of(arguments: &[String], key: &str) -> Option<String> {
    arguments
        .iter()
        .position(|argument| argument == key)
        .and_then(|index| arguments.get(index + 1))
        .cloned()
}

fn print_result(arguments: &[String], success: bool, message: &str) {
    let json = serde_json::json!({
        "success": success,
        "message": message,
    });
    let serialized = json.to_string();
    if let Some(path) = value_of(arguments, "--result").map(PathBuf::from) {
        if let Some(parent) = path.parent() {
            let _ = std::fs::create_dir_all(parent);
        }
        let _ = std::fs::write(path, &serialized);
    }
    println!("{serialized}");
}

fn print_json(value: &serde_json::Value) {
    println!("{value}");
}

fn unique_result_path() -> PathBuf {
    let stamp = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|duration| duration.as_millis())
        .unwrap_or(0);
    std::env::temp_dir().join(format!(
        "kmpwinget-registry-{}-{}.json",
        std::process::id(),
        stamp
    ))
}
