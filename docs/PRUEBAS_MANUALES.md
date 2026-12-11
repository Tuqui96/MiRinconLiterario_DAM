# Tabla de pruebas manuales — Mi Rincón Literario

Autora: Marta Gómez Palencia. Pruebas ejecutadas en el emulador con dos cuentas (@martuqui y @laura98).
Los resultados coinciden con el Anexo B de la memoria, donde cada prueba enlaza a su captura.

| ID | Funcionalidad | Pasos | Resultado esperado | Resultado |
|---|---|---|---|---|
| P01 | Registro | Registrar con datos válidos | Entra en Inicio; existe `users/{uid}` | ✔ Entra en Inicio y se crea su documento en `users` |
| P02 | Registro: errores | Contraseñas distintas / usuario "A" / correo sin @ | Mensaje de error en español | ✔ «El usuario debe tener de 3 a 20 caracteres…», «Escribe un correo válido.» y «Las contraseñas no coinciden.» |
| P03 | Registro: usuario repetido | Registrar el mismo usuario con otro correo | "Ese nombre de usuario ya está en uso" | ✔ «Ese nombre de usuario ya está en uso.» y no se crea la cuenta |
| P04 | Login | Credenciales correctas / incorrectas | Entra / mensaje de error | ✔ Incorrectas: «Correo o contraseña incorrectos.»; correctas: entra en Inicio |
| P05 | Sesión persistente | Cerrar y abrir la app | Tras el Splash va directo a Inicio | ✔ Tras el Splash va directamente a Inicio |
| P06 | Recuperar contraseña | Pedir enlace con un correo válido | Mensaje de envío y correo recibido | ✔ «Te hemos enviado un correo con las instrucciones.» (la recepción no se comprueba: la cuenta de prueba usa un correo ficticio) |
| P07 | Buscar libro | Buscar "Cien años de soledad" | Lista con portada, título, autor, año | ✔ Lista con portada, título, autor y año; sin errores con títulos repetidos |
| P08 | Añadir libro | Pulsar resultado → elegir Leyendo/Físico | Aparece en Biblioteca > Leyendo y se abre la ficha | ✔ Aparece en Leyendo (Físico) y se abre la ficha |
| P09 | Alta manual | "Añadir manualmente" con título | Libro creado y en biblioteca | ✔ Libro creado en Por leer y se abre su ficha |
| P10 | Progreso | Actualizar a la página 100 de 300 | Barra al 33 % | ✔ Barra al 33 %; el total de páginas también se puede cambiar desde el diálogo |
| P11 | Fin de lectura | Poner progreso = total | Estado "Leído" y fecha de fin | ✔ Estado «Leído» y fecha de fin del día |
| P12 | Audiolibro | Formato Audiolibro, progreso 1:30 de 5:00 | Barra al 30 % | ✔ Barra al 30 % |
| P13 | Releer | Libro leído → Releer | Nueva entrada en el historial | ✔ El historial muestra la lectura terminada y la nueva en curso |
| P14 | Valoración | 4,5 estrellas + opinión con spoiler | En la ficha de otro usuario se ve oculta hasta "Mostrar" | ✔ La otra cuenta la ve oculta hasta pulsar «Mostrar» |
| P15 | Citas y notas | En la ficha, pulsar el post-it "+" y añadir una cita y una nota; editar una y borrar otra | Aparecen como post-its; los cambios se guardan; "Ver todos" las lista; no las ve otro usuario | ✔ Se crean, editan y borran; «Ver todos» las lista con el aviso «Tus citas y notas son privadas» |
| P16 | Colecciones | Crear saga, añadir 3 libros, marcar 1 leído | Progreso "1 de 3 leídos"; ordenar con flechas | ✔ «1 de 3 leídos» (33 %); el orden cambia con las flechas |
| P17 | Filtros | Filtrar por género/formato/autor y ordenar | La lista cambia en consecuencia | ✔ Formato Físico + autora Alice Kellen + orden por título: 3 libros en orden alfabético |
| P18 | Estadísticas | Terminar libros en distintos meses | Gráficos y KPI coherentes | ✔ Coinciden con Inicio; los libros importados sin fecha de fin no cuentan |
| P19 | Seguir usuario | Buscar @usuario → Seguir | Aparece en "Siguiendo" y recibe notificación | ✔ Aparece en «Siguiendo» y llega «ha empezado a seguirte» |
| P20 | Me gusta / respuesta | Dar me gusta y responder a una opinión | Contador sube; el autor recibe notificación | ✔ El contador sube a 1, la respuesta aparece y llegan las dos notificaciones |
| P21 | Lectura conjunta | Crear con un invitado | El invitado recibe notificación y ve la lectura | ✔ La invitada recibe la notificación y ve la lectura conjunta |
| P22 | Spoilers en lectura conjunta | A (pág. 100) comenta pág. 80 y 150; B está en pág. 90 | B ve el de 80 y "🔒 Comentario de la página 150" | ✔ Probado con otras páginas: con B en la pág. 20 ve el comentario de la pág. 10 y «🔒 Comentario de la página 120» |
| P23 | Grupos | Crear grupo, invitar, expulsar, salir | Membresía correcta; el expulsado deja de verlo | ✔ La invitada recibe la notificación; la expulsada deja de verlo; al salir, el grupo desaparece de la lista |
| P24 | Próximas lecturas y chat | Añadir lectura con fecha y escribir mensaje | Visible para los miembros en tiempo real | ✔ Se ven en tiempo real en la cuenta del otro miembro |
| P25 | Notificación del sistema | App abierta, otro usuario te invita | Aviso del sistema y contador en la campana | ✔ Contador en la campana (el aviso del sistema no se pudo comprobar con un solo emulador) |
| P26 | Seguridad (reglas) | Intentar leer datos de otro usuario desde la consola de pruebas de reglas | Acceso denegado a `readings`, `quotes`, `collections` | ✔ Se rechaza la lectura de `readings` de otro usuario |
| P27 | Sin conexión | Modo avión y buscar | Mensaje "Sin conexión" | ✔ «Sin conexión. Revisa tu internet.» |
| P28 | Importar CSV: vista previa | Perfil → Importar libros → elegir `docs/ejemplo_importacion.csv` | 6 libros detectados, 1 fila sin título omitida, Ñ y acentos correctos | ✔ 6 libros detectados y 1 fila sin título que se omitirá |
| P29 | Importar CSV: importación | Pulsar "Importar a mi biblioteca" con el ejemplo | Resumen: 5 importados y 1 omitido (Don Quijote, si ya lo tenías); los leídos aparecen en Leídos con su fecha y valoración | ✔ Resumen correcto; los que ya estaban se omiten (en esa cuenta: 2 importados y 4 omitidos) |
| P30 | Importar CSV: errores | Elegir un CSV sin columna de título / un archivo vacío | Mensaje de error claro y opción de elegir otro archivo | ✔ Mensaje que explica el problema / «No se ha podido leer el archivo.»; se puede elegir otro |
| P31 | Importar CSV: repetir | Importar el mismo archivo dos veces | La segunda vez todos se omiten y no se duplica nada | ✔ 0 importados y 6 omitidos |
| P32 | Estado Pausado | Libro en Leyendo con progreso → Estado: Pausado; luego Estado: Leyendo | En Pausado aparece en la pestaña Pausados y no en "Leyendo ahora" de Inicio; al reanudar conserva el progreso | ✔ Aparece en Pausados y no en «Leyendo ahora»; al reanudar conserva la página 20 |
| P33 | Próxima lectura | Libro en TBR → Estado → "Marcar como próxima lectura"; marcar otro | Solo el último marcado aparece en "Tu recorrido"; si el libro sale de TBR, la marca se quita | ✔ Solo el último marcado aparece; al salir de TBR se quita la marca |
| P34 | Fila Estado / Inicio / Fin / ? | Cambiar estado, elegir fechas de inicio y fin (fin antes que inicio) y cambiar formato con `?` | Los cambios se guardan; la fecha de fin anterior a la de inicio da error; el formato cambia entre páginas y duración | ✔ Fin anterior al inicio: mensaje de error; el formato cambia a Audiolibro (duración); la fecha de inicio se guarda |
| P35 | Editar datos y colección | Lápiz → cambiar título, autores y páginas → escribir un nombre de colección nuevo → Guardar | Los datos cambian solo en tu biblioteca; se crea la colección con el libro; si el nombre existe, se añade a ella | ✔ Cambian solo en tu biblioteca; se crea la colección y, con un nombre existente, se añade a ella |
| P36 | Inicio: carrusel | Tener dos libros en Leyendo | "Tu recorrido" muestra los dos deslizando, con puntos indicadores | ✔ Muestra los dos libros deslizando, con puntos indicadores |
| P37 | Barra inferior | Abrir ficha de libro, autor, colección y estadísticas | La barra Inicio / Biblioteca / Buscar / Comunidad / Perfil se ve en todas; no en Login ni Registro | ✔ Se ve en la ficha de autor y en Estadísticas; no en Login ni Registro |
| P38 | Ficha de autor | Abrir un autor con varios libros, alguno con "(Serie, #n)" en el título | Cada libro sale una sola vez y sin el sufijo | ✔ Cada libro aparece una sola vez y sin el sufijo de serie |
| P39 | Información del libro | Pulsar el icono ℹ de la ficha | Se ven título, ISBN y año; la ficha no muestra ni ISBN ni año | ✔ El diálogo muestra título, ISBN y año; la ficha no los repite |
