package game.astralia

// A short path stored from the pickup back to the fork. Reuse it for the
// return trip so the other sign still works after collecting either item.
internal class OpeningRoute {
    companion object { const val LIMIT = 5 }
    private val rooms = IntArray(LIMIT+1)
    private var length = 0
    var item = 0
        private set

    fun clear() {
        length = 0
        item = 0
    }

    fun set(gear: Int, end: Int, parent: IntArray) {
        item = gear
        length = 0
        var id = end
        while (true) {
            rooms[length++] = id
            if (parent[id] == id) return
            id = parent[id]
        }
    }

    fun way(id: Int, back: Boolean = false): Int {
        for (i in 0 until length) if (rooms[i] == id) {
            val next = if (back) i+1 else i-1
            if (next < 0 || next >= length) return 0
            return when (rooms[next]-id) {
                -1 -> Way.W
                1 -> Way.E
                Atlas.COLS -> Way.N
                else -> Way.S
            }
        }
        return 0
    }
}
