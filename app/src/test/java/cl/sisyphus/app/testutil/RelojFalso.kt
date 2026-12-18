package cl.sisyphus.app.testutil

import cl.sisyphus.app.core.time.RelojConfiable
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Reloj controlado por la prueba. Por defecto: jueves 24-09-2026 15:10 en Santiago (hora del wireframe). */
class RelojFalso(
    var instante: Instant = local(2026, 9, 24, 15, 10),
    private val zonaId: ZoneId = SANTIAGO,
) : RelojConfiable {
    override fun ahora(): Instant = instante

    override fun zona(): ZoneId = zonaId

    override fun esConfiable(): Boolean = true

    fun avanzar(d: Duration) {
        instante = instante.plus(d)
    }

    companion object {
        val SANTIAGO: ZoneId = ZoneId.of("America/Santiago")

        fun local(a: Int, m: Int, d: Int, h: Int, min: Int): Instant =
            LocalDateTime.of(a, m, d, h, min).atZone(SANTIAGO).toInstant()
    }
}
