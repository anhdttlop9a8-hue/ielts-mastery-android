use serde::{Deserialize, Serialize};

use crate::reading::normalize_ielts_text;

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct ListeningSegmentRecord {
    pub segment_id: String,
    pub speaker: String,
    pub accent: String,
    pub start_ms: i64,
    pub end_ms: i64,
    pub text: String,
    pub is_distractor: bool,
    pub key_cue: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct ListeningQuestionRecord {
    pub question_id: String,
    pub prompt: String,
    pub answer: String,
    pub cue_segment_id: String,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct ListeningSessionRecord {
    pub item_id: String,
    pub title: String,
    pub accent_mix: String,
    pub band_level: f64,
    pub audio_url: String,
    pub segments: Vec<ListeningSegmentRecord>,
    pub questions: Vec<ListeningQuestionRecord>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct DictationGradeResult {
    pub accuracy_pct: i32,
    pub matched_words: i32,
    pub total_words: i32,
    pub missed_words: Vec<String>,
    pub extra_words: Vec<String>,
    pub is_passed: bool,
}

pub fn grade_dictation(expected_text: &str, user_text: &str) -> DictationGradeResult {
    let exp_norm = normalize_ielts_text(expected_text);
    let usr_norm = normalize_ielts_text(user_text);

    let exp_words: Vec<&str> = exp_norm.split_whitespace().collect();
    let usr_words: Vec<&str> = usr_norm.split_whitespace().collect();

    if exp_words.is_empty() {
        return DictationGradeResult {
            accuracy_pct: 100,
            matched_words: 0,
            total_words: 0,
            missed_words: vec![],
            extra_words: vec![],
            is_passed: true,
        };
    }

    // Longest Common Subsequence (LCS) gives fair word-level dictation alignment
    let m = exp_words.len();
    let n = usr_words.len();
    let mut dp = vec![vec![0usize; n + 1]; m + 1];
    for i in (0..m).rev() {
        for j in (0..n).rev() {
            dp[i][j] = if exp_words[i] == usr_words[j] {
                1 + dp[i + 1][j + 1]
            } else {
                dp[i + 1][j].max(dp[i][j + 1])
            };
        }
    }

    let mut i = 0;
    let mut j = 0;
    let mut matched = 0i32;
    let mut missed = Vec::new();
    let mut extra = Vec::new();
    while i < m && j < n {
        if exp_words[i] == usr_words[j] {
            matched += 1;
            i += 1;
            j += 1;
        } else if dp[i + 1][j] >= dp[i][j + 1] {
            missed.push(exp_words[i].to_string());
            i += 1;
        } else {
            extra.push(usr_words[j].to_string());
            j += 1;
        }
    }
    while i < m {
        missed.push(exp_words[i].to_string());
        i += 1;
    }
    while j < n {
        extra.push(usr_words[j].to_string());
        j += 1;
    }

    let total = m as i32;
    let accuracy_pct = (((matched as f64) / (total as f64)) * 100.0).round() as i32;

    DictationGradeResult {
        accuracy_pct,
        matched_words: matched,
        total_words: total,
        missed_words: missed,
        extra_words: extra,
        is_passed: accuracy_pct >= 85,
    }
}

/// Built-in QA-verified multi-accent IELTS Listening sessions (UK 40% / US 25% / AU 20% / CA 15%)
/// containing authentic IELTS distractors and monotonic sentence timestamps.
pub fn builtin_listening_sessions() -> Vec<ListeningSessionRecord> {
    vec![
        ListeningSessionRecord {
            item_id: "list-s1-library-uk-au".to_string(),
            title: "Section 1 · University Library Membership".to_string(),
            accent_mix: "UK (en-GB) & AU (en-AU)".to_string(),
            band_level: 5.5,
            audio_url: String::new(),
            segments: vec![
                ListeningSegmentRecord {
                    segment_id: "seg1".to_string(),
                    speaker: "Librarian (UK)".to_string(),
                    accent: "en-GB".to_string(),
                    start_ms: 0,
                    end_ms: 5200,
                    text: "Good morning, welcome to the central university library. Are you registering as a postgraduate student today?".to_string(),
                    is_distractor: false,
                    key_cue: "postgraduate registration".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg2".to_string(),
                    speaker: "Student (AU)".to_string(),
                    accent: "en-AU".to_string(),
                    start_ms: 5200,
                    end_ms: 11800,
                    text: "Hi! Yes, I just moved from Melbourne. I was told the annual borrowing pass costs forty-five pounds, is that right?".to_string(),
                    is_distractor: true,
                    key_cue: "distractor price: 45 pounds".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg3".to_string(),
                    speaker: "Librarian (UK)".to_string(),
                    accent: "en-GB".to_string(),
                    start_ms: 11800,
                    end_ms: 19400,
                    text: "Oh sorry, that was last year's rate before we expanded the digital journals. Starting this term, it's fifty-two pounds.".to_string(),
                    is_distractor: false,
                    key_cue: "corrected rate: 52 pounds".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg4".to_string(),
                    speaker: "Student (AU)".to_string(),
                    accent: "en-AU".to_string(),
                    start_ms: 19400,
                    end_ms: 25600,
                    text: "No worries, fifty-two pounds is fine. Also, does the quiet reading room open at eight o'clock on Saturdays?".to_string(),
                    is_distractor: true,
                    key_cue: "distractor time: 8:00".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg5".to_string(),
                    speaker: "Librarian (UK)".to_string(),
                    accent: "en-GB".to_string(),
                    start_ms: 25600,
                    end_ms: 32800,
                    text: "Weekdays open at eight, whereas on Saturdays our staff unlock the reading wing at nine-thirty sharp.".to_string(),
                    is_distractor: false,
                    key_cue: "Saturday opening: 9:30".to_string(),
                },
            ],
            questions: vec![
                ListeningQuestionRecord {
                    question_id: "lq1".to_string(),
                    prompt: "How much does the annual borrowing pass cost this term (in pounds)?".to_string(),
                    answer: "52|fifty-two|fifty two".to_string(),
                    cue_segment_id: "seg3".to_string(),
                },
                ListeningQuestionRecord {
                    question_id: "lq2".to_string(),
                    prompt: "What time does the quiet reading wing open on Saturdays?".to_string(),
                    answer: "9:30|nine-thirty|nine thirty".to_string(),
                    cue_segment_id: "seg5".to_string(),
                },
            ],
        },
        ListeningSessionRecord {
            item_id: "list-s4-microplastics-us-ca".to_string(),
            title: "Section 4 · Coastal Wetland Filtration Lecture".to_string(),
            accent_mix: "US (en-US) & CA (en-CA)".to_string(),
            band_level: 7.5,
            audio_url: String::new(),
            segments: vec![
                ListeningSegmentRecord {
                    segment_id: "seg1".to_string(),
                    speaker: "Professor (US)".to_string(),
                    accent: "en-US".to_string(),
                    start_ms: 0,
                    end_ms: 7000,
                    text: "In today's environmental engineering seminar, we examine how restored coastal marshes trap synthetic microfibers before they reach open marine ecosystems.".to_string(),
                    is_distractor: false,
                    key_cue: "coastal marshes trap microfibers".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg2".to_string(),
                    speaker: "Professor (US)".to_string(),
                    accent: "en-US".to_string(),
                    start_ms: 7000,
                    end_ms: 14500,
                    text: "Early laboratory simulations estimated that dense reed beds could retain roughly forty percent of suspended particles, though field data later painted a far stronger picture.".to_string(),
                    is_distractor: true,
                    key_cue: "distractor figure: 40% lab estimate".to_string(),
                },
                ListeningSegmentRecord {
                    segment_id: "seg3".to_string(),
                    speaker: "Co-Researcher (CA)".to_string(),
                    accent: "en-CA".to_string(),
                    start_ms: 14500,
                    end_ms: 22400,
                    text: "Exactly. Across three tidal estuaries in British Columbia, sediment cores confirmed retention rates approaching seventy-eight percent whenever root density remained intact.".to_string(),
                    is_distractor: false,
                    key_cue: "actual field retention: 78%".to_string(),
                },
            ],
            questions: vec![
                ListeningQuestionRecord {
                    question_id: "lq1".to_string(),
                    prompt: "What percentage of suspended particles did field sediment cores retain?".to_string(),
                    answer: "78|78%|seventy-eight|seventy eight".to_string(),
                    cue_segment_id: "seg3".to_string(),
                },
            ],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn builtin_listening_passes_timestamp_and_distractor_qa() {
        let sessions = builtin_listening_sessions();
        assert_eq!(sessions.len(), 2);
        for s in sessions {
            let mut prev_end = 0;
            let mut has_distractor = false;
            for seg in &s.segments {
                assert!(seg.start_ms >= prev_end);
                assert!(seg.end_ms > seg.start_ms);
                prev_end = seg.end_ms;
                if seg.is_distractor {
                    has_distractor = true;
                }
            }
            assert!(has_distractor, "Listening session must contain authentic IELTS distractor");
        }
    }

    #[test]
    fn dictation_grader_accepts_uk_us_and_computes_accuracy() {
        let res = grade_dictation(
            "Starting this term, urbanisation costs fifty-two pounds.",
            "starting this term urbanization costs fifty-two pounds",
        );
        assert_eq!(res.accuracy_pct, 100);
        assert!(res.is_passed);

        let partial = grade_dictation("water channels scatter traffic reflections", "water scatter reflections");
        assert_eq!(partial.matched_words, 3);
        assert_eq!(partial.missed_words, vec!["channels", "traffic"]);
        assert!(!partial.is_passed);
    }
}
