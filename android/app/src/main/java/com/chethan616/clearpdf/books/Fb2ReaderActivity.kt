package com.chethan616.clearpdf.books

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Selection
import android.text.SpannableString
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.chethan616.clearpdf.engine.Fb2Parser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Minimal offline FB2 reading screen.
 *
 * The current parser extracts the book metadata and readable text. This screen intentionally
 * does not claim support for FB2 binary images, footnotes, stylesheets or advanced navigation.
 */
class Fb2ReaderActivity : ComponentActivity() {

    private lateinit var content: LinearLayout
    private var readerText: TextView? = null
    private var readerScroll: ScrollView? = null
    private var bookUri: Uri? = null
    private val readerPreferences by lazy { getSharedPreferences("fb2_reader", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(24))
        }
        setContentView(content)
        addToolbar()
        val progress = ProgressBar(this).apply {
            isIndeterminate = true
        }
        content.addView(progress, centeredParams())
        val uri = documentUri(intent)
        bookUri = uri
        if (uri == null) {
            showError(getString(com.chethan616.clearpdf.R.string.book_error_open_fb2))
        } else {
            loadBook(uri)
        }
    }

    private fun documentUri(source: Intent): Uri? = when (source.action) {
        Intent.ACTION_VIEW -> source.data
        Intent.ACTION_SEND -> androidx.core.content.IntentCompat.getParcelableExtra(
            source, Intent.EXTRA_STREAM, Uri::class.java
        )
        else -> source.data
    }

    private fun addToolbar() {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bar.addView(Button(this).apply {
            text = getString(com.chethan616.clearpdf.R.string.common_back)
            setOnClickListener { finish() }
        })
        bar.addView(TextView(this).apply {
            text = getString(com.chethan616.clearpdf.R.string.book_reader_fb2_title)
            textSize = 20f
            setPadding(dp(12), dp(8), 0, dp(8))
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(Button(this).apply {
            text = getString(com.chethan616.clearpdf.R.string.book_search)
            contentDescription = getString(com.chethan616.clearpdf.R.string.book_search)
            setOnClickListener { showSearchDialog() }
        })
        bar.addView(Button(this).apply {
            text = "A−"
            contentDescription = getString(com.chethan616.clearpdf.R.string.book_font_decrease)
            setOnClickListener { changeFontSize(-1f) }
        })
        bar.addView(Button(this).apply {
            text = "A+"
            contentDescription = getString(com.chethan616.clearpdf.R.string.book_font_increase)
            setOnClickListener { changeFontSize(1f) }
        })
        content.addView(bar)
    }

    private fun loadBook(uri: Uri) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.use(Fb2Parser::parse)
                        ?: error(getString(com.chethan616.clearpdf.R.string.book_error_open_file))
                }
            }
            content.removeViews(1, (content.childCount - 1).coerceAtLeast(0))
            result.onSuccess { book ->
                content.addView(TextView(this@Fb2ReaderActivity).apply {
                    text = book.title
                    textSize = 25f
                    setPadding(0, dp(18), 0, dp(8))
                })
                if (book.author.isNotBlank()) {
                    content.addView(TextView(this@Fb2ReaderActivity).apply {
                        text = book.author
                        textSize = 15f
                        alpha = 0.72f
                        setPadding(0, 0, 0, dp(20))
                    })
                }
                val scroll = ScrollView(this@Fb2ReaderActivity)
                val textView = TextView(this@Fb2ReaderActivity).apply {
                    text = book.plainText.ifBlank { getString(com.chethan616.clearpdf.R.string.book_error_empty_text) }
                    textSize = readerPreferences.getFloat("font_size", 18f)
                    setLineSpacing(dp(5).toFloat(), 1f)
                    setTextIsSelectable(true)
                    setPadding(0, 0, 0, dp(24))
                }
                readerText = textView
                readerScroll = scroll
                scroll.addView(textView)
                content.addView(scroll, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                ))
                val positionKey = positionKey(uri)
                val legacyPositionKey = "position_" + uri.toString().hashCode()
                scroll.post {
                    val savedY = readerPreferences.getInt(
                        positionKey,
                        readerPreferences.getInt(legacyPositionKey, 0),
                    )
                    if (!readerPreferences.contains(positionKey) && readerPreferences.contains(legacyPositionKey)) {
                        readerPreferences.edit().putInt(positionKey, savedY).remove(legacyPositionKey).apply()
                    }
                    scroll.scrollTo(0, savedY)
                }
                if (book.paragraphs.isEmpty()) {
                    Toast.makeText(this@Fb2ReaderActivity, "Текст книги не найден", Toast.LENGTH_LONG).show()
                }
            }.onFailure { error ->
                showError(error.message ?: getString(com.chethan616.clearpdf.R.string.book_error_open_fb2))
            }
        }
    }

    private fun showError(message: String) {
        content.removeViews(1, (content.childCount - 1).coerceAtLeast(0))
        content.addView(TextView(this).apply {
            text = message
            textSize = 16f
            setPadding(0, dp(24), 0, 0)
        })
    }

    private fun showSearchDialog() {
        val input = EditText(this).apply {
            hint = getString(com.chethan616.clearpdf.R.string.book_search_hint)
            setSingleLine(true)
            setText(readerPreferences.getString("last_search", "").orEmpty())
        }
        AlertDialog.Builder(this)
            .setTitle(getString(com.chethan616.clearpdf.R.string.book_search))
            .setView(input)
            .setPositiveButton(getString(com.chethan616.clearpdf.R.string.book_search_action)) { _, _ ->
                val query = input.text.toString().trim()
                if (query.isNotEmpty()) {
                    readerPreferences.edit().putString("last_search", query).apply()
                    findText(query)
                }
            }
            .setNegativeButton(getString(com.chethan616.clearpdf.R.string.common_cancel), null)
            .show()
    }

    private fun findText(query: String) {
        val textView = readerText ?: return
        val scroll = readerScroll ?: return
        val content = textView.text
        val current = textView.selectionEnd.takeIf { it >= 0 }
            ?: textView.layout?.getLineStart(textView.layout.getLineForVertical(scroll.scrollY))
            ?: 0
        val found = content.indexOf(query, current.coerceAtLeast(0), ignoreCase = true)
            .takeIf { it >= 0 }
            ?: content.indexOf(query, ignoreCase = true)
        if (found < 0) {
            Toast.makeText(this, getString(com.chethan616.clearpdf.R.string.book_search_none), Toast.LENGTH_SHORT).show()
            return
        }
        textView.post {
            val layout = textView.layout ?: return@post
            val line = layout.getLineForOffset(found)
            scroll.smoothScrollTo(0, layout.getLineTop(line))
            val selectableText = SpannableString(textView.text)
            Selection.setSelection(selectableText, found, (found + query.length).coerceAtMost(selectableText.length))
            textView.text = selectableText
        }
    }

    private fun changeFontSize(delta: Float) {
        val textView = readerText ?: return
        val newSize = (textView.textSize / resources.displayMetrics.scaledDensity + delta)
            .coerceIn(12f, 32f)
        textView.textSize = newSize
        readerPreferences.edit().putFloat("font_size", newSize).apply()
    }

    override fun onPause() {
        val uri = bookUri
        val scroll = readerScroll
        if (uri != null && scroll != null) {
            val maxScroll = (scroll.getChildAt(0)?.height ?: 0) - scroll.height
            val progress = if (maxScroll > 0) (scroll.scrollY.toFloat() / maxScroll).coerceIn(0f, 1f) else 0f
            readerPreferences.edit()
                .putInt(positionKey(uri), scroll.scrollY)
                .putFloat(progressKey(uri), progress)
                .apply()
        }
        super.onPause()
    }

    private fun positionKey(uri: Uri): String = "position_" + BookProgress.stableKey(uri.toString())
    private fun progressKey(uri: Uri): String = "progress_" + BookProgress.stableKey(uri.toString())

    private fun centeredParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { gravity = Gravity.CENTER }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
