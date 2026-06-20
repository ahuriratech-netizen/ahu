package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "music_tracks")
data class MusicTrack(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val genre: String,
    val description: String,
    val lyrics: String = "",
    val durationSeconds: Int = 180,
    val albumArtColorHex: String = "#FF7209B7", // Store custom thematic hex
    val audioDataPath: String? = null, // URI or local recording path
    val isSynthGenerated: Boolean = false,
    val synthPatternJson: String? = null,
    val likes: Int = 0,
    val plays: Int = 0,
    val popularityScore: Float = 50f, // Algorithm health ranking out of 100
    val timestamp: Long = System.currentTimeMillis(),
    val aiReview: String? = null,
    val aiTags: String? = null, // Comma-separated tags
    val promoBoost: Float = 1.0f // Slider value
)
