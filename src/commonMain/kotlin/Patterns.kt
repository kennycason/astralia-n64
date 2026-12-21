package game.astralia

import kotlin.math.abs

/** One pool covers the whole encounter. Positions and speeds have eight fractional bits. */
internal class Petal {
    var px = 0
    var py = 0
    var dx = 0
    var dy = 0
    var life = 0
    var gravity = 0
    val x get() = px shr 8
    val y get() = py shr 8
}

internal val wave = intArrayOf(0,50,98,142,181,213,237,251,256,251,237,213,181,142,98,50,
        0,-50,-98,-142,-181,-213,-237,-251,-256,-251,-237,-213,-181,-142,-98,-50)

internal class Patterns {
    val hydra = Hydra()
    val petals = Array(40) { Petal() }
    var time = 0
        private set
    var health = 0
    var maximum = 1
        private set
    var x = 0
    var y = 0
    var flash = 0
    val secondPhase get() = health * 2 <= maximum

    var pressure = 0
        private set
    private var center = 0
    private var rush = 0
    var warning = 0
        private set
    var mark = 0
        private set

    fun enter(c: Chunk, body: Runner, relics: Int = 0) {
        for (p in petals) p.life = 0
        time = 0
        // Don't punish exploration or heart collection. The later fork
        // learns from victories regardless of which route was taken first.
        val cleared = (relics and 31).countOneBits()
        val depth = when (c.zone) { 0 -> 0; 1,2 -> 1; 4,5 -> 2; else -> 5 }
        pressure = if (depth == 0) 0 else maxOf(depth,cleared)
        maximum = if (c.boss) when (c.zone) {
            0 -> 12
            1 -> 25+pressure*3
            2 -> 27+pressure*3
            4 -> 37+pressure*3
            5 -> 40+pressure*3
            else -> Hydra.LIFE
        } else when {
            c.sentry -> 4+pressure/2
            c.mutation -> 2+(pressure+1)/2
            else -> 1+(pressure+1)/2
        }
        if (c.boss && c.zone == 3) hydra.reset()
        center = (body.x+if (body.x < c.x+320) 116 else -116).coerceIn(c.x+156,c.x+484)
        x = center
        y = c.y+98
        warning = 0
        rush = 0
        health = maximum
        flash = 0
    }

    fun emit(sx: Int, sy: Int, vx: Int, vy: Int, gravity: Int = 0) {
        for (p in petals) if (p.life == 0) {
            p.life = 195
            p.gravity = gravity
            p.px = sx * 256
            p.py = sy * 256
            p.dx = vx
            p.dy = vy
            return
        }
    }

    fun spoke(i: Int, speed: Int, sx: Int = x, sy: Int = y) {
        emit(sx, sy, wave[(i+8) and 31] * speed / 256, wave[i and 31] * speed / 256)
    }

    fun fan(body: Runner, width: Int, sx: Int = x, sy: Int = y) {
        val dx = body.x - sx
        val dy = body.y + body.height / 2 - sy
        val d = maxOf(abs(dx), abs(dy), 1)
        val speed = 400 + 24*pressure
        val vx = speed * dx / d
        val vy = speed * dy / d
        for (j in -width..width) emit(sx, sy, vx - j*vy/4, vy + j*vx/4)
    }

    fun drift(t: Int, ticks: Int): Int {
        val i = (t / ticks) and 31
        val start = wave[i]
        return start + (wave[(i+1) and 31]-start)*(t % ticks)/ticks
    }

    private fun guardian(c: Chunk, body: Runner) {
        // Track the player across both screens without jumping at the seam.
        val base = c.y
        val advance = (body.x-center).coerceIn(-2,2)
        if (abs(body.x-center) > 110) center = (center+advance).coerceIn(c.x+112,c.x+528)
        val delay = (if (secondPhase) 44 else 64) - 3*pressure
        warning = 0
        when (c.zone) {
            0 -> {
                x = center + drift(time,5)/4
                y = base+98 + drift(time,4)/7
                if (time > 75 && time%delay == 0) {
                    val turn = time/delay
                    for (i in 0..31 step 4) spoke(if (turn%3 == 0) i-turn else i+turn,315)
                    if (secondPhase) fan(body,0)
                }
            }
            1 -> {
                // The jellyfish rises with its curtain, then sinks to fire.
                x = center + drift(time,6)/4
                y = base+112 + drift(time+24,6)/5
                if (time > 60 && time%delay == 0) fan(body,if (secondPhase) 3 else 2)
                // Curtains alternate direction. Follow the empty column.
                if (time%78 == 0) {
                    val turn = time/78
                    val gap = turn%5-2
                    for (i in -4..4) if (i != gap) {
                        val u = body.x+i*38
                        if (u in c.x+8..c.x+632) emit(u,base+216,if (turn%2 == 0) 86 else -86,-270-pressure*20)
                    }
                    if (secondPhase) for (i in -1..1) emit(body.x+i*46,base+18,0,390)
                }
            }
            2 -> {
                // Telegraph a ground charge, race through the player and leap.
                val beat = (time-1)%150
                if (beat == 0) {
                    rush = if (x >= body.x) -1 else 1
                    mark = (body.x+rush*92).coerceIn(c.x+50,c.x+590)
                }
                if (beat < 38) {
                    warning = 38-beat
                    y = base+54
                } else if (beat < 92) {
                    x += (mark-x).coerceIn(-6,6)
                    if (beat%12 == 0) spoke(8,300)
                    if (secondPhase && beat == 70) {
                        emit(x,base+25,-670,0)
                        emit(x,base+25,670,0)
                    }
                } else {
                    val u = beat-92
                    y = base+54 + u*(58-u)/8
                    x += (center-x).coerceIn(-3,3)
                    if (beat == 118) {
                        if (time/150%2 == 0) fan(body,if (secondPhase) 3 else 2)
                        else for (i in 17..31 step 2) spoke(i,490)
                    }
                }
            }
            4 -> {
                // The rooted colony spits arcing spores, then burrows and
                // emerges near the player. Spores accelerate under gravity.
                val beat = (time-1)%144
                if (beat == 0) mark = (body.x+if (body.x < center) 84 else -84).coerceIn(c.x+60,c.x+580)
                if (beat < 36) {
                    warning = 36-beat
                    x += (mark-x).coerceIn(-6,6)
                    y = base+34
                } else {
                    y = base+44+minOf(40,beat-36,144-beat)
                    if (secondPhase && beat == 80) {
                        // A quicker aimed follow-up fills the gap below the arches.
                        fan(body,1)
                    }
                    if (beat == 58 || beat == 104) {
                        for (i in -3..3) emit(x,y,125*i + (body.x-x).coerceIn(-110,110),-abs(i)*24+if (beat == 58) 610 else 455,-15)
                    }
                }
            }
            5 -> {
                // A suspended bell marks a landing, slams and emits ground waves.
                val beat = (time-1)%148
                if (beat < 52) {
                    x += (body.x-x).coerceIn(-3,3)
                    x = x.coerceIn(c.x+48,c.x+592)
                    mark = x
                    y = base+166
                    warning = 52-beat
                } else if (beat < 68) y = base+166-(beat-52)*8
                else {
                    y = base+46+((beat-96)*3).coerceIn(0,120)
                    if (beat == 116 && secondPhase) fan(body,2)
                    if (beat == 68 || secondPhase && beat == 87) {
                        // Spawn on the rim of the bell. A direct hit on the
                        // player must not swallow the entire expanding ring.
                        for (i in (if (beat == 68) 0 else 1)..16 step 2) {
                            val u = wave[(i+8) and 31]
                            val v = wave[i]
                            emit(x+u/10,y+v/10,u*395/256,v*395/256)
                        }
                        emit(x+18,base+26,690,0)
                        emit(x-18,base+26,-690,0)
                    }
                }
            }
            3 -> {
                x = center + drift(time,8)/18
                y = base + if (hydra.exposed) 92 + drift(time,5)/7 else 58 + drift(time,7)/35
                hydra.update(this,body)
            }
        }
    }

    fun update(c: Chunk, body: Runner, frost: Boolean) {
        time++
        if (flash > 0) flash--
        if (c.boss) {
            guardian(c,body)
        } else if (c.enemy) {
            hunt(c,body)
        }
        val left = if (c.boss) c.x-160 else c.x+14
        val right = if (c.boss) c.x+800 else c.x+306
        for (p in petals) if (p.life > 0) {
            if (frost && time%4 == 0) continue
            p.px += p.dx
            p.py += p.dy
            p.dy += p.gravity
            p.life--
            if (p.x !in left..right || p.y !in c.y+16..c.y+237) p.life = 0
        }
    }

    private fun hunt(c: Chunk, body: Runner) {
        val period = 144-pressure*6 + c.variant%3*6
        val cycle = (time-1)/period
        val beat = (time-1)%period
        warning = 0
        if (c.sentry) {
            x = enemyX(c,time)
            y = enemyY(c,time)
            val first = 62-pressure*7
            if (beat == first || beat == first+28) {
                for (a in 0..31 step 4) spoke(a+cycle+if (beat == first) 0 else 2,290+pressure*32)
                if (pressure >= 3 && beat == first+28) fan(body,0)
            }
            return
        }
        if (c.mutation) {
            alternate(c,body,beat,cycle)
            return
        }
        when (c.zone) {
            0 -> {
                // Flutter, mark the floor, dive and climb back out.
                if (beat < 42) {
                    x = enemyX(c,time)
                    y = enemyY(c,time)
                    mark = body.x.coerceIn(c.x+34,c.x+286)
                } else if (beat < 68) warning = 68-beat
                else {
                    x += (if (beat < 101) mark-x else enemyX(c,time)-x).coerceIn(-5,5)
                    y += (if (beat < 101) c.y+33-y else enemyY(c,time)-y).coerceIn(-3,3)
                }
            }
            1 -> {
                // Two offset fans from the tips of a ray.
                x = enemyX(c,time)
                y = enemyY(c,time)
                val first = 52-6*pressure
                if (beat == first || beat == first+38)
                    fan(body,if (pressure >= 3 && beat == first) 2 else 1,x+if (beat == first) -17 else 17,y)
            }
            2 -> {
                x = enemyX(c,time)
                y = enemyY(c,time)
                if (beat == 52-5*pressure || beat == 83) {
                    emit(x,c.y+24,-540,0)
                    emit(x,c.y+24,540,0)
                }
            }
            3 -> {
                x = enemyX(c,time)
                y = enemyY(c,time)
                if (beat in 26..92 && beat%13 == 0) fan(body,if (beat == 65) 1 else 0)
            }
            4 -> {
                x = enemyX(c,time)
                y = enemyY(c,time)
                if (beat == 50-5*pressure || pressure >= 3 && beat == 86)
                    for (i in -2..2) emit(x,y,i*154,520-abs(i)*40,-12)
            }
            else -> {
                // The icicle follows, locks its column, then drops a trident.
                if (beat == 0) x = enemyX(c,time)
                if (beat < 45) x += (body.x.coerceIn(c.x+52,c.x+268)-x).coerceIn(-2,2)
                y = enemyY(c,time)
                mark = x
                if (beat in 45..68) warning = 69-beat
                if (beat == 69) for (i in -1..1) emit(x,y,i*124,-415,-5)
            }
        }
    }

    // The crested species have their own silhouettes, patrols and attacks.
    // Each volley evolves on subsequent passes, with no per-tick RNG.
    private fun alternate(c: Chunk, b: Runner, beat: Int, cycle: Int) {
        val side = if ((cycle+c.variant)%2 == 0) 1 else -1
        val first = 58-6*pressure
        val floor = c.y+16
        if (c.zone == 0) {
            // Seed skimmer: bank at the side, fire, then swoop.
            val u = (beat-91).coerceIn(-24,24)
            val target = c.centerX+side*u*4
            if (time == 1) x = enemyX(c,0)
            x += (target-x).coerceIn(-5,5)
            y = floor+22+u*u/7
            if (beat == first) fan(b,0)
            return
        }
        x = enemyX(c,time)
        y = enemyY(c,time)
        when (c.zone) {
            1 -> { // Nautilus: counter-rotating wheels.
                if (beat == first || beat == first+29)
                    for (i in 0..31 step 4) spoke(i+cycle*3+if (beat == first) 0 else 2,340+pressure*20)
            }
            2 -> { // Kiln hopper: lob cinders over the ground lane.
                if (beat == first || beat == first+44)
                    for (i in 1..4) emit(x,y,(if (b.x < x) -1 else 1)*i*119,580-i*50,-12)
            }
            3 -> { // Loom spider: mark a gap in a descending lattice.
                if (beat == 0 || beat == 61) mark = b.x.coerceIn(c.x+80,c.x+240)
                val phase = beat%61
                if (phase < 23) warning = 23-phase
                if (phase == 23) for (i in -4..4) if (i != side)
                    emit(mark+i*34,c.y+211,-side*48,-568)
                if (beat == 51 || beat == 101) fan(b,1)
            }
            4 -> { // Bladder: two staggered low arcs, then an aimed thorn.
                if (beat == first || beat == first+22) {
                    val bias = if (beat == first) side else -side
                    for (i in -2..2) emit(x,y,i*132+bias*64,326-36*abs(i),-10)
                }
                if (beat == first+56) fan(b,0)
            }
            5 -> { // Ice mirror: descending sheets alternate with a cross.
                if (beat == first || beat == first+33) {
                    val bias = if (beat == first) side else -side
                    for (i in -2..2) emit(x,y,i*147+bias*68,-336,-6)
                }
                if (beat == first+68) for (j in 0..31 step 8) spoke(j+cycle*3,480)
            }
        }
    }

    fun enemyX(c: Chunk, t: Int) = c.centerX + when {
        c.mutation -> drift(t+c.variant*9,4)/3
        c.sentry -> drift(t,6)/6
        else -> drift(t,if (c.zone == 2) 3 else 6)/3
    }

    fun enemyY(c: Chunk, t: Int) = c.y + if (c.mutation) when (c.zone) {
        0 -> 106+drift(t,6)/10
        2 -> 33+abs(drift(t,3))/4
        4 -> 79+drift(t,4)/5
        5 -> 153+drift(t,5)/9
        else -> 121+drift(t,5)/6
    } else if (c.sentry) 104+drift(t,5)/8 else when (c.zone) {
        0 -> 94 + drift(t,4) / 9
        1 -> 102 + drift(t,3) / 5
        4 -> 45 + maxOf(0,drift(t,6)/3)
        5 -> 138 + drift(t,8)/4
        2 -> 31 + maxOf(0, drift(t,4) / 7)
        else -> 92 + drift(t,5) / 5
    }
}
