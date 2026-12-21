package com.chethan616.clearpdf.books

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.readium.navigator.web.fixedlayout.FixedWebConfiguration
import org.readium.navigator.web.fixedlayout.FixedWebGoLocation
import org.readium.navigator.web.fixedlayout.FixedWebRendition
import org.readium.navigator.web.fixedlayout.FixedWebRenditionFactory
import org.readium.navigator.web.fixedlayout.FixedWebRenditionState
import org.readium.navigator.web.fixedlayout.preferences.FixedWebPreferences
import org.readium.navigator.web.reflowable.ReflowableWebGoLocation
import org.readium.navigator.web.reflowable.ReflowableWebRendition
import org.readium.navigator.web.reflowable.ReflowableWebRenditionFactory
import org.readium.navigator.web.reflowable.ReflowableWebRenditionState
import org.readium.navigator.web.reflowable.preferences.ReflowableWebPreferences
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.services.content.Content
import org.readium.r2.shared.publication.services.content.content
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

/**
 * Offline EPUB reader using Readium 3.2.
 *
 * Supports both reflowable and fixed-layout EPUB publications. The last Readium locator is
 * persisted locally so reopening a book returns to the previous reading position.
 */
@OptIn(ExperimentalReadiumApi::class)
class EpubReaderActivity : ComponentActivity() {

    private var publication: Publication? = null
    private var reflowableState by mutableStateOf<ReflowableWebRenditionState?>(null)
    private var fixedState by mutableStateOf<FixedWebRenditionState?>(null)
    private var loading by mutableStateOf(true)
    private var errorMessage by mutableStateOf<String?>(null)
    private var bookUri: Uri? = null
    private var searchIndex: List<BookSearchResult>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = documentUri(intent)
        bookUri = uri
        setContent {
            MaterialTheme {
                val fixed = fixedState
                val reflowable = reflowableState
                var tocExpanded by remember { mutableStateOf(false) }
                var searchOpen by remember { mutableStateOf(false) }
                var searchQuery by remember { mutableStateOf("") }
                var searchResults by remember { mutableStateOf<List<BookSearchResult>>(emptyList()) }
                var searching by remember { mutableStateOf(false) }
                val currentPublication = publication
                val tocItems = currentPublication?.tableOfContents.orEmpty().flatMap(::flattenToc)
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(onClick = { finish() }) { Text("Назад") }
                        Text(getString(R.string.book_reader_epub_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = { searchOpen = !searchOpen }) { Text(stringResource(if (searchOpen) R.string.book_search_close else R.string.book_search)) }
                        if (tocItems.isNotEmpty()) {
                            Box {
                                TextButton(onClick = { tocExpanded = true }) { Text("Оглавление") }
                                DropdownMenu(
                                    expanded = tocExpanded,
                                    onDismissRequest = { tocExpanded = false }
                                ) {
                                    tocItems.forEach { item ->
                                        DropdownMenuItem(
                                            text = { Text(item.title ?: item.href.toString()) },
                                            onClick = {
                                                tocExpanded = false
                                                val target = currentPublication?.url(item) ?: return@DropdownMenuItem
                                                lifecycleScope.launch {
                                                    val fixedController = fixedState?.controller
                                                    if (fixedController != null) {
                                                        fixedController.goTo(target)
                                                    } else {
                                                        reflowableState?.controller?.goTo(target)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (searchOpen) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text(stringResource(R.string.book_search_hint)) },
                                )
                                TextButton(
                                    enabled = searchQuery.isNotBlank() && !searching,
                                    onClick = {
                                        searching = true
                                        lifecycleScope.launch {
                                            searchResults = findMatches(searchQuery.trim())
                                            searching = false
                                        }
                                    }
                                ) { Text(if (searching) "…" else stringResource(R.string.book_search_action)) }
                            }
                            if (searching) CircularProgressIndicator()
                            if (!searching && searchQuery.isNotBlank() && searchResults.isEmpty()) {
                                Text(stringResource(R.string.book_search_none), style = MaterialTheme.typography.bodySmall)
                            }
                            searchResults.take(5).forEach { result ->
                                TextButton(
                                    onClick = {
                                        lifecycleScope.launch {
                                            val locator = result.locator
                                            fixedState?.controller?.goTo(FixedWebGoLocation(locator.href))
                                            reflowableState?.controller?.goTo(ReflowableWebGoLocation(locator))
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(result.excerpt, maxLines = 2)
                                }
                            }
                        }
                    }
                    when {
                        fixed != null -> FixedWebRendition(
                            state = fixed,
                            modifier = Modifier.weight(1f)
                        )
                        reflowable != null -> ReflowableWebRendition(
                            state = reflowable,
                            modifier = Modifier.weight(1f)
                        )
                        loading -> Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                        else -> Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(errorMessage ?: "Не удалось открыть EPUB.") }
                    }
                }
            }
        }

        if (uri == null) {
            loading = false
            errorMessage = "Не удалось получить файл EPUB."
        } else {
            openPublication(uri)
        }
    }

    private fun documentUri(source: Intent): Uri? = when (source.action) {
        Intent.ACTION_VIEW -> source.data
        Intent.ACTION_SEND -> androidx.core.content.IntentCompat.getParcelableExtra(
            source, Intent.EXTRA_STREAM, Uri::class.java
        )
        else -> source.data
    }

    private fun openPublication(uri: Uri) {
        lifecycleScope.launch {
            val url = uri.toAbsoluteUrl()
            if (url == null) {
                loading = false
                errorMessage = "Некорректный адрес EPUB-файла."
                return@launch
            }

            val httpClient = DefaultHttpClient()
            val assetRetriever = AssetRetriever(contentResolver, httpClient)
            val parser = DefaultPublicationParser(application, httpClient, assetRetriever, null)
            val asset = assetRetriever.retrieve(url).getOrElse {
                loading = false
                errorMessage = it.message
                return@launch
            }
            val opened = PublicationOpener(parser).open(asset, allowUserInteraction = false)
                .getOrElse {
                    asset.close()
                    loading = false
                    errorMessage = it.message
                    return@launch
                }

            val savedLocator = readSavedLocator(uri)
            val fixedFactory = FixedWebRenditionFactory(
                application = application,
                publication = opened,
                configuration = FixedWebConfiguration()
            )
            if (fixedFactory != null) {
                val preferencesEditor = fixedFactory.createPreferencesEditor(FixedWebPreferences())
                val state = fixedFactory.createRenditionState(
                    initialSettings = preferencesEditor.settings,
                    initialLocation = savedLocator?.let(::FixedWebGoLocation)
                ).getOrElse {
                    opened.close()
                    loading = false
                    errorMessage = it.message
                    return@launch
                }
                publication = opened
                fixedState = state
                loading = false
                return@launch
            }

            val reflowableFactory = ReflowableWebRenditionFactory(
                application = application,
                publication = opened
            )
            if (reflowableFactory == null) {
                opened.close()
                loading = false
                errorMessage = "Этот файл не поддерживается. Нужен обычный EPUB без DRM и с корректной структурой публикации."
                return@launch
            }

            val preferencesEditor = reflowableFactory.createPreferencesEditor(ReflowableWebPreferences())
            val state = reflowableFactory.createRenditionState(
                initialSettings = preferencesEditor.settings,
                initialLocation = savedLocator?.let(::ReflowableWebGoLocation)
            ).getOrElse {
                opened.close()
                loading = false
                errorMessage = it.message
                return@launch
            }

            publication = opened
            reflowableState = state
            loading = false
        }
    }

    private suspend fun findMatches(query: String): List<BookSearchResult> {
        val index = searchIndex ?: withContext(kotlinx.coroutines.Dispatchers.IO) {
            publication?.content()?.elements().orEmpty()
                .filterIsInstance<Content.TextualElement>()
                .mapNotNull { element ->
                    val text = element.text?.trim().orEmpty()
                    if (text.isBlank()) null else BookSearchResult(element.locator, text)
                }
        }.also { searchIndex = it }
        return index.filter { it.excerpt.contains(query, ignoreCase = true) }.take(100)
    }

    private fun readSavedLocator(uri: Uri): Locator? {
        val preferences = getSharedPreferences("epub_reader", MODE_PRIVATE)
        val stableKey = locatorKey(uri)
        val legacyKey = "locator_" + uri.toString().hashCode()
        val raw = preferences.getString(stableKey, null)
            ?: preferences.getString(legacyKey, null)?.also {
                preferences.edit().putString(stableKey, it).remove(legacyKey).apply()
            }
            ?: return null
        return runCatching { Locator.fromJSON(JSONObject(raw)) }.getOrNull()
    }

    private fun saveReadingPosition() {
        val uri = bookUri ?: return
        val locator = fixedState?.controller?.location?.toLocator()
            ?: reflowableState?.controller?.location?.toLocator()
            ?: return
        getSharedPreferences("epub_reader", MODE_PRIVATE)
            .edit()
            .putString(locatorKey(uri), locator.toJSON().toString())
            .apply()
    }

    private fun flattenToc(link: org.readium.r2.shared.publication.Link): List<org.readium.r2.shared.publication.Link> =
        listOf(link) + link.children.flatMap(::flattenToc)

    private fun locatorKey(uri: Uri): String = "locator_" + MessageDigest.getInstance("SHA-256")\n        .digest(uri.toString().toByteArray(Charsets.UTF_8))\n        .joinToString("") { "%02x".format(it) }

    override fun onPause() {
        saveReadingPosition()
        super.onPause()
    }

    override fun onDestroy() {
        publication?.close()
        publication = null
        super.onDestroy()
    }
}

private data class BookSearchResult(val locator: Locator, val excerpt: String)
