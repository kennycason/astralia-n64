package game.astralia

// Pairs of local x and height above the floor. Outside the first and last
// point the floor is flat. The long ridge has a level seam at height 96.
internal class Contour(private vararg val points: Int) {
    companion object {
        val FLAT = Contour(0,0)
        val CREST = Contour(60,0, 140,24, 180,24, 260,0)
        val WIDE_CREST = Contour(44,0, 124,24, 196,24, 276,0)
        val FOOTHILLS = Contour(20,0, 76,28, 120,28, 176,56, 208,56, 264,14, 300,0)
        val SADDLE = Contour(16,0, 80,48, 104,48, 160,12, 184,12, 232,44, 256,44, 304,0)
        val TERRACES = Contour(16,0, 64,24, 96,24, 144,64, 192,64, 240,32, 264,32, 304,0)
        val MESA = Contour(24,0, 104,60, 216,60, 296,0)
        val PEAK = Contour(16,0, 76,20, 144,80, 176,80, 244,20, 304,0)
        val SCARP = Contour(16,0, 96,72, 136,72, 216,24, 304,0)
        val WEST_BANK = Contour(0,64, 48,64, 96,24, 144,0)
        val EAST_BANK = Contour(176,0, 224,24, 272,64, 320,64)
        // A tilted fault runs through two or more connected cave screens.
        val CAVE_WEST = Contour(16,0, 88,36, 136,12, 228,70, 264,58, 308,32, 320,32)
        val CAVE_MIDDLE = Contour(0,32, 12,32, 72,8, 160,68, 208,48, 256,14, 308,32, 320,32)
        val CAVE_EAST = Contour(0,32, 12,32, 64,10, 112,24, 172,72, 240,30, 304,0)
        val RIDGE_WEST = Contour(24,0, 112,44, 168,44, 264,96, 320,96)
        val RIDGE_EAST = Contour(0,96, 32,96, 124,72, 204,20, 296,0)
    }

    val segments get() = points.size/2-1
    fun x(i: Int) = points[2*i]
    fun height(i: Int) = points[2*i+1]

    fun rise(u: Int): Int {
        if (this == FLAT || u < x(0)) return 0
        for (i in 0 until segments) {
            val right = x(i+1)
            if (u <= right) {
                val left = x(i)
                return (height(i)*(right-u) + height(i+1)*(u-left))/(right-left)
            }
        }
        return 0
    }
}
