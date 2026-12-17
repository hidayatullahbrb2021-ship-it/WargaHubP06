package id.antasari.p06.wargahub.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Settings(
    val dark: Boolean = false,
    val newest: Boolean = true,
    val notifications: Boolean = false
)

class Preferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("wargahub_p06_preferences", Context.MODE_PRIVATE)

    suspend fun load() = withContext(Dispatchers.IO) {
        Settings(
            prefs.getBoolean("dark", false),
            prefs.getBoolean("newest", true),
            prefs.getBoolean("notifications", false)
        )
    }

    suspend fun save(s: Settings) = withContext(Dispatchers.IO) {
        check(
            prefs.edit()
                .putBoolean("dark", s.dark)
                .putBoolean("newest", s.newest)
                .putBoolean("notifications", s.notifications)
                .commit()
        ) {
            "Pengaturan gagal ditulis. Coba lagi."
        }
    }
}
