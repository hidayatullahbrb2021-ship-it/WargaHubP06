package id.antasari.p06.wargahub

import android.app.Application
import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import id.antasari.p06.wargahub.data.*
import id.antasari.p06.wargahub.domain.*
import id.antasari.p06.wargahub.security.AuthRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class RepositoryTest {
    private lateinit var context: Context
    private lateinit var db: WargaDatabase
    private lateinit var repo: ReportRepository
    private lateinit var auth: AuthRepository
    private val name = "p06-test-${UUID.randomUUID()}.db"
    private val valid = Draft("Lampu uji", "Lampu", "Jalan demo", "Lampu fiktif tidak menyala pada malam hari.")

    private fun open() {
        db = Room.databaseBuilder<WargaDatabase>(context, name)
            .setDriver(AndroidSQLiteDriver()).build()
        repo = ReportRepository(db.reports(), auth)
    }

    @Before
    fun prepare() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        auth = AuthRepository()
        open()
        auth.login("nadia@demo.local", "Warga#062026")
    }

    @After
    fun clean() {
        db.close()
        context.deleteDatabase(name)
    }

    private suspend fun denied(block: suspend () -> Unit) {
        try {
            block()
            fail("Seharusnya ditolak")
        } catch (_: AccessDenied) {
        }
    }

    @Test
    fun crudAndReopen() = runBlocking {
        val id = repo.save(0, valid)
        val before = repo.get(id)
        assertTrue(id > 0)
        assertEquals(id, repo.save(id, valid.copy(title = "Lampu berubah")))
        assertEquals(before.createdAt, repo.get(id).createdAt)
        db.close(); open()
        assertEquals("Lampu berubah", repo.get(id).title)
        repo.delete(id)
        db.close(); open()
        assertNull(db.reports().get(id))
    }

    @Test
    fun anotherCitizenCannotReadEditOrDelete() = runBlocking {
        val id = repo.save(0, valid)
        auth.logout(); auth.login("raka@demo.local", "Warga#062026")
        assertTrue(repo.observe().first().isEmpty())
        denied { repo.get(id) }
        denied { repo.forEdit(id) }
        denied { repo.save(id, valid) }
        denied { repo.delete(id) }
    }

    @Test
    fun citizenCannotAdvanceAndStaffCannotRewriteContent() = runBlocking {
        val id = repo.save(0, valid)
        denied { repo.advance(id) }
        auth.logout(); auth.login("petugas@demo.local", "Warga#062026")
        assertEquals(1, repo.observe().first().size)
        denied { repo.save(0, valid) }
        denied { repo.forEdit(0) }
        denied { repo.save(id, valid.copy(title = "Diubah petugas")) }
        denied { repo.delete(id) }
        repo.advance(id)
        assertEquals("DIPROSES", repo.get(id).status)
        repo.advance(id)
        assertEquals("SELESAI", repo.get(id).status)
        denied { repo.advance(id) }
    }

    @Test
    fun processedReportCannotBeEditedByOwner() = runBlocking {
        val id = repo.save(0, valid)
        auth.logout(); auth.login("petugas@demo.local", "Warga#062026")
        repo.advance(id)
        auth.logout(); auth.login("nadia@demo.local", "Warga#062026")
        denied { repo.save(id, valid) }
        denied { repo.delete(id) }
    }

    @Test
    fun logoutClosesRepositoryAndMissingIdIsSafe() = runBlocking {
        denied { repo.get(-99) }
        denied { repo.forEdit(-99) }
        denied { repo.save(-99, valid) }
        auth.logout()
        denied { repo.save(0, valid) }
        denied { repo.get(1) }
        val freshAuth = AuthRepository()
        assertNull(freshAuth.session.value)
    }

    @Test
    fun invalidInputNeverWrites() = runBlocking {
        try {
            repo.save(0, valid.copy(title = "a"))
            fail("Input harus ditolak")
        } catch (_: IllegalArgumentException) {
        }
        assertTrue(repo.observe().first().isEmpty())
    }
}
