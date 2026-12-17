package id.antasari.p06.wargahub.data

import id.antasari.p06.wargahub.domain.*
import id.antasari.p06.wargahub.security.AuthRepository
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ReportRepository(private val dao: ReportDao, private val auth: AuthRepository) {
    fun observe() = flow {
        val u = auth.session.value ?: throw AccessDenied()
        emitAll(dao.observe(u.id, u.role == Role.PETUGAS))
    }

    private suspend fun readable(u: User, id: Long): ReportEntity {
        val row = dao.get(id) ?: throw AccessDenied()
        if (!Policy.canRead(u, row.ownerId)) throw AccessDenied()
        return row
    }

    suspend fun get(id: Long) = auth.authorized { readable(it, id) }

    suspend fun forEdit(id: Long): ReportEntity? = auth.authorized { u ->
        if (id == 0L) {
            if (!Policy.canCreate(u)) throw AccessDenied()
            null
        } else {
            val r = readable(u, id)
            if (!Policy.canEdit(u, r.ownerId, r.state())) throw AccessDenied()
            r
        }
    }

    suspend fun save(id: Long, d: Draft): Long = auth.authorized { u ->
        require(Validation.errors(d).isEmpty()) { "Periksa isian laporan." }
        if (id == 0L) {
            if (!Policy.canCreate(u)) throw AccessDenied()
            dao.insert(
                ReportEntity(
                    ownerId = u.id,
                    title = d.title.trim(),
                    category = d.category,
                    location = d.location.trim(),
                    description = d.description.trim()
                )
            )
        } else {
            val r = readable(u, id)
            if (!Policy.canEdit(u, r.ownerId, r.state())) throw AccessDenied()
            check(
                dao.edit(
                    id,
                    u.id,
                    d.title.trim(),
                    d.category,
                    d.location.trim(),
                    d.description.trim()
                ) == 1
            ) { "Data berubah. Muat ulang." }
            id
        }
    }

    suspend fun delete(id: Long) = auth.authorized { u ->
        val r = readable(u, id)
        if (!Policy.canEdit(u, r.ownerId, r.state())) throw AccessDenied()
        check(dao.delete(id, u.id) == 1) { "Data berubah. Muat ulang." }
    }

    suspend fun advance(id: Long) = auth.authorized { u ->
        val r = readable(u, id)
        if (!Policy.canAdvance(u, r.state())) throw AccessDenied()
        check(dao.advance(id, r.status, Policy.next(r.state()).name) == 1) {
            "Data berubah. Muat ulang."
        }
    }
}
