package com.example.tower_game

// Only numbers and stable status codes go in the save. Translate at display time.
data class WaveReward(val coins: Int, val status: String = "", val repair: Int = 0) {
    fun encode(): String = "reward/$coins/$status/$repair"

    companion object {
        fun read(raw: String): WaveReward? {
            if (raw.isEmpty()) return null
            if (raw.startsWith("reward/")) {
                val fields = raw.split('/')
                if (fields.size != 4) return null
                return WaveReward(fields[1].toIntOrNull() ?: return null, fields[2],
                    fields[3].toIntOrNull() ?: return null)
            }
            // Original saves stored a complete Russian message in the UTF field.
            if (raw.startsWith("Открыты волны")) return WaveReward(0,"extended")
            val coins = raw.removePrefix("+").takeWhile { it.isDigit() }.toIntOrNull() ?: return null
            return when {
                "Замок +" in raw -> WaveReward(coins,"repair",raw.substringAfterLast('+').toIntOrNull() ?: 0)
                "сорвана" in raw -> WaveReward(coins,"failed")
                "выполнена" in raw -> WaveReward(coins,"done")
                else -> WaveReward(coins)
            }
        }
    }
}

internal fun GameLabels.rewardLabel(battle: Battle): String {
    val reward = battle.lastReward ?: return ""
    val amount = "+" + coinsLabel(reward.coins)
    val status = when (reward.status) {
        "extended" -> return tr(R.string.waves_unlocked,battle.wave,LAST_WAVE)
        "repair" -> tr(R.string.castle_gain,reward.repair)
        "failed" -> tr(R.string.goal_failed)
        "done" -> tr(R.string.goal_met)
        else -> return amount
    }
    return "$amount · $status"
}
