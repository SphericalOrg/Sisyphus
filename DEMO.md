# Demo de onboarding y Progreso

En este equipo, usa Java de Android Studio y el SDK instalado para compilar con el Gradle Wrapper.

```sh
export JAVA_HOME=/opt/android-studio/jbr
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew -Psisyphus.modoDemo=true :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

En la primera apertura de una instalación con datos nuevos, la app muestra las seis pantallas del **onboarding**. **Listo** guarda localmente su finalización y lleva a Inicio; en las siguientes aperturas se entra directamente en Inicio. Si sales antes de terminarlo, vuelve a mostrarse al abrir la app. Puedes repetirlo desde **Inicio → Ajustes → Ver onboarding** sin cambiar el indicador de finalización. Solo el indicador persiste; los permisos y las selecciones siguen siendo de ejemplo. En modo producción se conserva el arranque en Inicio hasta implementar la gestión de permisos reales.

Abre **Progreso** en la barra inferior para ver a Rocky, la racha semanal y el uso de muestra.
