#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct GrammarExampleRecord {
    pub sentence_en: String,
    pub sentence_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct GrammarMistakePair {
    pub wrong_sentence: String,
    pub right_sentence: String,
    pub reason_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct GrammarExerciseRecord {
    pub exercise_id: String,
    pub prompt_vi: String,
    pub question_en: String,
    pub options: Vec<String>,
    pub correct_index: i32,
    pub explanation_vi: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct GrammarLessonRecord {
    pub lesson_id: String,
    pub order_index: i32,
    pub level_tag: String,
    pub title: String,
    pub subtitle: String,
    pub estimated_minutes: i32,
    pub core_explanation_vi: String,
    pub formula_lines: Vec<String>,
    pub examples: Vec<GrammarExampleRecord>,
    pub vietnamese_mistakes: Vec<GrammarMistakePair>,
    pub exercises: Vec<GrammarExerciseRecord>,
}

fn gex(en: &str, vi: &str) -> GrammarExampleRecord {
    GrammarExampleRecord {
        sentence_en: en.to_string(),
        sentence_vi: vi.to_string(),
    }
}

fn mistake(wrong: &str, right: &str, reason: &str) -> GrammarMistakePair {
    GrammarMistakePair {
        wrong_sentence: wrong.to_string(),
        right_sentence: right.to_string(),
        reason_vi: reason.to_string(),
    }
}

fn q(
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

/// 6 core Vietnamese-guided Grammar lessons for absolute beginners (A1 -> A2 -> B1 bridge).
pub fn builtin_grammar_lessons() -> Vec<GrammarLessonRecord> {
    vec![
        GrammarLessonRecord {
            lesson_id: "gram-01-tobe".to_string(),
            order_index: 1,
            level_tag: "A1 · Nền tảng".to_string(),
            title: "Cấu trúc câu S–V–O & Động từ To Be".to_string(),
            subtitle: "Ghép câu đúng từ buổi đầu với am / is / are".to_string(),
            estimated_minutes: 6,
            core_explanation_vi: "Mọi câu tiếng Anh đầy đủ BẮT BUỘC phải có Chủ ngữ (S) và Động từ (V). Khi câu chỉ có tính từ (mệt, vui, đẹp) hoặc danh từ (học sinh, bác sĩ) mà không có hành động, ta PHẢI dùng động từ 'to be' (am / is / are) nối vào giữa — khác với tiếng Việt nói 'Tôi mệt' không cần động từ.".to_string(),
            formula_lines: vec![
                "I + am (I'm) | He / She / It / Số ít + is | You / We / They / Số nhiều + are".to_string(),
                "Phủ định: thêm 'not' ngay sau am / is / are (is not = isn't, are not = aren't)".to_string(),
                "Câu hỏi: đảo Am / Is / Are lên đầu câu (Are you a student?)".to_string(),
            ],
            examples: vec![
                gex("I am a beginner in English.", "Tôi là người mới bắt đầu học tiếng Anh."),
                gex("My sister is very friendly.", "Chị gái tôi rất thân thiện."),
                gex("Are they ready for the class?", "Họ đã sẵn sàng cho buổi học chưa?"),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "I very tired today.",
                    "I am very tired today.",
                    "Người Việt hay dịch thẳng 'Tôi rất mệt' mà quên động từ 'am' trước tính từ 'tired'.",
                ),
                mistake(
                    "She is work in Hanoi.",
                    "She works in Hanoi.",
                    "Không ghép 'is' với động từ thường nguyên thể 'work'. Dùng 'to be' cho tính từ/danh từ, không dùng bừa trước động từ hành động.",
                ),
            ],
            exercises: vec![
                q("g1-1", "Chọn động từ to be đúng:", "My brother ____ a software engineer.", &["am", "is", "are", "be"], 1, "'My brother' là ngôi thứ 3 số ít (tương đương He) nên đi với 'is'."),
                q("g1-2", "Chọn câu viết đúng ngữ pháp:", "Câu nào dịch đúng 'Hôm nay thời tiết rất mát mẻ'?", &["The weather very cool today.", "The weather is very cool today.", "The weather are very cool today.", "Weather is very cool."], 1, "'The weather' là danh từ không đếm được (số ít) và cần động từ 'is' trước tính từ 'cool'."),
                q("g1-3", "Hoàn thành câu phủ định:", "We ____ late for the morning bus.", &["isn't", "am not", "aren't", "not are"], 2, "Chủ ngữ 'We' đi với 'are', phủ định là 'are not' (aren't)."),
                q("g1-4", "Hoàn thành câu hỏi:", "____ your parents at home right now?", &["Is", "Am", "Are", "Do"], 2, "'your parents' là số nhiều (bố mẹ) và hỏi về vị trí 'at home' nên đảo 'Are' lên đầu câu."),
                q("g1-5", "Tránh lỗi dư 'to be':", "Chọn câu đúng cho 'Tôi thích uống trà buổi sáng':", &["I am like tea in the morning.", "I like tea in the morning.", "I is like tea in the morning.", "I liking tea in the morning."], 1, "'like' đã là động từ thường, không thêm 'am' phía trước."),
            ],
        },
        GrammarLessonRecord {
            lesson_id: "gram-02-present-simple".to_string(),
            order_index: 2,
            level_tag: "A1 · Thì cốt lõi".to_string(),
            title: "Thì Hiện Tại Đơn (Present Simple)".to_string(),
            subtitle: "Diễn tả thói quen hằng ngày & sự thật hiển nhiên".to_string(),
            estimated_minutes: 7,
            core_explanation_vi: "Hiện tại đơn là thì xuất hiện nhiều nhất trong Speaking Part 1 và Writing. Quy tắc vàng duy nhất bạn cần nhớ: với chủ ngữ số ít (He / She / It / Lan / My father), động từ thường ở câu khẳng định phải thêm '-s' hoặc '-es'; còn câu phủ định và câu hỏi mượn trợ động từ 'do' hoặc 'does' và trả động từ chính về nguyên mẫu!".to_string(),
            formula_lines: vec![
                "I / You / We / They + V (nguyên mẫu)  |  He / She / It + V-s/es".to_string(),
                "Phủ định: S + don't / doesn't + V (nguyên mẫu — KHÔNG thêm s nữa!)".to_string(),
                "Câu hỏi: Do / Does + S + V (nguyên mẫu)?".to_string(),
            ],
            examples: vec![
                gex("I study English for thirty minutes every day.", "Tôi học tiếng Anh 30 phút mỗi ngày."),
                gex("She watches BBC news before dinner.", "Cô ấy xem tin tức BBC trước bữa tối."),
                gex("Does he live near the city center?", "Anh ấy có sống gần trung tâm thành phố không?"),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "He go to work by motorbike every morning.",
                    "He goes to work by motorbike every morning.",
                    "Chủ ngữ 'He' (ngôi 3 số ít) bắt buộc chia động từ 'go' thành 'goes'.",
                ),
                mistake(
                    "She doesn't likes spicy food.",
                    "She doesn't like spicy food.",
                    "Đã mượn 'doesn't' thì động từ chính 'like' PHẢI trở về nguyên mẫu, không còn 's'.",
                ),
            ],
            exercises: vec![
                q("g2-1", "Chia động từ đúng:", "My friend Minh ____ coffee every morning.", &["drink", "drinks", "drinking", "is drink"], 1, "'My friend Minh' là số ít (He) + thói quen 'every morning' → thêm 's': 'drinks'."),
                q("g2-2", "Chọn dạng phủ định đúng:", "Linh ____ TV on weekdays because she is busy.", &["don't watch", "doesn't watches", "doesn't watch", "not watches"], 2, "Ngôi 3 số ít phủ định dùng 'doesn't' + động từ nguyên mẫu 'watch'."),
                q("g2-3", "Hoàn thành câu hỏi:", "____ you usually wake up before 7 AM?", &["Does", "Are", "Do", "Is"], 2, "Chủ ngữ 'you' đi với động từ thường 'wake up' → mượn trợ động từ 'Do'."),
                q("g2-4", "Chú ý quy tắc '-es' & '-ies':", "He ____ hard for his IELTS exam.", &["studys", "study", "studies", "studying"], 2, "Động từ kết thúc bằng phụ âm + 'y' (study) đổi 'y' thành 'ies' → 'studies'."),
                q("g2-5", "Nhận diện câu đúng:", "Câu nào diễn tả đúng sự thật hiển nhiên?", &["Water boil at 100 degrees.", "Water boils at 100 degrees.", "Water is boil at 100 degrees.", "Water boiling at 100 degrees."], 1, "'Water' là danh từ không đếm được (số ít) → 'boils'."),
            ],
        },
        GrammarLessonRecord {
            lesson_id: "gram-03-present-continuous".to_string(),
            order_index: 3,
            level_tag: "A1–A2 · So sánh thì".to_string(),
            title: "Hiện Tại Tiếp Diễn vs Hiện Tại Đơn".to_string(),
            subtitle: "Phân biệt việc đang xảy ra lúc này với thói quen lặp lại".to_string(),
            estimated_minutes: 6,
            core_explanation_vi: "Dùng Hiện tại tiếp diễn (am / is / are + V-ing) cho hành động ĐANG diễn ra ngay lúc nói (now, at the moment) hoặc dự định tạm thời trong giai đoạn hiện tại (this week, these days). Dùng Hiện tại đơn cho thói quen lặp lại (every day, usually, always).".to_string(),
            formula_lines: vec![
                "Khẳng định: S + am / is / are + V-ing".to_string(),
                "Dấu hiệu tiếp diễn: now, right now, at the moment, Look!, Listen!, this month".to_string(),
                "Lưu ý: Không dùng V-ing cho động từ chỉ trạng thái cảm xúc/suy nghĩ (know, like, want, need)".to_string(),
            ],
            examples: vec![
                gex("Listen! Someone is knocking on the door.", "Nghe kìa! Có ai đó đang gõ cửa."),
                gex("I usually drink tea, but today I am drinking coffee.", "Tôi thường uống trà, nhưng hôm nay tôi đang uống cà phê."),
                gex("This month, I am preparing for my first English test.", "Tháng này tôi đang chuẩn bị cho bài kiểm tra tiếng Anh đầu tiên."),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "I studying English right now.",
                    "I am studying English right now.",
                    "Thiếu 'am' trước V-ing — cấu trúc tiếp diễn BẮT BUỘC có đủ cả 'to be' lẫn 'V-ing'.",
                ),
                mistake(
                    "I am knowing the answer now.",
                    "I know the answer now.",
                    "'know' là động từ trạng thái (nhận thức), không chia dạng V-ing dù có chữ 'now'.",
                ),
            ],
            exercises: vec![
                q("g3-1", "Chọn thì phù hợp với 'right now':", "Be quiet! The baby ____ in the bedroom right now.", &["sleeps", "is sleeping", "sleep", "sleeping"], 1, "'Be quiet!' và 'right now' chỉ hành động đang diễn ra ngay lúc nói → 'is sleeping'."),
                q("g3-2", "Phân biệt thói quen vs hôm nay:", "She usually walks to school, but today she ____ a bus.", &["takes", "is taking", "take", "taking"], 1, "'today' chỉ tình huống tạm thời khác với thói quen thường ngày → 'is taking'."),
                q("g3-3", "Cẩn thận động từ trạng thái:", "I ____ to improve my English pronunciation.", &["am wanting", "wanting", "want", "wants"], 2, "'want' là động từ trạng thái (mong muốn), chia ở Hiện tại đơn 'want'."),
                q("g3-4", "Câu hỏi tiếp diễn:", "What ____ you ____ at the moment?", &["do / do", "are / doing", "is / doing", "do / doing"], 1, "'at the moment' + chủ ngữ 'you' → 'What are you doing?'."),
                q("g3-5", "Chọn đúng chính tả V-ing:", "They are ____ a short essay together.", &["writeing", "writting", "writing", "writes"], 2, "Động từ tận cùng bằng 'e' câm (write) bỏ 'e' trước khi thêm '-ing' → 'writing'."),
            ],
        },
        GrammarLessonRecord {
            lesson_id: "gram-04-past-simple".to_string(),
            order_index: 4,
            level_tag: "A2 · Kể chuyện".to_string(),
            title: "Thì Quá Khứ Đơn (Past Simple)".to_string(),
            subtitle: "Kể lại trải nghiệm đã qua — cực quan trọng cho Speaking Part 2".to_string(),
            estimated_minutes: 7,
            core_explanation_vi: "Dùng Quá khứ đơn khi hành động đã xảy ra và chấm dứt hẳn trong quá khứ (yesterday, last week, two years ago, in 2022). Động từ có quy tắc thêm '-ed' (worked, played), còn nhóm động từ bất quy tắc phổ biến cần nhớ dạng V2 (go → went, buy → bought, see → saw, take → took).".to_string(),
            formula_lines: vec![
                "Khẳng định: S + V2 / V-ed  |  To be quá khứ: was (I/he/she/it) / were (you/we/they)".to_string(),
                "Phủ định: S + didn't + V (nguyên mẫu — KHÔNG chia V2 nữa!)".to_string(),
                "Câu hỏi: Did + S + V (nguyên mẫu)?".to_string(),
            ],
            examples: vec![
                gex("I visited Da Nang with my family last summer.", "Hè năm ngoái tôi đã đi thăm Đà Nẵng cùng gia đình."),
                gex("She didn't go to the party yesterday.", "Hôm qua cô ấy đã không đi dự tiệc."),
                gex("Did you enjoy the movie last night?", "Tối qua bạn có thích bộ phim đó không?"),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "I didn't went to school yesterday.",
                    "I didn't go to school yesterday.",
                    "Sau 'didn't' động từ PHẢI trở về nguyên mẫu 'go', không giữ dạng quá khứ 'went'.",
                ),
                mistake(
                    "Yesterday I am very busy.",
                    "Yesterday I was very busy.",
                    "Tiếng Việt chỉ cần thêm từ 'hôm qua', nhưng tiếng Anh bắt buộc đổi động từ 'am' → 'was'.",
                ),
            ],
            exercises: vec![
                q("g4-1", "Chia động từ bất quy tắc:", "Last weekend, we ____ a great bookshop near the lake.", &["find", "finded", "found", "finding"], 2, "Quá khứ của 'find' là động từ bất quy tắc 'found'."),
                q("g4-2", "Tránh lỗi sau 'didn't':", "He ____ his homework before dinner.", &["didn't finished", "didn't finish", "not finished", "doesn't finish"], 1, "Phủ định quá khứ đơn: 'didn't' + động từ nguyên mẫu 'finish'."),
                q("g4-3", "Dùng to be quá khứ:", "The streets ____ very crowded two hours ago.", &["was", "are", "were", "did"], 2, "'The streets' là số nhiều + 'two hours ago' → dùng 'were'."),
                q("g4-4", "Đặt câu hỏi quá khứ:", "Where ____ you ____ your English dictionary?", &["did / bought", "do / buy", "did / buy", "were / buy"], 2, "Câu hỏi quá khứ với động từ thường: 'Did + S + V nguyên mẫu' → 'did ... buy'."),
                q("g4-5", "Động từ bất quy tắc phổ biến:", "My teacher ____ us three helpful tips yesterday.", &["give", "gived", "gave", "given"], 2, "Quá khứ đơn (V2) của 'give' là 'gave'."),
            ],
        },
        GrammarLessonRecord {
            lesson_id: "gram-05-articles".to_string(),
            order_index: 5,
            level_tag: "A2 · Lỗi kinh điển".to_string(),
            title: "Mạo từ (a / an / the) & Danh từ Đếm được".to_string(),
            subtitle: "Khắc phục lỗi mất điểm phổ biến nhất của người Việt".to_string(),
            estimated_minutes: 6,
            core_explanation_vi: "Trong tiếng Anh, một danh từ đếm được số ít (book, student, city) KHÔNG ĐƯỢC ĐỨNG TRẦN một mình — trước nó phải có 'a/an', 'the', hoặc từ sở hữu (my, his, this). Dùng 'a/an' khi nhắc lần đầu chung chung ('an' trước âm nguyên âm u, e, o, a, i); dùng 'the' khi cả người nói lẫn người nghe đều biết rõ đang nói tới vật nào.".to_string(),
            formula_lines: vec![
                "a + âm phụ âm (a book, a university /juː/)  |  an + âm nguyên âm (an apple, an hour /aʊ/)".to_string(),
                "the + vật đã xác định / nhắc lại lần 2 / duy nhất (the sun, the internet, the library near my house)".to_string(),
                "Danh từ số nhiều nói chung & không đếm được (water, information, advice): KHÔNG dùng a/an!".to_string(),
            ],
            examples: vec![
                gex("I bought a notebook. The notebook has thick paper.", "Tôi mua một cuốn sổ. Cuốn sổ đó có giấy dày."),
                gex("She waited for an hour at the station.", "Cô ấy đã đợi một tiếng đồng hồ ở nhà ga."),
                gex("Clean water is essential for human health.", "Nước sạch rất thiết yếu cho sức khỏe con người."),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "I have good idea for our project.",
                    "I have a good idea for our project.",
                    "'idea' là danh từ đếm được số ít, không được bỏ trống mạo từ 'a'.",
                ),
                mistake(
                    "He gave me an useful advice.",
                    "He gave me useful advice.",
                    "'advice' là danh từ KHÔNG đếm được (không dùng a/an), và 'useful' bắt đầu bằng âm /j/ (phụ âm).",
                ),
            ],
            exercises: vec![
                q("g5-1", "Phân biệt a / an theo ÂM đọc:", "It takes about ____ hour to travel to the airport.", &["a", "an", "the", "không cần"], 1, "Chữ 'h' trong 'hour' là âm câm, từ bắt đầu bằng âm nguyên âm /aʊ/ → dùng 'an'."),
                q("g5-2", "Nhắc lần 1 vs nhắc lần 2:", "I saw a stray cat outside. ____ cat looked very hungry.", &["A", "An", "The", "Không cần"], 2, "Con mèo đã được nhắc ở câu trước nên câu sau đã xác định rõ → dùng 'The'."),
                q("g5-3", "Cẩn thận chữ 'u' đọc là /juː/:", "She wants to study at ____ university in Australia.", &["an", "a", "the", "không cần"], 1, "'university' phát âm bắt đầu bằng phụ âm /j/ (/juː/), KHÔNG phải nguyên âm → dùng 'a'."),
                q("g5-4", "Danh từ không đếm được:", "Can you give me some ____ about the course?", &["informations", "an information", "information", "a information"], 2, "'information' không đếm được: không thêm 's' và không dùng 'a/an'."),
                q("g5-5", "Danh từ số nhiều nói chung:", "____ electric buses help reduce urban air pollution.", &["A", "An", "The", "Không cần mạo từ"], 3, "Nói về 'xe buýt điện nói chung' ở dạng số nhiều không cần mạo từ phía trước."),
            ],
        },
        GrammarLessonRecord {
            lesson_id: "gram-06-connectors".to_string(),
            order_index: 6,
            level_tag: "A2–B1 · Viết câu ghép".to_string(),
            title: "Nối câu mạch lạc (and, but, so, because, although)".to_string(),
            subtitle: "Từ câu đơn cụt ngủn lên câu ghép chuẩn Pre-IELTS".to_string(),
            estimated_minutes: 6,
            core_explanation_vi: "Để tiến từ Band 3.5 lên 5.0+, bạn cần biết ghép 2 ý đơn giản thành một câu có logic nguyên nhân – kết quả hoặc tương phản. Đặc biệt nhớ quy tắc VÀNG cho người Việt: KHÔNG BAO GIỜ dùng song song 'Although ... but ...' hay 'Because ... so ...' trong cùng một câu tiếng Anh!".to_string(),
            formula_lines: vec![
                "Bổ sung: and  |  Tương phản: but  |  Kết quả: so  |  Nguyên nhân: because".to_string(),
                "Nhượng bộ: Although + S + V, S + V  (TUYỆT ĐỐI không thêm 'but' ở vế sau!)".to_string(),
                "Cặp lỗi cấm kỵ: ❌ Because ..., so ...  →  ✅ Chỉ giữ MỘT từ ('Because' HOẶC 'so')".to_string(),
            ],
            examples: vec![
                gex("I practice listening every morning because I want to understand natural accents.", "Tôi luyện nghe mỗi sáng vì muốn hiểu các giọng nói tự nhiên."),
                gex("Although the text was long, I understood the main idea.", "Mặc dù bài đọc khá dài, tôi vẫn hiểu được ý chính."),
                gex("It rained heavily, so we stayed indoors to review vocabulary.", "Trời mưa to nên chúng tôi ở trong nhà ôn từ vựng."),
            ],
            vietnamese_mistakes: vec![
                mistake(
                    "Although I was tired, but I finished my lesson.",
                    "Although I was tired, I finished my lesson.",
                    "Tiếng Việt nói 'Mặc dù... nhưng...', nhưng tiếng Anh chỉ dùng 'Although' HOẶC 'but', cấm dùng cả hai!",
                ),
                mistake(
                    "Because traffic was bad, so I arrived late.",
                    "Because traffic was bad, I arrived late.",
                    "Cấm dùng cặp 'Because ... so ...' chung một câu. Bỏ 'so' hoặc bỏ 'Because'.",
                ),
            ],
            exercises: vec![
                q("g6-1", "Tránh bẫy 'Although ... but':", "Chọn câu viết ĐÚNG ngữ pháp tiếng Anh:", &["Although it was cold, but we went jogging.", "Although it was cold, we went jogging.", "Although cold, but we went jogging.", "It was cold, although we went jogging."], 1, "Khi đã có 'Although' ở đầu câu, tuyệt đối không thêm 'but' ở mệnh đề sau."),
                q("g6-2", "Chọn từ nối chỉ nguyên nhân:", "She improved quickly ____ she reviewed flashcards every evening.", &["so", "but", "because", "although"], 2, "Vế sau giải thích lý do tại sao cô ấy tiến bộ nhanh → dùng 'because'."),
                q("g6-3", "Tránh bẫy 'Because ... so':", "____ the library was full, we studied at a quiet cafe.", &["Because", "So", "But", "And"], 0, "Đứng đầu mệnh đề nguyên nhân và không có 'so' ở vế sau → dùng 'Because'."),
                q("g6-4", "Chọn từ nối chỉ kết quả:", "My phone battery was almost empty, ____ I plugged in the charger.", &["because", "although", "so", "but"], 2, "Vế sau là kết quả hành động từ vế trước → dùng 'so'."),
                q("g6-5", "Chọn từ nối chỉ sự đối lập:", "I enjoy reading short stories, ____ I still find academic articles challenging.", &["so", "because", "and", "but"], 3, "Hai vế mang sắc thái đối lập (thích truyện ngắn vs vẫn thấy bài học thuật khó) → dùng 'but'."),
            ],
        },
    ]
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn contains_6_grammar_lessons_with_5_exercises_each() {
        let lessons = builtin_grammar_lessons();
        assert_eq!(lessons.len(), 6);
        for l in &lessons {
            assert_eq!(l.exercises.len(), 5);
            assert!(!l.vietnamese_mistakes.is_empty());
            for ex in &l.exercises {
                assert!((ex.correct_index as usize) < ex.options.len());
            }
        }
    }
}
