package game.astralia

import com.kengine.render.RenderContext

/** One immobile lane. Telegraph and collision use the same arena rectangle. */
internal class Laser {
    companion object {
        const val WARNING = 45
        const val LIVE = 15
        private const val HALF = 5
    }
    var vertical = false
        private set
    private var left = 0
    private var right = 0
    private var bottom = 0
    private var top = 0
    var remaining = 0
        private set
    val live get() = remaining in 1..LIVE
    var cue = ""
        private set

    fun lock(c: Chunk, column: Boolean, at: Int) {
        vertical = column
        val x = at.coerceIn(c.x+HALF,c.x+640-HALF)
        left = if (column) x-HALF else c.x
        right = if (column) x+HALF else c.x+640
        bottom = if (column) c.y+16 else at-HALF
        top = if (column) c.y+224 else at+HALF
        cue = when {
            column -> "STEP ASIDE"
            bottom >= c.y+16+Runner.CROUCH -> "DUCK"
            else -> "JUMP"
        }
        remaining = WARNING+LIVE
    }

    fun clear() { remaining = 0 }
    fun step() { if (remaining > 0) remaining-- }

    fun hits(b: Runner) = live && b.x+Runner.RADIUS > left && b.x-Runner.RADIUS < right &&
        b.y+b.height > bottom && b.y < top

    fun draw(r: RenderContext, cx: Int, cy: Int) {
        if (remaining == 0) return
        val x = left+160-cx
        val y = 120+cy-top
        val w = right-left
        val h = top-bottom
        if (live) {
            r.fillRect(x,y,w,h,PINK)
            if (vertical) r.fillRect(x+3,y,4,h,PALE) else r.fillRect(x,y+3,w,4,PALE)
            return
        }
        val tint = if (remaining > LIVE+12) GOLD else PINK
        val gap = HALF+(remaining-LIVE)/3
        for (s in -1..1 step 2) {
            if (vertical) r.fillRect(x+HALF+s*gap,y,1,h,tint)
            else r.fillRect(x,y+HALF+s*gap,w,1,tint)
        }
        // The dotted center stays fixed as the rails close in.
        if (vertical) {
            for (i in 0 until h step 19) r.fillRect(x+HALF,y+i,1,6,PALE)
        } else {
            for (i in 0 until w step 19) if (x+i in -5..319) r.fillRect(x+i,y+HALF,6,1,PALE)
        }
    }
}
