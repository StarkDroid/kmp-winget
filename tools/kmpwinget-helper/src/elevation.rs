use std::path::PathBuf;
use windows::core::{HSTRING, PCWSTR};
use windows::Win32::Foundation::CloseHandle;
use windows::Win32::System::Threading::{GetExitCodeProcess, WaitForSingleObject};
use windows::Win32::UI::Shell::{
    ShellExecuteExW, SEE_MASK_NOCLOSEPROCESS, SHELLEXECUTEINFOW,
};
use windows::Win32::UI::WindowsAndMessaging::SW_HIDE;

pub fn run_elevated(arguments: &[String]) -> Result<u32, String> {
    let executable = std::env::current_exe()
        .map_err(|error| format!("Could not locate the helper executable: {error}"))?;
    let parameters = arguments
        .iter()
        .map(|argument| quote_argument(argument))
        .collect::<Vec<_>>()
        .join(" ");

    run_shell_execute(&executable, &parameters)
}

fn run_shell_execute(executable: &PathBuf, parameters: &str) -> Result<u32, String> {
    let verb = HSTRING::from("runas");
    let file = HSTRING::from(executable.as_os_str());
    let parameters = HSTRING::from(parameters);

    let mut info = SHELLEXECUTEINFOW {
        cbSize: std::mem::size_of::<SHELLEXECUTEINFOW>() as u32,
        fMask: SEE_MASK_NOCLOSEPROCESS,
        lpVerb: PCWSTR(verb.as_ptr()),
        lpFile: PCWSTR(file.as_ptr()),
        lpParameters: PCWSTR(parameters.as_ptr()),
        nShow: SW_HIDE.0,
        ..Default::default()
    };

    unsafe { ShellExecuteExW(&mut info) }
        .map_err(|error| format!("Administrator approval was cancelled or unavailable: {error}"))?;

    if info.hProcess.is_invalid() {
        return Err("The elevated helper did not start.".to_string());
    }

    unsafe { WaitForSingleObject(info.hProcess, u32::MAX) };
    let mut exit_code = 0u32;
    let _ = unsafe { GetExitCodeProcess(info.hProcess, &mut exit_code) };
    let _ = unsafe { CloseHandle(info.hProcess) };
    Ok(exit_code)
}

fn quote_argument(argument: &str) -> String {
    if !argument.contains([' ', '\t', '"']) {
        return argument.to_string();
    }
    let mut quoted = String::with_capacity(argument.len() + 2);
    quoted.push('"');
    let mut backslashes = 0;
    for character in argument.chars() {
        if character == '\\' {
            backslashes += 1;
        } else if character == '"' {
            quoted.push_str(&"\\".repeat(backslashes + 1));
            quoted.push('"');
            backslashes = 0;
        } else {
            quoted.push_str(&"\\".repeat(backslashes));
            backslashes = 0;
            quoted.push(character);
        }
    }
    quoted.push_str(&"\\".repeat(backslashes));
    quoted.push('"');
    quoted
}
