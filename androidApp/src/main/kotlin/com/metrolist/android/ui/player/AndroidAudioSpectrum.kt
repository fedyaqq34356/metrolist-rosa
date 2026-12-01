/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.playback.SpectrumTap
import com.metrolist.shared.ui.rosa.AudioSpectrum

private var tapUsers = 0

@Suppress("UNUSED_PARAMETER")
@Composable
fun rememberAndroidAudioSpectrum(
    playerConnection: PlayerConnection,
    active: Boolean,
): AudioSpectrum {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val capturing = active && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    DisposableEffect(capturing) {
        if (capturing) {
            tapUsers++
            SpectrumTap.enabled = true
        }
        onDispose {
            if (capturing) {
                tapUsers = (tapUsers - 1).coerceAtLeast(0)
                if (tapUsers == 0) SpectrumTap.enabled = false
            }
        }
    }
    return SpectrumTap.spectrum
}
