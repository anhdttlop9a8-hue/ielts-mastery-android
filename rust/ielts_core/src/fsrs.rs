//! FSRS-5 (Free Spaced Repetition Scheduler v5) implementation in pure Rust.
//! Ratings: 1 = Again, 2 = Hard, 3 = Good, 4 = Easy.

use crate::CoreError;

const W: [f64; 19] = [
    0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192, 1.01925,
    1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
];

const DESIRED_RETENTION: f64 = 0.90;
const DECAY: f64 = -0.5;
const FACTOR: f64 = 19.0 / 81.0;
const SECS_PER_DAY: i64 = 86_400;

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FsrsCardRecord {
    pub card_id: String,
    pub term_or_pattern: String,
    pub context_sentence: String,
    pub stability: f64,
    pub difficulty: f64,
    pub due_ts: i64,
    pub reps: i32,
    pub lapses: i32,
    pub is_due: bool,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FsrsReviewOutcome {
    pub card: FsrsCardRecord,
    pub next_interval_days: f64,
    pub retrievability_pct: i32,
}

fn clamp_difficulty(d: f64) -> f64 {
    d.clamp(1.0, 10.0)
}

fn init_stability(rating: i32) -> f64 {
    let idx = (rating - 1).clamp(0, 3) as usize;
    W[idx].max(0.1)
}

fn init_difficulty(rating: i32) -> f64 {
    let d = W[4] - ((rating as f64) - 1.0).mul_add(W[5], 0.0).exp() + 1.0;
    clamp_difficulty(d)
}

pub fn compute_retrievability(elapsed_days: f64, stability: f64) -> f64 {
    if stability <= 0.0 {
        return 0.0;
    }
    let t = elapsed_days.max(0.0);
    (1.0 + FACTOR * t / stability).powf(DECAY).clamp(0.0, 1.0)
}

fn next_interval_days(stability: f64) -> f64 {
    let raw = (stability / FACTOR) * (DESIRED_RETENTION.powf(1.0 / DECAY) - 1.0);
    raw.max(1.0).round()
}

pub fn schedule_fsrs5_review(
    mut card: FsrsCardRecord,
    rating: i32,
    now_ts: i64,
) -> Result<FsrsReviewOutcome, CoreError> {
    if !(1..=4).contains(&rating) {
        return Err(CoreError::InvalidBandScore {
            skill: "FSRS Rating".to_string(),
            value: rating as f64,
            reason: "Rating must be 1 (Again), 2 (Hard), 3 (Good), or 4 (Easy)".to_string(),
        });
    }

    let retrievability: f64;
    let interval_days: f64;

    if card.reps == 0 {
        card.stability = init_stability(rating);
        card.difficulty = init_difficulty(rating);
        card.reps = 1;
        if rating == 1 {
            card.lapses += 1;
            interval_days = 0.01; // ~15 minutes relearn
        } else {
            interval_days = next_interval_days(card.stability);
        }
        retrievability = 1.0;
    } else {
        let elapsed_days = ((now_ts - card.due_ts).max(0) as f64) / (SECS_PER_DAY as f64)
            + card.stability.max(0.5);
        retrievability = compute_retrievability(elapsed_days, card.stability);

        // Mean-reverting FSRS-5 difficulty update
        let d0_easy = init_difficulty(4);
        let delta_d = -W[6] * ((rating as f64) - 3.0);
        let next_d = card.difficulty + delta_d * ((10.0 - card.difficulty) / 9.0);
        card.difficulty = clamp_difficulty(W[7] * d0_easy + (1.0 - W[7]) * next_d);

        if rating == 1 {
            // Post-lapse forgetting stability
            let forget_s = W[11]
                * card.difficulty.powf(-W[12])
                * ((card.stability + 1.0).powf(W[13]) - 1.0)
                * (W[14] * (1.0 - retrievability)).exp();
            card.stability = forget_s.clamp(0.1, card.stability.max(0.1));
            card.lapses += 1;
            card.reps += 1;
            interval_days = 0.01; // ~15 min relearn
        } else {
            // Post-recall stability growth
            let hard_penalty = if rating == 2 { W[15] } else { 1.0 };
            let easy_bonus = if rating == 4 { W[16] } else { 1.0 };
            let growth = W[8].exp()
                * (11.0 - card.difficulty)
                * card.stability.powf(-W[9])
                * ((W[10] * (1.0 - retrievability)).exp() - 1.0)
                * hard_penalty
                * easy_bonus;
            card.stability = (card.stability * (1.0 + growth)).max(0.1);
            card.reps += 1;
            interval_days = next_interval_days(card.stability);
        }
    }

    let delta_secs = if rating == 1 {
        15 * 60
    } else {
        (interval_days * (SECS_PER_DAY as f64)).round() as i64
    };
    card.due_ts = now_ts + delta_secs;
    card.is_due = false;

    Ok(FsrsReviewOutcome {
        card,
        next_interval_days: if rating == 1 { 0.0 } else { interval_days },
        retrievability_pct: (retrievability * 100.0).round() as i32,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample_card() -> FsrsCardRecord {
        FsrsCardRecord {
            card_id: "c1".to_string(),
            term_or_pattern: "suppress".to_string(),
            context_sentence: "Planners tried to suppress traffic noise.".to_string(),
            stability: 1.0,
            difficulty: 5.0,
            due_ts: 1_000_000,
            reps: 0,
            lapses: 0,
            is_due: true,
        }
    }

    #[test]
    fn easy_schedules_longer_than_good_and_hard() {
        let now = 1_000_000;
        let hard = schedule_fsrs5_review(sample_card(), 2, now).unwrap();
        let good = schedule_fsrs5_review(sample_card(), 3, now).unwrap();
        let easy = schedule_fsrs5_review(sample_card(), 4, now).unwrap();
        assert!(hard.card.stability < good.card.stability);
        assert!(good.card.stability < easy.card.stability);
        assert!(easy.next_interval_days > good.next_interval_days);
    }

    #[test]
    fn again_increments_lapses_and_schedules_relearn() {
        let now = 1_000_000;
        let first = schedule_fsrs5_review(sample_card(), 3, now).unwrap();
        let later = now + 4 * SECS_PER_DAY;
        let lapsed = schedule_fsrs5_review(first.card, 1, later).unwrap();
        assert_eq!(lapsed.card.lapses, 1);
        assert_eq!(lapsed.next_interval_days, 0.0);
        assert_eq!(lapsed.card.due_ts, later + 15 * 60);
    }

    #[test]
    fn consecutive_good_reviews_grow_stability() {
        let mut cur = sample_card();
        let mut now = 1_000_000;
        let mut prev_s = 0.0;
        for _ in 0..4 {
            let out = schedule_fsrs5_review(cur, 3, now).unwrap();
            assert!(out.card.stability > prev_s);
            prev_s = out.card.stability;
            now = out.card.due_ts;
            cur = out.card;
        }
        assert!(prev_s > 15.0);
    }
}
