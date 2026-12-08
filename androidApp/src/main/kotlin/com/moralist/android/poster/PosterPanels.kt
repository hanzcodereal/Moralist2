package com.moralist.android.poster

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moralist.android.ui.theme.MoralistTheme
import com.moralist.shared.db.MusicDatabase
import com.moralist.shared.generated.resources.Res
import com.moralist.shared.generated.resources.poster_background
import com.moralist.shared.generated.resources.poster_bg_blurred
import com.moralist.shared.generated.resources.poster_bg_gradient
import com.moralist.shared.generated.resources.poster_bg_original
import com.moralist.shared.generated.resources.poster_bg_plain
import com.moralist.shared.generated.resources.poster_card_controls
import com.moralist.shared.generated.resources.poster_card_corner
import com.moralist.shared.generated.resources.poster_card_hint
import com.moralist.shared.generated.resources.poster_card_icon_pause
import com.moralist.shared.generated.resources.poster_card_icon_play
import com.moralist.shared.generated.resources.poster_card_opacity
import com.moralist.shared.generated.resources.poster_card_progress
import com.moralist.shared.generated.resources.poster_card_reset
import com.moralist.shared.generated.resources.poster_card_scale
import com.moralist.shared.generated.resources.poster_card_shadow
import com.moralist.shared.generated.resources.poster_card_tilt
import com.moralist.shared.generated.resources.poster_card_tilt_x
import com.moralist.shared.generated.resources.poster_card_tilt_y
import com.moralist.shared.generated.resources.poster_card_volume
import com.moralist.shared.generated.resources.poster_card_watermark
import com.moralist.shared.generated.resources.poster_card_x
import com.moralist.shared.generated.resources.poster_card_y
import com.moralist.shared.generated.resources.poster_close
import com.moralist.shared.generated.resources.poster_done
import com.moralist.shared.generated.resources.poster_enhance
import com.moralist.shared.generated.resources.poster_export_failed
import com.moralist.shared.generated.resources.poster_fmt_portrait
import com.moralist.shared.generated.resources.poster_fmt_square
import com.moralist.shared.generated.resources.poster_fmt_story
import com.moralist.shared.generated.resources.poster_fmt_wide
import com.moralist.shared.generated.resources.poster_format
import com.moralist.shared.generated.resources.poster_glass
import com.moralist.shared.generated.resources.poster_glass_clear
import com.moralist.shared.generated.resources.poster_hd
import com.moralist.shared.generated.resources.poster_hd_hint
import com.moralist.shared.generated.resources.poster_glass_dark
import com.moralist.shared.generated.resources.poster_glass_liquid
import com.moralist.shared.generated.resources.poster_glass_milk
import com.moralist.shared.generated.resources.poster_glass_smoked
import com.moralist.shared.generated.resources.poster_glow
import com.moralist.shared.generated.resources.poster_grade
import com.moralist.shared.generated.resources.poster_grade_cool
import com.moralist.shared.generated.resources.poster_grade_film
import com.moralist.shared.generated.resources.poster_grade_original
import com.moralist.shared.generated.resources.poster_grade_warm
import com.moralist.shared.generated.resources.poster_length
import com.moralist.shared.generated.resources.poster_limit
import com.moralist.shared.generated.resources.poster_making
import com.moralist.shared.generated.resources.poster_msg_cutout_failed
import com.moralist.shared.generated.resources.poster_msg_enhance_failed
import com.moralist.shared.generated.resources.poster_out_motion
import com.moralist.shared.generated.resources.poster_out_picture
import com.moralist.shared.generated.resources.poster_out_video
import com.moralist.shared.generated.resources.poster_permission_denied
import com.moralist.shared.generated.resources.poster_photo_choose
import com.moralist.shared.generated.resources.poster_photo_cutout
import com.moralist.shared.generated.resources.poster_photo_cutout_remove
import com.moralist.shared.generated.resources.poster_photo_dim
import com.moralist.shared.generated.resources.poster_photo_fill
import com.moralist.shared.generated.resources.poster_photo_fit
import com.moralist.shared.generated.resources.poster_photo_mirror
import com.moralist.shared.generated.resources.poster_photo_remove
import com.moralist.shared.generated.resources.poster_photo_replace
import com.moralist.shared.generated.resources.poster_photo_shift_x
import com.moralist.shared.generated.resources.poster_photo_shift_y
import com.moralist.shared.generated.resources.poster_photo_size
import com.moralist.shared.generated.resources.poster_photo_unreadable
import com.moralist.shared.generated.resources.poster_save
import com.moralist.shared.generated.resources.poster_save_failed
import com.moralist.shared.generated.resources.poster_saved
import com.moralist.shared.generated.resources.poster_saved_motion
import com.moralist.shared.generated.resources.poster_saved_video
import com.moralist.shared.generated.resources.poster_search
import com.moralist.shared.generated.resources.poster_searching
import com.moralist.shared.generated.resources.poster_seconds
import com.moralist.shared.generated.resources.poster_share
import com.moralist.shared.generated.resources.poster_song_remove
import com.moralist.shared.generated.resources.poster_songs_add
import com.moralist.shared.generated.resources.poster_songs_empty
import com.moralist.shared.generated.resources.poster_songs_none
import com.moralist.shared.generated.resources.poster_tab_cards
import com.moralist.shared.generated.resources.poster_tab_export
import com.moralist.shared.generated.resources.poster_tab_photo
import com.moralist.shared.generated.resources.poster_tab_songs
import com.moralist.shared.generated.resources.poster_tab_style
import com.moralist.shared.generated.resources.poster_tab_text
import com.moralist.shared.generated.resources.poster_text_add
import com.moralist.shared.generated.resources.poster_text_bold
import com.moralist.shared.generated.resources.poster_text_clean
import com.moralist.shared.generated.resources.poster_text_delete
import com.moralist.shared.generated.resources.poster_text_limit
import com.moralist.shared.generated.resources.poster_text_outline
import com.moralist.shared.generated.resources.poster_text_placeholder
import com.moralist.shared.generated.resources.poster_text_serif
import com.moralist.shared.generated.resources.poster_text_size
import com.moralist.shared.generated.resources.poster_text_x
import com.moralist.shared.generated.resources.poster_text_y
import com.moralist.shared.generated.resources.poster_title
import com.moralist.shared.generated.resources.poster_vignette
import com.moralist.shared.generated.resources.poster_watermark
import com.moralist.shared.generated.resources.poster_watermark_size
import com.moralist.shared.generated.resources.poster_watermark_y
import com.moralist.shared.generated.resources.poster_working
import com.moralist.shared.model.SongItem
import com.moralist.shared.state.GlobalYouTubeRepository
import com.moralist.shared.ui.icons.MoralistIcons
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun SongsPanel(
    state: PosterState,
    onAddMore: () -> Unit,
) {
    if (state.songs.isEmpty()) {
        Text(stringResource(Res.string.poster_songs_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    state.songs.toList().forEach { song ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    song.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    state.songs.removeAll { it.id == song.id }
                    PosterDraft.songs.removeAll { it.id == song.id }
                },
            ) {
                Icon(MoralistIcons.Outlined.Delete, contentDescription = stringResource(Res.string.poster_song_remove))
            }
        }
    }
    if (state.songs.size < POSTER_MAX_SONGS) {
        OutlinedButton(onClick = onAddMore) { Text(stringResource(Res.string.poster_songs_add)) }
    } else {
        Text(stringResource(Res.string.poster_limit), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun PhotoPanel(
    state: PosterState,
    aiProgress: Int,
    onPick: () -> Unit,
    onCutout: () -> Unit,
) {
    val hasPhoto = state.photo != null
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onPick) {
            Text(stringResource(if (hasPhoto) Res.string.poster_photo_replace else Res.string.poster_photo_choose))
        }
        if (hasPhoto) {
            OutlinedButton(
                onClick = {
                    state.photo = null
                    state.photoUri = null
                    state.cutout = null
                    state.cutoutOn = false
                },
            ) { Text(stringResource(Res.string.poster_photo_remove)) }
        }
    }
    if (!hasPhoto) return
    if (aiProgress >= 0) {
        Text(stringResource(Res.string.poster_working, aiProgress), style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(progress = { aiProgress / 100f }, modifier = Modifier.fillMaxWidth())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(enabled = aiProgress < 0, onClick = onCutout) {
            Text(stringResource(if (state.cutoutOn) Res.string.poster_photo_cutout_remove else Res.string.poster_photo_cutout))
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.photoFill,
            onClick = { state.photoFill = true },
            label = { Text(stringResource(Res.string.poster_photo_fill)) },
        )
        FilterChip(
            selected = !state.photoFill,
            onClick = { state.photoFill = false },
            label = { Text(stringResource(Res.string.poster_photo_fit)) },
        )
        FilterChip(
            selected = state.photoMirror,
            onClick = { state.photoMirror = !state.photoMirror },
            label = { Text(stringResource(Res.string.poster_photo_mirror)) },
        )
    }
    LabeledSlider(stringResource(Res.string.poster_photo_size), state.photoZoom, 0.5f..3f) { state.photoZoom = it }
    LabeledSlider(stringResource(Res.string.poster_photo_shift_x), state.photoShiftX, -0.5f..0.5f) { state.photoShiftX = it }
    LabeledSlider(stringResource(Res.string.poster_photo_shift_y), state.photoShiftY, -0.5f..0.5f) { state.photoShiftY = it }
    LabeledSlider(stringResource(Res.string.poster_photo_dim), state.photoDim, 0f..0.8f) { state.photoDim = it }
}

@Composable
internal fun StylePanel(state: PosterState) {
    SectionLabel(stringResource(Res.string.poster_format))
    ChoiceRow(PosterFormat.entries, state.format, { state.format = it }) {
        when (it) {
            PosterFormat.SQUARE -> stringResource(Res.string.poster_fmt_square)
            PosterFormat.PORTRAIT -> stringResource(Res.string.poster_fmt_portrait)
            PosterFormat.STORY -> stringResource(Res.string.poster_fmt_story)
            PosterFormat.WIDE -> stringResource(Res.string.poster_fmt_wide)
        }
    }
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        FilterChip(
            selected = state.watermarkOn,
            onClick = { state.watermarkOn = !state.watermarkOn },
            label = { Text(stringResource(Res.string.poster_watermark)) },
        )
    }
    if (state.watermarkOn) {
        LabeledSlider(stringResource(Res.string.poster_watermark_size), state.watermarkSize, 0.03f..0.1f) { state.watermarkSize = it }
        LabeledSlider(stringResource(Res.string.poster_watermark_y), state.watermarkY, 0.05f..0.97f) { state.watermarkY = it }
    }
    SectionLabel(stringResource(Res.string.poster_background))
    ChoiceRow(PosterBackground.entries, state.background, { state.background = it }) {
        when (it) {
            PosterBackground.BLURRED -> stringResource(Res.string.poster_bg_blurred)
            PosterBackground.GRADIENT -> stringResource(Res.string.poster_bg_gradient)
            PosterBackground.PLAIN -> stringResource(Res.string.poster_bg_plain)
            PosterBackground.ORIGINAL -> stringResource(Res.string.poster_bg_original)
        }
    }
    SectionLabel(stringResource(Res.string.poster_glass))
    ChoiceRow(PosterGlass.entries, state.glass, { state.glass = it }) {
        when (it) {
            PosterGlass.LIQUID -> stringResource(Res.string.poster_glass_liquid)
            PosterGlass.CLEAR -> stringResource(Res.string.poster_glass_clear)
            PosterGlass.MILK -> stringResource(Res.string.poster_glass_milk)
            PosterGlass.SMOKED -> stringResource(Res.string.poster_glass_smoked)
            PosterGlass.DARK -> stringResource(Res.string.poster_glass_dark)
        }
    }
    SectionLabel(stringResource(Res.string.poster_grade))
    ChoiceRow(PosterGrade.entries, state.grade, { state.grade = it }) {
        when (it) {
            PosterGrade.ORIGINAL -> stringResource(Res.string.poster_grade_original)
            PosterGrade.WARM -> stringResource(Res.string.poster_grade_warm)
            PosterGrade.COOL -> stringResource(Res.string.poster_grade_cool)
            PosterGrade.FILM -> stringResource(Res.string.poster_grade_film)
        }
    }
    LabeledSlider(stringResource(Res.string.poster_card_corner), state.cardCorner, 0f..1f) { state.cardCorner = it }
    LabeledSlider(stringResource(Res.string.poster_card_opacity), state.cardOpacity, 0.2f..1f) { state.cardOpacity = it }
    LabeledSlider(stringResource(Res.string.poster_card_shadow), state.cardShadow, 0f..1f) { state.cardShadow = it }
    LabeledSlider(stringResource(Res.string.poster_vignette), state.vignette, 0f..1f) { state.vignette = it }
    LabeledSlider(stringResource(Res.string.poster_glow), state.glow, 0f..1f) { state.glow = it }
}

@Composable
internal fun TextPanel(state: PosterState) {
    var selected by remember { mutableIntStateOf(0) }
    val limitText = stringResource(Res.string.poster_text_limit)
    val context = LocalContext.current
    val placeholder = stringResource(Res.string.poster_text_placeholder)
    Button(
        onClick = {
            if (state.texts.size >= POSTER_MAX_TEXTS) {
                Toast.makeText(context, limitText, Toast.LENGTH_SHORT).show()
            } else {
                state.texts.add(PosterText(text = placeholder, y = 0.12f + state.texts.size * 0.08f))
                selected = state.texts.lastIndex
            }
        },
    ) { Text(stringResource(Res.string.poster_text_add)) }
    if (state.texts.isEmpty()) return
    val index = selected.coerceIn(0, state.texts.lastIndex)
    val item = state.texts[index]
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.texts.forEachIndexed { i, entry ->
            FilterChip(
                selected = i == index,
                onClick = { selected = i },
                label = { Text(entry.text.ifBlank { "…" }.take(14)) },
            )
        }
    }
    OutlinedTextField(
        value = item.text,
        onValueChange = { item.text = it },
        modifier = Modifier.fillMaxWidth(),
    )
    ChoiceRow(PosterTextStyle.entries, item.style, { item.style = it }) {
        when (it) {
            PosterTextStyle.BOLD -> stringResource(Res.string.poster_text_bold)
            PosterTextStyle.CLEAN -> stringResource(Res.string.poster_text_clean)
            PosterTextStyle.SERIF -> stringResource(Res.string.poster_text_serif)
            PosterTextStyle.OUTLINE -> stringResource(Res.string.poster_text_outline)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        textPalette.forEach { argb ->
            Box(
                modifier =
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .clickable { item.color = argb },
            )
        }
    }
    LabeledSlider(stringResource(Res.string.poster_text_size), item.size, 0.03f..0.18f) { item.size = it }
    LabeledSlider(stringResource(Res.string.poster_text_x), item.x, 0f..1f) { item.x = it }
    LabeledSlider(stringResource(Res.string.poster_text_y), item.y, 0f..1f) { item.y = it }
    OutlinedButton(
        onClick = {
            state.texts.removeAt(index)
            selected = 0
        },
    ) { Text(stringResource(Res.string.poster_text_delete)) }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun <T> ChoiceRow(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(label(item)) },
            )
        }
    }
}

@Composable
internal fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
internal fun ExportPanel(
    output: PosterOutput,
    onOutput: (PosterOutput) -> Unit,
    seconds: Int,
    onSeconds: (Int) -> Unit,
    hd: Boolean,
    onHd: (Boolean) -> Unit,
    progress: Int,
    busy: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    ChoiceRow(PosterOutput.entries, output, onOutput) {
        when (it) {
            PosterOutput.PICTURE -> stringResource(Res.string.poster_out_picture)
            PosterOutput.MOTION -> stringResource(Res.string.poster_out_motion)
            PosterOutput.VIDEO -> stringResource(Res.string.poster_out_video)
        }
    }
    if (output == PosterOutput.VIDEO) {
        SectionLabel(stringResource(Res.string.poster_length))
        ChoiceRow(listOf(4, 6, 10), seconds, onSeconds) { stringResource(Res.string.poster_seconds, it) }
    }
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        FilterChip(
            selected = hd,
            onClick = { onHd(!hd) },
            label = { Text(stringResource(Res.string.poster_hd)) },
        )
    }
    if (hd) {
        Text(
            stringResource(Res.string.poster_hd_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (progress >= 0) {
        Text(stringResource(Res.string.poster_making, progress), style = MaterialTheme.typography.labelMedium)
        LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(enabled = !busy, onClick = onSave) { Text(stringResource(Res.string.poster_save)) }
        if (output != PosterOutput.MOTION) {
            OutlinedButton(enabled = !busy, onClick = onShare) { Text(stringResource(Res.string.poster_share)) }
        }
    }
}

@Composable
internal fun CardsPanel(
    state: PosterState,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    if (state.songs.isEmpty()) {
        Text(stringResource(Res.string.poster_songs_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val index = selected.coerceIn(0, state.songs.lastIndex)
    val card = state.cardFor(index)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.songs.forEachIndexed { i, song ->
            FilterChip(
                selected = i == index,
                onClick = { onSelect(i) },
                label = { Text("${i + 1}. ${song.title}".take(18)) },
            )
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = card.watermark,
            onClick = { card.watermark = !card.watermark },
            label = { Text(stringResource(Res.string.poster_card_watermark)) },
        )
        FilterChip(
            selected = state.watermarkOn,
            onClick = { state.watermarkOn = !state.watermarkOn },
            label = { Text(stringResource(Res.string.poster_watermark)) },
        )
        FilterChip(
            selected = card.controls,
            onClick = { card.controls = !card.controls },
            label = { Text(stringResource(Res.string.poster_card_controls)) },
        )
        if (card.controls) {
            FilterChip(
                selected = card.playing,
                onClick = { card.playing = true },
                label = { Text(stringResource(Res.string.poster_card_icon_pause)) },
            )
            FilterChip(
                selected = !card.playing,
                onClick = { card.playing = false },
                label = { Text(stringResource(Res.string.poster_card_icon_play)) },
            )
        }
    }
    Text(
        stringResource(Res.string.poster_card_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LabeledSlider(stringResource(Res.string.poster_card_x), card.x, -0.2f..1.2f) { card.x = it }
    LabeledSlider(stringResource(Res.string.poster_card_y), card.y, -0.2f..1.2f) { card.y = it }
    LabeledSlider(stringResource(Res.string.poster_card_scale), card.size, 0.12f..1.1f) { card.size = it }
    LabeledSlider(stringResource(Res.string.poster_card_tilt), card.rotation, -90f..90f) { card.rotation = it }
    LabeledSlider(stringResource(Res.string.poster_card_tilt_x), card.tiltX, -60f..60f) { card.tiltX = it }
    LabeledSlider(stringResource(Res.string.poster_card_tilt_y), card.tiltY, -60f..60f) { card.tiltY = it }
    if (card.controls) {
        LabeledSlider(stringResource(Res.string.poster_card_progress), card.progress, 0f..1f) { card.progress = it }
        LabeledSlider(stringResource(Res.string.poster_card_volume), card.volume, 0f..1f) { card.volume = it }
    }
    OutlinedButton(onClick = { card.copyFrom(state.defaultCard(index)) }) {
        Text(stringResource(Res.string.poster_card_reset))
    }
}

internal fun loadAppLogo(context: android.content.Context): android.graphics.Bitmap? =
    runCatching { context.assets.open("poster/logo.png").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull()

internal fun loadFont(
    context: android.content.Context,
    path: String,
): android.graphics.Typeface? = runCatching { android.graphics.Typeface.createFromAsset(context.assets, path) }.getOrNull()

internal fun loadAppName(context: android.content.Context): String =
    runCatching { context.applicationInfo.loadLabel(context.packageManager).toString() }.getOrDefault("")
