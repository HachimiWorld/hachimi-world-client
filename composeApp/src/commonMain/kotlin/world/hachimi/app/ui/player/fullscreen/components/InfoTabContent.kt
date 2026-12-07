package world.hachimi.app.ui.player.fullscreen.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import hachimiworld.composeapp.generated.resources.Res
import hachimiworld.composeapp.generated.resources.common_info
import hachimiworld.composeapp.generated.resources.common_ok
import hachimiworld.composeapp.generated.resources.info_author
import hachimiworld.composeapp.generated.resources.info_listen_cd
import hachimiworld.composeapp.generated.resources.info_open_in_new_tab_cd
import hachimiworld.composeapp.generated.resources.info_open_origin_work_cd
import hachimiworld.composeapp.generated.resources.info_origin
import hachimiworld.composeapp.generated.resources.info_play_count
import hachimiworld.composeapp.generated.resources.info_pv
import hachimiworld.composeapp.generated.resources.info_release_date
import hachimiworld.composeapp.generated.resources.info_tags
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import world.hachimi.app.api.CoilHeaders
import world.hachimi.app.api.module.SongModule
import world.hachimi.app.getPlatform
import world.hachimi.app.model.PlayerUIState
import world.hachimi.app.model.SongDetailInfo
import world.hachimi.app.ui.component.Chip
import world.hachimi.app.ui.component.HintChip
import world.hachimi.app.ui.design.components.Text
import world.hachimi.app.util.YMDHM
import world.hachimi.app.util.formatTime
import world.hachimi.app.util.isValidHttpsUrl

@Composable
fun InfoTabContent(
    modifier: Modifier,
    uiState: PlayerUIState,
    contentPadding: PaddingValues = PaddingValues(),
    onNavToUser: (Long) -> Unit,
    onSearchTag: (Long, String) -> Unit,
    onNavToOriginWork: (Long) -> Unit,
) {
    Crossfade(uiState.readySongInfo) { readySongInfo ->
        Column(modifier.verticalScroll(rememberScrollState()).padding(contentPadding)) {
            // No max line limit
            Text(
                text = uiState.displayedTitle,
                style = propertyTitleStyle
            )
            readySongInfo?.subtitle?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = contentSubtitleStyle,
                    color = LocalContentColor.current.copy(0.6f)
                )
            }
            Column(
                modifier = Modifier.padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PropertyLine(stringResource(Res.string.info_author)) {
                    UserChip(
                        onClick = {
                            uiState.readySongInfo?.uploaderUid?.let {
                                onNavToUser(it)
                            }
                        },
                        avatar = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(LocalPlatformContext.current)
                                .httpHeaders(CoilHeaders)
                                .data(uiState.userProfile?.avatarUrl)
                                .crossfade(true)
                                .build(),
                            contentScale = ContentScale.Crop
                        ),
                        name = uiState.displayedAuthor
                    )
                }

                readySongInfo?.let { songInfo ->
                    // PV
                    PVs(songInfo)
                    // Staffs
                    Staffs(songInfo, onNavToUser)
                    // Origin infos
                    Origins(songInfo, onNavToOriginWork)
                }

                readySongInfo?.tags?.let { tags ->
                    if (tags.isNotEmpty()) PropertyLine(
                        label = stringResource(Res.string.info_tags),
                        verticalAlignment = if (tags.size > 1) Alignment.Top else Alignment.CenterVertically,
                    ) {
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tags.forEach {
                                Chip(onClick = { onSearchTag(it.id, it.name) }) {
                                    Text(it.name)
                                }
                            }
                        }
                    }
                }

                readySongInfo?.releaseTime?.let { releaseTime ->
                    PropertyLine(stringResource(Res.string.info_release_date)) {
                        HintChip {
                            Text(
                                text = formatTime(
                                    releaseTime,
                                    fullFormat = LocalDateTime.Formats.YMDHM
                                )
                            )
                        }
                    }
                }

                readySongInfo?.playCount?.let {
                    PropertyLine(stringResource(Res.string.info_play_count)) {
                        HintChip { Text(text = it.toString()) }
                    }
                }
            }
            // Description
            readySongInfo?.description?.takeIf { it.isNotBlank() }?.let {
                SelectionContainer {
                    Text(
                        modifier = Modifier.padding(top = 16.dp),
                        text = it, style = contentSubtitleStyle,
                        color = LocalContentColor.current.copy(0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PVs(songInfo: SongDetailInfo) {
    if (songInfo.externalLinks.isEmpty()) return
    PropertyLine(
        label = stringResource(Res.string.info_pv),
        verticalAlignment = if (songInfo.externalLinks.size > 1) Alignment.Top else Alignment.CenterVertically
    ) {
        songInfo.externalLinks.forEach {
            PVChip(
                platform = it.platform,
                onClick = {
                    if (isValidHttpsUrl(it.url)) {
                        getPlatform().openUrl(it.url)
                    } else {
                        // TODO: Show a dialog
                    }
                }
            )
        }
    }
}

@Composable
private fun Staffs(songInfo: SongDetailInfo, onUserClick: (Long) -> Unit) {
    if (songInfo.productionCrew.isEmpty()) return
    songInfo.productionCrew.forEach {
        PropertyLine(
            label = it.role,
            content = {
                if (it.uid != null) {
                    UserChip(
                        onClick = { onUserClick(it.uid) },
                        avatar = null,
                        name = it.personName ?: stringResource(Res.string.common_info)
                    )
                } else {
                    HintUserChip(name = it.personName ?: stringResource(Res.string.common_info))
                }
            }
        )
    }
}

@Composable
private fun Origins(songInfo: SongDetailInfo, onNavToOriginWork: (Long) -> Unit) {
    if (songInfo.originInfos.isEmpty()) return
    PropertyLine(
        label = stringResource(Res.string.info_origin),
        verticalAlignment = if (songInfo.originInfos.size > 1) Alignment.Top else Alignment.CenterVertically,
        content = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                songInfo.originInfos.forEach {
                    OriginChip(
                        info = it,
                        onNavToInternalSong = {
                            // TODO:
                        },
                        onNavToOriginWork = onNavToOriginWork,
                        onOpenLinkClick = {
                            getPlatform().openUrl(it)
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun OriginChip(
    info: SongModule.CreationTypeInfo,
    onNavToInternalSong: (jmid: String) -> Unit,
    onNavToOriginWork: (workId: Long) -> Unit,
    onOpenLinkClick: (url: String) -> Unit
) {
    if (info.originWorkId != null) {
        // Linked to the origin library: its page has the work's songs and its external link
        InternalOriginChip(
            title = info.title,
            artist = info.artist,
            contentDescription = stringResource(Res.string.info_open_origin_work_cd),
            onClick = { onNavToOriginWork(info.originWorkId) },
        )
    } else if (info.songDisplayId != null) {
        // Internal song
        InternalOriginChip(
            title = info.title,
            artist = info.artist,
            contentDescription = stringResource(Res.string.info_listen_cd),
            onClick = { onNavToInternalSong(info.songDisplayId) },
        )
    } else if (info.url != null && isValidHttpsUrl(info.url)) {
        // External song
        ExternalOriginChip(info.title, info.artist, { onOpenLinkClick(info.url) })
    } else {
        // No Link
        NoLinkOriginChip(info.title, info.artist)
    }
}

@Composable
private fun InternalOriginChip(title: String?, artist: String?, contentDescription: String, onClick: () -> Unit) {
    Chip(onClick = onClick) {
        TitleArtist(modifier = Modifier.weight(1f, fill = false), title = title, artist = artist)
        Icon(
            modifier = Modifier.padding(start = 4.dp).requiredSize(16.dp),
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            tint = LocalContentColor.current.copy(0.6f),
            contentDescription = contentDescription
        )
    }
}

@Composable
private fun ExternalOriginChip(title: String?, artist: String?, onClick: () -> Unit) {
    Chip(onClick = onClick) {
        TitleArtist(modifier = Modifier.weight(1f, fill = false), title = title, artist = artist)
        Icon(
            modifier = Modifier.padding(start = 4.dp).requiredSize(16.dp),
            imageVector = Icons.Filled.ArrowOutward,
            tint = LocalContentColor.current.copy(0.6f),
            contentDescription = stringResource(Res.string.info_open_in_new_tab_cd)
        )
    }
}

@Composable
private fun NoLinkOriginChip(title: String?, artist: String?) {
    HintChip {
        TitleArtist(modifier = Modifier.weight(1f, fill = false), title = title, artist = artist)
    }
}

@Composable
private fun RowScope.TitleArtist(title: String?, artist: String?, modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = title ?: stringResource(Res.string.common_ok).lowercase(),
        overflow = TextOverflow.Ellipsis,
    )
    if (artist != null) Text(" - $artist")
}

@Composable
private fun PropertyLine(
    label: String,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable () -> Unit
) {
    Row(verticalAlignment = verticalAlignment) {
        Text(text = label, style = propertyTitleStyle)
        Box(Modifier.padding(start = 16.dp).weight(1f), contentAlignment = Alignment.CenterEnd) {
            content()
        }
    }
}

private val propertyTitleStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

private val contentSubtitleStyle = TextStyle(
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp
)