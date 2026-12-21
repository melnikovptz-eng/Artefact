# Research: book reader options for Word&Office

Date: 2026-12-21

## Recommendation

Do **not** replace the current Artefact base with a separate full reader application. Keep Word&Office as one app and add a dedicated **Books** section using the Readium Kotlin Toolkit for EPUB. This keeps the PDF/Word/Excel engine already present in Artefact and avoids merging two competing application shells.

Official toolkit: https://github.com/readium/kotlin-toolkit  
Documentation: https://readium.org/kotlin-toolkit/latest/

Readium is a library/toolkit, not a finished bookshelf UI: Word&Office will need its own library screen, import flow, reading history, bookmarks and settings. The toolkit supplies publication parsing and reading navigation.

## Candidates reviewed

| Project | What it offers | License / integration view | Decision |
|---|---|---|---|
| Readium Kotlin Toolkit | EPUB 2/3, PDF, audiobooks; pagination, scrolling, search, highlights, TTS, RTL, OPDS | BSD-3-Clause; maintained toolkit, modular; Android min API 24. Version 3.2.0 targets Kotlin 2.3.20 / compile SDK 36 and is the closest compatibility match to this repo's Kotlin 2.3.21. Version 3.4.0 needs Kotlin 2.4.20 / compile SDK 37, so do not select it without upgrading Kotlin. | **Recommended engine for Books** |
| Folio (tejesh-zephaniah/Folio) | Offline EPUB/PDF library, cover grid/list, progress, bookmarks, EPUB text controls, page curl | MIT per repository README; full app is useful as UI/UX reference, but it uses its own app shell and Readium. | Borrow UX ideas; do not merge the whole app |
| Myne (Pool-Of-Tears/Myne) | Gutenberg catalogue/downloads plus local EPUB reader, Compose, Material 3 | Apache-2.0; catalogue/download functionality is optional and requires network. | Useful reference for catalogue and library UX; not needed for offline-first MVP |
| KOReader (koreader/koreader) | Very broad formats: EPUB, FB2, MOBI, PDF, DjVu, CBZ/CBT, TXT, HTML, etc.; advanced typography and e-ink support | AGPL-3.0; large Lua/native codebase and different architecture. Incorporating code can impose strong copyleft obligations on the combined distribution. | Study feature set only; do not merge code into Word&Office |
| LocalReader (ChengqianHuang/Reader) | Offline EPUB 2/3 and MOBI/KF8, Compose, custom parser | Promising small project, but verify exact license, maintenance and parser compatibility before reusing any code. | Research reference only |
| Episteme Reader OSS fork | EPUB/MOBI/AZW3/FB2, PDF, comics, DOCX; custom fonts and reader themes | OSS edition exists; license and upstream relationship need a separate audit before code reuse. | Reference only |
| Book's Story | PDF, TXT, EPUB, FB2, HTML, Markdown; customizable Material You UI | Repository and dependency licences need checking before reuse. | UI/feature reference only |

## Suggested Books MVP

1. New home entry: **Книги**.
2. Import EPUB files through Android Storage Access Framework; no broad storage permission.
3. Local bookshelf with cover, title, author, last-opened and reading progress.
4. EPUB 2/3 reading: vertical scroll and page mode.
5. Reader controls: font size, font family, line spacing, margins, light / sepia / dark themes.
6. Table of contents, in-book search, bookmarks and highlights.
7. Save reading position locally and restore after app restart.
8. Optional Android Text-to-Speech.
9. Keep PDF in the existing Artefact PDF engine initially to avoid two competing PDF stacks.
10. No online catalogue or cloud sync in the first release; keep the app offline-first.

## Compatibility and engineering notes

- Current Word&Office branch uses Kotlin 2.3.21, Android compile SDK 37, min API 29 in the app build script.
- Readium 3.2.0 requires Kotlin 2.3.20 and compile SDK 36, so it is the lower-risk initial dependency candidate. Compile SDK 37 in this project is not a blocker.
- Readium 3.4.0 requires Kotlin 2.4.20 and compile SDK 37. Consider only after a deliberate Kotlin/Gradle upgrade and a successful CI build.
- The current app already has a Rust engine and Compose shell. Add Readium as selected Maven modules (shared, streamer, navigator), not as a second application.
- Confirm desugaring and dependency graph in the actual Gradle build before coding the integration.
- Preserve BSD-3 notices for Readium and each transitive dependency's licence notices.
- No DRM/LCP in MVP: LCP requires additional setup and may involve a separately supplied binary.

## Before implementation

1. Verify the exact Readium 3.2.0 artifacts resolve from Maven Central with this project's AGP/Gradle configuration.
2. Build a minimal EPUB-open proof of concept in a separate feature branch or isolated commit.
3. Test EPUB 2 and EPUB 3 samples, Cyrillic text, embedded fonts/images, chapter navigation, bookmarks, and large books.
4. Only then add the Books screen and merge into the main Word&Office branch.

## Sources

- Readium toolkit and compatibility table: https://github.com/readium/kotlin-toolkit
- Readium 3.4.0 release notes: https://github.com/readium/kotlin-toolkit/releases
- Readium licence and project overview: https://github.com/readium/mobile
- Folio: https://github.com/tejesh-zephaniah/Folio
- Myne: https://github.com/Pool-Of-Tears/Myne
- KOReader: https://github.com/koreader/koreader
- LocalReader: https://github.com/ChengqianHuang/Reader
- Episteme OSS fork: https://github.com/iHarryPotter178/epistemeFork
- Book's Story: https://github.com/Acclorite/book-story
