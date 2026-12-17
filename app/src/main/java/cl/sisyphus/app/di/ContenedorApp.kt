package cl.sisyphus.app.di

import android.content.Context

/**
 * Contenedor de dependencias manual (decisión P2: sin Hilt en el prototipo).
 *
 * Cada integrante agrega aquí la construcción de sus repositorios y contratos. Todo se crea de forma perezosa
 * para no alargar el arranque de la app.
 */
class ContenedorApp(val context: Context)
