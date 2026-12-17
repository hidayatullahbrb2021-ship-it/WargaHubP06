# WargaHub P06 — Praktikum 06 Pemrograman Mobile

Aplikasi Android native berbasis **Kotlin**, **Jetpack Compose**, dan **Material Design 3** sebagai **Minimum Viable Product (MVP) demonstrator lokal satu perangkat** untuk mencatat dan menindaklanjuti laporan warga dengan alur autentikasi demo, otorisasi berbasis peran dan kepemilikan di Repository, izin notifikasi kontekstual (`POST_NOTIFICATIONS`), serta perlindungan privasi data lokal.

---

## 1. Identitas Mahasiswa & Mata Kuliah

| Keterangan | Detail |
|---|---|
| **Nama** | Muhammad Hidayatullah |
| **NIM** | 240104040148 |
| **Kelas** | TI24A |
| **Mata Kuliah** | Praktikum Pemrograman Mobile (`PTI23043` • 1 SKS) |
| **Dosen Pengampu** | Muhayat, M.IT |
| **Proyek & Package** | `WargaHubP06` • `id.antasari.p06.wargahub` |

---

## 2. Lingkungan & Konfigurasi Proyek

| Komponen | Konfigurasi Aktual |
|---|---|
| **Gradle Wrapper** | `8.13` (`gradle-8.13-bin.zip`) |
| **Gradle JDK** | OpenJDK `21.0.11` (`jbr-21.0.11`, JVM target `17`) |
| **Android Gradle Plugin (AGP)** | `8.13.1` |
| **Kotlin & Compose Plugin** | `2.2.21` |
| **Compose BOM** | `2025.10.01` (Material 3) |
| **Activity / Lifecycle / Navigation** | `1.11.0` / `2.9.4` / `2.9.5` |
| **KSP / Room 3 / SQLite Driver** | `2.3.12` / `3.0.3` / `sqlite-framework:2.7.1` |
| **Android SDK** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` |
| **Espresso (`androidTest`)** | `3.7.0` (diselaraskan dengan `runner:1.7.0` untuk dukungan API 37) |
| **Perangkat Uji** | Android Emulator `Medium_Phone_API_37.0` (Android 17 / API 37, `1080x2400`, `font_scale 1.0` dan `1.3`) |

---

## 3. Cara Build, Menguji, dan Menjalankan

Jalankan perintah berikut dari direktori root `WargaHubP06/` (pastikan `JAVA_HOME` mengarah ke JDK 17/21, misalnya `C:\Users\Asus\.jdks\jbr-21.0.11`):

```powershell
# 1. Build APK debug
.\gradlew.bat assembleDebug

# 2. Jalankan Unit Test + Robolectric (PolicyAndValidationTest, RepositoryTest, ComposeHostTest)
.\gradlew.bat testDebugUnitTest

# 3. Jalankan Instrumentation UI Test pada emulator/perangkat aktif (NavigationUiTest)
.\gradlew.bat connectedDebugAndroidTest

# 4. Jalankan pemeriksaan Lint
.\gradlew.bat lintDebug
```

- **APK Debug Final**: `app/build/outputs/apk/debug/app-debug.apk` (`versionCode = 1`, `versionName = "1.0"`, build `17 Desember 2026`).
- **Skema Room**: `app/schemas/id.antasari.p06.wargahub.data.WargaDatabase/1.json`.

---

## 4. Akun Fixture Demo & Matriks Hak Akses

Aplikasi menggunakan kredensial fixture lokal (`DemoAccounts.kt`) dengan verifier `PBKDF2WithHmacSHA256` (120.000 iterasi). **Bukan layanan produksi dan bukan akun nyata.**

| Email Demo | Nama | Peran (`Role`) | Kata Sandi Latihan |
|---|---|---|---|
| `nadia@demo.local` | Nadia | `WARGA` | `Warga#062026` |
| `raka@demo.local` | Raka | `WARGA` | `Warga#062026` |
| `petugas@demo.local` | Petugas Demo | `PETUGAS` | `Warga#062026` |

- **WARGA**: Membuat laporan baru (`ownerId` diambil dari sesi di `ReportRepository`), membaca hanya miliknya, mengubah/menghapus hanya miliknya selama berstatus `BARU`, tidak boleh menaikkan status.
- **PETUGAS**: Membaca seluruh laporan di perangkat, tidak boleh membuat/mengubah isi/menghapus laporan, boleh menaikkan status satu arah `BARU -> DIPROSES -> SELESAI`.
- **Tanpa Sesi**: Seluruh akses ke `ReportRepository` ditolak (`AccessDenied`).

---

## 5. Fitur & Arsitektur (`Compose -> ViewModel -> Repository -> DAO/Room`)

1. **Alur Layar & Navigasi (`AppNavigation.kt`)**:
   - `WargaRoot` memisahkan `GuestGraph` (*Halaman Depan* + *Login*) dan `MainGraph` (*Beranda*, *Laporan*, *Layanan*, *Akun*, plus *Formulir* `form/{id}` dan *Rincian* `detail/{id}`) menggunakan `key(user?.id ?: "guest")` sehingga saat logout seluruh graph terlindungi dibuang.
2. **Alur Data & Otorisasi (`ViewModels.kt` -> `ReportRepository.kt` -> `ReportDao.kt`)**:
   - UI hanya mengirim niat (simpan, hapus, naikkan status). `ViewModel` menjaga state loading/busy/error/done di `viewModelScope` tanpa memegang `Activity`/`NavController`.
   - `ReportRepository` membungkus seluruh operasi dalam `auth.authorized { ... }` (dilindungi `Mutex`), memeriksa `Policy.canCreate` / `canRead` / `canEdit` / `canAdvance`, memvalidasi `Draft` via `Validation.errors`, dan memeriksa jumlah baris SQL (`== 1`).
   - `ReportDao` menjalankan query SQL terfilter (`ownerId = :owner` untuk warga; `WHERE id=:id AND ownerId=:owner AND status='BARU'` untuk edit/hapus) pada database `wargahub-p06.db`.
3. **Alur Sesi, Preferensi, dan Permission (`AuthRepository.kt`, `Preferences.kt`, `Notifier.kt`)**:
   - Sesi (`_session: MutableStateFlow<User?>`) hanya disimpan di memori dan hilang saat logout atau *force stop*.
   - Tema gelap, urutan ID terbaru, dan pilihan notifikasi disimpan di `wargahub_p06_preferences.xml` via `commit()` pada `Dispatchers.IO`.
   - Izin `POST_NOTIFICATIONS` baru diminta setelah pengguna mengaktifkan switch notifikasi dan menyetujui dialog penjelasan pada tab *Akun*; menolak izin tidak menghalangi CRUD. Notifikasi hanya menampilkan pesan umum dengan `VISIBILITY_SECRET` tanpa judul/lokasi/pemilik laporan.

---

## 6. Lingkup Lokal & Keterbatasan

- Demonstrator lokal satu perangkat; tidak ada server, registrasi publik, reset kata sandi, sinkronisasi, kamera, kontak, GPS, maupun izin `INTERNET`.
- Auto Backup dan Device Transfer dinonaktifkan (`allowBackup="false"`, `data_extraction_rules.xml`), namun penyimpanan privat aplikasi bukan enkripsi basis data.
- Jalur **M22 (perangkat/emulator API 26–32)** belum diuji secara runtime karena lingkungan hanya memiliki emulator API 37 (`Medium_Phone_API_37.0`); rincian lihat [docs/hasil-uji.md](docs/hasil-uji.md).

---

## 7. Bukti Pengujian, Debugging, dan Refleksi

- **Hasil Pengujian Aktual & Keputusan MVP**: [docs/hasil-uji.md](docs/hasil-uji.md)
- **Catatan Debugging & Temuan–Perbaikan**: [docs/debugging.md](docs/debugging.md)
- **Tangkapan Layar**: folder [screenshots/](screenshots/) (20 bukti layar mencakup halaman depan, dialog privasi, login error, empat tab, validasi form, CRUD warga, isolasi antar-warga, aksi petugas, penguncian status `SELESAI`, tema gelap, izin notifikasi ditolak/diizinkan/dicabut, serta mode landscape & font besar `1.3`).

### Ringkasan Jawaban Pertanyaan Refleksi (Bagian 9.4)

1. **Perbedaan autentikasi, otorisasi, dan permission Android pada WargaHub**:
   - *Autentikasi* (`AuthRepository.login`) memverifikasi identitas akun demo yang masuk; *otorisasi* (`Policy` dan `ReportRepository`) memeriksa tindakan apa yang boleh dilakukan oleh pemegang sesi terhadap suatu record (`role`, `ownerId`, `status`); *permission Android* (`POST_NOTIFICATIONS`) adalah izin sistem operasi untuk menampilkan notifikasi dan tidak pernah mengubah hak peran aplikasi.
2. **Mengapa role tidak diambil dari checkbox login atau `SharedPreferences`?**
   - Karena input UI atau preferensi lokal tidak merepresentasikan identitas terverifikasi dan mudah dimanipulasi/bergeser; peran harus berasal dari daftar akun terverifikasi saat login (`DemoAccounts`) dan disimpan pada sesi terproteksi di memori.
3. **Bagaimana Repository tetap menolak ID akun lain walaupun route dapat dimanipulasi?**
   - Route navigasi (`detail/{id}`, `form/{id}`) hanya mengirim angka `Long`. Sebelum membaca atau menulis, `ReportRepository` selalu memanggil `auth.authorized` lalu memeriksa `Policy.canRead`/`canEdit` terhadap `row.ownerId` dan `session.value`, ditambah klausa `WHERE id=:id AND ownerId=:owner AND status='BARU'` pada query `ReportDao`.
4. **Mengapa kata sandi tidak memakai `rememberSaveable`, sedangkan draf form berada pada ViewModel?**
   - Kata sandi adalah kredensial sensitif yang tidak boleh diserialisasi ke `savedInstanceState` saat proses disimpan sementara; sebaliknya draf laporan bukan kredensial dan perlu bertahan melewati perubahan konfigurasi (rotasi layar) melalui `FormViewModel`.
5. **Apa yang hilang dan tetap ada setelah rotasi, logout, *force stop*, dan *Clear storage*?**
   - *Rotasi*: UI dibuat ulang, sesi, draf form di ViewModel, preferensi, dan data Room tetap ada. *Logout*: sesi memori (`_session`) & notifikasi aktif dihapus, sedangkan data Room dan preferensi tetap ada. *Force stop*: seluruh state memori (sesi & draf yang belum disimpan) hilang sehingga perlu login ulang, sementara data Room dan preferensi tetap pulih dari disk. *Clear storage*: seluruh data privat (database Room & `SharedPreferences`) ikut terhapus.
6. **Mengapa notifikasi yang gagal tidak boleh dianggap sebagai laporan gagal disimpan?**
   - Karena penulisan laporan ke database Room sudah berhasil lebih dahulu; notifikasi hanyalah umpan balik tambahan opsional, sehingga di `FormViewModel.save()` pemanggilan `notifier.send()` dibungkus `try/catch` terpisah agar kegagalan/penolakan izin notifikasi tidak membatalkan status sukses penyimpanan.
7. **Bagaimana `Theme`, `Typography`, `Shapes`, dan komponen bersama membentuk UI konsisten?**
   - `WargaTheme` mendefinisikan palet `Light`/`Dark`, skala tipografi, dan sudut bentuk sekali di akar aplikasi, sedangkan `Page`, `InfoCard`, `Action`, dan `ErrorText` memakai token `MaterialTheme` tersebut secara seragam di semua layar tanpa menduplikasi nilai warna/ukuran.
8. **Bukti apa yang masih diperlukan sebelum aplikasi layak disebut MVP produksi?**
   - Autentikasi server nyata (mis. token/Credential Manager terverifikasi), otorisasi peran/kepemilikan di sisi server dan audit akses, enkripsi/kebijakan retensi data yang tervalidasi, serta pengujian menyeluruh di seluruh rentang API sasaran termasuk API 26–32 dan skenario jaringan/error produksi.
