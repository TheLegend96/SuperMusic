package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.bestpart.AutoBestPart
import com.music.bitchord.data.bestpart.AutoBestPartSource
import com.music.bitchord.ui.theme.VibeTokens
import com.music.bitchord.data.bestpart.BestPartLoopRange
import com.music.bitchord.data.bestpart.BestPartMath
import com.music.bitchord.data.bestpart.UserBestPart
import com.music.bitchord.data.model.Song
import com.music.bitchord.playback.PlaybackPosition
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private val CardShape = RoundedCornerShape(16.dp)
private val InnerShape = RoundedCornerShape(10.dp)
private val HairlineColor = Color.White.copy(alpha = 0.08f)
private val SurfaceTint = Color.White.copy(alpha = 0.06f)
private val SoftSurfaceTint = Color.White.copy(alpha = 0.04f)
private val QuickLabels = listOf("Chorus", "Drop", "Bridge", "Verse", "Solo", "Outro")

/**
 * In-player frosted drawer for jumping between app-detected and listener-saved best parts,
 * creating new markers (even right inside the same section), editing start/end ranges, and looping.
 */
@Composable
internal fun BestPartsDrawer(
    song: Song,
    durationMs: Long,
    position: PlaybackPosition,
    auto: AutoBestPart?,
    userParts: List<UserBestPart>,
    activeLoop: BestPartLoopRange?,
    hazeState: HazeState,
    onSeek: (Long) -> Unit,
    initialEditingPartId: String? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val accent = VibeTokens.NeonViolet
    val onAccent = VibeTokens.OnNeonViolet

    // Sample second-granularity display without recomposing on every millisecond frame.
    val liveSecondsMs by remember(position) {
        derivedStateOf { (position.positionMs.coerceAtLeast(0L) / 1_000L) * 1_000L }
    }
    var editingId by remember(song.videoId, initialEditingPartId) {
        mutableStateOf(initialEditingPartId)
    }

    PlayerDrawer(
        hazeState = hazeState,
        title = stringResource(Res.string.best_parts),
        titleGap = 4.dp,
        maxHeight = 620.dp,
        onDismiss = onDismiss,
        modifier = modifier.imePadding(),
    ) {
        val subtitle = remember(song.title, song.artist) {
            listOfNotNull(song.title.takeIf { it.isNotBlank() }, song.artist.takeIf { it.isNotBlank() })
                .joinToString(" · ")
        }
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.58f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 14.dp),
            )
        } else {
            Spacer(Modifier.height(10.dp))
        }

        // Hero quick-capture action: always appends a distinct entry so saving inside Auto
        // or near an earlier marker never overwrites either.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(SurfaceTint)
                .border(1.dp, HairlineColor, CardShape)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = BestPartMath.formatTimestampMs(liveSecondsMs),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.W600,
                        fontFeatureSettings = "tnum",
                    ),
                    color = Color.White,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.best_part_save_here),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.56f),
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .clip(InnerShape)
                    .background(accent)
                    .clickable(role = Role.Button) {
                        haptics.play(Haptic.Select)
                        val captureMs = position.positionMs
                        scope.launch {
                            val created = PlayerPlatform.host.saveUserBestPart(
                                song = song,
                                startMs = captureMs,
                                durationMs = durationMs.takeIf { it > 0L },
                            )
                            if (created != null) {
                                editingId = created.id
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            Res.string.best_part_save_at,
                            BestPartMath.formatTimestampMs(liveSecondsMs),
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.W600,
                            fontFeatureSettings = "tnum",
                        ),
                        color = onAccent,
                        maxLines = 1,
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionHeader(text = stringResource(Res.string.best_part_app_section))
        Spacer(Modifier.height(8.dp))

        if (auto != null) {
            AutoBestPartCard(
                auto = auto,
                onJump = {
                    haptics.play(Haptic.Tap)
                    PlayerPlatform.host.clearBestPartLoop()
                    onSeek(auto.startMs)
                },
                onCopyToMine = {
                    haptics.play(Haptic.Select)
                    scope.launch {
                        val copied = PlayerPlatform.host.saveUserBestPart(
                            song = song,
                            startMs = auto.startMs,
                            durationMs = durationMs.takeIf { it > 0L },
                        )
                        if (copied != null) editingId = copied.id
                    }
                },
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(SoftSurfaceTint)
                    .border(1.dp, HairlineColor, CardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.best_part_none_auto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.5f),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SectionHeader(
            text = if (userParts.isEmpty()) {
                stringResource(Res.string.best_part_user_section)
            } else {
                stringResource(Res.string.best_part_user_section_count, userParts.size)
            },
        )
        Spacer(Modifier.height(8.dp))

        if (userParts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CardShape)
                    .background(SoftSurfaceTint)
                    .border(1.dp, HairlineColor, CardShape)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(Res.string.best_part_empty_user),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.56f),
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                userParts.forEachIndexed { index, part ->
                    val isLooping = activeLoop?.songId == song.videoId && activeLoop.partId == part.id
                    val isEditing = editingId == part.id
                    val defaultTitle = if (userParts.size == 1) {
                        stringResource(Res.string.best_part_my_part)
                    } else {
                        stringResource(Res.string.best_part_my_part_numbered, index + 1)
                    }
                    UserBestPartCard(
                        song = song,
                        part = part,
                        defaultTitle = defaultTitle,
                        durationMs = durationMs,
                        currentPositionMs = { position.positionMs },
                        nearAuto = BestPartMath.isNearAuto(part.startMs, auto?.startMs),
                        isLooping = isLooping,
                        isEditing = isEditing,
                        accent = accent,
                        onAccent = onAccent,
                        onJump = {
                            haptics.play(Haptic.Tap)
                            if (activeLoop != null && activeLoop.partId != part.id) {
                                PlayerPlatform.host.clearBestPartLoop()
                            }
                            onSeek(part.startMs)
                        },
                        onToggleLoop = {
                            haptics.play(Haptic.Select)
                            val toggled = PlayerPlatform.host.toggleBestPartLoop(
                                song = song,
                                part = part,
                                durationMs = durationMs.takeIf { it > 0L },
                            )
                            if (toggled != null) {
                                val pos = position.positionMs
                                if (pos < toggled.startMs || pos >= toggled.endMs) {
                                    onSeek(toggled.startMs)
                                }
                            }
                        },
                        onQuickSetEnd = {
                            haptics.play(Haptic.Select)
                            val endTarget = position.positionMs
                            scope.launch {
                                PlayerPlatform.host.updateUserBestPart(
                                    song = song,
                                    part = part.copy(endMs = endTarget),
                                    durationMs = durationMs.takeIf { it > 0L },
                                )
                            }
                        },
                        onToggleEdit = {
                            haptics.play(Haptic.Tap)
                            editingId = if (isEditing) null else part.id
                        },
                        onSaveEdit = { updated ->
                            scope.launch {
                                PlayerPlatform.host.updateUserBestPart(
                                    song = song,
                                    part = updated,
                                    durationMs = durationMs.takeIf { it > 0L },
                                )
                            }
                        },
                        onDelete = {
                            haptics.play(Haptic.Tap)
                            if (isEditing) editingId = null
                            scope.launch { PlayerPlatform.host.deleteUserBestPart(song, part.id) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.W600,
            fontFeatureSettings = "tnum",
        ),
        color = Color.White.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
    )
}

@Composable
private fun AutoBestPartCard(
    auto: AutoBestPart,
    onJump: () -> Unit,
    onCopyToMine: () -> Unit,
) {
    val sourceLabel = stringResource(
        when (auto.source) {
            AutoBestPartSource.HEATMAP -> Res.string.best_part_source_heatmap
            AutoBestPartSource.LYRICS -> Res.string.best_part_source_lyrics
        },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceTint)
            .border(1.dp, HairlineColor, CardShape)
            .clickable(role = Role.Button, onClick = onJump)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(InnerShape)
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = BitChordIcons.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.best_part_auto_title),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W500),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${BestPartMath.formatTimestampMs(auto.startMs)} · $sourceLabel",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.56f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val copyDesc = stringResource(Res.string.best_part_save_copy)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(InnerShape)
                .background(Color.White.copy(alpha = 0.08f))
                .clickable(role = Role.Button, onClick = onCopyToMine)
                .semantics { contentDescription = copyDesc },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkAdd,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(17.dp),
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(InnerShape)
                .background(Color.White.copy(alpha = 0.12f))
                .clickable(role = Role.Button, onClick = onJump),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = stringResource(Res.string.best_part_description),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun UserBestPartCard(
    song: Song,
    part: UserBestPart,
    defaultTitle: String,
    durationMs: Long,
    currentPositionMs: () -> Long,
    nearAuto: Boolean,
    isLooping: Boolean,
    isEditing: Boolean,
    accent: Color,
    onAccent: Color,
    onJump: () -> Unit,
    onToggleLoop: () -> Unit,
    onQuickSetEnd: () -> Unit,
    onToggleEdit: () -> Unit,
    onSaveEdit: (UserBestPart) -> Unit,
    onDelete: () -> Unit,
) {
    val haptics = rememberHaptics()
    val borderColor = if (isLooping || isEditing) accent.copy(alpha = 0.55f) else HairlineColor
    val displayTitle = part.label ?: defaultTitle
    val rangeLabel = part.formatRange()

    val livePos by remember(part.startMs) {
        derivedStateOf { (currentPositionMs() / 1_000L) * 1_000L }
    }
    val canQuickSetEnd = !isEditing && !part.hasRange && livePos >= part.startMs + BestPartMath.MIN_SECTION_SPAN_MS

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(SurfaceTint)
            .border(1.dp, borderColor, CardShape)
            .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onJump)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(InnerShape)
                    .background(if (isLooping) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmarks,
                    contentDescription = null,
                    tint = if (isLooping) accent else Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(17.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.W500),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val details = buildList {
                    add(rangeLabel)
                    if (isLooping) add(stringResource(Res.string.best_part_looping))
                    else if (nearAuto) add(stringResource(Res.string.best_part_same_section))
                }.joinToString(" · ")
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isLooping) accent else Color.White.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (canQuickSetEnd) {
                Box(
                    modifier = Modifier
                        .clip(InnerShape)
                        .background(Color.White.copy(alpha = 0.09f))
                        .clickable(role = Role.Button, onClick = onQuickSetEnd)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.best_part_set_end_here),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
            if (part.hasRange) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(InnerShape)
                        .background(if (isLooping) accent else Color.White.copy(alpha = 0.08f))
                        .clickable(role = Role.Button, onClick = onToggleLoop)
                        .semantics {
                            contentDescription = if (isLooping) "Stop loop" else "Loop section"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = BitChordIcons.Repeat,
                        contentDescription = null,
                        tint = if (isLooping) onAccent else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(InnerShape)
                    .background(if (isEditing) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                    .clickable(role = Role.Button, onClick = onToggleEdit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                    contentDescription = stringResource(Res.string.best_part_edit),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        AnimatedVisibility(visible = isEditing) {
            UserBestPartEditor(
                songKey = song.videoId,
                part = part,
                durationMs = durationMs,
                currentPositionMs = currentPositionMs,
                isLooping = isLooping,
                accent = accent,
                onAccent = onAccent,
                haptics = haptics,
                onCommit = onSaveEdit,
                onToggleLoop = onToggleLoop,
                onDelete = onDelete,
                onDone = onToggleEdit,
            )
        }
    }
}

@Composable
private fun UserBestPartEditor(
    songKey: String,
    part: UserBestPart,
    durationMs: Long,
    currentPositionMs: () -> Long,
    isLooping: Boolean,
    accent: Color,
    onAccent: Color,
    haptics: com.music.bitchord.ui.haptics.Haptics,
    onCommit: (UserBestPart) -> Unit,
    onToggleLoop: () -> Unit,
    onDelete: () -> Unit,
    onDone: () -> Unit,
) {
    var labelText by remember(songKey, part.id) { mutableStateOf(part.label.orEmpty()) }
    var draftStart by remember(songKey, part.id) { mutableLongStateOf(part.startMs) }
    var draftEnd by remember(songKey, part.id) { mutableStateOf(part.endMs) }

    LaunchedEffect(part.startMs, part.endMs, part.label) {
        draftStart = part.startMs
        draftEnd = part.endMs
        labelText = part.label.orEmpty()
    }

    val validDuration = durationMs.takeIf { it > 0L }

    fun pushUpdate(newStart: Long = draftStart, newEnd: Long? = draftEnd, newLabel: String = labelText) {
        val (clampedStart, clampedEnd) = BestPartMath.sanitizeBounds(newStart, newEnd, validDuration)
        draftStart = clampedStart
        draftEnd = clampedEnd
        labelText = newLabel
        onCommit(
            part.copy(
                startMs = clampedStart,
                endMs = clampedEnd,
                label = BestPartMath.normalizeLabel(newLabel),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(HairlineColor),
        )
        // Label field + quick tags so listeners rarely even need the soft keyboard.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(InnerShape)
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (labelText.isEmpty()) {
                Text(
                    text = stringResource(Res.string.best_part_label_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.42f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = labelText,
                onValueChange = { raw ->
                    val next = raw.take(48)
                    pushUpdate(newLabel = next)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QuickLabels.forEach { preset ->
                val selected = labelText.equals(preset, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                        .clickable(role = Role.Button) {
                            haptics.play(Haptic.Select)
                            pushUpdate(newLabel = if (selected) "" else preset)
                        }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                        color = if (selected) onAccent else Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                    )
                }
            }
        }

        TimestampAdjustBlock(
            title = stringResource(Res.string.best_part_start_label),
            timeMs = draftStart,
            minMs = 0L,
            maxMs = validDuration?.let { (it - BestPartMath.SEEK_END_GUARD_MS).coerceAtLeast(0L) },
            onNudge = { delta ->
                haptics.play(Haptic.Select)
                pushUpdate(newStart = BestPartMath.nudgeMs(draftStart, delta, validDuration))
            },
            onSetHere = {
                haptics.play(Haptic.Select)
                pushUpdate(newStart = currentPositionMs())
            },
            onScrubFraction = if (validDuration != null) {
                { fraction -> pushUpdate(newStart = (fraction * validDuration).toLong()) }
            } else null,
        )

        val currentEnd = draftEnd
        if (currentEnd == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(InnerShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(role = Role.Button) {
                            haptics.play(Haptic.Select)
                            val nowPos = currentPositionMs()
                            val defaultEnd = when {
                                nowPos >= draftStart + BestPartMath.MIN_SECTION_SPAN_MS -> nowPos
                                validDuration != null -> minOf(validDuration, draftStart + DEFAULT_SECTION_SPAN_MS)
                                else -> draftStart + DEFAULT_SECTION_SPAN_MS
                            }
                            pushUpdate(newEnd = defaultEnd)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.best_part_add_end),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.W500),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        } else {
            val minEnd = draftStart + BestPartMath.MIN_SECTION_SPAN_MS
            TimestampAdjustBlock(
                title = stringResource(Res.string.best_part_end_label),
                timeMs = currentEnd,
                minMs = minEnd,
                maxMs = validDuration,
                onNudge = { delta ->
                    haptics.play(Haptic.Select)
                    val target = (currentEnd + delta).coerceAtLeast(minEnd)
                    pushUpdate(newEnd = target)
                },
                onSetHere = {
                    haptics.play(Haptic.Select)
                    val target = currentPositionMs()
                    if (target >= minEnd) {
                        pushUpdate(newEnd = target)
                    } else if (target >= 0L) {
                        // Flip if listener set end earlier than previous start.
                        pushUpdate(newStart = target, newEnd = draftStart.coerceAtLeast(target + BestPartMath.MIN_SECTION_SPAN_MS))
                    }
                },
                onScrubFraction = if (validDuration != null && validDuration > minEnd) {
                    { fraction ->
                        val target = (minEnd + fraction * (validDuration - minEnd)).toLong()
                        pushUpdate(newEnd = target)
                    }
                } else null,
                trailingClear = {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable(role = Role.Button) {
                                haptics.play(Haptic.Tap)
                                pushUpdate(newEnd = null)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.best_part_clear_end),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                },
            )
        }

        // Bottom row: remove on left, loop + done on right.
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(InnerShape)
                    .background(Color(0xFFE5534B).copy(alpha = 0.16f))
                    .clickable(role = Role.Button, onClick = onDelete)
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = Color(0xFFFF837D),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(Res.string.best_part_remove),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                    color = Color(0xFFFF837D),
                )
            }
            Spacer(Modifier.weight(1f))
            if (draftEnd != null) {
                Row(
                    modifier = Modifier
                        .clip(InnerShape)
                        .background(if (isLooping) accent else Color.White.copy(alpha = 0.10f))
                        .clickable(role = Role.Button, onClick = onToggleLoop)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = BitChordIcons.Repeat,
                        contentDescription = null,
                        tint = if (isLooping) onAccent else Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(if (isLooping) Res.string.best_part_looping else Res.string.best_part_loop),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W600),
                        color = if (isLooping) onAccent else Color.White,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(InnerShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(role = Role.Button, onClick = onDone)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.best_part_done),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W600),
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun TimestampAdjustBlock(
    title: String,
    timeMs: Long,
    minMs: Long,
    maxMs: Long?,
    onNudge: (Long) -> Unit,
    onSetHere: () -> Unit,
    onScrubFraction: ((Float) -> Unit)?,
    trailingClear: (@Composable () -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.W500),
                color = Color.White.copy(alpha = 0.65f),
            )
            Text(
                text = BestPartMath.formatTimestampMs(timeMs),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.W600,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
            )
            Spacer(Modifier.weight(1f))
            trailingClear?.invoke()
            NudgeChip(label = "-1s") { onNudge(-1_000L) }
            NudgeChip(label = "-.5") { onNudge(-500L) }
            NudgeChip(label = stringResource(Res.string.best_part_set_here)) { onSetHere() }
            NudgeChip(label = "+.5") { onNudge(500L) }
            NudgeChip(label = "+1s") { onNudge(1_000L) }
        }
        if (onScrubFraction != null && maxMs != null && maxMs > minMs) {
            val fraction = ((timeMs - minMs).toFloat() / (maxMs - minMs).toFloat()).coerceIn(0f, 1f)
            ThinSlider(
                value = fraction,
                onValueChange = onScrubFraction,
                idleHeight = 5.dp,
                activeHeight = 9.dp,
                activeColor = Color.White.copy(alpha = 0.88f),
                inactiveColor = Color.White.copy(alpha = 0.22f),
            )
        }
    }
}

@Composable
private fun NudgeChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.W500,
                fontFeatureSettings = "tnum",
            ),
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1,
        )
    }
}

private const val DEFAULT_SECTION_SPAN_MS = 20_000L
