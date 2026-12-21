use std::fs;
use std::path::Path;
use std::time::{SystemTime, UNIX_EPOCH};

use rusqlite::{params, Connection, OptionalExtension};

use crate::pack::{
    validate_pack_payload, ContentPackPayload, InstalledPackRecord, PracticeItemSummary,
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
    pub mistake_log_count: i32,
}

fn now_unix_secs() -> i64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_secs() as i64)
        .unwrap_or(0)
}

fn map_db_err(err: rusqlite::Error) -> CoreError {
    CoreError::DatabaseError {
        message: err.to_string(),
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
            target_band REAL NOT NULL DEFAULT 7.5,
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

        CREATE TABLE IF NOT EXISTS leaderboard_entry (
            user_id TEXT PRIMARY KEY,
            league_tier TEXT NOT NULL,
            weekly_verified_xp INTEGER NOT NULL DEFAULT 0,
            anti_cheat_hash TEXT NOT NULL DEFAULT '',
            updated_at INTEGER NOT NULL
        );

        PRAGMA user_version = 1;
        "#,
    )
    .map_err(map_db_err)?;

    ensure_default_profile(conn)?;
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
            message: "google_sub cannot be empty".to_string(),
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
        message: format!("Cannot stat {}: {e}", path.display()),
    })?;
    let raw = fs::read_to_string(path).map_err(|e| CoreError::IoError {
        message: format!("Cannot read pack {}: {e}", path.display()),
    })?;
    let payload: ContentPackPayload =
        serde_json::from_str(&raw).map_err(|e| CoreError::InvalidJson {
            message: format!("Malformed Content Pack JSON: {e}"),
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
                message: e.to_string(),
            })?;
        let evidence: Vec<&str> = item
            .questions
            .iter()
            .map(|q| q.evidence_quote.as_str())
            .collect();
        let evidence_json = serde_json::to_string(&evidence).map_err(|e| CoreError::InvalidJson {
            message: e.to_string(),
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

pub fn query_dashboard_stats(conn: &Connection) -> Result<DashboardStats, CoreError> {
    let installed_pack_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM content_pack", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let practice_item_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM practice_item", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let fsrs_card_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM fsrs_card", [], |r| r.get(0))
        .map_err(map_db_err)?;
    let mistake_log_count: i32 = conn
        .query_row("SELECT COUNT(*) FROM mistake_log", [], |r| r.get(0))
        .map_err(map_db_err)?;

    Ok(DashboardStats {
        installed_pack_count,
        practice_item_count,
        fsrs_card_count,
        mistake_log_count,
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::updater::compute_file_sha256;

    #[test]
    fn sqlite_profile_and_pack_install_roundtrip() {
        let mut conn = Connection::open_in_memory().unwrap();
        init_database(&conn).unwrap();

        let guest = fetch_profile(&conn).unwrap();
        assert!(guest.is_guest);
        assert_eq!(guest.effort_tier, "Standard 1.5h");

        let linked = bind_google_account(&conn, "sub-123", "Anh", Some("anh@example.com")).unwrap();
        assert!(!linked.is_guest);
        assert_eq!(linked.display_name, "Anh");

        let updated = update_learning_goal(&conn, 5.5, 8.0, "Intense 3h+").unwrap();
        assert_eq!(updated.league_id, "intense-bronze");
        assert_eq!(updated.target_band, 8.0);

        let sample_path = Path::new(env!("CARGO_MANIFEST_DIR"))
            .join("../../content-packs/stage1-foundation-sample.pack");
        let digest = compute_file_sha256(&sample_path).unwrap();
        let installed =
            verify_and_install_pack_file(&mut conn, sample_path.to_str().unwrap(), &digest)
                .unwrap();
        assert_eq!(installed.pack_id, "stage1-foundation-sample");
        assert!(installed.item_count >= 1);
        assert!(installed.vocab_count >= 5);

        let stats = query_dashboard_stats(&conn).unwrap();
        assert_eq!(stats.installed_pack_count, 1);
        assert!(stats.fsrs_card_count >= 5);

        let items = query_practice_items(&conn).unwrap();
        assert_eq!(items.len() as i32, installed.item_count);
    }
}
