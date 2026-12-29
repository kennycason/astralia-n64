package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import com.kengine.render.textWidth
import kotlin.math.abs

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
            r.drawStar(u,v,if (body.bank < 45 && tick and 4 == 0) 2 else 5,color)
            r.fillRect(u-1,v-1,3,3,PALE)
        } else {
            r.fillRect(u-body.face*6,v,13,2,color)
        }
    }
    if (aim.locked || burstAim.x == 0 && burstAim.y == 0) return
    val a = burstAim.x
    val b = -burstAim.y
    val u = x+a*33/256
    val v = y+b*33/256
    r.drawTriangle(u-a/90-b/24,v-b/90+a/24,u-a/90+b/24,v-b/90-a/24,u+a/15,v+b/15,INK)
    r.drawTriangle(u-b/36,v+a/36,u+b/36,v-a/36,u+a/21,v+b/21,color)
    r.fillRect(u-1,v-1,3,3,PALE)
}

internal fun Astralia.pickupBanner(r: RenderContext) {
    // Anchor to the bottom hint strip even while climbing or falling.
    val top = 195
    val x = 160
    val half = maxOf(116,textWidth(pickupHint)/2+10)
    r.fillRect(x-half,top,2*half,38,INK)
    r.fillRect(x-half,top,2*half,1,MINT)
    r.fillRect(x-half,top+37,2*half,1,RULE)
    r.center(pickupLabel,top+2,MINT)
    r.center(pickupTitle,top+11,PALE,2)
    r.center(pickupHint,top+28,GOLD)
    val lift = wave[(tick/3) and 31]/55
    for (s in -1..1 step 2) for (j in 0..2) {
        val u = x+s*85
        val v = top+15+j*4
        r.drawTriangle(u,v,u+s*(25-j*5),v-9+lift,u,v+3,if (j == 0) PALE else MINT)
    }
}
