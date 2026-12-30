package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

// A crossing leaves 56 pixels of safe stone on both sides. Each arrangement
// works in either direction, including the return trip without a stored burst.
private const val BANK = 56
private const val BREAK = 32
private const val RESTORE = 108

// Keep these separate from the landscape table. Growing a 16-element
// enum to 18 would reserve another 128 KiB allocator page on N64.
private fun banks(h: Int) = Contour(BANK/2,0, BANK-8,h, BANK-1,h, BANK,0,
    319-BANK,0, 320-BANK,h, 328-BANK,h, 320-BANK/2,0)
internal val tidalBanks = banks(44)
internal val lavaBanks = banks(20)

internal fun Chunk.courseTerrain() {
    crumble = 0
    when (kind) {
        Place.NEEDLE -> {
            // Two kickable rock faces with a 64 px chimney between them.
            // Keep the approach clear right up to the foot of the climb.
            for (side in 0..1) for (j in 0..1)
                block(WorldArt.CRAG,side*192,80+j*64,128,64)
        }
        Place.RUNWAY -> Unit // 240 px to the bridge. Leave the whole floor for Z.
        Place.ASCENT -> {
            val x = if (variant and 1 == 0) 72 else 152
            block(WorldArt.SHELF,x,144+variant/2*6,96,16)
        }
        Place.CRUMBLE -> step(80+variant%3*16,64+variant/3*8)
        Place.CROSSING -> {
            val low = (if (zone == 1) 64 else 56)+variant%3*8
            val high = 72+variant/3*8
            val inset = if (course) variant/4*8 else 0
            block(WorldArt.SHELF,32+inset,if (variant%2 == 0) low else high,96,16)
            block(WorldArt.SHELF,192-inset,if (variant%2 == 0) high else low,96,16)
        }
    }
}

// The brittle shelf is the last block. Remove it from *all* collision and
// drawing loops together, then restore the same one-way block after a pause.
internal fun Chunk.updateCrumble(body: Runner) {
    if (crumble.toInt() == 0) {
        val b = blocks[count-1]
        if (!body.grounded || body.y != b.top ||
            body.x+Runner.RADIUS <= b.left || body.x-Runner.RADIUS >= b.right) return
    }
    when ((++crumble).toInt()) {
        BREAK -> count--
        RESTORE -> {
            count++
            crumble = 0
        }
    }
}

private fun Chunk.depth(tick: Int): Int {
    val phase = crankPhase(tick)
    return when (zone) {
        1 -> 8+minOf(phase,256-phase)/4
        2,3 -> 11+wave[(tick/4+variant) and 31]/64
        else -> 14
    }
}

internal fun Chunk.pitHits(body: Runner, tick: Int): Boolean {
    val u = body.x-x
    return crossing && u in BANK until 320-BANK && body.y < y+16+depth(tick)
}

// Use the arrival bank on a miss. Repeated damage while standing at the
// bottom would let invincibility frames substitute for every jump.
internal fun Chunk.bankX(fromRight: Boolean) = x+if (fromRight) 320-BANK/2 else BANK/2

internal fun Astralia.drawCourse(r: RenderContext, c: Chunk) {
    val left = c.x-cameraX+160
    val base = cameraY+104-c.y
    if (c.climb) {
        if (c.kind == Place.RUNWAY && base in 0..239) {
            // Light the takeoff strip from the ends toward the launch line.
            r.fillRect(left+16,base,288,4,INK)
            for (i in 0..5) {
                val color = if ((tick/5)%6 == i) PALE else GOLD
                for (side in -1..1 step 2) {
                    val x = left+160+side*(134-22*i)
                    r.drawTriangle(x,base+4,x+side*12,base,x+side*12,base+8,color)
                }
            }
        }
        val n = if (c.kind == Place.ASCENT) 2 else 3
        for (i in 0 until n) {
            val d = base-80-i*18
            val color = if ((tick/9)%n == i) PALE else if (c.kind == Place.RUNWAY) GOLD else MINT
            for (side in -1..1 step 2) {
                val x = left+160
                r.drawTriangle(x,d-9,x+side*11,d,x,d-3,color)
            }
        }
        return
    }
    if (base !in -16..350) return
    val start = left+BANK
    val end = left+320-BANK
    val top = base-c.depth(tick)
    val acid = c.zone == 1
    val liquid = acid || c.zone == 2 || c.zone == 3
    val light = if (acid) 0xff36faff.toInt() else GOLD
    r.fillRect(start,base-2,end-start,7,INK)
    if (liquid) {
        r.fillRect(start,top,end-start,base-top+3,if (acid) 0xff158aff.toInt() else 0xff3225c8.toInt())
        if (acid) {
            // A rolling lemon-yellow layer and bubbles under the surface
            // keep the rising acid distinct from the red furnace pools.
            val mid = (base+top)/2
            r.fillRect(start,top,end-start,mid-top,0xff0ac6ff.toInt())
            for (i in 0..3) {
                val u = start+52*i
                val w = (tick/3+i*9) and 31
                r.drawTriangle(u,mid-1,u+52,mid-1,u+26,mid+(base-mid)*(256+wave[w])/640,0xff0ac6ff.toInt())
                val v = base-((tick/2+i*11) and 31)
                if (v in top+5..base-3) {
                    val x = u+20+wave[w]/48
                    r.fillRect(x,v,5,4,light)
                    r.fillRect(x+1,v+1,3,2,0xff158aff.toInt())
                }
            }
        }
        r.fillRect(start,top,end-start,3,light)
        // Face the inside edges of the banks all the way down to the bed.
        val h = c.contour.rise(BANK-1)
        r.fillRect(start-3,base-h,3,h+4,Atlas.colors[c.zone])
        r.fillRect(end,base-h,3,h+4,Atlas.colors[c.zone])
    } else {
        r.fillRect(start-2,base-3,4,7,GOLD)
        r.fillRect(end-2,base-3,4,7,GOLD)
    }
    for (i in 0 until (320-2*BANK)/16) {
        val x = start+16*i
        if (x !in -16..319) continue
        if (liquid) {
            val w = (tick/3+i*9) and 31
            r.drawTriangle(x,top+1,x+8,top-2-wave[w]/100,x+16,top+1,light)
            val dy = (tick/2+i*11) and 31
            if (dy < 14) r.fillRect(x+6,top-dy,2,2,if (dy < 7) PALE else light)
        } else {
            r.drawTriangle(x,base,x+8,top,x+16,base,PINK)
            r.drawTriangle(x,base,x+8,top,x+6,base,PALE)
        }
    }
    if (c.kind != Place.CRUMBLE) return
    val broken = c.crumble >= BREAK
    val deck = c.blocks[if (broken) c.count else c.count-1]
    val x = 160+deck.left-cameraX
    val y = 120+cameraY-deck.top
    if (!broken) {
        val danger = c.crumble > 0 && (c.crumble > BREAK-10 || c.crumble%6 < 3)
        val color = if (danger) PINK else GOLD
        r.fillRect(x,y,128,3,color)
        for (i in 0..4) {
            val u = x+10+24*i
            r.drawTriangle(u,y,u+8,y,u+3,y+12,INK)
            r.drawTriangle(u+4,y+5,u+10,y+4,u+7,y+15,color)
        }
    } else {
        val age = c.crumble-BREAK
        for (i in 0..7) {
            val u = x+i*16
            val v = y+age*age/3+abs(4-i)*age
            if (v < base) r.drawTriangle(u,v,u+14,v+2,u+5,v+10,GOLD)
            if (c.crumble > RESTORE-24) r.fillRect(u+4,y,6,2,MINT)
        }
    }
}

internal fun Astralia.drawHeartPiece(r: RenderContext, c: Chunk) {
    val x = c.pickupX+160-cameraX
    val y = 120+cameraY-c.y-37+wave[(tick/4) and 31]/80
    r.drawTriangle(x-9,y,x+9,y,x,y+10,INK)
    for (side in -1..1 step 2) {
        val l = x+if (side < 0) -9 else 1
        r.fillRect(l,y-6,8,7,INK)
        r.fillRect(l+1,y-5,6,6,PINK)
        r.fillRect(l+2,y-4,3,2,PALE)
        r.drawTriangle(x,y,x+side*8,y,x,y+8,PINK)
    }
    r.fillRect(x-1,y-1,2,5,GOLD)
    if (tick and 31 < 12) r.drawStar(x+11,y-6,4,GOLD)
}
