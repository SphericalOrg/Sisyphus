# Demo de onboarding y Progreso

En este equipo, usa Java de Android Studio y el SDK instalado para compilar con el Gradle Wrapper.

```sh
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew -Psisyphus.modoDemo=true :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

La app arranca en **Inicio**. Abre el engranaje de **Ajustes**, baja hasta **Ver onboarding** y recorre las seis pantallas. **Listo** vuelve a Inicio. Puedes volver a abrir el recorrido desde Ajustes para restablecer sus selecciones de ejemplo.

Abre **Progreso** en la barra inferior para ver a Rocky, la racha semanal y el uso de muestra.
