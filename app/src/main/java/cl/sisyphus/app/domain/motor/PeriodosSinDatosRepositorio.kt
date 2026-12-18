package cl.sisyphus.app.domain.motor

import androidx.room.withTransaction
import cl.sisyphus.app.core.contracts.PeriodosSinDatosContract
import cl.sisyphus.app.core.database.SisyphusDatabase
import cl.sisyphus.app.core.database.motor.PeriodoSinDatosEntity
import cl.sisyphus.app.core.model.MotivoSinDatos
import cl.sisyphus.app.core.model.PeriodoSinDatos
import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ámbito: Francisco. Dueño de `periodo_sin_datos` (F2). Los períodos se **fusionan** cuando se tocan o solapan, así
 * nunca hay dos filas para el mismo hueco aunque lo informen el Vigilante y el RegistradorUso de Alvaro.
 */
class PeriodosSinDatosRepositorio(
    private val db: SisyphusDatabase,
    private val reloj: RelojConfiable,
) : PeriodosSinDatosContract {
    private val dao = db.periodoSinDatosDao()

    override fun entre(desde: Instant, hasta: Instant): Flow<List<PeriodoSinDatos>> =
        dao.observarEntre(desde.toEpochMilli(), hasta.toEpochMilli()).map { l -> l.map { it.aDominio() } }

    override suspend fun coberturaDe(desde: Instant, hasta: Instant): Duration {
        val d = desde.toEpochMilli()
        val h = hasta.toEpochMilli()
        val ahora = reloj.ahora().toEpochMilli()
        return dao.entre(d, h).sumOf { p ->
            val fin = minOf(p.fin ?: ahora, h)
            (fin - maxOf(p.inicio, d)).coerceAtLeast(0)
        }.milliseconds
    }

    override fun abierto(): Flow<PeriodoSinDatos?> = dao.observarAbierto().map { it?.aDominio() }

    override fun ultimo(): Flow<PeriodoSinDatos?> = dao.observarUltimo().map { it?.aDominio() }

    override suspend fun reportar(inicio: Instant, fin: Instant, motivo: MotivoSinDatos) {
        require(!fin.isBefore(inicio)) { "fin antes de inicio" }
        db.withTransaction {
            var i = inicio.toEpochMilli()
            var f = fin.toEpochMilli()
            // Lo que cae dentro del período abierto ya está cubierto por él.
            dao.abierto()?.let { abierto ->
                if (i >= abierto.inicio) return@withTransaction
                f = minOf(f, abierto.inicio)
            }
            val tocados = dao.cerradosQueTocan(i, f)
            // P34: al fusionar gana el motivo más grave; si el usuario desactivó Sisyphus en parte del hueco, el
            // hueco completo es voluntario (p. ej. Forzar detención informa SERVICIO_DETENIDO y PERMISO_REVOCADO).
            val motivoFinal = (tocados.map { it.motivo } + motivo).maxBy { prioridad(it) }
            tocados.forEach { i = minOf(i, it.inicio); f = maxOf(f, it.fin!!) }
            if (tocados.isNotEmpty()) dao.eliminar(tocados.map { it.id })
            dao.insertar(PeriodoSinDatosEntity(inicio = i, fin = f, motivo = motivoFinal))
        }
    }

    private fun prioridad(m: MotivoSinDatos) = when (m) {
        MotivoSinDatos.SERVICIO_DETENIDO -> 0
        MotivoSinDatos.DISPOSITIVO_APAGADO -> 1
        MotivoSinDatos.PERMISO_REVOCADO -> 2
    }

    /** Abre un período (p. ej. permiso revocado). Si ya hay uno abierto no hace nada. */
    suspend fun abrir(inicio: Instant, motivo: MotivoSinDatos) {
        db.withTransaction {
            if (dao.abierto() == null) dao.insertar(PeriodoSinDatosEntity(inicio = inicio.toEpochMilli(), fin = null, motivo = motivo))
        }
    }

    suspend fun cerrarAbierto(fin: Instant) {
        db.withTransaction {
            val abierto = dao.abierto() ?: return@withTransaction
            dao.eliminar(listOf(abierto.id))
            reportar(Instant.ofEpochMilli(abierto.inicio), maxOf(fin, Instant.ofEpochMilli(abierto.inicio)), abierto.motivo)
        }
    }

    private fun PeriodoSinDatosEntity.aDominio() =
        PeriodoSinDatos(id, Instant.ofEpochMilli(inicio), fin?.let(Instant::ofEpochMilli), motivo)
}
