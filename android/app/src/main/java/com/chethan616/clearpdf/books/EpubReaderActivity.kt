package com.chethan616.clearpdf.books

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.readium.navigator.web.reflowable.ReflowableWebRendition
import org.readium.navigator.web.reflowable.ReflowableWebRenditionFactory
import org.readium.navigator.web.reflowable.preferences.ReflowableWebPreferences
import org.readium.r2.shared.ExperimentalReadiumApi
import org.readium.r2.shared.publication.Publication
import org.readium.r2.shared.util.asset.AssetRetriever
import org.readium.r2.shared.util.getOrElse
import org.readium.r2.shared.util.http.DefaultHttpClient
import org.readium.r2.shared.util.toAbsoluteUrl
import org.readium.r2.streamer.PublicationOpener
import org.readium.r2.streamer.parser.DefaultPublicationParser

/**
 * Initial offline EPUB reader based on Readium 3.2.
 *
 * This first route supports reflowable EPUB publications. Fixed-layout publications and DRM
 * protected books are reported as unsupported rather than being sent to another document engine.
 */
@OptIn(ExperimentalReadiumApi::class)
class EpubReaderActivity : ComponentActivity() {

    private var publication: Publication? = null
    private var renditionState by mutableStateOf<org.readium.navigator.web.reflowable.ReflowableWebRenditionState?>(null)
    private var loading by mutableStateOf(true)
    private var errorMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = documentUri(intent)
        setContent {
            MaterialTheme {
                val state = renditionState
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(onClick = { finish() }) { Text("Назад") }
                        Text("Книга EPUB", style = MaterialTheme.typography.titleLarge)
                    }
                    when {
                        state != null -> ReflowableWebRendition(
                            state = state,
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

            val factory = ReflowableWebRenditionFactory(
                application = application,
                publication = opened
            )
            if (factory == null) {
                opened.close()
                loading = false
                errorMessage = "Этот EPUB использует фиксированную раскладку или защиту DRM. Пока поддерживаются обычные EPUB с перетекающим текстом."
                return@launch
            }

            val preferencesEditor = factory.createPreferencesEditor(ReflowableWebPreferences())
            val state = factory.createRenditionState(
                initialSettings = preferencesEditor.settings
            ).getOrElse {
                opened.close()
                loading = false
                errorMessage = it.message
                return@launch
            }

            publication = opened
            renditionState = state
            loading = false
        }
    }

    override fun onDestroy() {
        publication?.close()
        publication = null
        super.onDestroy()
    }
}
