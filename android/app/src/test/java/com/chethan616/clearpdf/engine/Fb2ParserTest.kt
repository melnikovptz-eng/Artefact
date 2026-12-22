package com.chethan616.clearpdf.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
class Fb2ParserTest {

    @Test
    fun readsCyrillicMetadataAndBodyText() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <FictionBook xmlns="http://www.gribuser.ru/xml/fictionbook/2.0">
              <description><title-info>
                <genre>prose</genre>
                <author><first-name>Иван</first-name><middle-name>Иванович</middle-name><last-name>Петров</last-name></author>
                <book-title>Тестовая книга</book-title>
              </title-info></description>
              <body><section><title><p>Глава первая</p></title>
                <p>Первый абзац &amp; второй фрагмент.</p>
                <p>Второй абзац.</p>
              </section></body>
            </FictionBook>
        """.trimIndent()

        val book = Fb2Parser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

        assertEquals("Тестовая книга", book.title)
        assertEquals("Иван Иванович Петров", book.author)
        assertEquals(listOf("Глава первая", "Первый абзац & второй фрагмент.", "Второй абзац."), book.paragraphs)
    }

    @Test
    fun handlesMissingMetadataAndEmptyBody() {
        val xml = """<FictionBook><body><section><p>Только текст</p></section></body></FictionBook>"""
        val book = Fb2Parser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))

        assertEquals("Без названия", book.title)
        assertTrue(book.authors.isEmpty())
        assertEquals("Только текст", book.plainText)
    }

    @Test
    fun ignoresNotesBody() {
        val xml = """<FictionBook><body><p>Основной текст</p></body><body name="notes"><p>Сноска</p></body></FictionBook>"""
        val book = Fb2Parser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals("Основной текст", book.plainText)
    }
}
