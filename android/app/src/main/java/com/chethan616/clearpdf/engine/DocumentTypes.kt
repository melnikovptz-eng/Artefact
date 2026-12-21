package com.chethan616.clearpdf.engine

/**
 * The kinds of files Word&Office opens: PDFs, office documents, spreadsheets, presentations,
 * plain text, images, mind maps, and books (EPUB/FB2). The engine tells formats apart by their
 * contents; these lists are for system pickers, file lists and names, which use MIME types/extensions.
 */
object DocumentTypes {
    const val PDF = "application/pdf"
    const val FB2 = "application/x-fictionbook+xml"
    const val EPUB = "application/epub+zip"

    /** Word documents, as pickers and other apps type them. */
    val WORD = arrayOf(
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.template",
        "application/vnd.ms-word.document.macroEnabled.12",
        "application/msword",
        "application/vnd.oasis.opendocument.text",
        "application/rtf",
        "text/rtf",
    )

    /** Presentations. */
    val SLIDES = arrayOf(
        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
        "application/vnd.openxmlformats-officedocument.presentationml.slideshow",
        "application/vnd.openxmlformats-officedocument.presentationml.template",
        "application/vnd.ms-powerpoint.presentation.macroEnabled.12",
        // PowerPoint 97-2003: its slides' text (Artefact's own reader)
        "application/vnd.ms-powerpoint",
    )

    /** Workbooks and tables. */
    val SHEETS = arrayOf(
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.template",
        "application/vnd.ms-excel.sheet.macroEnabled.12",
        "application/vnd.ms-excel.sheet.binary.macroEnabled.12",
        "application/vnd.ms-excel",
        "application/vnd.oasis.opendocument.spreadsheet",
        "text/csv",
        "text/comma-separated-values",
        "text/tab-separated-values",
    )

    /** Plain text and Markdown, read by the Word engine. */
    val TEXT = arrayOf("text/plain", "text/markdown", "text/x-markdown")

    /** Pictures: they open in the photo editor. */
    val IMAGES = arrayOf("image/jpeg", "image/png")

    /** Mind maps saved as OPML outlines (by Artefact or a desktop outliner): they open as a map. */
    /** OPML outlines, and Excalidraw drawings (#162), opened as maps. */
    val MIND_MAPS = arrayOf("text/x-opml", "application/x-opml", "application/vnd.excalidraw+json")

    /**
     * What the Open picker offers: everything the app opens, and files typed only as generic
     * binary or XML, the way Android stores an .opml it doesn't know (the app reads them by name
     * and says so when one isn't something it opens).
     */
    val PICKABLE get() = OPENABLE + arrayOf("application/octet-stream", "text/xml", "application/xml")

    /** Everything the app opens. */
    val OPENABLE = arrayOf(PDF, FB2, EPUB) + WORD + SLIDES + SHEETS + TEXT + IMAGES + MIND_MAPS

    private val WORD_EXTENSIONS = setOf("docx", "docm", "dotx", "dotm", "doc", "dot", "odt", "ott", "rtf")
    private val SLIDE_EXTENSIONS = setOf("pptx", "pptm", "ppsx", "ppsm", "potx", "potm", "ppt", "pps", "pot")
    private val SHEET_EXTENSIONS = setOf("xlsx", "xlsm", "xltx", "xltm", "xlsb", "xls", "xlt", "ods", "csv", "tsv")
    private val TEXT_EXTENSIONS = setOf("txt", "md", "markdown")
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png")
    private val MAP_EXTENSIONS = setOf("opml", "excalidraw")

    /** The kinds a file list can be narrowed to (Files ▸ ⋯). */
    enum class Kind(val label: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val short: Int = label) {
        All(com.chethan616.clearpdf.R.string.files_kind_all, com.chethan616.clearpdf.ui.LucideIcons.Files),
        Pdf(com.chethan616.clearpdf.R.string.files_kind_pdf, com.chethan616.clearpdf.ui.LucideIcons.FileText, com.chethan616.clearpdf.R.string.kind_short_pdf),
        Word(com.chethan616.clearpdf.R.string.files_kind_word, com.chethan616.clearpdf.ui.LucideIcons.FilePenLine, com.chethan616.clearpdf.R.string.kind_short_word),
        Slides(com.chethan616.clearpdf.R.string.files_kind_slides, com.chethan616.clearpdf.ui.LucideIcons.Presentation, com.chethan616.clearpdf.R.string.kind_short_slides),
        Sheets(com.chethan616.clearpdf.R.string.files_kind_sheets, com.chethan616.clearpdf.ui.LucideIcons.Sheet, com.chethan616.clearpdf.R.string.kind_short_sheets),
        Text(com.chethan616.clearpdf.R.string.files_kind_text, com.chethan616.clearpdf.ui.LucideIcons.Type, com.chethan616.clearpdf.R.string.kind_short_text),
        Books(com.chethan616.clearpdf.R.string.files_kind_books, com.chethan616.clearpdf.ui.LucideIcons.FileText, com.chethan616.clearpdf.R.string.kind_short_books),
        Images(com.chethan616.clearpdf.R.string.files_kind_images, com.chethan616.clearpdf.ui.LucideIcons.Images, com.chethan616.clearpdf.R.string.kind_short_images),
        MindMaps(com.chethan616.clearpdf.R.string.files_kind_mindmaps, com.chethan616.clearpdf.ui.LucideIcons.Network, com.chethan616.clearpdf.R.string.kind_short_maps),
    }

    /** The registered Word&Office format, if this format has an explicit capability entry. */
    fun formatOf(name: String): OfficeFormatRegistry.Format? = OfficeFormatRegistry.byExtension(name)

    /** The kind a file named [name] is. Registered office formats use the central format catalog. */
    fun kindOf(name: String): Kind {
        val registered = formatOf(name)?.takeIf { it.capability != OfficeFormatRegistry.Capability.PLANNED }
        if (registered != null) {
            when (registered.family) {
                OfficeFormatRegistry.Family.PDF -> return Kind.Pdf
                OfficeFormatRegistry.Family.DOCUMENTS -> return Kind.Word
                OfficeFormatRegistry.Family.SPREADSHEETS -> return Kind.Sheets
                OfficeFormatRegistry.Family.PRESENTATIONS -> return Kind.Slides
                OfficeFormatRegistry.Family.TEXT -> return Kind.Text
                OfficeFormatRegistry.Family.BOOKS -> return Kind.Books
            }
        }
        return when (extension(name)) {
        in WORD_EXTENSIONS -> Kind.Word
        in SLIDE_EXTENSIONS -> Kind.Slides
        in SHEET_EXTENSIONS -> Kind.Sheets
        in TEXT_EXTENSIONS -> Kind.Text
        in IMAGE_EXTENSIONS -> Kind.Images
        in MAP_EXTENSIONS -> Kind.MindMaps
        else -> Kind.Pdf
        }
    }

    private fun extension(name: String) = name.substringAfterLast('.', "").lowercase()

    fun isWordName(name: String) = extension(name) in WORD_EXTENSIONS

    /** A picture's name (.jpg, .jpeg, .png): it opens in the photo editor. */
    fun isImageName(name: String) = extension(name) in IMAGE_EXTENSIONS

    /** A Markdown file's name (.md, .markdown): it opens as a note. */
    fun isMarkdownName(name: String) = extension(name) == "md" || extension(name) == "markdown"

    /** A mind map's name (.opml). */
    fun isMindMapName(name: String) = extension(name) in MAP_EXTENSIONS

    /** A name that keeps its own extension: an office document's, a picture's or a mind map's (anything else is a PDF). */
    fun keepsExtension(name: String) = isOfficeName(name) || isImageName(name) || isMindMapName(name) || extension(name) == "fb2" || extension(name) == "epub"

    /** An office document's name (Word, slides or a workbook): it keeps its own extension. */
    fun isOfficeName(name: String) = extension(name).let { it in WORD_EXTENSIONS || it in SLIDE_EXTENSIONS || it in SHEET_EXTENSIONS || it in TEXT_EXTENSIONS }

    /** Whether a file of type [mime] named [name] is one the viewer opens. */
    fun isOpenable(mime: String?, name: String): Boolean {
        // MIME types are case-insensitive and providers may append parameters such as charset.
        val normalizedMime = mime?.substringBefore(';')?.trim()?.lowercase()
        return normalizedMime == PDF ||
            normalizedMime in WORD || normalizedMime in SLIDES ||
            normalizedMime in SHEETS || normalizedMime in TEXT ||
            normalizedMime in IMAGES || normalizedMime in MIND_MAPS ||
            normalizedMime == FB2 || normalizedMime == EPUB ||
            extension(name) == "pdf" || keepsExtension(name)
    }

    /** A file name without its extension, as documents are titled (`Report.docx` → `Report`). */
    fun title(name: String): String =
        if (keepsExtension(name) || extension(name) == "pdf") name.substringBeforeLast('.') else name

    /** The type to hand another app a file named [name] as. */
    fun mimeOf(name: String): String = when (extension(name)) {
        "docx" -> WORD[0]
        "dotx" -> WORD[1]
        "docm" -> WORD[2]
        "doc", "dot" -> "application/msword"
        "odt", "ott" -> "application/vnd.oasis.opendocument.text"
        "rtf" -> "application/rtf"
        "pptx", "pptm" -> SLIDES[0]
        "ppsx", "ppsm" -> SLIDES[1]
        "potx", "potm" -> SLIDES[2]
        "ppt", "pps", "pot" -> "application/vnd.ms-powerpoint"
        "xls", "xlt" -> "application/vnd.ms-excel"
        "xlsx", "xltx" -> SHEETS[0]
        "xlsm", "xltm" -> SHEETS[2]
        "xlsb" -> SHEETS[3]
        "ods" -> SHEETS[4]
        "csv" -> "text/csv"
        "tsv" -> "text/tab-separated-values"
        "fb2" -> FB2
        "epub" -> EPUB
        "txt" -> "text/plain"
        "md", "markdown" -> "text/markdown"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "opml" -> MIND_MAPS[0]
        "excalidraw" -> MIND_MAPS[2]
        else -> PDF
    }
}
