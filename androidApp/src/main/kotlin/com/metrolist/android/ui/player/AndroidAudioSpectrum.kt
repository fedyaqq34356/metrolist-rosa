/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.player

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.shared.ui.rosa.AudioSpectrum
import com.metrolist.shared.ui.rosa.RosaSpectrumBands
import kotlinx.coroutines.delay
import timber.log.Timber
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow

/** One Visualizer per audio session, shared by every Rosa surface that is on screen. */
private object SpectrumCapture {
    val spectrum = AudioSpectrum(RosaSpectrumBands)
    private var visualizer: Visualizer? = null
    private var sessionId = 0
    private var users = 0
    private var bandEdges = IntArray(0)

    fun acquire(session: Int) {
        users++
        bind(session)
    }

    fun release() {
        users = (users - 1).coerceAtLeast(0)
        if (users == 0) close()
    }

    fun bind(session: Int) {
        if (users == 0 || session <= 0) {
            if (session <= 0) close()
            return
        }
        if (session == sessionId && visualizer != null) return
        close()
        try {
            val v = Visualizer(session)
            val range = Visualizer.getCaptureSizeRange()
            v.captureSize = 1024.coerceIn(range[0], range[1])
            v.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
            bandEdges = logBandEdges(v.captureSize, v.samplingRate / 1000f)
            val previous = FloatArray(RosaSpectrumBands)
            v.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft == null) return
                        val bands = toBands(fft, bandEdges)
                        for (i in bands.indices) {
                            // Light temporal smoothing so 20 Hz captures do not flicker; the UI interpolates per frame.
                            bands[i] = previous[i] * 0.35f + bands[i] * 0.65f
                            previous[i] = bands[i]
                        }
                        spectrum.publish(bands, SystemClock.elapsedRealtimeNanos())
                    }
                },
                Visualizer.getMaxCaptureRate(),
                false,
                true,
            )
            v.enabled = true
            visualizer = v
            sessionId = session
            spectrum.available = true
        } catch (error: RuntimeException) {
            Timber.w(error, "Audio visualizer unavailable for session %d", session)
            close()
        }
    }

    private fun close() {
        visualizer?.let {
            runCatching { it.enabled = false }
            it.release()
        }
        visualizer = null
        sessionId = 0
        spectrum.available = false
    }

    private fun logBandEdges(
        captureSize: Int,
        sampleRateHz: Float,
    ): IntArray {
        val bins = captureSize / 2
        val hzPerBin = sampleRateHz / captureSize
        val lowHz = 40f
        val highHz = 14_000f.coerceAtMost(sampleRateHz / 2f)
        val edges = IntArray(RosaSpectrumBands + 1)
        for (i in 0..RosaSpectrumBands) {
            val hz = lowHz * (highHz / lowHz).pow(i.toFloat() / RosaSpectrumBands)
            edges[i] = (hz / hzPerBin).toInt().coerceIn(1, bins - 1)
        }
        for (i in 1..RosaSpectrumBands) {
            if (edges[i] <= edges[i - 1]) edges[i] = (edges[i - 1] + 1).coerceAtMost(bins - 1)
        }
        return edges
    }

    private fun toBands(
        fft: ByteArray,
        edges: IntArray,
    ): FloatArray {
        val out = FloatArray(RosaSpectrumBands)
        if (edges.size != RosaSpectrumBands + 1) return out
        for (b in 0 until RosaSpectrumBands) {
            var peak = 0f
            for (k in edges[b] until maxOf(edges[b + 1], edges[b] + 1)) {
                val idx = 2 * k
                if (idx + 1 >= fft.size) break
                val mag = hypot(fft[idx].toFloat(), fft[idx + 1].toFloat())
                if (mag > peak) peak = mag
            }
            val db = 20f * log10(peak + 1f)
            // Higher bands carry less energy; tilt them up so the bars read evenly across the spectrum.
            val tilt = 1f + 0.6f * b / RosaSpectrumBands
            out[b] = ((db - 6f) / 36f * tilt).coerceIn(0f, 1f)
        }
        return out
    }
}

private var permissionAskedThisProcess = false

private fun Context.hasRecordAudio() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@Composable
fun rememberAndroidAudioSpectrum(
    playerConnection: PlayerConnection,
    active: Boolean,
): AudioSpectrum? {
    val context = LocalContext.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    var granted by remember { mutableStateOf(context.hasRecordAudio()) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
            granted = result
        }
    LaunchedEffect(resumed) {
        if (resumed) granted = context.hasRecordAudio()
    }
    LaunchedEffect(active, resumed, granted) {
        if (active && resumed && !granted && !permissionAskedThisProcess) {
            permissionAskedThisProcess = true
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val capturing = active && resumed && granted
    var sessionId by remember { mutableIntStateOf(0) }
    LaunchedEffect(capturing) {
        while (capturing) {
            sessionId = playerConnection.audioSessionId
            delay(1_000)
        }
    }
    DisposableEffect(capturing) {
        if (capturing) SpectrumCapture.acquire(playerConnection.audioSessionId)
        onDispose { if (capturing) SpectrumCapture.release() }
    }
    LaunchedEffect(capturing, sessionId) {
        if (capturing) SpectrumCapture.bind(sessionId)
    }
    return if (granted) SpectrumCapture.spectrum else null
}
