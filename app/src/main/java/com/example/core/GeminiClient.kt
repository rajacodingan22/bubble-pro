package com.example.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Direct Gemini API client (personal/sideload use).
 * The key comes from BuildConfig.GEMINI_API_KEY, injected by the secrets
 * plugin from a local .env file. NOTE: a key compiled into an APK can be
 * extracted from the APK — for public distribution put the key behind your
 * own server instead. With no key configured, [isConfigured] is false and
 * the UI says so honestly instead of faking a reply.
 */
object GeminiClient {

    fun apiKey(): String = try {
        val buildConfig = Class.forName("com.example.BuildConfig")
        buildConfig.getField("GEMINI_API_KEY").get(null) as? String ?: ""
    } catch (_: Exception) {
        ""
    }

    fun isConfigured(): Boolean {
        val key = apiKey()
        return key.isNotBlank() && !key.contains("MY_GEMINI") && !key.contains("placeholder", ignoreCase = true)
    }

    suspend fun ask(question: String): Result<String> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GEMINI_API_KEY belum dikonfigurasi di .env"),
            )
        }
        val prompt = question.trim()
        if (prompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Pertanyaan kosong"))
        }
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
            val body = JSONObject()
                .put(
                    "contents",
                    org.json.JSONArray()
                        .put(JSONObject().put("parts", org.json.JSONArray().put(JSONObject().put("text", prompt)))),
                )
                .toString()
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", key)
            }
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
            connection.disconnect()
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Gemini HTTP $code: ${responseText.take(300)}"))
            }
            val root = JSONObject(responseText)
            val candidates = root.optJSONArray("candidates") ?: return@withContext Result.failure(
                IllegalStateException("Respons Gemini kosong: ${responseText.take(300)}"),
            )
            val first = candidates.optJSONObject(0) ?: return@withContext Result.failure(
                IllegalStateException("Respons Gemini kosong"),
            )
            val parts = first.optJSONObject("content")?.optJSONArray("parts")
            val answer = parts?.optJSONObject(0)?.optString("text")?.trim().orEmpty()
            if (answer.isEmpty()) {
                Result.failure(IllegalStateException("Teks jawaban Gemini kosong"))
            } else {
                Result.success(answer)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
