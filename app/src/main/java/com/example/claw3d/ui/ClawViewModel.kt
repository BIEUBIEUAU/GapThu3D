package com.example.claw3d.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.claw3d.audio.ClawAudioManager
import com.example.claw3d.data.ClawCatalog
import com.example.claw3d.data.ClawRepository
import com.example.claw3d.data.MachineSpec
import com.example.claw3d.data.MissionType
import com.example.claw3d.data.PlayerProgress
import com.example.claw3d.data.PlushSpec
import com.example.claw3d.data.Rarity
import com.example.claw3d.game.ClawEngineEvent
import com.example.claw3d.game.ClawPhase
import com.example.claw3d.game.ClawPhysicsEngine
import com.example.claw3d.gl.CameraPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ClawScreen {
    HUB,
    PLAY,
    COLLECTION,
    SHOP,
    MISSIONS,
    SETTINGS,
}

data class PrizeAwardModal(
    val spec: PlushSpec,
    val coinsEarned: Int,
    val xpEarned: Int,
    val isNew: Boolean,
    val leveledUpTo: Int?,
)

data class ClawUiState(
    val screen: ClawScreen = ClawScreen.HUB,
    val selectedMachine: MachineSpec = ClawCatalog.machines.first(),
    val progress: PlayerProgress = PlayerProgress(),
    val clawPhase: ClawPhase = ClawPhase.IDLE,
    val cameraPreset: CameraPreset = CameraPreset.FRONT,
    val awardModal: PrizeAwardModal? = null,
    val toastMessage: String? = null,
)

class ClawViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ClawRepository(application)
    val audio = ClawAudioManager(application)
    val engine = ClawPhysicsEngine()

    private val _uiState = MutableStateFlow(
        ClawUiState(
            progress = repository.load()
        )
    )
    val uiState: StateFlow<ClawUiState> = _uiState.asStateFlow()

    private var movedThisTurn = false

    init {
        val p = _uiState.value.progress
        audio.sfxVolume = p.sfxVolume
        audio.musicEnabled = p.musicEnabled
        audio.vibrationEnabled = p.vibrationEnabled
        if (p.musicEnabled) audio.startMusic()
    }

    fun navigate(screen: ClawScreen) {
        audio.playButtonTap()
        audio.setMotorActive(false)
        engine.inputX = 0f
        engine.inputZ = 0f
        _uiState.update { it.copy(screen = screen) }
    }

    fun playMachine(machine: MachineSpec) {
        val p = _uiState.value.progress
        if (machine.id !in p.unlockedMachines) {
            showToast("Hãy mở khóa ${machine.nameVi} trước (${machine.unlockCost} xu)!")
            return
        }
        audio.playCoinInsert()
        synchronized(engine) {
            engine.loadMachine(machine)
        }
        val visited = p.visitedMachinesToday + machine.id
        updateProgress { cur ->
            var next = cur.copy(visitedMachinesToday = visited)
            next = bumpMission(next, MissionType.PLAY_DIFFERENT_MACHINE, exactValue = visited.size)
            next
        }
        _uiState.update {
            it.copy(
                selectedMachine = machine,
                screen = ClawScreen.PLAY,
                clawPhase = ClawPhase.IDLE,
                awardModal = null,
            )
        }
    }

    fun unlockMachine(machine: MachineSpec) {
        val p = _uiState.value.progress
        if (machine.id in p.unlockedMachines) {
            playMachine(machine)
            return
        }
        if (p.coins < machine.unlockCost) {
            showToast("Chưa đủ xu! Cần ${machine.unlockCost} xu để mở khóa.")
            return
        }
        audio.playUnlock()
        updateProgress { cur ->
            cur.copy(
                coins = cur.coins - machine.unlockCost,
                unlockedMachines = cur.unlockedMachines + machine.id
            )
        }
        showToast("Đã mở khóa ${machine.nameVi}!")
    }

    fun claimDailyGift() {
        val today = repository.todayKey()
        val p = _uiState.value.progress
        if (p.lastDailyGiftDateKey == today) {
            showToast("Bạn đã nhận quà xu hôm nay rồi!")
            return
        }
        audio.playWin(Rarity.RARE)
        updateProgress { cur ->
            cur.copy(
                coins = cur.coins + 80,
                lastDailyGiftDateKey = today,
            )
        }
        showToast("Đã nhận +80 xu quà đăng nhập mỗi ngày!")
    }

    fun claimEmergencyCoinsIfBroke() {
        val p = _uiState.value.progress
        if (p.coins >= _uiState.value.selectedMachine.playCost) return
        audio.playCoinInsert()
        updateProgress { cur -> cur.copy(coins = cur.coins + 50) }
        showToast("Tặng thêm +50 xu chơi miễn phí!")
    }

    fun setClawInput(x: Float, z: Float) {
        val prevMoving = engine.inputX != 0f || engine.inputZ != 0f
        engine.inputX = x
        engine.inputZ = z
        val nowMoving = x != 0f || z != 0f
        audio.setMotorActive(nowMoving && engine.phase == ClawPhase.IDLE)
        if (nowMoving && !prevMoving && engine.phase == ClawPhase.IDLE && !movedThisTurn) {
            movedThisTurn = true
            updateProgress { cur -> bumpMission(cur, MissionType.MOVE_CLAW, delta = 1) }
        }
    }

    fun triggerGrab() {
        val state = _uiState.value
        val machine = state.selectedMachine
        if (engine.phase != ClawPhase.IDLE) return

        if (state.progress.coins < machine.playCost) {
            audio.playMiss()
            showToast("Không đủ xu (${machine.playCost} xu)! Nhận thêm xu ở Khu vui chơi hoặc Nhiệm vụ.")
            return
        }

        val started = synchronized(engine) { engine.tryStartGrab() }
        if (!started) return

        movedThisTurn = false
        audio.setMotorActive(false)
        audio.playCoinInsert()
        updateProgress { cur ->
            var next = cur.copy(
                coins = (cur.coins - machine.playCost).coerceAtLeast(0),
                totalGrabs = cur.totalGrabs + 1,
            )
            next = bumpMission(next, MissionType.PLAY_GRABS, delta = 1)
            next
        }
        _uiState.update { it.copy(clawPhase = ClawPhase.LOWERING) }
    }

    fun nudgePile() {
        if (engine.phase != ClawPhase.IDLE) return
        audio.playButtonTap()
        synchronized(engine) { engine.nudgePile() }
        showToast("Đã xốc lại thú trong máy!")
    }

    fun restockPile() {
        if (engine.phase != ClawPhase.IDLE) return
        audio.playButtonTap()
        synchronized(engine) { engine.respawnPlushPile(18) }
        showToast("Đã xếp mới thú bông!")
    }

    fun cycleCameraPreset(): CameraPreset {
        audio.playButtonTap()
        val entries = CameraPreset.entries
        val next = entries[(entries.indexOf(_uiState.value.cameraPreset) + 1) % entries.size]
        _uiState.update { it.copy(cameraPreset = next) }
        return next
    }

    fun syncPhaseSnapshot() {
        val ph = engine.phase
        if (ph != _uiState.value.clawPhase) {
            _uiState.update { it.copy(clawPhase = ph) }
        }
        if (ph == ClawPhase.MOVING_TO_CHUTE) {
            audio.setMotorActive(true)
        } else if (ph != ClawPhase.IDLE) {
            audio.setMotorActive(false)
        }
    }

    fun handleEngineEvents(events: List<ClawEngineEvent>) {
        events.forEach { ev ->
            when (ev) {
                ClawEngineEvent.DropStarted -> audio.playClawDrop()
                ClawEngineEvent.ProngsClosing -> audio.playClawClose()
                ClawEngineEvent.ProngsOpening -> audio.playClawOpen()
                is ClawEngineEvent.PlushSlippedMidAir -> {
                    audio.playSlip()
                    showToast("Ôi tuột mất ${ev.spec.nameVi} giữa đường!")
                }
                is ClawEngineEvent.PrizeWon -> onPrizeWon(ev.spec)
                ClawEngineEvent.GrabMissed -> {
                    audio.playMiss()
                    updateProgress { it.copy(winStreak = 0) }
                    showToast("Suýt trúng rồi! Căn lại rồi thử lần nữa nhé.")
                }
            }
        }
    }

    private fun onPrizeWon(spec: PlushSpec) {
        audio.playChuteDrop()
        audio.playWin(spec.rarity)

        var isNew = false
        var leveledTo: Int? = null
        val coinsEarned = spec.rarity.bonusCoins + (_uiState.value.selectedMachine.playCost / 2)
        val xpEarned = spec.rarity.bonusXp

        updateProgress { cur ->
            val prevCount = cur.ownedCounts[spec.id] ?: 0
            isNew = prevCount == 0
            val newCounts = cur.ownedCounts + (spec.id to (prevCount + 1))
            val newStreak = cur.winStreak + 1
            var newXp = cur.xp + xpEarned
            var newLevel = cur.level
            while (newXp >= (80 + (newLevel - 1) * 50)) {
                newXp -= (80 + (newLevel - 1) * 50)
                newLevel++
                leveledTo = newLevel
            }
            var next = cur.copy(
                coins = cur.coins + coinsEarned + (if (leveledTo != null) 40 else 0),
                xp = newXp,
                level = newLevel,
                totalWins = cur.totalWins + 1,
                winStreak = newStreak,
                bestStreak = maxOf(cur.bestStreak, newStreak),
                ownedCounts = newCounts,
            )
            next = bumpMission(next, MissionType.CATCH_PLUSH, delta = 1)
            if (spec.rarity != Rarity.COMMON) {
                next = bumpMission(next, MissionType.CATCH_RARE_PLUS, delta = 1)
            }
            next
        }
        if (leveledTo != null) audio.playLevelUp()

        _uiState.update {
            it.copy(
                awardModal = PrizeAwardModal(
                    spec = spec,
                    coinsEarned = coinsEarned,
                    xpEarned = xpEarned,
                    isNew = isNew,
                    leveledUpTo = leveledTo,
                )
            )
        }
    }

    fun dismissAwardModal() {
        audio.playButtonTap()
        _uiState.update { it.copy(awardModal = null) }
    }

    fun claimMission(missionId: String) {
        val m = _uiState.value.progress.missions.firstOrNull { it.id == missionId } ?: return
        if (m.claimed || m.progress < m.target) return
        audio.playWin(Rarity.RARE)
        var leveledUp = false
        updateProgress { cur ->
            var newXp = cur.xp + m.rewardXp
            var newLevel = cur.level
            while (newXp >= (80 + (newLevel - 1) * 50)) {
                newXp -= (80 + (newLevel - 1) * 50)
                newLevel++
                leveledUp = true
            }
            cur.copy(
                coins = cur.coins + m.rewardCoins,
                xp = newXp,
                level = newLevel,
                missions = cur.missions.map { item ->
                    if (item.id == missionId) item.copy(claimed = true) else item
                }
            )
        }
        if (leveledUp) audio.playLevelUp()
        showToast("Nhận thưởng +${m.rewardCoins} xu & +${m.rewardXp} XP!")
    }

    fun updateSfxVolume(vol: Float) {
        audio.sfxVolume = vol
        updateProgress { it.copy(sfxVolume = vol) }
    }

    fun toggleMusic() {
        val next = !_uiState.value.progress.musicEnabled
        audio.musicEnabled = next
        if (next) audio.startMusic() else audio.stopMusic()
        updateProgress { it.copy(musicEnabled = next) }
    }

    fun toggleVibration() {
        val next = !_uiState.value.progress.vibrationEnabled
        audio.vibrationEnabled = next
        updateProgress { it.copy(vibrationEnabled = next) }
    }

    fun toggleTargetRing() {
        updateProgress { it.copy(showTargetRing = !it.showTargetRing) }
    }

    fun resetProgress() {
        audio.playButtonTap()
        val fresh = repository.resetAll()
        audio.sfxVolume = fresh.sfxVolume
        audio.musicEnabled = fresh.musicEnabled
        audio.vibrationEnabled = fresh.vibrationEnabled
        _uiState.update {
            it.copy(
                progress = fresh,
                selectedMachine = ClawCatalog.machines.first(),
                awardModal = null,
            )
        }
        synchronized(engine) { engine.loadMachine(ClawCatalog.machines.first()) }
        showToast("Đã đặt lại toàn bộ dữ liệu game.")
    }

    fun dismissToast() = _uiState.update { it.copy(toastMessage = null) }

    fun canClaimDailyGift(): Boolean =
        _uiState.value.progress.lastDailyGiftDateKey != repository.todayKey()

    private fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    private fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
        _uiState.update { st ->
            val updated = transform(st.progress)
            repository.save(updated)
            st.copy(progress = updated)
        }
    }

    private fun bumpMission(
        p: PlayerProgress,
        type: MissionType,
        delta: Int = 0,
        exactValue: Int? = null,
    ): PlayerProgress = p.copy(
        missions = p.missions.map { m ->
            if (m.type == type && !m.claimed) {
                val np = exactValue ?: (m.progress + delta)
                m.copy(progress = np.coerceAtMost(m.target))
            } else m
        }
    )

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
