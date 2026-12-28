mod cleanup;
mod elevation;
mod registry;
mod wua;

use serde::Serialize;
use std::path::PathBuf;
use std::time::{SystemTime, UNIX_EPOCH};

#[derive(Serialize)]
struct SearchResponse {
    updates: Vec<wua::DriverUpdate>,
}

fn main() {
    let arguments: Vec<String> = std::env::args().skip(1).collect();
    let command = arguments.first().map(String::as_str).unwrap_or("");

    let exit_code = match command {
        "wua-search" => run_wua_search(),
        "wua-install" => run_wua_install(&arguments[1..]),
        "cleanup-scan" => cleanup::run(&arguments[1..]),
        "registry-delete" => registry::run(&arguments[1..]),
        _ => {
            eprintln!(
                "Usage: kmpwinget-helper <wua-search|wua-install|cleanup-scan|registry-delete> [options]"
            );
            2
        }
    };

    std::process::exit(exit_code);
}

fn run_wua_search() -> i32 {
    match wua::search_driver_updates() {
        Ok(updates) => {
            print_json(&SearchResponse { updates });
            0
        }
        Err(error) => {
            println!(
                "{}",
                serde_json::json!({ "error": format!("Windows Update search failed: {error}") })
            );
            1
        }
    }
}

fn run_wua_install(arguments: &[String]) -> i32 {
    let update_id = match value_of(arguments, "--id") {
        Some(value) => value,
        None => {
            print_json(&serde_json::json!({
                "success": false,
                "message": "Missing --id for wua-install.",
            }));
            return 1;
        }
    };
    let revision = value_of(arguments, "--revision")
        .and_then(|value| value.parse::<i32>().ok())
        .unwrap_or(0);
    let elevated = arguments.iter().any(|argument| argument == "--elevated");
    let result_path = value_of(arguments, "--result").map(PathBuf::from);

    if !elevated {
        let result_file = result_path.unwrap_or_else(unique_result_path);
        let child_arguments = vec![
            "wua-install".to_string(),
            "--elevated".to_string(),
            "--id".to_string(),
            update_id,
            "--revision".to_string(),
            revision.to_string(),
            "--result".to_string(),
            result_file.to_string_lossy().to_string(),
        ];

        match elevation::run_elevated(&child_arguments) {
            Ok(_) => match std::fs::read_to_string(&result_file) {
                Ok(contents) if !contents.trim().is_empty() => {
                    let _ = std::fs::remove_file(&result_file);
                    print!("{contents}");
                    return if contents.contains("\"success\":true") { 0 } else { 1 };
                }
                _ => {
                    let _ = std::fs::remove_file(&result_file);
                    print_json(&serde_json::json!({
                        "success": false,
                        "message": "Administrator approval was cancelled or the elevated helper returned no result.",
                        "details": null,
                        "rebootRequired": false,
                        "logOutput": "",
                    }));
                    return 1;
                }
            },
            Err(error) => {
                print_json(&serde_json::json!({
                    "success": false,
                    "message": error,
                    "details": null,
                    "rebootRequired": false,
                    "logOutput": "",
                }));
                return 1;
            }
        }
    }

    match wua::install_driver_update(&update_id, revision) {
        Ok(outcome) => {
            let json = serde_json::to_string(&outcome).unwrap_or_else(|_| "{}".to_string());
            if let Some(path) = result_path {
                if let Some(parent) = path.parent() {
                    let _ = std::fs::create_dir_all(parent);
                }
                let _ = std::fs::write(path, &json);
            }
            println!("{json}");
            if outcome.success { 0 } else { 1 }
        }
        Err(error) => {
            let json = serde_json::json!({
                "success": false,
                "message": format!("Driver update installation failed: {error}"),
                "details": null,
                "rebootRequired": false,
                "logOutput": "",
            });
            if let Some(path) = result_path {
                if let Some(parent) = path.parent() {
                    let _ = std::fs::create_dir_all(parent);
                }
                let _ = std::fs::write(path, json.to_string());
            }
            print_json(&json);
            1
        }
    }
}

fn value_of(arguments: &[String], key: &str) -> Option<String> {
    arguments
        .iter()
        .position(|argument| argument == key)
        .and_then(|index| arguments.get(index + 1))
        .cloned()
}

fn print_json<T: Serialize>(value: &T) {
    match serde_json::to_string(value) {
        Ok(json) => println!("{json}"),
        Err(error) => println!(
            "{}",
            serde_json::json!({ "error": format!("Could not serialize helper output: {error}") })
        ),
    }
}

fn unique_result_path() -> PathBuf {
    let stamp = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|duration| duration.as_millis())
        .unwrap_or(0);
    std::env::temp_dir().join(format!(
        "kmpwinget-wua-{}-{}.json",
        std::process::id(),
        stamp
    ))
}
