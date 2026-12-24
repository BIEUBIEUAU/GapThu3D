package com.example.claw3d.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

@Composable
fun ClawMachineApp(
    viewModel: ClawViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600L)
            viewModel.dismissToast()
        }
    }

    ClawArcadeTheme {
        Surface(
            color = ArcadeColors.BgDeep,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                when (state.screen) {
                    ClawScreen.HUB -> ArcadeHubScreen(
                        progress = state.progress,
                        canClaimDailyGift = viewModel.canClaimDailyGift(),
                        onPlayMachine = viewModel::playMachine,
                        onUnlockMachine = viewModel::unlockMachine,
                        onClaimDailyGift = viewModel::claimDailyGift,
                        onOpenScreen = viewModel::navigate,
                    )

                    ClawScreen.PLAY -> GamePlayScreen(
                        state = state,
                        engine = viewModel.engine,
                        onBack = { viewModel.navigate(ClawScreen.HUB) },
                        onClawInput = viewModel::setClawInput,
                        onGrab = viewModel::triggerGrab,
                        onNudge = viewModel::nudgePile,
                        onRestock = viewModel::restockPile,
                        onCycleCamera = viewModel::cycleCameraPreset,
                        onToggleMusic = viewModel::toggleMusic,
                        onClaimEmergencyCoins = viewModel::claimEmergencyCoinsIfBroke,
                        onEngineEvents = viewModel::handleEngineEvents,
                        onSyncPhase = viewModel::syncPhaseSnapshot,
                        onDismissAward = viewModel::dismissAwardModal,
                    )

                    ClawScreen.COLLECTION -> CollectionScreen(
                        progress = state.progress,
                        onBack = { viewModel.navigate(ClawScreen.HUB) },
                    )

                    ClawScreen.SHOP -> ShopScreen(
                        progress = state.progress,
                        canClaimDailyGift = viewModel.canClaimDailyGift(),
                        onBack = { viewModel.navigate(ClawScreen.HUB) },
                        onUnlockOrPlay = viewModel::unlockMachine,
                        onClaimDailyGift = viewModel::claimDailyGift,
                    )

                    ClawScreen.MISSIONS -> MissionsScreen(
                        progress = state.progress,
                        onBack = { viewModel.navigate(ClawScreen.HUB) },
                        onClaimMission = viewModel::claimMission,
                    )

                    ClawScreen.SETTINGS -> SettingsScreen(
                        progress = state.progress,
                        onBack = { viewModel.navigate(ClawScreen.HUB) },
                        onSfxVolumeChange = viewModel::updateSfxVolume,
                        onToggleMusic = viewModel::toggleMusic,
                        onToggleVibration = viewModel::toggleVibration,
                        onToggleTargetRing = viewModel::toggleTargetRing,
                        onResetProgress = viewModel::resetProgress,
                    )
                }

                // Floating arcade toast banner
                AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut() + slideOutVertically { -it },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 68.dp, start = 16.dp, end = 16.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeColors.BgCardElevated.copy(alpha = 0.96f),
                        border = BorderStroke(1.5.dp, ArcadeColors.ArcadeGold),
                        shadowElevation = 10.dp,
                        modifier = Modifier.widthIn(max = 380.dp),
                    ) {
                        Text(
                            text = state.toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}
