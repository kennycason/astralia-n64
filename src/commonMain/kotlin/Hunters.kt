package game.astralia

import com.kengine.render.RenderContext

// Articulated silhouettes on the gameplay plane. Keep the common eye at
// the actual damage center even as fins, legs and wings move around it.
internal fun RenderContext.drawHunter(z: Int, x: Int, y: Int, t: Int, hit: Boolean) {
    val hue = Atlas.colors[z]
    val glint = if (hit) PALE else GOLD
    val phase = (t/3) and 31
    val bob = wave[phase]/47
    when (z) {
        0 -> for (i in 0..1) {
            val s = i*2-1
            val tip = y+wave[(t/2) and 31]/16-4
            drawTriangle(x,y-4,x+s*26,tip,x+s*13,y+9,INK)
            drawTriangle(x,y-4,x+s*24,tip,x+s*13,y+4,hue)
            drawTriangle(x+s*9,y+3,x+s*18,y+15-bob,x,y+5,PINK)
            drawTriangle(x,y-3,x+s*6,y-14,x+s*6,y-3,glint)
        }
        1 -> {
            // Coiled nautilus shell with a trailing skirt of tendrils.
            for (i in -2..2) {
                val u = x+i*5
                val v = y+18+(i+2)%3*3
                drawTriangle(u-4,y+4,u+4,y+4,u+wave[(phase+i*4) and 31]/30,v,hue)
            }
            for (i in 0..7) {
                val a = (i*4+phase) and 31
                val b = (a+5) and 31
                drawTriangle(x,y,x+wave[a]/14,y+wave[(a+8) and 31]/14,
                    x+wave[b]/17,y+wave[(b+8) and 31]/17,if (i%2 == 0) hue else INK)
            }
        }
        2 -> for (i in 0..1) {
            val s = i*2-1
            val knee = x+s*(19+bob)
            drawTriangle(x+s*4,y+4,knee,y-4,x+s*14,y+15,INK)
            drawTriangle(x+s*5,y+4,knee,y-5,x+s*12,y+10,hue)
            drawTriangle(x,y+8,x+s*14,y-4,x+s*6,y-17-bob,hue)
            drawTriangle(x,y,x+s*10,y-7,x+s*2,y-12,glint)
            fillRect(x+s*14-4,y+12,9,3,glint)
        }
        3 -> {
            fillRect(x-1,y-39,2,38,0xff95426a.toInt())
            for (i in 0..7) {
                val s = if (i < 4) -1 else 1
                val k = i%4
                val u = x+s*(13+k*3)
                val v = y-19+k*9+wave[(phase+i*6) and 31]/53
                drawTriangle(x,y-6,x,y+5,u,v,if (k%2 == 1) hue else PINK)
                drawTriangle(u-s*4,v,u+s*2,v,u+s*4,v+15,hue)
            }
            drawTriangle(x-10,y-2,x+10,y-2,x,y+18,PINK)
        }
        4 -> {
            for (i in 0..5) {
                val a = (phase+i*32/6) and 31
                val u = x+wave[a]/15
                val v = y+wave[(a+8) and 31]/15
                drawTriangle(x-6,y-6,x+6,y+6,u,v,hue)
                fillRect(u-4,v-4,9,9,INK)
                fillRect(u-3,v-3,7,7,hue)
                fillRect(u-1,v-2,3,3,PALE)
            }
            drawTriangle(x-14,y+8,x,y-19,x+14,y+8,hue)
        }
        else -> for (i in 0..1) {
            val s = i*2-1
            val u = x+s*(13+bob)
            drawTriangle(x,y+2,u,y-21,u,y+20,hue)
            drawTriangle(u,y-21,u+s*7,y-4,u,y+20,PALE)
            drawTriangle(x,y+3,u,y-11,u,y+9,INK)
            drawTriangle(x,y+4,x+s*6,y+3,x,y+21,hue)
        }
    }
    drawTriangle(x-11,y,x,y-10,x+11,y,INK)
    drawTriangle(x-11,y,x,y+10,x+11,y,INK)
    fillRect(x-6,y-3,13,7,glint)
    fillRect(x-2,y-4,5,9,INK)
    fillRect(x-2,y-3,2,2,PALE)
}
