package id.antasari.p06.wargahub.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import id.antasari.p06.wargahub.domain.*

@Composable
fun ReportsScreen(
    user: User,
    feed: Feed,
    newest: Boolean,
    add: () -> Unit,
    open: (Long) -> Unit,
    retry: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("SEMUA") }
    val rows = feed.rows.filter {
        (it.title.contains(search.trim(), true) || it.location.contains(search.trim(), true)) &&
            (filter == "SEMUA" || it.status == filter)
    }.let { if (newest) it else it.reversed() }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (user.role == Role.WARGA) "Laporan saya" else "Semua laporan",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.testTag("reports_title")
            )
        }
        item {
            OutlinedTextField(
                search,
                { search = it },
                singleLine = true,
                label = { Text("Cari judul atau lokasi") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search")
            )
        }
        item {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("SEMUA") + Status.entries.map { it.name }).forEach { value ->
                    FilterChip(
                        selected = filter == value,
                        onClick = { filter = value },
                        label = { Text(value) }
                    )
                }
            }
        }
        if (Policy.canCreate(user)) item { Action("Tambah Laporan", "tambah", click = add) }
        when {
            feed.loading -> item { CircularProgressIndicator() }
            feed.error != null -> item {
                ErrorText(feed.error)
                OutlinedButton(onClick = retry) { Text("Coba lagi") }
            }
            rows.isEmpty() -> item {
                InfoCard(
                    if (feed.rows.isEmpty()) "Belum ada laporan" else "Hasil tidak ditemukan",
                    if (feed.rows.isEmpty()) "Laporan tersimpan akan muncul di sini."
                    else "Ubah kata pencarian atau pilih status SEMUA."
                )
                if (feed.rows.isNotEmpty() || search.isNotBlank() || filter != "SEMUA") {
                    TextButton(onClick = {
                        search = ""
                        filter = "SEMUA"
                    }) { Text("Reset pencarian dan filter") }
                }
            }
            else -> items(rows, key = { it.id }) { r -> ReportCard(r) { open(r.id) } }
        }
    }
}
