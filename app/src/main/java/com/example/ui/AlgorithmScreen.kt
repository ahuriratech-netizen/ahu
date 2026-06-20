package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MusicTrack
import com.example.data.TrackRepository
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AlgorithmScreen(
    viewModel: SharedMusicViewModel,
    repository: TrackRepository,
    modifier: Modifier = Modifier
) {
    val activeTrack by viewModel.activeStreamTrack.collectAsState()
    val isAILoading by viewModel.isAILoading.collectAsState()
    
    val scope = rememberCoroutineScope()
    var updatedReview by remember { mutableStateOf<String?>(null) }
    var updatedTags by remember { mutableStateOf<List<String>?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Discovery Algorithm",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite
                        )
                        Text(
                            text = "Optimize global delivery channels and promotion scoring.",
                            fontSize = 12.sp,
                            color = GrayMuted
                        )
                    }
                    Icon(
                        Icons.Default.QueryStats,
                        contentDescription = null,
                        tint = CyberBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            if (activeTrack == null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepSpaceBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Podcasts, contentDescription = null, tint = GrayMuted, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No Active Broadcast Loading",
                                fontWeight = FontWeight.Bold,
                                color = IceWhite,
                                fontSize = 15.sp
                            )
                            Text(
                                "Trigger a live stream in the Stream view to unlock diagnostics.",
                                color = GrayMuted,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            } else {
                val track = activeTrack!!

                // SECTION 1: PROMO SLIDER HUB
                item {
                    PromotionalSliderHub(
                        promoBoost = track.promoBoost,
                        onBoostChanged = { viewModel.updateTrackPromotionBoost(it) }
                    )
                }

                // SECTION 2: CURATOR CONSULTATION BOARD (GEMINI FEEDS)
                item {
                    val reviewVal = updatedReview ?: track.aiReview ?: "No critique recorded yet. Trigger AI analyze below."
                    val tagsVal = updatedTags ?: track.aiTags?.split(",")?.filter { it.isNotEmpty() } ?: listOf("#independent")
                    
                    AiCuratorReviewCard(
                        trackTitle = track.title,
                        reviewText = reviewVal,
                        tags = tagsVal,
                        isAILoading = isAILoading,
                        onReAnalyze = {
                            scope.launch {
                                val analysis = GeminiClient.analyzeTrack(
                                    title = track.title,
                                    genre = track.genre,
                                    description = track.description,
                                    lyrics = track.lyrics
                                )
                                updatedReview = analysis.first
                                updatedTags = analysis.second
                                
                                // Save inside DB
                                val updated = track.copy(
                                    aiReview = analysis.first,
                                    aiTags = analysis.second.joinToString(",")
                                )
                                repository.updateTrack(updated)
                            }
                        }
                    )
                }

                // SECTION 3: ANALYTICS HEALTH CHARTS
                item {
                    AlgorithmicHealthChartCard(track)
                }

                // SECTION 4: LISTENER GEOGRAPHY DEMOGRAPHICS
                item {
                    ListenerGeographyDemographicsCard(boostLevel = track.promoBoost)
                }
            }
        }
    }
}

@Composable
fun PromotionalSliderHub(
    promoBoost: Float,
    onBoostChanged: (Float) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor),
        modifier = Modifier.fillMaxWidth().testTag("promo_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = EmeraldGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Algorithmic Push Multiplier", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 15.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Aggressively boosts node routing coordinates to target trending listener queues globally. High multiplier increases stream entry rate.",
                fontSize = 11.sp,
                color = GrayMuted
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Slider
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Standby", fontSize = 12.sp, color = GrayMuted, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(10.dp))
                
                Slider(
                    value = promoBoost,
                    onValueChange = onBoostChanged,
                    valueRange = 1.0f..10.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldGreen,
                        activeTrackColor = EmeraldGreen
                    ),
                    modifier = Modifier.weight(1f).testTag("promo_boost_slider")
                )

                Spacer(modifier = Modifier.width(10.dp))
                Text("Max Boost", fontSize = 12.sp, color = CyberPink, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Multiplier visual display badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepSpaceBlue)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ACTIVE BOOST FACTOR", fontSize = 9.sp, color = GrayMuted, fontWeight = FontWeight.Bold)
                    Text(text = String.format("x %.1f Multiplier", promoBoost), fontSize = 16.sp, color = EmeraldGreen, fontWeight = FontWeight.Black)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("ESTIMATED PEAK CAPTURE", fontSize = 9.sp, color = GrayMuted, fontWeight = FontWeight.Bold)
                    val estimate = (1000 + (promoBoost * 14000)).toInt()
                    Text(text = String.format("%,d active ears", estimate), fontSize = 14.sp, color = IceWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AiCuratorReviewCard(
    trackTitle: String,
    reviewText: String,
    tags: List<String>,
    isAILoading: Boolean,
    onReAnalyze: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor),
        modifier = Modifier.fillMaxWidth().testTag("ai_curator_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ElectricViolet)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI-SoundVibe Curator", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 15.sp)
                }

                Button(
                    onClick = onReAnalyze,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet, contentColor = IceWhite),
                    modifier = Modifier.height(30.dp).testTag("ai_reanalyze_btn"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    enabled = !isAILoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Re-Analyze", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Review Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepSpaceBlue)
                    .padding(12.dp)
            ) {
                if (isAILoading) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Curating sound metrics from metadata structure...", fontSize = 11.sp, color = GrayMuted)
                    }
                } else {
                    Column {
                        Text(
                            text = reviewText,
                            fontSize = 12.sp,
                            color = IceWhite,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "AI Verified Tags:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyberBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyberBlue.copy(alpha = 0.15f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(tag, color = CyberBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlgorithmicHealthChartCard(track: MusicTrack) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Speed, contentDescription = null, tint = CyberBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Retention & Engagement Curve", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Canvas Line Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepSpaceBlue)
            ) {
                val endX = size.width
                val endY = size.height

                // Draw simple grids
                for (i in 1 until 4) {
                    val y = (endY / 4) * i
                    drawLine(
                        color = GrayMuted.copy(alpha = 0.08f),
                        start = Offset(0f, y),
                        end = Offset(endX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Create nice smooth retention decay curve path
                val path = Path().apply {
                    moveTo(0f, endY * 0.1f) // Starts at 100% active retention
                    cubicTo(
                        endX * 0.3f, endY * 0.15f,
                        endX * 0.5f, endY * 0.45f,
                        endX, endY * 0.35f // Ends high because algorithm is pushing retention!
                    )
                }

                // Draw Path line
                drawPath(
                    path = path,
                    color = CyberBlue,
                    style = Stroke(width = 3.dp.toPx())
                )

                // Fill glowing gradient underneath retention curve
                val fillPath = Path().apply {
                    addPath(path)
                    lineTo(endX, endY)
                    lineTo(0f, endY)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(CyberBlue.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Legend metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RetentionLabel(time = "0:00 (Start)", percent = "100%")
                RetentionLabel(time = "1:30 (Drop)", percent = "82%")
                RetentionLabel(time = "3:00 (End)", percent = "65%")
            }
        }
    }
}

@Composable
fun RetentionLabel(time: String, percent: String) {
    Column {
        Text(time, fontSize = 9.sp, color = GrayMuted)
        Text(percent, fontSize = 11.sp, fontWeight = FontWeight.Black, color = IceWhite)
    }
}

@Composable
fun ListenerGeographyDemographicsCard(boostLevel: Float) {
    val continents = listOf(
        Pair("East Asia 🌏", 0.35f),
        Pair("Europe 🌍", 0.25f),
        Pair("North America 🇺🇸", 0.20f),
        Pair("South America 🇧🇷", 0.12f),
        Pair("Africa 🌍", 0.08f)
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Public, contentDescription = null, tint = EmeraldGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Regional Propagation Nodes", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 15.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))

            continents.forEach { (name, ratio) ->
                // Scale ratio slightly based on boost level to simulate global penetration expanding!
                val scaledRatio = (ratio + (boostLevel * 0.015f)).coerceIn(0.01f, 1.0f)

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = IceWhite)
                        Text(
                            text = String.format("%.1f %%", scaledRatio * 100),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = EmeraldGreen
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { scaledRatio },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = EmeraldGreen,
                        trackColor = DeepSpaceBlue,
                    )
                }
            }
        }
    }
}
