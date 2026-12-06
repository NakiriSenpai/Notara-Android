package com.notara.player.playback

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

class WaveformExtractor(private val context: Context) {

    /**
     * Mengekstrak 72 batang waveform PCM 16-bit ASLI yang benar-benar mengikuti dinamika
     * musik (intro pelan -> verse -> reff keras -> bridge -> outro).
     *
     * Perbaikan v5.3.0:
     * - Membuang 1 frame priming awal setelah codec.flush() agar tidak membaca frame kosong/transient.
     * - Mengukur 8 frame PCM kontinu (~200-260ms) per bar (bukan 1-2 frame acak ~26ms).
     * - Budget iterasi longgar agar INFO_OUTPUT_FORMAT_CHANGED tidak menyebabkan bar jatuh ke 0 acak.
     * - Menggabungkan RMS (loudness) + Peak (punch) & interpolasi bar kosong + smoothing musikal ringan.
     */
    suspend fun extractBars(
        uri: Uri,
        seedKey: String,
        barCount: Int = 72
    ): List<Float> = withContext(Dispatchers.IO) {
        val decoded = runCatching { decodeRealEnvelopeBars(uri, barCount) }.getOrNull()
        decoded ?: List(barCount) { 0.22f }
    }

    private fun decodeRealEnvelopeBars(uri: Uri, barCount: Int): List<Float>? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            if (durationUs <= 0L) return null

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val energyValues = FloatArray(barCount)
            val validMask = BooleanArray(barCount)
            val bufferInfo = MediaCodec.BufferInfo()
            val stepUs = durationUs.toDouble() / barCount.toDouble()

            for (i in 0 until barCount) {
                // Jangan seek terlalu mepet ujung akhir file agar decoder tidak langsung EOS
                val targetUs = ((i + 0.35) * stepUs)
                    .toLong()
                    .coerceIn(0L, (durationUs - 120_000L).coerceAtLeast(0L))

                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var sumSquares = 0.0
                var peakAbs = 0.0
                var sampleCount = 0
                var decodedBuffers = 0
                var inputEos = false

                // Decode 8 buffer PCM nyata (buang buffer pertama sebagai priming decoder)
                val targetUsefulBuffers = 8
                for (attempt in 0 until 45) {
                    if (!inputEos) {
                        val inIdx = codec.dequeueInputBuffer(3_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val sampleSize = extractor.readSampleData(inBuf, 0)
                                if (sampleSize > 0) {
                                    codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                    extractor.advance()
                                } else {
                                    codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputEos = true
                                }
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 3_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            decodedBuffers++
                            // Lewati buffer pertama setelah flush (priming frame MP3/AAC sering kosong/miring)
                            if (decodedBuffers >= 2 || inputEos) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                                val n = shortBuf.remaining()
                                var k = 0
                                while (k < n) {
                                    val s = shortBuf.get(k).toDouble() / 32768.0
                                    val absS = abs(s)
                                    if (absS > peakAbs) peakAbs = absS
                                    sumSquares += s * s
                                    sampleCount++
                                    k += 2
                                }
                            }
                        }
                        val isOutEos = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        codec.releaseOutputBuffer(outIdx, false)
                        if (isOutEos || decodedBuffers >= targetUsefulBuffers + 1) break
                    }
                }

                if (sampleCount > 0) {
                    val rms = sqrt(sumSquares / sampleCount)
                    // Gabungan 72% RMS (kenyaringan asli telinga) + 28% Peak (ketukan beat/drum)
                    energyValues[i] = (rms * 0.72 + peakAbs * 0.28).toFloat()
                    validMask[i] = true
                }
            }

            // Jika seluruh track gagal didecode, fallback aman
            val validCount = validMask.count { it }
            if (validCount < 4) return null

            // Interpolasi bar yang gagal terbaca dari tetangga kiri/kanan (hilangkan drop acak ke 0!)
            for (i in 0 until barCount) {
                if (!validMask[i]) {
                    var leftVal: Float? = null
                    for (l in i - 1 downTo 0) {
                        if (validMask[l]) { leftVal = energyValues[l]; break }
                    }
                    var rightVal: Float? = null
                    for (r in i + 1 until barCount) {
                        if (validMask[r]) { rightVal = energyValues[r]; break }
                    }
                    energyValues[i] = when {
                        leftVal != null && rightVal != null -> (leftVal + rightVal) * 0.5f
                        leftVal != null -> leftVal
                        rightVal != null -> rightVal
                        else -> 0.05f
                    }
                }
            }

            // Smoothing musikal ringan [0.16, 0.68, 0.16] agar bentuk gelombang mengalir alami tanpa merusak beat
            val smoothed = FloatArray(barCount)
            for (i in 0 until barCount) {
                val prev = energyValues[(i - 1).coerceAtLeast(0)]
                val curr = energyValues[i]
                val next = energyValues[(i + 1).coerceAtMost(barCount - 1)]
                smoothed[i] = prev * 0.16f + curr * 0.68f + next * 0.16f
            }

            // Normalisasi adaptif berbasis persentil atas (p96) dan lantai tenang (0f) agar
            // bagian hening benar-benar pendek dan bagian reff benar-benar tinggi!
            val sorted = smoothed.sorted()
            val p96 = sorted[(sorted.size * 96 / 100).coerceIn(0, sorted.lastIndex)]
            val p10 = sorted[(sorted.size * 10 / 100).coerceIn(0, sorted.lastIndex)]
            val floor = (p10 * 0.35f).coerceAtMost(p96 * 0.25f)
            val range = max(0.005f, p96 - floor)

            return List(barCount) { idx ->
                val linear = ((smoothed[idx] - floor) / range).coerceIn(0f, 1f)
                // Kurva lembut: bagian tenang tetap terbaca, bagian keras menonjol jelas
                val shaped = linear.pow(1.15f)
                (0.09f + shaped * 0.91f).coerceIn(0.09f, 1.0f)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
