package cl.sisyphus.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.sisyphus.app.core.database.calendario.CalendarioDao
import cl.sisyphus.app.core.database.calendario.CalendarioEntity
import cl.sisyphus.app.core.database.calendario.EventoEntity
import cl.sisyphus.app.core.database.calendario.ExcepcionEventoEntity
import cl.sisyphus.app.core.database.catalogo.AplicacionDao
import cl.sisyphus.app.core.database.catalogo.AplicacionEntity
import cl.sisyphus.app.core.database.limites.LimiteDiarioDao
import cl.sisyphus.app.core.database.limites.LimiteDiarioEntity
import cl.sisyphus.app.core.database.motor.CambioProgramadoDao
import cl.sisyphus.app.core.database.motor.CambioProgramadoEntity
import cl.sisyphus.app.core.database.motor.ConfiguracionDao
import cl.sisyphus.app.core.database.motor.ConfiguracionEntity
import cl.sisyphus.app.core.database.motor.OcurrenciaBloqueEntity
import cl.sisyphus.app.core.database.motor.OcurrenciaDao
import cl.sisyphus.app.core.database.motor.PeriodoSinDatosDao
import cl.sisyphus.app.core.database.motor.PeriodoSinDatosEntity
import cl.sisyphus.app.core.database.perfiles.PerfilAppEntity
import cl.sisyphus.app.core.database.perfiles.PerfilDao
import cl.sisyphus.app.core.database.perfiles.PerfilEntity

/**
 * Base de datos local de Sisyphus (Room). Integración: Francisco (Fase 1 del plan general).
 *
 * Prototipo: 11 de las 16 tablas de la BD v2. Faltan `registro_uso` y `autorizacion_temporal` (Alvaro, Felipe) y
 * `resumen_dia`, `progreso`, `recompensa` (Felipe), que el motor no necesita para funcionar.
 *
 * Los enums se guardan como TEXT con el conversor de enums que Room trae incorporado (decisión P5).
 */
@Database(
    entities = [
        AplicacionEntity::class,
        PerfilEntity::class,
        PerfilAppEntity::class,
        CalendarioEntity::class,
        EventoEntity::class,
        ExcepcionEventoEntity::class,
        LimiteDiarioEntity::class,
        OcurrenciaBloqueEntity::class,
        CambioProgramadoEntity::class,
        PeriodoSinDatosEntity::class,
        ConfiguracionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SisyphusDatabase : RoomDatabase() {
    abstract fun aplicacionDao(): AplicacionDao
    abstract fun perfilDao(): PerfilDao
    abstract fun usoPerfilDao(): cl.sisyphus.app.core.database.perfiles.UsoPerfilDao
    abstract fun calendarioDao(): CalendarioDao
    abstract fun limiteDiarioDao(): LimiteDiarioDao
    abstract fun ocurrenciaDao(): OcurrenciaDao
    abstract fun cambioProgramadoDao(): CambioProgramadoDao
    abstract fun periodoSinDatosDao(): PeriodoSinDatosDao
    abstract fun configuracionDao(): ConfiguracionDao

    companion object {
        const val NOMBRE = "sisyphus.db"

        fun construir(context: Context): SisyphusDatabase =
            Room.databaseBuilder(context, SisyphusDatabase::class.java, NOMBRE)
                .addCallback(ReglasIntegridad)
                .build()

        /** Para pruebas: misma BD con los mismos triggers y semillas, pero en memoria. */
        fun enMemoria(context: Context): SisyphusDatabase =
            Room.inMemoryDatabaseBuilder(context, SisyphusDatabase::class.java)
                .addCallback(ReglasIntegridad)
                .allowMainThreadQueries()
                .build()
    }
}
