package id.antasari.p06.wargahub.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import id.antasari.p06.wargahub.data.Settings
import id.antasari.p06.wargahub.domain.User
import id.antasari.p06.wargahub.platform.Notifier

@Composable
private fun SettingRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    change: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, modifier = Modifier.weight(1f).padding(top = 12.dp))
        Switch(
            checked = checked,
            onCheckedChange = change,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = title }
        )
    }
}

@Composable
fun AccountScreen(
    user: User,
    s: Settings,
    busy: Boolean,
    authBusy: Boolean,
    vm: AppViewModel,
    notifier: Notifier
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(notifier.allowed()) }
    var consent by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    var logout by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        allowed = notifier.allowed()
        if (allowed) vm.saveSettings(s.copy(notifications = true))
        else vm.notify("Notifikasi belum diizinkan. Fitur laporan tetap dapat digunakan.")
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = notifier.allowed()
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Page {
        Text(
            "Akun dan privasi",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("account_title")
        )
        InfoCard(user.name, "${user.email}\nPeran: ${user.role.name}\nAkun demo lokal")
        SettingRow("Tema gelap", s.dark, !busy) { vm.saveSettings(s.copy(dark = it)) }
        SettingRow("Urutan ID terbaru dahulu", s.newest, !busy) { vm.saveSettings(s.copy(newest = it)) }
        SettingRow("Notifikasi bukti simpan lokal", s.notifications && allowed, !busy) { on ->
            if (!on) vm.saveSettings(s.copy(notifications = false)) else consent = true
        }
        Text(
            if (allowed) "Izin sistem tersedia; notifikasi tetap mengikuti pilihan Anda."
            else "Notifikasi sistem belum aktif. Fitur utama tetap tersedia."
        )
        OutlinedButton(
            onClick = {
                val shown = s.notifications && notifier.send()
                vm.notify(
                    if (shown) "Notifikasi uji dikirim."
                    else "Aktifkan pilihan dan izin notifikasi dahulu."
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Uji notifikasi") }
        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(
                        Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                } catch (_: Exception) {
                    vm.notify("Setelan tidak tersedia pada perangkat ini.")
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Buka setelan notifikasi") }
        TextButton(onClick = { privacy = true }) { Text("Baca privasi dan penyimpanan data") }
        Action("Keluar", "keluar", !authBusy && !busy) { logout = true }
        Text("Logout tidak menghapus laporan. Setelah proses aplikasi berakhir, login ulang diperlukan.")
    }
    if (consent) AlertDialog(
        onDismissRequest = { consent = false },
        title = { Text("Aktifkan notifikasi?") },
        text = {
            Text(
                "Notifikasi hanya memberi bukti operasi lokal. " +
                    "Tidak memuat judul, lokasi, atau identitas. Menolak tidak menghalangi laporan."
            )
        },
        confirmButton = {
            TextButton(onClick = {
                consent = false
                if (notifier.allowed()) vm.saveSettings(s.copy(notifications = true))
                else if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else vm.notify("Aktifkan notifikasi melalui setelan sistem bila diperlukan.")
            }) { Text("Lanjutkan") }
        },
        dismissButton = { TextButton(onClick = { consent = false }) { Text("Nanti") } }
    )
    if (privacy) PrivacyDialog { privacy = false }
    if (logout) AlertDialog(
        onDismissRequest = { logout = false },
        title = { Text("Keluar dari akun?") },
        text = { Text("Sesi ditutup; laporan lokal tetap disimpan.") },
        confirmButton = {
            TextButton(
                onClick = {
                    logout = false
                    vm.logout()
                },
                modifier = Modifier.testTag("keluar_konfirmasi")
            ) { Text("Ya, keluar") }
        },
        dismissButton = { TextButton(onClick = { logout = false }) { Text("Batal") } }
    )
}
