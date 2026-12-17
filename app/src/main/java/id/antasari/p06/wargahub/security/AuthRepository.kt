package id.antasari.p06.wargahub.security

import id.antasari.p06.wargahub.domain.AccessDenied
import id.antasari.p06.wargahub.domain.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale

class AuthRepository {
    private val lock = Mutex()
    private val _session = MutableStateFlow<User?>(null)
    val session = _session.asStateFlow()

    suspend fun login(email: String, password: String) = lock.withLock {
        require(email.trim().length in 6..100 && password.length in 8..128) {
            "Isi email dan kata sandi dengan benar."
        }
        val key = email.trim().lowercase(Locale.ROOT)
        val account = DemoAccounts.all.firstOrNull { it.user.email == key }
        val valid = withContext(Dispatchers.Default) {
            // Verifikasi dummy juga dilakukan untuk email yang tidak terdaftar.
            DemoAccounts.verify(password, account ?: DemoAccounts.all.first())
        }
        require(account != null && valid) { "Email atau kata sandi salah." }
        _session.value = account.user
    }

    suspend fun logout() = lock.withLock { _session.value = null }

    suspend fun <T> authorized(block: suspend (User) -> T): T = lock.withLock {
        block(_session.value ?: throw AccessDenied())
    }
}
