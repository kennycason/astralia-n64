package game.astra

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
    private var wallSpeed = 0
    private var wallBoost = false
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

    // The two sides of the sky bridge share a floor and local coordinates.
    // Carry fractional position, momentum, jumps and banked charge across it.
    fun translate(dx: Int, dy: Int) {
        px += dx * ONE
        py += dy * ONE
    }

    fun reset(start: Int = Garden.START, floor: Int = 0, keepCharge: Boolean = false) {
        speedTicks = 0
        if (!keepCharge) bank = 0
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
        val previousX = x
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

    // Down + jump keeps its slide/drop behavior. A separate tap stores
    // either a running charge or one carried into a jump.
    fun canStore(down: Boolean, jump: Boolean) = boosted && down && !downHeld && !jump

    fun plantFeet() {
        if (!grounded || burst > 0) return
        vx = 0
        speedTicks = 0
        slide = 0
    }

    private fun forgetWall() {
        wall = 0
        wallTicks = 0
        wallSpeed = 0
        wallBoost = false
        awayTicks = 0
        wallPressTicks = 0
        redirectWing = false
    }

    fun step(
        dir: Int, run: Boolean, down: Boolean, press: Boolean, hold: Boolean, breakSpin: Boolean,
        plume: Boolean = false, opened: Boolean = false, launch: Aim? = null, strafe: Boolean = false,
        storeDown: Boolean = down
    ) {
        val previousX = x
        jumped = false
        shattered = false
        landed = false
        if (wingTicks > 0) wingTicks--
        if (landing > 0) landing--
        if (wallTicks > 0 && --wallTicks == 0) forgetWall()
        if (!run) {
            wallSpeed = 0
            wallBoost = false
        }
        if (awayTicks > 0) awayTicks--
        if (wallPressTicks > 0 && --wallPressTicks == 0) redirectWing = false
        if (kickTicks > 0) kickTicks--
        if (atlas != null) {
            val stored = bank > 0
            if (stored) bank--
            if (wallGrace > 0) wallGrace--
            val storing = canStore(storeDown,press)
            downHeld = storeDown
            val low = crouched && blockedAbove()
            // A held drop never auto-dashes on the first solid landing.
            // A fresh chord wins over banking, even at full speed.
            val dash = launch == null && down && press && grounded && !onBridge && !low && hasSlide
            if (dash) {
                slide = if (run && abs(vx) > WALK) 27 else 21
            } else if (launch == null && storing) {
                bank = bankDuration
                speedTicks = 0
                if (grounded) vx = 0
                slide = 0
            }
            if (launch != null && (stored || boosted) && !low && (launch.x != 0 || launch.y != 0)) {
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
                val speed = vx
                moveAcross(opened)
                moveVertical(opened, previousX, coast = true)
                burst--
                if (vx != speed || vy != rise) burst = 0
                if (burst == 0) {
                    vx /= 3
                    vy = 0
                }
                return
            }
            if (down && (hold || press) && !low && (grounded && onBridge || !grounded && vy <= 0)) {
                forgetWall()
                slide = 0
                drop = true
                if (grounded) vy = -2 * ONE
                grounded = false
            }
            if (slide > 0 && (!grounded || (press && !low && !dash))) slide = 0
            if (slide > 0 || low) {
                if (slide > 0) slide--
                crouched = true
                speedTicks = 0
                vx = if (slide > 0) face * (5 * ONE) else dir * WALK
                moveAcross(opened)
                moveVertical(opened, previousX)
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
            if (!strafe && dir != 0 && vx * dir >= 0) face = dir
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
            if (!strafe) face = -wall
            vx = -wall * maxOf(2 * ONE + 0x80, wallSpeed)
            if (wallBoost) speedTicks = chargeTime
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
                if (!strafe) face = dir
                if (vx * dir < WALK) vx = dir * WALK
            }
            takeOff(JUMP,keepWall = bufferPress && canKick)
        } else if (kickTicks == 0) {
            // Carry launch speed while holding forward. Reverse to brake in the air.
            if (dir == 0) vx = approach(vx, 0, if (spinning) 6 else 0x18)
            else {
                if (!strafe) face = dir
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
        moveAcross(opened,run)
        // Include a press on the very frame we reach the wall. Holding A or
        // continuing to push against the wall never refreshes this window.
        if (bufferPress && canKick) {
            wallPressTicks = WALL_OVERLAP+1
            redirectWing = jumped
        }
        if (grounded) stride = if (vx == 0) 0 else (stride + abs(px - old)) % (64 * ONE)
        moveVertical(opened, previousX)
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

    private fun blockedAbove(): Boolean {
        solids(x-RADIUS,y,x+RADIUS+1,y+HEIGHT,false) { d ->
            if (!d.oneWay && px+RADIUS*ONE > d.left*ONE && px-RADIUS*ONE < d.right*ONE &&
                py < d.top*ONE && py+HEIGHT*ONE > d.bottom*ONE) return true
        }
        return false
    }

    private fun moveAcross(opened: Boolean, run: Boolean = false) {
        if (vx == 0) return
        val r = RADIUS * ONE
        var next = (px + vx).coerceIn(r, (if (atlas != null) Atlas.WIDTH else Garden.width) * ONE - r)
        val reach = RADIUS + 1 + abs(vx) / ONE
        // Crouching while coasting cannot squeeze through a slide gate.
        val clearance = if (atlas != null && crouched && slide == 0 && !blockedAbove()) HEIGHT else height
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
            if (spinning || atlas != null) {
                val side = if (vx > 0) 1 else -1
                if (side != wall) forgetWall()
                wall = side
                // Remember the approach through the input buffer. Pushing
                // against the wall again must not replace it with a tiny step.
                if (atlas != null && run && !grounded && abs(vx) > wallSpeed) {
                    wallSpeed = minOf(abs(vx),6 * ONE)
                    wallBoost = boosted
                }
                // Counters tick down before the next input sample.
                wallTicks = if (atlas == null) 9 else WALL_CONTACT+1
            }
            speedTicks = 0
            vx = 0
        }
        px = next
    }

    private fun moveVertical(opened: Boolean, previousX: Int, coast: Boolean = false) {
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
            val base = (ramp.y+16)*ONE
            val grade = base+ramp.rampRise(x)*ONE
            // Only follow a descent when our feet were on this surface.
            // Every seam has a level runout wider than a 10px burst step.
            if (vy == 0 && (grounded || coast)) {
                val oldX = previousX.coerceIn(ramp.x,ramp.x+320)
                if (py == base+ramp.rampRise(oldX)*ONE) target = grade
            }
            // A step up a steep pool bank can outrun the first few pixels
            // of a jump. Keep the ascent instead of cancelling the press.
            if (ramp.crossing && vy > 0 && target <= grade) target = grade+vy
            if (py >= base && grade > floor) {
                floor = grade
                bridge = false
            }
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
