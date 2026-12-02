/**
 * Mi Rincón Literario
 * Fichero: GoogleBooksApi.kt
 * Funcionalidad: Servicio Retrofit para la Google Books API, con sus DTO y el mapper al modelo Book.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.data.remote

import com.example.mirinconliterario.BuildConfig
import com.example.mirinconliterario.data.model.Book
import com.example.mirinconliterario.util.GenreMapper
import com.example.mirinconliterario.util.slug
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleBooksApi {
    /** Busca volúmenes. q admite "intitle:", "inauthor:" e "isbn:". */
    @GET("volumes")
    suspend fun searchVolumes(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("langRestrict") lang: String? = null,
        @Query("key") key: String? = BuildConfig.GOOGLE_BOOKS_API_KEY.ifBlank { null }
    ): VolumesResponse

    companion object {
        fun create(): GoogleBooksApi = Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/books/v1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GoogleBooksApi::class.java)
    }
}

data class VolumesResponse(val items: List<VolumeDto>? = null)

data class VolumeDto(val id: String? = null, val volumeInfo: VolumeInfoDto? = null)

data class VolumeInfoDto(
    val title: String? = null,
    val authors: List<String>? = null,
    val publishedDate: String? = null,
    val description: String? = null,
    val pageCount: Int? = null,
    val categories: List<String>? = null,
    val imageLinks: ImageLinksDto? = null,
    val industryIdentifiers: List<IdentifierDto>? = null
)

data class ImageLinksDto(val thumbnail: String? = null, val smallThumbnail: String? = null)

data class IdentifierDto(val type: String? = null, val identifier: String? = null)

/** Convierte un DTO de la API en un Book del modelo (sin id de Firestore todavía). */
fun VolumeDto.toBook(): Book? {
    val info = volumeInfo ?: return null
    val title = info.title?.takeIf { it.isNotBlank() } ?: return null
    val authors = info.authors.orEmpty()
    // Google devuelve http; Android bloquea tráfico en claro, así que forzamos https
    val cover = (info.imageLinks?.thumbnail ?: info.imageLinks?.smallThumbnail).orEmpty()
        .replace("http://", "https://")
    val isbn = info.industryIdentifiers?.firstOrNull { it.type == "ISBN_13" }?.identifier
        ?: info.industryIdentifiers?.firstOrNull()?.identifier.orEmpty()
    return Book(
        googleId = id.orEmpty(),
        title = title,
        authorIds = authors.map { it.slug() },
        authorNames = authors,
        genreIds = GenreMapper.toGenreIds(info.categories.orEmpty()),
        isbn = isbn,
        pages = info.pageCount ?: 0,
        coverUrl = cover,
        description = info.description.orEmpty(),
        publishedYear = info.publishedDate?.take(4)?.toIntOrNull() ?: 0
    )
}
