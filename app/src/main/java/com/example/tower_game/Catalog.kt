package com.example.tower_game

// Rows follow eras. Columns keep the same role throughout the campaign.
fun GameView.drawCatalog() = with(art) {
    val y=h/2-346f
    box(9f,y,382f,692f,19f,SLATE,INK,BRONZE,2f)
    text(tr(R.string.arsenal),112f,y+29,24f,GOLD,title=true)
    sprite(10,253f,y+29,23f)
    text(game.coins.toString(),295f,y+29,17f,GOLD,maxW=53f)
    text("×",363f,y+27,28f)
    hit(339f,y,51f,55f) { back() }
    for(role in Branch.entries) text(role.title,82f+118*role.ordinal,y+67,13f,role.color,maxW=112f)
    for(i in 0..3) {
        val era=eraName(i)
        val row=y+92+i*114
        text(tr(R.string.era_unlock, era, 1+4*i),200f,row,13f,if(i<=game.era) GOLD else MUTED)
        for(type in Tower.byEra.getValue(i)) {
            val x=26f+118*type.role.ordinal
            val active=type==catalogChoice
            val locked=type.era>game.era
            val tint=type.role.color
            box(x,row+15,112f,82f,10f,if(active) SLATE else NAVY,INK,if(active) tint else SLATE,if(active) 2.2f else 1f)
            if(active) halo(x+36,row+49,42f,tint,.37f)
            sprite(type.sprite,x+34,row+44,59f,59f,if(locked) 170 else 255)
            sprite(10,x+83,row+33,17f)
            text(type.cost.toString(),x+83,row+54,14f,if(locked) MUTED else GOLD)
            text(type.title,x+56,row+82,13f,if(locked) MUTED else CREAM,maxW=106f)
            hit(x-2,row+12,116f,88f) { catalogChoice=type }
        }
    }
    val type=catalogChoice
    val fort=Fort(type,selected.coerceAtLeast(0),field=game.field)
    text(type.effect,200f,y+554,15f,type.role.color,maxW=349f)
    val terrain=if(selected>=0) fort.terrain else Terrain.PLAIN
    val dmg=game.damage(fort,terrain)
    val range=game.range(fort,terrain)
    text(tr(R.string.tower_stats, dmg, range, seconds(type.delay)),200f,y+584,14f,CREAM)
    val label=when {
        type.era>game.era -> tr(R.string.unlock_wave, type.unlockWave)
        type.cost>game.coins -> tr(R.string.need_coins, coinsLabel(type.cost-game.coins))
        selected>=0 -> tr(R.string.build_for, type.cost)
        else -> tr(R.string.pick_site)
    }
    val canBuild=type.era<=game.era && type.cost<=game.coins
    button(30f,y+615,340f,54f,label,true,17f,canBuild)
    if(canBuild) hit(26f,y+610,348f,65f) {
        menu=Menu.NONE
        blueprint=null
        choose(type)
    }
}
