package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import kotlin.math.abs

object WaveformExtractor {
    suspend fun extractPeaksFromFile(path: String, bars: Int = 48): List<Float> = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext List(bars) { 0.25f }

        val extracted = runCatching { decodePcmPeaks(file.absolutePath, bars) }.getOrNull()
        if (extracted != null && extracted.isNotEmpty()) {
            extracted
        } else {
            // Deterministic byte-entropy fallback if codec unavailable (e.g. JVM Robolectric or exotic container)
            val bytes = file.readBytes()
            if (bytes.isEmpty()) return@withContext List(bars) { 0.2f }
            val step = (bytes.size / bars).coerceAtLeast(1)
            List(bars) { idx ->
                val start = (idx * step).coerceAtMost(bytes.lastIndex)
                val end = ((idx + 1) * step).coerceAtMost(bytes.size)
                var maxAbs = 0
                for (i in start until end) {
                    val v = abs(bytes[i].toInt())
                    if (v > maxAbs) maxAbs = v
                }
                (maxAbs / 128f).coerceIn(0.1f, 0.95f)
            }
        }
    }

    private fun decodePcmPeaks(path: String, bars: Int): List<Float> {
        val extractor = MediaExtractor()
        extractor.setDataSource(path)
        var trackIndex = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        if (trackIndex < 0 || format == null) {
            extractor.release()
            return emptyList()
        }

        extractor.selectTrack(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME)!!
        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val peaks = mutableListOf<Float>()
        val info = MediaCodec.BufferInfo()
        var sawInputEOS = false
        var sawOutputEOS = false
        var safetyIterations = 0

        try {
            while (!sawOutputEOS && safetyIterations++ < 1500) {
                if (!sawInputEOS) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEOS = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)
                        var localMax = 0
                        val shorts = info.size / 2
                        for (s in 0 until shorts step 8) {
                            val pos = info.offset + s * 2
                            if (pos + 1 < outBuf.limit()) {
                                val v = abs(outBuf.getShort(pos).toInt())
                                if (v > localMax) localMax = v
                            }
                        }
                        peaks.add((localMax / 32767f).coerceIn(0.06f, 1f))
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        sawOutputEOS = true
                    }
                }
            }
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { extractor.release() }
        }

        if (peaks.isEmpty()) return emptyList()
        return List(bars) { b ->
            val from = (b * peaks.size) / bars
            val to = (((b + 1) * peaks.size) / bars).coerceAtLeast(from + 1).coerceAtMost(peaks.size)
            var m = 0.08f
            for (i in from until to) {
                if (peaks[i] > m) m = peaks[i]
            }
            m
        }
    }
}
