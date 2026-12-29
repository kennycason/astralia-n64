package game.astralia

// The rows between the surface and the courts are already allocated. Only
// connect these cells once all six crystals exist. The rest of the seed and
// the six district charts remain untouched.
internal object Empyrean {
    const val ZONE = Atlas.ZONES
    const val ENTRY = Atlas.SURFACE*Atlas.COLS+20
    const val SUMMIT = ENTRY+2*Atlas.COLS
    const val REST = SUMMIT+2
    const val HALL = SUMMIT+3
    const val RELEASE = 180
    const val ROOMS = 13
    fun cell(i: Int) = when {
        i < 4 -> ENTRY+i
        i < 8 -> ENTRY+Atlas.COLS+7-i
        else -> SUMMIT+i-8
    }
    fun thought(i: Int) = when (i) {
        0 -> "WHY IS THERE A WORLD AT ALL?"
        1 -> "NO. HOW IS THERE A WORLD?"
        2 -> "I TRY TO START WITH NOTHING."
        3 -> "EVEN A BLANK CANVAS IS SOMETHING."
        4 -> "NO CANVAS. NO LAWS. NO DICE TO ROLL."
        5 -> "NO TIME FOR A FIRST CAUSE."
        6 -> "THEN WHY THIS SKY AND NO OTHER?"
        7 -> "WHICH CAME FIRST, TRUE OR FALSE?"
        8 -> "I CANNOT DRAW ONE WITHOUT THE OTHER."
        9 -> "SIX ANSWERS. MY HANDS ARE FULL."
        10 -> "WHAT IF I LET GO?"
        else -> "WHO IS LOOKING?"
    }
    fun name(i: Int) = when (i) {
        0 -> "THE EMPYREAN"
        1,2 -> "SEA OF FORMS"
        3,7 -> "SKY WELL"
        4,5,6 -> "THE INVERSE"
        8,9 -> "LAST LIGHT"
        10 -> "THE STILL POINT"
        else -> "EYE OF ALL"
    }
}

internal val Chunk.cosmic get() = zone == Empyrean.ZONE
internal val Atlas.ascended get() = cells[Empyrean.ENTRY].cosmic
internal val Chunk.portal get() = door >= 0 && (cosmic || lair >= 0)

internal fun Atlas.openEmpyrean() {
    if (ascended) return
    var previous = -1
    for (i in 0 until Empyrean.ROOMS) {
        val c = cells[Empyrean.cell(i)]
        c.zone = Empyrean.ZONE
        c.room = i
        c.variant = ((seed ushr (i%8)) + i*3) and 7
        c.kind = when (i) {
            1,6 -> if (seed and 1 == 0) Place.CROSSING else Place.CRUMBLE
            2,5 -> if (seed and 1 == 0) Place.CRUMBLE else Place.CROSSING
            9 -> Place.CRUMBLE
            else -> Place.HALL
        }
        if (i >= 11) c.lair = Empyrean.HALL
        c.boss = i == 11
        if (previous >= 0) {
            val side = when (c.id-previous) { 1 -> Way.E; -1 -> Way.W; else -> Way.N }
            cells[previous].links = cells[previous].links or side
            c.links = when (side) { Way.E -> Way.W; Way.W -> Way.E; else -> Way.S }
        }
        previous = c.id
    }
    cells[lairs[3]].door = Empyrean.ENTRY
    cells[Empyrean.ENTRY].door = lairs[3]
}

// Both wells have a route with ordinary jumps. Wings and a stored
// burst can bypass the turns. The upper landing is permeable from below.
internal fun Chunk.skyTerrain() {
    val south = exits and Way.S != 0
    block(if (south) WorldArt.BRIDGE else WorldArt.FLOOR,0,0,320,16)
    if (exits and Way.N == 0) block(WorldArt.FLOOR,0,224,320,16)
    if (exits and Way.W == 0) block(WorldArt.WALL,0,16,16,224)
    if (exits and Way.E == 0) block(WorldArt.WALL,304,16,16,224)
    when {
        crossing -> courseTerrain()
        exits and Way.N != 0 -> {
            val mirror = (variant and 1 == 0) == (room == 3)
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
    val goal = (body.x+direction*(76+drift(beat,6)/6)).coerceIn(c.x+58,c.x+582)
    x += (goal-x).coerceIn(-3,3)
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
