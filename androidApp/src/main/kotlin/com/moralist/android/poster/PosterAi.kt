package com.moralist.android.poster

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object PosterAi {
    private val lock = Any()
    private const val TILE_CORE = 108
    private const val TILE_PAD = 10
    private const val TILE_INPUT = 128
    private const val TILE_SCALE = 4
    private const val ENHANCE_MAX_SIDE = 540
    private const val CUTOUT_SIDE = 512

    private fun DataInputStream.u32(): Long {
        val bytes = ByteArray(4)
        readFully(bytes)
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
    }

    private fun DataInputStream.f32(): Float {
        val bytes = ByteArray(4)
        readFully(bytes)
        return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).float
    }

    private class PackedTensor(
        val offset: Long,
        val count: Int,
        val groups: Int,
        val bits: Int,
        val codebook: FloatArray,
        val scales: FloatArray,
        val packed: ByteArray,
    )

    private fun modelFile(
        context: Context,
        asset: String,
        name: String,
    ): File =
        synchronized(lock) {
            val directory = File(context.noBackupFilesDir, "poster").apply { mkdirs() }
            val target = File(directory, name)
            if (target.isFile && target.length() > 1_000_000) return target
            val part = File(directory, "$name.part")
            DataInputStream(context.assets.open(asset).buffered(65536)).use { input ->
                val magic = ByteArray(4)
                input.readFully(magic)
                require(String(magic, Charsets.US_ASCII) == "AUMN") { "not a packed model" }
                require(input.u32() == 1L) { "unknown model version" }
                val totalSize = input.u32()
                val tensorCount = input.u32().toInt()
                val tensors = ArrayList<PackedTensor>(tensorCount)
                repeat(tensorCount) {
                    val offset = input.u32()
                    val count = input.u32().toInt()
                    val groups = input.u32().toInt()
                    val bits = input.readUnsignedByte()
                    val sizeBytes = ByteArray(2)
                    input.readFully(sizeBytes)
                    val codebookSize = ByteBuffer.wrap(sizeBytes).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xFFFF
                    val codebook = FloatArray(codebookSize) { input.f32() }
                    val scales = FloatArray(groups) { input.f32() }
                    val packed = ByteArray((count * bits + 7) / 8)
                    input.readFully(packed)
                    tensors += PackedTensor(offset, count, groups, bits, codebook, scales, packed)
                }
                val rawTotal = input.u32()
                BufferedOutputStream(FileOutputStream(part), 65536).use { output ->
                    val chunk = ByteArray(65536)
                    var rawCopied = 0L
                    var position = 0L
                    for (tensor in tensors) {
                        var gap = tensor.offset - position
                        while (gap > 0) {
                            val size = min(gap, chunk.size.toLong()).toInt()
                            input.readFully(chunk, 0, size)
                            output.write(chunk, 0, size)
                            gap -= size
                            rawCopied += size
                        }
                        val per = max(1, tensor.count / tensor.groups)
                        val mask = (1 shl tensor.bits) - 1
                        val buffer = ByteBuffer.allocate(16384).order(ByteOrder.LITTLE_ENDIAN)
                        var bitPos = 0L
                        for (i in 0 until tensor.count) {
                            val index = (bitPos ushr 3).toInt()
                            val shift = (bitPos and 7).toInt()
                            var value = (tensor.packed[index].toInt() and 255) ushr shift
                            if (shift + tensor.bits > 8 && index + 1 < tensor.packed.size) {
                                value = value or ((tensor.packed[index + 1].toInt() and 255) shl (8 - shift))
                            }
                            bitPos += tensor.bits
                            val scale = tensor.scales[min(i / per, tensor.groups - 1)]
                            buffer.putFloat(scale * tensor.codebook[min(value and mask, tensor.codebook.size - 1)])
                            if (!buffer.hasRemaining()) {
                                output.write(buffer.array(), 0, buffer.position())
                                buffer.clear()
                            }
                        }
                        output.write(buffer.array(), 0, buffer.position())
                        position = tensor.offset + tensor.count * 4L
                    }
                    var rest = rawTotal - rawCopied
                    val restStart = position
                    while (rest > 0) {
                        val size = min(rest, chunk.size.toLong()).toInt()
                        input.readFully(chunk, 0, size)
                        output.write(chunk, 0, size)
                        rest -= size
                    }
                    require(restStart + (rawTotal - rawCopied) == totalSize) { "model size mismatch" }
                }
            }
            if (!part.renameTo(target)) {
                target.delete()
                part.renameTo(target)
            }
            target
        }

    private fun sessionOptions(): OrtSession.SessionOptions {
        val threads = (Runtime.getRuntime().availableProcessors() - 1).coerceIn(1, 4)
        return OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(threads)
            setInterOpNumThreads(1)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }
    }

    suspend fun cutout(
        context: Context,
        source: Bitmap,
        onProgress: (Int) -> Unit,
    ): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                onProgress(2)
                val file = modelFile(context, "poster/modnet.aumn", "modnet-v1.onnx")
                onProgress(20)
                val scale = CUTOUT_SIDE.toFloat() / max(source.width, source.height)
                val iw = max(32, ((source.width * scale / 32f).roundToInt()) * 32)
                val ih = max(32, ((source.height * scale / 32f).roundToInt()) * 32)
                val scaled = Bitmap.createScaledBitmap(source, iw, ih, true)
                val pixels = IntArray(iw * ih)
                scaled.getPixels(pixels, 0, iw, 0, 0, iw, ih)
                if (scaled !== source) scaled.recycle()
                val plane = iw * ih
                val data = FloatArray(plane * 3)
                for (i in 0 until plane) {
                    val p = pixels[i]
                    data[i] = (((p shr 16) and 255) / 255f - 0.5f) / 0.5f
                    data[plane + i] = (((p shr 8) and 255) / 255f - 0.5f) / 0.5f
                    data[plane * 2 + i] = ((p and 255) / 255f - 0.5f) / 0.5f
                }
                val environment = OrtEnvironment.getEnvironment()
                val matte = FloatArray(plane)
                environment.createSession(file.absolutePath, sessionOptions()).use { session ->
                    onProgress(40)
                    val inputName = session.inputNames.first()
                    OnnxTensor.createTensor(environment, FloatBuffer.wrap(data), longArrayOf(1, 3, ih.toLong(), iw.toLong())).use { tensor ->
                        session.run(mapOf(inputName to tensor)).use { result ->
                            val output = (result.get(0) as OnnxTensor).floatBuffer
                            output.get(matte, 0, min(plane, output.remaining()))
                        }
                    }
                }
                onProgress(80)
                var covered = 0
                val alphaPixels = IntArray(plane)
                for (i in 0 until plane) {
                    val m = ((matte[i] - 0.08f) / 0.84f).coerceIn(0f, 1f)
                    if (m > 0.5f) covered++
                    alphaPixels[i] = ((m * 255f).roundToInt() shl 24) or 0xFFFFFF
                }
                if (covered < plane * 0.01f) return@runCatching null
                val matteSmall = Bitmap.createBitmap(iw, ih, Bitmap.Config.ARGB_8888)
                matteSmall.setPixels(alphaPixels, 0, iw, 0, 0, iw, ih)
                val matteFull = Bitmap.createScaledBitmap(matteSmall, source.width, source.height, true)
                matteSmall.recycle()
                val width = source.width
                val height = source.height
                val colors = IntArray(width * height)
                source.getPixels(colors, 0, width, 0, 0, width, height)
                val alphas = IntArray(width * height)
                matteFull.getPixels(alphas, 0, width, 0, 0, width, height)
                if (matteFull !== matteSmall) matteFull.recycle()
                for (i in colors.indices) {
                    colors[i] = (alphas[i] and 0xFF000000.toInt()) or (colors[i] and 0xFFFFFF)
                }
                val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                result.setPixels(colors, 0, width, 0, 0, width, height)
                onProgress(100)
                result
            }.getOrNull()
        }

    suspend fun enhance(
        context: Context,
        source: Bitmap,
        onProgress: (Int) -> Unit,
    ): Bitmap? =
        withContext(Dispatchers.Default) {
            runCatching {
                onProgress(2)
                val file = modelFile(context, "poster/realesr.aumn", "realesr-general-x4v3-v1.onnx")
                val longest = max(source.width, source.height)
                val input =
                    if (longest > ENHANCE_MAX_SIDE) {
                        val s = ENHANCE_MAX_SIDE.toFloat() / longest
                        Bitmap.createScaledBitmap(source, max(1, (source.width * s).roundToInt()), max(1, (source.height * s).roundToInt()), true)
                    } else {
                        source
                    }
                val width = input.width
                val height = input.height
                val pixels = IntArray(width * height)
                input.getPixels(pixels, 0, width, 0, 0, width, height)
                val output = Bitmap.createBitmap(width * TILE_SCALE, height * TILE_SCALE, Bitmap.Config.ARGB_8888)
                val tilesX = (width + TILE_CORE - 1) / TILE_CORE
                val tilesY = (height + TILE_CORE - 1) / TILE_CORE
                val totalTiles = tilesX * tilesY
                val environment = OrtEnvironment.getEnvironment()
                val tileData = FloatArray(3 * TILE_INPUT * TILE_INPUT)
                val tilePlane = TILE_INPUT * TILE_INPUT
                val outSide = TILE_INPUT * TILE_SCALE
                val outPlane = outSide * outSide
                val outData = FloatArray(3 * outPlane)
                var done = 0
                environment.createSession(file.absolutePath, sessionOptions()).use { session ->
                    for (ty in 0 until tilesY) {
                        for (tx in 0 until tilesX) {
                            val originX = tx * TILE_CORE - TILE_PAD
                            val originY = ty * TILE_CORE - TILE_PAD
                            for (y in 0 until TILE_INPUT) {
                                val sy = (originY + y).coerceIn(0, height - 1)
                                for (x in 0 until TILE_INPUT) {
                                    val sx = (originX + x).coerceIn(0, width - 1)
                                    val p = pixels[sy * width + sx]
                                    val i = y * TILE_INPUT + x
                                    tileData[i] = ((p shr 16) and 255) / 255f
                                    tileData[tilePlane + i] = ((p shr 8) and 255) / 255f
                                    tileData[tilePlane * 2 + i] = (p and 255) / 255f
                                }
                            }
                            OnnxTensor
                                .createTensor(environment, FloatBuffer.wrap(tileData), longArrayOf(1, 3, TILE_INPUT.toLong(), TILE_INPUT.toLong()))
                                .use { tensor ->
                                    session.run(mapOf("input" to tensor)).use { result ->
                                        val buffer = (result.get(0) as OnnxTensor).floatBuffer
                                        buffer.get(outData, 0, min(outData.size, buffer.remaining()))
                                    }
                                }
                            val coreW = min(TILE_CORE, width - tx * TILE_CORE) * TILE_SCALE
                            val coreH = min(TILE_CORE, height - ty * TILE_CORE) * TILE_SCALE
                            val block = IntArray(coreW * coreH)
                            val skip = TILE_PAD * TILE_SCALE
                            for (y in 0 until coreH) {
                                for (x in 0 until coreW) {
                                    val i = (y + skip) * outSide + x + skip
                                    val r = ((outData[i] * 255f) + 0.5f).toInt().coerceIn(0, 255)
                                    val g = ((outData[outPlane + i] * 255f) + 0.5f).toInt().coerceIn(0, 255)
                                    val b = ((outData[outPlane * 2 + i] * 255f) + 0.5f).toInt().coerceIn(0, 255)
                                    block[y * coreW + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                                }
                            }
                            output.setPixels(block, 0, coreW, tx * TILE_CORE * TILE_SCALE, ty * TILE_CORE * TILE_SCALE, coreW, coreH)
                            done++
                            onProgress(5 + done * 93 / totalTiles)
                        }
                    }
                }
                if (input !== source) input.recycle()
                val side = max(output.width, output.height)
                val result =
                    if (side > 2048) {
                        val s = 2048f / side
                        Bitmap.createScaledBitmap(output, (output.width * s).roundToInt(), (output.height * s).roundToInt(), true).also { output.recycle() }
                    } else {
                        output
                    }
                onProgress(100)
                result
            }.getOrNull()
        }

    suspend fun combine(
        color: Bitmap,
        matteSource: Bitmap,
    ): Bitmap =
        withContext(Dispatchers.Default) {
            val width = color.width
            val height = color.height
            val matte = Bitmap.createScaledBitmap(matteSource, width, height, true)
            val colors = IntArray(width * height)
            color.getPixels(colors, 0, width, 0, 0, width, height)
            val alphas = IntArray(width * height)
            matte.getPixels(alphas, 0, width, 0, 0, width, height)
            if (matte !== matteSource) matte.recycle()
            for (i in colors.indices) {
                colors[i] = (alphas[i] and 0xFF000000.toInt()) or (colors[i] and 0xFFFFFF)
            }
            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            result.setPixels(colors, 0, width, 0, 0, width, height)
            result
        }
}
