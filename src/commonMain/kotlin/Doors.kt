package game.astralia

internal object Doors {
    const val BOOST = 64
    const val TIDE = 128
    const val STAG = 256
    const val BOTH = Relic.BLOOM or Relic.FROST
    const val ALL = Relic.PLUME or TIDE or STAG or BOTH
    const val DURATION = 26
    val entry = intArrayOf(BOOST, Relic.PLUME, Relic.PLUME, BOTH, TIDE, STAG)
    val inner = intArrayOf(Relic.PLUME, TIDE, STAG, BOTH, Relic.BLOOM, Relic.FROST)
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
    fun requirement(lock: Int, keys: Int) = when (lock and keys.inv()) {
        BOOST -> "SEALED   NEED SPEED BOOSTER"
        Relic.PLUME -> "SEALED   NEED PLUME"
        TIDE -> "SEALED   DEFEAT TIDEMOTHER"
        STAG -> "SEALED   DEFEAT ASH STAG"
        Relic.BLOOM -> "SEALED   NEED BLOOM"
        Relic.FROST -> "SEALED   NEED FROST"
        else -> "SEALED   NEED BLOOM AND FROST"
    }
    fun open(lock: Int, keys: Int, gear: Int) = when (lock) {
        BOOST -> gear and Gear.BOOSTER != 0
        else -> keys and lock == lock
    }
}

internal fun Astralia.doorHint(c: Chunk): String {
    if (!Doors.open(c.lock,keys,gear)) return Doors.requirement(c.lock,keys)
    val dest = world.cells[c.door]
    return when {
        !dest.interior -> "UP   RETURN OUTSIDE"
        dest.vault -> "UP   ENTER THE VAULT"
        else -> "UP   ENTER THE COURT"
    }
}

internal val Chunk.eastTower get() = room == 0 && kind == Place.GROVE && exits and Way.E == 0

internal fun Chunk.placeName() = when {
    kind == Place.RELAY -> "DUSK RELAY"
    kind == Place.TERRACE -> "STAR TERRACE"
    kind == Place.GROTTO -> "RAIN HOLLOW"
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
