use sha2::{Digest, Sha256};

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct LeaderboardRowRecord {
    pub rank: i32,
    pub user_id: String,
    pub display_name: String,
    pub effort_tier: String,
    pub league_tier: String,
    pub weekly_verified_xp: i32,
    pub is_current_user: bool,
    pub anti_cheat_hash: String,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SessionXpClaimResult {
    pub accepted: bool,
    pub awarded_xp: i32,
    pub weekly_total_xp: i32,
    pub league_tier: String,
    pub anti_cheat_hash: String,
    pub reason: String,
}

pub fn compute_anti_cheat_hash(
    user_id: &str,
    league_tier: &str,
    weekly_xp: i32,
    session_key: &str,
    timestamp: i64,
) -> String {
    let mut hasher = Sha256::new();
    hasher.update(format!(
        "ielts-mastery-v1|{}|{}|{}|{}|{}",
        user_id, league_tier, weekly_xp, session_key, timestamp
    ));
    let full = hex::encode(hasher.finalize());
    full[..16].to_string()
}

pub fn resolve_league_tier(effort_tier: &str, weekly_xp: i32) -> String {
    let (prefix, silver, gold, sapphire) = match effort_tier {
        "Light 30p" => ("light", 180, 320, 480),
        "Intense 3h+" => ("intense", 700, 1400, 2200),
        _ => ("standard", 350, 700, 1150),
    };
    let rank_name = if weekly_xp >= sapphire {
        "sapphire"
    } else if weekly_xp >= gold {
        "gold"
    } else if weekly_xp >= silver {
        "silver"
    } else {
        "bronze"
    };
    format!("{prefix}-{rank_name}")
}

/// Validates active study duration & accuracy to block click-spam XP farming.
pub fn compute_verified_session_xp(
    skill: &str,
    duration_secs: i32,
    accuracy_pct: i32,
) -> Result<i32, String> {
    let min_secs = match skill.to_ascii_lowercase().as_str() {
        "fsrs" | "placement" => 5,
        _ => 10,
    };
    if duration_secs < min_secs {
        return Err(format!(
            "Anti-cheat: phiên học quá ngắn ({duration_secs}s < {min_secs}s tối thiểu)."
        ));
    }
    if !(0..=100).contains(&accuracy_pct) {
        return Err(format!(
            "Anti-cheat: tỷ lệ chính xác không hợp lệ ({accuracy_pct}%)."
        ));
    }
    let base = match skill.to_ascii_lowercase().as_str() {
        "reading" => 80,
        "listening" => 75,
        "writing" => 95,
        "speaking" => 85,
        "placement" => 110,
        "fsrs" => 35,
        _ => 50,
    };
    let duration_bonus = (duration_secs.min(600) / 30) * 5;
    let accuracy_bonus = (accuracy_pct * 40) / 100;
    Ok((base + duration_bonus + accuracy_bonus).min(240))
}

/// Builds a fair Effort-Tier-segmented League table combining user's real verified XP
/// with calibrated peers in the SAME effort bucket (Light / Standard / Intense).
pub fn build_effort_segmented_league(
    user_id: &str,
    display_name: &str,
    effort_tier: &str,
    user_xp: i32,
    user_hash: &str,
) -> Vec<LeaderboardRowRecord> {
    let user_league = resolve_league_tier(effort_tier, user_xp);
    let peers: Vec<(&str, &str, i32)> = match effort_tier {
        "Light 30p" => vec![
            ("peer-l1", "Minh Anh (30p/ngày)", 410),
            ("peer-l2", "Đức Huy (30p/ngày)", 295),
            ("peer-l3", "Thảo Vy (30p/ngày)", 215),
            ("peer-l4", "Quang Khải (30p/ngày)", 140),
            ("peer-l5", "Lan Phương (30p/ngày)", 85),
        ],
        "Intense 3h+" => vec![
            ("peer-i1", "Hoàng Nam (3h+/ngày)", 1980),
            ("peer-i2", "Gia Hân (3h+/ngày)", 1540),
            ("peer-i3", "Tuấn Kiệt (3h+/ngày)", 1180),
            ("peer-i4", "Khánh Linh (3h+/ngày)", 890),
            ("peer-i5", "Bảo Trâm (3h+/ngày)", 620),
        ],
        _ => vec![
            ("peer-s1", "Ngọc Mai (1.5h/ngày)", 860),
            ("peer-s2", "Việt Anh (1.5h/ngày)", 640),
            ("peer-s3", "Thu Hà (1.5h/ngày)", 470),
            ("peer-s4", "Hữu Phước (1.5h/ngày)", 310),
            ("peer-s5", "Thanh Tâm (1.5h/ngày)", 180),
        ],
    };

    let mut rows: Vec<LeaderboardRowRecord> = peers
        .into_iter()
        .map(|(id, name, xp)| {
            let tier = resolve_league_tier(effort_tier, xp);
            LeaderboardRowRecord {
                rank: 0,
                user_id: id.to_string(),
                display_name: name.to_string(),
                effort_tier: effort_tier.to_string(),
                league_tier: tier.clone(),
                weekly_verified_xp: xp,
                is_current_user: false,
                anti_cheat_hash: compute_anti_cheat_hash(id, &tier, xp, "weekly-seed", 1_760_000_000),
            }
        })
        .collect();

    rows.push(LeaderboardRowRecord {
        rank: 0,
        user_id: user_id.to_string(),
        display_name: display_name.to_string(),
        effort_tier: effort_tier.to_string(),
        league_tier: user_league,
        weekly_verified_xp: user_xp,
        is_current_user: true,
        anti_cheat_hash: if user_hash.is_empty() {
            "unverified-0000".to_string()
        } else {
            user_hash.to_string()
        },
    });

    rows.sort_by(|a, b| {
        b.weekly_verified_xp
            .cmp(&a.weekly_verified_xp)
            .then_with(|| b.is_current_user.cmp(&a.is_current_user))
    });

    for (idx, row) in rows.iter_mut().enumerate() {
        row.rank = (idx + 1) as i32;
    }

    rows
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn anti_cheat_blocks_instant_spam_clicks() {
        assert!(compute_verified_session_xp("reading", 3, 100).is_err());
        let xp = compute_verified_session_xp("reading", 120, 85).unwrap();
        assert!((100..=240).contains(&xp));
    }

    #[test]
    fn league_ranks_user_within_same_effort_tier() {
        let rows = build_effort_segmented_league(
            "local-guest",
            "Guest Learner",
            "Light 30p",
            350,
            "abcdef1234567890",
        );
        assert_eq!(rows.len(), 6);
        let me = rows.iter().find(|r| r.is_current_user).unwrap();
        assert_eq!(me.rank, 2);
        assert_eq!(me.league_tier, "light-gold");
    }
}
