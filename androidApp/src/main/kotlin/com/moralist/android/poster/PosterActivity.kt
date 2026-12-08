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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moralist.android.ui.theme.MoralistTheme
import com.moralist.shared.generated.resources.Res
import com.moralist.shared.generated.resources.poster_photo_cutout
import com.moralist.shared.generated.resources.poster_photo_cutout_remove
import com.moralist.shared.generated.resources.poster_enhance
import com.moralist.shared.generated.resources.poster_working
import com.moralist.shared.generated.resources.poster_msg_cutout_failed
import com.moralist.shared.generated.resources.poster_msg_enhance_failed
import com.moralist.shared.generated.resources.poster_tab_export
import com.moralist.shared.generated.resources.poster_out_picture
import com.moralist.shared.generated.resources.poster_out_motion
import com.moralist.shared.generated.resources.poster_out_video
import com.moralist.shared.generated.resources.poster_length
import com.moralist.shared.generated.resources.poster_seconds
import com.moralist.shared.generated.resources.poster_saved_video
import com.moralist.shared.generated.resources.poster_saved_motion
import com.moralist.shared.generated.resources.poster_export_failed
import com.moralist.shared.generated.resources.poster_making
import com.moralist.shared.generated.resources.poster_arr_collage
import com.moralist.shared.generated.resources.poster_arr_column
import com.moralist.shared.generated.resources.poster_arr_one_large
import com.moralist.shared.generated.resources.poster_arr_orbit
import com.moralist.shared.generated.resources.poster_arr_row
import com.moralist.shared.generated.resources.poster_arr_stack
import com.moralist.shared.generated.resources.poster_arrangement
import com.moralist.shared.generated.resources.poster_background
import com.moralist.shared.generated.resources.poster_bg_blurred
import com.moralist.shared.generated.resources.poster_bg_gradient
import com.moralist.shared.generated.resources.poster_bg_original
import com.moralist.shared.generated.resources.poster_bg_plain
import com.moralist.shared.generated.resources.poster_card_corner
import com.moralist.shared.generated.resources.poster_card_opacity
import com.moralist.shared.generated.resources.poster_card_shadow
import com.moralist.shared.generated.resources.poster_card_shift
import com.moralist.shared.generated.resources.poster_card_size
import com.moralist.shared.generated.resources.poster_close
import com.moralist.shared.generated.resources.poster_fmt_portrait
import com.moralist.shared.generated.resources.poster_fmt_square
import com.moralist.shared.generated.resources.poster_fmt_story
import com.moralist.shared.generated.resources.poster_fmt_wide
import com.moralist.shared.generated.resources.poster_format
import com.moralist.shared.generated.resources.poster_glass
import com.moralist.shared.generated.resources.poster_glass_clear
import com.moralist.shared.generated.resources.poster_glass_dark
import com.moralist.shared.generated.resources.poster_glass_milk
import com.moralist.shared.generated.resources.poster_glass_smoked
import com.moralist.shared.generated.resources.poster_glow
import com.moralist.shared.generated.resources.poster_grade
import com.moralist.shared.generated.resources.poster_grade_cool
import com.moralist.shared.generated.resources.poster_grade_film
import com.moralist.shared.generated.resources.poster_grade_original
import com.moralist.shared.generated.resources.poster_grade_warm
import com.moralist.shared.generated.resources.poster_limit
import com.moralist.shared.generated.resources.poster_permission_denied
import com.moralist.shared.generated.resources.poster_photo_choose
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
import com.moralist.shared.generated.resources.poster_share
import com.moralist.shared.generated.resources.poster_song_remove
import com.moralist.shared.generated.resources.poster_songs_add
import com.moralist.shared.generated.resources.poster_songs_add_hint
import com.moralist.shared.generated.resources.poster_songs_empty
import com.moralist.shared.generated.resources.poster_tab_layout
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
import com.moralist.shared.ui.icons.MoralistIcons
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.io.File
import kotlin.math.min

class PosterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MoralistTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    PosterScreen(
                        onBack = { finish() },
                        onClose = {
                            PosterDraft.songs.clear()
                            finish()
                        },
                    )
                }
            }
        }
    }
}

private enum class PosterTab { SONGS, PHOTO, LAYOUT, STYLE, TEXT, EXPORT }

private enum class PosterOutput { PICTURE, MOTION, VIDEO }

private val textPalette =
    listOf(
        Color.White.toArgb(),
        Color.Black.toArgb(),
        Color(0xFFFFE082).toArgb(),
        Color(0xFFF48FB1).toArgb(),
        Color(0xFF80DEEA).toArgb(),
        Color(0xFFA5D6A7).toArgb(),
    )

@Composable
private fun PosterScreen(
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { PosterState().also { it.songs.addAll(PosterDraft.songs) } }
    var tab by remember { mutableStateOf(PosterTab.SONGS) }
    var busy by remember { mutableStateOf(false) }
    var aiProgress by remember { mutableIntStateOf(-1) }
    var exportProgress by remember { mutableIntStateOf(-1) }
    var output by remember { mutableStateOf(PosterOutput.PICTURE) }
    var seconds by remember { mutableIntStateOf(6) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val savedText = stringResource(Res.string.poster_saved)
    val saveFailedText = stringResource(Res.string.poster_save_failed)
    val permissionText = stringResource(Res.string.poster_permission_denied)
    val photoErrorText = stringResource(Res.string.poster_photo_unreadable)
    val shareTitle = stringResource(Res.string.poster_share)
    val addHintText = stringResource(Res.string.poster_songs_add_hint)
    val cutoutFailedText = stringResource(Res.string.poster_msg_cutout_failed)
    val enhanceFailedText = stringResource(Res.string.poster_msg_enhance_failed)
    val exportFailedText = stringResource(Res.string.poster_export_failed)
    val savedVideoText = stringResource(Res.string.poster_saved_video)
    val savedMotionText = stringResource(Res.string.poster_saved_motion)

    val songKey = state.songs.map { it.id }
    LaunchedEffect(songKey) {
        state.songs.forEach { song ->
            val url = song.thumbnail
            if (url != null && state.covers[song.id] == null) {
                PosterExport.loadCover(url)?.let { state.covers[song.id] = it }
            }
        }
    }

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val bitmap = PosterExport.loadPhoto(context, uri)
                    if (bitmap == null) {
                        Toast.makeText(context, photoErrorText, Toast.LENGTH_SHORT).show()
                    } else {
                        state.photoUri = uri
                        state.photo = bitmap
                        state.cutout = null
                        state.cutoutOn = false
                    }
                }
            }
        }

    fun save() {
        scope.launch {
            busy = true
            val ok = PosterExport.saveToGallery(context, PosterExport.render(state))
            Toast.makeText(context, if (ok) savedText else saveFailedText, Toast.LENGTH_SHORT).show()
            busy = false
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) pendingAction?.invoke() else Toast.makeText(context, permissionText, Toast.LENGTH_SHORT).show()
            pendingAction = null
        }

    fun withStoragePermission(action: () -> Unit) {
        val needsPermission =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingAction = action
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    fun requestSave() = withStoragePermission { save() }

    fun runCutout() {
        if (state.cutout != null) {
            state.cutoutOn = !state.cutoutOn
            return
        }
        val photo = state.photo ?: return
        scope.launch {
            aiProgress = 0
            val result = PosterAi.cutout(context, photo) { aiProgress = it }
            aiProgress = -1
            if (result == null) {
                Toast.makeText(context, cutoutFailedText, Toast.LENGTH_LONG).show()
            } else {
                state.cutout = result
                state.cutoutOn = true
            }
        }
    }

    fun runEnhance() {
        val photo = state.photo ?: return
        scope.launch {
            aiProgress = 0
            val result = PosterAi.enhance(context, photo) { aiProgress = it }
            aiProgress = -1
            if (result == null) {
                Toast.makeText(context, enhanceFailedText, Toast.LENGTH_LONG).show()
            } else {
                state.photo = result
                state.cutout = null
                state.cutoutOn = false
            }
        }
    }

    fun runExport(share: Boolean) {
        scope.launch {
            exportProgress = 0
            busy = true
            when (output) {
                PosterOutput.PICTURE -> {
                    val bitmap = PosterExport.render(state)
                    if (share) {
                        if (!PosterExport.share(context, bitmap, shareTitle)) Toast.makeText(context, exportFailedText, Toast.LENGTH_SHORT).show()
                    } else {
                        val ok = PosterExport.saveToGallery(context, bitmap)
                        Toast.makeText(context, if (ok) savedText else saveFailedText, Toast.LENGTH_SHORT).show()
                    }
                }
                PosterOutput.MOTION -> {
                    val ok = PosterVideo.makeMotionPhoto(context, state) { exportProgress = it }
                    Toast.makeText(context, if (ok) savedMotionText else exportFailedText, Toast.LENGTH_SHORT).show()
                }
                PosterOutput.VIDEO -> {
                    val file: File? = PosterVideo.makeVideo(context, state, seconds) { exportProgress = it }
                    if (file == null) {
                        Toast.makeText(context, exportFailedText, Toast.LENGTH_SHORT).show()
                    } else if (share) {
                        PosterVideo.shareVideo(context, file, shareTitle)
                    } else {
                        val ok = PosterVideo.saveVideo(context, file)
                        Toast.makeText(context, if (ok) savedVideoText else saveFailedText, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            exportProgress = -1
            busy = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(MoralistIcons.Outlined.Close, contentDescription = stringResource(Res.string.poster_close))
            }
            Text(
                text = stringResource(Res.string.poster_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                enabled = !busy && state.songs.isNotEmpty(),
                onClick = {
                    scope.launch {
                        busy = true
                        val ok = PosterExport.share(context, PosterExport.render(state), shareTitle)
                        if (!ok) Toast.makeText(context, saveFailedText, Toast.LENGTH_SHORT).show()
                        busy = false
                    }
                },
            ) {
                Icon(MoralistIcons.Outlined.Share, contentDescription = stringResource(Res.string.poster_share))
            }
            IconButton(enabled = !busy && state.songs.isNotEmpty(), onClick = ::requestSave) {
                Icon(MoralistIcons.Outlined.Download, contentDescription = stringResource(Res.string.poster_save))
            }
        }

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val ratio = state.format.ratioW.toFloat() / state.format.ratioH
            val previewWidth = min(maxWidth.value, maxHeight.value * ratio).dp
            Canvas(modifier = Modifier.size(previewWidth, previewWidth / ratio).clip(MaterialTheme.shapes.medium)) {
                val scale = size.width / POSTER_WIDTH
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    native.scale(scale, scale)
                    PosterRenderer.draw(native, POSTER_WIDTH, state.posterHeight, state)
                    native.restore()
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PosterTab.entries.forEach { item ->
                FilterChip(
                    selected = tab == item,
                    onClick = { tab = item },
                    label = {
                        Text(
                            when (item) {
                                PosterTab.SONGS -> stringResource(Res.string.poster_tab_songs)
                                PosterTab.PHOTO -> stringResource(Res.string.poster_tab_photo)
                                PosterTab.LAYOUT -> stringResource(Res.string.poster_tab_layout)
                                PosterTab.STYLE -> stringResource(Res.string.poster_tab_style)
                                PosterTab.TEXT -> stringResource(Res.string.poster_tab_text)
                                PosterTab.EXPORT -> stringResource(Res.string.poster_tab_export)
                            },
                        )
                    },
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (tab) {
                PosterTab.SONGS ->
                    SongsPanel(
                        state = state,
                        onAddMore = {
                            Toast.makeText(context, addHintText, Toast.LENGTH_LONG).show()
                            onBack()
                        },
                    )
                PosterTab.PHOTO ->
                    PhotoPanel(
                        state = state,
                        aiProgress = aiProgress,
                        onPick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onCutout = ::runCutout,
                        onEnhance = ::runEnhance,
                    )
                PosterTab.LAYOUT -> LayoutPanel(state)
                PosterTab.STYLE -> StylePanel(state)
                PosterTab.TEXT -> TextPanel(state)
                PosterTab.EXPORT ->
                    ExportPanel(
                        output = output,
                        onOutput = { output = it },
                        seconds = seconds,
                        onSeconds = { seconds = it },
                        progress = exportProgress,
                        busy = busy || state.songs.isEmpty(),
                        onSave = {
                            if (output == PosterOutput.PICTURE) {
                                requestSave()
                            } else {
                                withStoragePermission { runExport(false) }
                            }
                        },
                        onShare = { runExport(true) },
                    )
            }
        }
    }
}

@Composable
private fun SongsPanel(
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
private fun PhotoPanel(
    state: PosterState,
    aiProgress: Int,
    onPick: () -> Unit,
    onCutout: () -> Unit,
    onEnhance: () -> Unit,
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
        OutlinedButton(enabled = aiProgress < 0, onClick = onEnhance) { Text(stringResource(Res.string.poster_enhance)) }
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
private fun LayoutPanel(state: PosterState) {
    SectionLabel(stringResource(Res.string.poster_format))
    ChoiceRow(PosterFormat.entries, state.format, { state.format = it }) {
        when (it) {
            PosterFormat.SQUARE -> stringResource(Res.string.poster_fmt_square)
            PosterFormat.PORTRAIT -> stringResource(Res.string.poster_fmt_portrait)
            PosterFormat.STORY -> stringResource(Res.string.poster_fmt_story)
            PosterFormat.WIDE -> stringResource(Res.string.poster_fmt_wide)
        }
    }
    SectionLabel(stringResource(Res.string.poster_arrangement))
    ChoiceRow(PosterArrangement.entries, state.arrangement, { state.arrangement = it }) {
        when (it) {
            PosterArrangement.COLUMN -> stringResource(Res.string.poster_arr_column)
            PosterArrangement.ROW -> stringResource(Res.string.poster_arr_row)
            PosterArrangement.ONE_LARGE -> stringResource(Res.string.poster_arr_one_large)
            PosterArrangement.STACK -> stringResource(Res.string.poster_arr_stack)
            PosterArrangement.ORBIT -> stringResource(Res.string.poster_arr_orbit)
            PosterArrangement.COLLAGE -> stringResource(Res.string.poster_arr_collage)
        }
    }
    LabeledSlider(stringResource(Res.string.poster_card_size), state.cardSize, 0.6f..1.4f) { state.cardSize = it }
    LabeledSlider(stringResource(Res.string.poster_card_shift), state.cardShiftY, -0.4f..0.2f) { state.cardShiftY = it }
}

@Composable
private fun StylePanel(state: PosterState) {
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
private fun TextPanel(state: PosterState) {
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
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun <T> ChoiceRow(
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
private fun LabeledSlider(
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
private fun ExportPanel(
    output: PosterOutput,
    onOutput: (PosterOutput) -> Unit,
    seconds: Int,
    onSeconds: (Int) -> Unit,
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
