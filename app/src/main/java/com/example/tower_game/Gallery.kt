package com.example.tower_game

import kotlin.math.*

internal class Gallery {
    private val heroes=Tower.catalog
    private val creatures=Mob.entries
    var illustrated=true
    var branch:Branch?=null
    val count=heroes.size+creatures.size
    var index=0
        private set
    val tower get()=heroes.getOrNull(index)
    val enemy get()=creatures.getOrNull(index-heroes.size)
    private var start=0f
    private var angle=-.5f
    private var at=0f
    private var grabbed=0f

    private fun yaw(t:Float) = angle+max(0f,t-at)*.38f
    fun grab(x:Float,time:Float) {
        start=x
        grabbed=yaw(time)
    }
    fun turn(x:Float,time:Float) {
        angle=grabbed+(x-start)*.017f
        at=time+2f
    }
    fun go(i:Int,time:Float) {
        index=(i+count)%count
        angle=-.61f
        at=time
    }
    fun models(t:Float):List<Actor> {
        val direction=yaw(t)
        val type=tower
        if(type!=null) {
            val kick=max(0f,sin(t*3)).pow(22)
            val level=if(branch==null) 1 else MAX_LEVEL
            return buildList {
                add(Actor(bodyId(type,level),0f,0f,angle=direction))
                branch?.let { add(Actor(crestId(it,MAX_UPGRADES),0f,0f,angle=direction)) }
                add(Actor(HEAD+type.ordinal,0f,0f,angle=direction+sin(t*1.7f)*.38f,recoil=kick))
            }
        }
        val mob=checkNotNull(enemy)
        val stride=t*when(mob) {
            Mob.FOX, Mob.WOLF -> 12f
            Mob.GOLEM, Mob.TITAN -> 4.7f
            else -> 8f
        }
        val size=when(mob) {
            Mob.TITAN -> 1.49f
            Mob.FOX, Mob.WOLF, Mob.SHAMAN -> 1.65f
            else -> 1.72f
        }
        return listOf(Actor(INVADER+mob.ordinal,0f,0f,abs(sin(stride))*size*4f,size,direction,stride))
    }
}

fun GameView.drawGallery() = with(art) {
    val type=gallery.tower
    val enemy=gallery.enemy
    val name=type?.title ?: checkNotNull(enemy).title
    val page=gallery.illustrated
    if (page) {
        galleryPaper(h)
        val y=h*.481f
        val size=minOf(h*.443f,349f)
        if(type!=null) sprite(type.sprite,200f,y,size) else mobPortrait(checkNotNull(enemy),200f,y,size)
        box(0f,122f,400f,64f,0f,0x00091b25,0x90091b25.toInt())
        box(0f,h-250,400f,92f,0f,0,0xcc081620.toInt())
        box(0f,h-158,400f,130f,0f,0xcc081620.toInt(),0)
    } else {
        box(0f,0f,400f,170f,0f,0x97101f32.toInt(),0)
        box(0f,h-270,400f,270f,0f,0,INK)
    }
    button(16f,16f,75f,40f,tr(R.string.back),size=14f)
    hit(10f,9f,87f,55f) { back() }
    button(129f,16f,142f,40f,if(page) tr(R.string.view_3d) else tr(R.string.view_art),size=14f)
    hit(121f,9f,158f,55f) { gallery.illustrated = !page }
    text("${gallery.index+1} / ${gallery.count}",347f,36f,15f,GOLD)
    text(name,200f,96f,33f,GOLD,title=true,maxW=364f)
    val desc=type?.effect ?: checkNotNull(enemy).effect
    text(desc,200f,135f,15f,CREAM,maxW=360f)
    if(page) {
        val info=if(type!=null) "${eraName(type.era)}  ·  ${type.role.title}" else tr(R.string.mob_reward, enemy!!.firstWave, enemy.reward)
        box(47f,150f,306f,30f,6f,0xf00c2029.toInt(),edge=BRONZE)
        text(info,200f,165f,14f,GOLD,maxW=284f)
        val tip=enemy?.tip ?: checkNotNull(type).lineage.joinToString(" → ") { it.title }
        text(tip,200f,h-166,14f,MINT,maxW=344f)
    } else if(type!=null) {
        text("${eraName(type.era)}  ·  ${type.role.title}",200f,166f,14f,type.role.color)
        text(if(gallery.branch==null) tr(R.string.base_rotate) else tr(R.string.all_upgrades),200f,h-213,13f,CREAM)
        for(i in 0..3) {
            val x=10f+i*96
            val path=Branch.entries.getOrNull(i-1)
            val color=path?.color ?: GOLD
            val active=path==gallery.branch
            box(x,h-192,92f,39f,10f,if(active) SLATE else NAVY,INK,if(active) color else SLATE,1.6f)
            text(path?.title ?: tr(R.string.base),x+46,h-173,12f,if(active) color else CREAM,maxW=86f)
            hit(x-1,h-197,94f,49f) { gallery.branch=path }
        }
    } else if (enemy != null) {
        text(tr(R.string.mob_reward, enemy.firstWave, enemy.reward),200f,165f,15f,GOLD)
        text(enemy.tip,200f,h-193,15f,MINT,maxW=361f)
        text(tr(R.string.drag_rotate),200f,h-164,13f,MUTED)
    }
    for (s in listOf(-1,1)) {
        val x=200+s*152f
        button(x-27,h-120,54f,62f,if(s<0) "‹" else "›",size=31f)
        hit(x-32,h-126,64f,76f) { gallery.go(gallery.index+s,skyTime) }
    }
    if(type!=null) {
        val path=if(page) null else gallery.branch
        if(path==null) {
            sprite(10,166f,h-106,24f)
            text("${type.cost}",207f,h-106,20f,GOLD)
            text(tr(R.string.unlock_wave, type.unlockWave),200f,h-73,15f)
        } else {
            val sample=Fort(type,0,MAX_LEVEL,branch=path)
            text(effectText(sample),200f,h-106,14f,path.color,maxW=232f)
            text(tr(R.string.damage_range, (sample.power*type.damage).roundToInt(), (type.radius*1.3f).roundToInt()),
                200f,h-73,14f)
        }
    } else {
        text(tr(R.string.castle_damage),200f,h-105,15f,MUTED)
        text("−${enemy?.loss}",200f,h-74,24f,GOLD)
    }
    for(i in 0 until gallery.count) diamond(200f+(i-(gallery.count-1)/2f)*15,h-28,
        if(i==gallery.index) 7f else 4f,if(i==gallery.index) GOLD else SLATE)
}
