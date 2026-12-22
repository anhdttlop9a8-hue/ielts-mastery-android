#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct DailyStepRecord {
    pub day_number: i32,
    pub short_label: String,
    pub title: String,
    pub why_vi: String,
    pub duration_mins: i32,
    pub action_type: String,
    pub target_id: String,
    pub completion_keys: Vec<String>,
}

#[allow(clippy::too_many_arguments)]
fn day(
    num: i32,
    short_label: &str,
    title: &str,
    why: &str,
    mins: i32,
    action_type: &str,
    target_id: &str,
    keys: &[&str],
) -> DailyStepRecord {
    DailyStepRecord {
        day_number: num,
        short_label: short_label.to_string(),
        title: title.to_string(),
        why_vi: why.to_string(),
        duration_mins: mins,
        action_type: action_type.to_string(),
        target_id: target_id.to_string(),
        completion_keys: keys.iter().map(|s| (*s).to_string()).collect(),
    }
}

/// Linear 14-day step-by-step path for complete beginners (0.0 -> 4.0+).
/// Every day is ONE focused 6–12 minute lesson — zero choice paralysis, 1 tap opens the exact screen.
pub fn builtin_beginner_daily_plan() -> Vec<DailyStepRecord> {
    vec![
        day(
            1,
            "Phát âm",
            "Nghe làm quen 12 nguyên âm đơn",
            "Chưa cần nhớ hết trong 1 ngày. Hôm nay chỉ cần bấm nghe vài âm đầu (/iː/, /ɪ/, /uː/) để quen tai tiếng Anh.",
            6,
            "ipa_mono",
            "monophthong",
            &["ipa-i-long", "ipa-i-short", "ipa-u-short", "ipa-u-long"],
        ),
        day(
            2,
            "Ngữ pháp",
            "Ghép câu tiếng Anh đầu tiên (am / is / are)",
            "Chỉ mất 6 phút để hiểu vì sao người Việt hay nói thiếu chữ 'is / am / are' trong câu đơn giản.",
            6,
            "grammar",
            "gram-01-tobe",
            &["gram-01-tobe"],
        ),
        day(
            3,
            "Từ vựng",
            "13 từ đầu tiên để chào hỏi & giới thiệu",
            "Nghe phát âm từng từ và câu ví dụ tiếng Việt. Học xong hệ thống tự lưu vào sổ để nhắc bạn ôn.",
            8,
            "vocab",
            "vocab-01-greetings",
            &["vocab-01-greetings"],
        ),
        day(
            4,
            "Đọc ngắn",
            "Đọc bài tiếng Anh ngắn đầu tiên (có dịch Việt)",
            "Chỉ 5 câu dễ hiểu về thói quen buổi sáng. Chạm bất kỳ từ nào chưa biết để nghe và xem nghĩa ngay.",
            7,
            "bilingual_read",
            "bi-read-01-morning",
            &["bi-read-01-morning"],
        ),
        day(
            5,
            "Phát âm",
            "Luyện tai phân biệt cặp âm dễ nhầm",
            "Thử thách nghe 10 cặp từ như 'sheep' (con cừu) và 'ship' (con tàu) — cực kỳ vui và hiệu quả.",
            6,
            "ipa_quiz",
            "minimal_pairs",
            &["ipa-minimal-pairs"],
        ),
        day(
            6,
            "Ngữ pháp",
            "Nói về thói quen hằng ngày (Hiện tại đơn)",
            "Nắm chắc mẹo thêm '-s / -es' và dùng 'don't / doesn't' để nói câu đúng ngay từ đầu.",
            7,
            "grammar",
            "gram-02-present-simple",
            &["gram-02-present-simple"],
        ),
        day(
            7,
            "Nghe dễ",
            "Nghe hội thoại vỡ lòng: Quán cà phê",
            "Bài nghe ngắn 4 câu giữa khách và nhân viên, có sẵn bản dịch tiếng Việt để bạn nghe không bị choáng.",
            7,
            "listening_beginner",
            "list-s0-beginner-cafe-uk-us",
            &["list-s0-beginner-cafe-uk-us"],
        ),
        day(
            8,
            "Từ vựng",
            "13 từ kể về một ngày của bạn",
            "Ghép nối trực tiếp với ngữ pháp Ngày 6 để tự kể được lịch sinh hoạt hằng ngày.",
            8,
            "vocab",
            "vocab-02-daily-routine",
            &["vocab-02-daily-routine"],
        ),
        day(
            9,
            "Phát âm",
            "Làm quen 8 nguyên âm đôi (/eɪ/, /aɪ/, /əʊ/)",
            "Sửa ngay lỗi đọc phẳng 'day' thành 'đê' hay 'go' thành 'gô' của người mới học.",
            6,
            "ipa_diph",
            "diphthong",
            &["ipa-ei", "ipa-ai", "ipa-ou"],
        ),
        day(
            10,
            "Ngữ pháp",
            "Việc đang xảy ra lúc này (Hiện tại tiếp diễn)",
            "Hiểu nhanh sự khác nhau giữa 'I work' (thói quen) và 'I am working' (đang làm ngay lúc này).",
            6,
            "grammar",
            "gram-03-present-continuous",
            &["gram-03-present-continuous"],
        ),
        day(
            11,
            "Đọc ngắn",
            "Đọc song ngữ: Thư viện thành phố",
            "5 câu ngắn về chủ đề rất hay gặp trong bài thi IELTS thật, có sẵn dịch Việt và từ điển 1 chạm.",
            8,
            "bilingual_read",
            "bi-read-02-library",
            &["bi-read-02-library"],
        ),
        day(
            12,
            "Ngữ pháp",
            "Kể lại chuyện đã qua (Quá khứ đơn)",
            "Chỉ cần nhớ 2 quy tắc ngắn: dùng '-ed / V2' khi kể và trả về nguyên mẫu sau 'didn't'.",
            7,
            "grammar",
            "gram-04-past-simple",
            &["gram-04-past-simple"],
        ),
        day(
            13,
            "Ngữ pháp",
            "Tránh lỗi mạo từ (a / an / the)",
            "Xóa bỏ lỗi sai phổ biến nhất của người Việt khi viết câu tiếng Anh cơ bản.",
            6,
            "grammar",
            "gram-05-articles",
            &["gram-05-articles"],
        ),
        day(
            14,
            "Về đích",
            "Ghép câu dài mạch lạc (and, but, so, because)",
            "Hoàn thành bước cuối của 14 ngày nền tảng — từ đây bạn đã đủ sức bước lên làm quen IELTS 4 kỹ năng!",
            8,
            "grammar",
            "gram-06-connectors",
            &["gram-06-connectors"],
        ),
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn beginner_plan_has_14_unique_days_with_valid_actions() {
        let plan = builtin_beginner_daily_plan();
        assert_eq!(plan.len(), 14);
        for (idx, step) in plan.iter().enumerate() {
            assert_eq!(step.day_number, (idx + 1) as i32);
            assert!(!step.title.is_empty());
            assert!(!step.why_vi.is_empty());
            assert!(!step.target_id.is_empty());
            assert!(!step.completion_keys.is_empty());
        }
    }
}
