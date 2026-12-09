#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]

use std::env;
use std::fs::{self, OpenOptions};
use std::io::Write;
use std::net::{SocketAddr, TcpStream};
use std::path::{Path, PathBuf};
use std::process::{Child, Command, Stdio};
use std::sync::Mutex;
use std::time::Duration;
use tauri::Manager;

const DEFAULT_DESKTOP_API_PORT: u16 = 18741;
const LOOPBACK_HOST: &str = "127.0.0.1";
const CLIENT_HEADER_VALUE: &str = "tauri-v2";

struct ManagedBackendState {
    port: u16,
    session_token: String,
    mode: String,
    remote_api_url: Option<String>,
    child: Mutex<Option<Child>>,
    log_path: PathBuf,
    diagnostic_error: Mutex<Option<String>>,
    jar_found: bool,
    java_available: bool,
}

#[derive(serde::Serialize)]
#[serde(rename_all = "camelCase")]
struct DesktopBootstrapSession {
    api_base_url: String,
    session_token: String,
    client_header: String,
    loopback_host: String,
    port: u16,
    mode: String,
    remote_api_url: Option<String>,
}

#[derive(serde::Serialize)]
#[serde(rename_all = "camelCase")]
struct DesktopBackendHealth {
    reachable: bool,
    managed_process_running: bool,
    api_base_url: String,
    port: u16,
    mode: String,
    log_path: String,
    diagnostic_error: Option<String>,
    jar_found: bool,
    java_available: bool,
}

fn generate_ephemeral_token() -> String {
    #[cfg(target_os = "windows")]
    {
        #[link(name = "advapi32")]
        extern "system" {
            #[link_name = "SystemFunction036"]
            fn RtlGenRandom(buffer: *mut u8, length: u32) -> u8;
        }
        let mut buf = [0u8; 32];
        if unsafe { RtlGenRandom(buf.as_mut_ptr(), buf.len() as u32) } != 0 {
            let hex: String = buf.iter().map(|b| format!("{b:02x}")).collect();
            return format!("kovian-desktop-{hex}");
        }

        if let Ok(output) = Command::new("powershell")
            .args([
                "-NoProfile",
                "-NonInteractive",
                "-Command",
                "$b = New-Object byte[] 32; (New-Object Security.Cryptography.RNGCryptoServiceProvider).GetBytes($b); [BitConverter]::ToString($b).Replace('-', '').ToLowerInvariant()",
            ])
            .output()
        {
            if output.status.success() {
                let candidate = String::from_utf8_lossy(&output.stdout).trim().to_string();
                if candidate.len() == 64
                    && candidate.bytes().all(|byte| byte.is_ascii_hexdigit())
                {
                    return format!("kovian-desktop-{candidate}");
                }
            }
        }
    }
    #[cfg(not(target_os = "windows"))]
    {
        if let Ok(mut file) = std::fs::File::open("/dev/urandom") {
            use std::io::Read;
            let mut buf = [0u8; 32];
            if file.read_exact(&mut buf).is_ok() {
                let hex: String = buf.iter().map(|b| format!("{b:02x}")).collect();
                return format!("kovian-desktop-{hex}");
            }
        }
    }
    panic!("CRITICAL SECURITY FAILURE: CSPRNG entropy source is unavailable. Insecure fallback based on timestamp/PID is strictly forbidden.");
}

fn resolve_data_dir() -> PathBuf {
    if let Ok(local_app_data) = env::var("LOCALAPPDATA") {
        let mut p = PathBuf::from(local_app_data);
        p.push("KOVIAN");
        return p;
    }
    let mut fallback = env::temp_dir();
    fallback.push("KOVIAN");
    fallback
}

fn is_loopback_port_listening(port: u16) -> bool {
    let addr = SocketAddr::from(([127, 0, 0, 1], port));
    TcpStream::connect_timeout(&addr, Duration::from_millis(350)).is_ok()
}

fn resolve_backend_jar_path() -> (PathBuf, bool) {
    if let Ok(override_path) = env::var("KOVIAN_DESKTOP_API_JAR") {
        let p = PathBuf::from(override_path);
        if p.is_file() {
            return (p, true);
        }
    }

    if let Ok(exe) = env::current_exe() {
        if let Some(exe_dir) = exe.parent() {
            let packaged_jar_candidates = [
                exe_dir
                    .join("_up_")
                    .join("artifacts")
                    .join("private-install")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir
                    .join("_up_")
                    .join("apps")
                    .join("api")
                    .join("target")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir.join("_up_").join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir
                    .join("resources")
                    .join("apps")
                    .join("api")
                    .join("target")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir
                    .join("resources")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir
                    .join("artifacts")
                    .join("private-install")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir
                    .join("apps")
                    .join("api")
                    .join("target")
                    .join("kovian-api-0.1.0-SNAPSHOT.jar"),
                exe_dir.join("kovian-api-0.1.0-SNAPSHOT.jar"),
            ];
            if let Some(jar) = packaged_jar_candidates
                .into_iter()
                .find(|candidate| candidate.is_file())
            {
                return (jar, true);
            }
        }
    }

    let dev_artifact = PathBuf::from("artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar");
    if dev_artifact.is_file() {
        return (dev_artifact, true);
    }

    let dev_path = PathBuf::from("apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar");
    if dev_path.is_file() {
        return (dev_path, true);
    }

    let local_data = resolve_data_dir()
        .join("bin")
        .join("kovian-api-0.1.0-SNAPSHOT.jar");
    if local_data.is_file() {
        return (local_data, true);
    }

    (dev_path, false)
}

fn resolve_java_executable_path() -> (PathBuf, bool) {
    if let Ok(override_java) = env::var("KOVIAN_DESKTOP_JAVA_HOME") {
        let p = PathBuf::from(override_java).join("bin").join("java.exe");
        if p.is_file() {
            return (p, true);
        }
    }

    if let Ok(exe) = env::current_exe() {
        if let Some(exe_dir) = exe.parent() {
            let runtime_candidates = [
                exe_dir
                    .join("_up_")
                    .join("artifacts")
                    .join("private-install")
                    .join("runtime")
                    .join("java-runtime")
                    .join("bin")
                    .join("java.exe"),
                exe_dir
                    .join("_up_")
                    .join("runtime")
                    .join("java-runtime")
                    .join("bin")
                    .join("java.exe"),
                exe_dir
                    .join("_up_")
                    .join("java-runtime")
                    .join("bin")
                    .join("java.exe"),
                exe_dir
                    .join("resources")
                    .join("runtime")
                    .join("bin")
                    .join("java.exe"),
                exe_dir
                    .join("resources")
                    .join("java-runtime")
                    .join("bin")
                    .join("java.exe"),
                exe_dir.join("runtime").join("bin").join("java.exe"),
                exe_dir.join("java-runtime").join("bin").join("java.exe"),
            ];
            if let Some(runtime) = runtime_candidates
                .into_iter()
                .find(|candidate| candidate.is_file())
            {
                return (runtime, true);
            }
        }
    }

    let dev_runtime = PathBuf::from("artifacts/private-install/runtime/java-runtime/bin/java.exe");
    if dev_runtime.exists() {
        return (dev_runtime, true);
    }

    let default_java = PathBuf::from("java");
    let available = Command::new(&default_java)
        .arg("-version")
        .output()
        .map(|output| output.status.success())
        .unwrap_or(false);
    (default_java, available)
}

fn is_postgres_server_responding(port: u16) -> bool {
    let addr = SocketAddr::from(([127, 0, 0, 1], port));
    if let Ok(mut stream) = TcpStream::connect_timeout(&addr, Duration::from_millis(500)) {
        let _ = stream.set_read_timeout(Some(Duration::from_millis(1000)));
        let _ = stream.set_write_timeout(Some(Duration::from_millis(500)));
        use std::io::{Read, Write};
        let ssl_probe: [u8; 8] = [0x00, 0x00, 0x00, 0x08, 0x04, 0xd2, 0x16, 0x2f];
        if stream.write_all(&ssl_probe).is_ok() {
            let mut resp = [0u8; 1];
            if let Ok(1) = stream.read(&mut resp) {
                return resp[0] == b'S' || resp[0] == b'N';
            }
        }
    }
    false
}

fn resolve_desktop_postgres_paths() -> (Option<PathBuf>, Option<PathBuf>) {
    let mut script_path = None;
    let mut compose_path = None;

    if let Ok(exe) = env::current_exe() {
        if let Some(exe_dir) = exe.parent() {
            let candidates_script = [
                exe_dir
                    .join("_up_")
                    .join("scripts")
                    .join("start-desktop-postgres.ps1"),
                exe_dir.join("_up_").join("start-desktop-postgres.ps1"),
                exe_dir
                    .join("resources")
                    .join("scripts")
                    .join("start-desktop-postgres.ps1"),
                exe_dir.join("resources").join("start-desktop-postgres.ps1"),
                exe_dir.join("scripts").join("start-desktop-postgres.ps1"),
                exe_dir.join("start-desktop-postgres.ps1"),
            ];
            for c in candidates_script {
                if c.exists() {
                    script_path = Some(c);
                    break;
                }
            }

            let candidates_compose = [
                exe_dir
                    .join("_up_")
                    .join("desktop")
                    .join("docker-compose.desktop-postgres.yml"),
                exe_dir
                    .join("_up_")
                    .join("docker-compose.desktop-postgres.yml"),
                exe_dir
                    .join("resources")
                    .join("desktop")
                    .join("docker-compose.desktop-postgres.yml"),
                exe_dir
                    .join("resources")
                    .join("docker-compose.desktop-postgres.yml"),
                exe_dir
                    .join("desktop")
                    .join("docker-compose.desktop-postgres.yml"),
                exe_dir.join("docker-compose.desktop-postgres.yml"),
            ];
            for c in candidates_compose {
                if c.exists() {
                    compose_path = Some(c);
                    break;
                }
            }
        }
    }

    if script_path.is_none() {
        let rel = PathBuf::from("scripts/start-desktop-postgres.ps1");
        if rel.exists() {
            script_path = Some(rel);
        }
    }
    if compose_path.is_none() {
        let rel = PathBuf::from("desktop/docker-compose.desktop-postgres.yml");
        if rel.exists() {
            compose_path = Some(rel);
        }
    }

    (script_path, compose_path)
}

fn ensure_desktop_postgres_service(log_path: &PathBuf) -> Result<(), String> {
    const PG_PORT: u16 = 5434;

    let (script_path, compose_path) = resolve_desktop_postgres_paths();

    #[cfg(target_os = "windows")]
    {
        let mut command_executed = false;
        let mut cmd = Command::new("powershell");
        cmd.args([
            "-NoProfile",
            "-NonInteractive",
            "-ExecutionPolicy",
            "Bypass",
        ]);

        if let Some(script) = &script_path {
            if let Some(compose) = &compose_path {
                cmd.args([
                    "-File",
                    script.to_str().unwrap_or(""),
                    "-ComposeFile",
                    compose.to_str().unwrap_or(""),
                ]);
            } else {
                cmd.args(["-File", script.to_str().unwrap_or("")]);
            }
            command_executed = true;
        } else if let Some(compose) = &compose_path {
            let ps_cmd = format!("docker compose -f '{}' up -d", compose.display());
            cmd.args(["-Command", &ps_cmd]);
            command_executed = true;
        }

        if command_executed {
            if let Ok(out) = cmd.output() {
                let stdout = String::from_utf8_lossy(&out.stdout);
                let stderr = String::from_utf8_lossy(&out.stderr);
                if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
                    let _ =
                        writeln!(
                        log,
                        "[KOVIAN-DESKTOP] Supervisor PostgreSQL executado (status={:?}):\n{}\n{}",
                        out.status.code(), stdout, stderr
                    );
                }
                if !out.status.success() {
                    let err_msg = format!(
                        "Falha na validação/inicialização do contêiner PostgreSQL: {}",
                        stderr.lines().last().unwrap_or("código de saída não zero")
                    );
                    return Err(err_msg);
                }
            }
        }
    }

    // Wait up to 25 seconds for loopback port 5434 to respond to PostgreSQL protocol probe
    let start = std::time::Instant::now();
    while start.elapsed() < Duration::from_secs(25) {
        if is_postgres_server_responding(PG_PORT) {
            if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
                let _ = writeln!(
                    log,
                    "[KOVIAN-DESKTOP] PostgreSQL verificado por handshake de protocolo em 127.0.0.1:{PG_PORT} após {}ms.",
                    start.elapsed().as_millis()
                );
            }
            return Ok(());
        }
        std::thread::sleep(Duration::from_millis(500));
    }

    let err_msg = "PostgreSQL não pôde ser autenticado ou não respondeu ao handshake na porta 127.0.0.1:5434. Certifique-se de que o Docker Desktop está operacional.".to_string();
    if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
        let _ = writeln!(log, "[KOVIAN-DESKTOP] ERRO CRÍTICO: {}", err_msg);
    }
    Err(err_msg)
}

fn maybe_spawn_local_backend(
    port: u16,
    session_token: &str,
    log_path: &PathBuf,
) -> (Option<Child>, Option<String>, bool, bool) {
    if let Err(pg_err) = ensure_desktop_postgres_service(log_path) {
        return (None, Some(pg_err), true, true);
    }
    if is_loopback_port_listening(port) {
        // Never reuse an arbitrary listener on the API port. A generic HTTP 200/Actuator
        // response is not proof of process identity; sending the desktop token to such a
        // listener would disclose the session secret to a local impostor.
        let msg = format!(
            "CONFLITO DE PORTA: A porta loopback {port} já está ocupada. O KOVIAN não reutiliza processos preexistentes sem identidade autenticada; encerre o processo anterior e reinicie o aplicativo."
        );
        if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
            let _ = writeln!(log, "[KOVIAN-DESKTOP] {}", msg);
        }
        return (None, Some(msg), true, true);
    }

    if let Some(parent) = log_path.parent() {
        let _ = fs::create_dir_all(parent);
    }

    let (jar_path, jar_found) = resolve_backend_jar_path();

    if !jar_found {
        let msg = format!(
            "Arquivo JAR da API não encontrado em '{}' ou recursos empacotados. O backend gerenciado local não pôde ser iniciado. Execute 'mvnw package' ou defina KOVIAN_DESKTOP_API_JAR.",
            jar_path.display()
        );
        if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
            let _ = writeln!(log, "[KOVIAN-DESKTOP] {}", msg);
        }
        return (None, Some(msg), false, true);
    }

    let (java_bin, java_avail) = resolve_java_executable_path();

    if !java_avail {
        let msg = format!(
            "Runtime Java não encontrado. Certifique-se de que o Java 21 LTS está instalado no PATH ou empacotado em 'runtime/java-runtime'."
        );
        if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
            let _ = writeln!(log, "[KOVIAN-DESKTOP] {}", msg);
        }
        return (None, Some(msg), true, false);
    }

    let log_file = match OpenOptions::new().create(true).append(true).open(log_path) {
        Ok(f) => f,
        Err(e) => {
            let msg = format!(
                "Falha ao abrir arquivo de log '{}': {}",
                log_path.display(),
                e
            );
            return (None, Some(msg), true, true);
        }
    };
    let err_file = match log_file.try_clone() {
        Ok(f) => f,
        Err(e) => {
            let msg = format!("Falha ao clonar descritor de arquivo de log: {}", e);
            return (None, Some(msg), true, true);
        }
    };

    let updater_storage_dir = resolve_data_dir().join("releases");
    if let Err(e) = fs::create_dir_all(&updater_storage_dir) {
        let msg = format!("Falha ao preparar o diretório local de atualizações: {}", e);
        if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
            let _ = writeln!(log, "[KOVIAN-DESKTOP] {}", msg);
        }
        return (None, Some(msg), true, true);
    }
    let updater_storage_dir = updater_storage_dir.to_string_lossy().into_owned();
    match Command::new(&java_bin)
        .arg("-jar")
        .arg(&jar_path)
        .arg("--spring.profiles.active=desktop")
        .env("SPRING_PROFILES_ACTIVE", "desktop")
        .env("SERVER_ADDRESS", LOOPBACK_HOST)
        .env("KOVIAN_DESKTOP_API_PORT", port.to_string())
        .env("KOVIAN_DESKTOP_AUTH_ENABLED", "true")
        .env("KOVIAN_DESKTOP_SESSION_TOKEN", session_token)
        .env("KOVIAN_DESKTOP_MODE", "desktop-local")
        .env("KOVIAN_DESKTOP_VAULT_ENABLED", "true")
        .env("KOVIAN_DESKTOP_UPDATER_DIR", &updater_storage_dir)
        .stdout(Stdio::from(log_file))
        .stderr(Stdio::from(err_file))
        .spawn()
    {
        Ok(child) => {
            if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
                let _ = writeln!(
                    log,
                    "[KOVIAN-DESKTOP] Processo Java iniciado com sucesso na porta loopback {} utilizando runtime: '{}'.",
                    port,
                    java_bin.display()
                );
            }
            (Some(child), None, true, true)
        }
        Err(e) => {
            let msg = format!(
                "Falha ao executar executável Java '{}': {}",
                java_bin.display(),
                e
            );
            if let Ok(mut log) = OpenOptions::new().create(true).append(true).open(log_path) {
                let _ = writeln!(log, "[KOVIAN-DESKTOP] {}", msg);
            }
            (None, Some(msg), true, false)
        }
    }
}

fn terminate_managed_backend(state: &ManagedBackendState) {
    if let Ok(mut guard) = state.child.lock() {
        if let Some(mut child) = guard.take() {
            let _ = child.kill();
            let _ = child.wait();
            if let Ok(mut log) = OpenOptions::new()
                .create(true)
                .append(true)
                .open(&state.log_path)
            {
                let _ = writeln!(
                    log,
                    "[KOVIAN-DESKTOP] Managed Spring Boot child process terminated cleanly."
                );
            }
        }
    }
}

#[tauri::command]
fn desktop_bootstrap_session(
    state: tauri::State<'_, ManagedBackendState>,
) -> DesktopBootstrapSession {
    let api_base = state
        .remote_api_url
        .clone()
        .unwrap_or_else(|| format!("http://{LOOPBACK_HOST}:{}", state.port));
    DesktopBootstrapSession {
        api_base_url: api_base,
        session_token: state.session_token.clone(),
        client_header: CLIENT_HEADER_VALUE.to_string(),
        loopback_host: LOOPBACK_HOST.to_string(),
        port: state.port,
        mode: state.mode.clone(),
        remote_api_url: state.remote_api_url.clone(),
    }
}

#[tauri::command]
fn desktop_backend_health(state: tauri::State<'_, ManagedBackendState>) -> DesktopBackendHealth {
    let reachable = state.remote_api_url.is_some() || is_loopback_port_listening(state.port);
    let managed_running = state
        .child
        .lock()
        .ok()
        .and_then(|mut guard| {
            guard
                .as_mut()
                .and_then(|c| c.try_wait().ok().map(|status| status.is_none()))
        })
        .unwrap_or(false);
    let api_base = state
        .remote_api_url
        .clone()
        .unwrap_or_else(|| format!("http://{LOOPBACK_HOST}:{}", state.port));
    let diag = state.diagnostic_error.lock().ok().and_then(|g| g.clone());

    DesktopBackendHealth {
        reachable,
        managed_process_running: managed_running,
        api_base_url: api_base,
        port: state.port,
        mode: state.mode.clone(),
        log_path: state.log_path.to_string_lossy().to_string(),
        diagnostic_error: diag,
        jar_found: state.jar_found,
        java_available: state.java_available,
    }
}

fn resolve_outbox_path() -> PathBuf {
    let mut dir = resolve_data_dir();
    dir.push("outbox");
    let _ = fs::create_dir_all(&dir);
    dir.push("hybrid-outbox.v1.json");
    dir
}

#[tauri::command]
fn desktop_load_durable_outbox() -> String {
    let path = resolve_outbox_path();
    fs::read_to_string(path).unwrap_or_else(|_| "[]".to_string())
}

fn validate_durable_outbox_payload(payload_json: &str) -> bool {
    if payload_json.len() > 2_097_152 {
        return false;
    }

    let Ok(serde_json::Value::Object(envelope)) =
        serde_json::from_str::<serde_json::Value>(payload_json)
    else {
        return false;
    };

    let schema_version = envelope
        .get("schemaVersion")
        .and_then(serde_json::Value::as_u64);
    let version = envelope.get("version").and_then(serde_json::Value::as_str);
    let updated_at = envelope
        .get("updatedAt")
        .and_then(serde_json::Value::as_str);
    let command_count = envelope
        .get("commandCount")
        .and_then(serde_json::Value::as_u64);
    let commands = envelope
        .get("commands")
        .and_then(serde_json::Value::as_array);
    let checksum = envelope.get("checksum").and_then(serde_json::Value::as_str);

    schema_version == Some(2)
        && version == Some("v2")
        && updated_at.is_some_and(|value| !value.is_empty() && value.len() <= 64)
        && command_count.is_some_and(|count| count <= 1_000)
        && commands
            .is_some_and(|items| items.len() <= 1_000 && Some(items.len() as u64) == command_count)
        && checksum.is_some_and(|value| {
            value.len() == 64 && value.bytes().all(|byte| byte.is_ascii_hexdigit())
        })
}

#[tauri::command]
fn desktop_save_durable_outbox(payload_json: String) -> bool {
    if !validate_durable_outbox_payload(&payload_json) {
        return false;
    }

    let final_path = resolve_outbox_path();
    atomic_write_file(&final_path, payload_json.as_bytes())
}

#[derive(serde::Serialize)]
#[serde(rename_all = "camelCase")]
struct DesktopUpdaterRuntimeInfo {
    installed_version: String,
    channel: String,
    manifest_endpoint: String,
    signing_key_configured: bool,
    updater_engine: String,
}

fn resolve_updater_history_path() -> PathBuf {
    let mut dir = resolve_data_dir();
    dir.push("updates");
    let _ = fs::create_dir_all(&dir);
    dir.push("update-history.v1.json");
    dir
}

#[tauri::command]
fn desktop_updater_status() -> DesktopUpdaterRuntimeInfo {
    // These values are embedded at build time and match the signed Tauri configuration.
    // Reading process environment variables here would misreport installed desktop builds.
    let channel = option_env!("KOVIAN_UPDATER_CHANNEL")
        .map(str::trim)
        .filter(|value| value.eq_ignore_ascii_case("STABLE") || value.eq_ignore_ascii_case("BETA"))
        .map(str::to_ascii_uppercase)
        .unwrap_or_else(|| "STABLE".to_string());
    let endpoint = option_env!("KOVIAN_UPDATER_ENDPOINT")
        .map(str::trim)
        .filter(|value| value.starts_with("https://") || value.starts_with("http://127.0.0.1:"))
        .unwrap_or("")
        .to_string();
    let pubkey_present = option_env!("KOVIAN_UPDATER_PUBLIC_KEY")
        .map(str::trim)
        .map(|value| !value.is_empty())
        .unwrap_or(false);

    DesktopUpdaterRuntimeInfo {
        installed_version: env!("CARGO_PKG_VERSION").to_string(),
        channel,
        manifest_endpoint: endpoint,
        signing_key_configured: pubkey_present,
        updater_engine: "TAURI_V2_SIGNED_UPDATER".to_string(),
    }
}

fn atomic_write_file(final_path: &Path, content: &[u8]) -> bool {
    let parent = match final_path.parent() {
        Some(p) => p,
        None => return false,
    };
    if fs::create_dir_all(parent).is_err() {
        return false;
    }
    let tmp_file_name = format!(
        "{}.{}.tmp",
        final_path
            .file_name()
            .and_then(|n| n.to_str())
            .unwrap_or("file"),
        std::time::SystemTime::now()
            .duration_since(std::time::UNIX_EPOCH)
            .map(|d| d.as_nanos())
            .unwrap_or(0)
    );
    let tmp_path = parent.join(tmp_file_name);

    let write_ok = (|| -> std::io::Result<()> {
        use std::io::Write;
        let mut file = fs::OpenOptions::new()
            .write(true)
            .create(true)
            .truncate(true)
            .open(&tmp_path)?;
        file.write_all(content)?;
        file.flush()?;
        file.sync_all()?;
        Ok(())
    })();

    if write_ok.is_err() {
        let _ = fs::remove_file(&tmp_path);
        return false;
    }

    #[cfg(windows)]
    {
        use std::os::windows::ffi::OsStrExt;
        let wide_tmp: Vec<u16> = tmp_path
            .as_os_str()
            .encode_wide()
            .chain(std::iter::once(0))
            .collect();
        let wide_final: Vec<u16> = final_path
            .as_os_str()
            .encode_wide()
            .chain(std::iter::once(0))
            .collect();
        extern "system" {
            fn MoveFileExW(
                lpExistingFileName: *const u16,
                lpNewFileName: *const u16,
                dwFlags: u32,
            ) -> i32;
        }
        const MOVEFILE_REPLACE_EXISTING: u32 = 0x00000001;
        const MOVEFILE_WRITE_THROUGH: u32 = 0x00000008;

        let ret = unsafe {
            MoveFileExW(
                wide_tmp.as_ptr(),
                wide_final.as_ptr(),
                MOVEFILE_REPLACE_EXISTING | MOVEFILE_WRITE_THROUGH,
            )
        };
        if ret != 0 {
            true
        } else {
            let _ = fs::remove_file(&tmp_path);
            false
        }
    }

    #[cfg(not(windows))]
    {
        if fs::rename(&tmp_path, final_path).is_ok() {
            true
        } else {
            let _ = fs::remove_file(&tmp_path);
            false
        }
    }
}

#[tauri::command]
fn desktop_updater_load_history() -> String {
    let path = resolve_updater_history_path();
    fs::read_to_string(path).unwrap_or_else(|_| "[]".to_string())
}

#[tauri::command]
fn desktop_updater_save_history(payload_json: String) -> bool {
    if payload_json.len() > 1_048_576 {
        return false;
    }
    let final_path = resolve_updater_history_path();
    atomic_write_file(&final_path, payload_json.as_bytes())
}

fn resolve_updater_pending_path() -> PathBuf {
    let mut dir = resolve_data_dir();
    dir.push("updates");
    let _ = fs::create_dir_all(&dir);
    dir.push("pending-update.v1.json");
    dir
}

#[tauri::command]
fn desktop_updater_load_pending() -> Option<String> {
    let path = resolve_updater_pending_path();
    let payload = fs::read_to_string(path).ok()?;
    validate_pending_update_payload(&payload).then_some(payload)
}

fn is_bounded_version(value: &str) -> bool {
    !value.is_empty()
        && value.len() <= 64
        && value
            .bytes()
            .all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'.' | b'-' | b'+'))
        && value.bytes().any(|byte| byte.is_ascii_digit())
}

fn is_bounded_identifier(value: &str) -> bool {
    (8..=128).contains(&value.len())
        && value
            .bytes()
            .all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'-' | b'_'))
}

fn validate_pending_update_payload(payload_json: &str) -> bool {
    if payload_json.len() > 65_536 {
        return false;
    }

    let Ok(serde_json::Value::Object(record)) =
        serde_json::from_str::<serde_json::Value>(payload_json)
    else {
        return false;
    };

    let schema_version = record
        .get("schemaVersion")
        .and_then(serde_json::Value::as_u64);
    let target = record
        .get("targetVersion")
        .and_then(serde_json::Value::as_str);
    let previous = record
        .get("previousVersion")
        .and_then(serde_json::Value::as_str);
    let requested_at = record
        .get("requestedAt")
        .and_then(serde_json::Value::as_str);
    let attempt_id = record.get("attemptId").and_then(serde_json::Value::as_str);
    let idempotency_key = record
        .get("idempotencyKey")
        .and_then(serde_json::Value::as_str);
    let state = record.get("state").and_then(serde_json::Value::as_str);
    let channel = record.get("channel").and_then(serde_json::Value::as_str);

    schema_version == Some(1)
        && target.is_some_and(is_bounded_version)
        && previous.is_some_and(is_bounded_version)
        && requested_at.is_some_and(|value| {
            value.len() >= 20
                && value.len() <= 40
                && value.as_bytes().get(10) == Some(&b'T')
                && value.contains(':')
                && (value.ends_with('Z')
                    || value.contains('+')
                    || value.rfind('-').is_some_and(|i| i > 10))
        })
        && attempt_id.is_some_and(is_bounded_identifier)
        && idempotency_key.is_some_and(is_bounded_identifier)
        && state == Some("INSTALL_REQUESTED")
        && channel
            .map(|value| value == "STABLE" || value == "BETA")
            .unwrap_or(true)
}

#[tauri::command]
fn desktop_updater_save_pending(payload_json: String) -> bool {
    if !validate_pending_update_payload(&payload_json) {
        return false;
    }
    let final_path = resolve_updater_pending_path();
    atomic_write_file(&final_path, payload_json.as_bytes())
}

#[tauri::command]
fn desktop_updater_clear_pending() -> bool {
    let final_path = resolve_updater_pending_path();
    if final_path.exists() {
        return fs::remove_file(&final_path).is_ok();
    }
    true
}

#[tauri::command]
fn desktop_restart_app(app_handle: tauri::AppHandle, state: tauri::State<'_, ManagedBackendState>) {
    terminate_managed_backend(&state);
    app_handle.restart();
}

fn main() {
    let port = env::var("KOVIAN_DESKTOP_API_PORT")
        .ok()
        .and_then(|v| v.parse::<u16>().ok())
        .unwrap_or(DEFAULT_DESKTOP_API_PORT);

    let session_token = env::var("KOVIAN_DESKTOP_SESSION_TOKEN")
        .ok()
        .filter(|t| t.trim().len() >= 32)
        .unwrap_or_else(generate_ephemeral_token);

    let remote_api_url = env::var("KOVIAN_HYBRID_REMOTE_API_URL")
        .ok()
        .map(|u| u.trim().to_string())
        .filter(|u| u.starts_with("https://") || u.starts_with("http://127.0.0.1:"));

    let mode = if remote_api_url.is_some() {
        "hybrid-cloud".to_string()
    } else {
        "desktop-local".to_string()
    };

    let mut log_path = resolve_data_dir();
    log_path.push("logs");
    log_path.push("kovian-desktop-backend.log");

    let (child, diag_err, jar_found, java_avail) = if remote_api_url.is_none() {
        maybe_spawn_local_backend(port, &session_token, &log_path)
    } else {
        (None, None, true, true)
    };

    let managed_state = ManagedBackendState {
        port,
        session_token,
        mode,
        remote_api_url,
        child: Mutex::new(child),
        log_path,
        diagnostic_error: Mutex::new(diag_err),
        jar_found,
        java_available: java_avail,
    };

    let app = tauri::Builder::default()
        .plugin(tauri_plugin_updater::Builder::new().build())
        .manage(managed_state)
        .invoke_handler(tauri::generate_handler![
            desktop_bootstrap_session,
            desktop_backend_health,
            desktop_load_durable_outbox,
            desktop_save_durable_outbox,
            desktop_updater_status,
            desktop_updater_load_history,
            desktop_updater_save_history,
            desktop_updater_load_pending,
            desktop_updater_save_pending,
            desktop_updater_clear_pending,
            desktop_restart_app
        ])
        .build(tauri::generate_context!())
        .expect("failed to build KOVIAN desktop application");

    app.run(|app_handle, event| {
        if let tauri::RunEvent::Exit = event {
            let state = app_handle.state::<ManagedBackendState>();
            terminate_managed_backend(&state);
        }
    });
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::net::TcpListener;

    fn valid_outbox_envelope() -> String {
        serde_json::json!({
            "schemaVersion": 2,
            "version": "v2",
            "updatedAt": "2026-11-08T18:00:00.000Z",
            "commandCount": 1,
            "checksum": "a".repeat(64),
            "commands": [{ "id": "command-1", "status": "PENDING" }]
        })
        .to_string()
    }

    #[test]
    fn generated_session_tokens_have_256_bits_and_are_unique() {
        let first = generate_ephemeral_token();
        let second = generate_ephemeral_token();
        let prefix = "kovian-desktop-";

        assert!(first.starts_with(prefix));
        assert!(second.starts_with(prefix));
        assert_eq!(first.len() - prefix.len(), 64);
        assert!(first[prefix.len()..]
            .bytes()
            .all(|byte| byte.is_ascii_hexdigit()));
        assert_ne!(first, second);
    }

    #[test]
    fn durable_outbox_accepts_only_bounded_v2_envelopes() {
        let valid = valid_outbox_envelope();
        assert!(validate_durable_outbox_payload(&valid));

        let invalid_json = "{not-json}";
        assert!(!validate_durable_outbox_payload(invalid_json));

        let wrong_version = valid.replace("\"schemaVersion\":2", "\"schemaVersion\":1");
        assert!(!validate_durable_outbox_payload(&wrong_version));

        let wrong_count = valid.replace("\"commandCount\":1", "\"commandCount\":2");
        assert!(!validate_durable_outbox_payload(&wrong_count));

        let invalid_checksum = valid.replace(&"a".repeat(64), "not-a-sha256");
        assert!(!validate_durable_outbox_payload(&invalid_checksum));

        let oversized = " ".repeat(2_097_153);
        assert!(!validate_durable_outbox_payload(&oversized));
    }

    #[test]
    fn pending_update_accepts_only_complete_bounded_install_intents() {
        let valid = serde_json::json!({
            "schemaVersion": 1,
            "attemptId": "att-1794400000000-a1b2c3",
            "targetVersion": "1.1.0",
            "previousVersion": "1.0.3",
            "requestedAt": "2026-11-11T14:00:00.000Z",
            "channel": "STABLE",
            "idempotencyKey": "upd-req-1794400000000-a1b2c3",
            "state": "INSTALL_REQUESTED"
        })
        .to_string();
        assert!(validate_pending_update_payload(&valid));

        let missing_attempt = valid.replace("\"attemptId\":\"att-1794400000000-a1b2c3\",", "");
        assert!(!validate_pending_update_payload(&missing_attempt));

        let invalid_channel = valid.replace("\"STABLE\"", "\"UNTRUSTED\"");
        assert!(!validate_pending_update_payload(&invalid_channel));

        let invalid_state = valid.replace("INSTALL_REQUESTED", "INSTALLED_SUCCESSFULLY");
        assert!(!validate_pending_update_payload(&invalid_state));

        let invalid_version = valid.replace("1.1.0", "../payload");
        assert!(!validate_pending_update_payload(&invalid_version));

        assert!(!validate_pending_update_payload("{not-json}"));
        assert!(!validate_pending_update_payload(&" ".repeat(65_537)));
    }

    #[test]
    fn atomic_write_replaces_existing_file_without_removing_the_previous_copy_first() {
        let root = env::temp_dir().join(format!(
            "kovian-atomic-write-{}",
            generate_ephemeral_token().trim_start_matches("kovian-desktop-")
        ));
        let target = root.join("outbox.json");

        assert!(atomic_write_file(&target, br#"{"revision":1}"#));
        assert_eq!(fs::read(&target).unwrap(), br#"{"revision":1}"#);

        assert!(atomic_write_file(&target, br#"{"revision":2}"#));
        assert_eq!(fs::read(&target).unwrap(), br#"{"revision":2}"#);

        let remaining_files = fs::read_dir(&root).unwrap().count();
        assert_eq!(remaining_files, 1);
        fs::remove_dir_all(root).unwrap();
    }

    #[test]
    fn loopback_listener_detection_only_reports_bound_local_ports() {
        let listener = TcpListener::bind((LOOPBACK_HOST, 0)).unwrap();
        let port = listener.local_addr().unwrap().port();
        assert!(is_loopback_port_listening(port));

        drop(listener);
        assert!(!is_loopback_port_listening(port));
    }
}
