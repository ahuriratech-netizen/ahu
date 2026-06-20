package com.example.ui

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// Moshi data mapping for Gemini REST API
data class GeminiContentPart(
    val text: String
)

data class GeminiContent(
    val parts: List<GeminiContentPart>
)

data class GeminiGenerationConfig(
    val temperature: Float = 0.4f
)

data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

data class GeminiCandidate(
    val content: GeminiContent?
)

data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val api = retrofit.create(GeminiApi::class.java)

    /**
     * Gets an AI curator review and assigned tag metadata for a custom uploaded track.
     */
    suspend fun analyzeTrack(
        title: String,
        genre: String,
        description: String,
        lyrics: String
    ): Pair<String, List<String>> {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is blank/default. Falling back to rule-based analysis simulation.")
            return generateLocalAnalysis(title, genre, description)
        }

        val prompt = """
            You are "SoundVibe-AI Curator", a legendary, highly refined global music critique and promotion algorithm.
            You analyze independent self-released music tracks.
            Analyze the following track:
            Title: "$title"
            Genre: "$genre"
            Vibes/Description: "$description"
            Lyrics: "$lyrics"
            
            Produce an active, descriptive, encouraging yet professional critique (2 sentences max).
            Then, list 3 catchy music aesthetic hashtag tags (e.g. #retrosynth, #chillout, #lofi, #nightrider).
            
            Format your response STRICTLY as:
            CRITIQUE_START
            Your professional review text here.
            CRITIQUE_END
            TAGS: #tag1,#tag2,#tag3
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiContentPart(prompt)))
            )
        )

        return try {
            val response = api.generateContent(apiKey, request)
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (responseText != null) {
                parseApiResponse(responseText)
            } else {
                generateLocalAnalysis(title, genre, description)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini call failed, calling local engine: ${e.message}")
            generateLocalAnalysis(title, genre, description)
        }
    }

    private fun parseApiResponse(text: String): Pair<String, List<String>> {
        val critique = text.substringAfter("CRITIQUE_START").substringBefore("CRITIQUE_END").trim()
        val tagsString = text.substringAfter("TAGS:").trim()
        val tagsList = tagsString.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        
        val finalCritique = if (critique.isNotEmpty() && critique != text) critique else "Creative and engaging composition that shows high artistic promise. The track blends dynamic beats with rich textures."
        val finalTags = if (tagsList.isNotEmpty()) tagsList else listOf("#independent", "#newvibe", "#globalrelease")
        
        return Pair(finalCritique, finalTags)
    }

    private fun generateLocalAnalysis(title: String, genre: String, description: String): Pair<String, List<String>> {
        val calculatedCritique = when (genre.lowercase()) {
            "synthwave", "cyberpunk", "retro" -> 
                "Incredible synthesizer soundscapes! The dynamic retro-futuristic synth lines create an engaging nocturnal driving aesthetic. Extremely viral potential."
            "lofi", "chill", "ambient" -> 
                "Wonderfully relaxing. The gentle harmonic layers and organic rhythmic sway establish a beautiful space for study or late night relaxation."
            "techno", "electronic", "house" -> 
                "Phenomenal rhythm dynamics. The punching bass accents and progression of textures keep high intensity listeners perfectly focused and dancing."
            "hiphop", "hip hop", "rap" -> 
                "Dynamic vocal layout! The beat production meshes wonderfully with the lyric framework, demonstrating strong flow and cultural presence."
            else -> 
                "Engaging vocal-instrumental synergy. The track exhibits a unique harmonic approach that resonates well with global listening audiences."
        }

        val primaryTag = "#" + genre.lowercase().replace(" ", "")
        val secondaryTag = "#globalvibes"
        val tertiaryTag = "#organicrelease"

        return Pair(calculatedCritique, listOf(primaryTag, secondaryTag, tertiaryTag))
    }
}
