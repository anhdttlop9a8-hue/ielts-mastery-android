use std::collections::HashMap;

use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct PlacementQuestionRecord {
    pub question_id: String,
    pub stage_level: i32,
    pub skill: String,
    pub prompt: String,
    pub passage_snippet: String,
    pub options: Vec<String>,
    pub correct_index: i32,
    pub explanation: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PlacementAnswerInput {
    pub question_id: String,
    pub selected_index: i32,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PlacementResultRecord {
    pub correct_count: i32,
    pub total_count: i32,
    pub diagnosed_band: f64,
    pub cefr_level: String,
    pub recommended_stage: i32,
    pub stage_label: String,
    pub summary: String,
}

pub fn builtin_placement_questions() -> Vec<PlacementQuestionRecord> {
    vec![
        PlacementQuestionRecord {
            question_id: "pt-01".to_string(),
            stage_level: 1,
            skill: "Grammar · A1-A2".to_string(),
            prompt: "Choose the grammatically correct sentence for a regular habit:".to_string(),
            passage_snippet: "Stage 1 Foundation check (0.0 → 4.0)".to_string(),
            options: vec![
                "She go to the library every Saturday morning.".to_string(),
                "She goes to the library every Saturday morning.".to_string(),
                "She is going to the library every Saturday morning.".to_string(),
                "She going to the library every Saturday morning.".to_string(),
            ],
            correct_index: 1,
            explanation: "Thì hiện tại đơn với ngôi thứ 3 số ít (She) chia động từ 'goes' cho thói quen lặp lại.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-02".to_string(),
            stage_level: 1,
            skill: "Vocabulary · NGSL".to_string(),
            prompt: "The train was delayed by forty minutes, so passengers had to ____ in the waiting hall.".to_string(),
            passage_snippet: "High-frequency daily English (NGSL)".to_string(),
            options: vec![
                "remain".to_string(),
                "invent".to_string(),
                "repair".to_string(),
                "divide".to_string(),
            ],
            correct_index: 0,
            explanation: "'remain' (ở lại) là từ vựng tự nhiên nhất trong ngữ cảnh đợi tàu bị hoãn.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-03".to_string(),
            stage_level: 2,
            skill: "Listening Trap · Pre-IELTS".to_string(),
            prompt: "Read the dialogue transcript. What time does the museum workshop ACTUALLY begin?".to_string(),
            passage_snippet: "\"I thought the pottery workshop started at 2:15?\" — \"That was last month's schedule. We moved it forward by thirty minutes, though doors open at 1:30.\"".to_string(),
            options: vec![
                "1:30 PM".to_string(),
                "1:45 PM".to_string(),
                "2:15 PM".to_string(),
                "2:45 PM".to_string(),
            ],
            correct_index: 1,
            explanation: "Bẫy Distractor kinh điển IELTS: 2:15 là lịch cũ, dời sớm 30 phút ('moved forward by thirty minutes') = 1:45 PM; 1:30 chỉ là giờ mở cửa.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-04".to_string(),
            stage_level: 2,
            skill: "Grammar · Complex Clause".to_string(),
            prompt: "____ heavy rainfall slowed construction, the bridge opened ahead of its revised deadline.".to_string(),
            passage_snippet: "Pre-IELTS → Intermediate linker control".to_string(),
            options: vec![
                "Despite".to_string(),
                "However".to_string(),
                "Although".to_string(),
                "Because of".to_string(),
            ],
            correct_index: 2,
            explanation: "'Although' đi kèm mệnh đề đầy đủ (S + V: heavy rainfall slowed); 'Despite' chỉ đi với danh từ/cụm danh từ.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-05".to_string(),
            stage_level: 3,
            skill: "Reading TFNG · Intermediate".to_string(),
            prompt: "Statement: 'Most solar microgrids in rural Kenya have already replaced national power lines.'".to_string(),
            passage_snippet: "Excerpt: \"Community solar microgrids have rapidly expanded access to lighting across off-grid villages in northern Kenya, yet their capacity remains insufficient to power heavy agricultural machinery.\"".to_string(),
            options: vec![
                "TRUE".to_string(),
                "FALSE".to_string(),
                "NOT GIVEN".to_string(),
            ],
            correct_index: 2,
            explanation: "NOT GIVEN: Đoạn trích chỉ nói microgrid mở rộng ở làng chưa có lưới điện ('off-grid'), hoàn toàn không nhắc tới việc thay thế đường dây điện quốc gia.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-06".to_string(),
            stage_level: 3,
            skill: "Academic Vocabulary · AWL".to_string(),
            prompt: "Which word best replaces 'greatly reduce' in an IELTS Writing Task 2 essay on traffic congestion?".to_string(),
            passage_snippet: "Expanding suburban rail networks can ____ peak-hour congestion across metropolitan highways.".to_string(),
            options: vec![
                "alleviate".to_string(),
                "aggravate".to_string(),
                "accumulate".to_string(),
                "allocate".to_string(),
            ],
            correct_index: 0,
            explanation: "'alleviate congestion' (giảm nhẹ ùn tắc) là academic collocation chuẩn Band 7.0+; 'aggravate' mang nghĩa ngược lại (làm trầm trọng thêm).".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-07".to_string(),
            stage_level: 4,
            skill: "Reading Paraphrase · Band 7.5".to_string(),
            prompt: "Which statement accurately captures the author's caveat in the excerpt?".to_string(),
            passage_snippet: "Excerpt: \"While longitudinal cohort studies consistently link walkable neighbourhoods with lower cardiovascular mortality, self-selection bias complicates causal claims: healthier households may simply prefer pedestrian-friendly districts.\"".to_string(),
            options: vec![
                "Walkable neighbourhoods fail to show any correlation with heart health.".to_string(),
                "Existing health differences among residents who choose walkable areas make cause-and-effect harder to prove.".to_string(),
                "Cohort studies prove that rebuilding sidewalks immediately lowers mortality.".to_string(),
                "Cardiovascular disease prevents families from moving to urban centres.".to_string(),
            ],
            correct_index: 1,
            explanation: "'self-selection bias complicates causal claims' đồng nghĩa trực tiếp với việc khó chứng minh quan hệ nhân quả do người vốn khỏe hơn có xu hướng tự chọn khu đi bộ.".to_string(),
        },
        PlacementQuestionRecord {
            question_id: "pt-08".to_string(),
            stage_level: 5,
            skill: "Academic Hedging · Band 8.0+".to_string(),
            prompt: "Which sentence demonstrates Band 8.0+ academic nuance without overgeneralization?".to_string(),
            passage_snippet: "Topic: Remote work and employee innovation in knowledge industries.".to_string(),
            options: vec![
                "Remote work always destroys innovation everywhere and must be banned immediately.".to_string(),
                "Remote work is good because people like staying at home and saving bus money.".to_string(),
                "Although hybrid arrangements can erode serendipitous cross-team exchanges, targeted in-person sprints appear to offset much of that collaborative loss.".to_string(),
                "In modern society today, remote work has many advantages and disadvantages that everyone knows.".to_string(),
            ],
            correct_index: 2,
            explanation: "Câu 3 sử dụng cấu trúc nhượng bộ sắc bén ('Although...'), từ vựng chính xác ('erode serendipitous exchanges', 'offset') và hedging học thuật ('can', 'appear to').".to_string(),
        },
    ]
}

pub fn evaluate_placement(answers: &[PlacementAnswerInput]) -> PlacementResultRecord {
    let questions = builtin_placement_questions();
    let answer_map: HashMap<&str, i32> = answers
        .iter()
        .map(|a| (a.question_id.as_str(), a.selected_index))
        .collect();

    let mut correct_count = 0i32;
    let mut weighted_points = 0.0f64;
    let mut max_points = 0.0f64;

    for q in &questions {
        let weight = match q.stage_level {
            1 => 1.0,
            2 => 1.25,
            3 => 1.5,
            4 => 1.85,
            _ => 2.1,
        };
        max_points += weight;
        if answer_map.get(q.question_id.as_str()).copied() == Some(q.correct_index) {
            correct_count += 1;
            weighted_points += weight;
        }
    }

    let ratio = if max_points > 0.0 {
        weighted_points / max_points
    } else {
        0.0
    };

    // Map weighted ratio to realistic diagnostic IELTS Band (3.0 -> 8.0)
    let raw_band = 3.0 + ratio * 5.0;
    let diagnosed_band = ((raw_band * 2.0).round() / 2.0).clamp(3.0, 8.0);

    let (cefr_level, recommended_stage, stage_label) = match diagnosed_band {
        b if b < 4.0 => ("A2", 1, "Chặng 1 · Foundation (0.0 → 4.0)"),
        b if b < 5.5 => ("B1", 2, "Chặng 2 · Pre-IELTS (4.0 → 5.5)"),
        b if b < 6.5 => ("B2", 3, "Chặng 3 · Intermediate (5.5 → 6.5)"),
        b if b < 7.5 => ("C1", 4, "Chặng 4 · Advanced (6.5 → 7.5)"),
        _ => ("C1+", 5, "Chặng 5 · Mastery (7.5 → 8.0+)"),
    };

    let summary = format!(
        "Đúng {}/{} câu chẩn đoán đa kỹ năng. Hệ thống xác định nền tảng hiện tại Band {:.1} (CEFR {}) và tự động mở khóa {}.",
        correct_count,
        questions.len(),
        diagnosed_band,
        cefr_level,
        stage_label
    );

    PlacementResultRecord {
        correct_count,
        total_count: questions.len() as i32,
        diagnosed_band,
        cefr_level: cefr_level.to_string(),
        recommended_stage,
        stage_label: stage_label.to_string(),
        summary,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn perfect_placement_maps_to_band_8_stage_5() {
        let qs = builtin_placement_questions();
        let all_right: Vec<PlacementAnswerInput> = qs
            .iter()
            .map(|q| PlacementAnswerInput {
                question_id: q.question_id.clone(),
                selected_index: q.correct_index,
            })
            .collect();
        let res = evaluate_placement(&all_right);
        assert_eq!(res.correct_count, 8);
        assert_eq!(res.diagnosed_band, 8.0);
        assert_eq!(res.recommended_stage, 5);
    }

    #[test]
    fn beginner_placement_maps_to_stage_1() {
        let res = evaluate_placement(&[PlacementAnswerInput {
            question_id: "pt-01".to_string(),
            selected_index: 1,
        }]);
        assert_eq!(res.correct_count, 1);
        assert!(res.diagnosed_band <= 4.0);
        assert_eq!(res.recommended_stage, 1);
    }
}
