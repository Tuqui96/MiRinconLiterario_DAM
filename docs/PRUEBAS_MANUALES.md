# Tabla de pruebas manuales — Mi Rincón Literario

Autora: Marta Gómez Palencia. Rellena la columna "Resultado" al probar en el emulador (✔ / ✘ + observaciones).
Para las pruebas sociales usa dos emuladores o dos cuentas.

| ID | Funcionalidad | Pasos | Resultado esperado | Resultado |
|---|---|---|---|---|
| P01 | Registro | Registrar con datos válidos | Entra en Inicio; existe `users/{uid}` | |
| P02 | Registro: errores | Contraseñas distintas / usuario "A" / correo sin @ | Mensaje de error en español | |
| P03 | Registro: usuario repetido | Registrar el mismo usuario con otro correo | "Ese nombre de usuario ya está en uso" | |
| P04 | Login | Credenciales correctas / incorrectas | Entra / mensaje de error | |
| P05 | Sesión persistente | Cerrar y abrir la app | Tras el Splash va directo a Inicio | |
| P06 | Recuperar contraseña | Pedir enlace con un correo válido | Mensaje de envío y correo recibido | |
| P07 | Buscar libro | Buscar "Cien años de soledad" | Lista con portada, título, autor, año | |
| P08 | Añadir libro | Pulsar resultado → elegir Leyendo/Físico | Aparece en Biblioteca > Leyendo y se abre la ficha | |
| P09 | Alta manual | "Añadir manualmente" con título | Libro creado y en biblioteca | |
| P10 | Progreso | Actualizar a la página 100 de 300 | Barra al 33 % | |
| P11 | Fin de lectura | Poner progreso = total | Estado "Leído" y fecha de fin | |
| P12 | Audiolibro | Formato Audiolibro, progreso 1:30 de 5:00 | Barra al 30 % | |
| P13 | Releer | Libro leído → Releer | Nueva entrada en el historial | |
| P14 | Valoración | 4,5 estrellas + opinión con spoiler | En la ficha de otro usuario se ve oculta hasta "Mostrar" | |
| P15 | Citas y notas | En la ficha, pulsar el post-it "+" y añadir una cita y una nota; editar una y borrar otra | Aparecen como post-its; los cambios se guardan; "Ver todos" las lista; no las ve otro usuario | |
| P16 | Colecciones | Crear saga, añadir 3 libros, marcar 1 leído | Progreso "1 de 3 leídos"; ordenar con flechas | |
| P17 | Filtros | Filtrar por género/formato/autor y ordenar | La lista cambia en consecuencia | |
| P18 | Estadísticas | Terminar libros en distintos meses | Gráficos y KPI coherentes | |
| P19 | Seguir usuario | Buscar @usuario → Seguir | Aparece en "Siguiendo" y recibe notificación | |
| P20 | Me gusta / respuesta | Dar me gusta y responder a una opinión | Contador sube; el autor recibe notificación | |
| P21 | Lectura conjunta | Crear con un invitado | El invitado recibe notificación y ve la lectura | |
| P22 | Spoilers en lectura conjunta | A (pág. 100) comenta pág. 80 y 150; B está en pág. 90 | B ve el de 80 y "🔒 Comentario de la página 150" | |
| P23 | Grupos | Crear grupo, invitar, expulsar, salir | Membresía correcta; el expulsado deja de verlo | |
| P24 | Próximas lecturas y chat | Añadir lectura con fecha y escribir mensaje | Visible para los miembros en tiempo real | |
| P25 | Notificación del sistema | App abierta, otro usuario te invita | Aviso del sistema y contador en la campana | |
| P26 | Seguridad (reglas) | Intentar leer datos de otro usuario desde la consola de pruebas de reglas | Acceso denegado a `readings`, `quotes`, `collections` | |
| P27 | Sin conexión | Modo avión y buscar | Mensaje "Sin conexión" | |
| P28 | Importar CSV: vista previa | Perfil → Importar libros → elegir `docs/ejemplo_importacion.csv` | 6 libros detectados, 1 fila sin título omitida, Ñ y acentos correctos | ✔ (probado en emulador) |
| P29 | Importar CSV: importación | Pulsar "Importar a mi biblioteca" con el ejemplo | Resumen: 5 importados y 1 omitido (Don Quijote, si ya lo tenías); los leídos aparecen en Leídos con su fecha y valoración | |
| P30 | Importar CSV: errores | Elegir un CSV sin columna de título / un archivo vacío | Mensaje de error claro y opción de elegir otro archivo | |
| P31 | Importar CSV: repetir | Importar el mismo archivo dos veces | La segunda vez todos se omiten y no se duplica nada | |
| P32 | Estado Pausado | Libro en Leyendo con progreso → Estado: Pausado; luego Estado: Leyendo | En Pausado aparece en la pestaña Pausados y no en "Leyendo ahora" de Inicio; al reanudar conserva el progreso | |
| P33 | Próxima lectura | Libro en TBR → Estado → "Marcar como próxima lectura"; marcar otro | Solo el último marcado aparece en "Tu recorrido"; si el libro sale de TBR, la marca se quita | |
| P34 | Fila Estado / Inicio / Fin / ? | Cambiar estado, elegir fechas de inicio y fin (fin antes que inicio) y cambiar formato con `?` | Los cambios se guardan; la fecha de fin anterior a la de inicio da error; el formato cambia entre páginas y duración | |
| P35 | Editar datos y colección | Lápiz → cambiar título, autores y páginas → escribir un nombre de colección nuevo → Guardar | Los datos cambian solo en tu biblioteca; se crea la colección con el libro; si el nombre existe, se añade a ella | |
| P36 | Inicio: carrusel | Tener dos libros en Leyendo | "Tu recorrido" muestra los dos deslizando, con puntos indicadores | |
| P37 | Barra inferior | Abrir ficha de libro, autor, colección y estadísticas | La barra Inicio / Biblioteca / Buscar / Comunidad / Perfil se ve en todas; no en Login ni Registro | |
| P38 | Ficha de autor | Abrir un autor con varios libros, alguno con "(Serie, #n)" en el título | Cada libro sale una sola vez y sin el sufijo | |
| P39 | Información del libro | Pulsar el icono ℹ de la ficha | Se ven título, ISBN y año; la ficha no muestra ni ISBN ni año | |
