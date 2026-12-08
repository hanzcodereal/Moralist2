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

private data class PickItem(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnail: String?,
    val durationSec: Int,
)

private fun durationSeconds(raw: Long?): Int = raw?.let { if (it > 36000L) (it / 1000L).toInt() else it.toInt() } ?: 0

@Composable
internal fun SongPickerDialog(
    state: PosterState,
    onDismiss: () -> Unit,
) {
    val database: MusicDatabase = koinInject()
    val library by remember { database.dao().songsByRowIdAsc() }.collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    var online by remember { mutableStateOf<List<PickItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val libraryItems =
        remember(library) {
            library.asReversed().take(200).map { item ->
                PickItem(
                    item.song.id,
                    item.song.title,
                    item.artists.joinToString { it.name },
                    item.song.thumbnailUrl,
                    item.song.duration.coerceAtLeast(0),
                )
            }
        }
    LaunchedEffect(query) {
        if (query.isBlank()) {
            online = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        delay(450)
        online =
            try {
                GlobalYouTubeRepository.instance
                    .search(query.trim())
                    .filterIsInstance<SongItem>()
                    .map { PickItem(it.id, it.title, it.artists.joinToString { artist -> artist.name }, it.thumbnail, durationSeconds(it.duration)) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                emptyList()
            }
        loading = false
    }
    val shown = if (query.isBlank()) libraryItems else online
    val limitText = stringResource(Res.string.poster_limit)
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.poster_done)) } },
        title = { Text(stringResource(Res.string.poster_songs_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(Res.string.poster_search)) },
                )
                if (loading) {
                    Text(stringResource(Res.string.poster_searching), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (shown.isEmpty()) {
                    Text(stringResource(Res.string.poster_songs_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(shown, key = { it.id }) { item ->
                        val checked = state.songs.any { it.id == item.id }
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) {
                                            state.songs.removeAll { it.id == item.id }
                                            PosterDraft.songs.removeAll { it.id == item.id }
                                        } else if (state.songs.size >= POSTER_MAX_SONGS) {
                                            Toast.makeText(context, limitText, Toast.LENGTH_SHORT).show()
                                        } else {
                                            val song = PosterSong(item.id, item.title, item.artist, item.thumbnail, item.durationSec)
                                            state.songs.add(song)
                                            PosterDraft.add(song)
                                        }
                                    }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    item.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(checked = checked, onCheckedChange = null)
                        }
                    }
                }
            }
        },
    )
}
