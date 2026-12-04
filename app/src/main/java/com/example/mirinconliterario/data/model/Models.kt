/**
 * Mi Rincón Literario
 * Fichero: Models.kt
 * Funcionalidad: Modelo de datos (data classes y enums) que se guarda en Cloud Firestore.
 *                Todos los campos tienen valor por defecto, requisito de Firestore.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.model

import com.google.firebase.firestore.DocumentId

/** Estado de un libro dentro de la biblioteca personal. */
enum class EstadoLectura { LEYENDO, POR_LEER, LEIDO, PAUSADO, ABANDONADO }

/** Formato en el que se lee un libro. */
enum class Formato { FISICO, DIGITAL, AUDIOLIBRO }

/** Tipo de apunte personal. */
enum class TipoNota { CITA, NOTA }

/** Tipo de colección de libros. */
enum class TipoColeccion { SAGA, TRILOGIA, BILOGIA, OTRA }

/** Tipos de notificación. */
enum class TipoNotificacion {
    INVITACION_LECTURA, INVITACION_GRUPO, ME_GUSTA, RESPUESTA, ACTIVIDAD_GRUPO, NUEVO_SEGUIDOR
}

/** users/{uid} */
data class UserProfile(
    @DocumentId var uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val createdAt: Long = 0L
)

/** books/{bookId}: catálogo compartido (Google Books o alta manual). */
data class Book(
    @DocumentId var id: String = "",
    val googleId: String = "",
    /** Clave de Open Library (por ejemplo "/works/OL5735363W") cuando el libro viene del respaldo. */
    val openLibraryId: String = "",
    val title: String = "",
    val authorIds: List<String> = emptyList(),
    val authorNames: List<String> = emptyList(),
    val genreIds: List<String> = emptyList(),
    val isbn: String = "",
    val pages: Int = 0,
    /** Duración del audiolibro en minutos (0 si no aplica). */
    val audioMinutes: Int = 0,
    val coverUrl: String = "",
    val description: String = "",
    val publishedYear: Int = 0
)

/** authors/{authorId} */
data class Author(
    @DocumentId var id: String = "",
    val name: String = "",
    val bio: String = "",
    val photoUrl: String = ""
)

/** genres/{genreId}: datos maestros. */
data class Genre(
    @DocumentId var id: String = "",
    val name: String = ""
)

/**
 * users/{uid}/library/{userBookId}: biblioteca personal.
 * Se guardan copias del título, autores, portada, etc. para no tener que leer el catálogo
 * por cada libro al pintar la biblioteca (desnormalización habitual en Firestore).
 */
data class UserBook(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val title: String = "",
    val authorIds: List<String> = emptyList(),
    val authorNames: List<String> = emptyList(),
    val genreIds: List<String> = emptyList(),
    val coverUrl: String = "",
    val totalPages: Int = 0,
    val totalMinutes: Int = 0,
    val status: EstadoLectura = EstadoLectura.POR_LEER,
    val format: Formato = Formato.FISICO,
    val rating: Double = 0.0,
    val review: String = "",
    val hasSpoilers: Boolean = false,
    val addedAt: Long = 0L,
    /** Marcado por la persona como su próxima lectura (solo uno a la vez y solo si está en "Por leer"). */
    val nextUp: Boolean = false
)

/** users/{uid}/readings/{readingId}: historial de lecturas (permite relecturas). */
data class Reading(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val title: String = "",
    val authorNames: List<String> = emptyList(),
    val genreIds: List<String> = emptyList(),
    val coverUrl: String = "",
    val format: Formato = Formato.FISICO,
    val startDate: Long = 0L,
    val endDate: Long = 0L,
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val currentMinutes: Int = 0,
    val totalMinutes: Int = 0,
    val status: EstadoLectura = EstadoLectura.LEYENDO
) {
    /** Porcentaje de progreso entre 0 y 1. */
    val progress: Float
        get() {
            val (cur, tot) = if (format == Formato.AUDIOLIBRO) currentMinutes to totalMinutes
            else currentPage to totalPages
            return if (tot <= 0) 0f else (cur.toFloat() / tot).coerceIn(0f, 1f)
        }
}

/** users/{uid}/quotes/{quoteId}: citas y notas privadas. */
data class Quote(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val type: TipoNota = TipoNota.CITA,
    val text: String = "",
    val location: String = "",
    val createdAt: Long = 0L
)

/** users/{uid}/collections/{collectionId}: sagas, trilogías, etc. */
data class BookCollection(
    @DocumentId var id: String = "",
    val name: String = "",
    val type: TipoColeccion = TipoColeccion.SAGA,
    val authorId: String = "",
    val bookIds: List<String> = emptyList()
)

/** users/{uid}/notifications/{notifId} */
data class AppNotification(
    @DocumentId var id: String = "",
    val type: TipoNotificacion = TipoNotificacion.ME_GUSTA,
    val fromUid: String = "",
    val fromName: String = "",
    val refId: String = "",
    val text: String = "",
    val read: Boolean = false,
    val createdAt: Long = 0L
)

/** reviews/{reviewId}: opiniones públicas (id = uid_bookId, una por usuario y libro). */
data class Review(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val uid: String = "",
    val username: String = "",
    val bookTitle: String = "",
    val rating: Double = 0.0,
    val text: String = "",
    val hasSpoilers: Boolean = false,
    val likes: Int = 0,
    val likedBy: List<String> = emptyList(),
    val createdAt: Long = 0L
)

/** reviews/{reviewId}/replies/{id} */
data class ReviewReply(
    @DocumentId var id: String = "",
    val uid: String = "",
    val username: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

/** buddyReads/{brId} */
data class BuddyRead(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val coverUrl: String = "",
    val totalPages: Int = 0,
    val ownerUid: String = "",
    val groupId: String = "",
    val participantUids: List<String> = emptyList(),
    val status: String = "ACTIVA",
    val createdAt: Long = 0L
)

/** buddyReads/{brId}/progress/{uid} */
data class BuddyProgress(
    @DocumentId var uid: String = "",
    val username: String = "",
    val currentPage: Int = 0,
    val updatedAt: Long = 0L
)

/** buddyReads/{brId}/comments/{cId} */
data class BuddyComment(
    @DocumentId var id: String = "",
    val uid: String = "",
    val username: String = "",
    val page: Int = 0,
    val text: String = "",
    val createdAt: Long = 0L
)

/** groups/{groupId} */
data class Group(
    @DocumentId var id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val isPrivate: Boolean = true,
    val createdAt: Long = 0L
)

/** groups/{groupId}/upcoming/{id}: próximas lecturas del grupo. */
data class GroupUpcoming(
    @DocumentId var id: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val coverUrl: String = "",
    val date: Long = 0L
)

/** groups/{groupId}/messages/{id}: conversación del grupo. */
data class GroupMessage(
    @DocumentId var id: String = "",
    val uid: String = "",
    val username: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)
