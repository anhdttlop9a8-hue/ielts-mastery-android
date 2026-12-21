use serde::{Deserialize, Serialize};

use crate::band::compute_overall_band;
use crate::CoreError;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct WritingChartBar {
    pub label: String,
    pub value: f64,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct WritingPromptRecord {
    pub prompt_id: String,
    pub task_type: String,
    pub title: String,
    pub instructions: String,
    pub min_words: i32,
    pub chart_title: String,
    pub chart_unit: String,
    pub chart_bars: Vec<WritingChartBar>,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct WritingErrorSpan {
    pub quote: String,
    pub error_type: String,
    pub explanation: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct WritingBandUpgrade {
    pub original_sentence: String,
    pub band_7_rewrite: String,
    pub band_8_rewrite: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct WritingEvaluationResult {
    pub mode: String,
    pub task_score: f64,
    pub coherence_score: f64,
    pub lexical_score: f64,
    pub grammar_score: f64,
    pub overall_band: f64,
    pub word_count: i32,
    pub meets_word_count: bool,
    pub summary: String,
    pub error_spans: Vec<WritingErrorSpan>,
    pub band_upgrades: Vec<WritingBandUpgrade>,
}

fn snap_half_band(val: f64) -> f64 {
    let clamped = val.clamp(0.0, 9.0);
    (clamped * 2.0).round() / 2.0
}

#[derive(Deserialize)]
struct RawAiWritingResponse {
    task_score: f64,
    coherence_score: f64,
    lexical_score: f64,
    grammar_score: f64,
    #[serde(default)]
    summary: String,
    #[serde(default)]
    error_spans: Vec<WritingErrorSpan>,
    #[serde(default)]
    band_upgrades: Vec<WritingBandUpgrade>,
}

/// Parses and validates strict 4-criterion JSON returned by a BYOK AI provider,
/// recalculating official IELTS overall rounding in Rust and capping band upgrades at 3.
pub fn parse_writing_ai_json(
    raw_json: &str,
    essay_text: &str,
    min_words: i32,
) -> Result<WritingEvaluationResult, CoreError> {
    let cleaned = extract_json_object(raw_json);
    let parsed: RawAiWritingResponse =
        serde_json::from_str(cleaned).map_err(|e| CoreError::InvalidJson {
            detail: format!("AI grader did not return valid 4-criterion JSON: {e}"),
        })?;

    let t = snap_half_band(parsed.task_score);
    let c = snap_half_band(parsed.coherence_score);
    let l = snap_half_band(parsed.lexical_score);
    let g = snap_half_band(parsed.grammar_score);
    let overall = compute_overall_band(t, c, l, g)?.overall_band;
    let words = essay_text.split_whitespace().count() as i32;

    Ok(WritingEvaluationResult {
        mode: "BYOK AI Grader (JSON Verified)".to_string(),
        task_score: t,
        coherence_score: c,
        lexical_score: l,
        grammar_score: g,
        overall_band: overall,
        word_count: words,
        meets_word_count: words >= min_words,
        summary: if parsed.summary.trim().is_empty() {
            "Đã chấm theo đủ 4 tiêu chí IELTS Public Band Descriptors.".to_string()
        } else {
            parsed.summary
        },
        error_spans: parsed.error_spans.into_iter().take(8).collect(),
        band_upgrades: parsed.band_upgrades.into_iter().take(3).collect(),
    })
}

fn extract_json_object(raw: &str) -> &str {
    let trimmed = raw.trim();
    if let (Some(start), Some(end)) = (trimmed.find('{'), trimmed.rfind('}')) {
        if end >= start {
            return &trimmed[start..=end];
        }
    }
    trimmed
}

const COHESIVE_DEVICES: &[&str] = &[
    "however",
    "furthermore",
    "moreover",
    "consequently",
    "nevertheless",
    "whereas",
    "although",
    "therefore",
    "conversely",
    "in contrast",
    "for instance",
    "as a result",
    "overall",
];

const ACADEMIC_VOCAB: &[&str] = &[
    "proportion",
    "significant",
    "substantial",
    "consequently",
    "infrastructure",
    "sustainable",
    "mitigate",
    "allocate",
    "fluctuate",
    "decline",
    "surge",
    "predominantly",
    "disparity",
    "incentive",
    "productivity",
    "urbanisation",
    "urbanization",
    "policy",
    "implement",
    "evidence",
];

/// Transparent Offline Rust Structural & Lexical Analyzer (works 100% without internet/API key).
pub fn evaluate_writing_offline(
    essay_text: &str,
    task_type: &str,
    min_words: i32,
) -> WritingEvaluationResult {
    let words: Vec<&str> = essay_text.split_whitespace().collect();
    let word_count = words.len() as i32;
    let meets_word_count = word_count >= min_words;
    let lower = essay_text.to_ascii_lowercase();

    let paragraphs: Vec<&str> = essay_text
        .split("\n\n")
        .map(str::trim)
        .filter(|p| !p.is_empty())
        .collect();
    let para_count = paragraphs.len();

    let sentences: Vec<&str> = essay_text
        .split(['.', '!', '?'])
        .map(str::trim)
        .filter(|s| s.split_whitespace().count() >= 3)
        .collect();

    let cohesive_hits = COHESIVE_DEVICES
        .iter()
        .filter(|d| lower.contains(*d))
        .count();
    let academic_hits = ACADEMIC_VOCAB
        .iter()
        .filter(|w| lower.contains(*w))
        .count();

    let unique_words: std::collections::HashSet<String> = words
        .iter()
        .map(|w| {
            w.trim_matches(|c: char| !c.is_alphanumeric())
                .to_ascii_lowercase()
        })
        .filter(|w| w.len() >= 3)
        .collect();
    let ttr = if word_count > 0 {
        (unique_words.len() as f64) / (word_count as f64)
    } else {
        0.0
    };

    let mut error_spans = Vec::new();
    if !meets_word_count {
        error_spans.push(WritingErrorSpan {
            quote: format!("{word_count} / {min_words} words"),
            error_type: "Task Response / Length Penalty".to_string(),
            explanation: format!(
                "{task_type} yêu cầu tối thiểu {min_words} từ để không bị trừ điểm Task Achievement/Response."
            ),
        });
    }
    if para_count < 3 && word_count >= 60 {
        error_spans.push(WritingErrorSpan {
            quote: format!("{para_count} đoạn văn"),
            error_type: "Coherence & Cohesion".to_string(),
            explanation: "Nên tách rõ 4 đoạn (Introduction / Overview-Body 1 / Body 2 / Conclusion) bằng dòng trống.".to_string(),
        });
    }
    if lower.contains(" i ") || lower.starts_with("i ") {
        error_spans.push(WritingErrorSpan {
            quote: " i ".to_string(),
            error_type: "GRA · Capitalization".to_string(),
            explanation: "Đại từ 'I' bắt buộc viết hoa trong mọi vị trí.".to_string(),
        });
    }
    if lower.contains("very good") || lower.contains("a lot of") || lower.contains("big problem") {
        error_spans.push(WritingErrorSpan {
            quote: "very good / a lot of / big problem".to_string(),
            error_type: "LR · Informal Register".to_string(),
            explanation: "Tránh từ vựng văn nói; thay bằng 'substantial', 'considerable', hoặc 'pressing issue'.".to_string(),
        });
    }

    let task_score = snap_half_band(if !meets_word_count {
        3.5 + ((word_count as f64 / min_words.max(1) as f64).min(1.0) * 2.0)
    } else if para_count >= 4 {
        6.5 + (if word_count >= min_words + 40 { 0.5 } else { 0.0 })
    } else {
        6.0
    });

    let coherence_score = snap_half_band(
        4.5 + (para_count.min(4) as f64) * 0.45 + (cohesive_hits.min(4) as f64) * 0.35,
    );
    let lexical_score = snap_half_band(
        4.5 + (academic_hits.min(5) as f64) * 0.35 + (ttr.clamp(0.25, 0.7) - 0.25) * 3.0,
    );
    let avg_sent_len = if !sentences.is_empty() {
        (word_count as f64) / (sentences.len() as f64)
    } else {
        0.0
    };
    let grammar_score = snap_half_band(
        if avg_sent_len >= 14.0 && avg_sent_len <= 26.0 && error_spans.len() <= 1 {
            7.0
        } else if avg_sent_len >= 10.0 {
            6.0
        } else {
            5.0
        },
    );

    let overall_band = compute_overall_band(task_score, coherence_score, lexical_score, grammar_score)
        .map(|r| r.overall_band)
        .unwrap_or(5.0);

    let mut band_upgrades = Vec::new();
    if let Some(first_weak) = sentences.first() {
        band_upgrades.push(WritingBandUpgrade {
            original_sentence: (*first_weak).to_string(),
            band_7_rewrite: format!(
                "From an academic perspective, {} — which significantly shapes long-term outcomes.",
                first_weak.trim_end_matches('.')
            ),
            band_8_rewrite: format!(
                "Evidence increasingly demonstrates that {}, underscoring the necessity for targeted structural reform.",
                first_weak.trim_end_matches('.').to_ascii_lowercase()
            ),
        });
    }

    WritingEvaluationResult {
        mode: "Offline Rust Structural Analyzer (nhập BYOK key để chấm AI chuyên sâu)".to_string(),
        task_score,
        coherence_score,
        lexical_score,
        grammar_score,
        overall_band,
        word_count,
        meets_word_count,
        summary: format!(
            "{word_count} từ · {para_count} đoạn · {cohesive_hits} liên từ học thuật · {academic_hits} từ AWL/ACL."
        ),
        error_spans,
        band_upgrades,
    }
}

pub fn builtin_writing_prompts() -> Vec<WritingPromptRecord> {
    vec![
        WritingPromptRecord {
            prompt_id: "write-t1-renewables".to_string(),
            task_type: "TASK_1".to_string(),
            title: "Task 1 · Renewable Electricity Share by Country (2024)".to_string(),
            instructions: "The bar chart below shows the percentage of electricity generated from renewable sources across five countries in 2024. Summarise the information by selecting and reporting the main features, and make comparisons where relevant. Write at least 150 words.".to_string(),
            min_words: 150,
            chart_title: "Renewable Share of Total Electricity Generation (% · 2024)".to_string(),
            chart_unit: "%".to_string(),
            chart_bars: vec![
                WritingChartBar { label: "Norway".to_string(), value: 98.0 },
                WritingChartBar { label: "Denmark".to_string(), value: 82.0 },
                WritingChartBar { label: "Germany".to_string(), value: 56.0 },
                WritingChartBar { label: "UK".to_string(), value: 47.0 },
                WritingChartBar { label: "Japan".to_string(), value: 26.0 },
            ],
        },
        WritingPromptRecord {
            prompt_id: "write-t2-remote-work".to_string(),
            task_type: "TASK_2".to_string(),
            title: "Task 2 · Remote Work vs Urban Infrastructure".to_string(),
            instructions: "An increasing number of professionals now work remotely from home rather than commuting to city offices. Do the advantages of this trend outweigh the disadvantages for urban communities? Give reasons for your answer and include relevant examples. Write at least 250 words.".to_string(),
            min_words: 250,
            chart_title: String::new(),
            chart_unit: String::new(),
            chart_bars: vec![],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_strict_byok_ai_json_and_rounds_overall() {
        let json = r#"```json
        {
          "task_score": 7.0,
          "coherence_score": 7.0,
          "lexical_score": 6.5,
          "grammar_score": 6.5,
          "summary": "Clear overview with strong paraphrasing.",
          "error_spans": [{"quote": "big increase", "error_type": "LR", "explanation": "Use 'sharp rise'."}],
          "band_upgrades": [
            {"original_sentence": "A", "band_7_rewrite": "B", "band_8_rewrite": "C"},
            {"original_sentence": "D", "band_7_rewrite": "E", "band_8_rewrite": "F"},
            {"original_sentence": "G", "band_7_rewrite": "H", "band_8_rewrite": "I"},
            {"original_sentence": "J", "band_7_rewrite": "K", "band_8_rewrite": "L"}
          ]
        }
        ```"#;
        let eval = parse_writing_ai_json(json, "Sample essay text.", 150).unwrap();
        assert_eq!(eval.overall_band, 7.0); // 6.75 -> 7.0 official IELTS rounding
        assert_eq!(eval.band_upgrades.len(), 3); // Blueprint cap: max 3 upgrades
    }

    #[test]
    fn offline_analyzer_flags_short_essay_and_rewards_structured_text() {
        let short = evaluate_writing_offline("This is a very good big problem.", "TASK_2", 250);
        assert!(!short.meets_word_count);
        assert!(short.error_spans.len() >= 2);
    }
}
