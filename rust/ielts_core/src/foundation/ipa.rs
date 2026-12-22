#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct IpaExampleWord {
    pub word: String,
    pub ipa: String,
    pub meaning_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct IpaSoundRecord {
    pub sound_id: String,
    pub symbol: String,
    pub category: String,
    pub category_label_vi: String,
    pub vietnamese_hint: String,
    pub mouth_position_vi: String,
    pub common_mistake_vi: String,
    pub example_words: Vec<IpaExampleWord>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct MinimalPairRecord {
    pub pair_id: String,
    pub contrast_label: String,
    pub target_word: String,
    pub target_ipa: String,
    pub distractor_word: String,
    pub distractor_ipa: String,
    pub target_meaning_vi: String,
    pub distractor_meaning_vi: String,
    pub tip_vi: String,
}

fn ex(word: &str, ipa: &str, meaning_vi: &str) -> IpaExampleWord {
    IpaExampleWord {
        word: word.to_string(),
        ipa: ipa.to_string(),
        meaning_vi: meaning_vi.to_string(),
    }
}

#[allow(clippy::too_many_arguments)]
fn sound(
    id: &str,
    sym: &str,
    cat: &str,
    cat_vi: &str,
    hint: &str,
    mouth: &str,
    mistake: &str,
    words: Vec<IpaExampleWord>,
) -> IpaSoundRecord {
    IpaSoundRecord {
        sound_id: id.to_string(),
        symbol: sym.to_string(),
        category: cat.to_string(),
        category_label_vi: cat_vi.to_string(),
        vietnamese_hint: hint.to_string(),
        mouth_position_vi: mouth.to_string(),
        common_mistake_vi: mistake.to_string(),
        example_words: words,
    }
}

/// Complete 44 International Phonetic Alphabet (IPA) sounds tailored for Vietnamese beginners:
/// 12 Monophthongs + 8 Diphthongs + 24 Consonants = 44 sounds.
pub fn builtin_ipa_sounds() -> Vec<IpaSoundRecord> {
    let mono = "monophthong";
    let mono_vi = "Nguyên âm đơn";
    let diph = "diphthong";
    let diph_vi = "Nguyên âm đôi";
    let cons = "consonant";
    let cons_vi = "Phụ âm";

    vec![
        // ==================== 12 MONOPHTHONGS ====================
        sound(
            "ipa-i-long", "/iː/", mono, mono_vi,
            "Đọc như 'i' kéo dài, căng miệng như đang cười.",
            "Khóe miệng kéo rộng sang hai bên, lưỡi nâng cao sát vòm miệng trên.",
            "Đọc quá ngắn khiến 'sheep' (con cừu) nghe giống 'ship' (con tàu).",
            vec![ex("see", "/siː/", "nhìn thấy"), ex("sheep", "/ʃiːp/", "con cừu"), ex("green", "/ɡriːn/", "màu xanh lá")],
        ),
        sound(
            "ipa-i-short", "/ɪ/", mono, mono_vi,
            "Âm 'i' rất ngắn và thả lỏng, hơi lai giữa 'i' và 'ê'.",
            "Môi thả lỏng tự nhiên, không kéo khóe miệng, phát âm dứt khoát.",
            "Đọc căng thành 'i' tiếng Việt khiến nghe cứng và nhầm với /iː/.",
            vec![ex("sit", "/sɪt/", "ngồi"), ex("ship", "/ʃɪp/", "con tàu"), ex("milk", "/mɪlk/", "sữa")],
        ),
        sound(
            "ipa-u-short", "/ʊ/", mono, mono_vi,
            "Âm 'u' ngắn thả lỏng, hơi ngả về 'ư' nhẹ.",
            "Môi hơi tròn nhưng không chu ra trước, phát âm ngắn gọn.",
            "Chu môi quá chặt thành 'u' dài của tiếng Việt.",
            vec![ex("book", "/bʊk/", "quyển sách"), ex("good", "/ɡʊd/", "tốt"), ex("look", "/lʊk/", "nhìn")],
        ),
        sound(
            "ipa-u-long", "/uː/", mono, mono_vi,
            "Âm 'u' dài, chu tròn môi rõ về phía trước.",
            "Môi chu tròn nhỏ lại, cuống lưỡi nâng cao, kéo dài hơi.",
            "Đọc ngắn khiến 'pool' (hồ bơi) nhầm sang 'pull' (kéo).",
            vec![ex("food", "/fuːd/", "đồ ăn"), ex("school", "/skuːl/", "trường học"), ex("blue", "/bluː/", "xanh dương")],
        ),
        sound(
            "ipa-e", "/e/", mono, mono_vi,
            "Giống âm 'e' tiếng Việt nhưng ngắn và gọn hơn.",
            "Miệng mở vừa phải, đầu lưỡi chạm nhẹ răng dưới, phát âm dứt khoát.",
            "Mở miệng quá rộng khiến 'bed' (giường) nghe giống 'bad' (xấu).",
            vec![ex("bed", "/bed/", "cái giường"), ex("pen", "/pen/", "cây bút"), ex("friend", "/frend/", "người bạn")],
        ),
        sound(
            "ipa-schwa", "/ə/", mono, mono_vi,
            "Âm 'ơ' siêu ngắn và nhẹ (âm phổ biến nhất tiếng Anh!).",
            "Thả lỏng hoàn toàn môi, lưỡi và hàm, chỉ bật ra một hơi 'ơ' cực nhẹ.",
            "Đọc quá nặng hoặc đọc theo mặt chữ (a, o, u) làm mất nhịp tự nhiên.",
            vec![ex("about", "/əˈbaʊt/", "về, khoảng"), ex("teacher", "/ˈtiːtʃə/", "giáo viên"), ex("banana", "/bəˈnɑːnə/", "quả chuối")],
        ),
        sound(
            "ipa-er-long", "/ɜː/", mono, mono_vi,
            "Âm 'ơ' kéo dài sâu trong cổ họng (giọng Mỹ hơi cong lưỡi).",
            "Môi hơi mở tự nhiên, giữa lưỡi nâng nhẹ, giữ âm đều khoảng 0.3 giây.",
            "Đọc ngắn như /ə/ khiến mất trọng âm của từ.",
            vec![ex("bird", "/bɜːd/", "con chim"), ex("work", "/wɜːk/", "làm việc"), ex("learn", "/lɜːn/", "học hỏi")],
        ),
        sound(
            "ipa-o-long", "/ɔː/", mono, mono_vi,
            "Âm 'o' tròn sâu và kéo dài.",
            "Môi tròn hẳn lại như hình chữ O nhỏ, hạ hàm nhẹ, kéo dài đều.",
            "Đọc bẹt thành 'o' ngắn thiếu chiều sâu.",
            vec![ex("door", "/dɔː/", "cánh cửa"), ex("water", "/ˈwɔːtə/", "nước"), ex("morning", "/ˈmɔːnɪŋ/", "buổi sáng")],
        ),
        sound(
            "ipa-ae", "/æ/", mono, mono_vi,
            "Âm 'a bẹt' — lai giữa 'a' và 'e', mở rộng miệng.",
            "Hạ hàm dưới sâu, miệng mở rộng sang hai bên, đầu lưỡi áp sát răng dưới.",
            "Đọc thành 'e' thuần khiến 'cat' (mèo) hoặc 'bad' (xấu) sai nghĩa.",
            vec![ex("cat", "/kæt/", "con mèo"), ex("bad", "/bæd/", "tệ, xấu"), ex("happy", "/ˈhæpi/", "vui vẻ")],
        ),
        sound(
            "ipa-uh", "/ʌ/", mono, mono_vi,
            "Giống âm 'ă' / 'ơ' ngắn bật nhanh từ giữa miệng.",
            "Miệng mở nhỏ, lưỡi đặt thấp ở giữa, phát âm ngắn dứt khoát.",
            "Nhầm mặt chữ 'u' rồi đọc thành 'u' (ví dụ đọc 'bus' thành 'bút').",
            vec![ex("cup", "/kʌp/", "cái cốc"), ex("bus", "/bʌs/", "xe buýt"), ex("study", "/ˈstʌdi/", "học tập")],
        ),
        sound(
            "ipa-a-long", "/ɑː/", mono, mono_vi,
            "Âm 'a' mở rộng họng và kéo dài trầm ấm.",
            "Hạ hàm rộng như khi bác sĩ khám họng, lưỡi đặt thấp phẳng.",
            "Đọc quá ngắn hoặc ngả sang âm 'ă'.",
            vec![ex("car", "/kɑː/", "xe hơi"), ex("father", "/ˈfɑːðə/", "bố, cha"), ex("start", "/stɑːt/", "bắt đầu")],
        ),
        sound(
            "ipa-o-short", "/ɒ/", mono, mono_vi,
            "Âm 'o' rất ngắn và gọn (Anh-Anh; Anh-Mỹ gần /ɑː/).",
            "Miệng mở vừa, môi hơi tròn nhẹ, phát âm thật gọn.",
            "Kéo dài âm khiến 'hot' nghe nặng nề.",
            vec![ex("hot", "/hɒt/", "nóng"), ex("coffee", "/ˈkɒfi/", "cà phê"), ex("job", "/dʒɒb/", "công việc")],
        ),

        // ==================== 8 DIPHTHONGS ====================
        sound(
            "ipa-ia", "/ɪə/", diph, diph_vi,
            "Trượt mượt từ /ɪ/ sang /ə/ ('i-ơ').",
            "Bắt đầu ở vị trí /ɪ/ rồi thả lỏng nhanh về /ə/ trong một hơi duy nhất.",
            "Tách rời thành 2 âm tiết đứt quãng.",
            vec![ex("here", "/hɪə/", "ở đây"), ex("near", "/nɪə/", "gần"), ex("idea", "/aɪˈdɪə/", "ý tưởng")],
        ),
        sound(
            "ipa-ei", "/eɪ/", diph, diph_vi,
            "Trượt từ /e/ sang /ɪ/ ('ây' nhẹ).",
            "Bắt đầu ở /e/ rồi nâng nhẹ lưỡi về /ɪ/, không đọc bẹt thành 'ê'.",
            "Đọc phẳng thành 'ê' tiếng Việt (đọc 'day' thành 'đê').",
            vec![ex("day", "/deɪ/", "ngày"), ex("name", "/neɪm/", "tên"), ex("train", "/treɪn/", "tàu hỏa")],
        ),
        sound(
            "ipa-ua", "/ʊə/", diph, diph_vi,
            "Trượt từ /ʊ/ sang /ə/ ('u-ơ').",
            "Môi hơi tròn ở /ʊ/ rồi mở thả lỏng về /ə/.",
            "Bỏ mất phần trượt /ə/ ở cuối.",
            vec![ex("tour", "/tʊə/", "chuyến du lịch"), ex("pure", "/pjʊə/", "tinh khiết"), ex("sure", "/ʃʊə/", "chắc chắn")],
        ),
        sound(
            "ipa-oi", "/ɔɪ/", diph, diph_vi,
            "Trượt từ /ɔ/ tròn môi sang /ɪ/ ('oi').",
            "Khởi đầu tròn môi /ɔ/ rồi kéo nhẹ khóe miệng sang /ɪ/.",
            "Đọc thiếu độ tròn môi ở phần đầu.",
            vec![ex("boy", "/bɔɪ/", "cậu bé"), ex("voice", "/vɔɪs/", "giọng nói"), ex("enjoy", "/ɪnˈdʒɔɪ/", "tận hưởng")],
        ),
        sound(
            "ipa-ou", "/əʊ/", diph, diph_vi,
            "Trượt từ /ə/ sang /ʊ/ ('âu' tròn môi cuối).",
            "Bắt đầu thả lỏng ở /ə/ rồi khép tròn môi về /ʊ/ ở cuối.",
            "Đọc phẳng thành 'ô' tiếng Việt (đọc 'go' thành 'gô').",
            vec![ex("go", "/ɡəʊ/", "đi"), ex("home", "/həʊm/", "nhà"), ex("phone", "/fəʊn/", "điện thoại")],
        ),
        sound(
            "ipa-ea", "/eə/", diph, diph_vi,
            "Trượt từ /e/ rộng sang /ə/ ('e-ơ').",
            "Mở miệng ở /e/ rồi thả lỏng nhẹ về trung tâm /ə/.",
            "Đọc nhầm thành /ɪə/ khiến 'hair' (tóc) nhầm với 'here' (ở đây).",
            vec![ex("hair", "/heə/", "mái tóc"), ex("chair", "/tʃeə/", "cái ghế"), ex("care", "/keə/", "chăm sóc")],
        ),
        sound(
            "ipa-ai", "/aɪ/", diph, diph_vi,
            "Trượt từ /a/ mở rộng sang /ɪ/ ('ai').",
            "Mở hàm ở /a/ rồi nâng lưỡi về /ɪ/ trong 1 nhịp liền mạch.",
            "Đọc nhanh cụt mất âm /ɪ/ khi từ có phụ âm cuối (như 'time').",
            vec![ex("time", "/taɪm/", "thời gian"), ex("like", "/laɪk/", "thích"), ex("write", "/raɪt/", "viết")],
        ),
        sound(
            "ipa-au", "/aʊ/", diph, diph_vi,
            "Trượt từ /a/ mở sang /ʊ/ chu môi ('ao').",
            "Hạ hàm ở /a/ rồi thu tròn môi rõ về /ʊ/.",
            "Không khép tròn môi ở cuối khi đọc 'house', 'now'.",
            vec![ex("now", "/naʊ/", "bây giờ"), ex("house", "/haʊs/", "ngôi nhà"), ex("sound", "/saʊnd/", "âm thanh")],
        ),

        // ==================== 24 CONSONANTS ====================
        sound(
            "ipa-p", "/p/", cons, cons_vi,
            "Âm 'p' vô thanh — bật hơi mạnh (đặt tay trước miệng thấy gió!).",
            "Mím chặt hai môi, nén hơi rồi bật mạnh ra, cổ họng KHÔNG rung.",
            "Đọc thành 'b' hoặc 'p' không bật hơi khiến 'pen' giống 'ben'.",
            vec![ex("pen", "/pen/", "cây bút"), ex("paper", "/ˈpeɪpə/", "giấy"), ex("stop", "/stɒp/", "dừng lại")],
        ),
        sound(
            "ipa-b", "/b/", cons, cons_vi,
            "Âm 'b' hữu thanh — rung dây thanh ở cổ họng.",
            "Mím hai môi giống /p/ nhưng bật nhẹ và rung rõ cổ họng.",
            "Bỏ quên âm /b/ ở cuối từ (ví dụ 'job').",
            vec![ex("book", "/bʊk/", "sách"), ex("table", "/ˈteɪbl/", "cái bàn"), ex("job", "/dʒɒb/", "công việc")],
        ),
        sound(
            "ipa-t", "/t/", cons, cons_vi,
            "Âm 't' vô thanh bật hơi sắc (không phải 't' bẹt tiếng Việt).",
            "Đầu lưỡi chạm lợi trên (sau răng cửa), nén hơi bật mạnh, không rung cổ.",
            "Quên đọc âm /t/ ở cuối từ ('cat', 'night', 'student').",
            vec![ex("tea", "/tiː/", "trà"), ex("time", "/taɪm/", "thời gian"), ex("cat", "/kæt/", "con mèo")],
        ),
        sound(
            "ipa-d", "/d/", cons, cons_vi,
            "Âm 'đ' hữu thanh — đặt lưỡi như /t/ nhưng rung cổ họng.",
            "Đầu lưỡi chạm gờ lợi trên rồi bật ra kèm rung thanh quản.",
            "Quên bật nhẹ âm /d/ cuối từ ('good', 'read').",
            vec![ex("day", "/deɪ/", "ngày"), ex("door", "/dɔː/", "cửa"), ex("good", "/ɡʊd/", "tốt")],
        ),
        sound(
            "ipa-ch", "/tʃ/", cons, cons_vi,
            "Âm 'ch' bật hơi mạnh, môi hơi chu ra trước.",
            "Chạm đầu lưỡi lên lợi trên, chu môi nhẹ, bật gió mạnh không rung cổ.",
            "Đọc mềm thành 'ch' tiếng Việt không có lực gió.",
            vec![ex("chair", "/tʃeə/", "cái ghế"), ex("teacher", "/ˈtiːtʃə/", "giáo viên"), ex("watch", "/wɒtʃ/", "xem, đồng hồ")],
        ),
        sound(
            "ipa-dz", "/dʒ/", cons, cons_vi,
            "Cặp hữu thanh của /tʃ/ — rung cổ họng mạnh ('giờ' dày).",
            "Khẩu hình giống hệt /tʃ/ (môi hơi chu) nhưng rung dây thanh.",
            "Đọc thành 'd' nhẹ tiếng Việt làm mất lực âm 'job', 'page'.",
            vec![ex("job", "/dʒɒb/", "công việc"), ex("June", "/dʒuːn/", "tháng Sáu"), ex("page", "/peɪdʒ/", "trang giấy")],
        ),
        sound(
            "ipa-k", "/k/", cons, cons_vi,
            "Âm 'c/k' vô thanh bật hơi rõ từ cuống lưỡi.",
            "Cuống lưỡi nâng chạm vòm mềm rồi bật hơi sắc, không rung cổ.",
            "Bỏ quên âm /k/ cuối từ trong 'book', 'speak', 'work'.",
            vec![ex("key", "/kiː/", "chìa khóa"), ex("coffee", "/ˈkɒfi/", "cà phê"), ex("speak", "/spiːk/", "nói")],
        ),
        sound(
            "ipa-g", "/ɡ/", cons, cons_vi,
            "Âm 'g' hữu thanh — giống /k/ nhưng rung cổ họng.",
            "Cuống lưỡi chạm vòm mềm rồi mở ra kèm rung cổ.",
            "Quên âm /ɡ/ cuối từ ('big', 'bag').",
            vec![ex("go", "/ɡəʊ/", "đi"), ex("green", "/ɡriːn/", "xanh lá"), ex("big", "/bɪɡ/", "to lớn")],
        ),
        sound(
            "ipa-f", "/f/", cons, cons_vi,
            "Âm 'ph' vô thanh — răng trên chạm nhẹ môi dưới thổi gió.",
            "Răng cửa trên đặt nhẹ lên môi dưới, thổi luồng khí đều, không rung cổ.",
            "Đọc bằng hai môi thay vì dùng răng trên chạm môi dưới.",
            vec![ex("food", "/fuːd/", "đồ ăn"), ex("family", "/ˈfæməli/", "gia đình"), ex("life", "/laɪf/", "cuộc sống")],
        ),
        sound(
            "ipa-v", "/v/", cons, cons_vi,
            "Âm 'v' hữu thanh — khẩu hình y hệt /f/ nhưng rung cổ họng.",
            "Răng cửa trên chạm môi dưới, thổi hơi và rung rõ dây thanh.",
            "Quên rung âm /v/ cuối từ ('have', 'love', 'five').",
            vec![ex("very", "/ˈveri/", "rất"), ex("voice", "/vɔɪs/", "giọng nói"), ex("five", "/faɪv/", "số năm")],
        ),
        sound(
            "ipa-th-voiceless", "/θ/", cons, cons_vi,
            "Âm 'th' thè lưỡi vô thanh — ĐẶC SẢN TIẾNG ANH!",
            "Đặt nhẹ đầu lưỡi giữa hai hàm răng rồi thổi gió ra, KHÔNG rung cổ.",
            "Đọc thành 'th' hoặc 's' tiếng Việt ('think' thành 'thinh' hoặc 'sinh').",
            vec![ex("think", "/θɪŋk/", "suy nghĩ"), ex("three", "/θriː/", "số ba"), ex("thank", "/θæŋk/", "cảm ơn")],
        ),
        sound(
            "ipa-th-voiced", "/ð/", cons, cons_vi,
            "Âm 'th' thè lưỡi hữu thanh — giống /θ/ nhưng RUNG cổ họng.",
            "Đầu lưỡi đặt nhẹ giữa hai răng, đẩy hơi và rung dây thanh rõ.",
            "Đọc thành 'd' hoặc 'đ' tiếng Việt ('this' thành 'đít').",
            vec![ex("this", "/ðɪs/", "cái này"), ex("mother", "/ˈmʌðə/", "mẹ"), ex("weather", "/ˈweðə/", "thời tiết")],
        ),
        sound(
            "ipa-s", "/s/", cons, cons_vi,
            "Âm 'x' gió sắc, không rung cổ (quan trọng cho số nhiều & ngôi 3!).",
            "Hai hàm răng khép gần nhau, đầu lưỡi gần lợi trên, xì hơi mảnh sắc.",
            "Bỏ quên đuôi /s/ cuối từ làm mất điểm ngữ pháp IELTS Speaking.",
            vec![ex("sun", "/sʌn/", "mặt trời"), ex("city", "/ˈsɪti/", "thành phố"), ex("bus", "/bʌs/", "xe buýt")],
        ),
        sound(
            "ipa-z", "/z/", cons, cons_vi,
            "Âm 'z' hữu thanh — như tiếng ong bay 'zzzz', rung cổ.",
            "Khẩu hình giống /s/ nhưng rung dây thanh liên tục.",
            "Đọc thành /s/ vô thanh khiến 'eyes' giống 'ice'.",
            vec![ex("zoo", "/zuː/", "sở thú"), ex("easy", "/ˈiːzi/", "dễ dàng"), ex("days", "/deɪz/", "những ngày")],
        ),
        sound(
            "ipa-sh", "/ʃ/", cons, cons_vi,
            "Âm 'sh' nặng — giống tiếng suỵt 'suỵt!' khi giữ trật tự.",
            "Chu tròn môi về phía trước, thổi luồng hơi dày, không rung cổ.",
            "Đọc thành /s/ nhẹ khiến 'she' (cô ấy) nhầm sang 'see' (nhìn).",
            vec![ex("she", "/ʃiː/", "cô ấy"), ex("shop", "/ʃɒp/", "cửa hàng"), ex("English", "/ˈɪŋɡlɪʃ/", "tiếng Anh")],
        ),
        sound(
            "ipa-zh", "/ʒ/", cons, cons_vi,
            "Cặp hữu thanh của /ʃ/ — chu môi và rung cổ họng.",
            "Chu môi giống /ʃ/, đẩy hơi êm kèm rung dây thanh.",
            "Đọc nhầm sang /z/ hoặc /dʒ/ trong 'television', 'usually'.",
            vec![ex("usually", "/ˈjuːʒuəli/", "thường xuyên"), ex("vision", "/ˈvɪʒn/", "tầm nhìn"), ex("measure", "/ˈmeʒə/", "đo lường")],
        ),
        sound(
            "ipa-m", "/m/", cons, cons_vi,
            "Âm 'm' mũi hữu thanh — mím hai môi và ngân qua mũi.",
            "Khép kín hai môi, đẩy âm thanh vang qua khoang mũi.",
            "Mở miệng quá sớm khiến mất âm /m/ cuối ('time', 'name').",
            vec![ex("morning", "/ˈmɔːnɪŋ/", "buổi sáng"), ex("music", "/ˈmjuːzɪk/", "âm nhạc"), ex("home", "/həʊm/", "nhà")],
        ),
        sound(
            "ipa-n", "/n/", cons, cons_vi,
            "Âm 'n' mũi — đầu lưỡi chạm lợi trên, ngân nhẹ qua mũi.",
            "Đầu lưỡi áp vào gờ lợi trên, hơi thoát qua mũi và rung cổ.",
            "Lẫn lộn /n/ với /l/ ở đầu từ (ví dụ 'night' vs 'light').",
            vec![ex("name", "/neɪm/", "tên"), ex("night", "/naɪt/", "ban đêm"), ex("plan", "/plæn/", "kế hoạch")],
        ),
        sound(
            "ipa-ng", "/ŋ/", cons, cons_vi,
            "Âm 'ng' cuối từ (như đuôi '-ing'), ngân từ cuống lưỡi.",
            "Cuống lưỡi nâng chạm vòm mềm, miệng hơi mở, ngân qua mũi.",
            "Đọc thành /n/ khiến 'sing' nghe giống 'sin'.",
            vec![ex("sing", "/sɪŋ/", "hát"), ex("morning", "/ˈmɔːnɪŋ/", "buổi sáng"), ex("long", "/lɒŋ/", "dài")],
        ),
        sound(
            "ipa-h", "/h/", cons, cons_vi,
            "Âm 'h' thở nhẹ từ họng (như hà hơi lên mặt kính).",
            "Mở miệng sẵn theo nguyên âm phía sau, thở ra một luồng hơi nhẹ.",
            "Phát âm quá nặng thành tiếng khò khè trong cổ họng.",
            vec![ex("hello", "/həˈləʊ/", "xin chào"), ex("happy", "/ˈhæpi/", "vui vẻ"), ex("house", "/haʊs/", "ngôi nhà")],
        ),
        sound(
            "ipa-l", "/l/", cons, cons_vi,
            "Âm 'l' — đầu lưỡi uốn chạm gờ lợi trên (cả đầu và cuối từ!).",
            "Đầu lưỡi chạm chắc vào gờ lợi trên, hơi đi ra hai bên mép lưỡi.",
            "Bỏ mất âm 'l tối' ở cuối từ ('school', 'call', 'people').",
            vec![ex("light", "/laɪt/", "ánh sáng"), ex("learn", "/lɜːn/", "học"), ex("school", "/skuːl/", "trường học")],
        ),
        sound(
            "ipa-r", "/r/", cons, cons_vi,
            "Âm 'r' cuộn nhẹ đầu lưỡi vào trong, KHÔNG rung lưỡi rrr.",
            "Môi hơi chu nhẹ, đầu lưỡi cong lên nhưng KHÔNG chạm vòm miệng.",
            "Đọc thành 'r' rung hoặc 'd' tiếng Việt.",
            vec![ex("read", "/riːd/", "đọc"), ex("room", "/ruːm/", "căn phòng"), ex("friend", "/frend/", "người bạn")],
        ),
        sound(
            "ipa-w", "/w/", cons, cons_vi,
            "Âm bán nguyên âm 'u-ơ' — chu tròn môi chặt rồi mở nhanh.",
            "Chu môi tròn nhỏ như đang huýt sáo rồi mở nhanh sang nguyên âm sau.",
            "Đọc thành 'v' hoặc 'qu' tiếng Việt ('water', 'work').",
            vec![ex("water", "/ˈwɔːtə/", "nước"), ex("work", "/wɜːk/", "làm việc"), ex("week", "/wiːk/", "tuần lễ")],
        ),
        sound(
            "ipa-j", "/j/", cons, cons_vi,
            "Âm 'y' trượt nhẹ (KHÔNG đọc là 'dờ' hay 'giờ'!).",
            "Giữa lưỡi nâng sát vòm miệng như /i/ rồi trượt nhanh sang âm sau.",
            "Nhầm ký hiệu /j/ với chữ 'j' tiếng Anh (ký hiệu /j/ đọc như chữ 'y' trong 'yes').",
            vec![ex("yes", "/jes/", "vâng, có"), ex("year", "/jɪə/", "năm"), ex("student", "/ˈstjuːdnt/", "học sinh")],
        ),
    ]
}

/// 10 essential Minimal Pairs listening challenges targeting the exact sounds Vietnamese learners mix up most.
pub fn builtin_minimal_pairs() -> Vec<MinimalPairRecord> {
    vec![
        MinimalPairRecord {
            pair_id: "mp-01".to_string(),
            contrast_label: "/iː/ dài vs /ɪ/ ngắn".to_string(),
            target_word: "sheep".to_string(),
            target_ipa: "/ʃiːp/".to_string(),
            distractor_word: "ship".to_string(),
            distractor_ipa: "/ʃɪp/".to_string(),
            target_meaning_vi: "con cừu".to_string(),
            distractor_meaning_vi: "con tàu".to_string(),
            tip_vi: "Chú ý độ dài: 'sheep' kéo dài căng môi /iː/, còn 'ship' đọc rất ngắn và thả lỏng /ɪ/.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-02".to_string(),
            contrast_label: "/ɪ/ ngắn vs /iː/ dài".to_string(),
            target_word: "sit".to_string(),
            target_ipa: "/sɪt/".to_string(),
            distractor_word: "seat".to_string(),
            distractor_ipa: "/siːt/".to_string(),
            target_meaning_vi: "ngồi xuống".to_string(),
            distractor_meaning_vi: "chỗ ngồi".to_string(),
            tip_vi: "'sit' kết thúc rất gọn bằng /ɪ/, còn 'seat' ngân rõ âm /iː/ trước khi bật /t/.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-03".to_string(),
            contrast_label: "/æ/ bẹt vs /e/ gọn".to_string(),
            target_word: "bad".to_string(),
            target_ipa: "/bæd/".to_string(),
            distractor_word: "bed".to_string(),
            distractor_ipa: "/bed/".to_string(),
            target_meaning_vi: "tệ, xấu".to_string(),
            distractor_meaning_vi: "cái giường".to_string(),
            tip_vi: "'bad' mở rộng hàm dưới sâu tạo âm /æ/ bẹt; 'bed' mở miệng hẹp và gọn hơn.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-04".to_string(),
            contrast_label: "/θ/ thè lưỡi vs /s/ xì".to_string(),
            target_word: "think".to_string(),
            target_ipa: "/θɪŋk/".to_string(),
            distractor_word: "sink".to_string(),
            distractor_ipa: "/sɪŋk/".to_string(),
            target_meaning_vi: "suy nghĩ".to_string(),
            distractor_meaning_vi: "bồn rửa / chìm".to_string(),
            tip_vi: "'think' có luồng hơi êm qua đầu lưỡi đặt giữa hai răng /θ/, không sắc nhọn như /s/.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-05".to_string(),
            contrast_label: "/ʃ/ chu môi vs /s/ nhẹ".to_string(),
            target_word: "she".to_string(),
            target_ipa: "/ʃiː/".to_string(),
            distractor_word: "see".to_string(),
            distractor_ipa: "/siː/".to_string(),
            target_meaning_vi: "cô ấy".to_string(),
            distractor_meaning_vi: "nhìn thấy".to_string(),
            tip_vi: "'she' mở đầu bằng tiếng gió dày khi chu môi /ʃ/, khác hẳn tiếng xì mảnh /s/ của 'see'.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-06".to_string(),
            contrast_label: "/p/ bật hơi vs /b/ rung".to_string(),
            target_word: "pen".to_string(),
            target_ipa: "/pen/".to_string(),
            distractor_word: "ben".to_string(),
            distractor_ipa: "/ben/".to_string(),
            target_meaning_vi: "cây bút".to_string(),
            distractor_meaning_vi: "tên riêng Ben".to_string(),
            tip_vi: "'pen' có tiếng bật hơi rõ ở đầu từ, còn 'Ben' rung ngay ở cổ họng.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-07".to_string(),
            contrast_label: "/l/ cong lưỡi vs /n/ mũi".to_string(),
            target_word: "light".to_string(),
            target_ipa: "/laɪt/".to_string(),
            distractor_word: "night".to_string(),
            distractor_ipa: "/naɪt/".to_string(),
            target_meaning_vi: "ánh sáng".to_string(),
            distractor_meaning_vi: "ban đêm".to_string(),
            tip_vi: "'light' phát ra sáng rõ qua khoang miệng, còn 'night' có tiếng ngân nhẹ qua mũi /n/.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-08".to_string(),
            contrast_label: "/uː/ dài vs /ʊ/ ngắn".to_string(),
            target_word: "pool".to_string(),
            target_ipa: "/puːl/".to_string(),
            distractor_word: "pull".to_string(),
            distractor_ipa: "/pʊl/".to_string(),
            target_meaning_vi: "hồ bơi".to_string(),
            distractor_meaning_vi: "kéo".to_string(),
            tip_vi: "'pool' chu tròn môi kéo dài /uː/, còn 'pull' đọc ngắn và hơi ngả sang âm 'ư' nhẹ.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-09".to_string(),
            contrast_label: "/θ/ thè lưỡi vs /t/ bật".to_string(),
            target_word: "three".to_string(),
            target_ipa: "/θriː/".to_string(),
            distractor_word: "tree".to_string(),
            distractor_ipa: "/triː/".to_string(),
            target_meaning_vi: "số ba".to_string(),
            distractor_meaning_vi: "cái cây".to_string(),
            tip_vi: "'three' bắt đầu bằng luồng gió mềm /θ/ trước /r/, không có tiếng bật mạnh /t/ như 'tree'.".to_string(),
        },
        MinimalPairRecord {
            pair_id: "mp-10".to_string(),
            contrast_label: "/eə/ vs /ɪə/".to_string(),
            target_word: "hair".to_string(),
            target_ipa: "/heə/".to_string(),
            distractor_word: "here".to_string(),
            distractor_ipa: "/hɪə/".to_string(),
            target_meaning_vi: "mái tóc".to_string(),
            distractor_meaning_vi: "ở đây".to_string(),
            tip_vi: "'hair' mở miệng từ âm /e/ rộng sang /ə/, còn 'here' bắt đầu cao từ âm /ɪ/ sang /ə/.".to_string(),
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn contains_exact_44_ipa_sounds_across_3_categories() {
        let sounds = builtin_ipa_sounds();
        assert_eq!(sounds.len(), 44);
        assert_eq!(sounds.iter().filter(|s| s.category == "monophthong").count(), 12);
        assert_eq!(sounds.iter().filter(|s| s.category == "diphthong").count(), 8);
        assert_eq!(sounds.iter().filter(|s| s.category == "consonant").count(), 24);
        assert!(sounds.iter().all(|s| s.example_words.len() == 3));
        assert_eq!(builtin_minimal_pairs().len(), 10);
    }
}
