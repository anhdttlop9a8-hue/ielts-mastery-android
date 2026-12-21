---
name: ielts-content-qa
description: >-
  Use when authoring, importing, validating, or packaging IELTS 4-skill Content Packs
  (.pack), Reading passages, Listening audio/transcripts, Writing grader prompts/schemas,
  Speaking Cue Cards, or vocabulary lists (NGSL/AWL/NAWL/ACL).
---

# IELTS Content QA & Packaging Skill

Every Content Pack MUST pass the automated Rust QA gate before publication. Follow these rules strictly to eliminate hallucinated answers, ambiguous items, and copyright risks.

## 1. Pedagogical & Licensing Standards

- Align strictly with **IELTS Public Band Descriptors** and **CEFR A1–C2 → Band 0.0–8.0+**:
  - Writing Task 1: `TA`, `CC`, `LR`, `GRA`
  - Writing Task 2: `TR`, `CC`, `LR`, `GRA`
  - Speaking: `FC`, `LR`, `GRA`, `P`
- Use open/licensed academic wordlists:
  - Band `0.0–5.5`: **NGSL** (2,800 core words) + standard **IPA** + A1–B1 grammar.
  - Band `5.5–8.0+`: **AWL**, **NAWL**, and **Academic Collocation List (ACL)** taught in authentic context sentences.
- Never copy copyrighted official Cambridge/British Council/IDP test passages verbatim; author original, academically rigorous IELTS-calibrated content.
- Writing Task 1 charts MUST be rendered from verified JSON datasets as crisp vector/SVG graphics.

## 2. Per-Skill Automated QA Gates (Enforced in `ielts_core`)

### Reading QA
1. Academic Reading passages (Band 5.5–8.0) MUST be **750–900 words** and match target readability / lexical band profile.
2. Every question MUST carry an `evidence_quote` that is a **100% verbatim substring** of the passage text (validated programmatically — fail build on mismatch).
3. Every `TRUE / FALSE / NOT GIVEN` and `YES / NO / NOT GIVEN` question MUST include a `logic_proof` explicitly distinguishing direct contradiction (`FALSE`/`NO`) from absent information (`NOT GIVEN`). Reject ambiguous items.
4. Auto-grading MUST enforce word/number limits (e.g. `NO MORE THAN TWO WORDS AND/OR A NUMBER`) and normalize UK/US spelling variants (`colour`/`color`, `organise`/`organize`).

### Listening QA
1. Accent distribution across packs: **40% UK**, **25% US**, **20% AU**, **15% CA/Other**.
2. Audio encoded as **Opus (32–48 kbps)** for clarity + small pack footprint.
3. Transcript MUST provide **sentence-level timestamps** (and key cue timestamps) validated monotonic (`start_ms < end_ms`).
4. Every section MUST include authentic IELTS **distractors** (self-corrections, revised figures, rejected options).

### Writing QA (AI Grader Contract)
AI grader responses (BYOK or Proxy) MUST validate against a strict JSON schema:
- Four criterion scores (`0.0–9.0` in `0.5` increments) + official rounded overall band.
- `error_spans`: exact quote from user's essay, error category, concise correction/reason.
- `band_upgrades`: at most **3 weakest sentences** rewritten at **Band 7.0** and **Band 8.0** levels.
- Reject generic praise-only feedback.

### Speaking QA
- Must contain complete IELTS structure:
  - **Part 1:** 4–5 min everyday Q&A.
  - **Part 2:** Cue Card with 4 bullet prompts + 60s prep + 120s speaking timer.
  - **Part 3:** Abstract follow-up questions thematically linked to Part 2.

## 3. Content Pack Integrity & Release

1. Compute SHA-256 digest of the packaged `.pack` archive.
2. Record `pack_id`, `stage`, `version`, `sha256`, byte size, and media checksums in the pack manifest.
3. Run the Rust QA CLI validator (`cargo run --bin pack-qa -- <pack-dir>`) and confirm exit code `0` before uploading to CDN / GitHub Releases.
