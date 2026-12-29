package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar

internal const val ARRIVAL = 54
internal const val REVEAL = 14

// The portcullis hits the floor, shards spiral into a dark iris, then
// the iris tears open over the guardian's first full-size pose.
internal fun Astralia.drawArrival(r: RenderContext) {
    val t = ARRIVAL-arrivalTicks-8
    if (t < 0) return
    val x = fight.x-cameraX+160
    val y = cameraY+120-fight.y
    val color = Atlas.colors[target.zone]
    val burst = REVEAL-arrivalTicks
    val radius = if (burst < 0) 20+burst*burst/12 else 17+burst*7
    val reach = if (burst < 0) 14+t/2 else arrivalTicks*3
    for (j in 0 until 12) {
        val a = (j*32/12+target.zone*3+t/2) and 31
        val u = wave[a]
        val v = wave[(a+8) and 31]
        val d = radius+if (j%2 == 0) 9 else 0
        val tip = if (burst < 0) reach else -reach
        val curl = if (burst < 0) 15 else 0
        val sx = x+u*d/256
        val sy = y+v*d/256
        r.drawTriangle(sx-v/74,sy+u/74,sx+v/74,sy-u/74,
            sx+(u*tip+v*curl)/256,sy+(v*tip-u*curl)/256,if (j%3 == 0) PALE else color)
    }
    if (burst < 0) {
        val w = 6+t
        val h = 3+t/2
        for (d in -1..1 step 2) {
            r.drawTriangle(x-w-6,y,x,y+d*(h+6),x+w+6,y,color)
            r.drawTriangle(x-w,y,x,y+d*h,x+w,y,INK)
            r.drawTriangle(x-4,y,x,y+d*h,x+4,y,PALE)
        }
    } else if (burst < 9) {
        val w = (9-burst)*13
        val h = (9-burst)*7
        for (d in -1..1 step 2) {
            r.drawTriangle(x-w,y,x,y+d*h,x+w,y,color)
            r.drawTriangle(x-w,y,x,y+d*h/2,x+w,y,PALE)
        }
        r.drawStar(x,y,h,PALE)
    }
}

// Keep a few independent bursts for a volley that finishes several enemies.
internal class Shards {
    var remaining = 0
    private var x = 0
    private var y = 0
    private var color = 0

    fun start(u: Int, v: Int, zone: Int) {
        x = u
        y = v
        color = Atlas.colors[zone]
        remaining = 26
    }

    fun draw(r: RenderContext, cx: Int, cy: Int) {
        val u = x+160-cx
        val v = cy+120-y
        if (u !in -50..370 || v !in -50..290) return
        val t = 26-remaining
        if (t < 10) {
            val d = 15-t
            for (s in -1..1 step 2) r.drawTriangle(u-d,v,u,v+s*d,u+d,v,color)
            r.drawStar(u,v,22-2*t,PALE)
        }
        for (i in 0..7) {
            val a = (i*4+x) and 31
            val dx = wave[a]
            val dy = wave[(a+8) and 31]
            val distance = 6+t*(3+i%2)/2
            val sx = u+dx*distance/256
            val sy = v+dy*distance/256+t*t/22-t
            r.drawTriangle(sx-dy/100,sy+dx/100,sx+dy/100,sy-dx/100,
                sx-dx*remaining/480,sy-dy*remaining/480,if (t < 7) PALE else color)
        }
    }
}
