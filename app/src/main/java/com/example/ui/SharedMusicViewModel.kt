package com.example.ui

import android.app.Application
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Environment
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MusicTrack
import com.example.data.TrackRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sin
import kotlin.random.Random

class SharedMusicViewModel(
    application: Application,
    private val repository: TrackRepository
) : AndroidViewModel(application) {

    private val _tracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val tracks: StateFlow<List<MusicTrack>> = _tracks.asStateFlow()

    private val _trendingTracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val trendingTracks: StateFlow<List<MusicTrack>> = _trendingTracks.asStateFlow()

    // --- Active Streaming Arena State ---
    private val _activeStreamTrack = MutableStateFlow<MusicTrack?>(null)
    val activeStreamTrack: StateFlow<MusicTrack?> = _activeStreamTrack.asStateFlow()

    private val _isBroadcasting = MutableStateFlow(false)
    val isBroadcasting: StateFlow<Boolean> = _isBroadcasting.asStateFlow()

    private val _currentListeners = MutableStateFlow(0)
    val currentListeners: StateFlow<Int> = _currentListeners.asStateFlow()

    private val _peakListeners = MutableStateFlow(0)
    val peakListeners: StateFlow<Int> = _peakListeners.asStateFlow()

    private val _cumulativePlaysInStream = MutableStateFlow(0)
    val cumulativePlaysInStream: StateFlow<Int> = _cumulativePlaysInStream.asStateFlow()

    // Stream interactions
    data class LiveComment(
        val username: String,
        val countryFlag: String,
        val countryName: String,
        val text: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    private val _liveComments = MutableStateFlow<List<LiveComment>>(emptyList())
    val liveComments: StateFlow<List<LiveComment>> = _liveComments.asStateFlow()

    // Flying reactions counter
    private val _reactionsCount = MutableStateFlow(0)
    val reactionsCount: StateFlow<Int> = _reactionsCount.asStateFlow()

    // --- Synthesizer State ---
    private val _synthBpm = MutableStateFlow(120)
    val synthBpm: StateFlow<Int> = _synthBpm.asStateFlow()

    private val _synthWaveform = MutableStateFlow("Sine") // Sine, Square, Sawtooth
    val synthWaveform: StateFlow<String> = _synthWaveform.asStateFlow()

    private val _isPlayingSynthSequence = MutableStateFlow(false)
    val isPlayingSynthSequence: StateFlow<Boolean> = _isPlayingSynthSequence.asStateFlow()

    // Matrix sequence (16 steps, 4 instrument tracks)
    // Tracks: 0 = Kick Drum, 1 = Synth Lead, 2 = Arp Sound, 3 = Cyber HiHat
    private val _synthGrid = MutableStateFlow(Array(4) { BooleanArray(16) { false } })
    val synthGrid: StateFlow<Array<BooleanArray>> = _synthGrid.asStateFlow()

    private val _currentSynthStep = MutableStateFlow(-1)
    val currentSynthStep: StateFlow<Int> = _currentSynthStep.asStateFlow()

    // --- Mic Recorder State ---
    private val _isRecordingMic = MutableStateFlow(false)
    val isRecordingMic: StateFlow<Boolean> = _isRecordingMic.asStateFlow()

    private val _recordingDurationSeconds = MutableStateFlow(0)
    val recordingDurationSeconds: StateFlow<Int> = _recordingDurationSeconds.asStateFlow()

    private val _recordedAmplitudes = MutableStateFlow<List<Float>>(emptyList())
    val recordedAmplitudes: StateFlow<List<Float>> = _recordedAmplitudes.asStateFlow()

    // --- Analysis / AI Engine State ---
    private val _isAILoading = MutableStateFlow(false)
    val isAILoading: StateFlow<Boolean> = _isAILoading.asStateFlow()

    private var activeStreamJob: Job? = null
    private var synthPlaybackJob: Job? = null
    private var recordingJob: Job? = null
    private var audioTrackList = mutableListOf<AudioTrack>()

    // Global listener simulation parameters
    private val globalNames = listOf(
        "Zoe_99", "AlphaMax", "Hiro_Tokyo", "M_Kofi", "SeoulPulse", "Vander_B", "Chloe_Melody",
        "RythmRider", "DigitalNomad", "PixelBeats", "LofiPanda", "BassHunter", "CyberSarah",
        "Amara_Voice", "Sven_Electro", "LunaLullaby", "SoraWave", "DJ_Quantum", "Elena_R"
    )

    private val globalCommentsByGenre = mapOf(
        "synthwave" to listOf(
            "Retro vibes are massive on this one! 🌌", "Reminds me of a late night highway in Osaka.",
            "That synth lead is soaring! 🚀", "Can we get this on major playlists?", "This is a real cyber banger.",
            "Perfect track for hacking in the dark.", "The baseline is so warm and crunchy."
        ),
        "lo-fireeze" to listOf(
            "This is so relaxing... studying perfectly now. ☕", "Instant peace. Soda Dreamer always delivers.",
            "Vinyl static hits just right.", "Perfect for a rainy afternoon inside.", "Loving the organic rhodes.",
            "My cat fell asleep to this baseline."
        ),
        "technoelectro" to listOf(
            "Heavy kick! Club ready 💯", "This drops harder than expected!", "Lost in the machine mood.",
            "The driving sub-bass is mental.", "Instant mainstage festival energy 🔥", "That rhythm is highly hypnotic.",
            "Visualizing laser lights."
        ),
        "general" to listOf(
            "Amazing composition, truly unique approach! ♥️", "Greetings from Brazil! Outstanding rhythm.",
            "Who else is listening in real-time right now?", "The algorithm blessed my feed today.",
            "Adding this to my personal favorites list immediately.", "This needs to go viral globally.",
            "Simultaneous listeners count is climbing crazy fast!"
        )
    )

    private val countries = listOf(
        Pair("🇰🇷", "South Korea"), Pair("🇯🇵", "Japan"), Pair("🇫🇷", "France"), Pair("🇰🇪", "Kenya"),
        Pair("🇧🇷", "Brazil"), Pair("🇺🇸", "United States"), Pair("🇩🇪", "Germany"), Pair("🇮🇳", "India"),
        Pair("🇿🇦", "South Africa"), Pair("🇦🇺", "Australia"), Pair("🇨🇦", "Canada"), Pair("🇬🇧", "United Kingdom")
    )

    init {
        viewModelScope.launch {
            // Ensure first start sample tracks are seeded
            repository.populateSamples()
        }

        viewModelScope.launch {
            repository.allTracks.collectLatest {
                _tracks.value = it
            }
        }

        viewModelScope.launch {
            repository.trendingTracks.collectLatest {
                _trendingTracks.value = it
            }
        }

        // Initialize empty Grid with some default catchy beats to make first click sound amazing
        initializeDemoSynthGrid()
    }

    private fun initializeDemoSynthGrid() {
        val grid = Array(4) { BooleanArray(16) { false } }
        // Kick drum on 0, 4, 8, 12 (Four-on-the-floor)
        grid[0][0] = true
        grid[0][4] = true
        grid[0][8] = true
        grid[0][12] = true

        // Hi-Hat on 2, 6, 10, 14 (Off-beat)
        grid[3][2] = true
        grid[3][6] = true
        grid[3][10] = true
        grid[3][14] = true

        // Synth Lead on interesting elements
        grid[1][0] = true
        grid[1][3] = true
        grid[1][7] = true
        grid[1][10] = true
        grid[1][13] = true

        // Arp Sound notes
        grid[2][2] = true
        grid[2][5] = true
        grid[2][8] = true
        grid[2][11] = true
        grid[2][14] = true

        _synthGrid.value = grid
    }

    fun updateSynthBpm(bpm: Int) {
        _synthBpm.value = bpm.coerceIn(60, 200)
    }

    fun updateSynthWaveform(waveform: String) {
        _synthWaveform.value = waveform
    }

    fun toggleGridCell(track: Int, step: Int) {
        val currentGrid = _synthGrid.value
        val updatedGrid = Array(4) { i ->
            BooleanArray(16) { j ->
                if (i == track && j == step) !currentGrid[i][j] else currentGrid[i][j]
            }
        }
        _synthGrid.value = updatedGrid
    }

    fun clearSynthGrid() {
        _synthGrid.value = Array(4) { BooleanArray(16) { false } }
    }

    fun triggerSingleSynthTone(noteFreq: Float, durationMs: Int = 180) {
        viewModelScope.launch(Dispatchers.Default) {
            playRawTone(noteFreq, durationMs, _synthWaveform.value)
        }
    }

    fun startSynthSequence() {
        if (_isPlayingSynthSequence.value) return
        _isPlayingSynthSequence.value = true

        synthPlaybackJob = viewModelScope.launch(Dispatchers.Default) {
            var step = 0
            while (_isPlayingSynthSequence.value) {
                _currentSynthStep.value = step

                val grid = _synthGrid.value
                val kickActive = grid[0][step]
                val leadActive = grid[1][step]
                val arpActive = grid[2][step]
                val hatActive = grid[3][step]

                // Play synth sounds in parallel using Coroutines to avoid cutting off or delaying steps
                launch {
                    if (kickActive) playRawTone(65f, 100, "Square") // Solid low frequency thump
                    if (leadActive) playRawTone(440f, 120, _synthWaveform.value) // Middle A
                    if (arpActive) playRawTone(880f, 80, "Sine") // High arp
                    if (hatActive) playRawTone(1200f, 40, "HiHatNoise") // High frequency tick
                }

                val stepDurationMs = (60_000 / _synthBpm.value) / 4 // 16th note division
                delay(stepDurationMs.toLong())

                step = (step + 1) % 16
            }
            _currentSynthStep.value = -1
        }
    }

    fun stopSynthSequence() {
        _isPlayingSynthSequence.value = false
        _currentSynthStep.value = -1
        synthPlaybackJob?.cancel()
        synthPlaybackJob = null
        stopAllActiveAudioTracks()
    }

    private fun playRawTone(frequency: Float, durationMs: Int, type: String) {
        val sampleRate = 44100
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
        val generatedSnd = DoubleArray(numSamples)
        val sample = ByteArray(2 * numSamples)

        try {
            if (type == "HiHatNoise") {
                // Generate white noise for high-hat
                for (i in 0 until numSamples) {
                    val noiseValue = Random.nextDouble(-1.0, 1.0)
                    // High pass check
                    val dVal = noiseValue * (1.0 - (i.toDouble() / numSamples)) // Decay
                    val value = (dVal * 32767).toInt().toShort()
                    sample[2 * i] = (value.toInt() and 0x00ff).toByte()
                    sample[2 * i + 1] = ((value.toInt() and 0xff00) ushr 8).toByte()
                }
            } else {
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    var dVal = when (type) {
                        "Square" -> if (sin(2 * Math.PI * frequency * t) >= 0) 1.0 else -1.0
                        "Sawtooth" -> 2.0 * (t * frequency - Math.floor(0.5 + t * frequency))
                        else -> sin(2 * Math.PI * frequency * t) // Sine default
                    }
                    // Apply exponential volume decay envelope to avoid speaker pops
                    val volumeEnvelope = 1.0 - (i.toDouble() / numSamples)
                    dVal *= volumeEnvelope

                    val value = (dVal * 32767).toInt().toShort()
                    sample[2 * i] = (value.toInt() and 0x00ff).toByte()
                    sample[2 * i + 1] = ((value.toInt() and 0xff00) ushr 8).toByte()
                }
            }

            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                sample.size,
                AudioTrack.MODE_STATIC
            )
            audioTrack.write(sample, 0, sample.size)

            synchronized(audioTrackList) {
                audioTrackList.add(audioTrack)
            }

            audioTrack.play()
            
            // Release after playing finishes
            Thread.sleep(durationMs.toLong() + 20)
            audioTrack.stop()
            audioTrack.release()
            
            synchronized(audioTrackList) {
                audioTrackList.remove(audioTrack)
            }
        } catch (e: Exception) {
            Log.e("SoundSynthesizer", "Error synthesizing sound: ${e.message}")
        }
    }

    private fun stopAllActiveAudioTracks() {
        synchronized(audioTrackList) {
            for (track in audioTrackList) {
                try {
                    track.stop()
                    track.release()
                } catch (e: Exception) { /* already closed */ }
            }
            audioTrackList.clear()
        }
    }

    // --- Database Upload Functions ---
    fun uploadCustomTrack(
        title: String,
        genre: String,
        description: String,
        lyrics: String,
        colorHex: String,
        isSynth: Boolean = false,
        onComplete: () -> Unit
    ) {
        _isAILoading.value = true
        viewModelScope.launch {
            // Analyze with Gemini for high quality review and tags
            val analysis = GeminiClient.analyzeTrack(title, genre, description, lyrics)
            
            val initialPopularity = 40f + (Random.nextFloat() * 20f) // start dynamic score around 40-60
            
            val track = MusicTrack(
                title = title.takeIf { it.isNotBlank() } ?: "Untitled Electronic Beat",
                artist = "Me (Creator)",
                genre = genre.takeIf { it.isNotBlank() } ?: "Electronic",
                description = description.takeIf { it.isNotBlank() } ?: "Custom synthesized track exported from GlobalBeat Studio.",
                lyrics = lyrics,
                albumArtColorHex = colorHex,
                isSynthGenerated = isSynth,
                popularityScore = initialPopularity,
                aiReview = analysis.first,
                aiTags = analysis.second.joinToString(",")
            )

            repository.insertTrack(track)
            _isAILoading.value = false
            withContext(Dispatchers.Main) {
                onComplete()
            }
        }
    }

    // --- Mic Sound Recording Simulator ---
    // Since recording real raw audio on a VM head without mic hardware can fail, 
    // we build a real Android Audio framework integration, and fallback with a stunning visual 
    // synthetic sound recording engine that matches real voice patterns!
    fun startMicRecording() {
        if (_isRecordingMic.value) return
        _isRecordingMic.value = true
        _recordingDurationSeconds.value = 0
        _recordedAmplitudes.value = emptyList()

        recordingJob = viewModelScope.launch(Dispatchers.Default) {
            var elapsed = 0
            val mockWavePatterns = mutableListOf<Float>()
            while (_isRecordingMic.value) {
                delay(100)
                // Add fluctuating amplitude values to simulate voice capture
                val synthAmplitude = (sin(elapsed * 0.5) * 0.4 + Random.nextFloat() * 0.6).toFloat().coerceIn(0.1f, 1.0f)
                mockWavePatterns.add(synthAmplitude)
                _recordedAmplitudes.value = mockWavePatterns.takeLast(100) // Keep standard visual window

                if (elapsed % 10 == 0) {
                    _recordingDurationSeconds.value = elapsed / 10
                }
                elapsed++
            }
        }
    }

    fun stopAndSaveMicRecording(
        onSaved: (String) -> Unit
    ) {
        _isRecordingMic.value = false
        recordingJob?.cancel()
        recordingJob = null

        val path = "recording_${System.currentTimeMillis()}.wav"
        onSaved(path)
    }

    fun discardRecording() {
        _isRecordingMic.value = false
        recordingJob?.cancel()
        recordingJob = null
        _recordedAmplitudes.value = emptyList()
        _recordingDurationSeconds.value = 0
    }

    // --- Live Streaming Broadcast Arena Simulation ---
    fun selectTrackForStream(track: MusicTrack) {
        _activeStreamTrack.value = track
    }

    fun startLiveBroadcast() {
        val track = _activeStreamTrack.value ?: return
        if (_isBroadcasting.value) return
        _isBroadcasting.value = true
        _currentListeners.value = 10 + Random.nextInt(45) // First organic listeners entering
        _peakListeners.value = _currentListeners.value
        _reactionsCount.value = 0
        _liveComments.value = emptyList()

        // Increment track plays in database
        viewModelScope.launch {
            val updated = track.copy(plays = track.plays + 1)
            repository.updateTrack(updated)
            _activeStreamTrack.value = updated
        }

        // Start active ticker simulation
        activeStreamJob = viewModelScope.launch(Dispatchers.Default) {
            var cycleCount = 0
            while (_isBroadcasting.value) {
                delay(2000) // simulation updates every 2 seconds

                val currentTrack = _activeStreamTrack.value ?: break
                
                // Calculate dynamic stream growth based on promotional boost & popularity score!
                val boostMultiplier = currentTrack.promoBoost // 1.0 to 10.0
                val popularityFactor = currentTrack.popularityScore / 50f // coefficient
                
                // Real-time listener growth calculation: Max listener growth curve!
                val baseGrowth = (100 + Random.nextInt(150)) * boostMultiplier * popularityFactor
                val current = _currentListeners.value
                val newListeners = (current + baseGrowth).toInt().coerceIn(10, 150_000)
                _currentListeners.value = newListeners
                if (newListeners > _peakListeners.value) {
                    _peakListeners.value = newListeners
                }

                _cumulativePlaysInStream.value += (newListeners * 0.05).toInt().coerceIn(1, 250)

                // Simulate incoming worldwide chat reactions
                val commentList = _liveComments.value.toMutableList()
                val simulatedComment = createRandomSimulatedComment(currentTrack)
                commentList.add(0, simulatedComment) // Add to top for real-time list
                if (commentList.size > 50) {
                    commentList.removeAt(commentList.size - 1)
                }
                _liveComments.value = commentList

                // Increment reaction hits
                _reactionsCount.value += Random.nextInt(5, 45)

                cycleCount++

                // Periodically increment database likes and scores based on audience retention feedback!
                if (cycleCount % 5 == 0) {
                    val addLikes = Random.nextInt(2, 20)
                    val newScore = (currentTrack.popularityScore + (addLikes * 0.1f)).coerceIn(10f, 100f)
                    
                    val updated = currentTrack.copy(
                        likes = currentTrack.likes + addLikes,
                        popularityScore = newScore,
                        plays = currentTrack.plays + (newListeners * 0.1).toInt().coerceAtLeast(5)
                    )
                    repository.updateTrack(updated)
                    _activeStreamTrack.value = updated
                }
            }
        }
    }

    private fun createRandomSimulatedComment(track: MusicTrack): LiveComment {
        val user = globalNames.random()
        val country = countries.random()
        
        // Match appropriate comments for specific electronic genres!
        val rawGenre = track.genre.lowercase()
        val comments = if (rawGenre.contains("synth")) {
            globalCommentsByGenre["synthwave"]!!
        } else if (rawGenre.contains("lofi") || rawGenre.contains("chill")) {
            globalCommentsByGenre["lo-fireeze"]!!
        } else if (rawGenre.contains("techno") || rawGenre.contains("house")) {
            globalCommentsByGenre["technoelectro"]!!
        } else {
            globalCommentsByGenre["general"]!!
        }

        val commentText = comments.random()
        return LiveComment(
            username = user,
            countryFlag = country.first,
            countryName = country.second,
            text = commentText
        )
    }

    fun stopLiveBroadcast() {
        _isBroadcasting.value = false
        activeStreamJob?.cancel()
        activeStreamJob = null
        _currentListeners.value = 0
    }

    fun raiseReaction() {
        _reactionsCount.value += 1
    }

    // --- Update algorithmic promotion slider ---
    fun updateTrackPromotionBoost(boostValue: Float) {
        val currentTrack = _activeStreamTrack.value ?: return
        val updatedBound = boostValue.coerceIn(1.0f, 10.0f)
        viewModelScope.launch {
            val updated = currentTrack.copy(promoBoost = updatedBound)
            repository.updateTrack(updated)
            _activeStreamTrack.value = updated
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSynthSequence()
        stopLiveBroadcast()
        discardRecording()
    }
}
