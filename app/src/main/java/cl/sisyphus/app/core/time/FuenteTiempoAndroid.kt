package cl.sisyphus.app.core.time

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import java.time.ZoneId

/** Único lugar de la app que lee la hora del sistema directamente. */
class FuenteTiempoAndroid(private val context: Context) : FuenteTiempo {
    override fun paredMs(): Long = System.currentTimeMillis()

    override fun transcurridoMs(): Long = SystemClock.elapsedRealtime()

    override fun conteoArranques(): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    override fun horaAutomatica(): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.AUTO_TIME, 1) == 1

    override fun zona(): ZoneId = ZoneId.systemDefault()
}
