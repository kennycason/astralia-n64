package game.astra

import com.kengine.input.InputButton
import com.kengine.input.InputState
import kotlin.math.abs

/** A direction in 1/256 units. No angle quantization or floating point in the game loop. */
internal class Aim {
    var x = 0
        private set
    var y = 0
        private set

    var planted = false
        private set
    var locked = false
        private set

    // The preview and launch use the same vector. A centered stick leaves
    // R available to aim. A downward burst needs open air.
    fun pointBurst(input: InputState, grounded: Boolean) {
        val sx = input.leftStickX
        val sy = input.leftStickY
        if (input.leftStickMagnitudeSquared >= 300*300) {
            if (grounded && sy < 0) {
                x = if (abs(sx) < 300) 0 else sx.compareTo(0)*256
                y = 0
            } else point(input)
        } else {
            val dx = input.axis(InputButton.LEFT,InputButton.RIGHT)
            val dy = input.axis(InputButton.DOWN,InputButton.UP).coerceAtLeast(if (grounded) 0 else -1)
            val scale = if (dx != 0 && dy != 0) 181 else 256
            x = dx*scale
            y = dy*scale
        }
    }

    // Sample Z every tick so R can stay down through both transitions.
    // Only planted aim remembers the last stick angle through neutral.
    fun focus(input: InputState, body: Runner) {
        val held = planted
        locked = input.isPressed(InputButton.R)
        planted = locked && !input.isPressed(InputButton.Z)
        if (!locked) return
        val sy = input.leftStickY
        val dx = input.axis(InputButton.LEFT, InputButton.RIGHT)
        val dy = input.axis(InputButton.DOWN, InputButton.UP)
        if (!planted) {
            when {
                abs(sy) >= 250 -> {
                    point(input)
                    x = body.face*abs(x)
                }
                dy != 0 -> { x = body.face*181; y = dy*181 }
                else -> { x = body.face*256; y = 0 }
            }
            return
        }
        when {
            input.leftStickMagnitudeSquared >= 250*250 -> point(input)
            dx != 0 && dy != 0 -> { x = dx*181; y = dy*181 }
            dx != 0 || dy != 0 -> { x = dx*256; y = dy*256 }
            !held -> { x = body.face*181; y = 181 }
        }
    }

    fun release() {
        locked = false
        planted = false
        x = 0
        y = 0
    }

    private fun point(input: InputState) {
        val length = input.leftStickMagnitude
        x = input.leftStickX * 256 / length
        y = input.leftStickY * 256 / length
    }

    fun update(input: InputState, body: Runner, firing: Boolean) {
        if (locked) return
        if (!firing) {
            x = 0
            y = 0
            return
        }
        val angle = input.axis(InputButton.L, InputButton.R)
        when {
            angle != 0 -> { x = body.face * 181; y = angle * 181 }
            input.leftStickMagnitudeSquared >= 250 * 250 -> point(input)
            input.isPressed(InputButton.UP) -> { x = 0; y = 256 }
            input.isPressed(InputButton.DOWN) && !body.grounded -> { x = 0; y = -256 }
            else -> { x = body.face * 256; y = 0 }
        }
    }
}

internal class Bolt {
    companion object {
        const val CHARGE = 42
        private const val FLIGHT = 60
        private const val ECHO_FLIGHT = 96
    }
    var charged = false
        private set
    private var px = 0
    private var py = 0
    val x get() = px shr 8
    val y get() = py shr 8
    var dx = 0
        private set
    var dy = 0
        private set
    private var pierced = -1
    var power = 1
        private set
    var kind = 0
        private set
    var life = 0
    val age get() = FLIGHT-life
    val radius get() = if (kind == Relic.RIPPLE) minOf(23,6+age*2) else 3

    fun steer(u: Int, v: Int) {
        val dist = maxOf(1,abs(u-x),abs(v-y))
        dx += ((u-x)*132/dist-dx).coerceIn(-34,34)
        dy += ((v-y)*132/dist-dy).coerceIn(-34,34)
    }

    fun fire(
        x: Int, y: Int, vx: Int, vy: Int, item: Int, charged: Boolean = false,
        flight: Int = if (item == Relic.ECHO) ECHO_FLIGHT else FLIGHT
    ) {
        this.charged = charged
        px = x * 256
        py = y * 256
        dx = vx
        dy = vy
        pierced = -1
        power = when (item) { Relic.HOLY -> 4; Relic.PRISM -> 3; else -> 1 }
        kind = item
        life = flight
    }

    fun advance(w: Astra) {
        if (life == 0) return
        val oldX = px
        val oldY = py
        px += dx * 9
        py += dy * 9
        life--
        // All solid faces are at least 16px thick, and bolts travel at most 9px per tick.
        if (x !in 0 until Atlas.WIDTH || y !in 0 until Atlas.HEIGHT) {
            life = 0
            return
        }
        val c = w.world.cell(x,y)
        if (c.shielded || w.inBattle && c.lair != w.target.id) {
            life = 0
            return
        }
        // A shot can pass through a one-way landing, but never a closed seam.
        val from = w.world.cell(oldX shr 8,oldY shr 8)
        if (from !== c) {
            // At a corner, require a connected route around the corner too.
            val across = if (c.col > from.col) Way.E else Way.W
            val upDown = if (c.row > from.row) Way.N else Way.S
            val open = when {
                from.row == c.row -> from.exits and across != 0
                from.col == c.col -> from.exits and upDown != 0
                else -> from.exits and across != 0 && w.world.cell(x,oldY shr 8).exits and upDown != 0 ||
                    from.exits and upDown != 0 && w.world.cell(oldX shr 8,y).exits and across != 0
            }
            if (!open) {
                life = 0
                return
            }
        }
        if (c.ramp && y < c.y+16+c.rampRise(x)) {
            life = 0
            return
        }
        for (i in 0 until c.count) {
            val b = c.blocks[i]
            if (!b.oneWay && x in b.left until b.right && y in b.bottom until b.top) {
                if (kind == Relic.ECHO) {
                    // Only a crossing earns a bounce. A closing door can
                    // otherwise trap a shot inside the same block every tick.
                    when {
                        (oldX shr 8) !in b.left until b.right -> dx = -dx
                        (oldY shr 8) !in b.bottom until b.top -> dy = -dy
                        else -> { life = 0; return }
                    }
                    px = oldX
                    py = oldY
                    power++
                    return
                }
                life = 0
                return
            }
        }
        if (kind == RETURN_SHOT) {
            if (w.hostileHit(x,y)) life = 0
            return
        }
        val target = w.fight
        val damage = power + if (charged) 5 else 0
        for (i in 0..2) if (c.wisps and (1 shl i) != 0 &&
            abs(x-c.wispX(i,w.tick)) <= 8+radius && abs(y-c.wispY(i,w.tick)) <= 8+radius) {
            w.scatter(c,i)
            if (kind != Relic.RIPPLE && kind != Relic.HOLY) {
                life = 0
                return
            }
        }
        val medium = c.medium
        if (c.enemy && abs(x-w.enemyX(c)) <= (medium?.rx ?: 12)+radius &&
            abs(y-w.enemyY(c)) <= (medium?.ry ?: 12)+radius) {
            if (kind == Relic.HOLY && !c.trial) {
                if (pierced == c.id) return
                pierced = c.id
            } else life = 0
            w.strike(damage,victim=c)
        } else if (w.inBattle) {
            val part = if (w.hydraBattle) target.hydra.partAt(target,x,y,radius+1,radius+1) else -1
            val hit = if (w.hydraBattle) part >= 0 else abs(x-target.x) <= 28+radius && abs(y-target.y) <= 28+radius
            if (!hit) return
            life = 0
            w.strike(if (kind == Relic.HOLY && w.target.cosmic) damage+3 else damage,part)
        }
    }

    // Trace three 3px substeps so a diagonal beam cannot skip a narrow edge.
    fun advance(game: MainGame) {
        if (life == 0) return
        repeat(3) {
            val lastX = x
            px += dx * 3
            py += dy * 3
            if (x !in 0 until Garden.width || y !in 0 until Garden.height) {
                life = 0
                return
            }
            Garden.solids(x, y, x, y, game.opened) { b ->
                if (b.shape == Art.SEAL && kind == Relic.PRISM && dx < 0 && lastX >= b.right) {
                    game.openSeal()
                }
                life = 0
                return
            }
            game.visitMoths(x, y, 14, 11) { m ->
                // Shots can reach a nest before it enters the camera's update window.
                m.fly(game.tick)
                if (abs(x - m.x) <= 14 && abs(y - m.y) <= 11) {
                    m.alive = false
                    game.chime()
                    life = 0
                    return
                }
            }
        }
        life--
    }
}

internal class Moth(private val nest: Landmark) {
    var alive = true
    var x = nest.x
    var y = nest.y
    fun fly(tick: Int) {
        val t = tick + nest.index * 41
        x = nest.x + abs((t and 127) - 64) - 32
        y = nest.y + abs((t and 63) - 32) - 16
    }
}
