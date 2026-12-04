# Fichas de operación — Mi Rincón Literario

Autora: Marta Gómez Palencia. Una ficha por operación principal (borrador para el apartado 6 de la memoria).

| # | Operación | Actor | Descripción | Parámetros | Precondición | Postcondición | Excepciones |
|---|---|---|---|---|---|---|---|
| 1 | Registrarse | Visitante | Crea cuenta y perfil `users/{uid}` | correo, contraseña, usuario, nombre | Correo y usuario no usados | Sesión iniciada y perfil creado | Correo en uso, usuario ocupado (se borra la cuenta), contraseña débil, sin red |
| 2 | Iniciar sesión | Visitante | Autentica con Firebase Auth | correo, contraseña | Cuenta existente | Sesión activa, navega a Inicio | Credenciales incorrectas, sin red |
| 3 | Recuperar contraseña | Visitante | Envía correo de recuperación | correo | Correo válido | Correo enviado | Correo inválido |
| 4 | Buscar libro | Lector | Consulta Google Books por título, autor o ISBN | texto, modo | Sesión activa | Lista de resultados | Sin red, sin resultados |
| 5 | Añadir libro a la biblioteca | Lector | Guarda en `books` (si no existe) y en `library` con estado y formato | libro, estado, formato | Sesión activa | Libro en biblioteca; si está "Leyendo"/"Leído" se crea una lectura | Libro ya en biblioteca (se abre su ficha) |
| 6 | Alta manual de libro | Lector | Crea un libro que no está en la API | título, autores, páginas, año, ISBN | Título no vacío | Libro en catálogo y biblioteca | Título vacío |
| 7 | Cambiar estado / formato | Lector | Desde la fila superior de la ficha (`Estado \| Inicio \| Fin \| ?`): el desplegable Estado (Leyendo, TBR, Leído, Pausado, Abandonado) actualiza el estado y gestiona las fechas de lectura automáticamente; el `?` cambia el formato (Físico, Digital, Audiolibro). Pausado conserva la lectura con su progreso | estado, formato | Libro en biblioteca | Lectura creada, pausada, reanudada o cerrada con fechas | — |
| 7b | Marcar próxima lectura | Lector | En el desplegable Estado de un libro en TBR: marca (o desmarca) el libro como próxima lectura; solo puede haber uno | libro | Libro en estado "Por leer" | Campo `nextUp` en `library`; aparece en "Tu recorrido" de Inicio | La marca se quita si el libro deja de estar en TBR |
| 8 | Actualizar progreso | Lector | Guarda páginas (o hh:mm en audiolibros) y recalcula % | página/minutos, totales | Lectura en curso | Progreso guardado; al llegar al total pasa a "Leído" | Progreso mayor que el total |
| 9 | Editar fechas de lectura | Lector | Cambia inicio/fin de la lectura desde las casillas Inicio y Fin de la fila superior (o desde el historial); Fin se rellena sola al terminar el libro | fechas | Lectura existente | Fechas actualizadas | Fin anterior al inicio |
| 10 | Releer | Lector | Nueva lectura de un libro ya leído | libro | Estado "Leído" | Nuevo documento en `readings` | — |
| 11 | Valorar y opinar | Lector | Estrellas (0,5–5), opinión y casilla de spoilers; publica en `reviews` | valoración, texto, spoilers | Libro en biblioteca | Opinión pública visible (oculta si spoiler) | — |
| 12 | Citas y notas | Lector | En la ficha del libro, sección "Citas y notas": cada cita o nota privada es un post-it; el post-it "+" crea una nueva y al tocar uno se edita o se borra. "Ver todos" abre la lista completa | tipo, texto, ubicación | Libro en biblioteca | Documento en `quotes` creado, editado o borrado | Texto vacío |
| 13 | Colecciones | Lector | Crea sagas/trilogías, ordena libros, ve progreso; el buscador del diálogo "Añadir libro" filtra por título o autor. El total cuenta solo los libros que siguen en la biblioteca | nombre, tipo, libros | Sesión activa | Colección con progreso "X de N leídos" | — |
| 13b | Añadir libro a una colección desde su ficha | Lector | En "Editar datos del libro" el campo Colección añade el libro a la colección con ese nombre o la crea si no existe | nombre de colección | Libro en biblioteca | Libro en `collections` (nueva o existente) | Nombre vacío (no hace nada) |
| 13c | Editar datos del libro | Lector | Cambia título, autores y total de páginas (o duración en audiolibros) solo en la copia del usuario | título, autores, total | Libro en biblioteca | `library` y `readings` actualizadas; el catálogo no cambia | Título vacío; total no válido |
| 14 | Ficha de autor | Lector | Muestra autor y sus libros, usando los títulos y autores de la biblioteca del usuario más los del catálogo, sin repetir el mismo libro; edita su información | autor | — | — | Autor sin datos |
| 14b | Inicio: "Tu recorrido" | Lector | Tarjeta con última lectura, lecturas actuales (carrusel si hay varias) y próxima lectura, con portada de cada libro | — | Sesión activa | Pantalla de inicio actualizada en tiempo real | Sin libros en alguna casilla ("Sin libro") |
| 15 | Estadísticas | Lector | Calcula indicadores desde las lecturas | año | Lecturas terminadas | Gráficos Vico | Sin datos (mensaje) |
| 16 | Seguir usuario | Lector | Busca por nombre de usuario y sigue | usuario | Sesión activa | Documento en `following` + notificación | — |
| 17 | Me gusta / responder | Lector | Reacciona a una opinión | opinión | Opinión existente | `likes`/`likedBy` o `replies` + notificación | — |
| 18 | Crear lectura conjunta | Lector | Libro + invitados; cada uno tiene su progreso | libro, invitados | Libro en biblioteca | `buddyReads` + notificaciones | Sin libro |
| 19 | Comentar en lectura conjunta | Participante | Comentario ligado a una página | página, texto | Ser participante | Comentario visible solo si `pagina <= miProgreso` | — |
| 20 | Crear grupo | Lector | Crea grupo privado (rol administradora) | nombre, descripción | Sesión activa | Grupo con un miembro | Nombre vacío |
| 21 | Invitar / expulsar | Administradora | Gestiona miembros | usuario | Ser administradora | `memberUids` actualizado + notificación | — |
| 22 | Próximas lecturas y conversación | Miembro | Planifica libros y chatea | libro, fecha, mensaje | Ser miembro | Documentos en `upcoming` / `messages` | — |
| 23 | Notificaciones | Lector | Lista, marca leídas y avisa en el sistema con la app abierta | — | Sesión activa | Contador en el icono | Permiso denegado (solo lista interna) |
| 24 | Cerrar sesión | Lector | Cierra sesión | — | Sesión activa | Vuelve al Login | — |
| 25 | Importar libros (CSV) | Lector | Añade a la biblioteca libros de un CSV (Goodreads, StoryGraph, Excel): vista previa, importación con progreso y resumen | archivo CSV | Sesión activa; archivo con columna de título, ≤ 5 MB y ≤ 2000 filas | Libros nuevos en `books` (si no existían) y en `library`, con `readings` según el estado; los repetidos se omiten | Archivo ilegible, sin columna de título, vacío o demasiado grande; filas que fallan (se cuentan, no detienen la importación) |
