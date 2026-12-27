package com.example.tower_game

import kotlin.math.*
import kotlin.random.Random

internal data class RegionColors(val grass:Int,val road:Int,val pine:Int,val leaves:Int,val flower:Int,val rock:Int)

internal val Field.colors get() = when(this) {
    Field.VALLEY -> RegionColors(0x86bf50,0xf6c174,0x087b61,0x7db838,0xffdb55,0x75889e)
    Field.FORK -> RegionColors(0x7ac457,0xedb568,0x177157,0x2d9455,0xf7df77,0x536d8f)
    Field.AUTUMN -> RegionColors(0xcc9846,0xffcf81,0xa5303b,0xf16a1d,0xffde55,0x895455)
    Field.ICE -> RegionColors(0xc3ebff,0x89b3ce,0x206896,0xe6faff,0x58e9ff,0x5586b3)
    Field.DUNES -> RegionColors(0xeaac5a,0xffdf8a,0x148168,0x4ea76a,0xff3962,0xb35434)
    Field.AMETHYST -> RegionColors(0x7d52a6,0xedaf83,0x432680,0xb05ad6,0x98faff,0x3e3967)
    Field.LAGOON -> RegionColors(0x6abf7a,0xffd281,0x06746e,0x9add4e,0xfa4461,0x358b93)
    Field.EMBER -> RegionColors(0x55435a,0xc57850,0x732f3a,0xf34521,0xff8a15,0x352a44)
    Field.SAKURA -> RegionColors(0x9dc95f,0xf6bf92,0xb44673,0xff98c9,0xffdfdc,0x8079a4)
    Field.MOON -> RegionColors(0x26767c,0x8db7a1,0x194263,0x25a79d,0x97fffb,0x29466d)
    Field.STORMGATE -> RegionColors(0x639e5a,0xe99d48,0x174257,0xe64430,0x9af8ff,0x444672)
    Field.TEMPLE -> RegionColors(0x3da886,0xffc779,0x07675c,0xed5426,0xffdb50,0x525673)
}

private fun Sculpt.spire(x:Int,y:Int,z:Int,h:Int,r:Int,roof:Int) {
    group(x,y,z) {
        tube(0,0,0,r+4,r,h,IVORY,12)
        tube(0,0,0,r+5,r+5,9,STEEL)
        tube(0,h-39,0,r+2,r+2,3,BRASS)
        for(row in 0..3) for(i in 0..8) {
            group(0,0,0,1f,(i+row*.5f)*TAU/9) {
                block(0,13+row*10,r+3-row*.23f,8,5,2,if((i+row)%3==0) 0xf1c79f else IVORY)
            }
        }
        tube(0,h-12,0,r,r+6,10,STONE)
        tube(0,h-3,0,r+6,r+6,5,BRASS)
        for(i in 0..5) group(0,0,0,1f,i*TAU/6) {
            block(0,h-32,r,8,15,4,DARK)
            block(0,h-31,r+2,4,11,2,0xffc64b or LIT)
        }
        tube(0,h,0,r+10,r,r*.5f,roof)
        tube(0,h+r*.48f,0,r+3,r*.6f,r*.8f,roof)
        tube(0,h+r*.48f,0,r+4,r+4,2,BRASS)
        tube(0,h+r*1.25f,0,r*.72f,2,r*1.65f,tint(roof,1.15f))
        oval(0,h+r*2.9f,0,5,7,5,SUN)
    }
}

internal fun Sculpt.castle() {
    tube(0,0,0,136,127,17,STEEL,12,.76f)
    tube(0,16,0,128,121,7,BRASS,12,.76f)
    block(0,21,0,167,74,130,0xe5c1a3)
    block(0,93,0,170,7,135,IVORY)
    spire(0,20,-28,167,39,BLUE)
    pennant(0,296,-28,RUBY)
    for (s in listOf(-1,1)) {
        spire(69*s,15,-52,128,26,0x2383cb)
        spire(88*s,13,53,92,27,BLUE)
        pennant(s*88,183,53,BLUE)
        block(43*s,49,67,22,44,5,BLUE)
        block(43*s,46,68,22,6,6,BRASS)
        oval(43*s,73,71,7,10,4,SUN,4,2)
        for(i in 0..4) block(82*s,98,24-i*15,11,11,10,IVORY)
    }
    for(i in -3..3) block(i*19,98,59,12,14,15,IVORY)
    block(0,12,74,53,47,19,STONE)
    oval(0,58,74,27,26,11,STONE,12,6)
    block(0,12,83,39,45,9,BARK)
    oval(0,55,83,20,20,6,BARK)
    for(i in -2..2) block(i*7,16,89,6,51-i*i*3,3,OAK)
    for(i in 0..1) block(0,25+i*24,91,36,5,2,BRASS)
    for(i in 0..2) block(0,i*5,115-i*9,65-i*4,5,13,STONE)
    for(i in 0..8) {
        val a=TAU*i/9
        group(0,0,-28,1f,a) {
            block(0,110,39,13,29,5,BLUE)
            block(0,113,42,9,22,2,0xffb343 or GLOW)
            block(0,113,44,2,22,2,OAK)
            block(0,126,44,10,2,2,OAK)
        }
    }
}

private fun Sculpt.tree(color:Int,style:Int) {
    if(style!=4) joint=9
    tube(0,0,0,9,5,61,BARK,6)
    when(style) {
        0,1 -> for(i in 0..2) {
            val r=42-i*8
            tube(0,25+i*28,0,r,2,63,tint(color,.82f+i*.17f),8)
            if(style==1) tube(0,39+i*28,0,r*.82f,1,55,0xe6faff,8)
        }
        2 -> {
            oval(0,69,0,46,39,43,color,8,4)
            oval(17,97,5,32,28,30,tint(color,1.12f),7,4)
            oval(-29,72,11,25,26,24,tint(color,.90f),7,4)
        }
        3 -> {
            for (i in 0..6) {
                val a=TAU*i/7
                val end=v(55*cos(a),52+i%2*14,55*sin(a))
                val mid=v(27*cos(a),88,27*sin(a))
                val edge=v(-13*sin(a),-9,13*cos(a))
                val tint=tint(color,.8f+.1f*(i%4))
                quad(v(0,61,0),mid+edge,end,mid,tint)
                quad(v(0,61,0),mid,end,mid-edge,tint)
            }
        }
        else -> {
            tube(0,0,0,21,15,62,color,5)
            tube(0,62,0,15,0,34,color or GLOW,5)
            rod(v(3,10,0),v(36,65,6),12,tint(color,1.3f),1,5)
        }
    }
}

internal fun Sculpt.island() {
    val rand=Random(72)
    tube(0,-110,0,86,232,100,0x3e385c,13)
    for (i in 0..27) {
        val a=i*TAU/28
        val h=rand.nextInt(74,204)
        group(207*cos(a),-h,207*sin(a),1f,a) {
            tube(0,0,0,16,51,h-6,if(i%3==0) 0x403052 else 0x564465,6)
            tube(0,h-16,0,53,49,20,0x3c9970,6)
        }
    }
    tube(0,-12,0,234,232,19,0x85bf54,24)
    group(0,6,0) { castle() }
    for (i in 0..34) {
        val a=i*TAU/35
        if(abs(cos(a))<.77f && sin(a)>0) continue
        val d=rand.nextInt(155,226)
        group(d*cos(a),4,d*sin(a),.38f+rand.nextFloat()*.64f) {
            if(i%4==1) tree(0xfe6d38,2) else tree(if(i%2==0) 0x176f70 else 0x2f945e,0)
        }
    }
    for(i in 0..7) {
        block(0,7,128+i*13,55,2,11,0xdfb57b)
        for(s in listOf(-1,1)) {
            oval(s*36,9,128+i*13,9,6,9,0x318e4c,7,4)
            oval(s*36,15,128+i*13,3,3,3,if(i%2==0) SUN else 0xfff0cc,6,3)
        }
    }
    for(s in listOf(-1,1)) group(s*109,8,163,.58f) {
        towerBase(if(s<0) Tower.ARCHER else Tower.TESLA,2)
        turret(if(s<0) Tower.ARCHER else Tower.TESLA)
    }
    for(i in 0..14) {
        val a=TAU*i/15
        val d=rand.nextInt(245,344)
        group(d*cos(a),-rand.nextInt(77,214),d*sin(a),rand.nextFloat()*.7f+.2f) {
            tube(0,0,0,1,26,70,0x3d4764,5)
            tube(0,70,0,27,21,10,0x69ae67,5)
        }
    }
}

// The back row of Valley is closer to the edge than a fully built tower is tall.
// Expand only the camera and floor, keeping all simulation coordinates intact.
internal val Field.headroom get() = if(this==Field.VALLEY) 112f else 0f
internal val Field.visibleHeight get() = height+headroom

// Shore profiles also determine how much space to leave clear of vegetation.
internal val Field.shore get() = when(this) {
    Field.LAGOON, Field.DUNES, Field.TEMPLE -> 1
    Field.EMBER -> 2
    Field.MOON -> 3
    Field.STORMGATE -> 4
    else -> 0
}

// One distance lookup per texel, shared by the road shader and the scatter
// pass. Resampling the simulation paths also handles forks without seams.
internal class Landscape(val field:Field) {
    val width=field.width
    val height=field.height
    val size=384
    val distance=ByteArray(size*size) { 127 }
    val contact=ByteArray(size*size)

    // Bake soft contact shadows into the second channel of the road map once.
    private fun anchor(x:Float,z:Float,rx:Float,rz:Float,strength:Float) {
        val sx=size/width
        val sz=size/height
        val left=max(0,((x-rx)*sx).toInt())
        val right=min(size-1,((x+rx)*sx).toInt())
        val top=max(0,((z-rz)*sz).toInt())
        val bottom=min(size-1,((z+rz)*sz).toInt())
        for(j in top..bottom) for(i in left..right) {
            val dx=((i+.5f)/sx-x)/rx
            val dz=((j+.5f)/sz-z)/rz
            val cover=(1f-dx*dx-dz*dz).coerceIn(0f,1f)
            val index=j*size+i
            val v=(strength*cover*cover*(3-2*cover)*255).toInt()
            if(v>(contact[index].toInt() and 255)) contact[index]=v.toByte()
        }
    }
    val gate=field.roads.first().last()
    val random=Random(93+field.ordinal)
    init {
        val scaleX=size/width
        val scaleZ=size/height
        for(road in field.roads) for(i in road.indices step 6) {
            val point=road[i]
            val cx=(point.x*scaleX).toInt()
            val cz=(point.y*scaleZ).toInt()
            val radius=(128*scaleX).toInt()+1
            for(z in max(0,cz-radius)..min(size-1,cz+radius)) {
                val dz=(z+.5f)/scaleZ-point.y
                for(x in max(0,cx-radius)..min(size-1,cx+radius)) {
                    val dx=(x+.5f)/scaleX-point.x
                    val k=z*size+x
                    val d=dx*dx+dz*dz
                    val old=distance[k].toInt()
                    if(d<old*old) distance[k]=sqrt(d).toInt().toByte()
                }
            }
        }
    }
    fun decorate(scene:Sculpt, painted:Boolean = true) = with(scene) {
        val colors=field.colors
        val castleSize=min(1f,field.scale*.71f)
        val castleZ=min(gate.y+50*castleSize,height-100*castleSize)
        anchor(gate.x,castleZ+28*castleSize,190*castleSize,104*castleSize,.86f)
        if(field==Field.TEMPLE) anchor(width*.5f,height*.18f+55,218f,108f,.79f)
        for(p in field.pads) anchor(p.x,p.y+5,105f,59f,.86f)
        group(gate.x,0,castleZ,castleSize) {
            if (painted) paintProp(Scenery.KEEP,289f,284f,88f) else castle()
        }
        if (field == Field.TEMPLE) sunTemple(field,painted)
        val random=this@Landscape.random
        val grove=mutableListOf<Point>()
        if(field.headroom>0f) {
            val woods=Random(704)
            for(i in 0..21) {
                val z=-woods.nextInt(14,79)
                group(i*54,0,z,woods.nextFloat()*.49f+.53f) {
                    if(painted) groveTree(if(i%3==0) 2 else 0, field, i*13)
                    else if(i%3==0) tree(colors.leaves,2) else tree(colors.pine,0)
                }
            }
        }
        val shore=field.shore
        if(shore!=0) {
            val rocks=Random(317+field.ordinal)
            for(side in 0..3) {
                val extent=if(side<2) width else height
                val n=(extent/55).toInt()
                for(i in 0..n) {
                    val a=extent*i/n
                    val b=rocks.nextInt(45,99).toFloat()
                    val x=when(side) { 2 -> b; 3 -> width-b; else -> a }
                    val z=when(side) { 0 -> b; 1 -> height-b; else -> a }
                    val row=(z*size/height).toInt().coerceIn(0,size-1)
                    val col=(x*size/width).toInt().coerceIn(0,size-1)
                    if(distance[row*size+col]<98 || abs(x-gate.x)<175 && abs(z-castleZ)<185) continue
                    if(shore==1 && i%5>1) continue
                    val rock=tint(colors.rock,.7f+rocks.nextFloat()*.43f)
                    val r=if(shore==1) rocks.nextInt(12,33) else rocks.nextInt(32,50)
                    val h=rocks.nextInt(12,r+25)
                    if (painted && (shore == 1 || i%4!=0)) {
                        val prop=if(field==Field.EMBER || field==Field.DUNES) Scenery.SANDSTONE else Scenery.ROCKS
                        val span=r*2.7f
                        anchor(x,z,span*.7f,span*.36f,.7f)
                        group(x,0,z) { paintProp(prop,span,span*.94f,span*.36f) }
                        continue
                    }
                    group(x,-5,z,1f,rocks.nextFloat()*TAU) {
                        tube(0,0,0,r,r*.75f,h,rock,6)
                        tube(0,h,0,r*.75f,r*.44f,9,tint(rock,1.22f),6)
                        if(shore>1 && i%4==0) {
                            val tip=colors.flower or GLOW
                            tube(0,h,0,11,8,35,tip,5)
                            tube(0,h+35,0,8,0,18,tip,5)
                        }
                    }
                }
            }
        }
        repeat(1870) {
            val x=random.nextFloat()*width
            val z=random.nextFloat()*height
            val edge=min(min(x,width-x),min(z,height-z))
            val d=distance[(z/height*size).toInt()*size+(x/width*size).toInt()].toInt()
            val p=Point(x,z)
            if(d<32) {
                if(!painted && it%3==0) group(x,.1f,z,1f,random.nextFloat()*TAU) {
                    tube(0,0,0,random.nextInt(4,13),5,1.3f,tint(colors.road,.86f+random.nextFloat()*.32f),6,.75f)
                }
                return@repeat
            }
            if(abs(x-gate.x)<157*castleSize && z-castleZ in -125*castleSize..210*castleSize) return@repeat
            if(shore!=0 && edge<103) return@repeat
            if(field == Field.TEMPLE && abs(x-width*.5f)<180 && abs(z-height*.18f)<166) return@repeat
            if (field.pads.any { abs(it.x-x)<74 && abs(it.y-z)<68 }) return@repeat
            val outer=edge<width*.067f+if(shore==0) 0 else 69
            if (it<950 && d>109 && (outer || d>123 && random.nextFloat()<.11f) &&
                grove.none { it.distance(p)<61 } && field.pads.none { abs(it.x-x)<100 && z-it.y in -78f..160f }) {
                grove.add(p)
                val style=when(field) {
                    Field.ICE -> 1
                    Field.DUNES,Field.LAGOON -> 3
                    Field.EMBER,Field.AMETHYST,Field.MOON -> if(it%3==0) 0 else 4
                    Field.SAKURA, Field.AUTUMN -> 2
                    Field.TEMPLE -> if(it%4==0) 2 else 3
                    else -> if(it%4==0) 2 else 0
                }
                val color=when {
                    style==4 -> if(field==Field.EMBER) 0xff5322 else colors.flower
                    style==2 || it%3==0 -> colors.leaves
                    else -> colors.pine
                }
                val s=(.55f+random.nextFloat()*.54f)*(if(outer) 1.16f else .77f)
                val rock = it%5==0 || field==Field.DUNES && it%3!=0
                anchor(x,z+3,88*s,54*s,.82f)
                if (painted) group(x,0,z,s) {
                    if (rock) {
                        val prop = if(field==Field.DUNES || field==Field.EMBER) Scenery.SANDSTONE else Scenery.ROCKS
                        paintProp(prop,110f,98f,31f)
                    } else groveTree(style,field,it)
                } else group(x,0,z,s,random.nextFloat()*TAU) {
                    if(rock) oval(0,7,0,42,39,38,colors.rock,6,3)
                    else tree(tint(color,.83f+random.nextFloat()*.28f),style)
                }
            } else if (d>=58 && painted && it%31==0) {
                val prop=if(field==Field.EMBER || field==Field.DUNES) Scenery.SANDSTONE else Scenery.ROCKS
                if (field.pads.none { abs(it.x-x)<94 && z-it.y in -161f..60f }) {
                    val span=24f+it%19
                    anchor(x,z,span*.74f,span*.41f,.59f)
                    group(x,0,z) { paintProp(prop,span,span*.86f,span*.34f) }
                }
            } else if (d>=52 && !painted) {
                if(it%9==0) {
                    oval(x,3,z,7,6,7,if(it%18==0) IVORY else colors.flower,5,2)
                    oval(x+10,2,z-6,5,5,6,colors.flower,5,2)
                } else if(it%6==0 && (outer || d<63)) {
                    oval(x,1,z,16,11,14,colors.rock,5,3)
                } else {
                    val c=tint(colors.grass,.85f+random.nextFloat()*.24f) or 0x68000000
                    for (s in listOf(-1,1)) tri(v(x-3,0,z),v(x+3,0,z),v(x+s*8,random.nextInt(4,12),z-3),c)
                }
            }
        }
    }
}
