package com.example.tower_game

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import kotlin.math.*

data class Point(val x: Float, val y: Float) {
    fun distance(other: Point) = hypot(x - other.x, y - other.y)
}

// Coordinates match the painted valley. Sample the road at one pixel intervals
// so movement and targeting stay independent of frame rate and screen density.
object Valley {
    val pads = listOf(
        Point(390f, 151f), Point(687f, 151f),
        Point(228f, 446f), Point(521f, 446f), Point(814f, 446f),
        Point(259f, 816f), Point(543f, 816f), Point(807f, 798f),
        Point(332f, 1170f), Point(633f, 1170f)
    )
    val road = buildList {
        var last = Point(-50f, 260f)
        fun line(x: Int, y: Int) {
            val end = Point(x.toFloat(), y.toFloat())
            val length = last.distance(end).roundToInt()
            for (i in 0 until length) {
                val t = i.toFloat() / length
                add(Point(last.x + (x - last.x) * t, last.y + (y - last.y) * t))
            }
            last = end
        }
        line(868,260)
        line(928,268)
        line(976,292)
        line(1013,332)
        line(1037,389)
        line(1042,455)
        line(1033,507)
        line(1003,554)
        line(959,590)
        line(897,615)
        line(831,621)
        line(234,621)
        line(178,631)
        line(126,659)
        line(85,702)
        line(61,762)
        line(56,824)
        line(66,883)
        line(97,936)
        line(145,973)
        line(216,997)
        line(714,1001)
        line(770,1016)
        line(837,1073)
        line(938,1108)
    }
}

// Keep the first four entries in save-file order.
enum class Mob(val hp: Float, val speed: Float, val loss: Int, val reward: Int,
               val title: String, val firstWave: Int, val effect: String, val tip: String) {
    GOBLIN(1f, 164f, 1, 5, "Гоблин", 1, "Наступает в больших отрядах", "Бейте по площади на поворотах."),
    FOX(.74f, 252f, 1, 5, "Лиса", 2, "На волнах с рывком бежит на 15% быстрее", "Замедлите стаю сетью Ловчего."),
    ORC(2f, 131f, 2, 9, "Орк", 3, "Вдвое живучее гоблина", "Баллиста наносит оркам на 50% больше урона."),
    GOLEM(10f, 107f, 5, 35, "Голем", 4, "Босс. Вихрь отбрасывает его на меньшее расстояние", "Сверхновая наносит големам двойной урон."),
    BEETLE(1.55f, 151f, 2, 8, "Скарабей", 6, "Панцирь поглощает 30% урона от попаданий", "Навык пробития ослабляет панцирь. Стрелы и яд обходят его."),
    WOLF(1.1f, 268f, 1, 7, "Ледяной волк", 11, "Замедления действуют вдвое слабее", "Цель «Быстрые» и приказ «Стужа» остановят стаю."),
    SHAMAN(1.45f, 146f, 2, 9, "Шаман", 17, "Лечит ближайших союзников на 5% каждые 2 с", "Яд мешает шаману лечить и блокирует исцеление."),
    TITAN(3.6f, 113f, 3, 14, "Огненный титан", 26, "Тяжёлая броня защищает от отбрасывания", "Каждый ранг пробития даёт ещё 5% урона по титану.")
}

// Ordinals correspond to the campaign counters stored in every save version.
enum class Discovery(val title: String, val step: Int, val immediateCoins: Int = 0) {
    POWER("Тактика", 15),
    RANGE("Оптика", 10),
    GOLD("Торговля", 20, 160)
}

class Enemy(val id: Int, val kind: Mob, val maxHp: Int, var hp: Int = maxHp, var distance: Float = 0f,
            val lane: Int = 0, field: Field = Field.VALLEY) {
    val road = field.roads[lane]
    val pos get() = road[distance.toInt().coerceIn(road.indices)]
    val remaining get() = road.size - distance
    var chill = 0f
    var slowPercent = 40
    var healFlash = 0f
    fun slow(strength:Int,duration:Float) {
        val percent = if (kind == Mob.WOLF) strength / 2 else strength
        if(chill<=0 || percent>slowPercent) {
            slowPercent=percent
            chill=duration
        } else if(percent==slowPercent) chill=max(chill,duration)
    }
    var gravityCooldown = 0f
    var poisonTicks = 0
    var poisonDamage = 0
    var poisonTimer = 0f

    fun advance(dt: Float, frozen: Boolean, speed: Float) {
        healFlash = max(0f, healFlash - dt)
        if (poisonTicks > 0) {
            poisonTimer -= dt
            if (poisonTimer <= 0f) {
                hp -= poisonDamage
                poisonTicks--
                poisonTimer += .5f
                if (hp <= 0) return
            }
        }
        if (!frozen) distance += dt * speed * if (chill > 0f) 1f-slowPercent/100f else 1f
        chill = max(0f, chill - dt)
        gravityCooldown = max(0f, gravityCooldown - dt)
    }
}

enum class Phase { READY, FIGHT, DISCOVER, WON, LOST }

interface Events {
    fun strike(fort: Fort, from: Point, enemy: Enemy) {}
    fun removed(enemy: Enemy, escaped: Boolean) {}
}

class Battle @JvmOverloads constructor(val field: Field = Field.VALLEY, val difficulty: Difficulty = Difficulty.NORMAL) {
    var events: Events? = null
    val forts = arrayOfNulls<Fort>(field.pads.size)
    val enemies = mutableListOf<Enemy>()
    val bonuses = IntArray(Discovery.entries.size)
    var lives = MAX_LIVES
        private set
    var coins = field.treasury
        private set
    private var legacyWave = false
    var arrivals = field.invasion(1, difficulty)
        private set
    var wave = 1
        private set(value) {
            field = value
            legacyWave = false
            arrivals = this.field.invasion(value, difficulty)
        }
    var phase = Phase.READY
        private set
    val ended get() = phase == Phase.WON || phase == Phase.LOST
    val era get() = eraAt(wave)
    val condition get() = this.field.conditionAt(wave)
    var objective: Objective? = null
        private set
    var failed = false
        private set
    var lastReward = ""
        private set
    private var healTimer = 2f
    val count get() = arrivals.size
    var spawned = 0
        private set
    private var timer = 0f
    val remaining get() = count - spawned + enemies.size
    // Only the start of a new campaign clears these counters. Temporary orders,
    // wave conditions and discoveries in later eras never replace a bonus.
    fun bonusTotal(choice: Discovery) = bonuses[choice.ordinal] * choice.step
    val hasBonuses get() = bonuses.any { it > 0 }
    val bonus get() = 30 + 20 * (this.field.roads.size - 1) + bonusTotal(Discovery.GOLD)
    var order: Order? = null
        private set
    var secondsLeft = 0f
        private set
    val activeOrder get() = if (secondsLeft > 0f) order else null

    fun selectObjective(choice: Objective) {
        if (phase != Phase.READY) return
        objective = if (objective == choice) null else choice
    }

    private fun breakObjective(choice: Objective) {
        if (phase == Phase.FIGHT && objective == choice) failed = true
    }

    fun command(choice: Order): Boolean {
        if (phase != Phase.FIGHT || order != null) return false
        breakObjective(Objective.SILENCE)
        order = choice
        secondsLeft = choice.seconds
        return true
    }

    init { forts[field.firstSlot] = Fort(Tower.ARCHER, field.firstSlot, field = field) }

    fun damage(fort: Fort, terrain: Terrain=fort.terrain): Int {
        val storm = condition == Condition.RAIN && (fort.type == Tower.TESLA || fort.type == Tower.PULSE)
        return (fort.type.damage * terrain.power * (1f + bonusTotal(Discovery.POWER) / 100f) * fort.power *
            if (storm) 1.35f else 1f).roundToInt()
    }

    fun range(fort: Fort, terrain: Terrain=fort.terrain): Int {
        val visibility = when {
            activeOrder == Order.REACH -> 1.5f
            condition == Condition.FOG && terrain != Terrain.LOOKOUT -> .88f
            else -> 1f
        }
        return (fort.type.radius * terrain.reach *
            (1f + .06f * fort.rank) * (1f + bonusTotal(Discovery.RANGE) / 100f) * visibility).roundToInt()
    }

    private fun speed(mob: Mob) = if (condition == Condition.RUSH && mob == Mob.FOX)
        mob.speed * 1.15f else mob.speed

    fun bounty(mob: Mob) = waveSpec(wave).bounty(mob)

    private fun canEdit() = phase == Phase.READY || phase == Phase.FIGHT

    fun build(slot: Int, type: Tower): Boolean {
        if (!canEdit() || slot !in forts.indices || forts[slot] != null ||
            type.era > era || coins < type.cost) return false
        breakObjective(Objective.REPAIR)
        coins -= type.cost
        forts[slot] = Fort(type, slot, field = field)
        return true
    }

    fun upgrade(slot: Int, choice: Branch? = null): Boolean {
        val fort = forts.getOrNull(slot) ?: return false
        val path = choice ?: fort.branch ?: fort.type.role
        if (!canEdit() || fort.maxed || coins < fort.upgradeCost) return false
        breakObjective(Objective.REPAIR)
        coins -= fort.upgradeCost
        fort.improve(path)
        return true
    }

    fun evolve(slot: Int, target: Tower): Boolean {
        val fort = forts.getOrNull(slot) ?: return false
        if (!canEdit() || target.era > era || !fort.type.canBecome(target)) return false
        val cost = fort.evolutionCost(target)
        if (coins < cost) return false
        breakObjective(Objective.REPAIR)
        coins -= cost
        forts[slot] = fort.evolved(target)
        return true
    }

    fun redistribute(slot: Int, skills: Skills): Boolean {
        val fort = forts.getOrNull(slot) ?: return false
        if (phase != Phase.READY || skills.total != fort.rank || skills == fort.skills) return false
        fort.redistribute(skills)
        return true
    }

    fun sell(slot: Int): Boolean {
        val fort = forts.getOrNull(slot) ?: return false
        if (!canEdit()) return false
        breakObjective(Objective.REPAIR)
        coins += fort.refund
        forts[slot] = null
        return true
    }

    fun research(choice: Discovery) {
        if (phase != Phase.DISCOVER) return
        bonuses[choice.ordinal]++
        coins += choice.immediateCoins
        phase = Phase.READY
    }

    fun start() {
        if (phase != Phase.READY) return
        phase = Phase.FIGHT
        healTimer = 2f
        lastReward = ""
        timer = 0f
        forts.filterNotNull().forEach { it.cooldown = 0f; it.focus = -1 }
    }

    private fun spawn() {
        val (kind, lane) = arrivals[spawned]
        val spec = waveSpec(wave)
        val health = spec.health(kind, difficulty)
        val troops = count - field.bossesAt(wave)
        timer += spec.interval(spawned, wave, troops) * (difficulty.gapPercent / 100f) *
            if (field.rapidAssault(wave)) .75f else 1f
        enemies.add(Enemy(spawned++, kind, health, lane = lane, field = field))
    }

    // One pulse per two seconds. Overlapping shamans do not multiply their aura.
    private fun heal() {
        val spring = condition == Condition.HEAL
        val shamans = enemies.filter { it.kind == Mob.SHAMAN && it.poisonTicks == 0 && it.hp > 0 }
        if (!spring && shamans.isEmpty()) return
        for (e in enemies) {
            if (e.poisonTicks > 0 || e.hp <= 0 || e.hp == e.maxHp) continue
            val nearby = shamans.any { it !== e && it.pos.distance(e.pos) <= 180f }
            val percent = (if (spring) 3 else 0) + (if (nearby) 5 else 0)
            if (percent > 0) {
                e.hp = min(e.maxHp, e.hp + (e.maxHp * (percent / 100f)).roundToInt())
                e.healFlash = .55f
            }
        }
    }

    // The host advances the simulation in small, fixed increments.
    fun tick(dt: Float) {
        if (phase != Phase.FIGHT) return
        timer -= dt
        if (spawned < count && timer <= 0f) spawn()
        if (condition == Condition.HEAL || wave >= Mob.SHAMAN.firstWave) {
            healTimer -= dt
            if (healTimer <= 0f) {
                healTimer += 2f
                heal()
            }
        }
        for (i in enemies.lastIndex downTo 0) {
            val e = enemies[i]
            e.advance(dt, activeOrder == Order.FREEZE, speed(e.kind))
            if (e.remaining > 0) continue
            enemies.removeAt(i)
            breakObjective(Objective.WALL)
            lives = max(0, lives - e.kind.loss)
            events?.removed(e, true)
            if (lives == 0) {
                phase = Phase.LOST
                return
            }
        }
        for (fort in forts) {
            if (fort == null) continue
            fort.cooldown -= if (activeOrder == Order.RALLY) 2*dt else dt
            if (fort.cooldown > 0) continue
            val radius = range(fort)
            val target = pickTarget(fort, radius)
            if (target == null) {
                fort.cooldown = 0f
                fort.focus = -1
                continue
            }
            fort.cooldown += fort.delay
            fort.heat = if (fort.focus == target.id) min(5, fort.heat + 1) else 0
            fort.focus = target.id
            attack(fort, target)
        }
        for (i in enemies.lastIndex downTo 0) {
            val e = enemies[i]
            if (e.hp > 0) continue
            enemies.removeAt(i)
            coins += bounty(e.kind)
            events?.removed(e, false)
        }
        secondsLeft = max(0f, secondsLeft - dt)
        if (spawned == count && enemies.isEmpty()) {
            order = null
            secondsLeft = 0f
            val success = objective?.takeUnless { failed }
            val payout = bonus + (success?.coins ?: 0)
            val repair = min(MAX_LIVES-lives, success?.repair ?: 0)
            coins += payout
            lives += repair
            lastReward = "+$payout монет" + when {
                failed -> "  ·  Задача сорвана"
                repair > 0 -> "  ·  Замок +$repair"
                success != null -> "  ·  Задача выполнена"
                else -> ""
            }
            objective = null
            failed = false
            if (wave == LAST_WAVE) {
                phase = Phase.WON
            } else {
                phase = if (field.bossesAt(wave) > 0) Phase.DISCOVER else Phase.READY
                wave++
                spawned = 0
            }
        }
    }

    private fun attack(fort: Fort, target: Enemy) {
        val power=damage(fort)
        val center=target.pos
        val type=fort.type
        val reach=range(fort)
        val slow=fort.slow
        val duration=fort.slowDuration(condition)
        fun hit(e:Enemy,amount:Int) {
            // Innate line weapons already bypass shells. On heavy infantry,
            // five ranks offset the orc's 25% extra health on armour waves.
            val factor = when {
                e.kind == Mob.BEETLE && type.pierce == 0 -> .7f + .3f * fort.armorPenetration / 100f
                e.kind == Mob.TITAN || (e.kind == Mob.ORC && condition == Condition.ARMOR) ->
                    1f + .25f * fort.armorPenetration / 100f
                else -> 1f
            }
            e.hp -= (amount * factor).roundToInt()
            if(slow>0) e.slow(slow,duration)
        }

        events?.strike(fort,fort.pos,target)
        when(type) {
            Tower.ARCHER,Tower.CROSSBOW,Tower.LASER,Tower.RAIL -> {
                val direct=when(type) {
                    Tower.LASER -> power+power*fort.heat/6
                    Tower.CROSSBOW -> if(target.kind==Mob.ORC) power+power/2 else power
                    else -> power
                }
                hit(target,direct)
            }
            Tower.TESLA -> {
                hit(target,power)
                var previous=target
                val struck=mutableListOf(target)
                val jumps=if(condition==Condition.RAIN) 3 else 2
                for(jump in 1..jumps) {
                    val next=chainTarget(struck,previous) ?: break
                    hit(next,power)
                    events?.strike(fort,previous.pos,next)
                    struck.add(next)
                    previous=next
                }
            }
            Tower.PULSE -> {
                for(e in enemies) if(e.hp>0 && e.pos.distance(fort.pos)<=reach) hit(e,power)
            }
            Tower.SLINGER,Tower.SNARE,Tower.FROST,Tower.GRAVITY,Tower.PLASMA,Tower.POISON -> {
                for(e in enemies) {
                    if(e.hp<=0 || e.pos.distance(center)>SPLASH_RADIUS) continue
                    val amount=when {
                        type==Tower.SLINGER && (e.chill>0f || activeOrder==Order.FREEZE) -> power+power/2
                        type==Tower.PLASMA && e.kind==Mob.GOLEM -> power*2
                        else -> power
                    }
                    hit(e,amount)
                    if(type==Tower.POISON) {
                        if(e.poisonTicks==0) {
                            e.poisonTimer=.5f
                            e.poisonDamage=power
                        }
                        e.poisonDamage=max(e.poisonDamage,power)
                        e.poisonTicks=4
                    }
                    if(type==Tower.GRAVITY && e.kind!=Mob.TITAN && e.gravityCooldown<=0f) {
                        e.distance=max(0f,e.distance-if(e.kind==Mob.GOLEM) 45f else 112f)
                        e.gravityCooldown=2.5f
                    }
                }
            }
        }
        // Bonus effects are emitted once per volley, never recursively per victim.
        if(fort.blast>0) {
            val extra=(power*fort.blastPercent/100f).roundToInt()
            for(e in enemies) if(e.hp>0 && e.pos.distance(center)<=fort.blast) hit(e,extra)
        }
        if(fort.pierce>0) {
            val end=fort.beamEnd(center,reach)
            val dx=end.x-fort.pos.x
            val dy=end.y-fort.pos.y
            val length=hypot(dx,dy)
            if(length<.01f) return
            val width=32f+5f*fort.skills.pierce
            val line=enemies.filter { e ->
                if(e===target || e.hp<=0) return@filter false
                val x=e.pos.x-fort.pos.x
                val y=e.pos.y-fort.pos.y
                val dot=x*dx+y*dy
                dot>=0 && dot<=length*length && abs(x*dy-y*dx)<=width*length
            }.sortedBy { it.pos.distance(fort.pos) }
            for(i in 0 until min(line.size,fort.pierce)) {
                val e=line[i]
                hit(e,if(type==Tower.CROSSBOW && e.kind==Mob.ORC) power+power/2 else power)
            }
        }
    }

    private fun pickTarget(fort: Fort, radius: Int): Enemy? {
        var lead: Enemy? = null
        for (e in enemies) {
            if (e.hp <= 0 || e.pos.distance(fort.pos) > radius) continue
            val current = lead
            if (current == null || when {
                fort.priority == Priority.FAST && speed(e.kind) != speed(current.kind) ->
                    speed(e.kind) > speed(current.kind)
                fort.priority == Priority.STRONG && e.hp != current.hp -> e.hp > current.hp
                fort.priority == Priority.WEAK && e.hp != current.hp -> e.hp < current.hp
                fort.priority == Priority.AUTO && fort.type == Tower.PLASMA && e.hp != current.hp -> e.hp > current.hp
                fort.priority == Priority.AUTO && fort.type == Tower.POISON && e.poisonTicks != current.poisonTicks ->
                    e.poisonTicks < current.poisonTicks
                else -> e.remaining < current.remaining
            }) lead = e
        }
        return lead
    }

    private fun chainTarget(hit: List<Enemy>, previous: Enemy): Enemy? {
        var closest: Enemy? = null
        var minDistance = 205f
        for (e in enemies) {
            if (e.hp <= 0 || e in hit) continue
            val distance = e.pos.distance(previous.pos)
            if (distance < minDistance) {
                minDistance = distance
                closest = e
            }
        }
        return closest
    }

    fun save(): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(7)
            out.writeInt(difficulty.ordinal)
            out.writeBoolean(legacyWave)
            out.writeInt(objective?.ordinal ?: -1)
            out.writeBoolean(failed)
            out.writeFloat(healTimer)
            out.writeUTF(lastReward)
            out.writeInt(field.ordinal)
            out.writeInt(order?.ordinal ?: -1)
            out.writeFloat(secondsLeft)
            for (value in listOf(lives, coins, wave, phase.ordinal, spawned)) out.writeInt(value)
            out.writeFloat(timer)
            bonuses.forEach(out::writeInt)
            for (fort in forts) {
                out.writeInt(fort?.type?.ordinal ?: -1)
                if (fort == null) continue
                out.writeInt(fort.level)
                out.writeByte(fort.skills.area)
                out.writeByte(fort.skills.slow)
                out.writeByte(fort.skills.pierce)
                out.writeFloat(fort.cooldown)
                out.writeInt(fort.focus)
                out.writeInt(fort.heat)
                out.writeInt(fort.priority.ordinal)
            }
            out.writeInt(enemies.size)
            for (e in enemies) {
                out.writeInt(e.lane)
                for (value in listOf(e.id, e.kind.ordinal, e.maxHp, e.hp)) out.writeInt(value)
                out.writeFloat(e.distance)
                out.writeFloat(e.chill)
                out.writeInt(e.slowPercent)
                out.writeFloat(e.gravityCooldown)
                out.writeInt(e.poisonTicks)
                out.writeInt(e.poisonDamage)
                out.writeFloat(e.poisonTimer)
            }
        }
        return bytes.toByteArray()
    }

    companion object {
        const val SPLASH_RADIUS = 138f

        fun load(bytes: ByteArray): Battle = DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readInt()
            require(version in 1..7)
            val mode = if (version >= 6) Difficulty.entries[input.readInt()] else Difficulty.NORMAL
            val oldPlan = version < 6 || input.readBoolean()
            val goal = if (version >= 4) Objective.entries.getOrNull(input.readInt()) else null
            val missed = version >= 4 && input.readBoolean()
            val heal = if (version >= 4) input.readFloat() else 2f
            val reward = if (version >= 4) input.readUTF() else ""
            val map = if (version >= 3) Field.entries[input.readInt()] else Field.VALLEY
            Battle(map, mode).apply {
                objective = goal
                failed = missed
                healTimer = heal
                lastReward = reward
                if (version >= 3) {
                    order = Order.entries.getOrNull(input.readInt())
                    secondsLeft = input.readFloat()
                }
                lives = input.readInt()
                coins = input.readInt()
                wave = input.readInt().also { require(it in 1..LAST_WAVE) }
                phase = Phase.entries[input.readInt()]
                if (oldPlan && phase != Phase.READY && phase != Phase.DISCOVER) {
                    legacyWave = true
                    arrivals = map.legacyInvasion(wave)
                }
                spawned = input.readInt().also { require(it in 0..count) }
                timer = input.readFloat()
                for (i in bonuses.indices) bonuses[i] = input.readInt()
                for (i in forts.indices) {
                    val type = input.readInt()
                    if (type == -1) {
                        forts[i] = null
                        continue
                    }
                    val level = input.readInt()
                    val skills = if (version >= 7) {
                        Skills(input.readUnsignedByte(), input.readUnsignedByte(), input.readUnsignedByte())
                    } else {
                        val old = if (version >= 5) Branch.entries.getOrNull(input.readInt()) else null
                        if (old == null) Skills() else Skills().withRank(old,level-1)
                    }
                    forts[i] = Fort(Tower.entries[type], i, level, map, skills=skills).apply {
                        cooldown = input.readFloat()
                        focus = input.readInt()
                        heat = input.readInt()
                        if (version >= 3) priority = Priority.entries[input.readInt()]
                    }
                }
                val size = input.readInt()
                require(size in 0..count)
                repeat(size) {
                    val lane = if (version >= 3) input.readInt() else 0
                    val id = input.readInt()
                    val enemy = Enemy(id, Mob.entries[input.readInt()], input.readInt(),
                        input.readInt(), input.readFloat(), lane, map)
                    if (version >= 2) {
                        enemy.chill = input.readFloat()
                        if (version>=5) enemy.slowPercent = input.readInt()
                        enemy.gravityCooldown = input.readFloat()
                        enemy.poisonTicks = input.readInt()
                        enemy.poisonDamage = input.readInt()
                        enemy.poisonTimer = input.readFloat()
                    }
                    enemies.add(enemy)
                }
                // Both former finales paid the wave reward before saving the win.
                if (phase == Phase.WON && (wave == 30 || (version < 4 && wave == 16))) {
                    wave++
                    spawned = 0
                    phase = Phase.DISCOVER
                    lastReward = "Открыты волны $wave–$LAST_WAVE"
                }
            }
        }
    }
}
