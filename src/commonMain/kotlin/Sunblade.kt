package game.astralia

import com.kengine.render.RenderContext

private const val HALF_FLIGHT = 48
internal const val BLADE_FLIGHT = 2*HALF_FLIGHT

// The same arc is dotted on the ground before the throw. Slow near
// the marked point and loop back on the opposite side of the chord.
internal fun bladeX(x: Int, mark: Int, t: Int) = x+(mark-x)*t*(BLADE_FLIGHT-t)/(HALF_FLIGHT*HALF_FLIGHT)
internal fun bladeY(y: Int, markY: Int, t: Int): Int {
    val bend = (HALF_FLIGHT-t)*t*(BLADE_FLIGHT-t)/2400
    return bladeX(y,markY,t) + if (markY < y) bend else -bend
}

internal fun RenderContext.glaive(x: Int, y: Int, t: Int, tint: Int) {
    for (i in 0..31 step 8) {
        val a = (i+t) and 31
        val u = wave[a]
        val v = wave[(a+8) and 31]
        drawTriangle(x-v/55,y+u/55,x+u/24,y+v/24,x+u/70+v/55,y+v/70-u/55,tint)
    }
    fillRect(x-3,y-3,7,7,INK)
    fillRect(x-2,y-2,5,5,PALE)
}

internal fun Astralia.drawSunblade(r: RenderContext, c: Chunk, x: Int, y: Int, active: Boolean) {
    val warning = if (active) fight.warning else 0
    val tint = if (warning in 1..12) PINK else GOLD
    val color = Atlas.colors[c.zone]
    if (warning > 0) {
        for (t in 6..90 step 6) {
            val u = bladeX(fight.x,fight.mark,t)+160-cameraX
            val v = cameraY+120-bladeY(fight.y,fight.markY,t)
            r.fillRect(u-1,v-1,3,3,if (t <= 48) tint else VIOLET)
        }
        val u = fight.mark+160-cameraX
        val v = cameraY+120-fight.markY
        for (d in -1..1 step 2) r.drawTriangle(u+d*14,v-5,u+d*14,v+5,u+d*6,v,tint)
    }
    // A split kabuto above a single eye. The empty hilt closes on recall.
    for (d in -1..1 step 2) {
        val spread = 19+wave[(tick/3) and 31]/65
        r.drawTriangle(x+4*d,y-7,x+spread*d,y-23,x+13*d,y-3,GOLD)
        r.drawTriangle(x,y-16,x+17*d,y+6,x,y+17,INK)
        r.drawTriangle(x,y-13,x+15*d,y-1,x,y-4,color)
        r.drawTriangle(x,y-12,x+4*d,y-5,x,y-6,PALE)
        r.drawTriangle(x+5*d,y+6,x+spread*d,y+1,x+11*d,y+19,INK)
        r.drawTriangle(x+7*d,y+6,x+(spread-2)*d,y+3,x+11*d,y+14,color)
        r.fillRect(x+11*d-2,y+6,5,2,GOLD)
        r.drawTriangle(x,y+11,x+7*d,y+6,x,y+15,VIOLET)
    }
    r.fillRect(x-8,y-2,17,4,if (active && fight.flash > 0) PALE else tint)
    if (!active || fight.petals[0].life == 0) r.glaive(x,y+16,tick/(if (warning > 0) 1 else 4),tint)
}
