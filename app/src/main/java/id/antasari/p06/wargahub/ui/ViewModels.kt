package id.antasari.p06.wargahub.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.antasari.p06.wargahub.WargaHubApp
import id.antasari.p06.wargahub.data.*
import id.antasari.p06.wargahub.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

class SimpleFactory<T : ViewModel>(private val make: () -> T) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V = make() as V
}

data class Feed(
    val owner: String = "",
    val loading: Boolean = true,
    val rows: List<ReportEntity> = emptyList(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(private val app: WargaHubApp) : ViewModel() {
    val session = app.auth.session
    private val _settings = MutableStateFlow(Settings())
    val settings = _settings.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _settingsBusy = MutableStateFlow(false)
    val settingsBusy = _settingsBusy.asStateFlow()
    private val _loginError = MutableStateFlow<String?>(null)
    val loginError = _loginError.asStateFlow()
    private val notices = Channel<String>(Channel.BUFFERED)
    val messages = notices.receiveAsFlow()
    private val retry = MutableStateFlow(0)

    val feed = combine(session, retry) { u, _ -> u }.flatMapLatest { u ->
        if (u == null) flowOf(Feed()) else app.reports.observe()
            .map { Feed(owner = u.id, loading = false, rows = it) }
            .onStart { emit(Feed(owner = u.id)) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(Feed(owner = u.id, loading = false, error = "Data gagal dimuat."))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Feed())

    init {
        viewModelScope.launch {
            try {
                _settings.value = app.preferences.load()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                notify("Pengaturan belum dapat dibaca; nilai awal digunakan.")
            }
        }
    }

    fun notify(text: String) {
        notices.trySend(text)
    }

    fun refresh() {
        retry.value += 1
    }

    fun login(email: String, password: String) {
        if (_busy.value) return
        _busy.value = true
        _loginError.value = null
        viewModelScope.launch {
            try {
                app.auth.login(email, password)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _loginError.value = "Email atau kata sandi salah; periksa isian."
                Log.d("WargaHubP06", "AUTH_REJECTED")
            } finally {
                _busy.value = false
            }
        }
    }

    fun logout() {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                app.auth.logout()
                app.notifier.clear()
                _loginError.value = null
            } finally {
                _busy.value = false
            }
        }
    }

    fun saveSettings(s: Settings) {
        if (_settingsBusy.value) return
        _settingsBusy.value = true
        viewModelScope.launch {
            try {
                app.preferences.save(s)
                _settings.value = s
                if (!s.notifications) app.notifier.clear()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                notify("Pengaturan gagal disimpan. Coba lagi.")
            } finally {
                _settingsBusy.value = false
            }
        }
    }
}

data class FormState(
    val draft: Draft = Draft(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val editable: Boolean = false,
    val errors: Map<String, String> = emptyMap(),
    val message: String? = null,
    val done: Boolean = false
)

class FormViewModel(private val app: WargaHubApp, private val id: Long) : ViewModel() {
    private val _ui = MutableStateFlow(FormState())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val row = app.reports.forEdit(id)
                _ui.value = FormState(
                    draft = row?.draft() ?: Draft(),
                    loading = false,
                    editable = true
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _ui.value = FormState(
                    loading = false,
                    message = "Akses ditolak atau data tidak tersedia."
                )
            }
        }
    }

    fun change(edit: (Draft) -> Draft) {
        if (_ui.value.editable && !_ui.value.busy)
            _ui.update { it.copy(draft = edit(it.draft), errors = emptyMap(), message = null) }
    }

    fun save() {
        val s = _ui.value
        if (s.busy || !s.editable) return
        val errors = Validation.errors(s.draft)
        if (errors.isNotEmpty()) {
            _ui.update { it.copy(errors = errors) }
            return
        }
        _ui.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                app.reports.save(id, s.draft)
                // Notifikasi bersifat tambahan; gagal notifikasi tidak membatalkan data.
                try {
                    if (app.preferences.load().notifications) app.notifier.send()
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                }
                _ui.update { it.copy(done = true) }
                Log.d("WargaHubP06", "SAVE_OK")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _ui.update {
                    it.copy(
                        message = if (e is AccessDenied)
                            "Akses ditolak atau data tidak tersedia."
                        else "Simpan gagal. Coba lagi."
                    )
                }
                Log.d("WargaHubP06", "SAVE_REJECTED")
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }
}

data class DetailState(
    val row: ReportEntity? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val message: String? = null,
    val deleted: Boolean = false
)

class DetailViewModel(private val app: WargaHubApp, private val id: Long) : ViewModel() {
    private val _ui = MutableStateFlow(DetailState())
    val ui = _ui.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        if (_ui.value.busy) return
        _ui.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            try {
                _ui.value = DetailState(row = app.reports.get(id), loading = false)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _ui.value = DetailState(
                    loading = false,
                    message = "Akses ditolak atau data tidak tersedia."
                )
            }
        }
    }

    fun act(delete: Boolean) {
        if (_ui.value.busy || _ui.value.row == null) return
        _ui.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                if (delete) {
                    app.reports.delete(id)
                    _ui.update { it.copy(deleted = true) }
                } else {
                    app.reports.advance(id)
                    _ui.update { it.copy(row = app.reports.get(id)) }
                }
                Log.d("WargaHubP06", "ACTION_OK")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _ui.update {
                    it.copy(
                        message = if (e is AccessDenied)
                            "Akses ditolak atau data tidak tersedia."
                        else "Operasi gagal. Muat ulang."
                    )
                }
                Log.d("WargaHubP06", "ACTION_REJECTED")
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }
}
