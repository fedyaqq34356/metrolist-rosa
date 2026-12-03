/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.ui.components.images.AsyncImage
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.LocalStartupPresentation
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.rosa.RosaLocalTracks
import com.metrolist.android.rosa.RosaMyTracksHeader
import com.metrolist.android.rosa.RosaTrackEditor
import com.metrolist.android.rosa.rememberRosaTrackImporter
import com.metrolist.android.ui.component.tabContentTopPadding
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.toSongItem
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.history_empty
import com.metrolist.shared.generated.resources.recently_played
import com.metrolist.shared.generated.resources.rosa_my_tracks
import com.metrolist.shared.generated.resources.rosa_recommended
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.settings.LibraryFilterType
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.components.SongListItem
import com.metrolist.shared.ui.navigation.LocalRootContentActive
import com.metrolist.shared.ui.rosa.RosaRecommendations
import com.metrolist.shared.ui.rosa.RosaWrappedBanner
import com.metrolist.shared.ui.rosa.rosaWrappedBannerDue
import com.metrolist.shared.ui.screens.HomeShelf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

private const val RecentSongCount = 6
private const val SeedWindow = 300
private const val SeedCount = 8
private const val RecommendedCount = 8

/** Small, dim row of covers under the history: there when wanted, easy to ignore. */
@Composable
private fun QuietRecommendations(
    title: String,
    songs: List<SongItem>,
    currentId: String?,
    onPlay: (Int) -> Unit,
    onShowMenu: (SongItem) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.38f),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 10.dp),
        ) {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                val current = song.id == currentId
                Column(
                    modifier =
                        Modifier
                            .width(64.dp)
                            .alpha(if (current) 1f else 0.8f)
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { onPlay(index) }, onLongClick = { onShowMenu(song) }),
                ) {
                    AsyncImage(
                        url = song.previewThumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Text(
                        text = song.title,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = Color.White.copy(alpha = if (current) 0.9f else 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        text = song.artists.joinToString { it.displayName },
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = Color.White.copy(alpha = 0.35f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun HomeScreen(
    onNavigateToAlbum: (String) -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToPlaylist: (String, String?) -> Unit = { _, _ -> },
    onNavigateToPodcast: (String) -> Unit = {},
    onNavigateToRecognition: () -> Unit = {},
    onNavigateToWrapped: () -> Unit = {},
    onNavigateToBrowse: (String, String?, String) -> Unit = { _, _, _ -> },
    onNavigateToVideoBrowse: (String, String?, String) -> Unit = onNavigateToBrowse,
    onNavigateToHomeSection: (HomeShelf) -> Unit = {},
    onNavigateToLibrary: (LibraryFilterType?) -> Unit = {},
    floatingActionsBottomInset: State<Dp>,
    scrollToTopEvents: Flow<Long> = emptyFlow(),
) {
    val rootActive = LocalRootContentActive.current
    val startupPresentation = LocalStartupPresentation.current
    SideEffect { startupPresentation?.homeCacheReady = true }
    val playerConnection = LocalPlayerConnection.current
    val currentSong = playerConnection?.currentSong?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }
    val isPlaying = playerConnection?.isPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val database: MusicDatabase = koinInject()
    val recentSongs by remember(database) {
        database
            .dao()
            .recentlyPlayedSongs(RecentSongCount)
            .map { songs -> songs.map { it.toSongItem() } }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val title = stringResource(Res.string.recently_played)
    val recommendedTitle = stringResource(Res.string.rosa_recommended)
    val seeds by remember(database) {
        database
            .dao()
            .listeningSeedSongs(window = SeedWindow, limit = SeedCount)
            .map { songs -> songs.map { it.toSongItem() }.filterNot { RosaLocalTracks.isLocalTrack(it.id) } }
            .distinctUntilChanged { old, new -> old.map { it.id } == new.map { it.id } }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    var recommended by remember { mutableStateOf<List<SongItem>>(emptyList()) }
    LaunchedEffect(seeds) {
        if (seeds.isEmpty()) return@LaunchedEffect
        RosaRecommendations.cachedFor(seeds)?.let {
            recommended = it
            return@LaunchedEffect
        }
        val played = database.dao().playedSongIds().toHashSet()
        val fresh = RosaRecommendations.load(seeds, played, GlobalYouTubeRepository.instance, RecommendedCount)
        if (fresh.isNotEmpty()) recommended = fresh
    }

    val listState = rememberLazyListState()
    var lastScrollToTopEvent by rememberSaveable { mutableLongStateOf(-1L) }
    LaunchedEffect(scrollToTopEvents) {
        scrollToTopEvents.collect { event ->
            if (event != lastScrollToTopEvent) {
                lastScrollToTopEvent = event
                listState.scrollToItem(0)
            }
        }
    }

    var selectedMenuItem by remember { mutableStateOf<YTItem?>(null) }
    val localTracks by remember(database) { database.dao().rosaLocalTracks() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val localSongs = remember(localTracks) { localTracks.map { it.toSongItem() } }
    val localTitle = stringResource(Res.string.rosa_my_tracks)
    val showWrappedBanner = remember { rosaWrappedBannerDue() }
    var editingTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    val importTracks = rememberRosaTrackImporter(database) { editingTrackId = it }

    LazyColumn(
        state = listState,
        contentPadding =
            PaddingValues(
                top = tabContentTopPadding() + 8.dp,
                bottom = LocalMiniPlayerBottomInset.current + 16.dp,
            ),
        modifier =
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { startupPresentation?.homeLaidOut = true },
    ) {
        if (showWrappedBanner) {
            item(key = "wrapped_banner") {
                RosaWrappedBanner(onClick = onNavigateToWrapped, modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 14.dp))
            }
        }
        item(key = "recent_title") {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp,
                color = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp),
            )
        }
        if (recentSongs.isEmpty()) {
            item(key = "recent_empty") {
                Text(
                    text = stringResource(Res.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        itemsIndexed(recentSongs, key = { _, song -> "recent_${song.id}" }) { index, song ->
            SongListItem(
                song = song,
                onClick = { playerConnection?.playQueue(recentSongs, startIndex = index, queueTitle = title) },
                onShowMenu = { selectedMenuItem = song },
                isCurrent = currentSong.value?.id == song.id,
                isPlaying = isPlaying.value,
                showThumbnail = true,
                onArtistClick = onNavigateToArtist,
                onAlbumClick = onNavigateToAlbum,
                modifier =
                    Modifier
                        .animateItem()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.035f)),
            )
        }
        item(key = "local_title") {
            RosaMyTracksHeader(empty = localSongs.isEmpty(), onAdd = importTracks)
        }
        itemsIndexed(localSongs, key = { _, song -> "local_${song.id}" }) { index, song ->
            SongListItem(
                song = song,
                onClick = { playerConnection?.playQueue(localSongs, startIndex = index, queueTitle = localTitle) },
                onShowMenu = { editingTrackId = song.id },
                isCurrent = currentSong.value?.id == song.id,
                isPlaying = isPlaying.value,
                showThumbnail = true,
                clickableMetadata = false,
                modifier =
                    Modifier
                        .animateItem()
                        .padding(horizontal = 12.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.035f)),
            )
        }
        item(key = "recommended") {
            AnimatedVisibility(
                visible = recommended.isNotEmpty(),
                enter = fadeIn(tween(900)) + expandVertically(tween(600)),
                exit = fadeOut(tween(400)) + shrinkVertically(tween(400)),
            ) {
                QuietRecommendations(
                    title = recommendedTitle,
                    songs = recommended,
                    currentId = currentSong.value?.id,
                    onPlay = { index -> playerConnection?.playQueue(recommended, startIndex = index, queueTitle = recommendedTitle) },
                    onShowMenu = { selectedMenuItem = it },
                )
            }
        }
    }

    editingTrackId?.let { id ->
        localTracks.firstOrNull { it.id == id }?.let { track ->
            RosaTrackEditor(database = database, song = track, onDismiss = { editingTrackId = null })
        }
    }

    HomeItemMenu(
        selectedItem = selectedMenuItem,
        onDismiss = { selectedMenuItem = null },
        onNavigateToAlbum = onNavigateToAlbum,
        onNavigateToArtist = onNavigateToArtist,
        onNavigateToPodcast = onNavigateToPodcast,
        onSongMetadataUpdated = {},
        active = rootActive,
    )
}
