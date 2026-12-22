use std::collections::HashMap;
use std::fs;
use std::path::Path;
use std::time::{SystemTime, UNIX_EPOCH};

use rusqlite::{params, Connection, OptionalExtension};

use crate::foundation::{
    builtin_grammar_lessons, builtin_ipa_sounds, builtin_vocab_topics, FoundationSummaryRecord,
};
use crate::fsrs::{schedule_fsrs5_review, FsrsCardRecord, FsrsReviewOutcome};
use crate::leaderboard::{
    build_effort_segmented_league, compute_anti_cheat_hash, compute_verified_session_xp,
    resolve_league_tier, LeaderboardRowRecord, SessionXpClaimResult,
};
use crate::pack::{
    validate_pack_payload, ContentPackPayload, InstalledPackRecord, PackReadingQuestion,
    PracticeItemSummary,
};
use crate::placement::{evaluate_placement, PlacementAnswerInput, PlacementResultRecord};
use crate::print_html::render_reading_exam_html;
use crate::reading::{
    build_question_record, estimate_reading_band, grade_single_question, MistakeLogRecord,
    ReadingAnswerInput, ReadingHighlightRecord, ReadingPassageDetail, ReadingSubmissionResult,
};
use crate::updater::verify_file_digest;
use crate::CoreError;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct UserProfileRecord {
    pub user_id: String,
    pub google_sub: Option<String>,
    pub display_name: String,
    pub email: Option<String>,
    pub current_band: f64,
    pub target_band: f64,
    pub effort_tier: String,
    pub streak_days: i32,
    pub league_id: String,
    pub is_guest: bool,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct DashboardStats {
    pub installed_pack_count: i32,
    pub practice_item_count: i32,
    pub fsrs_card_count: i32,
    pub due_fsrs_count: i32,
    pub mistake_log_count: i32,
}

pub fn now_unix_secs() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs() as i64)
        .unwrap_or(0)
}

fn map_db_err(err: rusqlite::Error) -> CoreError {
    CoreError::DatabaseError {
        detail: err.to_string(),
    }
}

pub fn init_database(conn: &Connection) -> Result<(), CoreError> {
    conn.execute_batch(
        r#"
        PRAGMA journal_mode = WAL;
        PRAGMA foreign_keys = ON;

        CREATE TABLE IF NOT EXISTS user_profile (
            user_id TEXT PRIMARY KEY,
            google_sub TEXT,
            display_name TEXT NOT NULL DEFAULT 'Guest Learner',
            email TEXT,
            current_band REAL NOT NULL DEFAULT 4.0,
            target_band REAL NOT NULL DEFAULT 8.0,
            effort_tier TEXT NOT NULL DEFAULT 'Standard 1.5h',
            streak_days INTEGER NOT NULL DEFAULT 1,
            league_id TEXT NOT NULL DEFAULT 'standard-bronze'
        );

        CREATE TABLE IF NOT EXISTS content_pack (
            pack_id TEXT PRIMARY KEY,
            stage INTEGER NOT NULL,
            version TEXT NOT NULL,
            title TEXT NOT NULL,
            description TEXT NOT NULL,
            sha256 TEXT NOT NULL,
            size_bytes INTEGER NOT NULL,
            item_count INTEGER NOT NULL DEFAULT 0,
            vocab_count INTEGER NOT NULL DEFAULT 0,
            local_path TEXT NOT NULL,
            installed_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS learning_path_node (
            node_id TEXT PRIMARY KEY,
            stage INTEGER NOT NULL,
            skill TEXT NOT NULL,
            lesson_type TEXT NOT NULL,
            status TEXT NOT NULL DEFAULT 'locked',
            unlock_condition TEXT NOT NULL DEFAULT ''
        );

        CREATE TABLE IF NOT EXISTS practice_item (
            item_id TEXT PRIMARY KEY,
            pack_id TEXT NOT NULL,
            skill TEXT NOT NULL,
            accent TEXT NOT NULL,
            band_level REAL NOT NULL,
            title TEXT NOT NULL,
            content_json TEXT NOT NULL,
            questions_json TEXT NOT NULL,
            evidence_json TEXT NOT NULL,
            FOREIGN KEY(pack_id) REFERENCES content_pack(pack_id) ON DELETE CASCADE
        );

        CREATE TABLE IF NOT EXISTS fsrs_card (
            card_id TEXT PRIMARY KEY,
            term_or_pattern TEXT NOT NULL,
            context_sentence TEXT NOT NULL,
            stability REAL NOT NULL DEFAULT 1.0,
            difficulty REAL NOT NULL DEFAULT 5.0,
            due_ts INTEGER NOT NULL,
            reps INTEGER NOT NULL DEFAULT 0,
            lapses INTEGER NOT NULL DEFAULT 0
        );

        CREATE TABLE IF NOT EXISTS mistake_log (
            log_id TEXT PRIMARY KEY,
            item_id TEXT NOT NULL,
            skill TEXT NOT NULL,
            error_category TEXT NOT NULL,
            user_answer TEXT NOT NULL,
            correction TEXT NOT NULL,
            linked_fsrs_id TEXT
        );

        CREATE TABLE IF NOT EXISTS reading_highlight (
            highlight_id TEXT PRIMARY KEY,
            item_id TEXT NOT NULL,
            start_utf16 INTEGER NOT NULL,
            end_utf16 INTEGER NOT NULL,
            color_key TEXT NOT NULL,
            note TEXT NOT NULL DEFAULT '',
            created_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS leaderboard_entry (
            user_id TEXT PRIMARY KEY,
            league_tier TEXT NOT NULL,
            weekly_verified_xp INTEGER NOT NULL DEFAULT 0,
            anti_cheat_hash TEXT NOT NULL DEFAULT '',
            updated_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS verified_xp_event (
            session_key TEXT PRIMARY KEY,
            skill TEXT NOT NULL,
            duration_secs INTEGER NOT NULL,
            accuracy_pct INTEGER NOT NULL,
            awarded_xp INTEGER NOT NULL,
            created_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS foundation_progress (
            lesson_id TEXT PRIMARY KEY,
            category TEXT NOT NULL,
            score_pct INTEGER NOT NULL DEFAULT 100,
            completed_at INTEGER NOT NULL
        );

        PRAGMA user_version = 4;
        "#,
    )
    .map_err(map_db_err)?;

    ensure_default_profile(conn)?;
    ensure_default_roadmap_nodes(conn)?;
    Ok(())
}

fn ensure_default_roadmap_nodes(conn: &Connection) -> Result<(), CoreError> {
    let count: i32 = conn
        .query_row("SELECT COUNT(*) FROM learning_path_node", [], |r| r.get(0))
        .map_err(map_db_err)?;
    if count == 0 {
        let stages = [
            ("stage-1", 1, "all", "foundation", "unlocked", "Band 0.0+"),
            ("stage-2", 2, "all", "pre-ielts", "locked", "Band 4.0+"),
            ("stage-3", 3, "all", "intermediate", "locked", "Band 5.5+"),
            ("stage-4", 4, "all", "advanced", "locked", "Band 6.5+"),
            ("stage-5", 5, "all", "mastery", "locked", "Band 7.5+"),
        ];
        for (id, stage, skill, ltype, status, cond) in stages {
            conn.execute(
                "INSERT OR IGNORE INTO learning_path_node (node_id, stage, skill, lesson_type, status, unlock_condition)
                 VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
                params![id, stage, skill, ltype, status, cond],
            )
            .map_err(map_db_err)?;
        }
    }
    Ok(())
}

fn ensure_default_profile(conn: &Connection) -> Result<(), CoreError> {
    let exists: Option<String> = conn
        .query_row("SELECT user_id FROM user_profile LIMIT 1", [], |row| {
            row.get(0)
        })
        .optional()
        .map_err(map_db_err)?;

    if exists.is_none() {
        conn.execute(
            "INSERT INTO user_profile (user_id, google_sub, display_name, email, current_band, target_band, effort_tier, streak_days, league_id)
             VALUES ('local-guest', NULL, 'Guest Learner', NULL, 4.0, 8.0, 'Standard 1.5h', 1, 'standard-bronze')",
            [],
        )
        .map_err(map_db_err)?;
    }
    Ok(())
}

pub fn fetch_profile(conn: &Connection) -> Result<UserProfileRecord, CoreError> {
    ensure_default_profile(conn)?;
    conn.query_row(
        "SELECT user_id, google_sub, display_name, email, current_band, target_band, effort_tier, streak_days, league_id
         FROM user_profile LIMIT 1",
        [],
        |row| {
            let google_sub: Option<String> = row.get(1)?;
            Ok(UserProfileRecord {
                user_id: row.get(0)?,
                google_sub: google_sub.clone(),
                display_name: row.get(2)?,
                email: row.get(3)?,
                current_band: row.get(4)?,
                target_band: row.get(5)?,
                effort_tier: row.get(6)?,
                streak_days: row.get(7)?,
                league_id: row.get(8)?,
                is_guest: google_sub.is_none(),
            })
        },
    )
    .map_err(map_db_err)
}

pub fn bind_google_account(
    conn: &Connection,
    google_sub: &str,
    display_name: &str,
    email: Option<&str>,
) -> Result<UserProfileRecord, CoreError> {
    if google_sub.trim().is_empty() {
        return Err(CoreError::DatabaseError {
            detail: "google_sub cannot be empty".to_string(),
        });
    }
    ensure_default_profile(conn)?;
    let name = if display_name.trim().is_empty() {
        "IELTS Learner"
    } else {
        display_name.trim()
    };
    conn.execute(
        "UPDATE user_profile SET google_sub = ?1, display_name = ?2, email = ?3",
        params![google_sub.trim(), name, email],
    )
    .map_err(map_db_err)?;
    fetch_profile(conn)
}

pub fn disconnect_google_account(conn: &Connection) -> Result<UserProfileRecord, CoreError> {
    ensure_default_profile(conn)?;
    conn.execute(
        "UPDATE user_profile SET google_sub = NULL, display_name = 'Guest Learner', email = NULL",
        [],
    )
    .map_err(map_db_err)?;
    fetch_profile(conn)
}

pub fn update_learning_goal(
    conn: &Connection,
    current_band: f64,
    target_band: f64,
    effort_tier: &str,
) -> Result<UserProfileRecord, CoreError> {
    if !(0.0..=9.0).contains(&current_band) || !(0.0..=9.0).contains(&target_band) {
        return Err(CoreError::InvalidBandScore {
            skill: "Goal".to_string(),
            value: target_band,
            reason: "Current and target band must be between 0.0 and 9.0".to_string(),
        });
    }
    let league_id = match effort_tier {
        "Light 30p" => "light-bronze",
        "Intense 3h+" => "intense-bronze",
        _ => "standard-bronze",
    };
    ensure_default_profile(conn)?;
    conn.execute(
        "UPDATE user_profile SET current_band = ?1, target_band = ?2, effort_tier = ?3, league_id = ?4",
        params![current_band, target_band, effort_tier, league_id],
    )
    .map_err(map_db_err)?;
    fetch_profile(conn)
}

pub fn verify_and_install_pack_file(
    conn: &mut Connection,
    file_path: &str,
    expected_sha256: &str,
) -> Result<InstalledPackRecord, CoreError> {
    let verified_sha = verify_file_digest(file_path, expected_sha256)?;
    let path = Path::new(file_path);
    let metadata = fs::metadata(path).map_err(|e| CoreError::IoError {
        detail: format!("Cannot stat {}: {e}", path.display()),
    })?;
    let raw = fs::read_to_string(path).map_err(|e| CoreError::IoError {
        detail: format!("Cannot read pack {}: {e}", path.display()),
    })?;
    let payload: ContentPackPayload =
        serde_json::from_str(&raw).map_err(|e| CoreError::InvalidJson {
            detail: format!("Malformed Content Pack JSON: {e}"),
        })?;

    validate_pack_payload(&payload)?;

    let now = now_unix_secs();
    let item_count = payload.items.len() as i32;
    let vocab_count = payload.vocab_seeds.len() as i32;
    let size_bytes = metadata.len() as i64;

    let tx = conn.transaction().map_err(map_db_err)?;
    tx.execute(
        "INSERT INTO content_pack
            (pack_id, stage, version, title, description, sha256, size_bytes, item_count, vocab_count, local_path, installed_at)
         VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11)
         ON CONFLICT(pack_id) DO UPDATE SET
            stage = excluded.stage,
            version = excluded.version,
            title = excluded.title,
            description = excluded.description,
            sha256 = excluded.sha256,
            size_bytes = excluded.size_bytes,
            item_count = excluded.item_count,
            vocab_count = excluded.vocab_count,
            local_path = excluded.local_path,
            installed_at = excluded.installed_at",
        params![
            payload.pack_id,
            payload.stage,
            payload.version,
            payload.title,
            payload.description,
            verified_sha,
            size_bytes,
            item_count,
            vocab_count,
            file_path,
            now
        ],
    )
    .map_err(map_db_err)?;

    tx.execute(
        "DELETE FROM practice_item WHERE pack_id = ?1",
        params![payload.pack_id],
    )
    .map_err(map_db_err)?;

    for item in &payload.items {
        let questions_json =
            serde_json::to_string(&item.questions).map_err(|e| CoreError::InvalidJson {
                detail: e.to_string(),
            })?;
        let evidence: Vec<&str> = item
            .questions
            .iter()
            .map(|q| q.evidence_quote.as_str())
            .collect();
        let evidence_json = serde_json::to_string(&evidence).map_err(|e| CoreError::InvalidJson {
            detail: e.to_string(),
        })?;
        tx.execute(
            "INSERT INTO practice_item
                (item_id, pack_id, skill, accent, band_level, title, content_json, questions_json, evidence_json)
             VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9)",
            params![
                item.item_id,
                payload.pack_id,
                item.skill,
                item.accent,
                item.band_level,
                item.title,
                item.passage_text,
                questions_json,
                evidence_json
            ],
        )
        .map_err(map_db_err)?;
    }

    for seed in &payload.vocab_seeds {
        let card_id = format!("seed:{}:{}", payload.pack_id, seed.term.to_ascii_lowercase());
        let label = format!("{} [{}] — {}", seed.term, seed.ipa, seed.meaning_vi);
        tx.execute(
            "INSERT OR IGNORE INTO fsrs_card
                (card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses)
             VALUES (?1, ?2, ?3, 1.0, 5.0, ?4, 0, 0)",
            params![card_id, label, seed.context_sentence, now],
        )
        .map_err(map_db_err)?;
    }

    tx.commit().map_err(map_db_err)?;

    Ok(InstalledPackRecord {
        pack_id: payload.pack_id,
        stage: payload.stage,
        version: payload.version,
        title: payload.title,
        description: payload.description,
        sha256: verified_sha,
        size_bytes,
        item_count,
        vocab_count,
        local_path: file_path.to_string(),
        installed_at: now,
    })
}

pub fn query_installed_packs(conn: &Connection) -> Result<Vec<InstalledPackRecord>, CoreError> {
    let mut stmt = conn
        .prepare(
            "SELECT pack_id, stage, version, title, description, sha256, size_bytes, item_count, vocab_count, local_path, installed_at
             FROM content_pack ORDER BY stage ASC, pack_id ASC",
        )
        .map_err(map_db_err)?;

    let rows = stmt
        .query_map([], |row| {
            Ok(InstalledPackRecord {
                pack_id: row.get(0)?,
                stage: row.get(1)?,
                version: row.get(2)?,
                title: row.get(3)?,
                description: row.get(4)?,
                sha256: row.get(5)?,
                size_bytes: row.get(6)?,
                item_count: row.get(7)?,
                vocab_count: row.get(8)?,
                local_path: row.get(9)?,
                installed_at: row.get(10)?,
            })
        })
        .map_err(map_db_err)?;

    let mut out = Vec::new();
    for item in rows {
        out.push(item.map_err(map_db_err)?);
    }
    Ok(out)
}

pub fn query_practice_items(conn: &Connection) -> Result<Vec<PracticeItemSummary>, CoreError> {
    let mut stmt = conn
        .prepare(
            "SELECT item_id, pack_id, skill, accent, band_level, title, questions_json
             FROM practice_item ORDER BY band_level ASC, item_id ASC",
        )
        .map_err(map_db_err)?;

    let rows = stmt
        .query_map([], |row| {
            let q_json: String = row.get(6)?;
            let q_count = serde_json::from_str::<Vec<serde_json::Value>>(&q_json)
                .map(|v| v.len() as i32)
                .unwrap_or(0);
            Ok(PracticeItemSummary {
                item_id: row.get(0)?,
                pack_id: row.get(1)?,
                skill: row.get(2)?,
                accent: row.get(3)?,
                band_level: row.get(4)?,
                title: row.get(5)?,
                question_count: q_count,
            })
        })
        .map_err(map_db_err)?;

    let mut out = Vec::new();
    for item in rows {
        out.push(item.map_err(map_db_err)?);
    }
    Ok(out)
}

pub fn fetch_reading_passage_detail(
    conn: &Connection,
    item_id: &str,
) -> Result<ReadingPassageDetail, CoreError> {
    let (pack_id, title, band_level, passage_text, questions_json): (
        String,
        String,
        f64,
        String,
        String,
    ) = conn
        .query_row(
            "SELECT pack_id, title, band_level, content_json, questions_json
             FROM practice_item WHERE item_id = ?1",
            params![item_id],
            |row| {
                Ok((
                    row.get(0)?,
                    row.get(1)?,
                    row.get(2)?,
                    row.get(3)?,
                    row.get(4)?,
                ))
            },
        )
        .map_err(map_db_err)?;

    let raw_questions: Vec<PackReadingQuestion> =
        serde_json::from_str(&questions_json).map_err(|e| CoreError::InvalidJson {
            detail: format!("Malformed questions_json for {item_id}: {e}"),
        })?;
    let questions = raw_questions
        .iter()
        .map(|q| build_question_record(&passage_text, q))
        .collect();
    let word_count = passage_text.split_whitespace().count() as i32;

    Ok(ReadingPassageDetail {
        item_id: item_id.to_string(),
        pack_id,
        title,
        band_level,
        passage_text,
        word_count,
        questions,
    })
}

pub fn submit_reading_attempt(
    conn: &mut Connection,
    item_id: &str,
    answers: &[ReadingAnswerInput],
) -> Result<ReadingSubmissionResult, CoreError> {
    let (passage_text, questions_json): (String, String) = conn
        .query_row(
            "SELECT content_json, questions_json FROM practice_item WHERE item_id = ?1",
            params![item_id],
            |row| Ok((row.get(0)?, row.get(1)?)),
        )
        .map_err(map_db_err)?;

    let raw_questions: Vec<PackReadingQuestion> =
        serde_json::from_str(&questions_json).map_err(|e| CoreError::InvalidJson {
            detail: format!("Malformed questions_json: {e}"),
        })?;

    let answer_map: HashMap<&str, &str> = answers
        .iter()
        .map(|a| (a.question_id.as_str(), a.user_answer.as_str()))
        .collect();

    let mut graded = Vec::with_capacity(raw_questions.len());
    let mut correct_count = 0i32;
    let mut logged_mistakes = 0i32;
    let now = now_unix_secs();

    let tx = conn.transaction().map_err(map_db_err)?;
    for q in &raw_questions {
        let user_raw = answer_map.get(q.question_id.as_str()).copied().unwrap_or("");
        let res = grade_single_question(&passage_text, q, user_raw);
        if res.is_correct {
            correct_count += 1;
        } else {
            // Smart Error Log: automatically inject missed Reading item into FSRS review queue
            let fsrs_id = format!("err:{}:{}", item_id, q.question_id);
            let card_term = format!(
                "[Reading {}] {} → {}",
                q.question_type,
                if res.user_answer.is_empty() {
                    "(trống)"
                } else {
                    res.user_answer.as_str()
                },
                res.correct_answer
            );
            let card_ctx = if res.logic_proof.is_empty() {
                format!("Evidence: \"{}\"", res.evidence_quote)
            } else {
                format!("Evidence: \"{}\" · {}", res.evidence_quote, res.logic_proof)
            };

            tx.execute(
                "INSERT INTO fsrs_card
                    (card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses)
                 VALUES (?1, ?2, ?3, 0.4, 6.5, ?4, 0, 1)
                 ON CONFLICT(card_id) DO UPDATE SET
                    term_or_pattern = excluded.term_or_pattern,
                    context_sentence = excluded.context_sentence,
                    due_ts = excluded.due_ts,
                    lapses = fsrs_card.lapses + 1",
                params![fsrs_id, card_term, card_ctx, now],
            )
            .map_err(map_db_err)?;

            let log_id = format!("log:{}:{}:{}", item_id, q.question_id, now);
            tx.execute(
                "INSERT OR REPLACE INTO mistake_log
                    (log_id, item_id, skill, error_category, user_answer, correction, linked_fsrs_id)
                 VALUES (?1, ?2, 'reading', ?3, ?4, ?5, ?6)",
                params![
                    log_id,
                    item_id,
                    res.error_category,
                    if res.user_answer.is_empty() {
                        "(bỏ trống)"
                    } else {
                        res.user_answer.as_str()
                    },
                    res.correct_answer,
                    fsrs_id
                ],
            )
            .map_err(map_db_err)?;
            logged_mistakes += 1;
        }
        graded.push(res);
    }
    tx.commit().map_err(map_db_err)?;

    let total_count = graded.len() as i32;
    let estimated_band = estimate_reading_band(correct_count, total_count);

    Ok(ReadingSubmissionResult {
        item_id: item_id.to_string(),
        correct_count,
        total_count,
        estimated_band,
        results: graded,
        logged_mistakes_count: logged_mistakes,
    })
}

pub fn save_highlight(
    conn: &Connection,
    item_id: &str,
    start_utf16: i32,
    end_utf16: i32,
    color_key: &str,
    note: &str,
) -> Result<ReadingHighlightRecord, CoreError> {
    let now = now_unix_secs();
    let s = start_utf16.min(end_utf16).max(0);
    let e = start_utf16.max(end_utf16);
    let highlight_id = format!("hl:{item_id}:{s}:{e}");
    conn.execute(
        "INSERT OR REPLACE INTO reading_highlight
            (highlight_id, item_id, start_utf16, end_utf16, color_key, note, created_at)
         VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
        params![highlight_id, item_id, s, e, color_key, note, now],
    )
    .map_err(map_db_err)?;

    Ok(ReadingHighlightRecord {
        highlight_id,
        item_id: item_id.to_string(),
        start_utf16: s,
        end_utf16: e,
        color_key: color_key.to_string(),
        note: note.to_string(),
    })
}

pub fn query_highlights(
    conn: &Connection,
    item_id: &str,
) -> Result<Vec<ReadingHighlightRecord>, CoreError> {
    let mut stmt = conn
        .prepare(
            "SELECT highlight_id, item_id, start_utf16, end_utf16, color_key, note
             FROM reading_highlight WHERE item_id = ?1 ORDER BY start_utf16 ASC",
        )
        .map_err(map_db_err)?;

    let rows = stmt
        .query_map(params![item_id], |row| {
            Ok(ReadingHighlightRecord {
                highlight_id: row.get(0)?,
                item_id: row.get(1)?,
                start_utf16: row.get(2)?,
                end_utf16: row.get(3)?,
                color_key: row.get(4)?,
                note: row.get(5)?,
            })
        })
        .map_err(map_db_err)?;

    let mut out = Vec::new();
    for r in rows {
        out.push(r.map_err(map_db_err)?);
    }
    Ok(out)
}

pub fn remove_highlight(conn: &Connection, highlight_id: &str) -> Result<(), CoreError> {
    conn.execute(
        "DELETE FROM reading_highlight WHERE highlight_id = ?1",
        params![highlight_id],
    )
    .map_err(map_db_err)?;
    Ok(())
}

pub fn add_custom_fsrs_card(
    conn: &Connection,
    term: &str,
    context_sentence: &str,
) -> Result<FsrsCardRecord, CoreError> {
    let clean_term = term.trim();
    if clean_term.is_empty() {
        return Err(CoreError::DatabaseError {
            detail: "Vocab term cannot be empty".to_string(),
        });
    }
    let now = now_unix_secs();
    let card_id = format!("vocab:{}", clean_term.to_ascii_lowercase());
    conn.execute(
        "INSERT INTO fsrs_card
            (card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses)
         VALUES (?1, ?2, ?3, 1.0, 5.0, ?4, 0, 0)
         ON CONFLICT(card_id) DO UPDATE SET
            context_sentence = excluded.context_sentence,
            due_ts = MIN(fsrs_card.due_ts, excluded.due_ts)",
        params![card_id, clean_term, context_sentence.trim(), now],
    )
    .map_err(map_db_err)?;

    conn.query_row(
        "SELECT card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses
         FROM fsrs_card WHERE card_id = ?1",
        params![card_id],
        |row| {
            let due_ts: i64 = row.get(5)?;
            Ok(FsrsCardRecord {
                card_id: row.get(0)?,
                term_or_pattern: row.get(1)?,
                context_sentence: row.get(2)?,
                stability: row.get(3)?,
                difficulty: row.get(4)?,
                due_ts,
                reps: row.get(6)?,
                lapses: row.get(7)?,
                is_due: due_ts <= now,
            })
        },
    )
    .map_err(map_db_err)
}

pub fn query_fsrs_cards(
    conn: &Connection,
    only_due: bool,
    limit: i32,
) -> Result<Vec<FsrsCardRecord>, CoreError> {
    let now = now_unix_secs();
    let sql = if only_due {
        "SELECT card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses
         FROM fsrs_card WHERE due_ts <= ?1 ORDER BY due_ts ASC LIMIT ?2"
    } else {
        "SELECT card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses
         FROM fsrs_card ORDER BY due_ts ASC LIMIT ?2"
    };
    let mut stmt = conn.prepare(sql).map_err(map_db_err)?;
    let rows = stmt
        .query_map(params![now, limit.max(1)], |row| {
            let due_ts: i64 = row.get(5)?;
            Ok(FsrsCardRecord {
                card_id: row.get(0)?,
                term_or_pattern: row.get(1)?,
                context_sentence: row.get(2)?,
                stability: row.get(3)?,
                difficulty: row.get(4)?,
                due_ts,
                reps: row.get(6)?,
                lapses: row.get(7)?,
                is_due: due_ts <= now,
            })
        })
        .map_err(map_db_err)?;

    let mut out = Vec::new();
    for r in rows {
        out.push(r.map_err(map_db_err)?);
    }
    Ok(out)
}

pub fn apply_fsrs_review(
    conn: &Connection,
    card_id: &str,
    rating: i32,
) -> Result<FsrsReviewOutcome, CoreError> {
    let now = now_unix_secs();
    let card = conn
        .query_row(
            "SELECT card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses
             FROM fsrs_card WHERE card_id = ?1",
            params![card_id],
            |row| {
                let due_ts: i64 = row.get(5)?;
                Ok(FsrsCardRecord {
                    card_id: row.get(0)?,
                    term_or_pattern: row.get(1)?,
                    context_sentence: row.get(2)?,
                    stability: row.get(3)?,
                    difficulty: row.get(4)?,
                    due_ts,
                    reps: row.get(6)?,
                    lapses: row.get(7)?,
                    is_due: due_ts <= now,
                })
            },
        )
        .map_err(map_db_err)?;

    let outcome = schedule_fsrs5_review(card, rating, now)?;
    conn.execute(
        "UPDATE fsrs_card
         SET stability = ?1, difficulty = ?2, due_ts = ?3, reps = ?4, lapses = ?5
         WHERE card_id = ?6",
        params![
            outcome.card.stability,
            outcome.card.difficulty,
            outcome.card.due_ts,
            outcome.card.reps,
            outcome.card.lapses,
            outcome.card.card_id
        ],
    )
    .map_err(map_db_err)?;

    Ok(outcome)
}

pub fn query_mistake_logs(
    conn: &Connection,
    limit: i32,
) -> Result<Vec<MistakeLogRecord>, CoreError> {
    let mut stmt = conn
        .prepare(
            "SELECT log_id, item_id, skill, error_category, user_answer, correction, linked_fsrs_id
             FROM mistake_log ORDER BY rowid DESC LIMIT ?1",
        )
        .map_err(map_db_err)?;

    let rows = stmt
        .query_map(params![limit.max(1)], |row| {
            Ok(MistakeLogRecord {
                log_id: row.get(0)?,
                item_id: row.get(1)?,
                skill: row.get(2)?,
                error_category: row.get(3)?,
                user_answer: row.get(4)?,
                correction: row.get(5)?,
                linked_fsrs_id: row.get(6)?,
            })
        })
        .map_err(map_db_err)?;

    let mut out = Vec::new();
    for r in rows {
        out.push(r.map_err(map_db_err)?);
    }
    Ok(out)
}

pub fn build_reading_print_html(
    conn: &Connection,
    item_id: &str,
    include_answer_key: bool,
) -> Result<String, CoreError> {
    let detail = fetch_reading_passage_detail(conn, item_id)?;
    Ok(render_reading_exam_html(&detail, include_answer_key))
}

pub fn query_dashboard_stats(conn: &Connection) -> Result<DashboardStats, CoreError> {
    let now = now_unix_secs();
    let installed_pack_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM content_pack", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let practice_item_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM practice_item", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let fsrs_card_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM fsrs_card", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let due_fsrs_count: i32 = conn
        .query_row(
            "SELECT COUNT(*) FROM fsrs_card WHERE due_ts <= ?1",
            params![now],
            |r| r.get(0),
        )
        .map_err(map_db_err)?;
    let mistake_log_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM mistake_log", [], |r| r.get(0))
        .map_err(map_db_err)?;

    Ok(DashboardStats {
        installed_pack_count,
        practice_item_count,
        fsrs_card_count,
        due_fsrs_count,
        mistake_log_count,
    })
}

pub fn submit_placement_test(
    conn: &mut Connection,
    answers: &[PlacementAnswerInput],
) -> Result<PlacementResultRecord, CoreError> {
    let result = evaluate_placement(answers);
    ensure_default_profile(conn)?;
    ensure_default_roadmap_nodes(conn)?;

    let tx = conn.transaction().map_err(map_db_err)?;
    tx.execute(
        "UPDATE user_profile SET current_band = ?1",
        params![result.diagnosed_band],
    )
    .map_err(map_db_err)?;

    tx.execute(
        "UPDATE learning_path_node
         SET status = CASE WHEN stage <= ?1 THEN 'unlocked' ELSE 'locked' END",
        params![result.recommended_stage],
    )
    .map_err(map_db_err)?;
    tx.commit().map_err(map_db_err)?;

    let accuracy_pct = if result.total_count > 0 {
        (result.correct_count * 100) / result.total_count
    } else {
        0
    };
    let session_key = format!("placement:{}", now_unix_secs() / 60);
    let _ = record_verified_session_xp(conn, &session_key, "placement", 30, accuracy_pct);

    Ok(result)
}

pub fn record_verified_session_xp(
    conn: &Connection,
    session_key: &str,
    skill: &str,
    duration_secs: i32,
    accuracy_pct: i32,
) -> Result<SessionXpClaimResult, CoreError> {
    let profile = fetch_profile(conn)?;
    let (existing_xp, existing_hash): (i32, String) = conn
        .query_row(
            "SELECT weekly_verified_xp, anti_cheat_hash FROM leaderboard_entry WHERE user_id = ?1",
            params![profile.user_id],
            |r| Ok((r.get(0)?, r.get(1)?)),
        )
        .optional()
        .map_err(map_db_err)?
        .unwrap_or((0, String::new()));

    let current_league = resolve_league_tier(&profile.effort_tier, existing_xp);

    // Block replay spam with identical session_key
    let already_claimed: Option<i32> = conn
        .query_row(
            "SELECT awarded_xp FROM verified_xp_event WHERE session_key = ?1",
            params![session_key],
            |r| r.get(0),
        )
        .optional()
        .map_err(map_db_err)?;

    if already_claimed.is_some() {
        return Ok(SessionXpClaimResult {
            accepted: false,
            awarded_xp: 0,
            weekly_total_xp: existing_xp,
            league_tier: current_league,
            anti_cheat_hash: existing_hash,
            reason: "Anti-cheat: phiên học này đã được cộng XP (chặn spam nộp lại).".to_string(),
        });
    }

    let awarded = match compute_verified_session_xp(skill, duration_secs, accuracy_pct) {
        Ok(xp) => xp,
        Err(reason) => {
            return Ok(SessionXpClaimResult {
                accepted: false,
                awarded_xp: 0,
                weekly_total_xp: existing_xp,
                league_tier: current_league,
                anti_cheat_hash: existing_hash,
                reason,
            });
        }
    };

    let now = now_unix_secs();
    let new_total = existing_xp + awarded;
    let new_league = resolve_league_tier(&profile.effort_tier, new_total);
    let hash = compute_anti_cheat_hash(&profile.user_id, &new_league, new_total, session_key, now);

    conn.execute(
        "INSERT INTO verified_xp_event (session_key, skill, duration_secs, accuracy_pct, awarded_xp, created_at)
         VALUES (?1, ?2, ?3, ?4, ?5, ?6)",
        params![session_key, skill, duration_secs, accuracy_pct, awarded, now],
    )
    .map_err(map_db_err)?;

    conn.execute(
        "INSERT INTO leaderboard_entry (user_id, league_tier, weekly_verified_xp, anti_cheat_hash, updated_at)
         VALUES (?1, ?2, ?3, ?4, ?5)
         ON CONFLICT(user_id) DO UPDATE SET
            league_tier = excluded.league_tier,
            weekly_verified_xp = excluded.weekly_verified_xp,
            anti_cheat_hash = excluded.anti_cheat_hash,
            updated_at = excluded.updated_at",
        params![profile.user_id, new_league, new_total, hash, now],
    )
    .map_err(map_db_err)?;

    conn.execute(
        "UPDATE user_profile SET league_id = ?1 WHERE user_id = ?2",
        params![new_league, profile.user_id],
    )
    .map_err(map_db_err)?;

    Ok(SessionXpClaimResult {
        accepted: true,
        awarded_xp: awarded,
        weekly_total_xp: new_total,
        league_tier: new_league,
        anti_cheat_hash: hash,
        reason: format!("+{awarded} Verified XP ({skill})"),
    })
}

pub fn query_leaderboard(conn: &Connection) -> Result<Vec<LeaderboardRowRecord>, CoreError> {
    let profile = fetch_profile(conn)?;
    let (user_xp, user_hash): (i32, String) = conn
        .query_row(
            "SELECT weekly_verified_xp, anti_cheat_hash FROM leaderboard_entry WHERE user_id = ?1",
            params![profile.user_id],
            |r| Ok((r.get(0)?, r.get(1)?)),
        )
        .optional()
        .map_err(map_db_err)?
        .unwrap_or((0, String::new()));

    Ok(build_effort_segmented_league(
        &profile.user_id,
        &profile.display_name,
        &profile.effort_tier,
        user_xp,
        &user_hash,
    ))
}

pub fn mark_foundation_lesson_completed(
    conn: &Connection,
    lesson_id: &str,
    category: &str,
    score_pct: i32,
) -> Result<FoundationSummaryRecord, CoreError> {
    let clean_id = lesson_id.trim();
    if clean_id.is_empty() {
        return Err(CoreError::DatabaseError {
            detail: "lesson_id cannot be empty".to_string(),
        });
    }
    let now = now_unix_secs();
    let clamped_score = score_pct.clamp(0, 100);
    conn.execute(
        "INSERT INTO foundation_progress (lesson_id, category, score_pct, completed_at)
         VALUES (?1, ?2, ?3, ?4)
         ON CONFLICT(lesson_id) DO UPDATE SET
            score_pct = MAX(foundation_progress.score_pct, excluded.score_pct),
            completed_at = excluded.completed_at",
        params![clean_id, category.trim(), clamped_score, now],
    )
    .map_err(map_db_err)?;

    // Award verified XP for grammar, vocab, or minimal pair completion
    if category == "grammar" || category == "vocab" || category == "minimal_pair" {
        let session_key = format!("foundation:{clean_id}");
        let _ = record_verified_session_xp(conn, &session_key, "fsrs", 60, clamped_score);
    }

    query_foundation_summary(conn)
}

pub fn query_foundation_summary(conn: &Connection) -> Result<FoundationSummaryRecord, CoreError> {
    let mut stmt = conn
        .prepare("SELECT lesson_id, category FROM foundation_progress")
        .map_err(map_db_err)?;

    let rows = stmt
        .query_map([], |row| {
            Ok((row.get::<_, String>(0)?, row.get::<_, String>(1)?))
        })
        .map_err(map_db_err)?;

    let mut completed_ids = Vec::new();
    let mut ipa_mastered = 0i32;
    let mut minimal_pair_done = false;
    let mut grammar_done = 0i32;
    let mut vocab_done = 0i32;

    for row in rows {
        let (id, cat) = row.map_err(map_db_err)?;
        match cat.as_str() {
            "ipa" => ipa_mastered += 1,
            "minimal_pair" => minimal_pair_done = true,
            "grammar" => grammar_done += 1,
            "vocab" => vocab_done += 1,
            _ => {}
        }
        completed_ids.push(id);
    }

    let ipa_total = builtin_ipa_sounds().len() as i32;
    let grammar_total = builtin_grammar_lessons().len() as i32;
    let vocab_total = builtin_vocab_topics().len() as i32;

    // Weighted overall Foundation progress (IPA 25%, Minimal Pairs 10%, Grammar 30%, Vocab 35%)
    let ipa_pct = (ipa_mastered.min(ipa_total) as f64 / ipa_total.max(1) as f64) * 25.0;
    let mp_pct = if minimal_pair_done { 10.0 } else { 0.0 };
    let gram_pct = (grammar_done.min(grammar_total) as f64 / grammar_total.max(1) as f64) * 30.0;
    let vocab_pct = (vocab_done.min(vocab_total) as f64 / vocab_total.max(1) as f64) * 35.0;
    let overall = (ipa_pct + mp_pct + gram_pct + vocab_pct).round() as i32;

    Ok(FoundationSummaryRecord {
        ipa_mastered_count: ipa_mastered,
        ipa_total_count: ipa_total,
        minimal_pair_completed: minimal_pair_done,
        grammar_completed_count: grammar_done,
        grammar_total_count: grammar_total,
        vocab_completed_count: vocab_done,
        vocab_total_count: vocab_total,
        overall_progress_pct: overall.clamp(0, 100),
        completed_lesson_ids: completed_ids,
    })
}

pub fn import_vocab_topic_cards(conn: &mut Connection, topic_id: &str) -> Result<i32, CoreError> {
    let topics = builtin_vocab_topics();
    let topic = topics
        .into_iter()
        .find(|t| t.topic_id == topic_id)
        .ok_or_else(|| CoreError::DatabaseError {
            detail: format!("Unknown vocab topic: {topic_id}"),
        })?;

    let now = now_unix_secs();
    let tx = conn.transaction().map_err(map_db_err)?;
    let mut inserted = 0i32;

    for w in &topic.words {
        let card_id = format!("ngsl:{}:{}", topic.topic_id, w.word.to_ascii_lowercase());
        let term_label = format!("{} [{}] ({}) — {}", w.word, w.ipa, w.part_of_speech, w.meaning_vi);
        let ctx = format!("{} ({})", w.example_en, w.example_vi);
        let changed = tx
            .execute(
                "INSERT OR IGNORE INTO fsrs_card
                    (card_id, term_or_pattern, context_sentence, stability, difficulty, due_ts, reps, lapses)
                 VALUES (?1, ?2, ?3, 1.0, 5.0, ?4, 0, 0)",
                params![card_id, term_label, ctx, now],
            )
            .map_err(map_db_err)?;
        if changed > 0 {
            inserted += 1;
        }
    }
    tx.commit().map_err(map_db_err)?;

    Ok(inserted)
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::updater::compute_file_sha256;

    #[test]
    fn reading_submit_pumps_error_log_and_fsrs_review_updates_due() {
        let mut conn = Connection::open_in_memory().unwrap();
        init_database(&conn).unwrap();

        let sample_path = Path::new(env!("CARGO_MANIFEST_DIR"))
            .join("../../content-packs/stage1-foundation-sample.pack");
        let digest = compute_file_sha256(&sample_path).unwrap();
        verify_and_install_pack_file(&mut conn, sample_path.to_str().unwrap(), &digest).unwrap();

        let detail = fetch_reading_passage_detail(&conn, "s1-read-acoustic-01").unwrap();
        assert_eq!(detail.questions.len(), 4);
        assert!(detail.questions[0].evidence_end_utf16 > detail.questions[0].evidence_start_utf16);

        // Submit 1 right + 3 wrong/unanswered
        let sub = submit_reading_attempt(
            &mut conn,
            "s1-read-acoustic-01",
            &[
                ReadingAnswerInput {
                    question_id: "q1".to_string(),
                    user_answer: "FALSE".to_string(),
                },
                ReadingAnswerInput {
                    question_id: "q2".to_string(),
                    user_answer: "FALSE".to_string(), // Wrong -> triggers Smart Error Log + FSRS
                },
            ],
        )
        .unwrap();
        assert_eq!(sub.correct_count, 1);
        assert_eq!(sub.logged_mistakes_count, 3);

        let mistakes = query_mistake_logs(&conn, 10).unwrap();
        assert_eq!(mistakes.len(), 3);

        let due = query_fsrs_cards(&conn, true, 20).unwrap();
        assert!(!due.is_empty());

        let reviewed = apply_fsrs_review(&conn, &due[0].card_id, 3).unwrap();
        assert!(reviewed.next_interval_days >= 1.0);

        // Highlights persistence
        let hl = save_highlight(&conn, "s1-read-acoustic-01", 10, 40, "yellow", "Key claim").unwrap();
        assert_eq!(query_highlights(&conn, "s1-read-acoustic-01").unwrap().len(), 1);
        remove_highlight(&conn, &hl.highlight_id).unwrap();
        assert_eq!(query_highlights(&conn, "s1-read-acoustic-01").unwrap().len(), 0);

        // Print HTML generation
        let html = build_reading_print_html(&conn, "s1-read-acoustic-01", true).unwrap();
        assert!(html.contains("Urban Acoustic Landscapes"));
        assert!(html.contains("@page"));

        // Placement test updates profile & unlocks stages
        let qs = crate::placement::builtin_placement_questions();
        let answers: Vec<PlacementAnswerInput> = qs
            .iter()
            .map(|q| PlacementAnswerInput {
                question_id: q.question_id.clone(),
                selected_index: q.correct_index,
            })
            .collect();
        let pt = submit_placement_test(&mut conn, &answers).unwrap();
        assert_eq!(pt.diagnosed_band, 8.0);
        assert_eq!(fetch_profile(&conn).unwrap().current_band, 8.0);

        // Anti-cheat XP & leaderboard
        let claim = record_verified_session_xp(&conn, "read-sess-1", "reading", 90, 88).unwrap();
        assert!(claim.accepted);
        assert!(claim.awarded_xp >= 100);
        let dup = record_verified_session_xp(&conn, "read-sess-1", "reading", 90, 88).unwrap();
        assert!(!dup.accepted);
        let board = query_leaderboard(&conn).unwrap();
        assert_eq!(board.len(), 6);
        assert!(board.iter().any(|r| r.is_current_user && r.weekly_verified_xp >= claim.awarded_xp));

        // Foundation progress & NGSL FSRS import
        let f1 = mark_foundation_lesson_completed(&conn, "ipa-i-long", "ipa", 100).unwrap();
        assert_eq!(f1.ipa_mastered_count, 1);
        let f2 = mark_foundation_lesson_completed(&conn, "gram-01-tobe", "grammar", 100).unwrap();
        assert_eq!(f2.grammar_completed_count, 1);
        let imported = import_vocab_topic_cards(&mut conn, "vocab-01-greetings").unwrap();
        assert_eq!(imported, 13);
        let imported_again = import_vocab_topic_cards(&mut conn, "vocab-01-greetings").unwrap();
        assert_eq!(imported_again, 0);
    }
}
