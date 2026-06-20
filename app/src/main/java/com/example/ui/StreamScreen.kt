package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MusicTrack
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

// Struct to represent a flying emoji reaction point
data class FlyingReaction(
    val id: Int,
    val text: String,
    val xOffset: Float, // horizontal starting offset
    val startTime: Long = System.currentTimeMillis()
)

@Composable
fun StreamScreen(
    viewModel: SharedMusicViewModel,
    modifier: Modifier = Modifier
) {
    val activeTrack by viewModel.activeStreamTrack.collectAsState()
    val isBroadcasting by viewModel.isBroadcasting.collectAsState()
    val listeners by viewModel.currentListeners.collectAsState()
    val peakListeners by viewModel.peakListeners.collectAsState()
    val livePlays by viewModel.cumulativePlaysInStream.collectAsState()
    val comments by viewModel.liveComments.collectAsState()
    val reactionsCount by viewModel.reactionsCount.collectAsState()

    var flyingReactions = remember { mutableStateListOf<FlyingReaction>() }
    var reactionIdCounter by remember { mutableStateOf(0) }

    val scope = rememberCoroutineScope()

    // Trigger local emoji fly animation whenever model reactions increments
    LaunchedEffect(reactionsCount) {
        if (isBroadcasting && reactionsCount > 0) {
            val emojiList = listOf("❤️", "🔥", "✨", "🎵", "🙌", "💫")
            val countToAdd = Random.nextInt(1, 4)
            for (i in 0 until countToAdd) {
                flyingReactions.add(
                    FlyingReaction(
                        id = reactionIdCounter++,
                        text = emojiList.random(),
                        xOffset = Random.nextFloat() * 180f - 90f // random range around center
                    )
                )
            }
        }
    }

    // Clean up expired flying reactions periodically to free up memory
    LaunchedEffect(Unit) {
        while (true) {
            delay(100)
            val now = System.currentTimeMillis()
            flyingReactions.removeAll { now - it.startTime > 1200 } // Keep reactions alive for 1.2s
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Broadcaster HUD
        StreamStatusHud(isBroadcasting, listeners)

        if (activeTrack == null) {
            // Empty Arena Landing Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepSpaceBlue)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Podcasts,
                        contentDescription = null,
                        tint = CyberPink,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Broadcast Tower Offline",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = IceWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "First create or publish an original track in the Studio One console, then stream it here to broadcast live globally in real-time.",
                        fontSize = 13.sp,
                        color = GrayMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val track = activeTrack!!

            val albumColor = try {
                Color(android.graphics.Color.parseColor(track.albumArtColorHex))
            } catch (e: Exception) {
                MaterialTheme.colorScheme.primary
            }

            // Dual view: Left Side/Top Side: Player spinning disc; Right Side/Bottom Side: Live feedback dashboard
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.3f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DeepSpaceBlue)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Spinning Disc Vinyl Panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    VinylRotatingRecord(
                        albumColor = albumColor,
                        isSpinning = isBroadcasting
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = track.title,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = IceWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Published by ${track.artist} (${track.genre})",
                        fontSize = 12.sp,
                        color = GrayMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Interactive Telemetry & Controls Panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Standard Player Core Controls
                    Card(
                        colors = CardDefaults.cardColors(containerColor = StudioCardColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("STREAM CAPTAIN", fontSize = 9.sp, fontWeight = FontWeight.Black, color = CyberBlue)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (isBroadcasting) {
                                            viewModel.stopLiveBroadcast()
                                        } else {
                                            viewModel.startLiveBroadcast()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isBroadcasting) WarningRed else EmeraldGreen,
                                        contentColor = CosmicBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("stream_broadcast_action_btn")
                                ) {
                                    Icon(
                                        if (isBroadcasting) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isBroadcasting) "END STREAM" else "GO LIVE NOW",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    // Simulated live listener telemetry stats
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatRowItem(
                            label = "Worldwide Peak",
                            value = String.format("%,d", peakListeners),
                            icon = Icons.Default.EmojiPeople,
                            color = CyberBlue
                        )
                        StatRowItem(
                            label = "Cumulative Streams",
                            value = String.format("%,d", livePlays + track.plays),
                            icon = Icons.Default.Headset,
                            color = EmeraldGreen
                        )
                        StatRowItem(
                            label = "Fan Reactions",
                            value = String.format("%,d", track.likes + reactionsCount),
                            icon = Icons.Default.Favorite,
                            color = CyberPink
                        )
                    }

                    // Tappable reaction hub (raises reaction directly into animation stream)
                    Button(
                        onClick = {
                            viewModel.raiseReaction()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberPink.copy(alpha = 0.2f), contentColor = CyberPink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("reaction_button_click"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("TAP REACTION LOOP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Real-time scrolling global feedback ticker and Flying Emoji Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.5f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioCardColor)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GLOBAL CHAT FEED (${comments.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = CyberBlue
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyberBlue.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("PROPAGATING REAL-TIME", color = CyberBlue, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!isBroadcasting) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Start global broadcasting to connect to live listener comments.",
                                color = GrayMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(comments) { comment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DeepSpaceBlue.copy(alpha = 0.5f))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Country badge
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(CosmicBlack),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(comment.countryFlag, fontSize = 14.sp)
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = comment.username,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = IceWhite
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "from ${comment.countryName}",
                                                fontSize = 9.sp,
                                                color = GrayMuted
                                            )
                                        }
                                        Text(
                                            text = comment.text,
                                            fontSize = 12.sp,
                                            color = IceWhite.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Flying emoji overlay system rendered by absolute composable positioning
                flyingReactions.forEach { rx ->
                    val now = System.currentTimeMillis()
                    val lifeScalar = (now - rx.startTime).toFloat() / 1200f // 0f to 1f

                    // Calculate translation y and scaling alpha based on linear curves
                    val xPosSine = rx.xOffset + (sin(lifeScalar * Math.PI * 4) * 20f).toFloat()
                    val yPosTranslate = -lifeScalar * 280f
                    val transparencyAlpha = (1f - lifeScalar)

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(x = xPosSine.dp, y = yPosTranslate.dp)
                            .background(Color.Transparent)
                    ) {
                        Text(
                            text = rx.text,
                            fontSize = 24.sp,
                            modifier = Modifier
                                .background(Color.Transparent)
                                .alpha(transparencyAlpha)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StreamStatusHud(isBroadcasting: Boolean, listeners: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isBroadcasting) CyberPink.copy(alpha = 0.1f) else StudioCardColor)
            .border(
                width = 1.dp,
                color = if (isBroadcasting) CyberPink.copy(alpha = 0.3f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val liveAlpha = rememberInfiniteTransition().animateFloat(
                initialValue = 1f,
                targetValue = 0.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )

            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        color = if (isBroadcasting) CyberPink.copy(alpha = liveAlpha.value) else GrayMuted
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isBroadcasting) "LIVE BROADCAST ACTIVE" else "BROADCAST STANDBY",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (isBroadcasting) CyberPink else GrayMuted
            )
        }

        if (isBroadcasting) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.WifiTethering, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                Text(
                    text = String.format("%,d streaming", listeners),
                    color = EmeraldGreen,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        } else {
            Text("0 listeners online", fontSize = 12.sp, color = GrayMuted)
        }
    }
}

@Composable
fun VinylRotatingRecord(
    albumColor: Color,
    isSpinning: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition()
    val rotationAngle = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val currentRotation = if (isSpinning) rotationAngle.value else 0f

    Box(
        modifier = Modifier
            .size(110.dp)
            .rotate(currentRotation)
            .clip(CircleShape)
            .background(CosmicBlack)
            .border(4.dp, StudioCardColor, CircleShape)
            .padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer ridges on record Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            
            // Draw standard concentric groove lines
            for (offset in 15..45 step 5) {
                drawCircle(
                    color = GrayMuted.copy(alpha = 0.15f),
                    radius = (w / 2) - offset.dp.toPx(),
                    style = Stroke(width = 1f)
                )
            }
        }

        // Color Sticker center
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(albumColor.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            // Spindle Hole
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(CosmicBlack)
            )
        }
    }
}

@Composable
fun StatRowItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(DeepSpaceBlue)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, color = GrayMuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Black, color = IceWhite)
    }
}
