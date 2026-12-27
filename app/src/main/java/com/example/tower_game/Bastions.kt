package com.example.tower_game

import kotlin.math.*

private const val IRON=0x343959
private const val JADE=0x0dc08a
private const val SKY=0x61ebff
private const val AMBER=0xff7228
private const val LIME=0x9dfa33
private const val VIOLET=0x964bee
private const val PEARL=0xf2f2ff

private fun Sculpt.radial(n:Int,body:Sculpt.(Int)->Unit) {
    for(i in 0 until n) group(0,0,0,1f,TAU*i/n) { body(i) }
}

private fun Sculpt.jewel(x:Number,y:Number,z:Number,r:Int,h:Int,c:Int) {
    group(x,y,z) {
        tube(0,0,0,1,r,h*.42f,c,6)
        tube(0,h*.42f,0,r,0,h*.58f,tint(c,1.22f) or GLOW,6)
    }
}

internal fun Sculpt.hoop(r:Int,center:Int,tilt:Float,thick:Int,c:Int) {
    fun point(i:Int):V {
        val a=TAU*i/18
        return v(r*cos(a),center+r*sin(a)*sin(tilt),r*sin(a)*cos(tilt))
    }
    for(i in 0..17) rod(point(i),point(i+1),thick,c,thick,5)
}

// All weapons rotate on a bearing at Y=103. The platform silhouette belongs to
// the weapon, while the separate crest shows the chosen branch on any chassis.
internal fun Sculpt.towerBase(kind:Tower,level:Int) {
    val trim=when(kind) {
        Tower.ARCHER -> JADE
        Tower.SLINGER -> RUBY
        Tower.SNARE -> TURQUOISE
        Tower.CROSSBOW -> 0xc92236
        Tower.FROST -> SKY
        Tower.POISON -> LIME
        Tower.TESLA -> 0x338fff
        Tower.PULSE -> AMBER
        Tower.RAIL -> 0x38e5ef
        Tower.GRAVITY -> VIOLET
        Tower.LASER -> 0xff236c
        Tower.PLASMA -> 0xff5523
    }
    val rim=if(kind.era<2) BRASS else PEARL
    when(kind) {
        Tower.ARCHER -> {
            tube(0,0,0,62,56,13,BARK,8)
            tube(0,12,0,58,50,8,OAK,8)
            radial(4) {
                rod(v(-32,14,32),v(-24,92,24),10,OAK,8)
                rod(v(-31,20,30),v(24,83,24),5,BARK)
                rod(v(31,20,30),v(-24,83,24),5,BARK)
                block(0,24,33,19,45,4,trim)
                block(0,62,34,40,6,6,BRASS)
                jewel(0,39,37,5,14,SUN)
            }
            tube(0,75,0,38,61,17,0x066e63,8)
            tube(0,91,0,61,56,10,BRASS,8)
        }
        Tower.SLINGER -> {
            block(0,14,0,92,32,89,BARK)
            for(s in listOf(-1,1)) {
                rod(v(41*s,27,-37),v(24*s,100,0),12,OAK)
                rod(v(41*s,27,37),v(24*s,100,0),12,OAK)
                for(z in listOf(-28,28)) {
                    rod(v(41*s,26,z),v(57*s,26,z),26,BARK,26,10)
                    rod(v(57*s,26,z),v(60*s,26,z),21,OAK,21,10)
                    rod(v(60*s,26,z),v(65*s,26,z),10,BRASS)
                }
                block(0,38,36*s,30,35,6,RUBY)
                block(0,58,39*s,32,6,5,SUN)
            }
            tube(0,81,0,35,53,20,OAK,8)
        }
        Tower.SNARE -> {
            tube(0,0,0,62,49,22,0x295a53,7)
            radial(5) {
                rod(v(0,6,52),v(10,83,17),13,OAK,8)
                rod(v(10,83,17),v(24,112,41),9,BARK,2)
                rod(v(0,35,37),v(-30,56,50),13,JADE,1,5)
                rod(v(0,42,37),v(22,79,51),12,0x8dcd41,1,5)
            }
            tube(0,22,0,20,28,63,TURQUOISE or GLOW,7)
            tube(0,76,0,31,42,26,BARK,9)
        }
        Tower.CROSSBOW -> {
            tube(0,0,0,62,58,19,IRON,8)
            tube(0,16,0,55,42,70,0xb7afbe,8)
            radial(8) { i ->
                block(0,21,48,if(i%2==0) 16 else 7,56,7,if(i%2==0) RUBY else STEEL)
                block(0,85,51,22,31,14,STONE)
                block(0,111,51,23,6,16,IVORY)
                if(i%2==0) jewel(0,37,54,7,21,SUN)
            }
            tube(0,72,0,46,61,15,STEEL,8)
            tube(0,86,0,59,57,15,STONE,8)
        }
        Tower.FROST -> {
            tube(0,0,0,63,51,17,0x315299,6)
            tube(0,15,0,42,27,80,0x83ddff,6)
            radial(6) { i ->
                val height=if(i%2==0) 87 else 61
                rod(v(0,11,40),v(0,height,53),17,0x3886ea,9,5)
                jewel(0,height-20,53,14,50,SKY)
                rod(v(0,12,39),v(0,72,22),8,PEARL,3,5)
            }
            tube(0,85,0,26,44,16,PEARL,6)
        }
        Tower.POISON -> {
            tube(0,0,0,58,54,18,0x422957,9)
            oval(0,53,0,50,46,50,0x724188,10)
            radial(6) { i ->
                rod(v(0,10,53),v(0,55,46),9,0x392547,6)
                oval(0,56,46,8,19,7,LIME or GLOW,6,4)
                if(i%2==1) {
                    rod(v(0,16,55),v(0,78,59),6,BRASS)
                    tube(0,70,59,11,13,13,IRON,7)
                    oval(0,85,59,9,7,9,LIME or GLOW,6,4)
                }
            }
            tube(0,83,0,41,38,18,BRASS)
        }
        Tower.TESLA -> {
            tube(0,0,0,60,55,15,IRON,10)
            tube(0,11,0,38,24,84,BLUE,10)
            for(i in 0..4) tube(0,21+i*14,0,40-i*3,40-i*3,7,BRASS)
            radial(3) {
                tube(0,8,46,15,12,54,STEEL,8)
                for(j in 0..2) tube(0,22+j*11,46,16,15,4,SKY or LIT,8)
                oval(0,67,46,13,13,13,BRASS,8,4)
            }
            tube(0,85,0,30,36,16,IRON)
        }
        Tower.PULSE -> {
            tube(0,0,0,66,54,20,DARK)
            tube(0,19,0,49,43,63,AMBER,8)
            radial(6) {
                rod(v(0,54,25),v(0,54,55),10,IRON,25,9)
                rod(v(0,54,54),v(0,54,60),25,BRASS,24,9)
                rod(v(0,54,60),v(0,54,61),19,DARK)
                oval(0,54,63,11,11,6,AMBER or LIT)
            }
            tube(0,78,0,56,39,23,IRON)
        }
        Tower.RAIL -> {
            block(0,0,0,105,24,96,IRON)
            block(0,21,0,72,70,65,0x236688)
            radial(4) {
                block(0,31,35,43,52,10,PEARL)
                for(i in 0..2) block(0,39+12*i,42,33,7,4,DARK)
                rod(v(38,10,38),v(29,91,29),11,STEEL)
                rod(v(41,15,41),v(34,84,34),6,SKY or LIT)
            }
            tube(0,84,0,51,45,17,DARK,8)
        }
        Tower.GRAVITY -> {
            tube(0,0,0,61,49,17,0x372452,9)
            tube(0,17,0,47,38,6,VIOLET or LIT,9)
            jewel(0,19,0,31,82,VIOLET)
            radial(3) {
                rod(v(0,7,53),v(0,59,51),14,IRON,11,5)
                rod(v(0,59,51),v(0,98,30),11,PEARL,8,5)
                rod(v(0,35,61),v(0,70,55),5,0xf180ff or LIT)
            }
            tube(0,89,0,31,44,13,0x4c3280,8)
        }
        Tower.LASER -> {
            tube(0,0,0,64,51,20,DARK,6)
            tube(0,18,0,47,30,78,0x862140,6)
            radial(6) {
                rod(v(0,10,51),v(0,85,32),13,IRON,9,5)
                rod(v(0,22,61),v(0,81,41),4,0xff376d or LIT)
                rod(v(0,45,48),v(0,108,58),9,BRASS,1,5)
            }
            tube(0,87,0,43,32,15,BRASS,6)
        }
        Tower.PLASMA -> {
            tube(0,0,0,65,55,18,IRON,8)
            tube(0,13,0,42,30,81,AMBER or LIT,10)
            radial(4) {
                block(0,17,42,46,57,23,PEARL)
                block(0,50,53,46,13,7,0xf54c27)
                block(0,23,55,27,19,5,DARK)
                for(j in -1..1) block(j*8,26,59,4,12,4,AMBER or LIT)
            }
            tube(0,73,0,60,37,28,DARK,8)
        }
    }
    tube(0,99,0,39,37,5,rim,10)
    if(level>=2) tube(0,5,0,64,64,6,trim or GLOW,12)
    if(level>=3) tube(0,89,0,51,49,6,rim,12)
    if(level>=4) radial(4) { jewel(0,4,62,9,29,trim) }
    if(level>=5) radial(6) { block(0,89,49,11,13,6,trim or GLOW) }
    if(level>=6) radial(4) { rod(v(0,8,60),v(0,46,69),8,rim,2,6) }
}

internal fun Sculpt.crest(path:Branch,rank:Int) {
    val color=path.color and 0xffffff
    tube(0,12,0,66,66,4,color or LIT,12)
    val h=34+rank*11
    for(s in listOf(-1,1)) group(s*62,10,0) {
        rod(v(0,0,0),v(0,h,0),7,IRON,5)
        tube(0,h-8,0,10,12,9,BRASS,7)
        when(path) {
            Branch.AREA -> {
                oval(0,h+11,0,14,14,14,AMBER or GLOW)
                for(i in -1..1) rod(v(0,h+12,0),v(i*10,h+34-abs(i)*9,0),7,SUN or LIT,0,5)
            }
            Branch.SLOW -> {
                jewel(0,h,0,13,42,SKY)
                rod(v(0,h,0),v(s*18,h+26,0),8,0x46c6ff,0,5)
            }
            Branch.PIERCE -> {
                rod(v(0,h,0),v(0,h+44,0),10,VIOLET,1,4)
                rod(v(0,h+22,0),v(0,h+48,0),8,color or LIT,0,4)
            }
        }
        repeat(rank) { tube(0,10+it*12,0,8,8,5,color or GLOW,7) }
    }
    if(rank==MAX_UPGRADES) {
        joint=7
        radial(5) { jewel(0,56,79,6,20,color or LIT) }
    }
}
