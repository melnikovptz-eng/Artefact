package com.chethan616.clearpdf.engine

/**
 * Central capability registry for Word&Office.
 *
 * Keep "canEdit" conservative: a format is editable only when the current in-app engine
 * has a real save path for it. Merely being able to preview a file is not editing support.
 * New engines should register their formats here after import, save and round-trip tests pass.
 */
object OfficeFormatRegistry {

    enum class Family(val title: String) {
        DOCUMENTS("Документы"),
        SPREADSHEETS("Таблицы"),
        PRESENTATIONS("Презентации"),
        PDF("PDF"),
        BOOKS("Книги"),
        TEXT("Текстовые файлы"),
    }

    enum class Capability {
        /** Open and inspect the file, but do not modify its contents. */
        VIEW,
        /** Modify content and save it back or export a modified copy. */
        EDIT,
        /** The format is planned, but no complete reader/writer is registered yet. */
        PLANNED,
    }

    data class Format(
        val extension: String,
        val mimeTypes: Set<String>,
        val family: Family,
        val capability: Capability,
        val note: String,
    )

    private val formats = listOf(
        Format("pdf", setOf("application/pdf"), Family.PDF, Capability.EDIT,
            "Просмотр, разметка, подписи и доступные инструменты PDF."),
        Format("docx", setOf("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Family.DOCUMENTS, Capability.EDIT, "Редактирование поддерживаемого текстового содержимого."),
        Format("doc", setOf("application/msword"), Family.DOCUMENTS, Capability.VIEW,
            "Старый формат Word; возможности зависят от движка."),
        Format("odt", setOf("application/vnd.oasis.opendocument.text"), Family.DOCUMENTS,
            Capability.VIEW, "Открытие через текущий офисный движок."),
        Format("rtf", setOf("application/rtf", "text/rtf"), Family.DOCUMENTS,
            Capability.VIEW, "Открытие через текущий офисный движок."),
        Format("xlsx", setOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Family.SPREADSHEETS, Capability.EDIT, "Редактирование поддерживаемых ячеек и формул."),
        Format("xls", setOf("application/vnd.ms-excel"), Family.SPREADSHEETS, Capability.VIEW,
            "Старый формат Excel; возможности зависят от движка."),
        Format("ods", setOf("application/vnd.oasis.opendocument.spreadsheet"), Family.SPREADSHEETS,
            Capability.VIEW, "Открытие через текущий табличный движок."),
        Format("csv", setOf("text/csv", "text/comma-separated-values"), Family.SPREADSHEETS,
            Capability.EDIT, "Текстовая таблица; сохранение с учётом разделителя."),
        Format("pptx", setOf("application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Family.PRESENTATIONS, Capability.VIEW, "Просмотр; полноценное редактирование слайдов ещё не реализовано."),
        Format("epub", setOf("application/epub+zip"), Family.BOOKS, Capability.VIEW,
            "Чтение EPUB с перетекающим текстом и фиксированной раскладкой через Readium; есть оглавление и сохранение позиции, DRM пока не поддерживается."),
        Format("fb2", setOf("application/x-fictionbook+xml"), Family.BOOKS,
            Capability.VIEW, "Базовое чтение текста и метаданных; изображения, сноски и стили пока не поддерживаются."),
        Format("txt", setOf("text/plain"), Family.TEXT, Capability.EDIT,
            "Создание и редактирование обычного текста."),
        Format("md", setOf("text/markdown", "text/x-markdown"), Family.TEXT, Capability.EDIT,
            "Редактирование Markdown."),
    )

    fun all(): List<Format> = formats

    fun byExtension(fileName: String): Format? =
        formats.firstOrNull { fileName.substringAfterLast('.', "").trim().equals(it.extension, ignoreCase = true) }

    fun byMimeType(mimeType: String?): Format? =
        mimeType?.substringBefore(';')?.trim()?.lowercase()?.let { type -> formats.firstOrNull { type in it.mimeTypes } }

    fun editableFormats(): List<Format> = formats.filter { it.capability == Capability.EDIT }

    fun plannedFormats(): List<Format> = formats.filter { it.capability == Capability.PLANNED }
}
