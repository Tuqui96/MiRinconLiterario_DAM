/**
 * Mi Rincón Literario
 * Fichero: LibraryRepository.kt
 * Funcionalidad: Biblioteca personal y seguimiento de lecturas (historial con relecturas).
 *                Las fechas de inicio y fin se gestionan automáticamente al cambiar de estado.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.repository

import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.data.model.Reading
import com.example.mirinconliterario.data.model.UserBook
import com.example.mirinconliterario.util.ImportRow
import com.example.mirinconliterario.util.slug
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

/** Estados de una lectura que sigue abierta (sin terminar ni abandonar). Se guardan como texto en Firestore. */
private val ACTIVE_STATUSES = listOf(EstadoLectura.LEYENDO.name, EstadoLectura.PAUSADO.name)

class LibraryRepository(private val db: FirebaseFirestore) {

    private fun library(uid: String) = db.collection("users").document(uid).collection("library")
    private fun readings(uid: String) = db.collection("users").document(uid).collection("readings")

    fun observeLibrary(uid: String): Flow<List<UserBook>> = library(uid).asFlow<UserBook>()

    fun observeReadings(uid: String): Flow<List<Reading>> = readings(uid).asFlow<Reading>()

    suspend fun getUserBook(uid: String, bookId: String): UserBook? =
        library(uid).document(bookId).get().await().toObject(UserBook::class.java)

    fun observeUserBook(uid: String, bookId: String): Flow<UserBook?> =
        library(uid).document(bookId).asFlow<UserBook>()

    /** Añade un libro del catálogo a la biblioteca (el id del documento es el del libro). */
    suspend fun addToLibrary(uid: String, book: Book, status: EstadoLectura, format: Formato) {
        val now = System.currentTimeMillis()
        library(uid).document(book.id).set(
            UserBook(
                bookId = book.id, title = book.title, authorIds = book.authorIds,
                authorNames = book.authorNames, genreIds = book.genreIds, coverUrl = book.coverUrl,
                totalPages = book.pages, totalMinutes = book.audioMinutes, status = status, format = format, addedAt = now
            )
        ).await()
        applyStatusSideEffects(uid, book.id, status, format)
    }

    /**
     * Guarda un libro importado de un archivo: la entrada de la biblioteca (con valoración y opinión, que quedan
     * privadas) y, si procede, su lectura con las fechas del archivo. Todo en un lote, o se guarda todo o nada.
     */
    suspend fun addImported(uid: String, book: Book, row: ImportRow) {
        val now = System.currentTimeMillis()
        val batch = db.batch()
        batch.set(
            library(uid).document(book.id),
            UserBook(
                bookId = book.id, title = book.title, authorIds = book.authorIds, authorNames = book.authorNames,
                genreIds = book.genreIds, coverUrl = book.coverUrl, totalPages = book.pages, totalMinutes = book.audioMinutes,
                status = row.status, format = row.format, rating = row.rating, review = row.review,
                addedAt = row.addedDate.takeIf { it > 0 } ?: now
            )
        )
        val reading = when (row.status) {
            // Fecha de fin = fecha de lectura del archivo; si no consta se deja en 0 (no cuenta en las estadísticas por año)
            EstadoLectura.LEIDO -> Reading(
                bookId = book.id, title = book.title, authorNames = book.authorNames, genreIds = book.genreIds,
                coverUrl = book.coverUrl, format = row.format, startDate = row.readDate, endDate = row.readDate,
                totalPages = book.pages, currentPage = if (row.format == Formato.AUDIOLIBRO) 0 else book.pages,
                totalMinutes = book.audioMinutes, currentMinutes = if (row.format == Formato.AUDIOLIBRO) book.audioMinutes else 0,
                status = EstadoLectura.LEIDO
            )
            EstadoLectura.LEYENDO -> Reading(
                bookId = book.id, title = book.title, authorNames = book.authorNames, genreIds = book.genreIds,
                coverUrl = book.coverUrl, format = row.format, startDate = row.addedDate.takeIf { it > 0 } ?: now,
                totalPages = book.pages, totalMinutes = book.audioMinutes, status = EstadoLectura.LEYENDO
            )
            else -> null
        }
        reading?.let { batch.set(readings(uid).document(), it) }
        batch.commit().await()
    }

    /** Cambia el estado y crea/cierra la lectura asociada con sus fechas. */
    suspend fun changeStatus(uid: String, userBook: UserBook, status: EstadoLectura) {
        val data = mutableMapOf<String, Any>("status" to status)
        // "Próxima lectura" solo tiene sentido mientras el libro está en "Por leer"
        if (status != EstadoLectura.POR_LEER && userBook.nextUp) data["nextUp"] = false
        library(uid).document(userBook.bookId).update(data).await()
        applyStatusSideEffects(uid, userBook.bookId, status, userBook.format, userBook)
    }

    /** Marca (o desmarca) un libro como próxima lectura. Solo puede haber uno: se quita la marca a los demás. */
    suspend fun setNextUp(uid: String, bookId: String, nextUp: Boolean) {
        val batch = db.batch()
        if (nextUp) {
            library(uid).whereEqualTo("nextUp", true).get().await().documents
                .filter { it.id != bookId }.forEach { batch.update(it.reference, "nextUp", false) }
        }
        batch.update(library(uid).document(bookId), "nextUp", nextUp)
        batch.commit().await()
    }

    suspend fun changeFormat(uid: String, bookId: String, format: Formato) {
        library(uid).document(bookId).update("format", format).await()
        // La lectura en curso (o en pausa) también cambia de formato (páginas <-> duración del audiolibro)
        readings(uid).whereEqualTo("bookId", bookId).whereIn("status", ACTIVE_STATUSES)
            .get().await().documents.forEach { it.reference.update("format", format).await() }
    }

    private suspend fun applyStatusSideEffects(
        uid: String, bookId: String, status: EstadoLectura, format: Formato, ub: UserBook? = null
    ) {
        val now = System.currentTimeMillis()
        // Lectura abierta: en curso o en pausa (conserva el progreso)
        val active = readings(uid).whereEqualTo("bookId", bookId)
            .whereIn("status", ACTIVE_STATUSES).get().await()
            .toObjects(Reading::class.java).firstOrNull()
        val info = ub ?: getUserBook(uid, bookId)
        when (status) {
            EstadoLectura.LEYENDO -> if (active == null) {
                readings(uid).add(newReading(info, bookId, format, now, 0L, EstadoLectura.LEYENDO)).await()
            } else if (active.status == EstadoLectura.PAUSADO) {
                readings(uid).document(active.id).update("status", EstadoLectura.LEYENDO).await()
            }
            EstadoLectura.PAUSADO -> if (active == null) {
                readings(uid).add(newReading(info, bookId, format, now, 0L, EstadoLectura.PAUSADO)).await()
            } else if (active.status == EstadoLectura.LEYENDO) {
                readings(uid).document(active.id).update("status", EstadoLectura.PAUSADO).await()
            }
            EstadoLectura.LEIDO -> if (active != null) {
                val done = if (active.format == Formato.AUDIOLIBRO)
                    mapOf("currentMinutes" to active.totalMinutes) else mapOf("currentPage" to active.totalPages)
                readings(uid).document(active.id)
                    .update(done + mapOf("status" to EstadoLectura.LEIDO, "endDate" to now)).await()
            } else {
                readings(uid).add(newReading(info, bookId, format, now, now, EstadoLectura.LEIDO)).await()
            }
            EstadoLectura.ABANDONADO -> if (active != null) {
                readings(uid).document(active.id)
                    .update(mapOf("status" to EstadoLectura.ABANDONADO, "endDate" to now)).await()
            }
            // Volver a "Por leer": la lectura abierta deja de estar en curso pero se conserva su progreso
            // (si se vuelve a leer, se reanuda donde se dejó)
            EstadoLectura.POR_LEER -> if (active != null && active.status == EstadoLectura.LEYENDO) {
                readings(uid).document(active.id).update("status", EstadoLectura.PAUSADO).await()
            }
        }
    }

    private fun newReading(
        ub: UserBook?, bookId: String, format: Formato, start: Long, end: Long, status: EstadoLectura
    ): Reading {
        val pages = ub?.totalPages ?: 0
        val minutes = ub?.totalMinutes ?: 0
        val done = status == EstadoLectura.LEIDO
        return Reading(
            bookId = bookId, title = ub?.title.orEmpty(), authorNames = ub?.authorNames.orEmpty(),
            genreIds = ub?.genreIds.orEmpty(), coverUrl = ub?.coverUrl.orEmpty(), format = format,
            startDate = start, endDate = end, totalPages = pages, totalMinutes = minutes,
            currentPage = if (done && format != Formato.AUDIOLIBRO) pages else 0,
            currentMinutes = if (done && format == Formato.AUDIOLIBRO) minutes else 0, status = status
        )
    }

    /** Guarda el progreso. Devuelve true si la lectura ha llegado al final. */
    suspend fun updateProgress(uid: String, reading: Reading, page: Int, minutes: Int): Boolean {
        val finished: Boolean
        val data = if (reading.format == Formato.AUDIOLIBRO) {
            finished = reading.totalMinutes > 0 && minutes >= reading.totalMinutes
            mapOf("currentMinutes" to minutes)
        } else {
            finished = reading.totalPages > 0 && page >= reading.totalPages
            mapOf("currentPage" to page)
        }
        readings(uid).document(reading.id).update(data).await()
        return finished
    }

    /** Fija el total de páginas / minutos (por si el libro no lo traía). */
    suspend fun updateTotals(uid: String, reading: Reading, pages: Int, minutes: Int) {
        readings(uid).document(reading.id).update(mapOf("totalPages" to pages, "totalMinutes" to minutes)).await()
        if (pages > 0) library(uid).document(reading.bookId).update("totalPages", pages).await()
    }

    suspend fun updateReadingDates(uid: String, readingId: String, start: Long, end: Long) {
        readings(uid).document(readingId).update(mapOf("startDate" to start, "endDate" to end)).await()
    }

    /**
     * Cambia la portada solo en la copia del usuario (biblioteca y sus lecturas); el catálogo compartido
     * no se modifica. [coverUrl] puede ser un enlace https o una imagen reducida en formato data URI.
     */
    suspend fun updateCover(uid: String, bookId: String, coverUrl: String) {
        library(uid).document(bookId).update("coverUrl", coverUrl).await()
        readings(uid).whereEqualTo("bookId", bookId).get().await().documents
            .forEach { it.reference.update("coverUrl", coverUrl).await() }
    }

    /**
     * Cambia el título y los autores solo en la copia del usuario (biblioteca y sus lecturas); el catálogo compartido
     * no se modifica. Los identificadores de autor se recalculan a partir de los nombres nuevos.
     */
    suspend fun updateNames(uid: String, bookId: String, title: String, authorNames: List<String>) {
        val authorIds = authorNames.map { it.slug() }
        library(uid).document(bookId).update(
            mapOf("title" to title, "authorNames" to authorNames, "authorIds" to authorIds)
        ).await()
        readings(uid).whereEqualTo("bookId", bookId).get().await().documents.forEach {
            it.reference.update(mapOf("title" to title, "authorNames" to authorNames)).await()
        }
        // Para que la ficha de un autor nuevo tenga nombre (igual que al dar de alta un libro a mano)
        authorIds.zip(authorNames).forEach { (id, name) ->
            db.collection("authors").document(id).set(mapOf("name" to name), com.google.firebase.firestore.SetOptions.merge()).await()
        }
    }

    /**
     * Corrige el total de páginas (o la duración del audiolibro) solo en la copia del usuario. Las lecturas del libro se
     * ajustan para que el progreso y las estadísticas sean coherentes: las terminadas pasan a estar al 100 % y las
     * que están en curso no pueden quedarse por encima del nuevo total.
     */
    suspend fun updateBookLength(uid: String, bookId: String, pages: Int, minutes: Int) {
        library(uid).document(bookId).update(mapOf("totalPages" to pages, "totalMinutes" to minutes)).await()
        readings(uid).whereEqualTo("bookId", bookId).get().await().documents.forEach { doc ->
            val r = doc.toObject(Reading::class.java) ?: return@forEach
            val data = mutableMapOf<String, Any>("totalPages" to pages, "totalMinutes" to minutes)
            if (r.status == EstadoLectura.LEIDO) {
                if (r.format == Formato.AUDIOLIBRO) data["currentMinutes"] = minutes else data["currentPage"] = pages
            } else {
                if (pages > 0 && r.currentPage > pages) data["currentPage"] = pages
                if (minutes > 0 && r.currentMinutes > minutes) data["currentMinutes"] = minutes
            }
            doc.reference.update(data).await()
        }
    }

    suspend fun updateGenres(uid: String, bookId: String, genreIds: List<String>) {
        library(uid).document(bookId).update("genreIds", genreIds).await()
    }

    suspend fun saveRating(uid: String, bookId: String, rating: Double, review: String, spoilers: Boolean) {
        library(uid).document(bookId).update(
            mapOf("rating" to rating, "review" to review, "hasSpoilers" to spoilers)
        ).await()
    }

    /** Elimina el libro de la biblioteca y su historial de lecturas. */
    suspend fun removeFromLibrary(uid: String, bookId: String) {
        readings(uid).whereEqualTo("bookId", bookId).get().await().documents.forEach { it.reference.delete().await() }
        library(uid).document(bookId).delete().await()
    }
}
