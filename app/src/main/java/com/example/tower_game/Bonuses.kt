package com.example.tower_game

private val Discovery.accent get() = when (this) {
    Discovery.POWER -> 0xffffa282.toInt()
    Discovery.RANGE -> 0xff81eaff.toInt()
    Discovery.GOLD -> GOLD
}

private fun Discovery.amount(value: Int): String {
    val sign = if (value > 0) "+" else ""
    return if (this == Discovery.GOLD) "$sign$value" else "$sign$value%"
}

private fun Art.bonusIcon(choice: Discovery, x: Float, y: Float) {
    val color = choice.accent
    halo(x,y,31f,color,.22f)
    oval(x,y,20f,20f,INK)
    oval(x,y,20f,20f,color,1.3f)
    when (choice) {
        Discovery.POWER -> {
            line(x-10,y+11,x+7,y-6,BRONZE,4f)
            line(x-3,y+4,x+9,y-9,color,6f)
            line(x-3,y+4,x+10,y-10,CREAM,2f)
            line(x-9,y+1,x,y+10,GOLD,3f)
            diamond(x-10,y+11,4f,GOLD)
        }
        Discovery.RANGE -> {
            oval(x,y,9f,9f,color,2f)
            for (s in listOf(-1,1)) {
                line(x+6*s,y,x+13*s,y,color,2f)
                line(x,y+6*s,x,y+13*s,color,2f)
            }
            diamond(x,y,4.5f,CREAM)
        }
        Discovery.GOLD -> sprite(10,x,y,30f)
    }
}

// One tap on the totals opens a breakdown without spending a choice or advancing time.
fun GameView.drawBonusBar() = with(art) {
    box(11f,84f,378f,28f,9f,NAVY,INK,SLATE)
    text(tr(R.string.damage),39f,98f,12f,MUTED,maxW=47f)
    text(Discovery.POWER.amount(game.bonusTotal(Discovery.POWER)),87f,98f,13f,Discovery.POWER.accent)
    line(119f,90f,119f,106f,SLATE)
    text(tr(R.string.range),161f,98f,12f,MUTED,maxW=69f)
    text(Discovery.RANGE.amount(game.bonusTotal(Discovery.RANGE)),224f,98f,13f,Discovery.RANGE.accent)
    line(253f,90f,253f,106f,SLATE)
    sprite(10,270f,98f,17f)
    text(tr(R.string.per_wave, Discovery.GOLD.amount(game.bonusTotal(Discovery.GOLD))),325f,98f,12f,GOLD,maxW=87f)
    text("›",378f,97f,18f,CREAM)
    hit(0f,84f,400f,top-84f) { menu=Menu.BONUSES }
}

fun GameView.drawBonuses() = with(art) {
    val choosing = game.phase == Phase.DISCOVER
    val height = if (choosing) 556f else 474f
    val y = (h-height)/2
    box(14f,y+6,372f,height,22f,INK)
    box(14f,y,372f,height,22f,0xff363969.toInt(),INK,BRONZE,3f)
    box(18f,y+4,364f,height-8,19f,0,edge=GOLD)
    val title = when {
        !choosing -> tr(R.string.campaign_bonus)
        game.field.bossesAt(game.wave-1) > 1 -> tr(R.string.golems_bonus)
        else -> tr(R.string.golem_bonus)
    }
    text(title,200f,y+37,24f,GOLD,title=true,maxW=320f)
    if (choosing) {
        text(tr(R.string.cleared, game.wave-1, rewardLabel(game)),200f,y+70,14f,MINT,maxW=322f)
        if (game.wave <= FUTURE_WAVE) {
            text(tr(R.string.new_towers, eraName(game.era)),200f,y+100,15f,CREAM,maxW=322f)
            for ((i,type) in Tower.byEra.getValue(game.era).withIndex()) {
                val x = 200f + (i-1)*110
                sprite(type.sprite,x,y+139,48f)
                text(type.title,x,y+174,12f,MUTED,maxW=103f)
            }
        } else {
            box(40f,y+91,320f,90f,11f,NAVY,INK,SLATE)
            text(tr(R.string.wave_condition, game.wave, game.condition.title),200f,y+119,17f,GOLD,maxW=300f)
            text(game.condition.effect,200f,y+150,13f,CREAM,maxW=300f)
        }
        text(tr(R.string.choose_bonus),200f,y+207,20f,CREAM,title=true)
        text(tr(R.string.bonus_duration, game.wave, LAST_WAVE),200f,y+235,15f,MINT,maxW=326f)
    } else {
        text(tr(R.string.bonus_end, LAST_WAVE),200f,y+69,15f,MINT,maxW=322f)
        text(tr(R.string.all_future),200f,y+95,14f,MUTED,maxW=322f)
    }

    for (choice in Discovery.entries) {
        val row = y + (if (choosing) 258f else 117f) + choice.ordinal*81
        val total = game.bonusTotal(choice)
        val accent = choice.accent
        val value = if (choosing) "${choice.amount(total)} → ${choice.amount(total + choice.step)}"
            else choice.amount(total)
        box(31f,row,338f,72f,12f,if (choosing) SLATE else NAVY,INK,if (choosing) accent else SLATE,1.4f)
        bonusIcon(choice,61f,row+36)
        text(choice.title,135f,row+21,16f,accent)
        text(value,264f,row+21,16f,CREAM,maxW=132f)
        val detail = when (choice) {
            Discovery.POWER -> if (choosing) tr(R.string.bonus_damage, choice.step) else tr(R.string.total_damage)
            Discovery.RANGE -> if (choosing) tr(R.string.bonus_range, choice.step) else tr(R.string.total_range)
            Discovery.GOLD -> if (choosing) tr(R.string.bonus_gold, choice.step, choice.immediateCoins)
                else tr(R.string.total_gold)
        }
        text(detail,214f,row+49,13f,CREAM,light=true,maxW=246f)
        if (choosing) {
            text("›",351f,row+35,21f,accent)
            hit(30f,row-2,340f,76f) { chooseBonus(choice) }
        }
    }
    if (choosing) {
        text(tr(R.string.bonus_stack),200f,y+523,14f,GOLD)
    } else {
        text(tr(R.string.bonus_amount, game.bonus),200f,y+374,14f,GOLD,maxW=322f)
        button(42f,y+400,316f,49f,tr(R.string.return_game),true)
        hit(36f,y+393,328f,62f) { back() }
    }
}
