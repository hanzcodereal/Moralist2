package com.moralist.android.poster

import com.moralist.shared.db.MusicDatabase
import com.moralist.shared.model.SongItem
import com.moralist.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private suspend fun <T> guarded(block: suspend () -> T): T? =
    try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        null
    }

internal suspend fun lookupDurationSeconds(
    database: MusicDatabase,
    song: PosterSong,
): Int {
    val fromDatabase = guarded { database.dao().song(song.id).first()?.song?.duration ?: 0 } ?: 0
    if (fromDatabase > 0) return fromDatabase
    val fromSearch =
        guarded {
            val results =
                GlobalYouTubeRepository.instance
                    .search("${song.title} ${song.artist}")
                    .filterIsInstance<SongItem>()
            val found = results.firstOrNull { it.id == song.id } ?: results.firstOrNull { it.title.equals(song.title, ignoreCase = true) }
            durationSeconds(found?.duration)
        } ?: 0
    if (fromSearch > 0) return fromSearch
    return guarded { GlobalYouTubeRepository.streamResolver?.resolve(song.id)?.durationSeconds?.toInt() ?: 0 } ?: 0
}
