package com.example.tower_game

import kotlin.math.roundToInt

const val LAST_WAVE = 50
const val MAX_LIVES = 15
const val FUTURE_WAVE = 13

enum class Condition(val titleId: Int, val effectId: Int, val tipId: Int) {
    CLEAR(R.string.clear, R.string.clear_desc, R.string.clear_tip),
    RUSH(R.string.rush, R.string.rush_desc, R.string.rush_tip),
    PACK(R.string.pack, R.string.pack_desc, R.string.pack_tip),
    FOG(R.string.fog, R.string.fog_desc, R.string.fog_tip),
    ARMOR(R.string.armor, R.string.armor_desc, R.string.armor_tip),
    RAIN(R.string.storm, R.string.storm_desc, R.string.storm_tip),
    HEAL(R.string.spring, R.string.spring_desc, R.string.spring_tip),
    ICE(R.string.icy, R.string.icy_desc, R.string.icy_tip),
    TWINS(R.string.twins, R.string.twins_desc, R.string.twins_tip),
    TRIO(R.string.trio, R.string.trio_desc, R.string.trio_tip),
    VANGUARD(R.string.vanguard, R.string.vanguard_desc, R.string.vanguard_tip),
    SURGE(R.string.surge, R.string.surge_desc, R.string.surge_tip),
    RAM(R.string.ram, R.string.ram_desc, R.string.ram_tip)
}

enum class Objective(val titleId: Int, val requirementId: Int, val coins: Int, val repair: Int = 0) {
    WALL(R.string.perfect, R.string.perfect_goal, 30),
    SILENCE(R.string.silent, R.string.silent_goal, 45),
    REPAIR(R.string.repair, R.string.repair_goal, 0, 2)
}

// Ordinals are part of the save format. Normal keeps the original storage key.
enum class Difficulty(val titleId: Int, val hpPercent: Int, val gapPercent: Int, val reinforcements: Int) {
    EASY(R.string.easy, 80, 115, 1),
    NORMAL(R.string.normal, 100, 100, 2),
    HARD(R.string.hard, 125, 85, 3),
    NIGHTMARE(R.string.nightmare, 160, 70, 4);

    fun saveKey(field: Field) = "campaign.${field.name}" + if (this == NORMAL) "" else ".$name"
}

fun troopCount(wave: Int, difficulty: Difficulty = Difficulty.NORMAL) =
    8 + wave + (wave - 1) / 5 * difficulty.reinforcements

data class WaveSpec(val hp: Int, val condition: Condition) {
    fun interval(index: Int, wave: Int, troops: Int = troopCount(wave)): Float {
        // Keep a minimum gap in the late game and leave a break between packs.
        val normal = (1.03f - .031f * wave).coerceAtLeast(.52f)
        if (condition == Condition.SURGE && index + 1 >= troops * 2 / 3) return normal * .5f
        if (condition != Condition.PACK) return normal
        return normal * if (index % 4 == 3) 2.5f else .5f
    }

    fun bounty(mob: Mob) = mob.reward + if (condition == Condition.ARMOR && mob == Mob.ORC) 5 else 0

    fun health(mob: Mob, difficulty: Difficulty = Difficulty.NORMAL): Int {
        val armor = if (condition == Condition.ARMOR && mob == Mob.ORC) 1.25f else 1f
        return (hp * mob.hp * armor * (difficulty.hpPercent / 100f)).roundToInt()
    }
}

// The preview, combat simulation and save migration share one fixed itinerary.
private val campaign = listOf(
    WaveSpec(26, Condition.CLEAR), WaveSpec(42, Condition.RUSH),
    WaveSpec(56, Condition.PACK), WaveSpec(65, Condition.CLEAR),
    WaveSpec(98, Condition.FOG), WaveSpec(125, Condition.ICE),
    WaveSpec(155, Condition.ARMOR), WaveSpec(175, Condition.PACK),
    WaveSpec(250, Condition.RAIN), WaveSpec(315, Condition.HEAL),
    WaveSpec(390, Condition.FOG), WaveSpec(445, Condition.ICE),
    WaveSpec(590, Condition.ARMOR), WaveSpec(720, Condition.RUSH),
    WaveSpec(880, Condition.RAIN), WaveSpec(1020, Condition.CLEAR),
    WaveSpec(1080, Condition.HEAL), WaveSpec(1190, Condition.PACK),
    WaveSpec(1260, Condition.FOG), WaveSpec(1380, Condition.RAIN),
    WaveSpec(1460, Condition.ARMOR), WaveSpec(1600, Condition.RUSH),
    WaveSpec(1740, Condition.ICE), WaveSpec(1850, Condition.HEAL),
    WaveSpec(1970, Condition.PACK), WaveSpec(2100, Condition.FOG),
    WaveSpec(2280, Condition.ARMOR), WaveSpec(2420, Condition.RAIN),
    WaveSpec(2550, Condition.RUSH), WaveSpec(2700, Condition.TWINS),
    // 31–40: introduce each formation before combining a rush with a boss.
    WaveSpec(2900, Condition.PACK), WaveSpec(3150, Condition.RAIN),
    WaveSpec(3450, Condition.VANGUARD), WaveSpec(3800, Condition.FOG),
    WaveSpec(4200, Condition.SURGE), WaveSpec(4650, Condition.RAM),
    WaveSpec(5150, Condition.RUSH), WaveSpec(5700, Condition.HEAL),
    WaveSpec(6300, Condition.VANGUARD), WaveSpec(7000, Condition.SURGE),
    // 41–50
    WaveSpec(7800, Condition.ICE), WaveSpec(8700, Condition.PACK),
    WaveSpec(9700, Condition.FOG), WaveSpec(10800, Condition.RAM),
    WaveSpec(12000, Condition.ARMOR), WaveSpec(13300, Condition.RUSH),
    WaveSpec(14700, Condition.VANGUARD), WaveSpec(16200, Condition.RAIN),
    WaveSpec(18000, Condition.SURGE), WaveSpec(20000, Condition.TWINS)
).also { check(it.size == LAST_WAVE) }

fun waveSpec(wave: Int) = campaign[wave-1]
fun Field.conditionAt(wave: Int): Condition {
    val condition = waveSpec(wave).condition
    return if (this == Field.STORMGATE && condition == Condition.TWINS) Condition.TRIO else condition
}
fun eraAt(wave: Int) = (wave.coerceAtMost(FUTURE_WAVE) - 1) / 4
fun Field.bossesAt(wave: Int) = when (conditionAt(wave)) {
    Condition.TRIO -> 3
    Condition.TWINS -> 2
    Condition.RAM -> 1
    else -> if (wave % 4 == 0) 1 else 0
}

fun Field.rapidAssault(wave: Int) = this == Field.STORMGATE && wave >= FUTURE_WAVE
