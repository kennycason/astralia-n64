package game.astralia

import com.kengine.render.RenderContext

internal const val DEATH_DURATION = 150
private const val CRIMSON = 0xff493bff.toInt()
private const val EMBER = 0xff4286ff.toInt()

private fun RenderContext.shutters(height: Int) {
    val h = height.coerceIn(0,120)
    if (h == 0) return
    fillRect(0,0,320,h,INK)
    fillRect(0,240-h,320,h,INK)
    if (h < 120) {
        fillRect(0,h,320,1,VIOLET)
        fillRect(0,239-h,320,1,VIOLET)
    }
}

internal fun Astralia.drawReturn(r: RenderContext) {
    val t = 24-reviveTicks
    val x = body.x+160-cameraX
    val y = 120+cameraY-body.y-19
    for (a in 0..31 step 4) {
        val u = x+wave[a]*reviveTicks/160
        val v = y+wave[(a+8) and 31]*reviveTicks/160
        r.fillRect(u-1,v-2,2,5,MINT)
    }
    r.star(x,y,reviveTicks,PALE)
    r.shutters(120-10*t)
}

// The heart that just emptied and the impact share a color. A mint ring
// means the ward caught the blow and no heart was lost.
internal fun Astralia.hitFeedback(r: RenderContext) {
    val x = 160+body.x-cameraX
    val y = 120+cameraY-body.y-body.height/2
    val t = 36-hitTicks
    val guard = lostHearts == 0
    val tint = if (guard) MINT else CRIMSON
    if (t < 16) {
        val w = 24-t
        val h = 3-t/6
        for (i in 0..1) for (j in 0..1) {
            r.fillRect(i*(320-w),j*(240-h),w,h,tint)
            r.fillRect(i*(320-h),j*(240-w),h,w,tint)
        }
    }
    if (t < 7) r.star(x,y,23-t*2,PALE)
    for (a in 0..31 step 4) {
        val u = wave[a]
        val v = wave[(a+8) and 31]
        val d = if (guard) 22+t/3 else 14+t*2-t*t/32
        val sx = x+u*d/256
        val sy = y+v*d/256
        if (guard) {
            r.drawTriangle(sx-u/90,sy-v/90,sx-v/30,sy+u/30,sx+v/30,sy-u/30,
                if ((a+t)/4%2 == 0) PALE else MINT)
        } else {
            val tail = hitTicks/2
            r.drawTriangle(sx-v/90,sy+u/90,sx+v/90,sy-u/90,sx-u*tail/256,sy-v*tail/256,
                if (t < 6) PALE else if (a%8 == 0) CRIMSON else EMBER)
        }
    }
}

// Keep the origin fixed at the lethal contact, including a crouch or a
// midair hit. The fragments fall while a single blue spark rises out.
internal fun Astralia.drawDeath(r: RenderContext) {
    val t = deathTicks-1
    val x = body.x+160-cameraX
    val y = cameraY+120-body.y-body.height/2
    if (t < 9) {
        if (r.supportsWorld3D) r.drawMesh3D(body.pose(false),body.x,body.y+19,5,
            if (body.face > 0) 256 else 768,scale=1000-t*46)
        else r.pilgrim(x,y+body.height/2,body.face,body.height,tick,0,false)
        r.star(x,y,13+t*3,PALE)
        for (a in 0..31 step 4) {
            r.fillRect(x+wave[a]*(45-4*t)/256-2,y+wave[(a+8) and 31]*(45-4*t)/256-2,4,4,PINK)
        }
        return
    }
    val age = t-9
    if (age < 17) {
        val w = 85-age*5
        val h = 51-age*3
        for (d in -1..1 step 2) {
            r.drawTriangle(x-w,y,x,y+d*h,x+w,y,CRIMSON)
            r.drawTriangle(x-w*2/3,y,x,y+d*h*2/3,x+w*2/3,y,GOLD)
            r.drawTriangle(x-w/2,y,x,y+d*h/2,x+w/2,y,PALE)
        }
        r.star(x,y,w,PALE)
    }
    if (age < 76) for (i in 0..31) {
        val a = age-(i%4)*3
        if (a !in 0..64) continue
        val u = wave[i]
        val v = wave[(i+8) and 31]
        val d = 9+a*(4+i%3)-a*a/24
        val sx = x+u*d/256
        val sy = y+v*d/256+a*a/20-2*a
        if (sx !in -20..339 || sy !in -20..259) continue
        val len = (66-a)/3
        val tint = when (i%4) { 0 -> PINK; 1 -> EMBER; 2 -> GOLD; else -> MINT }
        r.drawTriangle(sx-v/89,sy+u/89,sx+v/89,sy-u/89,sx-u*len/256,sy-v*len/256-(a-20)/3,tint)
        if (i%3 == 0) r.star(sx,sy,6-a/12,PALE)
    }
    if (age in 18..75) {
        val d = (age-18)*2
        for (i in 0..31 step 2) {
            val u = x+wave[i]*d/256
            val v = y+wave[(i+8) and 31]*d/256
            r.fillRect(u-1,v-1,2,2,if (age < 40) GOLD else PINK)
        }
    }
    val rise = maxOf(0,age-51)
    val sy = y-rise*rise/22
    if (sy > -32) {
        for (i in 1..6) {
            val a = (i*5+age/2) and 31
            r.fillRect(x+wave[a]/22,sy+rise*i/10+wave[(a+8) and 31]/20,2,3,MINT)
        }
        r.star(x,sy,13+wave[(age/2) and 31]/48,MINT)
        r.star(x,sy,7,PALE)
    }
    if (t >= 95) r.shutters((t-95)*3)
}
