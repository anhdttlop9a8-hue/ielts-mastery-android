mod band;

pub use band::BandCalculationResult;

uniffi::setup_scaffolding!();

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum CoreError {
    #[error("Invalid {skill} band score ({value}): {reason}")]
    InvalidBandScore {
        skill: String,
        value: f64,
        reason: String,
    },
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CoreDiagnostics {
    pub crate_version: String,
    pub target_arch: String,
    pub target_os: String,
    pub rounding_rule: String,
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

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn diagnostics_report_version_and_target() {
        let diag = core_diagnostics();
        assert_eq!(diag.crate_version, "0.1.0");
        assert!(!diag.target_arch.is_empty());
        assert!(!diag.target_os.is_empty());
    }
}
