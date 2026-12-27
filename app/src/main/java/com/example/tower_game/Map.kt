package com.example.tower_game

import kotlin.math.*

fun GameView.drawMap() = with(art) {
    c.save()
    c.clipRect(0f, top, 400f, dock)
    c.translate(panX, top+mapOriginY)
    c.scale(mapScaleX, mapScaleY)
    val field = game.field
    val snow=field==Field.ICE || game.condition==Condition.ICE
    val ember=field==Field.EMBER
    val particle=when {
        snow -> 0xe9f8ff
        ember -> 0xff7626
        field==Field.SAKURA -> 0xffbbd2
        field==Field.MOON || field==Field.AMETHYST -> 0x67faff
        else -> 0xffe670
    }
    val count=if(snow || ember || field==Field.SAKURA) 49 else 20
    for(i in 0 until count) {
        val t=elapsed*.082f+i*.322f
        val phase=t%1f
        val x=(i*347f+124+sin(t*8)*77)%field.width
        val y=field.height*(if(ember) 1-phase else phase)
        val r=sin(phase*3.14159f)*(if(snow) 5f else 4f)
        halo(x,y,r*4,particle,.46f)
        oval(x,y,r*1.25f,r,particle or 0xcc000000.toInt())
    }
    if (game.condition == Condition.FOG) {
        c.drawColor(0x44c4dfef)
        for (i in 0..15) {
            val x = ((i*397f+elapsed*28f) % (field.width+400f))-200f
            oval(x, (i*251f)%field.height,280f,66f,0x33effaff)
        }
    }
    if (game.condition == Condition.RAIN) {
        c.drawColor(0x33233272)
        for (i in 0..85) {
            val x = (i*487f) % field.width
            val y = (i*229f+elapsed*770f) % field.height
            line(x,y,x-9,y+33,0x99ddfaff.toInt(),3f)
        }
    }
    hit(0f, top, 400f, dock - top) { clearSelection() }
    val pulse = sin(elapsed*4f)
    if (game.phase == Phase.READY) {
        for ((lane,road) in field.roads.withIndex()) {
            val sign = if (field.fromLeft(lane)) 1 else -1
            val entry = road.first()
            val vertical = field.fromTop(lane)
            val edge = if (sign == 1) 0f else field.width
            c.save()
            if (vertical) {
                c.translate(entry.x+12,164f)
                c.rotate(90f)
            }
            for (i in 0..2) {
                val distance = 25f + 36f*i + 6*pulse
                val x = if (vertical) distance else edge + sign*distance
                val y = if (vertical) 0f else entry.y
                val dx = if (vertical) 18f else sign*18f
                for (s in listOf(-1,1)) {
                    line(x,y+s*19,x+dx,y,0xff934524.toInt(),14f)
                    line(x,y+s*19,x+dx,y,0xffffedaa.toInt(),7f)
                }
            }
            c.restore()
            val group = game.arrivals.filter { it.lane == lane }
            val portrait = group.maxBy { if (it.mob == Mob.GOLEM) Int.MAX_VALUE else it.mob.firstWave }.mob
            val x = if (vertical) entry.x-91 else edge + sign*85
            val y = if (vertical) 231f else max(72f, entry.y - 115)
            oval(x,y,62f,62f,INK)
            oval(x,y,61f,61f,if (portrait == Mob.GOLEM) 0xffff99ef.toInt() else GOLD,6f)
            mobPortrait(portrait,x,y,112f)
            val labelX = x + sign*65
            box(labelX-39,y+12,78f,54f,24f,NAVY,INK,GOLD,3f)
            text(group.size.toString(),labelX,y+38,40f,CREAM)
            hitMap(x-110,y-75,220f,150f) { menu = Menu.SCOUT }
        }
    }
    val focus = game.forts.getOrNull(selected)
    if (focus != null) {
        val p = focus.pos
        val radius = game.range(focus).toFloat()
        oval(p.x,p.y,radius,radius,0x4437caff)
        oval(p.x,p.y,radius,radius,0xddfaffde.toInt(),5f)
    }
    for ((slot,p) in field.pads.withIndex()) {
        val fort = game.forts[slot]
        val x = p.x
        val y = p.y
        val terrain = field.terrain(slot)
        val border = when (terrain) {
            Terrain.PLAIN -> BRONZE
            Terrain.RIDGE -> 0xffff894c.toInt()
            Terrain.LOOKOUT -> 0xff70ecff.toInt()
            Terrain.ALTAR -> 0xffffce46.toInt()
            Terrain.TERRACE -> 0xff5dffe4.toInt()
        }
        if (terrain != Terrain.PLAIN) {
            if (painted && fort != null) {
                // Leave the facade clear. The inset at its foot identifies the upgrade branch.
                for (side in listOf(-1,1)) {
                    halo(x+side*64,y+15,36f,border,.45f)
                    diamond(x+side*64,y+15,15f,INK)
                    diamond(x+side*64,y+15,10f,border)
                }
            } else oval(x,y,79f,55f,border,5f)
        }
        if (selected == slot || (blueprint != null && fort == null)) {
            halo(x,y,104f,0xffec73,.55f)
            if (fort == null || !painted) oval(x,y,91f+4*pulse,63f+3*pulse,CREAM,6f)
            else {
                for (s in listOf(-1,1)) diamond(x+s*(78f+5*pulse),y-23,17f,CREAM)
            }
        }
        if (fort == null) {
            line(x-19,y-5,x+19,y-5,0xff77502d.toInt(),16f)
            line(x,y-24,x,y+14,0xff77502d.toInt(),16f)
            line(x-19,y-8,x+19,y-8,CREAM,11f)
            line(x,y-27,x,y+11,CREAM,11f)
        } else {
            val accent=fort.branch?.color ?: GOLD
            box(x-44,y+17,88f,28f,7f,INK,NAVY,if(fort.rank>0) accent else border,2.5f)
            for(i in 0 until MAX_UPGRADES) {
                val ink = fort.skills.pathAt(i)?.color ?: if(i<fort.rank) GOLD else SLATE
                diamond(x+14*(i-2),y+31,9f,ink)
            }
            if (game.phase==Phase.READY && fort.type.era<game.era) {
                val color = if (game.coins >= fort.evolutionCost(fort.type.successor!!)) GOLD else MUTED
                oval(x+54,y+31,15f,15f,INK)
                line(x+47,y+34,x+54,y+26,color,4.5f)
                line(x+54,y+26,x+61,y+34,color,4.5f)
            }
        }
        if (terrain != Terrain.PLAIN && (fort == null || field == Field.TEMPLE)) {
            val labelY = y + if (fort == null) 44f else 65f
            val size = if (field == Field.TEMPLE) 36f else 30f
            val half = size * 1.7f
            box(x-half,labelY-size*.62f,half*2,size*1.24f,15f,INK,NAVY,border,3f)
            text(terrain.badge,x,labelY,size,border,maxW=half*2-6)
        }
        val dy = if (fort == null) 76f else 158f
        hitMap(x-100,y-dy,200f,dy+75) { pad(slot) }
    }
    for (enemy in game.enemies) {
        val p = enemy.pos
        val x = p.x
        val y = p.y
        val boss = enemy.kind == Mob.GOLEM
        val size=105f*enemy.kind.modelScale
        val bodyH=size*when (enemy.kind) {
            Mob.FOX, Mob.WOLF, Mob.BEETLE -> .77f
            Mob.TITAN, Mob.SHAMAN -> 1.03f
            else -> .93f
        }
        val frozen=game.activeOrder==Order.FREEZE
        if (enemy.chill > 0 || frozen) {
            oval(x,y+6,size*.46f,size*.19f,0x9958edff.toInt())
            if (frozen) for (i in -1..1) diamond(x+i*25,y+5,9f,CREAM)
        }
        if (enemy.poisonTicks > 0) {
            for (i in 0..2) {
                val rise = (elapsed*1.6f + i*.33f) % 1f
                oval(x+size*.32f+sin(rise*8)*9,y-rise*size,9f-rise*5,9f-rise*5,0xffa4fe2b.toInt())
            }
        }
        if (enemy.healFlash > 0) {
            halo(x,y-bodyH-35,40f,MINT,enemy.healFlash)
            line(x-11,y-bodyH-35,x+11,y-bodyH-35,MINT,8f)
            line(x,y-bodyH-46,x,y-bodyH-24,MINT,8f)
        }
        if (boss || enemy.hp < enemy.maxHp) {
            val w = if (boss) 135f else 70f
            val life=if(boss) 0xffe180ff.toInt() else 0xffe6563f.toInt()
            box(x-w/2-3,y-bodyH-16,w+6,14f,5f,INK)
            box(x-w/2,y-bodyH-13,w*enemy.hp/enemy.maxHp,8f,3f,life)
        }
    }
    for (shot in shots) {
        val a = shot.origin
        val b = shot.target.pos
        val bx = b.x
        val by = b.y - 36*shot.target.kind.modelScale
        val t = (shot.time/.21f).coerceAtMost(1f)
        val energy=when(shot.type) {
            Tower.TESLA,Tower.FROST,Tower.SNARE,Tower.RAIL -> 0x45eaff
            Tower.GRAVITY -> 0xc049ff
            Tower.LASER -> 0xff2065
            Tower.POISON -> 0x9dfa12
            Tower.PLASMA -> 0xff6a00
            else -> 0xffcc66
        }
        halo(a.x,a.y,55f,energy,.67f*(1-t))
        shot.beam?.let { end ->
            val px=a.x+(end.x-a.x)*min(1f,4*t)
            val py=a.y+(end.y-a.y-28)*min(1f,4*t)
            val tint=if(shot.type==Tower.RAIL) 0x37edff else 0xfb79ff
            val wide=if(shot.type==Tower.RAIL) 17f else 6f
            line(a.x,a.y,px,py,tint or (((1-t)*144).toInt() shl 24),wide)
            line(a.x,a.y,px,py,0xffffff or (((1-t)*240).toInt() shl 24),wide*.26f)
        }
        if(shot.blast>0) {
            val r=shot.blast*sqrt(t)
            val alpha=((1-t)*195).toInt()
            oval(shot.impact.x,shot.impact.y,r,r,0xff842b or ((alpha/7) shl 24))
            oval(shot.impact.x,shot.impact.y,r,r,0xffb03f or (alpha shl 24),8f)
            halo(bx,by,shot.blast,0xff4711,(1-t)*.32f)
        }
        if(shot.chill) {
            for(i in 0..5) {
                val theta=i*TAU/6+t
                diamond(bx+cos(theta)*43,by+sin(theta)*43,10f*(1-t),0xff8affff.toInt())
            }
        }
        val burst=if(shot.type==Tower.LASER || shot.type==Tower.TESLA) t else (shot.time-.14f)*10
        if(burst in 0f..1f) {
            halo(bx,by,48+burst*31,energy,.72f*(1-burst))
            for(i in 0..7) {
                val angle=TAU*i/8+shot.target.id
                val len=(i%3+3)*17*burst
                val dx=cos(angle)*len
                val dy=sin(angle)*len
                line(bx+dx*.6f,by+dy*.6f,bx+dx,by+dy,energy or 0xdf000000.toInt(),5*(1-burst)+1)
            }
        }
        when (shot.type) {
            Tower.SNARE -> {
                val cx=shot.impact.x
                val cy=shot.impact.y
                val r=Battle.SPLASH_RADIUS*min(1f,t*2)
                val color=0x5affd6 or (((1-t)*255).toInt() shl 24)
                for(i in 0..7) {
                    val dx=cos(i*TAU/8)*r
                    val dy=sin(i*TAU/8)*r
                    line(cx+dx,cy+dy,cx-dy,cy+dx,color,5f)
                }
                oval(cx,cy,r,r,color,5f)
            }
            Tower.TESLA -> {
                var px = a.x
                var py = a.y
                for (i in 1..6) {
                    val x = a.x + (bx-a.x)*i/6 + if (i == 6) 0f else 14*sin(23f*i+t*10)
                    val y = a.y + (by-a.y)*i/6 + if (i == 6) 0f else 14*cos(3f*i+t*10)
                    line(px,py,x,y,0x482490ff,31f)
                    line(px,py,x,y,0xbb1686ff.toInt(),15f)
                    line(px,py,x,y,0xffc7ffff.toInt(),6f)
                    px = x
                    py = y
                }
            }
            Tower.LASER -> {
                val pulse = 1f-.76f*t
                line(a.x,a.y,bx,by,0x27ff4033,36f*pulse)
                line(a.x,a.y,bx,by,0x86ff142c.toInt(),20f*pulse)
                line(a.x,a.y,bx,by,0xffff6732.toInt(),10f*pulse)
                line(a.x,a.y,bx,by,CREAM,5f*pulse)
            }
            Tower.PULSE -> {
                val r = shot.radius*t
                oval(a.x,a.y,r,r,0x33ffca30)
                oval(a.x,a.y,r,r,GOLD,10f)
                oval(a.x,a.y,r*.78f,r*.78f,CREAM,4f)
            }
            Tower.SLINGER, Tower.FROST, Tower.GRAVITY -> {
                val color = when (shot.type) {
                    Tower.FROST -> 0xff70edff.toInt()
                    Tower.GRAVITY -> 0xffba70ff.toInt()
                    else -> 0xffefac60.toInt()
                }
                val x = shot.impact.x
                val y = shot.impact.y
                val r = Battle.SPLASH_RADIUS * (if (shot.type == Tower.GRAVITY) 1-t else t)
                val alpha=if(shot.type==Tower.GRAVITY) 1-t else (1f-t*t)
                oval(x,y,r,r,(color and 0xffffff) or 0x18000000)
                oval(x,y,r,r,(color and 0xffffff) or ((alpha*182).toInt() shl 24),4.5f)
                for(i in 0..7) {
                    val theta=i*TAU/8 + t*1.65f
                    val dx=cos(theta)*r
                    val dy=sin(theta)*r
                    line(x+dx*.84f,y+dy*.84f,x+dx-dy*.27f,y+dy+dx*.27f,
                        (color and 0xffffff) or ((alpha*220).toInt() shl 24),3.5f)
                }
                val u = min(1f,2*t)
                val px = a.x+(x-a.x)*u
                val py = a.y+(y-a.y)*u-70*sin(u*PI.toFloat())
                if (shot.type != Tower.SLINGER) {
                    halo(px,py,66f,energy,.85f)
                    line(a.x,a.y,x,y,color,6f)
                    diamond(px,py,27f,CREAM)
                }
            }
            Tower.PLASMA, Tower.POISON -> {
                val plasma = shot.type == Tower.PLASMA
                val color = if (plasma) 0xffff6326.toInt() else 0xff92f615.toInt()
                val r = if (plasma) 26f else 15f
                val x = a.x+(bx-a.x)*t
                val y = a.y+(by-a.y)*t
                val rCloud=Battle.SPLASH_RADIUS*t
                oval(shot.impact.x,shot.impact.y,rCloud,rCloud,(color and 0xffffff) or 0x55000000)
                line(x,y,x+(a.x-x)*.35f,y+(a.y-y)*.35f,color,r)
                halo(x,y,3.8f*r,energy,.82f)
                oval(x,y,r,r,color)
                oval(x,y,r*.58f,r*.58f,if (plasma) GOLD else CREAM)
            }
            Tower.ARCHER, Tower.CROSSBOW, Tower.RAIL -> Unit // Physical projectiles in the 3D pass.
        }
    }
    for (pop in pops) {
        val x = pop.pos.x.coerceIn(65f,field.width-65f)
        val y = pop.pos.y-68-pop.time*158
        val color = if (pop.escaped) 0xffff7777.toInt() else GOLD
        text(pop.label,x+2,y+4,44f,INK)
        text(pop.label,x,y,44f,color)
        for (i in 0..5) {
            val r = 28f + pop.time*83
            diamond(x+r*cos(i*1.05f),pop.pos.y-30+r*sin(i*1.05f),15f-21*pop.time,color)
        }
    }
    if (flash > 0) c.drawColor(((flash*250).toInt() shl 24) or 0xff3311)
    if (game.activeOrder == Order.FREEZE) c.drawColor(0x3355eaff)
    c.restore()
    button(348f,dock-47,43f,36f,"")
    oval(367f,dock-32,9f,9f,CREAM,2f)
    line(374f,dock-25,380f,dock-19,CREAM,3f)
    line(363f,dock-32,371f,dock-32,CREAM,2f)
    if (zoom == 1f) line(367f,dock-36,367f,dock-28,CREAM,2f)
    hit(342f,dock-53,58f,53f) { zoomTo(if (zoom > 1f) 1f else 2f) }
}

private fun GameView.hitMap(x: Float, y: Float, w: Float, h: Float, action: () -> Unit) {
    val left = x*mapScaleX + panX
    val upper = top + y*mapScaleY + mapOriginY
    val bottom = min(dock,upper+h*mapScaleY)
    if (bottom > top && upper < dock && left < 400f && left+w*mapScaleX > 0) {
        hit(left,max(upper,top),w*mapScaleX,bottom-max(upper,top),action)
    }
}
