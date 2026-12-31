package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

private const val IVORY = 0xffcfffff.toInt()
private const val AMETHYST = 0xffb34578.toInt()
private const val INDIGO_SKY = 0xff571f34.toInt()
private const val PEACH = 0xff8c9eff.toInt()
private const val LAPIS = 0xffcb6747.toInt()

internal fun RenderContext.nimbus(x: Int, y: Int, radius: Int, tint: Int) {
    for (i in 0..31 step 2) {
        val a = (i+2) and 31
        drawLine(x+wave[i]*radius/256,y+wave[(i+8) and 31]*radius/256,
            x+wave[a]*radius/256,y+wave[(a+8) and 31]*radius/256,tint)
    }
}

// The same two piers frame the raised lane on both sides of the seam.
internal fun Astra.skyGate(r: RenderContext, c: Chunk) {
    val x = c.centerX+160-cameraX
    val feet = cameraY+24-c.y
    val y = feet-56
    if (x !in -76..396 || y !in -72..312) return
    val dir = if (c.cosmic) -1 else 1
    for (s in -1..1 step 2) {
        val u = x+s*44
        r.fillRect(u-5,feet-96,11,96,INDIGO_SKY)
        r.fillRect(u-1,feet-96,3,96,GOLD)
        r.drawTriangle(u-10,feet-92,u,feet-120,u+10,feet-92,IVORY)
        r.drawTriangle(x-44,y,x,y+s*55,x+44,y,INK)
    }
    r.nimbus(x,y,48,GOLD)
    for (i in 0..5) {
        val t = tick+i*48
        r.crystal(x+fight.drift(t,9)*3/16,y+fight.drift(t+72,9)*3/16,i,true,5)
    }
    for (i in 0..2) {
        val u = x+dir*(i*12-16)
        r.drawTriangle(u,y-8,u+dir*9,y,u,y+8,if (tick/8%3 == i) GOLD else MINT)
    }
}

// The sky changes as the climb turns back across itself. The lowest
// horizon is a sea, the middle one inverted, the last a field of light.
private fun Astra.firmament(r: RenderContext) {
    when (backdrop.sky) {
        1 -> return ivoryHalls(r)
        2 -> return choirSky(r)
        4 -> return goldenTide(r)
        5,6 -> return mirrors(r,backdrop.sky == 6)
    }
    val level = if (backdrop.tower) 1 else 0
    val night = (inBattle && fight.secondPhase) || releaseTicks in 0..71
    val top = when {
        night -> INK
        level == 0 -> INDIGO_SKY
        level == 1 -> 0xff753a28.toInt()
        else -> 0xff8b4476.toInt()
    }
    val horizon = when {
        night -> AMETHYST
        level == 0 -> 0xffb187ff.toInt()
        level == 1 -> 0xffffdeb1.toInt()
        else -> 0xffb4eaff.toInt()
    }
    r.verticalGradient(top,horizon)
    val mid = 160+((if (backdrop.tower) 1920 else world.cells[Empyrean.ENTRY].centerX+640)-cameraX)/21
    val line = if (level == 1) 69 else 155
    val dir = if (level == 1) -1 else 1
    val y = line-dir*44+wave[(tick/14) and 31]/64
    val turn = tick/10
    // Alternating slivers pivot around a hollow sun.
    for (i in 0..31 step 2) {
        val a = (i+turn) and 31
        val b = (a+1) and 31
        val radius = 77+wave[(i*3+turn) and 31]/9
        r.drawTriangle(mid,y,mid+wave[a]*radius/256,y+wave[(a+8) and 31]*radius/256,
            mid+wave[b]*radius/256,y+wave[(b+8) and 31]*radius/256,
            if (night) INDIGO_SKY else if (i%4 == 0) PEACH else VIOLET)
    }
    r.nimbus(mid,y,54,if (night) PINK else IVORY)
    for (i in 0..31 step 2) {
        val a = (i+2) and 31
        val core = when {
            night -> INK
            inBattle -> INDIGO_SKY
            i < 16 -> IVORY
            else -> PALE
        }
        r.drawTriangle(mid,y,mid+wave[i]/6,y+wave[(i+8) and 31]/6,
            mid+wave[a]/6,y+wave[(a+8) and 31]/6,core)
    }
    // Keep a quiet field around the volleys. The unbroken sun and
    // reflections stay visible while crossing between tiers.
    for (i in 0..11) {
        val u = (i*139+cameraX/7+tick/9)%338-9
        val v = (i*71+i*i*5+cameraY/9)%167
        if (i%7 == 0) r.drawStar(u,v,3+wave[(turn+i) and 31]/150,IVORY)
        else r.fillRect(u,v,2,2,PALE)
    }
    // A procession of small worlds follows the low road. Higher up,
    // paired streams of light run back into the inverted sea.
    if (level == 0) for (i in 0..1) {
        val u = (i*157+8192-cameraX/5)%471-72
        val v = 51+i*29+wave[(tick/9+i*7) and 31]/32
        if (u !in -42..362 || abs(u-mid) < 68) continue
        val radius = 12+5*i
        for (j in 0..31 step 4) {
            r.drawTriangle(u,v,u+wave[j]*radius/256,v+wave[(j+8) and 31]*radius/256,
                u+wave[(j+4) and 31]*radius/256,v+wave[(j+12) and 31]*radius/256,
                if (j < 12) LAPIS else AMETHYST)
        }
        r.drawLine(u-radius*2,v+9,u+radius*2,v-9,IVORY)
        r.drawStar(u+radius,v-5,3,MINT)
    } else if (level == 1) for (i in 0..31 step 2) {
        val u = i*11-8
        val a = (i+cameraX/32+tick/5) and 31
        val v = 147+wave[a]/8
        val w = 147+wave[(a+2) and 31]/8
        r.drawLine(u,v,u+22,w,IVORY)
        if (i%4 == 0) r.drawLine(u,294-v,u+22,294-w,PEACH)
    }
    // Distant floating islands and long reflections.
    for (i in 0..3) {
        val u = (i*107+8192-cameraX/4)%428-52
        val v = line+dir*((i*39)%47-14)
        val h = 12+(i*13)%42
        val hue = if (night) INDIGO_SKY else if (i%2 == 0) AMETHYST else LAPIS
        r.drawTriangle(u-36,v,u+26,v,u,v+dir*h,hue)
        r.drawTriangle(u-7,v,u+4,v,u+1,v-dir*h,hue)
        r.fillRect(u-36,v,62,2,if (night) PINK else IVORY)
        r.fillRect(u+8,v,2,h/2,hue)
    }
    for (i in 0..9) {
        val u = mid+wave[(i*7+tick/8) and 31]/11
        r.fillRect(u-36+i*3,line+dir*(i*6+4),72-i*6,2,if (night) AMETHYST else IVORY)
    }
}

private fun Astra.skyTile(r: RenderContext, b: Block) {
    val x = b.left-cameraX+160
    val y = cameraY+120-b.top
    val w = b.width
    val h = b.height
    if (x+w < 0 || x >= 320 || y+h < -22 || y > 239) return
    r.fillRect(x,y,w,h,INK)
    if (b.shape == WorldArt.WALL) {
        r.fillRect(x+5,y,6,h,AMETHYST)
        r.fillRect(x+7,y,2,h,GOLD)
        return
    }
    r.fillRect(x,y,w,3,if (b.oneWay) MINT else IVORY)
    r.fillRect(x,y+4,w,2,if (b.oneWay) LAPIS else PEACH)
    if (y < -21) return
    for (i in 0 until w/48) {
        val u = x+i*48+24
        if (u !in -16..336) continue
        val d = if (b.oneWay) 14+i%2*7 else 16
        r.drawTriangle(u-14,y+6,u+14,y+6,u,y+d,if (b.oneWay) LAPIS else AMETHYST)
        if (b.oneWay) r.drawTriangle(u-9,y+6,u,y+6,u,y+d,MINT)
    }
}

internal fun Astra.drawEmpyrean(r: RenderContext) {
    if (here.temple) cloister(r) else firmament(r)
    if (!here.tower && !here.temple) whiteTower(r)
    window.update(world,here,cameraX,cameraY)
    world.visit(cameraX-160,cameraY-120,cameraX+159,cameraY+119) { c ->
        if (!window.shows(c)) return@visit
        for (i in 0 until c.count) skyTile(r,c.blocks[i])
        if (c.crossing) drawCourse(r,c)
        if (c.crumbleSlot >= 0) drawCrumble(r,c)
        if (c.id == Empyrean.ENTRY) skyGate(r,c)
        if (c.temple || c.door >= 0 && c.id != Tower.DOOR) sanctuary(r,c)
        if (c.chart) {
            val x = c.centerX-cameraX+160
            val y = cameraY+76-c.y
            r.drawStar(x,y,17,INK)
            r.fillRect(x-3,y-12,7,25,MINT)
            r.fillRect(x-12,y-3,25,7,MINT)
            r.drawStar(x,y,7,PALE)
        }
        if (c.item == Gear.HOLY && !c.enemy) {
            val x = c.itemX+160-cameraX
            val y = cameraY+120-c.itemY
            r.drawStar(x,y,14,GOLD)
            r.nimbus(x,y,17,MINT)
            r.drawStar(x,y,9,PALE)
        }
        if (c.shielded) drawTraps(r,c)
        if (c.enemy) angel(r,c)
        if (!c.enemy && (c.cache || c.shrine)) drawHeartPiece(r,c)
        if (c.id == world.tower.home) homeLight(r,c)
        if (c.exits and Way.N != 0) {
            val x = c.centerX-cameraX+160
            val y = cameraY+36-c.y
            for (i in 0..2) {
                val v = y-i*17
                r.drawTriangle(x-8,v,x+8,v,x,v-6,if ((tick/9)%3 == i) IVORY else LAPIS)
            }
        }
        if (c.tower && c.floor == 23 && c.col == 5) {
            val x = c.centerX-cameraX+160
            val y = cameraY+4-c.y+wave[(tick/6) and 31]/36
            r.drawLine(x,y-120,x,y,INK)
            r.drawTriangle(x-39,y+27,x,y-46,x+39,y+27,LAPIS)
            r.drawTriangle(x-32,y+24,x,y-40,x+19,y+24,INDIGO_SKY)
            r.fillRect(x-40,y+25,80,4,GOLD)
            r.drawStar(x+wave[(tick/5) and 31]/24,y+33,8,IVORY)
        }
        if (c.id == world.tower.rest || c.id == world.tower.bellRoom && !c.enemy) {
            val x = c.centerX-cameraX+160
            val y = cameraY+45-c.y
            r.nimbus(x,y,27,INDIGO_SKY)
            r.nimbus(x,y,25,GOLD)
            for (s in -1..1 step 2) r.drawTriangle(x-15,y,x,y+s*22,x+15,y,INDIGO_SKY)
            r.drawStar(x,y,15,IVORY)
        }
        if (c.boss) {
            val x = c.x-cameraX+168
            val y = cameraY+4-c.y
            r.fillRect(x-8,y-124,16,144,INK)
            r.fillRect(x-1,y-124,2,144,GOLD)
            r.drawStar(x,y-8,18,GOLD)
            r.drawStar(x,y-8,9,IVORY)
        }
    }
    if (arrivalTicks > 0) drawArrival(r)
    if (inBattle && arrivalTicks <= REVEAL) witnessFace(r)
}

// A warm, ordinary window at the far side of the last sky.
private fun Astra.homeLight(r: RenderContext, c: Chunk) {
    val x = c.centerX+160-cameraX
    val y = cameraY+104-c.y
    if (x !in -96..416) return
    r.drawTriangle(x-78,y-71,x,y-121,x+78,y-71,INDIGO_SKY)
    r.fillRect(x-59,y-72,118,72,INDIGO_SKY)
    r.fillRect(x-23,y-78,46,78,INK)
    r.fillRect(x-19,y-74,38,74,IVORY)
    for (s in -1..1 step 2) {
        val u = x+s*42
        r.fillRect(u-11,y-54,22,26,GOLD)
        r.fillRect(u-1,y-54,2,26,INDIGO_SKY)
        r.fillRect(u-11,y-42,22,2,INDIGO_SKY)
        r.drawLine(x,y-121,x+s*78,y-71,GOLD)
    }
    for (i in 0..15) {
        val h = (tick/2+i*41)%120
        r.fillRect(x+wave[(i*7+tick/5) and 31]/6,y-h,2,3,GOLD)
    }
    r.drawStar(x,y-95,6+wave[(tick/4) and 31]/100,IVORY)
}

// Two counter-rotating inclined orbits. The small eyes are satellites,
// leaving the dark central mask as the only solid target.
private fun Astra.witnessFace(r: RenderContext) {
    val t = releaseTicks
    val x = fight.x+160-cameraX+if (t < 0) 0 else wave[(t*5) and 31]/64
    val y = cameraY+120-fight.y
    val second = fight.secondPhase
    val light = if (fight.flash > 0 && t < 0) PINK else IVORY
    if (fight.transcendent) {
        self(r,x,y,light)
        if (t < 0 && (fight.windup > 0 || fight.phaseTicks > 0)) r.nimbus(x,y,52-fight.windup,PINK)
        return
    }
    val edge = if (second) PINK else GOLD
    val radius = if (t < 0) 78-fight.windup else 78-t
    val tilt = 36+fight.drift(tick,6)/14
    for (side in -1..1 step 2) {
        val color = if (side < 0) MINT else edge
        for (i in 0..31 step 2) {
            val a = (i+2) and 31
            val u = wave[i]*radius/256
            val v = wave[a]*radius/256
            val h = y+(wave[(i+8) and 31]*radius/3+side*u*tilt*3)/256
            val k = y+(wave[(a+8) and 31]*radius/3+side*v*tilt*3)/256
            r.drawLine(x+u,h,x+v,k,color)
            if (i%4 == 0) r.fillRect(x+u-1,h-1,3,3,light)
        }
        if (!second) continue
        for (i in 0..2) {
            val a = tick+96*i+if (side < 0) 48 else 0
            val dx = fight.drift(a,9)*radius/256
            val u = x+dx*side
            val v = y+fight.drift(a+72,9)*radius/768+side*dx*tilt/85
            val hue = Atlas.colors[i+if (side < 0) 0 else 3]
            for (s in -1..1 step 2) {
                r.drawTriangle(u-12,v,u,v+s*9,u+12,v,INK)
                r.drawTriangle(u-10,v,u,v+s*6,u+10,v,hue)
            }
            r.fillRect(u-2,v-4,4,8,INK)
            r.fillRect(u,v-3,2,3,PALE)
        }
    }
    // A tall split crown over a porcelain face. Its third eye opens in
    // the second phase and tracks the pilgrim during windup.
    val split = if (second) 6 else 1
    for (s in -1..1 step 2) {
        val u = x+s*split
        val tip = u+s*29
        r.drawTriangle(u,y-39,tip,y-11,u,y+43,INK)
        r.drawTriangle(u,y-36,tip-s*3,y-11,u,y+37,light)
        r.drawTriangle(tip,y-10,tip+s*8,y-55,u+s*8,y-26,edge)
        r.drawTriangle(tip,y-10,tip+s*4,y-42,u+s*13,y-22,INDIGO_SKY)
        r.drawTriangle(u,y+38,tip,y-11,u+s*14,y+33,AMETHYST)
        r.drawTriangle(u+s*3,y+6,tip-s*4,y-9,u+s*7,y-4,INK)
        r.fillRect(u+s*11-2,y-4,4,5,if (second) PINK else LAPIS)
        r.drawTriangle(u,y+16,u+s*8,y+11,u,y+29,INDIGO_SKY)
        r.drawTriangle(x-12,y-19,x,y-19+s*10,x+12,y-19,INK)
        if (second) r.drawTriangle(x-9,y-19,x,y-19+s*6,x+9,y-19,GOLD)
    }
    if (second) r.fillRect(x+(body.x-fight.x).coerceIn(-64,64)/16-2,y-24,4,10,INK)
    if (t < 0 && fight.phaseTicks > 0) r.nimbus(x,y,49+fight.phaseTicks%42,PALE)
    if (t < 0 && fight.windup > 0) {
        for (i in 0..31 step 4) {
            val d = 64-fight.windup
            r.fillRect(x+wave[i]*d/256-2,y+wave[(i+8) and 31]*d/256-2,4,4,PINK)
        }
    }
}

// Six successive fractures, one expanding shock front and six rising
// trails. Keep the player and the arena visible through the entire collapse.
internal fun Astra.unmakeWitness(r: RenderContext) {
    val t = releaseTicks
    val x = fight.x+160-cameraX
    val y = cameraY+120-fight.y
    val age = t-72
    if (age < 0) {
        witnessFace(r)
        for (i in 0..5) {
            val a = t-12*i
            if (a !in 0..23) continue
            val u = x+wave[(i*13) and 31]/8
            val v = y+wave[(i*13+8) and 31]/8
            r.drawStar(u,v,29-a,PALE)
            r.nimbus(u,v,5+a*2,Atlas.colors[i])
        }
        return
    }
    if (age < 64) {
        val d = 16+age*5
        r.nimbus(x,y,d,IVORY)
        r.nimbus(x,y,d*2/3,MINT)
        if (age < 30) {
            val h = 90-age*3
            r.drawStar(x,y,h,PALE)
            for (s in -1..1 step 2) r.drawTriangle(x,y-h/3,x+s*h*3,y,x,y+h/3,IVORY)
        }
        for (i in 0..31) {
            val a = (i+age/5) and 31
            val dx = wave[a]
            val dy = wave[(a+8) and 31]
            val dist = d*(3+i%5)/7
            val u = x+dx*dist/256
            val v = y+dy*dist/256+age*age/36
            val size = 64-age
            r.drawTriangle(u-dy/84,v+dx/84,u+dy/84,v-dx/84,
                u-dx*size/410,v-dy*size/410,if (age < 10) PALE else Atlas.colors[i%6])
        }
    }
    for (i in 0..5) {
        val rise = (age-30-i*16).coerceAtLeast(0)
        val a = tick+i*48
        val d = minOf(62,age*3)
        val u = x+fight.drift(a,9)*d/256+rise
        val v = y+fight.drift(a+72,9)*d/256-rise*rise/5
        if (v < -50) continue
        val color = Atlas.colors[i]
        if (rise > 0) {
            r.drawTriangle(u-3,v,u+3,v,u-12,v+rise*3,color)
            r.drawStar(u,v,12,IVORY)
        }
        r.crystal(u,v,i,true,7)
    }
}
