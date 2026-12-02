/**
 * Mi Rincón Literario
 * Fichero: OpenLibraryApi.kt
 * Funcionalidad: Servicio Retrofit para Open Library (API gratuita y sin clave) que se usa como respaldo cuando
 *                Google Books alcanza su límite de consultas. Incluye los DTO y el mapper al modelo Book.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.remote

import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.util.GenreMapper
import com.example.mirinconliterario.util.slug
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenLibraryApi {
    /** Busca obras. Los parámetros nulos no se envían. */
    @GET("search.json")
    suspend fun search(
        @Query("q") q: String? = null,
        @Query("title") title: String? = null,
        @Query("author") author: String? = null,
        @Query("isbn") isbn: String? = null,
        /** Código de idioma de Open Library (por ejemplo "spa"); filtra por obras con edición en ese idioma. */
        @Query("language") language: String? = null,
        @Query("limit") limit: Int = 20,
        @Query("fields") fields: String = FIELDS
    ): OpenLibraryResponse

    companion object {
        /** Con "editions..." se pide también la edición que mejor encaja (título, portada, ISBN y páginas en ese idioma). */
        const val FIELDS = "key,title,author_name,first_publish_year,number_of_pages_median,cover_i,isbn,subject," +
            "editions,editions.title,editions.cover_i,editions.isbn,editions.publish_year,editions.number_of_pages"

        fun create(): OpenLibraryApi {
            // Open Library pide identificar la aplicación con un User-Agent
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", "MiRinconLiterario/1.0 (proyecto educativo DAM)").build()
                )
            }.build()
            return Retrofit.Builder()
                .baseUrl("https://openlibrary.org/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(OpenLibraryApi::class.java)
        }
    }
}

data class OpenLibraryResponse(val docs: List<OpenLibraryDoc>? = null)

data class OpenLibraryDoc(
    val key: String? = null,
    val title: String? = null,
    @SerializedName("author_name") val authorNames: List<String>? = null,
    @SerializedName("first_publish_year") val firstPublishYear: Int? = null,
    @SerializedName("number_of_pages_median") val pages: Int? = null,
    @SerializedName("cover_i") val coverId: Long? = null,
    val isbn: List<String>? = null,
    val subject: List<String>? = null,
    /** Ediciones que encajan con la búsqueda (con language=spa, las ediciones en español). */
    val editions: OpenLibraryEditions? = null
)

data class OpenLibraryEditions(val docs: List<OpenLibraryEdition>? = null)

data class OpenLibraryEdition(
    val title: String? = null,
    @SerializedName("cover_i") val coverId: Long? = null,
    val isbn: List<String>? = null,
    @SerializedName("publish_year") val publishYears: List<Int>? = null,
    @SerializedName("number_of_pages") val pages: Int? = null
)

private fun List<String>?.bestIsbn(): String =
    orEmpty().firstOrNull { it.length == 13 } ?: orEmpty().firstOrNull().orEmpty()

fun openLibraryCoverUrl(id: Long?): String = id?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }.orEmpty()

/** Portada de Open Library a partir del ISBN (si no existe, Open Library no devuelve imagen). */
fun openLibraryCoverByIsbn(isbn: String): String = "https://covers.openlibrary.org/b/isbn/$isbn-M.jpg?default=false"

/**
 * Convierte un resultado de Open Library en un Book (sin id de Firestore todavía).
 * Si viene una edición (p. ej. en español) se prefieren su título, portada, ISBN, año y páginas;
 * lo que falte se completa con los datos de la obra.
 */
fun OpenLibraryDoc.toBook(): Book? {
    val edition = editions?.docs?.firstOrNull()
    val title = (edition?.title ?: title)?.takeIf { it.isNotBlank() } ?: return null
    val authors = authorNames.orEmpty()
    return Book(
        openLibraryId = key.orEmpty(),
        title = title,
        authorIds = authors.map { it.slug() },
        authorNames = authors,
        genreIds = GenreMapper.toGenreIds(subject.orEmpty()),
        isbn = edition?.isbn.bestIsbn().ifBlank { isbn.bestIsbn() },
        pages = edition?.pages ?: pages ?: 0,
        coverUrl = openLibraryCoverUrl(edition?.coverId ?: coverId),
        publishedYear = edition?.publishYears?.minOrNull() ?: firstPublishYear ?: 0
    )
}
