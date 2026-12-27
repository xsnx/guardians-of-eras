package com.example.tower_game

import kotlin.math.*

// Author the paths in the painting's coordinate system, then resample at one
// world unit per step so tower radii, speed and knockback use the same units.
private object Fork {
    const val SCALE = 1.45f
    private val west = listOf(
        -40 to 168, 96 to 168, 143 to 175, 169 to 191, 174 to 209, 157 to 229,
        111 to 258, 96 to 283, 100 to 304, 123 to 323, 164 to 336, 266 to 345,
        327 to 357, 364 to 379, 383 to 403, 385 to 431, 371 to 453, 337 to 472,
        283 to 483, 218 to 498, 165 to 520, 141 to 547, 136 to 574, 154 to 604,
        195 to 631, 265 to 651, 396 to 670, 467 to 689, 513 to 715
    )
    private val east = listOf(
        1162 to 169, 992 to 169, 951 to 177, 928 to 192, 926 to 215, 945 to 234,
        990 to 265, 1003 to 289, 996 to 311, 968 to 330, 924 to 343, 814 to 356,
        766 to 369, 733 to 396, 726 to 421, 734 to 448, 763 to 470, 859 to 494,
        908 to 515, 936 to 546, 941 to 573, 928 to 601, 892 to 628, 833 to 645,
        698 to 667, 616 to 688, 567 to 715
    )
    private val common = listOf(
        539 to 742, 536 to 789, 520 to 827, 492 to 853, 442 to 871, 379 to 885,
        241 to 902, 180 to 918, 127 to 945, 88 to 983, 70 to 1026, 74 to 1071,
        97 to 1118, 153 to 1153, 227 to 1174, 321 to 1180, 489 to 1171, 611 to 1181,
        810 to 1192, 883 to 1205, 942 to 1194
    )
    private fun sample(points: List<Pair<Int,Int>>) = buildList {
        for (i in 1 until points.size) {
            val (x, y) = points[i-1]
            val dx = (points[i].first - x).toFloat()
            val dy = (points[i].second - y).toFloat()
            val length = (hypot(dx,dy)*SCALE).roundToInt()
            for (s in 0 until length) {
                val t = s.toFloat() / length
                add(Point((x + dx*t)*SCALE, (y + dy*t)*SCALE))
            }
        }
    }
    private val tail = sample(common)
    val roads = listOf(west, east).map { sample(it + common.first()) + tail }
    val pads = listOf(
        267 to 246, 826 to 246,
        220 to 415, 552 to 411, 892 to 416,
        292 to 564, 467 to 550, 645 to 550, 819 to 565,
        185 to 770, 385 to 772, 663 to 783, 857 to 761,
        209 to 1038, 404 to 1025, 608 to 932, 724 to 1056,
        239 to 1287, 463 to 1294, 690 to 1294
    ).map { (x,y) -> Point(x*SCALE,y*SCALE) }
}

enum class Field(val titleId: Int, val scale: Float, val pads: List<Point>,
                 val roads: List<List<Point>>, val firstSlot: Int, val treasury: Int,
                 private val bonuses: Map<Int,Terrain> = emptyMap()) {
    // Ordinals are part of the save format. Append new fields at the end.
    VALLEY(R.string.valley, 1f, Valley.pads, listOf(Valley.road), 4, 120),
    FORK(R.string.twin_pass, Fork.SCALE, Fork.pads, Fork.roads, 10, 180,
        mapOf(2 to Terrain.RIDGE, 4 to Terrain.RIDGE, 3 to Terrain.LOOKOUT, 16 to Terrain.LOOKOUT)),
    AUTUMN(R.string.amber, Regions.autumn),
    ICE(R.string.canyon, Regions.ice),
    DUNES(R.string.dunes, Regions.dunes),
    AMETHYST(R.string.amethyst, Regions.amethyst),
    LAGOON(R.string.lagoon, Regions.lagoon),
    EMBER(R.string.caldera, Regions.ember),
    SAKURA(R.string.sakura, Regions.sakura),
    MOON(R.string.rift, Regions.moon),
    STORMGATE(R.string.storm_gate, Regions.stormgate),
    TEMPLE(R.string.sun_temple, Regions.temple);

    private constructor(title: Int, region: Region) : this(title,region.scale,region.slots,
        region.roads,region.first,region.coins,region.terrain)

    val width get() = 1122f * scale
    val height get() = 1402f * scale

    val dual get() = roads.size == 2
    fun fromLeft(lane: Int) = roads[lane].first().x < 0
    fun fromTop(lane: Int) = roads[lane].first().y < 0

    fun terrain(slot: Int) = bonuses[slot] ?: Terrain.PLAIN
}

enum class Terrain(val labelId: Int, val power: Float, val reach: Float) {
    PLAIN(0, 1f, 1f),
    RIDGE(R.string.ridge, 1.25f, 1f),
    LOOKOUT(R.string.lookout, 1f, 1.30f),
    ALTAR(R.string.altar, 1.30f, 1f),
    TERRACE(R.string.terrace, 1.20f, 1f);

    val badge = "+${((max(power,reach) - 1f)*100).roundToInt()}%"
}

enum class Priority(val titleId: Int) {
    AUTO(R.string.auto_target), FIRST(R.string.first_target), FAST(R.string.fast_target), STRONG(R.string.strong_target), WEAK(R.string.weak_target)
}

enum class Order(val titleId: Int, val seconds: Float, val effectId: Int) {
    RALLY(R.string.volley, 6f, R.string.volley_desc),
    FREEZE(R.string.freeze, 4f, R.string.freeze_desc),
    REACH(R.string.watch, 9f, R.string.watch_desc)
}

data class Arrival(val mob: Mob, val lane: Int)

private fun vanguard(index: Int, count: Int) = when {
    index < count / 3 -> Mob.ORC
    index < count * 2 / 3 -> Mob.GOBLIN
    else -> Mob.FOX
}

// Both the preview and the spawner consume this same immutable wave plan.
fun Field.invasion(wave: Int, difficulty: Difficulty = Difficulty.NORMAL): List<Arrival> {
    val plan = formation(wave, troopCount(wave, difficulty))
    // The vanguard has its own three ranks. On other waves, stagger specialists
    // over an odd-length cycle so they rotate between roads and packs.
    if (wave < Mob.BEETLE.firstWave || conditionAt(wave) == Condition.VANGUARD) return plan
    var rank = 0
    return plan.map { arrival ->
        if (arrival.mob == Mob.GOLEM) return@map arrival
        val slot = rank++
        val special = when (slot % 11) {
            2 -> Mob.BEETLE
            5 -> Mob.WOLF
            7 -> Mob.SHAMAN
            9 -> Mob.TITAN
            0 -> if (wave >= 31) Mob.WOLF else null
            4 -> if (wave >= 36) Mob.BEETLE else null
            10 -> if (wave >= 41 && slot % 22 == 10) Mob.TITAN else null
            else -> null
        }
        if (special != null && wave >= special.firstWave) arrival.copy(mob = special) else arrival
    }
}

// Preserve arrival indices and roads for mid-wave saves made before difficulty settings.
internal fun Field.legacyInvasion(wave: Int) = formation(wave, 8 + wave)

private fun Field.formation(wave: Int, count: Int): List<Arrival> {
    if (this == Field.STORMGATE) return stormInvasion(wave, count)
    val bosses = bossesAt(wave)
    val condition = conditionAt(wave)
    val size = count + bosses
    return List(size) { i ->
        val boss = if (condition == Condition.RAM) i == 0
            else (bosses > 0 && i == size-1) || (bosses == 2 && i == size/2)
        val lane = when {
            !dual -> 0
            bosses == 2 && boss -> if (i == size-1) 1 else 0
            bosses == 2 -> i % 2
            boss -> (wave / 4) % 2
            wave % 4 == 2 -> if (i % 4 == 0) 0 else 1
            wave % 4 == 3 -> if (i % 4 == 0) 1 else 0
            else -> i % 2
        }
        val mob = when {
            boss -> Mob.GOLEM
            condition == Condition.VANGUARD -> vanguard(i, size)
            dual && wave % 4 == 2 && lane == 1 && i % 2 == 1 -> Mob.FOX
            dual && wave % 4 == 3 -> when {
                i % 4 == 1 -> Mob.ORC
                i % 4 == 0 -> Mob.FOX
                else -> Mob.GOBLIN
            }
            wave >= 3 && i % (if (wave < 7) 5 else 4) == 2 -> Mob.ORC
            wave >= 2 && i % 3 == 1 -> Mob.FOX
            else -> Mob.GOBLIN
        }
        Arrival(mob, lane)
    }
}

// Each wave puts half of its regular troops on a different road. Bosses on
// the outer roads start earlier so the last golem can take the shortcut.
private fun Field.stormInvasion(wave: Int, count: Int): List<Arrival> = buildList {
    val main = (wave-1) % 3
    val condition = conditionAt(wave)
    val trio = condition == Condition.TRIO
    if (condition == Condition.RAM) add(Arrival(Mob.GOLEM, main))
    for (i in 0 until count) {
        if (trio && i == count-12) add(Arrival(Mob.GOLEM,0))
        if (trio && i == count-10) add(Arrival(Mob.GOLEM,2))
        val offset = when (i%4) {
            1 -> 1
            2 -> 2
            else -> 0
        }
        val mob = when {
            condition == Condition.VANGUARD -> vanguard(i, count)
            wave >= 3 && i%5 == 3 -> Mob.ORC
            wave >= 2 && i%3 == 0 -> Mob.FOX
            else -> Mob.GOBLIN
        }
        add(Arrival(mob,(main+offset)%3))
    }
    if (trio) add(Arrival(Mob.GOLEM,1))
    else if (condition != Condition.RAM && bossesAt(wave) == 1) add(Arrival(Mob.GOLEM,main))
}
