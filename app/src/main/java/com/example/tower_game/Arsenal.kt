package com.example.tower_game

import kotlin.math.*

const val MAX_UPGRADES = 5
const val MAX_LEVEL = MAX_UPGRADES + 1

enum class Branch(val title:String, val color:Int) {
    AREA("Массовый урон", 0xffffa75a.toInt()),
    SLOW("Замедление", 0xff67e9ff.toInt()),
    PIERCE("Пробитие", 0xfff597ff.toInt())
}

// The first ten ordinals are part of the v1/v2 save format.
// Native attacks are independent of the player's later specialization.
enum class Tower(val title:String, val era:Int, val role:Branch, val cost:Int, val damage:Int,
                 val radius:Int, val delay:Float, val effect:String, val slow:Int=0, val pierce:Int=0) {
    ARCHER("Ястреб",0,Branch.PIERCE,60,11,252,.49f,"Стрела пробивает две цели",pierce=1),
    CROSSBOW("Баллиста",1,Branch.PIERCE,120,54,310,.92f,"Три цели в ряд, +50% по оркам",pierce=2),
    TESLA("Тесла",2,Branch.SLOW,190,43,280,.72f,"Цепь на 3 цели, скорость −30%",30),
    LASER("Гелиос",3,Branch.PIERCE,290,43,342,.18f,"Луч до 5 целей, урон растёт при нагреве",pierce=4),
    SLINGER("Онагр",0,Branch.AREA,85,30,278,1.22f,"Взрыв, +50% по замедленным"),
    FROST("Ледник",1,Branch.SLOW,105,24,258,1.05f,"Метель снижает скорость группы на 40%",40),
    POISON("Миазма",1,Branch.AREA,135,17,267,.88f,"Ядовитое облако, ещё 4 удара ядом"),
    PULSE("Резонатор",2,Branch.AREA,215,73,246,1.05f,"Кольцо бьёт всех вокруг башни"),
    GRAVITY("Вихрь",3,Branch.SLOW,245,114,299,1.42f,"Отбрасывает группу, скорость −45%",45),
    PLASMA("Сверхновая",3,Branch.AREA,310,280,354,1.4f,"Взрыв по сильнейшему, ×2 по големам"),
    SNARE("Ловчий",0,Branch.SLOW,70,12,249,.93f,"Сеть снижает скорость группы на 30%",30),
    RAIL("Рельсотрон",2,Branch.PIERCE,225,172,375,1.15f,"Сквозной разряд по четырём целям",pierce=3);

    val sprite get() = 20 + ordinal
    val unlockWave get() = 1 + era * 4
    // A tower's native role determines its lineage, independently of learned skills.
    val lineage get() = lines.getValue(role)
    val successor get() = lineage.getOrNull(era+1)
    fun canBecome(other: Tower) = other.role == role && other.era > era
    fun skillPrice(level: Int) = cost * (level+1) / 2
    fun invested(level: Int) = cost + (1 until level).sumOf { skillPrice(it) }

    companion object {
        val catalog = entries.sortedWith(compareBy(Tower::era,Tower::role))
        private val lines = catalog.groupBy { it.role }
        val byEra = catalog.groupBy { it.era }
        val quickBar = (0..3).map { byEra.getValue(it) }
    }
}

private val powerScale = floatArrayOf(1f,1.85f,3.05f,4.35f,6.1f,8.2f)

// Immutable so that the skill editor can preview a new allocation without
// touching the live tower, its cooldown or the player's treasury.
data class Skills(val area:Int=0, val slow:Int=0, val pierce:Int=0) {
    val total = area + slow + pierce
    init {
        require(area in 0..MAX_UPGRADES && slow in 0..MAX_UPGRADES &&
            pierce in 0..MAX_UPGRADES && total <= MAX_UPGRADES)
    }

    operator fun get(path: Branch) = when(path) {
        Branch.AREA -> area
        Branch.SLOW -> slow
        Branch.PIERCE -> pierce
    }

    fun withRank(path: Branch, rank:Int) = when(path) {
        Branch.AREA -> copy(area=rank)
        Branch.SLOW -> copy(slow=rank)
        Branch.PIERCE -> copy(pierce=rank)
    }

    fun add(path: Branch) = withRank(path, this[path]+1)

    fun pathAt(index: Int): Branch? = when {
        index < area -> Branch.AREA
        index < area + slow -> Branch.SLOW
        index < total -> Branch.PIERCE
        else -> null
    }
}

class Fort(val type:Tower, val slot:Int, level:Int=1, private val field:Field=Field.VALLEY,
           branch:Branch?=null, skills:Skills=if(branch==null) Skills() else Skills().withRank(branch,level-1)) {
    init {
        require(level in 1..MAX_LEVEL)
        require(level>1 || branch==null)
        // Pre-specialization saves can have paid levels but no skill yet.
        require(skills.total==0 || skills.total==level-1)
    }
    val pos=field.pads[slot]
    val terrain=field.terrain(slot)
    var level=level
        private set
    var skills=skills
        private set
    // The strongest skill supplies the crest for the rotating 3D model.
    val branch: Branch? get() = if (skills.total==0) null else Branch.entries.maxBy { skills[it] }
    val rank get() = level-1
    val maxed get() = rank==MAX_UPGRADES
    val power get() = powerScale[rank] * (1f + .18f*skills.pierce)
    val delay get() = type.delay * (1f-.04f*rank)
    val slow get() = if(skills.slow>0) {
        if(type.slow==0) 20+skills.slow*10 else type.slow+(80-type.slow)*skills.slow/MAX_UPGRADES
    } else type.slow
    val slowTime get() = if(skills.slow>0) 1.5f+.3f*skills.slow else 1.6f
    fun slowDuration(condition: Condition) =
        if(condition==Condition.ICE && type==Tower.FROST) max(3f,slowTime) else slowTime
    val pierce get() = type.pierce + skills.pierce
    val armorPenetration get() = skills.pierce * 100 / MAX_UPGRADES
    val blast get() = if(skills.area>0) 85f+29f*skills.area else 0f
    val blastPercent get() = if(skills.area>0) 25+15*skills.area else 0
    val upgradeCost get() = if(maxed) 0 else type.skillPrice(level)
    val refund get() = type.invested(level)*7/10
    var priority=Priority.AUTO
    var cooldown=0f
    var focus=-1
    var heat=0

    // Pay only the difference in total value. Learning before or after a
    // modernization costs the same, including rounding at each skill level.
    fun evolutionCost(target: Tower): Int {
        require(type.canBecome(target))
        return target.invested(level) - type.invested(level)
    }

    fun evolved(target: Tower): Fort {
        require(type.canBecome(target))
        return Fort(target,slot,level,field,skills=skills).also {
            it.priority=priority
            it.cooldown=cooldown
        }
    }

    fun nextSkills(path: Branch) = if (skills.total < rank) Skills().withRank(path,level)
        else skills.add(path)

    fun preview(allocation: Skills) = Fort(type,slot,allocation.total+1,field,skills=allocation)

    internal fun improve(choice:Branch) {
        require(!maxed)
        skills=nextSkills(choice)
        level++
    }

    internal fun redistribute(allocation: Skills) {
        require(allocation.total==rank)
        skills=allocation
    }

    // Only the forward half-line counts, both before and beyond the selected target.
    fun beamEnd(center:Point,reach:Int):Point {
        val length=pos.distance(center).coerceAtLeast(.01f)
        val k=(reach+55f)/length
        return Point(pos.x+(center.x-pos.x)*k,pos.y+(center.y-pos.y)*k)
    }
}
