package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar

internal object Finale {
    const val IRIS = 150
    const val PAGE = 270
    const val RECORD = PAGE*5
    const val DAWN = RECORD+270
    const val REST = DAWN+480
}

private val flare = intArrayOf(PINK,MINT,GOLD)

// Store the point of impact separately. Reopening the east half can hand
// the encounter state to another cell on the very same tick.
internal class GuardianBurst {
    companion object {
        const val FLASH = 33
        const val END = 69
    }
    var age = END
    var x = 0
    var y = 0
    var zone = 0

    fun start(district: Int, fight: Patterns) {
        zone = district
        x = fight.x
        y = fight.y
        age = 0
    }

    fun draw(r: RenderContext, game: Astralia) {
        val u = x-game.cameraX+160
        val v = game.cameraY+120-y
        if (age >= END || u !in -144..464 || v !in -144..384) return
        val color = Atlas.colors[zone]
        val t = age-FLASH
        if (t < 0) {
            val shake = wave[(age*5) and 31]/80
            if (r.supportsWorld3D) {
                game.window.mesh(r,WorldArt.GUARDIAN+zone,x+shake,y,5,scale=1060-age*age/2)
            } else {
                val radius = 64-age
                r.drawTriangle(u-radius+shake,v-8,u+radius+shake,v-8,u,v+radius/2,color)
            }
        }
        // Three fractures light the shell, then a single local flash.
        for (i in 0..2) {
            val a = age-i*11
            if (a !in 0..18) continue
            val phase = (zone*5+i*11) and 31
            val sx = u+wave[phase]/10
            val sy = v+wave[(phase+8) and 31]/14
            if (a < 9) {
                val radius = 14-a
                for (s in -1..1 step 2) {
                    r.drawTriangle(sx-radius,sy,sx,sy+s*radius,sx+radius,sy,color)
                    r.drawTriangle(sx-radius/2,sy,sx,sy+s*radius/2,sx+radius/2,sy,PALE)
                }
            }
            r.drawStar(sx,sy,22-a,if (a < 8) PALE else color)
            for (j in 0..31 step 4) {
                val k = (j+phase) and 31
                r.fillRect(sx+wave[k]*a/130,sy+wave[(k+8) and 31]*a/130,3,3,color)
            }
        }
        if (t < 0) return
        if (t < 10) {
            val w = 90-t*9
            val h = 41-t*4
            for (s in -1..1 step 2) {
                r.drawTriangle(u-w,v,u,v+s*h,u+w,v,color)
                r.drawTriangle(u-w/2,v,u,v+s*h/2,u+w/2,v,PALE)
            }
            r.drawStar(u,v,w,PALE)
        }
        for (i in 0..31 step 2) {
            val a = (i+zone*3) and 31
            val dx = wave[a]
            val dy = wave[(a+8) and 31]
            val d = 12+t*5-t*t/16
            val sx = u+dx*d/256
            val sy = v+dy*d/256
            val length = (END-age)*(if (i%4 == 0) 2 else 1)/2
            r.drawTriangle(sx-dy/95,sy+dx/95,sx+dy/95,sy-dx/95,
                sx-dx*length/256,sy-dy*length/256,if (t < 6) PALE else color)
            if (i%4 == 0 && t < 30) {
                val sparkX = u+dx*d/390
                val sparkY = v+dy*d/390+t*t/20
                r.drawStar(sparkX,sparkY,6-t/6,color)
                r.fillRect(sparkX-1,sparkY-1,2,2,PALE)
            }
        }
    }
}

// Break the shell at six points, then send the last pulse up the shaft.
internal fun Astralia.shatter(r: RenderContext) {
    val t = Finale.IRIS-irisFall
    val x = fight.x-cameraX+160
    val y = 120+cameraY-fight.y
    if (t < 108) {
        val shake = wave[(t*5) and 31]/95
        if (r.supportsWorld3D) window.mesh(r,WorldArt.SCALE,fight.x+shake,fight.y,-3,scale=2300-10*t)
        else r.fillRect(x-29+shake+t/9,y-29+t/9,58-t*2/9,58-t*2/9,0xff793851.toInt())
        val h = 12-t/10
        r.drawTriangle(x-19,y,x,y-h,x+19,y,PALE)
        r.drawTriangle(x-19,y,x,y+h,x+19,y,PINK)
        r.fillRect(x-3,y-h,6,h*2,INK)
    }
    for (i in 0..6) {
        val age = t-i*18
        if (age !in 0..35) continue
        val a = i*13 and 31
        val u = if (i == 6) x else x+wave[a]/12
        val v = if (i == 6) y else y+wave[(a+8) and 31]/12
        val d = if (i == 6) age*4 else age*2
        val color = flare[i%3]
        if (age < 15) r.drawStar(u,v,22-age,if (age < 8) PALE else color)
        for (j in 0..31 step 4) {
            val dx = wave[(j+i) and 31]
            val dy = wave[(j+i+8) and 31]
            val endX = u+dx*d/256
            val endY = v+dy*d/256
            r.drawTriangle(endX-dy/75,endY+dx/75,endX+dy/75,endY-dx/75,
                u+dx*d/390,v+dy*d/390,if (age < 10) PALE else color)
        }
    }
    if (t >= 108) {
        val width = (t-107)*(t-107)/5
        r.fillRect(x-width-4,0,width*2+8,240,MINT)
        r.fillRect(x-width,0,width*2+1,240,PALE)
    }
}

// The title's eclipse rises above the machine. Each recovered memory lights
// its own beacon. The two travelers watch from the foreground ridge.
internal fun Astralia.horizon(r: RenderContext) {
    val t = endingTick-Finale.DAWN
    val linked = gear and Gear.ECHO != 0
    val sun = 164-minOf(79,t/3)
    r.clear(INK)
    r.verticalGradient(0xff42201c.toInt(),0xff7864ff.toInt())
    for (i in 0..45) {
        val x = (i*137+5)%320
        val y = (i*i*7+i*19)%88
        if (y >= 56 || x < 32 || x > 288)
            r.fillRect(x,y,1,1,if ((t/3+i*13) and 31 < 5) PALE else 0xffdc99c2.toInt())
    }
    for (i in 0..31) {
        r.drawTriangle(193,sun,193+wave[(i+8) and 31]/7,sun+wave[i]/7,
            193+wave[(i+9) and 31]/7,sun+wave[(i+1) and 31]/7,if (i < 16) GOLD else 0xffadeaff.toInt())
    }
    // Orbiting fragments move away from the sunrise.
    for (i in 0..31 step 2) {
        val a = (i+t/9) and 31
        r.fillRect(193+wave[a]/4,sun+wave[(a+8) and 31]/20-wave[a]/11,3,2,if (i < 16) PINK else MINT)
    }
    for (i in 0..12) {
        val x = i*28-8
        val y = 148-(i*43)%27
        r.drawTriangle(x-48,165,x,y,x+48,165,0xff754f84.toInt())
    }
    for (i in 0..5) {
        val x = if (i < 3) 18+i*40 else 232+(i-3)*38
        val y = 84+minOf(i,5-i)*19
        r.fillRect(x-6,y+12,13,160-y,0xff50325c.toInt())
        r.fillRect(x-1,y,3,16,INK)
        val light = if (memories and (1 shl i) == 0) GOLD else Atlas.colors[i]
        if (t >= i*24) r.drawStar(x,y,3+wave[(t/4+i) and 31]/148,light)
    }
    r.fillRect(0,152,320,62,0xff694763.toInt())
    for (i in 0..13) {
        val x = 193+wave[(i*5+t/5) and 31]/24
        r.fillRect(x-28+i,153+i*4,56-i*2,2,if (i < 6) GOLD else PINK)
    }
    for (i in 0..20) {
        val x = (i*91+t/3)%360-22
        r.fillRect(x,160+(i*29)%48,14,1,0xffb482ca.toInt())
    }
    r.drawTriangle(-80,225,64,167,214,225,INK)
    r.drawTriangle(182,225,335,161,335,225,INK)
    r.fillRect(0,208,320,32,INK)
    r.fillRect(48,170,66,22,INK)
    r.fillRect(48,169,66,1,PINK)
    pilgrim.draw(r,85,169,1,t)
    if (linked) {
        val x = 105+minOf(42,t/5)
        val y = 128-minOf(34,t/7)+wave[(t/5) and 31]/55
        r.drawStar(x,y,9,MINT)
        r.fillRect(x-5,y-4,11,9,INK)
        r.fillRect(x-4,y-3,9,7,MINT)
        r.fillRect(x+1,y-1,3,3,PALE)
    }
    when {
        t >= 480 -> {
            r.center("HOME",16,PALE,2)
            r.center(if (linked) "I PUT TWO CUPS ON THE TABLE." else "THE KETTLE BEGINS TO SING.",39,MINT)
            r.center("START   RETURN TO TITLE",220,GOLD)
        }
        t >= 274 -> {
            r.center(if (linked) "ASTRA" else "THE PILGRIM",21,MINT)
            r.center(if (linked) "SHALL WE GO HOME FOR TEA?" else "I WANT TO GO HOME AND MAKE TEA.",37,PALE)
        }
        t >= 78 -> r.center("THE LIGHT ON THE WATER IS ENOUGH.",30,PALE)
    }
    if (t < 32) {
        r.fillRect(0,0,160-t*5,240,PALE)
        r.fillRect(160+t*5,0,160-t*5,240,PALE)
    }
}

// The final volley has gone. Each half second spent with an open hand
// returns a crystal to the eye. Squeezing again only holds the moment.
internal fun Astralia.transcendence(r: RenderContext) {
    r.clear(INK)
    val t = endingTick
    val page = if (complete) t/Finale.PAGE else -1
    val age = t%Finale.PAGE
    val time = if (complete) t else tick
    val radius = when (page) {
        -1 -> 58-releaseTicks/4
        0 -> minOf(53,age/3)
        1 -> 53
        2 -> 53-minOf(53,age/3)
        3 -> minOf(76,age/2)
        else -> 76-minOf(66,age/4)
    }
    val cy = 93
    // One point becomes two interlocking circles. Each star in the last
    // circle has another, smaller sky of its own.
    if (radius > 0) {
        val split = if (page == 0 || page == 1) radius/2 else 0
        for (i in 0..31) {
            val a = (i+time/8) and 31
            val d = radius*(2+i%4)/2
            val x = 160+wave[a]*d/190
            val y = cy+wave[(a+8) and 31]*d/310
            val hue = Atlas.colors[i%6]
            if (page == 3 && i%4 == 0) {
                r.nimbus(x,y,radius/6,hue)
                r.drawStar(x,y,4,PALE)
            } else r.fillRect(x,y,2,2,hue)
        }
        r.nimbus(160-split,cy,radius,MINT)
        if (split > 0) r.nimbus(160+split,cy,radius,GOLD)
    }
    if (page < 0) {
        for (i in releaseTicks/30..5) {
            val d = if (i == releaseTicks/30) radius*(30-releaseTicks%30)/30 else radius
            val a = tick+i*48
            val x = 160+fight.drift(a,9)*d/256
            val y = cy+fight.drift(a+72,9)*d/256
            r.crystal(x,y,i,true,8)
        }
        r.center("LET GO",176,GOLD,2)
        r.center(if (keyboardHints) "RELEASE K OR B" else "RELEASE B",206,MINT)
    } else {
        when (page) {
            0 -> {
                r.center("NOTHING AND EVERYTHING",177,GOLD,2)
                r.center("EACH GIVES THE OTHER ITS SHAPE.",201,PALE)
                r.center("NEITHER HAD TO COME FIRST.",214,PALE)
            }
            1 -> {
                r.center("IN EVERY DIRECTION",177,MINT,2)
                r.center("ALL THE SKIES THAT COULD HAVE BEEN.",201,PALE)
                r.center("MY MIND DRAWS THIS ONE FROM INFINITY.",214,PALE)
            }
            2 -> {
                r.center("I DIE",177,GOLD,2)
                r.center("THIS BREATH REALLY IS MY LAST.",201,PALE)
                r.center("THE WORLD GOES ON WITHOUT ME.",214,PALE)
            }
            3 -> {
                r.center("I BREATHE IN",177,MINT,2)
                r.center("NO TIME HAS PASSED BEHIND MY EYES.",201,PALE)
                r.center("EVERY OPEN EYE IS MINE.",214,PALE)
            }
            else -> {
                r.center("I LET GO",177,GOLD,2)
                r.center("EVEN OF THE QUESTION.",201,PALE)
                r.center("FOR A MOMENT I KNOW WHAT GOD SEES.",214,PALE)
            }
        }
    }
    if (page != 2 || radius > 0) r.drawStar(160,cy,3+radius/6,PALE)
}
