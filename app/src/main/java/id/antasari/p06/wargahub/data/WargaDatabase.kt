package id.antasari.p06.wargahub.data

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(entities = [ReportEntity::class], version = 1, exportSchema = true)
abstract class WargaDatabase : RoomDatabase() {
    abstract fun reports(): ReportDao
}
