package id.antasari.p06.wargahub.security

import id.antasari.p06.wargahub.domain.Role
import id.antasari.p06.wargahub.domain.User
import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Account(val user: User, val salt: String, val verifier: String)

object DemoAccounts {
    val all = listOf(
        Account(
            User("warga-a", "Nadia", "nadia@demo.local", Role.WARGA),
            "p06-demo-salt-a-2026",
            "eef0098b84fb9fef62bc821c9b67ccd6341289683ccd8ebf59e228b3220b645a"
        ),
        Account(
            User("warga-b", "Raka", "raka@demo.local", Role.WARGA),
            "p06-demo-salt-b-2026",
            "314ab79359d50782926a062ee522b10bec93553d0789bfd2952086e866d0f7a7"
        ),
        Account(
            User("petugas", "Petugas Demo", "petugas@demo.local", Role.PETUGAS),
            "p06-demo-salt-c-2026",
            "83b0d0584f2a333f87a4f0fe0eff50c6e8c63c3891d96081c7a1d87e716f75a6"
        ),
    )

    fun verify(password: String, account: Account): Boolean {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, account.salt.toByteArray(Charsets.UTF_8), 120000, 256)
        return try {
            val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            val expected = account.verifier.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            MessageDigest.isEqual(actual, expected)
        } finally {
            chars.fill('\u0000')
            spec.clearPassword()
        }
    }
}
