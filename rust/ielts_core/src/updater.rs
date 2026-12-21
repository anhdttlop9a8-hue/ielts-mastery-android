use std::fs::File;
use std::io::Read;
use std::path::Path;

use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

use crate::CoreError;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct ReleaseManifest {
    pub version_code: i32,
    pub version_name: String,
    pub tag: String,
    pub changelog: String,
    pub apk_url: String,
    pub sha256: String,
    pub min_sdk: i32,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct UpdateCheckResult {
    pub update_available: bool,
    pub current_version_code: i32,
    pub latest_version_code: i32,
    pub latest_version_name: String,
    pub tag: String,
    pub changelog: String,
    pub apk_url: String,
    pub sha256: String,
    pub min_sdk: i32,
}

pub fn compute_file_sha256(path: &Path) -> Result<String, CoreError> {
    let mut file = File::open(path).map_err(|e| CoreError::IoError {
        message: format!("Cannot open {}: {e}", path.display()),
    })?;
    let mut hasher = Sha256::new();
    let mut buf = [0u8; 64 * 1024];
    loop {
        let n = file.read(&mut buf).map_err(|e| CoreError::IoError {
            message: format!("Read failed for {}: {e}", path.display()),
        })?;
        if n == 0 {
            break;
        }
        hasher.update(&buf[..n]);
    }
    Ok(hex::encode(hasher.finalize()))
}

pub fn verify_file_digest(file_path: &str, expected_sha256: &str) -> Result<String, CoreError> {
    let actual = compute_file_sha256(Path::new(file_path))?;
    let expected_norm = expected_sha256.trim().to_ascii_lowercase();
    if expected_norm.len() != 64 || !expected_norm.chars().all(|c| c.is_ascii_hexdigit()) {
        return Err(CoreError::ChecksumMismatch {
            expected: expected_norm,
            actual,
        });
    }
    if actual != expected_norm {
        return Err(CoreError::ChecksumMismatch {
            expected: expected_norm,
            actual,
        });
    }
    Ok(actual)
}

pub fn evaluate_update_manifest(
    latest_json: &str,
    current_version_code: i32,
    device_sdk: i32,
) -> Result<UpdateCheckResult, CoreError> {
    let manifest: ReleaseManifest =
        serde_json::from_str(latest_json).map_err(|e| CoreError::InvalidJson {
            message: format!("Invalid latest.json manifest: {e}"),
        })?;

    let sha_norm = manifest.sha256.trim().to_ascii_lowercase();
    if sha_norm.len() != 64 || !sha_norm.chars().all(|c| c.is_ascii_hexdigit()) {
        return Err(CoreError::InvalidJson {
            message: "Manifest sha256 must be a valid 64-char hex digest".to_string(),
        });
    }

    let eligible = manifest.version_code > current_version_code && device_sdk >= manifest.min_sdk;
    Ok(UpdateCheckResult {
        update_available: eligible,
        current_version_code,
        latest_version_code: manifest.version_code,
        latest_version_name: manifest.version_name,
        tag: manifest.tag,
        changelog: manifest.changelog,
        apk_url: manifest.apk_url,
        sha256: sha_norm,
        min_sdk: manifest.min_sdk,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn detects_newer_release_and_checks_min_sdk() {
        let json = r#"{
            "version_code": 3,
            "version_name": "0.3.0",
            "tag": "v0.3.0",
            "changelog": "Added Reading + FSRS-5",
            "apk_url": "https://example.com/app.apk",
            "sha256": "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
            "min_sdk": 29
        }"#;

        let res = evaluate_update_manifest(json, 2, 37).unwrap();
        assert!(res.update_available);
        assert_eq!(res.latest_version_code, 3);

        let same = evaluate_update_manifest(json, 3, 37).unwrap();
        assert!(!same.update_available);

        let low_sdk = evaluate_update_manifest(json, 1, 28).unwrap();
        assert!(!low_sdk.update_available);
    }

    #[test]
    fn verifies_file_sha256_strictly() {
        let tmp = std::env::temp_dir().join("ielts_updater_sha_test.bin");
        std::fs::write(&tmp, b"ielts-mastery-apk-bytes").unwrap();
        let digest = compute_file_sha256(&tmp).unwrap();
        assert_eq!(
            verify_file_digest(tmp.to_str().unwrap(), &digest).unwrap(),
            digest
        );
        assert!(verify_file_digest(
            tmp.to_str().unwrap(),
            "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        )
        .is_err());
        let _ = std::fs::remove_file(&tmp);
    }
}
