package com.example.claw3d.data

private fun argb(r: Int, g: Int, b: Int): Int =
    (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

enum class Rarity(
    val labelVi: String,
    val colorInt: Int,
    val glowColorInt: Int,
    val gripDifficulty: Float,
    val slipChancePerSec: Float,
    val bonusCoins: Int,
    val bonusXp: Int,
) {
    COMMON(
        labelVi = "Thường",
        colorInt = argb(110, 226, 178),
        glowColorInt = argb(54, 190, 140),
        gripDifficulty = 1.0f,
        slipChancePerSec = 0.09f,
        bonusCoins = 12,
        bonusXp = 15,
    ),
    RARE(
        labelVi = "Hiếm",
        colorInt = argb(86, 196, 255),
        glowColorInt = argb(42, 138, 255),
        gripDifficulty = 1.12f,
        slipChancePerSec = 0.16f,
        bonusCoins = 28,
        bonusXp = 32,
    ),
    SUPER_RARE(
        labelVi = "Siêu hiếm",
        colorInt = argb(218, 112, 255),
        glowColorInt = argb(168, 60, 240),
        gripDifficulty = 1.24f,
        slipChancePerSec = 0.24f,
        bonusCoins = 55,
        bonusXp = 60,
    ),
    LEGENDARY(
        labelVi = "Huyền thoại",
        colorInt = argb(255, 208, 64),
        glowColorInt = argb(255, 148, 20),
        gripDifficulty = 1.38f,
        slipChancePerSec = 0.33f,
        bonusCoins = 120,
        bonusXp = 115,
    ),
}

enum class PlushKind {
    BEAR,
    BUNNY,
    CAT,
    DOG,
    DINO,
    DUCK,
    UNICORN,
    PANDA,
    FROG,
    FOX,
    ROBOT,
    ROCKET,
    ALIEN,
    DRAGON,
    STAR_BUDDY,
    CROWN_BEAR,
}

data class PlushSpec(
    val id: String,
    val nameVi: String,
    val kind: PlushKind,
    val rarity: Rarity,
    val primaryColor: Int,
    val secondaryColor: Int,
    val accentColor: Int,
    val radius: Float = 0.29f,
    val weight: Float = 1.0f,
    val machineId: String,
)

data class MachineSpec(
    val id: String,
    val nameVi: String,
    val subtitleVi: String,
    val playCost: Int,
    val unlockCost: Int,
    val cabinetPrimary: Int,
    val cabinetSecondary: Int,
    val interiorGlow: Int,
    val marqueeColorA: Int,
    val marqueeColorB: Int,
    val grabStrengthMultiplier: Float = 1.0f,
    val prizeIds: List<String>,
)

enum class MissionType {
    PLAY_GRABS,
    CATCH_PLUSH,
    CATCH_RARE_PLUS,
    MOVE_CLAW,
    PLAY_DIFFERENT_MACHINE,
}

data class DailyMission(
    val id: String,
    val titleVi: String,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
    val type: MissionType,
)

data class PlayerProgress(
    val coins: Int = 150,
    val xp: Int = 0,
    val level: Int = 1,
    val totalGrabs: Int = 0,
    val totalWins: Int = 0,
    val winStreak: Int = 0,
    val bestStreak: Int = 0,
    val unlockedMachines: Set<String> = setOf("plush_paradise"),
    val ownedCounts: Map<String, Int> = emptyMap(),
    val missions: List<DailyMission> = emptyList(),
    val missionDateKey: String = "",
    val lastDailyGiftDateKey: String = "",
    val visitedMachinesToday: Set<String> = emptySet(),
    val sfxVolume: Float = 0.85f,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showTargetRing: Boolean = true,
) {
    fun xpNeededForNextLevel(): Int = 80 + (level - 1) * 50
    fun uniqueOwnedCount(): Int = ownedCounts.count { it.value > 0 }
}

object ClawCatalog {

    val allPlushies: List<PlushSpec> = listOf(
        // Machine 1: Thiên Đường Thú Bông
        PlushSpec("bear_honey", "Gấu Mật", PlushKind.BEAR, Rarity.COMMON, rgb(214, 146, 86), rgb(247, 218, 178), rgb(90, 56, 36), 0.30f, 1.0f, "plush_paradise"),
        PlushSpec("bunny_peach", "Thỏ Đào", PlushKind.BUNNY, Rarity.COMMON, rgb(255, 198, 210), rgb(255, 245, 248), rgb(255, 128, 162), 0.28f, 0.9f, "plush_paradise"),
        PlushSpec("cat_milk", "Mèo Sữa", PlushKind.CAT, Rarity.COMMON, rgb(248, 236, 216), rgb(255, 176, 120), rgb(255, 118, 148), 0.28f, 0.92f, "plush_paradise"),
        PlushSpec("dog_corgi", "Cún Corgi", PlushKind.DOG, Rarity.COMMON, rgb(232, 162, 82), rgb(255, 246, 232), rgb(110, 72, 42), 0.29f, 1.02f, "plush_paradise"),
        PlushSpec("duck_sunny", "Vịt Nắng", PlushKind.DUCK, Rarity.COMMON, rgb(255, 224, 72), rgb(255, 246, 178), rgb(255, 134, 42), 0.27f, 0.88f, "plush_paradise"),
        PlushSpec("frog_mint", "Ếch Bạc Hà", PlushKind.FROG, Rarity.RARE, rgb(108, 224, 138), rgb(228, 255, 218), rgb(255, 130, 150), 0.28f, 0.95f, "plush_paradise"),
        PlushSpec("fox_amber", "Cáo Cam", PlushKind.FOX, Rarity.RARE, rgb(248, 118, 56), rgb(255, 242, 228), rgb(64, 42, 34), 0.29f, 1.0f, "plush_paradise"),
        PlushSpec("panda_bamboo", "Gấu Trúc", PlushKind.PANDA, Rarity.SUPER_RARE, rgb(248, 248, 252), rgb(44, 46, 56), rgb(92, 214, 130), 0.31f, 1.1f, "plush_paradise"),

        // Machine 2: Máy Thú Hiếm
        PlushSpec("dino_sage", "Khủng Long Xanh", PlushKind.DINO, Rarity.RARE, rgb(78, 206, 176), rgb(198, 250, 228), rgb(255, 186, 68), 0.31f, 1.08f, "pastel_rare"),
        PlushSpec("bunny_cloud", "Thỏ Mây", PlushKind.BUNNY, Rarity.RARE, rgb(186, 224, 255), rgb(246, 252, 255), rgb(255, 142, 198), 0.28f, 0.92f, "pastel_rare"),
        PlushSpec("cat_lavender", "Mèo Oải Hương", PlushKind.CAT, Rarity.RARE, rgb(198, 166, 255), rgb(248, 236, 255), rgb(255, 210, 88), 0.29f, 0.95f, "pastel_rare"),
        PlushSpec("fox_snow", "Cáo Tuyết", PlushKind.FOX, Rarity.SUPER_RARE, rgb(232, 244, 255), rgb(138, 192, 255), rgb(78, 120, 220), 0.29f, 1.02f, "pastel_rare"),
        PlushSpec("unicorn_pastel", "Kỳ Lân Mộng", PlushKind.UNICORN, Rarity.SUPER_RARE, rgb(255, 238, 252), rgb(255, 138, 218), rgb(255, 212, 66), 0.31f, 1.08f, "pastel_rare"),
        PlushSpec("dragon_jade", "Rồng Ngọc", PlushKind.DRAGON, Rarity.SUPER_RARE, rgb(64, 222, 192), rgb(156, 255, 238), rgb(255, 118, 92), 0.32f, 1.15f, "pastel_rare"),
        PlushSpec("crown_bear_pearl", "Gấu Vương Miện", PlushKind.CROWN_BEAR, Rarity.LEGENDARY, rgb(255, 228, 196), rgb(255, 250, 240), rgb(255, 200, 40), 0.32f, 1.18f, "pastel_rare"),

        // Machine 3: Vương Quốc Đồ Chơi
        PlushSpec("robot_azure", "Robot Biết Cười", PlushKind.ROBOT, Rarity.COMMON, rgb(96, 186, 255), rgb(220, 242, 255), rgb(255, 110, 74), 0.28f, 1.05f, "toy_kingdom"),
        PlushSpec("duck_pilot", "Vịt Phi Công", PlushKind.DUCK, Rarity.COMMON, rgb(255, 214, 58), rgb(100, 178, 255), rgb(255, 108, 42), 0.28f, 0.92f, "toy_kingdom"),
        PlushSpec("rocket_flash", "Tên Lửa Tia Chớp", PlushKind.ROCKET, Rarity.RARE, rgb(255, 92, 104), rgb(244, 246, 255), rgb(255, 206, 56), 0.29f, 1.02f, "toy_kingdom"),
        PlushSpec("alien_lime", "Người Ngoài Hành Tinh", PlushKind.ALIEN, Rarity.RARE, rgb(132, 244, 92), rgb(226, 255, 196), rgb(166, 98, 255), 0.29f, 0.96f, "toy_kingdom"),
        PlushSpec("dino_magma", "Khủng Long Lửa", PlushKind.DINO, Rarity.SUPER_RARE, rgb(255, 106, 68), rgb(255, 216, 132), rgb(255, 62, 62), 0.31f, 1.12f, "toy_kingdom"),
        PlushSpec("robot_gold", "Robot Vàng", PlushKind.ROBOT, Rarity.SUPER_RARE, rgb(255, 208, 66), rgb(255, 244, 194), rgb(64, 224, 255), 0.30f, 1.15f, "toy_kingdom"),
        PlushSpec("star_comet", "Sao Chổi Nhí", PlushKind.STAR_BUDDY, Rarity.LEGENDARY, rgb(255, 222, 64), rgb(255, 146, 48), rgb(118, 232, 255), 0.31f, 1.12f, "toy_kingdom"),

        // Machine 4: Ngân Hà Huyền Thoại
        PlushSpec("alien_nebula", "Tinh Linh Ngân Hà", PlushKind.ALIEN, Rarity.RARE, rgb(142, 132, 255), rgb(232, 224, 255), rgb(68, 244, 228), 0.29f, 1.0f, "dream_galaxy"),
        PlushSpec("rocket_nova", "Phi Thuyền Nova", PlushKind.ROCKET, Rarity.RARE, rgb(104, 148, 255), rgb(245, 248, 255), rgb(255, 118, 212), 0.29f, 1.05f, "dream_galaxy"),
        PlushSpec("panda_star", "Gấu Trúc Vũ Trụ", PlushKind.PANDA, Rarity.SUPER_RARE, rgb(238, 238, 255), rgb(68, 52, 132), rgb(255, 216, 78), 0.31f, 1.12f, "dream_galaxy"),
        PlushSpec("unicorn_aurora", "Kỳ Lân Cực Quang", PlushKind.UNICORN, Rarity.LEGENDARY, rgb(255, 242, 255), rgb(92, 242, 236), rgb(255, 206, 56), 0.32f, 1.16f, "dream_galaxy"),
        PlushSpec("dragon_solar", "Rồng Hoàng Kim", PlushKind.DRAGON, Rarity.LEGENDARY, rgb(255, 184, 48), rgb(255, 102, 54), rgb(255, 242, 140), 0.33f, 1.22f, "dream_galaxy"),
        PlushSpec("star_royal", "Ngôi Sao Hoàng Gia", PlushKind.STAR_BUDDY, Rarity.LEGENDARY, rgb(255, 230, 88), rgb(255, 152, 238), rgb(92, 236, 255), 0.32f, 1.14f, "dream_galaxy"),
        PlushSpec("crown_bear_galaxy", "Vua Gấu Tinh Tú", PlushKind.CROWN_BEAR, Rarity.LEGENDARY, rgb(138, 92, 248), rgb(248, 224, 128), rgb(255, 210, 48), 0.33f, 1.20f, "dream_galaxy"),
    )

    val plushMap: Map<String, PlushSpec> = allPlushies.associateBy { it.id }

    val machines: List<MachineSpec> = listOf(
        MachineSpec(
            id = "plush_paradise",
            nameVi = "Thiên Đường Thú Bông",
            subtitleVi = "Gấu, thỏ, mèo, cún, vịt siêu dễ thương",
            playCost = 10,
            unlockCost = 0,
            cabinetPrimary = rgb(255, 86, 142),
            cabinetSecondary = rgb(255, 196, 216),
            interiorGlow = rgb(255, 242, 248),
            marqueeColorA = rgb(255, 220, 92),
            marqueeColorB = rgb(255, 98, 174),
            grabStrengthMultiplier = 1.05f,
            prizeIds = allPlushies.filter { it.machineId == "plush_paradise" }.map { it.id },
        ),
        MachineSpec(
            id = "pastel_rare",
            nameVi = "Máy Thú Hiếm",
            subtitleVi = "Kỳ lân, khủng long, rồng ngọc & gấu vua",
            playCost = 20,
            unlockCost = 180,
            cabinetPrimary = rgb(38, 198, 184),
            cabinetSecondary = rgb(196, 166, 255),
            interiorGlow = rgb(232, 252, 250),
            marqueeColorA = rgb(104, 248, 232),
            marqueeColorB = rgb(216, 128, 255),
            grabStrengthMultiplier = 1.0f,
            prizeIds = allPlushies.filter { it.machineId == "pastel_rare" }.map { it.id },
        ),
        MachineSpec(
            id = "toy_kingdom",
            nameVi = "Vương Quốc Đồ Chơi",
            subtitleVi = "Robot, tên lửa, người ngoài hành tinh",
            playCost = 25,
            unlockCost = 350,
            cabinetPrimary = rgb(52, 134, 255),
            cabinetSecondary = rgb(255, 206, 56),
            interiorGlow = rgb(236, 244, 255),
            marqueeColorA = rgb(255, 224, 62),
            marqueeColorB = rgb(72, 216, 255),
            grabStrengthMultiplier = 0.96f,
            prizeIds = allPlushies.filter { it.machineId == "toy_kingdom" }.map { it.id },
        ),
        MachineSpec(
            id = "dream_galaxy",
            nameVi = "Ngân Hà Huyền Thoại",
            subtitleVi = "Tỷ lệ cao thú Huyền thoại phát sáng",
            playCost = 35,
            unlockCost = 650,
            cabinetPrimary = rgb(108, 64, 224),
            cabinetSecondary = rgb(255, 206, 62),
            interiorGlow = rgb(228, 216, 255),
            marqueeColorA = rgb(255, 214, 64),
            marqueeColorB = rgb(116, 240, 255),
            grabStrengthMultiplier = 0.94f,
            prizeIds = allPlushies.filter { it.machineId == "dream_galaxy" }.map { it.id },
        ),
    )

    fun machineById(id: String): MachineSpec =
        machines.firstOrNull { it.id == id } ?: machines.first()

    fun plushById(id: String): PlushSpec =
        plushMap[id] ?: allPlushies.first()

    fun prizesForMachine(machine: MachineSpec): List<PlushSpec> =
        machine.prizeIds.map { plushById(it) }

    fun defaultDailyMissions(): List<DailyMission> = listOf(
        DailyMission("m_grab_3", "Thử vận may 3 lần gắp", 3, 0, 40, 30, false, MissionType.PLAY_GRABS),
        DailyMission("m_catch_2", "Gắp trúng 2 thú bông", 2, 0, 65, 50, false, MissionType.CATCH_PLUSH),
        DailyMission("m_rare_1", "Săn 1 thú từ Hiếm trở lên", 1, 0, 95, 75, false, MissionType.CATCH_RARE_PLUS),
        DailyMission("m_move_8", "Điều khiển cần gắp 8 lượt", 8, 0, 30, 25, false, MissionType.MOVE_CLAW),
        DailyMission("m_machine_2", "Chơi thử 2 máy khác nhau", 2, 0, 60, 45, false, MissionType.PLAY_DIFFERENT_MACHINE),
    )

    private fun rgb(r: Int, g: Int, b: Int): Int = argb(r, g, b)
}
