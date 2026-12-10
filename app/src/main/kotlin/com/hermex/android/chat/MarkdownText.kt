package com.hermex.android.chat

import android.graphics.Typeface
import com.hermex.android.ui.theme.LocalHermexFont
import com.hermex.android.ui.theme.androidTypeface
import com.hermex.android.ui.theme.markdownCodePalette
import com.hermex.android.ui.theme.LocalPhosphorShadow
import android.text.method.LinkMovementMethod
import android.widget.TextView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin

/**
 * Renders [markdown] as styled text using Markwon. Wraps a [TextView] via [AndroidView] so that
 * Markwon's Spannable rendering works (it operates on Android [android.text.Spanned] directly).
 *
 * [textColor] should come from the enclosing bubble's theme color so the Markdown text respects
 * the user/assistant color scheme.
 *
 * The [Markwon] instance (including its [MarkwonTheme] colors, captured from [MaterialTheme] at
 * creation time) is created once per composition and reused for all re-renders to avoid
 * recreating the plugin set on every recomposition.
 *
 * Supported GFM features: bold, italic, inline code, fenced code blocks, bullet/numbered lists,
 * links, strikethrough, and tables (via [TablePlugin]).
 */
@Composable
fun MarkdownText(
    markdown: String,
    textColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary.toArgb()
    val quoteColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f).toArgb()
    val code = markdownCodePalette(MaterialTheme.colorScheme)
    val font = LocalHermexFont.current
    val fontSize = MaterialTheme.typography.bodyMedium.fontSize.value
    val shadow = LocalPhosphorShadow.current
    val bodyFace = remember(context, font) { font.androidTypeface(context) }
    val codeFace = if (font.monospace) bodyFace else Typeface.MONOSPACE
    val markwon = remember(context, code, linkColor, quoteColor, codeFace) {
        Markwon.builder(context)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder
                        .codeTextColor(code.foreground.toArgb())
                        .codeBlockTextColor(code.foreground.toArgb())
                        .codeBackgroundColor(code.background.toArgb())
                        .codeBlockBackgroundColor(code.background.toArgb())
                        .codeTypeface(codeFace)
                        .codeBlockTypeface(codeFace)
                        .linkColor(linkColor)
                        .blockQuoteColor(quoteColor)
                }
            })
            .build()
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextView(ctx).apply {
                movementMethod = LinkMovementMethod.getInstance()
                setLineSpacing(0f, 1.35f)
                setPadding(0, 0, 0, 0)
            }
        },
        update = { textView ->
            if (shadow == null) textView.setShadowLayer(0f, 0f, 0f, 0)
            else textView.setShadowLayer(shadow.blurRadius, 0f, 0f, shadow.color.toArgb())
            textView.typeface = bodyFace
            textView.textSize = fontSize
            textView.setTextColor(textColor.toArgb())
            markwon.setMarkdown(textView, markdown)
        },
    )
}
