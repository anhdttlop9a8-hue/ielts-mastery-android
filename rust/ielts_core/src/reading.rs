use crate::pack::PackReadingQuestion;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingQuestionRecord {
    pub question_id: String,
    pub question_type: String,
    pub prompt: String,
    pub word_limit: Option<i32>,
    pub options: Vec<String>,
    pub answer: String,
    pub evidence_quote: String,
    pub evidence_start_utf16: i32,
    pub evidence_end_utf16: i32,
    pub logic_proof: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingPassageDetail {
    pub item_id: String,
    pub pack_id: String,
    pub title: String,
    pub band_level: f64,
    pub passage_text: String,
    pub word_count: i32,
    pub questions: Vec<ReadingQuestionRecord>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingAnswerInput {
    pub question_id: String,
    pub user_answer: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingQuestionGraded {
    pub question_id: String,
    pub question_type: String,
    pub user_answer: String,
    pub correct_answer: String,
    pub is_correct: bool,
    pub error_category: String,
    pub evidence_quote: String,
    pub evidence_start_utf16: i32,
    pub evidence_end_utf16: i32,
    pub logic_proof: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingSubmissionResult {
    pub item_id: String,
    pub correct_count: i32,
    pub total_count: i32,
    pub estimated_band: f64,
    pub results: Vec<ReadingQuestionGraded>,
    pub logged_mistakes_count: i32,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ReadingHighlightRecord {
    pub highlight_id: String,
    pub item_id: String,
    pub start_utf16: i32,
    pub end_utf16: i32,
    pub color_key: String,
    pub note: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct MistakeLogRecord {
    pub log_id: String,
    pub item_id: String,
    pub skill: String,
    pub error_category: String,
    pub user_answer: String,
    pub correction: String,
    pub linked_fsrs_id: Option<String>,
}

/// Converts a verbatim substring match to exact UTF-16 offsets for Kotlin `AnnotatedString`.
pub fn find_evidence_utf16_range(passage: &str, quote: &str) -> (i32, i32) {
    if quote.is_empty() {
        return (0, 0);
    }
    if let Some(byte_start) = passage.find(quote) {
        let start_u16 = passage[..byte_start].encode_utf16().count() as i32;
        let len_u16 = quote.encode_utf16().count() as i32;
        (start_u16, start_u16 + len_u16)
    } else {
        (0, 0)
    }
}

pub fn build_question_record(passage: &str, q: &PackReadingQuestion) -> ReadingQuestionRecord {
    let (start_u16, end_u16) = find_evidence_utf16_range(passage, &q.evidence_quote);
    ReadingQuestionRecord {
        question_id: q.question_id.clone(),
        question_type: q.question_type.clone(),
        prompt: q.prompt.clone(),
        word_limit: q.word_limit,
        options: q.options.clone(),
        answer: q.answer.clone(),
        evidence_quote: q.evidence_quote.clone(),
        evidence_start_utf16: start_u16,
        evidence_end_utf16: end_u16,
        logic_proof: q.logic_proof.clone().unwrap_or_default(),
    }
}

const UK_TO_US_SPELLING: &[(&str, &str)] = &[
    ("colour", "color"),
    ("colours", "colors"),
    ("favour", "favor"),
    ("honour", "honor"),
    ("labour", "labor"),
    ("neighbour", "neighbor"),
    ("neighbours", "neighbors"),
    ("behaviour", "behavior"),
    ("behaviours", "behaviors"),
    ("organise", "organize"),
    ("organised", "organized"),
    ("organising", "organizing"),
    ("organisation", "organization"),
    ("realise", "realize"),
    ("recognise", "recognize"),
    ("analyse", "analyze"),
    ("analysed", "analyzed"),
    ("centre", "center"),
    ("centres", "centers"),
    ("metre", "meter"),
    ("metres", "meters"),
    ("theatre", "theater"),
    ("travelling", "traveling"),
    ("travelled", "traveled"),
    ("cancelled", "canceled"),
    ("defence", "defense"),
    ("licence", "license"),
    ("programme", "program"),
    ("programmes", "programs"),
    ("grey", "gray"),
    ("ageing", "aging"),
    ("catalogue", "catalog"),
    ("dialogue", "dialog"),
    ("fulfil", "fulfill"),
    ("modelling", "modeling"),
    ("practise", "practice"),
    ("judgement", "judgment"),
    ("acknowledgement", "acknowledgment"),
    ("urbanisation", "urbanization"),
    ("industrialisation", "industrialization"),
    ("prioritise", "prioritize"),
    ("minimise", "minimize"),
    ("maximise", "maximize"),
];

pub fn normalize_ielts_text(raw: &str) -> String {
    raw.split_whitespace()
        .map(|tok| {
            let clean = tok
                .trim_matches(|c: char| !c.is_alphanumeric() && c != '-' && c != '\'')
                .to_ascii_lowercase();
            for (uk, us) in UK_TO_US_SPELLING {
                if clean == *uk {
                    return (*us).to_string();
                }
            }
            clean
        })
        .filter(|t| !t.is_empty())
        .collect::<Vec<_>>()
        .join(" ")
}

fn normalize_tfng(raw: &str) -> String {
    match raw.trim().to_ascii_uppercase().as_str() {
        "T" | "TRUE" => "TRUE".to_string(),
        "F" | "FALSE" => "FALSE".to_string(),
        "NG" | "NOT GIVEN" | "NOTGIVEN" => "NOT GIVEN".to_string(),
        "Y" | "YES" => "YES".to_string(),
        "N" | "NO" => "NO".to_string(),
        other => other.to_string(),
    }
}

pub fn grade_single_question(
    passage: &str,
    q: &PackReadingQuestion,
    user_raw: &str,
) -> ReadingQuestionGraded {
    let (start_u16, end_u16) = find_evidence_utf16_range(passage, &q.evidence_quote);
    let trimmed = user_raw.trim();
    let qt = q.question_type.to_ascii_uppercase();

    if trimmed.is_empty() {
        return ReadingQuestionGraded {
            question_id: q.question_id.clone(),
            question_type: q.question_type.clone(),
            user_answer: String::new(),
            correct_answer: q.answer.clone(),
            is_correct: false,
            error_category: "Unanswered".to_string(),
            evidence_quote: q.evidence_quote.clone(),
            evidence_start_utf16: start_u16,
            evidence_end_utf16: end_u16,
            logic_proof: q.logic_proof.clone().unwrap_or_default(),
        };
    }

    if let Some(limit) = q.word_limit {
        let word_count = trimmed.split_whitespace().count() as i32;
        if word_count > limit {
            return ReadingQuestionGraded {
                question_id: q.question_id.clone(),
                question_type: q.question_type.clone(),
                user_answer: trimmed.to_string(),
                correct_answer: q.answer.clone(),
                is_correct: false,
                error_category: format!("Exceeded word limit (max {limit} words)"),
                evidence_quote: q.evidence_quote.clone(),
                evidence_start_utf16: start_u16,
                evidence_end_utf16: end_u16,
                logic_proof: q.logic_proof.clone().unwrap_or_default(),
            };
        }
    }

    let is_correct = if qt == "TFNG" || qt == "YNNG" {
        normalize_tfng(trimmed) == normalize_tfng(&q.answer)
    } else if qt == "MCQ" {
        trimmed.eq_ignore_ascii_case(q.answer.trim())
            || trimmed
                .chars()
                .next()
                .map(|c| c.to_ascii_uppercase().to_string())
                == q.answer
                    .trim()
                    .chars()
                    .next()
                    .map(|c| c.to_ascii_uppercase().to_string())
                && q.answer.trim().len() == 1
    } else {
        // Short-answer / gap-fill: accept slash-separated variants and UK/US spelling
        let user_norm = normalize_ielts_text(trimmed);
        q.answer
            .split('|')
            .any(|variant| normalize_ielts_text(variant) == user_norm)
    };

    let error_category = if is_correct {
        String::new()
    } else if qt == "TFNG" || qt == "YNNG" {
        "TFNG/YNNG Logic Trap (Contradiction vs Not Given)".to_string()
    } else if qt == "MCQ" {
        "MCQ Distractor / Paraphrase Trap".to_string()
    } else {
        "Scanning / Exact Detail Mismatch".to_string()
    };

    ReadingQuestionGraded {
        question_id: q.question_id.clone(),
        question_type: q.question_type.clone(),
        user_answer: trimmed.to_string(),
        correct_answer: q.answer.clone(),
        is_correct,
        error_category,
        evidence_quote: q.evidence_quote.clone(),
        evidence_start_utf16: start_u16,
        evidence_end_utf16: end_u16,
        logic_proof: q.logic_proof.clone().unwrap_or_default(),
    }
}

pub fn estimate_reading_band(correct: i32, total: i32) -> f64 {
    if total <= 0 {
        return 0.0;
    }
    let ratio = (correct as f64) / (total as f64);
    // Maps accuracy percentage onto official IELTS Academic Reading 40-item band curve
    let scaled_40 = (ratio * 40.0).round() as i32;
    match scaled_40 {
        39..=40 => 9.0,
        37..=38 => 8.5,
        35..=36 => 8.0,
        33..=34 => 7.5,
        30..=32 => 7.0,
        27..=29 => 6.5,
        23..=26 => 6.0,
        19..=22 => 5.5,
        15..=18 => 5.0,
        13..=14 => 4.5,
        10..=12 => 4.0,
        6..=9 => 3.5,
        4..=5 => 3.0,
        1..=3 => 2.5,
        _ => 0.0,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn accepts_uk_and_us_spelling_variants_and_enforces_word_limit() {
        let q = PackReadingQuestion {
            question_id: "q1".to_string(),
            question_type: "SHORT_ANSWER".to_string(),
            prompt: "What urban process increased noise?".to_string(),
            word_limit: Some(2),
            options: vec![],
            answer: "rapid urbanisation".to_string(),
            evidence_quote: "rapid urbanisation".to_string(),
            logic_proof: None,
        };
        let passage = "During the 1960s, rapid urbanisation altered acoustic environments.";

        // US spelling accepted
        let us = grade_single_question(passage, &q, "Rapid Urbanization").is_correct;
        assert!(us);

        // Over 2-word limit rejected
        let over = grade_single_question(passage, &q, "very rapid urbanisation");
        assert!(!over.is_correct);
        assert!(over.error_category.contains("word limit"));
    }

    #[test]
    fn computes_exact_utf16_offsets_with_unicode_characters() {
        let passage = "Band 0.0 → 8.0: “human comfort” improves.";
        let quote = "human comfort";
        let (s, e) = find_evidence_utf16_range(passage, quote);
        let u16s: Vec<u16> = passage.encode_utf16().collect();
        let sliced = String::from_utf16(&u16s[s as usize..e as usize]).unwrap();
        assert_eq!(sliced, quote);
    }
}
