package game.astra

import com.kengine.random.XorShift32

// A narrow annex above the atlas. Keep the 45-column surface, courts and
// vaults at their original IDs. A blank row separates the two collision grids.
internal object Tower {
    const val BASE = Atlas.COLS*Atlas.ROWS
    const val Y = Atlas.ROWS+1
    const val WIDTH = 12
    const val HEIGHT = 25
    const val SIZE = WIDTH*HEIGHT
    const val FOOT = BASE+5
    const val DOOR = Empyrean.ENTRY+3
    const val MAP = 1 shl Empyrean.ZONE
    const val GUARD = 70
    fun id(x: Int, floor: Int) = BASE+floor*WIDTH+x
}

internal val Chunk.tower get() = id >= Tower.BASE
internal val Chunk.stride get() = if (tower) Tower.WIDTH else Atlas.COLS
internal val Chunk.floor get() = row-Tower.Y
internal val Chunk.archangel get() = tower && room in Tower.GUARD..Tower.GUARD+2
internal val Chunk.sky get() = when {
    !tower -> 0
    floor < 5 -> 1
    floor < 10 -> 2
    floor < 15 -> 3
    floor < 19 -> 4
    floor < 23 -> 5
    else -> 6
}

// Two independently meandering climbs meet in galleries. Every shaft has
// an ordinary-jump route. The reward chapels have one horizontal exit each.
internal class WhiteTower {
    private val dice = XorShift32()
    var rest = Tower.id(3,24)
        private set
    val hall get() = rest+1
    val home get() = hall+3
    var bellRoom = -1
        private set
    var portal = -1
        private set
    var shuffledBeam = true
        private set
    private var left = 0
    private var right = 0

    private fun gallery(w: Atlas, floor: Int, a: Int, b: Int) {
        val start = Tower.id(minOf(a,b),floor)
        val end = Tower.id(maxOf(a,b),floor)
        for (id in start..end) {
            val c = w.cells[id]
            c.zone = Empyrean.ZONE
            c.kind = Place.HALL
            c.room = 100+id-Tower.BASE
            if (id > start) w.join(id-1,id)
        }
    }

    private fun alcove(w: Atlas, floor: Int): Chunk {
        val west = dice.nextInt(2) == 0
        val x = if (west) 0 else Tower.WIDTH-1
        gallery(w,floor,if (west) left else right,x)
        return w.cells[Tower.id(x,floor)]
    }

    fun build(w: Atlas, shuffleBeam: Boolean) {
        shuffledBeam = shuffleBeam
        dice.reset(w.seed xor 0x5a17d00d)
        left = 1+dice.nextInt(4)
        right = 7+dice.nextInt(4)
        val chart = 1+dice.nextInt(3)
        val life = 5+dice.nextInt(3)
        val bell = 9+dice.nextInt(2)
        val shrine = 11+dice.nextInt(3)
        // Roll the original chapel first so the same seed keeps its bridges and exits.
        val beam = 15+dice.nextInt(3)
        var beamRoom = -1
        val crown = 19+dice.nextInt(3)
        var nextBridge = 3+dice.nextInt(3)
        for (y in 0..23) {
            val a = if (y == 0) left else 1+dice.nextInt(4)
            val b = if (y == 0) right else 7+dice.nextInt(4)
            gallery(w,y,left,a)
            gallery(w,y,right,b)
            if (y == 0 || y == nextBridge || y == 23) {
                gallery(w,y,minOf(left,a),maxOf(right,b))
                if (y == nextBridge) nextBridge += 3+dice.nextInt(4)
            }
            left = minOf(left,a)
            right = maxOf(right,b)
            when (y) {
                chart -> alcove(w,y).chart = true
                life,beam,bell -> {
                    val guard = alcove(w,y)
                    guard.room = Tower.GUARD+when (y) { life -> 0; bell -> 1; else -> 2 }
                    guard.enemy = true
                    if (y == beam) beamRoom = guard.id
                    if (y == life) guard.shrine = true
                    if (y == bell) bellRoom = guard.id
                }
                shrine -> {
                    val gate = alcove(w,y)
                    gate.room = Empyrean.PORTAL
                    portal = gate.id
                    gate.door = Empyrean.cell(Empyrean.FOYER)
                    w.cells[gate.door].door = gate.id
                }
                crown -> alcove(w,y).cache = true
                else -> if (y%4 == 2) alcove(w,y).cache = true
            }
            left = a
            right = b
            if (y < 23) {
                w.join(Tower.id(a,y),Tower.id(a,y+1))
                w.join(Tower.id(b,y),Tower.id(b,y+1))
            }
        }
        val exit = 1+dice.nextInt(6)
        gallery(w,23,left,exit)
        rest = Tower.id(exit,24)
        w.join(rest-Tower.WIDTH,rest)
        gallery(w,24,exit,exit+4)
        for (i in 0..4) w.cells[rest+i].room = 26+i
        w.cells[hall].lair = hall
        w.cells[hall+1].lair = hall
        w.cells[hall].boss = true
        w.cells[Tower.FOOT].door = Tower.DOOR
        w.cells[Tower.DOOR].door = Tower.FOOT
        for (id in Tower.BASE until Tower.BASE+Tower.SIZE) {
            val c = w.cells[id]
            if (!c.cosmic) continue
            c.variant = dice.nextInt(8)
            if (c.floor == 24 || c.door >= 0 || c.archangel || c.chart || c.cache) continue
            val horizontal = c.links == (Way.E or Way.W)
            if (horizontal && c.floor > 0 && dice.nextInt(3) == 0) {
                c.kind = if (dice.nextInt(2) == 0) Place.CROSSING else Place.CRUMBLE
            } else if (c.floor > 0 && (c.col+c.floor)%2 == 0 && dice.nextInt(4) != 0) {
                c.enemy = true
            } else if (horizontal && c.floor > 0) {
                c.trap = c.machine(w.seed).toByte()
            }
        }
        // Sample uniformly among optional dead ends after the last layout roll.
        // Swap the entire encounter so the reward stays guarded and the route stays open.
        val original = w.cells[beamRoom]
        var chapel = original
        if (shuffleBeam) {
            var choices = 1
            for (id in Tower.BASE until Tower.BASE+Tower.SIZE) {
                val c = w.cells[id]
                if (c.cache && dice.nextInt(++choices) == 0) chapel = c
            }
        }
        if (chapel !== original) {
            original.room = 100+original.id-Tower.BASE
            original.cache = true
            original.enemy = false
            chapel.room = Tower.GUARD+2
            chapel.cache = false
            chapel.enemy = true
        }
        chapel.item = Gear.HOLY
    }
}
