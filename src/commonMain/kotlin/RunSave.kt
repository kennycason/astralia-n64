package game.astra

import com.kengine.storage.PortableStorage

// Bump the version if generation changes the meaning of a room ID. The
// checkpoint is a landmark, never a raw position inside a fight or a pit.
private const val VERSION = 0x41535401
private const val CELLS = Atlas.COLS*Atlas.ROWS
private const val ROOMS = 84 // 20 words and one reserved word
private const val WALLS = ROOMS+CELLS
private const val SIZE = WALLS+(CELLS+7)/8
private const val KEY = "run"

internal class RunSave {
    private var storage: PortableStorage? = null
    private var data = ByteArray(SIZE)
    private var scratch = ByteArray(SIZE)
    val enabled get() = storage != null
    var available = false
        private set
    var invalid = false
        private set
    var failed = false
        private set
    val occupied get() = available || invalid

    private fun put(offset: Int, value: Int) {
        for (i in 0..3) data[offset+i] = (value ushr (8*i)).toByte()
    }
    private fun get(offset: Int): Int {
        var v = 0
        for (i in 0..3) v = v or ((data[offset+i].toInt() and 255) shl (8*i))
        return v
    }
    private fun checksum(): Int {
        var hash = 0x811c9dc5.toInt()
        for (i in 8 until SIZE) hash = (hash xor (data[i].toInt() and 255))*16777619
        return hash
    }

    val seed get() = get(8)
    val hard get() = get(12) == 1
    val ticks get() = get(16)
    val deaths get() = get(20)
    val gear get() = get(24)
    val owned get() = get(28)
    val selected get() = get(32)
    val charts get() = get(36)
    val memories get() = get(40)
    val skySeen get() = get(44)
    val capacity get() = get(48)
    val pieces get() = get(52)
    val gateOpen get() = get(56) == 1
    private val wins get() = get(60)
    private val landmark get() = get(64)
    val lessons get() = get(68)
    val health get() = get(72)
    val ward get() = get(76)
    val district get() = when (landmark) {
        0 -> Atlas.startZone(seed)
        in 1..6 -> landmark-1
        else -> Empyrean.ZONE
    }

    fun attach(store: PortableStorage) {
        storage = store
        val bytes = store.load(KEY)
        if (bytes?.size == SIZE) bytes.copyInto(data)
        available = bytes?.size == SIZE && get(0) == VERSION && checksum() == get(4) &&
            seed in 0..Atlas.MAX_SEED && get(12) in 0..1 && ticks >= 0 && deaths >= 0 &&
            (!hard || deaths == 0) && gear in 0 until (1 shl Gear.COUNT) && owned in 0..31 &&
            charts in 0..63 && memories in 0..63 && skySeen in 0..63 &&
            capacity in 5..99 && pieces in 0..CELLS && health in 1..capacity && ward in 0..480 &&
            get(56) in 0..1 && wins in 0..127 && (wins < 64 || wins == 127) &&
            when (landmark) {
                0 -> true
                in 1..6 -> wins and (1 shl (landmark-1)) != 0
                7,8 -> wins and 8 != 0
                9 -> wins == 127
                else -> false
            } && when (selected) {
                0 -> true
                Relic.PRISM, Relic.ORBIT -> owned and selected != 0
                Relic.ECHO -> gear and Gear.ECHO != 0
                Relic.RIPPLE -> gear and Gear.RIPPLE != 0
                else -> false
            }
        invalid = !available && (bytes != null || store.exists(KEY))
        failed = false
    }

    fun erase(): Boolean {
        failed = occupied && storage?.delete(KEY) != true
        if (!failed) {
            available = false
            invalid = false
        }
        return !failed
    }

    fun write(g: Astra, checkpoint: Int): Boolean {
        val store = storage ?: return true
        val world = g.world
        var cleared = if (g.homeward) 64 else 0
        var mark = when (checkpoint) {
            Empyrean.ENTRY -> 7
            Empyrean.REST -> 8
            Empyrean.HALL -> 9
            else -> 0
        }
        for (z in world.lairs.indices) {
            if (!world.cells[world.lairs[z]].boss) cleared = cleared or (1 shl z)
            if (checkpoint == world.lairs[z]) mark = z+1
        }
        // Compose separately so even repeated failures keep Continue intact
        // without allocating or reloading a record on a no-GC cartridge.
        val previous = data
        data = scratch
        put(0,VERSION)
        put(8,g.seed)
        put(12,if (g.hard) 1 else 0)
        put(16,g.runTicks)
        put(20,g.deaths)
        put(24,g.gear)
        put(28,g.owned)
        put(32,g.selected)
        put(36,g.charts)
        put(40,g.memories)
        put(44,g.skySeen)
        put(48,g.capacity)
        put(52,g.heartPieces)
        put(56,if (g.gateTicks < 0) 1 else 0)
        put(60,cleared)
        put(64,mark)
        put(68,g.lessons.seen)
        put(72,if (g.deathTicks > 0) g.capacity else g.health)
        put(76,if (g.deathTicks > 0) 0 else g.ward)
        data.fill(0,WALLS)
        for (c in world.cells) {
            var flags = c.wisps shl 5
            if (c.seen) flags = flags or 1
            if (c.enemy) flags = flags or 2
            if (c.cache) flags = flags or 4
            if (c.shrine) flags = flags or 8
            if (c.switchX != 0) flags = flags or 16
            data[ROOMS+c.id] = flags.toByte()
            if (c.shortcutWalls and c.links and Way.E != 0) {
                val i = WALLS+c.id/8
                data[i] = (data[i].toInt() or (1 shl (c.id%8))).toByte()
            }
        }
        put(4,checksum())
        if (!store.save(KEY,data)) {
            data = previous
            failed = true
            return false
        }
        scratch = previous
        available = true
        invalid = false
        failed = false
        return true
    }

    // Regenerate first, then restore permanent changes. Astra rebuilds the
    // collision geometry and sleeping guardian gates after this pass.
    fun restore(world: Atlas): Int {
        for (z in world.lairs.indices) world.cells[world.lairs[z]].boss = wins and (1 shl z) == 0
        if (wins and 8 != 0) {
            world.openEmpyrean()
            world.cells[Empyrean.HALL].boss = wins and 64 == 0
        }
        val collected = gear
        val maps = charts
        val shards = memories
        for (c in world.cells) {
            if (c.zone < 0) continue
            val flags = data[ROOMS+c.id].toInt() and 255
            c.seen = flags and 1 != 0
            c.enemy = flags and 2 != 0
            c.cache = flags and 4 != 0
            c.shrine = flags and 8 != 0
            if (flags and 16 == 0) c.switchX = 0
            c.wisps = flags ushr 5
            if (collected and c.item != 0) c.item = 0
            if (maps and (1 shl c.zone) != 0) c.chart = false
            if (shards and (1 shl c.zone) != 0) c.shard = false
            if (c.shortcutWalls and Way.E != 0 &&
                data[WALLS+c.id/8].toInt() and (1 shl (c.id%8)) != 0) world.join(c.id,c.id+1)
        }
        return when (landmark) {
            7 -> Empyrean.ENTRY
            8 -> Empyrean.REST
            9 -> Empyrean.HALL
            0 -> world.start
            else -> world.lairs[landmark-1]
        }
    }
}
