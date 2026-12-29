package game.astralia

// Every profile uses the actual resident mesh dimensions. Mirror whole
// structures (including the landing edges) when the route runs the other way.
private fun Chunk.shelf(u: Int, v: Int) = block(WorldArt.SHELF,u,v,96,16)
private fun Chunk.vault(u: Int, v: Int) = block(WorldArt.CRAG,u,v,128,64)
private fun Chunk.pillar(u: Int, v: Int) = block(WorldArt.ROCK,u,v,64,48)

private val Chunk.reversed get() = (col+row+variant) and 1 != 0
private fun Chunk.side(u: Int, w: Int) = if (reversed) 320-u-w else u
private fun Chunk.balcony(u: Int, v: Int) = shelf(side(u,96),v)
private fun Chunk.terrace(u: Int, v: Int) = step(side(u,128),v)

// The first landing reaches over the starting deck. On the next two
// jumps, steer across the gap and back. Wings or a wall kick can skip it.
internal fun Chunk.switchback() {
    val rise = 72+variant%3*8
    val side = 48+variant/3*4
    balcony(side,rise)
    balcony(224-side,160)
}

// Leave a standing jump through the center of every riser. Side balconies
// offer alternate takeoffs and catches when dropping through several stories.
// The final two ledges are the two ordinary jumps before the next room.
internal fun Chunk.riser() {
    val shift = (variant%3-1)*16
    when {
        room == 0 && kind == Place.CITY -> {
            // The upper flight of the starting switchback.
            shelf(208,104)
            step(64,72)
            step(112,152)
        }
        room == 0 -> {
            shelf(16,128)
            step(80,80)
            step(128,160)
        }
        site == Site.OPEN && kind == Place.PASSAGE && variant in 9..11 -> {
            // An hourglass cut through two solid rock shoulders.
            val throat = 96+shift
            vault(0,throat)
            vault(192,throat)
            shelf(112,throat-16)
            shelf(112,throat+64)
        }
        site == Site.OPEN && kind == Place.PASSAGE && variant in 3..7 &&
            shortcutWalls == 0 && links and Way.S != 0 && links and (Way.W or Way.E) != (Way.W or Way.E) -> {
            // A buttress grows from a continuous wall. Alternate its
            // broad end while keeping the center and all side exits clear.
            val west = links and Way.W == 0 && (links and Way.E != 0 || reversed)
            val lip = 96+shift
            vault(if (west) 0 else 192,lip)
            pillar(if (west) 0 else 256,if (variant%2 == 0) lip-48 else lip+64)
            step(if (west) 112 else 80,lip-16)
            step(if (west) 64 else 128,lip+64)
        }
        kind == Place.HIVE || zone == 4 -> {
            // Paired side cells flank a narrow central stalk.
            balcony(8,64+shift)
            balcony(216,144+shift)
            shelf(112,80+shift)
            shelf(112,160+shift)
        }
        kind == Place.CITY || zone == 3 -> {
            // A hanging outer balcony and two long, offset skywalks.
            balcony(208,112)
            terrace(48,80+shift)
            terrace(80,160+shift)
        }
        zone == 1 -> {
            balcony(16,160)
            balcony(208,64)
            shelf(side(80,96),64-shift/2)
            terrace(112,144-shift/2)
        }
        zone == 2 -> {
            if (site == Site.OPEN) pillar(side(16,64),112)
            terrace(96,80+shift)
            shelf(side(112,96),160+shift)
        }
        zone == 5 -> {
            // Twin short steps between the side perches.
            balcony(16,112)
            balcony(208,112)
            shelf(side(80,96),80-shift)
            shelf(side(144,96),160-shift)
        }
        else -> {
            terrace(48+variant%4*32,80+shift)
            terrace(144-variant/4*48,160+shift)
        }
    }
}

// Non-shaft rooms have their own high and low routes. Keep the required
// charged runway, spawn sites and the bottom of a drop clear of solid blocks.
internal fun Chunk.gallery() {
    val open = site == Site.OPEN && exits and Way.S == 0 && shortcutWalls == 0 && room != 0
    val design = if (kind == Place.PASSAGE) variant-1 else (variant+col*3+row)%4
    when {
        room == 0 && feature -> {
            // The lantern court frames the last stretch to the guardian.
            vault(96,160)
            shelf(16,88)
            shelf(208,88)
        }
        room == 0 && kind == Place.CITY -> {
            shelf(16,72)
            shelf(112,136)
        }
        kind == Place.TERRACE -> {
            // Keep a clear view of the skyline and the turn back west.
            terrace(152,88)
        }
        kind == Place.GROTTO -> {
            vault(side(16,128),160)
            balcony(192,72)
        }
        room == 0 -> {
            terrace(32,64)
            balcony(192,128)
        }
        kind == Place.HIVE -> {
            // A hollow between two combs, or a staircase of short cells.
            if (design < 2) {
                shelf(16,80)
                shelf(208,80)
                shelf(112,152)
            } else {
                balcony(16,64)
                balcony(112,112)
                balcony(208,160)
            }
        }
        kind == Place.CITY -> {
            if (design < 2) {
                terrace(16,72)
                terrace(144,72)
                balcony(208,160)
            } else {
                terrace(32,80)
                terrace(144,160)
            }
        }
        open && design == 0 -> {
            // Two jumpable plinths under a single suspended bridge.
            pillar(64,16)
            pillar(192,16)
            step(96,136)
        }
        open && design == 1 -> {
            // Low steps on one side and a high diving ledge on the other.
            // Leave full headroom to jump onto the summit from either side.
            pillar(side(112,64),16)
            pillar(side(112,64),64)
            balcony(208,152)
            balcony(16,72)
        }
        open && design == 2 -> {
            // A low tunnel and an upper route over the same stone span.
            vault(96,80)
            shelf(0,64)
            shelf(224,64)
        }
        kind == Place.GROVE -> when (design) {
            0 -> { balcony(16,72); balcony(208,112) }
            1 -> { terrace(96,80); balcony(16,152) }
            2 -> { balcony(32,64); terrace(144,144) }
            else -> terrace(16,96)
        }
        else -> when (design) {
            0 -> step(96,96)
            1 -> { terrace(16,64); terrace(176,128) }
            2 -> { shelf(16,88); shelf(208,88) }
            else -> { shelf(112,72); terrace(16,152) }
        }
    }
}
