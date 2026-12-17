package cl.sisyphus.app.feature.inicio

import cl.sisyphus.app.core.model.EstadoGamificacion
import cl.sisyphus.app.core.model.EstadoRocky

/** Datos del wireframe para previews y pruebas. */
object EjemplosInicio {
    private val rocky = EstadoGamificacion(5, 9, EstadoRocky.SUBE, "Rocky va subiendo", "Vas cumpliendo tus reglas.")
    private val base = InicioUiState(cargando = false, fecha = "Jueves, 24 de septiembre", gamificacion = rocky)

    val enCurso = base.copy(
        enCurso = BloqueEnCursoUi(1, 2, "Estudio para certamen", "PERFIL ESTUDIO", "14:30 – 16:30", false, 0.33f, "40 min de 2 h", "33%", 2),
        despues = "Después: Trabajo en grupo · 17:00 · perfil General",
    )
    val bloqueRapido = base.copy(
        enCurso = BloqueEnCursoUi(2, 2, "Estudio (45 min)", "BLOQUE RÁPIDO · PERFIL ESTUDIO", "15:10 – 15:55", false, 0f, "Recién empieza", "0%", 2),
        despues = "Después: Estudio para certamen · 16:30 · perfil Estudio",
    )
    val tiempoLibre = base.copy(
        enCurso = BloqueEnCursoUi(3, 1, "Almuerzo", "TIEMPO LIBRE", "13:00 – 14:00", true, 0.5f, "Tus apps no se restringen hasta las 14:00", "50%", 0),
    )
    val soloSiguiente = base.copy(despues = "Después: Trabajo en grupo · 17:00 · perfil General")
    val sinBloques = base
    val permisoRevocado = enCurso.copy(
        aviso = AvisoUi("Sisyphus no está vigilando", "Está desactivado desde las 14:50. Los bloques de este tramo cuentan como incumplidos.", true),
    )
}
