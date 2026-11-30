# Nexvue

Aplicación Android de música con búsqueda de canciones, álbumes, artistas y listas, cola y biblioteca local. Usa el extractor de NewPipe y un reproductor Media3. El cliente HTTP y la estructura de Gradle parten de [Vidtube](https://github.com/SKYELR9510/Vidtube-/tree/9bf853392c2a1db7bc6baa0db6c71eebc569b6a2).

La aplicación utiliza el identificador `com.silva.nexvue` y se instala junto con Vidtube. Android mínimo 8.0. La biblioteca se guarda en el dispositivo y no requiere inicio de sesión.

## Escuchar sin conexión

Desde el menú de una canción o el reproductor, toca **Descargar audio**. Cuando termine, abre **Biblioteca → Descargas**. Allí puedes escuchar una canción, reproducir todas las descargas, cancelar una transferencia en curso o liberar espacio eliminando una copia local.

Nexvue conserva las descargas en el almacenamiento privado de la app. La reproducción desde Descargas utiliza el archivo local. El modo Video requiere conexión.

## Compilar

Con JDK 17 y Android SDK 35, ejecutar `./gradlew lintDebug assembleDebug`. En Windows, usar `.\gradlew.bat lintDebug assembleDebug`. La APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

La búsqueda y la reproducción dependen de los flujos públicos que NewPipe Extractor pueda resolver. El modo Video requiere un flujo que incluya audio y video.

## Controles y biblioteca

En el reproductor, **Más controles** reúne el modo aleatorio, repetición de la cola o de una pista, temporizador y letras cuando LRCLIB encuentra una coincidencia. El menú de canción permite reproducir a continuación y compartir su enlace. En Biblioteca, abre **Opciones de biblioteca → Buscar y filtrar** para buscar y ordenar. Descargas también permite buscar y ordenar, y las listas locales admiten creación, edición del nombre y retirada de canciones.

Para una instalación de prueba paralela que conserve la instalación anterior, compila con `./gradlew :app:assembleDebug -PnexvueSideBySide=true`. Android mostrará esa variante como **Nexvue Prueba**, con una biblioteca independiente.

## Nexvue Premium 0.4.0

- **Tu sesión**, en Inicio, arma una cola local de hasta 30 canciones con favoritos, historial y listas. El mismo inicio abre Descargas con un toque.
- **Radio de canción** carga las pistas relacionadas que entrega el catálogo. Está disponible desde el menú de pista y desde Más controles.
- **Videos** permite buscar videos musicales e iniciar su reproducción en modo Video.
- En **Más controles**, la ficha muestra los datos disponibles del formato seleccionado por el reproductor y permite cambiar la velocidad.
- **Descargar lista** guarda todas las pistas disponibles para escuchar sin conexión, con dos transferencias simultáneas.
- **Fijar en biblioteca**, en el menú de una lista propia, la mantiene al principio de la colección.

Para compilar la variante de prueba con almacenamiento propio, usa `./gradlew :app:assembleDebug -PnexvuePremiumReview=true`.

En la versión 0.4.1, **Letra** está en la barra fija del reproductor junto a Cola y Temporizador. La letra se sincroniza y permite saltar a un verso cuando la fuente incluye marcas de tiempo.

En 0.5.0, Inicio carga estanterías desde el catálogo, tomando pistas de listas de éxitos y buscando artistas y lanzamientos a partir de esa selección. Las estaciones crean una cola por género. El reproductor y el minirreproductor extraen y animan los colores de cada portada, también cuando la imagen está guardada junto a la descarga.
