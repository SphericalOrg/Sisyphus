package cl.sisyphus.app.core.database

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Reglas de integridad que Room no permite declarar en las entidades, más los datos semilla.
 *
 * SQLite no deja agregar CHECK a una tabla ya creada y Room compara los índices al validar migraciones, así que las
 * reglas se escriben como **triggers** (Room no los valida). Decisión P6. Si se agrega una migración, hay que volver
 * a crear estos triggers en ella.
 */
object ReglasIntegridad : RoomDatabase.Callback() {
    val TRIGGERS = listOf(
        // ocurrencia_bloque: CHECK (fin > inicio)
        """CREATE TRIGGER IF NOT EXISTS ck_ocurrencia_fin_ins BEFORE INSERT ON ocurrencia_bloque
           WHEN NEW.fin <= NEW.inicio BEGIN SELECT RAISE(ABORT, 'ocurrencia_bloque: fin debe ser mayor que inicio'); END""",
        """CREATE TRIGGER IF NOT EXISTS ck_ocurrencia_fin_upd BEFORE UPDATE OF inicio, fin ON ocurrencia_bloque
           WHEN NEW.fin <= NEW.inicio BEGIN SELECT RAISE(ABORT, 'ocurrencia_bloque: fin debe ser mayor que inicio'); END""",
        // periodo_sin_datos: fin >= inicio y un solo período abierto
        """CREATE TRIGGER IF NOT EXISTS ck_periodo_fin BEFORE INSERT ON periodo_sin_datos
           WHEN NEW.fin IS NOT NULL AND NEW.fin < NEW.inicio
           BEGIN SELECT RAISE(ABORT, 'periodo_sin_datos: fin anterior al inicio'); END""",
        """CREATE TRIGGER IF NOT EXISTS uq_periodo_abierto BEFORE INSERT ON periodo_sin_datos
           WHEN NEW.fin IS NULL AND EXISTS (SELECT 1 FROM periodo_sin_datos WHERE fin IS NULL)
           BEGIN SELECT RAISE(ABORT, 'periodo_sin_datos: ya hay un período abierto'); END""",
        // cambio_programado: columnas obligatorias según la entidad
        """CREATE TRIGGER IF NOT EXISTS ck_cambio_entidad BEFORE INSERT ON cambio_programado
           WHEN (NEW.entidad = 'PERFIL_APP' AND (NEW.perfil_id IS NULL OR NEW.aplicacion_id IS NULL))
             OR (NEW.entidad = 'LIMITE_DIARIO' AND (NEW.aplicacion_id IS NULL OR NEW.dia_semana IS NULL))
             OR (NEW.entidad = 'PERFIL' AND NEW.perfil_id IS NULL)
           BEGIN SELECT RAISE(ABORT, 'cambio_programado: faltan columnas para la entidad'); END""",
        // cambio_programado: un solo PENDIENTE por dato (el gestor cancela el anterior antes de insertar)
        """CREATE TRIGGER IF NOT EXISTS uq_cambio_pendiente BEFORE INSERT ON cambio_programado
           WHEN NEW.estado = 'PENDIENTE' AND EXISTS (
             SELECT 1 FROM cambio_programado c WHERE c.estado = 'PENDIENTE' AND c.entidad = NEW.entidad
               AND c.campo = NEW.campo AND IFNULL(c.perfil_id, -1) = IFNULL(NEW.perfil_id, -1)
               AND IFNULL(c.aplicacion_id, -1) = IFNULL(NEW.aplicacion_id, -1)
               AND IFNULL(c.dia_semana, -1) = IFNULL(NEW.dia_semana, -1))
           BEGIN SELECT RAISE(ABORT, 'cambio_programado: ya hay un pendiente para ese dato'); END""",
        // limite_diario (Alvaro): día 1..7 y minutos >= 0
        """CREATE TRIGGER IF NOT EXISTS ck_limite_valores BEFORE INSERT ON limite_diario
           WHEN NEW.dia_semana NOT BETWEEN 1 AND 7 OR NEW.minutos < 0
           BEGIN SELECT RAISE(ABORT, 'limite_diario: día o minutos inválidos'); END""",
        // configuracion: fila única
        """CREATE TRIGGER IF NOT EXISTS ck_configuracion_unica BEFORE INSERT ON configuracion
           WHEN NEW.id != 1 BEGIN SELECT RAISE(ABORT, 'configuracion: solo existe la fila 1'); END""",
    )

    /** Semillas del plan general §3 que necesita el motor. Colores = Palette del design system. */
    val SEMILLAS = listOf(
        """INSERT INTO perfil (id, nombre, icono, color, nivel_por_defecto, notif_por_defecto, creado_en, actualizado_en)
           VALUES (1, 'General', 'escudo', ${0xFF6A849C.toInt()}, 'PERMITIDA', 1, 0, 0)""",
        """INSERT INTO perfil (id, nombre, icono, color, nivel_por_defecto, notif_por_defecto, creado_en, actualizado_en)
           VALUES (2, 'Estudio', 'estudio', ${0xFF075997.toInt()}, 'PERMITIDA', 0, 0, 0)""",
        """INSERT INTO perfil (id, nombre, icono, color, nivel_por_defecto, notif_por_defecto, creado_en, actualizado_en)
           VALUES (3, 'Sueño', 'luna', ${0xFF103B5B.toInt()}, 'BLOQUEO_TOTAL', 0, 0, 0)""",
        """INSERT INTO calendario (id, origen, nombre, sincronizar) VALUES (1, 'SISYPHUS', 'Sisyphus', 1)""",
        """INSERT INTO configuracion (id, perfil_predeterminado_id, modo_estricto, escala_grises, opacidad_gris,
           espera_friccion_seg, sesion_autorizada_min, onboarding_completo, actualizado_en)
           VALUES (1, 1, 0, 0, 0.6, 3, 5, 0, 0)""",
    )

    override fun onCreate(db: SupportSQLiteDatabase) {
        TRIGGERS.forEach(db::execSQL)
        SEMILLAS.forEach(db::execSQL)
    }
}
