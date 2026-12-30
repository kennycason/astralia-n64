package game.astra

// The rows between the surface and the courts are already allocated. Only
// connect these cells once all six crystals exist. The rest of the seed and
// the six district charts remain untouched.
internal object Empyrean {
    const val ZONE = Atlas.ZONES
    const val ENTRY = Atlas.SURFACE*Atlas.COLS+20
    const val SUMMIT = ENTRY+2*Atlas.COLS
    const val REST = SUMMIT+6
    const val HALL = SUMMIT+7
    const val HOME = SUMMIT+10
    // The eastern loop rejoins the second tier. Its temple is a separate
    // interior on the unused stretch beside Home, reached only by door.
    const val PORTAL = 42
    const val SHRINE = 47
    const val FOYER = 50
    const val THRONE = 53
    const val ROOMS = THRONE+1
    const val MEDITATION_INTRO = 22
    const val MEDITATION_LINE = 210 // 3.5 seconds per line, including the last one.
    const val MEDITATION_HOME = MEDITATION_INTRO+2*MEDITATION_LINE
    const val MEDITATION = MEDITATION_HOME+2*MEDITATION_LINE
    const val RELEASE = 204

    fun cell(i: Int) = when {
        i < 10 -> ENTRY+i
        i < 20 -> ENTRY+Atlas.COLS+19-i
        i < 31 -> SUMMIT+i-20
        i < 39 -> ENTRY+10+i-31
        i < SHRINE -> ENTRY+Atlas.COLS+17-(i-39)
        else -> SUMMIT+11+i-SHRINE
    }

    fun contains(id: Int): Boolean {
        for (i in 0 until ROOMS) if (cell(i) == id) return true
        return false
    }

    fun thought(i: Int) = when (i) {
        0 -> "LEFT ON THE HIGH BRIDGE   VIOLET DEEP"
        1 -> "THE HORIZON USED TO BE A WALL."
        2 -> "I CAN WALK RIGHT THROUGH IT."
        3 -> "I LOOK FOR THE FIRST MOMENT."
        4 -> "WHAT WOULD BEFORE MEAN WITHOUT TIME?"
        5,16 -> "CLIMB HERE OR FOLLOW THE LONG WAY ROUND"
        6 -> "ANOTHER SKY IN EVERY DROP."
        7 -> "IN ONE OF THEM I STAYED HOME."
        8 -> "THE KETTLE IS JUST BEGINNING TO SING."
        9 -> "UP   THE INVERSE     EAST   SUN SHRINE"
        19 -> "THE LIGHT FALLS UPWARD HERE."
        11 -> "I USED TO BE AFRAID TO DROWN."
        12 -> "MY LAST BREATH WAS REAL."
        13 -> "SO IS THIS ONE."
        14 -> "HOW MANY SKIES COULD THERE BE?"
        15 -> "ALL OF THEM. INFINITELY MANY."
        17 -> "I HEAR A BELL IN THE QUIET."
        18 -> "I KNOW WHO RANG IT."
        20 -> "EVERY OPEN EYE IS MINE."
        21 -> "IS THIS WHAT GOD SEES?"
        22 -> "EVEN HERE I CAN SMELL THE RAIN."
        23 -> "SIX ANSWERS. MY HANDS ARE FULL."
        24 -> "I LET ONE QUESTION GO."
        25 -> "THE SKY GETS WIDER."
        26 -> "WHAT IF I LET GO OF THE REST?"
        27,28 -> "WHO IS LOOKING?"
        29 -> "I CAN HEAR THE BIRDS AGAIN."
        30 -> "A LIGHT IN THE WINDOW."
        31 -> "EAST   FOLLOW THE WINGS"
        34 -> "UP   SUN SHRINE     EAST   LONG WAY"
        38 -> "THE LIGHT FALLS UPWARD HERE."
        39 -> "WEST   SUN SHRINE"
        PORTAL -> "A DOOR IN THE SUN."
        10,46 -> "EAST   SUN SHRINE"
        SHRINE -> "THE WATER HOLDS THE WHOLE SKY."
        FOYER -> "WEST   SPRING     EAST   THRONE"
        51 -> "I CAN HEAR THE KETTLE."
        THRONE -> "A SEAT FOR ONE."
        else -> ""
    }

    fun name(i: Int) = when (i) {
        0 -> "THE EMPYREAN"
        5,9,16,19 -> "SKY WELL"
        in 1..4 -> "SEA OF FORMS"
        in 6..8 -> "MANY WORLDS"
        in 10..15 -> "THE INVERSE"
        in 17..22 -> "THE QUIET BELL"
        in 23..25 -> "LAST LIGHT"
        26 -> "THE STILL POINT"
        27,28 -> "EYE OF ALL"
        29,30 -> "THE WAY HOME"
        in 31..38 -> "THE CHOIR OF WINGS"
        in 39..46 -> "THE GOLDEN TIDE"
        SHRINE -> "MIRROR SPRING"
        THRONE -> "THE EMPTY THRONE"
        else -> "SUN SHRINE"
    }
}

internal val Chunk.cosmic get() = zone == Empyrean.ZONE
internal val Chunk.easternSky get() = cosmic && room in 31 until Empyrean.SHRINE
internal val Chunk.temple get() = cosmic && room >= Empyrean.SHRINE
internal val Chunk.throne get() = cosmic && room == Empyrean.THRONE
internal val Atlas.ascended get() = cells[Empyrean.ENTRY].cosmic
internal fun Atlas.skyThreshold(c: Chunk) = ascended && (c.id == lairs[3]+1 || c.id == Empyrean.ENTRY)

internal fun Atlas.openEmpyrean() {
    if (ascended) return
    for (i in 0 until Empyrean.ROOMS) {
        val c = cells[Empyrean.cell(i)]
        c.zone = Empyrean.ZONE
        c.room = i
        c.variant = ((seed ushr (i%16)) + i*3) and 7
        c.kind = when (i) {
            1,3,4,6,7,11,12,13,15,17,18,21,22,24,25,32,33,36,37,40,44 ->
                if (c.variant and 1 == 0) Place.CROSSING else Place.CRUMBLE
            else -> Place.HALL
        }
        c.cache = i == 8 || i == 20 || i == 39 || i == Empyrean.SHRINE
        c.enemy = when (i) {
            2,7,11,15,18,22,24,31,33,35,37,41,45 -> true
            else -> false
        }
        if (i == 27 || i == 28) c.lair = Empyrean.HALL
        c.boss = i == 27
        if (i > 0 && i != 31 && i != Empyrean.SHRINE) {
            val last = Empyrean.cell(i-1)
            join(minOf(last,c.id),maxOf(last,c.id))
        }
    }
    join(Empyrean.cell(9),Empyrean.cell(31))
    join(Empyrean.cell(10),Empyrean.cell(46))
    join(Empyrean.cell(34),Empyrean.cell(43))
    val gate = cells[Empyrean.cell(Empyrean.PORTAL)]
    val inside = cells[Empyrean.cell(Empyrean.FOYER)]
    gate.door = inside.id
    inside.door = gate.id
    // Two shorter climbs. Both detours have a heart and a view of home.
    join(Empyrean.cell(5),Empyrean.cell(14))
    join(Empyrean.cell(16),Empyrean.cell(23))
}

// The elevated passage leaves every generated route through Iris intact.
internal fun Chunk.skyBridge() {
    step(32,80)
    step(160,80)
}

// All six wells have a route with ordinary jumps. Wings and a stored
// burst can bypass the turns. The upper landing is permeable from below.
internal fun Chunk.skyTerrain() {
    val south = exits and Way.S != 0
    block(if (south) WorldArt.BRIDGE else WorldArt.FLOOR,0,0,320,16)
    if (exits and Way.N == 0) block(WorldArt.FLOOR,0,224,320,16)
    if (exits and Way.W == 0) block(WorldArt.WALL,0,16,16,224)
    if (exits and Way.E == 0) block(WorldArt.WALL,304,16,16,224)
    when {
        id == Empyrean.ENTRY -> skyBridge()
        crossing -> courseTerrain()
        temple && (room == 48 || room == 52) -> {
            step(12,64)
            step(180,128)
        }
        temple && (room == 49 || room == 51) -> {
            block(WorldArt.CRAG,108,16,104,64)
            step(92,152)
        }
        room == 31 || room == 41 -> step(96,80)
        room == 35 || room == 45 -> {
            step(24,64)
            step(168,128)
        }
        exits and Way.N != 0 -> {
            val mirror = (variant and 1 == 0) == (row == Atlas.SURFACE)
            step(if (mirror) 44 else 148,80)
            step(if (mirror) 148 else 44,160)
        }
    }
}

// Each turn remembers one of the six colors. In the second half, the
// Witness sends the returning volley from the opposite side of the iris.
internal fun Patterns.witness(c: Chunk, body: Runner) {
    val beat = patternTick%180
    val turn = patternTick/180
    val direction = if (turn and 1 == 0) 1 else -1
    // Glide eight pixels every three ticks at full pursuit. Keep the volley on beat.
    val goal = (body.x+direction*(90+drift(beat,6)/6)).coerceIn(c.x+58,c.x+582)
    val speed = if (beat%3 == 2) 2 else 3
    x += (goal-x).coerceIn(-speed,speed)
    val dip = minOf(beat-88,166-beat).coerceIn(0,36)
    y += (c.y+132+drift(patternTick,7)/12-dip*2-y).coerceIn(-4,4)
    when (beat) {
        0 -> when (turn%3) {
            0 -> beam(c,true,body.x)
            1 -> special(if (secondPhase) GuardianAttack.CHIMES else GuardianAttack.AFTERSHOCK,c,body.x)
            else -> if (secondPhase) special(GuardianAttack.ECLIPSE,c,body.x) else beam(c,false,c.y+49)
        }
        in 84..113 -> windup = beat-83
        114 -> {
            for (i in 0..31 step 4) spoke(i+turn*3,if (secondPhase) 510 else 410)
            fan(body,if (hard) 1 else 0,x+direction*28,y)
        }
        in 132..155 -> if (secondPhase || hard) windup = beat-131
        156 -> if (secondPhase || hard) fan(body,1,x-direction*28,y)
        179 -> recover()
    }
}
