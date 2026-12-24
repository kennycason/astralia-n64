package game.astralia

import kotlin.math.abs

/** Fixed-point pixels per 60 Hz update. Keep fractional velocity and position on both axes. */
internal class Runner(private val atlas: Atlas? = null) {
    companion object {
        const val ONE = 256
        const val RADIUS = 7
        const val HEIGHT = 38
        const val CROUCH = 24
        const val GRAVITY = 0x1c
        const val GROUND_ACCEL = 0x30
        const val WALK = 2 * ONE
        const val DASH = 4 * ONE
        const val AIR = ONE + 0x40
        const val FALL = 5 * ONE
        const val JUMP = 4 * ONE + 0xe0
        private const val WALL_CONTACT = 15
        private const val WALL_OVERLAP = 5
        private const val WALL_LIFT_REDUCTION = 0x40
    }

    private var px = 0
    private var py = 0
    val x get() = px shr 8
    val y get() = py shr 8
    var vx = 0
        private set
    var vy = 0
        private set
    var face = 1
        private set
    var grounded = true
        private set
    var spinning = false
        private set
    var crouched = false
        private set
    val height get() = if (crouched) CROUCH else HEIGHT
    val palmHeight get() = if (crouched) 14 else 24
    var spin = 0
        private set
    var jumped = false
        private set
    var landed = false
        private set
    private var wall = 0
    private var wallTicks = 0
    private var awayTicks = 0
    private var wallPressTicks = 0
    private var redirectWing = false
    private val canKick get() = wallTicks > 0 && (spinning || atlas != null) &&
        (wallGrace == 0 || wall != lastWall)
    private var kickTicks = 0
    private var landing = 0
    private var braking = false
    private var stride = 0
    val stridePixels get() = stride / ONE
    private var jumpsUsed = 0
    private var liftTicks = 0
    val lifting get() = liftTicks in 11..30
    var wingTicks = 0
        private set
    var gear = 0
    val airJumps get() = (gear and (Gear.JETS or Gear.PINION)).countOneBits()
    val remainingJumps get() = airJumps - jumpsUsed
    val hasBooster get() = gear and Gear.BOOSTER != 0
    val hasSlide get() = gear and Gear.SLIDE != 0
    val hasBreaker get() = gear and Gear.BREAKER != 0
    val chargeTime get() = if (gear and Gear.KINETIC != 0) 12 else 24
    val bankDuration get() = if (gear and Gear.COIL != 0) 360 else 210
    var shattered = false
        private set
    var speedTicks = 0
        private set
    var bank = 0
        private set
    var burst = 0
        private set
    var slide = 0
        private set
    val boosted get() = speedTicks >= chargeTime
    private var downHeld = false
    private var drop = false
    private var onBridge = false
    private var wallGrace = 0
    private var lastWall = 0

    init { reset() }

    fun reset(start: Int = Garden.START, floor: Int = 0) {
        speedTicks = 0
        bank = 0
        burst = 0
        slide = 0
        downHeld = false
        onBridge = false
        drop = false
        wallGrace = 0
        lastWall = 0
        jumpsUsed = 0
        wingTicks = 0
        liftTicks = 0
        px = start * ONE
        py = floor * ONE
        vx = 0
        vy = 0
        face = 1
        grounded = true
        spinning = false
        crouched = false
        spin = 0
        forgetWall()
        kickTicks = 0
        stride = 0
        landing = 0
        braking = false
        landed = false
        jumped = false
        shattered = false
    }

    fun pose(firing: Boolean): Int = when {
        slide > 0 -> WorldArt.SLIDE
        burst > 0 -> Art.TUCK
        crouched -> Art.KNEEL
        spinning -> Art.TUCK
        !grounded -> if (vy > 0) Art.RISE else Art.DESCEND
        braking -> Art.BRAKE
        landing > 0 -> Art.LAND
        abs(vx) > WALK -> Art.RUN.meshAt(stride * Art.RUN.durationTicks / (64 * ONE))
        abs(vx) > 0 -> Art.WALK.meshAt(stride * Art.WALK.durationTicks / (64 * ONE))
        firing -> Art.FIRE
        else -> Art.IDLE
    }

    private fun approach(value: Int, target: Int, amount: Int) =
        value + (target - value).coerceIn(-amount, amount)

    fun carry(deck: Block, dy: Int, dx: Int = 0) {
        if (grounded && py == deck.top*ONE && x+RADIUS > deck.left && x-RADIUS < deck.right) {
            px += dx*ONE
            py += dy*ONE
        }
    }

    fun plantFeet() {
        if (!grounded || burst > 0) return
        vx = 0
        speedTicks = 0
        slide = 0
    }

    private fun forgetWall() {
        wall = 0
        wallTicks = 0
        awayTicks = 0
        wallPressTicks = 0
        redirectWing = false
    }

    fun step(
        dir: Int, run: Boolean, down: Boolean, press: Boolean, hold: Boolean, breakSpin: Boolean,
        plume: Boolean = false, opened: Boolean = false, launch: Aim? = null
    ) {
        jumped = false
        shattered = false
        landed = false
        if (wingTicks > 0) wingTicks--
        if (landing > 0) landing--
        if (wallTicks > 0 && --wallTicks == 0) forgetWall()
        if (awayTicks > 0) awayTicks--
        if (wallPressTicks > 0 && --wallPressTicks == 0) redirectWing = false
        if (kickTicks > 0) kickTicks--
        if (atlas != null) {
            val stored = bank > 0
            if (stored) bank--
            if (wallGrace > 0) wallGrace--
            val tapDown = down && !downHeld
            downHeld = down
            if (launch == null && grounded && tapDown && boosted) {
                bank = bankDuration
                speedTicks = 0
                vx = 0
                slide = 0
            } else if (launch == null && hasSlide && tapDown && grounded && !press &&
                (abs(vx) >= WALK || atLowGate(dir))) {
                if (dir != 0) face = dir
                slide = 21
                vx = face * (5 * ONE)
            }
            val low = crouched && blockedAbove()
            if (launch != null && stored && !low && (launch.x != 0 || launch.y != 0)) {
                liftTicks = 0
                burst = 26
                bank = 0
                speedTicks = 0
                slide = 0
                grounded = false
                crouched = false
                spinning = false
                forgetWall()
                vx = launch.x * 10
                vy = launch.y * 10
                if (vx != 0) face = vx.compareTo(0)
            }
            if (burst > 0) {
                val rise = vy
                val dash = vx
                moveAcross(opened)
                moveVertical(opened, coast = true)
                burst--
                if (vx != dash || vy != rise) burst = 0
                if (burst == 0) {
                    vx /= 3
                    vy = 0
                }
                return
            }
            if (press && down && grounded && onBridge && !low) {
                forgetWall()
                slide = 0
                drop = true
                grounded = false
                vy = -2 * ONE
            }
            if (slide > 0 && (!grounded || (press && !low))) slide = 0
            if (slide > 0 || low) {
                if (slide > 0) slide--
                crouched = true
                speedTicks = 0
                vx = if (slide > 0) face * (5 * ONE) else dir * WALK
                moveAcross(opened)
                moveVertical(opened)
                if (vx == 0) slide = 0
                return
            }
            if (hasBooster && grounded && run && dir * vx >= DASH) speedTicks = minOf(chargeTime, speedTicks + 1)
            else if (!run || dir * vx <= 0 || grounded) speedTicks = 0
        }
        crouched = grounded && down && dir == 0 && !press
        if (breakSpin) spinning = false
        braking = grounded && vx * dir < 0
        // Remember a flick through neutral, but respect a deliberate reversal.
        if (atlas != null && canKick && dir != 0) {
            awayTicks = if (dir == -wall) WALL_OVERLAP+1 else 0
        }
        val away = dir == -wall || dir == 0 && awayTicks > 0
        val kick = canKick && away && (press || wallPressTicks > 0)
        val bufferPress = atlas != null && press && !grounded && !drop && !kick
        if (grounded) {
            val target = if (boosted) 6 * ONE else if (run) DASH else WALK
            val accel = when {
                braking -> 0x70
                boosted -> 0x40
                dir == 0 -> 0x60
                abs(vx) > target -> 0x48
                abs(vx) >= WALK -> 0x10
                else -> GROUND_ACCEL
            }
            vx = approach(vx, dir * target, accel)
            if (dir != 0 && vx * dir >= 0) face = dir
            if (press) {
                spinning = dir != 0 && !breakSpin
                takeOff(JUMP + (abs(vx) - WALK).coerceAtLeast(0) / 8)
                if (gear and Gear.HIGH_JUMP != 0) liftTicks = 1
            }
        } else if (drop) {
            // Skip both the airborne extra jump and wall kick while dropping.
        } else if (kick) {
            lastWall = wall
            wallGrace = 12
            face = -wall
            vx = face * (2 * ONE + 0x80)
            kickTicks = 6
            if (redirectWing && !press) {
                // A came first. Redirect the existing rise without a second launch.
                jumpsUsed--
                wingTicks = 0
                if (vy > 0) vy = maxOf(0,vy-WALL_LIFT_REDUCTION)
                forgetWall()
            } else takeOff(JUMP - WALL_LIFT_REDUCTION)
        } else if (press && jumpsUsed < (if (atlas == null && plume) 1 else airJumps)) {
            jumpsUsed++
            wingTicks = 16
            spinning = dir != 0 && !breakSpin
            if (dir != 0) {
                face = dir
                if (vx * dir < WALK) vx = dir * WALK
            }
            takeOff(JUMP,keepWall = bufferPress && canKick)
        } else if (kickTicks == 0) {
            // Carry launch speed while holding forward. Reverse to brake in the air.
            if (dir == 0) vx = approach(vx, 0, if (spinning) 6 else 0x18)
            else {
                face = dir
                if (vx * dir < AIR) vx = approach(vx, dir * AIR, if (vx * dir < 0) 0x38 else 0x18)
            }
        }
        // An early tap may already be released when the kick starts.
        if (!hold && vy > 0 && !jumped) vy = 0
        // Preserve the first ten ticks of a tap. Add lift only to a held
        // ground jump, never to a wall kick, wing jump or stored burst.
        if (vy <= 0 || liftTicks >= 30) liftTicks = 0
        else if (liftTicks > 0 && !jumped) {
            liftTicks++
            if (lifting) vy += 18
        }
        if (spinning) spin = (spin + 48) and 1023
        val old = px
        moveAcross(opened)
        // Include a press on the very frame we reach the wall. Holding A or
        // continuing to push against the wall never refreshes this window.
        if (bufferPress && canKick) {
            wallPressTicks = WALL_OVERLAP+1
            redirectWing = jumped
        }
        if (grounded) stride = if (vx == 0) 0 else (stride + abs(px - old)) % (64 * ONE)
        moveVertical(opened)
    }

    private fun takeOff(speed: Int, keepWall: Boolean = false) {
        grounded = false
        jumped = true
        if (keepWall) wallTicks = minOf(wallTicks,WALL_OVERLAP+1) else forgetWall()
        landing = 0
        spin = 0
        liftTicks = 0
        vy = speed
    }

    private inline fun solids(l: Int, b: Int, r: Int, t: Int, opened: Boolean, action: (Block) -> Unit) {
        if (atlas != null) atlas.solids(l,b,r,t,action) else Garden.solids(l,b,r,t,opened,action)
    }

    // A collision with the lintel already canceled horizontal velocity.
    // Let the player tap Down against it without backing up for a runway.
    private fun atLowGate(dir: Int): Boolean {
        if (dir == 0) return false
        val edge = x+dir*(RADIUS+1)
        solids(edge,y+CROUCH,edge,y+HEIGHT,false) { b ->
            if (b.shape == WorldArt.TUNNEL && b.bottom >= y+CROUCH) return true
        }
        return false
    }

    private fun blockedAbove(): Boolean {
        solids(x-RADIUS,y,x+RADIUS+1,y+HEIGHT,false) { d ->
            if (!d.oneWay && px+RADIUS*ONE > d.left*ONE && px-RADIUS*ONE < d.right*ONE &&
                py < d.top*ONE && py+HEIGHT*ONE > d.bottom*ONE) return true
        }
        return false
    }

    private fun moveAcross(opened: Boolean) {
        if (vx == 0) return
        val r = RADIUS * ONE
        var next = (px + vx).coerceIn(r, (if (atlas != null) Atlas.WIDTH else Garden.width) * ONE - r)
        val reach = RADIUS + 1 + abs(vx) / ONE
        // Crouching while coasting cannot squeeze through a slide gate.
        val clearance = if (atlas != null && !hasSlide) HEIGHT else height
        solids(x - reach, y, x + reach, y + clearance, opened) { d ->
            if (d.oneWay || py >= d.top * ONE || py + clearance * ONE <= d.bottom * ONE) return@solids
            if (vx > 0 && px + r <= d.left * ONE) next = minOf(next, d.left * ONE - r)
            if (vx < 0 && px - r >= d.right * ONE) next = maxOf(next, d.right * ONE + r)
        }
        if (next != px + vx) {
            // Resolve the collision first. Changing terrain during the block
            // iteration could skip a collider at the next seam.
            if (atlas != null && hasBreaker && (boosted || burst > 0) && y % 240 in 16..240-height) {
                val direction = if (vx > 0) 1 else -1
                val edge = if (direction > 0) 304 - RADIUS else 16 + RADIUS
                if (next % (320 * ONE) == edge * ONE && atlas.breakThrough(x,y,direction)) {
                    shattered = true
                    px += vx
                    return
                }
            }
            speedTicks = 0
            if (spinning || atlas != null) {
                val side = if (vx > 0) 1 else -1
                if (side != wall) forgetWall()
                wall = side
                // Counters tick down before the next input sample.
                wallTicks = if (atlas == null) 9 else WALL_CONTACT+1
            }
            vx = 0
        }
        px = next
    }

    private fun moveVertical(opened: Boolean, coast: Boolean = false) {
        val h = height * ONE
        var floor = 0
        var bridge = false
        var ceiling = (if (atlas != null) Atlas.HEIGHT else Garden.height) * ONE
        val reach = 1 + abs(vy) / ONE
        solids(x - RADIUS, y - reach, x + RADIUS + 1, y + height + reach, opened) { d ->
            if (px + RADIUS * ONE <= d.left * ONE || px - RADIUS * ONE >= d.right * ONE) return@solids
            if (py >= d.top * ONE && d.top * ONE >= floor && !(drop && d.oneWay)) {
                bridge = d.oneWay && (d.top * ONE > floor || bridge)
                floor = d.top * ONE
            }
            if (!d.oneWay && py + h <= d.bottom * ONE) ceiling = minOf(ceiling, d.bottom * ONE)
        }
        drop = false
        onBridge = false
        var target = py + vy
        val ramp = atlas?.cell(x,y)
        if (ramp != null && ramp.ramp) {
            val grade = (ramp.y+16+ramp.rampRise(x))*ONE
            if (grounded && vy == 0 && abs(grade-py) <= 3*ONE) target = grade
            if (py >= grade-3*ONE && vy <= 0) floor = maxOf(floor,grade)
        }
        if (target <= floor) {
            onBridge = bridge
            landed = !grounded && vy < -ONE
            if (landed) landing = 3
            jumpsUsed = 0
            grounded = true
            spinning = false
            forgetWall()
            kickTicks = 0
            py = floor
            vy = 0
        } else {
            grounded = false
            if (target + h > ceiling) {
                liftTicks = 0
                py = ceiling - h
                vy = 0
            } else py = target
            if (!coast) vy = maxOf(-FALL, vy - GRAVITY)
        }
    }
}
