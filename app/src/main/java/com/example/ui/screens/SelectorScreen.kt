package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ClimateTag
import com.example.data.model.CriteriaState
import com.example.data.model.DataUiState
import com.example.data.model.PerfumeBottle
import com.example.data.model.ScenarioRule
import com.example.data.model.ScoredBottle
import com.example.data.model.TimeOfDay
import com.example.data.seed.DefaultCollection
import com.example.ui.components.BottleArtworkBanner
import com.example.ui.components.ClimatePill
import com.example.ui.components.ThreeStateChip
import com.example.ui.components.climateAccentColor
import com.example.ui.components.climateContainerColor
import com.example.ui.components.scenarioIconForKey
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.CriteriaExcludeContainer
import com.example.ui.theme.CriteriaExcludeCrimson
import com.example.ui.theme.CriteriaIncludeContainer
import com.example.ui.theme.CriteriaIncludeEmerald
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianContainerHigh
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineVariant
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OverrideAmberGlow
import com.example.ui.viewmodel.SillageViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SelectorScreen(
    viewModel: SillageViewModel,
    onOpenConcierge: () -> Unit,
    onSignOut: () -> Unit
) {
    val perfumesState by viewModel.perfumesState.collectAsStateWithLifecycle()
    val scenariosState by viewModel.scenariosState.collectAsStateWithLifecycle()
    val criteria by viewModel.criteria.collectAsStateWithLifecycle()
    val matching by viewModel.matchingBottles.collectAsStateWithLifecycle()
    val picked by viewModel.pickedBottle.collectAsStateWithLifecycle()
    val runnerUps by viewModel.runnerUps.collectAsStateWithLifecycle()
    val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()

    var criteriaExpanded by remember { mutableStateOf(false) }
    var activeCriteriaTab by remember { mutableStateOf(0) } // 0=Accords, 1=Notes, 2=Houses

    val bottles = (perfumesState as? DataUiState.Success)?.data.orEmpty()
    val scenarios = (scenariosState as? DataUiState.Success)?.data.orEmpty()
    val activeScenario = scenarios.firstOrNull { it.id == criteria.activeScenarioId }
    val houses = remember(bottles) { bottles.map { it.house }.distinct().sorted() }
    val overriddenCount = matching.count { it.usedClimateOverride }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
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
                            text = "FRAGRANCE SELECTOR",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = BurnishedGold
                        )
                        Text(
                            text = "Sillage",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenConcierge,
                            modifier = Modifier.testTag("selector_voice_shortcut")
                        ) {
                            Icon(
                                Icons.Filled.Mic,
                                contentDescription = "Open Voice Concierge",
                                tint = BurnishedGoldBright
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                Icons.Filled.Logout,
                                contentDescription = "Sign out",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isSeeding || perfumesState is DataUiState.Loading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianElevated,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = BurnishedGold,
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Synchronizing your 24-bottle vault…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (perfumesState is DataUiState.Error) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CriteriaExcludeContainer,
                        border = BorderStroke(1.dp, CriteriaExcludeCrimson.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = (perfumesState as DataUiState.Error).message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Climate Selection
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Climate",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (criteria.selectedClimate == null) "Showing all 24" else "⚖️ Versatile always fits",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClimateFilterButton(
                            label = "Any",
                            selected = criteria.selectedClimate == null,
                            accent = BurnishedGold,
                            container = GoldContainer,
                            onClick = { viewModel.selectClimate(null) },
                            modifier = Modifier.weight(0.8f)
                        )
                        ClimateTag.entries.forEach { tag ->
                            ClimateFilterButton(
                                label = "${tag.symbol} ${tag.shortLabel}",
                                selected = criteria.selectedClimate == tag,
                                accent = climateAccentColor(tag),
                                container = climateContainerColor(tag),
                                onClick = { viewModel.selectClimate(tag) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Scenarios with Climate Override
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Occasion & Scenario",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(scenarios, key = { it.id }) { scenario ->
                            val selected = criteria.activeScenarioId == scenario.id
                            ScenarioSelectCard(
                                scenario = scenario,
                                selected = selected,
                                onClick = { viewModel.selectScenario(scenario) }
                            )
                        }
                    }

                    AnimatedVisibility(visible = activeScenario != null) {
                        activeScenario?.let { scenario ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (criteria.overrideClimateEnabled) GoldContainer.copy(alpha = 0.72f) else ObsidianElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (criteria.overrideClimateEnabled) OverrideAmberGlow.copy(alpha = 0.65f) else ObsidianOutline
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${scenario.name}: Override Climate Tags",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (criteria.overrideClimateEnabled) BurnishedGoldBright else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (criteria.overrideClimateEnabled) {
                                                if (overriddenCount > 0) "Unlocking $overriddenCount off-climate bottle${if (overriddenCount == 1) "" else "s"} for ${scenario.name}."
                                                else "Enabled — occasion mood can bypass weather tags."
                                            } else {
                                                "Strictly obeying your climate filter."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Switch(
                                        checked = criteria.overrideClimateEnabled,
                                        onCheckedChange = { viewModel.setOverrideClimateEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianVoid,
                                            checkedTrackColor = OverrideAmberGlow,
                                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            uncheckedTrackColor = ObsidianContainerHigh
                                        ),
                                        modifier = Modifier.testTag("scenario_climate_override_switch")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Inclusive / Exclusive Criteria
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { criteriaExpanded = !criteriaExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("criteria_panel_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Include & Exclude Criteria",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val inc = criteria.activeIncludeCount
                                    val exc = criteria.activeExcludeCount
                                    Text(
                                        text = if (inc == 0 && exc == 0) {
                                            "Tap any chip: Neutral → Include → Exclude"
                                        } else {
                                            "$inc included · $exc excluded"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (criteria.hasActiveFilters) {
                                    IconButton(
                                        onClick = { viewModel.clearCriteria() },
                                        modifier = Modifier.testTag("clear_criteria_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Clear,
                                            contentDescription = "Clear all filters",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Icon(
                                    if (criteriaExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = BurnishedGold
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = criteriaExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                HorizontalDivider(color = ObsidianOutlineVariant)

                                // Sub-tabs for Accords / Notes / Houses
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Accords", "Notes", "Houses").forEachIndexed { idx, label ->
                                        val selected = activeCriteriaTab == idx
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { activeCriteriaTab = idx },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (selected) GoldContainer else ObsidianElevated,
                                            border = BorderStroke(1.dp, if (selected) BurnishedGold else ObsidianOutline)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    when (activeCriteriaTab) {
                                        0 -> DefaultCollection.curatedAccords.forEach { accord ->
                                            ThreeStateChip(
                                                label = accord,
                                                state = criteria.accordCriteria[accord] ?: CriteriaState.NEUTRAL,
                                                onClick = { viewModel.cycleAccordCriteria(accord) }
                                            )
                                        }
                                        1 -> DefaultCollection.curatedNotes.forEach { note ->
                                            ThreeStateChip(
                                                label = note,
                                                state = criteria.noteCriteria[note] ?: CriteriaState.NEUTRAL,
                                                onClick = { viewModel.cycleNoteCriteria(note) }
                                            )
                                        }
                                        else -> houses.forEach { house ->
                                            ThreeStateChip(
                                                label = house,
                                                state = criteria.houseCriteria[house] ?: CriteriaState.NEUTRAL,
                                                onClick = { viewModel.cycleHouseCriteria(house) }
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = ObsidianOutlineVariant)

                                // Time of Day & Quick Flags
                                Text(
                                    text = "TIME OF DAY & ROTATION",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                    color = BurnishedGold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(null to "Any Time", TimeOfDay.DAY to "Day", TimeOfDay.NIGHT to "Night").forEach { (tod, label) ->
                                        val selected = criteria.timeOfDayFilter == tod
                                        Surface(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { viewModel.setTimeOfDayFilter(tod) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (selected) GoldContainer else ObsidianElevated,
                                            border = BorderStroke(1.dp, if (selected) BurnishedGold else ObsidianOutline)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { viewModel.toggleFavoritesOnly() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (criteria.favoritesOnly) GoldContainer else ObsidianElevated,
                                        border = BorderStroke(1.dp, if (criteria.favoritesOnly) BurnishedGold else ObsidianOutline)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Favorite,
                                                contentDescription = null,
                                                tint = if (criteria.favoritesOnly) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Favorites",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (criteria.favoritesOnly) BurnishedGoldBright else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Minimum Sillage Slider
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Minimum Sillage",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${criteria.minSillage} / 10",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BurnishedGoldBright
                                        )
                                    }
                                    Slider(
                                        value = criteria.minSillage.toFloat(),
                                        onValueChange = { viewModel.setSillageRange(it.toInt(), criteria.maxSillage.coerceAtLeast(it.toInt())) },
                                        valueRange = 1f..10f,
                                        steps = 8,
                                        colors = SliderDefaults.colors(
                                            thumbColor = BurnishedGold,
                                            activeTrackColor = BurnishedGold,
                                            inactiveTrackColor = ObsidianContainerHigh
                                        )
                                    )
                                }

                                // Cooldown selector
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Avoid Recently Worn",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(0 to "Off", 2 to "2d", 5 to "5d", 10 to "10d").forEach { (days, label) ->
                                            val selected = criteria.excludeWornLastDays == days
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { viewModel.setCooldownDays(days) },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) CriteriaIncludeContainer else ObsidianElevated,
                                                border = BorderStroke(1.dp, if (selected) CriteriaIncludeEmerald else ObsidianOutline)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (selected) CriteriaIncludeEmerald else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pick CTA Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.pickBestScent(surprise = false) },
                        enabled = bottles.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("pick_scent_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pick My Scent (${matching.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.pickBestScent(surprise = true) },
                        enabled = matching.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("surprise_scent_button")
                    ) {
                        Icon(
                            Icons.Filled.Casino,
                            contentDescription = "Surprise me",
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Ceremonial Pick Showcase
            picked?.let { winner ->
                item {
                    PickedBottleShowcase(
                        scored = winner,
                        onSpeak = { viewModel.speakPickedBottle() },
                        onLogWear = { viewModel.logWear(winner.bottle, winner.usedClimateOverride) },
                        onInspect = { viewModel.openBottleDetail(winner.bottle.id) },
                        onReroll = { viewModel.pickBestScent(surprise = true) }
                    )
                }
            }

            if (picked != null && runnerUps.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Also Strong Matches",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        runnerUps.forEach { alt ->
                            RunnerUpRow(
                                scored = alt,
                                onClick = { viewModel.openBottleDetail(alt.bottle.id) }
                            )
                        }
                    }
                }
            }

            // Live Eligible Pool Preview (when nothing picked yet)
            if (picked == null && bottles.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Eligible Right Now (${matching.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (overriddenCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = GoldContainer,
                                border = BorderStroke(1.dp, OverrideAmberGlow.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "$overriddenCount overridden",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OverrideAmberGlow,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
                if (matching.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianElevated,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "No bottles match this exact combination.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Remove an exclusion or flip Override Climate ON for your occasion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { viewModel.clearCriteria() }) {
                                    Text("Reset Filters", color = BurnishedGoldBright)
                                }
                            }
                        }
                    }
                } else {
                    items(matching.take(6), key = { it.bottle.id }) { itemScored ->
                        RunnerUpRow(
                            scored = itemScored,
                            onClick = { viewModel.openBottleDetail(itemScored.bottle.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClimateFilterButton(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("climate_filter_${label.lowercase().replace(Regex("[^a-z]"), "")}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) container else ObsidianElevated,
        border = BorderStroke(1.dp, if (selected) accent else ObsidianOutline)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScenarioSelectCard(
    scenario: ScenarioRule,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        selected && scenario.overrideClimate -> OverrideAmberGlow
        selected -> BurnishedGold
        else -> ObsidianOutline
    }
    Surface(
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
            .testTag("scenario_card_${scenario.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) GoldContainer else ObsidianSurface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = scenarioIconForKey(scenario.iconKey),
                    contentDescription = null,
                    tint = if (selected) BurnishedGoldBright else BurnishedGold,
                    modifier = Modifier.size(20.dp)
                )
                if (scenario.overrideClimate) {
                    Text(
                        text = "OVR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = OverrideAmberGlow
                    )
                }
            }
            Text(
                text = scenario.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (scenario.overrideClimate) "Overrides climate" else "Follows climate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickedBottleShowcase(
    scored: ScoredBottle,
    onSpeak: () -> Unit,
    onLogWear: () -> Unit,
    onInspect: () -> Unit,
    onReroll: () -> Unit
) {
    val bottle = scored.bottle
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianElevated),
        border = BorderStroke(1.2.dp, if (scored.usedClimateOverride) OverrideAmberGlow.copy(alpha = 0.7f) else BurnishedGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BottleArtworkBanner(
                bottle = bottle,
                height = 196.dp,
                showOverrideBadge = scored.usedClimateOverride
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                scored.matchReasons.forEach { reason ->
                    val isOverride = reason.startsWith("Override:")
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isOverride) GoldContainer else ObsidianContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isOverride) OverrideAmberGlow.copy(alpha = 0.7f) else ObsidianOutline
                        )
                    ) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverride) OverrideAmberGlow else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Text(
                text = "Key Notes: ${bottle.topNotes.take(2).joinToString(", ")} · ${bottle.heartNotes.take(2).joinToString(", ")} · ${bottle.baseNotes.take(2).joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLogWear,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("log_wear_button")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wear Today")
                }
                OutlinedButton(
                    onClick = onSpeak,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("speak_result_button")
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = "Speak recommendation", tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onReroll,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.testTag("reroll_pick_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Pick another", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                }
            }
            TextButton(
                onClick = onInspect,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("View Fragrantica / Parfumo Pyramid →", color = BurnishedGoldBright)
            }
        }
    }
}

@Composable
private fun RunnerUpRow(
    scored: ScoredBottle,
    onClick: () -> Unit
) {
    val bottle: PerfumeBottle = scored.bottle
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (scored.usedClimateOverride) OverrideAmberGlow.copy(alpha = 0.45f) else ObsidianOutlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = bottle.house.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = BurnishedGold
                )
                Text(
                    text = bottle.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = bottle.parsedAccords.take(3).joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (scored.usedClimateOverride) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = GoldContainer
                    ) {
                        Text(
                            text = "OVR",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OverrideAmberGlow,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                ClimatePill(climate = bottle.climateTag, compact = true)
            }
        }
    }
}
