package com.moralist.android.poster

import com.moralist.shared.generated.resources.poster_enhance_title
import com.moralist.shared.generated.resources.poster_enhance_off
import com.moralist.shared.generated.resources.poster_enhance_on
import com.moralist.shared.generated.resources.poster_enhance_hint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moralist.shared.generated.resources.Res
import com.moralist.shared.generated.resources.poster_export_title
import com.moralist.shared.generated.resources.poster_fps
import com.moralist.shared.generated.resources.poster_info_picture
import com.moralist.shared.generated.resources.poster_info_video
import com.moralist.shared.generated.resources.poster_length
import com.moralist.shared.generated.resources.poster_making
import com.moralist.shared.generated.resources.poster_out_motion
import com.moralist.shared.generated.resources.poster_out_picture
import com.moralist.shared.generated.resources.poster_out_video
import com.moralist.shared.generated.resources.poster_quality
import com.moralist.shared.generated.resources.poster_save
import com.moralist.shared.generated.resources.poster_seconds
import com.moralist.shared.generated.resources.poster_share
import com.moralist.shared.generated.resources.poster_sound
import com.moralist.shared.generated.resources.poster_sound_none
import com.moralist.shared.generated.resources.poster_sound_song
import com.moralist.shared.generated.resources.poster_start_at
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max

private fun clock(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PosterExportSheet(
    state: PosterState,
    options: ExportOptions,
    progress: Int,
    busy: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isVideo = options.output == PosterOutput.VIDEO
    val song = state.songs.getOrNull(options.soundIndex)
    val knownDuration = song?.durationSec ?: 0
    val maxStart = max(0, (if (knownDuration > 0) knownDuration else 300) - options.seconds)
    LaunchedEffect(options.soundIndex, options.seconds, knownDuration) {
        if (options.startSec > maxStart) options.startSec = maxStart
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(Res.string.poster_export_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Segmented(PosterOutput.entries, options.output, { options.output = it }) {
                when (it) {
                    PosterOutput.VIDEO -> stringResource(Res.string.poster_out_video)
                    PosterOutput.MOTION -> stringResource(Res.string.poster_out_motion)
                    PosterOutput.PICTURE -> stringResource(Res.string.poster_out_picture)
                }
            }
            if (isVideo) {
                Label(stringResource(Res.string.poster_length))
                Segmented(listOf(8, 10, 12, 15), options.seconds, { options.seconds = it }) {
                    stringResource(Res.string.poster_seconds, it)
                }
                Label(stringResource(Res.string.poster_sound))
                Segmented(listOf(true, false), options.withSound, { options.withSound = it }) {
                    if (it) stringResource(Res.string.poster_sound_song) else stringResource(Res.string.poster_sound_none)
                }
                if (options.withSound && state.songs.isNotEmpty()) {
                    var menuOpen by remember { mutableStateOf(false) }
                    Box {
                        Surface(
                            onClick = { menuOpen = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Text(
                                text = (song?.title ?: "") + "  ▾",
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            state.songs.forEachIndexed { index, item ->
                                DropdownMenuItem(
                                    text = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        options.soundIndex = index
                                        menuOpen = false
                                    },
                                )
                            }
                        }
                    }
                    Label(stringResource(Res.string.poster_start_at))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(clock(options.startSec), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Slider(
                            value = options.startSec.toFloat().coerceIn(0f, max(1, maxStart).toFloat()),
                            onValueChange = { options.startSec = it.toInt() },
                            valueRange = 0f..max(1, maxStart).toFloat(),
                            enabled = maxStart > 0,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Label(stringResource(Res.string.poster_quality))
            Segmented(listOf(720, 1080), options.quality, { options.quality = it }) { "${it}p" }
            if (state.photo != null) {
                Label(stringResource(Res.string.poster_enhance_title))
                Segmented(listOf(false, true), options.enhance, { options.enhance = it }) {
                    if (it) stringResource(Res.string.poster_enhance_on) else stringResource(Res.string.poster_enhance_off)
                }
                if (options.enhance) {
                    Text(
                        stringResource(Res.string.poster_enhance_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (options.output != PosterOutput.PICTURE) {
                Label(stringResource(Res.string.poster_fps))
                Segmented(listOf(24, 30), options.fps, { options.fps = it }) { "$it" }
            }
            val infoText =
                if (options.output == PosterOutput.PICTURE) {
                    stringResource(Res.string.poster_info_picture, options.quality, options.pictureHeight(state))
                } else {
                    stringResource(
                        Res.string.poster_info_video,
                        options.quality,
                        options.videoHeight(state),
                        options.fps,
                        if (isVideo) options.seconds else 3,
                    )
                }
            Text(infoText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (progress >= 0) {
                Text(stringResource(Res.string.poster_making, progress), style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(enabled = !busy && state.songs.isNotEmpty(), onClick = onSave) { Text(stringResource(Res.string.poster_save)) }
                if (options.output != PosterOutput.MOTION) {
                    OutlinedButton(enabled = !busy && state.songs.isNotEmpty(), onClick = onShare) {
                        Text(stringResource(Res.string.poster_share))
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> Segmented(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onSelect(item) }
                        .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(item),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}
