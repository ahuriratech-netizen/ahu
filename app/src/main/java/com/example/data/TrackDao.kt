package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM music_tracks ORDER BY timestamp DESC")
    fun getAllTracksFlow(): Flow<List<MusicTrack>>

    @Query("SELECT * FROM music_tracks ORDER BY popularityScore DESC")
    fun getTrendingTracksFlow(): Flow<List<MusicTrack>>

    @Query("SELECT * FROM music_tracks WHERE id = :id")
    suspend fun getTrackById(id: Long): MusicTrack?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: MusicTrack): Long

    @Update
    suspend fun updateTrack(track: MusicTrack)

    @Delete
    suspend fun deleteTrack(track: MusicTrack)

    @Query("DELETE FROM music_tracks")
    suspend fun clearAllTracks()
}
