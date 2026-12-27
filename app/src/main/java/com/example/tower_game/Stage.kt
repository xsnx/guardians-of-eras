package com.example.tower_game

import kotlin.math.*

// Presentation-only state. Rebuilding the scene never advances combat.
internal class Stage {
    private class Rotation(val fort:Fort,var yaw:Float,var last:Float,var level:Int=fort.level,
        var born:Float=last,var fired:Float=-10f,var target:Float=yaw)
    private val heads=mutableMapOf<Int,Rotation>()
    fun reset() = heads.clear()
    fun aim(fort:Fort,enemy:Enemy,time:Float) {
        val yaw=atan2(enemy.pos.x-fort.pos.x,enemy.pos.y-fort.pos.y)
        val head=heads[fort.slot]?.takeIf { it.fort===fort } ?: Rotation(fort,yaw,time).also {
            heads[fort.slot]=it
        }
        head.fired=time
        head.target=yaw
    }

    fun actors(game:Battle,time:Float,shots:List<Shot>,painted:Boolean=false):List<Actor> = buildList {
        for ((slot,pos) in game.field.pads.withIndex()) {
            val fort=game.forts[slot]
            if(fort==null) {
                heads.remove(slot)
                add(Actor(if(painted) PAINTED_PAD else PAD,pos.x,pos.y))
                continue
            }
            if (painted) {
                val glow = heads[slot]?.takeIf { it.fort===fort }?.let {
                    exp(-12f*(time-it.fired).coerceAtLeast(0f))
                } ?: 0f
                add(Actor(PAINTED_BASE+fort.type.ordinal,pos.x,pos.y,size=fort.paintedSize,hit=glow))
                continue
            }
            val head=heads[slot]?.takeIf { it.fort===fort } ?: Rotation(fort,-.46f,time).also {
                heads[slot]=it
            }
            if(fort.level!=head.level) {
                head.level=fort.level
                head.born=time
            }
            val since=time-head.fired
            val tracked=game.enemies.find { it.id==fort.focus }?.pos
            val target=when {
                tracked!=null -> atan2(tracked.x-pos.x,tracked.y-pos.y)
                since<1.6f -> head.target
                else -> -.32f+sin(time*.88f+slot)*.44f
            }
            val diff=target-head.yaw
            val turnRate=if(since<.09f) 48f else 17f
            head.yaw+=atan2(sin(diff),cos(diff))*(1-exp(-turnRate*(time-head.last)))
            head.last=time
            val build=((time-head.born)/.36f).coerceIn(0f,1f)
            // Leave room between the temple's rows for the permanent damage badges.
            val baseSize = if (game.field == Field.TEMPLE && fort.terrain.power > 1f) .88f else .96f
            val s=(baseSize+fort.rank*.025f)*(1f-.62f*(1-build).pow(3)+.09f*sin(build*PI.toFloat()))
            add(Actor(bodyId(fort.type,fort.level),pos.x,pos.y,size=s))
            fort.branch?.let { add(Actor(crestId(it,fort.skills[it]),pos.x,pos.y,size=s)) }
            val kick=if(fort.type==Tower.SLINGER) 6f else 12f
            add(Actor(HEAD+fort.type.ordinal,pos.x,pos.y,size=s,angle=head.yaw,recoil=exp(-kick*since)))
        }
        for(enemy in game.enemies) {
            val road=enemy.road
            val index=enemy.distance.toInt()
            val prev=road[(index-32).coerceIn(road.indices)]
            val next=road[(index+32).coerceIn(road.indices)]
            val yaw=atan2(next.x-prev.x,next.y-prev.y)
            val s=enemy.kind.modelScale
            val step=enemy.distance/(s*6.6f)
            val ice=when {
                game.activeOrder==Order.FREEZE -> .73f
                enemy.chill>0 -> .42f
                else -> 0f
            }
            val recent=shots.lastOrNull { it.target===enemy }
            val flash=if(recent==null) 0f else (.6f-4*recent.time).coerceAtLeast(0f)
            add(Actor(INVADER+enemy.kind.ordinal,enemy.pos.x,enemy.pos.y,
                abs(sin(step))*4*s,s,yaw,step,ice=ice,hit=flash))
        }
        for(shot in shots) {
            val stone=shot.type==Tower.SLINGER
            if(!stone && shot.type!=Tower.ARCHER && shot.type!=Tower.CROSSBOW) continue
            val t=shot.time/.165f
            if(t>1) continue
            val start=shot.ground
            val dx=shot.target.pos.x-start.x
            val dz=shot.target.pos.y-start.y
            val apex=if(stone) 92f else 25f
            val release=if(stone) 186f else 143f
            val fall=release-45f*shot.target.kind.modelScale
            val height=release-fall*t+apex*4*t*(1-t)
            val lateral=if(painted) shot.origin.x-shot.ground.x else 0f
            val tilt=atan2(apex*4*(1-2*t)-fall,hypot(dx,dz))
            add(Actor(if(stone) STONE_BALL else ARROW,start.x+dx*t,start.y+dz*t,
                height,angle=if(stone) t*TAU else atan2(dx-lateral,dz),step=tilt))
        }
    }
}

internal val Mob.modelScale get() = when(this) {
    Mob.GOBLIN -> 1.03f
    Mob.FOX -> .96f
    Mob.ORC -> 1.24f
    Mob.GOLEM -> 1.64f
    Mob.BEETLE -> 1.09f
    Mob.WOLF -> 1.04f
    Mob.SHAMAN -> 1.12f
    Mob.TITAN -> 1.38f
}
