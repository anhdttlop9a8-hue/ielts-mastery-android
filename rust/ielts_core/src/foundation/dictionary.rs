use crate::foundation::ipa::builtin_ipa_sounds;
use crate::foundation::vocab::builtin_vocab_topics;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct WordLookupRecord {
    pub word: String,
    pub ipa: String,
    pub part_of_speech: String,
    pub meaning_vi: String,
    pub example_en: String,
    pub example_vi: String,
}

fn entry(
    word: &str,
    ipa: &str,
    pos: &str,
    meaning: &str,
    ex_en: &str,
    ex_vi: &str,
) -> WordLookupRecord {
    WordLookupRecord {
        word: word.to_string(),
        ipa: ipa.to_string(),
        part_of_speech: pos.to_string(),
        meaning_vi: meaning.to_string(),
        example_en: ex_en.to_string(),
        example_vi: ex_vi.to_string(),
    }
}

fn extra_academic_and_reading_entries() -> Vec<WordLookupRecord> {
    vec![
        entry("urban", "/ˈɜːbən/", "adj.", "thuộc đô thị, thành phố", "Urban parks cool busy neighborhoods.", "Công viên đô thị làm mát các khu dân cư đông đúc."),
        entry("acoustic", "/əˈkuːstɪk/", "adj.", "thuộc âm thanh, âm học", "Acoustic design reduces harsh street noise.", "Thiết kế âm học giảm tiếng ồn đường phố chói tai."),
        entry("silence", "/ˈsaɪləns/", "n.", "sự yên lặng, im ắng", "Total silence is rare in big cities.", "Sự im lặng tuyệt đối rất hiếm ở thành phố lớn."),
        entry("comfort", "/ˈkʌmfət/", "n.", "sự thoải mái, dễ chịu", "Natural sounds improve human comfort.", "Âm thanh tự nhiên cải thiện sự dễ chịu của con người."),
        entry("nature", "/ˈneɪtʃə/", "n.", "thiên nhiên", "Trees bring nature back into cities.", "Cây xanh đưa thiên nhiên trở lại thành phố."),
        entry("natural", "/ˈnætʃrəl/", "adj.", "tự nhiên", "Natural light helps you concentrate.", "Ánh sáng tự nhiên giúp bạn tập trung."),
        entry("resident", "/ˈrezɪdənt/", "n.", "cư dân, người dân", "Local residents enjoy walking in the park.", "Cư dân địa phương thích đi bộ trong công viên."),
        entry("environment", "/ɪnˈvaɪrənmənt/", "n.", "môi trường", "A quiet environment supports deep study.", "Môi trường yên tĩnh hỗ trợ việc học sâu."),
        entry("ancient", "/ˈeɪnʃənt/", "adj.", "cổ đại, lâu đời", "Ice cores preserve ancient air bubbles.", "Lõi băng lưu giữ các bọt khí cổ đại."),
        entry("atmosphere", "/ˈætməsfɪə/", "n.", "bầu khí quyển", "Carbon dioxide warms the atmosphere.", "Khí CO2 làm ấm bầu khí quyển."),
        entry("glacier", "/ˈɡlæsiə/", "n.", "sông băng", "Deep glaciers record past climate shifts.", "Các sông băng sâu ghi lại biến đổi khí hậu quá khứ."),
        entry("climate", "/ˈklaɪmət/", "n.", "khí hậu", "Trees help stabilize urban climate.", "Cây xanh giúp ổn định khí hậu đô thị."),
        entry("research", "/rɪˈsɜːtʃ/", "n./v.", "nghiên cứu", "Recent research highlights daily reading habits.", "Nghiên cứu gần đây nhấn mạnh thói quen đọc hằng ngày."),
        entry("evidence", "/ˈevɪdəns/", "n.", "bằng chứng, chứng cứ", "Always verify answers using passage evidence.", "Luôn kiểm chứng đáp án bằng bằng chứng trong bài."),
        entry("library", "/ˈlaɪbrəri/", "n.", "thư viện", "The central library opens at eight.", "Thư viện trung tâm mở cửa lúc tám giờ."),
        entry("membership", "/ˈmembəʃɪp/", "n.", "thẻ thành viên", "Annual library membership includes e-books.", "Thẻ thành viên năm bao gồm cả sách điện tử."),
        entry("annual", "/ˈænjuəl/", "adj.", "hằng năm", "The annual pass costs fifty-two pounds.", "Thẻ hằng năm có giá 52 bảng Anh."),
        entry("modern", "/ˈmɒdn/", "adj.", "hiện đại", "Modern drills protect fragile ice samples.", "Máy khoan hiện đại bảo vệ các mẫu băng giòn."),
        entry("reduce", "/rɪˈdjuːs/", "v.", "cắt giảm, làm giảm", "Shade trees reduce summer heat.", "Cây bóng mát làm giảm sức nóng mùa hè."),
        entry("increase", "/ɪnˈkriːs/", "v./n.", "tăng lên, sự gia tăng", "Daily practice increases reading speed.", "Luyện tập hằng ngày tăng tốc độ đọc."),
        entry("community", "/kəˈmjuːnəti/", "n.", "cộng đồng", "Public gardens bring the community together.", "Vườn công cộng gắn kết cộng đồng."),
        entry("shade", "/ʃeɪd/", "n.", "bóng râm, bóng mát", "Wide leaves provide cool shade in summer.", "Tán lá rộng tạo bóng mát vào mùa hè."),
        entry("cool", "/kuːl/", "adj./v.", "mát mẻ, làm mát", "Evaporation cools the surrounding air.", "Sự bay hơi làm mát không khí xung quanh."),
        entry("heat", "/hiːt/", "n.", "nhiệt độ cao, sức nóng", "Dark asphalt absorbs solar heat quickly.", "Mặt đường nhựa tối hấp thụ nhiệt mặt trời rất nhanh."),
        entry("building", "/ˈbɪldɪŋ/", "n.", "tòa nhà", "Glass buildings reflect street noise.", "Các tòa nhà kính phản xạ tiếng ồn đường phố."),
        entry("public", "/ˈpʌblɪk/", "adj.", "công cộng", "Public libraries are free to enter.", "Thư viện công cộng mở cửa miễn phí."),
        entry("borrow", "/ˈbɒrəʊ/", "v.", "mượn", "Students can borrow five books at once.", "Sinh viên có thể mượn năm cuốn sách cùng lúc."),
        entry("weekend", "/ˌwiːkˈend/", "n.", "cuối tuần", "I visit the library every weekend.", "Tôi ghé thư viện vào mỗi cuối tuần."),
        entry("coffee", "/ˈkɒfi/", "n.", "cà phê", "She drinks a small cup of coffee.", "Cô ấy uống một tách cà phê nhỏ."),
        entry("tea", "/tiː/", "n.", "trà", "Warm green tea feels refreshing.", "Trà xanh ấm mang lại cảm giác dễ chịu."),
        entry("water", "/ˈwɔːtə/", "n.", "nước", "Drink clean water throughout the day.", "Hãy uống nước sạch suốt cả ngày."),
        entry("policy", "/ˈpɒləsi/", "n.", "chính sách", "City policy encourages planting native trees.", "Chính sách thành phố khuyến khích trồng cây bản địa."),
        entry("transparent", "/trænsˈpærənt/", "adj.", "minh bạch, rõ ràng", "Public decisions should stay transparent.", "Các quyết định công cần giữ tính minh bạch."),
        entry("sustainable", "/səˈsteɪnəbl/", "adj.", "bền vững", "Biking is a sustainable way to commute.", "Đạp xe là cách di chuyển bền vững."),
        entry("canopy", "/ˈkænəpi/", "n.", "tán cây", "A thick canopy blocks harsh sunlight.", "Tán cây dày che chắn ánh nắng gắt."),
        entry("fungi", "/ˈfʌŋɡi/", "n.", "nấm (số nhiều)", "Forest fungi connect tree roots underground.", "Nấm rừng kết nối rễ cây dưới lòng đất."),
        entry("nutrient", "/ˈnjuːtriənt/", "n.", "chất dinh dưỡng", "Roots absorb mineral nutrients from soil.", "Rễ cây hấp thụ khoáng chất từ đất."),
        entry("algorithm", "/ˈælɡərɪðəm/", "n.", "thuật toán", "Algorithms help sort large datasets.", "Thuật toán giúp phân loại dữ liệu lớn."),
        entry("predict", "/prɪˈdɪkt/", "v.", "dự đoán", "Models predict weather patterns accurately.", "Các mô hình dự đoán thời tiết chính xác."),
        entry("compare", "/kəmˈpeə/", "v.", "so sánh", "Compare the two charts carefully.", "Hãy so sánh kỹ hai biểu đồ."),
    ]
}

fn candidate_stems(raw: &str) -> Vec<String> {
    let w = raw
        .trim()
        .trim_matches(|c: char| !c.is_ascii_alphabetic())
        .to_ascii_lowercase();
    if w.is_empty() {
        return vec![];
    }
    let mut out = vec![w.clone()];
    if let Some(s) = w.strip_suffix("ies") {
        if s.len() >= 2 {
            out.push(format!("{s}y"));
        }
    }
    if let Some(s) = w.strip_suffix("es") {
        if s.len() >= 2 {
            out.push(s.to_string());
        }
    }
    if let Some(s) = w.strip_suffix('s') {
        if s.len() >= 3 {
            out.push(s.to_string());
        }
    }
    if let Some(s) = w.strip_suffix("ing") {
        if s.len() >= 3 {
            out.push(s.to_string());
            out.push(format!("{s}e"));
        }
    }
    if let Some(s) = w.strip_suffix("ed") {
        if s.len() >= 3 {
            out.push(s.to_string());
            out.push(format!("{s}e"));
        }
    }
    if let Some(s) = w.strip_suffix("ly") {
        if s.len() >= 3 {
            out.push(s.to_string());
        }
    }
    out
}

/// Fast offline English -> Vietnamese + IPA dictionary lookup covering NGSL, IPA examples & Academic Reading vocabulary.
pub fn lookup_english_word(raw_word: &str) -> Option<WordLookupRecord> {
    let stems = candidate_stems(raw_word);
    if stems.is_empty() {
        return None;
    }

    // 1. Search NGSL 100 core vocab first (richest bilingual examples)
    let topics = builtin_vocab_topics();
    for stem in &stems {
        for topic in &topics {
            for w in &topic.words {
                if w.word.eq_ignore_ascii_case(stem) {
                    return Some(WordLookupRecord {
                        word: w.word.clone(),
                        ipa: w.ipa.clone(),
                        part_of_speech: w.part_of_speech.clone(),
                        meaning_vi: w.meaning_vi.clone(),
                        example_en: w.example_en.clone(),
                        example_vi: w.example_vi.clone(),
                    });
                }
            }
        }
    }

    // 2. Search Reading/Academic entries
    let extras = extra_academic_and_reading_entries();
    for stem in &stems {
        if let Some(found) = extras.iter().find(|e| e.word.eq_ignore_ascii_case(stem)) {
            return Some(found.clone());
        }
    }

    // 3. Search IPA 132 example words
    let sounds = builtin_ipa_sounds();
    for stem in &stems {
        for s in &sounds {
            for ex in &s.example_words {
                if ex.word.eq_ignore_ascii_case(stem) {
                    return Some(WordLookupRecord {
                        word: ex.word.clone(),
                        ipa: ex.ipa.clone(),
                        part_of_speech: "từ cơ bản".to_string(),
                        meaning_vi: ex.meaning_vi.clone(),
                        example_en: format!("Focus sound {} in '{}'.", s.symbol, ex.word),
                        example_vi: format!("Luyện âm {} trong từ '{}'.", s.symbol, ex.word),
                    });
                }
            }
        }
    }

    None
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn dictionary_resolves_inflected_and_core_words() {
        let r1 = lookup_english_word("residents").expect("should resolve plural stem");
        assert_eq!(r1.word, "resident");
        assert!(r1.meaning_vi.contains("cư dân"));

        let r2 = lookup_english_word("introducing").expect("should resolve -ing stem");
        assert_eq!(r2.word, "introduce");
        assert!(r2.meaning_vi.contains("giới thiệu"));
    }
}
