package game.astra

import com.kengine.PortableReplay
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs

/** A controller-driven opener. Then skip only travel to stress each later arena. */
class AstraReplay : PortableReplay<Astra>(Astra(true)) {
    companion object {
        private const val FETCH = 1980
        private const val DETOUR = 300
        private const val COURT = FETCH+DETOUR+1480-375
        private const val TUNNEL = 155
        private const val SIGNAL = 940
        private const val FORGE = 204
        private const val VISIT = 150
        private const val TOUR = VISIT*Atlas.ZONES*2
        private const val INTRO = FETCH+2220-150
        private const val BATTLE = 1750
        private const val EYE = 660
        private const val HALLS = INTRO+5*BATTLE+GATE_DURATION+EYE
        private const val ASCENT = 4400
        const val LENGTH = COURT + TUNNEL + SIGNAL + FORGE + TOUR + HALLS + ASCENT + Finale.REST + 90
    }
    private val order = intArrayOf(1,4,2,5,3)
    private val pad = InputState()
    private var frame = 0

    private fun fire() {
        if (!game.inBattle) {
            pad.set(InputButton.RIGHT)
            return
        }
        if (game.arrivalTicks > 0) return
        val p = game.fight
        val z = game.target.zone
        val beat = p.patternTick%180
        val special = p.hazard.attack
        if ((special == GuardianAttack.GEYSERS || special == GuardianAttack.SPORES || special == GuardianAttack.ICE ||
                special == GuardianAttack.ECLIPSE) &&
            p.hazard.age in 0..32) {
            val offset = p.hazard.sidestepX()-game.body.x
            if (abs(offset) > 4) {
                pad.set(if (offset > 0) InputButton.RIGHT else InputButton.LEFT)
                return
            }
        }
        if (special == GuardianAttack.ANTLERS || special == GuardianAttack.CANOPY ||
            p.laser.cue == "DUCK" && p.laser.remaining > 0) {
            pad.set(InputButton.DOWN)
            pad.set(InputButton.B)
            return
        }
        if (z == 5) {
            // Let the bell commit, sidestep its slam and duck the high note.
            if (beat in 31..58) {
                pad.set(if (p.mark < game.target.x+115) InputButton.RIGHT else InputButton.LEFT)
                return
            }
        }
        // Walk out of a locked column, alternating between two firing spots.
        if (p.laser.vertical && p.laser.remaining > Laser.LIVE+17) {
            val right = p.patternTick/180%2 == 0
            pad.set(if (right) InputButton.RIGHT else InputButton.LEFT)
            return
        }
        val part = if (game.hydraBattle) p.hydra.firstLiving() else Hydra.CORE
        val x = (if (part == Hydra.CORE) p.x else p.hydra.x[part]) - game.body.x
        val y = (if (part == Hydra.CORE) p.y else p.hydra.y[part]) - game.palm
        // Get close enough for the outer Orbit bolts to catch each crown.
        if (part != Hydra.CORE && abs(x) > 55) {
            pad.set(if (x > 0) InputButton.RIGHT else InputButton.LEFT)
            return
        }
        val length = maxOf(1,abs(x),abs(y))
        pad.setLeftStick(1000*x/length,1000*y/length)
        pad.set(InputButton.B)
        pad.set(InputButton.R)
        // Clear low attacks without dropping aim.
        if (p.laser.cue == "JUMP" && p.laser.remaining in 1..Laser.LIVE+20 ||
            special == GuardianAttack.FAULT && p.hazard.age in 16..59 ||
            special == GuardianAttack.SURF && p.hazard.age in 25..68 ||
            special == GuardianAttack.CHIMES && p.hazard.age in 29..59 ||
            special == GuardianAttack.AFTERSHOCK && p.hazard.age in 27..64 ||
            z == Empyrean.ZONE && beat in 123..168 ||
            z == 3 && p.hydra.exposed && p.windup >= 10 ||
            z == 1 && beat in 134..173 || z == 2 && beat in 40..88 || z == 5 && beat in 78..100) pad.set(InputButton.A)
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
        if (i == 0) {
            // Resume at the post-Lantern junction for the isolated wall-jump
            // trace. The full controller run below earns Plume in combat.
            game.owned = Relic.PLUME
            game.world.cells[game.world.lairs[0]].boss = false
            game.restoreGates()
            val c = game.world.cells[game.world.junction]
            place(c,c.x+80,c.y+16)
        }
        when {
            t == 55 -> pad.set(InputButton.DOWN)
            t == 70 -> pad.set(InputButton.C_UP)
            t == 111 -> pad.set(InputButton.UP)
            t == 150 -> pad.set(InputButton.A)
            i in 0..42 -> pad.set(InputButton.RIGHT)
            i in 53..337 -> pad.set(InputButton.A,(i-53)%95 < 87)
            i in 338..507 && body.y < game.world.cells[game.world.junction].y+496 -> {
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
            t == 780 -> pad.set(InputButton.L)
            t == 808 -> pad.set(InputButton.DOWN)
            t == 819 -> pad.set(InputButton.A)
            t == 900 -> pad.set(InputButton.B)
        }
        game.update(pad)
        if (t == 155 && game.world.seed != 0x1af142 ||
            t == 661 && game.selected != Relic.ECHO ||
            t == 850 && (!game.confirming || game.leaveFocus) ||
            t == 933 && (game.paused || game.title || game.selected != Relic.ECHO)) fail()
    }

    // Follow both bends with real controller input. Plant at the middle
    // of each shaft so all four seeded lengths use the same jump cadence.
    private fun runTo(x: Int, east: Boolean) {
        if (if (east) game.body.x < x-2 else game.body.x > x+2) {
            pad.set(if (east) InputButton.RIGHT else InputButton.LEFT)
            pad.set(InputButton.Z)
            pad.set(InputButton.B)
        } else {
            pad.set(InputButton.R)
        }
    }

    private fun fetch(t: Int, stop: Int) {
        val a = game.world
        when (t) {
            in 20..489 -> runTo(a.cells[a.ascent].centerX,true)
            in 490..774 -> pad.set(InputButton.A,(t-490)%95 < 87)
            in 775..1084 -> runTo(a.cells[a.relay].x+120,false)
            in 1085..1174 -> pad.set(InputButton.A)
            1180 -> {
                pad.set(InputButton.DOWN)
                pad.set(InputButton.A)
            }
            in 1220..1519 -> runTo(a.cells[a.junction].centerX,false)
            in 1520..1804 -> pad.set(InputButton.A,(t-1520)%95 < 87)
            in 1805 until FETCH -> runTo(stop,false)
        }
        game.update(pad)
        if (t == 300 && game.gear != 0 || t == 1175 && !game.body.hasBooster ||
            t == FETCH-1 && (game.here.row != a.cells[a.junction].row || abs(game.body.x-stop) > 4)) fail()
    }

    private fun explore(frame: Int) {
        if (frame == 0) game.begin(0x1af142)
        val porch = game.world.cells[game.world.entrances[0]]
        if (frame < FETCH) return fetch(frame,porch.centerX)
        if (frame < FETCH+DETOUR) {
            val west = frame < FETCH+DETOUR/2
            runTo(if (west) porch.x-240 else porch.centerX,!west)
            game.update(pad)
            return
        }
        val t = frame-FETCH-DETOUR+375
        val stationX = game.world.cells[porch.door].centerX+640
        when {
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
        if (frame == COURT-1 && game.body.airJumps != 1) fail()
        if (t == 395 && !game.nearDoor || t == 499 && !game.here.interior ||
            t == 1005 && (game.charts != 1 || !game.body.hasSlide) || t == 1080 && game.pausePage != PausePage.SURFACE) fail()
    }

    // Keep the learned move, skip travel to a solid gate, then use real
    // walk and crouch inputs through the 32-pixel clearance.
    private var gateX = 0
    private fun slide(t: Int) {
        if (t == 0) {
            val gate = game.world.cells.first { it.trail == Trail.VENT }
            gateX = gate.x
            game.body.reset(gate.x+26,gate.y+16)
            game.cameraX = gate.centerX
            game.cameraY = gate.y+102
        }
        pad.set(InputButton.RIGHT,t < 98)
        pad.set(InputButton.DOWN,t == 47)
        pad.set(InputButton.A,t == 47)
        game.update(pad)
        if (t == 56 && game.body.slide == 0 || t == 120 && (game.body.x < gateX+210 || game.body.crouched))
            fail()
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
        if (t == FORGE-1 && (!game.body.hasBreaker || game.here.id != seam+1)) fail()
    }

    private fun tour(t: Int) {
        // Seed 1 has an open-floor encounter for each of the twelve patrols.
        if (t == 0) game.begin(1)
        val stop = t/VISIT
        val zone = stop%Atlas.ZONES
        val medium = stop >= Atlas.ZONES
        val elapsed = t%VISIT
        if (elapsed == 0) {
            // Start the dodge on a full floor, away from open shafts.
            val c = game.world.cells.first { it.zone == zone && it.enemy &&
                it.links and Way.S == 0 && !it.ramp &&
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
        if (medium && (game.here.medium == null || game.here.zone != zone)) fail()
    }

    override fun update(input: InputState) {
        pad.reset()
        val segment = frame-COURT-TUNNEL-SIGNAL-FORGE-TOUR
        if (frame < COURT) {
            explore(frame++)
            return
        }
        if (frame < COURT+TUNNEL) {
            slide(frame++ - COURT)
            return
        }
        if (segment < -FORGE-TOUR) {
            signal(frame++ - COURT - TUNNEL)
            return
        }
        if (segment < 0) {
            if (segment < -TOUR) forge(segment+FORGE+TOUR) else tour(segment+TOUR)
            frame++
            return
        }
        if (segment == 0) {
            game.begin(1)
            game.awaken(0)
        }
        if (segment < FETCH) {
            fetch(segment,game.world.cells[game.world.junction].x+80)
        } else if (segment < INTRO) {
            val t = segment-FETCH+150
            pad.set(InputButton.RIGHT,t in 150..239 || t in 258..283)
            pad.set(InputButton.A,t in 248..257)
            pad.set(InputButton.R,t == 258)
            pad.set(InputButton.DOWN,t == 240)
            pad.set(InputButton.Z,t in 150..239)
            if (t in 284..2019 && game.owned == 0) {
                if (game.inBattle) fire() else game.followLanternRoute(pad,t)
            }
            pad.set(InputButton.START,t == 2030 || t == 2160)
            if (t == 2050 || t == 2060) pad.set(InputButton.R)
            if (t == 2110) pad.set(InputButton.UP)
            game.update(pad)
            if (t == 238 && !game.body.boosted ||
                t == 253 && (game.body.bank == 0 || game.body.grounded) || t == 264 && game.body.burst == 0 ||
                t == 288 && game.inBattle || t == 1400 && !game.inBattle ||
                t == 2028 && game.owned != Relic.PLUME ||
                t == 2100 && (game.pausePage != PausePage.INVENTORY || game.inventory.current != Item.PLUME) ||
                t == 2140 && game.inventory.current != Item.BOOSTER) fail()
        } else if (segment < HALLS) {
            val index = minOf(order.lastIndex,(segment-INTRO)/BATTLE)
            val z = order[index]
            val elapsed = segment-INTRO-index*BATTLE-if (z == 3) GATE_DURATION else 0
            if (elapsed == -GATE_DURATION) {
                val gate = game.world.cells[game.world.deepGate]
                place(gate,gate.centerX,gate.y+16)
            }
            val lair = game.world.cells[game.world.lairs[z]]
            if (elapsed == 0) {
                if (!game.world.accessible(z,game.keys) || z == 3 && game.gateTicks != -1) fail()
                game.awaken(z)
                // Walk in past the western skull and let the shutter close.
                val approach = game.world.cells[lair.id-1]
                val x = lair.x-32
                game.body.reset(x,lair.y+16+approach.rampRise(x))
                game.cameraX = x
                game.cameraY = lair.y+102
            }
            // Keep the Stag's spread for the Bell and the three crowns.
            if (elapsed >= 2 && lair.boss) {
                if (game.body.x < lair.x) pad.set(InputButton.RIGHT) else fire()
            }
            game.update(pad)
            if (elapsed == (if (z == 3) BATTLE+EYE else BATTLE)-1 && lair.boss) fail()
        } else if (segment < HALLS+ASCENT) {
            if (!game.world.ascended) fail()
            // Allow a full collapse after a late kill, then pick up
            // the six Life Stars and six vault memories for the longer duel.
            val n = segment-HALLS-Finale.IRIS
            if (n in 0 until Atlas.ZONES*24 && n%12 == 0) {
                val memory = n%24 == 12
                val c = game.world.cells.first { it.zone == n/24 && (if (memory) it.shard else it.shrine) }
                place(c,if (memory) c.centerX else c.pickupX,c.y+16)
            } else if (n >= Atlas.ZONES*24) {
                val walk = n-Atlas.ZONES*24
                if (walk == 0) {
                    val bridge = game.world.cells[game.world.lairs[3]+1]
                    place(bridge,bridge.centerX-64,bridge.y+96)
                }
                if (walk < 70) pad.set(InputButton.RIGHT)
                else if (walk == 70) {
                    if (!game.here.cosmic) fail()
                    val door = game.world.cells[Tower.DOOR]
                    place(door,door.centerX,door.y+16)
                } else if (walk == 82) pad.set(InputButton.UP)
                else if (walk == 150) {
                    if (game.here.id != Tower.FOOT) fail()
                    val chart = game.world.cells.first { it.tower && it.chart }
                    place(chart,chart.centerX,chart.y+16)
                } else if (walk == 154 || walk == 206) pad.set(InputButton.START)
                else if (walk in 220..420 && (walk-220)%50 == 0) {
                    if (game.charts and Tower.MAP == 0 || game.paused) fail()
                    val tier = 1+(walk-220)/50
                    val c = game.world.cells.first { it.cosmic && it.sky == tier && it.links and Way.N != 0 }
                    place(c,c.centerX,c.y+16)
                } else if (walk < 470) {
                    if (walk >= 220) pad.set(InputButton.A)
                } else if (walk == 470) {
                    val rest = game.world.cells[game.world.tower.rest]
                    place(rest,rest.x+272,rest.y+16)
                } else if (!game.homeward) fire()
                else if (game.releaseTicks < 0 && !game.complete) {
                    if (game.nearHome) pad.set(InputButton.UP) else pad.set(InputButton.RIGHT)
                }
            }
            game.update(pad)
        } else {
            game.update(pad)
            if (!game.complete || frame == LENGTH-1 && game.endingTick < Finale.REST) fail()
        }
        frame = (frame+1)%LENGTH
    }

    override fun drawStatus(render: RenderContext) {
        if (!game.paused || failed) render.drawText(if (failed) "FAIL" else "TRACE",12,52,PALE,1)
    }
}

// The same controller route works without the booster or an extra jump.
internal fun Astra.followLanternRoute(pad: InputState, t: Int) {
    val fork = world.cells[world.junction]
    val level = here.row-fork.row
    val goal = when (level) {
        -2 -> world.cells[world.ascent].centerX
        -1 -> fork.centerX
        0 -> fork.centerX+3*320
        else -> fork.centerX+2*320
    }
    if (body.grounded && (level >= 2 || abs(body.x-goal) > 5)) {
        pad.set(if (level >= 2 || body.x < goal) InputButton.RIGHT else InputButton.LEFT)
        pad.set(InputButton.Z)
        if (level < 0) pad.set(InputButton.B)
    } else {
        pad.set(InputButton.R)
        pad.set(InputButton.A,t%95 < 87)
    }
}
