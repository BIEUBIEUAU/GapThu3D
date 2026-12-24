package com.example.claw3d.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local offline persistence for coins, XP/level, unlocked machines, owned plush collection,
 * daily missions, and audio/control settings using SharedPreferences + JSON.
 */
class ClawRepository(context: Context) {

    private val prefs = context.getSharedPreferences("claw3d_save_v1", Context.MODE_PRIVATE)
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun todayKey(): String = dateFormat.format(Date())

    fun load(): PlayerProgress {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null)
        val today = todayKey()
        if (raw.isNullOrBlank()) {
            return PlayerProgress(
                missions = ClawCatalog.defaultDailyMissions(),
                missionDateKey = today,
            )
        }
        return try {
            val json = JSONObject(raw)
            val unlocked = mutableSetOf("plush_paradise")
            val unlockedArr = json.optJSONArray("unlockedMachines")
            if (unlockedArr != null) {
                for (i in 0 until unlockedArr.length()) {
                    unlocked.add(unlockedArr.getString(i))
                }
            }
            val owned = mutableMapOf<String, Int>()
            val ownedObj = json.optJSONObject("ownedCounts")
            if (ownedObj != null) {
                val keys = ownedObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    owned[k] = ownedObj.optInt(k, 0)
                }
            }
            val visited = mutableSetOf<String>()
            val savedDate = json.optString("missionDateKey", "")
            val missions = if (savedDate == today) {
                val visitedArr = json.optJSONArray("visitedMachinesToday")
                if (visitedArr != null) {
                    for (i in 0 until visitedArr.length()) visited.add(visitedArr.getString(i))
                }
                parseMissions(json.optJSONArray("missions")) ?: ClawCatalog.defaultDailyMissions()
            } else {
                ClawCatalog.defaultDailyMissions()
            }
            PlayerProgress(
                coins = json.optInt("coins", 150).coerceAtLeast(0),
                xp = json.optInt("xp", 0).coerceAtLeast(0),
                level = json.optInt("level", 1).coerceAtLeast(1),
                totalGrabs = json.optInt("totalGrabs", 0).coerceAtLeast(0),
                totalWins = json.optInt("totalWins", 0).coerceAtLeast(0),
                winStreak = json.optInt("winStreak", 0).coerceAtLeast(0),
                bestStreak = json.optInt("bestStreak", 0).coerceAtLeast(0),
                unlockedMachines = unlocked,
                ownedCounts = owned,
                missions = missions,
                missionDateKey = today,
                lastDailyGiftDateKey = json.optString("lastDailyGiftDateKey", ""),
                visitedMachinesToday = visited,
                sfxVolume = json.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                musicEnabled = json.optBoolean("musicEnabled", true),
                vibrationEnabled = json.optBoolean("vibrationEnabled", true),
                showTargetRing = json.optBoolean("showTargetRing", true),
            )
        } catch (_: Throwable) {
            PlayerProgress(
                missions = ClawCatalog.defaultDailyMissions(),
                missionDateKey = today,
            )
        }
    }

    fun save(progress: PlayerProgress) {
        val json = JSONObject().apply {
            put("coins", progress.coins)
            put("xp", progress.xp)
            put("level", progress.level)
            put("totalGrabs", progress.totalGrabs)
            put("totalWins", progress.totalWins)
            put("winStreak", progress.winStreak)
            put("bestStreak", progress.bestStreak)
            put("unlockedMachines", JSONArray().apply {
                progress.unlockedMachines.forEach { put(it) }
            })
            put("ownedCounts", JSONObject().apply {
                progress.ownedCounts.forEach { (k, v) -> put(k, v) }
            })
            put("missions", JSONArray().apply {
                progress.missions.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("titleVi", m.titleVi)
                        put("target", m.target)
                        put("progress", m.progress)
                        put("rewardCoins", m.rewardCoins)
                        put("rewardXp", m.rewardXp)
                        put("claimed", m.claimed)
                        put("type", m.type.name)
                    })
                }
            })
            put("missionDateKey", progress.missionDateKey)
            put("lastDailyGiftDateKey", progress.lastDailyGiftDateKey)
            put("visitedMachinesToday", JSONArray().apply {
                progress.visitedMachinesToday.forEach { put(it) }
            })
            put("sfxVolume", progress.sfxVolume.toDouble())
            put("musicEnabled", progress.musicEnabled)
            put("vibrationEnabled", progress.vibrationEnabled)
            put("showTargetRing", progress.showTargetRing)
        }
        prefs.edit().putString(KEY_PROGRESS_JSON, json.toString()).apply()
    }

    fun resetAll(): PlayerProgress {
        val fresh = PlayerProgress(
            missions = ClawCatalog.defaultDailyMissions(),
            missionDateKey = todayKey(),
        )
        save(fresh)
        return fresh
    }

    private fun parseMissions(arr: JSONArray?): List<DailyMission>? {
        if (arr == null || arr.length() == 0) return null
        val list = mutableListOf<DailyMission>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = runCatching { MissionType.valueOf(o.getString("type")) }.getOrNull() ?: continue
            list.add(
                DailyMission(
                    id = o.getString("id"),
                    titleVi = o.getString("titleVi"),
                    target = o.getInt("target"),
                    progress = o.getInt("progress"),
                    rewardCoins = o.getInt("rewardCoins"),
                    rewardXp = o.getInt("rewardXp"),
                    claimed = o.getBoolean("claimed"),
                    type = type,
                )
            )
        }
        return if (list.isEmpty()) null else list
    }

    companion object {
        private const val KEY_PROGRESS_JSON = "progress_json"
    }
}
