package game.astralia

import com.kengine.render.RenderContext

// Small two-tone emblems drawn in screen space. No extra world mesh slots.
internal fun RenderContext.itemIcon(item: Item, x: Int, y: Int, tint: Int) {
    drawTriangle(x-33,y,x,y-27,x+33,y,PANEL)
    drawTriangle(x-33,y,x,y+27,x+33,y,PANEL)
    star(x-44,y,3,tint)
    star(x+44,y,3,tint)
    when (item) {
        Item.RIPPLE -> for (i in 0..2) for (s in -1..1 step 2) {
            val u = x+20-16*i
            drawTriangle(u,y,u-8,y,u-14,y+s*18,if (i%2 == 0) PINK else MINT)
            fillRect(u-4,y-1,4,3,PALE)
        }
        Item.SEEKER, Item.SALVO, Item.SWARM, Item.BARRAGE -> {
            for (d in -1..1 step 2) {
                drawTriangle(x-19,y+d*4,x+3,y+d*7,x+22,y,if (d == 1) tint else PALE)
                drawTriangle(x-20,y+d*13,x-16,y,x-2,y,PINK)
            }
            star(x-23,y,9,GOLD)
        }
        Item.PULSE -> {
            for (i in 0..2) fillRect(x-21+i*4,y-5+i*5,19,2,tint)
            star(x+8,y,11,PALE)
            fillRect(x+6,y-2,5,5,tint)
        }
        Item.ECHO -> {
            fillRect(x+17,y-15,3,31,PALE)
            for (i in 0..8) {
                fillRect(x+11-i*3,y-i*2,4,3,tint)
                fillRect(x+11-i*3,y+i*2,4,3,tint)
            }
            star(x+14,y,5,PALE)
        }
        Item.PRISM -> {
            drawTriangle(x,y-18,x-16,y+11,x+16,y+11,tint)
            drawTriangle(x,y-12,x-11,y+8,x+11,y+8,PANEL)
            fillRect(x-23,y,21,2,PALE)
            for (i in -1..1) drawTriangle(x,y,x+21,y+i*10-2,x+21,y+i*10+2,
                if (i < 0) PINK else if (i == 0) GOLD else MINT)
        }
        Item.ORBIT -> for (i in -1..1) {
            drawTriangle(x-19,y,x+11,y+i*12-1,x+11,y+i*12+2,tint)
            star(x+12,y+i*12,5,PALE)
        }
        Item.BOOSTER -> for (i in -1..1) {
            val a = x+i*13
            val color = if (i == 1) PALE else tint
            drawTriangle(a-7,y-13,a+6,y,a-7,y+13,color)
            drawTriangle(a-7,y-13,a-1,y,a-7,y+13,PANEL)
        }
        Item.SLIDE -> {
            fillRect(x-3,y-14,22,10,tint)
            fillRect(x-22,y+12,44,2,tint)
            fillRect(x-18,y+3,26,3,PALE)
            drawTriangle(x+5,y-2,x+16,y+4,x+5,y+10,PALE)
        }
        Item.HIGH_JUMP -> {
            for (i in 0..2) for (d in -1..1 step 2) {
                val top = y-20+i*10
                drawTriangle(x,top,x+17*d,top+12,x,top+7,if (i == 0) GOLD else tint)
            }
            for (d in -1..1 step 2) fillRect(x+6*d-1,y+10,2,7,PALE)
        }
        Item.JETS, Item.PINION, Item.PLUME -> {
            for (s in -1..1 step 2) for (i in 0..2) {
                drawTriangle(x+4*s,y+i*5,x+(23-4*i)*s,y-15+i*9,x+4*s,y+i*5+4,tint)
            }
            if (item == Item.JETS) drawTriangle(x-3,y+7,x+3,y+7,x,y+18,GOLD)
            star(x,y,if (item == Item.PLUME) 13 else 7,PALE)
        }
        Item.BREAKER -> {
            fillRect(x-12,y-15,24,30,GOLD)
            for (i in -3..3) fillRect(x-i%2*4-2,y+i*4-3,6,7,INK)
            star(x-13,y,7,PALE)
        }
        Item.COIL -> {
            for (i in 0..3) {
                val v = y-14+i*8
                fillRect(x-10,v,20,3,tint)
                fillRect(x+(if (i%2 == 0) 9 else -11),v,3,9,PALE)
            }
        }
        Item.KINETIC -> {
            drawTriangle(x+9,y-19,x-14,y+3,x+1,y+3,PALE)
            drawTriangle(x-9,y+19,x+14,y-3,x-1,y-3,tint)
        }
        Item.RAPID -> {
            for (s in -1..1 step 2) {
                drawTriangle(x,y,x+20*s,y-14,x+14*s,y+2,tint)
                drawTriangle(x,y,x+17*s,y+6,x+9*s,y+11,PALE)
            }
            star(x,y+5,9,GOLD)
        }
        Item.WARD -> {
            fillRect(x-13,y-13,27,17,tint)
            drawTriangle(x-13,y+4,x+14,y+4,x,y+18,tint)
            fillRect(x-10,y-10,21,13,INK)
            drawTriangle(x-10,y+3,x+11,y+3,x,y+13,INK)
            star(x,y,7,GOLD)
        }
        Item.HALO -> {
            for (i in 0..31) fillRect(x+wave[i]/14-2,y+wave[(i+8) and 31]/27-1,4,3,tint)
            star(x+10,y-8,7,PALE)
            star(x-14,y+6,4,GOLD)
        }
        Item.LANCE -> {
            drawTriangle(x-17,y+14,x+5,y-12,x+11,y-6,tint)
            drawTriangle(x+17,y-18,x+12,y-4,x+3,y-13,PALE)
            for (i in -3..3) fillRect(x-7+i*2,y+6+i*2,3,3,GOLD)
        }
        Item.BLOOM -> {
            for (i in 0 until 32 step 4) {
                val u = x+wave[i]/14
                val v = y+wave[(i+8) and 31]/14
                drawTriangle(x,y,u-(v-y)/4,v+(u-x)/4,u+(v-y)/4,v-(u-x)/4,tint)
            }
            star(x,y,6,GOLD)
        }
        Item.FROST -> {
            for (i in -6..6) {
                fillRect(x+2*i,y+2*i,3,3,MINT)
                fillRect(x+2*i,y-2*i,3,3,MINT)
            }
            star(x+1,y+1,17,PALE)
        }
    }
}
