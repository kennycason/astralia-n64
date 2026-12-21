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
        private const val TOUR = VISIT*Atlas.ZONES
        private const val INTRO = 820
        private const val BATTLE = 545
        const val LENGTH = COURT + TUNNEL + SIGNAL + FORGE + TOUR + INTRO + 5*BATTLE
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
        val part = if (game.hydraBattle) p.hydra.firstLiving() else Hydra.CORE
        val x = (if (part == Hydra.CORE) p.x else p.hydra.x[part]) - game.body.x
        val y = (if (part == Hydra.CORE) p.y else p.hydra.y[part]) - game.palm
        val length = maxOf(1,abs(x),abs(y))
        pad.setLeftStick(1000*x/length,1000*y/length)
        pad.set(InputButton.B)
        pad.set(InputButton.R)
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
            t == 933 && (game.map || game.title || game.selected != Relic.ECHO)) failed = true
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
            t == 1005 && (game.charts != 1 || !game.body.hasSlide) || t == 1080 && (!game.map || game.interiorMap)) failed = true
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
        val zone = t/VISIT
        val elapsed = t%VISIT
        if (elapsed == 0) {
            val c = game.world.cells.first { it.zone == zone && it.mutation && it.enemy }
            place(c,c.x+80,c.y+16)
        }
        game.update(pad)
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
            pad.set(InputButton.A,t in 30..104 || t == 115 || t in 258..283)
            pad.set(InputButton.DOWN,t == 115 || t == 240)
            pad.set(InputButton.Z,t in 150..239)
            if (t in 296..624) fire()
            pad.set(InputButton.START,t == 630 || t == 760)
            game.update(pad)
            if (t == 108 && !game.body.hasBooster || t == 238 && !game.body.boosted ||
                t == 247 && game.body.bank == 0 || t == 264 && game.body.burst == 0 ||
                t == 288 && !game.inBattle || t == 628 && game.owned != Relic.PLUME ||
                t == 700 && !game.map) failed = true
        } else {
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
            if (elapsed >= 100) fire()
            game.update(pad)
            if (elapsed == BATTLE-1 && lair.boss || frame == LENGTH-1 && !game.complete) failed = true
        }
        frame = (frame+1)%LENGTH
    }

    override fun draw(render: RenderContext) {
        game.draw(render)
        if (render.droppedCommandCount != 0) failed = true
        if (!game.map || failed) render.drawText(if (failed) "FAIL" else "TRACE",12,52,PALE,1)
    }
    override fun audio(audio: AudioContext) = game.audio(audio)
    override fun cleanup() = game.cleanup()
}
