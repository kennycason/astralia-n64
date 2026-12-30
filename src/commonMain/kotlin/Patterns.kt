package game.astra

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
    companion object {
        const val REST = 60
        const val PHASE_BREAK = 120
    }
    // Only the attack script waits. In-flight shots and marked lanes
    // finish at their normal speed, and the player can move and fire.
    var patternTick = -1
        private set
    var recovery = 0
        private set
    var phaseTicks = 0
        private set

    val restTicks get() = REST-4*pressure
    fun recover() { recovery = restTicks }

    fun changePhase(zone: Int) {
        phaseTicks = PHASE_BREAK
        recovery = 0
        bodyAttack = false
        warning = 0
        windup = 0
        for (p in petals) p.life = 0
        laser.clear()
        hazard.clear()
        // Start with a complete tell, never midway through a charge.
        val length = if (zone == 0) 540 else 180
        patternTick = (patternTick/length+1)*length-1
    }

    val hydra = Hydra()
    val petals = Array(40) { Petal() }
    var launched = false
        private set
    var time = 0
        private set
    var health = 0
    var maximum = 1
        private set
    var x = 0
    var y = 0
    var flash = 0
    val transcendent get() = health*4 <= maximum
    val secondPhase get() = health * 2 <= maximum

    var pressure = 0
        private set
    private var center = 0
    private var flank = 1
    var bodyAttack = false
        private set
    val laser = Laser()
    val hazard = GuardianHazard()
    var hard = false
    var windup = 0
    var warning = 0
        private set
    var mark = 0
        private set
    var markY = 0
        private set
    var trapX = 0
        private set
    var trapAge = -1
        private set

    fun pressureFor(c: Chunk, relics: Int): Int {
        // Don't punish exploration or heart collection. The later fork
        // learns from victories regardless of which route was taken first.
        val cleared = (relics and 31).countOneBits()
        val depth = when (c.zone) { 0 -> 0; 1,2 -> 1; 4,5 -> 2; else -> 5 }
        return if (depth == 0) 0 else maxOf(depth,cleared)+(if (hard) 1 else 0)
    }

    fun enemyLife(c: Chunk, relics: Int): Int {
        val level = pressureFor(c,relics)
        val medium = c.medium
        val base = when {
            c.archangel -> 18
            c.cosmic -> if (c.choir == WHEEL) 6 else 4
            medium != null -> medium.life + if (c.zone == 0) 0 else 2
            c.sunblade -> 5
            c.sentry -> 4
            c.mutation -> 2
            else -> 1
        }
        val guard = if (c.trial) 4+level else 0
        val life = base+level+level/2+guard+if (hard) 1 else 0
        return if (medium != null || c.trial) life+(life+1)/2 else life
    }

    fun enter(c: Chunk, body: Runner, relics: Int = 0) {
        for (p in petals) p.life = 0
        time = 0
        patternTick = -1
        recovery = 0
        phaseTicks = 0
        pressure = pressureFor(c,relics)
        maximum = if (c.boss) {
            val life = when (c.zone) {
                0 -> 42
                1 -> 78+pressure*12
                2 -> 84+pressure*12
                4 -> 144+pressure*18
                5 -> 150+pressure*18
                Empyrean.ZONE -> 324
                else -> Hydra.LIFE
            }
            if (hard) life+life/5 else life
        } else enemyLife(c,relics)
        if (c.boss && c.zone == 3) hydra.reset(hard)
        bodyAttack = false
        flank = if (body.x < c.x+320) 1 else -1
        center = if (c.boss && c.zone == 0) body.x+flank*102
            else (body.x+flank*116).coerceIn(c.x+156,c.x+484)
        x = center
        y = c.y+98
        mark = 0
        markY = 0
        trapAge = -1
        warning = 0
        laser.clear()
        hazard.clear()
        windup = 0
        health = if (c.enemy) maximum-c.wounds else maximum
        flash = 0
    }

    fun emit(sx: Int, sy: Int, vx: Int, vy: Int, gravity: Int = 0) {
        for (p in petals) if (p.life == 0) {
            launched = true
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
        val speed = 400 + 40*pressure
        val vx = speed * dx / d
        val vy = speed * dy / d
        for (j in -width..width) emit(sx, sy, vx - j*vy/4, vy + j*vx/4)
    }

    fun drift(t: Int, ticks: Int): Int {
        val i = (t / ticks) and 31
        val start = wave[i]
        return start + (wave[(i+1) and 31]-start)*(t % ticks)/ticks
    }

    // A beam gets its own dodge window, including when a previous volley is
    // still in flight on the far side of the hall.
    fun beam(c: Chunk, vertical: Boolean, at: Int) {
        for (p in petals) p.life = 0
        laser.lock(c,vertical,at)
    }

    fun special(kind: GuardianAttack, c: Chunk, at: Int) {
        for (p in petals) p.life = 0
        hazard.start(kind,c,at,secondPhase || pressure >= 3 || hard)
    }

    private fun lantern(c: Chunk, body: Runner) {
        // Start in reach of a planted diagonal. After the second volley,
        // glide down into the path of ordinary horizontal shots.
        val beat = patternTick%540
        val low = minOf(beat-314,490-beat).coerceIn(0,38)
        if (body.x < c.x+100) flank = 1
        else if (body.x > c.x+540) flank = -1
        else if ((body.x-center)*flank > 16) flank = -flank
        val perch = (body.x+flank*(102+low/2)).coerceIn(c.x+64,c.x+576)
        center += (perch-center).coerceIn(-2,2)
        x = center+drift(patternTick,7)/12
        y = c.y+134-low*2+drift(patternTick,5)/(12+low)
        // Single shot, low sweep, another volley, then a fixed column.
        // The two different pauses leave time to land and reorient.
        when (beat) {
            in 22..51 -> windup = beat-21
            52 -> fan(body,0)
            176 -> beam(c,false,c.y+if (secondPhase && patternTick/540%2 == 1) 49 else 31)
            in 266..295 -> windup = beat-265
            296 -> fan(body,if (secondPhase) 1 else 0)
            412 -> beam(c,true,body.x)
            236, 472 -> recover()
        }
    }

    private fun guardian(c: Chunk, body: Runner) {
        warning = 0
        windup = 0
        bodyAttack = false
        if (c.cosmic) return witness(c,body)
        if (c.zone == 0) return lantern(c,body)
        // Track the player across both screens without jumping at the seam.
        val base = c.y
        val advance = (body.x-center).coerceIn(-2,2)
        if (abs(body.x-center) > 110) center = (center+advance).coerceIn(c.x+112,c.x+528)
        val turn = patternTick/180
        val beat = patternTick%180
        val variation = (secondPhase || hard) && turn%2 == 1
        when (c.zone) {
            1 -> {
                // Surface, light a fixed geyser lane, then dive away from it.
                if (beat == 12+24*(turn%2)) {
                    special(if (variation) GuardianAttack.SURF else GuardianAttack.GEYSERS,c,body.x)
                }
                val side = if (turn%2 == 0) 1 else -1
                // Exactly half a sine in 180 ticks, so alternating sides meet.
                x = center + side*drift(beat*4,45)/4
                y = base+136 - (beat-68).coerceIn(0,36)*2 + (beat-144).coerceAtLeast(0)*2
                if (beat in 98..127) windup = beat-97
                if (beat == 128) fan(body,if (secondPhase || pressure >= 3) 2 else 1)
                if (beat in 134..155) windup = beat-133
                if (beat == 156) fan(body,0)
                if (beat == 97 || beat == 128 || beat == 179) recover()
            }
            2 -> {
                if (beat == 103 || beat == 179) recover()
                // Commit to the marked end of the run before lowering the antlers.
                if (beat == 0) {
                    val direction = if (x >= body.x) -1 else 1
                    mark = (body.x+direction*92).coerceIn(c.x+42,c.x+598).coerceIn(x-348,x+348)
                }
                y = base+49
                when {
                    beat < 46 -> warning = 46-beat
                    beat < 104 -> {
                        if (beat == 46) for (shot in petals) shot.life = 0
                        bodyAttack = x != mark
                        x += (mark-x).coerceIn(-6,6)
                    }
                    beat < 168 -> {
                        val u = beat-104
                        y += u*(64-u)/9
                        x += (center-x).coerceIn(-3,3)
                        // The staggered landing hurls a wave along the floor.
                        if (turn%2 == 1) {
                            val attack = if (variation && turn%4 == 3) GuardianAttack.ANTLERS else GuardianAttack.FAULT
                            if (u == 0) special(attack,c,body.x+if (body.x < center) 52 else -52)
                        } else {
                            if (u in 4..33) windup = u-3
                            if (u == 34) fan(body,if (secondPhase || pressure >= 3) 2 else 1)
                            if (secondPhase) {
                                if (u == 34) recover()
                                if (u in 35..56) windup = u-34
                                if (u == 57) fan(body,0)
                            }
                        }
                    }
                }
            }
            4 -> {
                // Drift to a new root and throw one arch. Leave room beneath it.
                if (beat == 0) mark = (body.x+if (body.x < center) 92 else -92).coerceIn(c.x+60,c.x+580)
                if (beat < 46) {
                    warning = 46-beat
                    x += (mark-x).coerceIn(-4,4)
                }
                y = base+83 + drift(patternTick,6)/12
                if (beat in 25..54) windup = beat-24
                if (beat == 55) {
                    val bias = (body.x-x).coerceIn(-145,145)
                    val width = if (secondPhase || pressure >= 3) 2 else 1
                    for (i in -width..width) emit(x,y,bias+176*i,350-abs(i)*37,-22)
                }
                if (secondPhase || pressure > 2) {
                    if (beat == 55) recover()
                    if (beat in 56..77) windup = beat-55
                    if (beat == 78) {
                        // Retire the last falling spores before the aimed reply.
                        for (p in petals) p.life = 0
                        fan(body,if (secondPhase) 1 else 0)
                    }
                }
                if (beat == 94 || beat == 179) recover()
                if (beat == 115) special(if (variation) GuardianAttack.CANOPY else GuardianAttack.SPORES,c,body.x)
            }
            5 -> {
                // Track briefly, then give the player a full stationary tell.
                if (beat < 30) x = (x+(body.x-x).coerceIn(-3,3)).coerceIn(c.x+48,c.x+592)
                mark = x
                if (beat <= 70) warning = 71-beat
                // Two outward chimes bracket the marked lane. They expire
                // before the slam, leaving the floor clear for the jump.
                if (beat == 30 && (secondPhase || pressure >= 3)) {
                    for (s in -1..1 step 2) emit(x+s*26,y-14,s*420,-940)
                }
                if (beat == 71) for (p in petals) p.life = 0
                bodyAttack = beat in 71..85
                y = base+166 - (beat-70).coerceIn(0,15)*8 + (beat-115).coerceIn(0,40)*3
                if (beat == 85) {
                    for (d in -1..1 step 2) {
                        emit(x+d*24,base+26,d*630,0)
                        if (secondPhase || pressure >= 3) emit(x+d*24,base+26,d*445,0)
                        // A slower trailing note punishes a short hop.
                        if (secondPhase) emit(x+d*24,base+26,d*290,0)
                    }
                }
                if (beat == 100 || beat == 179) recover()
                // The chime pulls a set of icicles loose above marked lanes.
                if (beat == 113) special(if (variation) GuardianAttack.CHIMES else GuardianAttack.ICE,c,body.x)
            }
            3 -> {
                if (hydra.exposed) {
                    // Glide out of the broken necks and weave across the arena.
                    // Keep the eye in frame and hold still during recovery.
                    val goal = center+drift(patternTick,6)/4
                    x += (goal-x).coerceIn(-3,3)
                    y += (base+108+drift(patternTick,5)/6-y).coerceIn(-3,3)
                } else {
                    x = center+drift(patternTick,8)/18
                    y = base+58+drift(patternTick,7)/35
                }
                hydra.update(this,c,body)
            }
        }
    }

    fun update(c: Chunk, body: Runner, frost: Boolean) {
        time++
        launched = false
        laser.step()
        hazard.step()
        if (flash > 0) flash--
        if (c.boss) {
            if (c.zone == 3) for (i in 0..2) if (hydra.flash[i] > 0) hydra.flash[i]--
            when {
                phaseTicks > 0 -> phaseTicks -= 1
                recovery > 0 -> {
                    recovery--
                    bodyAttack = false
                    warning = 0
                    windup = 0
                }
                else -> {
                    patternTick++
                    guardian(c,body)
                }
            }
        } else if (c.enemy) {
            if (c.trial) {
                // Mark the previous footing, never track through the tell.
                // The spike retracts before the first patrol strike.
                val medium = c.medium
                val cycle = if (medium == null) bladePeriod else medium.cycle
                trapAge = (time-1)%cycle
                if (trapAge == 0) trapX = body.x.coerceIn(c.x+26,c.x+294)
            }
            hunt(c,body)
        }
        val left = c.x+14
        val right = c.x+if (c.boss) 626 else 306
        for (p in petals) if (p.life > 0) {
            if (frost && time%4 == 0) continue
            if (c.sunblade) {
                val t = BLADE_FLIGHT-p.life+1
                p.px = bladeX(x,mark,t)*256
                p.py = bladeY(y,markY,t)*256
            } else {
                p.px += p.dx
                p.py += p.dy
                p.dy += p.gravity
            }
            p.life--
            if (p.x !in left..right || p.y !in c.y+16..c.y+(if (c.boss) 224 else 237)) p.life = 0
        }
    }

    private val bladePeriod get() = 208-5*pressure

    private fun choirAttack(c: Chunk, body: Runner) {
        val period = if (c.archangel) 94 else if (hard) 102 else 126
        val beat = (time-1)%period
        val cycle = (time-1)/period
        warning = if (beat in 25..47) 48-beat else 0
        x = enemyX(c,time)
        y = enemyY(c,time)
        if (c.archangel && beat == 69) fan(body,1)
        when (c.choir) {
            SERAPH -> if (beat == 48) fan(body,1)
            WHEEL -> if (beat == 48 || beat == 77) {
                for (i in 0..31 step 4) spoke(i+cycle+if (beat == 48) 0 else 2,410)
            }
            CANTOR -> {
                if (beat == 25) mark = body.x
                if (beat in 48..80 && beat%8 == 0) {
                    val side = beat/8-8
                    emit(x,y,(mark-x).coerceIn(-140,140)*3+side*152,345-abs(side)*98,-22)
                }
            }
        }
    }

    private fun hunt(c: Chunk, body: Runner) {
        if (c.cosmic) return choirAttack(c,body)
        val medium = c.medium
        if (medium != null) return patrol(medium,c,body)
        val period = 144-pressure*8 + c.variant%3*6
        val cycle = (time-1)/period
        val beat = (time-1)%period
        warning = 0
        if (c.sunblade) {
            x = c.centerX
            y = c.y+108
            // Lock before throwing. Even with Frost, the blade returns
            // before the next windup. The second cut passes above a crouch.
            val turn = bladePeriod
            val frame = (time-1)%turn
            val lock = 22-pressure*2
            if (frame == lock) {
                mark = body.x.coerceIn(c.x+23,c.x+297)
                markY = if (body.y > c.y+42) minOf(c.y+200,body.y+body.height/2)
                    else c.y+if ((time-1)/turn%2 == 0) 30 else 50
            }
            if (frame in lock until lock+34) warning = lock+34-frame
            if (frame == lock+34) {
                // Exactly one blade per duel. The path below uses the
                // remaining flight time instead of a ballistic velocity.
                val blade = petals[0]
                blade.px = x*256
                blade.py = y*256
                blade.life = BLADE_FLIGHT
            }
            return
        }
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

    // Medium enemies commit to a single move before they attack.
    private fun patrol(kind: MediumEnemy, c: Chunk, b: Runner) {
        val t = (time-1)%kind.cycle
        val side = if ((time-1)/kind.cycle%2 == 0) 1 else -1
        val release = kind.cueAt+MediumEnemy.WARNING
        warning = if (t in kind.cueAt until release) release-t else 0
        bodyAttack = false
        x = c.centerX+kind.offset
        y = c.y+kind.height
        when (kind) {
            MediumEnemy.PETAL_MANTIS -> {
                // The scythes fold back before a single dash across the floor.
                mark = c.centerX+side*80
                x = c.centerX+side*((t-release+1).coerceIn(0,32)*5-80)
                bodyAttack = t in release until release+32
            }
            MediumEnemy.BELL_JELLY -> {
                x += drift(t,6)/5
                y += drift(t,3)/14
                if (t == release) for (d in -1..1 step 2)
                    emit(x+d*18,y-16,d*256,-360,4)
            }
            MediumEnemy.KILN_CRAB -> {
                // Lock both the barrel and the firing lane before the shot.
                if (t == kind.cueAt) mark = c.x+if (b.x < x) 16 else 304
                markY = c.y+if (side > 0) 28 else 48
                if (t == release) {
                    val d = (mark-x).compareTo(0)
                    emit(x+26*d,markY,760*d,0)
                }
            }
            MediumEnemy.CHAIN_REAPER -> {
                // Reel sideways, hold the column still, drop, then winch back.
                if (t == 0) mark = (b.x-c.centerX).coerceIn(-84,84)+c.centerX
                x += (mark-c.centerX)*minOf(t,kind.cycle-t,kind.cueAt)/kind.cueAt
                val drop = minOf((t-release+1)*8,(138-t)*3).coerceIn(0,112)
                y -= drop
                bodyAttack = t in release until release+14
            }
            MediumEnemy.BRIAR_MAW -> {
                if (t == kind.cueAt) mark = b.x.coerceIn(c.x+30,c.x+290)
                // Two thorns spring from the marked roots, with a gap above.
                if (t == release) for (d in -1..1 step 2)
                    emit(mark+d*5,c.y+18,d*76,674)
            }
            MediumEnemy.FROST_OWL -> {
                // Perch, sight a single feather, then glide to the other side.
                val flight = (t+64-kind.cycle).coerceIn(0,64)
                x = c.centerX+side*(flight*144/64-72)
                y -= flight*(64-flight)/17
                if (t == kind.cueAt) {
                    mark = b.x
                    markY = b.y+b.height/2
                }
                if (t == release) {
                    val dx = mark-x
                    val dy = if (dx == 0 && markY == y) -1 else markY-y
                    val length = maxOf(abs(dx),abs(dy),1)
                    emit(x,y,830*dx/length,830*dy/length)
                }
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

    fun enemyX(c: Chunk, t: Int) = c.centerX + (c.medium?.offset ?: when {
        c.cosmic -> drift(t+c.variant*6,if (c.choir == SERAPH) 4 else 7)/4
        c.sunblade -> 0
        c.mutation -> drift(t+c.variant*9,4)/3
        c.sentry -> drift(t,6)/6
        else -> drift(t,if (c.zone == 2) 3 else 6)/3
    })

    fun enemyY(c: Chunk, t: Int) = c.y + (c.medium?.height ?: if (c.cosmic) when (c.choir) {
        SERAPH -> 107+drift(t,5)/5
        WHEEL -> 104+drift(t,4)/6
        else -> 127+drift(t,6)/12
    } else if (c.sunblade) 108 else if (c.mutation) when (c.zone) {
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
    })
}
