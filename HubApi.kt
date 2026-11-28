package com.smartaihub.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/** HTTP client for the NOVA backend. Provider secrets must stay on the backend, never in the APK. */
object HubApi {
    private const val PREFS_NAME = "nova_settings"
    private const val KEY_BACKEND_URL = "backend_url"

    @Volatile
    var baseUrl: String = BuildConfig.DEFAULT_BACKEND_URL
        private set

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun loadSavedBaseUrl(context: Context) {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BACKEND_URL, null)
        if (!saved.isNullOrBlank()) baseUrl = normalizeBaseUrl(saved)
    }

    /** Saves only valid HTTP(S) URLs. Returns an error string when the URL is invalid. */
    fun saveBaseUrl(context: Context, value: String): String? {
        val candidate = value.trim()
        if (!(candidate.startsWith("http://", ignoreCase = true) ||
                    candidate.startsWith("https://", ignoreCase = true))) {
            return "Backend URL http:// ya https:// se shuru honi chahiye."
        }
        if (candidate.any { it.isWhitespace() }) return "Backend URL mein spaces allowed nahi hain."
        baseUrl = normalizeBaseUrl(candidate)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BACKEND_URL, baseUrl)
            .apply()
        return null
    }

    private fun normalizeBaseUrl(value: String): String = value.trim().let {
        if (it.endsWith("/")) it else "$it/"
    }

    suspend fun health(): String {
        val result = request("health", null)
            ?: return "Backend se rabta nahi ho saka. URL, network aur server check karein."

        val error = result.optString("error")
        if (error.isNotBlank()) return "Backend error: $error"
        if (result.optString("status") != "ok") {
            return "Backend status: ${result.optString("status", "Unknown")}"
        }
        return if (result.optBoolean("providerConfigured")) {
            "Backend connected · Model: ${result.optString("model", "configured")}"
        } else {
            "Backend connected · AI provider setup baqi hai. Backend ki .env file mein AI_BASE_URL aur AI_MODEL set karein."
        }
    }

    suspend fun chat(
        message: String,
        agent: String,
        history: List<Pair<String, String>>
    ): String {
        val messages = JSONArray()
        val safeHistory = history.takeLast(19).toMutableList()
        if (safeHistory.lastOrNull() != ("user" to message)) {
            safeHistory.add("user" to message)
        }
        safeHistory.takeLast(20).forEach { (role, content) ->
            if (role == "user" || role == "assistant") {
                messages.put(JSONObject().put("role", role).put("content", content))
            }
        }

        val payload = JSONObject()
            .put("message", message)
            .put("agent", agent)
            .put("messages", messages)

        val result = request("api/chat", payload)
        return result?.optString("reply")?.takeIf { it.isNotBlank() }
            ?: result?.optString("error")?.takeIf { it.isNotBlank() }?.let { "Backend error: $it" }
            ?: "Backend se jawab nahi mila. Server aur AI provider settings check karein."
    }

    private suspend fun request(path: String, payload: JSONObject?): JSONObject? =
        withContext(Dispatchers.IO) {
            try {
                val body = payload?.toString()?.toRequestBody(jsonType)
                val url = baseUrl.trimEnd('/') + "/" + path.trimStart('/')
                val builder = Request.Builder().url(url)
                if (body != null) builder.post(body) else builder.get()

                client.newCall(builder.build()).execute().use { response ->
                    val responseText = response.body?.string().orEmpty()
                    val parsed = runCatching { JSONObject(responseText) }.getOrNull()
                    if (!response.isSuccessful) {
                        JSONObject().put(
                            "error",
                            "HTTP ${response.code}: ${parsed?.optString("error")?.takeIf { it.isNotBlank() } ?: responseText.take(500)}"
                        )
                    } else {
                        parsed ?: JSONObject().put("error", "Backend ne valid JSON response nahi bheja.")
                    }
                }
            } catch (exception: Exception) {
                JSONObject().put("error", exception.message ?: "Network error")
            }
        }
}
