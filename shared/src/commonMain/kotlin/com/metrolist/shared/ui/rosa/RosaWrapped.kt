package com.metrolist.shared.ui.rosa

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.metrolist.shared.db.HistoryStatisticsSnapshot
import com.metrolist.shared.db.HistorySyncOutcome
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.historyChanges
import com.metrolist.shared.db.refreshYouTubeHistory
import com.metrolist.shared.db.wrappedStatisticsSnapshot
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.back
import com.metrolist.shared.generated.resources.rosa_wrapped_banner_body
import com.metrolist.shared.generated.resources.rosa_wrapped_banner_title
import com.metrolist.shared.generated.resources.rosa_wrapped_brand
import com.metrolist.shared.generated.resources.rosa_wrapped_col_artists
import com.metrolist.shared.generated.resources.rosa_wrapped_col_minutes
import com.metrolist.shared.generated.resources.rosa_wrapped_col_plays
import com.metrolist.shared.generated.resources.rosa_wrapped_col_songs
import com.metrolist.shared.generated.resources.rosa_wrapped_days
import com.metrolist.shared.generated.resources.rosa_wrapped_empty
import com.metrolist.shared.generated.resources.rosa_wrapped_hours
import com.metrolist.shared.generated.resources.rosa_wrapped_intro_body
import com.metrolist.shared.generated.resources.rosa_wrapped_intro_title
import com.metrolist.shared.generated.resources.rosa_wrapped_minutes_kicker
import com.metrolist.shared.generated.resources.rosa_wrapped_minutes_unit
import com.metrolist.shared.generated.resources.rosa_wrapped_outro_body
import com.metrolist.shared.generated.resources.rosa_wrapped_outro_title
import com.metrolist.shared.generated.resources.rosa_wrapped_peak_body
import com.metrolist.shared.generated.resources.rosa_wrapped_peak_kicker
import com.metrolist.shared.generated.resources.rosa_wrapped_plays
import com.metrolist.shared.generated.resources.rosa_wrapped_top_album_kicker
import com.metrolist.shared.generated.resources.rosa_wrapped_top_artist_body
import com.metrolist.shared.generated.resources.rosa_wrapped_top_artist_kicker
import com.metrolist.shared.generated.resources.rosa_wrapped_top_artists
import com.metrolist.shared.generated.resources.rosa_wrapped_top_song_body
import com.metrolist.shared.generated.resources.rosa_wrapped_top_song_kicker
import com.metrolist.shared.generated.resources.rosa_wrapped_top_songs
import com.metrolist.shared.generated.resources.rosa_wrapped_transfer_hint
import com.metrolist.shared.generated.resources.rosa_wrapped_unmeasured
import com.metrolist.shared.generated.resources.share
import com.metrolist.shared.generated.resources.wrapped_flex
import com.metrolist.shared.generated.resources.wrapped_soundtrack
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.images.AsyncImage
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import com.metrolist.shared.ui.playback.PlaybackController
import com.metrolist.shared.ui.statistics.StatisticsFormatter
import com.metrolist.shared.ui.statistics.rememberStatisticsFormatter
import com.metrolist.shared.ui.wrapped.WrappedSoundtrack
import com.metrolist.shared.ui.wrapped.WrappedStatusBarAppearance
import com.metrolist.shared.ui.wrapped.rememberWrappedSoundtrack
import com.metrolist.shared.ui.wrapped.wrappedMotionEnabled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.time.Clock

/** The story chapters, in the order they play. Chapters without data are left out. */
private enum class Slide { INTRO, MINUTES, TOP_SONG, TOP_SONGS, TOP_ARTIST, TOP_ARTISTS, TOP_ALBUM, PEAK, OUTRO }

private enum class Decor { RINGS, BURST, STRIPES, DOTS, ARCS, WAVE }

/** One loud flat color per chapter with an ink that stays readable on it, and an accent for the shapes. */
private data class SlideStyle(
    val background: Color,
    val ink: Color,
    val accent: Color,
    val decor: Decor,
)

private val Navy = Color(0xFF1E2A78)
private val Lime = Color(0xFFCDF564)
private val Pink = Color(0xFFF59BD3)
private val Magenta = Color(0xFFE8318F)
private val Orange = Color(0xFFFF6A3D)
private val Ultramarine = Color(0xFF4433E0)
private val Sun = Color(0xFFFFC947)
private val Teal = Color(0xFF18B58A)
private val Night = Color(0xFF111111)
private val Cream = Color(0xFFFFF4DE)
private val Plum = Color(0xFF2A0E25)

private fun Slide.style(): SlideStyle =
    when (this) {
        Slide.INTRO -> SlideStyle(Navy, Pink, Lime, Decor.RINGS)
        Slide.MINUTES -> SlideStyle(Lime, Night, Ultramarine, Decor.BURST)
        Slide.TOP_SONG -> SlideStyle(Magenta, Cream, Orange, Decor.ARCS)
        Slide.TOP_SONGS -> SlideStyle(Night, Color.White, Lime, Decor.DOTS)
        Slide.TOP_ARTIST -> SlideStyle(Orange, Plum, Sun, Decor.WAVE)
        Slide.TOP_ARTISTS -> SlideStyle(Ultramarine, Color.White, Pink, Decor.STRIPES)
        Slide.TOP_ALBUM -> SlideStyle(Sun, Plum, Magenta, Decor.RINGS)
        Slide.PEAK -> SlideStyle(Teal, Color(0xFF04251B), Cream, Decor.BURST)
        Slide.OUTRO -> SlideStyle(Night, Color.White, Pink, Decor.ARCS)
    }

private const val SLIDE_MILLIS = 7_000
private const val TOP_COUNT = 5

/** Year in review for Rosa: full-screen stories in loud flat colors, ending on a card made to be shared. */
@Composable
fun RosaWrappedScreen(
    database: MusicDatabase,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    onExport: suspend (ImageBitmap) -> Boolean,
) {
    val zone = TimeZone.currentSystemDefault()
    val year = remember { recapYear(Clock.System.todayIn(zone)) }
    var snapshot by remember { mutableStateOf<HistoryStatisticsSnapshot?>(null) }
    var failed by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    LaunchedEffect(database, revision) {
        val since = LocalDate(year, 1, 1).atStartOfDayIn(zone).toEpochMilliseconds()
        val yearEnd = LocalDate(year + 1, 1, 1).atStartOfDayIn(zone).toEpochMilliseconds()
        database.historyChanges().collectLatest {
            try {
                snapshot = database.wrappedStatisticsSnapshot(since, minOf(Clock.System.now().toEpochMilliseconds(), yearEnd))
                failed = false
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = snapshot == null
            }
        }
    }
    // Signed-in listeners get their YouTube Music history merged in; the local recap shows meanwhile.
    LaunchedEffect(database) {
        try {
            if (withTimeout(30_000) { database.refreshYouTubeHistory() } == HistorySyncOutcome.UPDATED) revision++
        } catch (_: TimeoutCancellationException) {
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }
    NavigationBackHandler(onBack = onBack)
    val data = snapshot
    Box(Modifier.fillMaxSize().background(Night)) {
        when {
            data == null && !failed -> {
                ContainedLoadingIndicator(Modifier.align(Alignment.Center))
            }

            data == null || data.totals.playCount == 0 -> {
                WrappedEmpty(onBack)
            }

            else -> {
                WrappedStories(data, year, playbackController, onBack, onExport)
            }
        }
    }
}

/** January 1 still belongs to the year that just ended; from January 2 the recap follows the new year. */
private fun recapYear(today: LocalDate): Int = if (today.month == Month.JANUARY && today.day == 1) today.year - 1 else today.year

/** The Home card shows only on January 1, with the whole past year; the rest of the time the recap lives in settings. */
fun rosaWrappedBannerDue(): Boolean {
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    return today.month == Month.JANUARY && today.day == 1
}

/** Home card for the finished year, shown on January 1. */
@Composable
fun RosaWrappedBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val year = remember { recapYear(Clock.System.todayIn(TimeZone.currentSystemDefault())) }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Navy)
            .drawBehind {
                drawCircle(Lime, radius = size.height * 0.95f, center = Offset(size.width * 1.02f, size.height * 1.05f), style = Stroke(size.height * 0.12f))
                drawCircle(Pink, radius = size.height * 0.5f, center = Offset(size.width * 1.02f, size.height * 1.05f))
            }.clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(Modifier.padding(end = 72.dp)) {
            Text(stringResource(Res.string.rosa_wrapped_brand).uppercase(), style = label(11.sp), color = Lime)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.rosa_wrapped_banner_title, year.toString()), style = headline(30.sp), color = Pink)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(Res.string.rosa_wrapped_banner_body), style = body(14.sp), color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun WrappedEmpty(onBack: () -> Unit) {
    WrappedStatusBarAppearance(false)
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(24.dp),
    ) {
        IconButton(onClick = onBack) { Icon(MetrolistIcons.Filled.Close, stringResource(Res.string.back), tint = Color.White) }
        Spacer(Modifier.weight(1f))
        Text(stringResource(Res.string.rosa_wrapped_empty), style = headline(40.sp), color = Pink)
        Spacer(Modifier.height(20.dp))
        Text(stringResource(Res.string.rosa_wrapped_transfer_hint), style = body(16.sp), color = Color.White.copy(alpha = 0.7f))
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun WrappedStories(
    snapshot: HistoryStatisticsSnapshot,
    year: Int,
    controller: PlaybackController,
    onBack: () -> Unit,
    onExport: suspend (ImageBitmap) -> Boolean,
) {
    val minutes = snapshot.totals.playTimeMs / 60_000
    val peakHour = remember(snapshot) { peakHour(snapshot) }
    val slides =
        remember(snapshot, peakHour) {
            buildList {
                add(Slide.INTRO)
                if (minutes > 0) add(Slide.MINUTES)
                if (snapshot.songs.isNotEmpty()) add(Slide.TOP_SONG)
                if (snapshot.songs.size >= 2) add(Slide.TOP_SONGS)
                if (snapshot.artists.isNotEmpty()) add(Slide.TOP_ARTIST)
                if (snapshot.artists.size >= 2) add(Slide.TOP_ARTISTS)
                if (snapshot.albums.isNotEmpty()) add(Slide.TOP_ALBUM)
                if (peakHour != null) add(Slide.PEAK)
                add(Slide.OUTRO)
            }
        }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val page = index.coerceIn(0, slides.lastIndex)
    val slide = slides[page]
    val style = slide.style()
    val soundtrack = rememberWrappedSoundtrack(controller, remember(snapshot, slides) { slideSongs(snapshot, slides) }, page, false)
    var soundtrackStarted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(soundtrack.available) {
        if (!soundtrackStarted && soundtrack.available) {
            soundtrackStarted = true
            soundtrack.toggle()
        }
    }
    val motion = wrappedMotionEnabled()
    val progress = remember { Animatable(0f) }
    var progressFor by remember { mutableIntStateOf(-1) }
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(page, held, motion) {
        if (progressFor != page) {
            progressFor = page
            progress.snapTo(0f)
        }
        if (page == slides.lastIndex) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        // Stories move on by themselves; holding a finger down pauses, reduced motion leaves it to taps.
        if (held || !motion) return@LaunchedEffect
        progress.animateTo(1f, tween(((1f - progress.value) * SLIDE_MILLIS).toInt(), easing = LinearEasing))
        index = page + 1
    }
    WrappedStatusBarAppearance(style.background.luminance() > 0.5f)
    val background by animateColorAsState(style.background, tween(450))
    val ink by animateColorAsState(style.ink, tween(450))
    val direction = LocalLayoutDirection.current
    Box(
        Modifier
            .fillMaxSize()
            .background(background)
            .pointerInput(slides.size, direction) {
                detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                    onTap = { offset ->
                        val leading = if (direction == LayoutDirection.Ltr) offset.x < size.width * 0.3f else offset.x > size.width * 0.7f
                        index = (index.coerceIn(0, slides.lastIndex) + if (leading) -1 else 1).coerceIn(0, slides.lastIndex)
                    },
                )
            },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = { fadeIn(tween(380)) togetherWith fadeOut(tween(220)) },
            label = "slide",
        ) { shown ->
            val shownSlide = slides[shown]
            val shownStyle = shownSlide.style()
            Box(Modifier.fillMaxSize()) {
                Decoration(shownStyle, motion, Modifier.fillMaxSize())
                SlideContent(shownSlide, shownStyle, snapshot, year, minutes, peakHour, onExport)
            }
        }
        Row(
            Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 4.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StoryBars(slides.size, page, { progress.value }, ink, Modifier.weight(1f))
            SoundtrackButton(soundtrack, ink)
            IconButton(onClick = onBack) { Icon(MetrolistIcons.Filled.Close, stringResource(Res.string.back), tint = ink) }
        }
    }
}

@Composable
private fun StoryBars(
    count: Int,
    current: Int,
    progress: () -> Float,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    Row(modifier.height(24.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { bar ->
            Box(
                Modifier.weight(1f).height(3.dp).drawBehind {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(ink.copy(alpha = 0.3f), cornerRadius = radius)
                    val fill =
                        when {
                            bar < current -> 1f
                            bar == current -> progress().coerceIn(0f, 1f)
                            else -> 0f
                        }
                    if (fill > 0f) {
                        val start = if (layoutDirection == LayoutDirection.Rtl) size.width * (1f - fill) else 0f
                        drawRoundRect(ink, Offset(start, 0f), Size(size.width * fill, size.height), radius)
                    }
                },
            )
        }
    }
}

@Composable
private fun SoundtrackButton(
    soundtrack: WrappedSoundtrack,
    ink: Color,
) {
    IconButton(
        onClick = { soundtrack.toggle() },
        enabled = soundtrack.enabled || (soundtrack.available && !soundtrack.loading),
    ) {
        Icon(
            if (soundtrack.enabled) MetrolistIcons.AutoMirrored.Filled.VolumeUp else MetrolistIcons.AutoMirrored.Filled.VolumeOff,
            stringResource(Res.string.wrapped_soundtrack),
            tint = ink.copy(alpha = if (soundtrack.available || soundtrack.enabled) 1f else 0.4f),
        )
    }
}

@Composable
private fun SlideContent(
    slide: Slide,
    style: SlideStyle,
    snapshot: HistoryStatisticsSnapshot,
    year: Int,
    minutes: Long,
    peakHour: Int?,
    onExport: suspend (ImageBitmap) -> Boolean,
) {
    val formatter = rememberStatisticsFormatter()
    val reveal = rememberReveal()
    val ink = style.ink
    val padding =
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp)
    when (slide) {
        Slide.INTRO -> {
            Column(padding, verticalArrangement = Arrangement.Center) {
                Text(stringResource(Res.string.rosa_wrapped_brand).uppercase(), style = label(14.sp), color = style.accent, modifier = Modifier.enter(reveal, 0f))
                Spacer(Modifier.height(12.dp))
                FitText(year.toString(), headline(220.sp, width = 40f), ink, Modifier.enter(reveal, 0.08f))
                Text(stringResource(Res.string.rosa_wrapped_intro_title, year.toString()), style = headline(44.sp), color = ink, modifier = Modifier.enter(reveal, 0.18f))
                Spacer(Modifier.height(18.dp))
                Text(stringResource(Res.string.rosa_wrapped_intro_body), style = body(18.sp), color = ink.copy(alpha = 0.85f), modifier = Modifier.enter(reveal, 0.3f))
            }
        }

        Slide.MINUTES -> {
            val counted = rememberCountUp(minutes)
            val days = minutes / (60 * 24)
            val hours = minutes / 60
            val unmeasured = snapshot.songs.sumOf { it.measuredPlayCount } < snapshot.totals.playCount
            Column(padding, verticalArrangement = Arrangement.Center) {
                Text(stringResource(Res.string.rosa_wrapped_minutes_kicker), style = headline(32.sp), color = ink, modifier = Modifier.enter(reveal, 0f))
                Spacer(Modifier.height(8.dp))
                FitText(formatter.number(counted.value.toLong()), headline(180.sp, width = 30f), ink, Modifier.enter(reveal, 0.08f))
                Text(pluralStringResource(Res.plurals.rosa_wrapped_minutes_unit, minutes.toPluralCount()), style = headline(40.sp), color = style.accent.darkOn(style.background), modifier = Modifier.enter(reveal, 0.16f))
                Spacer(Modifier.height(24.dp))
                when {
                    days >= 1 -> pluralStringResource(Res.plurals.rosa_wrapped_days, days.toPluralCount(), formatter.number(days))
                    hours >= 1 -> pluralStringResource(Res.plurals.rosa_wrapped_hours, hours.toPluralCount(), formatter.number(hours))
                    else -> null
                }?.let { Text(it, style = body(19.sp), color = ink, modifier = Modifier.enter(reveal, 0.28f)) }
                Spacer(Modifier.height(8.dp))
                Text(
                    pluralStringResource(Res.plurals.rosa_wrapped_plays, snapshot.totals.playCount, formatter.number(snapshot.totals.playCount.toLong())),
                    style = body(16.sp),
                    color = ink.copy(alpha = 0.75f),
                    modifier = Modifier.enter(reveal, 0.34f),
                )
                if (unmeasured) {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(Res.string.rosa_wrapped_unmeasured), style = body(13.sp), color = ink.copy(alpha = 0.6f), modifier = Modifier.enter(reveal, 0.4f))
                }
            }
        }

        Slide.TOP_SONG -> {
            val song = snapshot.songs.first()
            HeroSlide(
                kicker = stringResource(Res.string.rosa_wrapped_top_song_kicker),
                artwork = song.thumbnailUrl,
                circle = false,
                title = song.title,
                subtitle = song.artists,
                caption = pluralStringResource(Res.plurals.rosa_wrapped_top_song_body, song.playCount, formatter.number(song.playCount.toLong())),
                style = style,
                reveal = reveal,
                modifier = padding,
            )
        }

        Slide.TOP_SONGS -> {
            RankingSlide(
                title = stringResource(Res.string.rosa_wrapped_top_songs),
                rows = snapshot.songs.take(TOP_COUNT).map { RankRow(it.title, it.artists, it.thumbnailUrl) },
                circle = false,
                style = style,
                reveal = reveal,
                modifier = padding,
            )
        }

        Slide.TOP_ARTIST -> {
            val artist = snapshot.artists.first()
            HeroSlide(
                kicker = stringResource(Res.string.rosa_wrapped_top_artist_kicker),
                artwork = artist.thumbnailUrl,
                circle = true,
                title = artist.name,
                subtitle = null,
                caption = pluralStringResource(Res.plurals.rosa_wrapped_top_artist_body, artist.playCount, formatter.number(artist.playCount.toLong())),
                style = style,
                reveal = reveal,
                modifier = padding,
            )
        }

        Slide.TOP_ARTISTS -> {
            RankingSlide(
                title = stringResource(Res.string.rosa_wrapped_top_artists),
                rows =
                    snapshot.artists.take(TOP_COUNT).map {
                        RankRow(it.name, pluralStringResource(Res.plurals.rosa_wrapped_plays, it.playCount, formatter.number(it.playCount.toLong())), it.thumbnailUrl)
                    },
                circle = true,
                style = style,
                reveal = reveal,
                modifier = padding,
            )
        }

        Slide.TOP_ALBUM -> {
            val album = snapshot.albums.first()
            HeroSlide(
                kicker = stringResource(Res.string.rosa_wrapped_top_album_kicker),
                artwork = album.thumbnailUrl,
                circle = false,
                title = album.name,
                subtitle = album.artists,
                caption = pluralStringResource(Res.plurals.rosa_wrapped_plays, album.playCount, formatter.number(album.playCount.toLong())),
                style = style,
                reveal = reveal,
                modifier = padding,
            )
        }

        Slide.PEAK -> {
            val hour = checkNotNull(peakHour)
            Column(padding, verticalArrangement = Arrangement.Center) {
                Text(stringResource(Res.string.rosa_wrapped_peak_kicker), style = headline(36.sp), color = ink, modifier = Modifier.enter(reveal, 0f))
                Spacer(Modifier.height(8.dp))
                FitText(formatter.hour(hour), headline(170.sp, width = 30f), ink, Modifier.enter(reveal, 0.1f))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.rosa_wrapped_peak_body, formatter.hour(hour)), style = body(19.sp), color = ink, modifier = Modifier.enter(reveal, 0.22f))
            }
        }

        Slide.OUTRO -> {
            SummarySlide(snapshot, year, minutes, formatter, reveal, onExport, padding)
        }
    }
}

@Composable
private fun HeroSlide(
    kicker: String,
    artwork: String?,
    circle: Boolean,
    title: String,
    subtitle: String?,
    caption: String,
    style: SlideStyle,
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier,
) {
    val shape = if (circle) CircleShape else RoundedCornerShape(8.dp)
    BoxWithConstraints(modifier) {
        val art = min(maxWidth.value, maxHeight.value * 0.48f).dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(kicker, style = headline(30.sp), color = style.ink, modifier = Modifier.enter(reveal, 0f))
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(art)
                    .graphicsLayer {
                        val t = FastOutSlowInEasing.transform((reveal.value / 0.45f).coerceIn(0f, 1f))
                        scaleX = 0.7f + 0.3f * t
                        scaleY = 0.7f + 0.3f * t
                        alpha = t
                        rotationZ = if (circle) 0f else -4f * t
                    },
            ) {
                // A flat offset block behind the artwork, like a printed sticker.
                Box(Modifier.matchParentSizeOffset(10.dp).clip(shape).background(style.accent))
                AsyncImage(
                    url = artwork,
                    contentDescription = null,
                    shape = shape,
                    modifier = Modifier.fillMaxSize().shadow(18.dp, shape).clip(shape).background(style.accent),
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                title,
                style = headline(46.sp),
                color = style.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.enter(reveal, 0.3f),
            )
            subtitle?.takeIf(String::isNotBlank)?.let {
                Text(it, style = body(20.sp, FontWeight.Bold), color = style.ink.copy(alpha = 0.85f), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.enter(reveal, 0.36f))
            }
            Spacer(Modifier.height(12.dp))
            Text(caption, style = body(17.sp), color = style.ink.copy(alpha = 0.8f), modifier = Modifier.enter(reveal, 0.44f))
        }
    }
}

private data class RankRow(
    val title: String,
    val subtitle: String,
    val artwork: String?,
)

@Composable
private fun RankingSlide(
    title: String,
    rows: List<RankRow>,
    circle: Boolean,
    style: SlideStyle,
    reveal: Animatable<Float, AnimationVector1D>,
    modifier: Modifier,
) {
    val shape = if (circle) CircleShape else RoundedCornerShape(6.dp)
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(title, style = headline(44.sp), color = style.ink, modifier = Modifier.enter(reveal, 0f))
        Spacer(Modifier.height(28.dp))
        rows.forEachIndexed { position, row ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp).enter(reveal, 0.1f + position * 0.08f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    (position + 1).toString(),
                    style = headline(40.sp, width = 50f),
                    color = style.accent,
                    modifier = Modifier.width(48.dp),
                )
                AsyncImage(
                    url = row.artwork,
                    contentDescription = null,
                    shape = shape,
                    modifier = Modifier.size(if (position == 0) 76.dp else 60.dp).clip(shape).background(style.ink.copy(alpha = 0.12f)),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.title, style = body(if (position == 0) 21.sp else 18.sp, FontWeight.Black), color = style.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (row.subtitle.isNotBlank()) {
                        Text(row.subtitle, style = body(14.sp), color = style.ink.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** The closing chapter: one card with the whole year, captured as an image for sharing. */
@Composable
private fun SummarySlide(
    snapshot: HistoryStatisticsSnapshot,
    year: Int,
    minutes: Long,
    formatter: StatisticsFormatter,
    reveal: Animatable<Float, AnimationVector1D>,
    onExport: suspend (ImageBitmap) -> Boolean,
    modifier: Modifier,
) {
    val card = Pink
    val cardInk = Navy
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    val hero = snapshot.artists.firstOrNull()?.thumbnailUrl ?: snapshot.songs.firstOrNull()?.thumbnailUrl
    Column(modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Text(stringResource(Res.string.rosa_wrapped_outro_title), style = headline(38.sp), color = Color.White, modifier = Modifier.fillMaxWidth().enter(reveal, 0f))
        Text(stringResource(Res.string.rosa_wrapped_outro_body), style = body(16.sp), color = Color.White.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth().enter(reveal, 0.06f))
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .enter(reveal, 0.12f)
                .drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }.clip(RoundedCornerShape(20.dp))
                .background(card)
                .drawBehind { drawCardShapes(cardInk) }
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    url = hero,
                    contentDescription = null,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(118.dp).shadow(10.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).background(Lime),
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(Res.string.rosa_wrapped_brand).uppercase(), style = label(12.sp), color = cardInk)
                    FitText(year.toString(), headline(88.sp, width = 40f), cardInk)
                }
            }
            Spacer(Modifier.height(22.dp))
            Row {
                SummaryColumn(stringResource(Res.string.rosa_wrapped_col_artists), snapshot.artists.take(TOP_COUNT).map { it.name }, cardInk, Modifier.weight(1f))
                Spacer(Modifier.width(14.dp))
                SummaryColumn(stringResource(Res.string.rosa_wrapped_col_songs), snapshot.songs.take(TOP_COUNT).map { it.title }, cardInk, Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Row {
                SummaryStat(stringResource(Res.string.rosa_wrapped_col_minutes), formatter.number(minutes), cardInk, Modifier.weight(1f))
                Spacer(Modifier.width(14.dp))
                SummaryStat(stringResource(Res.string.rosa_wrapped_col_plays), formatter.number(snapshot.totals.playCount.toLong()), cardInk, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(22.dp))
        val shareLabel = stringResource(Res.string.share)
        Row(
            Modifier
                .enter(reveal, 0.3f)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(enabled = !exporting) {
                    exporting = true
                    scope.launch {
                        try {
                            onExport(layer.toImageBitmap())
                        } finally {
                            exporting = false
                        }
                    }
                }.padding(horizontal = 28.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(MetrolistIcons.Outlined.Share, null, tint = Night, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(shareLabel, style = body(17.sp, FontWeight.Black), color = Night)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SummaryColumn(
    title: String,
    lines: List<String>,
    ink: Color,
    modifier: Modifier,
) {
    Column(modifier) {
        Text(title, style = body(13.sp, FontWeight.Bold), color = ink.copy(alpha = 0.75f))
        Spacer(Modifier.height(6.dp))
        lines.forEachIndexed { position, line ->
            Row(Modifier.padding(vertical = 2.dp)) {
                Text("${position + 1}", style = body(15.sp, FontWeight.Black), color = ink, modifier = Modifier.width(18.dp))
                Text(line, style = body(15.sp, FontWeight.Black), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SummaryStat(
    title: String,
    value: String,
    ink: Color,
    modifier: Modifier,
) {
    Column(modifier) {
        Text(title, style = body(13.sp, FontWeight.Bold), color = ink.copy(alpha = 0.75f))
        FitText(value, headline(40.sp, width = 50f), ink)
    }
}

/** One line that shrinks to fit the width, for figures that must never wrap. */
@Composable
private fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text = text,
        style = style.copy(color = color),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = style.fontSize, stepSize = 2.sp),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun flexFamily(
    weight: Int,
    width: Float,
): FontFamily =
    FontFamily(
        Font(
            Res.font.wrapped_flex,
            FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight), FontVariation.width(width)),
        ),
    )

@Composable
private fun headline(
    size: TextUnit,
    width: Float = 75f,
) = TextStyle(
    fontFamily = flexFamily(900, width),
    fontWeight = FontWeight(900),
    fontSize = size,
    lineHeight = 0.95.em,
    letterSpacing = (-0.02).em,
)

@Composable
private fun body(
    size: TextUnit,
    weight: FontWeight = FontWeight.Medium,
) = TextStyle(fontFamily = flexFamily(weight.weight, 100f), fontWeight = weight, fontSize = size, lineHeight = 1.25.em)

@Composable
private fun label(size: TextUnit) =
    TextStyle(fontFamily = flexFamily(800, 100f), fontWeight = FontWeight(800), fontSize = size, letterSpacing = 0.18.em)

@Composable
private fun rememberReveal(): Animatable<Float, AnimationVector1D> {
    val motion = wrappedMotionEnabled()
    val reveal = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(1500, easing = LinearEasing)) }
    return reveal
}

@Composable
private fun rememberCountUp(target: Long): Animatable<Float, AnimationVector1D> {
    val motion = wrappedMotionEnabled()
    val value = remember(target) { Animatable(if (motion) 0f else target.toFloat()) }
    LaunchedEffect(target) { value.animateTo(target.toFloat(), tween(1800, delayMillis = 250, easing = FastOutSlowInEasing)) }
    return value
}

/** Each element rises into place in turn: [delay] is its start within the chapter's reveal, from 0 to 1. */
private fun Modifier.enter(
    reveal: Animatable<Float, AnimationVector1D>,
    delay: Float,
): Modifier =
    graphicsLayer {
        val t = FastOutSlowInEasing.transform(((reveal.value - delay) / 0.3f).coerceIn(0f, 1f))
        alpha = t
        translationY = (1f - t) * 48.dp.toPx()
    }

private fun Modifier.matchParentSizeOffset(offset: Dp): Modifier =
    fillMaxSize().graphicsLayer {
        translationX = offset.toPx()
        translationY = offset.toPx()
    }

/** Accent colors read badly on a light chapter, so text in the accent darkens there. */
private fun Color.darkOn(background: Color): Color = if (background.luminance() > 0.5f && luminance() > 0.35f) Night else this

/** Plural forms take an Int; large totals only need the right ending, which repeats every hundred. */
private fun Long.toPluralCount(): Int = if (this <= Int.MAX_VALUE) toInt() else (this % 100 + 100).toInt()

@Composable
private fun Decoration(
    style: SlideStyle,
    motion: Boolean,
    modifier: Modifier,
) {
    val spin =
        if (motion) {
            rememberInfiniteTransition(label = "decor").animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "spin").value
        } else {
            0f
        }
    val reveal = rememberReveal()
    Canvas(modifier) {
        val grow = FastOutSlowInEasing.transform(reveal.value.coerceIn(0f, 1f))
        when (style.decor) {
            Decor.RINGS -> drawRings(style.accent, grow)
            Decor.BURST -> drawBurst(style.accent, grow, spin)
            Decor.STRIPES -> drawStripes(style.accent, grow)
            Decor.DOTS -> drawDots(style.accent, grow)
            Decor.ARCS -> drawArcs(style.accent, grow, spin)
            Decor.WAVE -> drawWave(style.accent, grow, spin)
        }
    }
}

private fun DrawScope.drawRings(
    color: Color,
    grow: Float,
) {
    val center = Offset(size.width * 1.08f, size.height * 1.04f)
    val stroke = size.minDimension * 0.045f
    repeat(5) { ring ->
        drawCircle(color.copy(alpha = 0.85f - ring * 0.14f), radius = size.minDimension * (0.14f + ring * 0.13f) * grow, center = center, style = Stroke(stroke))
    }
}

private fun DrawScope.drawBurst(
    color: Color,
    grow: Float,
    spin: Float,
) {
    val center = Offset(size.width * 0.98f, size.height * 0.03f)
    val outer = size.minDimension * 0.34f * grow
    val inner = outer * 0.72f
    val points = 14
    val path = Path()
    repeat(points * 2) { step ->
        val radius = if (step % 2 == 0) outer else inner
        val angle = (step * PI / points).toFloat()
        val x = center.x + radius * cos(angle)
        val y = center.y + radius * sin(angle)
        if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    rotate(spin, center) { drawPath(path, color) }
}

private fun DrawScope.drawStripes(
    color: Color,
    grow: Float,
) {
    val band = size.minDimension * 0.07f
    repeat(5) { stripe ->
        val y = size.height * 0.86f + stripe * band * 1.6f - size.height * 0.2f * (1f - grow)
        rotate(-12f, Offset(size.width / 2f, y)) {
            drawRect(color.copy(alpha = 1f - stripe * 0.16f), Offset(-size.width * 0.2f, y), Size(size.width * 1.4f, band))
        }
    }
}

private fun DrawScope.drawDots(
    color: Color,
    grow: Float,
) {
    val step = size.minDimension * 0.09f
    val radius = step * 0.18f * grow
    var y = size.height * 0.88f
    while (y < size.height + step) {
        var x = size.width * 0.55f
        while (x < size.width + step) {
            drawCircle(color.copy(alpha = 0.55f), radius, Offset(x, y))
            x += step
        }
        y += step
    }
}

private fun DrawScope.drawArcs(
    color: Color,
    grow: Float,
    spin: Float,
) {
    val center = Offset(size.width * 0.08f, size.height * 0.93f)
    val stroke = size.minDimension * 0.09f
    repeat(3) { arc ->
        val radius = size.minDimension * (0.22f + arc * 0.17f)
        rotate(spin * (if (arc % 2 == 0) 1f else -1f), center) {
            drawArc(
                color.copy(alpha = 1f - arc * 0.25f),
                startAngle = arc * 40f,
                sweepAngle = 200f * grow,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(stroke),
            )
        }
    }
}

private fun DrawScope.drawWave(
    color: Color,
    grow: Float,
    spin: Float,
) {
    val amplitude = size.minDimension * 0.05f
    val phase = (spin / 360f * 2f * PI).toFloat()
    repeat(3) { line ->
        val base = size.height * (0.06f + line * 0.06f)
        val path = Path()
        var x = 0f
        path.moveTo(0f, base)
        while (x <= size.width * grow) {
            path.lineTo(x, base + amplitude * sin(x / size.width * 4f * PI.toFloat() + phase + line))
            x += 8f
        }
        drawPath(path, color.copy(alpha = 1f - line * 0.25f), style = Stroke(size.minDimension * 0.03f))
    }
}

private fun DrawScope.drawCardShapes(ink: Color) {
    drawCircle(ink.copy(alpha = 0.1f), radius = size.width * 0.42f, center = Offset(size.width * 1.05f, size.height * 0.02f))
    drawCircle(Lime.copy(alpha = 0.55f), radius = size.width * 0.22f, center = Offset(size.width * 0.98f, size.height * 1.02f))
}

/** The hour with the most plays, when there are enough timed plays for it to mean something. */
private fun peakHour(snapshot: HistoryStatisticsSnapshot): Int? {
    if (snapshot.hourly.sumOf { it.playCount } < 20) return null
    return snapshot.hourly.maxByOrNull { it.playCount }?.bucket?.toIntOrNull()?.takeIf { it in 0..23 }
}

/** Gives each chapter the song it is about; the soundtrack can only fetch songs from YouTube Music. */
private fun slideSongs(
    snapshot: HistoryStatisticsSnapshot,
    slides: List<Slide>,
): List<SongItem> {
    val songs = snapshot.songItems.filterNot { it.isLocal || it.id.startsWith("local_") }
    val ranked = snapshot.songs.mapNotNull { group -> songs.firstOrNull { it.id == group.songId } }
    val top = ranked.firstOrNull() ?: songs.firstOrNull() ?: return emptyList()
    val others = ranked.drop(1)

    fun byArtist(position: Int): SongItem? {
        val artist = snapshot.artists.getOrNull(position) ?: return null
        return ranked.firstOrNull { song ->
            song.artists.any { if (artist.id != null) it.id == artist.id else it.name.equals(artist.name, ignoreCase = true) }
        }
    }
    val album = snapshot.albums.firstOrNull()
    return slides.map { slide ->
        when (slide) {
            Slide.INTRO -> others.getOrNull(0)
            Slide.MINUTES -> others.getOrNull(1)
            Slide.TOP_SONG, Slide.TOP_SONGS, Slide.OUTRO -> top
            Slide.TOP_ARTIST -> byArtist(0)
            Slide.TOP_ARTISTS -> byArtist(1)
            Slide.TOP_ALBUM -> album?.let { wanted -> ranked.firstOrNull { it.album?.name.equals(wanted.name, ignoreCase = true) } }
            Slide.PEAK -> others.getOrNull(2)
        } ?: top
    }
}
