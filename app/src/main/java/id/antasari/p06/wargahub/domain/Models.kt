package id.antasari.p06.wargahub.domain

enum class Role { WARGA, PETUGAS }

data class User(val id: String, val name: String, val email: String, val role: Role)

enum class Status { BARU, DIPROSES, SELESAI }

data class Draft(
    val title: String = "",
    val category: String = "",
    val location: String = "",
    val description: String = ""
)

object Validation {
    val categories = listOf("Jalan", "Sampah", "Lampu", "Drainase", "Lainnya")

    fun errors(d: Draft): Map<String, String> = buildMap {
        if (d.title.trim().length !in 5..100) put("title", "Judul 5–100 karakter.")
        if (d.category !in categories) put("category", "Pilih kategori laporan.")
        if (d.location.trim().length !in 3..80) put("location", "Lokasi 3–80 karakter.")
        if (d.description.trim().length !in 20..500)
            put("description", "Deskripsi 20–500 karakter.")
    }
}

class AccessDenied : IllegalStateException("Akses ditolak atau laporan tidak tersedia.")

object Policy {
    fun canCreate(u: User) = u.role == Role.WARGA
    fun canRead(u: User, owner: String) = u.role == Role.PETUGAS || u.id == owner
    fun canEdit(u: User, owner: String, status: Status) =
        u.role == Role.WARGA && u.id == owner && status == Status.BARU
    fun canAdvance(u: User, status: Status) =
        u.role == Role.PETUGAS && status != Status.SELESAI
    fun next(status: Status): Status = when (status) {
        Status.BARU -> Status.DIPROSES
        Status.DIPROSES -> Status.SELESAI
        Status.SELESAI -> throw IllegalStateException("Status sudah selesai.")
    }
}
