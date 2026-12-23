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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ClimateTag
import com.example.data.model.DataUiState
import com.example.data.model.PerfumeBottle
import com.example.data.model.TimeOfDay
import com.example.ui.components.AccordStrengthBar
import com.example.ui.components.BottleArtworkBanner
import com.example.ui.components.ClimatePill
import com.example.ui.components.NotePyramidTier
import com.example.ui.components.climateAccentColor
import com.example.ui.components.climateContainerColor
import com.example.ui.components.parseHexColor
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.ClimateCoolGlacier
import com.example.ui.theme.ClimateVersatileSage
import com.example.ui.theme.ClimateWarmSolar
import com.example.ui.theme.CriteriaExcludeCrimson
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianContainerHigh
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineVariant
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.SillageViewModel

@Composable
fun CollectionScreen(
    viewModel: SillageViewModel
) {
    val perfumesState by viewModel.perfumesState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var climateFilter by remember { mutableStateOf<ClimateTag?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allBottles = (perfumesState as? DataUiState.Success)?.data.orEmpty()
    val filtered = remember(allBottles, query, climateFilter, favoritesOnly) {
        val q = query.trim().lowercase()
        allBottles.filter { b ->
            val matchClimate = climateFilter == null || b.climateTag == climateFilter
            val matchFav = !favoritesOnly || b.favorite
            val matchText = q.isEmpty() ||
                b.house.lowercase().contains(q) ||
                b.name.lowercase().contains(q) ||
                b.family.lowercase().contains(q) ||
                b.perfumer.lowercase().contains(q) ||
                b.allNotes.any { it.lowercase().contains(q) } ||
                b.parsedAccords.any { it.name.lowercase().contains(q) }
            matchClimate && matchFav && matchText
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "FRAGRANTICA & PARFUMO ARCHIVE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                        color = BurnishedGold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "The Vault",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filtered.size} / ${allBottles.size} bottles",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search house, note, accord, perfumer…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = BurnishedGold) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BurnishedGold,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vault_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        VaultFilterChip(
                            label = "All (${allBottles.size})",
                            selected = climateFilter == null && !favoritesOnly,
                            accent = BurnishedGold,
                            container = GoldContainer,
                            onClick = {
                                climateFilter = null
                                favoritesOnly = false
                            }
                        )
                    }
                    items(ClimateTag.entries) { tag ->
                        val count = allBottles.count { it.climateTag == tag }
                        VaultFilterChip(
                            label = "${tag.symbol} ${tag.shortLabel} ($count)",
                            selected = climateFilter == tag,
                            accent = climateAccentColor(tag),
                            container = climateContainerColor(tag),
                            onClick = { climateFilter = if (climateFilter == tag) null else tag }
                        )
                    }
                    item {
                        VaultFilterChip(
                            label = "♥ Favorites",
                            selected = favoritesOnly,
                            accent = BurnishedGoldBright,
                            container = GoldContainer,
                            onClick = { favoritesOnly = !favoritesOnly }
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { bottle ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openBottleDetail(bottle.id) }
                        .testTag("vault_bottle_${bottle.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ObsidianOutlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BottleArtworkBanner(bottle = bottle, height = 148.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bottle.family,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BurnishedGoldBright
                                )
                                Text(
                                    text = bottle.parsedAccords.take(4).joinToString(" · ") { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (bottle.wearCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ObsidianContainerHigh
                                    ) {
                                        Text(
                                            text = "${bottle.wearCount}×",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                IconButton(
                                    onClick = { viewModel.toggleFavorite(bottle) },
                                    modifier = Modifier.testTag("fav_toggle_${bottle.id}")
                                ) {
                                    Icon(
                                        if (bottle.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                        contentDescription = "Toggle favorite",
                                        tint = if (bottle.favorite) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = BurnishedGold,
            contentColor = ObsidianVoid,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_bottle_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add bottle to vault")
        }
    }

    if (showAddDialog) {
        AddBottleDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { newBottle ->
                viewModel.addBottle(newBottle)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun VaultFilterChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    container: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) container else ObsidianElevated,
        border = BorderStroke(1.dp, if (selected) accent else ObsidianOutline)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BottleDetailBottomSheet(
    bottle: PerfumeBottle,
    onDismiss: () -> Unit,
    onWearToday: () -> Unit,
    onAskConcierge: (String) -> Unit,
    onSaveChanges: (ClimateTag, Boolean, String, Int, Int, TimeOfDay, List<String>) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editClimate by remember(bottle.id) { mutableStateOf(bottle.climateTag) }
    var editFav by remember(bottle.id) { mutableStateOf(bottle.favorite) }
    var editNotes by remember(bottle.id) { mutableStateOf(bottle.userNotes) }
    var editSillage by remember(bottle.id) { mutableIntStateOf(bottle.sillage) }
    var editLongevity by remember(bottle.id) { mutableIntStateOf(bottle.longevity) }
    var editTimeOfDay by remember(bottle.id) { mutableStateOf(bottle.timeOfDayTag) }

    val accent = parseHexColor(bottle.accentHueHex)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BottleArtworkBanner(bottle = bottle, height = 204.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bottle.perfumer.ifBlank { "Master Perfumer" },
                        style = MaterialTheme.typography.titleSmall,
                        color = BurnishedGoldBright
                    )
                    Text(
                        text = "${bottle.family} • ${bottle.referenceSource}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { editFav = !editFav }) {
                    Icon(
                        if (editFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (editFav) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onWearToday()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Wear Today")
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onAskConcierge("Tell me when to best wear ${bottle.house} ${bottle.name} and whether it fits today's mood.")
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask AI", color = BurnishedGoldBright)
                }
            }

            // Performance Snapshot
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip(label = "Sillage", value = "$editSillage/10", modifier = Modifier.weight(1f))
                StatChip(label = "Longevity", value = "$editLongevity/10", modifier = Modifier.weight(1f))
                StatChip(label = "Worn", value = "${bottle.wearCount}×", modifier = Modifier.weight(1f))
            }

            // Accords
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MAIN ACCORDS",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = BurnishedGold
                )
                bottle.parsedAccords.forEach { accord ->
                    AccordStrengthBar(accord = accord, accentColor = accent)
                }
            }

            HorizontalDivider(color = ObsidianOutlineVariant)

            // Olfactory Pyramid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "OLFACTORY PYRAMID",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                    color = BurnishedGold
                )
                NotePyramidTier("Top Notes", bottle.topNotes, ClimateWarmSolar)
                NotePyramidTier("Heart Notes", bottle.heartNotes, ClimateVersatileSage)
                NotePyramidTier("Base Notes", bottle.baseNotes, ClimateCoolGlacier)
            }

            HorizontalDivider(color = ObsidianOutlineVariant)

            // Editable Attributes
            Text(
                text = "EDIT CLIMATE & NOTES",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = BurnishedGold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClimateTag.entries.forEach { tag ->
                    VaultFilterChip(
                        label = "${tag.symbol} ${tag.shortLabel}",
                        selected = editClimate == tag,
                        accent = climateAccentColor(tag),
                        container = climateContainerColor(tag),
                        onClick = { editClimate = tag }
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeOfDay.entries.forEach { tod ->
                    VaultFilterChip(
                        label = tod.label,
                        selected = editTimeOfDay == tod,
                        accent = BurnishedGoldBright,
                        container = GoldContainer,
                        onClick = { editTimeOfDay = tod }
                    )
                }
            }

            Column {
                Text("Sillage: $editSillage/10", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = editSillage.toFloat(),
                    onValueChange = { editSillage = it.toInt() },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = BurnishedGold)
                )
                Text("Longevity: $editLongevity/10", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = editLongevity.toFloat(),
                    onValueChange = { editLongevity = it.toInt() },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = BurnishedGold)
                )
            }

            OutlinedTextField(
                value = editNotes,
                onValueChange = { editNotes = it },
                label = { Text("Personal Impressions / Batch Notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BurnishedGold,
                    unfocusedBorderColor = ObsidianOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = CriteriaExcludeCrimson, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove", color = CriteriaExcludeCrimson)
                }
                Button(
                    onClick = {
                        onSaveChanges(
                            editClimate, editFav, editNotes, editSillage, editLongevity, editTimeOfDay, bottle.occasions
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ObsidianOutlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = BurnishedGoldBright)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddBottleDialog(
    onDismiss: () -> Unit,
    onAdd: (PerfumeBottle) -> Unit
) {
    var house by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var perfumer by remember { mutableStateOf("") }
    var family by remember { mutableStateOf("Amber Woody") }
    var notesCsv by remember { mutableStateOf("") }
    var climate by remember { mutableStateOf(ClimateTag.VERSATILE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text("Add Bottle to Vault", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = house,
                    onValueChange = { house = it },
                    label = { Text("House / Brand") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Perfume Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = perfumer,
                    onValueChange = { perfumer = it },
                    label = { Text("Perfumer (optional)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = family,
                    onValueChange = { family = it },
                    label = { Text("Olfactory Family") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = notesCsv,
                    onValueChange = { notesCsv = it },
                    label = { Text("Key Notes (comma-separated)") },
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClimateTag.entries.forEach { tag ->
                        ClimatePill(
                            climate = tag,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { climate = tag }
                        )
                    }
                }
                Text(
                    text = "Selected climate: ${climate.symbol} ${climate.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGoldBright
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val notes = notesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    onAdd(
                        PerfumeBottle(
                            house = house.trim(),
                            name = name.trim(),
                            perfumer = perfumer.trim().ifBlank { "Unknown" },
                            family = family.trim().ifBlank { "Amber Woody" },
                            climate = climate.name,
                            visualGroup = climate.name,
                            topNotes = notes.take(3).ifEmpty { listOf("Bergamot") },
                            heartNotes = notes.drop(3).take(3),
                            baseNotes = notes.drop(6).take(3),
                            accordTags = listOf("Woody:80", "Amber:75"),
                            occasions = listOf("Office", "Date Night")
                        )
                    )
                },
                enabled = house.isNotBlank() && name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianVoid)
            ) {
                Text("Add Bottle")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}
