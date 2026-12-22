package com.chethan616.clearpdf.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTypesRegistryTest {

    @Test
    fun resolvesRegisteredOfficeFormatsThroughTheSharedCatalog() {
        assertEquals(
            OfficeFormatRegistry.Family.DOCUMENTS,
            DocumentTypes.formatOf("AnnualReport.DOCX")?.family,
        )
        assertEquals(
            OfficeFormatRegistry.Family.SPREADSHEETS,
            DocumentTypes.formatOf("Budget.CSV")?.family,
        )
        assertEquals(
            OfficeFormatRegistry.Family.PRESENTATIONS,
            DocumentTypes.formatOf("Pitch.PPTX")?.family,
        )
    }

    @Test
    fun bookFormatsReportTheirActualReaderStatus() {
        assertEquals(
            OfficeFormatRegistry.Capability.VIEW,
            DocumentTypes.formatOf("Novel.EPUB")?.capability,
        )
        assertEquals(
            OfficeFormatRegistry.Capability.VIEW,
            DocumentTypes.formatOf("Novel.FB2")?.capability,
        )
        assertTrue(DocumentTypes.isOpenable(DocumentTypes.EPUB, "Novel.epub"))
        assertTrue(DocumentTypes.EPUB in DocumentTypes.OPENABLE)
        assertTrue(DocumentTypes.isOpenable(DocumentTypes.FB2, "Novel.fb2"))
        assertTrue(DocumentTypes.FB2 in DocumentTypes.OPENABLE)
        assertNull(DocumentTypes.formatOf("unknown.filetype"))
    }

    @Test
    fun bookFormatsKeepTheirExtensionAndMimeWhenSharedOrSaved() {
        assertEquals(DocumentTypes.FB2, DocumentTypes.mimeOf("Novel.FB2"))
        assertEquals(DocumentTypes.EPUB, DocumentTypes.mimeOf("Novel.EPUB"))
        org.junit.Assert.assertTrue(DocumentTypes.keepsExtension("Novel.fb2"))
        org.junit.Assert.assertTrue(DocumentTypes.keepsExtension("Novel.epub"))
    }

    @Test
    fun pdfTitlesRemoveExtensionsWithoutCaseSensitivity() {
        assertEquals("Report", DocumentTypes.title("Report.pdf"))
        assertEquals("Report", DocumentTypes.title("Report.PDF"))
        assertEquals("Report", DocumentTypes.title("Report.Pdf"))
        assertEquals("Report.final", DocumentTypes.title("Report.final.PdF"))
        assertEquals("Report.docx", DocumentTypes.title("Report.docx"))
        assertEquals("Untitled", DocumentTypes.title("Untitled"))
    }

    @Test
    fun openableMimeTypesIgnoreCaseWhitespaceAndParameters() {
        assertTrue(DocumentTypes.isOpenable(" APPLICATION/PDF; charset=binary ", "report"))
        assertTrue(DocumentTypes.isOpenable(
            "APPLICATION/VND.OPENXMLFORMATS-OFFICEDOCUMENT.WORDPROCESSINGML.DOCUMENT",
            "report",
        ))
        assertTrue(DocumentTypes.isOpenable("TEXT/CSV; charset=utf-8", "data"))
        assertTrue(DocumentTypes.isOpenable("IMAGE/PNG", "picture"))
        assertTrue(!DocumentTypes.isOpenable("application/x-unknown", "unknown.bin"))
    }

    @Test
    fun activeFormatsResolveToTheirCorrectFileListKinds() {
        assertEquals(DocumentTypes.Kind.Word, DocumentTypes.kindOf("Report.docx"))
        assertEquals(DocumentTypes.Kind.Sheets, DocumentTypes.kindOf("Budget.xlsx"))
        assertEquals(DocumentTypes.Kind.Slides, DocumentTypes.kindOf("Pitch.pptx"))
        assertEquals(DocumentTypes.Kind.Text, DocumentTypes.kindOf("Notes.md"))
        assertEquals(DocumentTypes.Kind.Books, DocumentTypes.kindOf("Novel.epub"))
        assertEquals(DocumentTypes.Kind.Books, DocumentTypes.kindOf("Novel.fb2"))
    }
}
