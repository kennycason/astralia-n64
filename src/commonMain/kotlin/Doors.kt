package game.astralia

internal object Doors {
    // Guardian victories and inventory are independent. These bits never
    // overlap the relic mask, including when a beam is unequipped.
    const val LANTERN = 1 shl 7
    const val TIDE = 1 shl 8
    const val STAG = 1 shl 9
    const val MYCELIUM = 1 shl 10
    const val WARDEN = 1 shl 11
    const val ALL = LANTERN or TIDE or STAG or MYCELIUM or WARDEN
    const val DURATION = 26
    val inner = intArrayOf(LANTERN,TIDE,STAG,ALL,MYCELIUM,WARDEN)
    val courts = arrayOf("STAR OBSERVATORY","THE CISTERN","THE FOUNDRY","EMPTY CATHEDRAL","ORCHID COURT","GLASS STATION")
    val vaults = arrayOf("MOON ARCHIVE","UNDERTOW","BLACK KILN","QUIET MACHINE","ROOT MEMORY","THE STILL SEA")
    val memories = arrayOf(
        "ASTRA   MY SKY IS MADE OF SIGNALS",
        "ASTRA   YOUR SEA IS BLUE. MINE IS SOUND.",
        "ASTRA   WHY THIS WORLD OF ALL WORLDS?",
        "ASTRA   THERE IS NO EDGE BETWEEN US",
        "ASTRA   WE SHARE A ROOT BELOW OUR NAMES",
        "ASTRA   IS THERE SOUND WITHOUT AN EAR?"
    )
    fun requirement(lock: Int, keys: Int): String {
        val missing = lock and keys.inv()
        return when {
            missing and LANTERN != 0 -> "SEALED   DEFEAT THE LANTERN"
            missing and TIDE != 0 -> "SEALED   DEFEAT TIDEMOTHER"
            missing and STAG != 0 -> "SEALED   DEFEAT ASH STAG"
            missing and MYCELIUM != 0 -> "SEALED   DEFEAT THE MYCELIUM"
            missing and WARDEN != 0 -> "SEALED   DEFEAT BELL WARDEN"
            else -> ""
        }
    }
    fun open(lock: Int, keys: Int) = keys and lock == lock
}

internal fun Astralia.doorHint(c: Chunk): String {
    if (!Doors.open(c.lock,keys)) return Doors.requirement(c.lock,keys)
    if (c.portal) return if (c.cosmic) "UP   RETURN TO IRIS" else "UP   ENTER THE EMPYREAN"
    val dest = world.cells[c.door]
    return when {
        !dest.interior -> "UP   RETURN OUTSIDE"
        dest.vault -> "UP   ENTER THE VAULT"
        else -> "UP   ENTER THE COURT"
    }
}

internal val Chunk.eastTower get() = room == 0 && kind == Place.GROVE && exits and Way.E == 0

internal fun Chunk.placeName() = when {
    cosmic -> Empyrean.name(room)
    portal -> "IRIS   SKY GATE"
    kind == Place.SUMMIT -> "HEART SPIRE"
    kind == Place.NEEDLE -> "NEEDLE SHAFT"
    kind == Place.RUNWAY -> "LAUNCH WELL"
    kind == Place.ASCENT -> "HANGING GARDEN"
    crossing -> when (zone) {
        1 -> "FLOOD GALLERY"
        2,3 -> "FURNACE CROSSING"
        4 -> "THORN GARDEN"
        else -> "GLASS NARROWS"
    }
    kind == Place.RELAY -> if (zone == 0) "DUSK RELAY" else "SPEED RELAY"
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
