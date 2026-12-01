/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.rosa

import com.metrolist.shared.api.YouTubeRepository
import com.metrolist.shared.model.MusicVideoType
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.parseMusicVideoType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.ln

/**
 * Builds recommendations from the YouTube Music radio mix of each seed song. A track scores by how
 * early it sits in each mix and how heavily its seed is played, so songs that several favourites
 * agree on rise to the top, and anything already listened to is left out.
 */
object RosaRecommendations {
    private const val MixDepth = 25
    private const val MaxPerArtist = 2
    private const val MinAgreed = 4

    private val mutex = Mutex()
    private var cachedKey: String? = null
    private var cached: List<SongItem> = emptyList()

    fun cachedFor(seeds: List<SongItem>): List<SongItem>? = if (cachedKey == seeds.key()) cached else null

    suspend fun load(
        seeds: List<SongItem>,
        playedIds: Set<String>,
        repository: YouTubeRepository,
        limit: Int,
    ): List<SongItem> =
        mutex.withLock {
            val key = seeds.key()
            if (key == cachedKey) return@withLock cached
            val result = build(seeds, playedIds, repository, limit)
            // An empty result usually means the network failed, so keep trying on the next visit.
            if (result.isNotEmpty()) {
                cachedKey = key
                cached = result
            }
            result
        }

    private suspend fun build(
        seeds: List<SongItem>,
        playedIds: Set<String>,
        repository: YouTubeRepository,
        limit: Int,
    ): List<SongItem> {
        if (seeds.isEmpty()) return emptyList()
        val mixes =
            coroutineScope {
                seeds.map { seed ->
                    async {
                        try {
                            repository.startRadioQueue(seed.id, playlistId = "RDAMVM${seed.id}").songs
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                }.awaitAll()
            }

        val seedIds = seeds.mapTo(HashSet()) { it.id }
        val seedTitles = seeds.mapTo(HashSet()) { it.matchKey() }
        val scores = HashMap<String, Double>()
        val agreement = HashMap<String, Int>()
        val songs = LinkedHashMap<String, SongItem>()

        mixes.forEachIndexed { seedIndex, mix ->
            // Seeds arrive most played first; earlier seeds weigh more but never drown the rest.
            val seedWeight = 1.0 / (1.0 + ln(1.0 + seedIndex))
            mix
                .asSequence()
                .filter { it.id !in seedIds && it.id !in playedIds }
                .filter { it.isPlainSong() }
                .take(MixDepth)
                .forEachIndexed { position, song ->
                    scores[song.id] = (scores[song.id] ?: 0.0) + seedWeight / (1.0 + position / 5.0)
                    agreement[song.id] = (agreement[song.id] ?: 0) + 1
                    songs.getOrPut(song.id) { song }
                }
        }

        // With enough seeds, keep only tracks that at least two favourites lead to; a single mix is noisy.
        val agreed = songs.values.filter { (agreement[it.id] ?: 0) >= 2 }
        val pool = if (seeds.size >= 3 && agreed.size >= MinAgreed) agreed else songs.values

        val perArtist = HashMap<String, Int>()
        val titles = HashSet(seedTitles)
        return pool
            .sortedWith(
                compareByDescending<SongItem> { (scores[it.id] ?: 0.0) * (1.0 + 0.5 * ((agreement[it.id] ?: 1) - 1)) },
            ).filter { song ->
                val artist = song.artists.firstOrNull()?.let { it.id ?: it.name.lowercase() }
                val title = song.matchKey()
                val allowed = title !in titles && (artist == null || (perArtist[artist] ?: 0) < MaxPerArtist)
                if (allowed) {
                    titles += title
                    if (artist != null) perArtist[artist] = (perArtist[artist] ?: 0) + 1
                }
                allowed
            }.take(limit)
    }

    private fun SongItem.isPlainSong(): Boolean =
        !isUploaded && !isLocal &&
            when (parseMusicVideoType(musicVideoType)) {
                MusicVideoType.UGC, MusicVideoType.LIVE, MusicVideoType.PODCAST_EPISODE -> false
                else -> true
            }

    /** Same song under another upload (video, lyric version) shares title and lead artist. */
    private fun SongItem.matchKey(): String =
        title.lowercase().substringBefore(" (").substringBefore(" [").substringBefore(" - ").trim() +
            "|" + artists.firstOrNull()?.name?.lowercase().orEmpty()

    private fun List<SongItem>.key(): String = joinToString(",") { it.id }
}
