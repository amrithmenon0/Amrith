package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ConciergeMessage
import com.example.data.model.ConciergeStatus
import com.example.data.model.DataUiState
import com.example.data.model.PerfumeBottle
import com.example.ui.components.AcousticOrb
import com.example.ui.components.BottleArtworkBanner
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.CriteriaExcludeContainer
import com.example.ui.theme.CriteriaExcludeCrimson
import com.example.ui.theme.CriteriaIncludeEmerald
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OverrideAmberGlow
import com.example.ui.viewmodel.SillageViewModel

@Composable
fun ConciergeScreen(
    viewModel: SillageViewModel
) {
    val context = LocalContext.current
    val messages by viewModel.conciergeMessages.collectAsStateWithLifecycle()
    val status by viewModel.conciergeStatus.collectAsStateWithLifecycle()
    val perfumesState by viewModel.perfumesState.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceEngine.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceEngine.partialTranscript.collectAsStateWithLifecycle()
    val voiceEnabled by viewModel.voiceEngine.voiceRepliesEnabled.collectAsStateWithLifecycle()
    val criteria by viewModel.criteria.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf<String?>(null) }

    val bottles = (perfumesState as? DataUiState.Success)?.data.orEmpty()
    val bottleMap = remember(bottles) { bottles.associateBy { it.id } }
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = null
            viewModel.startVoiceInput()
        } else {
            permissionDeniedNote = "Microphone permission denied. You can still type your request below."
        }
    }

    LaunchedEffect(messages.size, status) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val starterPrompts = remember {
        listOf(
            "Rooftop party tonight, override warm weather",
            "Refined office scent without animalics",
            "Dark smoky oud with rose for dinner",
            "Fresh crisp citrus for hot afternoon"
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Hero Studio Header with Acoustic Orb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_atelier),
                    contentDescription = "Sillage voice concierge backdrop",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.55f),
                                    ObsidianVoid.copy(alpha = 0.72f),
                                    ObsidianVoid
                                )
                            )
                        )
                )

                // Top actions row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "TWO-WAY AI",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = BurnishedGold
                        )
                        Text(
                            text = "Voice Concierge",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { viewModel.voiceEngine.setVoiceRepliesEnabled(!voiceEnabled) },
                            modifier = Modifier.testTag("toggle_voice_replies")
                        ) {
                            Icon(
                                if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = if (voiceEnabled) "Mute spoken replies" else "Enable spoken replies",
                                tint = if (voiceEnabled) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.resetConciergeChat() },
                            modifier = Modifier.testTag("reset_concierge_button")
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "Start fresh conversation",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Centered Orb & Live Status
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AcousticOrb(
                        isListening = isListening,
                        isSpeaking = isSpeaking,
                        isThinking = status is ConciergeStatus.Thinking || status is ConciergeStatus.Streaming,
                        rmsLevel = rmsLevel,
                        onClick = {
                            when {
                                isListening -> viewModel.stopVoiceInput()
                                isSpeaking -> viewModel.voiceEngine.stopSpeaking()
                                else -> {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        permissionDeniedNote = null
                                        viewModel.startVoiceInput()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        }
                    )
                    Text(
                        text = when (val s = status) {
                            ConciergeStatus.Idle -> if (criteria.overrideClimateEnabled) "Tap mic • Scenario override active" else "Tap mic to speak your mood"
                            ConciergeStatus.Listening -> partialTranscript.ifBlank { "Listening…" }
                            ConciergeStatus.Thinking -> "Consulting your 24-bottle vault…"
                            is ConciergeStatus.Streaming -> s.partialText
                            ConciergeStatus.Speaking -> "Speaking recommendation… tap orb to pause"
                            is ConciergeStatus.Error -> "Tap mic to retry"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when (status) {
                            ConciergeStatus.Listening -> BurnishedGoldBright
                            ConciergeStatus.Speaking -> CriteriaIncludeEmerald
                            is ConciergeStatus.Error -> CriteriaExcludeCrimson
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }

            permissionDeniedNote?.let { note ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CriteriaExcludeContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Conversation Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ConciergeBubble(
                        message = msg,
                        bottleMap = bottleMap,
                        isSpeaking = isSpeaking,
                        onSpeak = { viewModel.voiceEngine.speak(it, force = true) },
                        onStopSpeak = { viewModel.voiceEngine.stopSpeaking() },
                        onLogWear = { b, ov -> viewModel.logWear(b, ov) },
                        onInspect = { viewModel.openBottleDetail(it) },
                        onApplyCriteria = { viewModel.applyConciergeCriteria(it) }
                    )
                }
            }

            // Starter Prompt Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(starterPrompts) { prompt ->
                    Surface(
                        modifier = Modifier
                            .clickable { viewModel.askConcierge(prompt) }
                            .testTag("starter_prompt_chip"),
                        shape = RoundedCornerShape(999.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutline)
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Text Input Fallback Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Ask or refine criteria…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurnishedGold,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("concierge_text_input")
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = BurnishedGold,
                    modifier = Modifier
                        .size(52.dp)
                        .clickable(enabled = inputText.isNotBlank()) {
                            val query = inputText.trim()
                            inputText = ""
                            viewModel.askConcierge(query)
                        }
                        .testTag("concierge_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConciergeBubble(
    message: ConciergeMessage,
    bottleMap: Map<String, PerfumeBottle>,
    isSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onLogWear: (PerfumeBottle, Boolean) -> Unit,
    onInspect: (String) -> Unit,
    onApplyCriteria: (com.example.data.model.ConciergeRecommendation) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = when {
                message.isError -> CriteriaExcludeContainer
                message.isUser -> GoldContainer
                else -> ObsidianElevated
            },
            border = BorderStroke(
                1.dp,
                when {
                    message.isError -> CriteriaExcludeCrimson.copy(alpha = 0.6f)
                    message.isUser -> BurnishedGold.copy(alpha = 0.55f)
                    else -> ObsidianOutline
                }
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val rec = message.recommendation
                if (rec != null) {
                    val bottle = bottleMap[rec.selectedBottleId]
                    if (bottle != null) {
                        BottleArtworkBanner(
                            bottle = bottle,
                            height = 172.dp,
                            showOverrideBadge = rec.appliedOverride
                        )
                        if (rec.appliedOverride && rec.overrideExplanation.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldContainer,
                                border = BorderStroke(1.dp, OverrideAmberGlow.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "Climate Override: ${rec.overrideExplanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OverrideAmberGlow,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (rec.reasoning.isNotBlank()) {
                            Text(
                                text = rec.reasoning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onLogWear(bottle, rec.appliedOverride) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurnishedGold,
                                    contentColor = ObsidianVoid
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Wear")
                            }
                            OutlinedButton(
                                onClick = { if (isSpeaking) onStopSpeak() else onSpeak(rec.spokenReply) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    if (isSpeaking) Icons.Filled.Stop else Icons.Filled.VolumeUp,
                                    contentDescription = if (isSpeaking) "Stop speech" else "Replay speech",
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { onInspect(bottle.id) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ObsidianOutline)
                            ) {
                                Text("Notes", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        if (rec.suggestedIncludes.isNotEmpty() || rec.suggestedExcludes.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    rec.suggestedIncludes.forEach {
                                        Text(
                                            text = "+$it",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CriteriaIncludeEmerald
                                        )
                                    }
                                    rec.suggestedExcludes.forEach {
                                        Text(
                                            text = "-$it",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CriteriaExcludeCrimson
                                        )
                                    }
                                }
                                TextButton(onClick = { onApplyCriteria(rec) }) {
                                    Text("Apply to Pick", color = BurnishedGoldBright, fontSize = 12.sp)
                                }
                            }
                        }
                        if (rec.alternativeBottleIds.isNotEmpty()) {
                            val altNames = rec.alternativeBottleIds.mapNotNull { bottleMap[it]?.fullTitle }
                            if (altNames.isNotEmpty()) {
                                Text(
                                    text = "Alternatives: ${altNames.joinToString("  •  ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
