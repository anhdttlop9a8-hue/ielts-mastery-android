use crate::CoreError;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct BandCalculationResult {
    pub listening: f64,
    pub reading: f64,
    pub writing: f64,
    pub speaking: f64,
    pub raw_average: f64,
    pub overall_band: f64,
    pub cefr_level: String,
    pub stage_label: String,
    pub summary: String,
}

fn validate_skill_score(skill: &str, value: f64) -> Result<u32, CoreError> {
    if !value.is_finite() || !(0.0..=9.0).contains(&value) {
        return Err(CoreError::InvalidBandScore {
            skill: skill.to_string(),
            value,
            reason: "Score must be finite and between 0.0 and 9.0".to_string(),
        });
    }

    let doubled = value * 2.0;
    let rounded = doubled.round();
    if (doubled - rounded).abs() > 1e-6 {
        return Err(CoreError::InvalidBandScore {
            skill: skill.to_string(),
            value,
            reason: "Score must be in 0.5 increments".to_string(),
        });
    }

    Ok(rounded as u32)
}

/// Official IELTS overall rounding using exact integer eighths:
/// - remainder 0 (.000) or 1 (.125) -> .0
/// - remainder 2 (.250) ..= 5 (.625) -> .5
/// - remainder 6 (.750) or 7 (.875) -> next whole band
fn round_half_sum_to_ielts_band(half_sum: u32) -> f64 {
    let whole = half_sum / 8;
    let rem = half_sum % 8;
    let band = match rem {
        0 | 1 => whole as f64,
        2..=5 => (whole as f64) + 0.5,
        _ => (whole + 1) as f64,
    };
    band.min(9.0)
}

fn map_band_to_cefr(band: f64) -> &'static str {
    if band >= 8.5 {
        "C2"
    } else if band >= 7.0 {
        "C1"
    } else if band >= 5.5 {
        "B2"
    } else if band >= 4.0 {
        "B1"
    } else if band >= 3.0 {
        "A2"
    } else if band >= 1.0 {
        "A1"
    } else {
        "Pre-A1"
    }
}

fn map_band_to_stage(band: f64) -> &'static str {
    if band < 4.0 {
        "Stage 1 · Foundation (0.0 → 4.0)"
    } else if band < 5.5 {
        "Stage 2 · Pre-IELTS (4.0 → 5.5)"
    } else if band < 6.5 {
        "Stage 3 · Intermediate (5.5 → 6.5)"
    } else if band < 7.5 {
        "Stage 4 · Advanced (6.5 → 7.5)"
    } else {
        "Stage 5 · Mastery (7.5 → 8.0+)"
    }
}

pub fn compute_overall_band(
    listening: f64,
    reading: f64,
    writing: f64,
    speaking: f64,
) -> Result<BandCalculationResult, CoreError> {
    let l_half = validate_skill_score("Listening", listening)?;
    let r_half = validate_skill_score("Reading", reading)?;
    let w_half = validate_skill_score("Writing", writing)?;
    let s_half = validate_skill_score("Speaking", speaking)?;

    let half_sum = l_half + r_half + w_half + s_half;
    let raw_average = (half_sum as f64) / 8.0;
    let overall_band = round_half_sum_to_ielts_band(half_sum);
    let cefr = map_band_to_cefr(overall_band);
    let stage = map_band_to_stage(overall_band);

    let summary = format!(
        "Overall {:.1} (avg {:.3}) · CEFR {} · {}",
        overall_band, raw_average, cefr, stage
    );

    Ok(BandCalculationResult {
        listening: (l_half as f64) / 2.0,
        reading: (r_half as f64) / 2.0,
        writing: (w_half as f64) / 2.0,
        speaking: (s_half as f64) / 2.0,
        raw_average,
        overall_band,
        cefr_level: cefr.to_string(),
        stage_label: stage.to_string(),
        summary,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rounds_official_ielts_boundaries_exactly() {
        // 6.125 -> 6.0
        let res = compute_overall_band(6.5, 6.0, 6.0, 6.0).unwrap();
        assert_eq!(res.raw_average, 6.125);
        assert_eq!(res.overall_band, 6.0);
        assert_eq!(res.cefr_level, "B2");

        // 6.25 -> 6.5
        let res = compute_overall_band(6.5, 6.5, 6.0, 6.0).unwrap();
        assert_eq!(res.raw_average, 6.25);
        assert_eq!(res.overall_band, 6.5);
        assert_eq!(res.cefr_level, "B2");

        // 6.625 -> 6.5
        let res = compute_overall_band(7.0, 6.5, 6.5, 6.5).unwrap();
        assert_eq!(res.raw_average, 6.625);
        assert_eq!(res.overall_band, 6.5);

        // 6.75 -> 7.0
        let res = compute_overall_band(7.0, 7.0, 6.5, 6.5).unwrap();
        assert_eq!(res.raw_average, 6.75);
        assert_eq!(res.overall_band, 7.0);
        assert_eq!(res.cefr_level, "C1");

        // 7.875 -> 8.0
        let res = compute_overall_band(8.5, 8.0, 7.5, 7.5).unwrap();
        assert_eq!(res.raw_average, 7.875);
        assert_eq!(res.overall_band, 8.0);
        assert_eq!(res.cefr_level, "C1");
        assert!(res.stage_label.contains("Mastery"));

        // 9.0 max clamp
        let res = compute_overall_band(9.0, 9.0, 9.0, 9.0).unwrap();
        assert_eq!(res.overall_band, 9.0);
        assert_eq!(res.cefr_level, "C2");

        // 0.0 min boundary
        let res = compute_overall_band(0.0, 0.0, 0.0, 0.0).unwrap();
        assert_eq!(res.overall_band, 0.0);
        assert_eq!(res.cefr_level, "Pre-A1");
        assert!(res.stage_label.contains("Foundation"));
    }

    #[test]
    fn rejects_invalid_scores() {
        assert!(compute_overall_band(-0.5, 6.0, 6.0, 6.0).is_err());
        assert!(compute_overall_band(9.5, 6.0, 6.0, 6.0).is_err());
        assert!(compute_overall_band(6.3, 6.0, 6.0, 6.0).is_err());
        assert!(compute_overall_band(f64::NAN, 6.0, 6.0, 6.0).is_err());
        assert!(compute_overall_band(f64::INFINITY, 6.0, 6.0, 6.0).is_err());
    }
}
