package id.antasari.p06.wargahub.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import id.antasari.p06.wargahub.data.ReportEntity
import id.antasari.p06.wargahub.domain.*
import java.text.DateFormat
import java.util.Date

fun dateText(value: Long): String = DateFormat.getDateTimeInstance(
    DateFormat.MEDIUM,
    DateFormat.SHORT
).format(Date(value))

@Composable
fun ReportCard(r: ReportEntity, open: () -> Unit) {
    Card(
        onClick = open,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_${r.id}")
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(r.title, style = MaterialTheme.typography.titleMedium)
            Text("${r.category} · ${r.location}")
            SuggestionChip(onClick = open, label = { Text(r.status) })
            Text("ID ${r.id} · ${dateText(r.createdAt)}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun HomeScreen(
    user: User,
    feed: Feed,
    add: () -> Unit,
    list: () -> Unit,
    open: (Long) -> Unit,
    retry: () -> Unit
) {
    Page {
        Text(
            "Halo, ${user.name}",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.testTag("home_title")
        )
        InfoCard(
            "Ruang ${user.role.name.lowercase()}",
            if (user.role == Role.WARGA) "Laporan Anda tersimpan pada perangkat ini."
            else "Tindak lanjut di sini adalah simulasi, bukan proses kelurahan daring."
        )
        when {
            feed.loading -> CircularProgressIndicator()
            feed.error != null -> {
                ErrorText(feed.error)
                OutlinedButton(onClick = retry) { Text("Coba lagi") }
            }
            else -> {
                InfoCard(
                    "Total laporan: ${feed.rows.size}",
                    "Baru: ${feed.rows.count { it.status == "BARU" }}\n" +
                        "Diproses: ${feed.rows.count { it.status == "DIPROSES" }}\n" +
                        "Selesai: ${feed.rows.count { it.status == "SELESAI" }}"
                )
                if (Policy.canCreate(user)) Action("Buat Laporan", "buat", click = add)
                OutlinedButton(
                    onClick = list,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Lihat semua laporan") }
                Text("Laporan terbaru", style = MaterialTheme.typography.titleLarge)
                if (feed.rows.isEmpty()) Text("Belum ada laporan. Mulai dengan catatan fiktif pertama.")
                feed.rows.take(3).forEach { r -> ReportCard(r) { open(r.id) } }
            }
        }
    }
}

data class ServiceInfo(val title: String, val body: String)

private val services = listOf(
    ServiceInfo(
        "Panduan laporan",
        "Tulis judul yang jelas, kategori, lokasi umum, dan deskripsi faktual. " +
            "Gunakan data fiktif dalam praktikum. Tekan Simpan ke Perangkat setelah isian lengkap."
    ),
    ServiceInfo(
        "Alur tindak lanjut",
        "Warga membuat laporan BARU. Petugas demo mengubahnya menjadi " +
            "DIPROSES lalu SELESAI. Semua perubahan terjadi pada database perangkat yang sama."
    ),
    ServiceInfo(
        "Pertanyaan umum",
        "Tidak ada biaya atau pendaftaran akun. Akun demo ditentukan modul. " +
            "Fitur utama dapat dipakai tanpa internet. Data dapat hilang bila penyimpanan aplikasi dihapus."
    ),
    ServiceInfo(
        "Bantuan penggunaan",
        "Jika login gagal, periksa akun demo. Jika laporan tidak terlihat, " +
            "periksa akun yang aktif, pencarian, dan filter status. Catat error tanpa merekam kata sandi."
    )
)

@Composable
fun ServicesScreen() {
    var selected by remember { mutableStateOf<ServiceInfo?>(null) }
    Page {
        Text(
            "Layanan dan panduan",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.testTag("services_title")
        )
        Text("Informasi bantuan lokal untuk memakai WargaHub.")
        services.forEach { s ->
            Card(onClick = { selected = s }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.title, style = MaterialTheme.typography.titleMedium)
                    Text("Buka panduan", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
    selected?.let { s ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(s.title) },
            text = { Text(s.body) },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Tutup") } }
        )
    }
}
