package game.astralia

import com.kengine.PortableGame
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs

/** A controller-driven opener. Then skip only travel to stress each later arena. */
class AstraliaReplay : PortableGame {
    companion object {
        private const val COURT = 1480
        private const val TUNNEL = 155
        private const val SIGNAL = 940
        private const val FORGE = 204
        private const val VISIT = 150
        private const val TOUR = VISIT*Atlas.ZONES*2
        private const val INTRO = 2220
        private const val BATTLE = 850
        const val LENGTH = COURT + TUNNEL + SIGNAL + FORGE + TOUR + INTRO + 5*BATTLE + Finale.REST + 90
    }
    internal val game = Astralia(true)
    private val order = intArrayOf(1,4,2,5,3)
    private val pad = InputState()
    private var frame = 0
    var failed = false
        private set

    private fun fire() {
        if (!game.inBattle) return
        val p = game.fight
        val z = game.target.zone
        val beat = (p.time-1)%180
        // Walk out of a locked column, alternating between two firing spots.
        if ((z == 0 || z == 1 || z == 4) && p.laser.vertical && p.laser.remaining > Laser.LIVE+17) {
            val right = (p.time-1)/180%2 == 0
            pad.set(if (right) InputButton.RIGHT else InputButton.LEFT)
            return
        }
        val part = if (game.hydraBattle) p.hydra.firstLiving() else Hydra.CORE
        val x = (if (part == Hydra.CORE) p.x else p.hydra.x[part]) - game.body.x
        val y = (if (part == Hydra.CORE) p.y else p.hydra.y[part]) - game.palm
        val length = maxOf(1,abs(x),abs(y))
        pad.setLeftStick(1000*x/length,1000*y/length)
        pad.set(InputButton.B)
        pad.set(InputButton.R)
        // Clear low attacks without dropping aim.
        if (z == 0 && !p.laser.vertical && p.laser.remaining in 1..Laser.LIVE+20 ||
            z == 2 && beat in 40..88) pad.set(InputButton.A)
    }

    private var side = -1
    private var held = true

    // Exercise the real input path up the shaft and through the pause
    // confirmation before starting the full boss trace on another seed.
    private fun signal(t: Int) {
        if (t == 0) {
            game.title = true
            game.complete = false
            game.seed = 0x1af141
            side = -1
            held = true
        }
        val body = game.body
        val i = t-151
        when {
            t == 55 -> pad.set(InputButton.DOWN)
            t == 70 -> pad.set(InputButton.C_UP)
            t == 111 -> pad.set(InputButton.UP)
            t == 150 -> pad.set(InputButton.A)
            i in 0..42 -> pad.set(InputButton.RIGHT)
            i in 53..337 -> pad.set(InputButton.A,(i-53)%95 < 87)
            i in 338..507 && body.y < game.world.cells[game.world.start].y+496 -> {
                if (!held) {
                    side = -side
                    held = true
                } else if (body.vx == 0 && !body.grounded) held = false
                pad.set(if (side < 0) InputButton.LEFT else InputButton.RIGHT)
                pad.set(InputButton.A,held)
            }
            t in 672..746 -> pad.set(InputButton.B)
            t == 754 || t == 924 -> {
                pad.set(InputButton.Z)
                pad.set(InputButton.START)
            }
            t == 790 -> pad.set(InputButton.RIGHT)
            t == 819 -> pad.set(InputButton.A)
            t == 900 -> pad.set(InputButton.B)
        }
        game.update(pad)
        if (t == 155 && game.world.seed != 0x1af142 ||
            t == 661 && game.selected != Relic.ECHO ||
            t == 850 && (!game.confirming || game.leaveFocus) ||
            t == 933 && (game.paused || game.title || game.selected != Relic.ECHO)) failed = true
    }

    // From a fresh start, collect the booster, run west, enter the
    // observatory, climb to its transmitter and inspect both atlas pages.
    private fun explore(t: Int) {
        if (t == 0) game.begin(0x1af142)
        val porch = game.world.cells[game.world.entrances[0]]
        val stationX = game.world.cells[porch.door].centerX+640
        when {
            t in 20..76 -> {
                pad.set(InputButton.RIGHT)
                pad.set(InputButton.A,t >= 30)
            }
            t in 77..104 -> pad.set(InputButton.A)
            t == 115 -> {
                pad.set(InputButton.DOWN)
                pad.set(InputButton.A)
            }
            t in 166..372 && game.body.x > porch.centerX+5 -> pad.set(InputButton.LEFT)
            t == 399 || t == 440 || t == 1015 || t == 1120 -> pad.set(InputButton.START)
            t == 455 -> pad.set(InputButton.UP)
            t in 505..699 && game.body.x < stationX-41 -> {
                pad.set(InputButton.RIGHT)
                pad.set(InputButton.Z)
            }
            t in 708..992 -> pad.set(InputButton.A,(t-708)%95 < 87)
            t == 1068 -> pad.set(InputButton.C_RIGHT)
            t in 1130..1179 && game.body.x < stationX-4 -> pad.set(InputButton.RIGHT)
            t in 1180..1464 -> pad.set(InputButton.A,(t-1180)%95 < 87)
        }
        game.update(pad)
        if (t == COURT-1 && game.body.airJumps != 1) failed = true
        if (t == 395 && !game.nearDoor || t == 499 && !game.here.interior ||
            t == 1005 && (game.charts != 1 || !game.body.hasSlide) || t == 1080 && game.pausePage != PausePage.SURFACE) failed = true
    }

    // Keep the learned move, skip travel to a solid gate, then use real
    // walk and crouch inputs through the 32-pixel clearance.
    private var gateX = 0
    private fun slide(t: Int) {
        if (t == 0) {
            val gate = game.world.cells.first { it.underpass && it.variant == 4 && it.zone >= 0 }
            gateX = gate.x
            game.body.reset(gate.x+26,gate.y+16)
            game.cameraX = gate.centerX
            game.cameraY = gate.y+102
        }
        pad.set(InputButton.RIGHT,t < 98)
        pad.set(InputButton.DOWN,t == 47)
        game.update(pad)
        if (t == 56 && game.body.slide == 0 || t == 120 && (game.body.x < gateX+210 || game.body.crouched))
            failed = true
    }

    private fun place(c: Chunk, x: Int, y: Int) {
        game.body.reset(x,y)
        game.cameraX = c.centerX
        game.cameraY = c.y+104
    }

    // Skip the walk back from the Dynamo. Take the actual pickups and
    // build speed on a full runway before striking the wall.
    private var seam = 0
    private fun forge(t: Int) {
        val cells = game.world.cells
        if (t == 0 || t == 54) {
            val c = cells.first { it.item == if (t == 0) Gear.BOOSTER else Gear.BREAKER }
            place(c,c.itemX,c.itemY-15)
        } else if (t == 104) {
            val c = cells.first { it.cracks and Way.E != 0 && it.zone == 0 }
            seam = c.id
            place(c,c.x+26,c.y+16)
        }
        if (t in 104..193) {
            pad.set(InputButton.RIGHT)
            pad.set(InputButton.Z)
        }
        game.update(pad)
        if (t == FORGE-1 && (!game.body.hasBreaker || game.here.id != seam+1)) failed = true
    }

    private fun tour(t: Int) {
        val stop = t/VISIT
        val zone = stop%Atlas.ZONES
        val medium = stop >= Atlas.ZONES
        val elapsed = t%VISIT
        if (elapsed == 0) {
            val c = game.world.cells.first { it.zone == zone && it.enemy &&
                (if (medium) it.medium != null else it.mutation) }
            val right = medium && (zone == 0 || zone == 5)
            place(c,c.x+if (right) 220 else 90,c.y+16)
        }
        if (medium) {
            when (game.here.medium) {
                MediumEnemy.PETAL_MANTIS, MediumEnemy.KILN_CRAB ->
                    pad.set(InputButton.A,elapsed in 68..112)
                MediumEnemy.CHAIN_REAPER, MediumEnemy.BRIAR_MAW, MediumEnemy.FROST_OWL ->
                    pad.set(if (zone == 5) InputButton.LEFT else InputButton.RIGHT,elapsed in 56..84)
                else -> Unit
            }
        }
        game.update(pad)
        if (medium && (game.here.medium == null || game.here.zone != zone)) failed = true
    }

    override fun update(input: InputState) {
        pad.reset()
        val t = frame-COURT-TUNNEL-SIGNAL-FORGE-TOUR
        if (frame < COURT) {
            explore(frame++)
            return
        }
        if (frame < COURT+TUNNEL) {
            slide(frame++ - COURT)
            return
        }
        if (t < -FORGE-TOUR) {
            signal(frame++ - COURT - TUNNEL)
            return
        }
        if (t < 0) {
            if (t < -TOUR) forge(t+FORGE+TOUR) else tour(t+TOUR)
            frame++
            return
        }
        if (t == 0) game.begin(1)
        if (t < INTRO) {
            pad.set(InputButton.RIGHT,t in 20..76 || t in 150..239 || t in 258..283)
            pad.set(InputButton.A,t in 30..104 || t == 115 || t in 248..257)
            pad.set(InputButton.R,t == 258)
            pad.set(InputButton.DOWN,t == 115 || t == 240)
            pad.set(InputButton.Z,t in 150..239)
            if (t in 284..2019 && game.owned == 0) {
                if (game.inBattle) fire() else game.followLanternRoute(pad,t)
            }
            pad.set(InputButton.START,t == 2030 || t == 2160)
            if (t == 2060) pad.set(InputButton.L)
            if (t == 2110) pad.set(InputButton.UP)
            game.update(pad)
            if (t == 108 && !game.body.hasBooster || t == 238 && !game.body.boosted ||
                t == 253 && (game.body.bank == 0 || game.body.grounded) || t == 264 && game.body.burst == 0 ||
                t == 288 && game.inBattle || t == 1400 && !game.inBattle ||
                t == 2028 && game.owned != Relic.PLUME ||
                t == 2100 && (game.pausePage != PausePage.INVENTORY || game.inventory.current != Item.PLUME) ||
                t == 2140 && game.inventory.current != Item.BOOSTER) failed = true
        } else if (t < INTRO+5*BATTLE) {
            val z = order[(t-INTRO)/BATTLE]
            val elapsed = (t-INTRO)%BATTLE
            val lair = game.world.cells[game.world.lairs[z]]
            if (elapsed == 0) {
                if (!game.world.accessible(z,game.owned)) failed = true
                game.body.reset(lair.x+80,lair.y+16)
                game.cameraX = lair.x+160
                game.cameraY = lair.y+102
            }
            if (elapsed == 1 && game.selected == Relic.ORBIT) pad.set(InputButton.C_LEFT)
            if (elapsed >= 2) fire()
            game.update(pad)
            if (elapsed == BATTLE-1 && lair.boss) failed = true
        } else {
            game.update(pad)
            if (!game.complete || frame == LENGTH-1 && game.endingTick < Finale.REST) failed = true
        }
        frame = (frame+1)%LENGTH
    }

    override fun draw(render: RenderContext) {
        game.draw(render)
        if (render.droppedCommandCount != 0) failed = true
        if (!game.paused || failed) render.drawText(if (failed) "FAIL" else "TRACE",12,52,PALE,1)
    }
    override fun audio(audio: AudioContext) = game.audio(audio)
    override fun cleanup() = game.cleanup()
}

// The same controller route works without the booster or an extra jump.
internal fun Astralia.followLanternRoute(pad: InputState, t: Int) {
    val start = world.cells[world.start]
    val level = (body.y-start.y)/240
    val goal = start.centerX+if (level == 0) 3*320 else 2*320
    if (body.grounded && (level >= 2 || abs(body.x-goal) > 5)) {
        pad.set(if (level >= 2 || body.x < goal) InputButton.RIGHT else InputButton.LEFT)
        pad.set(InputButton.Z)
    } else {
        pad.set(InputButton.R)
        pad.set(InputButton.A,t%95 < 87)
    }
}
