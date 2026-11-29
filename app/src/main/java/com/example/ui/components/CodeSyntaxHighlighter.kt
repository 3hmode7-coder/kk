package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.engine.SourceKind

object CodeSyntaxHighlighter {
    private val TagColor = Color(0xFF38BDF8)      // Luminous Cyan
    private val AttrColor = Color(0xFFC084FC)     // VisionOS Violet
    private val StringColor = Color(0xFF4ADE80)   // Emerald Green
    private val NumberColor = Color(0xFFFFB86C)   // Warm Amber
    private val KeywordColor = Color(0xFFFF79C6)  // Neon Rose
    private val CommentColor = Color(0xFF7B8BA8)  // Muted Slate
    private val KeyColor = Color(0xFF64D2FF)      // Sky Blue
    private val SearchBgColor = Color(0x66FFD60A) // Highlight Yellow

    private val HTML_REGEX = Regex("""(<!--[\s\S]*?-->)|(</?[a-zA-Z0-9:-]+|/?>)|([a-zA-Z0-9:-]+(?==))|("[^"]*"|'[^']*')""")
    private val CSS_REGEX = Regex("""(/\*[\s\S]*?\*/)|([a-zA-Z-]+(?=\s*:))|(#[0-9a-fA-F]{3,8}\b|\b\d+(?:\.\d+)?(?:px|em|rem|%|vh|vw|ms|s)?\b)|("[^"]*"|'[^']*')""")
    private val JS_REGEX = Regex("""(//[^\n]*|/\*[\s\S]*?\*/)|(\b(?:const|let|var|function|return|if|else|for|while|switch|case|break|new|try|catch|finally|async|await|class|extends|import|export|from|true|false|null|undefined|typeof|this)\b)|("[^"\n]*"|'[^'\n]*'|`[^`]*`)|(\b\d+(?:\.\d+)?\b)""")
    private val JSON_REGEX = Regex("""("(?:\\.|[^"\\])*"(?=\s*:))|("(?:\\.|[^"\\])*")|(\b(?:true|false|null)\b)|(-?\b\d+(?:\.\d+)?(?:[eE][+-]?\d+)?\b)""")

    fun highlight(
        code: String,
        kind: SourceKind,
        searchQuery: String = "",
        maxChars: Int = 18_000
    ): AnnotatedString {
        val bounded = if (code.length > maxChars) code.take(maxChars) + "\n… (truncated)" else code
        return buildAnnotatedString {
            append(bounded)
            when (kind) {
                SourceKind.HTML -> HTML_REGEX.findAll(bounded).forEach { m ->
                    val color = when {
                        m.groups[1] != null -> CommentColor
                        m.groups[2] != null -> TagColor
                        m.groups[3] != null -> AttrColor
                        m.groups[4] != null -> StringColor
                        else -> null
                    }
                    if (color != null) {
                        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                    }
                }

                SourceKind.CSS -> CSS_REGEX.findAll(bounded).forEach { m ->
                    val color = when {
                        m.groups[1] != null -> CommentColor
                        m.groups[2] != null -> KeyColor
                        m.groups[3] != null -> NumberColor
                        m.groups[4] != null -> StringColor
                        else -> null
                    }
                    if (color != null) {
                        addStyle(SpanStyle(color = color), m.range.first, m.range.last + 1)
                    }
                }

                SourceKind.JS -> JS_REGEX.findAll(bounded).forEach { m ->
                    val style = when {
                        m.groups[1] != null -> SpanStyle(color = CommentColor)
                        m.groups[2] != null -> SpanStyle(color = KeywordColor, fontWeight = FontWeight.SemiBold)
                        m.groups[3] != null -> SpanStyle(color = StringColor)
                        m.groups[4] != null -> SpanStyle(color = NumberColor)
                        else -> null
                    }
                    if (style != null) {
                        addStyle(style, m.range.first, m.range.last + 1)
                    }
                }

                SourceKind.JSON -> JSON_REGEX.findAll(bounded).forEach { m ->
                    val style = when {
                        m.groups[1] != null -> SpanStyle(color = KeyColor, fontWeight = FontWeight.SemiBold)
                        m.groups[2] != null -> SpanStyle(color = StringColor)
                        m.groups[3] != null -> SpanStyle(color = AttrColor, fontWeight = FontWeight.SemiBold)
                        m.groups[4] != null -> SpanStyle(color = NumberColor)
                        else -> null
                    }
                    if (style != null) {
                        addStyle(style, m.range.first, m.range.last + 1)
                    }
                }
            }

            val q = searchQuery.trim()
            if (q.isNotEmpty()) {
                var idx = bounded.indexOf(q, ignoreCase = true)
                var hits = 0
                while (idx >= 0 && hits < 200) {
                    addStyle(
                        SpanStyle(background = SearchBgColor, color = Color.White, fontWeight = FontWeight.Bold),
                        idx,
                        (idx + q.length).coerceAtMost(bounded.length)
                    )
                    idx = bounded.indexOf(q, startIndex = idx + q.length, ignoreCase = true)
                    hits++
                }
            }
        }
    }

    fun countMatches(code: String, searchQuery: String): Int {
        val q = searchQuery.trim()
        if (q.isEmpty() || code.isEmpty()) return 0
        var count = 0
        var idx = code.indexOf(q, ignoreCase = true)
        while (idx >= 0 && count < 999) {
            count++
            idx = code.indexOf(q, startIndex = idx + q.length, ignoreCase = true)
        }
        return count
    }
}
