package game.astra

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

internal fun Astra.drawFeature(r: RenderContext, c: Chunk) {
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

internal const val SPIKE_BED = -1
private const val TEETH = 64
private const val TOOTH_HEIGHT = 20
private val Chunk.teethLeft get() = x+176

private const val REACH = 52
private const val HALF_HEIGHT = 15
private val Chunk.nozzleY get() = y+if (variant and 1 == 0) 84 else 144
private val Chunk.fromWest get() = ventSide == Way.W

// Use the rolled terrain without consuming another generator draw. Keep a
// full jump over floor vents and the whole central climb beside wall traps.
internal fun Chunk.chooseTrap(seed: Int): Int {
    // Keep both entrances and the refill at x=80 clear. A fall through
    // the overlook can be caught on either of its two side shelves.
    if (basin == 3 && !interior) return SPIKE_BED
    if (crossing || feature || underpass || ramp || basin != 0 ||
        trail != Trail.NONE && trail != Trail.SPUR ||
        seals != 0 || shortcutWalls != 0 || lair >= 0 || medium != null || sunblade ||
        item != 0 || door >= 0 || shrine || cache || chart || shard || lift >= 0) return 0
    val machine = machine(seed)
    if (machine != 0 || interior) return machine
    if (links == (Way.W or Way.E) && room != 0 && wisps == 0 &&
        (trail == Trail.SPUR || zone < 2)) {
        for (i in 0 until count) {
            val b = blocks[i]
            if (!b.oneWay && b.top > y+16 && b.bottom < y+168 &&
                b.left < teethLeft+TEETH+24 && b.right > teethLeft-24) return 0
        }
        return SPIKE_BED
    }
    if (zone == 0 || trail != Trail.NONE) return 0
    if (zone >= 2 && links == (Way.W or Way.E)) {
        for (i in 0 until count) {
            val b = blocks[i]
            if (!b.oneWay && b.top > y+16 && b.bottom < y+144 &&
                b.left < ventX+36 && b.right > ventX-36) return 0
        }
        return Way.S
    }
    if (links and Way.N == 0 || course || room == 0 || wingGate != 0 || enemy || wisps != 0 ||
        kind == Place.SWITCHBACK || kind == Place.CHIMNEY || switchX != 0) return 0
    for (i in 0..1) {
        val side = if ((id+variant+i) and 1 == 0) Way.W else Way.E
        if (links and side != 0) continue
        val left = x+if (side == Way.W) 16 else 304-REACH
        var clear = true
        for (j in 0 until count) {
            val b = blocks[j]
            if (b.left < left+REACH && b.right > left &&
                b.bottom < nozzleY+HALF_HEIGHT && b.top > nozzleY-HALF_HEIGHT-Runner.HEIGHT) clear = false
        }
        if (clear) return side
    }
    return 0
}

private val Chunk.ventX get() = centerX+if (variant and 1 == 0) 35 else -35
private fun Chunk.ventAge(tick: Int) = (tick+id*19) and 127

internal const val RISE = 34
private fun eruption(age: Int) = when (age) {
    in RISE..57 -> minOf(64,(age-RISE+1)*9,(58-age)*6)
    else -> 0
}

private fun Runner.inVent(x0: Int, ground: Int, age: Int): Boolean {
    val h = eruption(age)
    return h > 0 && abs(x-x0) < 21 && y < ground+h && y+height > ground
}

private fun extension(age: Int) = minOf(REACH,eruption(age))

internal fun Chunk.erupting(tick: Int) = if (trap.toInt() == ARC) arcAge(tick) == RISE
    else ventSide != 0 && ventAge(tick) == RISE
internal fun Chunk.ventHits(b: Runner, tick: Int): Boolean {
    if (trap.toInt() == RAIL_SAW) return sawHits(b,tick)
    if (trap.toInt() == ARC) return arcHits(b,tick)
    if (spikeBed) return b.x >= teethLeft && b.x < teethLeft+TEETH && b.y < y+16+TOOTH_HEIGHT
    if (floorVent) return b.inVent(ventX,y+16,ventAge(tick))
    if (!wallVent || b.y >= nozzleY+HALF_HEIGHT || b.y+b.height <= nozzleY-HALF_HEIGHT) return false
    val reach = extension(ventAge(tick))
    val distance = if (fromWest) b.x-x-16 else x+304-b.x
    return reach > 0 && distance-Runner.RADIUS < reach
}
internal fun Patterns.trapHits(c: Chunk, b: Runner) = b.inVent(trapX,c.y+16,trapAge)

private fun Astra.drawWallVent(r: RenderContext, c: Chunk) {
    val dir = if (c.fromWest) 1 else -1
    val x = c.centerX+160-cameraX-dir*144
    val y = cameraY+120-c.nozzleY
    if (x !in -REACH..320+REACH || y !in -20..260) return
    val age = c.ventAge(tick)
    val hot = c.zone == 2 || c.zone == 3
    r.fillRect(x-5,y-18,10,36,INK)
    r.fillRect(x-2,y-16,4,32,if (age < RISE) GOLD else PINK)
    if (age < RISE) {
        val flash = if (age > RISE-12) PINK else GOLD
        for (i in 1..4) r.fillRect(x+dir*i*10-1,y-1,3,2,flash)
        val tip = x+dir*REACH
        r.drawTriangle(tip,y,tip-7*dir,y-6,tip-7*dir,y+6,flash)
        return
    }
    val reach = extension(age)
    if (reach == 0) return
    for (i in -1..1) {
        val v = y+i*10
        val tip = x+dir*reach
        val drift = if (hot) wave[(age*2+i*6) and 31]/64 else 0
        r.drawTriangle(x,v-6,x,v+6,tip,v+drift,PINK)
        r.drawTriangle(x,v-5,x,v+1,tip,v+drift,if (hot) GOLD else PALE)
    }
}

internal fun Astra.drawTraps(r: RenderContext, c: Chunk) {
    if (c.trap.toInt() == RAIL_SAW || c.trap.toInt() == ARC) return drawMachine(r,c)
    if (c.wallVent) return drawWallVent(r,c)
    val floor = cameraY+104-c.y
    if (c.spikeBed) {
        val x = c.teethLeft+160-cameraX
        if (x in -TEETH..319 && floor in -4..260) r.spikes(x,floor,TEETH,TOOTH_HEIGHT)
        return
    }
    val left = 160-cameraX+c.x
    if (c.trial) {
        val side = if (c.shielded) c.exits else c.gates
        val color = if (c.shielded) GOLD else PINK
        if (side == Way.S) {
            r.fillRect(left+16,floor,288,3,color)
            for (s in -1..1 step 2) {
                val u = left+160+s*53
                r.drawTriangle(u-7,floor+11,u,floor+4,u+7,floor+11,color)
            }
        } else {
            val u = left+if (side == Way.W) 9 else 311
            r.fillRect(u-2,floor-80,4,80,color)
        }
        if (c.shielded || c !== target) return
    }
    val u = 160-cameraX+if (c.trial) fight.trapX else c.ventX
    if (u !in -26..346 || floor !in 0..312) return
    val age = if (c.trial) fight.trapAge else c.ventAge(tick)
    if (age < 0 || c.trial && age > 57) return
    val hot = c.zone == 2 || c.zone == 3
    val color = if (hot) PINK else Atlas.colors[c.zone]
    r.fillRect(u-18,floor-3,36,6,INK)
    r.fillRect(u-16,floor-1,32,3,if (age < RISE) GOLD else color)
    if (age < RISE) {
        val gap = (RISE-age)/3
        for (s in -1..1 step 2) {
            val x = u+s*(12+gap)
            r.drawTriangle(x-s*7,floor-8,x,floor-13,x,floor-3,if (gap < 4) PINK else GOLD)
        }
        for (i in 1..4) r.fillRect(u-1,floor-i*15,2,4,GOLD)
        val tip = floor-67
        r.fillRect(u-4,tip-10,9,15,INK)
        val flash = if (gap < 4) PINK else GOLD
        r.fillRect(u-1,tip-8,3,6,flash)
        r.fillRect(u-1,tip,3,3,flash)
    } else {
        val h = eruption(age)
        if (h == 0) return
        for (i in -1..1) {
            val x = u+i*10
            val tip = floor-h+abs(i)*h/3
            val dx = if (hot) wave[(age*2+i*6) and 31]/52 else i*2
            r.drawTriangle(x-7,floor,x+7,floor,x+dx,tip,color)
            r.drawTriangle(x-4,floor,x+2,floor,x+dx,tip+h/6,if (hot) GOLD else PALE)
        }
    }
}
