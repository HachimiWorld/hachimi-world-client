package world.hachimi.app.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import world.hachimi.app.api.module.MentionInput

/**
 * A confirmed `@username` mention inside a draft text field.
 * [offset] and [length] are UTF-16 code units in [MentionDraftState.value]'s text.
 *
 * @since 261216
 */
data class TrackedMention(
    val uid: Long,
    val offset: Int,
    val length: Int,
    val snapshot: String,
) {
    val end: Int get() = offset + length
}

/**
 * A user that can be picked from the `@` mention overlay.
 *
 * @since 261216
 */
data class MentionCandidate(
    val uid: Long,
    val username: String,
    val avatarUrl: String?,
)

/**
 * An in-progress `@query` right before the cursor.
 *
 * @since 261216
 */
data class ActiveMentionQuery(
    val triggerOffset: Int,
    val query: String,
)

/**
 * Result of inserting a candidate into [MentionDraftState].
 *
 * @since 261216
 */
sealed interface InsertMentionResult {
    data class Inserted(val state: MentionDraftState) : InsertMentionResult
    data object NoActiveQuery : InsertMentionResult
    data object TooManyUsers : InsertMentionResult
    data object TooManyEntities : InsertMentionResult
    data object TextTooLong : InsertMentionResult
}

/**
 * Holds the text field value and confirmed `@` mention spans for a comment or moment composer.
 * Handles UTF-16 offset tracking, atomic backspace deletion, edit degradation, IME composition
 * safety, and submit-time `trim()` offset normalization.
 *
 * @since 261216
 */
data class MentionDraftState(
    val value: TextFieldValue = TextFieldValue(""),
    val mentions: List<TrackedMention> = emptyList(),
    /** Trigger offset dismissed by the user (e.g. pressing Escape/close) until cursor leaves it. */
    val dismissedTriggerOffset: Int? = null,
) {
    val text: String get() = value.text

    fun activeQuery(): ActiveMentionQuery? {
        if (value.composition != null) return null
        if (!value.selection.collapsed) return null
        val cursor = value.selection.start
        if (cursor <= 0 || cursor > text.length) return null

        // Do not trigger inside or right at the end of an already confirmed mention.
        if (mentions.any { cursor > it.offset && cursor <= it.end }) return null

        val minScan = (cursor - MAX_QUERY_SCAN_CHARS).coerceAtLeast(0)
        var at = -1
        for (i in (cursor - 1) downTo minScan) {
            val ch = text[i]
            if (ch == '\n' || ch == '\r') break
            // Stop before crossing an existing confirmed mention.
            if (mentions.any { i >= it.offset && i < it.end }) break
            if (ch == '@') {
                at = i
                break
            }
        }
        if (at < 0) return null
        if (at == dismissedTriggerOffset) return null

        // Avoid triggering on email-like strings such as `foo@bar`.
        if (at > 0 && isAsciiIdentifierChar(text[at - 1])) return null

        val query = text.substring(at + 1, cursor)
        if (query.isNotEmpty() && query.first().isWhitespace()) return null
        if (query.contains('@')) return null

        return ActiveMentionQuery(triggerOffset = at, query = query)
    }

    fun dismissPicker(): MentionDraftState {
        val trigger = activeQuery()?.triggerOffset ?: return this
        return copy(dismissedTriggerOffset = trigger)
    }

    fun applyEdit(newValue: TextFieldValue, maxChars: Int): MentionDraftState {
        val clamped = clampTextFieldValue(newValue, maxChars)
        val oldText = value.text
        val newText = clamped.text

        if (oldText == newText) {
            val keepDismissed = dismissedTriggerOffset?.takeIf {
                clamped.selection.collapsed && clamped.selection.start > it &&
                    !newText.substring(it, clamped.selection.start.coerceAtMost(newText.length)).contains('\n')
            }
            return copy(value = clamped, dismissedTriggerOffset = keepDismissed)
        }

        val (prefixLen, suffixLen) = commonAffixLengths(oldText, newText)
        val oldChangedStart = prefixLen
        val oldChangedEnd = oldText.length - suffixLen
        val newChangedEnd = newText.length - suffixLen
        val delta = newText.length - oldText.length

        // Atomic backspace: a single-step deletion inside/at the end of a confirmed mention deletes the whole mention.
        if (
            clamped.composition == null &&
            value.selection.collapsed &&
            clamped.selection.collapsed &&
            delta < 0 &&
            oldChangedStart == newChangedEnd &&
            (oldChangedEnd - oldChangedStart) in 1..2
        ) {
            val hit = mentions.firstOrNull { oldChangedStart >= it.offset && oldChangedEnd <= it.end }
            if (hit != null) {
                val removedText = oldText.substring(0, hit.offset) + oldText.substring(hit.end)
                val updatedMentions = mentions
                    .filter { it !== hit }
                    .map { m -> if (m.offset >= hit.end) m.copy(offset = m.offset - hit.length) else m }
                    .filterValid(removedText)
                return MentionDraftState(
                    value = TextFieldValue(removedText, TextRange(hit.offset)),
                    mentions = updatedMentions,
                    dismissedTriggerOffset = null,
                )
            }
        }

        val updatedMentions = mentions.mapNotNull { m ->
            when {
                m.end <= oldChangedStart -> m
                m.offset >= oldChangedEnd -> m.copy(offset = m.offset + delta)
                else -> null // Edit touched inside the mention span: degrade cleanly to plain text.
            }
        }.filterValid(newText)

        val nextDismissed = dismissedTriggerOffset?.let { dismissed ->
            when {
                oldChangedEnd <= dismissed -> dismissed + delta
                oldChangedStart <= dismissed -> null
                else -> dismissed
            }
        }

        return MentionDraftState(
            value = clamped,
            mentions = updatedMentions,
            dismissedTriggerOffset = nextDismissed,
        )
    }

    fun insertMention(
        candidate: MentionCandidate,
        maxChars: Int,
        maxUsers: Int,
        maxEntities: Int,
    ): InsertMentionResult {
        val active = activeQuery() ?: return InsertMentionResult.NoActiveQuery
        if (mentions.size >= maxEntities) return InsertMentionResult.TooManyEntities
        val existingUsers = mentions.mapTo(HashSet()) { it.uid }
        if (candidate.uid !in existingUsers && existingUsers.size >= maxUsers) {
            return InsertMentionResult.TooManyUsers
        }

        val cursor = value.selection.start
        val snapshot = "@${candidate.username}"
        val withSpace = "$snapshot "
        val replacedLen = cursor - active.triggerOffset
        val insertion = when {
            text.length - replacedLen + withSpace.length <= maxChars -> withSpace
            text.length - replacedLen + snapshot.length <= maxChars -> snapshot
            else -> return InsertMentionResult.TextTooLong
        }

        val newText = text.substring(0, active.triggerOffset) + insertion + text.substring(cursor)
        val delta = insertion.length - replacedLen
        val shifted = mentions.mapNotNull { m ->
            when {
                m.end <= active.triggerOffset -> m
                m.offset >= cursor -> m.copy(offset = m.offset + delta)
                else -> null
            }
        }
        val added = TrackedMention(
            uid = candidate.uid,
            offset = active.triggerOffset,
            length = snapshot.length,
            snapshot = snapshot,
        )
        val updatedMentions = (shifted + added).sortedBy { it.offset }.filterValid(newText)
        val newCursor = active.triggerOffset + insertion.length

        return InsertMentionResult.Inserted(
            MentionDraftState(
                value = TextFieldValue(newText, TextRange(newCursor)),
                mentions = updatedMentions,
                dismissedTriggerOffset = null,
            )
        )
    }

    /**
     * Trims the draft text for submission and shifts mention offsets accordingly.
     * Drops any span that no longer matches its snapshot after trimming.
     */
    fun toSubmitPayload(): Pair<String, List<MentionInput>> {
        val leading = text.indexOfFirst { !it.isWhitespace() }
        if (leading < 0) return "" to emptyList()
        val trimmed = text.trim()
        val payload = mentions.mapNotNull { m ->
            val shifted = m.offset - leading
            if (shifted < 0 || shifted + m.length > trimmed.length) return@mapNotNull null
            if (trimmed.substring(shifted, shifted + m.length) != m.snapshot) return@mapNotNull null
            MentionInput(uid = m.uid, offset = shifted, length = m.length)
        }
        return trimmed to payload
    }

    companion object {
        val Empty = MentionDraftState()
        private const val MAX_QUERY_SCAN_CHARS = 40
    }
}

/**
 * Highlights confirmed mentions inside an editable text field without changing character offsets.
 *
 * @since 261216
 */
class MentionVisualTransformation(
    private val mentions: List<TrackedMention>,
    private val highlightColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (mentions.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val raw = text.text
        val styled = buildAnnotatedString {
            append(raw)
            val style = SpanStyle(color = highlightColor, fontWeight = FontWeight.Medium)
            for (m in mentions) {
                if (m.offset >= 0 && m.end <= raw.length && raw.substring(m.offset, m.end) == m.snapshot) {
                    addStyle(style, m.offset, m.end)
                }
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }

    override fun equals(other: Any?): Boolean =
        other is MentionVisualTransformation && mentions == other.mentions && highlightColor == other.highlightColor

    override fun hashCode(): Int = 31 * mentions.hashCode() + highlightColor.hashCode()
}

private fun List<TrackedMention>.filterValid(text: String): List<TrackedMention> =
    filter { it.offset >= 0 && it.end <= text.length && text.substring(it.offset, it.end) == it.snapshot }

private fun isAsciiIdentifierChar(ch: Char): Boolean =
    ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' || ch == '.'

private fun clampTextFieldValue(value: TextFieldValue, maxChars: Int): TextFieldValue {
    if (value.text.length <= maxChars) return value
    val truncated = value.text.take(maxChars)
    val selStart = value.selection.start.coerceIn(0, truncated.length)
    val selEnd = value.selection.end.coerceIn(0, truncated.length)
    val comp = value.composition?.let { c ->
        val cs = c.start.coerceIn(0, truncated.length)
        val ce = c.end.coerceIn(0, truncated.length)
        if (cs < ce) TextRange(cs, ce) else null
    }
    return value.copy(text = truncated, selection = TextRange(selStart, selEnd), composition = comp)
}

private fun commonAffixLengths(a: String, b: String): Pair<Int, Int> {
    val minLen = minOf(a.length, b.length)
    var prefix = 0
    while (prefix < minLen && a[prefix] == b[prefix]) prefix++
    var suffix = 0
    val remaining = minLen - prefix
    while (suffix < remaining && a[a.length - 1 - suffix] == b[b.length - 1 - suffix]) suffix++
    return prefix to suffix
}
