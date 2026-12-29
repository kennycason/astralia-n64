package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

internal const val RETURN_SHOT = 256

// The regular patrol belongs to the current screen. A wounded enemy also
// gets a single aimed response that crosses open seams even after the
// active patrol changes.
internal class Counterfire {
    private class Alert {
        var source: Chunk? = null
        val shot = Bolt()
        var age = 0
        var aimX = 0
        var aimY = 0

        fun reset(c: Chunk?) {
            source = c
            shot.life = 0
            age = 0
        }
    }

    // Four cells can intersect the camera. Repeated hits never postpone
    // the shot or stack extra attacks on a single enemy.
    private val alerts = Array(4) { Alert() }
    fun clear() {
        for (a in alerts) a.reset(null)
    }
    fun forget(c: Chunk) {
        for (a in alerts) if (a.source === c) a.reset(null)
    }
    fun alert(c: Chunk) {
        var slot = alerts[0]
        for (a in alerts) {
            if (a.source === c) return
            if (a.source == null || slot.source != null && a.age > slot.age) slot = a
        }
        slot.reset(c)
    }

    fun update(g: Astralia) {
        for (a in alerts) {
            val c = a.source ?: continue
            val x = g.enemyX(c)
            val y = g.enemyY(c)
            if (!c.enemy || abs(x-g.body.x) > 348 || abs(y-g.body.y) > 316) {
                a.reset(null)
                continue
            }
            if (a.age < 16) {
                a.aimX = g.body.x
                a.aimY = g.body.y+g.body.height/2
            }
            if (a.age == 34) {
                val dx = a.aimX-x
                val dy = a.aimY-y
                val dist = maxOf(abs(dx),abs(dy),1)
                val speed = 86+5*g.fight.pressureFor(c,g.owned)
                a.shot.fire(x,y,speed*dx/dist,speed*dy/dist,RETURN_SHOT,flight=110)
            }
            if (a.shot.life > 0 && (g.owned and Relic.FROST == 0 || g.tick%4 != 0)) {
                a.shot.advance(g)
                if (g.deathTicks > 0) return
            }
            // Let the species' own pattern take over once the player closes in.
            if (++a.age >= 156) {
                if (c === g.target && abs(x-g.body.x) < 100) a.reset(null)
                else a.age = 0
            }
        }
    }

    fun draw(g: Astralia, r: RenderContext) {
        for (a in alerts) {
            val c = a.source ?: continue
            if (a.age in 1..34) {
                val x = g.enemyX(c)+160-g.cameraX
                val y = g.cameraY+120-g.enemyY(c)
                val u = a.aimX+160-g.cameraX
                val v = g.cameraY+120-a.aimY
                val tint = if (a.age < 17) GOLD else PINK
                // The sightline stops tracking halfway through the tell.
                for (i in 1..7) {
                    val sx = x+(u-x)*i/8
                    val sy = y+(v-y)*i/8
                    if (sx in 0..319 && sy in 0..239) r.fillRect(sx-1,sy-1,2,2,tint)
                }
                val flag = y-if (c.medium == null) 23 else 50
                r.fillRect(x-4,flag-9,9,16,INK)
                r.fillRect(x-1,flag-7,3,7,tint)
                r.fillRect(x-1,flag+2,3,3,tint)
            }
            val b = a.shot
            if (b.life == 0) continue
            val x = 160+b.x-g.cameraX
            val y = g.cameraY+120-b.y
            if (x !in -12..332 || y !in -12..252) continue
            r.drawTriangle(x-b.dy/14,y-b.dx/14,x+b.dy/14,y+b.dx/14,x-b.dx/5,y+b.dy/5,PINK)
            r.fillRect(x-5,y-5,11,11,INK)
            r.fillRect(x-4,y-4,9,9,PINK)
            r.fillRect(x-2,y-2,5,5,PALE)
        }
    }
}
