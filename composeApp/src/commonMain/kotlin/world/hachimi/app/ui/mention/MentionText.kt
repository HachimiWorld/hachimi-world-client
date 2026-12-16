package world.hachimi.app.ui.mention

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import world.hachimi.app.api.module.MentionItem

/**
 * Appends [content] to this [AnnotatedString.Builder], highlighting valid [mentions] spans.
 * When [onUserClick] is non-null, each span becomes a clickable link navigating to that user's space;
 * when null (e.g. inside a whole-row clickable inbox item), spans are highlighted without capturing taps.
 *
 * Out-of-bounds or overlapping spans are skipped defensively so malformed data never crashes rendering.
 *
 * @since 261216
 */
fun AnnotatedString.Builder.appendWithMentions(
    content: String,
    mentions: List<MentionItem>,
    mentionColor: Color,
    onUserClick: ((Long) -> Unit)? = null,
) {
    if (mentions.isEmpty() || content.isEmpty()) {
        append(content)
        return
    }
    val sorted = mentions.sortedBy { it.offset }
    val spanStyle = SpanStyle(color = mentionColor, fontWeight = FontWeight.Medium)
    val linkStyles = TextLinkStyles(style = spanStyle)
    var cursor = 0
    for (mention in sorted) {
        val start = mention.offset
        val end = mention.offset + mention.length
        if (start < cursor || start < 0 || end <= start || end > content.length) continue
        if (start > cursor) {
            append(content.substring(cursor, start))
        }
        val slice = content.substring(start, end)
        if (onUserClick != null) {
            withLink(
                LinkAnnotation.Clickable(
                    tag = "mention:${mention.uid}",
                    styles = linkStyles,
                    linkInteractionListener = { onUserClick(mention.uid) },
                )
            ) {
                append(slice)
            }
        } else {
            withStyle(spanStyle) {
                append(slice)
            }
        }
        cursor = end
    }
    if (cursor < content.length) {
        append(content.substring(cursor))
    }
}

/**
 * Builds an [AnnotatedString] for [content] with [mentions] styled (and optionally clickable).
 *
 * @since 261216
 */
fun buildMentionAnnotatedString(
    content: String,
    mentions: List<MentionItem>,
    mentionColor: Color,
    onUserClick: ((Long) -> Unit)? = null,
): AnnotatedString = buildAnnotatedString {
    appendWithMentions(content, mentions, mentionColor, onUserClick)
}
