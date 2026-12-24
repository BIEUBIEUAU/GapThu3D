package com.example.claw3d.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.data.PlayerProgress
import com.example.claw3d.data.PlushSpec
import com.example.claw3d.data.Rarity

@Composable
fun CollectionScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var selectedRarity by remember { mutableStateOf<Rarity?>(null) }
    var inspectedPlush by remember { mutableStateOf<PlushSpec?>(null) }

    val allPlush = remember { ClawCatalog.allPlushies }
    val filtered = remember(selectedRarity) {
        if (selectedRarity == null) allPlush else allPlush.filter { it.rarity == selectedRarity }
    }
    val ownedUnique = progress.uniqueOwnedCount()
    val totalCount = allPlush.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1A1038), ArcadeColors.BgDeep))
            ),
    ) {
        SecondaryHeader(
            title = "Bộ sưu tập thú bông",
            subtitle = "Đã sở hữu $ownedUnique / $totalCount mẫu",
            onBack = onBack,
            backTag = "collection_back_button",
        )

        // Completion progress bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
        ) {
            LinearProgressIndicator(
                progress = { if (totalCount == 0) 0f else ownedUnique.toFloat() / totalCount },
                color = ArcadeColors.ArcadeGold,
                trackColor = ArcadeColors.BgCardElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50)),
            )

            Spacer(Modifier.height(10.dp))

            // Rarity filter chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedRarity == null,
                        onClick = { selectedRarity = null },
                        label = { Text("Tất cả ($totalCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ArcadeColors.NeonPink,
                            selectedLabelColor = Color.White,
                        ),
                        modifier = Modifier.testTag("filter_rarity_all"),
                    )
                }
                items(Rarity.entries) { rarity ->
                    val count = allPlush.count { it.rarity == rarity }
                    val rc = rarity.composeColor()
                    FilterChip(
                        selected = selectedRarity == rarity,
                        onClick = { selectedRarity = rarity },
                        label = { Text("${rarity.labelVi} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = rc.copy(alpha = 0.28f),
                            selectedLabelColor = rc,
                        ),
                        modifier = Modifier.testTag("filter_rarity_${rarity.name.lowercase()}"),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .widthIn(max = 920.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            items(filtered, key = { it.id }) { spec ->
                val count = progress.ownedCounts[spec.id] ?: 0
                val owned = count > 0
                val rc = spec.rarity.composeColor()
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (owned) ArcadeColors.BgCard else ArcadeColors.BgCard.copy(alpha = 0.55f),
                    border = BorderStroke(
                        width = if (owned) 1.5.dp else 1.dp,
                        color = if (owned) rc.copy(alpha = 0.72f) else ArcadeColors.BorderGlow.copy(alpha = 0.45f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { inspectedPlush = spec }
                        .testTag("plush_card_${spec.id}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.TopEnd,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                        ) {
                            PlushBadgeArt(
                                spec = spec,
                                isLocked = !owned,
                                modifier = Modifier
                                    .size(78.dp)
                                    .align(Alignment.Center),
                            )
                            if (owned) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = ArcadeColors.BgDeep,
                                    border = BorderStroke(1.dp, rc),
                                ) {
                                    Text(
                                        text = "x$count",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ArcadeMono),
                                        color = rc,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Chưa sở hữu",
                                    tint = ArcadeColors.TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (owned) spec.nameVi else "???",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (owned) ArcadeColors.TextPrimary else ArcadeColors.TextSecondary.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = spec.rarity.labelVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = rc.copy(alpha = if (owned) 1f else 0.55f),
                        )
                    }
                }
            }
        }
    }

    inspectedPlush?.let { spec ->
        val count = progress.ownedCounts[spec.id] ?: 0
        val owned = count > 0
        val machine = ClawCatalog.machines.firstOrNull { it.id == spec.machineId }
        val rc = spec.rarity.composeColor()

        AlertDialog(
            onDismissRequest = { inspectedPlush = null },
            containerColor = ArcadeColors.BgCard,
            title = {
                Text(
                    text = if (owned) spec.nameVi else "Thú bí ẩn",
                    color = ArcadeColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    PlushBadgeArt(
                        spec = spec,
                        isLocked = !owned,
                        modifier = Modifier.size(124.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = rc.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, rc),
                    ) {
                        Text(
                            text = spec.rarity.labelVi,
                            style = MaterialTheme.typography.labelMedium,
                            color = rc,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Máy: ${machine?.nameVi ?: "Khu vui chơi"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArcadeColors.TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = ArcadeColors.ArcadeGold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+${spec.rarity.bonusCoins} xu", color = ArcadeColors.ArcadeGold, style = MaterialTheme.typography.labelMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, null, tint = ArcadeColors.CyanGlow, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("+${spec.rarity.bonusXp} XP", color = ArcadeColors.CyanGlow, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (owned) "Bạn đang sở hữu $count bé này!" else "Hãy vào máy tương ứng và gắp thật khéo để mở khóa nhé!",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArcadeColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedPlush = null }) {
                    Text("Đóng", color = ArcadeColors.CyanGlow)
                }
            },
        )
    }
}

@Composable
internal fun SecondaryHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    backTag: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag(backTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Quay lại",
                tint = ArcadeColors.TextPrimary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = ArcadeColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = ArcadeColors.TextSecondary,
                maxLines = 1,
            )
        }
        trailing?.invoke()
    }
}
