use serde::{Deserialize, Serialize};

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct SpeakingCueCardRecord {
    pub topic_id: String,
    pub part: String,
    pub title: String,
    pub band_target: f64,
    pub examiner_accent: String,
    pub prompt_text: String,
    pub bullet_points: Vec<String>,
    pub prep_seconds: i32,
    pub speak_seconds: i32,
    pub model_keywords: Vec<String>,
    pub follow_up_questions: Vec<String>,
}

#[derive(Debug, Clone, PartialEq, Serialize, Deserialize, uniffi::Record)]
pub struct VadAnalysisResult {
    pub total_duration_secs: f64,
    pub speech_duration_secs: f64,
    pub silence_duration_secs: f64,
    pub speech_ratio_pct: i32,
    pub long_pause_count: i32,
    pub longest_pause_ms: i32,
    pub peak_rms_db: f64,
    pub fluency_band_estimate: f64,
    pub feedback: String,
}

pub fn builtin_speaking_topics() -> Vec<SpeakingCueCardRecord> {
    vec![
        SpeakingCueCardRecord {
            topic_id: "spk-p1-study-routine".to_string(),
            part: "PART_1".to_string(),
            title: "Part 1 · Work, Study & Daily Concentration".to_string(),
            band_target: 6.5,
            examiner_accent: "en-GB".to_string(),
            prompt_text: "Good morning. Let's talk about your daily routine and how you stay focused when working or studying.".to_string(),
            bullet_points: vec![
                "Do you prefer studying or working in the morning or late at night? Why?".to_string(),
                "What kind of environment helps you concentrate most effectively?".to_string(),
                "Have your daily habits changed much compared to two years ago?".to_string(),
                "How do you usually unwind after a mentally demanding day?".to_string(),
            ],
            prep_seconds: 10,
            speak_seconds: 45,
            model_keywords: vec![
                "peak cognitive hours".to_string(),
                "minimize digital distractions".to_string(),
                "structured schedule".to_string(),
                "decompress after work".to_string(),
            ],
            follow_up_questions: vec![
                "Trả lời tự nhiên 2–4 câu cho mỗi ý, tránh học thuộc lòng máy móc.".to_string(),
                "Dùng thì quá khứ/hiện tại hoàn thành khi so sánh thói quen 2 năm trước.".to_string(),
            ],
        },
        SpeakingCueCardRecord {
            topic_id: "spk-p2-green-innovation".to_string(),
            part: "PART_2".to_string(),
            title: "Part 2 · Cue Card: Urban Environmental Innovation".to_string(),
            band_target: 7.5,
            examiner_accent: "en-AU".to_string(),
            prompt_text: "Describe an environmentally friendly innovation or public project that you have seen or read about in a city.".to_string(),
            bullet_points: vec![
                "What the innovation or project is and where it operates".to_string(),
                "How it works to reduce pollution or save energy".to_string(),
                "How local residents initially reacted to this change".to_string(),
                "And explain whether you think other cities should adopt a similar model".to_string(),
            ],
            prep_seconds: 60,
            speak_seconds: 120,
            model_keywords: vec![
                "urban heat island".to_string(),
                "carbon footprint".to_string(),
                "scalable blueprint".to_string(),
                "initial scepticism".to_string(),
                "long-term viability".to_string(),
            ],
            follow_up_questions: vec![
                "Dành đủ 60 giây ghi chú 4 ý cốt lõi, sau đó nói liên tục gần trọn 2 phút.".to_string(),
                "Dùng signpost mượt: Turning to how it works..., Looking ahead...".to_string(),
            ],
        },
        SpeakingCueCardRecord {
            topic_id: "spk-p3-urban-policy".to_string(),
            part: "PART_3".to_string(),
            title: "Part 3 · Abstract Discussion: Sustainability & Policy".to_string(),
            band_target: 8.0,
            examiner_accent: "en-US".to_string(),
            prompt_text: "We've been talking about an environmental project. Now let's consider broader questions about government policy and individual responsibility.".to_string(),
            bullet_points: vec![
                "Should governments subsidize green technology or tax high-emission industries more heavily?".to_string(),
                "Why do citizens often support environmental goals in theory yet hesitate to change daily habits?".to_string(),
                "How might artificial intelligence reshape urban planning over the next two decades?".to_string(),
            ],
            prep_seconds: 15,
            speak_seconds: 90,
            model_keywords: vec![
                "incentive structure".to_string(),
                "behavioral inertia".to_string(),
                "regulatory framework".to_string(),
                "disproportionate burden".to_string(),
                "equitable transition".to_string(),
            ],
            follow_up_questions: vec![
                "Phân tích hai chiều (nuanced hedging): While taxation can deter..., subsidies may...".to_string(),
                "Đưa ví dụ thực tế cấp xã hội thay vì chỉ kể trải nghiệm cá nhân.".to_string(),
            ],
        },
    ]
}

fn round_half_band(raw: f64) -> f64 {
    let clamped = raw.clamp(3.0, 8.5);
    (clamped * 2.0).round() / 2.0
}

/// Real frame-level RMS Voice Activity Detection (VAD) on 16-bit little-endian mono PCM audio.
/// Detects speech ratio, mid-speech hesitation pauses (> 800ms), longest pause, and Fluency estimate.
pub fn analyze_speaking_pcm16(pcm_bytes: &[u8], sample_rate_hz: i32) -> VadAnalysisResult {
    let sr = sample_rate_hz.clamp(8000, 48000) as usize;
    let total_samples = pcm_bytes.len() / 2;
    if total_samples == 0 {
        return VadAnalysisResult {
            total_duration_secs: 0.0,
            speech_duration_secs: 0.0,
            silence_duration_secs: 0.0,
            speech_ratio_pct: 0,
            long_pause_count: 0,
            longest_pause_ms: 0,
            peak_rms_db: -96.0,
            fluency_band_estimate: 0.0,
            feedback: "Chưa có dữ liệu âm thanh PCM. Hãy bấm Ghi âm và nói rõ vào micro.".to_string(),
        };
    }

    let frame_ms = 20usize;
    let frame_samples = ((sr * frame_ms) / 1000).max(160);
    let mut frame_rms: Vec<f64> = Vec::with_capacity(total_samples / frame_samples + 1);
    let mut peak_rms = 0.0f64;

    let mut idx = 0usize;
    while idx + frame_samples <= total_samples {
        let mut sum_sq = 0.0f64;
        for s in 0..frame_samples {
            let byte_pos = (idx + s) * 2;
            let sample = i16::from_le_bytes([pcm_bytes[byte_pos], pcm_bytes[byte_pos + 1]]);
            let norm = (sample as f64) / 32768.0;
            sum_sq += norm * norm;
        }
        let rms = (sum_sq / frame_samples as f64).sqrt();
        if rms > peak_rms {
            peak_rms = rms;
        }
        frame_rms.push(rms);
        idx += frame_samples;
    }

    if frame_rms.is_empty() {
        return VadAnalysisResult {
            total_duration_secs: (total_samples as f64) / (sr as f64),
            speech_duration_secs: 0.0,
            silence_duration_secs: (total_samples as f64) / (sr as f64),
            speech_ratio_pct: 0,
            long_pause_count: 0,
            longest_pause_ms: 0,
            peak_rms_db: -96.0,
            fluency_band_estimate: 0.0,
            feedback: "Đoạn ghi âm quá ngắn (< 20ms). Hãy nói ít nhất 5 giây để Rust VAD đo độ trôi chảy.".to_string(),
        };
    }

    // Adaptive noise floor from 15th percentile frame RMS
    let mut sorted_rms = frame_rms.clone();
    sorted_rms.sort_by(|a, b| a.partial_cmp(b).unwrap_or(std::cmp::Ordering::Equal));
    let p15 = sorted_rms[(sorted_rms.len() * 15) / 100];
    let noise_floor = p15.clamp(0.004, 0.035);
    let speech_threshold = (noise_floor * 2.4).max(0.014);

    let is_speech: Vec<bool> = frame_rms.iter().map(|&r| r >= speech_threshold).collect();
    let speech_frames = is_speech.iter().filter(|&&v| v).count();
    let total_frames = is_speech.len();
    let silence_frames = total_frames.saturating_sub(speech_frames);

    // Measure mid-speech hesitation pauses (strictly between first and last speech frame)
    let first_speech = is_speech.iter().position(|&v| v);
    let last_speech = is_speech.iter().rposition(|&v| v);
    let mut long_pause_count = 0i32;
    let mut longest_pause_frames = 0usize;

    if let (Some(start), Some(end)) = (first_speech, last_speech) {
        let mut run = 0usize;
        for &sp in &is_speech[start..=end] {
            if !sp {
                run += 1;
            } else {
                if run > longest_pause_frames {
                    longest_pause_frames = run;
                }
                // > 800ms hesitation pause => >= 40 frames of 20ms
                if run >= 40 {
                    long_pause_count += 1;
                }
                run = 0;
            }
        }
    }

    let total_duration_secs = (total_frames * frame_ms) as f64 / 1000.0;
    let speech_duration_secs = (speech_frames * frame_ms) as f64 / 1000.0;
    let silence_duration_secs = (silence_frames * frame_ms) as f64 / 1000.0;
    let speech_ratio_pct = ((speech_frames * 100) as f64 / total_frames as f64).round() as i32;
    let longest_pause_ms = (longest_pause_frames * frame_ms) as i32;
    let peak_rms_db = if peak_rms > 1e-6 {
        (20.0 * peak_rms.log10()).clamp(-96.0, 0.0)
    } else {
        -96.0
    };

    // Transparent heuristic Fluency & Coherence estimate (clearly labeled as VAD timing metric)
    let (fluency_band_estimate, feedback) = if speech_duration_secs < 1.5 {
        (
            3.5,
            "Micro thu được rất ít tiếng nói (< 1.5 giây). Hãy kiểm tra micro và nói trọn câu dài hơn để đánh giá Fluency.".to_string(),
        )
    } else {
        let pauses_per_min = (long_pause_count as f64) * (60.0 / total_duration_secs.max(20.0));
        let mut est = 5.5f64;
        if speech_ratio_pct >= 62 && speech_duration_secs >= 20.0 {
            est += 1.5;
        } else if speech_ratio_pct >= 50 && speech_duration_secs >= 3.0 {
            est += 1.0;
        } else if speech_ratio_pct < 35 {
            est -= 1.0;
        }
        if pauses_per_min <= 1.5 && longest_pause_ms < 1200 {
            est += 1.0;
        } else if pauses_per_min > 4.5 || longest_pause_ms > 2400 {
            est -= 1.0;
        } else if long_pause_count > 0 {
            est -= 0.5;
        }
        let rounded = round_half_band(est);
        let msg = if long_pause_count == 0 && speech_ratio_pct >= 60 {
            format!(
                "Nhịp nói rất mạch lạc ({}% thời lượng phát âm, không có khoảng ngập ngừng > 0.8s). Tiếp tục giữ tốc độ tự nhiên và mở rộng từ vựng học thuật.",
                speech_ratio_pct
            )
        } else if long_pause_count > 0 {
            format!(
                "Phát hiện {} khoảng ngập ngừng > 0.8s (dài nhất {} ms). Mẹo Band 7.5+: dùng cụm nối tự nhiên ('That being said...', 'What strikes me most is...') thay vì im lặng tìm từ.",
                long_pause_count, longest_pause_ms
            )
        } else {
            format!(
                "Tỷ lệ nói đạt {}% trong {:.1} giây. Hãy luyện kéo dài câu trả lời (45–120 giây) để cải thiện sức bền Speaking.",
                speech_ratio_pct, total_duration_secs
            )
        };
        (rounded, msg)
    };

    VadAnalysisResult {
        total_duration_secs,
        speech_duration_secs,
        silence_duration_secs,
        speech_ratio_pct,
        long_pause_count,
        longest_pause_ms,
        peak_rms_db,
        fluency_band_estimate,
        feedback,
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::f64::consts::PI;

    fn synth_pcm(sample_rate: i32, segments: &[(bool, usize)]) -> Vec<u8> {
        let mut out = Vec::new();
        let mut sample_idx = 0usize;
        for &(is_tone, ms) in segments {
            let count = (sample_rate as usize * ms) / 1000;
            for _ in 0..count {
                let sample: i16 = if is_tone {
                    let t = sample_idx as f64 / sample_rate as f64;
                    ((2.0 * PI * 320.0 * t).sin() * 14000.0) as i16
                } else {
                    0
                };
                out.extend_from_slice(&sample.to_le_bytes());
                sample_idx += 1;
            }
        }
        out
    }

    #[test]
    fn vad_detects_speech_ratio_and_long_hesitation_pause() {
        // 2s speech -> 1.2s hesitation pause -> 2s speech
        let pcm = synth_pcm(16000, &[(true, 2000), (false, 1200), (true, 2000)]);
        let res = analyze_speaking_pcm16(&pcm, 16000);
        assert!(res.total_duration_secs >= 5.0);
        assert!(res.speech_duration_secs >= 3.8);
        assert_eq!(res.long_pause_count, 1);
        assert!(res.longest_pause_ms >= 1100);
        assert!(res.fluency_band_estimate >= 5.0);
    }

    #[test]
    fn speaking_topics_cover_all_three_parts() {
        let topics = builtin_speaking_topics();
        assert_eq!(topics.len(), 3);
        assert_eq!(topics[0].part, "PART_1");
        assert_eq!(topics[1].part, "PART_2");
        assert_eq!(topics[2].part, "PART_3");
        assert_eq!(topics[1].prep_seconds, 60);
        assert_eq!(topics[1].speak_seconds, 120);
    }
}
