package id.antasari.p06.wargahub.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports WHERE (:staff = 1 OR ownerId = :owner) ORDER BY id DESC")
    fun observe(owner: String, staff: Boolean): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE id = :id LIMIT 1")
    suspend fun get(id: Long): ReportEntity?

    @Insert
    suspend fun insert(row: ReportEntity): Long

    @Query(
        """UPDATE reports SET title=:title, category=:category,
        location=:location, description=:description
        WHERE id=:id AND ownerId=:owner AND status='BARU'"""
    )
    suspend fun edit(
        id: Long,
        owner: String,
        title: String,
        category: String,
        location: String,
        description: String
    ): Int

    @Query("DELETE FROM reports WHERE id=:id AND ownerId=:owner AND status='BARU'")
    suspend fun delete(id: Long, owner: String): Int

    @Query("UPDATE reports SET status=:next WHERE id=:id AND status=:previous")
    suspend fun advance(id: Long, previous: String, next: String): Int
}
