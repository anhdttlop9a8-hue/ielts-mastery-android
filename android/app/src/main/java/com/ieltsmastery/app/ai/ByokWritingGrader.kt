package com.ieltsmastery.app.ai

import com.ieltsmastery.app.security.KeystoreVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uniffi.ielts_core.WritingEvaluationResult
import uniffi.ielts_core.WritingPromptRecord
import uniffi.ielts_core.evaluateWritingOffline
import uniffi.ielts_core.parseWritingAiResponse
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Zero-Leak BYOK IELTS Writing Grader:
 * - Uses user's Android Keystore-encrypted API key (Gemini / OpenAI / Anthropic) when configured,
 *   enforcing Blueprint Section 3.2 strict JSON schema validated inside Rust Core.
 * - Falls back seamlessly to Rust's transparent Offline Structural & Lexical Analyzer when offline
 *   or when no BYOK key has been added.
 */
class ByokWritingGrader(private val vault: KeystoreVault) {
    fun hasByokKey(): Boolean = vault.hasSecret(KeystoreVault.KEY_BYOK_API)

    suspend fun evaluateEssay(
        prompt: WritingPromptRecord,
        essayText: String,
    ): WritingEvaluationResult = withContext(Dispatchers.IO) {
        val apiKey = vault.readSecret(KeystoreVault.KEY_BYOK_API)
        val provider = vault.readSecret(KeystoreVault.KEY_BYOK_PROVIDER) ?: "Gemini"

        if (apiKey.isNullOrBlank()) {
            return@withContext evaluateWritingOffline(essayText, prompt.taskType, prompt.minWords)
        }

        val systemInstruction = buildStrictPrompt(prompt, essayText)
        runCatching {
            val rawResponse = when (provider) {
                "OpenAI" -> callOpenAi(apiKey, systemInstruction)
                "Anthropic" -> callAnthropic(apiKey, systemInstruction)
                else -> callGemini(apiKey, systemInstruction)
            }
            parseWritingAiResponse(rawResponse, essayText, prompt.minWords)
        }.getOrElse { err ->
            val offline = evaluateWritingOffline(essayText, prompt.taskType, prompt.minWords)
            offline.copy(
                mode = "Offline Fallback (BYOK $provider lỗi: ${err.message?.take(60)})",
            )
        }
    }

    private fun buildStrictPrompt(prompt: WritingPromptRecord, essay: String): String =
        """
        You are a strict official IELTS Writing examiner grading ${prompt.taskType} (${prompt.title}).
        Return ONLY valid JSON (no markdown commentary) with this exact schema:
        {
          "task_score": 6.5,
          "coherence_score": 6.5,
          "lexical_score": 6.0,
          "grammar_score": 6.0,
          "summary": "Concise objective assessment in Vietnamese (2 sentences max).",
          "error_spans": [
            {"quote": "exact phrase from essay", "error_type": "GRA|LR|CC|TA", "explanation": "short fix in Vietnamese"}
          ],
          "band_upgrades": [
            {"original_sentence": "weak sentence from essay", "band_7_rewrite": "...", "band_8_rewrite": "..."}
          ]
        }
        Rules: scores must be 0.0-9.0 in 0.5 steps; max 3 band_upgrades; no generic praise.
        Prompt: ${prompt.instructions}
        Candidate Essay:
        $essay
        """.trimIndent()

    private fun callGemini(apiKey: String, promptText: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            "gemini-2.5-flash:generateContent?key=$apiKey"
        val body = JSONObject().put(
            "contents",
            JSONArray().put(
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", promptText)),
                ),
            ),
        )
        val raw = postJson(url, body.toString(), emptyMap())
        val root = JSONObject(raw)
        return root.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
    }

    private fun callOpenAi(apiKey: String, promptText: String): String {
        val body = JSONObject()
            .put("model", "gpt-4o-mini")
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user").put("content", promptText),
                ),
            )
            .put("response_format", JSONObject().put("type", "json_object"))
        val raw = postJson(
            "https://api.openai.com/v1/chat/completions",
            body.toString(),
            mapOf("Authorization" to "Bearer $apiKey"),
        )
        val root = JSONObject(raw)
        return root.getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .getString("content")
    }

    private fun callAnthropic(apiKey: String, promptText: String): String {
        val body = JSONObject()
            .put("model", "claude-3-5-sonnet-latest")
            .put("max_tokens", 1200)
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user").put("content", promptText),
                ),
            )
        val raw = postJson(
            "https://api.anthropic.com/v1/messages",
            body.toString(),
            mapOf(
                "x-api-key" to apiKey,
                "anthropic-version" to "2023-06-01",
            ),
        )
        val root = JSONObject(raw)
        return root.getJSONArray("content")
            .getJSONObject(0)
            .getString("text")
    }

    private fun postJson(urlString: String, jsonBody: String, headers: Map<String, String>): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { it.write(jsonBody) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }
}
