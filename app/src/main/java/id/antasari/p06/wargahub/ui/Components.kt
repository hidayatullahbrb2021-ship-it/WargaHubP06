package id.antasari.p06.wargahub.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

@Composable
fun InfoCard(title: String, text: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun Action(text: String, tag: String, enabled: Boolean = true, click: () -> Unit) {
    Button(
        onClick = click,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag(tag)
    ) { Text(text) }
}

@Composable
fun ErrorText(text: String, tag: String = "error") {
    Text(
        "Perhatian: $text",
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier
            .testTag(tag)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}

const val PRIVACY = """WargaHub P06 adalah simulasi layanan pada satu perangkat.
Akun demo bukan identitas warga terverifikasi. Laporan disimpan di database privat aplikasi;
semua akun demo berbagi perangkat ini. Warga hanya melihat laporannya melalui aturan aplikasi,
sedangkan petugas demo dapat membaca semua laporan dan memperbarui status simulasi.
Gunakan data fiktif; jangan menulis NIK, kata sandi, alamat rumah rinci, atau data sensitif.
Aplikasi tidak mengirim data ke server. Tidak ada akses kamera, kontak, lokasi, atau galeri.
Izin notifikasi bersifat pilihan. Notifikasi hanya berisi pesan umum tanpa isi laporan.
Tema, urutan, dan pilihan notifikasi disimpan pada perangkat; kata sandi dan sesi tidak disimpan.
Logout mengakhiri sesi, tetapi tidak menghapus laporan. Warga dapat menghapus laporan miliknya
yang berstatus BARU. Status setelah itu merupakan simulasi tindak lanjut pada perangkat ini.
Force stop mengakhiri sesi; login ulang diperlukan. Clear storage/uninstall dapat menghapus data.
Penyimpanan privat bukan enkripsi database dan bukan pengganti otorisasi server.
"""

@Composable
fun PrivacyDialog(close: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Privasi dan batas simulasi") },
        text = {
            Text(
                PRIVACY,
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            )
        },
        confirmButton = { TextButton(onClick = close) { Text("Tutup") } }
    )
}
