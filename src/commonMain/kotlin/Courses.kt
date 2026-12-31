package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

internal const val CRUMBLE_BREAK = 32
private const val RESTORE = 108

// Vary the gap and the route across it together, without rerolling the map.
// Leave the cracked deck its own timing puzzle. The longest gaps have one
// off-center foothold, and open gaps have enough dry ground for a run-up.
private val Chunk.layout get() = (col+row+variant)%6
internal val Chunk.pitBank get() = when {
    kind == Place.CRUMBLE -> 56
    layout < 2 -> 72
    layout == 3 || layout == 4 -> 40
    else -> 56
}
internal val Chunk.openGap get() = kind == Place.CROSSING && layout < 3

// The four extra pixels above the highest wave contain the foam as well.
// Keep these separate from the landscape table to reuse N64 allocation sizes.
private fun banks(edge: Int, h: Int) = Contour(edge/2,0, edge-8,h, edge-1,h, edge,0,
    319-edge,0, 320-edge,h, 328-edge,h, 320-edge/2,0)
private val tidalBanks = banks(56,44)
private val shortTide = banks(72,44)
private val deepTide = banks(40,52)
private val lavaBanks = banks(56,20)
private val shortLava = banks(72,20)
private val deepLava = banks(40,36)

internal fun Chunk.pitContour() = when (zone) {
    1 -> when (pitBank) { 40 -> deepTide; 72 -> shortTide; else -> tidalBanks }
    2,3 -> when (pitBank) { 40 -> deepLava; 72 -> shortLava; else -> lavaBanks }
    else -> Contour.FLAT
}

internal fun Chunk.courseTerrain() {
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
            if (openGap) return
            if (pitBank == 40) {
                block(WorldArt.SHELF,if (layout == 3) 88 else 136,72+variant%3*8,96,16)
            } else {
                val low = (if (zone == 1) 64 else 56)+variant%3*8
                val high = 72+variant/3*8
                block(WorldArt.SHELF,32,if (variant%2 == 0) low else high,96,16)
                block(WorldArt.SHELF,192,if (variant%2 == 0) high else low,96,16)
            }
        }
    }
}

// Never change the main generation stream or roll again when a gate opens.
// Keep the authored pit crossings and the opening routes intact. In other
// rooms, pick at most one raised step or balcony, never a shaft landing.
internal fun Atlas.crumbleSlot(c: Chunk): Int {
    if (c.kind == Place.CRUMBLE) return c.count-1
    if (c.crossing || c.climb || c.basin != 0 || c.feature || c.wingGate != 0 ||
        c.room == 0 || c.id == start || c.lair >= 0 || c.guarded || c.belfry ||
        c.site == Site.LANDMARK || c.instrument || c.door >= 0 || c.switchX != 0 ||
        c.shortcutWalls != 0 || c.seals != 0 || c.temple || c.archangel ||
        boosterRoute.way(c.id) != 0 || skillRoute.way(c.id) != 0) return -1

    // Three in five eligible rooms. Use the rest of the roll to alternate
    // between lower steps, upper steps and side balconies.
    val roll = ((seed xor (c.id*0x45d9f3b))*0x41c64e6d) ushr 8
    if (roll%5 >= 3) return -1
    var candidates = 0
    for (i in 0 until c.count) {
        val b = c.blocks[i]
        if (b.oneWay && b.bottom > c.y) candidates++
    }
    if (candidates == 0) return -1
    var choice = roll/5%candidates
    for (i in 0 until c.count) {
        val b = c.blocks[i]
        if (b.oneWay && b.bottom > c.y && choice-- == 0) return i
    }
    return -1
}

internal val Chunk.crumbleDeck get() = blocks[if (crumble >= CRUMBLE_BREAK) count else crumbleSlot.toInt()]

// Park the fallen ledge just outside the active block range. Every collision
// and drawing loop sees the same gap, and restoration undoes the swap.
private fun Chunk.swapDeck(last: Int) {
    val index = crumbleSlot.toInt()
    val deck = blocks[index]
    blocks[index] = blocks[last]
    blocks[last] = deck
}

internal fun Chunk.updateCrumble() {
    when ((++crumble).toInt()) {
        CRUMBLE_BREAK -> swapDeck(--count)
        RESTORE -> {
            swapDeck(count++)
            crumble = 0
        }
    }
}

private fun Chunk.depth(tick: Int): Int {
    val phase = crankPhase(tick)
    val deep = pitBank == 40
    return when (zone) {
        1 -> (if (deep) 16 else 8)+minOf(phase,256-phase)/4
        2,3 -> (if (deep) 28 else 11)+wave[(tick/4+variant) and 31]/64
        else -> if (deep) 28 else 20
    }
}

internal fun Chunk.pitHits(body: Runner, tick: Int): Boolean {
    if (!crossing) return false
    val u = body.x-x
    val bank = pitBank
    return u in bank until 320-bank && body.y < y+16+depth(tick)
}

internal fun RenderContext.spikes(start: Int, base: Int, width: Int, height: Int) {
    fillRect(start,base-2,width,5,INK)
    for (i in 0 until width/16) {
        val x = start+16*i
        if (x !in -16..319) continue
        val tip = base-height
        drawTriangle(x,base,x+8,tip,x+16,base,PINK)
        drawTriangle(x,base,x+8,tip,x+6,base,PALE)
    }
}

internal fun Astra.drawCourse(r: RenderContext, c: Chunk) {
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
    val bank = c.pitBank
    val start = left+bank
    val end = left+320-bank
    val top = base-c.depth(tick)
    val acid = c.zone == 1
    if (acid || c.zone == 2 || c.zone == 3) {
        val light = if (acid) 0xff36faff.toInt() else GOLD
        r.fillRect(start,base-2,end-start,7,INK)
        r.fillRect(start,top,end-start,base-top+3,if (acid) 0xff158aff.toInt() else 0xff3225c8.toInt())
        if (acid) {
            // A rolling lemon-yellow layer and bubbles under the surface
            // keep the rising acid distinct from the red furnace pools.
            val mid = (base+top)/2
            r.fillRect(start,top,end-start,mid-top,0xff0ac6ff.toInt())
            val step = (end-start)/4
            for (i in 0..3) {
                val u = start+step*i
                val w = (tick/3+i*9) and 31
                r.drawTriangle(u,mid-1,u+step,mid-1,u+step/2,mid+(base-mid)*(256+wave[w])/640,0xff0ac6ff.toInt())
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
        val h = c.contour.rise(bank-1)
        r.fillRect(start-3,base-h,3,h+4,Atlas.colors[c.zone])
        r.fillRect(end,base-h,3,h+4,Atlas.colors[c.zone])
        for (i in 0 until (end-start)/16) {
            val x = start+16*i
            if (x !in -16..319) continue
            val w = (tick/3+i*9) and 31
            r.drawTriangle(x,top+1,x+8,top-2-wave[w]/100,x+16,top+1,light)
            val dy = (tick/2+i*11) and 31
            if (dy < 14) r.fillRect(x+6,top-dy,2,2,if (dy < 7) PALE else light)
        }
    } else {
        r.spikes(start,base,end-start,base-top)
        r.fillRect(start-2,base-3,4,7,GOLD)
        r.fillRect(end-2,base-3,4,7,GOLD)
    }
}

internal fun Astra.drawCrumble(r: RenderContext, c: Chunk) {
    val broken = c.crumble >= CRUMBLE_BREAK
    val deck = c.crumbleDeck
    val x = 160+deck.left-cameraX
    val y = 120+cameraY-deck.top
    if (x >= 320 || x+deck.width <= 0 || y >= 240 || y < -16 && !broken) return
    if (!broken) {
        val danger = c.crumble > 0 && (c.crumble > CRUMBLE_BREAK-10 || c.crumble%6 < 3)
        val color = if (danger) PINK else GOLD
        r.fillRect(x,y,deck.width,3,color)
        val cracks = deck.width/24
        for (i in 0 until cracks) {
            val u = x+(deck.width-cracks*24)/2+7+24*i
            r.drawTriangle(u,y,u+8,y,u+3,y+12,INK)
            r.drawTriangle(u+4,y+5,u+10,y+4,u+7,y+15,color)
        }
    } else {
        val age = c.crumble-CRUMBLE_BREAK
        val pieces = deck.width/16
        for (i in 0 until pieces) {
            val u = x+i*16
            val v = y+age*age/3+abs(pieces/2-i)*age
            if (v in -10..239 && v < cameraY+104-c.y) r.drawTriangle(u,v,u+14,v+2,u+5,v+10,GOLD)
            if (c.crumble > RESTORE-24 && y >= -1) r.fillRect(u+4,y,6,2,MINT)
        }
    }
}

internal fun Astra.drawHeartPiece(r: RenderContext, c: Chunk) {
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
