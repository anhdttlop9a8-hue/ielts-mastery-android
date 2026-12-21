# IELTS Mastery Android (0.0 → 8.0 Overall) — Master Blueprint v1.0 (Final)

> **HƯỚNG DẪN CHẠY TRONG GOOGLE ANTIGRAVITY:**
> Thả file này vào thư mục gốc dự án, mở Antigravity và gõ:
> `/plan Đọc kỹ @IELTS_ANDROID_MASTER_BLUEPRINT.md. Cài đặt cấu trúc Rules/Skills/Hooks ở Mục 0 trước, sau đó lập kế hoạch triển khai chi tiết cho Milestone 0 (Vertical Slice) và dừng lại chờ tôi duyệt trước khi viết code.`

---

## 0. Thiết lập Môi trường, Plugins, Rules & Hooks cho Google Antigravity

Trước khi khởi tạo mã nguồn, agent phải kiểm tra và cấu hình đủ 4 lớp công cụ sau để đảm bảo quy trình code có kiểm soát, không "build mù":

### 0.1. Antigravity Marketplace Plugins nên cài
- **GitHub (`github`):** Quản lý repository, Pull Requests, GitHub Actions CI/CD logs và tự động phát hành APK lên GitHub Releases. *(Ghi chú môi trường: sử dụng `gh` CLI + `git` trực tiếp vì plugin `github` không có sẵn trên catalog hiện tại.)*
- **Android CLI (`android-cli-plugin`) & Extension cho Android Studio:** Kết nối thiết bị/emulator, inspect cây layout thực tế, chụp màn hình kiểm định UI, cài đặt APK và nạp bộ skill chuẩn cho Android / Jetpack Compose.
- **Google Cloud Developer (`google-cloud-developer`):** Tra cứu trực tiếp tài liệu chính thức mới nhất của Google (Credential Manager API, Android Print, ML Kit OCR, Firebase/Cloud) để tránh dùng API lỗi thời.
- **CodeRabbit hoặc Qodo (tùy chọn):** Tự động rà soát lỗi bảo mật, memory safety ở cầu nối Rust–Kotlin và code smell trước mỗi PR.

### 0.2. Bộ Quy tắc & Skills nội bộ trong Repository
Agent tạo ngay 3 thành phần sau khi khởi tạo repo:
1. **`AGENTS.md` (Guardrails vĩnh viễn tại thư mục gốc để Antigravity tự động nạp):**
   - Khóa bảng màu, typography và danh sách cấm giao diện "nhựa" (cấm gradient tím-xanh mặc định, cấm bóng đổ dày, cấm glassmorphism mờ đục thiếu độ sâu, cấm nút giả `Coming soon`).
   - Khóa ranh giới kiến trúc: toàn bộ logic lõi (FSRS, chấm điểm, SQLite, Content Pack validation, sinh mẫu in HTML) nằm trong crate `ielts_core` (Rust); toàn bộ UI, AGSL Shader, Audio/Camera/Print APIs nằm ở Android Native (Kotlin/Compose).
   - Khóa bảo mật: tuyệt đối không hardcode API key của AI/TTS trong mã nguồn APK.
2. **Custom Skills (`.agents/skills/<tên>/SKILL.md`):**
   - `/liquid-glass-ui`: Quy chuẩn viết AGSL `RuntimeShader`, 3 mức Performance Tiering và kiểm định độ tương phản chữ `>= 4.5:1`.
   - `/rust-uniffi-bridge`: Quy trình định nghĩa interface `UniFFI`, biên dịch chéo bằng `cargo-ndk` cho `arm64-v8a` & `armeabi-v7a`, và test không crash ABI.
   - `/ielts-content-qa`: Quy chuẩn biên soạn & kiểm định tự động đề thi IELTS 4 kỹ năng trước khi đóng gói thành Content Pack.
3. **Lifecycle Hooks (`.agents/hooks.json` ở `Stop`):**
   - Tự động chạy `cargo check` (ưu tiên `--target aarch64-linux-android` nếu NDK/target có sẵn, fallback host `cargo check` trên thiết bị Android ARM64) và `./gradlew ktlintCheck` (khi JDK & Android SDK có sẵn) trước khi agent kết thúc một lượt sửa code để không bao giờ để lại mã nguồn lỗi biên dịch.

---

## 1. Kiến trúc Công nghệ (Android-First + Rust Core)

### 1.1. Chốt Stack & Phân tách Trách nhiệm
- **Nền tảng mục tiêu:** Android 10+ (API 29+), tối ưu sâu cho Android 13–17 (API 33–37).
- **Kiến trúc chốt:** **Jetpack Compose (Kotlin UI) + AGSL RuntimeShader + Rust Core (qua `UniFFI` & `cargo-ndk`)**.
  - *Lý do:* Đây là kiến trúc duy nhất trên Android đạt đồng thời hiệu ứng **Liquid Glass 120fps chân thực** (khúc xạ ánh sáng viền bằng AGSL gốc của Android), gọi trực tiếp 100% Native APIs (Credential Manager, Print Manager, PackageInstaller, Haptics, ML Kit OCR) và giữ toàn bộ não bộ tính toán hiệu năng cao trong Rust.

| Lớp kiến trúc | Công nghệ | Trách nhiệm cụ thể |
| :--- | :--- | :--- |
| **Rust Core (`ielts_core`)** | Rust, `UniFFI`, `rusqlite`, `serde`, `fsrs-rs` | FSRS-5 engine, local SQLite (offline-first), tính Band 0.0–9.0 đúng quy tắc làm tròn IELTS, Smart Error Log, quản lý & kiểm định Content Pack (SHA-256), sinh mẫu đề thi chuẩn in ấn HTML5/CSS3, xử lý VAD âm thanh. |
| **Android Native UI** | Kotlin, Jetpack Compose, AGSL, Material 3 (tùy biến sạch) | Hệ thống Liquid Glass (Shaders + Fallback), Spring Animations, Haptic Feedback, Navigation, Focus Mode, `Media3 ExoPlayer` (Listening), `AudioRecord`/`Oboe` (Speaking), `CameraX` + `ML Kit Text Recognition` (OCR Writing). |
| **Print-Ready PDF Exporter** | Rust HTML/CSS Builder + Android Print Framework | Rust sinh tài liệu HTML5/CSS3 chuẩn khổ A4 (`@page`, typography thi giấy, Answer Sheet, Answer Key + trích dẫn bằng chứng) → đẩy sang **Android WebView `PrintDocumentAdapter` & `PrintManager`** để in Wi-Fi hoặc lưu PDF (giữ APK nhẹ, không nhúng engine Typst cồng kềnh). |
| **Backend & Sync** | Supabase (Postgres + Auth + Edge Functions) hoặc Cloudflare Workers | Đồng bộ tiến độ Local-first ↔ Cloud, lưu trữ Bảng xếp hạng Online theo League, và làm **API Proxy bảo mật** cho AI chấm bài/TTS. |

### 1.2. Kiến trúc App Shell Nhẹ + Modular Content Packs
- **App Shell (< 40MB):** File `.apk` chỉ chứa code, UI, shader, font và 1 bộ đề mẫu (Placement Test + 1 Mini Test) để cài đặt siêu nhanh.
- **Content Packs tải theo nhu cầu:** Toàn bộ bài học theo chặng (Stage 1 → Stage 5), bộ đề 4 kỹ năng, file audio nén **Opus (32–48kbps — rõ giọng, siêu nhẹ)** và ảnh minh họa SVG được đóng gói thành các gói `.pack` (JSON + media) lưu trên CDN (GitHub Releases / Cloudflare R2 / Supabase Storage).
- Người dùng tải gói theo trình độ của mình để học **100% offline**; khi có bài mới chỉ cần tải thêm gói nội dung mà không cần cập nhật lại APK.

### 1.3. Bảo mật API Key & Chi phí AI/TTS (Zero-Leak Policy)
- **Cấm nhúng API Key trong APK.** Ứng dụng hỗ trợ song song 2 chế độ minh bạch:
  1. **Managed Proxy Mode (Mặc định):** Mọi yêu cầu chấm Writing/Speaking hoặc gọi Neural TTS online đều đi qua **Edge Proxy** (Cloudflare Worker / Supabase Edge Function). Proxy xác thực Google OAuth JWT, áp dụng hạn mức sử dụng (rate-limit) theo tài khoản và giữ bí mật API key trên server.
  2. **BYOK (Bring Your Own Key) + Offline Mode:** Người dùng nâng cao có thể tự nhập API key cá nhân (lưu mã hóa trong **Android Keystore**) để dùng không giới hạn; khi offline vẫn học đầy đủ Reading, FSRS, Listening đã tải và luyện phát âm với **Local Neural TTS (Kokoro/Piper)**.

### 1.4. Đăng nhập Google, Bảng xếp hạng Online & GitHub In-App Auto-Updater
- **Google OAuth 2.0:** Dùng **Android Credential Manager API** (One-Tap Sign-In mượt mà), lưu token trong Android Keystore. Hỗ trợ dùng thử cục bộ (Guest) rồi đồng bộ gộp dữ liệu khi đăng nhập Google.
- **Bảng xếp hạng Online (Anti-Cheat League):**
  - Chia League theo **Mức độ cố gắng** (`Light 30p`, `Standard 1.5h`, `Intense 3h+`) để người bận rộn không bị ép đua với người học 4 tiếng/ngày.
  - Điểm XP chỉ được cộng phía server sau khi xác thực log làm bài hợp lệ (thời gian làm tối thiểu + độ chính xác + không spam gửi lại cùng một bài).
- **GitHub Releases & In-App APK Auto-Updater:**
  - **GitHub Actions CI/CD:** Khi đẩy tag `vX.Y.Z`, workflow tự động biên dịch Rust bằng `cargo-ndk`, build & ký APK release (Keystore lưu trong GitHub Secrets), tách ABI (`arm64-v8a`, `armeabi-v7a`), tạo file `checksums.sha256` và `latest.json` (versionCode, changelog, link APK, SHA-256) rồi phát hành lên **GitHub Releases**.
  - **Cập nhật trực tiếp trong app:** Khi mở app, `ielts_core` kiểm tra `latest.json`. Nếu có bản mới → hiện thẻ Liquid Glass chứa Changelog → người dùng xác nhận → tải APK ngầm qua `WorkManager` → **đối chiếu SHA-256 khớp 100%** → gọi Android `PackageInstaller` (`REQUEST_INSTALL_PACKAGES`) để cài đè ngay trong app.

---

## 2. Hệ thống Thiết kế Liquid Glass & Tiêu chuẩn Kiểm định UI

### 2.1. Nguyên tắc Chống "Nhựa" & Phân lớp Vật liệu
- **Lớp 1 — Liquid Glass Navigation (Nổi):** Áp dụng cho Floating Bottom Bar, Draggable Bottom Sheet câu hỏi, Dialog, Toast và Mini Audio Player. Dùng **AGSL `RuntimeShader`** tạo 3 yếu tố vật lý thật:
  1. Làm mờ đa tầng giữ chiều sâu màu nền (*dynamic tinting*).
  2. Khúc xạ nhẹ vùng viền (*edge refraction*) thay vì bo viền trắng phẳng.
  3. Điểm sáng gương (*specular edge highlight*) phản ứng tinh tế theo thao tác kéo/cuộn.
- **Lớp 2 — Academic Paper Canvas (Đọc & Làm bài):** Toàn bộ vùng đọc Reading, viết Writing dùng nền giấy ấm chống mỏi mắt (`#FAF9F6` sáng / `#121417` tối), chữ `#1A1A1A` (sáng) / `#ECEEF0` (tối), `line-height: 1.7`, tuyệt đối không đặt nền kính mờ phía sau văn bản dài.
- **Bảng màu & Typography:** Màu nhấn đơn sắc học thuật (**Deep Emerald `#1F5E4B`** hoặc **Oxford Navy `#1D3557`**), màu ngữ nghĩa rõ ràng (Đúng `#15803D`, Sai `#B91C1C`, Highlight `#FEF08A` / `#BAE6FD` / `#FBCFE8`). Font đọc bài: **Newsreader** hoặc **Literata**; Font UI & số đếm ngược: **Inter** / **Plus Jakarta Sans** bật `tabular-nums`.

### 2.2. Adaptive Performance Tiering & UI Quality Gates

| Hạng thiết bị | Điều kiện nhận diện | Chế độ đồ họa áp dụng | Ngưỡng kiểm định (Pass Gate) |
| :--- | :--- | :--- | :--- |
| **Tier 1 — Full Liquid Glass** | Android 13+ (API 33+) & GPU tầm trung-cao | Full AGSL refraction + specular highlight động + spring blur | Frame time `<= 8.3ms` (120fps) hoặc `<= 16ms` (60fps) |
| **Tier 2 — Light Glass** | Android 12 (API 31–32) hoặc máy RAM <= 6GB | `RenderEffect` blur tĩnh + viền highlight 1px, tắt khúc xạ động | Frame time `<= 16ms` (60fps), không drop khi cuộn |
| **Tier 3 — Crisp Frost** | Android 10–11 (API 29–30) hoặc chế độ Tiết kiệm pin | Nền bán trong suốt tinh chỉnh tương phản cao, tắt real-time blur | Frame time `<= 16ms`, tương phản chữ `>= 4.5:1` |

- **Motion & Haptics:** Toàn bộ animation dùng **Spring Physics** (`dampingRatio` & `stiffness` chuẩn, cấm linear easing cứng). Đồng bộ **Android Haptic Feedback** (`CONFIRM`, `CLOCK_TICK`, `SEGMENT_FREQUENT_TICK`) khi kéo sheet kính lỏng, chọn đáp án và bôi highlight.
- **Menu & Focus Mode:** Floating Glass Bottom Bar gồm 4 tab chính: **Lộ trình**, **Luyện 4 kỹ năng**, **Sổ lỗi & FSRS**, **Xếp hạng & Hồ sơ**. Khi vào bài thi bấm giờ, giao diện chuyển sang **Focus Mode** ẩn toàn bộ thanh điều hướng.

---

## 3. Tiêu chuẩn Nguồn Học IELTS Đạt Chuẩn & Kiểm định Chống Ảo giác

### 3.1. Hệ thống Nguồn Học liệu Chuẩn & An toàn Bản quyền
- **Khung chuẩn đánh giá:** Bám sát 100% **IELTS Public Band Descriptors** (Writing Task 1: TA, CC, LR, GRA; Writing Task 2: TR, CC, LR, GRA; Speaking: FC, LR, GRA, P) và khung **CEFR A1–C2** ánh xạ trực tiếp sang Band `0.0 → 8.0+`.
- **Kho từ vựng & Ngữ pháp chuẩn học thuật (Mở / Hợp pháp):**
  - Giai đoạn 0.0–5.5: **NGSL (New General Service List)** (2.800 từ phủ ~92% văn bản tiếng Anh) + bảng phát âm **IPA** chuẩn & ngữ pháp cốt lõi theo CEFR A1–B1.
  - Giai đoạn 5.5–8.0+: **AWL (Academic Word List — Coxhead)**, **NAWL (New Academic Word List)** và **Academic Collocation List (ACL)**.
- **Nguồn âm thanh & Giọng đọc đa Accent:**
  - Phân bổ tỉ lệ giọng chuẩn thi thật: **Anh-Anh (40%)**, **Anh-Mỹ (25%)**, **Anh-Úc (20%)**, **Anh-Canada/Khác (15%)**.
  - Engine giọng đọc: **Azure Neural Voices** / **ElevenLabs** và **Kokoro / Piper Local Neural TTS**.
  - Hiệu ứng âm thanh UI: Sound kit minimalist `< 150ms` (CC0, EQ ấm, dễ tắt).
- **Icon & Hình ảnh:** Icon vector **Phosphor** hoặc **Lucide**; minh họa biểu đồ Writing Task 1 vẽ bằng vector/SVG sắc nét từ bộ dữ liệu JSON có kiểm chứng.

### 3.2. Bộ Luật Kiểm định Nội dung Tự động (Content QA Gate trong Rust CLI)
Mọi bộ đề trong Content Pack **bắt buộc vượt qua validator tự động** trước khi được phát hành:
1. **Reading QA:**
   - Độ dài chuẩn 750–900 từ/đoạn cho Academic Reading (Band 5.5–8.0), đo độ khó ngôn ngữ (Lexical Profile / Flesch-Kincaid) khớp đúng Band mục tiêu.
   - Mọi đáp án bắt buộc có trường `evidence_quote` là **chuỗi con chính xác 100%** nằm trong đoạn văn.
   - Câu **True / False / Not Given** và **Yes / No / Not Given** phải có `logic_proof` chứng minh rõ: *mâu thuẫn trực tiếp (False)* hay *không có thông tin (Not Given)*.
   - Bộ chấm tự động tôn trọng đúng giới hạn từ của đề (`NO MORE THAN TWO WORDS AND/OR A NUMBER`) và chấp nhận cả chính tả Anh-Anh / Anh-Mỹ (`colour`/`color`).
2. **Listening QA:**
   - Mỗi bản ghi âm phải có **timestamp chính xác đến từng câu** (và từ khóa) để bấm vào transcript nhảy đúng giây.
   - Bắt buộc có yếu tố **distractor tự nhiên** đặc trưng của IELTS.
3. **Writing QA (AI Grader Prompt & JSON Schema):**
   - AI chấm bài **bắt buộc trả về JSON chặt chẽ** gồm 4 điểm thành phần (`0.0–9.0` bước nhảy `0.5`), điểm trung bình làm tròn chuẩn IELTS, danh sách `error_spans` và `band_upgrades` (tối đa 3 câu yếu nhất theo 2 nấc **Band 7.0** và **Band 8.0**).
4. **Speaking QA:**
   - Đủ 3 phần chuẩn cấu trúc: Part 1 (4–5 phút), Part 2 (Cue Card 4 gạch đầu dòng + 1 phút chuẩn bị + 2 phút nói), Part 3 (câu hỏi trừu tượng liên kết chủ đề Part 2).

---

## 4. Hệ thống Sư phạm, Lộ trình 0.0 → 8.0 & UX Mobile-First

### 4.1. Luồng Người dùng Cốt lõi (User Flow)

```mermaid
flowchart TD
    A["Mở App & Đăng nhập Google (Credential Manager)"] --> B["Placement Test (Chẩn đoán 0.0 - 8.0)"]
    B --> C["Chọn Mục tiêu Band & Mức độ cố gắng (30p / 1.5h / 3h+)"]
    C --> D["Tải Content Pack theo Chặng & Sinh Lộ trình"]
    D --> E["Vòng lặp hằng ngày: FSRS Vocab -> Kỹ năng chính -> Mini Test"]
    E --> F["Chấm điểm chuẩn 4 tiêu chí & Trích dẫn bằng chứng"]
    F --> G["Smart Error Log (Tự động đẩy lỗi sai vào lịch ôn FSRS)"]
    F --> H["Xác thực XP -> Cập nhật Bảng xếp hạng League"]
    E --> I["Xuất PDF Đề thi thử -> In qua Android Print Manager"]
```

### 4.2. Lộ trình 5 Chặng theo Mức độ Cố gắng

| Chặng | Band | Trọng tâm học thuật | Dự kiến (30p / 1.5h / 3h mỗi ngày) |
| :--- | :--- | :--- | :--- |
| **1. Foundation** | 0.0 → 4.0 | Phát âm IPA, NGSL cốt lõi, ngữ pháp nền tảng A1–A2, nghe chép câu ngắn | 6 tháng / 2.5 tháng / 1.5 tháng |
| **2. Pre-IELTS** | 4.0 → 5.5 | Cấu trúc đề 4 kỹ năng, đọc hiểu đoạn ngắn, viết đoạn văn chuẩn ngữ pháp, Speaking Part 1 | 6 tháng / 3 tháng / 1.5 tháng |
| **3. Intermediate** | 5.5 → 6.5 | Chiến thuật từng dạng Reading/Listening, dàn ý chuẩn Task 1 & 2, Speaking Part 2 | 8 tháng / 3.5 tháng / 2 tháng |
| **4. Advanced** | 6.5 → 7.5 | Paraphrasing sâu, AWL/ACL Collocations, phản biện Task 2, Speaking Part 3 | 9 tháng / 4 tháng / 2.5 tháng |
| **5. Mastery** | 7.5 → 8.0+ | Triệt tiêu lỗi tinh vi (articles, register, lexical precision), luyện full-test áp lực thời gian | Duy trì & tối ưu theo điểm yếu |

### 4.3. UX Mobile-First cho 4 Kỹ năng & Phương pháp Khoa học
- **Listening:** 4 giọng chuẩn (UK/US/AU/CA), chỉnh tốc độ `0.75x–1.5x`, transcript đồng bộ từng câu, **Dictation** & **Shadowing**.
- **Reading:** **Draggable Glass Bottom Sheet** — bài đọc full màn hình phía trên, bảng câu hỏi kéo lên/xuống bằng ngón cái ở dưới. Highlight 3 màu, ghi chú lề, tra từ điển 1 chạm lưu vào **FSRS**, tự cuộn tới `evidence_quote`.
- **Writing (Task 1 & 2):** Gõ trực tiếp bằng **Paragraph Builder** + đếm từ real-time + bàn phím Bluetooth, hoặc **chụp ảnh bài viết tay (CameraX + ML Kit OCR)**.
- **Speaking (Part 1, 2, 3):** Cue Card + đồng hồ chuẩn bị/nói + ghi âm độ trễ thấp tích hợp **VAD** + giọng giám khảo neural.
- **Smart Error Log:** Tự động phân loại lỗi sai và bơm ngược vào hàng đợi ôn tập FSRS hằng ngày.

---

## 5. Cấu trúc Dữ liệu Cốt lõi (Rust SQLite Schema)

```text
UserProfile       { user_id, google_sub, current_band, target_band, effort_tier, streak_days, league_id }
ContentPack       { pack_id, stage, version, sha256, local_path, installed_at }
LearningPathNode  { node_id, stage, skill, lesson_type, status, unlock_condition }
PracticeItem      { item_id, pack_id, skill, accent, band_level, content_json, questions_json, evidence_json }
FsrsCard          { card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses }
MistakeLog        { log_id, item_id, skill, error_category, user_answer, correction, linked_fsrs_id }
LeaderboardEntry  { user_id, league_tier, weekly_verified_xp, anti_cheat_hash, updated_at }
```

---

## 6. Lộ trình Triển khai Chuẩn (Execution Roadmap — Chống Kẹt Build)

1. **Milestone 0 — Vertical Slice (Proof of Concept — Bắt buộc làm đầu tiên):**
   - Monorepo `android/` (Jetpack Compose) + `rust/ielts_core/` (`UniFFI` + `cargo-ndk`).
   - 1 màn hình duy nhất có **1 bề mặt Liquid Glass (AGSL + fallback)** và **1 nút gọi hàm Rust** trả về điểm làm tròn IELTS.
   - GitHub Actions build ra file `.apk` (`arm64-v8a`) đã ký.
   - *Definition of Done:* Cài được `.apk` trên máy Android thật, mở mượt 60–120fps, gọi Rust thành công không crash.
2. **Milestone 1 — App Shell, Design System, Auth, Content Pack & Auto-Updater**
3. **Milestone 2 — Flagship Skill: Reading + FSRS-5 + Smart Error Log + Print PDF**
4. **Milestone 3 — Listening Multi-Accent + Writing (Paragraph Builder & OCR)**
5. **Milestone 4 — Speaking VAD, Placement Test 0.0→8.0 & Online Leaderboard**

---

## 7. Cấu hình Tùy chọn Trước khi Chạy

- **Chế độ AI/TTS ưu tiên:** `[x] BYOK + Offline miễn phí` / `[ ] Managed Edge Proxy (trả phí theo lượt)`
- **Máy Android test chính của bạn:** `Redmi 25102RKBEC — Android 17 (API 37) / arm64-v8a / Adreno GPU (Tier 1 Full Liquid Glass)`
- **Kỹ năng đầu tiên sau Milestone 1:** `[x] Reading + FSRS + Xuất PDF` / `[ ] Listening` / `[ ] Writing`
