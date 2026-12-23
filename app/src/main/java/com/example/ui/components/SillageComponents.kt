package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccordEntry
import com.example.data.model.ClimateTag
import com.example.data.model.CriteriaState
import com.example.data.model.PerfumeBottle
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.ClimateCoolContainer
import com.example.ui.theme.ClimateCoolGlacier
import com.example.ui.theme.ClimateVersatileContainer
import com.example.ui.theme.ClimateVersatileSage
import com.example.ui.theme.ClimateWarmContainer
import com.example.ui.theme.ClimateWarmSolar
import com.example.ui.theme.CriteriaExcludeContainer
import com.example.ui.theme.CriteriaExcludeCrimson
import com.example.ui.theme.CriteriaIncludeContainer
import com.example.ui.theme.CriteriaIncludeEmerald
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OverrideAmberGlow

fun parseHexColor(hex: String, fallback: Color = BurnishedGold): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(value or 0xFF000000L)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun climateAccentColor(climate: ClimateTag): Color = when (climate) {
    ClimateTag.WARM -> ClimateWarmSolar
    ClimateTag.VERSATILE -> ClimateVersatileSage
    ClimateTag.COOL -> ClimateCoolGlacier
}

fun climateContainerColor(climate: ClimateTag): Color = when (climate) {
    ClimateTag.WARM -> ClimateWarmContainer
    ClimateTag.VERSATILE -> ClimateVersatileContainer
    ClimateTag.COOL -> ClimateCoolContainer
}

fun familyDrawableRes(climate: ClimateTag): Int = when (climate) {
    ClimateTag.WARM -> R.drawable.img_family_warm
    ClimateTag.VERSATILE -> R.drawable.img_family_versatile
    ClimateTag.COOL -> R.drawable.img_family_cool
}

fun scenarioIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "work" -> Icons.Filled.Work
    "celebration" -> Icons.Filled.Celebration
    "favorite" -> Icons.Filled.Favorite
    "wb_sunny" -> Icons.Filled.WbSunny
    "nights_stay" -> Icons.Filled.NightsStay
    "flight" -> Icons.Filled.Flight
    "water_drop" -> Icons.Filled.WaterDrop
    else -> Icons.Filled.AutoAwesome
}

@Composable
fun BottleArtworkBanner(
    bottle: PerfumeBottle,
    modifier: Modifier = Modifier,
    height: Dp = 156.dp,
    showOverrideBadge: Boolean = false
) {
    val accent = parseHexColor(bottle.accentHueHex)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = familyDrawableRes(bottle.visualClimate)),
            contentDescription = "${bottle.house} ${bottle.name} studio artwork",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        // Per-bottle bespoke atmospheric color wash & readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            ObsidianVoid.copy(alpha = 0.18f),
                            ObsidianVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        // Subtle radial monogram medallion top-left
        Box(
            modifier = Modifier
                .padding(10.dp)
                .align(Alignment.TopStart)
                .size(34.dp)
                .clip(CircleShape)
                .background(ObsidianVoid.copy(alpha = 0.72f))
                .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bottle.monogram,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = BurnishedGoldBright
            )
        }
        // Climate badge top-right
        Row(
            modifier = Modifier
                .padding(10.dp)
                .align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showOverrideBadge) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = OverrideAmberGlow.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = "OVERRIDE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianVoid,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            ClimatePill(climate = bottle.climateTag, compact = true)
        }
        // Concentration & year caption bottom-left
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = bottle.house.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                color = BurnishedGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = bottle.name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${bottle.concentration} • ${bottle.year}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ClimatePill(
    climate: ClimateTag,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = climateAccentColor(climate)
    val bg = climateContainerColor(climate)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Text(
            text = if (compact) climate.symbol else "${climate.symbol} ${climate.shortLabel}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.padding(horizontal = if (compact) 8.dp else 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ThreeStateChip(
    label: String,
    state: CriteriaState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = when (state) {
            CriteriaState.NEUTRAL -> ObsidianElevated
            CriteriaState.INCLUDE -> CriteriaIncludeContainer
            CriteriaState.EXCLUDE -> CriteriaExcludeContainer
        },
        label = "chipBg"
    )
    val border by animateColorAsState(
        targetValue = when (state) {
            CriteriaState.NEUTRAL -> ObsidianOutline
            CriteriaState.INCLUDE -> CriteriaIncludeEmerald
            CriteriaState.EXCLUDE -> CriteriaExcludeCrimson
        },
        label = "chipBorder"
    )
    val fg by animateColorAsState(
        targetValue = when (state) {
            CriteriaState.NEUTRAL -> MaterialTheme.colorScheme.onSurface
            CriteriaState.INCLUDE -> CriteriaIncludeEmerald
            CriteriaState.EXCLUDE -> CriteriaExcludeCrimson
        },
        label = "chipFg"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("criteria_chip_${label.lowercase().replace(" ", "_")}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (state) {
                CriteriaState.INCLUDE -> Icon(
                    Icons.Filled.Check,
                    contentDescription = "Included",
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                CriteriaState.EXCLUDE -> Icon(
                    Icons.Filled.Block,
                    contentDescription = "Excluded",
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                CriteriaState.NEUTRAL -> Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                textDecoration = if (state == CriteriaState.EXCLUDE) TextDecoration.LineThrough else TextDecoration.None
            )
        }
    }
}

@Composable
fun AccordStrengthBar(
    accord: AccordEntry,
    modifier: Modifier = Modifier,
    accentColor: Color = BurnishedGold
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = accord.name,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${accord.strength}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (accord.strength / 100f).coerceIn(0.1f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accentColor.copy(alpha = 0.65f), accentColor)
                        )
                    )
            )
        }
    }
}

@Composable
fun NotePyramidTier(
    title: String,
    notes: List<String>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = notes.joinToString("  •  ").ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun AcousticOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "orbPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 650 else if (isThinking) 900 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val dynamicBoost = if (isListening) rmsLevel * 0.28f else 0f
    val ringColor = when {
        isListening -> BurnishedGoldBright
        isSpeaking -> CriteriaIncludeEmerald
        isThinking -> ClimateWarmSolar
        else -> BurnishedGold.copy(alpha = 0.55f)
    }

    Box(
        modifier = modifier
            .size(132.dp)
            .clickable(onClick = onClick)
            .testTag("voice_mic_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension / 2f
            if (isListening || isSpeaking || isThinking) {
                drawCircle(
                    color = ringColor.copy(alpha = 0.14f),
                    radius = (baseRadius * (0.90f * pulse + dynamicBoost)).coerceAtMost(baseRadius)
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.24f),
                    radius = (baseRadius * (0.72f * pulse + dynamicBoost * 0.5f)).coerceAtMost(baseRadius)
                )
            } else {
                drawCircle(
                    color = GoldContainer.copy(alpha = 0.55f),
                    radius = baseRadius * 0.72f
                )
            }
        }
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = if (isListening) BurnishedGold else GoldContainer,
            border = BorderStroke(1.5.dp, ringColor),
            shadowElevation = if (isListening) 10.dp else 4.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = when {
                        isSpeaking -> Icons.Filled.GraphicEq
                        isThinking -> Icons.Filled.AutoAwesome
                        else -> Icons.Filled.Mic
                    },
                    contentDescription = if (isListening) "Stop listening" else "Speak to Sillage concierge",
                    tint = if (isListening) ObsidianVoid else BurnishedGoldBright,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}
