package com.example.tower_game

import kotlin.math.*

// Faces +Z at rest. The rig bends legs from the hips and arms from the
// shoulders. Gaits are driven by distance travelled rather than time.
internal fun Sculpt.invader(kind:Mob) {
    when (kind) {
        Mob.BEETLE -> return scarab()
        Mob.SHAMAN -> return shaman()
        Mob.TITAN -> return titan()
        else -> Unit
    }
    if (kind==Mob.FOX || kind==Mob.WOLF) {
        val wolf=kind==Mob.WOLF
        val fur=if (wolf) 0x345389 else 0xd95117
        val bib=if (wolf) 0xc3f7ff else 0xffebcc
        oval(0,31,-5,18,17,36,fur,9)
        oval(0,31,16,16,16,17,bib)
        for (s in listOf(-1,1)) {
            for (end in listOf(-1,1)) {
                joint=if (s*end<0) 1 else 2
                val knee=v(11*s,19,18*end-7)
                rod(v(11*s,32,18*end),knee,9,fur,6)
                rod(knee,v(11*s,6,18*end),5,if(wolf) bib else BARK,4)
                oval(11*s,5,18*end+3,6,5,9,if(wolf) bib else BARK,6,3)
            }
        }
        joint=4
        if (wolf) {
            rod(v(0,33,-27),v(0,29,-55),9,fur,14)
            rod(v(0,29,-55),v(0,14,-77),14,bib,1)
        } else {
            rod(v(0,33,-27),v(0,49,-58),8,fur,16)
            rod(v(0,49,-58),v(0,68,-76),16,bib,1)
        }
        joint=0
        oval(0,46,26,24,21,21,fur,10,6)
        for (s in listOf(-1,1)) {
            rod(v(13*s,56,22),v(22*s,82,17),11,BARK,1)
            rod(v(13*s,55,26),v(20*s,76,23),9,fur,1)
            oval(10*s,48,44,4,6,3,DARK)
            oval(10*s-1,50,47,1.4,1.5,1.2,IVORY or LIT,5,3)
            rod(v(9*s,41,38),v(25*s,39,33),10,bib,2)
        }
        for (s in listOf(-1,1)) for (i in 0..2) {
            rod(v(12*s,39+6*i,25),v((24+i*2)*s,25+8*i,14-6*i),8,if (i==2) fur else bib,0,5)
        }
        oval(0,37,48,11,6,14,DARK)
        oval(0,42,49,12,7,14,bib)
        oval(0,45,61,6,4,4,DARK)
        if (wolf) {
            for (s in listOf(-1,1)) {
                rod(v(8*s,39,49),v(9*s,28,49),3,IVORY,0)
                rod(v(4*s,52,47),v(18*s,59,39),3,0x1c305e)
                oval(10*s,48,47,3,3,2,0x3dfaff or LIT)
                for (i in 0..2) {
                    rod(v(s*(9+5*i),48-6*i,6),v(s*(13+10*i),81-15*i,-22),12,
                        if (i==1) bib else 0x47d7ff or GLOW,0,5)
                }
            }
            rod(v(0,43,-9),v(0,65,-40),12,bib,0,5)
        } else tube(0,34,18,19,19,6,0xb12b59)
        return
    }
    val rock=kind==Mob.GOLEM
    val brute=kind==Mob.ORC
    val skin=when(kind) {
        Mob.GOLEM -> 0x605397
        Mob.ORC -> 0x739133
        else -> 0x9cad34
    }
    val armor=if (rock) 0x393363 else 0x553044
    val eye=if (rock) 0xff70ec or LIT else 0xffcb43 or LIT
    val body=if (rock) 34 else if (brute) 28 else 21
    val head=if (rock) 24 else 26
    for (s in listOf(-1,1)) {
        joint=if (s<0) 1 else 2
        val x=body*.49f*s
        rod(v(x,36,0),v(x,9,0),body*.39f,armor,body*.33f)
        if (rock) tube(x,14,0,12,12,4,eye,7)
        else {
            tube(x,12,0,body*.45f,body*.40f,12,if(brute) STEEL else BARK,7)
            tube(x,21,0,body*.45f,body*.45f,3,if(brute) BRASS else 0xcf9557,7)
        }
        oval(x,9,4,body*.44f,10,body*.55f,if (rock) skin else BARK,7,4)
        joint=if (s<0) 3 else -3
        val ax=(body+8)*s
        rod(v(ax,55,0),v(ax+s*5,33,8),body*.39f,skin,body*.32f)
        oval(ax,57,0,body*.58f,body*.52f,body*.62f,if (rock) skin else STEEL,7,4)
        if (rock || brute) {
            rod(v(ax,64,0),v(ax+11*s,84,1),10,if (rock) 0xc36bfd or GLOW else IVORY,1,5)
            if (rock) for(i in -1..1) rod(v(ax,60,i*9),v(ax+19*s,72-4*i,i*14),8,0x9656d3,0,5)
            else {
                tube(ax,54,0,18,18,4,BRASS,8)
                for(i in -1..1) rod(v(ax,55,9*i),v(ax+14*s,60,21*i),5,0x65514a,0,5)
            }
        }
        if(!rock) {
            rod(v(ax+s*2,46,5),v(ax+s*5,37,8),body*.42f,BARK,body*.45f)
            tube(ax+4*s,40,7,body*.43f,body*.44f,3,BRASS,8)
        }
        oval(ax+s*5,32,10,body*.44f,body*.46f,body*.49f,skin,7,4)
        if (rock) {
            tube(ax+4*s,40,7,16,14,5,eye,7)
        } else if (s==1) {
            rod(v(ax+6,21,6),v(ax+9,55,35),3,BARK)
            if (brute) {
                block(ax+9,48,34,24,16,9,STEEL)
                block(ax+18,47,34,7,18,11,IVORY)
            } else rod(v(ax+9,51,32),v(ax+12,68,49),7,IVORY,0,5)
        }
    }
    joint=0
    tube(0,26,0,body*.73f,body,32,armor,9,.78f)
    tube(0,32,0,body*.9f,body*.9f,7,if (rock) skin else BRASS,10,.84f)
    oval(0,51,body*.68f,body*.48f,13,7,if (rock) skin else RUBY,7,4)
    if (rock) {
        oval(0,53,24,10,13,8,eye,5,3)
        for (i in -1..1) rod(v(16*i,56,-20),v(24*i,99-10*abs(i),-21),12,0xbf55ff or GLOW,0,5)
    }
    if (!rock) {
        for (s in listOf(-1,1)) {
            rod(v(15*s,54,10),v(-14*s,32,16),4,BARK)
            rod(v(15*s,54,13),v(-14*s,32,19),1,0xd18c45)
        }
        joint=4
        for(i in -2..2) {
            val x=i*7
            val cloth=if(brute) 0x7d352b else if(i%2==0) 0xab2735 else 0xd63625
            quad(v(x-4,66,-12),v(x+4,66,-12),v(x+7,49,-29),v(x-7,49,-29),cloth)
            tri(v(x-7,49,-29),v(x+7,49,-29),v(x*1.6f,19+abs(i)*6,-58+abs(i)*8),cloth)
        }
        joint=0
    }
    oval(0,76,0,head,23,23,skin,10,6)
    if (rock) {
        block(0,65,16,38,19,11,armor)
    } else {
        oval(0,68,17,21,12,11,skin)
        rod(v(-10,67,26),v(10,67,26),1.6f,DARK)
        if (brute) {
            tube(0,83,0,28,21,14,STEEL,10)
            tube(0,82,0,29,29,5,BRASS,10)
            for(i in -2..2) {
                val plume=if(i%2==0) RUBY else 0x911d29
                rod(v(0,95,i*7),v(0,112-abs(i)*3,i*13-7),7,plume,4,6)
            }
            block(0,78,25,5,17,5,STEEL)
        } else {
            oval(0,80,-7,29,25,27,0x9c2026,10,6)
            tube(0,84,0,31,20,17,RUBY,10)
            rod(v(0,95,0),v(0,106,-26),17,0xab2025,2)
            rod(v(0,74,21),v(0,69,34),6,skin,2,6)
            for(s in listOf(-1,1)) rod(v(0,87,28),v(24*s,84,14),3,0x79192c)
        }
    }
    for (s in listOf(-1,1)) {
        if (!rock) {
            rod(v(s*18,78,0),v(s*43,92,-8),11,skin,1,6)
            rod(v(s*12,63,25),v(s*14,if(brute) 78 else 70,28),4,IVORY,0)
        }
        oval(s*10,78,21,7,6,4,DARK)
        oval(s*10,78,24,4,4,2,eye)
        rod(v(s*4,82,25),v(s*20,87,19),3,armor)
    }
}

internal fun Sculpt.pennant(x:Number,y:Number,z:Number,cloth:Int) {
    group(x,y,z) {
        rod(v(0,0,0),v(0,48,0),1.6f,BRASS)
        oval(0,49,0,3,4,3,SUN)
        joint=5
        for (i in 0..5) {
            val a=i*6
            val b=a+6
            val lo=if(i==5) 33 else 23
            quad(v(a,23,0),v(b,lo,0),v(b,43,0),v(a,43,0),if(i==0) SUN else cloth)
            quad(v(a,41,0),v(b,41,0),v(b,44,0),v(a,44,0),BRASS)
        }
    }
}

internal fun Sculpt.padModel() {
    tube(0,0,0,73,71,10,0x57414a,12,.77f)
    tube(0,9,0,69,67,7,0xd1afa0,12,.77f)
    tube(0,16,0,53,51,2,0x816458,12,.77f)
    for (i in 0..11) {
        val a=i*TAU/12
        group(60*sin(a),15,46*cos(a),1f,a) {
            block(0,0,0,24,6,12,if(i%2==0) 0xffdda3 else 0xebbf8d)
        }
    }
}
