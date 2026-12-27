package com.example.tower_game

import androidx.core.graphics.withTranslation
import kotlin.math.roundToInt

internal fun GameLabels.seconds(value: Float): String {
    val rounded = ((value * 100).roundToInt()/100f).toString()
    return when (strings.configuration.locales[0].language) {
        "de", "es", "fr", "ru" -> rounded.replace('.', ',')
        else -> rounded
    }
}

internal fun GameLabels.attackText(fort: Fort, condition: Condition): String = with(fort) {
    when (type) {
        Tower.ARCHER -> tr(R.string.arrow_targets, pierce+1)
        Tower.CROSSBOW -> tr(R.string.ballista_targets, pierce+1)
        Tower.RAIL -> tr(R.string.rail_targets, pierce+1)
        Tower.LASER -> tr(R.string.beam_targets, pierce+1)
        Tower.TESLA -> tr(R.string.chain_targets, if(condition==Condition.RAIN) 4 else 3, slow)
        Tower.GRAVITY -> tr(R.string.push_slow, slow)
        Tower.SNARE -> tr(R.string.net_slow, slow)
        Tower.FROST -> tr(R.string.blizzard_slow, slow)
        else -> type.effect
    }
}

internal fun GameLabels.effectText(fort: Fort, path: Branch? = fort.branch, condition: Condition = Condition.CLEAR) = with(fort) {
    when (path) {
        Branch.AREA -> tr(R.string.blast_effect, blastPercent, blast.toInt())
        Branch.SLOW -> tr(R.string.slow_effect, slow, seconds(slowDuration(condition)))
        Branch.PIERCE -> tr(R.string.pierce_effect, 18*skills.pierce, skills.pierce)
        null -> type.effect
    }
}

fun GameView.drawUpgrade() = with(art) {
    val fort = game.forts.getOrNull(selected) ?: return@with
    val y = h/2 - 348f
    box(9f,y,382f,696f,18f,0xff264755.toInt(),INK,BRONZE,2f)
    box(13f,y+4,374f,688f,15f,0,edge=0x70ffda94)
    halo(58f,y+40,40f,fort.type.role.color,.45f)
    sprite(fort.type.sprite,58f,y+40,62f)
    text(fort.type.title,165f,y+29,20f,GOLD,title=true,maxW=144f)
    text(tr(R.string.level, fort.level),165f,y+53,14f,CREAM)
    sprite(10,260f,y+39,21f)
    text(game.coins.toString(),303f,y+39,16f,GOLD,maxW=56f)
    text("×",363f,y+36,27f)
    hit(336f,y+5,53f,60f) { reassignment=null; back() }
    button(24f,y+78,172f,42f,tr(R.string.skill_tree),!showEvolution,15f)
    button(204f,y+78,172f,42f,tr(R.string.change_age),showEvolution,15f)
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
        draft != null -> tr(R.string.assign, draft.total, fort.rank)
        fort.skills.total < fort.rank -> tr(R.string.assign_previous)
        fort.maxed -> tr(R.string.skills_maxed, MAX_UPGRADES)
        else -> tr(R.string.choose_path, fort.rank, MAX_UPGRADES)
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
            Branch.AREA -> tr(R.string.area_short)
            Branch.SLOW -> tr(R.string.slow)
            Branch.PIERCE -> tr(R.string.pierce)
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
    val heading = if(path==Branch.PIERCE) tr(R.string.armor_pierce) else path.title
    val detail = when {
        step==0 -> tr(R.string.not_learned)
        else -> effectText(preview,path,game.condition)
    }
    val note = when {
        path == Branch.AREA -> tr(R.string.area_tip)
        path == Branch.SLOW -> tr(R.string.slow_tip)
        step == 0 -> tr(R.string.pierce_tip)
        fort.type.pierce > 0 -> tr(R.string.bypass_bonus, step*5)
        else -> tr(R.string.armor_bonus, preview.armorPenetration, step*5)
    }
    box(27f,y+449,346f,112f,10f,INK,NAVY,SLATE)
    val progress = if (fort.maxed || draft!=null) "$step/$MAX_UPGRADES" else "${fort.skills[path]} → $step"
    text("$heading  ·  $progress",200f,y+467,16f,path.color,maxW=326f)
    text(detail,200f,y+491,14f,CREAM,maxW=333f)
    text(note,200f,y+512,13f,MUTED,maxW=330f)
    val stats = if (draft!=null && draft.total<fort.rank) tr(R.string.tap_rank)
        else if (preview===fort) tr(R.string.damage_range, game.damage(fort), game.range(fort))
        else tr(R.string.compare_stats, game.damage(fort), game.damage(preview), game.range(fort), game.range(preview))
    text(stats,200f,y+541,14f,GOLD,maxW=332f)

    if (draft!=null) {
        val complete = draft.total==fort.rank
        val changed = draft!=fort.skills
        val action = when {
            !complete -> tr(R.string.unspent, fort.rank-draft.total)
            !changed -> tr(R.string.unchanged)
            else -> tr(R.string.save_skills)
        }
        button(27f,y+574,346f,46f,action,true,16f,complete && changed)
        if(complete && changed) hit(23f,y+568,354f,57f) {
            if(game.redistribute(selected,draft)) finishTraining(tr(R.string.reassigned))
        }
        button(27f,y+635,168f,40f,tr(R.string.reset),size=14f)
        button(205f,y+635,168f,40f,tr(R.string.cancel),size=14f)
        hit(23f,y+630,176f,54f) { reassignment=Skills() }
        hit(201f,y+630,176f,54f) { reassignment=null }
        return@with
    }
    val afford=fort.upgradeCost<=game.coins
    val label=when {
        fort.maxed -> tr(R.string.fight)
        !afford -> tr(R.string.shortfall, fort.upgradeCost, fort.upgradeCost-game.coins)
        else -> tr(R.string.learn_for, fort.upgradeCost)
    }
    button(27f,y+574,346f,46f,label,true,17f,afford)
    if (afford) hit(23f,y+568,354f,57f) {
        if(fort.maxed) back()
        else if(game.upgrade(selected,path)) {
            finishTraining("${fort.type.title}  ·  ${path.title} ${fort.skills[path]}/$MAX_UPGRADES")
        }
    }
    if(fort.rank>0 && game.phase==Phase.READY) {
        button(27f,y+635,346f,40f,tr(R.string.reassign),size=14f)
        hit(23f,y+630,354f,54f) { reassignment=Skills() }
    } else {
        text(if(fort.rank==0) tr(R.string.combine) else tr(R.string.change_between),
            200f,y+653,14f,MUTED,maxW=344f)
    }
}

private fun GameView.drawEvolution(fort: Fort, y: Float) = with(art) {
    val option=evolutionChoice
    val current=fort.type
    val canAdvance=current.canBecome(option)
    val unlocked=option.era<=game.era
    text(tr(R.string.tower_path, current.role.title),200f,y+146,16f,current.role.color,maxW=330f)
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
        text(eraName(model.era),205f,cy+13,12f,accent,maxW=137f)
        if(here || past) {
            text(if(here) tr(R.string.current) else tr(R.string.wave, model.unlockWave),323f,cy,13f,accent,maxW=88f)
        } else {
            sprite(10,301f,cy-10,17f)
            text(fort.evolutionCost(model).toString(),337f,cy-10,15f,GOLD,maxW=46f)
            text(if(locked) tr(R.string.wave, model.unlockWave) else tr(R.string.unlocked),323f,cy+14,12f,accent,maxW=91f)
        }
        if(!past) hit(26f,cy-37,351f,74f) { evolutionChoice=model }
    }
    val preview = if(canAdvance) fort.evolved(option) else fort
    val cost = if(canAdvance) fort.evolutionCost(option) else 0
    box(27f,y+478,346f,98f,11f,INK,NAVY,SLATE)
    text(attackText(preview,game.condition),200f,y+498,14f,option.role.color,maxW=330f)
    fun compare(from: Any, to: Any) = if(canAdvance) "$from → $to" else from.toString()
    text(tr(R.string.damage_range, compare(game.damage(fort),game.damage(preview)), compare(game.range(fort),game.range(preview))),
        200f,y+527,14f,CREAM,maxW=328f)
    text(tr(R.string.shot_interval, compare(seconds(fort.delay),seconds(preview.delay))),200f,y+553,13f,MUTED)
    val label=when {
        !canAdvance -> if(current.successor==null) tr(R.string.go_skills) else tr(R.string.current_tower)
        !unlocked -> tr(R.string.unlock_wave, option.unlockWave)
        cost>game.coins -> tr(R.string.need_coins, coinsLabel(cost-game.coins))
        else -> tr(R.string.evolve_for, current.title, option.title, cost)
    }
    val ready=canAdvance && unlocked && cost<=game.coins
    val last=current.successor==null
    button(27f,y+588,346f,49f,label,true,16f,ready || last)
    if(ready || last) hit(23f,y+580,354f,62f) {
        if(last) openTraining(false)
        else if(game.evolve(selected,option)) finishTraining(tr(R.string.evolved, current.title, option.title, fort.level))
    }
    if(last) text(tr(R.string.final_age),200f,y+663,14f,MINT)
    else {
        text(tr(R.string.cost_includes),200f,y+654,13f,MUTED,maxW=349f)
        text(tr(R.string.kept),200f,y+673,13f,MINT,maxW=349f)
    }
}
