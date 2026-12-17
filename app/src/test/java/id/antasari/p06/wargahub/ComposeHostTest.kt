package id.antasari.p06.wargahub

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class ComposeHostTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun guest() {
        val app = rule.activity.application as WargaHubApp
        runBlocking { app.auth.logout() }
        waitTag("welcome")
    }

    private fun waitTag(tag: String) {
        rule.waitUntil(15000) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        // Tunggu transisi NavHost selesai sebelum mengirim sentuhan berikutnya.
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
    }

    private fun waitSaveNotice() {
        // Tunggu pesan sementara agar sentuhan tidak mengenai snackbar.
        rule.waitUntil(10000) {
            rule.onAllNodesWithText("Laporan tersimpan pada perangkat.")
                .fetchSemanticsNodes().isEmpty()
        }
        rule.waitForIdle()
    }

    private fun login(password: String = "Warga#062026") {
        rule.onNodeWithTag("mulai").performScrollTo().performClick()
        rule.onNodeWithTag("email").performTextInput("nadia@demo.local")
        rule.onNodeWithTag("password").performTextInput(password)
        rule.onNodeWithTag("masuk").performScrollTo().performClick()
    }

    @Test
    fun badLoginStaysOutsideProtectedPages() {
        login("salah-sekali")
        waitTag("login_error")
        rule.onNodeWithTag("home_title").assertDoesNotExist()
    }

    @Test
    fun fourTabsAndLogout() {
        login(); waitTag("home_title")
        rule.onNodeWithTag("nav_reports").performClick()
        rule.onNodeWithTag("reports_title").assertExists()
        rule.onNodeWithTag("nav_services").performClick()
        rule.onNodeWithTag("services_title").assertExists()
        rule.onNodeWithTag("nav_account").performClick()
        rule.onNodeWithTag("account_title").assertExists()
        rule.onNodeWithTag("keluar").performScrollTo().performClick()
        rule.onNodeWithTag("keluar_konfirmasi").performClick()
        waitTag("welcome")
        rule.onNodeWithTag("nav_reports").assertDoesNotExist()
    }

    @Test
    fun createEditDeleteThroughUi() {
        login(); waitTag("home_title")
        rule.waitUntil(15000) { rule.onAllNodesWithTag("buat").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("buat").performScrollTo().performClick()
        rule.waitUntil(15000) {
            rule.onAllNodesWithTag("simpan").fetchSemanticsNodes().any {
                !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
            }
        }
        rule.onNodeWithTag("judul").performScrollTo().performTextInput("UI-P06 lampu padam")
        rule.onNodeWithText("Kategori").performScrollTo()
        rule.onNodeWithTag("kategori_Lampu").performClick()
        rule.onNodeWithTag("lokasi").performScrollTo().performTextInput("Jalan demo")
        rule.onNodeWithTag("deskripsi").performScrollTo()
            .performTextInput("Laporan fiktif untuk pengujian alur CRUD melalui UI.")
        rule.onNodeWithTag("simpan").performScrollTo().performClick()
        waitTag("home_title")
        val app = rule.activity.application as WargaHubApp
        val id = runBlocking { app.reports.observe().first().first { it.title == "UI-P06 lampu padam" }.id }
        rule.onNodeWithTag("report_$id").performScrollTo().performClick()
        waitTag("detail_title")
        waitSaveNotice()
        rule.onNodeWithTag("ubah").performScrollTo().performClick()
        rule.waitUntil(15000) {
            rule.onAllNodesWithTag("simpan").fetchSemanticsNodes().any {
                !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
            }
        }
        rule.onNodeWithTag("judul").performScrollTo().performTextReplacement("UI-P06 diperbarui")
        rule.onNodeWithTag("simpan").performScrollTo().performClick()
        waitTag("detail_title")
        rule.waitUntil(15000) {
            rule.onAllNodesWithText("UI-P06 diperbarui").fetchSemanticsNodes().isNotEmpty()
        }
        waitSaveNotice()
        rule.onNodeWithTag("hapus").performScrollTo().performClick()
        rule.onNodeWithTag("hapus_konfirmasi").performClick()
        waitTag("home_title")
        assertTrue(runBlocking { app.reports.observe().first().none { it.id == id } })
    }

    @Test
    fun emptyFormShowsValidation() {
        login(); waitTag("home_title")
        rule.waitUntil(15000) { rule.onAllNodesWithTag("buat").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithTag("buat").performScrollTo().performClick()
        rule.waitUntil(15000) {
            rule.onAllNodesWithTag("simpan").fetchSemanticsNodes().any {
                !it.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Disabled)
            }
        }
        rule.onNodeWithTag("simpan").performScrollTo().performClick()
        rule.onNodeWithText("Judul 5–100 karakter.").assertExists()
    }
}
