package game.astralia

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

// Six points of light turn around an opening in the old arena.
internal fun Astralia.skyGate(r: RenderContext, c: Chunk) {
    val x = c.centerX+160-cameraX
    val y = cameraY+120-c.y-78
    if (x !in -72..392 || y !in -72..312) return
    for (s in -1..1 step 2) {
        r.drawTriangle(x-42,y,x,y+60*s,x+42,y,INDIGO_SKY)
        r.drawTriangle(x-32,y,x,y+46*s,x+32,y,INK)
        r.drawTriangle(x-12,y,x,y+38*s,x+12,y,if (s > 0) MINT else IVORY)
    }
    r.nimbus(x,y,49,GOLD)
    for (i in 0..5) {
        val t = tick+i*48
        r.crystal(x+fight.drift(t,9)/5,y+fight.drift(t+72,9)/5,i,true,5)
    }
    r.drawStar(x,y,9+wave[(tick/3) and 31]/70,PALE)
}

// The sky changes as the climb turns back across itself. The lowest
// horizon is a sea, the middle one inverted, the last a field of light.
private fun Astralia.firmament(r: RenderContext) {
    val level = here.row-Atlas.SURFACE
    val night = inBattle && fight.secondPhase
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
    val mid = 160+(world.cells[Empyrean.ENTRY].centerX+480-cameraX)/15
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
    for (i in 0..21) {
        val u = (i*139+cameraX/7+tick/9)%338-9
        val v = (i*71+i*i*5+cameraY/9)%167
        if (i%7 == 0) r.drawStar(u,v,3+wave[(turn+i) and 31]/150,IVORY)
        else r.fillRect(u,v,2,2,PALE)
    }
    // Distant floating islands and long reflections.
    for (i in 0..6) {
        val u = (i*61+8192-cameraX/4)%427-52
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

private fun Astralia.skyTile(r: RenderContext, b: Block) {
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
    for (i in 0 until w/32) {
        val u = x+i*32+16
        if (u !in -16..336) continue
        val d = if (b.oneWay) 14+i%2*7 else 16
        r.drawTriangle(u-14,y+6,u+14,y+6,u,y+d,AMETHYST)
        r.drawTriangle(u-9,y+6,u,y+6,u,y+d,if (b.oneWay) MINT else GOLD)
    }
}

internal fun Astralia.drawEmpyrean(r: RenderContext) {
    firmament(r)
    window.update(world,here,cameraX,cameraY)
    world.visit(cameraX-160,cameraY-120,cameraX+159,cameraY+119) { c ->
        if (!window.shows(c)) return@visit
        for (i in 0 until c.count) skyTile(r,c.blocks[i])
        if (c.crossing) drawCourse(r,c)
        if (c.portal) skyGate(r,c)
        if (c.exits and Way.N != 0) {
            val x = c.centerX-cameraX+160
            val y = cameraY+36-c.y
            for (i in 0..2) {
                val v = y-i*17
                r.drawTriangle(x-8,v,x+8,v,x,v-6,if ((tick/9)%3 == i) IVORY else LAPIS)
            }
        }
        if (c.room == 10) {
            val x = c.centerX-cameraX+160
            val y = cameraY+45-c.y
            r.nimbus(x,y,27,INDIGO_SKY)
            r.nimbus(x,y,25,GOLD)
            for (s in -1..1 step 2) r.drawTriangle(x-15,y,x,y+s*22,x+15,y,INDIGO_SKY)
            r.drawStar(x,y,15,IVORY)
        }
        if (c.lair == c.id) {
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

private fun Astralia.witnessFace(r: RenderContext) {
    val x = fight.x+160-cameraX
    val y = cameraY+120-fight.y
    val second = fight.secondPhase
    val light = if (fight.flash > 0) PINK else IVORY
    val edge = if (second) PINK else GOLD
    val pulse = fight.drift(tick,4)/32
    // Three pairs of articulated wings, folding back for the volley.
    for (s in -1..1 step 2) {
        for (i in 0..5) {
            val u = x+s*(76-i%2*19+wave[(tick/4+i*3) and 31]/20-fight.windup)
            val v = y-64+i*23+pulse
            val joint = x+s*(35+i%2*8)
            val bend = y-24+i*9
            r.drawTriangle(x,y,u,v,joint,bend+13,INDIGO_SKY)
            r.drawTriangle(x+s*12,y,u,v,joint,bend+7,if (i%2 == 0) light else edge)
            r.drawTriangle(joint,bend,joint,bend+6,u,v,if (second) AMETHYST else VIOLET)
        }
    }
    r.nimbus(x,y,38+pulse/2,edge)
    for (i in 0..5) {
        val t = tick+i*32
        val u = x+fight.drift(t,6)/6
        val v = y+fight.drift(t+48,6)/6
        r.crystal(u,v,i,true,4)
    }
    for (s in -1..1 step 2) {
        r.drawTriangle(x-31,y,x,y+s*40,x+31,y,INK)
        r.drawTriangle(x-28,y,x,y+s*35,x+28,y,edge)
        r.drawTriangle(x-27,y,x,y+s*26,x+27,y,INDIGO_SKY)
        r.drawTriangle(x-25,y,x,y+s*(13+fight.windup/6),x+25,y,light)
        r.drawTriangle(x-10,y,x,y+s*13,x+10,y,if (second) PINK else LAPIS)
        r.drawTriangle(x-4,y,x,y+s*10,x+4,y,INK)
    }
    r.fillRect(x-3,y-6,4,4,PALE)
    if (fight.phaseTicks > 0) r.nimbus(x,y,49+fight.phaseTicks%42,PALE)
    if (fight.windup > 0) {
        for (i in 0..31 step 4) {
            val radius = 64-fight.windup
            r.fillRect(x+wave[i]*radius/256-2,y+wave[(i+8) and 31]*radius/256-2,4,4,PINK)
        }
    }
}
