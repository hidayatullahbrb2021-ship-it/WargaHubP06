package id.antasari.p06.wargahub.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.antasari.p06.wargahub.MainActivity
import id.antasari.p06.wargahub.R

class Notifier(private val context: Context) {
    private val channel = "local_receipts"

    fun prepare() {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                channel,
                "Bukti simpan lokal",
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    fun allowed(): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        )
            return false
        val manager = context.getSystemService(NotificationManager::class.java)
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun send(): Boolean {
        if (!allowed()) return false
        val intent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notice = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle("WargaHub")
            .setContentText("Operasi lokal selesai. Buka aplikasi untuk memeriksa.")
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(600, notice)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun clear() {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
