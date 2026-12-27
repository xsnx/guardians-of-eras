package com.example.tower_game

import android.graphics.RectF

// Shared by the title screen and pause menu, always for the active campaign.
internal fun GameView.drawCampaignActions(y: Float, width: Float) = with(art) {
    val slot = manualSave()
    val w = (width-10f)/2
    val left = 195f-w
    val right = 205f
    fun action(x: Float, label: String, detail: String, enabled: Boolean, color: Int, click: () -> Unit) {
        button(x,y,w,58f,"",enabled=enabled)
        text(label,x+w/2,y+19,16f,color,maxW=w-24)
        text(detail,x+w/2,y+40,12f,if (enabled) CREAM else MUTED,maxW=w-20)
        if (enabled) hit(x,y,w,62f,click)
    }
    action(left,if (justSaved) tr(R.string.saved) else tr(R.string.save),
        tr(R.string.slot_short, game.wave, coinsLabel(game.coins)),true,if (justSaved) MINT else GOLD) { saveManually() }
    action(right,tr(R.string.load),if (slot == null) tr(R.string.no_save) else tr(R.string.slot_short, slot.wave, coinsLabel(slot.coins)),
        slot != null,if (slot == null) MUTED else GOLD) { menu = Menu.LOAD }
    button(left,y+69,w,49f,tr(R.string.maps),size=15f)
    hit(left,y+69,w,53f) { menu = Menu.MAPS }
    button(right,y+69,w,49f,tr(R.string.restart),size=15f)
    hit(right,y+69,w,53f) { menu = Menu.RESTART }
}

fun GameView.drawHome() = with(art) {
    if(painted) panorama(h)
    box(0f,0f,400f,h*.31f,0f,0x99051532.toInt(),0x00051532)
    box(0f,h-310,400f,310f,0f,0x00071022,0xf8071022.toInt())
    for(i in 0..44) {
        val t=skyTime+i*173f
        val u=(t*.068f)%1f
        val x=(i*173f+24f*kotlin.math.sin(t*.59f)+36f)%400f
        val y=h*(.92f-.68f*u)
        val glow=kotlin.math.sin(u*3.14159f)
        halo(x,y,10f,GOLD,.38f*glow)
        diamond(x,y,2.7f*glow,CREAM)
    }
    drawLanguageButton()
    val cy = if(painted) h*.126f else h*.138f
    fun titleRow(label: String, y: Float, size: Float) {
        text(label,200f,y+5,size,INK,title=true,maxW=352f)
        text(label,200f,y+3,size,0xff7a382d.toInt(),title=true,maxW=352f)
        text(label,200f,y+2,size,BRONZE,title=true,maxW=352f)
        text(label,200f,y-1,size,0xffffe095.toInt(),title=true,maxW=352f)
        c.save()
        c.clipRect(0f,y-size,400f,y-size*.07f)
        text(label,200f,y-1,size,0xfffff4cc.toInt(),title=true,maxW=352f)
        c.restore()
    }
    titleRow(tr(R.string.title_top),cy-21,56f)
    titleRow(tr(R.string.title_bottom),cy+30,48f)
    val crown=cy-62
    diamond(200f,crown,12f,BRONZE)
    diamond(200f,crown,9f,GOLD)
    diamond(200f,crown,5f,CREAM)
    for (side in listOf(-1,1)) {
        line(200f+side*13,crown,200f+side*68,crown,BRONZE)
        diamond(200f+side*21,crown,5f,GOLD)
    }

    val resume = campaign(game.field, game.difficulty) != null && !game.ended
    val slot = manualSave()
    val y = h - if (resume) 291 else if (slot != null) 222 else 168
    if (resume) {
        button(48f,y,304f,66f,"",true)
        text(tr(R.string.resume),200f,y+22,21f,0xff422416.toInt())
        text("${game.field.title}  ·  ${game.difficulty.title}  ·  ${game.wave}/$LAST_WAVE",200f,y+46,14f,0xff653616.toInt(),maxW=282f)
        hit(48f,y,304f,69f) { play(game.field, mode = game.difficulty) }
        drawCampaignActions(y+79,304f)
    } else {
        if (slot != null) {
            button(48f,y,304f,66f,"",true)
            text(tr(R.string.load_game),200f,y+22,21f,0xff422416.toInt())
            text("${game.field.title}  ·  ${game.difficulty.title}  ·  ${slot.wave}/$LAST_WAVE",200f,y+46,14f,0xff653616.toInt(),maxW=282f)
            hit(48f,y,304f,69f) { menu = Menu.LOAD }
        }
        val start = if (slot != null) y+79 else y
        val height = if (slot != null) 51f else 63f
        button(48f,start,304f,height,tr(R.string.maps),slot == null,if (slot != null) 18f else 21f)
        hit(48f,start,304f,height+3) { menu = Menu.MAPS }
    }
    val bottom = h - if (resume) 82f else if (slot != null) 80f else 93f
    button(48f,bottom,96f,48f,tr(R.string.gallery),size=15f)
    hit(48f,bottom,96f,51f) { menu = Menu.GALLERY }
    button(152f,bottom,96f,48f,tr(R.string.rules),size=15f)
    hit(152f,bottom,96f,51f) { menu = Menu.HELP }
    button(256f,bottom,96f,48f,if (sounds.enabled) tr(R.string.sound_on) else tr(R.string.sound_off),size=14f)
    hit(256f,bottom,96f,51f) { toggleSound() }
}

// One approach on the left, two on the right, independent of save ordinals.
private val mapOrder = listOf(Field.VALLEY,Field.FORK,Field.AUTUMN,Field.LAGOON,
    Field.ICE,Field.EMBER,Field.DUNES,Field.SAKURA,Field.AMETHYST,Field.MOON)

fun GameView.drawMaps() = with(art) {
    box(0f,0f,400f,h,0f,0xff203d50.toInt(),INK)
    halo(200f,10f,180f,0x7564cf,.27f)
    text(tr(R.string.maps),200f,34f,26f,GOLD,title=true)
    button(11f,12f,46f,41f,"")
    line(38f,24f,29f,33f,CREAM,3f)
    line(29f,33f,38f,42f,CREAM,3f)
    hit(0f,0f,64f,62f) { back() }
    val gap = 6f
    val tabWidth = (380f - gap * (Difficulty.entries.size - 1)) / Difficulty.entries.size
    for (mode in Difficulty.entries) {
        val x = 10f + mode.ordinal * (tabWidth + gap)
        val active = mode == chosenDifficulty
        val accent = when (mode) {
            Difficulty.EASY -> MINT
            Difficulty.NORMAL -> GOLD
            Difficulty.HARD -> 0xffff927c.toInt()
            Difficulty.NIGHTMARE -> 0xffda99ff.toInt()
        }
        box(x,59f,tabWidth,37f,11f,INK)
        box(x,56f,tabWidth,37f,11f,if (active) accent else SLATE,
            if (active) accent else NAVY,if (active) CREAM else BRONZE,1.4f)
        text(mode.title,x+tabWidth/2,74f,16f,if (active) INK else CREAM,maxW=tabWidth-10f)
        hit(x-gap/2,54f,tabWidth+gap,44f) { chosenDifficulty = mode }
    }
    val mode = chosenDifficulty
    val finale = troopCount(LAST_WAVE, mode) + chosen.bossesAt(LAST_WAVE)
    text(tr(R.string.difficulty_stats, mode.hpPercent, mode.gapPercent, finale),200f,109f,13f,MUTED,maxW=376f)
    fun progress(field: Field, x: Float, y: Float) {
        val saved = campaign(field)
        val label = when (saved?.phase) {
            null -> tr(R.string.map_new)
            Phase.WON -> tr(R.string.map_won)
            Phase.LOST -> tr(R.string.map_lost)
            else -> tr(R.string.wave_counter, saved.wave, LAST_WAVE)
        }
        text(label,x,y,13f,when (saved?.phase) {
            null -> CREAM
            Phase.LOST -> 0xffffb3a5.toInt()
            else -> MINT
        },maxW=94f)
    }
    val step = (h-374f)/5f
    val height = step-9f
    val spacing = minOf(height / 82f, 1f)
    for ((i,field) in mapOrder.withIndex()) {
        val x = 10f + (i%2)*196f
        val y = 123f + (i/2)*step
        val active = field == chosen
        box(x,y+3,184f,height,12f,INK)
        box(x,y,184f,height,12f,if (active) 0xff785735.toInt() else 0xff2a4656.toInt(),
            if (active) 0xff2a2221.toInt() else NAVY,if (active) GOLD else 0xff5d747d.toInt(),
            if (active) 2.4f else 1f)
        val thumbH = minOf(height-14,91f)
        val cy = y + height/2
        val rect = RectF(x+7,cy-thumbH/2,x+7+thumbH*.8f,cy+thumbH/2)
        box(rect.left-1,rect.top-1,rect.width()+2,rect.height()+2,2f,INK)
        landscape(field,rect)
        val tx = (rect.right+x+184)/2
        val parts = field.title.split(" ",limit=2)
        for ((j,word) in parts.withIndex()) {
            text(word,tx,cy-19*spacing+(j-(parts.size-1)*.5f)*16*spacing,if (height<72f) 13f else 15f,if (active) GOLD else CREAM,maxW=minOf(96f,x+178-rect.right))
        }
        val roads = if (field.dual) tr(R.string.two_roads) else tr(R.string.one_road)
        text(tr(R.string.map_sites, roads, field.pads.size),tx,cy+7*spacing,12f,MUTED,maxW=x+178-rect.right)
        progress(field,tx,cy+25*spacing)
        hit(x,y,184f,height+3) { chosen = field }
    }

    fun featured(field: Field, row: Float, detail: String, badge: String, tint: Int, edge: Int) {
        val active = chosen == field
        box(10f,row+3,380f,66f,12f,INK)
        box(10f,row,380f,66f,12f,if (active) 0xff875334.toInt() else tint,
            NAVY,if (active) GOLD else edge,if (active) 2.4f else 1.3f)
        landscape(field,RectF(18f,row+5,63f,row+61))
        text(field.title,163f,row+21,19f,GOLD,title=true,maxW=184f)
        text(detail,163f,row+46,12f,CREAM,maxW=184f)
        box(266f,row+9,111f,24f,10f,tint,edge=edge)
        text(badge,321f,row+21,12f,CREAM,maxW=103f)
        progress(field,321f,row+47)
        hit(10f,row,380f,69f) { chosen = field }
    }
    featured(Field.STORMGATE,h-251,tr(R.string.gate_details),tr(R.string.gate_badge),
        0xff763446.toInt(),0xffff9973.toInt())
    featured(Field.TEMPLE,h-177,tr(R.string.temple_details),"+20%  /  +30%",
        0xff15645e.toInt(),0xff62e8ce.toInt())

    val saved = campaign(chosen)
    val resume = saved != null && !saved.ended
    val coins = saved?.takeUnless { it.ended }?.coins ?: chosen.treasury
    text(tr(R.string.map_summary, chosen.title, coinsLabel(coins), LAST_WAVE),200f,h-88,15f,GOLD,maxW=374f)
    val y = h-65
    val slot = manualSave(chosen, mode)
    var x = 12f
    if (resume) {
        val w = if (slot != null) 96f else 132f
        button(x,y,w,49f,tr(R.string.again))
        hit(x,y,w,53f) { menu = Menu.RESTART }
        x += w+10
    }
    if (slot != null) {
        button(x,y,116f,49f,"")
        text(tr(R.string.load),x+58,y+16,15f,GOLD)
        text(tr(R.string.wave, slot.wave),x+58,y+34,12f,CREAM)
        hit(x,y,116f,53f) { menu = Menu.LOAD }
        x += 126
    }
    button(x,y,388f-x,49f,if (resume) tr(R.string.resume) else if (saved != null) tr(R.string.replay) else tr(R.string.start_campaign),true,18f)
    hit(x,y,388f-x,53f) { play(chosen) }
}
