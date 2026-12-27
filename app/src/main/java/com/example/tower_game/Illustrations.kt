package com.example.tower_game

// Row-major positions in the two 4 x 3 paintings. Keep independent of save ordinals.
internal val Tower.plate get() = when (this) {
    Tower.SLINGER -> 0
    Tower.SNARE -> 1
    Tower.ARCHER -> 2
    Tower.POISON -> 3
    Tower.FROST -> 4
    Tower.CROSSBOW -> 5
    Tower.PULSE -> 6
    Tower.TESLA -> 7
    Tower.RAIL -> 8
    Tower.PLASMA -> 9
    Tower.GRAVITY -> 10
    Tower.LASER -> 11
}

internal enum class Scenery {
    FIR, SPRUCE, OAK_TREE, PALMS, MAPLE, CHERRY, ROCKS, CRYSTALS, KEEP, TEMPLE, FOUNDATION, SANDSTONE
}

// Static illustrations have a footprint in the same depth and shadow pass as the
// moving 3D units. Encode UV in red/green, atlas index in blue and light in alpha.
private fun Sculpt.plate(index: Int, w: Float, h: Float, base: Float, light: Int,
                         building: Boolean, ground: Boolean = false) {
    val r = w * .5f
    val low = if (ground) 12f else 0f
    val high = if (ground) low else h / .78f
    val far = if (ground) base-h else base
    val bl = v(-r,low,base)
    val br = v(r,low,base)
    val tl = v(-r,high,far)
    val tr = v(r,high,far)
    val code = (light shl 24) or index
    val old = joint
    joint = if (building) 18 else 17
    fun corner(point: V, uv: Int) = vertex(project(point), v(0,1,0), code or uv)
    corner(bl,0x00ff00)
    corner(br,0xffff00)
    corner(tr,0xff0000)
    corner(bl,0x00ff00)
    corner(tr,0xff0000)
    corner(tl,0)
    joint = old
}

internal fun Sculpt.paintProp(kind: Scenery, width: Float, height: Float, base: Float, light: Int = 255) =
    plate(kind.ordinal,width,height,base,light,false,kind == Scenery.FOUNDATION)

internal fun Sculpt.paintTower(kind: Tower) = plate(kind.plate,171f,186f,35f,255,true)

internal fun Sculpt.groveTree(style: Int, field: Field, variant: Int) {
    val tree = when (style) {
        0 -> Scenery.FIR
        1 -> Scenery.SPRUCE
        2 -> when(field) {
            Field.SAKURA -> Scenery.CHERRY
            Field.AUTUMN, Field.TEMPLE, Field.STORMGATE -> Scenery.MAPLE
            else -> Scenery.OAK_TREE
        }
        3 -> Scenery.PALMS
        else -> Scenery.CRYSTALS
    }
    val width = when(style) { 0,1 -> 138f; 4 -> 103f; else -> 132f }
    val height = when(style) { 0,1 -> 156f; 4 -> 113f; else -> 135f }
    paintProp(tree,width,height,29f,210 + variant % 46)
}

// Weapon centers in the paintings, measured from the footprint. Damage and
// targeting still originate at the simulation's pad center.
internal val Fort.paintedSize get() =
    (if (terrain == Terrain.ALTAR || terrain == Terrain.TERRACE) .88f else .98f) + rank*.014f

internal fun Fort.emitter(): Point {
    val size=paintedSize
    fun offset(x:Int,y:Int) = Point(pos.x+x*size,pos.y-y*size)
    return when(type) {
        Tower.ARCHER -> offset(34,123)
        Tower.SLINGER -> offset(45,111)
        Tower.SNARE -> offset(0,116)
        Tower.CROSSBOW -> offset(65,118)
        Tower.POISON -> offset(0,115)
        Tower.FROST -> offset(0,115)
        Tower.TESLA -> offset(0,134)
        Tower.PULSE -> pos
        Tower.RAIL -> offset(68,109)
        Tower.PLASMA -> offset(44,115)
        Tower.GRAVITY -> offset(0,108)
        Tower.LASER -> offset(54,116)
    }
}
