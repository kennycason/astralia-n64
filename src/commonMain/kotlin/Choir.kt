package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

internal const val SERAPH = 0
internal const val WHEEL = 1
internal const val CANTOR = 2
internal val Chunk.choir get() = if (archangel) room-Tower.GUARD else (room+variant)%3

// Only the central jewel is solid. Wings fold and the eyes turn gold
// before firing. An idle sentinel keeps its patrol pose across a seam.
internal fun Astra.angel(r: RenderContext, c: Chunk) {
    val x = enemyX(c)+160-cameraX
    val y = cameraY+120-enemyY(c)
    if (x !in -50..370 || y !in -48..288) return
    val active = c === target
    val warning = active && fight.warning > 0
    val rim = if (warning) PINK else GOLD
    val white = if (active && fight.flash > 0) PINK else PALE
    if (c.archangel) {
        for (side in -1..1 step 2) for (i in 0..3) {
            val u = x+side*(39+i*6)
            val v = y-55+i*26+wave[(tick/5+i*2) and 31]/24
            r.drawTriangle(x,y,u,v,u-side*25,v+9,if (i%2 == 0) GOLD else PINK)
            r.drawLine(x,y,u,v,PALE)
        }
        r.drawStar(x,y-48,9,GOLD)
    }
    when (c.choir) {
        SERAPH -> {
            for (s in -1..1 step 2) for (i in 0..2) {
                val u = x+s*(45-i*6)
                val v = y-31+i*22+if (warning) -12 else wave[(tick/3+i*3) and 31]/28
                r.drawTriangle(x,y,u,v,u-s*13,v+17,INK)
                r.drawTriangle(x,y,u-s*4,v+3,u-s*15,v+12,white)
                r.drawLine(x+s*8,y,u-s*7,v+9,rim)
            }
            r.fillRect(x-12,y-24,25,2,rim)
            r.drawStar(x,y-24,5,white)
        }
        WHEEL -> {
            r.nimbus(x,y,24,rim)
            for (i in 0..31 step 8) {
                val a = (tick/3+i) and 31
                val u = x+wave[a]*3/32
                val v = y+wave[(a+8) and 31]*3/32
                r.drawTriangle(x,y,u-4,v-4,u+4,v+4,VIOLET)
                r.fillRect(u-4,v-3,9,7,INK)
                r.fillRect(u-3,v-1,7,3,white)
                r.fillRect(u-1,v-2,3,5,rim)
            }
        }
        CANTOR -> {
            for (s in -1..1 step 2) {
                val u = x+s*(if (warning) 32 else 22)
                r.drawTriangle(x,y-20,u,y+19,x,y+33,INK)
                r.drawTriangle(x,y-18,u-s*3,y+17,x,y+25,MINT)
                r.drawTriangle(x,y,u,y-26,x+s*10,y+6,white)
                r.drawLine(u,y-25,u,y+14,rim)
                r.drawStar(u,y+14+wave[(tick/4) and 31]/40,5,rim)
            }
        }
    }
    for (s in -1..1 step 2) {
        r.drawTriangle(x-14,y,x,y+s*16,x+14,y,INK)
        r.drawTriangle(x-11,y,x,y+s*12,x+11,y,rim)
        r.drawTriangle(x-10,y,x,y+s*6,x+10,y,white)
    }
    r.fillRect(x-3,y-6,7,13,INK)
    r.fillRect(x-1,y-3,3,6,if (warning) PINK else MINT)
    if (warning) r.drawStar(x,y,11-fight.warning/3,PALE)
    if (c.wounds > 0) {
        val life = fight.enemyLife(c,owned)
        r.fillRect(x-16,y-37,32,4,INK)
        r.fillRect(x-15,y-36,30*(life-c.wounds)/life,2,PINK)
    }
}

// The low arcades drift through shafts of light. Above them the same
// vaults hang upside down over a gold tide with a double helix of stars.
internal fun Astra.choirSky(r: RenderContext) {
    val sun = 160+(world.cells[Tower.FOOT].centerX-cameraX)/20
    val y = 126
    r.verticalGradient(0xffcc7861.toInt(),
        0xffedcaee.toInt())
    for (i in 0..31 step 2) {
        val a = (i+tick/9) and 31
        val b = (a+1) and 31
        r.drawTriangle(sun,y,sun+wave[a]/2,y+wave[(a+8) and 31]/2,
            sun+wave[b]/2,y+wave[(b+8) and 31]/2,0xfff2bba1.toInt())
    }
    r.nimbus(sun,y,49,PALE)
    for (s in -1..1 step 2) for (i in 0..5) {
        val u = sun+s*(79-i*9)
        val v = y-42+i*16+wave[(tick/6+i*3) and 31]/30
        r.drawTriangle(sun,y,u,v,u-s*16,v+19,if (i%2 == 0) 0xffe1e7fe.toInt() else 0xff88d6ee.toInt())
    }
    r.drawStar(sun,y,32,PALE)
    for (i in 0..5) {
        val u = i*81-84+(8100-cameraX/4)%81
        val h = 37+abs(u-160)/3
        val v = 240-h
        val end = 240
        r.drawTriangle(u-33,end,u,v,u+33,end,0xff925879.toInt())
        r.drawLine(u,v,u,end,GOLD)
        r.drawStar(u,v,5,PALE)
    }
    for (i in 0..15) {
        val a = (2*i+tick/5) and 31
        val v = wave[a]/10
        val u = i*21-2
        r.fillRect(u,153+v,4,4,PALE)
        r.fillRect(u,153-v,3,3,GOLD)
        if (i%4 == 0) r.drawLine(u,153+v,u,153-v,VIOLET)
    }
}
