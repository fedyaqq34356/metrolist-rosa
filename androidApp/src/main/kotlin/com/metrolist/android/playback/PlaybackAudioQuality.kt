package com.metrolist.android.playback

import com.metrolist.innertubex.extraction.AudioQuality

// Rosa build always streams the best available audio.
internal fun playbackAudioQuality(): AudioQuality = AudioQuality.HIGH
