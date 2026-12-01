/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.playback

import android.os.SystemClock
import com.metrolist.shared.ui.rosa.AudioSpectrum
import com.metrolist.shared.ui.rosa.RosaSpectrumBands
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/**
 * Reads the decoded PCM that the player already processes and turns it into spectrum bands, so the
 * Rosa visuals need no audio-capture permission. Work happens only while a Rosa surface is visible.
 */
object SpectrumTap {
    private const val Size = 1024
    private const val MinIntervalNanos = 30_000_000L

    val spectrum = AudioSpectrum(RosaSpectrumBands)

    @Volatile
    var enabled = false
        set(value) {
            field = value
            if (!value) spectrum.available = false
        }

    @Volatile private var sampleRate = 44_100

    @Volatile private var channels = 2

    private val window = FloatArray(Size) { (0.5 - 0.5 * cos(2.0 * PI * it / (Size - 1))).toFloat() }
    private val cosTable = FloatArray(Size / 2) { cos(2.0 * PI * it / Size).toFloat() }
    private val sinTable = FloatArray(Size / 2) { sin(2.0 * PI * it / Size).toFloat() }
    private val samples = FloatArray(Size)
    private val re = FloatArray(Size)
    private val im = FloatArray(Size)
    private val previous = FloatArray(RosaSpectrumBands)
    private var filled = 0
    private var lastPublish = 0L
    private var edges = IntArray(0)
    private var edgesRate = 0

    fun configure(
        sampleRateHz: Int,
        channelCount: Int,
    ) {
        sampleRate = sampleRateHz
        channels = channelCount.coerceAtLeast(1)
    }

    /** Called on the playback thread with interleaved PCM16; the buffer position is left untouched. */
    fun feed(input: ByteBuffer) {
        if (!enabled) return
        val buf = input.duplicate().order(ByteOrder.nativeOrder())
        val ch = channels
        while (buf.remaining() >= 2 * ch) {
            var sum = 0f
            repeat(ch) { sum += buf.short }
            samples[filled++] = sum / (ch * 32768f)
            if (filled == Size) {
                filled = 0
                val now = SystemClock.elapsedRealtimeNanos()
                if (now - lastPublish >= MinIntervalNanos) {
                    lastPublish = now
                    publish(now)
                }
            }
        }
    }

    private fun publish(now: Long) {
        for (i in 0 until Size) {
            re[i] = samples[i] * window[i]
            im[i] = 0f
        }
        fft()
        val rate = sampleRate
        if (edgesRate != rate) {
            edges = bandEdges(rate)
            edgesRate = rate
        }
        val bands = FloatArray(RosaSpectrumBands)
        for (b in 0 until RosaSpectrumBands) {
            var peak = 0f
            for (k in edges[b] until maxOf(edges[b + 1], edges[b] + 1)) {
                val mag = hypot(re[k], im[k])
                if (mag > peak) peak = mag
            }
            // Hann halves the amplitude, so 4/N maps a full-scale sine to 1.
            val db = 20f * log10(peak * 4f / Size + 1e-6f)
            val tilt = 1f + 0.6f * b / RosaSpectrumBands
            val v = ((db + 58f) / 52f * tilt).coerceIn(0f, 1f)
            bands[b] = previous[b] * 0.35f + v * 0.65f
            previous[b] = bands[b]
        }
        spectrum.publish(bands, now)
        spectrum.available = true
    }

    private fun bandEdges(rate: Int): IntArray {
        val bins = Size / 2
        val hzPerBin = rate.toFloat() / Size
        val lowHz = 40f
        val highHz = 14_000f.coerceAtMost(rate / 2f)
        val out = IntArray(RosaSpectrumBands + 1)
        for (i in 0..RosaSpectrumBands) {
            val hz = lowHz * (highHz / lowHz).pow(i.toFloat() / RosaSpectrumBands)
            out[i] = (hz / hzPerBin).toInt().coerceIn(1, bins - 1)
        }
        for (i in 1..RosaSpectrumBands) {
            if (out[i] <= out[i - 1]) out[i] = (out[i - 1] + 1).coerceAtMost(bins - 1)
        }
        return out
    }

    /** In-place iterative radix-2 FFT over [re] and [im]. */
    private fun fft() {
        var j = 0
        for (i in 1 until Size) {
            var bit = Size shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                var t = re[i]
                re[i] = re[j]
                re[j] = t
                t = im[i]
                im[i] = im[j]
                im[j] = t
            }
        }
        var len = 2
        while (len <= Size) {
            val half = len / 2
            val step = Size / len
            var start = 0
            while (start < Size) {
                for (k in 0 until half) {
                    val wr = cosTable[k * step]
                    val wi = -sinTable[k * step]
                    val a = start + k
                    val b = a + half
                    val xr = re[b] * wr - im[b] * wi
                    val xi = re[b] * wi + im[b] * wr
                    re[b] = re[a] - xr
                    im[b] = im[a] - xi
                    re[a] += xr
                    im[a] += xi
                }
                start += len
            }
            len = len shl 1
        }
    }
}
