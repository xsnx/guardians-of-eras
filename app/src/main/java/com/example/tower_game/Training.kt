package com.example.tower_game

import androidx.core.graphics.withTranslation
import kotlin.math.roundToInt

private fun seconds(value: Float) = ((value * 100).roundToInt()/100f).toString().replace('.',',')

internal fun Fort.attackText(condition: Condition): String = when(type) {
    Tower.ARCHER -> "Стрела пробивает до ${pierce+1} целей"
    Tower.CROSSBOW -> "До ${pierce+1} в ряд, +50% по оркам"
    Tower.RAIL -> "Сквозной разряд, до ${pierce+1} в ряд"
    Tower.LASER -> "Луч до ${pierce+1} целей, урон растёт при нагреве"
    Tower.TESLA -> "Цепь на ${if(condition==Condition.RAIN) 4 else 3} цели, скорость −$slow%"
    Tower.GRAVITY -> "Отбрасывает группу, скорость −$slow%"
    Tower.SNARE -> "Сеть снижает скорость группы на $slow%"
    Tower.FROST -> "Метель снижает скорость группы на $slow%"
    else -> type.effect
}

internal fun Fort.effectText(path: Branch? = branch, condition: Condition = Condition.CLEAR) = when(path) {
    Branch.AREA -> "Взрыв • $blastPercent% урона • радиус ${blast.toInt()}"
    Branch.SLOW -> "Скорость −$slow% на ${seconds(slowDuration(condition))} с"
    Branch.PIERCE -> "Урон +${18*skills.pierce}% • ещё ${skills.pierce} в ряд"
    null -> type.effect
}

fun GameView.drawUpgrade() = with(art) {
    val fort = game.forts.getOrNull(selected) ?: return@with
    val y = h/2 - 348f
    box(9f,y,382f,696f,18f,0xff264755.toInt(),INK,BRONZE,2f)
    box(13f,y+4,374f,688f,15f,0,edge=0x70ffda94)
    halo(58f,y+40,40f,fort.type.role.color,.45f)
    sprite(fort.type.sprite,58f,y+40,62f)
    text(fort.type.title,165f,y+29,20f,GOLD,title=true,maxW=144f)
    text("Уровень ${fort.level}",165f,y+53,14f,CREAM)
    sprite(10,260f,y+39,21f)
    text(game.coins.toString(),303f,y+39,16f,GOLD,maxW=56f)
    text("×",363f,y+36,27f)
    hit(336f,y+5,53f,60f) { reassignment=null; back() }
    button(24f,y+78,172f,42f,"Древо навыков",!showEvolution,15f)
    button(204f,y+78,172f,42f,"Смена эпохи",showEvolution,15f)
    if (showEvolution) {
        hit(20f,y+72,180f,55f) { openTraining(false) }
        drawEvolution(fort,y)
    } else {
        hit(200f,y+72,180f,55f) { openTraining(true) }
        drawSkills(fort,y)
    }
}

// Ink symbols stay legible on a narrow phone even when the colour is hard to distinguish.
private fun Art.emblem(path: Branch, x: Float, y: Float) {
    val ink = path.color
    c.withTranslation(x,y) {
        when (path) {
            Branch.AREA -> {
                oval(0f,0f,9f,9f,ink,1.8f)
                diamond(0f,0f,8f,ink)
                repeat(8) {
                    line(0f,-12f,0f,-16f,ink,2.1f)
                    c.rotate(45f)
                }
            }
            Branch.SLOW -> repeat(6) {
                line(0f,0f,0f,-15f,ink,2f)
                for (s in listOf(-1,1)) line(0f,-7f,s*4f,-11f,ink,1.8f)
                c.rotate(60f)
            }
            Branch.PIERCE -> {
                for (s in listOf(-1,1)) {
                    line(0f,-14f,s*11f,-10f,ink,2f)
                    line(s*11f,-10f,s*9f,5f,ink,2f)
                    line(s*9f,5f,0f,14f,ink,2f)
                }
                line(-14f,12f,15f,-14f,CREAM,2.6f)
                line(15f,-14f,13f,-6f,CREAM,2.6f)
                line(15f,-14f,7f,-13f,CREAM,2.6f)
            }
        }
    }
}

private fun GameView.drawSkills(fort: Fort, y: Float) = with(art) {
    val draft = reassignment
    val current = draft ?: fort.skills
    val path = upgradeChoice
    val caption = when {
        draft != null -> "Распределите навыки  ·  ${draft.total} из ${fort.rank}"
        fort.skills.total < fort.rank -> "Можно распределить прежние улучшения"
        fort.maxed -> "Все $MAX_UPGRADES улучшений изучены"
        else -> "Выберите ветку  ·  Улучшений ${fort.rank}/$MAX_UPGRADES"
    }
    text(caption,200f,y+144,15f,CREAM,maxW=344f)
    line(82f,y+167,318f,y+167,BRONZE,2f)
    diamond(200f,y+167,9f,GOLD)
    for (option in Branch.entries) {
        val x=82f+118*option.ordinal
        val rank=current[option]
        val active=path==option
        val ink=option.color
        line(x,y+167,x,y+181,if(active) GOLD else BRONZE,2f)
        box(x-55,y+180,110f,253f,10f,if(active) SLATE else NAVY,INK,
            if(active) ink else SLATE,if(active) 2f else 1f)
        halo(x,y+205,30f,ink,if(active) .46f else .24f)
        emblem(option,x,y+205)
        val title=when(option) {
            Branch.AREA -> "По группе"
            Branch.SLOW -> "Замедление"
            Branch.PIERCE -> "Пробитие"
        }
        text(title,x,y+233,14f,ink,maxW=103f)
        for (i in 1..MAX_UPGRADES) {
            val cy=y+263+(i-1)*32
            val learned=i<=rank
            val next=i==rank+1 && (if(draft==null) !fort.maxed else draft.total<fort.rank)
            if (i>1) line(x,cy-20,x,cy-9,if(learned) ink else SLATE,2.4f)
            if (next && active) {
                halo(x,cy,24f,ink,.65f)
                diamond(x,cy,21f,GOLD)
            }
            diamond(x,cy,18.5f,if(learned || next) ink else SLATE)
            if (!learned) diamond(x,cy,15f,INK)
            text(i.toString(),x,cy,12f,if(learned) INK else if(next) ink else MUTED)
        }
        text("$rank / $MAX_UPGRADES",x,y+417,14f,if(rank>0) ink else MUTED)
        hit(x-58,y+175,116f,265f) {
            upgradeChoice=option
            if (draft!=null && draft.total<fort.rank) reassignment=draft.add(option)
        }
    }
    val allocation = draft ?: if(fort.maxed) fort.skills else fort.nextSkills(path)
    val preview = if(draft==null && fort.maxed) fort else fort.preview(allocation)
    val step = allocation[path]
    val heading = if(path==Branch.PIERCE) "Пробитие брони" else path.title
    val detail = when {
        step==0 -> "Навык не изучен"
        else -> preview.effectText(path,game.condition)
    }
    val note = when {
        path == Branch.AREA -> "Второй удар по цели и врагам рядом"
        path == Branch.SLOW -> "Замедляет всех задетых врагов"
        step == 0 -> "Усиливает атаки по бронированным целям"
        fort.type.pierce > 0 -> "Панцирь пробит  ·  +${step*5}% по титанам и тяжёлым оркам"
        else -> "Панцирь −${preview.armorPenetration}%  ·  +${step*5}% по титанам и тяжёлым оркам"
    }
    box(27f,y+449,346f,112f,10f,INK,NAVY,SLATE)
    val progress = if (fort.maxed || draft!=null) "$step/$MAX_UPGRADES" else "${fort.skills[path]} → $step"
    text("$heading  ·  $progress",200f,y+467,16f,path.color)
    text(detail,200f,y+491,14f,CREAM,maxW=333f)
    text(note,200f,y+512,13f,MUTED,maxW=330f)
    val stats = if (draft!=null && draft.total<fort.rank) "Каждое нажатие на ветку добавляет один ранг"
        else if (preview===fort) "Урон ${game.damage(fort)}   ·   Радиус ${game.range(fort)}"
        else "Урон ${game.damage(fort)} → ${game.damage(preview)}   ·   Радиус ${game.range(fort)} → ${game.range(preview)}"
    text(stats,200f,y+541,14f,GOLD,maxW=332f)

    if (draft!=null) {
        val complete = draft.total==fort.rank
        val changed = draft!=fort.skills
        val action = when {
            !complete -> "Осталось распределить ${fort.rank-draft.total}"
            !changed -> "Навыки не изменились"
            else -> "Сохранить навыки"
        }
        button(27f,y+574,346f,46f,action,true,16f,complete && changed)
        if(complete && changed) hit(23f,y+568,354f,57f) {
            if(game.redistribute(selected,draft)) finishTraining("Навыки перераспределены")
        }
        button(27f,y+635,168f,40f,"Сначала",size=14f)
        button(205f,y+635,168f,40f,"Отмена",size=14f)
        hit(23f,y+630,176f,54f) { reassignment=Skills() }
        hit(201f,y+630,176f,54f) { reassignment=null }
        return@with
    }
    val afford=fort.upgradeCost<=game.coins
    val label=when {
        fort.maxed -> "К бою"
        !afford -> "Цена ${fort.upgradeCost}  ·  Не хватает ${fort.upgradeCost-game.coins} мон."
        else -> "Изучить за ${fort.upgradeCost} мон."
    }
    button(27f,y+574,346f,46f,label,true,17f,afford)
    if (afford) hit(23f,y+568,354f,57f) {
        if(fort.maxed) back()
        else if(game.upgrade(selected,path)) {
            finishTraining("${fort.type.title}  ·  ${path.title} ${fort.skills[path]}/$MAX_UPGRADES")
        }
    }
    if(fort.rank>0 && game.phase==Phase.READY) {
        button(27f,y+635,346f,40f,"Перераспределить бесплатно",size=14f)
        hit(23f,y+630,354f,54f) { reassignment=Skills() }
    } else {
        text(if(fort.rank==0) "Можно сочетать все три ветки" else "Сменить навыки можно между волнами",
            200f,y+653,14f,MUTED,maxW=344f)
    }
}

private fun GameView.drawEvolution(fort: Fort, y: Float) = with(art) {
    val option=evolutionChoice
    val current=fort.type
    val canAdvance=current.canBecome(option)
    val unlocked=option.era<=game.era
    text("Путь башни  ·  ${current.role.title}",200f,y+146,16f,current.role.color)
    line(43f,y+200,43f,y+428,BRONZE,2f)
    for (model in current.lineage) {
        val cy=y+201+model.era*76
        val active=model==option
        val here=model==current
        val past=model.era<current.era
        val locked=model.era>game.era
        val accent=when {
            here -> MINT
            locked || past -> MUTED
            else -> GOLD
        }
        diamond(43f,cy,19f,if(active) GOLD else if(here) MINT else SLATE)
        text((model.era+1).toString(),43f,cy,12f,if(active || here) INK else CREAM)
        box(64f,cy-34,311f,68f,11f,if(active) SLATE else NAVY,INK,
            if(active) GOLD else if(here) MINT else SLATE,if(active) 2f else 1f)
        if(active) halo(102f,cy,35f,current.role.color,.44f)
        sprite(model.sprite,102f,cy,60f,alpha=if(locked || past) 160 else 255)
        text(model.title,205f,cy-11,16f,if(past) MUTED else CREAM,maxW=135f)
        text(eras[model.era],205f,cy+13,12f,accent,maxW=137f)
        if(here || past) {
            text(if(here) "Сейчас" else "Волна ${model.unlockWave}",323f,cy,13f,accent,maxW=88f)
        } else {
            sprite(10,301f,cy-10,17f)
            text(fort.evolutionCost(model).toString(),337f,cy-10,15f,GOLD,maxW=46f)
            text(if(locked) "Волна ${model.unlockWave}" else "Открыто",323f,cy+14,12f,accent,maxW=91f)
        }
        if(!past) hit(26f,cy-37,351f,74f) { evolutionChoice=model }
    }
    val preview = if(canAdvance) fort.evolved(option) else fort
    val cost = if(canAdvance) fort.evolutionCost(option) else 0
    box(27f,y+478,346f,98f,11f,INK,NAVY,SLATE)
    text(preview.attackText(game.condition),200f,y+498,14f,option.role.color,maxW=330f)
    fun compare(from: Any, to: Any) = if(canAdvance) "$from → $to" else from.toString()
    text("Урон ${compare(game.damage(fort),game.damage(preview))}   ·   Радиус ${compare(game.range(fort),game.range(preview))}",
        200f,y+527,14f,CREAM,maxW=328f)
    text("Интервал выстрелов  ${compare(seconds(fort.delay),seconds(preview.delay))} с",200f,y+553,13f,MUTED)
    val label=when {
        !canAdvance -> if(current.successor==null) "Перейти к навыкам" else "Текущая башня"
        !unlocked -> "Откроется на волне ${option.unlockWave}"
        cost>game.coins -> "Нужно ещё ${cost-game.coins} монет"
        else -> "${current.title} → ${option.title}  ·  $cost мон."
    }
    val ready=canAdvance && unlocked && cost<=game.coins
    val last=current.successor==null
    button(27f,y+588,346f,49f,label,true,16f,ready || last)
    if(ready || last) hit(23f,y+580,354f,62f) {
        if(last) openTraining(false)
        else if(game.evolve(selected,option)) finishTraining("${current.title} → ${option.title}  ·  Ур. ${fort.level}")
    }
    if(last) text("Башня достигла последней эпохи",200f,y+663,14f,MINT)
    else {
        text("Цена учитывает все прежние вложения",200f,y+654,13f,MUTED,maxW=349f)
        text("Навыки, место и приоритет цели сохранятся",200f,y+673,13f,MINT,maxW=349f)
    }
}
