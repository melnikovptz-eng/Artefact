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
    fun plannedBookFormatsAreVisibleAsPlannedButNotClaimedAsSupported() {
        assertEquals(
            OfficeFormatRegistry.Capability.PLANNED,
            DocumentTypes.formatOf("Novel.EPUB")?.capability,
        )
        assertNull(DocumentTypes.formatOf("unknown.filetype"))
    }
}
