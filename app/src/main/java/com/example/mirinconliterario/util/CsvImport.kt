/**
 * Mi Rincón Literario
 * Fichero: CsvImport.kt
 * Funcionalidad: Lectura de archivos CSV para importar libros ya leídos desde otros servicios (Goodreads, StoryGraph,
 *                Excel/Sheets). Detecta la codificación y el separador, reconoce las columnas por su nombre y
 *                normaliza fechas, valoraciones, estados y formatos. Es lógica pura, sin Android, y está probada.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.text.Normalizer
import java.util.Calendar
import kotlin.math.roundToInt

/** Un libro leído del archivo, ya normalizado. */
data class ImportRow(
    val line: Int,
    val title: String,
    val authors: List<String> = emptyList(),
    val isbn: String = "",
    val pages: Int = 0,
    val year: Int = 0,
    val rating: Double = 0.0,
    /** Fecha de lectura (milisegundos) o 0 si no consta. */
    val readDate: Long = 0L,
    val addedDate: Long = 0L,
    val status: EstadoLectura = EstadoLectura.LEIDO,
    val format: Formato = Formato.FISICO,
    val review: String = "",
    /** Serie a la que pertenece (p. ej. "Los Juegos del Hambre") y su número, sacados del título. */
    val series: String = "",
    val seriesNumber: Double = 0.0
)

/** Título sin el sufijo de serie, y la serie con su número (vacíos/0 si el título no lo trae). */
data class SeriesSplit(val title: String, val series: String = "", val number: Double = 0.0)

data class ImportParseResult(
    val rows: List<ImportRow>,
    /** Filas con datos pero sin título (no se pueden importar). */
    val skipped: Int,
    val hasTitleColumn: Boolean,
    /** Nombres originales de las columnas que se han reconocido (para enseñarlos en la vista previa). */
    val recognizedColumns: List<String>
)

object CsvImport {

    /** Decodifica el archivo: UTF-8 (con o sin BOM) y, si no es válido, Windows-1252 (típico de Excel en España). */
    fun decode(bytes: ByteArray): String {
        val body = if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte())
            bytes.copyOfRange(3, bytes.size) else bytes
        val decoder = Charsets.UTF_8.newDecoder()
            .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
            .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(body)).toString()
        } catch (e: CharacterCodingException) {
            String(body, charset("windows-1252"))
        }
    }

    /** Separa el texto en filas y celdas. Admite comillas, comillas dobles escapadas y saltos de línea dentro de celdas. */
    fun parseCsv(text: String): List<List<String>> {
        val delimiter = detectDelimiter(text)
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        fun endCell() { row.add(cell.toString()); cell.clear() }
        fun endRow() { endCell(); rows.add(row); row = mutableListOf() }
        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && i + 1 < text.length && text[i + 1] == '"' -> { cell.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == delimiter -> endCell()
                !inQuotes && c == '\n' -> endRow()
                !inQuotes && c == '\r' -> {
                    // "\r\n" cuenta como un solo salto de línea
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                    endRow()
                }
                else -> cell.append(c)
            }
            i++
        }
        if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }

    /** El separador es el que más aparece (fuera de comillas) en la primera línea: coma, punto y coma o tabulador. */
    private fun detectDelimiter(text: String): Char {
        var inQuotes = false
        val counts = mutableMapOf(',' to 0, ';' to 0, '\t' to 0)
        for (c in text) {
            if (c == '"') inQuotes = !inQuotes
            else if (!inQuotes && (c == '\n' || c == '\r')) break
            else if (!inQuotes && c in counts) counts[c] = counts.getValue(c) + 1
        }
        return counts.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key ?: ','
    }

    // ---------- Reconocimiento de columnas ----------

    private enum class Col { TITLE, AUTHOR, AUTHORS_LIST, ISBN13, ISBN_UID, ISBN, PAGES, YEAR, YEAR_ORIGINAL, RATING, READ_DATE,
        ADDED_DATE, STATUS, FORMAT, REVIEW }

    /** Nombre de columna normalizado (minúsculas, sin acentos ni símbolos) -> tipo de dato. */
    private val columnNames: Map<String, Col> = mapOf(
        "title" to Col.TITLE, "titulo" to Col.TITLE, "booktitle" to Col.TITLE,
        "author" to Col.AUTHOR, "autor" to Col.AUTHOR, "autora" to Col.AUTHOR,
        "authors" to Col.AUTHORS_LIST, "autores" to Col.AUTHORS_LIST,
        "isbn13" to Col.ISBN13, "isbnuid" to Col.ISBN_UID, "isbn" to Col.ISBN,
        "numberofpages" to Col.PAGES, "pages" to Col.PAGES, "paginas" to Col.PAGES, "npaginas" to Col.PAGES,
        "yearpublished" to Col.YEAR, "year" to Col.YEAR, "ano" to Col.YEAR, "anio" to Col.YEAR, "anodepublicacion" to Col.YEAR,
        "originalpublicationyear" to Col.YEAR_ORIGINAL,
        "myrating" to Col.RATING, "rating" to Col.RATING, "starrating" to Col.RATING, "valoracion" to Col.RATING,
        "puntuacion" to Col.RATING, "nota" to Col.RATING,
        "dateread" to Col.READ_DATE, "lastdateread" to Col.READ_DATE, "fechadelectura" to Col.READ_DATE,
        "fechalectura" to Col.READ_DATE, "fechafin" to Col.READ_DATE, "readdate" to Col.READ_DATE, "fechadefin" to Col.READ_DATE,
        "dateadded" to Col.ADDED_DATE, "fechaanadido" to Col.ADDED_DATE, "fechadealta" to Col.ADDED_DATE,
        "exclusiveshelf" to Col.STATUS, "readstatus" to Col.STATUS, "status" to Col.STATUS, "estado" to Col.STATUS,
        "binding" to Col.FORMAT, "format" to Col.FORMAT, "formato" to Col.FORMAT,
        "myreview" to Col.REVIEW, "review" to Col.REVIEW, "opinion" to Col.REVIEW, "resena" to Col.REVIEW,
        "comentario" to Col.REVIEW
    )

    private fun normalizeHeader(h: String): String =
        Normalizer.normalize(h.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "").filter { it.isLetterOrDigit() }

    fun parse(text: String): ImportParseResult {
        val table = parseCsv(text.removePrefix("﻿")).filter { r -> r.any { it.isNotBlank() } }
        if (table.isEmpty()) return ImportParseResult(emptyList(), 0, false, emptyList())

        val header = table.first()
        val index = mutableMapOf<Col, Int>()
        val recognized = mutableListOf<String>()
        header.forEachIndexed { i, name ->
            val col = columnNames[normalizeHeader(name)]
            if (col != null && col !in index) { index[col] = i; recognized.add(name.trim()) }
        }
        if (Col.TITLE !in index) return ImportParseResult(emptyList(), 0, false, recognized)

        fun cell(r: List<String>, col: Col) = index[col]?.let { r.getOrNull(it) }?.trim().orEmpty()

        var skipped = 0
        val rows = mutableListOf<ImportRow>()
        table.drop(1).forEachIndexed { n, r ->
            val rawTitle = cell(r, Col.TITLE)
            if (rawTitle.isBlank()) { skipped++; return@forEachIndexed }
            val split = splitSeries(rawTitle)
            val title = split.title
            val readDate = parseDate(cell(r, Col.READ_DATE))
            val format = parseFormat(cell(r, Col.FORMAT))
            val authors = when {
                cell(r, Col.AUTHORS_LIST).isNotBlank() -> splitAuthors(cell(r, Col.AUTHORS_LIST), commaToo = true)
                else -> splitAuthors(cell(r, Col.AUTHOR), commaToo = false)
            }
            val isbn = listOf(Col.ISBN13, Col.ISBN_UID, Col.ISBN).map { cleanIsbn(cell(r, it)) }.firstOrNull { it.isNotEmpty() }.orEmpty()
            val statusText = cell(r, Col.STATUS)
            rows.add(
                ImportRow(
                    line = n + 2, title = title, authors = authors, isbn = isbn,
                    pages = if (format == Formato.AUDIOLIBRO) 0 else cell(r, Col.PAGES).filter { it.isDigit() }.toIntOrNull() ?: 0,
                    year = parseYear(cell(r, Col.YEAR).ifBlank { cell(r, Col.YEAR_ORIGINAL) }),
                    rating = parseRating(cell(r, Col.RATING)),
                    readDate = readDate, addedDate = parseDate(cell(r, Col.ADDED_DATE)),
                    status = parseStatus(statusText, hasStatusColumn = Col.STATUS in index, readDate = readDate),
                    format = format, review = cell(r, Col.REVIEW),
                    series = split.series, seriesNumber = split.number
                )
            )
        }
        return ImportParseResult(rows, skipped, true, recognized)
    }

    /**
     * Goodreads escribe la serie al final del título: "Legend (Legend, #1)". Se separa en título, serie y número.
     * Solo se quita si lleva "#número": un subtítulo entre paréntesis ("Alchemised (No queda nadie…)") se conserva.
     */
    private val seriesRegex =
        Regex("^(.*\\S)\\s*\\(\\s*([^()]+?)\\s*,?\\s*#\\s*([0-9]+(?:[.,][0-9]+)?)(?:\\s*-\\s*[0-9.]+)?\\s*\\)\\s*$")

    fun splitSeries(raw: String): SeriesSplit {
        val m = seriesRegex.find(raw.trim()) ?: return SeriesSplit(raw.trim())
        val number = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: 0.0
        return SeriesSplit(m.groupValues[1].trim(), m.groupValues[2].trim(), number)
    }

    /** Clave para detectar libros repetidos cuando no hay ISBN: título + primer autor, sin mayúsculas ni acentos. */
    fun dedupeKey(title: String, firstAuthor: String?): String = title.slug() + "|" + firstAuthor.orEmpty().slug()

    // ---------- Normalización de valores ----------

    /** Goodreads exporta el ISBN como ="9780439023528": se quitan los adornos y se valida la longitud. */
    fun cleanIsbn(raw: String): String {
        val c = Isbn.clean(raw)
        return if (c.length == 10 || c.length == 13) c else ""
    }

    private fun splitAuthors(raw: String, commaToo: Boolean): List<String> {
        val regex = if (commaToo) Regex("\\s*[;|,]\\s*|\\s+&\\s+") else Regex("\\s*[;|]\\s*|\\s+&\\s+")
        return raw.split(regex).map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun parseYear(raw: String): Int =
        Regex("\\d{4}").find(raw)?.value?.toIntOrNull()?.takeIf { it in 1000..2100 } ?: 0

    /** Valoración de 0,5 a 5. Acepta coma o punto decimal; si viene sobre 10 se divide entre 2; 0 significa "sin valorar". */
    fun parseRating(raw: String): Double {
        val v = raw.trim().replace(',', '.').toDoubleOrNull() ?: return 0.0
        val onFive = when {
            v <= 5.0 -> v
            v <= 10.0 -> v / 2
            else -> return 0.0
        }
        return ((onFive * 2).roundToInt() / 2.0).coerceIn(0.0, 5.0)
    }

    /**
     * Fechas habituales: 2023/05/14, 2023-05-14 (con o sin hora), 14/05/2023, 14-05-2023, 14.05.2023.
     * Si el día y el mes son ambiguos (03/04/2023) se interpreta día/mes, como es normal en español.
     * Devuelve milisegundos (mediodía local, para evitar saltos de día) o 0 si no es una fecha válida.
     */
    fun parseDate(raw: String): Long {
        val t = raw.trim()
        if (t.isEmpty()) return 0L
        val ymd = Regex("^(\\d{4})[/.-](\\d{1,2})[/.-](\\d{1,2})").find(t)
        val dmy = Regex("^(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4})").find(t)
        val (y, m, d) = when {
            ymd != null -> Triple(ymd.groupValues[1].toInt(), ymd.groupValues[2].toInt(), ymd.groupValues[3].toInt())
            dmy != null -> {
                val a = dmy.groupValues[1].toInt(); val b = dmy.groupValues[2].toInt()
                if (b > 12) Triple(dmy.groupValues[3].toInt(), a, b) else Triple(dmy.groupValues[3].toInt(), b, a)
            }
            else -> return 0L
        }
        if (m !in 1..12 || d !in 1..31 || y !in 1900..2100) return 0L
        return Calendar.getInstance().apply { clear(); set(y, m - 1, d, 12, 0, 0) }.timeInMillis
    }

    fun parseStatus(raw: String, hasStatusColumn: Boolean, readDate: Long): EstadoLectura {
        val t = normalizeHeader(raw)
        return when {
            t in setOf("read", "leido", "leida", "finished", "completado", "terminado") -> EstadoLectura.LEIDO
            t in setOf("currentlyreading", "reading", "leyendo", "encurso") -> EstadoLectura.LEYENDO
            t in setOf("toread", "wanttoread", "porleer", "pendiente", "tbr") -> EstadoLectura.POR_LEER
            t in setOf("didnotfinish", "dnf", "abandonado", "abandonada", "abandoned") -> EstadoLectura.ABANDONADO
            // Sin columna de estado se asume que son libros ya leídos (el caso de uso de la importación)
            !hasStatusColumn || t.isEmpty() -> EstadoLectura.LEIDO
            else -> if (readDate > 0) EstadoLectura.LEIDO else EstadoLectura.POR_LEER
        }
    }

    fun parseFormat(raw: String): Formato {
        val t = raw.lowercase()
        return when {
            "audio" in t -> Formato.AUDIOLIBRO
            listOf("kindle", "ebook", "e-book", "digital", "epub", "pdf").any { it in t } -> Formato.DIGITAL
            else -> Formato.FISICO
        }
    }
}
