/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.rosa

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

const val RosaSpectrumBands = 32

/** Raw spectrum published by a platform audio source, values in 0..1 from low to high frequencies. */
@Stable
class AudioSpectrum(
    val bandCount: Int = RosaSpectrumBands,
) {
    var available by mutableStateOf(false)
    var bands by mutableStateOf(FloatArray(bandCount))
        private set
    var lastUpdateNanos = 0L
        private set

    fun publish(
        values: FloatArray,
        nowNanos: Long,
    ) {
        bands = values
        lastUpdateNanos = nowNanos
    }
}

/** Smoothed per-frame bands for drawing. Read [values] and [level] only inside draw scopes. */
@Stable
class RosaBands(
    count: Int,
) {
    internal val display = FloatArray(count)
    internal var frame by mutableIntStateOf(0)
    internal var levelValue = 0f

    val values: FloatArray
        get() {
            frame
            return display
        }

    val level: Float
        get() {
            frame
            return levelValue
        }
}

@Composable
fun rememberRosaBands(
    source: AudioSpectrum?,
    isPlaying: Boolean,
    active: Boolean,
    count: Int = RosaSpectrumBands,
): RosaBands {
    val bands = remember(count) { RosaBands(count) }
    val playing by rememberUpdatedState(isPlaying)
    val currentSource by rememberUpdatedState(source)
    LaunchedEffect(bands, active) {
        if (!active) return@LaunchedEffect
        var lastFrame = 0L
        var clock = 0.0
        val synthetic = FloatArray(count)
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastFrame == 0L) 0.016f else ((now - lastFrame) / 1_000_000_000f).coerceIn(0.001f, 0.1f)
                lastFrame = now
                clock += dt
                val live = currentSource?.takeIf { it.available }
                val target: FloatArray =
                    if (live != null) {
                        resample(live.bands, count)
                    } else {
                        fillSynthetic(synthetic, clock, playing)
                        synthetic
                    }
                var sum = 0f
                val attack = 1f - exp(-dt * 28f)
                val release = 1f - exp(-dt * 7f)
                for (i in 0 until count) {
                    val goal = if (playing) target[i] else 0f
                    val current = bands.display[i]
                    val k = if (goal > current) attack else release
                    val next = current + (goal - current) * k
                    bands.display[i] = next
                    sum += next
                }
                val level = sum / count
                bands.levelValue += (level - bands.levelValue) * (1f - exp(-dt * 10f))
                bands.frame++
            }
            if (!playing && bands.levelValue < 0.002f) {
                bands.display.fill(0f)
                bands.levelValue = 0f
                bands.frame++
                // Stop requesting frames while paused so the idle player costs nothing.
                snapshotFlow { playing }.first { it }
                lastFrame = 0L
            }
        }
    }
    return bands
}

private fun resample(
    src: FloatArray,
    count: Int,
): FloatArray {
    if (src.size == count) return src
    val out = FloatArray(count)
    if (src.isEmpty()) return out
    for (i in 0 until count) {
        val pos = i.toFloat() * (src.size - 1) / (count - 1).coerceAtLeast(1)
        val lo = pos.toInt().coerceIn(0, src.size - 1)
        val hi = (lo + 1).coerceAtMost(src.size - 1)
        val t = pos - lo
        out[i] = src[lo] * (1f - t) + src[hi] * t
    }
    return out
}

private fun fillSynthetic(
    out: FloatArray,
    clock: Double,
    playing: Boolean,
) {
    if (!playing) {
        out.fill(0f)
        return
    }
    val beat = (0.5 + 0.5 * sin(clock * 2 * PI * 1.9)).let { it * it }
    for (i in out.indices) {
        val x = i.toDouble() / out.size
        val tilt = 0.85 - 0.45 * x
        val wobble =
            0.5 + 0.22 * sin(clock * 3.1 + i * 0.9) + 0.16 * sin(clock * 5.7 + i * 2.3) + 0.12 * sin(clock * 1.3 + i * 0.37)
        out[i] = (tilt * (0.35 + 0.65 * wobble) * (0.7 + 0.3 * beat)).toFloat().coerceIn(0f, 1f)
    }
}
