package id.antasari.p06.wargahub.data

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import id.antasari.p06.wargahub.domain.Draft
import id.antasari.p06.wargahub.domain.Status

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val ownerId: String,
    val title: String,
    val category: String,
    val location: String,
    val description: String,
    val status: String = Status.BARU.name,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun draft() = Draft(title, category, location, description)
    fun state() = Status.valueOf(status)
}
