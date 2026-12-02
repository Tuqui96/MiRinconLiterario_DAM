/**
 * Mi Rincón Literario
 * Fichero: Isbn.kt
 * Funcionalidad: Utilidades de ISBN: limpieza (guiones y espacios), validación del dígito de control y conversión
 *                entre ISBN-10 e ISBN-13 (un mismo libro puede estar registrado con cualquiera de las dos formas).
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.util

object Isbn {

    /** Deja solo dígitos (y la X final del ISBN-10) en mayúsculas. */
    fun clean(input: String): String = input.filter { it.isDigit() || it == 'x' || it == 'X' }.uppercase()

    fun isValid13(isbn: String): Boolean {
        if (isbn.length != 13 || !isbn.all { it.isDigit() }) return false
        val sum = isbn.take(12).mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum()
        return (10 - sum % 10) % 10 == isbn[12] - '0'
    }

    fun isValid10(isbn: String): Boolean {
        if (isbn.length != 10 || !isbn.take(9).all { it.isDigit() }) return false
        return check10(isbn.take(9)) == isbn[9]
    }

    private fun check10(first9: String): Char {
        val sum = first9.mapIndexed { i, c -> (c - '0') * (10 - i) }.sum()
        return when (val r = (11 - sum % 11) % 11) { 10 -> 'X'; else -> ('0' + r) }
    }

    /** ISBN-10 -> ISBN-13 (prefijo 978). Devuelve null si el de entrada no es válido. */
    fun to13(isbn10: String): String? {
        if (!isValid10(isbn10)) return null
        val first12 = "978" + isbn10.take(9)
        val sum = first12.mapIndexed { i, c -> (c - '0') * if (i % 2 == 0) 1 else 3 }.sum()
        return first12 + ((10 - sum % 10) % 10)
    }

    /** ISBN-13 -> ISBN-10 (solo los que empiezan por 978 tienen equivalente). */
    fun to10(isbn13: String): String? {
        if (!isValid13(isbn13) || !isbn13.startsWith("978")) return null
        val first9 = isbn13.substring(3, 12)
        return first9 + check10(first9)
    }

    /**
     * Formas con las que probar la búsqueda: la escrita y su equivalente (10 <-> 13).
     * Si lo escrito no parece un ISBN válido, devuelve solo la versión limpia (por si la base de datos lo conoce igual).
     */
    fun variants(input: String): List<String> {
        val c = clean(input)
        val other = when (c.length) { 10 -> to13(c); 13 -> to10(c); else -> null }
        return listOfNotNull(c.takeIf { it.isNotEmpty() }, other).distinct()
    }

    fun looksLikeIsbn(input: String): Boolean = clean(input).length.let { it == 10 || it == 13 }
}
