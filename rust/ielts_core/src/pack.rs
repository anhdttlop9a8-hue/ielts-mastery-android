use serde::{Deserialize, Serialize};

use crate::CoreError;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct PackCatalogEntry {
    pub pack_id: String,
    pub stage: i32,
    pub version: String,
    pub title: String,
    pub description: String,
    pub target_band_range: String,
    pub download_url: String,
    pub sha256: String,
    pub size_bytes: i64,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct PackReadingQuestion {
    pub question_id: String,
    pub question_type: String,
    pub prompt: String,
    #[serde(default)]
    pub word_limit: Option<i32>,
    #[serde(default)]
    pub options: Vec<String>,
    pub answer: String,
    pub evidence_quote: String,
    #[serde(default)]
    pub logic_proof: Option<String>,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct PackPracticeItemPayload {
    pub item_id: String,
    pub skill: String,
    pub accent: String,
    pub band_level: f64,
    pub title: String,
    pub passage_text: String,
    pub questions: Vec<PackReadingQuestion>,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct PackVocabSeed {
    pub term: String,
    pub ipa: String,
    pub wordlist: String,
    pub context_sentence: String,
    pub meaning_vi: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize)]
pub struct ContentPackPayload {
    pub pack_id: String,
    pub stage: i32,
    pub version: String,
    pub title: String,
    pub description: String,
    pub items: Vec<PackPracticeItemPayload>,
    #[serde(default)]
    pub vocab_seeds: Vec<PackVocabSeed>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct InstalledPackRecord {
    pub pack_id: String,
    pub stage: i32,
    pub version: String,
    pub title: String,
    pub description: String,
    pub sha256: String,
    pub size_bytes: i64,
    pub item_count: i32,
    pub vocab_count: i32,
    pub local_path: String,
    pub installed_at: i64,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PracticeItemSummary {
    pub item_id: String,
    pub pack_id: String,
    pub skill: String,
    pub accent: String,
    pub band_level: f64,
    pub title: String,
    pub question_count: i32,
}

pub fn parse_catalog_json(catalog_json: &str) -> Result<Vec<PackCatalogEntry>, CoreError> {
    #[derive(Deserialize)]
    struct CatalogWrapper {
        packs: Vec<PackCatalogEntry>,
    }

    if let Ok(wrapper) = serde_json::from_str::<CatalogWrapper>(catalog_json) {
        return Ok(wrapper.packs);
    }

    serde_json::from_str::<Vec<PackCatalogEntry>>(catalog_json).map_err(|e| {
        CoreError::InvalidJson {
            detail: format!("Invalid pack catalog JSON: {e}"),
        }
    })
}

/// Automated Content QA Gate (Blueprint Section 3.2):
/// - Valid stage (1..=5) and non-empty items
/// - For Reading items: every question's `evidence_quote` MUST be an exact verbatim substring of `passage_text`
/// - For TFNG / YNNG questions: `logic_proof` MUST be non-empty
pub fn validate_pack_payload(payload: &ContentPackPayload) -> Result<(), CoreError> {
    if payload.pack_id.trim().is_empty() {
        return Err(CoreError::ContentQaFailed {
            reason: "pack_id cannot be empty".to_string(),
        });
    }
    if !(1..=5).contains(&payload.stage) {
        return Err(CoreError::ContentQaFailed {
            reason: format!("stage must be 1..=5, got {}", payload.stage),
        });
    }
    if payload.items.is_empty() {
        return Err(CoreError::ContentQaFailed {
            reason: "Content pack must contain at least 1 practice item".to_string(),
        });
    }

    for item in &payload.items {
        if item.skill.eq_ignore_ascii_case("reading") {
            if item.questions.is_empty() {
                return Err(CoreError::ContentQaFailed {
                    reason: format!("Reading item '{}' has no questions", item.item_id),
                });
            }
            for q in &item.questions {
                if q.evidence_quote.trim().is_empty()
                    || !item.passage_text.contains(q.evidence_quote.as_str())
                {
                    return Err(CoreError::ContentQaFailed {
                        reason: format!(
                            "Reading question '{}' evidence_quote is not a verbatim substring of passage",
                            q.question_id
                        ),
                    });
                }
                let qt = q.question_type.to_ascii_uppercase();
                if qt == "TFNG" || qt == "YNNG" {
                    let has_proof = q
                        .logic_proof
                        .as_deref()
                        .map(|s| !s.trim().is_empty())
                        .unwrap_or(false);
                    if !has_proof {
                        return Err(CoreError::ContentQaFailed {
                            reason: format!(
                                "Question '{}' ({}) requires non-empty logic_proof",
                                q.question_id, qt
                            ),
                        });
                    }
                }
            }
        }
    }

    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn sample_pack_passes_automated_content_qa() {
        let raw = include_str!("../../../content-packs/stage1-foundation-sample.pack");
        let payload: ContentPackPayload = serde_json::from_str(raw).unwrap();
        validate_pack_payload(&payload).expect("Sample pack must pass Reading QA gate");
        assert_eq!(payload.stage, 1);
        assert!(payload.items.len() >= 2);
        assert!(payload.vocab_seeds.len() >= 8);
    }

    #[test]
    fn mastery_pack_passes_automated_content_qa() {
        let raw = include_str!("../../../content-packs/stage4-5-mastery-pack.pack");
        let payload: ContentPackPayload = serde_json::from_str(raw).unwrap();
        validate_pack_payload(&payload).expect("Mastery pack must pass Reading QA gate");
        assert_eq!(payload.stage, 4);
        assert!(payload.items.len() >= 2);
        assert!(payload.vocab_seeds.len() >= 10);
    }

    #[test]
    fn rejects_hallucinated_evidence_quote() {
        let bad = ContentPackPayload {
            pack_id: "bad-pack".to_string(),
            stage: 2,
            version: "1.0.0".to_string(),
            title: "Bad Pack".to_string(),
            description: "Invalid quote".to_string(),
            items: vec![PackPracticeItemPayload {
                item_id: "r1".to_string(),
                skill: "reading".to_string(),
                accent: "neutral".to_string(),
                band_level: 6.0,
                title: "Test".to_string(),
                passage_text: "Water evaporates faster at higher temperatures.".to_string(),
                questions: vec![PackReadingQuestion {
                    question_id: "q1".to_string(),
                    question_type: "TFNG".to_string(),
                    prompt: "Heat accelerates evaporation.".to_string(),
                    word_limit: None,
                    options: vec![],
                    answer: "TRUE".to_string(),
                    evidence_quote: "This sentence is fabricated".to_string(),
                    logic_proof: Some("Matches passage".to_string()),
                }],
            }],
            vocab_seeds: vec![],
        };
        assert!(validate_pack_payload(&bad).is_err());
    }
}
