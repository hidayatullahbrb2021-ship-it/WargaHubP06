package id.antasari.p06.wargahub.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import id.antasari.p06.wargahub.domain.*

@Composable
private fun DraftField(
    value: String,
    label: String,
    tag: String,
    error: String?,
    enabled: Boolean,
    multi: Boolean = false,
    change: (String) -> Unit
) {
    OutlinedTextField(
        value,
        change,
        label = { Text(label) },
        enabled = enabled,
        singleLine = !multi,
        minLines = if (multi) 4 else 1,
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
fun FormScreen(id: Long, s: FormState, vm: FormViewModel) {
    BackHandler(enabled = s.busy) { /* Tunggu operasi database selesai. */ }
    Page {
        Text(
            if (id == 0L) "Buat laporan" else "Ubah laporan #$id",
            style = MaterialTheme.typography.titleLarge
        )
        Text("Data latihan disimpan pada perangkat; belum dikirim ke kelurahan.")
        if (s.loading) CircularProgressIndicator()
        if (s.message != null) ErrorText(s.message)
        val enabled = s.editable && !s.busy && !s.loading
        DraftField(s.draft.title, "Judul", "judul", s.errors["title"], enabled) { value ->
            vm.change { it.copy(title = value) }
        }
        Text("Kategori", style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Validation.categories.forEach { c ->
                FilterChip(
                    s.draft.category == c,
                    { vm.change { it.copy(category = c) } },
                    enabled = enabled,
                    label = { Text(c) },
                    modifier = Modifier.testTag("kategori_$c")
                )
            }
        }
        s.errors["category"]?.let { ErrorText(it) }
        DraftField(
            s.draft.location,
            "Lokasi umum",
            "lokasi",
            s.errors["location"],
            enabled
        ) { value ->
            vm.change { it.copy(location = value) }
        }
        DraftField(
            s.draft.description,
            "Deskripsi",
            "deskripsi",
            s.errors["description"],
            enabled,
            multi = true
        ) { value -> vm.change { it.copy(description = value) } }
        Action(
            if (s.busy) "Menyimpan…" else "Simpan ke Perangkat",
            "simpan",
            enabled
        ) { vm.save() }
    }
}

@Composable
fun DetailScreen(user: User, s: DetailState, vm: DetailViewModel, edit: (Long) -> Unit) {
    var deleting by remember { mutableStateOf(false) }
    BackHandler(enabled = s.busy) { }
    Page {
        Text(
            "Rincian laporan",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("detail_title")
        )
        if (s.loading) CircularProgressIndicator()
        s.message?.let { ErrorText(it) }
        val r = s.row
        if (r == null && !s.loading) OutlinedButton(onClick = vm::reload) { Text("Muat ulang") }
        r?.let {
            InfoCard(r.title, "${r.category}\n${r.location}\nID ${r.id}\n${dateText(r.createdAt)}")
            Text("Status: ${r.status}", style = MaterialTheme.typography.titleMedium)
            Text(r.description, style = MaterialTheme.typography.bodyLarge)
            Text("Tersimpan lokal. Status merupakan simulasi tindak lanjut.")
            if (Policy.canEdit(user, r.ownerId, r.state())) {
                Action("Ubah laporan", "ubah", !s.busy) { edit(r.id) }
                OutlinedButton(
                    onClick = { deleting = true },
                    enabled = !s.busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hapus")
                ) { Text("Hapus laporan") }
            }
            if (Policy.canAdvance(user, r.state())) {
                Action(
                    "Ubah ke ${Policy.next(r.state()).name}",
                    "status",
                    !s.busy
                ) { vm.act(false) }
            }
            if (user.role == Role.WARGA && r.state() != Status.BARU)
                Text("Laporan yang sudah diproses tidak dapat diubah atau dihapus oleh warga.")
            if (s.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Hapus laporan?") },
        text = { Text("Catatan ini akan dihapus dari perangkat.") },
        confirmButton = {
            TextButton(
                onClick = {
                    deleting = false
                    vm.act(true)
                },
                modifier = Modifier.testTag("hapus_konfirmasi")
            ) { Text("Ya, hapus") }
        },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Batal") } }
    )
}
