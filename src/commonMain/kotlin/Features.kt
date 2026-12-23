package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

// Hazards run on the world clock, including while outside the viewport.
// Each hazard shares its trajectory with its drawing. A warning is harmless.
private fun Chunk.phase(tick: Int, lane: Int) = (tick + id*31 - lane*44) and 255
private fun laneX(i: Int) = 72+i*88
private fun flameHeight(t: Int) = when (t) {
    in 48..107 -> minOf(56,(t-47)*6,(108-t)*4)
    else -> 0
}
private fun iceHeight(t: Int) = 204-(t-56)*(t-56)/6
private fun loomX(t: Int) = 44+abs(t-128)*232/128

internal fun Chunk.hazardHits(b: Runner, tick: Int): Boolean {
    val u = b.x-x
    val v = b.y-y-16
    if (zone == 3) return abs(u-loomX(phase(tick,0))) < 19 && v < 28
    if (zone != 2 && zone != 5) return false
    for (i in 0..2) {
        val t = phase(tick,i)
        if (zone == 2 && abs(u-laneX(i)) < 17 && v < flameHeight(t)) return true
        if (zone == 5 && t in 56..90 && abs(u-laneX(i)) < 13) {
            val h = iceHeight(t)
            if (v < h+12 && v+b.height > h-12) return true
        }
    }
    return false
}

internal fun Astralia.drawFeature(r: RenderContext, c: Chunk) {
    val left = c.x+160-cameraX
    val floor = cameraY+104-c.y
    if (floor !in -12..452) return
    val phase = c.phase(tick,0)
    when (c.zone) {
        0 -> {
            // Floating paper lanterns rising from a lotus pool.
            for (i in 0..4) {
                val t = c.phase(tick,i)
                val x = left+42+59*i+wave[(t/8+i) and 31]/21
                val rise = if (c.room == 0 && i == 2) t/2 else t*3/4
                val y = floor-16-rise
                if (x !in -6..326 || y !in -12..250) continue
                r.fillRect(x-5,y-7,11,14,INK)
                r.fillRect(x-4,y-5,9,10,PINK)
                r.fillRect(x-1,y-5,3,10,GOLD)
                r.fillRect(x,y+7,1,6,GOLD)
            }
        }
        1,4 -> {
            val top = floor-(c.blocks[c.lift].bottom-c.y-16)
            if (c.zone == 1) {
                for (i in 0..6) {
                    val x = left+107+i*18
                    val y = top+((phase+i*63) and 63)*(floor-top)/64
                    r.fillRect(x,y,2,5,MINT)
                    r.fillRect(x-6,floor-1,13,2,0xffa06d39.toInt())
                }
            } else {
                for (i in 0..5) {
                    val x = left+108+i*21
                    val u = x+wave[(phase/8+i*4) and 31]/14
                    r.drawTriangle(x-5,top,x+5,top,u,floor,0xff526933.toInt())
                    r.fillRect(x-3,top-3,6,4,0xff93f7d2.toInt())
                }
            }
        }
        3 -> {
            val x = left+loomX(phase)
            val y = floor-15
            r.fillRect(left+44,floor-2,233,2,0xff853057.toInt())
            for (i in 0..31 step 4) {
                val a = (i+tick/2) and 31
                val u = wave[a]/18
                val v = wave[(a+8) and 31]/18
                r.drawTriangle(x-u/4,y-v/4,x+u,y+v,x+v/2,y-u/2,PINK)
            }
            r.fillRect(x-4,y-4,9,9,INK)
            r.fillRect(x-1,y-3,3,7,PALE)
        }
        2,5 -> for (i in 0..2) {
            val t = c.phase(tick,i)
            val x = left+laneX(i)
            if (x !in -14..334) continue
            val hot = c.zone == 2
            val due = if (hot) 48 else 56
            r.fillRect(x-12,floor-2,25,4,INK)
            r.fillRect(x-10,floor-1,21,2,if (t < due) GOLD else 0xff875563.toInt())
            if (t < due) {
                val d = (due-t)/3
                r.fillRect(x-d-2,floor-8,3,4,GOLD)
                r.fillRect(x+d,floor-8,3,4,GOLD)
            }
            if (hot && t in 48..107) {
                val h = flameHeight(t)
                r.drawTriangle(x-12,floor,x+12,floor,x+wave[t and 31]/32,floor-h,PINK)
                r.drawTriangle(x-7,floor,x+7,floor,x,floor-h*3/4,GOLD)
                r.fillRect(x-2,floor-h,4,3,PALE)
            } else if (!hot && t <= 90) {
                val y = floor-if (t < 56) 204 else iceHeight(t)
                r.drawTriangle(x-8,y-12,x+8,y-12,x,y+12,MINT)
                r.drawTriangle(x,y-12,x+8,y-12,x,y+12,PALE)
                if (t in 28..55) for (j in 1..5) r.fillRect(x,y+j*36,1,5,GOLD)
            }
        }
    }
}
