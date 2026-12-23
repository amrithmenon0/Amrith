package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DataUiState
import com.example.data.model.ScenarioRule
import com.example.data.model.WearLog
import com.example.data.seed.DefaultCollection
import com.example.ui.components.scenarioIconForKey
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.CriteriaExcludeCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianContainerHigh
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineVariant
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OverrideAmberGlow
import com.example.ui.viewmodel.SillageViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ScenariosHistoryScreen(
    viewModel: SillageViewModel
) {
    val scenariosState by viewModel.scenariosState.collectAsStateWithLifecycle()
    val logsState by viewModel.wearLogsState.collectAsStateWithLifecycle()
    var showCreateScenario by remember { mutableStateOf(false) }

    val scenarios = (scenariosState as? DataUiState.Success)?.data.orEmpty()
    val logs = (logsState as? DataUiState.Success)?.data.orEmpty()
    val formatter = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CLIMATE OVERRIDE RULES",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = BurnishedGold
                        )
                        Text(
                            text = "Scenarios & Log",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Button(
                        onClick = { showCreateScenario = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("add_scenario_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }

            item {
                Text(
                    text = "Toggle which occasions (such as Party, Date Night, or Formal Gala) are allowed to override your bottle climate tags.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(scenarios, key = { it.id }) { scenario ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(
                        1.dp,
                        if (scenario.overrideClimate) OverrideAmberGlow.copy(alpha = 0.45f) else ObsidianOutlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (scenario.overrideClimate) GoldContainer else ObsidianElevated,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = scenarioIconForKey(scenario.iconKey),
                                        contentDescription = null,
                                        tint = if (scenario.overrideClimate) OverrideAmberGlow else BurnishedGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = scenario.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (scenario.overrideClimate) {
                                        Text(
                                            text = "OVERRIDE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = OverrideAmberGlow
                                        )
                                    }
                                }
                                Text(
                                    text = scenario.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Sillage ${scenario.sillageMin}–${scenario.sillageMax}/10 • ${scenario.includedAccords.take(3).joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Switch(
                                checked = scenario.overrideClimate,
                                onCheckedChange = { viewModel.toggleScenarioOverrideDefault(scenario) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianVoid,
                                    checkedTrackColor = OverrideAmberGlow,
                                    uncheckedTrackColor = ObsidianContainerHigh
                                )
                            )
                            if (scenario.custom) {
                                IconButton(onClick = { viewModel.deleteScenario(scenario) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete custom scenario",
                                        tint = CriteriaExcludeCrimson,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Wear History (${logs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (logs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No wears logged yet. Tap 'Wear Today' on any picked bottle or detail card to track your rotation.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(logs, key = { it.id }) { log ->
                    WearLogCard(
                        log = log,
                        timestampLabel = log.createdAt?.toDate()?.let { formatter.format(it) } ?: "Just now",
                        onOpenBottle = { viewModel.openBottleDetail(log.bottleId) },
                        onDelete = { viewModel.deleteWearLog(log.id) }
                    )
                }
            }
        }
    }

    if (showCreateScenario) {
        CreateScenarioDialog(
            onDismiss = { showCreateScenario = false },
            onSave = { scenario ->
                viewModel.saveScenario(scenario, isNew = true)
                showCreateScenario = false
            }
        )
    }
}

@Composable
private fun WearLogCard(
    log: WearLog,
    timestampLabel: String,
    onOpenBottle: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenBottle),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${log.house} ${log.bottleName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${log.scenarioName} • $timestampLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (log.wasOverride) {
                        Text(
                            text = "OVR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OverrideAmberGlow
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete wear log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateScenarioDialog(
    onDismiss: () -> Unit,
    onSave: (ScenarioRule) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var overrideClimate by remember { mutableStateOf(true) }
    var sillageMin by remember { mutableIntStateOf(6) }
    val chosenAccords = remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("Create Scenario", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Scenario Name (e.g. Wedding)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Mood & Guidance") },
                    singleLine = false,
                    maxLines = 2
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Override Climate Tags", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = overrideClimate,
                        onCheckedChange = { overrideClimate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = OverrideAmberGlow
                        )
                    )
                }
                Text("Min Sillage: $sillageMin/10", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = sillageMin.toFloat(),
                    onValueChange = { sillageMin = it.toInt() },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = BurnishedGold)
                )
                Text("Preferred Accords", style = MaterialTheme.typography.labelMedium, color = BurnishedGold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultCollection.curatedAccords.take(12).forEach { accord ->
                        val selected = accord in chosenAccords.value
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    chosenAccords.value = if (selected) {
                                        chosenAccords.value - accord
                                    } else {
                                        chosenAccords.value + accord
                                    }
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) GoldContainer else ObsidianSurface,
                            border = BorderStroke(1.dp, if (selected) BurnishedGold else ObsidianOutline)
                        ) {
                            Text(
                                text = accord,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ScenarioRule(
                            name = name.trim(),
                            description = description.trim().ifBlank { "Custom scenario with tailored mood rules." },
                            iconKey = "auto_awesome",
                            overrideClimate = overrideClimate,
                            preferredClimates = listOf("COOL", "VERSATILE", "WARM"),
                            sillageMin = sillageMin,
                            sillageMax = 10,
                            includedAccords = chosenAccords.value.toList(),
                            excludedAccords = emptyList(),
                            custom = true
                        )
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
