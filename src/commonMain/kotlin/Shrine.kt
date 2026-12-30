package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar

// Story beats share a clock and a two-line layout. Action prompts and
// warnings stay on the HUD and never have to wait for a line to finish.
internal fun RenderContext.verse(first: String, second: String, y: Int,
    age: Int = 0, delay: Int = 0, gap: Int = 16, accent: Int = MINT) {
    if (age < 0) return
    center(first,y,PALE)
    if (age >= delay) center(second,y+gap,accent)
}

private const val GLASS = 0xff874f64.toInt()
private const val ROSE = 0xffa0abff.toInt()
private const val DAWN = 0xffadf4ff.toInt()

// Two layers of translucent-looking facets share a hub. The tips of the
// inner flower turn between the outer petals as the pilgrim breathes.
private fun RenderContext.lotus(x: Int, y: Int, t: Int, size: Int) {
    for (layer in 0..1) {
        val radius = if (layer == 0) size else size*2/3
        for (i in 0..31 step 4) {
            val a = (i+if (layer == 0) t/9 else 2-t/7) and 31
            val dx = wave[a]*radius/256
            val dy = wave[(a+8) and 31]*radius/256
            val u = x+dx*5/9
            val v = y+dy*5/9
            val hue = if (layer == 0) GLASS else if (i%8 == 0) PINK else VIOLET
            drawTriangle(x,y,u+dy/5,v-dx/5,x+dx,y+dy,hue)
            drawTriangle(x,y,u-dy/5,v+dx/5,x+dx,y+dy,if (layer == 0) ROSE else DAWN)
            drawLine(x+dx,y+dy,u+dy/5,v-dx/5,GOLD)
            fillRect(x+dx-1,y+dy-1,3,3,PALE)
        }
    }
    nimbus(x,y,size/3,MINT)
    drawStar(x,y,size/4,DAWN)
}

internal fun Astra.cloister(r: RenderContext) {
    r.verticalGradient(0xff401631.toInt(),0xff9264df.toInt())
    val x = 160+(world.cells[Empyrean.cell(Empyrean.FOYER)].centerX-cameraX)/14
    r.lotus(x,100,tick,85+wave[(tick/6) and 31]/22)
    // Long pointed windows pass in front of the rose as the camera moves.
    for (i in 0..4) {
        val u = i*96-80+(9600-cameraX/2)%96
        for (s in -1..1 step 2) {
            r.drawTriangle(u,24,u+s*48,24,u,112,INK)
            r.drawLine(u,112,u+s*48,24,GOLD)
            r.drawLine(u,124,u+s*48,36,VIOLET)
        }
        r.fillRect(u-6,96,13,133,INK)
        r.fillRect(u-3,102,3,123,GLASS)
        r.drawStar(u,106,8,DAWN)
        r.fillRect(u-12,200,25,13,INK)
    }
    for (i in 0..23) {
        val u = (i*109+cameraX/5)%320
        val v = 211-(i*53+tick/2)%180
        r.fillRect(u,v,2,3,if (i%3 == 0) MINT else DAWN)
    }
}

private fun RenderContext.throne(x: Int, y: Int) {
    for (s in -1..1 step 2) {
        val u = x+s*23
        drawTriangle(x,y-13,u,y-90,x,y-65,INK)
        drawTriangle(x,y-16,u,y-79,x,y-54,GLASS)
        drawLine(u,y-90,u,y-12,GOLD)
        drawStar(u,y-90,5,DAWN)
        for (i in 0..2) {
            val h = y-22-i*11
            drawTriangle(u,h,u+s*(17-i*3),h-22,u,h-11,if (i == 1) ROSE else GOLD)
        }
    }
    for (i in 0..2) {
        val w = 50-i*12
        fillRect(x-w,y-6-i*6,w*2,6,INK)
        fillRect(x-w,y-6-i*6,w*2,2,GOLD)
    }
}

internal fun Astra.sanctuary(r: RenderContext, c: Chunk) {
    val x = c.centerX+160-cameraX
    val y = cameraY+104-c.y
    if (c.throne) r.throne(x,y)
    if (c.room == Empyrean.SHRINE) {
        for (i in 0..6) {
            val w = 116-i*11
            r.fillRect(x-w,y-12+i*2,w*2,2,if (i%2 == 0) GLASS else MINT)
            r.fillRect(x+wave[(tick/4+i*4) and 31]/4-14,y-12+i*2,28,1,PALE)
        }
    }
    if (c.door < 0) return
    for (s in -1..1 step 2) {
        val u = x+s*31
        r.drawTriangle(x,y-110,u,y-68,x,y-68,INK)
        r.drawLine(x,y-110,u,y-68,GOLD)
        r.fillRect(u-3,y-68,7,68,GOLD)
        r.fillRect(u-1,y-68,3,68,GLASS)
    }
    r.fillRect(x-28,y-68,56,68,INK)
    r.nimbus(x,y-61,20,DAWN)
    r.drawStar(x,y-61,10+wave[(tick/4) and 31]/64,GOLD)
    for (i in 0..2) r.drawTriangle(x-7,y-12-i*8,x,y-18-i*8,x+7,y-12-i*8,
        if ((tick/10)%3 == i) PALE else MINT)
}

internal fun Astra.meditate(r: RenderContext) {
    val t = skyTime
    val breath = wave[(t/4) and 31]
    val glow = minOf(t,Empyrean.MEDITATION-t).coerceIn(0,40)
    r.clear(INK)
    r.verticalGradient(0xff401631.toInt(),0xff9264df.toInt())
    r.lotus(160,109,t,60+glow+breath/24)
    // Expand the points of the visor into a sky, then gather them back.
    for (i in 0..55) {
        val a = (i*13+t/8) and 31
        val d = (i*89+t*2)%222
        val x = 160+wave[a]*d/236
        val y = 116+wave[(a+8) and 31]*d/328
        if (x in 0..319 && y in 0..190) {
            val length = 1+(t-80).coerceIn(0,60)/12
            r.drawLine(x,y,x+wave[a]*length/256,y+wave[(a+8) and 31]*length/256,
                if (i%3 == 0) GOLD else PALE)
        }
    }
    // Six lights spread out from the helmet, then settle into the dawn.
    for (i in 0..5) {
        val a = t/3+i*32/6
        val radius = (t-45).coerceIn(0,119)
        val x = 160+wave[a and 31]*radius/256
        val y = 120+wave[(a+8) and 31]*radius/384
        r.drawStar(x,y,6,Atlas.colors[i])
        r.fillRect(x-1,y-1,3,3,PALE)
    }
    // The same roof and lit window as the walk home appear inside the halo.
    val reveal = t-Empyrean.MEDITATION_HOME+17
    if (reveal > 0) {
        val h = reveal.coerceAtMost(44)
        r.drawTriangle(160-h,98,160,98-h*3/4,160+h,98,INK)
        r.fillRect(160-h*2/3,98,h*4/3,h/2,INK)
        r.fillRect(160-h/5,98-h/4,h*2/5,h/2,DAWN)
        r.fillRect(159,98-h/4,2,h/2,INK)
        r.fillRect(160-h/5,98,h*2/5,2,INK)
        if (h == 44) {
            r.fillRect(178,65,7,28,INK)
            for (i in 0..11) {
                val v = (i*4+t/4)%48
                r.fillRect(180+wave[(v/2+t/6) and 31]/48,64-v,4,2,DAWN)
            }
        }
    }
    r.throne(160,190)
    // A seated, cross-legged silhouette. The visor opens into a field of stars.
    val y = 145+breath/128
    r.fillRect(149,y,23,168-y,INK)
    for (s in -1..1 step 2) {
        r.drawTriangle(160,169,160+s*24,160,160+s*16,172,INK)
        r.drawLine(160+s*9,y+3,160+s*19,160,PALE)
        r.drawLine(160+s*19,160,160+s*5,166,MINT)
        r.drawTriangle(160,y+6,160+s*10,y+2,160,162,ROSE)
    }
    r.fillRect(149,y-17,22,20,INK)
    r.fillRect(152,y-20,16,26,INK)
    r.fillRect(151,y-13,18,9,GLASS)
    r.fillRect(151,y-14,18,2,MINT)
    for (i in 0..4) r.fillRect(153+i*3,y-12+(i*7+t/9)%7,2,2,PALE)
    r.fillRect(0,191,320,49,INK)
    if (t < Empyrean.MEDITATION_HOME-10) {
        r.verse("I STOP ASKING.", "THE WHOLE SKY BREATHES WITH ME.",
            202,t-Empyrean.MEDITATION_INTRO,Empyrean.MEDITATION_LINE)
    } else {
        r.verse("THAT LIGHT IS MY KITCHEN WINDOW.", "I WAS IN HEAVEN ALL ALONG.",
            202,t-Empyrean.MEDITATION_HOME,Empyrean.MEDITATION_LINE)
    }
    if (glow < 24) {
        val w = 160-glow*7
        r.fillRect(0,0,w,240,INK)
        r.fillRect(320-w,0,w,240,INK)
    }
}
