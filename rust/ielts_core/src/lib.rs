mod band;
mod db;
mod foundation;
mod fsrs;
mod leaderboard;
mod listening;
mod pack;
mod placement;
mod print_html;
mod reading;
mod speaking;
mod updater;
mod writing;

use std::sync::{Arc, Mutex};

use rusqlite::Connection;

pub use band::BandCalculationResult;
pub use db::{DashboardStats, UserProfileRecord};
pub use foundation::{
    BilingualReadingRecord, BilingualSentenceRecord, DailyStepRecord, FoundationSummaryRecord,
    GrammarExampleRecord, GrammarExerciseRecord, GrammarLessonRecord, GrammarMistakePair,
    IpaExampleWord, IpaSoundRecord, MinimalPairRecord, VocabTopicRecord, VocabWordRecord,
    WordLookupRecord,
};
pub use fsrs::{FsrsCardRecord, FsrsReviewOutcome};
pub use leaderboard::{LeaderboardRowRecord, SessionXpClaimResult};
pub use listening::{
    DictationGradeResult, ListeningQuestionRecord, ListeningSegmentRecord, ListeningSessionRecord,
};
pub use pack::{InstalledPackRecord, PackCatalogEntry, PracticeItemSummary};
pub use placement::{PlacementAnswerInput, PlacementQuestionRecord, PlacementResultRecord};
pub use reading::{
    MistakeLogRecord, ReadingAnswerInput, ReadingHighlightRecord, ReadingPassageDetail,
    ReadingQuestionGraded, ReadingQuestionRecord, ReadingSubmissionResult,
};
pub use speaking::{SpeakingCueCardRecord, VadAnalysisResult};
pub use updater::{ReleaseManifest, UpdateCheckResult};
pub use writing::{
    WritingBandUpgrade, WritingChartBar, WritingErrorSpan, WritingEvaluationResult,
    WritingPromptRecord,
};

uniffi::setup_scaffolding!();

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum CoreError {
    #[error("Invalid {skill} band score ({value}): {reason}")]
    InvalidBandScore {
        skill: String,
        value: f64,
        reason: String,
    },
    #[error("SQLite database error: {detail}")]
    DatabaseError { detail: String },
    #[error("File I/O error: {detail}")]
    IoError { detail: String },
    #[error("Invalid JSON payload: {detail}")]
    InvalidJson { detail: String },
    #[error("SHA-256 verification failed (expected {expected}, got {actual})")]
    ChecksumMismatch { expected: String, actual: String },
    #[error("Content Pack QA gate failed: {reason}")]
    ContentQaFailed { reason: String },
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CoreDiagnostics {
    pub crate_version: String,
    pub target_arch: String,
    pub target_os: String,
    pub rounding_rule: String,
}

#[derive(uniffi::Object)]
pub struct IeltsCoreEngine {
    conn: Mutex<Connection>,
}

#[uniffi::export]
impl IeltsCoreEngine {
    #[uniffi::constructor]
    pub fn open(db_path: String) -> Result<Arc<Self>, CoreError> {
        let conn = Connection::open(&db_path).map_err(|e| CoreError::DatabaseError {
            detail: format!("Cannot open SQLite at {db_path}: {e}"),
        })?;
        db::init_database(&conn)?;
        Ok(Arc::new(Self {
            conn: Mutex::new(conn),
        }))
    }

    pub fn get_profile(&self) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::fetch_profile(&guard)
    }

    pub fn link_google_account(
        &self,
        google_sub: String,
        display_name: String,
        email: Option<String>,
    ) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::bind_google_account(&guard, &google_sub, &display_name, email.as_deref())
    }

    pub fn sign_out_to_guest(&self) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::disconnect_google_account(&guard)
    }

    pub fn update_goal(
        &self,
        current_band: f64,
        target_band: f64,
        effort_tier: String,
    ) -> Result<UserProfileRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::update_learning_goal(&guard, current_band, target_band, &effort_tier)
    }

    pub fn verify_and_install_pack(
        &self,
        file_path: String,
        expected_sha256: String,
    ) -> Result<InstalledPackRecord, CoreError> {
        let mut guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::verify_and_install_pack_file(&mut guard, &file_path, &expected_sha256)
    }

    pub fn list_installed_packs(&self) -> Result<Vec<InstalledPackRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_installed_packs(&guard)
    }

    pub fn list_practice_items(&self) -> Result<Vec<PracticeItemSummary>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_practice_items(&guard)
    }

    pub fn get_dashboard_stats(&self) -> Result<DashboardStats, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_dashboard_stats(&guard)
    }

    pub fn get_reading_passage(&self, item_id: String) -> Result<ReadingPassageDetail, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::fetch_reading_passage_detail(&guard, &item_id)
    }

    pub fn submit_reading_answers(
        &self,
        item_id: String,
        answers: Vec<ReadingAnswerInput>,
    ) -> Result<ReadingSubmissionResult, CoreError> {
        let mut guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::submit_reading_attempt(&mut guard, &item_id, &answers)
    }

    pub fn save_reading_highlight(
        &self,
        item_id: String,
        start_utf16: i32,
        end_utf16: i32,
        color_key: String,
        note: String,
    ) -> Result<ReadingHighlightRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::save_highlight(&guard, &item_id, start_utf16, end_utf16, &color_key, &note)
    }

    pub fn list_reading_highlights(
        &self,
        item_id: String,
    ) -> Result<Vec<ReadingHighlightRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_highlights(&guard, &item_id)
    }

    pub fn delete_reading_highlight(&self, highlight_id: String) -> Result<(), CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::remove_highlight(&guard, &highlight_id)
    }

    pub fn add_vocab_to_fsrs(
        &self,
        term: String,
        context_sentence: String,
    ) -> Result<FsrsCardRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::add_custom_fsrs_card(&guard, &term, &context_sentence)
    }

    pub fn list_fsrs_cards(
        &self,
        only_due: bool,
        limit: i32,
    ) -> Result<Vec<FsrsCardRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_fsrs_cards(&guard, only_due, limit)
    }

    pub fn review_fsrs_card(
        &self,
        card_id: String,
        rating: i32,
    ) -> Result<FsrsReviewOutcome, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::apply_fsrs_review(&guard, &card_id, rating)
    }

    pub fn list_mistake_logs(&self, limit: i32) -> Result<Vec<MistakeLogRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_mistake_logs(&guard, limit)
    }

    pub fn export_reading_exam_html(
        &self,
        item_id: String,
        include_answer_key: bool,
    ) -> Result<String, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::build_reading_print_html(&guard, &item_id, include_answer_key)
    }

    pub fn submit_placement_test(
        &self,
        answers: Vec<PlacementAnswerInput>,
    ) -> Result<PlacementResultRecord, CoreError> {
        let mut guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::submit_placement_test(&mut guard, &answers)
    }

    pub fn record_verified_session_xp(
        &self,
        session_key: String,
        skill: String,
        duration_secs: i32,
        accuracy_pct: i32,
    ) -> Result<SessionXpClaimResult, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::record_verified_session_xp(&guard, &session_key, &skill, duration_secs, accuracy_pct)
    }

    pub fn list_leaderboard(&self) -> Result<Vec<LeaderboardRowRecord>, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_leaderboard(&guard)
    }

    pub fn complete_foundation_lesson(
        &self,
        lesson_id: String,
        category: String,
        score_pct: i32,
    ) -> Result<FoundationSummaryRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::mark_foundation_lesson_completed(&guard, &lesson_id, &category, score_pct)
    }

    pub fn get_foundation_summary(&self) -> Result<FoundationSummaryRecord, CoreError> {
        let guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::query_foundation_summary(&guard)
    }

    pub fn import_vocab_topic_to_fsrs(&self, topic_id: String) -> Result<i32, CoreError> {
        let mut guard = self.conn.lock().map_err(|_| CoreError::DatabaseError {
            detail: "SQLite mutex poisoned".to_string(),
        })?;
        db::import_vocab_topic_cards(&mut guard, &topic_id)
    }
}

#[uniffi::export]
pub fn calculate_overall_band(
    listening: f64,
    reading: f64,
    writing: f64,
    speaking: f64,
) -> Result<BandCalculationResult, CoreError> {
    band::compute_overall_band(listening, reading, writing, speaking)
}

#[uniffi::export]
pub fn core_diagnostics() -> CoreDiagnostics {
    CoreDiagnostics {
        crate_version: env!("CARGO_PKG_VERSION").to_string(),
        target_arch: std::env::consts::ARCH.to_string(),
        target_os: std::env::consts::OS.to_string(),
        rounding_rule: "Official IELTS half-band (.25 -> .5, .75 -> +1.0)".to_string(),
    }
}

#[uniffi::export]
pub fn check_update_manifest(
    latest_json: String,
    current_version_code: i32,
    device_sdk: i32,
) -> Result<UpdateCheckResult, CoreError> {
    updater::evaluate_update_manifest(&latest_json, current_version_code, device_sdk)
}

#[uniffi::export]
pub fn verify_file_sha256(file_path: String, expected_sha256: String) -> Result<String, CoreError> {
    updater::verify_file_digest(&file_path, &expected_sha256)
}

#[uniffi::export]
pub fn parse_pack_catalog(catalog_json: String) -> Result<Vec<PackCatalogEntry>, CoreError> {
    pack::parse_catalog_json(&catalog_json)
}

#[uniffi::export]
pub fn list_listening_sessions() -> Vec<ListeningSessionRecord> {
    listening::builtin_listening_sessions()
}

#[uniffi::export]
pub fn grade_dictation_segment(expected_text: String, user_text: String) -> DictationGradeResult {
    listening::grade_dictation(&expected_text, &user_text)
}

#[uniffi::export]
pub fn list_writing_prompts() -> Vec<WritingPromptRecord> {
    writing::builtin_writing_prompts()
}

#[uniffi::export]
pub fn evaluate_writing_offline(
    essay_text: String,
    task_type: String,
    min_words: i32,
) -> WritingEvaluationResult {
    writing::evaluate_writing_offline(&essay_text, &task_type, min_words)
}

#[uniffi::export]
pub fn parse_writing_ai_response(
    raw_json: String,
    essay_text: String,
    min_words: i32,
) -> Result<WritingEvaluationResult, CoreError> {
    writing::parse_writing_ai_json(&raw_json, &essay_text, min_words)
}

#[uniffi::export]
pub fn list_speaking_topics() -> Vec<SpeakingCueCardRecord> {
    speaking::builtin_speaking_topics()
}

#[uniffi::export]
pub fn analyze_speaking_pcm16(pcm_bytes: Vec<u8>, sample_rate_hz: i32) -> VadAnalysisResult {
    speaking::analyze_speaking_pcm16(&pcm_bytes, sample_rate_hz)
}

#[uniffi::export]
pub fn list_placement_questions() -> Vec<PlacementQuestionRecord> {
    placement::builtin_placement_questions()
}

#[uniffi::export]
pub fn list_ipa_sounds() -> Vec<IpaSoundRecord> {
    foundation::builtin_ipa_sounds()
}

#[uniffi::export]
pub fn list_minimal_pairs() -> Vec<MinimalPairRecord> {
    foundation::builtin_minimal_pairs()
}

#[uniffi::export]
pub fn list_grammar_lessons() -> Vec<GrammarLessonRecord> {
    foundation::builtin_grammar_lessons()
}

#[uniffi::export]
pub fn list_vocab_topics() -> Vec<VocabTopicRecord> {
    foundation::builtin_vocab_topics()
}

#[uniffi::export]
pub fn list_bilingual_readings() -> Vec<BilingualReadingRecord> {
    foundation::builtin_bilingual_readings()
}

#[uniffi::export]
pub fn lookup_english_word(word: String) -> Option<WordLookupRecord> {
    foundation::lookup_english_word(&word)
}

#[uniffi::export]
pub fn list_beginner_daily_plan() -> Vec<DailyStepRecord> {
    foundation::builtin_beginner_daily_plan()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn diagnostics_report_version_and_target() {
        let diag = core_diagnostics();
        assert_eq!(diag.crate_version, "2.0.0");
        assert!(!diag.target_arch.is_empty());
        assert!(!diag.target_os.is_empty());
    }
}
