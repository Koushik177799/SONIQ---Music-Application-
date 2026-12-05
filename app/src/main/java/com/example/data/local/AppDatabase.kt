package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.ListeningHistoryItem
import com.example.data.model.Playlist
import com.example.data.model.Track
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY dateAdded DESC")
    fun getAllTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoriteTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE isDownloaded = 1 ORDER BY dateAdded DESC")
    fun getDownloadedTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: String): Track?

    @Query("SELECT * FROM tracks")
    suspend fun getAllTracksList(): List<Track>

    @Query("SELECT id FROM tracks WHERE isFavorite = 1")
    suspend fun getFavoriteTrackIds(): List<String>

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%' OR album LIKE '%' || :query || '%' OR lyrics LIKE '%' || :query || '%'")
    fun searchTracks(query: String): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<Track>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: Track)

    @Update
    suspend fun updateTrack(track: Track)

    @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :trackId")
    suspend fun setFavorite(trackId: String, isFavorite: Boolean)

    @Query("UPDATE tracks SET isDownloaded = :isDownloaded, localFilePath = :filePath WHERE id = :trackId")
    suspend fun setDownloaded(trackId: String, isDownloaded: Boolean, filePath: String?)

    @Query("UPDATE tracks SET isDownloaded = 0, localFilePath = NULL")
    suspend fun clearAllDownloadedFlags()

    @Query("UPDATE tracks SET playCount = playCount + 1 WHERE id = :trackId")
    suspend fun incrementPlayCount(trackId: String)

    @Query("UPDATE tracks SET coverUrl = :coverUrl WHERE id = :trackId")
    suspend fun updateTrackCoverUrl(trackId: String, coverUrl: String)

    @Query("UPDATE tracks SET coverUrl = :coverUrl WHERE album = :album")
    suspend fun updateAlbumCoverUrl(album: String, coverUrl: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: String): Playlist?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist)

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylistById(id: String)
}

@Dao
interface CustomPresetDao {
    @Query("SELECT * FROM custom_presets ORDER BY name ASC")
    fun getAllPresets(): Flow<List<CustomEqualizerPreset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomEqualizerPreset)

    @Delete
    suspend fun deletePreset(preset: CustomEqualizerPreset)

    @Query("DELETE FROM custom_presets WHERE id = :id")
    suspend fun deletePresetById(id: String)

    @Query("SELECT * FROM custom_presets WHERE id = :id")
    suspend fun getPresetById(id: String): CustomEqualizerPreset?

    @Query("UPDATE custom_presets SET name = :newName WHERE id = :id")
    suspend fun updatePresetName(id: String, newName: String)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM listening_history ORDER BY timestamp DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<ListeningHistoryItem>>

    @Insert
    suspend fun insertHistory(item: ListeningHistoryItem)

    @Query("DELETE FROM listening_history")
    suspend fun clearHistory()
}

@Database(
    entities = [
        Track::class,
        Playlist::class,
        CustomEqualizerPreset::class,
        ListeningHistoryItem::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun customPresetDao(): CustomPresetDao
    abstract fun historyDao(): HistoryDao
}
