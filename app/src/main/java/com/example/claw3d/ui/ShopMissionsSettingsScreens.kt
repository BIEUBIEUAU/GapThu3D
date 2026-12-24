package com.example.claw3d.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.data.DailyMission
import com.example.claw3d.data.MachineSpec
import com.example.claw3d.data.PlayerProgress

@Composable
fun ShopScreen(
    progress: PlayerProgress,
    canClaimDailyGift: Boolean,
    onBack: () -> Unit,
    onUnlockOrPlay: (MachineSpec) -> Unit,
    onClaimDailyGift: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1F113F), ArcadeColors.BgDeep))),
    ) {
        SecondaryHeader(
            title = "Cửa hàng máy gắp",
            subtitle = "Mở khóa bằng xu thưởng trong game",
            onBack = onBack,
            backTag = "shop_back_button",
            trailing = {
                CoinChip(progress.coins, Modifier.padding(end = 8.dp))
            },
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            // Free daily coin gift banner
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ArcadeColors.BgCard,
                    border = BorderStroke(
                        1.5.dp,
                        if (canClaimDailyGift) ArcadeColors.ArcadeGold else ArcadeColors.BorderGlow,
                    ),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ArcadeColors.ArcadeGold.copy(alpha = 0.16f), Color.Transparent)
                                )
                            )
                            .padding(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = ArcadeColors.ArcadeGold,
                            modifier = Modifier.size(38.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quà xu mỗi ngày",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcadeColors.TextPrimary,
                            )
                            Text(
                                text = if (canClaimDailyGift) "Nhận miễn phí +80 xu hôm nay!" else "Đã nhận quà hôm nay — quay lại ngày mai nhé.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArcadeColors.TextSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onClaimDailyGift,
                            enabled = canClaimDailyGift,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcadeColors.ArcadeGold),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("shop_claim_daily_gift"),
                        ) {
                            Text(
                                text = if (canClaimDailyGift) "Nhận" else "Đã nhận",
                                color = Color(0xFF2B1A00),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Machines list
            items(ClawCatalog.machines, key = { it.id }) { machine ->
                val unlocked = machine.id in progress.unlockedMachines
                val accent = Color(machine.marqueeColorA)
                val prizes = remember(machine.id) { ClawCatalog.prizesForMachine(machine) }
                val canAfford = progress.coins >= machine.unlockCost

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ArcadeColors.BgCard,
                    border = BorderStroke(1.5.dp, accent.copy(alpha = if (unlocked) 0.72f else 0.42f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.22f)),
                            ) {
                                PlushBadgeArt(
                                    spec = prizes.first(),
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = machine.nameVi,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ArcadeColors.TextPrimary,
                                )
                                Text(
                                    text = "${machine.subtitleVi} • ${machine.playCost} xu/lượt",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArcadeColors.TextSecondary,
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(prizes, key = { it.id }) { prize ->
                                val owned = (progress.ownedCounts[prize.id] ?: 0) > 0
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ArcadeColors.BgDeep,
                                    border = BorderStroke(
                                        1.dp,
                                        prize.rarity.composeColor().copy(alpha = if (owned) 0.8f else 0.35f),
                                    ),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        PlushBadgeArt(prize, modifier = Modifier.size(28.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = prize.nameVi,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArcadeColors.TextPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = { onUnlockOrPlay(machine) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    unlocked -> ArcadeColors.NeonPink
                                    canAfford -> ArcadeColors.CyanGlow
                                    else -> ArcadeColors.BgCardElevated
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("shop_machine_btn_${machine.id}"),
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (!unlocked && canAfford) Color(0xFF04222A) else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (unlocked) "Chơi ngay" else "Mở khóa • ${machine.unlockCost} xu",
                                color = if (!unlocked && canAfford) Color(0xFF04222A) else Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onClaimMission: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val doneCount = progress.missions.count { it.claimed }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1038), ArcadeColors.BgDeep))),
    ) {
        SecondaryHeader(
            title = "Nhiệm vụ hàng ngày",
            subtitle = "Hoàn thành $doneCount / ${progress.missions.size} nhiệm vụ",
            onBack = onBack,
            backTag = "missions_back_button",
            trailing = { CoinChip(progress.coins, Modifier.padding(end = 8.dp)) },
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            items(progress.missions, key = { it.id }) { m ->
                MissionCard(mission = m, onClaim = { onClaimMission(m.id) })
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: DailyMission,
    onClaim: () -> Unit,
) {
    val ready = mission.progress >= mission.target && !mission.claimed
    val pct = if (mission.target <= 0) 0f else (mission.progress.toFloat() / mission.target).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeColors.BgCard,
        border = BorderStroke(
            1.5.dp,
            when {
                mission.claimed -> ArcadeColors.MintGlow.copy(alpha = 0.5f)
                ready -> ArcadeColors.ArcadeGold
                else -> ArcadeColors.BorderGlow
            },
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mission.titleVi,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeColors.TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    color = if (mission.claimed || ready) ArcadeColors.MintGlow else ArcadeColors.CyanGlow,
                    trackColor = ArcadeColors.BgCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${mission.progress}/${mission.target}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ArcadeMono),
                        color = ArcadeColors.TextSecondary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, null, tint = ArcadeColors.ArcadeGold, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("+${mission.rewardCoins}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = ArcadeMono), color = ArcadeColors.ArcadeGold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = ArcadeColors.CyanGlow, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("+${mission.rewardXp} XP", style = MaterialTheme.typography.labelSmall.copy(fontFamily = ArcadeMono), color = ArcadeColors.CyanGlow)
                    }
                }
            }

            Spacer(Modifier.width(12.dp))

            if (mission.claimed) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Đã nhận thưởng",
                    tint = ArcadeColors.MintGlow,
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Button(
                    onClick = onClaim,
                    enabled = ready,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ready) ArcadeColors.ArcadeGold else ArcadeColors.BgCardElevated,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("claim_mission_${mission.id}"),
                ) {
                    Text(
                        text = if (ready) "Nhận" else "Đang làm",
                        color = if (ready) Color(0xFF2B1A00) else ArcadeColors.TextSecondary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleTargetRing: () -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A1038), ArcadeColors.BgDeep))),
    ) {
        SecondaryHeader(
            title = "Cài đặt",
            subtitle = "Âm thanh, rung và dữ liệu chơi",
            onBack = onBack,
            backTag = "settings_back_button",
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeColors.BgCard,
                    border = BorderStroke(1.dp, ArcadeColors.BorderGlow),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = ArcadeColors.CyanGlow)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Âm lượng hiệu ứng",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArcadeColors.TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(progress.sfxVolume * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = ArcadeMono),
                                color = ArcadeColors.ArcadeGold,
                            )
                        }
                        Slider(
                            value = progress.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            colors = SliderDefaults.colors(
                                thumbColor = ArcadeColors.ArcadeGold,
                                activeTrackColor = ArcadeColors.NeonPink,
                            ),
                            modifier = Modifier.testTag("settings_sfx_slider"),
                        )
                    }
                }
            }

            item {
                SettingToggleRow(
                    icon = Icons.Rounded.MusicNote,
                    title = "Nhạc nền khu vui chơi",
                    subtitle = "Giai điệu arcade vui nhộn phát ngoại tuyến",
                    checked = progress.musicEnabled,
                    testTag = "settings_music_switch",
                    onToggle = onToggleMusic,
                )
            }

            item {
                SettingToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Rung phản hồi",
                    subtitle = "Rung nhẹ khi thả càng, gắp trúng hoặc mở khóa máy",
                    checked = progress.vibrationEnabled,
                    testTag = "settings_vibration_switch",
                    onToggle = onToggleVibration,
                )
            }

            item {
                SettingToggleRow(
                    icon = Icons.Rounded.MyLocation,
                    title = "Vòng ngắm dưới càng",
                    subtitle = "Hiển thị vòng chiếu laser giúp canh vị trí dễ hơn",
                    checked = progress.showTargetRing,
                    testTag = "settings_target_ring_switch",
                    onToggle = onToggleTargetRing,
                )
            }

            // Stats summary
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ArcadeColors.BgCard,
                    border = BorderStroke(1.dp, ArcadeColors.BorderGlow),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Thống kê người chơi",
                            style = MaterialTheme.typography.titleSmall,
                            color = ArcadeColors.TextPrimary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatBlock("Tổng lượt gắp", "${progress.totalGrabs}", ArcadeColors.CyanGlow)
                            StatBlock("Gắp trúng", "${progress.totalWins}", ArcadeColors.MintGlow)
                            StatBlock("Chuỗi tốt nhất", "${progress.bestStreak}", ArcadeColors.ArcadeGold)
                            StatBlock("Cấp độ", "${progress.level}", ArcadeColors.NeonPink)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { showResetDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F182A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_reset_button"),
                ) {
                    Icon(Icons.Rounded.DeleteForever, null, tint = Color(0xFFFFB2C8))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Đặt lại toàn bộ dữ liệu game",
                        color = Color(0xFFFFD8E4),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = ArcadeColors.BgCard,
            title = { Text("Đặt lại dữ liệu?", color = ArcadeColors.TextPrimary) },
            text = {
                Text(
                    "Toàn bộ xu, cấp độ, máy đã mở khóa và bộ sưu tập thú bông sẽ trở về ban đầu.",
                    color = ArcadeColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text("Đặt lại", color = ArcadeColors.NeonPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Hủy", color = ArcadeColors.CyanGlow)
                }
            },
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onToggle: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArcadeColors.BgCard,
        border = BorderStroke(1.dp, ArcadeColors.BorderGlow),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ArcadeColors.CyanGlow, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = ArcadeColors.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ArcadeColors.TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ArcadeColors.NeonPink,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = ArcadeMono),
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ArcadeColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CoinChip(coins: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ArcadeColors.BgCardElevated,
        border = BorderStroke(1.dp, ArcadeColors.ArcadeGold.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Rounded.MonetizationOn, null, tint = ArcadeColors.ArcadeGold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$coins",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ArcadeMono),
                color = ArcadeColors.ArcadeGold,
            )
        }
    }
}
