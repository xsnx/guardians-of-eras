package com.example.tower_game

import kotlin.math.hypot
import kotlin.math.roundToInt

// Waypoints and pads are local to a 561 x 701 tile in the illustrated atlases.
// Sample the curves at unit distance so movement speed is independent of map scale.
internal class Region(
    val scale: Float, val first: Int, val coins: Int,
    pads: List<Pair<Int,Int>>,
    ridges: Set<Int>, lookouts: Set<Int>,
    vararg approaches: List<Pair<Int,Int>>,
    shared: List<Pair<Int,Int>> = emptyList(),
    bonuses: Map<Int,Terrain> = emptyMap()
) {
    val terrain = ridges.associateWith { Terrain.RIDGE } + lookouts.associateWith { Terrain.LOOKOUT } + bonuses
    private val unit = scale * 2
    val slots = pads.map { (x,y) -> Point(x*unit,y*unit) }
    val roads = approaches.map { approach ->
        val points = approach + shared
        buildList {
            for (i in 1 until points.size) {
                val (x,y) = points[i-1]
                val dx = points[i].first - x
                val dy = points[i].second - y
                val length = (hypot(dx.toFloat(),dy.toFloat()) * unit).roundToInt()
                for (s in 0 until length) {
                    val t = s.toFloat() / length
                    add(Point((x+dx*t)*unit,(y+dy*t)*unit))
                }
            }
        }
    }
}

internal object Regions {
    // Both lanes pass through the nine altars, then split around the gardens.
    // Slot order is part of every saved campaign.
    private val west = listOf(
        -18 to 116, 117 to 116, 134 to 119, 150 to 127, 161 to 140,
        165 to 155, 162 to 169, 153 to 182, 138 to 193, 100 to 209,
        83 to 221, 72 to 236, 70 to 253, 76 to 270, 91 to 284,
        106 to 290, 122 to 290, 139 to 282, 153 to 267, 166 to 250,
        181 to 239, 197 to 235, 213 to 237, 229 to 247, 238 to 261,
        241 to 279, 241 to 417, 238 to 436, 229 to 450, 214 to 461,
        198 to 464, 182 to 461, 168 to 451, 152 to 428, 139 to 413,
        124 to 405, 108 to 404, 91 to 409, 76 to 422, 69 to 440,
        72 to 458, 83 to 474, 100 to 486, 158 to 517, 195 to 534,
        214 to 539, 242 to 548, 261 to 558, 275 to 573
    )
    private val garden = listOf(
        100 to 78, 183 to 82, 110 to 156, 216 to 170, 113 to 250,
        105 to 350, 113 to 447, 163 to 489, 90 to 532, 191 to 580
    )
    private fun mirror(points: List<Pair<Int,Int>>) = points.map { (x,y) -> 560-x to y }

    val temple = Region(1.68f, 0, 225,
        listOf(280 to 505,
            280 to 275, 280 to 350, 280 to 425,
            202 to 275, 358 to 275, 202 to 350, 358 to 350, 202 to 425, 358 to 425
        ) + garden + mirror(garden),
        emptySet(), emptySet(), west, mirror(west),
        shared = listOf(280 to 590, 280 to 623),
        bonuses = (1..3).associateWith { Terrain.ALTAR } + (4..9).associateWith { Terrain.TERRACE }
    )

    // The central pass is much shorter. Only the final stretch is shared.
    val stormgate = Region(1.65f, 9, 180,
        listOf(150 to 114,338 to 122, 214 to 194,402 to 172,
            111 to 239,340 to 231,451 to 238, 88 to 346,212 to 338,
            329 to 339,463 to 351, 209 to 413,337 to 412, 153 to 492,398 to 480,
            217 to 529,334 to 529),
        setOf(0,3,7,10),setOf(2,5,11,12),
        listOf(-20 to 101,56 to 124,82 to 137,97 to 155,97 to 172,
            81 to 191,55 to 212,43 to 231,43 to 249,56 to 268,83 to 282,
            133 to 307,153 to 323,163 to 347,158 to 367,144 to 394,
            144 to 411,155 to 426,177 to 443,229 to 474),
        listOf(269 to -20,280 to 10,283 to 42,270 to 118,272 to 150,
            283 to 220,280 to 253,266 to 330,268 to 372,275 to 423,275 to 478),
        listOf(581 to 101,507 to 123,475 to 141,460 to 158,460 to 173,
            479 to 193,503 to 213,516 to 235,514 to 253,501 to 269,
            467 to 286,423 to 305,401 to 320,389 to 342,390 to 363,
            407 to 394,408 to 412,398 to 427,369 to 446,314 to 476),
        shared=listOf(275 to 504,274 to 548)
    )

    val autumn = Region(1.25f, 4, 140,
        listOf(172 to 105,345 to 103, 133 to 223,257 to 224,390 to 224,
            135 to 357,265 to 352,408 to 355,205 to 491,356 to 496,426 to 110),
        setOf(5,9),setOf(2,7),
        listOf(-20 to 135,33 to 151,84 to 160,393 to 160,444 to 166,479 to 183,
            496 to 212,491 to 240,465 to 266,421 to 282,161 to 283,107 to 293,
            66 to 319,50 to 349,51 to 381,69 to 408,106 to 423,161 to 429,
            400 to 426,445 to 432,478 to 449,490 to 477,485 to 516,463 to 553)
    )

    val ice = Region(1.28f, 6, 140,
        listOf(308 to 162,444 to 161,161 to 246,272 to 260,384 to 261,
            181 to 363,292 to 364,403 to 363, 147 to 474,259 to 475,385 to 474,
            268 to 595,362 to 590),
        setOf(2,7),setOf(5,10),
        listOf(581 to 110,326 to 108,286 to 114,256 to 129,240 to 151,241 to 177,
            259 to 199,289 to 211,332 to 216,392 to 214,422 to 224,443 to 244,
            446 to 267,424 to 293,386 to 306,181 to 308,132 to 315,107 to 332,
            93 to 357,99 to 384,126 to 405,165 to 416,207 to 420,393 to 419,
            432 to 430,459 to 452,464 to 478,449 to 505,419 to 521,370 to 528,
            261 to 527,218 to 535,191 to 550,148 to 586,114 to 601)
    )

    val dunes = Region(1.28f, 4, 150,
        listOf(130 to 193,236 to 171,334 to 171,398 to 240,407 to 340,
            352 to 435,247 to 463,151 to 416,134 to 337,
            109 to 554,214 to 610,326 to 598,458 to 503),
        setOf(2,6),setOf(0,8),
        listOf(-20 to 96,37 to 120,80 to 132,126 to 131,241 to 114,310 to 114,
            366 to 128,409 to 154,451 to 195,478 to 250,491 to 304,488 to 351,
            475 to 401,449 to 445,409 to 482,363 to 511,307 to 532,253 to 541,
            195 to 536,144 to 519,100 to 491,70 to 455,54 to 412,57 to 363,
            78 to 313,115 to 273,166 to 244,219 to 226,273 to 225,318 to 236,
            340 to 259,342 to 289,324 to 315)
    )

    val amethyst = Region(1.32f, 5, 145,
        listOf(135 to 135,217 to 117,331 to 171,444 to 175,
            149 to 237,254 to 233,153 to 331,268 to 331,387 to 331,
            137 to 437,260 to 435,373 to 436, 202 to 556,326 to 558),
        setOf(6,11),setOf(1,8),
        listOf(581 to 65,531 to 94,499 to 108,456 to 111,321 to 111,
            284 to 118,263 to 134,253 to 172,231 to 186,204 to 191,120 to 191,
            88 to 199,64 to 216,54 to 242,62 to 265,86 to 278,132 to 285,
            431 to 281,465 to 288,488 to 304,493 to 332,478 to 358,449 to 374,
            406 to 381,154 to 381,109 to 389,80 to 405,65 to 435,74 to 461,
            101 to 480,144 to 489,395 to 490,435 to 498,462 to 516,474 to 552,464 to 593)
    )

    val lagoon = Region(1.46f, 7, 205,
        listOf(89 to 176,217 to 153,347 to 151,501 to 176,159 to 277,
            324 to 364,370 to 268,230 to 281,195 to 413, 333 to 490,
            170 to 525,307 to 581,95 to 335,281 to 176),
        setOf(1,2),setOf(5,10),
        listOf(-20 to 106,42 to 115,104 to 104,146 to 111,163 to 128,155 to 150,
            132 to 174,132 to 192,151 to 206,219 to 218,256 to 228,282 to 245),
        listOf(581 to 106,519 to 114,476 to 106,448 to 115,435 to 133,440 to 151,
            458 to 176,456 to 192,439 to 204,383 to 213,341 to 221,312 to 240),
        shared=listOf(294 to 262,293 to 309,281 to 331,250 to 346,187 to 357,
            149 to 371,118 to 392,107 to 418,119 to 445,148 to 460,212 to 475,
            247 to 494,262 to 520,256 to 547,231 to 571,194 to 584,145 to 604)
    )

    val ember = Region(1.5f, 4, 215,
        listOf(62 to 155,200 to 168,350 to 168,486 to 161,196 to 307,346 to 304,
            107 to 294,324 to 391, 213 to 422,116 to 532,345 to 493,273 to 201),
        setOf(1,2,8),setOf(5,7),
        listOf(-20 to 108,36 to 114,95 to 107,131 to 116,146 to 134,135 to 154,
            102 to 177,94 to 199,107 to 216,140 to 226,196 to 235,234 to 249),
        listOf(581 to 104,519 to 114,457 to 106,420 to 114,404 to 133,
            416 to 152,447 to 171,460 to 195,447 to 214,408 to 225,343 to 232,304 to 246),
        shared=listOf(274 to 279,279 to 319,266 to 345,240 to 363,174 to 380,
            137 to 398,116 to 420,115 to 447,136 to 466,216 to 483,254 to 500,
            279 to 531,280 to 563,265 to 583)
    )

    val sakura = Region(1.45f, 6, 195,
        listOf(69 to 159,192 to 115,302 to 114,463 to 173,133 to 222,
            304 to 237,169 to 346, 248 to 285,260 to 362,378 to 377,
            135 to 486,257 to 487,352 to 509,488 to 463,342 to 592),
        setOf(4,12),setOf(5,8,13),
        listOf(-20 to 115,43 to 121,90 to 110,122 to 116,136 to 130,126 to 154,
            135 to 167,180 to 179,207 to 191),
        listOf(581 to 115,513 to 121,457 to 111,424 to 120,404 to 138,
            383 to 159,343 to 169,286 to 172,246 to 185),
        shared=listOf(222 to 210,218 to 241,200 to 263,166 to 280,122 to 299,
            92 to 321,79 to 348,86 to 384,110 to 404,144 to 418,200 to 424,
            302 to 429,352 to 442,388 to 462,410 to 482,418 to 510,413 to 543,417 to 571)
    )

    val moon = Region(1.55f, 12, 225,
        listOf(73 to 155,208 to 141,349 to 141,492 to 159,169 to 222,367 to 216,
            82 to 299,226 to 300,295 to 297,469 to 295,191 to 390,336 to 389,
            194 to 515,332 to 513,96 to 470,436 to 463),
        setOf(4,5,12,13),setOf(7,8,10,11),
        listOf(-20 to 113,45 to 119,103 to 111,127 to 121,144 to 143,141 to 163,
            118 to 181,93 to 197,82 to 222,93 to 244,120 to 258,153 to 276,
            170 to 302,157 to 328,127 to 355,114 to 380,119 to 405,146 to 427,
            210 to 451,242 to 467),
        listOf(581 to 109,513 to 117,458 to 111,431 to 121,416 to 140,427 to 163,
            452 to 178,470 to 201,462 to 223,440 to 238,392 to 251,357 to 272,
            346 to 293,361 to 317,395 to 340,416 to 367,414 to 395,391 to 423,
            350 to 440,298 to 458),
        shared=listOf(264 to 485,258 to 521,265 to 577)
    )
}
