package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class TrackRepository(private val trackDao: TrackDao) {

    val allTracks: Flow<List<MusicTrack>> = trackDao.getAllTracksFlow()
    val trendingTracks: Flow<List<MusicTrack>> = trackDao.getTrendingTracksFlow()

    suspend fun getTrackById(id: Long): MusicTrack? = trackDao.getTrackById(id)

    suspend fun insertTrack(track: MusicTrack): Long = trackDao.insertTrack(track)

    suspend fun updateTrack(track: MusicTrack) = trackDao.updateTrack(track)

    suspend fun deleteTrack(track: MusicTrack) = trackDao.deleteTrack(track)

    suspend fun populateSamples() {
        val tracks = trackDao.getAllTracksFlow().firstOrNull()
        if (tracks.isNullOrEmpty()) {
            val sample1 = MusicTrack(
                title = "Cyber Radiance",
                artist = "Neon Void",
                genre = "Synthwave",
                description = "An energetic futuristic synthwave journey exploring neon cyberpunk skylines with soaring leads.",
                lyrics = "[Verse 1]\nNeon lights in the virtual night\nSailing high in the digital flight\n\n[Chorus]\nFly with me through the lines of code\nThis electric highway is our road\n\n[Guitar Solo Synth Instrumental]",
                durationSeconds = 192,
                albumArtColorHex = "#7209B7",
                likes = 1432,
                plays = 24810,
                popularityScore = 84.5f,
                aiReview = "Fascinating energy capture. The lead synthesizer carries a bold 80s aesthetic. The algorithm recommends this for Late Night Highway driving lists.",
                aiTags = "#synthwave,#cyberpunk,#retro80s"
            )

            val sample2 = MusicTrack(
                title = "Pacific Drift",
                artist = "Soda Dreamer",
                genre = "Lo-Fi Breeze",
                description = "Chilled lo-fi beats with vintage vinyl cracks, perfect for late night studying and relaxed atmospheres.",
                lyrics = "[Chilled Instrumental with Jazzy Electric Piano Chord Chops and Ocean Wave Ambient Noise]",
                durationSeconds = 145,
                albumArtColorHex = "#00F5D4",
                likes = 2409,
                plays = 52310,
                popularityScore = 91.2f,
                aiReview = "Excellent harmonic progression. The soft crackle of vinyl combined with the sea waves sample sets an immersive calming ambience.",
                aiTags = "#lofi,#chillout,#relaxing"
            )

            val sample3 = MusicTrack(
                title = "Quantum Echo",
                artist = "Hologram DJ",
                genre = "Techno Electro",
                description = "Deep punching sub-bass, driving industrial patterns, and atmospheric cyber loops that keep listeners hypnotized.",
                lyrics = "[Vocal Loop]\nInto the machine...\nLose control of reality...\n\n[Drop - heavy kick, cyber sound design]",
                durationSeconds = 210,
                albumArtColorHex = "#F72585",
                likes = 981,
                plays = 11984,
                popularityScore = 75.8f,
                aiReview = "Heavy rhythmic drive. The industrial accents are extremely sharp. The algorithm flags this track for peak festival dynamic lists.",
                aiTags = "#techno,#electro,#industrial"
            )

            trackDao.insertTrack(sample1)
            trackDao.insertTrack(sample2)
            trackDao.insertTrack(sample3)
        }
    }
}
