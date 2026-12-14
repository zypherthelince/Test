# Sin Anuncios – navegador Android

## Compilar el APK

### Opción A: Android Studio
1. File > Open > elige esta carpeta.
2. Espera a que sincronice Gradle.
3. Build > Build APK(s). El APK queda en app/build/outputs/apk/debug/app-debug.apk

### Opción B: GitHub (sin instalar nada)
1. Crea un repositorio en github.com y sube todo el contenido de esta carpeta.
2. Ve a la pestaña Actions > "Build APK" > Run workflow (o se ejecuta solo al subir).
3. Al terminar, descarga el artefacto "SinAnuncios-apk" (contiene app-debug.apk).
   Este método además descarga la lista completa de dominios de anuncios.

Para instalar: pasa el APK al celular y permite "instalar apps desconocidas".
