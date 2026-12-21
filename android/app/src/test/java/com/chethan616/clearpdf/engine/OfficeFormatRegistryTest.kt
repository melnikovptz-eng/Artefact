package com.chethan616.clearpdf.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficeFormatRegistryTest {

    @Test
    fun recognizesOfficeExtensionsWithoutCaseSensitivity() {
        assertEquals(OfficeFormatRegistry.Family.DOCUMENTS, OfficeFormatRegistry.byExtension("Report.DOCX")?.family)
        assertEquals(OfficeFormatRegistry.Family.SPREADSHEETS, OfficeFormatRegistry.byExtension("Budget.XLSX")?.family)
        assertEquals(OfficeFormatRegistry.Family.PRESENTATIONS, OfficeFormatRegistry.byExtension("Pitch.PPTX")?.family)
    }

    @Test
    fun recognizesMimeTypes() {
        assertEquals(
            "docx",
            OfficeFormatRegistry.byMimeType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")?.extension,
        )
        assertEquals("pdf", OfficeFormatRegistry.byMimeType("application/pdf")?.extension)
    }

    @Test
    fun normalizesMimeTypeCaseAndParameters() {
        assertEquals("txt", OfficeFormatRegistry.byMimeType("TEXT/PLAIN; charset=utf-8")?.extension)
        assertEquals("csv", OfficeFormatRegistry.byMimeType(" text/csv ")?.extension)
    }

    @Test
    fun doesNotTreatGenericXmlAsAnFb2Identifier() {
        assertNull(OfficeFormatRegistry.byMimeType("application/xml"))
        assertEquals("fb2", OfficeFormatRegistry.byMimeType("application/x-fictionbook+xml")?.extension)
    }

    @Test
    fun genericXmlIsNotMistakenForFb2() {
        assertNull(OfficeFormatRegistry.byMimeType("application/xml"))
        assertEquals("fb2", OfficeFormatRegistry.byMimeType("application/x-fictionbook+xml")?.extension)
    }

    @Test
    fun doesNotPretendPlannedFormatsAreAlreadyAvailable() {
        assertEquals(OfficeFormatRegistry.Capability.PLANNED, OfficeFormatRegistry.byExtension("Novel.epub")?.capability)
        assertEquals(OfficeFormatRegistry.Capability.PLANNED, OfficeFormatRegistry.byExtension("Novel.fb2")?.capability)
    }

    @Test
    fun editableListContainsOnlyFormatsMarkedEditable() {
        assertTrue(OfficeFormatRegistry.editableFormats().all { it.capability == OfficeFormatRegistry.Capability.EDIT })
        assertTrue(OfficeFormatRegistry.editableFormats().any { it.extension == "docx" })
        assertTrue(OfficeFormatRegistry.editableFormats().any { it.extension == "xlsx" })
        assertNull(OfficeFormatRegistry.byExtension("unknown.bin"))
        assertNull(OfficeFormatRegistry.byMimeType(null))
    }
}
