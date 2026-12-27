package com.example.tower_game

private val numbers = listOf("I", "II", "III", "IV")

fun GameView.drawHeader() = with(art) {
    box(0f,0f,400f,top,0f,0xff213d50.toInt(),INK)
    c.save()
    c.clipRect(0f,0f,400f,top)
    halo(194f,79f,145f,0x6569e0,.29f)
    c.restore()
    box(16f,13f,62f,29f,14f,INK)
    sprite(11,26f,27f,31f)
    text("${game.lives}",57f,27f,18f)
    box(93f,13f,80f,29f,14f,INK)
    sprite(10,102f,27f,32f)
    text("${game.coins}",143f,27f,18f,GOLD,maxW=46f)
    sprite(9,197f,26f,27f)
    text(tr(R.string.wave_counter, game.wave, LAST_WAVE),255f,27f,14f,maxW=85f)
    hit(182f,0f,117f,50f) { menu = Menu.SCOUT }
    button(307f,8f,37f,36f,"×$speed",size=15f)
    hit(299f,0f,50f,50f) { speed = if (speed == 1) 2 else 1 }
    button(353f,8f,37f,36f,"")
    for (x in listOf(365f,374f)) box(x,19f,5f,15f,1f,CREAM)
    hit(349f,0f,51f,50f) { menu = Menu.PAUSE }
    val era="${numbers[game.era]}  ·  ${eraName(game.era)}"
    val bosses=game.field.bossesAt(game.wave)
    if(game.condition==Condition.CLEAR && bosses==0) {
        line(20f,66f,80f,66f,BRONZE)
        line(320f,66f,380f,66f,BRONZE)
        for (x in listOf(81f,319f)) diamond(x,66f,6f,GOLD)
        text(era,200f,65f,19f,GOLD,title=true,maxW=218f)
        hit(0f,50f,400f,34f) { menu = Menu.HELP }
    } else {
        val label=when {
            bosses!=1 -> game.condition.title
            game.condition==Condition.CLEAR -> tr(R.string.golem)
            else -> tr(R.string.with_golem, game.condition.title)
        }
        text(era,104f,65f,17f,GOLD,title=true,maxW=188f)
        box(207f,51f,181f,28f,13f,NAVY,INK,BRONZE)
        text(label,297.5f,65f,14f,CREAM,maxW=170f)
        hit(0f,50f,203f,34f) { menu = Menu.HELP }
        hit(203f,50f,197f,34f) { menu = Menu.SCOUT }
    }
    if (game.hasBonuses) drawBonusBar()
    line(0f,top-2,400f,top-2,BRONZE,4f)
    line(0f,top-3,400f,top-3,GOLD,1f)
}

fun GameView.drawDock() = with(art) {
    val y = dock
    box(0f,y,400f,222f,0f,0xff203947.toInt(),INK)
    line(0f,y,400f,y,BRONZE,5f)
    line(0f,y-1,400f,y-1,GOLD,1.5f)
    val fort = game.forts.getOrNull(selected)
    val terrain = game.field.terrain(selected)
    val plan = blueprint
    val newcomer = if (game.wave > 4 && game.phase == Phase.READY) {
        game.arrivals.firstOrNull { it.mob.firstWave == game.wave }?.mob
    } else null
    val info = when {
        hint.isNotEmpty() -> hint
        fort != null -> tr(R.string.tower_level, fort.type.title, fort.level) + " " +
            (if (fort.type.era < game.era) tr(R.string.available, fort.type.successor!!.title) else attackText(fort,game.condition))
        plan != null -> tr(R.string.tap_plus, plan.title, plan.effect)
        selected >= 0 -> if (terrain == Terrain.PLAIN) tr(R.string.choose_tower)
            else tr(R.string.terrain_select, terrain.label)
        game.failed -> tr(R.string.failed_hint)
        game.objective != null -> "${game.objective!!.requirement}  ·  ${game.objective!!.reward}"
        game.wave == 1 && game.phase == Phase.READY && game.field == Field.STORMGATE ->
            tr(R.string.gate_hint)
        game.wave == 1 && game.phase == Phase.READY && game.field == Field.TEMPLE ->
            tr(R.string.temple_hint)
        game.wave == 1 && game.phase == Phase.READY -> tr(R.string.first_hint)
        game.wave in 5..FUTURE_WAVE && game.wave % 4 == 1 && game.phase == Phase.READY ->
            tr(R.string.new_age)
        newcomer != null -> "${newcomer.title}  ·  ${newcomer.tip}"
        game.condition != Condition.CLEAR -> game.condition.effect
        game.phase == Phase.FIGHT -> if (game.order == null) tr(R.string.order_hint) else tr(R.string.defend)
        game.field.bossesAt(game.wave) > 0 -> tr(R.string.boss_warning)
        else -> tr(R.string.scout_hint)
    }
    text(info,200f,y+20,14f,if (hint.isEmpty()) CREAM else GOLD,light=true,maxW=371f)
    if (fort == null) {
        for ((i,tower) in Tower.quickBar[game.era].withIndex()) {
            val x=10f+i*128
            val active=plan==tower
            val accent=tower.role.color
            box(x,y+39,122f,111f,11f,INK)
            box(x,y+36,122f,111f,11f,if(active) 0xff37566e.toInt() else SLATE,
                if(active) 0xff193857.toInt() else NAVY,if(active) GOLD else SLATE,if(active) 2.5f else 1.4f)
            halo(x+49,y+80,48f,accent,if(active) .70f else .31f)
            text(tower.role.title,x+61,y+50,12f,accent,maxW=110f)
            sprite(tower.sprite,x+40,y+91,64f,64f)
            sprite(10,x+92,y+79,19f)
            text(tower.cost.toString(),x+92,y+102,16f,if(tower.cost<=game.coins) GOLD else 0xffffb59c.toInt())
            text(tower.title,x+61,y+132,14f,CREAM,maxW=110f)
            hit(x-2,y+35,126f,117f) { choose(tower) }
        }
    } else {
        box(12f,y+38,376f,111f,11f,NAVY,INK,SLATE)
        sprite(fort.type.sprite,58f,y+67,62f)
        if (fort.type == Tower.PULSE && fort.skills.area == 0 && fort.skills.pierce == 0) {
            text(tr(R.string.area_target),226f,y+57,15f,GOLD,maxW=228f)
        } else {
            button(103f,y+42,235f,31f,tr(R.string.target, fort.priority.title),size=14f)
            hit(100f,y+36,243f,45f) {
                fort.priority = Priority.entries[(fort.priority.ordinal + 1) % Priority.entries.size]
                message("")
            }
        }
        val boost = if (terrain.power > 1f) " (${terrain.badge})" else ""
        text(tr(R.string.boosted_stats, game.damage(fort), boost, game.range(fort)),229f,y+86,13f,MUTED,maxW=249f)
        val ready=fort.type.era<game.era
        button(19f,y+98,121f,40f,tr(R.string.skills_count, fort.rank, MAX_UPGRADES),!ready && !fort.maxed,14f)
        button(147f,y+98,99f,40f,if(ready) tr(R.string.ages_ready) else tr(R.string.ages),ready,14f)
        button(253f,y+98,128f,40f,tr(R.string.sell_for, fort.refund),size=14f)
        hit(14f,y+94,130f,54f) { openTraining(false) }
        hit(144f,y+94,105f,54f) { openTraining(true) }
        hit(249f,y+94,136f,54f) { menu = Menu.SELL }
        text("×",369f,y+54,22f)
        hit(344f,y+35,48f,48f) { clearSelection() }
    }

    button(10f,y+161,122f,46f,tr(R.string.all_towers),size=15f)
    hit(5f,y+156,131f,62f) {
        if (fort != null) clearSelection()
        menu = Menu.CATALOG
    }
    if (game.phase == Phase.FIGHT) {
        box(141f,y+164,127f,42f,12f,INK,INK,SLATE)
        val part = 1f - game.remaining.toFloat()/game.count
        if (part > 0) box(142f,y+165,125f*part,40f,11f,0xff288a87.toInt(),0xff1c5766.toInt())
        text(tr(R.string.enemy_counter, game.remaining, game.count),204f,y+185,14f,maxW=125f)
        val order = game.activeOrder
        val label = when {
            order != null -> tr(R.string.order_time, order.title, kotlin.math.ceil(game.secondsLeft).toInt())
            game.order != null -> tr(R.string.order_spent)
            else -> tr(R.string.order)
        }
        button(276f,y+161,114f,46f,label,game.order == null,15f,game.order == null)
        if (game.order == null) hit(271f,y+156,126f,62f) { menu = Menu.ORDERS }
    } else {
        button(140f,y+161,94f,46f,tr(R.string.scout),size=14f)
        hit(136f,y+156,102f,62f) { menu = Menu.SCOUT }
        button(242f,y+161,148f,46f,tr(R.string.start_wave, game.wave),true,17f)
        hit(239f,y+156,157f,62f) {
            clearSelection()
            game.start()
            sounds.play(Sfx.MARCH)
        }
    }
}

fun GameView.drawMenu() = with(art) {
    c.drawColor(0xb807101e.toInt())
    if (menu == Menu.LANGUAGE) return@with drawLanguages()
    if (menu == Menu.BONUSES || (menu == Menu.NONE && game.phase == Phase.DISCOVER))
        return@with drawBonuses()
    if (menu == Menu.CATALOG) return@with drawCatalog()
    if (menu == Menu.UPGRADE) return@with drawUpgrade()
    if (menu == Menu.SCOUT) return@with drawScout()
    val panelHeight = if (menu == Menu.PAUSE) 432f else 362f
    val y = (h-panelHeight)/2
    box(23f,y+6,354f,panelHeight,22f,INK)
    box(23f,y,354f,panelHeight,22f,0xff264755.toInt(),INK,BRONZE,3f)
    box(27f,y+4,346f,panelHeight-8,19f,0,edge=GOLD)
    fun heading(label: String) {
        text(label,200f,y+40,24f,GOLD,title=true,maxW=312f)
        line(70f,y+66,330f,y+66,BRONZE)
        diamond(200f,y+66,7f,GOLD)
    }
    fun option(dy: Float, label: String, primary: Boolean = false, action: () -> Unit) {
        button(53f,y+dy,294f,45f,label,primary)
        hit(48f,y+dy-3,304f,52f,action)
    }
    when (menu) {
        Menu.HOME, Menu.LANGUAGE, Menu.MAPS, Menu.CATALOG, Menu.SCOUT, Menu.UPGRADE, Menu.GALLERY, Menu.BONUSES -> Unit
        Menu.PAUSE -> {
            drawLanguageButton()
            heading("${game.field.title} · ${game.difficulty.title}")
            option(78f,tr(R.string.resume),true) { menu = Menu.NONE }
            drawCampaignActions(y+132,294f)
            option(260f,tr(R.string.rules_ages)) { menu = Menu.HELP }
            button(53f,y+314,114f,45f,if(sounds.enabled) tr(R.string.sound_on) else tr(R.string.sound_off),size=14f)
            hit(48f,y+311,122f,52f) { toggleSound() }
            button(175f,y+314,172f,45f,if (painted) tr(R.string.use_models) else tr(R.string.use_art),size=14f)
            hit(171f,y+311,180f,52f) { toggleArt() }
            option(368f,tr(R.string.home)) { menu = Menu.HOME }
        }
        Menu.HELP -> {
            heading(tr(R.string.app_name))
            text(tr(R.string.rules_waves, LAST_WAVE),200f,y+87,15f,maxW=315f)
            text(tr(R.string.rules_age),200f,y+111,13f,MUTED,maxW=319f)
            text(tr(R.string.rules_skills),200f,y+130,13f,MUTED,maxW=319f)
            text(tr(R.string.rules_reset),200f,y+149,13f,MUTED,maxW=319f)
            for (i in 0..3) {
                val ay = y+177+i*25
                for ((j,type) in Tower.byEra.getValue(i).withIndex()) {
                    sprite(type.sprite,65f+j*23,ay,23f)
                }
                text("${1+i*4}–${if (i == 3) LAST_WAVE else 4+i*4}",153f,ay,13f,GOLD)
                text(eraName(i),257f,ay,14f,if (i == game.era) MINT else CREAM,maxW=152f)
            }
            text(tr(R.string.rules_bonus),200f,y+278,13f,GOLD,maxW=319f)
            option(295f,tr(R.string.back),true) { back() }
        }
        Menu.SELL -> {
            heading(tr(R.string.sell_confirm))
            val fort = game.forts[selected]!!
            sprite(fort.type.sprite,200f,y+126,93f)
            text(tr(R.string.refund, coinsLabel(fort.refund)),200f,y+197,16f)
            option(226f,tr(R.string.sell),true) {
                game.sell(selected)
                clearSelection()
                menu = Menu.NONE
                sounds.play(Sfx.BUILD)
            }
            option(286f,tr(R.string.cancel)) { menu = Menu.NONE }
        }
        Menu.RESTART, Menu.OVERWRITE, Menu.LOAD -> {
            val slot = manualSave(targetMap, targetMode)
            val current = campaign(targetMap, targetMode)
            val restart = menu == Menu.RESTART
            val loading = menu == Menu.LOAD
            heading(when {
                restart -> tr(R.string.restart_confirm)
                loading -> tr(R.string.load_confirm)
                else -> tr(R.string.overwrite_confirm)
            })
            text("${targetMap.title}  ·  ${targetMode.title}",200f,y+95,19f,GOLD,maxW=310f)
            if (restart) {
                text(tr(R.string.restart_intro),200f,y+132,16f,maxW=310f)
                val info = if (slot != null) tr(R.string.restart_keep, slot.wave)
                    else tr(R.string.restart_lose)
                text(info,200f,y+160,14f,if (slot != null) MINT else GOLD,maxW=310f)
                text(tr(R.string.restart_other),200f,y+184,14f,MUTED,maxW=310f)
                option(222f,tr(R.string.restart)) { play(targetMap,restart=true,mode=targetMode) }
            } else if (slot != null) {
                val phase = if (slot.fighting) tr(R.string.mid_wave) else tr(R.string.between_waves)
                text(tr(R.string.slot_info, slot.wave, phase),200f,y+125,15f,MINT,maxW=310f)
                text(tr(R.string.save_stats, coinsLabel(slot.coins), slot.lives, MAX_LIVES),200f,y+149,14f,CREAM)
                val info = when {
                    !loading -> tr(R.string.overwrite_wave, game.wave)
                    current == null || current.ended -> tr(R.string.resume_save)
                    else -> tr(R.string.replace_progress, current.wave)
                }
                text(info,200f,y+187,14f,GOLD,maxW=310f)
                option(222f,if (loading) tr(R.string.load) else tr(R.string.overwrite)) {
                    if (loading) loadManually() else saveManually()
                }
            }
            option(282f,tr(R.string.cancel),true) { back() }
        }
        Menu.ORDERS -> {
            heading(tr(R.string.battle_order))
            text(tr(R.string.order_once),200f,y+85,14f,MUTED)
            for (choice in Order.entries) {
                val cy = y+106+choice.ordinal*59
                button(43f,cy,314f,50f,"")
                text(choice.title,200f,cy+14,16f,GOLD)
                text(choice.effect,200f,cy+34,13f,CREAM,maxW=300f)
                hit(43f,cy,314f,54f) {
                    if (game.command(choice)) sounds.play(Sfx.MARCH)
                    menu = Menu.NONE
                }
            }
            option(291f,tr(R.string.later)) { menu = Menu.NONE }
        }
        Menu.NONE -> {
            val won = game.phase == Phase.WON
            heading(if (won) tr(R.string.victory) else tr(R.string.defeat))
            text("${game.field.title}  ·  ${game.difficulty.title}",200f,y+87,15f,GOLD,maxW=310f)
            if (won) sprite(9,200f,y+154,101f) else mobPortrait(Mob.GOLEM,200f,y+154,101f)
            text(if (won) tr(R.string.won_waves, LAST_WAVE) else tr(R.string.lost_wave, game.wave),200f,y+220,18f,maxW=313f)
            text(if (won) tr(R.string.castle_health, game.lives, MAX_LIVES) else tr(R.string.lost_hint),200f,y+245,15f,MUTED,maxW=313f)
            if (won) text(rewardLabel(game),200f,y+265,12f,MINT,maxW=300f)
            button(44f,y+285,152f,46f,tr(R.string.home))
            hit(44f,y+285,152f,50f) { menu = Menu.HOME }
            button(204f,y+285,152f,46f,tr(R.string.maps),true)
            hit(204f,y+285,152f,50f) { menu = Menu.MAPS }
        }
    }
}
