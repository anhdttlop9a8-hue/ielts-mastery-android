//! Print-Ready A4 IELTS Exam HTML5/CSS3 Generator.
//! Rendered natively by Android WebView PrintDocumentAdapter & PrintManager (zero Typst bloat).

use crate::reading::ReadingPassageDetail;

fn escape_html(input: &str) -> String {
    let mut out = String::with_capacity(input.len() + 16);
    for ch in input.chars() {
        match ch {
            '&' => out.push_str("&amp;"),
            '<' => out.push_str("&lt;"),
            '>' => out.push_str("&gt;"),
            '"' => out.push_str("&quot;"),
            '\'' => out.push_str("&#39;"),
            _ => out.push(ch),
        }
    }
    out
}

pub fn render_reading_exam_html(detail: &ReadingPassageDetail, include_answer_key: bool) -> String {
    let mut paragraphs_html = String::new();
    for para in detail.passage_text.split("\n\n") {
        let trimmed = para.trim();
        if !trimmed.is_empty() {
            paragraphs_html.push_str("<p>");
            paragraphs_html.push_str(&escape_html(trimmed));
            paragraphs_html.push_str("</p>\n");
        }
    }

    let mut questions_html = String::new();
    let mut sheet_rows_html = String::new();
    let mut key_rows_html = String::new();

    for (idx, q) in detail.questions.iter().enumerate() {
        let num = idx + 1;
        let limit_badge = q
            .word_limit
            .map(|w| format!(" <span class=\"badge\">NO MORE THAN {w} WORD(S)</span>"))
            .unwrap_or_default();

        questions_html.push_str(&format!(
            "<div class=\"q-item\"><div class=\"q-head\"><strong>Q{num}.</strong> <span class=\"q-type\">{}</span>{limit_badge}</div><div class=\"q-prompt\">{}</div>",
            escape_html(&q.question_type),
            escape_html(&q.prompt),
        ));
        if !q.options.is_empty() {
            questions_html.push_str("<ul class=\"options\">");
            for opt in &q.options {
                questions_html.push_str(&format!("<li>{}</li>", escape_html(opt)));
            }
            questions_html.push_str("</ul>");
        } else if q.question_type.eq_ignore_ascii_case("TFNG") {
            questions_html.push_str("<div class=\"tf-line\">&#9744; TRUE &nbsp;&nbsp;&nbsp; &#9744; FALSE &nbsp;&nbsp;&nbsp; &#9744; NOT GIVEN</div>");
        } else {
            questions_html.push_str("<div class=\"write-line\">Answer: ________________________________________</div>");
        }
        questions_html.push_str("</div>\n");

        sheet_rows_html.push_str(&format!(
            "<tr><td class=\"num\">{num}</td><td class=\"blank\"></td><td class=\"mark\">&#9744; &#10003; &nbsp; &#9744; &#10007;</td></tr>\n"
        ));

        key_rows_html.push_str(&format!(
            "<div class=\"key-item\"><div><strong>Q{num}:</strong> <span class=\"ans\">{}</span></div><div class=\"quote\">Evidence: &ldquo;{}&rdquo;</div>{}</div>\n",
            escape_html(&q.answer),
            escape_html(&q.evidence_quote),
            if q.logic_proof.is_empty() {
                String::new()
            } else {
                format!("<div class=\"proof\">Logic proof: {}</div>", escape_html(&q.logic_proof))
            }
        ));
    }

    let answer_key_section = if include_answer_key {
        format!(
            r#"
<section class="page-break">
  <div class="doc-meta">ANSWER KEY &amp; VERBATIM EVIDENCE</div>
  <h2>{title} — Official Key</h2>
  {key_rows}
</section>"#,
            title = escape_html(&detail.title),
            key_rows = key_rows_html,
        )
    } else {
        String::new()
    };

    format!(
        r#"<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>IELTS Academic Reading — {title}</title>
<style>
  @page {{ size: A4; margin: 18mm 16mm; }}
  body {{
    font-family: Georgia, "Times New Roman", serif;
    color: #1A1A1A;
    background: #FFFFFF;
    margin: 0;
    line-height: 1.65;
    font-size: 11pt;
  }}
  header {{
    border-bottom: 2px solid #1F5E4B;
    padding-bottom: 8pt;
    margin-bottom: 14pt;
    display: flex;
    justify-content: space-between;
    align-items: baseline;
  }}
  .brand {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
    font-weight: 700;
    letter-spacing: 0.08em;
    color: #1F5E4B;
    font-size: 10pt;
  }}
  .doc-meta {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
    font-size: 8.5pt;
    letter-spacing: 0.06em;
    color: #4B5563;
    text-transform: uppercase;
  }}
  h1 {{ font-size: 17pt; margin: 6pt 0 10pt; line-height: 1.25; }}
  h2 {{ font-size: 13pt; margin: 14pt 0 8pt; color: #1F5E4B; }}
  p {{ text-align: justify; margin: 0 0 9pt; }}
  .q-item {{
    break-inside: avoid;
    border: 1px solid #D1D5DB;
    border-radius: 4pt;
    padding: 8pt 10pt;
    margin-bottom: 8pt;
  }}
  .q-head {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
    font-size: 9.5pt;
    margin-bottom: 4pt;
  }}
  .q-type {{ color: #1F5E4B; font-weight: 600; }}
  .badge {{
    display: inline-block;
    background: #FEF08A;
    color: #1A1A1A;
    padding: 1pt 5pt;
    border-radius: 3pt;
    font-size: 8pt;
    font-weight: 600;
  }}
  .tf-line, .write-line {{
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
    margin-top: 6pt;
    font-size: 9.5pt;
  }}
  ul.options {{ margin: 5pt 0 0 16pt; padding: 0; }}
  .page-break {{ page-break-before: always; }}
  table.sheet {{
    width: 100%;
    border-collapse: collapse;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
    font-size: 10pt;
  }}
  table.sheet th, table.sheet td {{
    border: 1px solid #374151;
    padding: 7pt 8pt;
  }}
  table.sheet td.num {{ width: 34pt; text-align: center; font-weight: 600; }}
  table.sheet td.mark {{ width: 80pt; text-align: center; color: #4B5563; }}
  .key-item {{
    break-inside: avoid;
    border-left: 3px solid #1F5E4B;
    padding: 5pt 10pt;
    margin-bottom: 9pt;
    background: #FAF9F6;
  }}
  .ans {{ color: #15803D; font-weight: 700; }}
  .quote {{ font-style: italic; font-size: 10pt; margin-top: 3pt; }}
  .proof {{ font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif; font-size: 9pt; color: #374151; margin-top: 3pt; }}
</style>
</head>
<body>
  <header>
    <div class="brand">IELTS MASTERY · ACADEMIC READING</div>
    <div class="doc-meta">Target Band {band:.1} · {words} words · 20 Minutes</div>
  </header>

  <h1>{title}</h1>
  <article>{paragraphs}</article>

  <h2>Questions 1–{q_count}</h2>
  {questions}

  <section class="page-break">
    <div class="doc-meta">CANDIDATE ANSWER SHEET</div>
    <h2>{title}</h2>
    <p class="doc-meta">Candidate Name: ____________________________ &nbsp;&nbsp; Date: ______________</p>
    <table class="sheet">
      <thead><tr><th>#</th><th>Candidate Answer</th><th>Check</th></tr></thead>
      <tbody>{sheet_rows}</tbody>
    </table>
  </section>
  {answer_key_section}
</body>
</html>"#,
        title = escape_html(&detail.title),
        band = detail.band_level,
        words = detail.word_count,
        paragraphs = paragraphs_html,
        q_count = detail.questions.len(),
        questions = questions_html,
        sheet_rows = sheet_rows_html,
        answer_key_section = answer_key_section,
    )
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::reading::ReadingQuestionRecord;

    #[test]
    fn generates_valid_a4_html_with_escaped_content_and_evidence_key() {
        let detail = ReadingPassageDetail {
            item_id: "r1".to_string(),
            pack_id: "p1".to_string(),
            title: "Acoustic <Ecology> & Cities".to_string(),
            band_level: 7.0,
            passage_text: "First paragraph.\n\nSecond paragraph with \"quotes\".".to_string(),
            word_count: 8,
            questions: vec![ReadingQuestionRecord {
                question_id: "q1".to_string(),
                question_type: "TFNG".to_string(),
                prompt: "Does silence equal comfort?".to_string(),
                word_limit: None,
                options: vec![],
                answer: "FALSE".to_string(),
                evidence_quote: "First paragraph.".to_string(),
                evidence_start_utf16: 0,
                evidence_end_utf16: 16,
                logic_proof: "Contradicts statement.".to_string(),
            }],
        };

        let html = render_reading_exam_html(&detail, true);
        assert!(html.contains("@page { size: A4;"));
        assert!(html.contains("Acoustic &lt;Ecology&gt; &amp; Cities"));
        assert!(html.contains("CANDIDATE ANSWER SHEET"));
        assert!(html.contains("ANSWER KEY &amp; VERBATIM EVIDENCE"));
        assert!(html.contains("Contradicts statement."));
    }
}
