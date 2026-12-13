package ai.eldar.app.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyUsage(val requestCount: Int, val day: String)

object QuotaMonitor {
    private const val PREFS = "eldar_usage"
    private const val DAY = "day"
    private const val COUNT = "requests"

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun current(context: Context): DailyUsage {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val day = today()
        if (prefs.getString(DAY, "") != day) {
            prefs.edit().putString(DAY, day).putInt(COUNT, 0).apply()
        }
        return DailyUsage(prefs.getInt(COUNT, 0), day)
    }

    fun recordRequest(context: Context): DailyUsage {
        val usage = current(context)
        val next = usage.requestCount + 1
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(COUNT, next).apply()
        return DailyUsage(next, usage.day)
    }
}
