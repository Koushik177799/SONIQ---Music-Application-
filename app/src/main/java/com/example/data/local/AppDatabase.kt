package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.ExcludedAudioEntity
import com.example.data.model.IgnoredDuplicateGroupEntity
import com.example.data.model.ListeningHistoryItem
import com.example.data.model.Playlist
import com.example.data.model.ScanHistoryEntity
import com.example.data.model.Track
import com.example.data.model.UserAudioOverrideEntity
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

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCount(): Int

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%' OR album LIKE '%' || :query || '%' OR lyrics LIKE '%' || :query || '%' LIMIT 250")
    fun searchTracks(query: String): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<Track>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: Track)

    @Update
    suspend fun updateTrack(track: Track)

    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteTrackById(trackId: String)

    @Query("DELETE FROM tracks WHERE id IN (:trackIds)")
    suspend fun deleteTracksByIds(trackIds: List<String>)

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

    @Query("UPDATE tracks SET coverUrl = :coverUrl WHERE album = :album AND (artist = :artist OR albumArtist = :artist)")
    suspend fun updateAlbumCoverUrlByArtist(album: String, artist: String, coverUrl: String)

    @Query("SELECT * FROM tracks WHERE album = :album")
    suspend fun getTracksByAlbum(album: String): List<Track>

    @Query("SELECT * FROM tracks WHERE coverUrl = :coverUrl")
    suspend fun getTracksByCoverUrl(coverUrl: String): List<Track>

    @Query("UPDATE tracks SET title = :title, artist = :artist, album = :album, genre = :genre, releaseYear = :year, coverUrl = :coverUrl WHERE id = :trackId")
    suspend fun updateTrackMetadata(
        trackId: String,
        title: String,
        artist: String,
        album: String,
        genre: String,
        year: Int,
        coverUrl: String
    )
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

@Dao
interface ExcludedAudioDao {
    @Query("SELECT * FROM excluded_audio ORDER BY dateDetected DESC")
    fun getAllExcludedAudio(): Flow<List<ExcludedAudioEntity>>

    @Query("SELECT * FROM excluded_audio")
    suspend fun getAllExcludedAudioList(): List<ExcludedAudioEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExcludedAudio(items: List<ExcludedAudioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSingleExcludedAudio(item: ExcludedAudioEntity)

    @Query("DELETE FROM excluded_audio WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM excluded_audio")
    suspend fun clearAll()
}

@Dao
interface UserAudioOverrideDao {
    @Query("SELECT * FROM user_audio_overrides")
    fun getAllOverrides(): Flow<List<UserAudioOverrideEntity>>

    @Query("SELECT * FROM user_audio_overrides")
    suspend fun getAllOverridesList(): List<UserAudioOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: UserAudioOverrideEntity)

    @Query("DELETE FROM user_audio_overrides WHERE trackId = :trackId")
    suspend fun deleteOverride(trackId: String)
}

@Dao
interface IgnoredDuplicateDao {
    @Query("SELECT * FROM ignored_duplicate_groups")
    fun getAllIgnoredGroups(): Flow<List<IgnoredDuplicateGroupEntity>>

    @Query("SELECT * FROM ignored_duplicate_groups")
    suspend fun getAllIgnoredGroupsList(): List<IgnoredDuplicateGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun ignoreGroup(entity: IgnoredDuplicateGroupEntity)

    @Query("DELETE FROM ignored_duplicate_groups WHERE groupSignature = :signature")
    suspend fun unignoreGroup(signature: String)
}

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 1")
    fun getLatestScanHistory(): Flow<ScanHistoryEntity?>

    @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT 20")
    fun getAllScanHistory(): Flow<List<ScanHistoryEntity>>

    @Insert
    suspend fun insertScanHistory(history: ScanHistoryEntity)
}

@Database(
    entities = [
        Track::class,
        Playlist::class,
        CustomEqualizerPreset::class,
        ListeningHistoryItem::class,
        ExcludedAudioEntity::class,
        UserAudioOverrideEntity::class,
        IgnoredDuplicateGroupEntity::class,
        ScanHistoryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun customPresetDao(): CustomPresetDao
    abstract fun historyDao(): HistoryDao
    abstract fun excludedAudioDao(): ExcludedAudioDao
    abstract fun userAudioOverrideDao(): UserAudioOverrideDao
    abstract fun ignoredDuplicateDao(): IgnoredDuplicateDao
    abstract fun scanHistoryDao(): ScanHistoryDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN fileChecksum TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN audioFingerprint TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN mimeType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE tracks ADD COLUMN isMusicFlag INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE tracks ADD COLUMN albumArtist TEXT NOT NULL DEFAULT ''")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `excluded_audio` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `localFilePath` TEXT NOT NULL,
                        `folderPath` TEXT NOT NULL,
                        `folderName` TEXT NOT NULL,
                        `fileFormat` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `bitrateKbps` INTEGER NOT NULL,
                        `sampleRateHz` INTEGER NOT NULL,
                        `bitDepth` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `exclusionReason` TEXT NOT NULL,
                        `mediaStoreFlagsSummary` TEXT NOT NULL,
                        `isAutoExcluded` INTEGER NOT NULL,
                        `dateDetected` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_audio_overrides` (
                        `trackId` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `decision` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ignored_duplicate_groups` (
                        `groupSignature` TEXT NOT NULL,
                        `ignoredAt` INTEGER NOT NULL,
                        PRIMARY KEY(`groupSignature`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scan_history` (
                        `scanId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `totalFilesScanned` INTEGER NOT NULL,
                        `genuineMusicFound` INTEGER NOT NULL,
                        `ringtonesExcluded` INTEGER NOT NULL,
                        `notificationsExcluded` INTEGER NOT NULL,
                        `alarmsExcluded` INTEGER NOT NULL,
                        `systemSoundsExcluded` INTEGER NOT NULL,
                        `voiceRecordingsExcluded` INTEGER NOT NULL,
                        `shortClipsExcluded` INTEGER NOT NULL,
                        `folderExcluded` INTEGER NOT NULL,
                        `duplicatesDetected` INTEGER NOT NULL,
                        `unsupportedFiles` INTEGER NOT NULL,
                        `missingMetadataFiles` INTEGER NOT NULL,
                        `scanDurationMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_dateAdded` ON `tracks` (`dateAdded`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_title` ON `tracks` (`title`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_artist` ON `tracks` (`artist`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_album` ON `tracks` (`album`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_folderPath` ON `tracks` (`folderPath`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_genre` ON `tracks` (`genre`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_isFavorite_dateAdded` ON `tracks` (`isFavorite`, `dateAdded`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_isDownloaded_dateAdded` ON `tracks` (`isDownloaded`, `dateAdded`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlists_createdAt` ON `playlists` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_history_timestamp` ON `listening_history` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_history_trackId` ON `listening_history` (`trackId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_excluded_audio_dateDetected` ON `excluded_audio` (`dateDetected`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_excluded_audio_categoryName` ON `excluded_audio` (`categoryName`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tracks ADD COLUMN albumId INTEGER NOT NULL DEFAULT -1")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "soniq_local_database.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
