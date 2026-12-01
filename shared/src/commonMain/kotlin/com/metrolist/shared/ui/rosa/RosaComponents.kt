/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.rosa

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.loading
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.PlayerSheetSurface
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.theme.rememberArtworkSeedColor
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

val RosaMiniPlayerHeight = 78.dp

val RosaDefaultAccent = Color(0xFFEC6F7C)
private val RosaCardBase = Color(0xF0171113)
private val RosaCardInner = Color(0xFF241A1C)

/** Pulls a bright, saturated accent out of an artwork seed so text and glow stay readable on dark glass. */
fun rosaAccent(seed: Color?): Color {
    if (seed == null) return RosaDefaultAccent
    val r = seed.red
    val g = seed.green
    val b = seed.blue
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val delta = maxC - minC
    if (delta < 0.06f) return RosaDefaultAccent
    var hue =
        when (maxC) {
            r -> ((g - b) / delta).mod(6f)
            g -> (b - r) / delta + 2f
            else -> (r - g) / delta + 4f
        } * 60f
    if (hue < 0f) hue += 360f
    return Color.hsl(hue, 0.78f, 0.68f)
}

@Composable
fun rememberRosaAccent(artworkUrl: String?): Color {
    val seed = rememberArtworkSeedColor(artworkUrl)
    val target = remember(seed) { rosaAccent(seed) }
    val animated by animateColorAsState(target, tween(700), label = "rosaAccent")
    return animated
}

/** Concentric glowing outlines around artwork that breathe with the music level. */
fun Modifier.rosaGlowRings(
    accent: Color,
    bands: RosaBands,
    cornerRadius: Dp,
    spread: Dp,
    rings: Int = 3,
): Modifier =
    drawBehind {
        val level = bands.level.coerceIn(0f, 1f)
        val boost = (level * 2.2f).coerceIn(0f, 1f)
        val spreadPx = spread.toPx()
        val baseRadius = cornerRadius.toPx()
        // Soft halo: stacked translucent rounded rects stand in for blur, which common code lacks.
        val haloSteps = 6
        for (s in haloSteps downTo 1) {
            val grow = spreadPx * 0.9f * s / haloSteps * (0.55f + 0.45f * boost)
            drawRoundRect(
                color = accent.copy(alpha = (0.05f + 0.07f * boost) * (1f - s.toFloat() / (haloSteps + 1))),
                topLeft = Offset(-grow, -grow),
                size = Size(size.width + grow * 2, size.height + grow * 2),
                cornerRadius = CornerRadius(baseRadius + grow),
            )
        }
        for (i in 0 until rings) {
            val t = (i + 1f) / rings
            val grow = spreadPx * t * (0.45f + 0.55f * boost)
            val alpha = (0.18f + 0.42f * boost) * (1f - t * 0.75f)
            drawRoundRect(
                color = accent.copy(alpha = alpha),
                topLeft = Offset(-grow, -grow),
                size = Size(size.width + grow * 2, size.height + grow * 2),
                cornerRadius = CornerRadius(baseRadius + grow),
                style = Stroke(width = (1.2f + 0.8f * (1f - t)).dp.toPx()),
            )
        }
    }

/** Vertical rounded bars rising from the bottom, one per band. */
@Composable
fun RosaSpectrumBars(
    bands: RosaBands,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = bands.display.size,
    minHeightFraction: Float = 0.12f,
    gapFraction: Float = 0.45f,
    centered: Boolean = false,
    fadeEdges: Boolean = false,
) {
    Canvas(modifier) {
        drawBars(bands.values, barCount, color, minHeightFraction, gapFraction, centered, fadeEdges)
    }
}

private fun DrawScope.drawBars(
    values: FloatArray,
    barCount: Int,
    color: Color,
    minHeightFraction: Float,
    gapFraction: Float,
    centered: Boolean,
    fadeEdges: Boolean,
) {
    if (values.isEmpty() || barCount <= 0) return
    val slot = size.width / barCount
    val barWidth = slot * (1f - gapFraction)
    val radius = CornerRadius(barWidth / 2f)
    for (i in 0 until barCount) {
        val src = (i.toFloat() * (values.size - 1) / (barCount - 1).coerceAtLeast(1)).toInt().coerceIn(0, values.size - 1)
        val v = values[src].coerceIn(0f, 1f)
        val h = size.height * (minHeightFraction + (1f - minHeightFraction) * v)
        val x = i * slot + (slot - barWidth) / 2f
        val y = if (centered) (size.height - h) / 2f else size.height - h
        val edge =
            if (fadeEdges) {
                val d = min(i, barCount - 1 - i).toFloat() / (barCount / 2f)
                (0.35f + 0.65f * d.coerceIn(0f, 1f))
            } else {
                1f
            }
        drawRoundRect(
            color = color.copy(alpha = color.alpha * edge),
            topLeft = Offset(x, y),
            size = Size(barWidth, h),
            cornerRadius = radius,
        )
    }
}

/** Round play/pause button with an accent ring and a glow that swells with the level. */
@Composable
fun RosaPlayButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    accent: Color,
    bands: RosaBands,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val label = stringResource(if (isPlaying) Res.string.pause else Res.string.play)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(size)
                .drawBehind {
                    val level = (bands.level * 2.2f).coerceIn(0f, 1f)
                    val r = this.size.minDimension / 2f
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors =
                                    listOf(
                                        accent.copy(alpha = 0.32f + 0.3f * level),
                                        accent.copy(alpha = 0f),
                                    ),
                                center = center,
                                radius = r * (1.35f + 0.35f * level),
                            ),
                        radius = r * (1.35f + 0.35f * level),
                    )
                    drawCircle(color = RosaCardInner.copy(alpha = 0.85f), radius = r)
                    drawCircle(
                        color = accent.copy(alpha = 0.75f + 0.25f * level),
                        radius = r - 1.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }.clip(CircleShape)
                .semantics { contentDescription = label }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = accent),
                    onClick = onClick,
                ),
    ) {
        if (isLoading) {
            val loadingText = stringResource(Res.string.loading)
            LoadingIndicator(
                modifier = Modifier.size(size * 0.55f).semantics { contentDescription = loadingText },
                color = accent,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

@Composable
private fun RosaSkipButton(
    next: Boolean,
    enabled: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val label = stringResource(if (next) Res.string.next else Res.string.previous)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size)
                .clip(CircleShape)
                .semantics { contentDescription = label }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Icon(
            imageVector = if (next) MetrolistIcons.Rounded.SkipNext else MetrolistIcons.Rounded.SkipPrevious,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 0.92f else 0.35f),
            modifier = Modifier.size(size * 0.6f),
        )
    }
}

/** Thin progress line with a glowing head. */
@Composable
fun RosaProgressLine(
    progress: () -> Float,
    accent: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.White.copy(alpha = 0.12f),
) {
    Canvas(modifier) {
        val p = progress().coerceIn(0f, 1f)
        val h = size.height
        val y = h / 2f
        val stroke = 2.dp.toPx()
        drawLine(trackColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
        val x = size.width * p
        drawLine(accent, Offset(0f, y), Offset(x, y), strokeWidth = stroke, cap = StrokeCap.Round)
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0f)), center = Offset(x, y), radius = h * 1.6f),
            radius = h * 1.6f,
            center = Offset(x, y),
        )
        drawCircle(accent, radius = 3.dp.toPx(), center = Offset(x, y))
    }
}

@Composable
fun RosaMiniPlayer(
    song: SongItem,
    isPlaying: Boolean,
    isLoading: Boolean,
    active: Boolean,
    progress: () -> Float,
    progressAvailable: Boolean,
    spectrum: AudioSpectrum?,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onExpand: () -> Unit,
    canSkipNext: Boolean,
    modifier: Modifier = Modifier,
    playbackEnabled: Boolean = true,
    marqueeModifier: Modifier = Modifier,
) {
    val accent = rememberRosaAccent(if (active) song.thumbnail else null)
    val bands = rememberRosaBands(spectrum, isPlaying, active)
    PlayerSheetSurface(
        modifier =
            modifier
                .fillMaxWidth()
                .height(RosaMiniPlayerHeight),
        color = RosaCardBase,
        cornerRadius = 22.dp,
        elevation = 0.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        onClick = onExpand,
    ) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to accent.copy(alpha = 0.26f),
                        0.45f to accent.copy(alpha = 0.06f),
                        1f to Color.Transparent,
                    ),
                ),
    ) {
        RosaSpectrumBars(
            bands = bands,
            color = accent.copy(alpha = 0.16f),
            barCount = 40,
            minHeightFraction = 0.08f,
            fadeEdges = true,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(horizontal = 14.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(start = 13.dp, end = 10.dp, top = 9.dp, bottom = 13.dp),
        ) {
            AsyncImage(
                url = song.previewThumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(50.dp)
                        .rosaGlowRings(accent, bands, cornerRadius = 12.dp, spread = 7.dp)
                        .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(14.dp))
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = song.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = marqueeModifier,
                )
                Text(
                    text = song.artists.joinToString { it.displayName },
                    color = accent,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = marqueeModifier,
                )
            }
            Spacer(Modifier.width(8.dp))
            RosaSpectrumBars(
                bands = bands,
                color = accent,
                barCount = 6,
                minHeightFraction = 0.22f,
                gapFraction = 0.42f,
                centered = true,
                modifier = Modifier.size(width = 22.dp, height = 22.dp),
            )
            Spacer(Modifier.width(12.dp))
            RosaPlayButton(
                isPlaying = isPlaying,
                isLoading = isLoading,
                accent = accent,
                bands = bands,
                size = 42.dp,
                enabled = playbackEnabled,
                onClick = onTogglePlay,
            )
            Spacer(Modifier.width(4.dp))
            RosaSkipButton(next = true, enabled = canSkipNext, size = 40.dp, onClick = onSkipNext)
        }
        if (progressAvailable) {
            RosaProgressLine(
                progress = progress,
                accent = accent,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(8.dp)
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 3.dp),
            )
        }
    }
}
}

/** Full player transport: plain skip icons around one solid play button. */
@Composable
fun RosaPlayerControls(
    isPlaying: Boolean,
    isLoading: Boolean,
    accent: Color,
    buttonSize: Dp,
    onSkipPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    canSkipPrevious: Boolean = true,
    canSkipNext: Boolean = true,
) {
    val label = stringResource(if (isPlaying) Res.string.pause else Res.string.play)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
        modifier = modifier,
    ) {
        RosaSkipButton(next = false, enabled = canSkipPrevious, size = buttonSize * 0.7f, onClick = onSkipPrevious)
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(buttonSize)
                    .clip(CircleShape)
                    .background(Color.White)
                    .semantics { contentDescription = label }
                    .clickable(role = Role.Button, onClick = onTogglePlay),
        ) {
            if (isLoading) {
                val loadingText = stringResource(Res.string.loading)
                LoadingIndicator(
                    modifier = Modifier.size(buttonSize * 0.55f).semantics { contentDescription = loadingText },
                    color = accent,
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color(0xFF141012),
                    modifier = Modifier.size(buttonSize * 0.46f),
                )
            }
        }
        RosaSkipButton(next = true, enabled = canSkipNext, size = buttonSize * 0.7f, onClick = onSkipNext)
    }
}

/** Seek bar drawn as the live spectrum: bars before the playhead take the accent, the rest stay dim. */
@Composable
fun RosaSpectrumSeekBar(
    bands: RosaBands,
    accent: Color,
    progress: () -> Float,
    enabled: Boolean,
    onSeekPreview: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 48,
) {
    val dim = Color.White.copy(alpha = 0.16f)
    // The gesture outlives recompositions, so it must call the latest callbacks, not the first song's.
    val preview by rememberUpdatedState(onSeekPreview)
    val finished by rememberUpdatedState(onSeekFinished)
    Canvas(
        modifier =
            modifier.pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    preview((down.position.x / size.width).coerceIn(0f, 1f))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        preview((change.position.x / size.width).coerceIn(0f, 1f))
                        change.consume()
                    }
                    finished()
                }
            },
    ) {
        val values = bands.values
        val p = progress().coerceIn(0f, 1f)
        val slot = size.width / barCount
        val barWidth = slot * 0.5f
        val radius = CornerRadius(barWidth / 2f)
        val minH = 3.dp.toPx()
        for (i in 0 until barCount) {
            // Mirror the spectrum around the centre so the bass sits mid-bar, which reads calmer than a ramp.
            val fromCenter = abs(2f * i / (barCount - 1) - 1f)
            val v = values[(fromCenter * (values.size - 1)).toInt().coerceIn(0, values.size - 1)].coerceIn(0f, 1f)
            val h = minH + (size.height - minH) * v
            val x = i * slot + (slot - barWidth) / 2f
            val center = (i + 0.5f) / barCount
            drawRoundRect(
                color = if (center <= p) accent else dim,
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(barWidth, h),
                cornerRadius = radius,
            )
        }
    }
}

/** Plain icon button without container, used for the few actions the Rosa player keeps. */
@Composable
fun RosaIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.72f),
    size: Dp = 44.dp,
    enabled: Boolean = true,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(size)
                .clip(CircleShape)
                .semantics { contentDescription = description }
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}
