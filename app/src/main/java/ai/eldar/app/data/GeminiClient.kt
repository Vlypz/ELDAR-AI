package ai.eldar.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GeminiTurn(val role: String, val text: String)

object GeminiClient {
    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS)
        .build()

    suspend fun generateText(
        apiKey: String,
        modelId: String,
        turns: List<GeminiTurn>,
        systemInstruction: String? = null
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        val model = modelId.trim()
        if (key.isEmpty()) throw IllegalArgumentException("API key belum diisi.")
        if (!model.matches(Regex("[A-Za-z0-9._-]+"))) throw IllegalArgumentException("Model ID tidak valid.")

        val contents = JSONArray()
        turns.takeLast(24).forEach { turn ->
            val role = if (turn.role == "model") "model" else "user"
            contents.put(JSONObject().put("role", role).put("parts", JSONArray().put(JSONObject().put("text", turn.text))))
        }
        if (contents.length() == 0) throw IllegalArgumentException("Pesan belum tersedia.")

        val payload = JSONObject().put("contents", contents)
        if (!systemInstruction.isNullOrBlank()) {
            payload.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction))))
        }
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent")
            .addHeader("x-goog-api-key", key)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = try { JSONObject(raw).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                throw IOException("Gemini API HTTP " + response.code + ": " + (message ?: "Permintaan gagal."))
            }
            val root = JSONObject(raw)
            val candidates = root.optJSONArray("candidates") ?: throw IOException("Gemini tidak mengembalikan kandidat jawaban.")
            if (candidates.length() == 0) throw IOException("Gemini mengembalikan jawaban kosong atau dibatasi.")
            val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
                ?: throw IOException("Isi jawaban tidak tersedia.")
            val output = buildString {
                for (index in 0 until parts.length()) {
                    val partText = parts.optJSONObject(index)?.optString("text").orEmpty()
                    if (partText.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(partText)
                    }
                }
            }
            if (output.isBlank()) throw IOException("Gemini tidak menghasilkan teks. Periksa model atau jenis respons.")
            output
        }
    }

    suspend fun listTextModels(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        if (key.isEmpty()) throw IllegalArgumentException("API key belum diisi.")
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
            .addHeader("x-goog-api-key", key)
            .get()
            .build()

        http.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("Gagal mengambil daftar model (HTTP " + response.code + ").")
            val models = JSONObject(raw).optJSONArray("models") ?: JSONArray()
            buildList {
                for (index in 0 until models.length()) {
                    val item = models.optJSONObject(index) ?: continue
                    val methods = item.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                    var supportsText = false
                    for (methodIndex in 0 until methods.length()) {
                        if (methods.optString(methodIndex) == "generateContent") supportsText = true
                    }
                    val name = item.optString("name")
                    if (supportsText && name.startsWith("models/")) add(name.removePrefix("models/"))
                }
            }.distinct().sorted()
        }
    }
}
