package com.chethan616.clearpdf.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun plannedBookFormatsAreVisibleInCatalogButNotOfferedAsOpenable() {
        assertEquals(
            OfficeFormatRegistry.Capability.PLANNED,
            DocumentTypes.formatOf("Novel.EPUB")?.capability,
        )
        assertEquals(
            OfficeFormatRegistry.Capability.PLANNED,
            DocumentTypes.formatOf("Novel.FB2")?.capability,
        )
        org.junit.Assert.assertFalse(DocumentTypes.isOpenable("application/epub+zip", "Novel.epub"))
        org.junit.Assert.assertFalse(DocumentTypes.isOpenable("application/x-fictionbook+xml", "Novel.fb2"))
        assertNull(DocumentTypes.formatOf("unknown.filetype"))
    }

    @Test
    fun activeFormatsResolveToTheirCorrectFileListKinds() {
        assertEquals(DocumentTypes.Kind.Word, DocumentTypes.kindOf("Report.docx"))
        assertEquals(DocumentTypes.Kind.Sheets, DocumentTypes.kindOf("Budget.xlsx"))
        assertEquals(DocumentTypes.Kind.Slides, DocumentTypes.kindOf("Pitch.pptx"))
        assertEquals(DocumentTypes.Kind.Text, DocumentTypes.kindOf("Notes.md"))
    }
}
