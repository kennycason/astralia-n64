package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar

// ABGR. Three offset waves give a continuous palette without allocating per frame.
private val lifeColors = IntArray(32) { i ->
    val red = 170+wave[i]/3
    val green = 170+wave[(i+21) and 31]/3
    val blue = 170+wave[(i+11) and 31]/3
    0xff000000.toInt() or (blue shl 16) or (green shl 8) or red
}

internal fun Astra.lifeColor(index: Int) = lifeColors[(tick/5+index) and 31]

// Each full star has three facets around a white spark. A shard uses one facet.
internal fun Astra.lifePickup(r: RenderContext, x: Int, y: Int, full: Boolean) {
    if (full) {
        val spread = 6+wave[(tick/3) and 31]/180
        r.drawTriangle(x-7,y-2,x,y-15,x+7,y-2,INK)
        r.drawTriangle(x-5,y-3,x,y-13,x+5,y-3,lifeColor(0))
        for (s in -1..1 step 2) {
            val u = x+s*spread
            r.drawTriangle(u-s*6,y+10,u,y-3,u+s*10,y+8,INK)
            r.drawTriangle(u-s*4,y+9,u,y-1,u+s*8,y+7,lifeColor(16+s*5))
        }
        r.drawStar(x,y+2,3,PALE)
    } else {
        r.drawTriangle(x-10,y+7,x,y-11,x+10,y+7,INK)
        r.drawTriangle(x-8,y+6,x,y-9,x+8,y+6,lifeColor(0))
        r.drawTriangle(x-8,y+6,x,y-9,x-2,y+3,lifeColor(5))
        r.fillRect(x-2,y-2,2,3,PALE)
    }
    if (tick and 31 < 12) r.drawStar(x+11,y-8,3,PALE)
}

internal fun Astra.lifeMeter(r: RenderContext, top: Int) {
    // Interleave the tips with a dark gap. Reserve the last pixels for the ward.
    val step = minOf(10,105/(capacity+1))
    val radius = maxOf(1,step-2)
    val h = minOf(10,step*2)
    val y = top+8-h/2
    for (i in 0 until capacity) {
        val lost = hitTicks > 0 && i >= health && i < health+lostHearts
        val color = when {
            i < health -> if (hitTicks > 30 && lostHearts != 0) PALE else lifeColor(i*3)
            lost && hitTicks > 12 -> if (hitTicks > 24) PALE else PINK
            else -> 0xff60444b.toInt()
        }
        val x = 13+minOf(10*(i+1),105*(i+1)/(capacity+1))
        val base = if (i and 1 == 0) y+h else y
        val tip = if (i and 1 == 0) y else y+h
        r.drawTriangle(x-radius,base,x,tip,x+radius,base,color)
        if (lost) {
            val age = 36-hitTicks
            if (age < 18) for (s in -1..1 step 2)
                r.fillRect(x+s*(age/2+1),top+8+age*age/15,2,3-age/6,if (s < 0) PINK else GOLD)
        }
    }
}

// Loose triangles restore one unit. Permanent upgrades share the same shrine.
internal fun Astra.drawLifePickup(r: RenderContext, c: Chunk) {
    val x = c.pickupX+160-cameraX
    val floor = cameraY+104-c.y
    val bob = wave[(tick/4) and 31]/80
    if (!c.shrine && !c.heartPiece) {
        val y = floor-16+bob
        r.drawTriangle(x-9,y+6,x,y-8,x+9,y+6,INK)
        r.drawTriangle(x-7,y+5,x,y-6,x+7,y+5,lifeColor(0))
        return
    }
    if (!c.cosmic && r.supportsWorld3D) {
        window.anchored(r,Art.ROOT,c.pickupX,c.y+16,8)
    } else {
        // The tower and flat renderer have no world meshes. Carve a matching plinth.
        r.fillRect(x-14,floor-5,28,5,INK)
        r.fillRect(x-12,floor-5,24,2,VIOLET)
        for (s in -1..1 step 2) {
            r.drawTriangle(x,floor-3,x+s*14,floor-21,x+s*8,floor-3,INK)
            r.drawTriangle(x+s*4,floor-4,x+s*13,floor-18,x+s*7,floor-4,MINT)
        }
        r.fillRect(x-2,floor-10,4,6,PALE)
    }
    lifePickup(r,x,floor-23+bob,c.shrine)
}
