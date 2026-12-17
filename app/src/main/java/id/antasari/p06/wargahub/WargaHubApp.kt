package id.antasari.p06.wargahub

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import id.antasari.p06.wargahub.data.*
import id.antasari.p06.wargahub.platform.Notifier
import id.antasari.p06.wargahub.security.AuthRepository

class WargaHubApp : Application() {
    val auth by lazy { AuthRepository() }
    val preferences by lazy { Preferences(this) }
    val database by lazy {
        Room.databaseBuilder<WargaDatabase>(this, "wargahub-p06.db")
            .setDriver(AndroidSQLiteDriver()).build()
    }
    val reports by lazy { ReportRepository(database.reports(), auth) }
    val notifier by lazy { Notifier(this) }

    override fun onCreate() {
        super.onCreate()
        notifier.prepare()
    }
}
