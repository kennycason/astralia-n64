package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

internal fun Astralia.guardianSigns(r: RenderContext, c: Chunk) {
    var sign = -1
    val gate = c.id == world.guardianDoors[c.zone]
    if (gate) sign = c.centerX
    else if (!c.annex && c.lair < 0) {
        for (i in 0..3) if (c.links and (1 shl i) != 0) {
            val next = world.cells[c.id+when (i) { 0 -> -1; 1 -> 1; 2 -> -Atlas.COLS; else -> Atlas.COLS }]
            if (next.lair >= 0 && world.cells[next.lair].boss)
                sign = c.x+when (i) { 0 -> 45; 1 -> 275; else -> 160 }
        }
    }
    if (sign < 0) return
    val x = sign+160-cameraX
    val y = cameraY+120-c.y-111
    if (x !in -55..375 || y !in -30..240) return
    val sleeping = world.cells[world.lairs[c.zone]].boss
    val tint = if (sleeping) GOLD else MINT
    r.fillRect(x-46,y-16,92,38,INK)
    r.fillRect(x-46,y-16,92,2,tint)
    r.fillRect(x-46,y+20,92,2,tint)
    for (d in -1..1 step 2) {
        r.drawTriangle(x-13,y-3,x,y-3+10*d,x+13,y-3,tint)
        r.drawTriangle(x-8,y-3,x,y-3+6*d,x+8,y-3,INK)
    }
    r.fillRect(x-2,y-8,5,11,PALE)
    val label = when {
        !sleeping -> "CLEARED"
        c.zone == 3 -> "FINAL GUARDIAN"
        else -> "GUARDIAN"
    }
    r.drawText(label,x-label.length*3,y+8,tint,1)
    if (sleeping) {
        val name = Atlas.guardians[c.zone]
        r.fillRect(x-name.length*3-5,y-30,name.length*6+10,14,INK)
        r.drawText(name,x-name.length*3,y-27,PALE,1)
    }
    if (!gate) {
        val d = (sign-c.centerX).compareTo(0)
        if (d != 0) r.drawTriangle(x+d*32,y+5,x+d*41,y+10,x+d*32,y+15,tint)
    }
}

// Animate only the openings that actually closed. The two halves of the
// chamber are always joined, even when both have a shaft.
internal fun Astralia.drawGates(r: RenderContext, c: Chunk) {
    val left = c.x+160-cameraX
    val floor = cameraY+120-c.y
    val tint = if (fight.time < 25) PALE else PINK
    val extent = minOf(96,8*fight.time)
    for (i in 0..3) {
        if (c.gates and (1 shl i) == 0) continue
        val side = i < 2
        val x = left+when (i) { 0 -> 8; 1 -> 312; else -> 160 }
        val y = floor-when (i) { 2 -> 8; 3 -> 232; else -> 112 }
        if (side) {
            if (x !in -10..330) continue
            r.fillRect(x-6,y-96,13,192,INK)
            r.fillRect(x-1,y-96,3,extent,tint)
            r.fillRect(x-1,y+96-extent,3,extent,tint)
        } else {
            if (y !in -10..250) continue
            r.fillRect(x-96,y-6,192,13,INK)
            r.fillRect(x-96,y-1,extent,3,tint)
            r.fillRect(x+96-extent,y-1,extent,3,tint)
        }
        for (j in -3..3) {
            if (j == 0) continue
            if (side) r.fillRect(x-5,y+j*27,11,2,tint)
            else r.fillRect(x+j*27,y-5,2,11,tint)
        }
        r.fillRect(x-7,y-8,15,17,INK)
        r.fillRect(x-3,y-6,7,5,tint)
        r.fillRect(x-1,y-4,3,3,INK)
        r.fillRect(x-5,y-1,11,7,tint)
        r.fillRect(x-1,y+1,3,3,INK)
    }
}

// A mint wake means speed. Four gold sparks mean the stored burst will
// travel with the runner, even while jumping, falling or standing still.
internal fun Astralia.chargeLight(r: RenderContext, x: Int, y: Int) {
    val stored = body.bank > 0
    val color = if (stored) GOLD else MINT
    val radius = 22+abs((tick and 31)-16)/4
    for (i in 0..3) {
        val phase = (tick/2+i*8) and 31
        val u = x+wave[phase]*radius/256
        val v = y+wave[(phase+8) and 31]*radius/256
        if (stored) {
            for (trail in 1..3) {
                val t = phase-trail
                val a = x+wave[t and 31]*radius/256
                val b = y+wave[(t+8) and 31]*radius/256
                r.fillRect(a-1,b-1,4-trail,4-trail,color)
            }
            r.star(u,v,if (body.bank < 45 && tick and 4 == 0) 2 else 5,color)
            r.fillRect(u-1,v-1,3,3,PALE)
        } else {
            r.fillRect(u-body.face*6,v,13,2,color)
        }
    }
    if (!stored || aim.locked || burstAim.x == 0 && burstAim.y == 0) return
    val a = burstAim.x
    val b = -burstAim.y
    val u = x+a*33/256
    val v = y+b*33/256
    r.drawTriangle(u-a/90-b/24,v-b/90+a/24,u-a/90+b/24,v-b/90-a/24,u+a/15,v+b/15,INK)
    r.drawTriangle(u-b/36,v+a/36,u+b/36,v-a/36,u+a/21,v+b/21,GOLD)
    r.fillRect(u-1,v-1,3,3,PALE)
}

internal fun Astralia.jumpBanner(r: RenderContext) {
    // Keep the player visible while they try their new jump.
    val top = if (cameraY+120-body.y < 148) 177 else if (stats) 60 else 43
    val x = 160
    val high = jumpPickup == Gear.HIGH_JUMP
    val title = if (high) "HIGH JUMP" else if (body.airJumps == 2) "TRIPLE JUMP" else "DOUBLE JUMP"
    r.fillRect(x-106,top,212,45,INK)
    r.fillRect(x-106,top,212,1,MINT)
    r.center(if (high) "NEW GEAR ACQUIRED" else if (jumpPickup == Gear.JETS) "JET WINGS ACQUIRED" else "PINION ACQUIRED",top+4,MINT)
    r.center(title,top+15,PALE,2)
    val hint = if (high) {
        if (keyboardHints) "HOLD SPACE FROM THE GROUND" else "HOLD A FROM THE GROUND"
    } else if (keyboardHints) "PRESS SPACE AGAIN IN THE AIR" else "PRESS A AGAIN IN THE AIR"
    r.center(hint,top+34,GOLD)
    val lift = wave[(tick/3) and 31]/55
    for (s in -1..1 step 2) for (j in 0..2) {
        val u = x+s*74
        val v = top+19+j*4
        r.drawTriangle(u,v,u+s*(25-j*5),v-9+lift,u,v+3,if (j == 0) PALE else MINT)
    }
}
