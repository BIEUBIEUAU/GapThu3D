package com.example.claw3d.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.data.MachineSpec
import com.example.claw3d.data.PlayerProgress

@Composable
fun ArcadeHubScreen(
    progress: PlayerProgress,
    canClaimDailyGift: Boolean,
    onPlayMachine: (MachineSpec) -> Unit,
    onUnlockMachine: (MachineSpec) -> Unit,
    onClaimDailyGift: () -> Unit,
    onOpenScreen: (ClawScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val unclaimedMissions = progress.missions.count { !it.claimed && it.progress >= it.target }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1D1040), Color(0xFF0E0922), Color(0xFF0B061B))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Luminous Arcade Top Header (Title + Level/XP + Coins + Daily Gift)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(ArcadeColors.NeonPink, ArcadeColors.ArcadeGold)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${progress.level}",
                            fontFamily = ArcadeMono,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            fontSize = 18.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "GẮP THÚ BÔNG 3D",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LinearProgressIndicator(
                                progress = {
                                    (progress.xp.toFloat() / progress.xpNeededForNextLevel().coerceAtLeast(1)).coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .width(88.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = ArcadeColors.CyanGlow,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Lv.${progress.level} • ${progress.uniqueOwnedCount()}/${ClawCatalog.allPlushies.size} thú",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeColors.TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Coins Pill
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF2E1E08),
                    modifier = Modifier
                        .border(1.5.dp, ArcadeColors.ArcadeGold.copy(alpha = 0.7f), CircleShape)
                        .testTag("hub_coins_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Tiền xu",
                            tint = ArcadeColors.ArcadeGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${progress.coins}",
                            fontFamily = ArcadeMono,
                            fontWeight = FontWeight.ExtraBold,
                            color = ArcadeColors.ArcadeGold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick Arcade Navigation Row (Chơi / Bộ sưu tập / Cửa hàng / Nhiệm vụ / Cài đặt + Daily Gift)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeNavPill(
                    icon = Icons.Rounded.CollectionsBookmark,
                    label = "Bộ sưu tập",
                    accent = ArcadeColors.CyanGlow,
                    onClick = { onOpenScreen(ClawScreen.COLLECTION) },
                    testTag = "nav_collection_btn"
                )
                ArcadeNavPill(
                    icon = Icons.Rounded.Storefront,
                    label = "Cửa hàng",
                    accent = ArcadeColors.ArcadeGold,
                    onClick = { onOpenScreen(ClawScreen.SHOP) },
                    testTag = "nav_shop_btn"
                )
                ArcadeNavPill(
                    icon = Icons.Rounded.TaskAlt,
                    label = if (unclaimedMissions > 0) "Nhiệm vụ ($unclaimedMissions!)" else "Nhiệm vụ",
                    accent = ArcadeColors.MintGlow,
                    highlight = unclaimedMissions > 0,
                    onClick = { onOpenScreen(ClawScreen.MISSIONS) },
                    testTag = "nav_missions_btn"
                )
                ArcadeNavPill(
                    icon = Icons.Rounded.Settings,
                    label = "Cài đặt",
                    accent = ArcadeColors.TextSecondary,
                    onClick = { onOpenScreen(ClawScreen.SETTINGS) },
                    testTag = "nav_settings_btn"
                )
                if (canClaimDailyGift) {
                    ArcadeNavPill(
                        icon = Icons.Rounded.CardGiftcard,
                        label = "+80 xu quà ngày",
                        accent = ArcadeColors.NeonPink,
                        highlight = true,
                        onClick = onClaimDailyGift,
                        testTag = "claim_daily_gift_btn"
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Section Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ArcadeColors.ArcadeGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Khu vui chơi — Chọn máy gắp thú",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Text(
                    text = "Đã thắng: ${progress.totalWins}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeColors.MintGlow
                )
            }

            Spacer(Modifier.height(8.dp))

            // Adaptive grid of the 4 themed Claw Machines (1 col narrow, 2+ cols wide/landscape)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 270.dp),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(ClawCatalog.machines, key = { it.id }) { machine ->
                    val unlocked = machine.id in progress.unlockedMachines
                    val ownedInMachine = machine.prizeIds.count { (progress.ownedCounts[it] ?: 0) > 0 }
                    MachineShowcaseCard(
                        machine = machine,
                        unlocked = unlocked,
                        ownedCount = ownedInMachine,
                        totalPrizes = machine.prizeIds.size,
                        canAffordUnlock = progress.coins >= machine.unlockCost,
                        onPlay = { onPlayMachine(machine) },
                        onUnlock = { onUnlockMachine(machine) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ArcadeNavPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    highlight: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlight) accent.copy(alpha = 0.20f) else ArcadeColors.BgCardElevated,
        modifier = Modifier
            .height(48.dp)
            .border(
                width = if (highlight) 1.5.dp else 1.dp,
                color = if (highlight) accent else ArcadeColors.BorderGlow,
                shape = RoundedCornerShape(14.dp)
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MachineShowcaseCard(
    machine: MachineSpec,
    unlocked: Boolean,
    ownedCount: Int,
    totalPrizes: Int,
    canAffordUnlock: Boolean,
    onPlay: () -> Unit,
    onUnlock: () -> Unit,
) {
    val prim = Color(machine.cabinetPrimary)
    val sec = Color(machine.cabinetSecondary)
    val previews = machine.prizeIds.take(4).map { ClawCatalog.plushById(it) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ArcadeColors.BgCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(
                    listOf(prim.copy(alpha = 0.9f), sec.copy(alpha = 0.55f))
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = { if (unlocked) onPlay() else onUnlock() })
            .testTag("machine_card_${machine.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Luminous cabinet marquee top band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(prim, Color(machine.marqueeColorB).copy(alpha = 0.85f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = machine.nameVi,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = machine.subtitleVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.30f)
                    ) {
                        Text(
                            text = "$ownedCount/$totalPrizes",
                            fontFamily = ArcadeMono,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Glass showcase bay previewing 4 plushies inside!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF150E32), prim.copy(alpha = 0.16f))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    previews.forEach { spec ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PlushBadgeArt(
                                spec = spec,
                                isLocked = !unlocked,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = spec.rarity.labelVi,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) spec.rarity.composeColor() else ArcadeColors.TextSecondary.copy(alpha = 0.5f),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
                if (!unlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.38f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.border(1.dp, ArcadeColors.ArcadeGold, CircleShape)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Lock, null, tint = ArcadeColors.ArcadeGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Mở khóa ${machine.unlockCost} xu",
                                    fontFamily = ArcadeMono,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeColors.ArcadeGold
                                )
                            }
                        }
                    }
                }
            }

            // Play / Unlock CTA Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = ArcadeColors.ArcadeGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${machine.playCost} xu / lượt",
                        fontFamily = ArcadeMono,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeColors.ArcadeGold
                    )
                }

                if (unlocked) {
                    Button(
                        onClick = onPlay,
                        colors = ButtonDefaults.buttonColors(containerColor = prim),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("play_machine_${machine.id}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CHƠI NGAY", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onUnlock,
                        enabled = canAffordUnlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcadeColors.ArcadeGold,
                            contentColor = Color(0xFF2B1A00)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unlock_machine_${machine.id}")
                    ) {
                        Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("MỞ KHÓA", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
