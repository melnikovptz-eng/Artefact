package com.chethan616.clearpdf.engine

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

/**
 * Small, defensive FictionBook 2 metadata and text extractor.
 *
 * This is deliberately not advertised as a full FB2 reader: binary images, stylesheets,
 * footnotes and page navigation need a dedicated reading UI. It provides the safe parsing
 * foundation for the planned Books feature without pretending the format is already openable.
 */
object Fb2Parser {

    data class Book(
        val title: String,
        val authors: List<String>,
        val paragraphs: List<String>,
    ) {
        val author: String get() = authors.joinToString(", ")
        val plainText: String get() = paragraphs.joinToString("\n\n")
    }

    fun parse(input: InputStream): Book {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(input, null)
        }

        var inDescription = false
        var inTitleInfo = false
        var inBody = false
        var inBookTitle = false
        var inAuthor = false
        var inParagraph = false
        var inParagraphTitle = false
        var authorFirst = ""
        var authorMiddle = ""
        var authorLast = ""
        var title = ""
        val authors = mutableListOf<String>()
        val paragraphs = mutableListOf<String>()
        val paragraph = StringBuilder()

        fun flushAuthor() {
            val name = listOf(authorFirst, authorMiddle, authorLast)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .trim()
            if (name.isNotEmpty() && name !in authors) authors += name
            authorFirst = ""
            authorMiddle = ""
            authorLast = ""
        }

        fun flushParagraph() {
            val value = paragraph.toString().replace(Regex("\\s+"), " ").trim()
            if (value.isNotEmpty()) paragraphs += value
            paragraph.setLength(0)
            inParagraph = false
        }

        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "description" -> inDescription = true
                    "title-info" -> if (inDescription) inTitleInfo = true
                    "author" -> if (inTitleInfo) inAuthor = true
                    "first-name", "firstname" -> if (inAuthor) authorFirst = parser.nextText().trim()
                    "middle-name", "middlename" -> if (inAuthor) authorMiddle = parser.nextText().trim()
                    "last-name", "lastname" -> if (inAuthor) authorLast = parser.nextText().trim()
                    "book-title" -> if (inTitleInfo) inBookTitle = true
                    "body" -> if (parser.getAttributeValue(null, "name") != "notes") inBody = true
                    "p", "v" -> if (inBody) {
                        if (inParagraph) flushParagraph()
                        inParagraph = true
                    }
                    "subtitle" -> if (inBody) {
                        if (inParagraph) flushParagraph()
                        inParagraph = true
                        inParagraphTitle = true
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    val text = parser.text.orEmpty()
                    when {
                        inBookTitle -> title += text
                        inParagraph && inBody -> paragraph.append(text)
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name.lowercase()) {
                    "author" -> if (inAuthor) {
                        flushAuthor()
                        inAuthor = false
                    }
                    "book-title" -> inBookTitle = false
                    "title-info" -> inTitleInfo = false
                    "description" -> inDescription = false
                    "p", "v", "subtitle" -> if (inParagraph) {
                        flushParagraph()
                        inParagraphTitle = false
                    }
                    "body" -> {
                        if (inParagraph) flushParagraph()
                        inBody = false
                    }
                }
            }
            parser.next()
        }

        if (inParagraph) flushParagraph()
        return Book(
            title = title.replace(Regex("\\s+"), " ").trim().ifEmpty { "Без названия" },
            authors = authors,
            paragraphs = paragraphs,
        )
    }
}
