package com.example.tower_game

// Three opposing pairs of legs move in alternating tripods.
internal fun Sculpt.scarab() {
    val shell = 0x008f97
    val gem = 0x41ffe1 or LIT
    for (s in listOf(-1, 1)) {
        for (i in -1..1) {
            joint = if ((i == 0) == (s < 0)) 1 else 2
            val knee = v(s*40, 31, 24*i)
            rod(v(s*18, 24, 14*i), knee, 6, DARK, 5)
            rod(knee, v(s*50, 2, 35*i), 6, BRASS, 1)
        }
        joint = 0
        oval(15*s, 38, -7, 18, 26, 38, shell, 9)
        rod(v(s*13, 30, 34), v(s*28, 27, 55), 7, BRASS, 2)
        rod(v(s*28, 27, 54), v(s*16, 29, 66), 4, SUN, 0)
    }
    oval(0, 27, 0, 33, 17, 44, DARK)
    oval(0, 34, 30, 23, 18, 18, 0x30356d)
    oval(0, 39, -7, 6, 25, 39, BRASS)
    oval(0, 44, 13, 33, 15, 11, BRASS)
    oval(0, 54, 15, 10, 10, 10, gem, 6, 4)
    for (s in listOf(-1, 1)) oval(s*11, 37, 45, 5, 4, 3, gem)
    rod(v(0, 42, 39), v(0, 55, 55), 9, BRASS, 5)
    rod(v(0, 55, 55), v(0, 79, 48), 6, SUN, 0)
}

internal fun Sculpt.shaman() {
    val cloak = 0x047451
    val mint = 0x5dffa4 or LIT
    for (s in listOf(-1, 1)) {
        joint = if (s < 0) 1 else 2
        rod(v(10*s, 31, 0), v(10*s, 8, 0), 8, DARK, 6)
        oval(10*s, 7, 4, 9, 8, 11, BARK, 7, 4)
        joint = if (s < 0) 3 else -3
        rod(v(14*s, 54, 0), v(30*s, 40, 12), 10, cloak, 13)
        oval(31*s, 40, 15, 9, 9, 9, BRASS)
        if (s > 0) {
            rod(v(35, 10, 16), v(39, 81, 16), 3, BARK)
            for (i in listOf(-1,1)) rod(v(39, 73, 16), v(39+13*i, 92, 16), 5, BRASS, 1)
            oval(39, 92, 16, 10, 16, 10, mint, 5, 4)
        }
    }
    joint = 0
    tube(0, 14, 0, 28, 15, 46, cloak, 9, .8f)
    tube(0, 16, 0, 28, 27, 4, BRASS, 9, .8f)
    tube(0, 37, 0, 23, 21, 6, BARK, 9, .8f)
    oval(0, 65, -2, 26, 30, 24, cloak, 10, 6)
    oval(0, 67, 14, 21, 22, 12, DARK)
    for (s in listOf(-1, 1)) {
        oval(s*9, 67, 25, 4, 6, 2, mint)
        rod(v(s*18, 83, -1), v(s*32, 99, -7), 7, IVORY, 4)
        rod(v(s*32, 98, -7), v(s*28, 113, -5), 4, SUN, 0)
        rod(v(s*19, 53, 14), v(0, 43, 19), 3, SUN)
    }
    tube(0, 80, 0, 28, 26, 6, BRASS, 10, .93f)
    oval(0, 84, 26, 6, 9, 5, mint, 5, 4)
    joint = 8
    oval(-34, 63, 18, 8, 11, 8, mint, 6, 4)
    joint = 0
}

internal fun Sculpt.titan() {
    val hot = 0xff631c or LIT
    val iron = 0x472640
    val plate = 0xbb2c24
    for (s in listOf(-1, 1)) {
        joint = if (s < 0) 1 else 2
        tube(17*s, 6, 0, 15, 12, 31, iron, 7)
        tube(17*s, 14, 0, 16, 16, 6, hot, 7)
        block(17*s, 1, 6, 30, 12, 34, iron)
        joint = if (s < 0) 3 else -3
        rod(v(s*38, 63, 0), v(s*48, 23, 6), 13, hot, 15)
        oval(41*s, 65, 0, 23, 20, 25, plate)
        tube(41*s, 58, 0, 24, 24, 6, BRASS, 8)
        rod(v(s*44, 76, 0), v(s*60, 101, -5), 10, SUN, 0)
        tube(s*48, 15, 6, 18, 19, 26, iron, 7)
        tube(s*48, 34, 6, 20, 20, 6, BRASS, 7)
        for (i in -1..1) block(s*48+i*9, 16, 22, 5, 12, 4, hot)
    }
    joint = 0
    tube(0, 23, 0, 26, 39, 47, iron, 8, .76f)
    tube(0, 30, 0, 30, 32, 7, BRASS, 8, .79f)
    oval(0, 53, 23, 17, 17, 8, plate)
    oval(0, 53, 29, 11, 13, 6, hot, 6, 4)
    oval(0, 53, 34, 5, 8, 4, 0xffed86 or LIT, 6, 4)
    tube(0, 65, 0, 24, 19, 31, plate, 8)
    block(0, 73, 19, 40, 14, 10, iron)
    for (s in listOf(-1, 1)) {
        rod(v(s*5, 78, 25), v(s*16, 82, 25), 3, hot)
        rod(v(s*15, 88, 0), v(s*28, 114, -8), 9, BRASS, 1)
        rod(v(s*12, 58, -16), v(s*19, 102, -35), 11, iron, 7)
        rod(v(s*19, 99, -34), v(s*21, 111, -38), 8, hot, 5)
    }
    block(0, 66, 23, 6, 32, 6, BRASS)
}
