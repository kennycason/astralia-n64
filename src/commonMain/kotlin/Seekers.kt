package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

internal const val SEEKING = 128

// Each bit is a separate, persistent little flier. Their shared clock
// lets an adjacent room simulate the exact same positions for incoming shots.
internal fun Chunk.wispX(i: Int, tick: Int) =
    centerX+(i-1)*81+wave[(tick/6+i*9+variant) and 31]/6

internal fun Chunk.wispY(i: Int, tick: Int): Int {
    val t = (tick+i*69+variant*17) and 255
    val dive = (64-abs(t-128)).coerceAtLeast(0)
    return y+35+(64-dive)*(if (i == 1) 2 else 1)+wave[(tick/5+i*6) and 31]/32
}

internal fun Astralia.scatter(c: Chunk, i: Int) {
    c.wisps = c.wisps and (1 shl i).inv()
    explode(c.wispX(i,tick),c.wispY(i,tick),c.zone)
}

internal fun Astralia.drawWisps(r: RenderContext, c: Chunk) {
    for (i in 0..2) if (c.wisps and (1 shl i) != 0) {
        val x = c.wispX(i,tick)+160-cameraX
        val y = cameraY+120-c.wispY(i,tick)
        if (x !in -16..336 || y !in -12..252) continue
        val flap = wave[(tick*2+i*8) and 31]/31
        for (d in -1..1 step 2) {
            r.drawTriangle(x,y+7,x+d*8,y-4,x,y-8,INK)
            r.drawTriangle(x+d*4,y-4,x+d*14,y-4+flap,x+d*5,y+3,Atlas.colors[c.zone])
        }
        r.fillRect(x-4,y-3,9,4,if (c.zone == 3) PINK else GOLD)
        r.fillRect(x-1,y-3,3,3,PALE)
    }
}

internal class MissileRack {
    private class Lock {
        val bolt = Bolt()
        var cell: Chunk? = null
        var part = -1
        fun x(g: Astralia, c: Chunk) = when {
            part < 0 -> g.enemyX(c)
            c.boss -> g.fight.hydra.x[part]
            else -> c.wispX(part,g.tick)
        }
        fun y(g: Astralia, c: Chunk) = when {
            part < 0 -> g.enemyY(c)
            c.boss -> g.fight.hydra.y[part]
            else -> c.wispY(part,g.tick)
        }
        fun valid(g: Astralia, c: Chunk) = when {
            c.boss -> g.inBattle && g.target === c && (part < 0 || g.fight.hydra.hp[part] > 0)
            part < 0 -> c.enemy
            else -> c.wisps and (1 shl part) != 0
        }
    }

    private val locks = Array(4) { Lock() }
    private var cooldown = 0
    val active get() = locks.count { it.bolt.life > 0 }
    fun clear() {
        cooldown = 0
        for (lock in locks) lock.bolt.life = 0
    }

    private fun acquire(g: Astralia, c: Chunk, part: Int) {
        val n = g.missileCount
        var slot = -1
        for (i in 0 until n) {
            val lock = locks[i]
            if (lock.bolt.life == 0) {
                if (slot == -1) slot = i
            } else if (lock.cell === c && lock.part == part) return
        }
        if (slot < 0) return
        val lock = locks[slot]
        lock.cell = c
        lock.part = part
        val x = lock.x(g,c)
        val y = lock.y(g,c)
        if (abs(x-g.cameraX) > 163 || abs(y-g.cameraY) > 122) return
        val side = if (x >= g.body.x) 1 else -1
        lock.bolt.fire(g.body.x,g.palm,side*(100+slot*18),145-slot*72,SEEKING)
        lock.bolt.life = 58
        cooldown = 46
    }

    fun update(g: Astralia) {
        if (cooldown > 0) cooldown--
        if (g.firing && cooldown == 0) {
            val h = g.fight.hydra
            if (g.inBattle) {
                if (g.hydraBattle && !h.exposed) {
                    for (i in 0..2) if (h.hp[i] > 0) acquire(g,g.target,i)
                } else acquire(g,g.target,-1)
            } else {
                g.window.update(g.world,g.here,g.cameraX,g.cameraY)
                g.world.visit(g.cameraX-160,g.cameraY-120,g.cameraX+159,g.cameraY+119) { c ->
                    if (!g.window.shows(c)) return@visit
                    if (c.enemy) acquire(g,c,-1)
                    for (i in 0..2) if (c.wisps and (1 shl i) != 0) acquire(g,c,i)
                }
            }
        }
        for (lock in locks) {
            val b = lock.bolt
            if (b.life <= 0) continue
            val c = lock.cell ?: continue
            if (!lock.valid(g,c)) {
                b.life = 0
                continue
            }
            b.steer(lock.x(g,c),lock.y(g,c))
            b.advance(g)
        }
    }

    fun draw(r: RenderContext, cx: Int, cy: Int) {
        for (lock in locks) {
            val b = lock.bolt
            if (b.life == 0) continue
            val x = 160+b.x-cx
            val y = cy+120-b.y
            val dx = b.dx/24
            val dy = -b.dy/24
            r.drawTriangle(x-dy/2,y+dx/2,x+dy/2,y-dx/2,x-2*dx,y-2*dy,PINK)
            r.drawTriangle(x-dy/2,y+dx/2,x+dy/2,y-dx/2,x+dx,y+dy,PALE)
            r.fillRect(x-1,y-1,3,3,GOLD)
        }
    }
}

internal fun RenderContext.beamTrail(b: Bolt, x: Int, y: Int) {
    val u = b.dx
    val v = -b.dy
    when (b.kind) {
        Relic.RIPPLE -> {
            // Two swept crescents, oriented perpendicular to the shot.
            for (i in 0..1) {
                val sx = x-u*i/20
                val sy = y-v*i/20
                val color = if (i == 0) 0xff5a42ff.toInt() else 0xffffad36.toInt()
                val radius = b.radius-i*3
                for (d in -1..1 step 2) {
                    val ax = sx-(v*d*radius+u*radius)/256
                    val ay = sy+(u*d*radius-v*radius)/256
                    val mx = sx-(v*d*radius*2+u*radius)/768
                    val my = sy+(u*d*radius*2-v*radius)/768
                    drawTriangle(sx,sy,sx-u/42,sy-v/42,mx,my,color)
                    drawTriangle(mx,my,mx-u/64,my-v/64,ax,ay,color)
                    drawTriangle(mx,my,mx-u/64,my-v/64,sx-u/42,sy-v/42,color)
                    fillRect(mx-1,my-1,3,3,PALE)
                }
            }
        }
        Relic.PRISM -> for (d in -1..1) {
            val sx = x-v*d/38
            val sy = y+u*d/38
            drawTriangle(x,y,sx-u/14-v/82,sy-v/14+u/82,sx-u/8,sy-v/8,if (d < 0) PINK else if (d > 0) MINT else PALE)
        }
        Relic.ORBIT -> {
            val a = (b.life*3) and 31
            fillRect(x+wave[a]/42-1,y+wave[(a+8) and 31]/42-1,3,3,GOLD)
            fillRect(x-wave[a]/42-1,y-wave[(a+8) and 31]/42-1,3,3,PINK)
        }
        Relic.ECHO -> for (i in 1..3) {
            val sx = x-u*i/31
            val sy = y-v*i/31
            drawTriangle(sx+v/54,sy-u/54,sx-v/54,sy+u/54,sx-u/44,sy-v/44,if (i == 1) PALE else VIOLET)
        }
    }
}
