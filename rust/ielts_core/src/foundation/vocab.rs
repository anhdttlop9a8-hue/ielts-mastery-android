#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct VocabWordRecord {
    pub word: String,
    pub ipa: String,
    pub part_of_speech: String,
    pub meaning_vi: String,
    pub example_en: String,
    pub example_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct VocabTopicRecord {
    pub topic_id: String,
    pub order_index: i32,
    pub title: String,
    pub subtitle: String,
    pub level_tag: String,
    pub words: Vec<VocabWordRecord>,
}

fn w(
    word: &str,
    ipa: &str,
    pos: &str,
    meaning: &str,
    ex_en: &str,
    ex_vi: &str,
) -> VocabWordRecord {
    VocabWordRecord {
        word: word.to_string(),
        ipa: ipa.to_string(),
        part_of_speech: pos.to_string(),
        meaning_vi: meaning.to_string(),
        example_en: ex_en.to_string(),
        example_vi: ex_vi.to_string(),
    }
}

/// 8 beginner-friendly daily topics containing 100 high-frequency NGSL core words with IPA + bilingual examples.
pub fn builtin_vocab_topics() -> Vec<VocabTopicRecord> {
    vec![
        VocabTopicRecord {
            topic_id: "vocab-01-greetings".to_string(),
            order_index: 1,
            title: "Chào hỏi & Giới thiệu bản thân".to_string(),
            subtitle: "13 từ đầu tiên để tự tin mở lời bằng tiếng Anh".to_string(),
            level_tag: "NGSL · A1".to_string(),
            words: vec![
                w("introduce", "/ˌɪntrəˈdjuːs/", "v.", "giới thiệu", "Let me introduce myself.", "Để tôi tự giới thiệu bản thân."),
                w("name", "/neɪm/", "n.", "tên gọi", "My full name is Minh Anh.", "Tên đầy đủ của tôi là Minh Anh."),
                w("country", "/ˈkʌntri/", "n.", "đất nước", "Vietnam is a peaceful country.", "Việt Nam là một đất nước yên bình."),
                w("hometown", "/ˈhəʊmtaʊn/", "n.", "quê hương", "My hometown is famous for coffee.", "Quê tôi nổi tiếng về cà phê."),
                w("language", "/ˈlæŋɡwɪdʒ/", "n.", "ngôn ngữ", "English is a global language.", "Tiếng Anh là ngôn ngữ toàn cầu."),
                w("beginner", "/bɪˈɡɪnə/", "n.", "người mới bắt đầu", "I am a beginner, so please speak slowly.", "Tôi mới bắt đầu nên vui lòng nói chậm."),
                w("age", "/eɪdʒ/", "n.", "tuổi tác", "People of every age can learn English.", "Người ở mọi lứa tuổi đều có thể học tiếng Anh."),
                w("live", "/lɪv/", "v.", "sống, sinh sống", "I live in a small apartment.", "Tôi sống trong một căn hộ nhỏ."),
                w("welcome", "/ˈwelkəm/", "adj./v.", "chào đón", "Welcome to our study group.", "Chào mừng đến với nhóm học của chúng tôi."),
                w("polite", "/pəˈlaɪt/", "adj.", "lịch sự", "She is always kind and polite.", "Cô ấy luôn tử tế và lịch sự."),
                w("meet", "/miːt/", "v.", "gặp gỡ", "It is nice to meet you today.", "Rất vui được gặp bạn hôm nay."),
                w("understand", "/ˌʌndəˈstænd/", "v.", "hiểu rõ", "Now I understand the basic rule.", "Giờ tôi đã hiểu quy tắc cơ bản."),
                w("repeat", "/rɪˈpiːt/", "v.", "lặp lại", "Could you repeat that sentence, please?", "Bạn có thể lặp lại câu đó không?"),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-02-daily-routine".to_string(),
            order_index: 2,
            title: "Thói quen & Sinh hoạt hằng ngày".to_string(),
            subtitle: "13 từ cốt lõi để kể về một ngày của bạn".to_string(),
            level_tag: "NGSL · A1".to_string(),
            words: vec![
                w("wake up", "/weɪk ʌp/", "phr.v.", "thức dậy", "I wake up at six thirty every morning.", "Tôi thức dậy lúc 6 giờ 30 mỗi sáng."),
                w("morning", "/ˈmɔːnɪŋ/", "n.", "buổi sáng", "The morning air feels cool and fresh.", "Không khí buổi sáng mát mẻ và trong lành."),
                w("breakfast", "/ˈbrekfəst/", "n.", "bữa sáng", "Never skip breakfast before studying.", "Đừng bao giờ bỏ bữa sáng trước khi học."),
                w("habit", "/ˈhæbɪt/", "n.", "thói quen", "Reading daily is a healthy habit.", "Đọc sách mỗi ngày là thói quen tốt."),
                w("schedule", "/ˈʃedjuːl/", "n.", "lịch trình", "I keep a simple study schedule.", "Tôi giữ một lịch học đơn giản."),
                w("usually", "/ˈjuːʒuəli/", "adv.", "thường xuyên", "I usually review words on the bus.", "Tôi thường ôn từ trên xe buýt."),
                w("prepare", "/prɪˈpeə/", "v.", "chuẩn bị", "She prepares lunch the night before.", "Cô ấy chuẩn bị bữa trưa từ tối hôm trước."),
                w("finish", "/ˈfɪnɪʃ/", "v.", "hoàn thành", "I finish work at five thirty.", "Tôi tan làm lúc 5 giờ 30."),
                w("rest", "/rest/", "v./n.", "nghỉ ngơi", "Take a short rest after one hour.", "Hãy nghỉ ngắn sau mỗi một giờ học."),
                w("evening", "/ˈiːvnɪŋ/", "n.", "buổi tối", "We go for a walk every evening.", "Chúng tôi đi dạo mỗi buổi tối."),
                w("sleep", "/sliːp/", "v./n.", "ngủ, giấc ngủ", "Good sleep helps your memory.", "Giấc ngủ ngon giúp ích cho trí nhớ."),
                w("early", "/ˈɜːli/", "adv./adj.", "sớm", "Going to bed early gives me energy.", "Đi ngủ sớm mang lại năng lượng cho tôi."),
                w("busy", "/ˈbɪzi/", "adj.", "bận rộn", "Even on busy days, I study fifteen minutes.", "Ngay cả ngày bận tôi vẫn học 15 phút."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-03-family-feelings".to_string(),
            order_index: 3,
            title: "Gia đình, Bạn bè & Cảm xúc".to_string(),
            subtitle: "12 từ quen thuộc cho giao tiếp & Speaking Part 1".to_string(),
            level_tag: "NGSL · A1".to_string(),
            words: vec![
                w("family", "/ˈfæməli/", "n.", "gia đình", "My family eats dinner together.", "Gia đình tôi ăn tối cùng nhau."),
                w("parent", "/ˈpeərənt/", "n.", "bố hoặc mẹ", "My parents always encourage me.", "Bố mẹ luôn động viên tôi."),
                w("friend", "/frend/", "n.", "người bạn", "A close friend listens without judging.", "Một người bạn thân lắng nghe không phán xét."),
                w("support", "/səˈpɔːt/", "v./n.", "ủng hộ, hỗ trợ", "Thank you for your warm support.", "Cảm ơn sự ủng hộ ấm áp của bạn."),
                w("share", "/ʃeə/", "v.", "chia sẻ", "We share notes after each class.", "Chúng tôi chia sẻ ghi chú sau mỗi buổi học."),
                w("trust", "/trʌst/", "v./n.", "tin tưởng", "Trust grows through small promises.", "Niềm tin lớn dần qua những lời hứa nhỏ."),
                w("happy", "/ˈhæpi/", "adj.", "vui vẻ, hạnh phúc", "I feel happy when I understand a song.", "Tôi thấy vui khi hiểu lời một bài hát."),
                w("confident", "/ˈkɒnfɪdənt/", "adj.", "tự tin", "Daily practice makes you more confident.", "Luyện tập hằng ngày giúp bạn tự tin hơn."),
                w("nervous", "/ˈnɜːvəs/", "adj.", "lo lắng, hồi hộp", "It is normal to feel nervous at first.", "Cảm thấy hồi hộp lúc đầu là chuyện bình thường."),
                w("patient", "/ˈpeɪʃnt/", "adj.", "kiên nhẫn", "Be patient with your own progress.", "Hãy kiên nhẫn với tiến bộ của chính mình."),
                w("respect", "/rɪˈspekt/", "v./n.", "tôn trọng", "Good teamwork starts with mutual respect.", "Làm việc nhóm tốt bắt đầu từ sự tôn trọng lẫn nhau."),
                w("advice", "/ədˈvaɪs/", "n.", "lời khuyên", "My older brother gave me practical advice.", "Anh trai đã cho tôi lời khuyên thực tế."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-04-study-school".to_string(),
            order_index: 4,
            title: "Học tập & Phương pháp tự học".to_string(),
            subtitle: "13 từ thiết yếu về việc học & ghi nhớ".to_string(),
            level_tag: "NGSL · A1–A2".to_string(),
            words: vec![
                w("study", "/ˈstʌdi/", "v./n.", "học tập, nghiên cứu", "I study in a quiet corner.", "Tôi học ở một góc yên tĩnh."),
                w("lesson", "/ˈlesn/", "n.", "bài học", "Each short lesson takes ten minutes.", "Mỗi bài học ngắn mất mười phút."),
                w("practice", "/ˈpræktɪs/", "v./n.", "thực hành, luyện tập", "Consistent practice beats talent.", "Luyện tập đều đặn thắng tài năng."),
                w("memory", "/ˈmeməri/", "n.", "trí nhớ", "Reviewing at the right time strengthens memory.", "Ôn đúng thời điểm giúp tăng cường trí nhớ."),
                w("mistake", "/mɪˈsteɪk/", "n.", "lỗi sai", "Every mistake teaches you something useful.", "Mỗi lỗi sai dạy bạn một điều hữu ích."),
                w("improve", "/ɪmˈpruːv/", "v.", "cải thiện", "My pronunciation improved this month.", "Phát âm của tôi đã cải thiện trong tháng này."),
                w("dictionary", "/ˈdɪkʃənri/", "n.", "từ điển", "Check the phonetic symbols in a dictionary.", "Hãy kiểm tra phiên âm trong từ điển."),
                w("example", "/ɪɡˈzɑːmpl/", "n.", "ví dụ", "Learn every new word inside an example.", "Hãy học mỗi từ mới trong một câu ví dụ."),
                w("focus", "/ˈfəʊkəs/", "v./n.", "tập trung", "Put your phone on silent to focus better.", "Để điện thoại im lặng để tập trung hơn."),
                w("notebook", "/ˈnəʊtbʊk/", "n.", "quyển sổ ghi chép", "I write difficult phrases in my notebook.", "Tôi ghi các cụm từ khó vào sổ."),
                w("explain", "/ɪkˈspleɪn/", "v.", "giải thích", "Clear examples explain grammar easily.", "Ví dụ rõ ràng giải thích ngữ pháp rất dễ hiểu."),
                w("review", "/rɪˈvjuː/", "v./n.", "ôn tập, xem lại", "Always review yesterday's words first.", "Luôn ôn lại từ của hôm qua trước tiên."),
                w("progress", "/ˈprəʊɡres/", "n.", "sự tiến bộ", "Small steps create real progress.", "Những bước nhỏ tạo nên tiến bộ thật sự."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-05-work-goals".to_string(),
            order_index: 5,
            title: "Công việc & Mục tiêu tương lai".to_string(),
            subtitle: "13 từ phổ biến cho nghề nghiệp & kế hoạch".to_string(),
            level_tag: "NGSL · A2".to_string(),
            words: vec![
                w("job", "/dʒɒb/", "n.", "công việc", "A strong English score opens better jobs.", "Điểm tiếng Anh tốt mở ra công việc tốt hơn."),
                w("career", "/kəˈrɪə/", "n.", "sự nghiệp", "She plans to build a career in design.", "Cô ấy dự định xây sự nghiệp ngành thiết kế."),
                w("goal", "/ɡəʊl/", "n.", "mục tiêu", "My main goal is reaching Band 6.5.", "Mục tiêu chính của tôi là đạt Band 6.5."),
                w("plan", "/plæn/", "n./v.", "kế hoạch, lên kế hoạch", "A clear plan removes daily stress.", "Một kế hoạch rõ ràng giúp giảm căng thẳng hằng ngày."),
                w("skill", "/skɪl/", "n.", "kỹ năng", "Communication is an essential skill.", "Giao tiếp là một kỹ năng thiết yếu."),
                w("experience", "/ɪkˈspɪəriəns/", "n.", "kinh nghiệm", "He has three years of teaching experience.", "Anh ấy có ba năm kinh nghiệm giảng dạy."),
                w("company", "/ˈkʌmpəni/", "n.", "công ty", "Many companies work with international clients.", "Nhiều công ty làm việc với khách hàng quốc tế."),
                w("office", "/ˈɒfɪs/", "n.", "văn phòng", "Our office is ten minutes from my home.", "Văn phòng cách nhà tôi mười phút."),
                w("colleague", "/ˈkɒliːɡ/", "n.", "đồng nghiệp", "My colleagues are helpful and supportive.", "Đồng nghiệp của tôi rất nhiệt tình và hỗ trợ."),
                w("salary", "/ˈsæləri/", "n.", "tiền lương", "Good qualifications often bring a higher salary.", "Bằng cấp tốt thường mang lại mức lương cao hơn."),
                w("opportunity", "/ˌɒpəˈtjuːnəti/", "n.", "cơ hội", "Studying abroad is a valuable opportunity.", "Du học là một cơ hội quý giá."),
                w("manage", "/ˈmænɪdʒ/", "v.", "quản lý, xoay xở", "Learn to manage your time wisely.", "Hãy học cách quản lý thời gian khôn ngoan."),
                w("achieve", "/əˈtʃiːv/", "v.", "đạt được", "You can achieve your target step by step.", "Bạn có thể đạt mục tiêu từng bước một."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-06-home-food".to_string(),
            order_index: 6,
            title: "Nhà cửa & Ẩm thực hằng ngày".to_string(),
            subtitle: "12 từ gần gũi miêu tả không gian sống & món ăn".to_string(),
            level_tag: "NGSL · A1–A2".to_string(),
            words: vec![
                w("house", "/haʊs/", "n.", "ngôi nhà", "Their house has a bright kitchen.", "Ngôi nhà của họ có căn bếp sáng sủa."),
                w("room", "/ruːm/", "n.", "căn phòng", "I keep my study room tidy.", "Tôi giữ phòng học của mình gọn gàng."),
                w("kitchen", "/ˈkɪtʃɪn/", "n.", "nhà bếp", "The smell of fresh bread filled the kitchen.", "Mùi bánh mì mới nướng tràn ngập nhà bếp."),
                w("comfortable", "/ˈkʌmftəbl/", "adj.", "thoải mái", "A comfortable chair helps you read longer.", "Một chiếc ghế thoải mái giúp bạn đọc lâu hơn."),
                w("quiet", "/ˈkwaɪət/", "adj.", "yên tĩnh", "I prefer living in a quiet neighborhood.", "Tôi thích sống ở một khu phố yên tĩnh."),
                w("clean", "/kliːn/", "adj./v.", "sạch sẽ, dọn dẹp", "We clean the apartment every Sunday.", "Chúng tôi dọn dẹp căn hộ mỗi Chủ nhật."),
                w("cook", "/kʊk/", "v.", "nấu ăn", "Cooking at home saves money.", "Tự nấu ăn ở nhà giúp tiết kiệm tiền."),
                w("meal", "/miːl/", "n.", "bữa ăn", "A balanced meal includes vegetables and protein.", "Một bữa ăn cân bằng gồm rau xanh và đạm."),
                w("fresh", "/freʃ/", "adj.", "tươi mới", "Local markets sell fresh fruit every morning.", "Chợ địa phương bán trái cây tươi mỗi sáng."),
                w("delicious", "/dɪˈlɪʃəs/", "adj.", "ngon miệng", "Vietnamese pho is warm and delicious.", "Phở Việt Nam nóng hổi và rất ngon."),
                w("healthy", "/ˈhelθi/", "adj.", "lành mạnh, khỏe mạnh", "Drinking enough water keeps you healthy.", "Uống đủ nước giúp bạn khỏe mạnh."),
                w("ingredient", "/ɪnˈɡriːdiənt/", "n.", "nguyên liệu", "Simple ingredients can make a great dish.", "Nguyên liệu đơn giản cũng tạo nên món ăn tuyệt vời."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-07-travel-city".to_string(),
            order_index: 7,
            title: "Di chuyển, Thành phố & Thời tiết".to_string(),
            subtitle: "12 từ chuẩn bị cho Listening Section 1 & Speaking".to_string(),
            level_tag: "NGSL · A2".to_string(),
            words: vec![
                w("city", "/ˈsɪti/", "n.", "thành phố", "Big cities offer convenient public libraries.", "Thành phố lớn có nhiều thư viện công cộng tiện lợi."),
                w("street", "/striːt/", "n.", "con phố", "Trees along the street provide cool shade.", "Hàng cây dọc phố mang lại bóng mát."),
                w("traffic", "/ˈtræfɪk/", "n.", "giao thông", "Traffic is usually heavy at five PM.", "Giao thông thường đông đúc lúc 5 giờ chiều."),
                w("station", "/ˈsteɪʃn/", "n.", "nhà ga, trạm", "The bus station is right across the park.", "Trạm xe buýt nằm ngay bên kia công viên."),
                w("ticket", "/ˈtɪkɪt/", "n.", "vé tàu/xe", "You can buy a train ticket online.", "Bạn có thể mua vé tàu trực tuyến."),
                w("journey", "/ˈdʒɜːni/", "n.", "hành trình", "Learning a language is a rewarding journey.", "Học một ngôn ngữ là một hành trình đáng giá."),
                w("arrive", "/əˈraɪv/", "v.", "đến nơi", "The train arrived right on time.", "Chuyến tàu đến nơi đúng giờ."),
                w("convenient", "/kənˈviːniənt/", "adj.", "tiện lợi", "Offline packs are convenient when traveling.", "Gói học offline rất tiện khi đi lại."),
                w("crowded", "/ˈkraʊdɪd/", "adj.", "đông đúc", "The market gets crowded on weekends.", "Chợ trở nên đông đúc vào cuối tuần."),
                w("weather", "/ˈweðə/", "n.", "thời tiết", "The autumn weather in Hanoi is pleasant.", "Thời tiết mùa thu ở Hà Nội rất dễ chịu."),
                w("rain", "/reɪn/", "n./v.", "cơn mưa, trời mưa", "Take an umbrella in case of rain.", "Mang theo ô phòng khi trời mưa."),
                w("temperature", "/ˈtemprətʃə/", "n.", "nhiệt độ", "The temperature drops quickly after sunset.", "Nhiệt độ giảm nhanh sau khi mặt trời lặn."),
            ],
        },
        VocabTopicRecord {
            topic_id: "vocab-08-health-hobbies".to_string(),
            order_index: 8,
            title: "Sức khỏe, Thể thao & Thời gian rảnh".to_string(),
            subtitle: "12 từ giúp mở rộng ý tự nhiên khi nói về sở thích".to_string(),
            level_tag: "NGSL · A2".to_string(),
            words: vec![
                w("health", "/helθ/", "n.", "sức khỏe", "Good health is our greatest wealth.", "Sức khỏe tốt là tài sản lớn nhất của chúng ta."),
                w("exercise", "/ˈeksəsaɪz/", "n./v.", "tập thể dục", "Light exercise clears your mind.", "Tập thể dục nhẹ giúp đầu óc minh mẫn."),
                w("energy", "/ˈenədʒi/", "n.", "năng lượng", "A morning walk gives me positive energy.", "Đi bộ buổi sáng mang lại năng lượng tích cực."),
                w("relax", "/rɪˈlæks/", "v.", "thư giãn", "I listen to soft music to relax.", "Tôi nghe nhạc nhẹ để thư giãn."),
                w("hobby", "/ˈhɒbi/", "n.", "sở thích", "Photography is my favorite weekend hobby.", "Chụp ảnh là sở thích cuối tuần yêu thích của tôi."),
                w("music", "/ˈmjuːzɪk/", "n.", "âm nhạc", "English podcasts and music train your ear.", "Podcast và nhạc tiếng Anh giúp rèn tai nghe."),
                w("nature", "/ˈneɪtʃə/", "n.", "thiên nhiên", "Spending time in nature reduces stress.", "Dành thời gian với thiên nhiên giúp giảm căng thẳng."),
                w("park", "/pɑːk/", "n.", "công viên", "Many locals jog in the park at dawn.", "Nhiều người dân chạy bộ ở công viên lúc bình minh."),
                w("balance", "/ˈbæləns/", "n./v.", "sự cân bằng", "Keep a healthy balance between work and rest.", "Giữ cân bằng lành mạnh giữa công việc và nghỉ ngơi."),
                w("stress", "/stres/", "n.", "căng thẳng", "Deep breathing helps manage exam stress.", "Hít thở sâu giúp kiểm soát căng thẳng thi cử."),
                w("enjoy", "/ɪnˈdʒɔɪ/", "v.", "tận hưởng, thích thú", "I really enjoy learning new phrases.", "Tôi thực sự thích thú khi học các cụm từ mới."),
                w("active", "/ˈæktɪv/", "adj.", "năng động", "Staying active keeps your body strong.", "Duy trì vận động giúp cơ thể khỏe mạnh."),
            ],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn contains_8_topics_and_100_core_bilingual_words() {
        let topics = builtin_vocab_topics();
        assert_eq!(topics.len(), 8);
        let total: usize = topics.iter().map(|t| t.words.len()).sum();
        assert_eq!(total, 100);
        for t in &topics {
            for word in &t.words {
                assert!(!word.ipa.is_empty());
                assert!(!word.meaning_vi.is_empty());
                assert!(!word.example_en.is_empty());
                assert!(!word.example_vi.is_empty());
            }
        }
    }
}
