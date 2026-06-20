package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TrackRepository
import com.example.ui.theme.*

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun MainAppContent(
    viewModel: SharedMusicViewModel,
    repository: TrackRepository
) {
    var selectedTab by remember { mutableStateOf("studio") } // studio, stream, algorithm

    val isBroadcasting by viewModel.isBroadcasting.collectAsState()
    val activeTrack by viewModel.activeStreamTrack.collectAsState()

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(CosmicBlack, Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "GlobalBeat",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = IceWhite
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ElectricViolet.copy(alpha = 0.35f))
                                    .border(1.dp, ElectricViolet, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("V0.9 BETA", color = CyberBlue, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Network clustering active node mockup
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isBroadcasting) CyberPink else EmeraldGreen)
                        )
                        Text(
                            text = if (isBroadcasting) "BROADCAST ACTIVE" else "CLUSTERS ONLINE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBroadcasting) CyberPink else EmeraldGreen,
                            modifier = Modifier.testTag("status_bullet_text")
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = CosmicBlack,
                contentColor = IceWhite,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars,
                modifier = Modifier.testTag("bottom_navigation_bar")
            ) {
                // Studio tab
                NavigationBarItem(
                    selected = selectedTab == "studio",
                    onClick = { selectedTab = "studio" },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Studio") },
                    label = { Text("Studio", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ElectricViolet,
                        selectedTextColor = ElectricViolet,
                        indicatorColor = StudioCardColor,
                        unselectedIconColor = GrayMuted,
                        unselectedTextColor = GrayMuted
                    ),
                    modifier = Modifier.testTag("nav_studio")
                )

                // Live Arena tab
                NavigationBarItem(
                    selected = selectedTab == "stream",
                    onClick = { selectedTab = "stream" },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (isBroadcasting) {
                                    Badge(containerColor = CyberPink) {
                                        Text("LIVE", color = IceWhite, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Podcasts, contentDescription = "Live-Streaming")
                        }
                    },
                    label = { Text("Broadcaster", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberPink,
                        selectedTextColor = CyberPink,
                        indicatorColor = StudioCardColor,
                        unselectedIconColor = GrayMuted,
                        unselectedTextColor = GrayMuted
                    ),
                    modifier = Modifier.testTag("nav_stream")
                )

                // Algorithm and promotion diagnostics tab
                NavigationBarItem(
                    selected = selectedTab == "algorithm",
                    onClick = { selectedTab = "algorithm" },
                    icon = { Icon(Icons.Default.QueryStats, contentDescription = "Algoritm-Engine") },
                    label = { Text("Algorithm", fontWeight = FontWeight.SemiBold, fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CyberBlue,
                        selectedTextColor = CyberBlue,
                        indicatorColor = StudioCardColor,
                        unselectedIconColor = GrayMuted,
                        unselectedTextColor = GrayMuted
                    ),
                    modifier = Modifier.testTag("nav_algorithm")
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            when (selectedTab) {
                "studio" -> {
                    StudioScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                        onTrackSelectedForLive = { track ->
                            viewModel.selectTrackForStream(track)
                        },
                        onNavigateToBroadcastTab = {
                            selectedTab = "stream"
                        }
                    )
                }

                "stream" -> {
                    StreamScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                "algorithm" -> {
                    AlgorithmScreen(
                        viewModel = viewModel,
                        repository = repository,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
