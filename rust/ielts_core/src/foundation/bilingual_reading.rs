use crate::foundation::grammar::GrammarExerciseRecord;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct BilingualSentenceRecord {
    pub sentence_en: String,
    pub sentence_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct BilingualReadingRecord {
    pub story_id: String,
    pub level_tag: String,
    pub band_level: f64,
    pub title_en: String,
    pub title_vi: String,
    pub sentences: Vec<BilingualSentenceRecord>,
    pub questions: Vec<GrammarExerciseRecord>,
}

fn sent(en: &str, vi: &str) -> BilingualSentenceRecord {
    BilingualSentenceRecord {
        sentence_en: en.to_string(),
        sentence_vi: vi.to_string(),
    }
}

fn bq(
    id: &str,
    prompt_vi: &str,
    question_en: &str,
    opts: &[&str],
    correct: i32,
    expl: &str,
) -> GrammarExerciseRecord {
    GrammarExerciseRecord {
        exercise_id: id.to_string(),
        prompt_vi: prompt_vi.to_string(),
        question_en: question_en.to_string(),
        options: opts.iter().map(|s| (*s).to_string()).collect(),
        correct_index: correct,
        explanation_vi: expl.to_string(),
    }
}

/// 3 gentle bilingual stories bridging absolute beginners (0.0 -> 4.5) into IELTS Reading.
pub fn builtin_bilingual_readings() -> Vec<BilingualReadingRecord> {
    vec![
        BilingualReadingRecord {
            story_id: "bi-read-01-morning".to_string(),
            level_tag: "Vỡ lòng · A1".to_string(),
            band_level: 3.0,
            title_en: "My Quiet Morning Routine".to_string(),
            title_vi: "Thói quen buổi sáng yên bình của tôi".to_string(),
            sentences: vec![
                sent(
                    "Every weekday, I wake up at six thirty before the street becomes busy.",
                    "Mỗi ngày trong tuần, tôi thức dậy lúc 6 giờ 30 trước khi con phố trở nên đông đúc.",
                ),
                sent(
                    "First, I open the window to enjoy the cool morning air and drink a glass of warm water.",
                    "Đầu tiên, tôi mở cửa sổ tận hưởng không khí buổi sáng mát mẻ và uống một ly nước ấm.",
                ),
                sent(
                    "After a quick breakfast, I sit at my clean desk with a notebook and a cup of green tea.",
                    "Sau bữa sáng nhanh, tôi ngồi vào chiếc bàn gọn gàng cùng quyển sổ ghi chép và tách trà xanh.",
                ),
                sent(
                    "I study ten new English words and repeat each sentence aloud to improve my pronunciation.",
                    "Tôi học mười từ tiếng Anh mới và đọc to lặp lại từng câu để cải thiện phát âm.",
                ),
                sent(
                    "Although twenty minutes sounds short, this daily habit gives me steady progress and confidence.",
                    "Mặc dù hai mươi phút nghe có vẻ ngắn, thói quen hằng ngày này mang lại cho tôi sự tiến bộ đều đặn và tự tin.",
                ),
            ],
            questions: vec![
                bq(
                    "br1-1",
                    "Người viết thức dậy vào lúc mấy giờ các ngày trong tuần?",
                    "What time does the writer wake up on weekdays?",
                    &["At 6:00 AM", "At 6:30 AM", "At 7:30 AM", "At 8:00 AM"],
                    1,
                    "Câu đầu tiên nêu rõ: 'Every weekday, I wake up at six thirty' (6 giờ 30 sáng).",
                ),
                bq(
                    "br1-2",
                    "Người viết làm gì để cải thiện phát âm?",
                    "How does the writer improve pronunciation?",
                    &[
                        "By watching movies all night",
                        "By repeating each sentence aloud",
                        "By copying long essays",
                        "By skipping breakfast",
                    ],
                    1,
                    "Câu 4 nêu: 'repeat each sentence aloud to improve my pronunciation' (đọc to lặp lại từng câu).",
                ),
                bq(
                    "br1-3",
                    "Ý chính của đoạn văn ngắn này là gì?",
                    "What is the main message of this passage?",
                    &[
                        "You must study five hours a day to learn English.",
                        "A short, consistent morning habit builds real progress.",
                        "Green tea is better than coffee.",
                        "Streets are always quiet at noon.",
                    ],
                    1,
                    "Câu cuối kết luận: chỉ 20 phút đều đặn mỗi sáng cũng tạo ra sự tiến bộ bền vững và tự tin.",
                ),
            ],
        },
        BilingualReadingRecord {
            story_id: "bi-read-02-library".to_string(),
            level_tag: "Cơ bản · A2".to_string(),
            band_level: 4.0,
            title_en: "A Saturday Visit to the City Library".to_string(),
            title_vi: "Chuyến ghé thăm thư viện thành phố ngày Thứ Bảy".to_string(),
            sentences: vec![
                sent(
                    "Last Saturday, I visited the public library near the central park for the first time.",
                    "Thứ Bảy tuần trước, tôi lần đầu tiên đến thăm thư viện công cộng gần công viên trung tâm.",
                ),
                sent(
                    "The building was modern and bright, with large windows looking out onto tall shade trees.",
                    "Tòa nhà hiện đại và sáng sủa, với những ô cửa kính lớn nhìn ra hàng cây bóng mát cao vút.",
                ),
                sent(
                    "I thought a library membership was expensive, but the staff explained that entry is completely free for local residents.",
                    "Tôi từng nghĩ thẻ thư viện rất đắt, nhưng nhân viên giải thích rằng việc vào cửa hoàn toàn miễn phí cho cư dân địa phương.",
                ),
                sent(
                    "With a free card, I can borrow up to five books for two weeks and use the quiet reading room.",
                    "Với chiếc thẻ miễn phí, tôi có thể mượn tối đa năm cuốn sách trong hai tuần và dùng phòng đọc yên tĩnh.",
                ),
                sent(
                    "Because my apartment is often noisy on weekends, the library quickly became my favorite study place.",
                    "Vì căn hộ của tôi thường ồn ào vào cuối tuần, thư viện nhanh chóng trở thành nơi học yêu thích nhất của tôi.",
                ),
            ],
            questions: vec![
                bq(
                    "br2-1",
                    "Cư dân địa phương phải trả bao nhiêu tiền để vào thư viện?",
                    "How much do local residents pay to enter the library?",
                    &["Five dollars", "Completely free", "Ten pounds", "Fifty-two pounds"],
                    1,
                    "Câu 3 nêu rõ: 'entry is completely free for local residents' (hoàn toàn miễn phí).",
                ),
                bq(
                    "br2-2",
                    "Người có thẻ có thể mượn tối đa bao nhiêu sách trong một lần?",
                    "How many books can a cardholder borrow at once?",
                    &["Two books", "Three books", "Five books", "Ten books"],
                    2,
                    "Câu 4 nêu: 'borrow up to five books for two weeks' (tối đa 5 cuốn sách).",
                ),
                bq(
                    "br2-3",
                    "Tại sao người viết thích học ở thư viện vào cuối tuần?",
                    "Why does the writer prefer studying at the library on weekends?",
                    &[
                        "Because the library sells fresh coffee",
                        "Because their apartment is often noisy on weekends",
                        "Because it is open twenty-four hours",
                        "Because their friends work there",
                    ],
                    1,
                    "Câu 5 nêu rõ nguyên nhân: 'Because my apartment is often noisy on weekends'.",
                ),
            ],
        },
        BilingualReadingRecord {
            story_id: "bi-read-03-green-cities".to_string(),
            level_tag: "Cầu nối Pre-IELTS · A2–B1".to_string(),
            band_level: 4.5,
            title_en: "Why Green Parks Make Cities Cooler".to_string(),
            title_vi: "Vì sao công viên xanh giúp thành phố mát mẻ hơn".to_string(),
            sentences: vec![
                sent(
                    "During hot summer afternoons, dense cities often feel much warmer than nearby rural villages.",
                    "Vào những buổi chiều hè oi bức, các thành phố đông đúc thường nóng hơn nhiều so với làng quê lân cận.",
                ),
                sent(
                    "Dark roads and concrete buildings absorb sunlight all day and release that stored heat slowly at night.",
                    "Mặt đường tối màu và các tòa nhà bê tông hấp thụ ánh nắng cả ngày rồi tỏa lượng nhiệt đó chậm rãi vào ban đêm.",
                ),
                sent(
                    "Urban parks fight this problem in two simple ways: wide tree canopies create cool shade, and leaves release natural moisture into the air.",
                    "Công viên đô thị giải quyết vấn đề này theo hai cách đơn giản: tán cây rộng tạo bóng mát, và lá cây nhả hơi ẩm tự nhiên vào không khí.",
                ),
                sent(
                    "Field research shows that a shaded park street can be three to five degrees cooler than an open road without trees.",
                    "Nghiên cứu thực địa cho thấy một con phố rợp bóng cây có thể mát hơn từ 3 đến 5 độ so với đường trống không cây.",
                ),
                sent(
                    "Therefore, modern city planners now treat public parks as essential infrastructure rather than just decoration.",
                    "Vì vậy, các nhà quy hoạch đô thị hiện đại ngày nay coi công viên công cộng là hạ tầng thiết yếu chứ không chỉ để trang trí.",
                ),
            ],
            questions: vec![
                bq(
                    "br3-1",
                    "Điều gì khiến thành phố vẫn nóng vào ban đêm?",
                    "Why do cities remain warm at night?",
                    &[
                        "Parks release too much heat.",
                        "Dark roads and concrete buildings release stored heat slowly.",
                        "Rural villages blow warm air into cities.",
                        "Trees block the evening wind.",
                    ],
                    1,
                    "Câu 2 giải thích: đường nhựa tối và bê tông hấp thụ nắng cả ngày rồi nhả nhiệt chậm vào ban đêm.",
                ),
                bq(
                    "br3-2",
                    "Theo nghiên cứu thực địa, phố có bóng cây mát hơn bao nhiêu độ?",
                    "How much cooler can a shaded park street be?",
                    &["1 to 2 degrees", "3 to 5 degrees", "8 to 10 degrees", "15 degrees"],
                    1,
                    "Câu 4 nêu chính xác số liệu: 'three to five degrees cooler' (mát hơn 3 đến 5 độ).",
                ),
                bq(
                    "br3-3",
                    "Các nhà quy hoạch hiện đại nhìn nhận công viên công cộng như thế nào?",
                    "How do modern planners view public parks?",
                    &[
                        "As expensive decoration only",
                        "As essential urban infrastructure",
                        "As less useful than dark roads",
                        "As temporary weekend spaces",
                    ],
                    1,
                    "Câu cuối nêu: 'treat public parks as essential infrastructure rather than just decoration'.",
                ),
            ],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn bilingual_readings_have_sentences_and_valid_questions() {
        let items = builtin_bilingual_readings();
        assert_eq!(items.len(), 3);
        for r in &items {
            assert!(r.sentences.len() >= 5);
            assert_eq!(r.questions.len(), 3);
            for q in &r.questions {
                assert!((q.correct_index as usize) < q.options.len());
            }
        }
    }
}
