package cl.sisyphus.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Prueba de humo: Robolectric levanta el contexto de la app en la JVM, sin emulador. */
@RunWith(AndroidJUnit4::class)
class ExampleUnitTest {
    @Test
    fun contexto_de_la_app_en_la_jvm() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("cl.sisyphus.app", context.packageName)
    }
}
