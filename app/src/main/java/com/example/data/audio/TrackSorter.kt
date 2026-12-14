package com.example.data.audio

import com.example.data.model.HomeSortOption
import com.example.data.model.Track

/**
 * Pure deterministic song sorting and custom-order reconciliation utility for SONIQ.
 * Guarantees no dropped tracks and no duplicate entries across all sort modes.
 */
object TrackSorter {

    private val CASE_INSENSITIVE = String.CASE_INSENSITIVE_ORDER

    private val RECENTLY_ADDED_COMPARATOR =
        compareByDescending<Track> { it.dateAdded }
            .thenBy(CASE_INSENSITIVE) { it.title }

    private val TITLE_ASC_COMPARATOR =
        compareBy<Track, String>(CASE_INSENSITIVE) { it.title }
            .thenBy(CASE_INSENSITIVE) { it.artist }

    private val TITLE_DESC_COMPARATOR =
        compareByDescending<Track, String>(CASE_INSENSITIVE) { it.title }
            .thenByDescending(CASE_INSENSITIVE) { it.artist }

    private val ARTIST_ASC_COMPARATOR =
        compareBy<Track, String>(CASE_INSENSITIVE) { it.artist }
            .thenBy(CASE_INSENSITIVE) { it.title }

    private val ARTIST_DESC_COMPARATOR =
        compareByDescending<Track, String>(CASE_INSENSITIVE) { it.artist }
            .thenBy(CASE_INSENSITIVE) { it.title }

    private val ALBUM_ASC_COMPARATOR =
        compareBy<Track, String>(CASE_INSENSITIVE) { it.album }
            .thenBy(CASE_INSENSITIVE) { it.title }

    private val DURATION_ASC_COMPARATOR =
        compareBy<Track> { it.durationMs }
            .thenBy(CASE_INSENSITIVE) { it.title }

    private val DURATION_DESC_COMPARATOR =
        compareByDescending<Track> { it.durationMs }
            .thenBy(CASE_INSENSITIVE) { it.title }

    fun sortTracks(
        tracks: List<Track>,
        option: HomeSortOption,
        recentHistoryTrackIds: List<String> = emptyList(),
        customOrderIds: List<String> = emptyList(),
        ascendingOverride: Boolean? = null
    ): List<Track> {
        if (tracks.isEmpty()) return emptyList()
        val uniqueTracks = if (tracks.size == 1) tracks else tracks.distinctBy { it.id }

        val baseSorted = when (option) {
            HomeSortOption.RECENTLY_ADDED -> uniqueTracks.sortedWith(RECENTLY_ADDED_COMPARATOR)

            HomeSortOption.RECENTLY_PLAYED -> {
                val trackById = uniqueTracks.associateBy { it.id }
                val seen = HashSet<String>(uniqueTracks.size)
                val ordered = ArrayList<Track>(uniqueTracks.size)

                for (id in recentHistoryTrackIds) {
                    val track = trackById[id]
                    if (track != null && seen.add(track.id)) {
                        ordered.add(track)
                    }
                }

                val remaining = uniqueTracks
                    .filter { it.id !in seen }
                    .sortedWith(RECENTLY_ADDED_COMPARATOR)
                ordered.addAll(remaining)
                ordered
            }

            HomeSortOption.TITLE_ASC -> uniqueTracks.sortedWith(TITLE_ASC_COMPARATOR)

            HomeSortOption.TITLE_DESC -> uniqueTracks.sortedWith(TITLE_DESC_COMPARATOR)

            HomeSortOption.ARTIST_ASC -> uniqueTracks.sortedWith(ARTIST_ASC_COMPARATOR)

            HomeSortOption.ARTIST_DESC -> uniqueTracks.sortedWith(ARTIST_DESC_COMPARATOR)

            HomeSortOption.ALBUM_ASC -> uniqueTracks.sortedWith(ALBUM_ASC_COMPARATOR)

            HomeSortOption.DURATION_ASC -> uniqueTracks.sortedWith(DURATION_ASC_COMPARATOR)

            HomeSortOption.DURATION_DESC -> uniqueTracks.sortedWith(DURATION_DESC_COMPARATOR)

            HomeSortOption.CUSTOM_ORDER -> {
                val trackById = uniqueTracks.associateBy { it.id }
                val seen = HashSet<String>(uniqueTracks.size)
                val ordered = ArrayList<Track>(uniqueTracks.size)

                for (id in customOrderIds) {
                    val track = trackById[id]
                    if (track != null && seen.add(track.id)) {
                        ordered.add(track)
                    }
                }

                val remaining = uniqueTracks
                    .filter { it.id !in seen }
                    .sortedWith(RECENTLY_ADDED_COMPARATOR)
                ordered.addAll(remaining)
                ordered
            }
        }

        if (ascendingOverride == null) return baseSorted
        val naturallyAscending = when (option) {
            HomeSortOption.TITLE_ASC,
            HomeSortOption.ARTIST_ASC,
            HomeSortOption.ALBUM_ASC,
            HomeSortOption.DURATION_ASC,
            HomeSortOption.CUSTOM_ORDER -> true
            HomeSortOption.RECENTLY_ADDED,
            HomeSortOption.RECENTLY_PLAYED,
            HomeSortOption.TITLE_DESC,
            HomeSortOption.ARTIST_DESC,
            HomeSortOption.DURATION_DESC -> false
        }
        return if (ascendingOverride == naturallyAscending) baseSorted else baseSorted.reversed()
    }

    fun reconcileCustomOrder(
        existingOrderIds: List<String>,
        currentTracks: List<Track>
    ): List<String> {
        val uniqueTracks = currentTracks.distinctBy { it.id }
        val validIds = uniqueTracks.mapTo(HashSet(uniqueTracks.size)) { it.id }
        val result = ArrayList<String>(uniqueTracks.size)
        val seen = HashSet<String>(uniqueTracks.size)

        for (id in existingOrderIds) {
            if (id in validIds && seen.add(id)) {
                result.add(id)
            }
        }

        val defaultRemaining = uniqueTracks
            .filter { it.id !in seen }
            .sortedWith(RECENTLY_ADDED_COMPARATOR)
        for (track in defaultRemaining) {
            if (seen.add(track.id)) {
                result.add(track.id)
            }
        }
        return result
    }

    fun moveTrack(orderIds: List<String>, fromIndex: Int, toIndex: Int): List<String> {
        val deduped = orderIds.distinct()
        if (fromIndex !in deduped.indices || toIndex !in deduped.indices || fromIndex == toIndex) {
            return deduped
        }
        val mutable = deduped.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun moveTrackStep(orderIds: List<String>, trackId: String, delta: Int): List<String> {
        val deduped = orderIds.distinct()
        val currentIndex = deduped.indexOf(trackId)
        if (currentIndex < 0) return deduped
        val targetIndex = (currentIndex + delta).coerceIn(0, deduped.lastIndex)
        return moveTrack(deduped, currentIndex, targetIndex)
    }
}
