package com.example.tower_game

import kotlin.math.roundToInt

const val LAST_WAVE = 50
const val MAX_LIVES = 15
const val FUTURE_WAVE = 13

enum class Condition(val title: String, val effect: String, val tip: String) {
    CLEAR("Ясно", "Обычные условия боя", "Ставьте башни на внутренних поворотах."),
    RUSH("Рывок", "Лисы бегут на 15% быстрее", "Ловчий замедлит стаю у поворота."),
    PACK("Плотный строй", "Враги идут тесными группами по четыре", "Онагр поразит всю группу одним выстрелом."),
    FOG("Туман", "Дальность башен снижена на 12%", "На высотах и при «Дозоре» туман не мешает."),
    ARMOR("Тяжёлая пехота", "У орков +25% здоровья и +5 монет за победу", "Каждый ранг пробития даёт ещё 5% урона по тяжёлым оркам."),
    RAIN("Гроза", "Урон Теслы и Резонатора выше на 35%", "Молния Теслы задевает четвёртую цель."),
    HEAL("Живой источник", "Враги лечатся на 3% каждые 2 секунды", "Яд останавливает лечение. Добивайте слабых."),
    ICE("Гололёд", "Ледник замедляет на 3 секунды", "Онагр сильнее бьёт по замедленным врагам."),
    TWINS("Два голема", "Первый голем идёт в середине, второй в конце", "Сверхновая наносит двойной урон боссам."),
    TRIO("Три голема", "По голему на каждой дороге", "Последний идёт по короткой дороге сверху."),
    VANGUARD("Авангард", "Сначала идут орки, затем гоблины и лисы", "Когда выйдут лисы, смените цель на «Быстрые»."),
    SURGE("Натиск", "Последняя треть отряда выходит вдвое чаще", "Приберегите «Стужу» для конца волны."),
    RAM("Таран", "Голем выходит первым и прикрывает отряд", "Выберите цель «Сильные» для «Сверхновой».")
}

enum class Objective(val title: String, val requirement: String, val coins: Int, val repair: Int = 0) {
    WALL("Без потерь", "Не пропустить ни одного врага", 30),
    SILENCE("Без приказа", "Не применять боевой приказ", 45),
    REPAIR("Ремонт", "Не строить, не улучшать и не продавать в бою", 0, 2);

    val reward get() = if (repair > 0) "+$repair к замку" else "+$coins монет"
}

// Ordinals are part of the save format. Normal keeps the original storage key.
enum class Difficulty(val title: String, val hpPercent: Int, val gapPercent: Int, val reinforcements: Int) {
    EASY("Лёгкая", 80, 115, 1),
    NORMAL("Обычная", 100, 100, 2),
    HARD("Сложная", 125, 85, 3);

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
