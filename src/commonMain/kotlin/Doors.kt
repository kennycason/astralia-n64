package game.astralia

internal object Doors {
    const val BOOST = 64
    const val DURATION = 26
    val entry = intArrayOf(BOOST, Relic.PLUME, Relic.PLUME, Relic.BLOOM or Relic.FROST, Relic.PRISM, Relic.ORBIT)
    val inner = intArrayOf(Relic.ECHO, Relic.PRISM, Relic.ORBIT, Relic.ECHO, Relic.BLOOM, Relic.FROST)
    val courts = arrayOf("STAR OBSERVATORY","THE CISTERN","THE FOUNDRY","EMPTY CATHEDRAL","ORCHID COURT","GLASS STATION")
    val vaults = arrayOf("MOON ARCHIVE","UNDERTOW","BLACK KILN","QUIET MACHINE","ROOT MEMORY","THE STILL SEA")
    val memories = arrayOf(
        "ASTRA   I DREAMED OF THIS SKY BEFORE YOU",
        "ASTRA   I HEAR THE TIDE IN YOUR BLOOD",
        "ASTRA   OUR HEARTS KEEP DIFFERENT TIME",
        "ASTRA   THERE IS NO EDGE BETWEEN US",
        "ASTRA   THE FOREST REMEMBERS YOUR NAME",
        "ASTRA   YOU TAUGHT ME WHAT COLD MEANS"
    )
    fun requirement(lock: Int) = when (lock) {
        BOOST -> "SEALED   NEED SPEED BOOSTER"
        Relic.ECHO -> "SEALED   FIND ECHO ABOVE THE START"
        Relic.PLUME -> "SEALED   NEED PLUME"
        Relic.PRISM -> "SEALED   NEED PRISM"
        Relic.ORBIT -> "SEALED   NEED ORBIT"
        Relic.BLOOM -> "SEALED   NEED BLOOM"
        Relic.FROST -> "SEALED   NEED FROST"
        else -> "SEALED   NEED BLOOM AND FROST"
    }
    fun open(lock: Int, owned: Int, gear: Int) = when (lock) {
        BOOST -> gear and Gear.BOOSTER != 0
        Relic.ECHO -> gear and Gear.ECHO != 0
        else -> owned and lock == lock
    }
}

internal fun Astralia.doorHint(c: Chunk): String {
    if (!Doors.open(c.lock,owned,gear)) return Doors.requirement(c.lock)
    val dest = world.cells[c.door]
    return when {
        dest.annex && !dest.boss -> "UP   ENTER CLEARED CHAMBER"
        dest.annex && dest.zone == 3 -> "UP   ENTER FINAL GUARDIAN CHAMBER"
        dest.annex -> "UP   ENTER GUARDIAN CHAMBER"
        c.annex -> "UP   LEAVE GUARDIAN CHAMBER"
        !dest.interior -> "UP   RETURN OUTSIDE"
        dest.vault -> "UP   ENTER THE VAULT"
        else -> "UP   ENTER THE COURT"
    }
}

internal val Chunk.eastTower get() = room == 0 && kind == Place.GROVE && exits and Way.E == 0

internal val Chunk.altarX get() = centerX+if (annex && door >= 0) 76 else 0

internal fun Chunk.placeName() = when {
    annex -> "GUARDIAN CHAMBER"
    belfry -> "THE BELFRY"
    basin > 0 -> "THE OVERLOOK"
    vault -> Doors.vaults[zone]
    interior -> Doors.courts[zone]
    room == 0 && kind == Place.CITY -> "BELL COURT"
    eastTower -> "EAST TOWER"
    feature -> when (zone) {
        0 -> "LANTERN WALK"
        1 -> "TIDE STAIRS"
        2 -> "EMBER FLUE"
        3 -> "THE LOOM"
        4 -> "BREATHING ROOT"
        else -> "ICEFALL"
    }
    kind == Place.WORKS -> "THE DYNAMO"
    kind == Place.CHIMNEY -> "SIGNAL SHAFT"
    kind == Place.HIVE -> "THE HIVE"
    kind == Place.CITY -> "GHOST CITY"
    else -> Atlas.names[zone]
}
