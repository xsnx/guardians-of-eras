package com.example.tower_game

import kotlin.math.cos
import kotlin.math.sin

private const val JADE = 0x126568
private const val SANDSTONE = 0xe7a551

// The shrine sits north of the lanes. Its stairs point down the line of golden altars.
internal fun Sculpt.sunTemple(field: Field, painted: Boolean) {
    group(field.width/2, 0, field.height*.18f) {
        if (painted) {
            paintProp(Scenery.TEMPLE,315f,333f,99f)
            return@group
        }
        for (i in 0..3) {
            val size = 276 - 34*i
            block(0, i*22, 0, size, 22, size*.71f, if (i%2 == 0) SANDSTONE else JADE)
            block(0, i*22+17, 0, size+5, 6, size*.71f+4, IVORY)
        }
        for (i in 0..9) {
            block(0, i*9, 134-i*10, 78, 10, 12, if (i%2==0) IVORY else SANDSTONE)
            for (s in listOf(-1,1)) block(s*44,i*9,134-i*10,12,16,12,BRASS)
        }
        for (s in listOf(-1,1)) {
            for (z in listOf(-72,72)) beacon(s*112, 22, z)
            block(s*58,88,0,23,71,26,JADE)
            block(s*58,143,0,30,16,32,BRASS)
        }
        block(0,157,0,175,18,42,JADE)
        block(0,175,0,186,8,47,BRASS)
        // The disk faces the camera, with alternating long and short gold rays.
        val center = v(0,198,23)
        val facing = v(0,.62,.78)
        val up = v(0,.78,-.62)
        fun radial(a: Float) = v(cos(a),0,0) + up*sin(a)
        for (i in 0..15) {
            val a = TAU*i/16
            val tip = center + radial(a)*(if (i%2==0) 112f else 91f)
            val ridge = center + radial(a)*55f + facing*18f
            tri(center + radial(a-.17f)*49f, tip, ridge, SUN)
            tri(ridge, tip, center + radial(a+.17f)*49f, BRASS)
        }
        rod(center,center+facing*12f,62,BRASS,58,24)
        rod(center+facing*12f,center+facing*16f,52,JADE,51,24)
        rod(center+facing*16f,center+facing*22f,42,SUN,39,16)
        rod(center+facing*22f,center+facing*38f,33,0xff9421 or GLOW,12,10)
    }
    if (painted) return
    for ((slot,p) in field.pads.withIndex()) {
        val color = when (field.terrain(slot)) {
            Terrain.ALTAR -> SUN
            Terrain.TERRACE -> 0x42ffdb
            else -> continue
        }
        group(p.x,0,p.y) {
            tube(0,0,0,94,90,4,JADE,12,.76f)
            tube(0,4,0,89,87,3,BRASS,12,.76f)
            tube(0,7,0,84,82,2,color or GLOW,12,.76f)
            for (i in 0..7) {
                val a = TAU*i/8
                group(86*cos(a),5,65*sin(a),1f,-a) {
                    block(0,0,0,23,6,16,JADE)
                    oval(0,7,0,8,6,8,color or GLOW,4,2)
                }
            }
        }
    }
}

private fun Sculpt.beacon(x:Int,y:Int,z:Int) = group(x,y,z) {
    block(0,0,0,35,14,35,JADE)
    block(0,14,0,23,39,23,IVORY)
    block(0,53,0,34,10,34,BRASS)
    tube(0,63,0,13,9,23,0xff842d or GLOW,6)
    tube(0,86,0,9,0,18,SUN or LIT,6)
}
