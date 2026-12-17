package id.antasari.p06.wargahub

import id.antasari.p06.wargahub.domain.*
import id.antasari.p06.wargahub.security.DemoAccounts
import org.junit.Assert.*
import org.junit.Test

class PolicyAndValidationTest {
    private val a = User("a", "A", "a@demo.local", Role.WARGA)
    private val b = User("b", "B", "b@demo.local", Role.WARGA)
    private val staff = User("s", "S", "s@demo.local", Role.PETUGAS)
    private val valid = Draft("Lampu padam", "Lampu", "Jalan demo", "Lampu fiktif padam sejak kemarin.")

    @Test
    fun ownershipAndRole() {
        assertTrue(Policy.canRead(a, "a"))
        assertFalse(Policy.canRead(b, "a"))
        assertTrue(Policy.canRead(staff, "a"))
        assertTrue(Policy.canCreate(a))
        assertFalse(Policy.canCreate(staff))
    }

    @Test
    fun editingNeedsOwnerAndNewStatus() {
        assertTrue(Policy.canEdit(a, "a", Status.BARU))
        assertFalse(Policy.canEdit(a, "b", Status.BARU))
        assertFalse(Policy.canEdit(a, "a", Status.DIPROSES))
        assertFalse(Policy.canEdit(staff, "a", Status.BARU))
    }

    @Test
    fun onlyStaffMayAdvance() {
        assertFalse(Policy.canAdvance(a, Status.BARU))
        assertTrue(Policy.canAdvance(staff, Status.BARU))
        assertFalse(Policy.canAdvance(staff, Status.SELESAI))
        assertEquals(Status.DIPROSES, Policy.next(Status.BARU))
        assertEquals(Status.SELESAI, Policy.next(Status.DIPROSES))
        assertThrows(IllegalStateException::class.java) { Policy.next(Status.SELESAI) }
    }

    @Test
    fun validationBoundaries() {
        assertTrue(Validation.errors(valid).isEmpty())
        assertTrue(Validation.errors(valid.copy(title = "1234")).containsKey("title"))
        assertFalse(Validation.errors(valid.copy(title = "12345")).containsKey("title"))
        assertTrue(Validation.errors(valid.copy(category = "Pilih")).containsKey("category"))
        assertTrue(Validation.errors(valid.copy(location = "ab")).containsKey("location"))
        assertTrue(Validation.errors(valid.copy(description = "x".repeat(19))).containsKey("description"))
        assertFalse(Validation.errors(valid.copy(description = "x".repeat(20))).containsKey("description"))
        assertTrue(Validation.errors(valid.copy(description = "x".repeat(501))).containsKey("description"))
    }

    @Test
    fun passwordVerifierRejectsWrongPassword() {
        DemoAccounts.all.forEach { account ->
            assertTrue(DemoAccounts.verify("Warga#062026", account))
            assertFalse(DemoAccounts.verify("kata-sandi-salah", account))
        }
    }
}
