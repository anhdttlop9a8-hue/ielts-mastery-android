mod band;
mod db;
mod pack;
mod updater;

use std::sync::{Arc, Mutex};

use rusqlite::Connection;

pub use band::BandCalculationResult;
pub use db::{DashboardStats, UserProfileRecord};
pub use pack::{InstalledPackRecord, PackCatalogEntry, PracticeItemSummary};
pub use updater::{ReleaseManifest, UpdateCheckResult};

uniffi::setup_scaffolding!();

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum CoreError {
    #[error("Invalid {skill} band score ({value}): {reason}")]
    InvalidBandScore {
        skill: String,
        value: f64,
        reason: String,
    },
    #[error("SQLite database error: {message}")]
    DatabaseError { message: String },
    #[error("File I/O error: {message}")]
    IoError { message: String },
    #[error("Invalid JSON payload: {message}")]
    InvalidJson { message: String },
    #[error("SHA-256 verification failed (expected {expected}, got {actual})")]
    ChecksumMismatch { expected: String, actual: String },
    #[error("Content Pack QA gate failed: {reason}")]
    ContentQaFailed { reason: String },
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CoreDiagnostics {
    pub crate_version: String,
    pub target_arch: String,
    pub target_os: String,
    pub rounding_rule: String,
}

#[derive(uniffi::Object)]
pub struct IeltsCoreEngine {
    conn: Mutex<Connection>,
}

#[uniffi::export]
impl IeltsCoreEngine {
    #[uniffi::constructor]
    pub fn open(db_path: String) -> Result<Arc<Self>, CoreError> {
        let conn = Connection::open(&db_path).map_err(|e| CoreError::DatabaseError {
            message: format!("Cannot open SQLite at {db_path}: {e}"),
        })?;
        db::init_database(&conn)?;
        Ok(Arc::new(Self {
            conn: Mutex::new(conn),
        }))
    }

    pub fn get_profile(&self) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::fetch_profile(&guard)
    }

    pub fn link_google_account(
        &self,
        google_sub: String,
        display_name: String,
        email: Option<String>,
    ) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::bind_google_account(&guard, &google_sub, &display_name, email.as_deref())
    }

    pub fn sign_out_to_guest(&self) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::disconnect_google_account(&guard)
    }

    pub fn update_goal(
        &self,
        current_band: f64,
        target_band: f64,
        effort_tier: String,
    ) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::update_learning_goal(&guard, current_band, target_band, &effort_tier)
    }

    pub fn verify_and_install_pack(
        &self,
        file_path: String,
        expected_sha256: String,
    ) -> Result<InstalledPackRecord, CoreError> {
        let mut guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::verify_and_install_pack_file(&mut guard, &file_path, &expected_sha256)
    }

    pub fn list_installed_packs(&self) -> Result<Vec<InstalledPackRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_installed_packs(&guard)
    }

    pub fn list_practice_items(&self) -> Result<Vec<PracticeItemSummary>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_practice_items(&guard)
    }

    pub fn get_dashboard_stats(&self) -> Result<DashboardStats, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            message: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_dashboard_stats(&guard)
    }
}

#[uniffi::export]
pub fn calculate_overall_band(
    listening: f64,
    reading: f64,
    writing: f64,
    speaking: f64,
) -> Result<BandCalculationResult, CoreError> {
    band::compute_overall_band(listening, reading, writing, speaking)
}

#[uniffi::export]
pub fn core_diagnostics() -> CoreDiagnostics {
    CoreDiagnostics {
        crate_version: env!("CARGO_PKG_VERSION").to_string(),
        target_arch: std::env::consts::ARCH.to_string(),
        target_os: std::env::consts::OS.to_string(),
        rounding_rule: "Official IELTS half-band (.25 -> .5, .75 -> +1.0)".to_string(),
    }
}

#[uniffi::export]
pub fn check_update_manifest(
    latest_json: String,
    current_version_code: i32,
    device_sdk: i32,
) -> Result<UpdateCheckResult, CoreError> {
    updater::evaluate_update_manifest(&latest_json, current_version_code, device_sdk)
}

#[uniffi::export]
pub fn verify_file_sha256(file_path: String, expected_sha256: String) -> Result<String, CoreError> {
    updater::verify_file_digest(&file_path, &expected_sha256)
}

#[uniffi::export]
pub fn parse_pack_catalog(catalog_json: String) -> Result<Vec<PackCatalogEntry>, CoreError> {
    pack::parse_catalog_json(&catalog_json)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn diagnostics_report_version_and_target() {
        let diag = core_diagnostics();
        assert_eq!(diag.crate_version, "0.2.0");
        assert!(!diag.target_arch.is_empty());
        assert!(!diag.target_os.is_empty());
    }
}
