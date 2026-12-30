package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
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

internal fun Astra.scatter(c: Chunk, i: Int) {
    explored = true
    c.wisps = c.wisps and (1 shl i).inv()
    explode(c.wispX(i,tick),c.wispY(i,tick),c.zone)
}

internal fun Astra.drawWisps(r: RenderContext, c: Chunk) {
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
        val trailX = IntArray(9)
        val trailY = IntArray(9)
        var impact = 0
        var hitX = 0
        var hitY = 0

        fun launch(g: Astra, slot: Int, side: Int) {
            val y = if (g.body.crouched) g.palm else g.palm+7
            // Lift clear of the main shot, fanning outward from the shoulder.
            val vx = if (side == 0) g.aim.x/2 else side*(52+slot*22)
            val vy = when {
                side == 0 -> g.aim.y/2
                g.body.crouched -> 0
                else -> 130-slot*41
            }
            bolt.fire(g.body.x,y,vx,vy,SEEKING,flight=FLIGHT)
            trailX.fill(bolt.x)
            trailY.fill(bolt.y)
        }

        fun step(g: Astra) {
            if (impact > 0) impact--
            if (bolt.life == 0) return
            val c = cell
            if (c != null && bolt.life <= FLIGHT-5) bolt.steer(x(g,c),y(g,c))
            val index = (FLIGHT-bolt.life)%trailX.size
            trailX[index] = bolt.x
            trailY[index] = bolt.y
            bolt.advance(g)
            if (bolt.life == 0 && !g.complete) {
                hitX = bolt.x
                hitY = bolt.y
                impact = 13
            }
            if (cell == null && (abs(bolt.x-g.cameraX) > 206 || abs(bolt.y-g.cameraY) > 166))
                bolt.life = 0
        }

        fun x(g: Astra, c: Chunk) = when {
            part < 0 -> g.enemyX(c)
            c.boss -> g.fight.hydra.x[part]
            else -> c.wispX(part,g.tick)
        }
        fun y(g: Astra, c: Chunk) = when {
            part < 0 -> g.enemyY(c)
            c.boss -> g.fight.hydra.y[part]
            else -> c.wispY(part,g.tick)
        }
        fun valid(g: Astra, c: Chunk) = when {
            c.boss -> g.inBattle && g.target === c && (part < 0 || g.fight.hydra.hp[part] > 0)
            part < 0 -> c.enemy && !c.shielded
            else -> c.wisps and (1 shl part) != 0
        }
    }

    companion object { const val FLIGHT = 78 }
    private val locks = Array(4) { Lock() }
    private var cooldown = 0
    val active get() = locks.count { it.bolt.life > 0 }
    fun clear() {
        cooldown = 0
        for (lock in locks) {
            lock.bolt.life = 0
            lock.cell = null
            lock.impact = 0
        }
    }

    private fun acquire(g: Astra, c: Chunk, part: Int, launch: Boolean) {
        var slot = -1
        for (i in 0 until g.missileCount) {
            val lock = locks[i]
            if (lock.bolt.life == 0) {
                if (slot < 0 && launch) slot = i
            } else if (lock.cell === c && lock.part == part) return
            else if (lock.cell == null) slot = i
        }
        if (slot < 0) return
        val lock = locks[slot]
        lock.part = part
        val x = lock.x(g,c)
        val y = lock.y(g,c)
        if (abs(x-g.cameraX) > 163 || abs(y-g.cameraY) > 122) return
        lock.cell = c
        if (lock.bolt.life == 0) {
            lock.launch(g,slot,if (x >= g.body.x) 1 else -1)
            cooldown = 38
        }
    }

    fun update(g: Astra) {
        if (cooldown > 0) cooldown--
        val launch = g.firing && cooldown == 0
        var searching = false
        for (lock in locks) if (lock.bolt.life > 0) {
            val c = lock.cell
            if (c == null || !lock.valid(g,c)) {
                // The beam can beat a rocket to its target. Keep flying and
                // pick up the next visible enemy, even after B is released.
                lock.cell = null
                searching = true
            }
        }
        if (launch || searching) {
            val h = g.fight.hydra
            if (g.inBattle) {
                if (g.hydraBattle && !h.exposed) {
                    for (i in 0..2) if (h.hp[i] > 0) acquire(g,g.target,i,launch)
                } else acquire(g,g.target,-1,launch)
            } else {
                g.window.update(g.world,g.here,g.cameraX,g.cameraY)
                g.world.visit(g.cameraX-160,g.cameraY-120,g.cameraX+159,g.cameraY+119) { c ->
                    if (!g.window.shows(c)) return@visit
                    if (c.enemy && !c.shielded) acquire(g,c,-1,launch)
                    for (i in 0..2) if (c.wisps and (1 shl i) != 0) acquire(g,c,i,launch)
                }
            }
            // Show the attachment even on the first test shot in an empty
            // reward room. Only one rocket scouts ahead without a lock.
            if (launch && active == 0) {
                locks[0].cell = null
                locks[0].launch(g,0,0)
                cooldown = 38
            }
        }
        for (lock in locks) lock.step(g)
    }

    fun draw(r: RenderContext, cx: Int, cy: Int) {
        for (lock in locks) {
            if (lock.impact > 0) {
                val x = 160+lock.hitX-cx
                val y = cy+120-lock.hitY
                val d = 4+(13-lock.impact)*2
                if (lock.impact > 6) r.drawStar(x,y,lock.impact+3,PALE)
                for (i in 0..31 step 4) r.fillRect(x+wave[i]*d/256-1,y+wave[(i+8) and 31]*d/256-1,3,3,MINT)
            }
            val b = lock.bolt
            if (b.life == 0) continue
            val x = 160+b.x-cx
            val y = cy+120-b.y
            if (x !in -52..372 || y !in -52..292) continue
            val age = FLIGHT-b.life
            // Preserve the missile and its target over a busy sky.
            val trail = if (r.commandCount > 300) 3 else 8
            for (i in minOf(trail,age) downTo 1) {
                val index = (age-i)%lock.trailX.size
                val size = 5-i/2
                val tint = if (i > 5) VIOLET else if (i > 2) MINT else GOLD
                r.fillRect(160+lock.trailX[index]-cx-size/2,cy+120-lock.trailY[index]-size/2,size,size,tint)
            }
            val length = maxOf(1,abs(b.dx),abs(b.dy))
            val u = b.dx*10/length
            val v = -b.dy*10/length
            // A dark outline, two fins, a white fuselage and a gold nose
            // stay legible against the rainbow and the wider Ripple arc.
            r.drawTriangle(x+u,y+v,x-u-v/2,y-v+u/2,x-u+v/2,y-v-u/2,INK)
            for (d in -1..1 step 2) {
                r.drawTriangle(x,y,x-u-v*d*3/4,y-v+u*d*3/4,x-u/2,y-v/2,MINT)
            }
            r.drawTriangle(x+u,y+v,x-u/2-v/3,y-v/2+u/3,x-u/2+v/3,y-v/2-u/3,PALE)
            r.fillRect(x+u/2-2,y+v/2-2,4,4,GOLD)
        }
    }
}

internal fun RenderContext.beamTrail(b: Bolt, x: Int, y: Int) {
    val u = b.dx
    val v = -b.dy
    when (b.kind) {
        Relic.HOLY -> {
            for (i in 0..2) {
                val d = 8+i*9
                val hue = if (i == 0) GOLD else if (i == 1) PINK else MINT
                drawTriangle(x-u*d/256+v/64,y-v*d/256-u/64,x-u*d/256-v/64,y-v*d/256+u/64,
                    x-u*(d+13)/256,y-v*(d+13)/256,hue)
            }
            val dx = wave[(b.life*2) and 31]/26
            val dy = wave[(b.life*2+8) and 31]/26
            for (s in -1..1 step 2) {
                drawLine(x+dx*s,y+dy*s,x+dy,y-dx,GOLD)
                drawLine(x+dx*s,y+dy*s,x-dy,y+dx,GOLD)
                fillRect(x+dx*s-1,y+dy*s-1,3,3,PALE)
            }
        }
        Relic.RIPPLE -> {
            // The orbit expands with the actual damage radius. A narrow
            // forward axis makes the near and far sides trade places.
            val radius = b.radius
            val angle = (b.life*2) and 31
            for (i in 0..31 step 4) {
                val a = (angle+i) and 31
                val k = (a+4) and 31
                val side = wave[a]*radius/256
                val next = wave[k]*radius/256
                val depth = wave[(a+8) and 31]*radius/512
                val ahead = wave[(k+8) and 31]*radius/512
                val sx = x+(u*depth-v*side)/256
                val sy = y+(v*depth+u*side)/256
                val tx = x+(u*ahead-v*next)/256
                val ty = y+(v*ahead+u*next)/256
                drawLine(sx,sy,tx,ty,if (depth < 0) VIOLET else MINT)
                if (i%8 == 0) {
                    projectile(sx,sy,if (i%16 == 0) 18 else 16)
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
            val tint = when {
                b.power >= 4 -> GOLD
                i <= b.power -> PALE
                else -> VIOLET
            }
            drawTriangle(sx+v/54,sy-u/54,sx-v/54,sy+u/54,sx-u/44,sy-v/44,tint)
        }
    }
}
