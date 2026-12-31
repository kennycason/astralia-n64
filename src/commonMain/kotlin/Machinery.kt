package game.astra

import com.kengine.render.RenderContext
import kotlin.math.abs

internal const val RAIL_SAW = -2
internal const val ARC = -3
private const val HALF_SPAN = 40
private const val ARC_HEIGHT = 21
private const val AXLE = 16
private const val RADIUS = 15

// Leave both doors clear. The entire rail and both terminals fit inside the
// middle 96 pixels. Keep a full standing jump clear above that stretch.
internal fun Chunk.machine(seed: Int): Int {
    if (links and Way.N.inv() != (Way.W or Way.E) || enemy && zone < 2 || wisps != 0 || switchX != 0 ||
        wingGate != 0 || instrument || climb || guarded || belfry) return 0
    val roll = ((id*0x45d9f3b xor seed)*0x41c64e6d) ushr 8
    if (roll%5 >= (if (tower) 2 else 4)) return 0
    for (i in 0 until count) {
        val b = blocks[i]
        if (!b.oneWay && b.top > y+16 && b.bottom < y+152 && b.left < centerX+64 && b.right > centerX-64) return 0
    }
    return if (roll%5 and 1 == 0) RAIL_SAW else ARC
}

internal fun Chunk.sawX(tick: Int): Int {
    val phase = (tick+id*19) and 127
    return centerX+(32-abs(phase-64))*3/4
}

internal fun Chunk.sawHits(b: Runner, tick: Int): Boolean {
    val dx = maxOf(0,abs(b.x-sawX(tick))-Runner.RADIUS)
    val dy = maxOf(0,b.y-y-16-AXLE,y+16+AXLE-b.y-b.height)
    return dx*dx+dy*dy < RADIUS*RADIUS
}

internal fun Chunk.arcAge(tick: Int) = (tick+id*19) and 127
internal fun Chunk.arcHits(b: Runner, tick: Int) =
    arcAge(tick) in RISE..69 && abs(b.x-centerX) < HALF_SPAN+Runner.RADIUS &&
        b.y < y+16+ARC_HEIGHT+4 && b.y+b.height > y+16+ARC_HEIGHT-4

internal fun Astra.drawMachine(r: RenderContext, c: Chunk) {
    val mid = c.centerX+160-cameraX
    val floor = cameraY+104-c.y
    if (mid !in -48..368 || floor !in 0..280) return
    if (c.trap.toInt() == RAIL_SAW) {
        r.fillRect(mid-32,floor-3,64,4,INK)
        for (i in -3..3) r.fillRect(mid+i*10-2,floor-2,4,2,VIOLET)
        val x = c.sawX(tick)+160-cameraX
        val y = floor-AXLE
        for (j in 0..31 step 4) {
            val a = (tick+j) and 31
            val b = (a+4) and 31
            val u = x+wave[a]*11/256
            val v = y+wave[(a+8) and 31]*11/256
            val w = x+wave[b]*11/256
            val h = y+wave[(b+8) and 31]*11/256
            r.drawTriangle(x,y,u,v,w,h,if (j and 4 == 0) PINK else VIOLET)
            r.drawTriangle(u,v,w,h,x+wave[b]/16,y+wave[(b+8) and 31]/16,PALE)
        }
        r.fillRect(x-4,y-4,9,9,INK)
        r.fillRect(x-2,y-2,5,5,GOLD)
        return
    }
    val age = c.arcAge(tick)
    val y = floor-ARC_HEIGHT
    val hue = when (age) {
        in 0 until RISE -> if (age < RISE-10) GOLD else PINK
        in RISE..69 -> PALE
        else -> VIOLET
    }
    for (s in -1..1 step 2) {
        val x = mid+s*HALF_SPAN
        r.fillRect(x-4,y,9,ARC_HEIGHT,INK)
        r.fillRect(x-1,y,3,ARC_HEIGHT-3,VIOLET)
        r.drawTriangle(x-7,y,x,y-8,x+7,y,hue)
        r.drawTriangle(x-7,y,x,y+8,x+7,y,hue)
        r.fillRect(x-2,y-2,5,5,INK)
        if (age < RISE) {
            for (i in 1..1+age/10) r.fillRect(x-s*i*9-1,y-1,3,3,hue)
        }
    }
    if (age !in RISE..69) return
    var v = y
    for (i in 1..10) {
        val u = mid-HALF_SPAN+i*8
        val next = if (i == 10) y else y+wave[(i*13+tick/2*7) and 31]/64
        r.drawLine(u-8,v-1,u,next-1,MINT)
        r.drawLine(u-8,v,u,next,PALE)
        r.drawLine(u-8,v+1,u,next+1,VIOLET)
        v = next
    }
}
