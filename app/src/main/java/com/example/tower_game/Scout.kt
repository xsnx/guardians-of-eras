package com.example.tower_game

fun GameView.drawScout() = with(art) {
    val wave = previewWave
    val current = wave == game.wave
    val group = if (current) game.arrivals else game.field.invasion(wave, game.difficulty)
    val condition = game.field.conditionAt(wave)
    val canChoose = current && game.phase == Phase.READY
    val lanes = game.field.roads.size
    val extra = if (game.field == Field.STORMGATE) 23f else 0f
    val shortcuts = if (game.wave <= LAST_WAVE-10) 50f else 0f
    val height = 584f + (lanes-2).coerceAtLeast(0)*65 + extra + shortcuts
    val y = (h-height)/2
    box(15f,y,370f,height,19f,0xff264755.toInt(),INK,BRONZE,2f)
    box(19f,y+4,362f,height-8,17f,0,edge=GOLD)
    button(32f,y+16,42f,40f,"‹",size=26f,enabled=!current)
    button(326f,y+16,42f,40f,"›",size=26f,enabled=wave < LAST_WAVE)
    if (!current) hit(23f,y+9,60f,54f) { previewWave-- }
    if (wave < LAST_WAVE) hit(317f,y+9,60f,54f) { previewWave++ }
    val label = if (current) tr(R.string.scout_label) else tr(R.string.forecast)
    text(tr(R.string.scout_summary, label, game.difficulty.title, group.size),200f,y+21,12f,MUTED,maxW=236f)
    text(tr(R.string.scout_wave, wave, LAST_WAVE),200f,y+44,21f,GOLD,title=true)

    if (shortcuts > 0) {
        for (target in 10..LAST_WAVE step 10) {
            val x = 32f + (target/10 - 1)*68f
            button(x,y+69,64f,37f,target.toString(),target == wave,16f,target >= game.wave)
            if (target >= game.wave) hit(x-2,y+65,68f,47f) { previewWave = target }
        }
    }

    val panel = y + shortcuts + 70f
    box(32f,panel,336f,88f+extra,11f,INK,NAVY,SLATE)
    val selectedMob = scoutMob
    if (selectedMob != null) {
        val health = waveSpec(wave).health(selectedMob, game.difficulty)
        val reward = waveSpec(wave).bounty(selectedMob)
        text(selectedMob.title,200f,panel+13,16f,GOLD)
        text(tr(R.string.mob_stats, health, selectedMob.loss, reward),200f,panel+34,13f,CREAM,maxW=322f)
        text(selectedMob.effect,200f,panel+54,13f,CREAM,maxW=322f)
        text(selectedMob.tip,200f,panel+73,13f,MINT,maxW=322f)
        hit(32f,panel,336f,88f) { scoutMob = null }
    } else {
        val title = if (game.field.bossesAt(wave) == 1) tr(R.string.with_golem,condition.title) else condition.title
        text(title,200f,panel+19,17f,GOLD,maxW=320f)
        text(condition.effect,200f,panel+45,14f,CREAM,maxW=320f)
        text(condition.tip,200f,panel+68,13f,MINT,light=true,maxW=320f)
    }
    if (extra > 0) {
        val pace = if (game.field.rapidAssault(wave)) tr(R.string.rapid)
            else tr(R.string.rapid_later)
        text(pace,200f,panel+95,13f,GOLD,maxW=320f)
    }

    val enemies = Mob.entries.filter { mob -> group.any { it.mob == mob } }
    val step = minOf(63f, 260f / enemies.size)
    for (lane in game.field.roads.indices) {
        val cy = panel + extra + if (lanes == 1) 160 else 128+lane*65
        box(32f,cy-28,336f,56f,10f,NAVY,INK,SLATE)
        val side = when {
            game.field.fromTop(lane) -> tr(R.string.top_lane)
            game.field.fromLeft(lane) -> tr(R.string.left_lane)
            else -> tr(R.string.right_lane)
        }
        text(side,68f,cy,14f,CREAM,maxW=60f)
        for ((i, mob) in enemies.withIndex()) {
            val count = group.count { it.lane == lane && it.mob == mob }
            val x = 234f + (i-(enemies.size-1)*.5f)*step
            if (count == 0) {
                text("–",x,cy,13f,SLATE)
                continue
            }
            val active = mob == selectedMob
            if (active) box(x-step/2+1,cy-26,step-2,52f,8f,SLATE,INK,GOLD)
            mobPortrait(mob,x,cy-7,minOf(39f,step+1))
            text(count.toString(),x,cy+17,14f,if (active || mob.firstWave == wave) GOLD else CREAM)
            hit(x-step/2,cy-28,step,56f) { scoutMob = if (active) null else mob }
        }
    }
    val hint = if (selectedMob == null) tr(R.string.tap_enemy)
        else tr(R.string.wave_conditions)
    text(hint,200f,y+height-276,13f,GOLD,maxW=330f)
    if (selectedMob != null) hit(42f,y+height-290,316f,30f) { scoutMob = null }
    val caption = when {
        !current -> tr(R.string.goal_later)
        canChoose -> tr(R.string.choose_goal)
        game.failed -> tr(R.string.goal_failed)
        game.objective == null -> tr(R.string.no_goal)
        else -> tr(R.string.goal_in_progress)
    }
    val bottom = y+height
    text(caption,200f,bottom-250,14f,if (game.failed && current) GOLD else CREAM,maxW=330f)
    for (goal in Objective.entries) {
        val row = bottom-231+goal.ordinal*55
        val selected = current && game.objective == goal
        val accent = if (selected) GOLD else SLATE
        box(32f,row,336f,49f,9f,if (selected) 0xff37594d.toInt() else NAVY,INK,accent,if (selected) 2f else 1f)
        oval(51f,row+24,8f,8f,if (selected) GOLD else MUTED,1.5f)
        if (selected) oval(51f,row+24,4.5f,4.5f,GOLD)
        text(goal.title,140f,row+14,14f,if (selected) GOLD else CREAM,maxW=151f)
        text(goal.reward,301f,row+14,13f,MINT,maxW=118f)
        text(goal.requirement,211f,row+34,12f,MUTED,light=true,maxW=284f)
        if (canChoose) hit(32f,row,336f,51f) { game.selectObjective(goal) }
    }
    button(48f,bottom-58,304f,39f,if (current) tr(R.string.return_game) else tr(R.string.current_wave),true)
    hit(43f,bottom-64,314f,54f) {
        if (current) menu = Menu.NONE else previewWave = game.wave
    }
}
