package game.astralia

import com.kengine.render.RenderContext

internal fun Astralia.drawAltar(r: RenderContext, c: Chunk) {
    val x = c.centerX-cameraX+160
    val floor = cameraY+104-c.y
    if (x !in -40..360) return
    val y = floor-27+wave[(tick/4) and 31]/80
    val tint = Atlas.colors[c.zone]
    r.fillRect(x-24,floor-4,48,5,INK)
    for (d in -1..1 step 2) {
        r.drawTriangle(x+d*24,floor-3,x+d*18,y-9,x+d*14,floor-2,tint)
        r.drawTriangle(x-13,y,x,y+d*18,x+13,y,GOLD)
        r.drawTriangle(x-10,y,x,y+d*8,x+10,y,INK)
    }
    r.fillRect(x-2,y-5,5,10,PALE)
    for (i in 0..5) {
        val a = (tick/3+i*32/6) and 31
        r.fillRect(x+wave[a]/10-1,y+wave[(a+8) and 31]/11-1,3,3,tint)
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
            r.star(u,v,22-2*t,PALE)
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
