package com.example

import com.example.data.audio.TrackSorter
import com.example.data.model.HomeSortOption
import com.example.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackSorterAndOrderTest {

    private fun track(
        id: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        dateAdded: Long
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        audioUrl = "/music/$id.mp3",
        coverUrl = "",
        dateAdded = dateAdded
    )

    private val sampleTracks = listOf(
        track("t1", "Gamma", "Zed", "Bravo Album", 240_000L, 100L),
        track("t2", "Alpha", "Aaron", "Charlie Album", 120_000L, 300L),
        track("t3", "Beta", "Mia", "Alpha Album", 180_000L, 200L)
    )

    @Test
    fun testAllTenSortOptionsExistWithExactNames() {
        val names = HomeSortOption.entries.map { it.displayName }
        assertEquals(10, names.size)
        assertEquals(
            listOf(
                "Recently Added",
                "Recently Played",
                "Song Name (A\u2013Z)",
                "Song Name (Z\u2013A)",
                "Artist Name (A\u2013Z)",
                "Artist Name (Z\u2013A)",
                "Album Name (A\u2013Z)",
                "Duration (Shortest First)",
                "Duration (Longest First)",
                "Custom Order"
            ),
            names
        )
    }

    @Test
    fun testEachSortOptionProducesExpectedOrderWithoutDropsOrDuplicates() {
        assertEquals(
            listOf("t2", "t3", "t1"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.RECENTLY_ADDED).map { it.id }
        )
        assertEquals(
            listOf("t1", "t3", "t2"),
            TrackSorter.sortTracks(
                sampleTracks,
                HomeSortOption.RECENTLY_PLAYED,
                recentHistoryTrackIds = listOf("t1", "t3", "t1")
            ).map { it.id }
        )
        assertEquals(
            listOf("t2", "t3", "t1"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.TITLE_ASC).map { it.id }
        )
        assertEquals(
            listOf("t1", "t3", "t2"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.TITLE_DESC).map { it.id }
        )
        assertEquals(
            listOf("t2", "t3", "t1"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.ARTIST_ASC).map { it.id }
        )
        assertEquals(
            listOf("t1", "t3", "t2"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.ARTIST_DESC).map { it.id }
        )
        assertEquals(
            listOf("t3", "t1", "t2"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.ALBUM_ASC).map { it.id }
        )
        assertEquals(
            listOf("t2", "t3", "t1"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.DURATION_ASC).map { it.id }
        )
        assertEquals(
            listOf("t1", "t3", "t2"),
            TrackSorter.sortTracks(sampleTracks, HomeSortOption.DURATION_DESC).map { it.id }
        )
        assertEquals(
            listOf("t3", "t1", "t2"),
            TrackSorter.sortTracks(
                sampleTracks,
                HomeSortOption.CUSTOM_ORDER,
                customOrderIds = listOf("t3", "t1")
            ).map { it.id }
        )
    }

    @Test
    fun testSortDeduplicatesDuplicateInputIds() {
        val dupInput = sampleTracks + sampleTracks.first()
        val sorted = TrackSorter.sortTracks(dupInput, HomeSortOption.TITLE_ASC)
        assertEquals(3, sorted.size)
        assertEquals(3, sorted.map { it.id }.distinct().size)
    }

    @Test
    fun testCustomOrderReconciliationMoveAndStep() {
        val reconciled = TrackSorter.reconcileCustomOrder(
            existingOrderIds = listOf("t3", "stale_id", "t3", "t1"),
            currentTracks = sampleTracks
        )
        assertEquals(listOf("t3", "t1", "t2"), reconciled)

        val movedDrag = TrackSorter.moveTrack(reconciled, 2, 0)
        assertEquals(listOf("t2", "t3", "t1"), movedDrag)

        val movedStepDown = TrackSorter.moveTrackStep(movedDrag, "t2", +1)
        assertEquals(listOf("t3", "t2", "t1"), movedStepDown)

        val movedStepClamped = TrackSorter.moveTrackStep(movedStepDown, "t1", +5)
        assertEquals(listOf("t3", "t2", "t1"), movedStepClamped)
        assertTrue(movedStepClamped.distinct().size == sampleTracks.size)
    }

    @Test
    fun testBidirectionalAscendingOverrideOnAnySortOption() {
        val recentDesc = TrackSorter.sortTracks(
            sampleTracks,
            HomeSortOption.RECENTLY_ADDED,
            ascendingOverride = false
        ).map { it.id }
        assertEquals(listOf("t2", "t3", "t1"), recentDesc)

        val recentAsc = TrackSorter.sortTracks(
            sampleTracks,
            HomeSortOption.RECENTLY_ADDED,
            ascendingOverride = true
        ).map { it.id }
        assertEquals(listOf("t1", "t3", "t2"), recentAsc)

        val titleAsc = TrackSorter.sortTracks(
            sampleTracks,
            HomeSortOption.TITLE_ASC,
            ascendingOverride = true
        ).map { it.id }
        assertEquals(listOf("t2", "t3", "t1"), titleAsc)

        val titleDesc = TrackSorter.sortTracks(
            sampleTracks,
            HomeSortOption.TITLE_ASC,
            ascendingOverride = false
        ).map { it.id }
        assertEquals(listOf("t1", "t3", "t2"), titleDesc)
    }
}
