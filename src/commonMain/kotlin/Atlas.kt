package game.astra

import com.kengine.random.HexSeedCode
import com.kengine.random.XorShift32
import kotlin.math.abs

internal object WorldArt {
    const val FLOOR = 50
    const val BRIDGE = 51
    const val WALL = 52
    const val STEP = 53
    const val TUNNEL = 54
    const val SKY = 55
    const val GROWTH = 61
    const val GUARDIAN = 67
    const val HYDRA = GUARDIAN+3
    const val CREATURE = 73
    const val SCALE = CREATURE+2
    const val SLIDE = 78
    const val GATEHOUSE = 79
    const val CRAG = 80
    const val ROCK = 81
    const val SHELF = 82
    const val CAVE = 83
    const val GEAR = 84
    const val WORKS = 85
    const val FRONDS = 86
    const val CITY = 87
    const val SHAFT_WALL = 88
    const val SPROUT = 89 // One narrow silhouette per district.
    const val COAST = 95
    const val LANCET = 96
    const val MOUTH = 97
    const val GROTTO_WEST = 98
    const val GROTTO_INNER = 99
    const val GROTTO_EAST = 100
    const val TRACERY = 101
    const val GALLERY = 102
    const val PORTAL = 103
}

internal object Place {
    const val PASSAGE = 0
    const val HALL = 1
    const val GROVE = 2
    const val HIVE = 3
    const val CITY = 4
    const val WORKS = 5
    const val CHIMNEY = 6
    const val RELAY = 7
    const val TERRACE = 8
    const val GROTTO = 9
    const val INSTRUMENT = 10
    const val CROSSING = 11
    const val CRUMBLE = 12
    const val ASCENT = 13
    const val RUNWAY = 14
    const val NEEDLE = 15
    const val SUMMIT = 16
    const val SWITCHBACK = 17
}

internal object Way {
    const val W = 1
    const val E = 2
    const val S = 4
    const val N = 8
}

internal object Gear {
    const val BOOSTER = 1
    const val RAPID = 2
    const val WARD = 4
    const val COIL = 8
    const val ECHO = 16
    const val SLIDE = 32
    const val HALO = 64
    const val LANCE = 128
    const val JETS = 256
    const val BREAKER = 512
    const val PINION = 1024
    const val KINETIC = 2048
    const val RIPPLE = 4096
    const val SEEKER = 8192
    const val SALVO = 16384
    const val SWARM = 32768
    const val BARRAGE = 65536
    const val MISSILES = SEEKER or SALVO or SWARM or BARRAGE
    const val HIGH_JUMP = 1 shl 17
    const val COUNT = 18 // Gear in the six districts
    const val HOLY = 1 shl COUNT

    fun letter(item: Int) = when (item) {
        HOLY -> "H"
        BOOSTER -> "Z"
        RAPID -> "F"
        WARD -> "W"
        COIL -> "C"
        ECHO -> "E"
        SLIDE -> "S"
        HALO -> "H"
        LANCE -> "L"
        JETS -> "J"
        HIGH_JUMP -> "U"
        BREAKER -> "B"
        PINION -> "P"
        KINETIC -> "K"
        RIPPLE -> "R"
        SEEKER, SALVO, SWARM, BARRAGE -> "M"
        else -> ""
    }
}

// Keep the original footprint when an unlock or a broken wall rebuilds
// terrain after a pickup has gone or a patrol has been defeated.
internal enum class Site { OPEN, RESERVED, LANDMARK }
internal enum class Trail { NONE, VENT, RUNWAY, PRIZE, SPUR, REFUGE, BREACH, LOFT, ALCOVE }

private const val FIRST_COURSE = 1800

// A room can need nine blocks, but most need four and much of the atlas
// is empty. Reuse the same blocks across seeds and gate rebuilds. A local
// rebuild (a shutter closing, for example) retains the room's own slots.
internal class TerrainPool {
    // Size for the typical atlas up front. Retain extra pages if a very
    // dense seed needs them. Even nine blocks in every slot fit this index.
    private val pages = Array<Array<Block>?>(((Tower.BASE+Tower.SIZE)*9+255)/256) {
        if (it < 15) Array(256) { Block() } else null
    }
    private var used = 0
    fun reset() { used = 0 }
    fun take(): Block {
        val page = used ushr 8
        val blocks = pages[page] ?: Array(256) { Block() }.also { pages[page] = it }
        return blocks[used++ and 255]
    }
}

private val vacant = Block()

internal class Chunk(val id: Int, private val pool: TerrainPool? = null) {
    val col = if (id < Tower.BASE) id % Atlas.COLS else (id-Tower.BASE)%Tower.WIDTH
    val row = if (id < Tower.BASE) id / Atlas.COLS else Tower.Y+(id-Tower.BASE)/Tower.WIDTH
    val x = col * 320
    val y = row * 240
    var zone = -1
    var kind = Place.PASSAGE
    var room = -1
    val course get() = room in FIRST_COURSE until FIRST_COURSE+Atlas.ZONES
    // Both indices fit in the space previously used by the lift index.
    // Keep the cartridge's preallocated rooms in the same allocation class.
    private var liftSlot: Byte = -1
    var lift: Int
        get() = liftSlot.toInt()
        set(value) { liftSlot = value.toByte() }
    var crumbleSlot: Byte = -1
    var links = 0
    var exits = 0
    var gates = 0
    var seals = 0 // Permanent guardian doors, including those already open.
    var shortcutWalls = 0
    val cracks get() = shortcutWalls and exits.inv()
    fun crankPhase(tick: Int) = (tick+col*16) and 255
    var variant = 0
    var boss = false
    var lair = -1 // Both halves point to the west cell of the arena.
    var enemy = false
    var sunblade = false
    var belfry = false
    var medium: MediumEnemy? = null
    var wounds = 0
    var feature = false
    var trap: Byte = 0 // Fixed spikes or a timed vent facing into the room.
    val spikeBed get() = trap.toInt() == SPIKE_BED
    val ventSide get() = if (spikeBed) 0 else trap.toInt()
    val floorVent get() = ventSide == Way.S
    val wallVent get() = ventSide == Way.W || ventSide == Way.E
    val mutation get() = !sunblade && medium == null && !sentry && (id*13+variant*7+row)%9 < 4
    // Most enemies belong to the biome. Rare roaming sentries split the
    // rhythm in open rooms, including the deeper galleries.
    val sentry get() = !sunblade && medium == null && kind != Place.PASSAGE && (id+variant)%5 == 0
    var cache = false
    var shrine = false
    var item = 0
    var wingGate = 0 // Suggested extra jumps for the vertical gap.
    val instrument get() = kind == Place.INSTRUMENT
    val roost get() = row == Atlas.COURT+3 && !instrument || trail == Trail.LOFT
    var trail = Trail.NONE
    val lowGate get() = trail == Trail.VENT || trail == Trail.REFUGE
    val slideGate get() = underpass && variant == 4
    val secret get() = lowGate || trail == Trail.RUNWAY || trail == Trail.PRIZE
    val guarded get() = roost || trail == Trail.PRIZE
    val trial get() = enemy && (archangel || (guarded || belfry) && item != 0)
    val shielded get() = trial && gates == 0
    var switchX = 0
    var wisps = 0
    var basin = 0
    // One independently timed ledge per room, 0..107 ticks.
    var crumble: Byte = 0
    val crossing get() = kind == Place.CROSSING || kind == Place.CRUMBLE
    val climb get() = kind == Place.ASCENT || kind == Place.RUNWAY || kind == Place.NEEDLE
    val heartPiece get() = cache && (trail == Trail.REFUGE || kind == Place.SUMMIT)
    val prize get() = item != 0 || heartPiece
    var contour = Contour.FLAT
    val ramp get() = contour != Contour.FLAT
    val rollingCave get() = contour == Contour.CAVE_WEST || contour == Contour.CAVE_MIDDLE ||
        contour == Contour.CAVE_EAST
    // Offset the little takeoff mound and its matching ledge together.
    val rampOffset get() = if (basin == 2) ((variant+zone)%3-1)*24 else 0
    val summit get() = 160+rampOffset
    fun rampRise(u: Int) = contour.rise(u-x-rampOffset)
    val ferry get() = basin == 6 && (zone == 1 || zone == 3 || zone == 5)
    var door = -1
    var lock = 0
    var chart = false
    var shard = false
    var site = Site.OPEN
    val interior get() = row in Atlas.COURT until Atlas.ROWS
    val vault get() = row in Atlas.VAULT until Atlas.ROWS
    val centerX get() = x+160
    val arenaSide get() = if (id == lair) Way.W else Way.E
    // The center of a shaft always has a landing, even in a blind branch.
    val pickupX get() = x + when {
        trail == Trail.REFUGE && links == Way.W -> 240
        exits and Way.S != 0 -> 160
        else -> 80
    }
    val tunnelLeft get() = if (trail != Trail.REFUGE) 128 else if (links == Way.W) 64 else 192
    val itemX get() = when {
        belfry -> centerX
        item == Gear.BOOSTER -> x+120
        guarded -> x+232 // Leave the reward visible beside the takeoff line.
        else -> pickupX
    }
    val itemY get() = y + if (belfry) 191 else if (item == Gear.BOOSTER) 110 else 31
    val underpass get() = kind == Place.PASSAGE && (variant == 0 || variant == 4) &&
        exits and (Way.N or Way.S) == 0 && shortcutWalls == 0
    var seen = false
    val blocks = Array(if (tower) 6 else 9) { vacant }
    var count = 0
    fun step(u: Int, v: Int) = block(WorldArt.STEP, u, v, 128, 16)
    fun block(shape: Int, u: Int, v: Int, w: Int, h: Int) {
        if (blocks[count] === vacant) blocks[count] = pool?.take() ?: Block()
        blocks[count++].set(shape, x + u, y + v, w, h)
    }
}

// Keep the mixing constants outside the companion. On N64 the next
// object size class would cost a separate 128 KiB allocator page.
private const val SEED_MULTIPLIER = 0x41c64e6d
private const val RETRY_STEP = 0x61c88647

/** The atlas, generation stack, terrain and encounters reuse their storage on every roll. */
internal class Atlas {
    companion object {
        val seedCode = HexSeedCode(6)
        val MAX_SEED get() = seedCode.mask
        const val COLS = 45
        const val SURFACE = 28
        // Empty rows and columns isolate the doorways from ordinary scrolling.
        const val COURT = SURFACE+3
        const val VAULT = COURT+4
        const val ROWS = VAULT+2
        const val WIDTH = COLS * 320
        const val HEIGHT = (Tower.Y+Tower.HEIGHT) * 240
        const val ZONES = 6
        const val LINTEL = 96
        val names = arrayOf("LOTUS DUSK","TIDAL VAULT","CINDER WOOD","VIOLET DEEP","SPORE HOLLOW","RIME CHOIR","THE EMPYREAN")
        val guardians = arrayOf("THE LANTERN","TIDEMOTHER","ASH STAG","IRIS   NIGHT HYDRA","THE MYCELIUM","BELL WARDEN","THE WITNESS")
        val colors = intArrayOf(0xffad67ff.toInt(),0xffdeff4d.toInt(),0xff527aff.toInt(),
            0xffff9dcc.toInt(),0xff7ce2b6.toInt(),0xffffcc83.toInt(),GOLD)
        val rewards = intArrayOf(Relic.PLUME, Relic.PRISM, Relic.ORBIT, 0, Relic.BLOOM, Relic.FROST)
        // Independent of retries so the title can preview the district.
        // Violet Deep remains behind the five guardian seals.
        fun startZone(seed: Int): Int {
            val index = ((seed * SEED_MULTIPLIER) ushr 6) % (ZONES-1)
            return if (index < 3) index else index+1
        }

        private val offsets = intArrayOf(-1,1,-COLS,COLS)
    }
    val tower = WhiteTower()
    private val pool = TerrainPool()
    val cells = Array(Tower.BASE+Tower.SIZE) { Chunk(it,pool) }
    val lairs = IntArray(ZONES)
    var deepGate = -1
        private set
    val entrances = IntArray(ZONES)
    val backDoors = IntArray(ZONES)
    private val hubs = IntArray(ZONES*4)
    private val origins = IntArray(ZONES)
    private val widths = IntArray(ZONES)
    private val heights = IntArray(ZONES)
    private val neighbors = IntArray(ZONES)
    private val reachable = BooleanArray(COLS*SURFACE)
    private val parent = IntArray(COLS*SURFACE)
    private val queue = IntArray(COLS*SURFACE)
    private val moving = IntArray(COLS*ROWS)
    private var movingCount = 0
    private var motorTick = 0
    val boosterRoute = OpeningRoute()
    val skillRoute = OpeningRoute()
    private val destinations = IntArray(4)
    var coast = 0
        private set
    var start = 0
        private set
    var ascent = 0
        private set
    var junction = 0
        private set
    val relay get() = junction-COLS+3
    var seed = 1
        private set
    private val rng = XorShift32()
    private fun choose(n: Int) = rng.nextInt(n)

    fun at(col: Int, row: Int) = cells[if (row >= Tower.Y) Tower.id(col,row-Tower.Y) else row*COLS+col]

    fun cell(x: Int, y: Int): Chunk {
        val row = y.coerceIn(0,HEIGHT-1)/240
        return if (row >= Tower.Y) at((x/320).coerceIn(0,Tower.WIDTH-1),row)
        else at(x.coerceIn(0,WIDTH-1)/320,minOf(row,ROWS-1))
    }

    internal fun join(a: Int, b: Int) {
        val h = b == a+1
        cells[a].links = cells[a].links or if (h) Way.E else Way.N
        cells[b].links = cells[b].links or if (h) Way.W else Way.S
    }

    fun generate(number: Int) {
        require(number in 0..MAX_SEED)
        motorTick = 0
        seed = number
        // A crowded roll may leave no safe approach to a protected reward.
        // Each attempt starts from the displayed code, independent of how
        // many choices the previous attempt used. 000000 is a valid code.
        for (attempt in 0 until 16) {
            val state = (number + 1) * SEED_MULTIPLIER + attempt * RETRY_STEP
            if (state == 0) continue
            rng.reset(state)
            if (roll()) return
        }
        error("Unable to place districts")
    }

    private fun roll(): Boolean {
        boosterRoute.clear()
        skillRoute.clear()
        for (c in cells) {
            c.zone = -1
            c.room = -1
            c.kind = Place.PASSAGE
            c.links = 0
            c.shortcutWalls = 0
            c.exits = 0
            c.gates = 0
            c.seals = 0
            c.count = 0
            c.boss = false
            c.lair = -1
            c.seen = false
            c.enemy = false
            c.medium = null
            c.sunblade = false
            c.belfry = false
            c.wounds = 0
            c.feature = false
            c.cache = false
            c.shrine = false
            c.item = 0
            c.wingGate = 0
            c.trail = Trail.NONE
            c.switchX = 0
            c.wisps = 0
            c.basin = 0
            c.crumbleSlot = -1
            c.crumble = 0
            c.contour = Contour.FLAT
            c.lift = -1
            c.door = -1
            c.lock = 0
            c.chart = false
            c.shard = false
            // Preserve surface RNG order as additional areas are added.
            if (c.row < SURFACE) c.variant = choose(12)
        }
        arrangeDistricts()
        for (z in 0 until ZONES) district(z)
        approach()
        coast = start
        // One extra screen west of the Observatory teaches Slide outdoors.
        line(junction-2,junction,0)
        for (i in 1..2) {
            cells[junction-i].kind = Place.HALL
            cells[junction-i].room = 0
        }
        // The Lantern guards the hatch above the junction.
        val well = junction+COLS
        touch(well,0)
        touch(well+COLS,0)
        join(junction,well)
        join(well,well+COLS)
        cells[well].kind = Place.CHIMNEY
        cells[well+COLS].kind = Place.WORKS
        seal(junction,well)
        if (!linkDistricts()) return false
        // Full-height squeeze tunnels belong to optional branches only.
        for (c in cells) if (c.zone >= 0 && c.kind == Place.PASSAGE && c.variant == 4 &&
            c.links and (Way.N or Way.S) == 0) c.variant = 5
        for (c in cells) {
            if (c.zone < 0 || c.lair >= 0 || c.id == well || c.id == junction) continue
            if (c.room == 0) {
                c.enemy = c.id == junction+2 || c.id == start+1 || c.id == ascent-1 ||
                    c.id == ascent+COLS-1
                // Keep ring-firing sentries out of the introductory patrol.
                if (c.enemy && c.sentry) c.variant = (c.variant+1)%12
                c.feature = c.id == lairs[0]-1
                continue
            }
            c.enemy = choose(10) < when (c.kind) {
                Place.HIVE, Place.CITY -> 7
                Place.PASSAGE -> 2
                else -> 4
            }
            c.cache = !c.enemy && choose(7) == 0
            if (c.col == COLS-1 || c.links and Way.E != 0) continue
            val east = cells[c.id+1]
            if (east.zone != c.zone || east.lair >= 0 || east.room == 0 || east.id == junction || east.id == well) continue
            if (c.room >= 0 && east.room == c.room || choose(3) == 0) {
                c.shortcutWalls = c.shortcutWalls or Way.E
                east.shortcutWalls = east.shortcutWalls or Way.W
            }
        }
        place(cells[relay],Gear.BOOSTER)
        place(cells[well+COLS],Gear.ECHO)
        for (z in 0 until ZONES) {
            val shrine = remote(z)
            shrine.shrine = true
            shrine.enemy = false
            shrine.cache = false
        }
        place(remote(0),Gear.COIL)
        place(remote(1),Gear.RAPID)
        place(remote(2),Gear.WARD)
        place(cells[junction-2],Gear.SLIDE)
        for (z in 0 until ZONES) sanctuary(z)
        place(remote(4),Gear.HALO)
        place(remote(5),Gear.LANCE)
        for (c in cells) {
            if (c.zone < 0 || c.lair >= 0 || c.item != 0 || c.shrine || c.chart || c.shard ||
                c.cache || c.door >= 0 || c.kind == Place.CHIMNEY) continue
            // Keep enemies out of low overhangs and the approach to the
            // Observatory transmitter. Let alternate galleries host patrols.
            if (c.kind == Place.PASSAGE &&
                (c.variant == 0 || c.variant == 4 || c.variant == 7 || c.variant >= 9)) c.enemy = false
            else if (c.zone != 0 && (c.id+seed)%7 == 0) c.enemy = true
        }
        // Keep effects away from pickup landings and every approach to an
        // arena. Never turn an existing slide gate into a different obstacle.
        for (c in cells) {
            c.site = when {
                c.door >= 0 || c.shard -> Site.LANDMARK
                c.enemy || c.shrine || c.item != 0 || c.cache || c.chart -> Site.RESERVED
                else -> Site.OPEN
            }
            if (c.zone < 0 || c.zone == 0 && c.interior || c.kind == Place.WORKS ||
                c.links and (Way.N or Way.S) != 0 || c.shortcutWalls != 0 ||
                c.room == cells[lairs[c.zone]].room || c.id == junction || c.cache || c.shrine ||
                c.item != 0 || c.chart || c.shard || c.door >= 0 || c.underpass ||
                c.kind == Place.PASSAGE && (c.variant == 7 || c.variant >= 9)) continue
            if ((c.id + c.variant*3 + seed)%3 != 0 && !c.interior) continue
            c.feature = true
            if (c.zone == 2 || c.zone == 5) c.enemy = false
        }
        // Add the Foundry spur after the random rolls. It always extends
        // from the top of the first shaft, even in a mirrored court.
        val front = cells[cells[entrances[2]].door]
        val belfry = cells[front.id+2*COLS]
        val landing = belfry.id+if (front.links and Way.E != 0) 1 else -1
        join(minOf(landing,belfry.id),maxOf(landing,belfry.id))
        belfry.zone = 2
        belfry.room = front.room
        belfry.kind = Place.HALL
        belfry.variant = front.variant
        belfry.site = Site.RESERVED
        belfry.feature = false
        belfry.belfry = true
        belfry.sunblade = true
        belfry.enemy = true
        belfry.item = Gear.HIGH_JUMP
        placeTrials()
        for (z in 0 until ZONES) if (z != 3 && !branch(z,true)) return false
        // Reserve the single-entry rewards before the ordinary spurs use
        // their runways. All later joins exclude these protected rooms.
        if (!exteriorTrial(0,Gear.COIL) || !exteriorTrial(1,Gear.RAPID) ||
            !exteriorTrial(2,Gear.WARD) || !rewardAlcove(0,Gear.BREAKER) ||
            !rewardAlcove(2,Gear.KINETIC)) return false
        repeat(4) { for (z in 0 until ZONES) branch(z,false) }
        finishTunnels()
        buildLandscapes()
        if (!addRefuges()) return false
        if (!placeDeepGate()) return false
        // A blocked upper gallery or the far landing of an arena may have
        // no safe way to extend. Leave a refill at the end of the detour.
        for (c in cells) {
            if (c.zone < 0 || c.interior || c.room == 0 || c.links.countOneBits() != 1 ||
                c.seals != 0 || c.shortcutWalls != 0 || c.shrine || c.item != 0 ||
                c.door >= 0 || c.wingGate != 0 || c.secret || c.ramp) continue
            c.cache = true
            c.enemy = false
            c.site = Site.RESERVED
        }
        unlock(0)
        placePatrols()
        val zone = startZone(seed)
        if (zone != 0 && !placeOpening(zone)) return false
        // Place extra rooms after the starting routes and gear are settled.
        placeInstruments()
        varyPassages()
        // Two pieces in each district. A crowded seed retries rather
        // than leaving the last heart impossible to finish.
        for (z in 0 until ZONES) if (!addCourse(z)) return false
        for (z in 0 until ZONES) extendCourse(z)
        for (c in cells) if (c.crossing) c.contour = c.pitContour()
        unlock(0)
        markReachable(useExits=true)
        for (z in 0 until ZONES) if (z != 3) {
            if (!reachable[lairs[z]] && !reachable[lairs[z]+1]) return false
            if (!connectCourt(z)) return false
        }
        for (c in cells) {
            c.trap = 0
            if (c.zone !in 0 until ZONES || c.interior || c.room == cells[lairs[c.zone]].room ||
                c.id == start || boosterRoute.way(c.id) != 0 || skillRoute.way(c.id) != 0) continue
            c.trap = c.chooseTrap().toByte()
        }
        return true
    }

    // Pick a real crossroads on the free network, never the far side of
    // a living guardian. Prefer a third exit for leaving both prizes behind.
    private fun placeOpening(zone: Int): Boolean {
        markReachable(useExits = true)
        val offset = choose(reachable.size)
        for (degree in 3 downTo 2) for (i in reachable.indices) {
            val c = cells[(i+offset)%reachable.size]
            if (c.zone != zone || !reachable[c.id] || c.exits.countOneBits() < degree ||
                !c.openingSite() || !findBranches(c)) continue
            start = c.id
            c.reserveLanding()
            val wings = choose(2) == 0
            val skill = if (wings) Gear.JETS else Gear.SLIDE
            val booster = cells[destinations[0]]
            val other = cells[destinations[1]]
            boosterRoute.set(Gear.BOOSTER,booster.id,parent)
            skillRoute.set(skill,other.id,parent)
            booster.kind = Place.RELAY
            booster.reserveLanding()
            other.reserveLanding()
            place(booster,Gear.BOOSTER)
            place(other,skill)
            if (wings) cells.first { it.interior && it.item == Gear.JETS }.item = Gear.SLIDE
            cells[relay].item = 0
            cells[relay].cache = true
            cells[junction-2].item = 0
            cells[junction-2].cache = true
            return true
        }
        return false
    }

    private fun Chunk.openingSite() = lair < 0 && trail == Trail.NONE && !feature &&
        !ramp && basin == 0 && shortcutWalls == 0 && seals == 0 && !underpass &&
        !shrine && item == 0 && door < 0 && medium == null && !sunblade &&
        kind != Place.WORKS && wingGate == 0 && switchX == 0

    private fun Chunk.reserveLanding() {
        enemy = false
        wisps = 0
        cache = false
        site = Site.RESERVED
        if (kind == Place.PASSAGE) kind = Place.HALL
        terrain(this)
    }

    // A bounded breadth-first tree gives each destination a shortest path.
    // Group by first step so two prizes can never point down the same hall.
    private fun findBranches(root: Chunk): Boolean {
        destinations.fill(-1)
        parent.fill(-1)
        parent[root.id] = root.id
        queue[0] = root.id
        var head = 0
        var tail = 1
        for (distance in 1..OpeningRoute.LIMIT) {
            val levelEnd = tail
            while (head < levelEnd) {
                val c = cells[queue[head++]]
                for (k in offsets.indices) {
                    if (c.exits and (1 shl k) == 0) continue
                    val id = c.id+offsets[k]
                    val next = cells[id]
                    if (parent[id] >= 0 || next.zone != root.zone || !reachable[id] ||
                        next.secret || next.lair >= 0 || next.underpass || next.basin != 0 || next.feature ||
                        next.medium != null || next.sunblade) continue
                    parent[id] = c.id
                    queue[tail++] = id
                    if (distance < 2 || !next.openingSite()) continue
                    var first = id
                    while (parent[first] != root.id) first = parent[first]
                    val side = offsets.indexOf(first-root.id)
                    if (destinations[side] < 0 || choose(2) == 0) destinations[side] = id
                }
            }
        }
        var count = 0
        for (id in destinations) if (id >= 0) destinations[count++] = id
        if (count < 2) return false
        for (i in 0..1) {
            val j = i+choose(count-i)
            val temp = destinations[i]
            destinations[i] = destinations[j]
            destinations[j] = temp
        }
        return true
    }

    // Preserve the early site rolls so gates and shrines keep their seeds.
    // The two triple jumps stay above the smaller late-game courts.
    private fun placeTrials() {
        for (c in cells) if (c.wingGate == 2) {
            val item = if (c.zone == 4) Gear.HALO else Gear.LANCE
            val cache = cells.first { it.item == item }
            cache.item = 0
            cache.cache = true
            guardClimb(c,item)
        }
    }

    private fun guardClimb(c: Chunk, item: Int) {
        c.feature = false
        c.enemy = false
        val prize = cells[c.id+COLS]
        join(c.id,prize.id)
        prize.zone = c.zone
        prize.room = c.room
        prize.kind = c.kind
        prize.variant = c.variant
        prize.site = Site.RESERVED
        prize.enemy = true
        prize.medium = MediumEnemy.entries[c.zone]
        prize.item = item
    }

    // A single cracked entrance, a solid landing and a capped prize room.
    // Only the bridge inside the climb allows drops. Ordinary cracked
    // shortcuts elsewhere deliberately have a longer route around them.
    private fun exteriorTrial(z: Int, item: Int): Boolean {
        val cache = cells.first { it.item == item }
        var best = Int.MIN_VALUE
        var entrance = -1
        var side = 0
        for (c in cells) {
            if (c.zone != z || c.room == 0 || c.row >= SURFACE-1 || c.lair >= 0 ||
                c.kind == Place.CHIMNEY || c.id == junction+2*COLS || c.feature || c.secret || c.seals != 0 ||
                c.ramp || c.basin != 0 || c.shortcutWalls != 0 || c.underpass) continue
            for (d in -1..1 step 2) {
                if (c.col+d !in 0 until COLS || cells[c.id+d].zone >= 0 ||
                    cells[c.id+d+COLS].zone >= 0) continue
                // Prefer an uninterrupted run-up near the original field site.
                var score = 32-abs(c.col-cache.col)-abs(c.row-cache.row)
                if (c.links and Way.S == 0) score += 64
                if (c.door < 0 && !c.shrine && c.kind != Place.WORKS) score += 32
                if (c.links and (Way.W or Way.E) != 0) score += 16
                if (score > best) {
                    best = score
                    entrance = c.id
                    side = d
                }
            }
        }
        if (entrance < 0) return false
        val from = cells[entrance]
        val base = cells[entrance+side]
        from.shortcutWalls = if (side > 0) Way.E else Way.W
        base.shortcutWalls = if (side > 0) Way.W else Way.E
        base.zone = z
        base.room = 36+base.id
        base.site = Site.RESERVED
        base.kind = when (z) { 0 -> Place.CITY; 1 -> Place.GROVE; else -> Place.HALL }
        base.wingGate = 1
        base.trail = Trail.BREACH
        cells[base.id+COLS].trail = Trail.LOFT
        guardClimb(base,item)
        cache.item = 0
        cache.cache = true
        return true
    }

    // Add dead ends only after routing. A single low entrance protects
    // the heart piece without changing the path to a guardian or another item.
    private fun addRefuges(): Boolean {
        var placed = 0
        for (c in cells) {
            if (c.trail != Trail.SPUR || c.basin != 0 || c.ramp || placed and (1 shl c.zone) != 0) continue
            for (dir in -1..1 step 2) {
                if (c.col+dir !in 0 until COLS) continue
                val room = cells[c.id+dir]
                if (room.zone >= 0) continue
                join(minOf(c.id,room.id),maxOf(c.id,room.id))
                room.zone = c.zone
                room.room = c.room
                room.variant = 4
                room.trail = Trail.REFUGE
                room.site = Site.RESERVED
                room.cache = true
                placed = placed or (1 shl c.zone)
                break
            }
        }
        return placed.countOneBits() == ZONES
    }

    private fun branch(z: Int, hidden: Boolean): Boolean {
        var origin = -1
        var direction = 0
        var rise = 0
        var best = Int.MIN_VALUE
        for (c in cells) {
            if (c.zone != z || c.interior || c.lair >= 0 || c.room == 0 || c.secret ||
                c.underpass || c.shortcutWalls != 0 || c.kind == Place.CHIMNEY ||
                c.guarded || c.trail == Trail.ALCOVE ||
                c.id == junction-1 || c.id == junction+2*COLS || c.feature) continue
            for (d in -1..1 step 2) {
                val col = c.col+2*d
                if (col !in 0 until COLS || cells[c.id+d].zone >= 0 || cells[c.id+2*d].zone >= 0) continue
                for (dy in -1..1 step 2) {
                    if (hidden && dy < 0 || c.row+dy !in 0 until SURFACE ||
                        cells[c.id+2*d+dy*COLS].zone >= 0) continue
                    var score = choose(32)
                    if (c.room != cells[lairs[z]].room) score += 30
                    if (c.kind != Place.PASSAGE) score += 12
                    if (c.door < 0 && !c.shrine && c.item == 0) score += 16
                    if (c.trail == Trail.SPUR) score -= 24
                    if (score > best) {
                        origin = c.id
                        direction = d
                        rise = dy*COLS
                        best = score
                    }
                }
            }
        }
        if (origin < 0) return false
        // Stretch into open ground. Slide trials keep their exact runway.
        var length = 2
        if (!hidden) {
            val reach = 3+choose(3)
            while (length < reach) {
                val dx = direction*(length+1)
                if (cells[origin].col+dx !in 0 until COLS ||
                    cells[origin+dx].zone >= 0 || cells[origin+dx+rise].zone >= 0) break
                length++
            }
        }
        val a = cells[origin+direction]
        val b = cells[origin+length*direction]
        val tip = cells[b.id+rise]
        line(origin,b.id,z)
        line(b.id,tip.id,z)
        val room = 36+a.id
        for (i in 0..length) {
            val c = if (i == 0) tip else cells[origin+i*direction]
            c.room = room
            c.site = Site.RESERVED
            c.kind = when (z) {
                0,1 -> Place.GROVE
                3,5 -> Place.CITY
                4 -> Place.HIVE
                else -> Place.HALL
            }
            c.trail = Trail.SPUR
        }
        if (hidden) {
            a.trail = Trail.VENT
            a.kind = Place.PASSAGE
            a.variant = 4
            b.trail = Trail.RUNWAY
            b.wingGate = if (z >= 4) 2 else 1
            if (z == 2 || z == 5) b.switchX = b.centerX+direction*104
            tip.trail = Trail.PRIZE
            tip.enemy = true
            tip.medium = MediumEnemy.entries[z]
            tip.item = when (z) {
                0 -> Gear.RIPPLE
                1 -> Gear.SEEKER
                2 -> Gear.SALVO
                4 -> Gear.SWARM
                else -> Gear.BARRAGE
            }
            return true
        }
        a.enemy = length < 4
        b.enemy = choose(3) != 0
        tip.cache = true
        // Sometimes curl back toward the first shaft. Keep arena walls,
        // secret routes and frontiers intact.
        if (length > 2) return true
        val elbow = cells[a.id+rise]
        if (elbow.zone < 0) {
            line(tip.id,elbow.id,z)
            elbow.room = room
            elbow.kind = tip.kind
            elbow.trail = Trail.SPUR
            elbow.site = Site.RESERVED
            elbow.enemy = true
            val other = cells[origin+rise]
            if (other.zone == z && other.lair < 0 && other.room != 0 && !other.secret &&
                !other.guarded && other.trail != Trail.ALCOVE &&
                other.shortcutWalls == 0 && other.kind != Place.CHIMNEY && !other.feature &&
                other.id != junction-1 && other.id != junction+2*COLS && !other.underpass)
                line(elbow.id,other.id,z)
        }
        return true
    }

    fun lightSwitch(c: Chunk, body: Runner): Boolean {
        if (c.switchX == 0 || abs(body.x-c.switchX) > 19 || body.y > c.y+48 ||
            !body.boosted && body.burst == 0) return false
        c.switchX = 0
        terrain(c)
        return true
    }

    // Pick from finished terrain so patrols never reroll rooms or pickups.
    private fun placePatrols() {
        val first = cells[junction+1]
        first.enemy = true
        first.medium = MediumEnemy.PETAL_MANTIS
        for (pass in 0..6) for (z in 0 until ZONES) {
            if (z == 0 && pass >= 5) continue
            var best: Chunk? = null
            var bestScore = Int.MIN_VALUE
            for (c in cells) {
                if (c.zone != z || c.secret || c.medium != null || c.room == cells[lairs[z]].room ||
                    c.lair >= 0 || c.kind == Place.CHIMNEY || c.kind == Place.WORKS || c.ramp ||
                    c.feature || c.item != 0 || c.cache || c.shrine || c.chart || c.shard ||
                    c.door >= 0 || c.wingGate > 0 || z == 0 && c.interior && !c.vault) continue
                val sides = c.links and (Way.W or Way.E)
                if (sides == 0 || !c.hasPatrolSpace()) continue
                // Favor a solid floor, or a roof for the hanging reaper.
                var score = (c.id*37 + seed + c.variant*5) and 15
                if (c.links and Way.S == 0) score += if (z == 3) 14 else 40
                if (c.links and Way.N == 0) score += if (z == 3) 40 else 14
                if (sides == (Way.W or Way.E)) score += 12
                if (pass == 0 && c.links == (Way.W or Way.E)) score += 96
                if (!c.interior) score += if (pass == 0) 128 else 12
                if (!c.enemy) score += 32
                else if (c.mutation || c.sentry) score -= 24
                if (score > bestScore) {
                    bestScore = score
                    best = c
                }
            }
            if (best != null) {
                best.enemy = true
                best.medium = MediumEnemy.entries[z]
            }
        }
        // Break up quiet stretches. Keep a retreat lane at lifts, hazards,
        // rest stops, narrow tunnels and the first Observatory lesson.
        for (c in cells) {
            if (c.zone < 0 || c.site != Site.OPEN || c.enemy || c.lair >= 0 ||
                c.room == cells[lairs[c.zone]].room || c.kind == Place.CHIMNEY ||
                c.kind == Place.WORKS || c.feature || c.wingGate > 0 || c.underpass ||
                c.zone == 0 && c.interior && !c.vault || !c.clearLane()) continue
            val horizontal = c.links and (Way.W or Way.E) != 0
            if ((c.id*7+c.variant*3+seed)%10 < if (horizontal) 8 else 5) c.enemy = true
        }
        // Give the later districts a few duels. Prefer an empty crossing,
        // then an ordinary patrol. Never put a returning blade in a swarm.
        for (z in 1 until ZONES) {
            var remaining = if (z <= 2) 2 else 4
            val offset = (seed+z*307)%cells.size
            for (pass in 0..1) for (i in cells.indices) {
                if (remaining == 0) break
                val c = cells[(i+offset)%cells.size]
                if (c.zone != z || c.interior || c.enemy != (pass == 1) || c.sunblade ||
                    c.medium != null || c.lair >= 0 || c.door >= 0 || c.feature || c.secret ||
                    c.cache || c.shrine || c.item != 0 || c.kind == Place.WORKS ||
                    c.links and (Way.E or Way.W) == 0 || c.links and Way.S != 0 ||
                    !c.clearLane() || c.enemy && (c.sentry || c.mutation)) continue
                c.sunblade = true
                c.enemy = true
                remaining--
            }
        }
        for (c in cells) {
            if (c.zone < 0 || c.medium != null || c.sunblade || c.sentry || c.feature || c.secret ||
                c.lair >= 0 || c.room == cells[lairs[c.zone]].room || c.underpass ||
                c.kind == Place.WORKS || c.kind == Place.CHIMNEY || c.wingGate != 0 ||
                c.zone == 0 && c.interior && !c.vault || !c.clearLane()) continue
            // A pair of scouts can guard an otherwise quiet stretch without
            // adding a bullet pattern. Leave rest stops and landmarks alone.
            if (!c.enemy) {
                if (c.site == Site.OPEN && (c.id*11+c.variant+seed)%4 != 0) c.wisps = 5
                continue
            }
            val deep = c.zone >= 3
            val chance = if (deep) 9 else if (c.zone == 0) 3 else 6
            if (c.trail == Trail.SPUR || (c.id+c.variant+seed)%10 < chance)
                c.wisps = if (deep) 7 else if (c.zone == 0) 1 else 3
        }
    }

    private fun Chunk.hasPatrolSpace(): Boolean {
        // Leave a break even when the next screen belongs to another district.
        if (col > 0 && cells[id-1].medium != null || col < COLS-1 && cells[id+1].medium != null ||
            links and Way.N != 0 && cells[id+COLS].medium != null ||
            links and Way.S != 0 && cells[id-COLS].medium != null) return false
        return clearLane()
    }

    private fun Chunk.clearLane(): Boolean {
        // A floor or ceiling gate needs the center of the shaft for its gems.
        if (ramp || id == deepGate && seals and (Way.S or Way.N) != 0) return false
        for (i in 0 until count) {
            val b = blocks[i]
            if (!b.oneWay && b.left < x+304 && b.right > x+16 && b.top > y+16 && b.bottom < y+224)
                return false
        }
        return true
    }

    private fun place(c: Chunk, item: Int) {
        c.enemy = false
        c.cache = false
        c.item = item
    }

    // Buildings sit in rooms with a flat landing. Prefer opposite ends of
    // a district so the two doors make a useful loop once both are open.
    private fun site(z: Int, origin: Chunk, far: Boolean): Chunk {
        var best = -1
        var score = Int.MIN_VALUE
        for (c in cells) {
            if (c.zone != z || c.interior || c.lair >= 0 || c.item != 0 || c.shrine ||
                c.door >= 0 || c.room < 0 || c.room == cells[lairs[z]].room ||
                c.kind == Place.WORKS || c.kind == Place.CHIMNEY || c.id == junction) continue
            val d = abs(c.col-origin.col) + abs(c.row-origin.row)
            val weight = (if (far) d else -d)*5 + choose(9) - (if (c.links and Way.N == 0) 0 else 7)
            if (weight > score) {
                score = weight
                best = c.id
            }
        }
        check(best >= 0)
        return cells[best]
    }

    private fun pair(a: Chunk, b: Chunk, lock: Int) {
        a.door = b.id
        b.door = a.id
        a.lock = lock
        b.lock = lock
        a.enemy = false
        b.enemy = false
        a.cache = false
        b.cache = false
    }

    private fun wingCell(z: Int, x: Int, y: Int, flip: Boolean): Chunk =
        cells[y*COLS + z*6+1 + if (flip) 4-x else x]

    private fun sanctuary(z: Int) {
        val porch = if (z == 0) cells[junction-1] else site(z,cells[lairs[z]],false)
        entrances[z] = porch.id
        val flip = z != 0 && choose(2) == 0
        val cut = 1+choose(3)
        val well = if (z == 0) 2 else 1+choose(3)
        val upperStart = choose(2)
        val type = when (z) {
            0,3 -> Place.CITY
            1,5 -> Place.GROVE
            2 -> Place.HALL
            else -> Place.HIVE
        }
        // Bits run from the front door to the far side, before mirroring.
        // Floor masks build the silhouette, risers place the actual shafts.
        // Keep the map at (2,1) and the vault threshold at (4,2).
        val ground = when (z) {
            1 -> 0b11011 // cistern sluice
            4 -> 0b01111
            else -> 0b11111
        }
        val middle = when (z) {
            2 -> 0b11110 // switchback over the bellows
            5 -> 0b11101 // isolated observation tower
            else -> 0b11111
        }
        val crown = when (z) {
            3 -> 0b11011 // twin spires
            4 -> 0b10101 // separate hive cells
            5 -> 0b11111
            else -> if (upperStart == 0) 0b11111 else 0b11110
        }
        val lowerRisers = when (z) {
            1 -> 0b01010
            2 -> if (well == 1) 0b01000 else 0b10000
            4 -> if (well == 1) 0b00101 else 0b01010
            5 -> 0b10101
            else -> 0b10001 or (1 shl well)
        }
        val upperRisers = when (z) {
            0 -> 0b10100 or (1 shl upperStart)
            1 -> 0b01010
            2 -> 0b00010
            4 -> 0b10101
            else -> 0b10001
        }
        for (level in 0..2) {
            val row = when (level) { 0 -> ground; 1 -> middle; else -> crown }
            val risers = when (level) { 0 -> 0; 1 -> lowerRisers; else -> upperRisers }
            for (x in 0..4) {
                val bit = 1 shl x
                if (row and bit == 0) continue
                val c = wingCell(z,x,COURT+level,flip)
                c.zone = z
                c.room = 24+z
                c.kind = if ((z == 2 || z == 5) && risers == 0 && lowerRisers and bit != 0)
                    Place.WORKS else type
                c.variant = choose(12)
                if (row and (bit shr 1) != 0) {
                    val west = if (flip) c.id else c.id-1
                    if ((z == 0 || z == 3) && level == 1 && x == cut) {
                        cells[west].shortcutWalls = Way.E
                        cells[west+1].shortcutWalls = Way.W
                    } else join(west,west+1)
                }
                if (risers and bit != 0) join(c.id-COLS,c.id)
                c.enemy = x in 1..3 && choose(3) == 0
            }
        }
        val station = wingCell(z,2,COURT+1,flip)
        station.chart = true
        station.enemy = false
        // This landing is directly above the map, accessible by a single
        // jump at each step even if the upper gallery is partitioned.
        if (z == 0) place(wingCell(z,2,COURT+2,flip),Gear.JETS)
        if (z >= 4) wingCell(z,if (z == 4) 2 else 3,COURT+2,flip).wingGate = 2
        val front = wingCell(z,0,COURT,flip)
        pair(porch,front,if (z == 3) Doors.ALL else 0)
        val back = site(z,porch,true)
        backDoors[z] = back.id
        // Local five-bit masks describe the columns in each vault. The low
        // path in the cistern and kiln is broken by a sealed spillway, so
        // the first crossing runs over its top. The memory sits off the main path.
        val fork = 1+choose(2)
        val stairs = when (z) {
            0 -> 1 or (1 shl fork)
            1 -> 0b10010
            2 -> 0b01001
            3 -> 0b10001
            4 -> 0b11101
            else -> 0b01100
        }
        val upper = when (z) {
            0 -> 0b01111
            3 -> 0b11011
            5 -> 0b11110
            else -> 0b11111
        }
        val spillway = when (z) { 1 -> 3; 2 -> 2; else -> -1 }
        val memoryX = when (z) { 1 -> 0; 2,5 -> 4; 3 -> 1; else -> 3 }
        for (x in 0..4) {
            val c = wingCell(z,x,VAULT,flip)
            c.zone = z
            c.room = 30+z
            c.kind = when {
                x == 0 || x == 4 -> type
                z == 2 && x == 3 -> Place.WORKS
                z == 4 -> Place.HIVE
                else -> Place.PASSAGE
            }
            c.variant = choose(12)
            c.enemy = x in 1..3 && stairs and (1 shl x) == 0
            if (x > 0) {
                val west = if (flip) c.id else c.id-1
                if (x == spillway) {
                    cells[west].shortcutWalls = Way.E
                    cells[west+1].shortcutWalls = Way.W
                } else join(west,west+1)
            }
            if (upper and (1 shl x) == 0) continue
            val high = cells[c.id+COLS]
            high.zone = z
            high.room = c.room
            high.shard = x == memoryX
            high.kind = if (high.shard || z == 4) type else Place.PASSAGE
            high.variant = choose(12)
            high.enemy = !high.shard && x == 1
            if (stairs and (1 shl x) != 0) join(c.id,high.id)
            if (x > 0 && upper and (1 shl (x-1)) != 0) {
                val west = if (flip) high.id else high.id-1
                join(west,west+1)
            }
        }
        if (z == 1) place(wingCell(z,3,VAULT+1,flip),Gear.PINION)
        pair(wingCell(z,4,COURT+2,flip),wingCell(z,0,VAULT,flip),Doors.inner[z])
        pair(wingCell(z,4,VAULT,flip),back,Doors.inner[z])
    }

    private fun placeInstruments() {
        for (z in 0 until ZONES) {
            val front = cells[cells[entrances[z]].door]
            val flip = front.links and Way.E == 0
            // The far end belongs to the vault. Never build through the
            // Belfry or the existing item and guard climbs on this floor.
            var count = 0
            for (x in 0..3) {
                val c = wingCell(z,x,COURT+2,flip)
                if (c.zone == z && c.item == 0 && c.links and Way.N == 0 && !c.cache)
                    destinations[count++] = c.id
            }
            val base = cells[destinations[choose(count)]]
            base.feature = false
            val top = cells[base.id+COLS]
            top.zone = z
            top.room = base.room
            top.variant = base.variant
            top.kind = Place.INSTRUMENT
            top.site = Site.LANDMARK
            join(base.id,top.id)
        }
    }

    private fun varyPassages() {
        // A low ceiling is safe only on a genuine shortcut. Flood once
        // without ANY of the candidates, so two shortcuts cannot lock
        // each other. Both ends must already belong to the free network.
        markReachable(useExits=true, avoidTunnels=true)
        for (c in cells) {
            if (c.zone < 0 || c.interior || c.room == 0 || c.lair >= 0 || c.seals != 0 ||
                c.shortcutWalls != 0 || c.id == start || c.room == cells[lairs[c.zone]].room ||
                c.item != 0 || c.door >= 0 || c.shrine || c.enemy || c.wisps != 0 ||
                c.ramp || c.basin != 0 || c.feature || c.wingGate != 0 ||
                c.trail != Trail.NONE && c.trail != Trail.SPUR ||
                boosterRoute.way(c.id) != 0 || skillRoute.way(c.id) != 0) continue
            if (c.underpass) {
                if (c.links == (Way.W or Way.E) && reachable[c.id-1] && reachable[c.id+1])
                    c.variant = 4
                continue
            }
            if (c.cache || c.kind == Place.WORKS || c.kind == Place.CHIMNEY ||
                c.kind == Place.RELAY || c.id == junction || c.id == junction+2*COLS) continue
            if (c.links == (Way.W or Way.E) && choose(4) == 0) {
                c.kind = if (choose(3) == 0) Place.CRUMBLE else Place.CROSSING
            } else if (c.links and Way.N != 0 && choose(3) == 0) c.kind = Place.SWITCHBACK
        }
    }

    // Grow an optional L-shaped room from a spare side wall. Never use a
    // live arena, a protected reward or either marked starting route as a
    // through path. All cells are empty before we join the single entrance.
    private fun addCourse(z: Int): Boolean {
        var startId = -1
        var width = 0
        var dir = 0
        var best = -1
        val span = 3+choose(2)
        for (c in cells) {
            if (c.zone != z || !borderRoom(c) || c.row >= SURFACE-1 ||
                c.basin != 0 || c.ramp || c.crossing || c.item != 0 || c.shrine || c.medium != null ||
                c.trail == Trail.ALCOVE || c.room == cells[lairs[z]].room ||
                c.id == start || boosterRoute.way(c.id) != 0 || skillRoute.way(c.id) != 0) continue
            for (d in -1..1 step 2) {
                for (n in 1..span) {
                    val id = c.id+d*n
                    if (c.col+d*n !in 0 until COLS || cells[id].zone >= 0) break
                    if (cells[id+COLS].zone >= 0) continue
                    val score = n*32+choose(32)
                    if (score > best) {
                        best = score
                        startId = c.id
                        dir = d
                        width = n
                    }
                }
            }
        }
        if (width < 2) return false
        val end = startId+dir*width
        line(startId,end,z)
        line(end,end+COLS,z)
        val brittle = 1+choose(width-1)
        for (i in 1..width+1) {
            val c = cells[if (i == width+1) end+COLS else startId+i*dir]
            c.room = FIRST_COURSE+z
            c.site = Site.RESERVED
            c.kind = when (i) {
                width+1 -> Place.SUMMIT
                width -> when (z) {
                    0,1 -> Place.ASCENT
                    2,4 -> Place.RUNWAY
                    else -> Place.NEEDLE
                }
                brittle -> Place.CRUMBLE
                else -> Place.CROSSING
            }
            c.cache = i == width+1
        }
        return true
    }

    // Reserve all six spires first. Spend leftover space on longer runs
    // without changing the random rolls or taking another spire's entrance.
    private fun extendCourse(z: Int) {
        val end = cells.first { it.zone == z && it.climb }
        val dir = if (end.links and Way.W != 0) 1 else -1
        val limit = when (z) { 0 -> 1; 1,2 -> 2; else -> 3 }
        var extra = 0
        for (n in 1..limit) {
            val id = end.id+dir*n
            if (end.col+dir*n !in 0 until COLS || cells[id].zone >= 0) break
            if (cells[id+COLS].zone < 0) extra = n
        }
        if (extra == 0) return
        val last = end.id+dir*extra
        val climb = end.kind
        // Only the original dead-end summit is vacated.
        val old = cells[end.id+COLS]
        old.zone = -1
        old.links = 0
        old.room = -1
        old.site = Site.OPEN
        old.kind = Place.PASSAGE
        old.cache = false
        end.links = end.links and Way.N.inv()
        line(end.id,last,z)
        line(last,last+COLS,z)
        for (i in 0..extra+1) {
            val c = cells[if (i == extra+1) last+COLS else end.id+dir*i]
            c.room = end.room
            c.site = Site.RESERVED
            c.kind = when (i) {
                extra+1 -> Place.SUMMIT
                extra -> climb
                else -> Place.CROSSING
            }
            c.cache = i == extra+1
        }
    }

    private fun buildLandscapes() {
        for (z in 0 until ZONES) makeBasin(z)
        // Look for a way back from a high ledge after all six footprints
        // have been rolled. A loop must not displace another overlook.
        for (c in cells) if (c.basin == 6) {
            val side = if (c.links and Way.W != 0) 1 else -1
            if (!skywalk(c,side)) skywalk(cells[c.id-2*side],-side)
        }
        // Use clear passages and bends. Keep the plinths, spires and
        // tunnels, with room to land on both sides of a frontier or arena.
        for (c in cells) {
            if (!clearGround(c)) continue
            // Bank the closed end of a bend. Leave the middle flat for
            // the ordinary jump sequence and the full drop back down.
            if (c.links == (Way.N or Way.E)) c.contour = Contour.WEST_BANK
            if (c.links == (Way.N or Way.W)) c.contour = Contour.EAST_BANK
            if (c.links != (Way.W or Way.E)) continue
            val east = cells[c.id+1]
            if (east.zone == c.zone && east.links == c.links && clearGround(east) &&
                cells[c.id-1].contour != Contour.RIDGE_EAST) {
                // Let long caves roll from one wall of rock to the next.
                // Leave occasional open ridges, especially in Rime Choir.
                if (c.kind == Place.PASSAGE && east.kind == Place.PASSAGE && c.zone != 5) {
                    c.contour = Contour.CAVE_WEST
                    var end = east
                    while (end.col < COLS-1) {
                        val next = cells[end.id+1]
                        if (next.zone != c.zone || next.kind != Place.PASSAGE ||
                            next.links != c.links || !clearGround(next)) break
                        end.contour = Contour.CAVE_MIDDLE
                        end = next
                    }
                    end.contour = Contour.CAVE_EAST
                } else {
                    c.contour = Contour.RIDGE_WEST
                    east.contour = Contour.RIDGE_EAST
                }
            } else {
                c.contour = landscape((seed+c.col+3*c.row+c.variant+c.zone)%ZONES)
            }
        }
    }

    private fun clearGround(c: Chunk) = borderRoom(c) && !c.ramp && c.basin == 0 &&
        (c.site == Site.OPEN || c.trail == Trail.SPUR && !c.enemy && !c.cache) && c.links and Way.S == 0 &&
        (c.links and Way.W == 0 || cells[c.id-1].lair < 0) &&
        (c.links and Way.E == 0 || cells[c.id+1].lair < 0) &&
        (c.kind != Place.PASSAGE || c.variant !in 1..3)

    private fun landscape(style: Int) = when (style) {
        0 -> Contour.FOOTHILLS
        1 -> Contour.SADDLE
        2 -> Contour.SCARP
        3 -> Contour.MESA
        4 -> Contour.TERRACES
        else -> Contour.PEAK
    }

    private fun skywalk(ledge: Chunk, d: Int): Boolean {
        for (distance in 1..4) {
            if (ledge.col+d*distance !in 0 until COLS) return false
            val end = cells[ledge.id+d*distance]
            if (end.zone < 0) continue
            if (!borderRoom(end) || end.basin != 0 || end.ramp) return false
            // The original unlock checks still govern cross-biome seams.
            line(ledge.id,end.id,ledge.zone)
            for (i in 1 until distance) {
                val span = cells[ledge.id+d*i]
                span.room = ledge.room
                span.kind = if (ledge.zone >= 3) Place.CITY else Place.HALL
                span.site = Site.RESERVED
                span.enemy = i%2 == 1
            }
            return true
        }
        return false
    }

    private fun makeBasin(z: Int) {
        var entry = -1
        var side = 0
        var best = -1
        for (c in cells) {
            if (c.zone != z || !borderRoom(c) || c.row >= SURFACE-1) continue
            for (d in -1..1 step 2) {
                if (c.col+3*d !in 0 until COLS) continue
                var open = true
                for (i in 1..3) {
                    val id = c.id+i*d
                    if (cells[id].zone >= 0 || cells[id+COLS].zone >= 0) open = false
                }
                if (!open) continue
                val score = choose(16)+if (c.links and (Way.W or Way.E) != 0) 16 else 0
                if (score > best) {
                    best = score
                    entry = c.id
                    side = d
                }
            }
        }
        if (entry < 0) return
        line(entry,entry+3*side,z)
        line(entry+side+COLS,entry+3*side+COLS,z)
        for (i in 1..3) {
            val id = entry+i*side
            join(id,id+COLS)
            for (level in 0..1) {
                val c = cells[id+level*COLS]
                c.room = 1700+z
                c.kind = if (z == 4) Place.HIVE else Place.GROVE
                c.basin = if (level == 0) i else i+3
                if (c.basin == 1) c.contour = landscape(z)
                if (c.basin == 2) c.contour = if (c.variant%2 == 0) Contour.CREST else Contour.WIDE_CREST
                c.site = Site.RESERVED
                c.enemy = level == 1 && i != 2
            }
        }
        // Neither branch blocks the floor. The far ledge rewards exploring
        // the other side of the gap.
        cells[entry+3*side].cache = true
    }

    private fun touch(id: Int, zone: Int) {
        if (cells[id].zone < 0) cells[id].zone = zone
    }

    // Reserve space for the authored opening, then scatter long, tall and
    // compact clusters. A one-cell gutter lets tunnels wrap around a cluster
    // even if it sits against the rim. Branches can grow into any free space.
    private fun arrangeDistricts() {
        widths[0] = 13
        heights[0] = 12
        repeat(32) {
            var placed = 0
            for (z in origins.indices) {
                if (z != 0) {
                    widths[z] = 9+choose(6)
                    heights[z] = 7+(14-widths[z])*3/4+choose(2)
                }
                val w = widths[z]
                val h = heights[z]
                for (tryAt in 0 until 96) {
                    val x = choose(COLS-w+1)
                    val y = choose(SURFACE-h+1)
                    var clear = true
                    for (i in 0 until z) {
                        val other = cells[origins[i]]
                        if (x <= other.col+widths[i] && x+w >= other.col &&
                            y <= other.row+heights[i] && y+h >= other.row) {
                            clear = false
                            break
                        }
                    }
                    if (!clear) continue
                    origins[z] = y*COLS+x
                    placed++
                    break
                }
                if (placed == z) break
            }
            if (placed == ZONES) return
        }
        // A bounded fallback for unusually fragmented rolls.
        for (z in origins.indices) {
            origins[z] = (z%3)*15+(z/3*14+choose(3))*COLS
        }
    }

    private fun seal(a: Int, b: Int) {
        val low = minOf(a,b)
        val high = maxOf(a,b)
        val side = if (high-low == 1) Way.E else Way.N
        cells[low].seals = cells[low].seals or side
        cells[high].seals = cells[high].seals or (side shr 1)
    }

    // Flood outward from the growing network, never through another room.
    // The first five districts have a free spanning tree. Add alternate
    // approaches to different neighbors, then shorter guardian shortcuts.
    private fun linkDistricts(): Boolean {
        neighbors.fill(0)
        val early = ((1 shl ZONES)-1) xor (1 shl 3)
        var reached = 1
        while (reached != early) {
            markReachable()
            val z = route(reached,early xor reached,false,fromStart=true)
            if (z < 0) return false
            reached = reached or (1 shl z)
        }
        if (route(early,1 shl 3,true) < 0) return false
        val first = choose(ZONES)
        var free = 2
        for (i in origins.indices) {
            val z = (i+first)%ZONES
            val from = 1 shl z
            val targets = early and (neighbors[z] or from).inv()
            val locked = z == 3 || free == 0
            if (route(from,targets,locked,16) >= 0) {
                if (!locked) free--
                continue
            }
            route(from,early and from.inv(),true,9)
        }
        return true
    }

    // Stepping into either half of a live arena shuts its doors. Only
    // extend the free network from the component on this side of a fight.
    private fun markReachable(useExits: Boolean = false, avoidTunnels: Boolean = false,
                              origin: Int = start, district: Int = -1) {
        reachable.fill(false)
        reachable[origin] = true
        queue[0] = origin
        var head = 0
        var tail = 1
        while (head < tail) {
            val c = cells[queue[head++]]
            if (c.lair >= 0) continue
            val paths = if (useExits) c.exits else c.links and c.seals.inv()
            for (i in offsets.indices) {
                if (paths and (1 shl i) == 0) continue
                val id = c.id+offsets[i]
                if (reachable[id] || district >= 0 && cells[id].zone != district ||
                    useExits && cells[id].slideGate || avoidTunnels && cells[id].underpass) continue
                reachable[id] = true
                queue[tail++] = id
            }
        }
    }

    private fun route(sources: Int, targets: Int, locked: Boolean,
                      limit: Int = SURFACE*COLS, fromStart: Boolean = false): Int {
        if (targets == 0) return -1
        parent.fill(-1)
        var tail = 0
        val startAt = choose(parent.size)
        for (index in parent.indices) {
            val id = (index+startAt)%parent.size
            val c = cells[id]
            if (fromStart && !reachable[id]) continue
            if (c.zone < 0 || sources and (1 shl c.zone) == 0 || !borderRoom(c)) continue
            if (limit < parent.size && nearCrossing(c)) continue
            parent[id] = id
            queue[tail++] = id
        }
        var head = 0
        var distance = 0
        val turn = choose(4)
        while (head < tail && distance < limit) {
            distance++
            val end = tail
            while (head < end) {
                val id = queue[head++]
                for (k in 0..3) {
                    val d = (turn+k)%4
                    if (d == 0 && cells[id].col == 0 || d == 1 && cells[id].col == COLS-1) continue
                    if (cells[id].links and (1 shl d) != 0) continue
                    val next = id+offsets[d]
                    if (next !in parent.indices || parent[next] >= 0) continue
                    val c = cells[next]
                    if (c.zone < 0) {
                        parent[next] = id
                        queue[tail++] = next
                    } else if (targets and (1 shl c.zone) != 0 && borderRoom(c)) {
                        if (limit < parent.size && nearCrossing(c)) continue
                        parent[next] = id
                        carve(next,distance,locked)
                        return c.zone
                    }
                }
            }
        }
        return -1
    }

    // Do not put a shortcut alongside the very passage it is meant to save.
    private fun nearCrossing(c: Chunk): Boolean {
        for (i in offsets.indices) {
            if (c.links and (1 shl i) == 0) continue
            val next = cells[c.id+offsets[i]]
            if (next.zone != c.zone) return true
            for (j in offsets.indices) if (next.links and (1 shl j) != 0 &&
                cells[next.id+offsets[j]].zone != c.zone) return true
        }
        return false
    }

    // Each half belongs to its own district, including winding crossings.
    private fun carve(end: Int, distance: Int, locked: Boolean) {
        var start = end
        repeat(distance) { start = parent[start] }
        val a = cells[start].zone
        val b = cells[end].zone
        neighbors[a] = neighbors[a] or (1 shl b)
        neighbors[b] = neighbors[b] or (1 shl a)
        val boundary = distance/2
        var id = end
        for (i in 0 until distance) {
            val back = parent[id]
            touch(back,if (i < boundary) b else a)
            join(minOf(id,back),maxOf(id,back))
            if (locked && i == boundary) seal(id,back)
            id = back
        }
    }

    // Curl blind passages back into the nearest safe gallery. Never pierce
    // an arena, the opening, a hidden trial or a cracked partition.
    private fun finishTunnels() {
        for (c in cells) {
            if (!borderRoom(c) || c.links.countOneBits() != 1 || c.item != 0 || c.shrine) continue
            val turn = choose(4)
            search@ for (length in 1..4) for (k in 0..3) {
                val d = (turn+k)%4
                if (c.links and (1 shl d) != 0) continue
                val step = offsets[d]
                val id = c.id+step*length
                if (id !in parent.indices || d < 2 && cells[id].row != c.row) continue
                val other = cells[id]
                if (!borderRoom(other) || other.item != 0 || other.shrine) continue
                var clear = true
                for (i in 1 until length) if (cells[c.id+step*i].zone >= 0) clear = false
                if (!clear) continue
                line(c.id,id,c.zone)
                for (i in 1 until length) {
                    val span = cells[c.id+step*i]
                    span.kind = Place.HALL
                    span.site = Site.OPEN
                }
                if (c.zone != other.zone) seal(id-step,id)
                break@search
            }
        }
    }

    // The front door used to be optional. If it rolled behind its own
    // guardian, trade places with the vault exit or move to a free landing.
    private fun connectCourt(z: Int): Boolean {
        val old = cells[entrances[z]]
        if (reachable[old.id]) return true
        val front = cells[old.door]
        val back = cells[backDoors[z]]
        if (reachable[back.id]) {
            pair(old,cells[back.door],back.lock)
            pair(back,front,front.lock)
            entrances[z] = back.id
            backDoors[z] = old.id
            return true
        }
        var best = -1
        var distance = Int.MAX_VALUE
        for (c in cells) {
            if (c.zone != z || c.interior || !reachable[c.id] || c.id == start ||
                c.course || c.kind == Place.CHIMNEY || c.crossing || !c.openingSite() ||
                c.room == cells[lairs[z]].room || c.cache || c.id == junction ||
                boosterRoute.way(c.id) != 0 || skillRoute.way(c.id) != 0) continue
            val d = abs(c.col-old.col)+abs(c.row-old.row)
            if (d < distance) {
                best = c.id
                distance = d
            }
        }
        if (best < 0) return false
        old.door = -1
        old.lock = 0
        val porch = cells[best]
        porch.reserveLanding()
        porch.site = Site.LANDMARK
        pair(porch,front,front.lock)
        entrances[z] = best
        return true
    }

    // Tunnels and overlooks can both reach Violet Deep. Keep one seam
    // into the part of the district containing the Empty Cathedral.
    // Trim only the shared edge. Each half remains a local passage.
    private fun placeDeepGate(): Boolean {
        markReachable(origin=entrances[3], district=3)
        val lair = lairs[3]
        if (!reachable[lair] && !reachable[lair+1]) return false
        var best = -1
        var direction = -1
        var score = -1
        for (c in cells) {
            if (c.zone != 3 || c.interior || !reachable[c.id]) continue
            for (i in offsets.indices) if (c.links and (1 shl i) != 0) {
                val outer = cells[c.id+offsets[i]]
                if (outer.zone == 3) continue
                val weight = (if (i < 2) 4 else 0) + (if (outer.door < 0) 2 else 0) +
                    (if (outer.basin == 0) 1 else 0)
                if (weight > score) {
                    best = c.id
                    direction = i
                    score = weight
                }
            }
        }
        if (best < 0) return false
        deepGate = best+offsets[direction]
        if (direction >= 2) {
            val shaft = cells[deepGate]
            shaft.enemy = false
            shaft.wisps = 0
            // Closing the shaft must not turn the approach into a slide tunnel.
            if (shaft.kind == Place.PASSAGE && (shaft.variant == 0 || shaft.variant == 4))
                shaft.kind = Place.HALL
        }
        for (c in cells) if (c.zone == 3 && !c.interior) {
            for (i in offsets.indices) if (c.links and (1 shl i) != 0) {
                val other = cells[c.id+offsets[i]]
                if (other.zone == 3) continue
                if (c.id == best && i == direction) {
                    seal(c.id,other.id)
                } else {
                    val here = (1 shl i).inv()
                    val there = (1 shl (i xor 1)).inv()
                    c.links = c.links and here
                    c.seals = c.seals and here
                    other.links = other.links and there
                    other.seals = other.seals and there
                }
            }
        }
        return true
    }

    // A single outdoor entrance. Nothing generated later can reach the
    // reward from above or from the district on the other side of the wall.
    private fun rewardAlcove(z: Int, item: Int): Boolean {
        var entrance = -1
        var prize = -1
        var best = -1
        for (c in cells) {
            if (c.zone != z || !borderRoom(c) || c.basin != 0 || c.ramp ||
                c.shrine || c.item != 0) continue
            for (i in offsets.indices) {
                val d = offsets[i]
                if (i < 2 && c.col+d !in 0 until COLS || c.id+d !in parent.indices ||
                    cells[c.id+d].zone >= 0) continue
                val score = choose(16) + (if (i < 2) 64 else 0) + (if (c.links and Way.S == 0) 16 else 0) +
                    (if (c.links.countOneBits() == 1) 32 else 0)
                if (score > best) {
                    best = score
                    entrance = c.id
                    prize = c.id+d
                }
            }
        }
        if (prize < 0) return false
        val c = cells[prize]
        c.zone = z
        c.kind = Place.HALL
        c.trail = Trail.ALCOVE
        c.site = Site.RESERVED
        c.item = item
        join(minOf(prize,entrance),maxOf(prize,entrance))
        seal(entrance,prize)
        return true
    }

    private fun borderRoom(c: Chunk) = c.zone >= 0 && c.row < SURFACE && c.room != 0 &&
        c.lair < 0 && c.seals == 0 && !c.guarded && !c.secret && c.door < 0 && c.wingGate == 0 && !c.feature &&
        c.shortcutWalls == 0 && !c.underpass && c.kind != Place.CHIMNEY && c.kind != Place.WORKS

    // Four separated chambers per district. Chambers can have terraces,
    // skylights, machine galleries, or the dense decks of a hive or city.
    private fun district(z: Int) {
        val origin = origins[z]
        val bossRoom = if (z == 0) 0 else choose(4)
        val special = (bossRoom+1+choose(3))%4
        val base = z*4
        for (i in 0..3) {
            val home = z == 0 && i == 0
            val col = when {
                home -> 3
                z == 0 -> if (i%2 == 0) 2+choose(2) else 9+choose(2)
                i%2 == 0 -> 1+choose(2)
                else -> widths[z]-3-choose(minOf(2,widths[z]-8))
            }
            val row = when {
                home -> 2
                z == 0 -> if (i < 2) 2+choose(2) else 7+choose(3)
                i < 2 -> choose(2)
                else -> heights[z]-3-choose(minOf(2,heights[z]-6))
            }
            val center = origin+row*COLS+col
            hubs[base+i] = center
            if (home) junction = center-1
            val kind = when {
                i == bossRoom -> Place.HALL
                i == special && (z == 2 || z == 5) -> Place.WORKS
                i == special && z == 4 -> Place.HIVE
                i == special && z == 3 -> Place.CITY
                i == special || z == 0 || z == 4 -> Place.GROVE
                else -> Place.HALL
            }
            val dense = kind == Place.HIVE || kind == Place.CITY
            val width = if (dense || home) 4 else 3+choose(2)
            val height = when {
                i == bossRoom -> 1
                dense -> 3
                i == special || choose(3) != 0 -> 2
                else -> 1
            }
            val profile = (cells[center].variant+z+i)%4
            val full = (1 shl width)-1
            var below = 0
            for (level in 0 until height) {
                val left = center-1+level*COLS
                // Terraces, twin towers, a set-back crown or a skybridge.
                // A bridge crosses the void between two independent risers.
                val rowMask = when {
                    level == 0 -> full
                    dense && profile == 3 -> if (level == 1) 0b1001 else full
                    dense && profile == 2 -> if (level == 1) full else 0b0110
                    profile == 1 -> 1 or (1 shl (width-1))
                    profile == 0 -> full shr level
                    else -> (full shl level) and full
                }
                val split = if (level == 1) 1+choose(width-1) else -1
                for (x in 0 until width) {
                    val bit = 1 shl x
                    if (rowMask and bit == 0) continue
                    val id = left+x
                    touch(id,z)
                    val c = cells[id]
                    c.kind = if (home && x > 0) Place.GROVE else kind
                    c.room = base+i
                    // A cracked partition between two separately climbable galleries.
                    if (rowMask and (bit shr 1) != 0 && x != split) join(id-1,id)
                    if (below and bit != 0) join(id-COLS,id)
                }
                below = rowMask
            }
            if (i == bossRoom) {
                val arena = if (home) lanternApproach() else center
                lairs[z] = arena
                cells[arena].boss = true
                cells[arena].lair = arena
                cells[arena+1].lair = arena
                // Leave a walkable landing beyond the far shutter even
                // when this hub rolled only three cells across.
                val landing = cells[arena+2]
                if (landing.zone < 0) {
                    landing.zone = z
                    landing.kind = Place.HALL
                    landing.room = base+i
                }
                join(arena+1,landing.id)
            }
        }
        // Omit one side of the loop, with occasional full circuits.
        val omit = if (z == 3 || z == 4) 4 else choose(5)
        if (omit != 0) connect(if (z == 0) lairs[0]+1 else hubs[base],hubs[base+1],true)
        if (omit != 1) connect(hubs[base+2],hubs[base+3],true)
        if (z == 0 || omit != 2) {
            // Branch from the upper landing, leaving Signal Shaft isolated.
            val west = if (z == 0) junction+2+2*COLS else hubs[base]
            connect(west,hubs[base+2],false)
        }
        if (omit != 3) connect(hubs[base+1],hubs[base+3],false)
    }

    // The two rows below the Observatory are reserved for the opening.
    // Use existing seed rolls so the other districts retain their layouts.
    private fun approach() {
        val west = junction-COLS
        val roll = cells[junction].variant
        start = west-COLS+1+roll%2
        ascent = west-COLS+5+roll/2%2
        line(start,ascent,0)
        join(ascent,ascent+COLS)
        line(west,ascent+COLS,0)
        join(west,junction)
        for (row in 0..1) {
            for (id in (if (row == 0) start else west)..ascent+row*COLS) {
                val c = cells[id]
                c.room = 0
                c.kind = when {
                    id == relay -> Place.RELAY
                    id == ascent || id == west -> Place.HALL
                    id == ascent+COLS -> Place.TERRACE
                    c.variant%3 == 0 -> Place.GROTTO
                    c.variant%3 == 1 -> Place.TERRACE
                    else -> Place.GROVE
                }
            }
        }
        cells[west+1].wisps = 5
        if (ascent-start > 3) cells[start+2].contour = Contour.FOOTHILLS
        // Every opening has this clear return stretch after the Booster.
        cells[west+2].contour = Contour.SADDLE
    }

    // Climb at the end of the grove, cross back west and climb again.
    // The high road ends just before the eastern district hub (column 8+).
    private fun lanternApproach(): Int {
        val foot = junction+3
        val turn = foot+COLS-1
        val crest = turn+COLS
        val arena = origins[0]+6+4*COLS
        line(foot,foot+COLS,0)
        line(turn,turn+1,0)
        line(turn,crest,0)
        line(crest,arena+1,0)
        for (id in turn..turn+1) {
            cells[id].room = 0
            cells[id].kind = Place.CITY
        }
        for (id in crest..arena+1) {
            cells[id].room = 0
            cells[id].kind = if (id < arena) Place.GROVE else Place.HALL
        }
        return arena
    }

    private fun connect(from: Int, to: Int, horizontal: Boolean) {
        val a = cells[from]
        val b = cells[to]
        if (horizontal) {
            val bend = (a.col+b.col)/2+choose(3)-1
            val elbow = a.row*COLS+bend
            line(from,elbow,a.zone)
            line(elbow,b.row*COLS+bend,a.zone)
            line(b.row*COLS+bend,to,a.zone)
        } else {
            val bend = minOf((a.row+b.row+1)/2+choose(2),b.row-1)
            val elbow = bend*COLS+a.col
            line(from,elbow,a.zone)
            line(elbow,bend*COLS+b.col,a.zone)
            line(bend*COLS+b.col,to,a.zone)
        }
    }

    private fun line(from: Int, to: Int, zone: Int) {
        val step = if (from/COLS == to/COLS) 1 else COLS
        var id = minOf(from,to)
        val end = maxOf(from,to)
        while (id < end) {
            touch(id,zone)
            touch(id+step,zone)
            join(id,id+step)
            id += step
        }
    }

    private fun remote(z: Int): Chunk {
        var score = -1
        var choice = -1
        val lair = cells[lairs[z]]
        for (c in cells) {
            if (c.zone != z || c.interior || c.door >= 0 || c.id == junction || c.lair >= 0 || c.shrine || c.item != 0 ||
                c.kind == Place.CHIMNEY || c.room == lair.room) continue
            val distance = abs(c.col-lair.col) + abs(c.row-lair.row)
            val deadEnd = c.links and (c.links-1) == 0
            val value = distance + choose(9) + if (deadEnd) 16 else 0
            if (value > score) {
                choice = c.id
                score = value
            }
        }
        check(choice >= 0)
        return cells[choice]
    }
    fun accessible(zone: Int, keys: Int) = zone in 0 until ZONES &&
        (zone != 3 || Doors.open(Doors.ALL,keys))

    // A shared lock belongs to the west or south side. Violet Deep takes
    // precedence from either direction, even on a late-grown shortcut.
    fun sealKey(c: Chunk, side: Int): Int {
        val other = cells[c.id+offsets[side.countTrailingZeroBits()]]
        if (c.zone == 3 || other.zone == 3) return Doors.ALL
        return Doors.inner[if (c.id < other.id) c.zone else other.zone]
    }

    fun frontierHint(c: Chunk, keys: Int): String {
        val closed = c.seals and c.exits.inv()
        if (closed == 0) return ""
        return Doors.requirement(sealKey(c,closed.takeLowestOneBit()),keys)
    }

    // Only guardian seals close links. Height, momentum and the one-way
    // landings decide which climbs a player can make.
    fun unlock(keys: Int, deepOpen: Boolean = true) {
        movingCount = 0
        pool.reset()
        for (c in cells) {
            c.blocks.fill(vacant)
            if (c.zone < 0) continue
            var exits = c.links
            var seals = c.seals
            while (seals != 0) {
                val side = seals.takeLowestOneBit()
                val lock = sealKey(c,side)
                if (!Doors.open(lock,keys) || lock == Doors.ALL && !deepOpen) exits = exits and side.inv()
                seals = seals xor side
            }
            c.exits = exits
            c.gates = 0
            terrain(c)
            if (c.lift >= 0) moving[movingCount++] = c.id
            else c.crumbleSlot = crumbleSlot(c).toByte()
        }
    }

    // Keep the generator's route graph separate from live shutters.
    // Restoring any temporary gate also restores the unanswered seals.
    fun closeSleeping(awake: Int) {
        for (z in lairs.indices) {
            val hall = cells[lairs[z]]
            if (hall.boss && awake and (1 shl z) == 0) sealArena(hall)
        }
    }

    fun sleepingSide(c: Chunk): Int {
        if (c.lair >= 0 || c.interior) return 0
        var blocked = c.links and c.exits.inv()
        while (blocked != 0) {
            val side = blocked.takeLowestOneBit()
            val next = cells[c.id+offsets[side.countTrailingZeroBits()]]
            if (next.lair >= 0) return side
            blocked = blocked xor side
        }
        return 0
    }

    // Keep the court marker after leaving a shutter, including a first
    // encounter from a shaft above or below either half of the arena.
    fun sawApproach(zone: Int): Boolean {
        for (half in 0..1) {
            val c = cells[lairs[zone]+half]
            for (k in offsets.indices) if (c.gates and (1 shl k) != 0 &&
                cells[c.id+offsets[k]].seen) return true
        }
        return false
    }

    // Prize rooms have a single entrance. Solidify the landing only after
    // both feet clear it. A closed bridge cannot be dropped through.
    fun trialDoor(c: Chunk, close: Boolean) {
        val side = if (close) c.exits else c.gates
        if (side == 0) return
        val index = side.countTrailingZeroBits()
        check(side == Way.S || side == Way.W || side == Way.E)
        val entrance = cells[c.id+offsets[index]]
        val reverse = 1 shl (index xor 1)
        c.gates = if (close) side else 0
        c.exits = if (close) 0 else side
        entrance.exits = if (close) entrance.exits and reverse.inv() else entrance.exits or reverse
        terrain(c)
    }

    // Keep the two screens connected. Close every outside approach, including
    // shafts. The permanent links restore the exact route on death or victory.
    fun sealArena(west: Chunk) {
        for (i in 0..1) {
            val c = cells[west.id+i]
            val seam = if (i == 0) Way.E else Way.W
            c.gates = c.exits and seam.inv()
            for (k in 0..3) if (c.gates and (1 shl k) != 0) {
                val neighbor = cells[c.id+when (k) {
                    0 -> -1
                    1 -> 1
                    2 -> -COLS
                    else -> COLS
                }]
                neighbor.exits = neighbor.exits and (1 shl (k xor 1)).inv()
            }
            c.exits = seam
            terrain(c)
        }
    }

    fun gearWall(c: Chunk, side: Int) = c.cracks and side != 0 &&
        cells[c.id+if (side == Way.E) 1 else -1].trail == Trail.BREACH

    fun breakThrough(x: Int, y: Int, dir: Int): Boolean {
        val c = cell(x,y)
        val side = if (dir > 0) Way.E else Way.W
        if (c.cracks and side == 0) return false
        val other = cells[c.id+dir]
        val back = if (dir > 0) Way.W else Way.E
        join(minOf(c.id, other.id), maxOf(c.id, other.id))
        c.exits = c.exits or side
        other.exits = other.exits or back
        terrain(c)
        terrain(other)
        return true
    }

    private fun terrain(c: Chunk) {
        val exits = c.exits
        c.count = 0
        c.crumbleSlot = -1
        c.crumble = 0
        val south = exits and Way.S != 0
        val north = exits and Way.N != 0
        val arena = c.lair >= 0
        c.lift = -1
        if (c.kind == Place.CHIMNEY) {
            c.step(96,0)
            for (side in 0..1) for (level in 0..3)
                c.block(WorldArt.CRAG,side*192,minOf(176,level*64),128,64)
            return
        }
        if (c.cosmic && !arena) return c.skyTerrain()
        val openDeck = south && c.room > 0 && cells[c.id-COLS].room == c.room
        // A shaft has a landing in the middle. Leave its sides open unless
        // the player can walk in from that side. Keep arena floors continuous.
        val centerLanding = south && c.basin < 4 && !arena && !c.guarded && !c.instrument && c.shortcutWalls == 0 && c.id != junction
        if (c.kind == Place.SUMMIT && cells[c.id-COLS].kind == Place.RUNWAY) {
            // A charge can finish near either wall. Catch every vertical
            // launch and let the player walk over to the heart.
            c.block(WorldArt.BRIDGE,0,0,320,16)
        } else if (c.basin >= 4 && south) {
            c.block(WorldArt.SHELF,0,0,96,16)
            c.block(WorldArt.SHELF,224,0,96,16)
        } else if (centerLanding) {
            c.step(96,0)
            // Always join a skull door to a landing, even over an open shaft.
            if (exits and Way.W != 0 && (!openDeck || cells[c.id-1].lair >= 0))
                c.block(WorldArt.SHELF,0,0,96,16)
            if (exits and Way.E != 0 && (!openDeck || cells[c.id+1].lair >= 0))
                c.block(WorldArt.SHELF,224,0,96,16)
        } else c.block(if (south) WorldArt.BRIDGE else WorldArt.FLOOR,0,0,320,16)
        if (arena) {
            if (ascended && c.id == lairs[3]+1) c.skyBridge()
            // The opening below the lintel is 80px high. During a fight
            // the same wall reaches the floor. Never wall off the center.
            val bottom = if (exits and c.arenaSide == 0) 16 else LINTEL
            c.block(WorldArt.WALL,if (c.arenaSide == Way.W) 0 else 304,bottom,16,240-bottom)
            if (!north) c.block(WorldArt.FLOOR,0,224,320,16)
            else {
                // Only one-way steps may return under the player on victory.
                if (!ascended || c.id != lairs[3]+1) c.step(48,80)
                c.step(128,160)
            }
            return
        }
        // A central shaft landing stops short of both walls. Carry the
        // stone down to the next room wherever that floor strip is absent.
        val foot = if (centerLanding) 0 else 16
        if (exits and Way.W == 0) c.block(WorldArt.WALL,0,foot,16,240-foot)
        if (exits and Way.E == 0) c.block(WorldArt.WALL,304,foot,16,240-foot)
        if (c.row == ROWS-1 || c.row == SURFACE-1 || cells[c.id+COLS].zone < 0 || c.seals and Way.N != 0 && !north ||
            c.trail == Trail.ALCOVE && !north ||
            c.guarded || c.instrument || c.crossing || c.kind == Place.SUMMIT || c.switchX != 0) c.block(WorldArt.FLOOR,0,224,320,16)
        if (c.kind == Place.SWITCHBACK) {
            c.switchback()
            return
        }
        if (c.crossing || c.climb) {
            c.courseTerrain()
            return
        }
        if (c.kind == Place.SUMMIT) return
        if (north && cells[c.id+COLS].instrument) {
            // Overlapping landings make the entire climb possible with one jump.
            c.step(64,80)
            c.step(128,160)
            return
        }
        // A double jump reaches the high perch in the Belfry.
        if (c.belfry) {
            c.block(WorldArt.SHELF,112,160,96,16)
            return
        }
        if (c.basin in 1..3) {
            if (c.basin == 2) {
                // A high jump from the crest reaches the escape ledge.
                // In tide and spore country it dips within a normal jump.
                if (c.zone == 1 || c.zone == 4) {
                    c.lift = c.count
                    c.step(96,driveY(c,motorTick))
                } else c.block(WorldArt.SHELF,c.summit-48,168,96,16)
            } else if (c.basin == 1) {
                // Rise with the entry ridge. An ordinary jump from the
                // middle reaches the first perch, then the high side decks.
                val first = c.rampRise(c.centerX)+72
                c.step(96,first)
                c.block(WorldArt.SHELF,32,first+64,96,16)
                c.block(WorldArt.SHELF,192,first+64,96,16)
            } else {
                val high = c.zone == 2 || c.zone == 3
                val stagger = c.zone == 1 || c.zone == 4
                c.step(if (stagger) 72 else 32,if (high) 72 else 56)
                c.step(if (stagger) 112 else 160,if (high) 152 else 128)
                c.block(WorldArt.SHELF,24,if (high) 200 else 184,96,16)
                c.block(WorldArt.SHELF,200,if (high) 200 else 184,96,16)
            }
            return
        }
        if (c.ferry) {
            c.lift = c.count
            c.step(driveX(c,motorTick),64)
        } else if (c.basin == 4 || c.basin == 6) {
            val u = if (c.basin == 4) 24 else 200
            if (c.zone == 3 || c.zone == 5) c.block(WorldArt.SHELF,u,104,96,16)
            if (c.zone == 1 || c.zone == 4) c.block(WorldArt.SHELF,112,56,96,16)
        }
        if (c.ramp && north) {
            val west = c.contour == Contour.WEST_BANK
            c.step(if (west) 120 else 72,80)
            c.step(if (west) 64 else 128,160)
        }
        if (c.basin >= 4 || c.ramp) return
        if (c.wingGate > 0 || c.guarded) {
            if (c.wingGate == 1 && north && c.switchX == 0) c.step(96,160)
            return
        }
        if (c.feature && (c.zone == 1 || c.zone == 4)) {
            c.lift = c.count
            c.step(96,driveY(c,motorTick))
        } else if (c.feature && c.zone != 0) {
            // A single refuge over the moving hazard. Leave the floor clear.
            c.step(if (c.variant%2 == 0) 16 else 176,80)
        } else if (c.kind == Place.WORKS) {
            c.lift = c.count
            c.step(96,driveY(c,motorTick))
            if (north) c.step(if (c.col%2 == 0) 48 else 144,160)
        } else if (c.kind == Place.RELAY) {
            c.step(80,80)
            c.step(if (north) 96 else 176,152)
        } else if (c.id == junction) {
            c.step(128,80)
            if (north) c.step(144-c.variant/4*48,160)
        } else if (north) {
            c.riser()
        } else if (c.site == Site.LANDMARK) {
            // Keep the entrance and pickups free of overhangs.
            return
        } else if (c.kind != Place.PASSAGE ||
                c.site == Site.OPEN && !south && c.shortcutWalls == 0 && c.variant in 1..3) {
            c.gallery()
        } else {
            val clear = south || c.shortcutWalls != 0
            // Roofs are solid. Keep the lane above a south landing clear,
            // even in a low grotto, and leave a full runway to cracked walls.
            when (c.variant) {
                0,4 -> if (c.underpass) {
                    // Keep ordinary routes jumpable without advertising a
                    // slide. Every actual low gate meets the ceiling.
                    if (c.variant == 4) c.block(WorldArt.TUNNEL,c.tunnelLeft,48,64,176)
                    else c.block(WorldArt.ROCK,128,16,64,48)
                }
                1 -> c.step(96,80)
                2 -> { c.step(48,80); c.step(144,144) }
                3 -> { c.step(16,96); c.step(176,96) }
                5 -> { c.step(176,64); c.step(16,128) }
                6 -> { c.step(96,64); c.step(96,160) }
                7,11 -> if (!clear) c.block(WorldArt.ROCK,128,16,64,48)
                8 -> { c.step(16,80); c.step(176,160) }
                9 -> c.step(16,64)
                10 -> c.step(176,64)
            }
            if (c.variant == 0 || c.variant == 4 || c.variant == 7 || c.variant >= 9) {
                // Rock vaults, keyhole passages and asymmetric overhangs.
                val roof = if (c.variant == 4 || c.variant == 11) 112 else 160
                c.block(WorldArt.CRAG,if (c.variant == 9) 192 else 0,roof,128,64)
                if (c.variant != 9 && c.variant != 10) c.block(WorldArt.CRAG,192,roof,128,64)
                if (roof == 112) {
                    c.block(WorldArt.CRAG,0,176,128,64)
                    c.block(WorldArt.CRAG,192,176,128,64)
                }
            }
        }
    }

    // An eccentric on the first cog drives a vertical slide. The two
    // heights are always within a single jump of the neighboring platforms.
    // The ferry floats in open air. Even the overhanging edge of a
    // rider at either extreme stays clear of the outer wall.
    private fun driveX(c: Chunk, tick: Int): Int {
        if (!c.ferry) return 96
        val phase = c.crankPhase(tick)
        return 32+minOf(phase,256-phase)
    }

    private fun driveY(c: Chunk, tick: Int): Int {
        if (c.ferry) return 64
        val phase = c.crankPhase(tick)
        if (c.basin == 2) return 168-minOf(phase,256-phase)*3/8
        if (c.feature && c.zone == 4) {
            // Caps unfurl quickly, linger and then settle back into the roots.
            return 56 + minOf(52, minOf(phase*2,(256-phase)/2))
        }
        val i = phase shr 3
        val y = wave[i] + (wave[(i+1) and 31]-wave[i])*(phase and 7)/8
        if (c.feature && c.zone == 1) return 78+y*31/256
        val travel = if (c.exits and Way.N != 0) 16 else 36
        return 80 - y*travel/256
    }

    fun moveLifts(tick: Int, body: Runner) {
        motorTick = tick
        // Only touched ledges need a clock. Check both feet at room seams,
        // then keep ticking active ledges even after they leave the screen.
        if (body.grounded) visit(body.x-Runner.RADIUS+1,body.y,body.x+Runner.RADIUS-1,body.y) { c ->
            if (c.crumbleSlot >= 0 && c.crumble.toInt() == 0) {
                val deck = c.crumbleDeck
                if (body.y == deck.top && body.x+Runner.RADIUS > deck.left && body.x-Runner.RADIUS < deck.right)
                    moving[movingCount++] = c.id
            }
        }
        var i = 0
        while (i < movingCount) {
            val c = cells[moving[i]]
            if (c.lift < 0) {
                if (c.crumbleSlot >= 0) c.updateCrumble()
                if (c.crumble.toInt() == 0) moving[i] = moving[--movingCount]
                else i++
                continue
            }
            i++
            val platform = c.blocks[c.lift]
            val x = c.x+driveX(c,tick)
            val y = c.y+driveY(c,tick)
            if (x == platform.left && y == platform.bottom) continue
            body.carry(platform,y-platform.bottom,x-platform.left)
            platform.set(WorldArt.STEP,x,y,128,16)
        }
    }

    inline fun visit(l: Int, b: Int, r: Int, t: Int, action: (Chunk) -> Unit) {
        for (row in maxOf(0,b/240)..minOf(Tower.Y+Tower.HEIGHT-1,t/240)) {
            if (row == ROWS) continue
            val width = if (row >= Tower.Y) Tower.WIDTH else COLS
            for (col in maxOf(0,l/320)..minOf(width-1,r/320)) {
                val c = at(col,row)
                if (c.zone >= 0) action(c)
            }
        }
    }
    inline fun solids(l: Int, b: Int, r: Int, t: Int, action: (Block) -> Unit) {
        visit(l,b,r,t) { c ->
            for (i in 0 until c.count) {
                val d = c.blocks[i]
                if (d.right >= l && d.left <= r && d.top >= b && d.bottom <= t) action(d)
            }
        }
    }
}
