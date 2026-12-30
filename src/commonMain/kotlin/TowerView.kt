package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

private const val MARBLE = 0xffe6f4ff.toInt()
private const val SHADE = 0xffb88d94.toInt()
private const val JADE = 0xff9f8851.toInt()
private const val VESPER = 0xff71384c.toInt()
private const val DUSK = 0xff532742.toInt()
private const val BLUE = 0xffa76246.toInt()

// Gold ribs converge on the entrance as the player leaves the high bridge.
// The highest buttresses extend past the screen even at the top of a jump.
internal fun Astra.whiteTower(r: RenderContext) {
    val x = world.cells[Tower.DOOR].centerX+160-cameraX
    val base = world.cells[Tower.DOOR].y
    val y = cameraY+104-base
    if (x > 632) return
    for (s in -1..1 step 2) {
        for (i in 3 downTo 0) {
            val u = x+s*(62+i*55)
            val v = y-370+i*80
            r.fillRect(u-29,v,58,y-v,SHADE)
            r.fillRect(u-22,v,44,y-v,MARBLE)
            r.drawTriangle(u-36,v,u,v-88,u+36,v,GOLD)
            r.drawTriangle(u-28,v,u,v-74,u+28,v,PALE)
            r.fillRect(u-4,v+9,8,64,VESPER)
            r.fillRect(u-1,v+9,2,61,GOLD)
            r.drawStar(u,v-86,7,PALE)
        }
    }
    r.fillRect(x-59,0,118,y,PALE)
    for (s in -1..1 step 2) {
        val u = x+s*47
        r.fillRect(u-6,0,12,y,SHADE)
        r.fillRect(u-1,0,3,y,GOLD)
        r.drawTriangle(x,y-212,u,y-113,x,y-113,DUSK)
        r.drawLine(x,y-228,u+s*12,y-116,GOLD)
    }
    r.fillRect(x-47,y-113,95,113,DUSK)
    r.nimbus(x,y-124,38,GOLD)
    for (i in 0..31 step 4) {
        val a = (tick/7+i) and 31
        val u = x+wave[a]/7
        val v = y-124+wave[(a+8) and 31]/7
        r.drawTriangle(x-5,y-124,x+5,y-124,u,v,Atlas.colors[i%6])
        r.drawLine(x,y-124,u,v,PALE)
    }
    r.drawStar(x,y-124,15,PALE)
    val gap = (74-abs(body.x-world.cells[Tower.DOOR].centerX)).coerceIn(2,54)/2
    r.drawTriangle(x-gap,y-66,x,y-90,x+gap,y-66,GOLD)
    r.fillRect(x-gap,y-66,gap*2,66,GOLD)
    r.fillRect(x-gap+1,y-65,gap*2-2,65,PALE)
    for (i in 0..13) {
        val u = x+(i*31)%91-45
        r.fillRect(u,y-(tick/3+i*47)%88,2,3,if (i%2 == 0) MINT else GOLD)
    }
}

// View through the lower colonnade. Waterfalls move behind the marble
// columns at different rates as the camera climbs.
internal fun Astra.ivoryHalls(r: RenderContext) {
    r.verticalGradient(BLUE,0xffcdefff.toInt())
    for (i in 0..6) {
        val x = i*60-(cameraX/9)%60
        val h = 103+(i*47+cameraY/6)%89
        r.drawTriangle(x-41,240,x,h-50,x+41,240,JADE)
        r.fillRect(x-22,h,44,4,MARBLE)
        r.fillRect(x-8,h+4,16,240-h,MINT)
        r.fillRect(x-6,h+4,6,240-h,PALE)
        for (j in 0..2) r.fillRect(x+3,h+4+(tick/2+j*41)%101,2,14,PALE)
    }
    for (i in 0..3) {
        val x = i*116-(cameraX/4)%116
        r.fillRect(x-14,0,28,240,SHADE)
        r.fillRect(x-9,0,14,240,MARBLE)
        r.fillRect(x-4,0,2,240,PALE)
        for (s in -1..1 step 2) {
            r.drawTriangle(x,0,x+59*s,0,x,102,VESPER)
            r.drawLine(x+10*s,93,x+64*s,0,GOLD)
        }
        val y = 68+(cameraY/4)%110
        r.fillRect(x-18,y-6,36,13,MARBLE)
        r.fillRect(x-18,y-2,36,5,GOLD)
        r.drawStar(x,y,9,PALE)
    }
}

// Fold a rotating rosette through nested diamonds. Each ring traces a
// different phase, with a much quieter central opening behind the duel.
internal fun Astra.mirrors(r: RenderContext, crown: Boolean) {
    val self = inBattle && fight.transcendent
    val eclipse = inBattle && fight.secondPhase && !self
    r.verticalGradient(if (self) VESPER else INK,when {
        self -> BLUE
        eclipse -> DUSK
        crown -> VESPER
        else -> BLUE
    })
    val x = 160+(1920-cameraX)/24
    val y = 116+wave[(tick/10) and 31]/16
    val t = tick/6
    for (i in 0..31 step 2) {
        val a = (i+t/3) and 31
        val b = (a+2) and 31
        val radius = 92+wave[(t+i*3) and 31]/9
        val u = x+wave[a]*radius/256
        val v = y+wave[(a+8) and 31]*radius/256
        val w = x+wave[b]*radius/256
        val h = y+wave[(b+8) and 31]*radius/256
        val ray = if (crown) 205 else 162
        val endX = x+wave[(a+1) and 31]*ray/256
        val endY = y+wave[(a+9) and 31]*ray/256
        r.drawTriangle(u,v,w,h,endX,endY,if (i%4 == 0) SHADE else VESPER)
        r.drawTriangle(u,v,(u+w)/2,(v+h)/2,endX,endY,if (crown) DUSK else BLUE)
        r.drawLine(u,v,w,h,if (crown) GOLD else MINT)
        if (!crown) {
            val c = (a+12) and 31
            r.drawLine(u,v,x+wave[c]/5,y+wave[(c+8) and 31]/5,Atlas.colors[i/2%6])
            r.fillRect(u-1,v-1,3,3,PALE)
        }
    }
    if (crown && !inBattle) {
        // The six paths meet. Each district traces its own inclined orbit.
        for (i in 0..5) {
            val phase = (i*5+t) and 31
            val slope = wave[(i*5+8) and 31]/6
            for (j in 0..31 step 4) {
                val a = (j+phase) and 31
                val b = (a+4) and 31
                val u = wave[a]*3/8
                val v = wave[b]*3/8
                val h = y+wave[(a+8) and 31]/12+u*slope/92
                val k = y+wave[(b+8) and 31]/12+v*slope/92
                r.drawLine(x+u,h,x+v,k,Atlas.colors[i])
                if (j == 0) r.drawStar(x+u,h,5,PALE)
            }
        }
        r.drawStar(x,y,28,GOLD)
        r.drawStar(x,y,17,PALE)
    } else if (!inBattle) {
        r.nimbus(x,y,45,GOLD)
        for (i in 0..31 step 4) {
            val a = (i-t) and 31
            r.drawTriangle(x,y,x+wave[a]/6,y+wave[(a+8) and 31]/6,
                x+wave[(a+2) and 31]/12,y+wave[(a+10) and 31]/12,Atlas.colors[i/4%6])
        }
        r.drawStar(x,y,23,PALE)
    }
    for (i in 0..23) {
        val u = (i*79+cameraX/9)%320
        val v = (i*i*13+tick/3+cameraY/8)%240
        r.fillRect(u,v,2,2,if ((t+i)%7 == 0) MINT else SHADE)
    }
}

// The mask opens onto a human silhouette with the same six worlds
// orbiting its heart. The heart is still the center of the hit box.
internal fun Astra.self(r: RenderContext, x: Int, y: Int, light: Int) {
    for (s in -1..1 step 2) {
        for (i in 0..5) {
            val u = x+s*(104-i*9)
            val v = y-75+i*21+wave[(tick/4+3*i) and 31]/22
            r.drawTriangle(x,y-13,u,v,u-s*37,v+28,Atlas.colors[i])
            r.drawTriangle(x,y-10,u-s*6,v+5,u-s*38,v+22,light)
        }
        r.drawTriangle(x,y-25,x+18*s,y-17,x,y+20,light)
        r.drawTriangle(x,y-8,x+23*s,y+61,x,y+41,light)
        r.drawTriangle(x+6*s,y-21,x+49*s,y+8,x+16*s,y-5,light)
        r.drawStar(x+49*s,y+8,6,GOLD)
    }
    r.nimbus(x,y-35,22,GOLD)
    r.fillRect(x-7,y-43,15,21,light)
    r.fillRect(x-10,y-39,21,12,light)
    r.drawStar(x,y-33,6,INK)
    r.fillRect(x-1,y-34,3,3,GOLD)
    r.drawStar(x,y,19,DUSK)
    r.drawStar(x,y,10,MINT)
    r.drawStar(x,y,6,PALE)
    for (i in 0..5) {
        val a = (tick/3+i*32/6) and 31
        val u = x+wave[a]/4
        val v = y+wave[(a+8) and 31]/10+wave[a]/14
        r.fillRect(u-4,v-4,9,9,INK)
        r.drawStar(u,v,6,Atlas.colors[i])
    }
}

// A black sun suspended above a sea of gold. Each moving wave samples
// the same phase twice so the reflected spires move with their ripples.
internal fun Astra.goldenTide(r: RenderContext) {
    val horizon = 143+wave[(tick/11) and 31]/28
    val x = 160+(1920-cameraX)/21
    val y = horizon-49
    val apricot = 0xff82acff.toInt()
    r.verticalGradient(VESPER,GOLD)
    for (i in 0..31 step 2) {
        val a = (tick/7+i) and 31
        val b = (a+2) and 31
        val dx = wave[a]
        val dy = wave[(a+8) and 31]
        val u = wave[b]
        val v = wave[(b+8) and 31]
        r.drawTriangle(x+dx/6,y+dy/6,x+u/6,y+v/6,x+dx/3,y+dy/3,apricot)
        r.drawTriangle(x,y,x+dx/6,y+dy/6,x+u/6,y+v/6,DUSK)
    }
    r.nimbus(x,y,43,GOLD)
    for (i in 0..5) {
        val a = (i*32/6-tick/5) and 31
        r.drawStar(x+wave[a]/6,y+wave[(a+8) and 31]/6,5,PALE)
    }
    r.fillRect(0,horizon,320,240-horizon,VESPER)
    for (i in 0..5) {
        val u = i*72-(cameraX/6)%72
        if (abs(u-x)<39) continue
        val h = 32+(i*67)%74
        r.drawTriangle(u-20,horizon,u,horizon-h,u+18,horizon,DUSK)
        r.drawTriangle(u,horizon,u,horizon-h,u+18,horizon,apricot)
        r.drawTriangle(u-20,horizon,u+wave[(tick/6+i) and 31]/21,horizon+h,u+18,horizon,DUSK)
        r.drawStar(u,horizon-h,5,GOLD)
    }
    for (i in 0..20) {
        val phase = (i*3+tick/4) and 31
        val yy = horizon+i*5
        val shift = wave[phase]/17
        val width = 40+wave[(phase+4) and 31]/19
        r.fillRect(x-width+shift,yy,2*width,3,if (i%3 == 0) PALE else GOLD)
        r.fillRect((i*83+cameraX/4)%320+shift,yy,28,1,apricot)
    }
}
