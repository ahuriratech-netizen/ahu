package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import kotlin.random.Random
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MusicTrack
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    viewModel: SharedMusicViewModel,
    modifier: Modifier = Modifier,
    onTrackSelectedForLive: (MusicTrack) -> Unit,
    onNavigateToBroadcastTab: () -> Unit
) {
    val tracks by viewModel.tracks.collectAsState()
    val isAILoading by viewModel.isAILoading.collectAsState()

    var activeSubSection by remember { mutableStateOf("synth") } // synth, record, list
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Upload Form State
    var showUploadDialog by remember { mutableStateOf(false) }
    var uploadTitle by remember { mutableStateOf("") }
    var uploadGenre by remember { mutableStateOf("Synthwave") }
    var uploadDesc by remember { mutableStateOf("") }
    var uploadLyrics by remember { mutableStateOf("") }
    var uploadArtColorHex by remember { mutableStateOf("#7209B7") }

    val presetColors = listOf("#7209B7", "#00F5D4", "#F72585", "#4CC9F0", "#B5179E", "#FFB703")

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    uploadTitle = ""
                    uploadDesc = ""
                    uploadLyrics = ""
                    showUploadDialog = true
                },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = CosmicBlack,
                icon = { Icon(Icons.Default.Upload, contentDescription = "Upload") },
                text = { Text("Publish Track", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("publish_track_fab")
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Platform header
            item {
                StudioHeroHeader()
            }

            // Toolbar Selectors
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val sections = listOf(
                        Triple("synth", "Synth Beat Studio", Icons.Default.MusicNote),
                        Triple("record", "Mic Recording", Icons.Default.Mic),
                        Triple("list", "My Inventory", Icons.Default.LibraryMusic)
                    )

                    sections.forEach { (section, title, icon) ->
                        val isSelected = activeSubSection == section
                        val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                        val contentColor = if (isSelected) IceWhite else GrayMuted

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(backgroundColor)
                                .clickable { activeSubSection = section }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                .testTag("studio_tab_$section"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, contentDescription = title, tint = contentColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Modules based on selection
            item {
                AnimatedVisibility(
                    visible = activeSubSection == "synth",
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    StudioSynthesizerView(viewModel) {
                        // Quick publish shortcut
                        uploadTitle = "Synthesized Hit #${Random.nextInt(100)}"
                        uploadGenre = viewModel.synthWaveform.value + " Electronic"
                        uploadDesc = "Original electronic sequence crafted live using GlobalBeat modular sound synthesis matrix at ${viewModel.synthBpm.value} BPM."
                        uploadLyrics = "[Chippy modular synthesizer arpeGGio layers bouncing]"
                        showUploadDialog = true
                    }
                }

                AnimatedVisibility(
                    visible = activeSubSection == "record",
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    StudioRecorderView(viewModel, snackbarHostState) { recordedFile ->
                        uploadTitle = "Vocal Layer #${Random.nextInt(1000)}"
                        uploadGenre = "Acapella Vocal"
                        uploadDesc = "Live vocal audio recorded directly from device mic inside GlobalBeat acoustic capture room."
                        uploadLyrics = "[Live vocal recorded stream]"
                        showUploadDialog = true
                    }
                }

                AnimatedVisibility(
                    visible = activeSubSection == "list",
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    StudioInventoryView(
                        tracks = tracks,
                        onGoLive = { track ->
                            onTrackSelectedForLive(track)
                            onNavigateToBroadcastTab()
                            scope.launch {
                                snackbarHostState.showSnackbar("Broadcast loaded: Ready to stream live!")
                            }
                        }
                    )
                }
            }
        }

        // Beautiful Publishing Dialog
        if (showUploadDialog) {
            AlertDialog(
                onDismissRequest = { if (!isAILoading) showUploadDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish Original Beat", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                "Publishes your track directly into the global decentralised index database where 100,000 active real-time listeners can stream your sound.",
                                fontSize = 12.sp,
                                color = GrayMuted
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = uploadTitle,
                                onValueChange = { uploadTitle = it },
                                label = { Text("Track Title") },
                                modifier = Modifier.fillMaxWidth().testTag("field_title"),
                                placeholder = { Text("e.g., Midnight Horizon") }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = uploadGenre,
                                onValueChange = { uploadGenre = it },
                                label = { Text("Genre") },
                                modifier = Modifier.fillMaxWidth().testTag("field_genre"),
                                placeholder = { Text("e.g. Synthwave / Cyberpunk") }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = uploadDesc,
                                onValueChange = { uploadDesc = it },
                                label = { Text("Vibe & Description") },
                                modifier = Modifier.fillMaxWidth().testTag("field_desc"),
                                minLines = 2,
                                placeholder = { Text("e.g., Heavy low-end punchy retro bass lines.") }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = uploadLyrics,
                                onValueChange = { uploadLyrics = it },
                                label = { Text("Lyrics or Sound Description") },
                                modifier = Modifier.fillMaxWidth().testTag("field_lyrics"),
                                minLines = 2,
                                placeholder = { Text("[Instrumental drop] or write verse lyrics...") }
                            )
                        }
                        item {
                            Text("Album Color Art Aesthetic Only", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetColors.forEach { colorStr ->
                                    val isColorSelected = uploadArtColorHex == colorStr
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(android.graphics.Color.parseColor(colorStr)))
                                            .border(
                                                width = if (isColorSelected) 3.dp else 0.dp,
                                                color = IceWhite,
                                                shape = CircleShape
                                            )
                                            .clickable { uploadArtColorHex = colorStr }
                                    )
                                }
                            }
                        }

                        if (isAILoading) {
                            item {
                                Spacer(modifier = Modifier.height(10.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Curator-AI is listening to your track and writing reviews...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (uploadTitle.isBlank()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Cannot publish without a title!")
                                }
                                return@Button
                            }
                            viewModel.uploadCustomTrack(
                                title = uploadTitle,
                                genre = uploadGenre,
                                description = uploadDesc,
                                lyrics = uploadLyrics,
                                colorHex = uploadArtColorHex,
                                isSynth = activeSubSection == "synth"
                            ) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Success! Track live globally in the Algorithm feed.")
                                }
                                showUploadDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = CosmicBlack),
                        enabled = !isAILoading,
                        modifier = Modifier.testTag("submit_upload_btn")
                    ) {
                        Text("Publish Live")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showUploadDialog = false },
                        enabled = !isAILoading
                    ) {
                        Text("Cancel", color = GrayMuted)
                    }
                },
                containerColor = DeepSpaceBlue,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
fun StudioHeroHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
    ) {
        // High fidelity image background loaded from res
        Image(
            painter = painterResource(id = R.drawable.img_studio_banner),
            contentDescription = "Cosmic Music Studio",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Overlay Gradient for text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, CosmicBlack.copy(alpha = 0.9f))
                    )
                )
        )

        // Title Labels
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(CyberPink)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text("STUDIO ONE", color = IceWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Sound Synthesis Lab",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = IceWhite
            )
            Text(
                "Create original waves, record vocals, and stream globally.",
                fontSize = 12.sp,
                color = GrayMuted
            )
        }
    }
}

@Composable
fun StudioSynthesizerView(
    viewModel: SharedMusicViewModel,
    onQuickPublish: () -> Unit
) {
    val bpm by viewModel.synthBpm.collectAsState()
    val waveform by viewModel.synthWaveform.collectAsState()
    val isPlayingSequence by viewModel.isPlayingSynthSequence.collectAsState()
    val grid by viewModel.synthGrid.collectAsState()
    val currentStep by viewModel.currentSynthStep.collectAsState()

    val trackLabels = listOf("Drum 🥁", "Lead 🎹", "ArpeG 🔮", "HiHat 🎧")
    val trackColors = listOf(CyberPink, ElectricViolet, CyberBlue, EmeraldGreen)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("synthesizer_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isPlayingSequence) EmeraldGreen else CyberPink)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("16-Step Modular Matrix", fontWeight = FontWeight.Bold, color = IceWhite)
                }

                FilledTonalButton(
                    onClick = {
                        if (isPlayingSequence) viewModel.stopSynthSequence() else viewModel.startSynthSequence()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isPlayingSequence) WarningRed else EmeraldGreen,
                        contentColor = CosmicBlack
                    ),
                    modifier = Modifier.height(36.dp).testTag("synth_play_btn")
                ) {
                    Icon(
                        if (isPlayingSequence) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = "Playback",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPlayingSequence) "Stop" else "Synthesize Live", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Waveform Selector & BPM Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.2f)) {
                    Text("Oscillator Waveform: $waveform", fontSize = 12.sp, color = GrayMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Sine", "Square", "Sawtooth").forEach { wave ->
                            val isSel = waveform == wave
                            SuggestionChip(
                                onClick = { viewModel.updateSynthWaveform(wave) },
                                label = { Text(wave, fontSize = 10.sp) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSel) ElectricViolet else Color.Transparent,
                                    labelColor = if (isSel) IceWhite else GrayMuted
                                ),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text("BPM: $bpm", fontSize = 12.sp, color = GrayMuted)
                    Slider(
                        value = bpm.toFloat(),
                        onValueChange = { viewModel.updateSynthBpm(it.toInt()) },
                        valueRange = 80f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = CyberBlue,
                            activeTrackColor = CyberBlue
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 16-Step Matrix Rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (trackIdx in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Instrument Badge
                        Text(
                            text = trackLabels[trackIdx],
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = trackColors[trackIdx],
                            modifier = Modifier.width(54.dp)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        // Grid steps
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (stepIdx in 0 until 16) {
                                val isCellClicked = grid[trackIdx][stepIdx]
                                val isCurrentPlayhead = currentStep == stepIdx

                                val cellColor = when {
                                    isCellClicked && isCurrentPlayhead -> IceWhite
                                    isCellClicked -> trackColors[trackIdx]
                                    isCurrentPlayhead -> trackColors[trackIdx].copy(alpha = 0.35f)
                                    else -> DeepSpaceBlue
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(24.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(cellColor)
                                        .border(
                                            width = if (isCurrentPlayhead) 1.dp else 0.dp,
                                            color = IceWhite,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable {
                                            viewModel.toggleGridCell(trackIdx, stepIdx)
                                            // Trigger tone when editing so they hear it
                                            if (!isCellClicked) {
                                                val hz = when (trackIdx) {
                                                    0 -> 55f // Low bass kick
                                                    1 -> 330f // Lead tone E
                                                    2 -> 660f // Arpeggio loop
                                                    else -> 1500f // Hi hat tick
                                                }
                                                viewModel.triggerSingleSynthTone(hz, 120)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.clearSynthGrid() },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GrayMuted),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text("Clear Matrix", fontSize = 12.sp)
                }

                Button(
                    onClick = onQuickPublish,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = CosmicBlack),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.CloudQueue, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export & Publish Wave", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun StudioRecorderView(
    viewModel: SharedMusicViewModel,
    snackbarHostState: SnackbarHostState,
    onRecordingSaved: (String) -> Unit
) {
    val isRecording by viewModel.isRecordingMic.collectAsState()
    val duration by viewModel.recordingDurationSeconds.collectAsState()
    val amplitudes by viewModel.recordedAmplitudes.collectAsState()
    val scope = rememberCoroutineScope()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Acoustic Vocal Recorder", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Speak, sing or play instruments into the mic to upload.", fontSize = 12.sp, color = GrayMuted)

            Spacer(modifier = Modifier.height(24.dp))

            // Pulsing Record Button + duration
            Box(
                modifier = Modifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                val pulseScale = rememberInfiniteTransition().animateFloat(
                    initialValue = 1f,
                    targetValue = if (isRecording) 1.25f else 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(800, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(pulseScale.value)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) {
                                Brush.radialGradient(listOf(WarningRed, WarningRed.copy(alpha = 0.5f)))
                            } else {
                                Brush.radialGradient(listOf(CyberBlue, CyberBlue.copy(alpha = 0.5f)))
                            }
                        )
                        .clickable {
                            if (isRecording) {
                                viewModel.stopAndSaveMicRecording { filePath ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Vocal track capture compiled successfully.")
                                    }
                                    onRecordingSaved(filePath)
                                }
                            } else {
                                viewModel.startMicRecording()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isRecording) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = "Mic Trigger",
                        tint = if (isRecording) IceWhite else CosmicBlack,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = String.format("%02d:%02d", duration / 60, duration % 60),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = if (isRecording) WarningRed else IceWhite
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic live equalizer pattern visualization using Canvas drawing
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepSpaceBlue)
            ) {
                val listToDraw = amplitudes.toList()
                if (listToDraw.isEmpty()) {
                    drawLine(
                        color = GrayMuted.copy(alpha = 0.3f),
                        start = Offset(0f, size.height / 2),
                        end = Offset(size.width, size.height / 2),
                        strokeWidth = 2.dp.toPx()
                    )
                } else {
                    val barWidth = size.width / 100
                    val gap = 2f
                    listToDraw.forEachIndexed { idx, amp ->
                        val barHeight = amp * size.height * 0.8f
                        val x = idx * barWidth
                        val yStart = (size.height - barHeight) / 2
                        val yEnd = yStart + barHeight

                        drawLine(
                            color = if (isRecording) WarningRed else CyberBlue,
                            start = Offset(x, yStart),
                            end = Offset(x, yEnd),
                            strokeWidth = barWidth - gap
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isRecording) {
                TextButton(
                    onClick = { viewModel.discardRecording() },
                    colors = ButtonDefaults.textButtonColors(contentColor = WarningRed)
                ) {
                    Text("Discard Recording")
                }
            }
        }
    }
}

@Composable
fun StudioInventoryView(
    tracks: List<MusicTrack>,
    onGoLive: (MusicTrack) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioCardColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Decentralized Inventory", fontWeight = FontWeight.Bold, color = IceWhite, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Published original cuts propagating globally across index clusters.", fontSize = 12.sp, color = GrayMuted)

            Spacer(modifier = Modifier.height(16.dp))

            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = GrayMuted, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No tracks uploaded yet.", fontSize = 14.sp, color = GrayMuted)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tracks.forEach { track ->
                        val albumColor = try {
                            Color(android.graphics.Color.parseColor(track.albumArtColorHex))
                        } catch (e: Exception) {
                            MaterialTheme.colorScheme.primary
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepSpaceBlue)
                                .padding(12.dp)
                                .testTag("track_item_${track.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Album Art circle placeholder
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(albumColor, albumColor.copy(alpha = 0.5f))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = IceWhite)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = IceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.genre} • By ${track.artist}",
                                    fontSize = 11.sp,
                                    color = GrayMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Stats
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Headset, contentDescription = null, tint = EmeraldGreen, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("${track.plays}", fontSize = 11.sp, color = IceWhite, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Favorite, contentDescription = null, tint = CyberPink, modifier = Modifier.size(11.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("${track.likes}", fontSize = 10.sp, color = GrayMuted)
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Go Live CTA
                            Button(
                                onClick = { onGoLive(track) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = IceWhite),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("golive_btn_${track.id}")
                            ) {
                                Text("STREAM", fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}
