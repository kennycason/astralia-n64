package game.astra

import com.kengine.three.MeshClip3D

internal object Relic {
    const val PLUME = 1 // Lantern trophy in Astra 64, passive second jump in Garden.
    const val PRISM = 2
    const val ORBIT = 4
    const val BLOOM = 8
    const val FROST = 16
    const val ECHO = 32
    const val RIPPLE = 64
    const val HOLY = 128
}

internal object Mark {
    const val ROOT = 8
    const val CROWN = 16
    const val MOTH = 32
}

// The atlas preallocates thousands of these. Keep Garden's local tile
// coordinates out of the collision pool on the cartridge.
internal open class Block(shape: Int = 0) {
    var shape = shape
        private set
    var left = 0
        private set
    var bottom = 0
        private set
    var width = 0
        private set
    var height = 0
        private set
    val right get() = left + width
    val top get() = bottom + height
    val oneWay get() = shape == WorldArt.BRIDGE || shape == WorldArt.STEP || shape == WorldArt.SHELF

    fun set(mesh: Int, x: Int, y: Int, w: Int, h: Int) {
        shape = mesh
        left = x
        bottom = y
        width = w
        height = h
    }
}

// Area files use local 16px units. A tile belongs to one cell.
internal class GardenBlock(private val tileX: Int, val tileY: Int, shape: Int) : Block(shape) {
    fun place(x: Int, y: Int) {
        val w = if (shape == Art.LEDGE) 128 else 64
        val h = when (shape) {
            Art.LEDGE -> 16
            Art.SPINE -> 176
            Art.SEAL -> 64
            else -> error("Unknown terrain")
        }
        require(tileX >= 0 && tileY >= 0 && tileX * 16 + w <= 320 && tileY * 16 + h <= 240)
        set(shape, x + tileX * 16, y + tileY * 16, w, h)
    }
}

internal class Landmark(val kind: Int, val tileX: Int, val tileY: Int) {
    var x = 0
        private set
    var y = 0
        private set
    var index = -1
    fun place(originX: Int, originY: Int) {
        require(tileX in 0..19 && tileY in 0..14)
        x = originX + tileX * 16
        y = originY + tileY * 16
    }
}

internal class Area(
    val col: Int, val row: Int, val name: String, val scenery: Int,
    val blocks: Array<GardenBlock> = emptyArray(), val marks: Array<Landmark> = emptyArray()
) {
    val x = col * 320
    val y = row * 240
    init {
        for (b in blocks) b.place(x, y)
        for (m in marks) m.place(x, y)
    }
}

internal object Garden {
    const val START = 96
    val areas = gardenLayout()
    val columns = 1 + areas.maxOf { it.col }
    val rows = 1 + areas.maxOf { it.row }
    val width = columns * 320
    val height = rows * 240
    private val grid = arrayOfNulls<Area>(columns * rows)
    val moths: Array<Landmark>
    val seal: Block

    init {
        var door: Block? = null
        var count = 0
        for (a in areas) {
            val i = a.row * columns + a.col
            require(a.col >= 0 && a.row >= 0 && grid[i] == null)
            grid[i] = a
            for (b in a.blocks) if (b.shape == Art.SEAL) {
                require(door == null)
                door = b
            }
            for (m in a.marks) if (m.kind == Mark.MOTH) m.index = count++
        }
        seal = requireNotNull(door)
        val nests = arrayOfNulls<Landmark>(count)
        for (a in areas) for (m in a.marks) if (m.index >= 0) nests[m.index] = m
        moths = Array(count) { nests[it]!! }
    }

    fun area(x: Int, y: Int): Area? {
        if (x < 0 || y < 0 || x >= width || y >= height) return null
        return grid[y / 240 * columns + x / 320]
    }

    // The same neighborhood lookup serves the camera and swept collision queries.
    inline fun visit(left: Int, bottom: Int, right: Int, top: Int, action: (Area) -> Unit) {
        if (right < 0 || top < 0 || left >= width || bottom >= height) return
        val lastCol = minOf(columns - 1, right / 320)
        val lastRow = minOf(rows - 1, top / 240)
        for (row in maxOf(0, bottom / 240)..lastRow) {
            for (col in maxOf(0, left / 320)..lastCol) {
                val a = grid[row * columns + col] ?: continue
                action(a)
            }
        }
    }

    inline fun solids(left: Int, bottom: Int, right: Int, top: Int, opened: Boolean, action: (Block) -> Unit) {
        visit(left, bottom, right, top) { area ->
            for (b in area.blocks) {
                if (opened && b.shape == Art.SEAL) continue
                if (b.right >= left && b.left <= right && b.top >= bottom && b.bottom <= top) action(b)
            }
        }
    }
}

internal object Art {
    const val SKY = 1
    const val LOTUS = 2
    const val REEDS = 3
    const val PLATE = 4
    const val LEDGE = 5
    const val SPINE = 6
    const val SEAL = 7
    const val SHADOW = 8
    const val PLUME = 9
    const val PRISM = 10
    const val ORBIT = 11
    const val ROOT = 12
    const val CROWN = 13
    const val MOTH = 14
    const val FLAP = 15
    const val PULSE = 16
    const val RAY = 17
    const val STAR = 18
    const val STARS = 19
    const val IDLE = 20
    const val RISE = 21
    const val DESCEND = 22
    const val TUCK = 23
    const val KNEEL = 24
    const val BRAKE = 25
    const val LAND = 26
    const val FIRE = 27
    val WALK = MeshClip3D(30, 6, 4)
    val RUN = MeshClip3D(40, 6, 3)
}
