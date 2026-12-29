package game.astralia

import com.kengine.render.RenderContext

// The skull, lintel and shutter sit on the outer edge of each half.
// Draw from the arena side so an approach never gets a duplicate doorway.
internal fun Astralia.arenaDoors(r: RenderContext, c: Chunk) {
    val west = c.arenaSide == Way.W
    val x = c.x+160-cameraX+if (west) 8 else 312
    val floor = cameraY+104-c.y
    val bottom = floor-(Atlas.LINTEL-16)
    val top = floor-224
    val locked = c.gates != 0
    val closing = ARRIVAL-arrivalTicks
    val cleared = !world.cells[c.lair].boss
    val tint = when {
        cleared -> MINT
        locked && closing < 15 -> PALE
        locked || c.zone == 3 -> PINK
        else -> GOLD
    }
    if (x in -25..345 && top < 240 && floor > 0) {
        // Stone jamb with a lit inset. Leave the entire walking lane clear.
        r.fillRect(x-8,top,16,bottom-top,INK)
        val stone = dim[c.zone]
        r.fillRect(x-5,top,10,bottom-top,stone)
        for (i in 0..3) {
            val v = top+22*i
            r.fillRect(x-10,v,20,5,INK)
            r.fillRect(x-9,v+1,18,2,stone)
            r.fillRect(x-1,v+8,2,7,tint)
        }
        // Splayed shoulders, a recessed eye socket and a toothed sill.
        for (d in -1..1 step 2) {
            r.drawTriangle(x+d*7,bottom-61,x+d*20,bottom-10,x+d*7,bottom-10,INK)
            r.drawTriangle(x+d*8,bottom-48,x+d*16,bottom-11,x+d*8,bottom-11,stone)
            r.drawTriangle(x+d*5,bottom-3,x+d*14,bottom-3,x+d*10,bottom+4,INK)
        }
        val closed = c.exits and c.arenaSide == 0
        if (closed) {
            val drop = if (locked) minOf(floor-bottom,8*closing) else floor-bottom
            r.fillRect(x-8,bottom,16,drop,INK)
            for (j in -1..1) r.fillRect(x+j*5-1,bottom,2,drop,tint)
            r.fillRect(x-8,bottom+drop-4,16,4,tint)
            if (bottom+drop == floor) r.padlock(x,floor-41,tint)
        }
        r.fillRect(x-20,bottom-9,40,9,INK)
        r.fillRect(x-19,bottom-6,38,3,stone)
        r.fillRect(x-13,bottom-4,26,2,tint)
        r.skull(x,bottom-23,tint,cleared,c.zone == 3)
    }
    // Shafts are also legitimate routes into some halls. Keep the middle
    // clear for jumps and draw the seal across it only during battle.
    val mid = c.centerX+160-cameraX
    for (side in 2..3) {
        val bit = 1 shl side
        if (c.links and bit == 0) continue
        val y = if (bit == Way.N) top+8 else floor+8
        if (y !in -16..256) continue
        if (c.gates and bit != 0) {
            val reach = minOf(144,closing*12)
            r.fillRect(mid-reach,y-2,reach*2,4,tint)
            r.padlock(mid,y,tint)
        } else if (c.exits and bit != 0) {
            for (d in -1..1 step 2) {
                val u = mid+d*106
                if (u in -18..338) r.skull(u,y,tint,cleared,false)
            }
        }
    }
}

internal fun RenderContext.padlock(x: Int, y: Int, tint: Int) {
    fillRect(x-8,y-10,16,20,INK)
    fillRect(x-4,y-7,8,7,tint)
    fillRect(x-2,y-5,4,5,INK)
    fillRect(x-6,y-1,12,8,tint)
    fillRect(x-1,y+1,2,4,INK)
}

private fun RenderContext.skull(x: Int, y: Int, tint: Int, cleared: Boolean, horns: Boolean) {
    val bone = if (cleared) VIOLET else PALE
    fillRect(x-13,y-8,26,15,INK)
    fillRect(x-10,y-11,20,21,INK)
    fillRect(x-8,y-9,16,11,bone)
    fillRect(x-11,y-6,22,10,bone)
    fillRect(x-7,y+4,14,3,bone)
    for (d in -1..1 step 2) {
        if (horns) {
            drawTriangle(x+d*7,y-5,x+d*15,y-4,x+d*20,y-21,INK)
            drawTriangle(x+d*8,y-5,x+d*13,y-4,x+d*19,y-19,tint)
        }
        drawTriangle(x+d,y-1,x+d*9,y-4,x+d*8,y+3,INK)
        fillRect(x+d*5-2,y,5,3,INK)
        if (!cleared) fillRect(x+d*5-1,y,2,2,tint)
    }
    drawTriangle(x,y+1,x-2,y+5,x+2,y+5,INK)
    for (j in -1..1) fillRect(x+j*4-1,y+6,2,3,bone)
}

// The shutter sits inside the same 16px strip as its collision wall.
// Each side has its own face so a seal is readable from either approach.
internal fun Astralia.guardianDoors(r: RenderContext, c: Chunk) {
    val left = c.x+160-cameraX
    val bottom = cameraY+120-c.y
    for (i in 0..3) {
        val side = 1 shl i
        if (c.seals and side == 0) continue
        val wall = i < 2
        val x = left+when (side) { Way.W -> 9; Way.E -> 311; else -> 160 }
        val y = bottom-when (side) { Way.S -> 9; Way.N -> 231; else -> 77 }
        if (wall && x !in -22..342 || !wall && y !in -24..264) continue
        val closed = c.exits and side == 0
        val lock = world.sealKey(c,side)
        val z = if (lock == Doors.ALL) 3 else Doors.inner.indexOf(lock)
        val metal = dim[z]
        val glow = if (closed) Atlas.colors[z] else MINT
        if (wall) {
            if (closed) {
                r.fillRect(x-8,bottom-240,16,224,INK)
                r.fillRect(x-5,bottom-240,10,224,metal)
                for (j in 0..6) {
                    val v = bottom-33-j*31
                    r.fillRect(x-8,v,16,4,INK)
                    r.fillRect(x-4,v+1,8,1,glow)
                }
            }
            for (d in -1..1 step 2) {
                val v = y+d*55
                r.fillRect(x-9,v-5,18,10,INK)
                r.fillRect(x-8,v-2,16,4,metal)
                r.drawTriangle(x-6,v,x+6,v,x,v-d*6,glow)
            }
        } else {
            if (closed) {
                r.fillRect(left,y-8,320,16,INK)
                r.fillRect(left+9,y-5,302,10,metal)
                r.fillRect(left+9,y-1,302,2,glow)
            }
            for (d in -1..1 step 2) {
                val u = x+d*108
                r.fillRect(u-6,y-9,12,18,INK)
                r.drawTriangle(u,y-6,u,y+6,u-d*8,y,glow)
            }
        }
        if (!closed) continue
        // Five inset lights on the final border track individual victories.
        val u = x+when (side) { Way.W -> 8; Way.E -> -8; else -> 0 }
        val v = y+when (side) { Way.S -> -9; Way.N -> 9; else -> 0 }
        for (d in -1..1 step 2) {
            r.drawTriangle(u-17,v,u,v+20*d,u+17,v,INK)
            r.drawTriangle(u-14,v,u,v+17*d,u+14,v,glow)
            r.drawTriangle(u-12,v,u,v+14*d,u+12,v,metal)
        }
        r.padlock(u,v,if ((tick/24)%2 == 0) PALE else PINK)
        if (lock == Doors.ALL) {
            val wins = keys
            for (j in 0..4) {
                val offset = (j-2)*7
                val px = if (wall) u else u+offset
                val py = if (wall) v-36+offset else v+if (side == Way.S) -19 else 19
                val goal = Doors.inner[if (j < 3) j else j+1]
                r.fillRect(px-3,py-3,7,7,INK)
                r.fillRect(px-1,py-1,3,3,if (wins and goal != 0) MINT else PINK)
            }
        }
    }
}
