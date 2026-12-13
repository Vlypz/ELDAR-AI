package ai.eldar.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class StoredChatMessage(val role: String, val text: String, val timestamp: Long = System.currentTimeMillis())

object ChatStore {
    private const val PREFS = "eldar_chat"
    private const val KEY = "messages"

    fun load(context: Context): List<StoredChatMessage> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(StoredChatMessage(item.optString("role", "assistant"), item.optString("text"), item.optLong("timestamp", 0L)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, messages: List<StoredChatMessage>) {
        val array = JSONArray()
        messages.takeLast(100).forEach { message ->
            array.put(JSONObject().put("role", message.role).put("text", message.text.take(12000)).put("timestamp", message.timestamp))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
