/**
 * Mi Rincón Literario
 * Fichero: CsvImportTest.kt
 * Funcionalidad: Tests unitarios de la importación CSV: lectura del formato, detección de separador y codificación,
 *                reconocimiento de columnas (Goodreads, StoryGraph, Excel) y normalización de valores.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario

import com.example.mirinconliterario.data.model.EstadoLectura
import com.example.mirinconliterario.data.model.Formato
import com.example.mirinconliterario.util.CsvImport
import com.example.mirinconliterario.util.SeriesSplit
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvImportTest {

    private fun day(y: Int, m: Int, d: Int) =
        Calendar.getInstance().apply { clear(); set(y, m - 1, d, 12, 0, 0) }.timeInMillis

    @Test
    fun parseCsv_handlesQuotesEscapedQuotesAndMultilineCells() {
        val rows = CsvImport.parseCsv("a,b,c\r\n\"uno, dos\",\"dijo \"\"hola\"\"\",\"línea 1\nlínea 2\"\n")
        assertEquals(2, rows.size)
        assertEquals(listOf("uno, dos", "dijo \"hola\"", "línea 1\nlínea 2"), rows[1])
    }

    @Test
    fun parseCsv_detectsSemicolonAndTabDelimiters() {
        assertEquals(listOf("Título", "Autor"), CsvImport.parseCsv("Título;Autor\nDune;Herbert")[0])
        assertEquals(listOf("Dune", "Herbert"), CsvImport.parseCsv("Título\tAutor\nDune\tHerbert")[1])
    }

    @Test
    fun decode_fallsBackToWindows1252_andKeepsUtf8() {
        val win = "Título;Autor\nEl niño;Año".toByteArray(charset("windows-1252"))
        assertEquals("Título;Autor\nEl niño;Año", CsvImport.decode(win))
        val utf8 = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Ñandú".toByteArray(Charsets.UTF_8)
        assertEquals("Ñandú", CsvImport.decode(utf8))
    }

    @Test
    fun goodreadsExport_isRecognised() {
        val csv = "Book Id,Title,Author,Additional Authors,ISBN,ISBN13,My Rating,Number of Pages,Year Published," +
            "Date Read,Date Added,Exclusive Shelf,Binding,My Review\n" +
            "1,\"The Hunger Games (The Hunger Games, #1)\",Suzanne Collins,,=\"0439023521\",=\"9780439023528\",5,374,2008," +
            "2023/05/14,2023/01/02,read,Paperback,\"Me encantó\"\n" +
            "2,Mockingjay,Suzanne Collins,,,,0,390,2010,,2023/01/02,to-read,Audiobook,\n"
        val r = CsvImport.parse(csv)
        assertTrue(r.hasTitleColumn)
        assertEquals(2, r.rows.size)
        val a = r.rows[0]
        assertEquals("The Hunger Games", a.title)                  // sin el sufijo de serie
        assertEquals("The Hunger Games", a.series)
        assertEquals(1.0, a.seriesNumber, 0.0)
        assertEquals(listOf("Suzanne Collins"), a.authors)
        assertEquals("9780439023528", a.isbn)               // se prefiere ISBN13 y se quita ="..."
        assertEquals(5.0, a.rating, 0.0)
        assertEquals(374, a.pages)
        assertEquals(2008, a.year)
        assertEquals(day(2023, 5, 14), a.readDate)
        assertEquals(EstadoLectura.LEIDO, a.status)
        assertEquals(Formato.FISICO, a.format)
        assertEquals("Me encantó", a.review)
        val b = r.rows[1]
        assertEquals(EstadoLectura.POR_LEER, b.status)
        assertEquals(Formato.AUDIOLIBRO, b.format)
        assertEquals(0, b.pages)                            // en audiolibros no se usan las páginas
        assertEquals(0.0, b.rating, 0.0)
    }

    @Test
    fun storyGraphExport_isRecognised() {
        val csv = "Title,Authors,ISBN/UID,Format,Read Status,Last Date Read,Star Rating,Review\n" +
            "Los juegos del hambre,\"Suzanne Collins, Otra Autora\",9788427202122,digital,read,2024-03-02,4.25,\n" +
            "Dune,Frank Herbert,,audio,did-not-finish,,,\n"
        val r = CsvImport.parse(csv)
        assertEquals(listOf("Suzanne Collins", "Otra Autora"), r.rows[0].authors)
        assertEquals(Formato.DIGITAL, r.rows[0].format)
        assertEquals(4.5, r.rows[0].rating, 0.0)             // 4,25 se redondea a medias estrellas
        assertEquals(day(2024, 3, 2), r.rows[0].readDate)
        assertEquals(EstadoLectura.ABANDONADO, r.rows[1].status)
        assertEquals(Formato.AUDIOLIBRO, r.rows[1].format)
    }

    @Test
    fun spanishExcelCsv_withSemicolonsAndDmyDates() {
        val csv = "Título;Autor;Páginas;Año;Valoración;Fecha de lectura\n" +
            "El niño del pijama de rayas;John Boyne;224;2006;4,5;03/04/2021\n" +
            "Cien años de soledad;Gabriel García Márquez;;1967;9;15-08-2020\n"
        val r = CsvImport.parse(csv)
        assertEquals(2, r.rows.size)
        assertEquals(4.5, r.rows[0].rating, 0.0)
        assertEquals(day(2021, 4, 3), r.rows[0].readDate)    // día/mes en fechas ambiguas
        assertEquals(4.5, r.rows[1].rating, 0.0)             // 9 sobre 10 -> 4,5
        assertEquals(day(2020, 8, 15), r.rows[1].readDate)
        assertEquals(EstadoLectura.LEIDO, r.rows[0].status)  // sin columna de estado se asumen leídos
        assertEquals(listOf("Gabriel García Márquez"), r.rows[1].authors)
    }

    @Test
    fun rowsWithoutTitleAreSkipped_andMissingTitleColumnIsReported() {
        val r = CsvImport.parse("Título,Autor\nDune,Herbert\n,Alguien\n")
        assertEquals(1, r.rows.size)
        assertEquals(1, r.skipped)
        val bad = CsvImport.parse("Nombre,Cosa\nx,y\n")
        assertFalse(bad.hasTitleColumn)
        assertTrue(bad.rows.isEmpty())
    }

    @Test
    fun splitSeries_removesSeriesSuffixButKeepsSubtitles() {
        assertEquals(SeriesSplit("Adversaria del Villano", "Asistente del Villano", 4.0),
            CsvImport.splitSeries("Adversaria del Villano (Asistente del Villano, #4)"))
        assertEquals(SeriesSplit("Alfa", "Bridge&Alpha", 2.0), CsvImport.splitSeries("Alfa (Bridge&Alpha, #2)"))
        assertEquals(SeriesSplit("Una corte de alas y ruina", "ACOTAR", 3.0),
            CsvImport.splitSeries("Una corte de alas y ruina (ACOTAR, #3)"))
        assertEquals(SeriesSplit("Novela corta", "Serie", 0.5), CsvImport.splitSeries("Novela corta (Serie #0,5)"))
        assertEquals(SeriesSplit("Foo (bar)", "Mi serie", 1.0), CsvImport.splitSeries("Foo (bar) (Mi serie, #1)"))
        // Un paréntesis sin "#número" es un subtítulo: no se toca
        assertEquals(SeriesSplit("Alchemised (No queda nadie a quien salvar)"),
            CsvImport.splitSeries("Alchemised (No queda nadie a quien salvar)"))
        assertEquals(SeriesSplit("Sin serie"), CsvImport.splitSeries("Sin serie"))
    }

    @Test
    fun parse_cleansTitlesAndKeepsSeriesForCollections() {
        val csv = "Title,Author,Exclusive Shelf\n" +
            "\"Sinsajo (Los Juegos del Hambre, #3)\",Suzanne Collins,read\n" +
            "\"En llamas (Los Juegos del Hambre, #2)\",Suzanne Collins,read\n" +
            "Calliope (La voz de las llamas),Autora,to-read\n"
        val rows = CsvImport.parse(csv).rows
        assertEquals(listOf("Sinsajo", "En llamas", "Calliope (La voz de las llamas)"), rows.map { it.title })
        assertEquals(listOf("Los Juegos del Hambre", "Los Juegos del Hambre", ""), rows.map { it.series })
        assertEquals(listOf(3.0, 2.0, 0.0), rows.map { it.seriesNumber })
        // La clave de duplicados es la misma con o sin sufijo: un libro ya importado "con serie" se reconoce
        assertEquals(CsvImport.dedupeKey("Sinsajo", "Suzanne Collins"),
            CsvImport.dedupeKey(CsvImport.splitSeries("Sinsajo (Los Juegos del Hambre, #3)").title, "Suzanne Collins"))
    }

    @Test
    fun valueNormalisers() {
        assertEquals(0.0, CsvImport.parseRating("0"), 0.0)
        assertEquals(0.0, CsvImport.parseRating("abc"), 0.0)
        assertEquals(0.0, CsvImport.parseRating("55"), 0.0)
        assertEquals(3.5, CsvImport.parseRating("3,5"), 0.0)
        assertEquals(0L, CsvImport.parseDate("no es fecha"))
        assertEquals(0L, CsvImport.parseDate("31/02/abcd"))
        assertEquals(day(2023, 12, 31), CsvImport.parseDate("2023-12-31 18:45:00"))
        assertEquals("", CsvImport.cleanIsbn("=\"123\""))
        assertEquals("9788425371745", CsvImport.cleanIsbn("=\"9788425371745\""))
    }
}
