package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar

// The five outer victories are also the five sockets, in district order.
// Iris is beyond the gate. Its own instrument is in the Empty Cathedral.
internal fun crystalZone(slot: Int) = if (slot < 3) slot else slot+1

internal fun wakeHint(zone: Int) = when (zone) {
    0 -> "WAKE THE LANTERN AT STAR OBSERVATORY"
    1 -> "WAKE TIDEMOTHER AT THE CISTERN"
    2 -> "WAKE ASH STAG AT THE FOUNDRY"
    3 -> "WAKE IRIS AT EMPTY CATHEDRAL"
    4 -> "WAKE THE MYCELIUM AT ORCHID COURT"
    else -> "WAKE BELL WARDEN AT GLASS STATION"
}

internal fun RenderContext.crystal(x: Int, y: Int, zone: Int, lit: Boolean, size: Int) {
    val a = if (lit) Atlas.colors[zone] else RULE
    val b = if (lit) PALE else VIOLET
    drawTriangle(x,y-size-1,x-size,y,x,y+size+1,b)
    drawTriangle(x,y-size-1,x+size,y,x,y+size+1,a)
    if (size >= 5) {
        drawTriangle(x-size,y,x,y+size+1,x,y+1,if (lit) a else PANEL)
        drawTriangle(x+size,y,x,y+size+1,x,y+1,if (lit) dim[zone] else INK)
        if (!lit) fillRect(x-2,y-3,4,6,INK)
    }
}

// The blocked hall is outside the camera's connected component. Put
// the sleeping face on the approach, including on a floor or ceiling.
internal fun Astralia.sleepingDoor(r: RenderContext, c: Chunk, side: Int) {
    val wall = side == Way.W || side == Way.E
    val x = c.x+160-cameraX+when (side) { Way.W -> 17; Way.E -> 303; else -> 160 }
    val y = cameraY+120-c.y-when (side) { Way.S -> 37; Way.N -> 146; else -> 75 }
    if (x !in -54..374 || y !in -54..294) return
    val shade = dim[c.zone]
    val pulse = if (tick and 63 < 32) GOLD else VIOLET
    val w = if (wall) 11 else 54
    val h = if (wall) 54 else 11
    r.fillRect(x-w,y-h,w*2,h*2,INK)
    for (s in -1..1 step 2) {
        if (wall) r.fillRect(x+s*8-1,y-h,3,2*h,shade)
        else r.fillRect(x-w,y+s*8-1,2*w,3,shade)
        r.drawTriangle(x-18,y,x,y+s*23,x+18,y,INK)
        r.drawTriangle(x-15,y,x,y+s*19,x+15,y,shade)
        r.drawTriangle(x,y+4,x+12*s,y-2,x+4*s,y+5,pulse)
        for (i in 0..2) {
            val d = s*(26+i*10)
            r.fillRect(if (wall) x-2 else x+d-2,if (wall) y+d-2 else y-2,4,4,pulse)
        }
    }
    r.drawStar(x,y-7,4,PALE)
}

// Keep the sockets visible after opening, clear of the travel lane.
internal fun Astralia.hellGate(r: RenderContext, side: Int, x: Int, y: Int, closed: Boolean) {
    val wall = side == Way.W || side == Way.E
    val inward = if (side == Way.W) 1 else -1
    // On the lowest landing the ceiling seam sits 9 pixels above the
    // screen. Suspend its sockets below the timer and minimap. Open
    // gates tuck the lit gems up the jamb or beside the shaft.
    val u = when {
        wall -> x+inward*11
        closed -> x
        else -> x-99
    }
    val v = when (side) {
        Way.N -> y+82
        Way.S -> y-76
        else -> y-(if (closed) 22 else 48)
    }
    val long = if (closed) 67 else 42
    val short = if (closed) 15 else 10
    val w = if (wall) short else long
    val h = if (wall) long else short
    val wins = keys
    val rim = if (closed) PINK else MINT
    if (!wall) {
        for (s in -1..1 step 2) {
            val post = u+s*(w-6)
            val top = if (side == Way.N) y else v+h
            val height = kotlin.math.abs(y-v)-h
            r.fillRect(post-2,top,5,height,INK)
            r.fillRect(post,top,1,height,rim)
        }
    }
    r.fillRect(u-w,v-h,2*w,2*h,INK)
    for (s in -1..1 step 2) {
        r.fillRect(u-w,v+s*h-1,2*w,3,rim)
        r.fillRect(u+s*w-1,v-h,3,2*h,rim)
        val a = if (wall) u else u+s*w
        val b = if (wall) v+s*h else v
        if (wall) r.drawTriangle(u-w,b,u+w,b,u,b+s*14,rim)
        else r.drawTriangle(a,v-h,a,v+h,a+s*14,v,rim)
        r.fillRect(a-3,b-3,6,6,PALE)
    }
    for (i in 0..4) {
        val d = (i-2)*(if (closed) 25 else 16)
        val px = if (wall) u else u+d
        val py = if (wall) v+d else v
        val z = crystalZone(i)
        val lit = wins and Doors.inner[z] != 0
        r.crystal(px,py,z,lit,if (closed) 8 else 6)
        if (lit && (tick/8)%5 == i) r.drawStar(px+4,py-5,4,PALE)
    }
}
