package com.example.claw3d.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.claw3d.data.Rarity
import com.example.claw3d.game.ClawEngineEvent
import com.example.claw3d.game.ClawPhase
import com.example.claw3d.game.ClawPhysicsEngine
import com.example.claw3d.gl.CameraPreset
import com.example.claw3d.gl.ClawGLView
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GamePlayScreen(
    state: ClawUiState,
    engine: ClawPhysicsEngine,
    onBack: () -> Unit,
    onClawInput: (Float, Float) -> Unit,
    onGrab: () -> Unit,
    onNudge: () -> Unit,
    onRestock: () -> Unit,
    onCycleCamera: () -> CameraPreset,
    onToggleMusic: () -> Unit,
    onClaimEmergencyCoins: () -> Unit,
    onEngineEvents: (List<ClawEngineEvent>) -> Unit,
    onSyncPhase: () -> Unit,
    onDismissAward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        if (state.awardModal != null) {
            onDismissAward()
        } else {
            onBack()
        }
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember {
        ClawGLView(
            context = context,
            engine = engine,
            onEvents = { events ->
                // Events arrive on the GL thread — dispatch onto UI thread safely.
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    onEngineEvents(events)
                }
            },
        )
    }

    // Forward lifecycle pause/resume to GLSurfaceView
    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            onClawInput(0f, 0f)
            glView.onPause()
        }
    }

    // Keep renderer settings synchronized with Compose state
    LaunchedEffect(state.cameraPreset) {
        glView.renderer.applyPreset(state.cameraPreset)
    }
    LaunchedEffect(state.progress.showTargetRing) {
        glView.renderer.showTargetRing = state.progress.showTargetRing
    }

    // Poll physics phase smoothly for status bar & button state
    LaunchedEffect(Unit) {
        while (true) {
            onSyncPhase()
            delay(85L)
        }
    }

    val canAfford = state.progress.coins >= state.selectedMachine.playCost
    val isIdle = state.clawPhase == ClawPhase.IDLE

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ArcadeColors.BgDeep)
    ) {
        val isLandscape = maxWidth >= maxHeight

        if (isLandscape) {
            // LANDSCAPE: Full-screen 3D cabinet with translucent arcade HUD & side thumb controls
            AndroidView(
                factory = { glView },
                modifier = Modifier.fillMaxSize(),
            )

            // Top floating HUD strip
            GameTopHud(
                state = state,
                canAfford = canAfford,
                isIdle = isIdle,
                translucent = true,
                onBack = onBack,
                onCycleCamera = onCycleCamera,
                onNudge = onNudge,
                onRestock = onRestock,
                onToggleMusic = onToggleMusic,
                onClaimEmergencyCoins = onClaimEmergencyCoins,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )

            // Subtle floating status pill
            StatusPill(
                text = state.clawPhase.statusVi,
                isActive = !isIdle,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
            )

            // Left thumb: Holdable 4-way D-pad
            ArcadeDPad(
                enabled = isIdle,
                buttonSize = 58.dp,
                onDirection = onClawInput,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 18.dp),
            )

            // Right thumb: Giant glowing GẮP button + quick camera chip
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 20.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArcadeColors.BgCard.copy(alpha = 0.80f),
                    border = BorderStroke(1.dp, ArcadeColors.CyanGlow.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "${state.selectedMachine.playCost} xu / lượt",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ArcadeMono),
                        color = ArcadeColors.ArcadeGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                GrabButton(
                    enabled = isIdle,
                    canAfford = canAfford,
                    size = 112.dp,
                    onClick = onGrab,
                )
            }
        } else {
            // PORTRAIT: Generous 3D viewport on top + tactile arcade control deck at bottom
            Column(modifier = Modifier.fillMaxSize()) {
                GameTopHud(
                    state = state,
                    canAfford = canAfford,
                    isIdle = isIdle,
                    translucent = false,
                    onBack = onBack,
                    onCycleCamera = onCycleCamera,
                    onNudge = onNudge,
                    onRestock = onRestock,
                    onToggleMusic = onToggleMusic,
                    onClaimEmergencyCoins = onClaimEmergencyCoins,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    AndroidView(
                        factory = { glView },
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Top subtle status banner inside 3D stage
                    StatusPill(
                        text = state.clawPhase.statusVi,
                        isActive = !isIdle,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp, start = 12.dp, end = 12.dp),
                    )

                    // Orbit drag hint bottom-right of 3D stage
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeColors.BgDeep.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, ArcadeColors.BorderGlow),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = ArcadeColors.CyanGlow,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Vuốt để xoay góc nhìn",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArcadeColors.TextSecondary,
                            )
                        }
                    }

                    // Machine badge bottom-left of 3D stage
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeColors.BgDeep.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color(state.selectedMachine.marqueeColorA).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = state.cameraPreset.labelVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArcadeColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                // Tactile Arcade Control Deck
                Surface(
                    color = ArcadeColors.BgCard,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    border = BorderStroke(1.dp, ArcadeColors.BorderGlow),
                    shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF23184A), Color(0xFF140D2C))
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ArcadeDPad(
                                enabled = isIdle,
                                buttonSize = 54.dp,
                                onDirection = onClawInput,
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GrabButton(
                                    enabled = isIdle,
                                    canAfford = canAfford,
                                    size = 106.dp,
                                    onClick = onGrab,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (canAfford) ArcadeColors.BgDeep else Color(0xFF4A1828),
                                    border = BorderStroke(
                                        1.dp,
                                        if (canAfford) ArcadeColors.ArcadeGold.copy(alpha = 0.55f) else ArcadeColors.NeonPink
                                    ),
                                ) {
                                    Text(
                                        text = "${state.selectedMachine.playCost} xu / lượt",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = ArcadeMono),
                                        color = if (canAfford) ArcadeColors.ArcadeGold else Color(0xFFFFB2C8),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Secondary quick actions strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QuickDeckChip(
                                icon = Icons.Rounded.Shuffle,
                                label = "Xốc thú",
                                enabled = isIdle,
                                testTag = "nudge_pile_button",
                                onClick = onNudge,
                                modifier = Modifier.weight(1f),
                            )
                            QuickDeckChip(
                                icon = Icons.Rounded.Refresh,
                                label = "Xếp mới",
                                enabled = isIdle,
                                testTag = "restock_pile_button",
                                onClick = onRestock,
                                modifier = Modifier.weight(1f),
                            )
                            QuickDeckChip(
                                icon = Icons.Rounded.Cameraswitch,
                                label = "Góc cam",
                                enabled = true,
                                testTag = "camera_preset_deck_button",
                                onClick = { onCycleCamera() },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Prize celebration popup with rotating rays & rarity sparkles
        AnimatedVisibility(
            visible = state.awardModal != null,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            ),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
        ) {
            state.awardModal?.let { modal ->
                PrizeCelebrationOverlay(
                    modal = modal,
                    onContinue = onDismissAward,
                )
            }
        }
    }
}

@Composable
private fun GameTopHud(
    state: ClawUiState,
    canAfford: Boolean,
    isIdle: Boolean,
    translucent: Boolean,
    onBack: () -> Unit,
    onCycleCamera: () -> CameraPreset,
    onNudge: () -> Unit,
    onRestock: () -> Unit,
    onToggleMusic: () -> Unit,
    onClaimEmergencyCoins: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (translucent) ArcadeColors.BgDeep.copy(alpha = 0.72f) else ArcadeColors.BgCard,
        border = BorderStroke(1.dp, ArcadeColors.BorderGlow.copy(alpha = 0.85f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_to_hub_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại khu vui chơi",
                    tint = ArcadeColors.TextPrimary,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.selectedMachine.nameVi,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArcadeColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Cấp ${state.progress.level} • Đã gắp ${state.progress.totalWins} thú",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArcadeColors.TextSecondary,
                    maxLines = 1,
                )
            }

            // Coin balance chip (or free +50 refill when broke!)
            if (!canAfford) {
                Surface(
                    onClick = onClaimEmergencyCoins,
                    shape = RoundedCornerShape(50),
                    color = ArcadeColors.MintGlow.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, ArcadeColors.MintGlow),
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .testTag("free_coins_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Nhận thêm xu",
                            tint = ArcadeColors.MintGlow,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "+50 xu",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = ArcadeMono),
                            color = ArcadeColors.MintGlow,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArcadeColors.BgDeep.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, ArcadeColors.ArcadeGold.copy(alpha = 0.6f)),
                    modifier = Modifier.padding(end = 2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Số xu",
                            tint = ArcadeColors.ArcadeGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${state.progress.coins}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = ArcadeMono),
                            color = ArcadeColors.ArcadeGold,
                        )
                    }
                }
            }

            if (translucent) {
                IconButton(
                    onClick = onNudge,
                    enabled = isIdle,
                    modifier = Modifier.testTag("landscape_nudge_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Xốc lại thú",
                        tint = if (isIdle) ArcadeColors.CyanGlow else ArcadeColors.TextSecondary.copy(alpha = 0.4f),
                    )
                }
                IconButton(
                    onClick = onRestock,
                    enabled = isIdle,
                    modifier = Modifier.testTag("landscape_restock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Xếp mới thú",
                        tint = if (isIdle) ArcadeColors.TextPrimary else ArcadeColors.TextSecondary.copy(alpha = 0.4f),
                    )
                }
            }

            IconButton(
                onClick = { onCycleCamera() },
                modifier = Modifier.testTag("camera_preset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cameraswitch,
                    contentDescription = "Đổi góc camera",
                    tint = ArcadeColors.CyanGlow,
                )
            }

            IconButton(
                onClick = onToggleMusic,
                modifier = Modifier.testTag("hud_music_toggle"),
            ) {
                Icon(
                    imageVector = if (state.progress.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    contentDescription = "Bật hoặc tắt nhạc nền",
                    tint = if (state.progress.musicEnabled) ArcadeColors.ArcadeGold else ArcadeColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isActive) ArcadeColors.NeonPink.copy(alpha = 0.90f) else ArcadeColors.BgDeep.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (isActive) ArcadeColors.ArcadeGold else ArcadeColors.CyanGlow.copy(alpha = 0.55f),
        ),
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/**
 * Tactile 4-way arcade D-pad using continuous pointerInput press-and-hold gestures
 * so the claw carriage glides smoothly while pressed and stops the instant the finger lifts.
 */
@Composable
private fun ArcadeDPad(
    enabled: Boolean,
    buttonSize: Dp,
    onDirection: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize * 3 + 12.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF2B2058).copy(alpha = 0.92f), Color(0xFF150E2E).copy(alpha = 0.85f))
                )
            )
            .border(1.5.dp, ArcadeColors.BorderGlow.copy(alpha = 0.9f), CircleShape),
    ) {
        // Center hub dot
        Box(
            modifier = Modifier
                .size(buttonSize * 0.64f)
                .clip(CircleShape)
                .background(ArcadeColors.BgDeep)
                .border(1.dp, ArcadeColors.CyanGlow.copy(alpha = 0.35f), CircleShape),
        )

        DPadKey(
            icon = Icons.Rounded.KeyboardArrowUp,
            description = "Di chuyển lên (lùi ra sau)",
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_up",
            onPressChange = { pressed -> onDirection(0f, if (pressed) -1f else 0f) },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
        )
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowDown,
            description = "Di chuyển xuống (tiến ra trước)",
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_down",
            onPressChange = { pressed -> onDirection(0f, if (pressed) 1f else 0f) },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
        )
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowLeft,
            description = "Di chuyển trái",
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_left",
            onPressChange = { pressed -> onDirection(if (pressed) -1f else 0f, 0f) },
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
        )
        DPadKey(
            icon = Icons.Rounded.KeyboardArrowRight,
            description = "Di chuyển phải",
            enabled = enabled,
            size = buttonSize,
            testTag = "dpad_right",
            onPressChange = { pressed -> onDirection(if (pressed) 1f else 0f, 0f) },
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
        )
    }
}

@Composable
private fun DPadKey(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    size: Dp,
    testTag: String,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "dpadScale",
    )

    val bg = when {
        !enabled -> Color(0xFF282140).copy(alpha = 0.6f)
        pressed -> ArcadeColors.CyanGlow
        else -> Color(0xFF392B72)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(maxOf(size, 48.dp))
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(
                width = 1.5.dp,
                color = if (pressed && enabled) Color.White else ArcadeColors.CyanGlow.copy(alpha = if (enabled) 0.5f else 0.15f),
                shape = RoundedCornerShape(16.dp),
            )
            .testTag(testTag)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressChange(false)
                }
            },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = when {
                !enabled -> Color.White.copy(alpha = 0.3f)
                pressed -> Color(0xFF0A1B2A)
                else -> Color.White
            },
            modifier = Modifier.size(34.dp),
        )
    }
}

@Composable
private fun GrabButton(
    enabled: Boolean,
    canAfford: Boolean,
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulse = rememberInfiniteTransition(label = "grabPulse")
    val glowScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = if (enabled && canAfford) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glowScale",
    )

    val gradient = when {
        !enabled -> listOf(Color(0xFF473E63), Color(0xFF2B2440))
        !canAfford -> listOf(Color(0xFF8A3955), Color(0xFF531E31))
        else -> listOf(Color(0xFFFF68A8), ArcadeColors.NeonPink, ArcadeColors.NeonPinkDark)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size + 14.dp),
    ) {
        if (enabled && canAfford) {
            Box(
                modifier = Modifier
                    .size(size + 10.dp)
                    .scale(glowScale)
                    .clip(CircleShape)
                    .background(ArcadeColors.NeonPink.copy(alpha = 0.28f))
            )
        }
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (enabled) 10.dp else 2.dp,
            border = BorderStroke(
                width = 3.dp,
                color = if (enabled && canAfford) ArcadeColors.ArcadeGold else Color.White.copy(alpha = 0.25f),
            ),
            modifier = Modifier
                .size(size)
                .testTag("grab_button"),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.radialGradient(gradient)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (enabled) "GẮP" else "...",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                        ),
                        color = Color.White,
                    )
                    if (enabled && !canAfford) {
                        Text(
                            text = "Thiếu xu",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFD8E4),
                        )
                    } else if (enabled) {
                        Text(
                            text = "THẢ CÀNG",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = Color(0xFFFFEC9E),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDeckChip(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = ArcadeColors.BgDeep.copy(alpha = if (enabled) 0.9f else 0.45f),
        border = BorderStroke(1.dp, ArcadeColors.BorderGlow.copy(alpha = if (enabled) 0.9f else 0.35f)),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) ArcadeColors.CyanGlow else ArcadeColors.TextSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) ArcadeColors.TextPrimary else ArcadeColors.TextSecondary.copy(alpha = 0.45f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PrizeCelebrationOverlay(
    modal: PrizeAwardModal,
    onContinue: () -> Unit,
) {
    val rarityColor = modal.spec.rarity.composeColor()
    val infinite = rememberInfiniteTransition(label = "awardRays")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spinDeg",
    )
    val bobScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bobScale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070412))
            .padding(20.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = ArcadeColors.BgCard,
            border = BorderStroke(2.dp, rarityColor),
            shadowElevation = 20.dp,
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(rarityColor.copy(alpha = 0.24f), ArcadeColors.BgCard, ArcadeColors.BgDeep)
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 22.dp),
            ) {
                if (modal.isNew) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeColors.ArcadeGold,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF2E1A00),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "THÚ MỚI TRONG BỘ SƯU TẬP!",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = Color(0xFF2E1A00),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Text(
                    text = when (modal.spec.rarity) {
                        Rarity.LEGENDARY -> "SIÊU PHẨM HUYỀN THOẠI!"
                        Rarity.SUPER_RARE -> "TUYỆT VỜI! SIÊU HIẾM!"
                        Rarity.RARE -> "QUÁ ĐỈNH! THÚ HIẾM!"
                        Rarity.COMMON -> "GẮP TRÚNG RỒI!"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = rarityColor,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(8.dp))

                // Rotating celebratory starburst rays behind plush vector art
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(176.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerR = size.minDimension * 0.50f
                        val rayCount = if (modal.spec.rarity == Rarity.LEGENDARY) 12 else 8
                        for (i in 0 until rayCount) {
                            val a1 = ((spinDeg + i * (360f / rayCount)) * PI / 180.0)
                            val a2 = a1 + (PI / rayCount) * 0.65
                            val path = Path().apply {
                                moveTo(cx, cy)
                                lineTo(cx + (cos(a1) * outerR).toFloat(), cy + (sin(a1) * outerR).toFloat())
                                lineTo(cx + (cos(a2) * outerR).toFloat(), cy + (sin(a2) * outerR).toFloat())
                                close()
                            }
                            drawPath(path, rarityColor.copy(alpha = 0.24f))
                        }
                        drawCircle(rarityColor.copy(alpha = 0.16f), radius = outerR * 0.72f, center = Offset(cx, cy))
                    }
                    PlushBadgeArt(
                        spec = modal.spec,
                        modifier = Modifier
                            .size(134.dp)
                            .scale(bobScale),
                    )
                }

                Text(
                    text = modal.spec.nameVi,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ArcadeColors.TextPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = rarityColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, rarityColor),
                ) {
                    Text(
                        text = modal.spec.rarity.labelVi,
                        style = MaterialTheme.typography.labelMedium,
                        color = rarityColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeColors.BgDeep,
                        border = BorderStroke(1.dp, ArcadeColors.ArcadeGold.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = ArcadeColors.ArcadeGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "+${modal.coinsEarned} xu",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ArcadeMono),
                                color = ArcadeColors.ArcadeGold,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeColors.BgDeep,
                        border = BorderStroke(1.dp, ArcadeColors.CyanGlow.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = ArcadeColors.CyanGlow,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "+${modal.xpEarned} XP",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = ArcadeMono),
                                color = ArcadeColors.CyanGlow,
                            )
                        }
                    }
                }

                if (modal.leveledUpTo != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ArcadeColors.MintGlow.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ArcadeColors.MintGlow),
                    ) {
                        Text(
                            text = "LÊN CẤP ${modal.leveledUpTo}! Tặng thêm +40 xu",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeColors.MintGlow,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcadeColors.NeonPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("award_continue_button"),
                ) {
                    Text(
                        text = "Gắp tiếp!",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }
        }
    }
}
