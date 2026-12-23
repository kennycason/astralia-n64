package game.astralia

import com.kengine.render.RenderContext

// One species per district in atlas order. The resting pose is also the
// first frame of the encounter, so shots from the next screen still line up.
internal enum class MediumEnemy(
    val life: Int, val rx: Int, val ry: Int, val offset: Int, val height: Int, val cueAt: Int, val cycle: Int
) {
    PETAL_MANTIS(6,18,18,-80,42,26,156),
    BELL_JELLY(7,22,17,0,124,40,192),
    KILN_CRAB(8,23,16,0,40,23,132),
    CHAIN_REAPER(9,18,21,0,151,36,174),
    BRIAR_MAW(8,19,19,0,54,45,154),
    FROST_OWL(8,18,17,-72,137,30,158);

    companion object { const val WARNING = 42 }
}

private const val ROSE = 0xff7759d2.toInt()
private const val JADE = 0xff906932.toInt()
private const val SEA = 0xffb87832.toInt()
private const val RUST = 0xff4348a2.toInt()
private const val AMBER = 0xff478dff.toInt()
private const val IRIS = 0xffba5e92.toInt()
private const val LEAF = 0xff6bd0ac.toInt()
private const val ICE = 0xffffcf84.toInt()

private fun RenderContext.diamond(x: Int, y: Int, w: Int, h: Int, color: Int) {
    drawTriangle(x-w,y,x,y-h,x+w,y,color)
    drawTriangle(x-w,y,x,y+h,x+w,y,color)
}

private fun RenderContext.eye(x: Int, y: Int, glow: Int) {
    diamond(x,y,14,10,INK)
    diamond(x,y,10,6,glow)
    fillRect(x-2,y-5,5,11,INK)
    fillRect(x-2,y-4,3,3,PALE)
}

internal fun Astralia.drawMedium(r: RenderContext, c: Chunk, kind: MediumEnemy, x: Int, y: Int, active: Boolean) {
    val warn = if (active) fight.warning else 0
    val attacking = active && fight.bodyAttack
    val flash = if (active) fight.flash else 0
    val glow = when {
        flash > 0 -> PALE
        attacking || warn in 1..12 -> PINK
        else -> GOLD
    }
    val t = (tick/3+c.id) and 31
    val pulse = wave[t]/80
    val floor = cameraY+104-c.y
    val u = fight.mark+160-cameraX
    val v = cameraY+120-fight.markY
    val ready = if (warn > 0) (MediumEnemy.WARNING-warn)/3 else 0
    if (warn > 0) when (kind) {
        MediumEnemy.PETAL_MANTIS -> {
            val d = (u-x).compareTo(0)
            for (i in 2..6) {
                val a = x+d*26*i
                r.drawTriangle(a,floor-13,a+d*8,floor-8,a,floor-3,glow)
            }
        }
        MediumEnemy.KILN_CRAB -> {
            val d = (u-x).compareTo(0)
            for (i in 3..10) r.fillRect(x+d*14*i-3,v-1,6,2,glow)
        }
        MediumEnemy.CHAIN_REAPER, MediumEnemy.BRIAR_MAW -> {
            val width = if (kind == MediumEnemy.CHAIN_REAPER) 18 else 13
            r.fillRect(u-width,floor-3,width*2,3,glow)
            for (d in -1..1 step 2) {
                val a = u+d*width
                if (kind == MediumEnemy.CHAIN_REAPER) {
                    for (i in 1..4) r.fillRect(a,floor-i*23,2,9,glow)
                } else r.drawTriangle(a-4,floor,a+d*2,floor-6-ready,a+4,floor,glow)
            }
        }
        MediumEnemy.FROST_OWL -> {
            for (i in 1..9) r.fillRect(x+(u-x)*i/10-1,y+(v-y)*i/10-1,3,3,glow)
            for (d in -1..1 step 2) {
                r.fillRect(u+d*7-2,v,5,1,glow)
                r.fillRect(u,v+d*7-2,1,5,glow)
            }
        }
        MediumEnemy.BELL_JELLY -> Unit
    }
    when (kind) {
        MediumEnemy.PETAL_MANTIS -> r.mantis(x,y,pulse,ready,attacking,glow)
        MediumEnemy.BELL_JELLY -> {
            r.jelly(x,y,t,ready,glow)
            if (warn > 0) for (d in -1..1 step 2) r.bubble(x+d*18,y+16,3+ready/4,glow)
        }
        MediumEnemy.KILN_CRAB -> r.crab(x,y,pulse,if (warn > 0) (u-x).compareTo(0) else 0,v,glow)
        MediumEnemy.CHAIN_REAPER -> r.reaper(x,y,floor-208,pulse,ready,glow)
        MediumEnemy.BRIAR_MAW -> r.maw(x,y,t,ready,glow)
        MediumEnemy.FROST_OWL -> r.owl(x,y,pulse,ready,glow)
    }
    if (c.wounds > 0) {
        val hp = fight.enemyLife(c,owned)
        r.fillRect(x-17,y-40,34,5,INK)
        r.fillRect(x-16,y-39,32*(hp-c.wounds)/hp,3,if (flash > 0) PALE else PINK)
    }
}

private fun RenderContext.bubble(x: Int, y: Int, radius: Int, rim: Int) {
    val w = radius/2
    fillRect(x-w,y-radius,w*2+1,radius*2+1,rim)
    fillRect(x-radius,y-w,radius*2+1,w*2+1,rim)
    fillRect(x-radius+1,y-radius+1,radius*2-1,radius*2-1,rim)
    fillRect(x-radius+2,y-radius+2,radius*2-3,radius*2-3,SEA)
    fillRect(x-w,y-w,3,2,PALE)
}

internal fun RenderContext.mediumShot(kind: MediumEnemy, p: Petal, x: Int, y: Int) {
    when (kind) {
        MediumEnemy.BELL_JELLY -> bubble(x,y,6,MINT)
        MediumEnemy.KILN_CRAB -> {
            val d = p.dx.compareTo(0)
            drawTriangle(x-d*15,y-4,x,y-5,x,y+6,ROSE)
            diamond(x,y,7,6,AMBER)
            diamond(x,y,4,3,PALE)
        }
        MediumEnemy.BRIAR_MAW -> {
            drawTriangle(x-5,y+5,x,y-8,x+5,y+5,INK)
            drawTriangle(x-3,y+3,x,y-7,x+3,y+3,LEAF)
            fillRect(x-1,y-3,2,6,PALE)
        }
        MediumEnemy.FROST_OWL -> {
            val u = p.dx/95
            val v = -p.dy/95
            drawTriangle(x+u,y+v,x-u-v/2,y-v+u/2,x-u+v/2,y-v-u/2,ICE)
            drawTriangle(x+u,y+v,x-u,y-v,x-u+v/2,y-v-u/2,PALE)
        }
        else -> Unit // The two melee attacks never spawn projectiles.
    }
}

private fun RenderContext.mantis(x: Int, y: Int, bob: Int, ready: Int, slash: Boolean, glow: Int) {
    for (s in -1..1 step 2) {
        val knee = x+s*(22+bob)
        drawTriangle(x,y+9,knee,y+3,knee+s*6,y+26,INK)
        drawTriangle(x,y+10,knee,y+4,knee+s*2,y+11,JADE)
        drawTriangle(x,y+8,x+s*6,y+9,x+s*13,y+26,MINT)
        // The two petal blades lift, then snap out horizontally.
        val hand = x+s*(if (slash) 37 else 27)
        val h = y+if (slash) 7 else -6-ready
        drawTriangle(x,y+10,hand,h,hand-s*3,h+9,ROSE)
        drawTriangle(hand-s*8,h+4,hand+s*9,h+9,hand+s*6,h-18,INK)
        drawTriangle(hand-s*6,h+3,hand+s*7,h+6,hand+s*6,h-17,PINK)
        drawTriangle(hand+s*6,h-16,hand+s*4,h+3,hand-s*9,h-9,PALE)
        drawTriangle(hand+s*5,h-15,hand+s*2,h-3,hand-s*5,h-6,JADE)
        drawTriangle(x,y,x+s*20,y-26-bob,x+s*18,y+1,ROSE)
        drawTriangle(x,y-2,x+s*10,y-27-bob,x+s*14,y-9,PINK)
    }
    diamond(x,y+5,14,17,INK)
    diamond(x,y+6,10,13,JADE)
    drawTriangle(x-20,y-11,x+20,y-11,x,y+13,MINT)
    drawTriangle(x-12,y-11,x,y-20,x+12,y-11,PALE)
    eye(x,y-3,glow)
}

private fun RenderContext.jelly(x: Int, y: Int, t: Int, ready: Int, glow: Int) {
    for (i in -2..2) {
        val a = x+i*10
        val b = a+wave[(t+i*3) and 31]/33
        val c = b+wave[(t+9+i*3) and 31]/32
        val tip = y+38-i*i*3-ready/2
        drawTriangle(a-5,y+4,a+5,y+4,b,y+24,SEA)
        drawTriangle(b-2,y+18,b+2,y+18,c,tip,MINT)
        diamond(c,tip,2,3,PALE)
    }
    val w = 34+wave[t]/84-ready/2
    val h = y-23-ready/3
    for (s in -1..1 step 2) {
        drawTriangle(x,h,x+s*w,y+12,x,y+14,INK)
        drawTriangle(x,h,x+s*21,h+3,x+s*w,y+8,SEA)
        drawTriangle(x+s*21,h+3,x+s*(w-3),y-9,x+s*w,y+8,MINT)
        drawTriangle(x,h+2,x+s*(w-3),y+7,x,y+8,MINT)
        drawTriangle(x,h+1,x+s*12,y-6,x+s*22,y-3,PALE)
        drawTriangle(x+s*4,y-6,x+s*25,y+6,x,y+10,SEA)
    }
    for (i in -2..2) diamond(x+i*(w-6)/2,y+9,5,3,if (i == 0) glow else MINT)
    eye(x,y-3,glow)
}

private fun RenderContext.crab(x: Int, y: Int, bob: Int, aim: Int, lane: Int, glow: Int) {
    for (s in -1..1 step 2) {
        for (i in 0..2) {
            val knee = x+s*(13+8*i)
            drawTriangle(x,y+6,knee,y+5+i*2,knee+s*5,y+24,INK)
            drawTriangle(x,y+7,knee,y+4+i*2,knee+s*3,y+13,RUST)
            fillRect(knee+s*4-3,y+21,7,3,AMBER)
        }
        val u = x+s*33
        val v = if (s == aim) lane else y-4+bob
        drawTriangle(x,y+3,u,v-5,u,v+8,RUST)
        drawTriangle(u-s*8,v-7,u+s*8,v-13,u+s*12,v,AMBER)
        drawTriangle(u-s*7,v+7,u+s*10,v+9,u+s*12,v+2,RUST)
        fillRect(u-6,v-4,13,9,INK)
        fillRect(u-4,v-2,9,5,if (s == aim) glow else ROSE)
        drawTriangle(x,y+15,x+s*27,y-8,x+s*11,y-23,RUST)
        drawTriangle(x,y+12,x+s*22,y-7,x+s*7,y-16,AMBER)
        drawTriangle(x+s*11,y-10,x+s*12,y-22,x+s*18,y-7,GOLD)
    }
    fillRect(x-14,y-10,29,24,INK)
    fillRect(x-11,y-15,23,7,RUST)
    fillRect(x-12,y-16,25,3,GOLD)
    for (s in -1..1 step 2) {
        fillRect(x+s*8-5,y-6,11,5,glow)
        fillRect(x+s*8-1,y-7,3,6,INK)
    }
    for (i in -2..2) fillRect(x-1+i*4,y+3,3,8,if (i%2 == 0) AMBER else GOLD)
}

private fun RenderContext.reaper(x: Int, y: Int, top: Int, bob: Int, ready: Int, glow: Int) {
    fillRect(x-2,top,5,y-top,INK)
    for (a in y-25 downTo top step 13) {
        fillRect(x-3,a,7,6,IRIS)
        fillRect(x-1,a+1,3,4,INK)
        fillRect(x,a+5,1,8,VIOLET)
    }
    fillRect(x-13,top,27,4,IRIS)
    for (s in -1..1 step 2) {
        val hook = x+s*(26+ready/2)
        drawTriangle(x,y-19,hook,y-10,hook+s*8,y+5,IRIS)
        drawTriangle(hook-s*9,y-8,hook+s*8,y+5,hook-s*6,y+20+bob,VIOLET)
        drawTriangle(hook-s*9,y-6,hook+s*2,y+5,hook-s*6,y+20+bob,INK)
        drawTriangle(x,y,x+s*23,y-25-ready/3,x+s*17,y+9,PINK)
        drawTriangle(x,y+18,x+s*20,y-4,x+s*13,y+17,IRIS)
        drawTriangle(x,y+7,x+s*11,y+13,x+s*6,y+23,PALE)
    }
    diamond(x,y-2,20,23,INK)
    diamond(x,y-2,16,19,VIOLET)
    diamond(x,y,9,17,IRIS)
    eye(x,y-2,glow)
    diamond(x,y+14,4,8,glow)
}

private fun RenderContext.maw(x: Int, y: Int, t: Int, ready: Int, glow: Int) {
    fillRect(x-6,y+4,13,34,JADE)
    for (s in -1..1 step 2) {
        drawTriangle(x,y+37,x+s*42,y+13,x+s*26,y+37,JADE)
        drawTriangle(x,y+37,x+s*39,y+14,x+s*17,y+20,LEAF)
        drawTriangle(x,y+37,x+s*25,y+22,x+s*29,y+9,MINT)
    }
    for (i in 0..7) {
        val a = (i*4+wave[t]/128) and 31
        val dx = wave[a]
        val dy = wave[(a+8) and 31]
        val u = x+dx/14
        val v = y+dy/14
        val tip = 27+ready/2+(i%2)*4
        drawTriangle(x,y,u-dy/26,v+dx/26,u+dy/26,v-dx/26,ROSE)
        drawTriangle(u-dy/26,v+dx/26,u+dy/26,v-dx/26,
            x+dx*tip/256,y+dy*tip/256,if (i%2 == 0) PINK else AMBER)
        fillRect(u-2,v-2,5,5,GOLD)
    }
    diamond(x,y,18,17,INK)
    for (s in -1..1 step 2) for (i in -1..1) {
        val u = x+i*7
        val v = y+s*(12-i*i*3+ready/4)
        drawTriangle(u-3,v,u+3,v,u,v-s*6,PALE)
    }
    diamond(x,y,7,4,glow)
}

private fun RenderContext.owl(x: Int, y: Int, bob: Int, ready: Int, glow: Int) {
    for (s in -1..1 step 2) {
        val lift = bob*4-ready
        drawTriangle(x,y-5,x+s*45,y-17+lift,x+s*23,y+14,SEA)
        for (i in 0..3) {
            val u = x+s*(48-i*5)
            val v = y-18+i*10+lift
            drawTriangle(x+s*11,y-7+i*5,u,v,x+s*17,y+8+i*4,ICE)
            drawTriangle(u,v,u-s*13,v+3,x+s*19,y+2+i*5,PALE)
        }
        drawTriangle(x,y+4,x+s*12,y+8,x+s*7,y+27,ICE)
        drawTriangle(x,y,x+s*22,y-26,x+s*18,y+6,PALE)
        drawTriangle(x,y,x+s*14,y-16,x+s*20,y+7,ICE)
    }
    diamond(x,y,20,20,INK)
    diamond(x,y,17,17,SEA)
    for (s in -1..1 step 2) {
        val u = x+s*8
        diamond(u,y,9,9,INK)
        diamond(u,y,6,5,glow)
        fillRect(u-1,y-3,3,7,INK)
        drawTriangle(x,y-3,x+s*23,y-16,x+s*7,y-12,PALE)
    }
    drawTriangle(x-4,y+5,x+4,y+5,x,y+14,GOLD)
}
