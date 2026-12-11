# Esquema de navegación y modelo de datos

Autora: Marta Gómez Palencia (borrador para la memoria).

## Navegación

```mermaid
flowchart TD
    Splash --> Login
    Splash --> Home
    Login --> Register
    Login --> Forgot[Recuperar contraseña]
    Login --> Home
    subgraph Barra inferior
      Home[Inicio]
      Library[Biblioteca]
      Search[Buscar]
      Community[Comunidad]
      Profile[Perfil]
    end
    Home --> Notifications[Notificaciones]
    Home --> Book[Ficha de libro]
    Library --> Book
    Library --> Collections[Colecciones] --> CollectionDetail[Detalle de colección] --> Book
    Search --> Book
    Book --> Author[Autor] --> Book
    Book --> Quotes[Citas y notas]
    Book --> NewBuddy[Nueva lectura conjunta]
    Community --> User[Perfil público] --> Book
    Community --> BuddyList[Lecturas conjuntas] --> BuddyDetail[Detalle lectura conjunta]
    BuddyList --> NewBuddy --> BuddyDetail
    Community --> Groups[Grupos] --> GroupDetail[Detalle de grupo]
    GroupDetail --> BuddyDetail
    GroupDetail --> NewBuddy
    Profile --> Stats[Estadísticas]
    Profile --> Quotes
    Profile --> Collections
    Profile --> Import[Importar libros]
    Notifications --> BuddyDetail
    Notifications --> GroupDetail
    Notifications --> Book
    Notifications --> User
```

La barra inferior (Inicio, Biblioteca, Buscar, Comunidad, Perfil) se muestra en todas las pantallas una vez iniciada
la sesión; solo se oculta en Splash, Login, Registro y recuperar contraseña. Desde la ficha del libro, "Citas y notas"
se ve como post-its en la propia ficha, y la pantalla completa (`Quotes`) se abre con "Ver todos" o desde el Perfil.
Si una notificación lleva a un grupo, una lectura conjunta o una colección que ya no existe (o de la que ya no formas
parte), la pantalla de detalle muestra un mensaje que lo explica en lugar de quedarse vacía.

## Modelo lógico en Firestore (cambios respecto al borrador del plan)

El modelo es el del diseño inicial del proyecto, con estos ajustes de implementación:

- `users/{uid}`: no se guarda el correo (es dato personal y el perfil es legible por otros usuarios); está en Firebase Auth.
- `users/{uid}/library/{bookId}`: el id del documento es el `bookId` (un libro, una entrada) y se guardan copias de
  `title`, `authorIds`, `authorNames`, `genreIds`, `coverUrl`, `totalPages` para pintar la biblioteca sin leer el catálogo.
- `users/{uid}/library/{bookId}`: `status` toma los valores `LEYENDO`, `POR_LEER`, `LEIDO`, `PAUSADO` y `ABANDONADO`;
  `nextUp` (booleano) marca la próxima lectura (solo una, y solo en `POR_LEER`). El título, los autores, la portada y el
  total pueden editarse en la copia del usuario sin afectar al catálogo.
- `users/{uid}/readings/{id}`: `status` incluye `PAUSADO` (lectura abierta con su progreso y sin fecha de fin); se
  reutiliza al volver a Leyendo.
- `users/{uid}/readings/{id}`: además guarda `title`, `authorNames`, `genreIds`, `coverUrl` para las estadísticas.
- `reviews/{uid_bookId}`: una opinión por usuario y libro; `likedBy[]` evita duplicar "me gusta"; `replies/{id}` subcolección.
- `books/{id}`: añade `authorNames[]` (desnormalizado) junto a `authorIds[]`.
- `buddyReads/{id}`: guarda `bookTitle`, `coverUrl`, `totalPages` para listarlas sin leer el catálogo.
- `users/{uid}/following/{other}`: guarda `username` y `displayName`.
- `users/{uid}/notifications/{id}`: añade `fromName` y `text`.
- `users/{uid}/collections/{id}`: `bookIds[]` guarda los libros en orden; la importación CSV crea una colección por
  serie con los libros ordenados por su número.
