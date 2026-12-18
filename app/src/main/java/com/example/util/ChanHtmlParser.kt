package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.example.ui.theme.GreentextLime
import com.example.ui.theme.OpAmber
import com.example.ui.theme.QuoteCoral
import com.example.ui.theme.SpoilerHiddenBg
import com.example.ui.theme.SteelBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

const val QUOTE_ANNOTATION_TAG = "QUOTE_POST"
const val URL_ANNOTATION_TAG = "EXTERNAL_URL"

data class ParsedChanComment(
  val annotatedText: AnnotatedString,
  val plainText: String,
  val referencedPostIds: List<Long>,
)

object ChanHtmlParser {

  private val quoteAnchorRegex =
    Regex("""<a\s+[^>]*class=["']quotelink["'][^>]*>(.*?)</a>""", RegexOption.IGNORE_CASE)
  private val quoteSpanRegex =
    Regex("""<span\s+class=["']quote["']>(.*?)</span>""", RegexOption.IGNORE_CASE)
  private val deadlinkRegex =
    Regex("""<span\s+class=["']deadlink["']>(.*?)</span>""", RegexOption.IGNORE_CASE)
  private val spoilerRegex =
    Regex("""<s>(.*?)</s>""", RegexOption.IGNORE_CASE)
  private val codeRegex =
    Regex("""<pre[^>]*>(.*?)</pre>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
  private val wbrRegex = Regex("""<wbr\s*/?>""", RegexOption.IGNORE_CASE)
  private val brRegex = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
  private val genericTagRegex = Regex("""<[^>]+>""")
  private val numericEntityRegex = Regex("""&#(\d+);""")
  private val hexEntityRegex = Regex("""&#x([0-9a-fA-F]+);""")
  private val urlRegex = Regex("""https?://[^\s<>]+""")

  fun decodeHtmlEntities(input: String): String {
    if (input.isEmpty()) return ""
    var result =
      input
        .replace("&gt;", ">")
        .replace("&lt;", "<")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace("&hellip;", "...")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")

    result =
      numericEntityRegex.replace(result) { match ->
        val code = match.groupValues[1].toIntOrNull()
        if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else match.value
      }
    result =
      hexEntityRegex.replace(result) { match ->
        val code = match.groupValues[1].toIntOrNull(16)
        if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else match.value
      }
    return result
  }

  fun stripHtmlToPlainText(rawHtml: String?): String {
    if (rawHtml.isNullOrBlank()) return ""
    val withBreaks =
      rawHtml
        .replace(wbrRegex, "")
        .replace(brRegex, "\n")
    val withoutTags = genericTagRegex.replace(withBreaks, "")
    return decodeHtmlEntities(withoutTags).trim()
  }

  fun parseComment(
    rawHtml: String?,
    opPostNo: Long = 0L,
    revealSpoilers: Boolean = false,
  ): ParsedChanComment {
    if (rawHtml.isNullOrBlank()) {
      return ParsedChanComment(AnnotatedString(""), "", emptyList())
    }

    val quotedIds = linkedSetOf<Long>()
    // Normalize breaks and word-break tags first
    val normalized =
      rawHtml
        .replace(wbrRegex, "")
        .replace(brRegex, "\n")

    // Tokenize line by line while preserving spoiler / code / quotelink / deadlink spans
    // Convert special tags to sentinel markers so generic HTML tag stripping is safe.
    val tokenized =
      normalized
        .replace(quoteAnchorRegex) { m ->
          val inner = decodeHtmlEntities(genericTagRegex.replace(m.groupValues[1], ""))
          val targetNo = inner.removePrefix(">>").trim().toLongOrNull()
          if (targetNo != null) {
            quotedIds.add(targetNo)
            "[[QL:$targetNo]]"
          } else {
            inner
          }
        }
        .replace(deadlinkRegex) { m ->
          val inner = decodeHtmlEntities(genericTagRegex.replace(m.groupValues[1], ""))
          "[[DL:$inner]]"
        }
        .replace(spoilerRegex) { m ->
          val inner = decodeHtmlEntities(genericTagRegex.replace(m.groupValues[1], ""))
          "[[SP:$inner]]"
        }
        .replace(codeRegex) { m ->
          val inner = decodeHtmlEntities(genericTagRegex.replace(m.groupValues[1], ""))
          "[[CD:$inner]]"
        }
        .replace(quoteSpanRegex) { m ->
          val inner = decodeHtmlEntities(genericTagRegex.replace(m.groupValues[1], ""))
          inner
        }

    val cleaned = decodeHtmlEntities(genericTagRegex.replace(tokenized, "")).trim()
    val tokenRegex = Regex("""\[\[(QL|DL|SP|CD):(.*?)]]""", RegexOption.DOT_MATCHES_ALL)

    val plainBuilder = StringBuilder()
    val annotated = buildAnnotatedString {
      val lines = cleaned.split("\n")
      lines.forEachIndexed { lineIdx, rawLine ->
        val trimmedLine = rawLine.trimStart()
        val isGreentextLine =
          trimmedLine.startsWith(">") &&
            !trimmedLine.startsWith(">>") &&
            !trimmedLine.startsWith("[[QL:") &&
            !trimmedLine.startsWith("[[DL:")

        var cursor = 0
        val lineStartInAnnotated = length

        val matches = tokenRegex.findAll(rawLine).toList()
        for (match in matches) {
          if (match.range.first > cursor) {
            val chunk = rawLine.substring(cursor, match.range.first)
            appendChunkWithUrls(chunk, isGreentextLine, plainBuilder)
          }
          val kind = match.groupValues[1]
          val payload = match.groupValues[2]
          when (kind) {
            "QL" -> {
              val id = payload.toLongOrNull()
              val label =
                if (id != null && id == opPostNo && opPostNo > 0L) {
                  ">>$payload (OP)"
                } else {
                  ">>$payload"
                }
              val start = length
              append(label)
              plainBuilder.append(label)
              addStyle(
                SpanStyle(
                  color = if (id == opPostNo && opPostNo > 0L) OpAmber else QuoteCoral,
                  fontWeight = FontWeight.SemiBold,
                  textDecoration = TextDecoration.Underline,
                ),
                start,
                length,
              )
              if (id != null) {
                addStringAnnotation(QUOTE_ANNOTATION_TAG, id.toString(), start, length)
              }
            }
            "DL" -> {
              val start = length
              append(payload)
              plainBuilder.append(payload)
              addStyle(
                SpanStyle(
                  color = TextMuted,
                  textDecoration = TextDecoration.LineThrough,
                ),
                start,
                length,
              )
            }
            "SP" -> {
              val start = length
              append(payload)
              plainBuilder.append(payload)
              addStyle(
                SpanStyle(
                  color = if (revealSpoilers) TextPrimary else SpoilerHiddenBg,
                  background = SpoilerHiddenBg,
                ),
                start,
                length,
              )
            }
            "CD" -> {
              val start = length
              append(payload)
              plainBuilder.append(payload)
              addStyle(
                SpanStyle(
                  color = SteelBlue,
                  fontFamily = FontFamily.Monospace,
                  background = Color(0xFF101318),
                ),
                start,
                length,
              )
            }
          }
          cursor = match.range.last + 1
        }
        if (cursor < rawLine.length) {
          val tail = rawLine.substring(cursor)
          appendChunkWithUrls(tail, isGreentextLine, plainBuilder)
        }

        if (isGreentextLine && length > lineStartInAnnotated) {
          addStyle(SpanStyle(color = GreentextLime), lineStartInAnnotated, length)
        }

        if (lineIdx < lines.lastIndex) {
          append("\n")
          plainBuilder.append("\n")
        }
      }
    }

    return ParsedChanComment(
      annotatedText = annotated,
      plainText = plainBuilder.toString().trim(),
      referencedPostIds = quotedIds.toList(),
    )
  }

  private fun AnnotatedString.Builder.appendChunkWithUrls(
    chunk: String,
    isGreentext: Boolean,
    plainBuilder: StringBuilder,
  ) {
    if (chunk.isEmpty()) return
    var cursor = 0
    for (urlMatch in urlRegex.findAll(chunk)) {
      if (urlMatch.range.first > cursor) {
        val before = chunk.substring(cursor, urlMatch.range.first)
        val start = length
        append(before)
        plainBuilder.append(before)
        if (!isGreentext) {
          addStyle(SpanStyle(color = TextPrimary), start, length)
        }
      }
      val url = urlMatch.value
      val start = length
      append(url)
      plainBuilder.append(url)
      addStyle(
        SpanStyle(color = SteelBlue, textDecoration = TextDecoration.Underline),
        start,
        length,
      )
      addStringAnnotation(URL_ANNOTATION_TAG, url, start, length)
      cursor = urlMatch.range.last + 1
    }
    if (cursor < chunk.length) {
      val rest = chunk.substring(cursor)
      val start = length
      append(rest)
      plainBuilder.append(rest)
      if (!isGreentext) {
        addStyle(SpanStyle(color = TextPrimary), start, length)
      }
    }
  }
}
