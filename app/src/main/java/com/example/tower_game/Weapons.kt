package com.example.tower_game

import kotlin.math.*

// The moving parts share their animation channels with scene_vert.glsl.
internal fun Sculpt.turret(kind:Tower) {
    val iron=0x323457
    val sky=0x65edff
    val pearl=0xfaf3ff
    val flame=0xff6722
    val lime=0x9dfa33
    val violet=0x9744ed
    tube(0,103,0,35,30,10,iron,10)
    when(kind) {
        Tower.ARCHER -> {
            // Winged falcon guard with a drawn longbow.
            oval(0,133,0,21,24,16,0x08796a)
            tube(0,122,0,22,22,6,BRASS,8)
            oval(0,162,0,24,22,23,0xffbd81)
            oval(0,168,-7,26,27,24,0x058c69)
            tube(0,174,0,30,20,13,0x1ac07a)
            rod(v(0,183,0),v(-8,203,-16),17,0x087455,1)
            rod(v(7,180,4),v(19,206,1),6,RUBY,1)
            for(s in listOf(-1,1)) group(0,0,0) {
                for(i in 0..2) rod(v(13*s,137-i*6,-8),v((48-6*i)*s,170-16*i,-27),9,if(i==2) SUN else pearl,1,5)
                oval(9*s,164,21,3,5,3,DARK)
                oval(19*s,145,3,11,9,10,BRASS)
                if(s==1) joint=13
                rod(v(15*s,140,0),v(12*s,143,23),8,OAK)
                oval(12*s,143,23,8,8,8,0xffbb7d)
            }
            rod(v(-18,112,23),v(-14,143,39),4,BRASS)
            rod(v(-14,143,39),v(-18,176,23),4,BRASS)
            joint=13
            rod(v(-18,112,23),v(8,143,18),1,IVORY)
            rod(v(-18,176,23),v(8,143,18),1,IVORY)
            joint=14
            rod(v(5,143,18),v(-9,143,60),2,IVORY)
            rod(v(-9,143,58),v(-12,143,72),6,SUN,0,4)
        }
        Tower.SLINGER -> {
            for(s in listOf(-1,1)) {
                rod(v(s*23,108,-18),v(s*23,146,0),8,OAK)
                rod(v(s*23,108,18),v(s*23,146,0),8,OAK)
                oval(s*26,146,0,10,10,10,BRASS)
                block(s*23,110,23,13,18,9,RUBY)
            }
            rod(v(-38,146,0),v(38,146,0),6,BARK)
            joint=11
            rod(v(0,111,41),v(0,171,-36),9,OAK)
            block(0,108,35,26,21,21,iron)
            tube(0,164,-35,14,30,14,BRASS,10)
            joint=16
            oval(0,185,-35,24,22,22,iron,8,5)
            tube(0,182,-35,24,23,7,flame or LIT,8)
            oval(0,195,-26,14,10,14,flame or GLOW,6,3)
        }
        Tower.SNARE -> {
            tube(0,107,0,29,21,33,0x006051,7)
            for(s in listOf(-1,1)) {
                rod(v(0,116,0),v(42*s,149,0),13,BARK,10)
                rod(v(42*s,149,0),v(58*s,199,-9),10,IVORY,2)
                oval(44*s,156,0,12,10,11,BRASS)
                oval(48*s,170,-4,9,8,9,TURQUOISE or GLOW)
            }
            for(i in -2..2) {
                rod(v(i*18,150,0),v(i*21,185,-7),1.6f,SUN)
                rod(v(-46-i*3,168+i*8,-3-i),v(46+i*3,168+i*8,-3-i),1.6f,IVORY)
            }
            joint=8
            oval(0,149,9,16,15,16,0x0ec594 or GLOW)
            oval(0,150,22,7,7,6,0xc0ff80 or LIT)
        }
        Tower.CROSSBOW -> {
            block(0,110,0,37,22,109,OAK)
            for(s in listOf(-1,1)) group(0,0,0) {
                block(s*17,129,0,6,10,102,BRASS)
                rod(v(0,130,38),v(53*s,130,19),10,RUBY,6)
                rod(v(53*s,130,19),v(72*s,130,-9),7,BRASS,3)
                rod(v(46*s,130,17),v(70*s,155,28),8,IVORY,1,5)
                joint=15
                rod(v(72*s,130,-9),v(0,135,-43),1.7f,IVORY)
                joint=14
                rod(v(s*8,140,-44),v(s*8,140,60),4,IVORY)
                rod(v(s*8,140,47),v(s*8,140,77),9,STEEL,0,4)
            }
        }
        Tower.POISON -> {
            oval(0,132,0,47,32,47,iron,10)
            tube(0,145,0,47,48,9,BRASS)
            tube(0,153,0,41,40,4,lime or LIT)
            for(s in listOf(-1,1)) {
                oval(46*s,138,0,10,11,10,BRASS)
                rod(v(0,141,3),v(s*43,187,-20),5,IVORY)
            }
            oval(0,133,44,17,14,9,IVORY)
            for(s in listOf(-1,1)) oval(s*7,135,51,5,5,3,DARK)
            block(0,116,46,16,8,8,IVORY)
            joint=7
            for(i in 0..5) oval(cos(i*2.4f)*21,157+i*8,sin(i*2.4f)*21,10-i,10-i,10-i,lime or GLOW)
        }
        Tower.FROST -> {
            tube(0,109,0,22,38,12,BRASS,6)
            joint=6
            tube(0,119,0,1,28,47,0x147ef0,6)
            tube(0,166,0,28,0,45,sky or GLOW,6)
            for(i in 0..5) group(0,0,0,1f,TAU*i/6) {
                rod(v(0,122,24),v(0,163,49),11,0x4bbcff,1,5)
                rod(v(0,135,31),v(0,166,36),6,pearl,0,4)
            }
        }
        Tower.TESLA -> {
            tube(0,110,0,16,11,60,sky or LIT)
            for(i in 0..3) tube(0,115+i*13,0,28-i*3,28-i*3,7,BRASS)
            for(s in listOf(-1,1)) {
                rod(v(s*12,114,0),v(s*43,131,0),8,STEEL)
                rod(v(s*43,131,0),v(s*43,169,0),9,BRASS,6)
                oval(s*43,171,0,10,10,10,sky or LIT)
            }
            joint=8
            oval(0,182,0,23,23,23,0x1dbaff or GLOW,10)
            oval(-5,191,16,9,10,7,pearl or LIT)
            for(s in listOf(-1,1)) {
                rod(v(s*43,171,0),v(s*29,184,0),2,sky or LIT)
                rod(v(s*29,184,0),v(s*15,171,0),2,sky or LIT)
            }
        }
        Tower.PULSE -> {
            tube(0,110,0,30,14,34,flame)
            for(i in 0..2) tube(0,119+i*15,0,41-i*7,43-i*7,7,BRASS)
            joint=8
            oval(0,169,0,19,19,19,SUN or LIT)
            joint=6
            hoop(43,165,.81f,4,flame or LIT)
            hoop(43,165,-.81f,4,SUN)
        }
        Tower.RAIL -> {
            block(0,113,-10,61,44,51,iron)
            for(s in listOf(-1,1)) {
                block(s*22,126,15,22,32,127,pearl)
                block(s*22,135,20,25,11,120,0x156493)
                block(s*22,127,70,25,34,18,DARK)
                block(s*10,137,19,5,8,122,sky or LIT)
                for(i in 0..3) block(s*27,159,-34+i*17,11,9,9,STEEL)
            }
            rod(v(0,142,-33),v(0,142,78),6,sky or LIT)
        }
        Tower.GRAVITY -> {
            tube(0,109,0,37,28,9,violet or GLOW)
            oval(0,162,0,32,32,32,0x140c29,14,8)
            joint=6
            hoop(48,162,.64f,6,0xbb44fe or LIT)
            hoop(49,162,-.64f,3,0xff9aff or LIT)
            for(i in -1..1) oval(i*49,162,0,7,8,7,pearl or LIT)
        }
        Tower.LASER -> {
            tube(0,108,0,23,15,41,iron,7)
            hoop(43,157,1.5708f,6,BRASS)
            for(i in 0..11) {
                val a=TAU*i/12
                rod(v(40*cos(a),157+40*sin(a),0),v(57*cos(a),157+57*sin(a),0),7,SUN,0,5)
            }
            oval(0,157,-9,29,29,31,iron)
            rod(v(0,157,0),v(0,157,53),21,0xad1744,14)
            rod(v(0,157,38),v(0,157,52),19,BRASS)
            oval(0,157,54,13,13,10,0xff1666 or LIT)
            oval(0,157,62,7,7,5,pearl or LIT)
        }
        Tower.PLASMA -> {
            oval(0,141,0,42,37,42,DARK)
            for(s in listOf(-1,1)) {
                block(s*40,118,-9,30,51,60,pearl)
                block(s*40,119,22,29,47,7,iron)
                for(j in 0..1) rod(v(s*40,133+19*j,24),v(s*40,133+19*j,40),10,flame or GLOW,2,6)
                rod(v(s*36,149,-23),v(s*43,191,-42),10,flame,1,4)
            }
            rod(v(0,146,1),v(0,153,58),29,STEEL,22)
            for(i in 0..2) rod(v(0,148+2*i,24+i*12),v(0,149+2*i,30+i*12),28-i*2,BRASS)
            oval(0,154,58,21,21,17,flame or LIT)
            oval(0,154,69,13,13,10,SUN or LIT)
        }
    }
}
