package game.astra

// Keep the approach and the Sun Shrine in the old sky rows. The door
// between them leads into the separately generated White Tower.
internal object Empyrean {
    const val ZONE = Atlas.ZONES
    const val ENTRY = Atlas.SURFACE*Atlas.COLS+20
    const val PORTAL = 42
    const val SHRINE = 47
    const val FOYER = 50
    const val THRONE = 53
    const val MEDITATION_INTRO = 22
    const val MEDITATION_LINE = 210 // 3.5 seconds per line, including the last one.
    const val MEDITATION_HOME = MEDITATION_INTRO+2*MEDITATION_LINE
    const val MEDITATION = MEDITATION_HOME+2*MEDITATION_LINE
    const val RELEASE = 204

    fun cell(i: Int) = ENTRY+2*Atlas.COLS+11+i-SHRINE

    fun thought(i: Int) = when (i) {
        0 -> "LEFT ON THE HIGH BRIDGE   VIOLET DEEP"
        1 -> "THE HORIZON USED TO BE A WALL."
        2 -> "I CAN WALK RIGHT THROUGH IT."
        3 -> "THE WHITE TOWER."
        26 -> "WHAT IF I LET GO OF THE REST?"
        27,28 -> "WHO IS LOOKING?"
        29 -> "I CAN HEAR THE BIRDS AGAIN."
        30 -> "A LIGHT IN THE WINDOW."
        PORTAL -> "A DOOR IN THE SUN."
        SHRINE -> "THE WATER HOLDS THE WHOLE SKY."
        FOYER -> "WEST   SPRING     EAST   THRONE"
        51 -> "I CAN HEAR THE KETTLE."
        THRONE -> "A SEAT FOR ONE."
        else -> ""
    }

    fun name(i: Int) = when (i) {
        0 -> "THE EMPYREAN"
        in 1..3 -> "SEA OF FORMS"
        26 -> "THE STILL POINT"
        27,28 -> "EYE OF ALL"
        29,30 -> "THE WAY HOME"
        SHRINE -> "MIRROR SPRING"
        THRONE -> "THE EMPTY THRONE"
        else -> "SUN SHRINE"
    }
}

// One line per stretch, at the start of a climb on either route.
internal fun Chunk.thought(): String {
    if (!tower || room < 100) return Empyrean.thought(room)
    if (links and Way.N == 0) return ""
    return when (floor) {
        2 -> "WHAT CAME BEFORE THE FIRST MOMENT?"
        6 -> "BEFORE. THERE I GO INVENTING TIME."
        11 -> "I CLOSE MY EYES. THE SUN STAYS."
        15 -> "IN ONE WORLD I STAYED HOME."
        20 -> "I CAN HEAR HER KETTLE."
        23 -> "I OPEN MY HANDS."
        else -> ""
    }
}

internal val Chunk.cosmic get() = zone == Empyrean.ZONE
internal val Chunk.temple get() = cosmic && !tower && room in Empyrean.SHRINE..Empyrean.THRONE
internal val Chunk.throne get() = temple && room == Empyrean.THRONE
internal val Atlas.ascended get() = cells[Empyrean.ENTRY].cosmic
internal fun Atlas.skyThreshold(c: Chunk) = ascended && (c.id == lairs[3]+1 || c.id == Empyrean.ENTRY)

internal fun Atlas.openEmpyrean(shuffleBeam: Boolean = true) {
    if (ascended) return
    for (i in 0..Empyrean.THRONE) {
        if (i in 4 until Empyrean.SHRINE) continue
        val c = cells[if (i < 4) Empyrean.ENTRY+i else Empyrean.cell(i)]
        c.zone = Empyrean.ZONE
        c.room = i
        c.kind = Place.HALL
        c.cache = i == Empyrean.SHRINE
        if (i != 0 && i != Empyrean.SHRINE) join(c.id-1,c.id)
    }
    tower.build(this,shuffleBeam)
}

// The elevated passage leaves every generated route through Iris intact.
internal fun Chunk.skyBridge() {
    step(32,80)
    step(160,80)
}

// All tower wells have a route with ordinary jumps. Wings and a stored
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
        exits and Way.N != 0 -> {
            val mirror = variant and 1 == 0
            val inset = if (floor < 4) 44 else when (variant/2) {
                0 -> 64
                1 -> 44
                2 -> 24
                else -> 16
            }
            step(if (mirror) inset else 192-inset,80)
            step(if (mirror) 192-inset else inset,160)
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
    if (secondPhase && beat == 137) {
        for (i in 0..31 step 4) spoke(i+turn*3+2,385)
    }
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
