package game.astra

import com.kengine.render.RenderContext

// Sample half a sine at a time. The front lobe is centered on the hitbox.
// The trailing lobes grow out of the muzzle, then taper toward the player.
private val fullCrest = intArrayOf(0,2,4,6,8,10,12,14,16)
private val crest = intArrayOf(0,3,5,8,11,13,16)
private val shortCrest = intArrayOf(0,4,8,12,16)

internal fun Astra.drawRipple(r: RenderContext, b: Bolt, x: Int, y: Int) {
    val u = b.dx
    val v = -b.dy
    val radius = b.radius
    val tail = minOf(56,maxOf(0,b.age*9-radius))
    val endX = x-u*(radius+tail)/256
    val endY = y-v*(radius+tail)/256
    if (minOf(x,endX) > 352 || maxOf(x,endX) < -32 ||
        minOf(y,endY) > 272 || maxOf(y,endY) < -32) return

    // Save room for missiles, enemy volleys and the HUD in busy scenes.
    val fine = r.budget.remaining >= 270
    val ribbon = r.budget.remaining >= 190
    val pulse = (b.age*2) and 31
    var front = radius-2
    for (lobe in 0..2) {
        val length = when (lobe) {
            0 -> front*2
            1 -> minOf(32,tail)
            else -> tail-32
        }
        if (length < 4) break
        val phase = (pulse-lobe*6) and 31
        val height = minOf(length/2+wave[phase]/96,radius-1)
        val sample = when {
            fine && lobe == 0 -> fullCrest
            fine || ribbon && lobe == 0 -> crest
            else -> shortCrest
        }
        // Alternate which ribbon passes over the other at each crossing.
        for (pass in 0..1) {
            val white = (lobe+pass) and 1 == 0
            val sign = if (pass == 0) -1 else 1
            val width = if (lobe == 2) 1 else 2
            var px = 0
            var py = 0
            var ox = 0
            var oy = 0
            for (i in sample.indices) {
                val a = sample[i]
                // Ease toward the ends to round the crests without closing the crossings.
                val cosine = wave[(a+8) and 31]
                val along = front-(length*(a*32+256-cosine)+512)/1024
                val side = sign*height*wave[a]/256
                val sx = x+(u*along-v*side)/256
                val sy = y+(v*along+u*side)/256
                // Tilt each edge with the slope so steep sections stay thick.
                val tilt = sign*cosine*width/256
                val dx = (u*tilt-v*width+128) shr 8
                val dy = (v*tilt+u*width+128) shr 8
                if (i > 0 && maxOf(px,sx) >= -3 && minOf(px,sx) <= 322 &&
                    maxOf(py,sy) >= -3 && minOf(py,sy) <= 242) {
                    val color = when {
                        !white -> lifeColor(lobe*10+a/2+b.age)
                        b.charged -> GOLD
                        wave[phase] > 0 -> 0xfffff47a.toInt()
                        else -> 0xffffbb68.toInt()
                    }
                    if (ribbon) {
                        r.drawTriangle(px-ox,py-oy,px+ox,py+oy,sx-dx,sy-dy,color)
                        r.drawTriangle(sx-dx,sy-dy,px+ox,py+oy,sx+dx,sy+dy,
                            if (white && !b.charged) 0xfffffad4.toInt() else color)
                    }
                    if (white || !ribbon) r.drawLine(px,py,sx,sy,if (white) 0xffffffff.toInt() else color)
                }
                px = sx
                py = sy
                ox = dx
                oy = dy
            }
        }
        front -= length
    }
}
