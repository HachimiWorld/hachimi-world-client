package world.hachimi.app.model

import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.analytics_channel_app
import hachimiworld.composeapp.generated.resources.analytics_channel_other
import hachimiworld.composeapp.generated.resources.analytics_channel_radio
import hachimiworld.composeapp.generated.resources.analytics_channel_vrchat
import hachimiworld.composeapp.generated.resources.analytics_channel_web_preview
import hachimiworld.composeapp.generated.resources.analytics_ref_bilibili
import hachimiworld.composeapp.generated.resources.analytics_ref_direct
import hachimiworld.composeapp.generated.resources.analytics_ref_other
import hachimiworld.composeapp.generated.resources.analytics_ref_search
import hachimiworld.composeapp.generated.resources.analytics_ref_social
import hachimiworld.composeapp.generated.resources.analytics_scene_app_other
import hachimiworld.composeapp.generated.resources.analytics_scene_app_unattributed
import hachimiworld.composeapp.generated.resources.analytics_scene_category
import hachimiworld.composeapp.generated.resources.analytics_scene_comment
import hachimiworld.composeapp.generated.resources.analytics_scene_home_creators
import hachimiworld.composeapp.generated.resources.analytics_scene_home_hot_weekly
import hachimiworld.composeapp.generated.resources.analytics_scene_home_recent
import hachimiworld.composeapp.generated.resources.analytics_scene_home_recommend
import hachimiworld.composeapp.generated.resources.analytics_scene_likes
import hachimiworld.composeapp.generated.resources.analytics_scene_moment
import hachimiworld.composeapp.generated.resources.analytics_scene_origin
import hachimiworld.composeapp.generated.resources.analytics_scene_other
import hachimiworld.composeapp.generated.resources.analytics_scene_playlist
import hachimiworld.composeapp.generated.resources.analytics_scene_queue
import hachimiworld.composeapp.generated.resources.analytics_scene_radio_other
import hachimiworld.composeapp.generated.resources.analytics_scene_recent_play
import hachimiworld.composeapp.generated.resources.analytics_scene_search
import hachimiworld.composeapp.generated.resources.analytics_scene_share
import hachimiworld.composeapp.generated.resources.analytics_scene_user_space
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_hot
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_other
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_queue
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_random
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_recent
import hachimiworld.composeapp.generated.resources.analytics_scene_vrchat_recommend
import hachimiworld.composeapp.generated.resources.analytics_scene_web_other
import hachimiworld.composeapp.generated.resources.analytics_scene_web_song_page
import org.jetbrains.compose.resources.StringResource
import world.hachimi.app.api.module.CreatorAnalyticsModule
import world.hachimi.app.api.module.CreatorAnalyticsModule.ChannelStatItem
import world.hachimi.app.api.module.CreatorAnalyticsModule.CreatorSongStatRow
import world.hachimi.app.api.module.CreatorAnalyticsModule.ReferrerStatItem
import world.hachimi.app.api.module.CreatorAnalyticsModule.SceneStatItem
import world.hachimi.app.api.module.CreatorAnalyticsModule.TriggerStatItem
import world.hachimi.app.logging.Logger
import kotlin.math.roundToLong

private const val TAG = "CreatorAnalytics"

/**
 * Outgoing time-range selector options (client -> server only).
 * @since 261218
 */
enum class AnalyticsRangeOption(val apiValue: String) {
    SEVEN_DAYS(CreatorAnalyticsModule.RANGE_7D),
    THIRTY_DAYS(CreatorAnalyticsModule.RANGE_30D),
    ALL(CreatorAnalyticsModule.RANGE_ALL),
}

/** @since 261218 */
enum class AnalyticsSongSort {
    PERIOD_PLAYS,
    LIFETIME_PLAYS,
    LIKES,
}

/** Semantic warm tones aligned with HachimiTheme. @since 261218 */
enum class AnalyticsTone {
    PRIMARY,
    PRIMARY_SOFT,
    SECONDARY,
    AMBER,
    SLATE,
}

/**
 * Localizable text that prefers client string resources for known keys and gracefully falls back
 * to server-supplied labels for future backend extensions.
 * @since 261218
 */
sealed interface AnalyticsLabel {
    data class Resource(val res: StringResource) : AnalyticsLabel
    data class Raw(val text: String) : AnalyticsLabel
}

/** @since 261218 */
data class DisplayChannelItem(
    val key: String,
    val label: AnalyticsLabel,
    val plays: Long,
    val tone: AnalyticsTone,
)

/** @since 261218 */
data class DisplaySceneItem(
    val key: String,
    val label: AnalyticsLabel,
    val plays: Long,
    val tone: AnalyticsTone,
    val isUnattributed: Boolean = false,
)

/** @since 261218 */
data class FoldedScenes(
    val concrete: List<DisplaySceneItem>,
    val unattributed: DisplaySceneItem?,
    val totalPlays: Long,
    val maxConcretePlays: Long,
) {
    val isEmpty: Boolean get() = concrete.isEmpty() && unattributed == null
}

/** @since 261218 */
data class TriggerSplit(
    val manualPlays: Long,
    val autoPlays: Long,
    val otherPlays: Long,
) {
    val totalPlays: Long get() = manualPlays + autoPlays + otherPlays
    val knownPlays: Long get() = manualPlays + autoPlays
}

/**
 * Forward-compatible channel folding: known channels use local i18n; unknown channels with a
 * server label render cleanly; unknown unlabeled channels fold into a single "other" bucket so
 * total play counts are always 100% conserved.
 * @since 261218
 */
fun foldChannels(items: List<ChannelStatItem>): List<DisplayChannelItem> {
    val merged = linkedMapOf<String, DisplayChannelItem>()
    for (item in items) {
        if (item.plays <= 0L) continue
        val key = item.channel.trim().lowercase()
        val (bucketKey, label, tone) = when (key) {
            CreatorAnalyticsModule.CHANNEL_APP ->
                Triple(key, AnalyticsLabel.Resource(Res.string.analytics_channel_app), AnalyticsTone.PRIMARY)
            CreatorAnalyticsModule.CHANNEL_WEB_PREVIEW ->
                Triple(key, AnalyticsLabel.Resource(Res.string.analytics_channel_web_preview), AnalyticsTone.SECONDARY)
            CreatorAnalyticsModule.CHANNEL_VRCHAT ->
                Triple(key, AnalyticsLabel.Resource(Res.string.analytics_channel_vrchat), AnalyticsTone.AMBER)
            CreatorAnalyticsModule.CHANNEL_RADIO ->
                Triple(key, AnalyticsLabel.Resource(Res.string.analytics_channel_radio), AnalyticsTone.SLATE)
            else -> {
                Logger.d(TAG, "Unknown analytics channel '${item.channel}', degrading gracefully")
                val fallback = item.label?.trim()?.takeIf { it.isNotEmpty() }
                if (fallback != null && key.isNotEmpty()) {
                    Triple(key, AnalyticsLabel.Raw(fallback), AnalyticsTone.SLATE)
                } else {
                    Triple(
                        "__other_channel__",
                        AnalyticsLabel.Resource(Res.string.analytics_channel_other),
                        AnalyticsTone.SLATE,
                    )
                }
            }
        }
        val prev = merged[bucketKey]
        merged[bucketKey] = if (prev == null) {
            DisplayChannelItem(bucketKey, label, item.plays, tone)
        } else {
            prev.copy(plays = prev.plays + item.plays)
        }
    }
    return merged.values.sortedWith(compareByDescending<DisplayChannelItem> { it.plays }.thenBy { it.key })
}

/**
 * Forward-compatible scene folding:
 * - Known `app.*`, `web_preview.*`, `vrchat.*` scenes map to local i18n resources.
 * - `app.unknown` (combining legacy pre-#1466 and older-client in-app plays) is separated into
 *   [FoldedScenes.unattributed] in soft warm orange so it stays in the 100% total without crushing
 *   concrete scene bars.
 * - Future unknown `app.xxx` scenes without a server label automatically fold into "In-app other"
 *   instead of throwing or dropping play counts.
 * @since 261218
 */
fun foldScenes(items: List<SceneStatItem>): FoldedScenes {
    val concreteMap = linkedMapOf<String, DisplaySceneItem>()
    var unattributedPlays = 0L
    var totalPlays = 0L

    for (item in items) {
        if (item.plays <= 0L) continue
        totalPlays += item.plays

        val rawType = item.sourceType.trim().lowercase()
        val rawChannel = item.channel.trim().lowercase()
        if (rawType == CreatorAnalyticsModule.SOURCE_APP_UNKNOWN || rawType.isEmpty()) {
            unattributedPlays += item.plays
            continue
        }

        val resolved = resolveConcreteScene(rawType, rawChannel, item.label)
        val prev = concreteMap[resolved.key]
        concreteMap[resolved.key] = if (prev == null) {
            resolved.copy(plays = item.plays)
        } else {
            prev.copy(plays = prev.plays + item.plays)
        }
    }

    val concreteList = concreteMap.values.sortedWith(
        compareByDescending<DisplaySceneItem> { it.plays }.thenBy { it.key }
    )
    val unattributed = if (unattributedPlays > 0L) {
        DisplaySceneItem(
            key = CreatorAnalyticsModule.SOURCE_APP_UNKNOWN,
            label = AnalyticsLabel.Resource(Res.string.analytics_scene_app_unattributed),
            plays = unattributedPlays,
            tone = AnalyticsTone.PRIMARY_SOFT,
            isUnattributed = true,
        )
    } else {
        null
    }
    val maxConcrete = concreteList.maxOfOrNull { it.plays } ?: 0L
    return FoldedScenes(
        concrete = concreteList,
        unattributed = unattributed,
        totalPlays = totalPlays,
        maxConcretePlays = maxConcrete,
    )
}

/** Resolves a single scene label (e.g. for a song row badge). Never throws on unknown strings. @since 261218 */
fun resolveSceneLabel(sourceType: String?, serverFallbackLabel: String?): AnalyticsLabel {
    val normalized = sourceType?.trim()?.lowercase().orEmpty()
    if (normalized == CreatorAnalyticsModule.SOURCE_APP_UNKNOWN || normalized.isEmpty()) {
        return AnalyticsLabel.Resource(Res.string.analytics_scene_app_unattributed)
    }
    val channel = normalized.substringBefore('.', "")
    return resolveConcreteScene(normalized, channel, serverFallbackLabel).label
}

private fun resolveConcreteScene(
    sourceType: String,
    channel: String,
    serverFallbackLabel: String?,
): DisplaySceneItem {
    val knownRes: Pair<StringResource, AnalyticsTone>? = when (sourceType) {
        "app.home.recommend" -> Res.string.analytics_scene_home_recommend to AnalyticsTone.PRIMARY
        "app.home.hot_weekly" -> Res.string.analytics_scene_home_hot_weekly to AnalyticsTone.PRIMARY
        "app.home.recent" -> Res.string.analytics_scene_home_recent to AnalyticsTone.PRIMARY
        "app.home.creators" -> Res.string.analytics_scene_home_creators to AnalyticsTone.PRIMARY
        "app.category" -> Res.string.analytics_scene_category to AnalyticsTone.PRIMARY
        "app.search" -> Res.string.analytics_scene_search to AnalyticsTone.PRIMARY
        "app.playlist" -> Res.string.analytics_scene_playlist to AnalyticsTone.PRIMARY
        "app.queue" -> Res.string.analytics_scene_queue to AnalyticsTone.PRIMARY
        "app.share" -> Res.string.analytics_scene_share to AnalyticsTone.PRIMARY
        "app.recent_play" -> Res.string.analytics_scene_recent_play to AnalyticsTone.PRIMARY
        "app.likes" -> Res.string.analytics_scene_likes to AnalyticsTone.PRIMARY
        "app.user_space" -> Res.string.analytics_scene_user_space to AnalyticsTone.PRIMARY
        "app.moment" -> Res.string.analytics_scene_moment to AnalyticsTone.PRIMARY
        "app.comment" -> Res.string.analytics_scene_comment to AnalyticsTone.PRIMARY
        "app.origin" -> Res.string.analytics_scene_origin to AnalyticsTone.PRIMARY
        "web_preview.song_page" -> Res.string.analytics_scene_web_song_page to AnalyticsTone.SECONDARY
        "vrchat.channel.hot" -> Res.string.analytics_scene_vrchat_hot to AnalyticsTone.AMBER
        "vrchat.channel.recommend" -> Res.string.analytics_scene_vrchat_recommend to AnalyticsTone.AMBER
        "vrchat.channel.recent" -> Res.string.analytics_scene_vrchat_recent to AnalyticsTone.AMBER
        "vrchat.random" -> Res.string.analytics_scene_vrchat_random to AnalyticsTone.AMBER
        "vrchat.queue" -> Res.string.analytics_scene_vrchat_queue to AnalyticsTone.AMBER
        else -> null
    }
    if (knownRes != null) {
        return DisplaySceneItem(
            key = sourceType,
            label = AnalyticsLabel.Resource(knownRes.first),
            plays = 0L,
            tone = knownRes.second,
        )
    }

    val effectiveChannel = channel.ifEmpty { sourceType.substringBefore('.', "") }
    val tone = when (effectiveChannel) {
        CreatorAnalyticsModule.CHANNEL_APP -> AnalyticsTone.PRIMARY
        CreatorAnalyticsModule.CHANNEL_WEB_PREVIEW -> AnalyticsTone.SECONDARY
        CreatorAnalyticsModule.CHANNEL_VRCHAT -> AnalyticsTone.AMBER
        else -> AnalyticsTone.SLATE
    }
    val fallbackText = serverFallbackLabel?.trim()?.takeIf { it.isNotEmpty() }
    if (fallbackText != null) {
        return DisplaySceneItem(
            key = sourceType,
            label = AnalyticsLabel.Raw(fallbackText),
            plays = 0L,
            tone = tone,
        )
    }

    Logger.d(TAG, "Unknown analytics scene '$sourceType', folding by channel prefix '$effectiveChannel'")
    return when {
        effectiveChannel == CreatorAnalyticsModule.CHANNEL_APP || sourceType.startsWith("app.") ->
            DisplaySceneItem(
                key = "__app_other__",
                label = AnalyticsLabel.Resource(Res.string.analytics_scene_app_other),
                plays = 0L,
                tone = AnalyticsTone.PRIMARY,
            )
        effectiveChannel == CreatorAnalyticsModule.CHANNEL_WEB_PREVIEW || sourceType.startsWith("web_preview.") ->
            DisplaySceneItem(
                key = "__web_other__",
                label = AnalyticsLabel.Resource(Res.string.analytics_scene_web_other),
                plays = 0L,
                tone = AnalyticsTone.SECONDARY,
            )
        effectiveChannel == CreatorAnalyticsModule.CHANNEL_VRCHAT || sourceType.startsWith("vrchat.") ->
            DisplaySceneItem(
                key = "__vrchat_other__",
                label = AnalyticsLabel.Resource(Res.string.analytics_scene_vrchat_other),
                plays = 0L,
                tone = AnalyticsTone.AMBER,
            )
        effectiveChannel == CreatorAnalyticsModule.CHANNEL_RADIO || sourceType.startsWith("radio.") ->
            DisplaySceneItem(
                key = "__radio_other__",
                label = AnalyticsLabel.Resource(Res.string.analytics_scene_radio_other),
                plays = 0L,
                tone = AnalyticsTone.SLATE,
            )
        else ->
            DisplaySceneItem(
                key = "__other_scene__",
                label = AnalyticsLabel.Resource(Res.string.analytics_scene_other),
                plays = 0L,
                tone = AnalyticsTone.SLATE,
            )
    }
}

/** Resolves a web preview `referrer_kind` cleanly without closed enum deserialization. @since 261218 */
fun resolveReferrerLabel(item: ReferrerStatItem): AnalyticsLabel = when (item.kind.trim().lowercase()) {
    "bilibili" -> AnalyticsLabel.Resource(Res.string.analytics_ref_bilibili)
    "search" -> AnalyticsLabel.Resource(Res.string.analytics_ref_search)
    "social" -> AnalyticsLabel.Resource(Res.string.analytics_ref_social)
    "direct" -> AnalyticsLabel.Resource(Res.string.analytics_ref_direct)
    "other" -> AnalyticsLabel.Resource(Res.string.analytics_ref_other)
    else -> {
        val fallback = item.label?.trim()?.takeIf { it.isNotEmpty() }
        if (fallback != null) AnalyticsLabel.Raw(fallback)
        else AnalyticsLabel.Resource(Res.string.analytics_ref_other)
    }
}

/** Extracts manual vs auto triggers cleanly while tolerating unknown future trigger strings. @since 261218 */
fun extractTriggers(items: List<TriggerStatItem>): TriggerSplit {
    var manual = 0L
    var auto = 0L
    var other = 0L
    for (item in items) {
        if (item.plays <= 0L) continue
        when (item.trigger.trim().lowercase()) {
            CreatorAnalyticsModule.TRIGGER_MANUAL -> manual += item.plays
            CreatorAnalyticsModule.TRIGGER_AUTO -> auto += item.plays
            else -> other += item.plays
        }
    }
    return TriggerSplit(manualPlays = manual, autoPlays = auto, otherPlays = other)
}

/** Sorts song performance rows by the selected client-side sort mode. @since 261218 */
fun sortAnalyticsSongs(
    songs: List<CreatorSongStatRow>,
    sort: AnalyticsSongSort,
): List<CreatorSongStatRow> = when (sort) {
    AnalyticsSongSort.PERIOD_PLAYS -> songs.sortedWith(
        compareByDescending<CreatorSongStatRow> { it.plays }
            .thenByDescending { it.lifetimePlays }
            .thenByDescending { it.songId }
    )
    AnalyticsSongSort.LIFETIME_PLAYS -> songs.sortedWith(
        compareByDescending<CreatorSongStatRow> { it.lifetimePlays }
            .thenByDescending { it.plays }
            .thenByDescending { it.songId }
    )
    AnalyticsSongSort.LIKES -> songs.sortedWith(
        compareByDescending<CreatorSongStatRow> { it.likes }
            .thenByDescending { it.lifetimeLikes }
            .thenByDescending { it.plays }
    )
}

/** Formats integer counts with thousands separators (KMP-safe, handles Long.MIN_VALUE). @since 261218 */
fun formatCount(value: Long): String {
    val negative = value < 0
    val digits = value.toString().removePrefix("-")
    val sb = StringBuilder(digits.length + digits.length / 3 + 1)
    if (negative) sb.append('-')
    val rem = digits.length % 3
    for (i in digits.indices) {
        if (i > 0 && (i - rem) % 3 == 0) sb.append(',')
        sb.append(digits[i])
    }
    return sb.toString()
}

/** Formats percentage with one decimal digit (e.g. `42.5%`). @since 261218 */
fun formatPercent(part: Long, total: Long): String {
    if (total <= 0L || part <= 0L) return "0%"
    val tenths = ((part.toDouble() / total.toDouble()) * 1000.0).roundToLong().coerceIn(0L, 1000L)
    return if (tenths % 10L == 0L) "${tenths / 10L}%" else "${tenths / 10L}.${tenths % 10L}%"
}

/** Formats per-mille ratio (e.g. `25.0‰`). @since 261218 */
fun formatPerMille(part: Long, total: Long): String {
    if (total <= 0L || part <= 0L) return "0‰"
    val tenths = ((part.toDouble() / total.toDouble()) * 10_000.0).roundToLong()
    return "${tenths / 10L}.${tenths % 10L}‰"
}

/** Formats a `"YYYY-MM-DD"` date string compactly for chart axis labels (`"MM-DD"` or `"YY-MM"`). @since 261218 */
fun formatAxisDate(raw: String, granularity: String): String {
    val parts = raw.split('-')
    if (parts.size != 3) return raw
    return when (granularity) {
        CreatorAnalyticsModule.GRANULARITY_MONTH -> "${parts[0].takeLast(2)}-${parts[1]}"
        else -> "${parts[1]}-${parts[2]}"
    }
}
