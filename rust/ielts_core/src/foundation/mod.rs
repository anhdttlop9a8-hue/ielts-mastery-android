pub mod bilingual_reading;
pub mod daily_plan;
pub mod dictionary;
pub mod grammar;
pub mod ipa;
pub mod vocab;

pub use bilingual_reading::{
    builtin_bilingual_readings, BilingualReadingRecord, BilingualSentenceRecord,
};
pub use daily_plan::{builtin_beginner_daily_plan, DailyStepRecord};
pub use dictionary::{lookup_english_word, WordLookupRecord};
pub use grammar::{
    builtin_grammar_lessons, GrammarExampleRecord, GrammarExerciseRecord, GrammarLessonRecord,
    GrammarMistakePair,
};
pub use ipa::{
    builtin_ipa_sounds, builtin_minimal_pairs, IpaExampleWord, IpaSoundRecord, MinimalPairRecord,
};
pub use vocab::{builtin_vocab_topics, VocabTopicRecord, VocabWordRecord};

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FoundationSummaryRecord {
    pub ipa_mastered_count: i32,
    pub ipa_total_count: i32,
    pub minimal_pair_completed: bool,
    pub grammar_completed_count: i32,
    pub grammar_total_count: i32,
    pub vocab_completed_count: i32,
    pub vocab_total_count: i32,
    pub overall_progress_pct: i32,
    pub completed_lesson_ids: Vec<String>,
}
