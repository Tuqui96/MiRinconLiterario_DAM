# Mi Rincón Literario

Proyecto Integrado DAM · IES Portada Alta · Curso 2026/2027 · Autora: Marta Gómez Palencia

App Android (Kotlin + Jetpack Compose) para lectores hispanohablantes: biblioteca personal, seguimiento de
lecturas, citas y notas, valoraciones, estadísticas, comunidad, lecturas conjuntas y grupos.

## Puesta en marcha (una sola vez)

1. **Firebase Console** → crea un proyecto y registra una app Android con el paquete `com.example.mirinconliterario`
   (o el que decidas). Descarga `google-services.json` y cópialo a `app/`. *No se sube a Git.*
2. Activa **Authentication → Correo/contraseña** y **Cloud Firestore** (modo producción).
3. Publica las reglas: copia `firestore.rules` en *Firestore → Reglas* (o `firebase deploy --only firestore:rules`).
4. (Opcional) Clave de **Google Books API**: añade `GOOGLE_BOOKS_API_KEY=tuClave` a `local.properties`.
   Sin clave la API funciona con cuota limitada.
5. Abre en Android Studio, sincroniza Gradle y ejecuta en un emulador (API 26+).

## Ficha del libro y pantalla de inicio

- **Fila superior de la ficha:** `Estado | Inicio | Fin | ?`. El desplegable de Estado ofrece Leyendo, TBR (Por leer),
  Leído, Pausado y Abandonado; Inicio y Fin abren un selector de fecha (Fin se completa sola al terminar el libro) y el
  `?` permite elegir el formato (Físico, Digital, Audiolibro). Un libro en TBR puede marcarse como **próxima lectura**.
- **Citas y notas:** se muestran como post-its en la propia ficha; se crean, editan y borran desde ahí.
- **Editar datos del libro** (lápiz): título, autores, total de páginas o duración y colección (se añade el libro a una
  colección existente o se crea una nueva). Los cambios afectan solo a la biblioteca de cada persona.
- **Información del libro** (icono ℹ): ISBN y año de publicación.
- **Inicio:** "Leyendo ahora" y "Tu recorrido" (última lectura, lecturas actuales en carrusel y próxima lectura).
- La barra de navegación inferior está disponible en todas las pantallas tras iniciar sesión.
- Si se abre un grupo, una lectura conjunta o una colección que ya no existe (o de la que ya no formas parte), por
  ejemplo desde una notificación antigua, se muestra un mensaje en lugar de una pantalla vacía.

## Modo oscuro

La app sigue el ajuste del móvil: `Theme.kt` define un esquema de colores claro y otro oscuro, y
`isSystemInDarkTheme()` elige uno. El arranque también respeta el modo: `res/values-night/themes.xml` pone el fondo
oscuro de la ventana para que no se vea un destello blanco al abrir la app.

## Importar libros desde un CSV

En **Perfil → Importar libros** se puede subir un CSV (exportado de Goodreads o StoryGraph, o una hoja de Excel/Sheets
guardada como CSV) para añadir libros a la biblioteca. Se detecta solo la codificación (UTF-8 o Windows-1252), el separador
(`,` `;` tabulador) y las columnas por su nombre en español o inglés (Título, Autor, ISBN, Páginas, Año, Valoración,
Fecha de lectura, Estado, Formato, Opinión). Hay vista previa antes de guardar; los libros que ya estén en la
biblioteca se omiten; el estado puede ser leído, leyendo, por leer o abandonado (sin columna de estado se importan como
"Leídos"); las portadas se añaden después desde la ficha. Si un título lleva la serie al final, como en
`Título (Serie, #2)`, se separa la serie del título y, si se marca la casilla de la vista previa, se crea una colección
por serie con los libros ordenados por número (también se añaden los que ya estaban en la biblioteca).
La valoración y la opinión importadas son privadas (no se publican). Archivo de ejemplo: `docs/ejemplo_importacion.csv`.
Es una mejora fuera del anteproyecto original y se presenta como tal.

## Búsqueda de libros con respaldo (decisión de diseño)

La búsqueda consulta primero **Google Books**. Si esta API alcanza su límite de consultas (HTTP 429), la cuota/clave
falla (403) o el servicio no está disponible (5xx), `BookSearchService` usa de forma transparente **Open Library**
(API abierta, sin clave, con portadas). Se añadió tras comprobar que la cuota anónima de Google se agota con facilidad
durante el desarrollo. Los libros de Open Library se guardan con `openLibraryId` para no duplicarlos en el catálogo,
y sus temas en inglés se traducen a los géneros maestros (`GenreMapper`). Como la app es para hispanohablantes, la
búsqueda pide primero obras con **edición en español** (`language=spa` + `editions`) y usa el título, la portada, el
ISBN, el año y las páginas de esa edición; si no existe ninguna, repite la búsqueda sin filtro de idioma.
Para mejor cobertura se recomienda además crear la clave de Google Books.

Sin `google-services.json` la app compila, pero al abrirla muestra un aviso de que Firebase no está configurado.

## Estructura

```
data/model        data classes y enums de Firestore
data/remote       Retrofit: GoogleBooksApi y OpenLibraryApi + DTO + mapper
data/repository   Auth, User, Book, Library, Quote/Collection, Review, Notification, BuddyRead, Group
ui/theme          colores (lavanda y gris suave), tipografía sans-serif, formas, tema claro y oscuro
ui/navigation     rutas, NavGraph, MainViewModel (notificaciones en tiempo real)
ui/components     portada, estrellas, progreso, tarjeta de opinión, gráficos (Vico)…
ui/screens        auth, home, library, book, search, collections, authors, stats, profile,
                  community, buddyread, groups, notifications, quotes, importbooks
util              UiState, formateadores, estadísticas y filtros (puros y testeados), errores
```

## Pruebas

```
./gradlew testDebugUnitTest            # 37 tests unitarios
./gradlew connectedDebugAndroidTest    # tests de interfaz (necesita emulador)
```
- Unitarios: estadísticas, filtros, spoilers y validaciones (`StatsAndLogicTest`), `AuthViewModel`, lectura del CSV de
  importación (`CsvImportTest`) y búsqueda con respaldo en Open Library (`BookSearchServiceTest`).
- De interfaz: componentes reutilizables (`ComponentsUiTest`) y escritura de texto con tildes y eñes (`SpanishTextInputTest`).

Tabla de pruebas manuales y fichas de operación: carpeta `docs/`.

