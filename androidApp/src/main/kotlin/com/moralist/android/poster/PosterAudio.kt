package com.moralist.android.poster

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import com.moralist.shared.state.GlobalYouTubeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

object PosterAudio {
    private const val TIMEOUT_US = 10_000L

    class Sample(
        val data: ByteArray,
        val presentationTimeUs: Long,
        val flags: Int,
    )

    class Result(
        val format: MediaFormat,
        val samples: List<Sample>,
    )

    private class Pcm(
        val bytes: ByteArray,
        val sampleRate: Int,
        val channels: Int,
    )

    suspend fun prepare(
        videoId: String,
        startUs: Long,
        durationUs: Long,
        onProgress: (Int) -> Unit,
    ): Result? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = GlobalYouTubeRepository.streamResolver ?: return@withContext null
                val resource = resolver.resolve(videoId)
                onProgress(15)
                val pcm = decode(resource.url, resource.headers, startUs, durationUs, onProgress) ?: return@withContext null
                onProgress(85)
                val result = encode(pcm)
                onProgress(100)
                result
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                null
            }
        }

    private fun decode(
        url: String,
        headers: Map<String, String>,
        startUs: Long,
        durationUs: Long,
        onProgress: (Int) -> Unit,
    ): Pcm? {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            extractor.setDataSource(url, headers)
            var trackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                if ((format.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    trackIndex = i
                    inputFormat = format
                    break
                }
            }
            if (trackIndex < 0 || inputFormat == null) return null
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return null
            extractor.selectTrack(trackIndex)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val codec = MediaCodec.createDecoderByType(mime)
            decoder = codec
            codec.configure(inputFormat, null, null, 0)
            codec.start()
            var sampleRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val pcm = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val endUs = startUs + durationUs + 500_000L
            var guard = 0
            while (!outputDone && guard < 200_000) {
                guard++
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index)
                        val size = if (buffer == null) -1 else extractor.readSampleData(buffer, 0)
                        val sampleTime = extractor.sampleTime
                        if (size < 0 || sampleTime > endUs) {
                            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(index, 0, size, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val out = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val format = codec.outputFormat
                    sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (out >= 0) {
                    val buffer = codec.getOutputBuffer(out)
                    if (buffer != null && info.size > 0) {
                        val chunk = ByteArray(info.size)
                        buffer.position(info.offset)
                        buffer.get(chunk, 0, info.size)
                        pcm.write(chunk)
                    }
                    codec.releaseOutputBuffer(out, false)
                    val target = (durationUs / 1_000_000.0 * sampleRate * channels * 2).toLong()
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0 || pcm.size() >= target) outputDone = true
                    if (target > 0) onProgress(15 + (pcm.size() * 70L / target).toInt().coerceIn(0, 70))
                }
            }
            val frameSize = 2 * channels
            val target = ((durationUs / 1_000_000.0 * sampleRate).toLong() * frameSize).toInt()
            val all = pcm.toByteArray()
            val length = min(all.size, target) / frameSize * frameSize
            if (length <= 0) return null
            return Pcm(all.copyOf(length), sampleRate, channels)
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun encode(pcm: Pcm): Result? {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, pcm.sampleRate, pcm.channels)
        format.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        format.setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
        format.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            val info = MediaCodec.BufferInfo()
            val samples = ArrayList<Sample>()
            var outputFormat: MediaFormat? = null
            var offset = 0
            var framesFed = 0L
            val frameSize = 2 * pcm.channels
            var inputDone = false
            var outputDone = false
            var guard = 0
            while (!outputDone && guard < 400_000) {
                guard++
                if (!inputDone) {
                    val index = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (index >= 0) {
                        val buffer = codec.getInputBuffer(index)
                        if (buffer != null) {
                            buffer.clear()
                            val available = min(buffer.remaining(), pcm.bytes.size - offset)
                            val count = available / frameSize * frameSize
                            val presentation = framesFed * 1_000_000L / pcm.sampleRate
                            if (count <= 0) {
                                codec.queueInputBuffer(index, 0, 0, presentation, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                buffer.put(pcm.bytes, offset, count)
                                codec.queueInputBuffer(index, 0, count, presentation, 0)
                                offset += count
                                framesFed += count / frameSize
                            }
                        }
                    }
                }
                val out = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    outputFormat = codec.outputFormat
                } else if (out >= 0) {
                    val buffer = codec.getOutputBuffer(out)
                    val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                    if (buffer != null && info.size > 0 && !isConfig) {
                        val chunk = ByteArray(info.size)
                        buffer.position(info.offset)
                        buffer.get(chunk, 0, info.size)
                        samples += Sample(chunk, info.presentationTimeUs, info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME)
                    }
                    codec.releaseOutputBuffer(out, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
                }
            }
            val finalFormat = outputFormat ?: return null
            if (samples.isEmpty()) return null
            return Result(finalFormat, samples)
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
        }
    }
}
