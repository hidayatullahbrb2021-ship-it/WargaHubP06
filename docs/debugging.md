# Catatan Debugging dan Temuan–Perbaikan WargaHub P06

Dokumentasi ini disusun mengikuti format Bagian 7.2 Modul Praktikum 06 (`langkah reproduksi -> hasil yang diharapkan -> hasil aktual -> bukti aman -> dugaan penyebab -> pemeriksaan -> perbaikan -> hasil uji ulang`).

---

## 1. Eksperimen Reproduksi Bug Validasi Terkendali (Langkah 6.L.4)

- **Langkah Reproduksi**:
  1. Mengubah sementara batas panjang minimum judul pada `app/src/main/java/id/antasari/p06/wargahub/domain/Models.kt` dari `5..100` menjadi `4..100`.
  2. Menjalankan unit test `.\gradlew.bat testDebugUnitTest --tests "id.antasari.p06.wargahub.PolicyAndValidationTest.validationBoundaries"`.
- **Hasil yang Diharapkan**:
  - Ketika kode benar (`5..100`), judul 4 karakter (`"1234"`) ditolak sehingga `Validation.errors(...)` memiliki key `"title"` dan test lulus. Pada eksperimen bug `4..100`, test seharusnya gagal mendeteksi pelanggaran batas minimum.
- **Hasil Aktual**:
  - Tugas `:app:testDebugUnitTest` **GAGAL** (`1 test completed, 1 failed`).
- **Bukti Aman**:
  ```text
  PolicyAndValidationTest > validationBoundaries FAILED
      java.lang.AssertionError
          at org.junit.Assert.fail(Assert.java:87)
          at org.junit.Assert.assertTrue(Assert.java:42)
          at org.junit.Assert.assertTrue(Assert.java:53)
          at id.antasari.p06.wargahub.PolicyAndValidationTest.validationBoundaries(PolicyAndValidationTest.kt:44)
  ```
- **Dugaan Penyebab**:
  - Operator rentang `4..100` menganggap panjang judul `4` valid sehingga `errors` tidak berisi key `"title"`.
- **Pemeriksaan**:
  - Memeriksa baris 20 `Models.kt` (`if (d.title.trim().length !in 4..100)`) vs asersi baris 44 `PolicyAndValidationTest.kt` (`assertTrue(Validation.errors(valid.copy(title="1234")).containsKey("title"))`).
- **Perbaikan**:
  - Memulihkan kondisi pada `Models.kt` menjadi `if (d.title.trim().length !in 5..100) put("title", "Judul 5–100 karakter.")`.
- **Hasil Uji Ulang**:
  - `.\gradlew.bat testDebugUnitTest --rerun-tasks` selesai sukses (`BUILD SUCCESSFUL`); seluruh 15 unit test (`PolicyAndValidationTest` 5, `RepositoryTest` 6, `ComposeHostTest` 4) lulus.

---

## 2. Temuan & Perbaikan Teknis: Kegagalan `NavigationUiTest` pada Emulator Android 17 (API 37)

- **Langkah Reproduksi**:
  - Menjalankan `.\gradlew.bat connectedDebugAndroidTest` pada emulator `Medium_Phone_API_37.0` (Android 17 / API 37) dengan dependensi awal `app/build.gradle.kts`.
- **Hasil yang Diharapkan**:
  - Keempat skenario UI instrumentasi pada `NavigationUiTest` berjalan dan lulus di emulator.
- **Hasil Aktual**:
  - Keempat test (`emptyFormShowsValidation`, `createEditDeleteThroughUi`, `fourTabsAndLogout`, `badLoginStaysOutsideProtectedPages`) gagal langsung dalam ~0.3 detik sebelum interaksi UI berjalan.
- **Bukti Aman**:
  ```text
  java.lang.RuntimeException: java.util.concurrent.ExecutionException: java.lang.RuntimeException: java.lang.NoSuchMethodException: android.hardware.input.InputManager.getInstance []
      at androidx.test.espresso.base.InputManagerEventInjectionStrategy.initialize(InputManagerEventInjectionStrategy.java:28)
  ```
- **Dugaan Penyebab**:
  - `androidx.compose.ui:ui-test-junit4` dari Compose BOM `2025.10.01` menarik `androidx.test.espresso:espresso-core` versi lama secara transitif, yang masih menggunakan refleksi `InputManager.getInstance()` (metode internal yang sudah dihapus pada Android terbaru/API 37).
- **Pemeriksaan**:
  - Menjalankan `.\gradlew.bat :app:dependencies --configuration debugAndroidTestRuntimeClasspath | Select-String "espresso"`, yang mengonfirmasi bahwa versi yang terpasang adalah `androidx.test.espresso:espresso-core:3.5.0`, sementara `androidx.test:runner:1.7.0` dan `androidx.test.ext:junit:1.3.0` sudah memakai generasi AndroidX Test `1.7.0`.
- **Perbaikan**:
  - Menambahkan `androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")` pada `app/build.gradle.kts` agar versi Espresso selaras dengan `runner:1.7.0` dan mendukung API 37 tanpa mengubah versi acuan AGP, Kotlin, Compose BOM, Navigation, maupun Room 3.
- **Hasil Uji Ulang**:
  - Menjalankan ulang `.\gradlew.bat connectedDebugAndroidTest` pada `Medium_Phone_API_37.0`: **4/4 test lulus** (`0 failed`, `0 skipped`, durasi `53.998s` pada run final).

---

## 3. Temuan & Perbaikan Usability: Tombol `"Reset pencarian dan filter"` Tampil pada Kondisi Database Kosong (`M05`)

- **Langkah Reproduksi**:
  - Memasang aplikasi pada kondisi bersih (`adb shell pm clear id.antasari.p06.wargahub`), login sebagai Nadia (`nadia@demo.local`), lalu membuka tab **Laporan**.
- **Hasil yang Diharapkan**:
  - Ketika belum ada laporan sama sekali dan pengguna belum mengetik pencarian ataupun mengubah filter dari `SEMUA`, layar hanya menampilkan pesan kondisi kosong (*"Belum ada laporan"*) dan aksi *Tambah Laporan*, tanpa tombol reset filter yang tidak relevan.
- **Hasil Aktual**:
  - Sebelum perbaikan, layar menampilkan kartu `"Belum ada laporan"` sekaligus tombol `"Reset pencarian dan filter"` di bawahnya meskipun kolom pencarian kosong dan chip `SEMUA` sudah aktif.
- **Bukti Aman**:
  - Tangkapan layar awal `M05` memperlihatkan tombol `TextButton("Reset pencarian dan filter")` tepat di bawah kartu `"Belum ada laporan"`.
- **Dugaan Penyebab**:
  - Pada `app/src/main/java/id/antasari/p06/wargahub/ui/ReportsScreen.kt`, cabang `rows.isEmpty()` merender `TextButton("Reset pencarian dan filter")` secara tanpa syarat, bukan hanya saat ada hasil yang tersembunyi oleh pencarian/filter.
- **Perbaikan**:
  - Membungkus tombol reset pada `ReportsScreen.kt` dengan kondisi:
    ```kotlin
    if (feed.rows.isNotEmpty() || search.isNotBlank() || filter != "SEMUA") {
        TextButton(onClick = {
            search = ""
            filter = "SEMUA"
        }) { Text("Reset pencarian dan filter") }
    }
    ```
- **Hasil Uji Ulang**:
  - Diuji ulang pada emulator dengan instalasi bersih (M05): tombol `"Reset pencarian dan filter"` tidak lagi tampil saat basis data kosong (`m05_laporan_kosong.png` terbarui). Saat data ada dan pencarian/filter menghasilkan 0 kecocokan (M08), tombol reset tetap tampil dan mengembalikan daftar lengkap. Seluruh `assembleDebug`, `testDebugUnitTest` (15/15), `lintDebug` (0 errors), dan `connectedDebugAndroidTest` (4/4) lulus pasca-perbaikan.

---

## 4. Catatan Pengamatan Sistem: Perilaku `pm revoke` vs Sesi Memori (`M21`)

- **Pengamatan**: Saat pengujian M21 mencabut izin `POST_NOTIFICATIONS` melalui `adb shell pm revoke id.antasari.p06.wargahub android.permission.POST_NOTIFICATIONS`, sistem operasi Android otomatis menghentikan proses aplikasi sehingga aplikasi kembali ke halaman depan (*Mulai*) saat dibuka kembali.
- **Analisis**: Ini bukan bug, melainkan rancangan keamanan Android (menghentikan proses ketika izin dicabut) yang berinteraksi konsisten dengan kebijakan privasi WargaHub P06: sesi hanya hidup di memori (`AuthRepository`), sehingga setelah proses berhenti pengguna wajib login ulang sementara laporan Room dan preferensi tetap tersimpan di disk. Setelah login ulang dan membuka tab *Akun*, status terbarui aman menjadi `"Notifikasi sistem belum aktif. Fitur utama tetap tersedia."` tanpa crash.
