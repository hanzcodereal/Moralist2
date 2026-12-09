package com.moralist.android.poster

import com.moralist.shared.generated.resources.poster_msg_enhance_failed
import com.moralist.shared.generated.resources.poster_export_title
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
import androidx.compose.foundation.isSystemInDarkTheme
import com.moralist.shared.settings.Settings
import com.moralist.shared.ui.theme.resolveThemeSeedColor
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import com.moralist.shared.db.MusicDatabase
import com.moralist.shared.model.SongItem
import com.moralist.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import org.koin.compose.koinInject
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
import androidx.compose.runtime.key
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
import com.moralist.shared.generated.resources.Res
import com.moralist.shared.generated.resources.poster_photo_cutout
import com.moralist.shared.generated.resources.poster_photo_cutout_remove
import com.moralist.shared.generated.resources.poster_working
import com.moralist.shared.generated.resources.poster_msg_cutout_failed
import com.moralist.shared.generated.resources.poster_out_picture
import com.moralist.shared.generated.resources.poster_out_motion
import com.moralist.shared.generated.resources.poster_out_video
import com.moralist.shared.generated.resources.poster_length
import com.moralist.shared.generated.resources.poster_seconds
import com.moralist.shared.generated.resources.poster_saved_video
import com.moralist.shared.generated.resources.poster_saved_motion
import com.moralist.shared.generated.resources.poster_export_failed
import com.moralist.shared.generated.resources.poster_making
import com.moralist.shared.generated.resources.poster_tab_cards
import com.moralist.shared.generated.resources.poster_card_x
import com.moralist.shared.generated.resources.poster_card_y
import com.moralist.shared.generated.resources.poster_card_scale
import com.moralist.shared.generated.resources.poster_card_tilt
import com.moralist.shared.generated.resources.poster_card_controls
import com.moralist.shared.generated.resources.poster_card_icon_pause
import com.moralist.shared.generated.resources.poster_card_icon_play
import com.moralist.shared.generated.resources.poster_card_progress
import com.moralist.shared.generated.resources.poster_card_reset
import com.moralist.shared.generated.resources.poster_card_hint
import com.moralist.shared.generated.resources.poster_watermark_size
import com.moralist.shared.generated.resources.poster_watermark_y
import com.moralist.shared.generated.resources.poster_background
import com.moralist.shared.generated.resources.poster_bg_blurred
import com.moralist.shared.generated.resources.poster_bg_gradient
import com.moralist.shared.generated.resources.poster_bg_original
import com.moralist.shared.generated.resources.poster_bg_plain
import com.moralist.shared.generated.resources.poster_card_corner
import com.moralist.shared.generated.resources.poster_card_opacity
import com.moralist.shared.generated.resources.poster_card_shadow
import com.moralist.shared.generated.resources.poster_close
import com.moralist.shared.generated.resources.poster_fmt_portrait
import com.moralist.shared.generated.resources.poster_fmt_square
import com.moralist.shared.generated.resources.poster_fmt_story
import com.moralist.shared.generated.resources.poster_fmt_wide
import com.moralist.shared.generated.resources.poster_format
import com.moralist.shared.generated.resources.poster_glass
import com.moralist.shared.generated.resources.poster_audio_failed
import com.moralist.shared.generated.resources.poster_glass_clear
import com.moralist.shared.generated.resources.poster_glass_liquid
import com.moralist.shared.generated.resources.poster_card_tilt_x
import com.moralist.shared.generated.resources.poster_card_tilt_y
import com.moralist.shared.generated.resources.poster_card_volume
import com.moralist.shared.generated.resources.poster_searching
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
import com.moralist.shared.generated.resources.poster_done
import com.moralist.shared.generated.resources.poster_search
import com.moralist.shared.generated.resources.poster_songs_none
import com.moralist.shared.generated.resources.poster_songs_empty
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
import kotlin.math.max
import kotlin.math.min

class PosterActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Settings.shared.systemInDarkTheme = isSystemInDarkTheme()
            val darkTheme = Settings.shared.getCurrentThemeIsDark()
            val pureBlack = Settings.shared.isPureBlackTheme(darkTheme)
            val materialYouEnabled = Settings.shared.materialYouEnabled
            MoralistTheme(
                darkTheme = darkTheme,
                dynamicColor = materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                themeColor =
                    resolveThemeSeedColor(
                        materialYouEnabled = materialYouEnabled,
                        songArtworkColorsEnabled = false,
                        selectedThemeColor = Settings.shared.selectedThemeColor,
                        artworkSeedColor = null,
                    ),
                pureBlack = pureBlack,
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                ) {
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

internal enum class PosterTab { SONGS, CARDS, PHOTO, STYLE, TEXT }

internal val textPalette =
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
    val state =
        remember {
            PosterState().also {
                it.songs.addAll(PosterDraft.songs)
                it.logo = loadAppLogo(context)
                loadFont(context, "fonts/Inter-Regular.otf")?.let { font -> it.fontRegular = font }
                loadFont(context, "fonts/Inter-SemiBold.otf")?.let { font -> it.fontSemi = font }
                it.appName = loadAppName(context)
                it.syncCards()
            }
        }
    val options = remember { ExportOptions() }
    var selectedCard by remember { mutableIntStateOf(0) }
    var tab by remember { mutableStateOf(PosterTab.SONGS) }
    var busy by remember { mutableStateOf(false) }
    var aiProgress by remember { mutableIntStateOf(-1) }
    var exportProgress by remember { mutableIntStateOf(-1) }
    var sheetOpen by remember { mutableStateOf(false) }
    var pickerOpen by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val database: MusicDatabase = koinInject()

    val savedText = stringResource(Res.string.poster_saved)
    val saveFailedText = stringResource(Res.string.poster_save_failed)
    val permissionText = stringResource(Res.string.poster_permission_denied)
    val photoErrorText = stringResource(Res.string.poster_photo_unreadable)
    val shareTitle = stringResource(Res.string.poster_share)
    val cutoutFailedText = stringResource(Res.string.poster_msg_cutout_failed)
    val exportFailedText = stringResource(Res.string.poster_export_failed)
    val savedVideoText = stringResource(Res.string.poster_saved_video)
    val savedMotionText = stringResource(Res.string.poster_saved_motion)
    val audioFailedText = stringResource(Res.string.poster_audio_failed)
    val enhanceFailedText = stringResource(Res.string.poster_msg_enhance_failed)

    val songKey = state.songs.map { it.id }
    LaunchedEffect(songKey) {
        state.syncCards()
        if (selectedCard > state.songs.lastIndex) selectedCard = max(0, state.songs.lastIndex)
        state.songs.toList().forEach { song ->
            val url = song.thumbnail
            if (url != null && state.covers[song.id] == null) {
                PosterExport.loadCover(url)?.let { state.covers[song.id] = it }
            }
        }
    }
    LaunchedEffect(songKey) {
        state.songs.toList().forEach { song ->
            if (song.durationSec <= 0) {
                val seconds = lookupDurationSeconds(database, song)
                if (seconds > 0) {
                    val at = state.songs.indexOfFirst { it.id == song.id }
                    if (at >= 0) state.songs[at] = state.songs[at].copy(durationSec = seconds)
                }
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

    fun startExport(share: Boolean) {
        scope.launch {
            busy = true
            exportProgress = 0
            val result =
                try {
                    PosterExporter.export(context, state, options, share, shareTitle) { exportProgress = it }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    ExportResult(false, options.output, share, false)
                }
            exportProgress = -1
            busy = false
            val message =
                when {
                    !result.ok -> exportFailedText
                    result.shared -> null
                    result.output == PosterOutput.VIDEO -> savedVideoText
                    result.output == PosterOutput.MOTION -> savedMotionText
                    else -> savedText
                }
            if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            if (result.ok && result.audioFailed) Toast.makeText(context, audioFailedText, Toast.LENGTH_LONG).show()
            if (result.enhanceFailed) Toast.makeText(context, enhanceFailedText, Toast.LENGTH_LONG).show()
        }
    }

    if (pickerOpen) SongPickerDialog(state) { pickerOpen = false }

    if (sheetOpen) {
        PosterExportSheet(
            state = state,
            options = options,
            progress = exportProgress,
            busy = busy,
            onDismiss = { if (!busy) sheetOpen = false },
            onSave = { withStoragePermission { startExport(false) } },
            onShare = { startExport(true) },
        )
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
            IconButton(enabled = state.songs.isNotEmpty(), onClick = { sheetOpen = true }) {
                Icon(MoralistIcons.Outlined.Share, contentDescription = stringResource(Res.string.poster_export_title))
            }
        }

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val ratio = state.format.ratioW.toFloat() / state.format.ratioH
            val previewWidth = min(maxWidth.value, maxHeight.value * ratio).dp
            Canvas(
                modifier =
                    Modifier
                        .size(previewWidth, previewWidth / ratio)
                        .clip(MaterialTheme.shapes.medium)
                        .pointerInput(tab, selectedCard) {
                            if (tab == PosterTab.CARDS) {
                                detectTransformGestures { _, pan, zoom, rotation ->
                                    val card = state.songs.getOrNull(selectedCard)?.let { state.cards[it.id] }
                                    if (card != null) {
                                        card.x = (card.x + pan.x / size.width).coerceIn(-0.2f, 1.2f)
                                        card.y = (card.y + pan.y / size.height).coerceIn(-0.2f, 1.2f)
                                        card.size = (card.size * zoom).coerceIn(0.12f, 1.1f)
                                        card.rotation = (card.rotation + rotation).coerceIn(-90f, 90f)
                                    }
                                }
                            }
                        },
            ) {
                val scale = size.width / POSTER_WIDTH
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    native.save()
                    native.scale(scale, scale)
                    PosterRenderer.draw(native, POSTER_WIDTH, state.posterHeight, state, -1f, if (tab == PosterTab.CARDS) selectedCard else -1)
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
                                PosterTab.CARDS -> stringResource(Res.string.poster_tab_cards)
                                PosterTab.STYLE -> stringResource(Res.string.poster_tab_style)
                                PosterTab.TEXT -> stringResource(Res.string.poster_tab_text)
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
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (tab) {
                PosterTab.SONGS -> SongsPanel(state = state, onAddMore = { pickerOpen = true })
                PosterTab.PHOTO ->
                    PhotoPanel(
                        state = state,
                        aiProgress = aiProgress,
                        onPick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onCutout = ::runCutout,
                    )
                PosterTab.CARDS -> CardsPanel(state, selectedCard) { selectedCard = it }
                PosterTab.STYLE -> StylePanel(state)
                PosterTab.TEXT -> TextPanel(state)
            }
        }
    }
}
