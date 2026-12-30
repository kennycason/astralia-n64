package game.astralia

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class AwakeningTest {
    private val idle = InputState()
    private val up = InputState().apply { set(UP) }
    private val back = InputState().apply { set(B) }

    private fun Astralia.useInstrument(z: Int) {
        val c = world.cells.single { it.instrument && it.zone == z }
        body.reset(c.centerX,c.y+16)
        update(idle)
        assertTrue(nearInstrument)
        update(up)
        assertEquals(0,skyTime)
        assertTrue(hasSkyMemory(z))
        update(back)
        update(idle)
    }

    private fun Astralia.walkIn(z: Int, fromRight: Boolean) {
        val hall = world.cells[world.lairs[z]]
        body.reset(hall.x+if (fromRight) 672 else -32,hall.y+16)
        cameraX = body.x
        cameraY = hall.y+105
        grace = 999
        update(idle)
        val walk = InputState().apply { set(if (fromRight) LEFT else RIGHT); set(Z) }
        repeat(62) { if (!inBattle) update(walk) }
    }

    @Test fun theSleepingShutterStopsBothApproachesUntilUpAtTheRightInstrument() {
        for (z in 0..5) for (east in listOf(false,true)) {
            val g = Astralia().apply { begin(1) }
            val hall = g.world.cells[g.world.lairs[z]]
            val initial = g.skySeen
            g.walkIn(z,east)
            assertFalse(g.inBattle)
            assertEquals(-1,g.here.lair)
            assertEquals(if (east) Way.W else Way.E,g.world.sleepingSide(g.here))
            val r = RenderContext(512)
            r.beginFrame(320,240,true)
            g.draw(r)
            assertTrue((0 until r.commandCount).any { r.commandText(it) == wakeHint(z) })
            assertEquals(0,r.droppedCommandCount)
            assertEquals(initial,g.skySeen)
            g.useInstrument((z+1)%6)
            g.walkIn(z,east)
            assertFalse(g.inBattle)
            assertTrue(hall.boss)
            g.useInstrument(z)
            assertEquals(0,g.keys)
            assertEquals(hall.links,hall.exits)
            g.walkIn(z,east)
            assertTrue(g.inBattle)
            assertSame(hall,g.target)
            assertEquals(ARRIVAL-1,g.arrivalTicks)
        }
    }

    @Test fun sleepingHallsCannotBeEnteredThroughAShaft() {
        for (above in listOf(false,true)) {
            val g = Astralia().apply { begin(0) }
            val side = if (above) Way.S else Way.N
            val approach = g.world.cells.first { it.zone >= 0 && g.world.sleepingSide(it) == side }
            val hall = g.world.cells[approach.id+if (above) -Atlas.COLS else Atlas.COLS]
            assertFalse(g.world.sawApproach(hall.zone))
            g.body.reset(hall.centerX,hall.y+if (above) 256 else -64)
            g.grace = 999
            if (above) g.update(idle)
            val jump = InputState().apply { set(A); set(DOWN,above) }
            repeat(55) {
                g.update(jump)
                assertFalse(g.inBattle)
                assertSame(approach,g.here)
            }
            assertTrue(g.world.sawApproach(hall.zone))
            g.useInstrument(hall.zone)
            assertTrue(approach.exits and side != 0)
        }
    }

    @Test fun allFiveSocketsClearTheHudOnWallsCeilingsAndFloors() {
        val g = Astralia()
        val r = RenderContext(512)
        var directions = 0
        for (seed in listOf(0,2,3,7)) {
            g.begin(seed)
            val gate = g.world.cells[g.world.deepGate]
            directions = directions or gate.seals
            g.cameraX = gate.centerX
            g.cameraY = gate.y+102
            for (open in listOf(false,true)) {
                if (open) {
                    for (i in 0..4) g.world.cells[g.world.lairs[crystalZone(i)]].boss = false
                    g.restoreGates()
                }
                r.beginFrame(320,240,true)
                g.guardianDoors(r,gate)
                // Each gem has a pale (lit) or violet (empty) left facet.
                val facets = (0 until r.commandCount).filter {
                    r.commandField(it,0) == RenderCommandType.DRAW_TRIANGLE &&
                        r.commandField(it,1) == r.commandField(it,6) &&
                        r.commandField(it,5) == (if (open) PALE else VIOLET)
                }
                assertEquals(5,facets.size)
                for (i in facets) {
                    assertTrue(r.commandField(i,2) >= 48)
                    assertTrue(r.commandField(i,7) < 214)
                }
            }
        }
        assertEquals(Way.W or Way.E or Way.N or Way.S,directions)
    }

    @Test fun anyFirstGuardianAndAllFiveCrystalsLeadToOneGate() {
        for (first in 0..4) {
            val g = Astralia().apply { begin(first) }
            val w = g.world
            val gate = w.cells[w.deepGate]
            val side = (0..3).map { 1 shl it }.single {
                gate.seals and it != 0 && w.sealKey(gate,it) == Doors.ALL
            }
            val r = RenderContext(512)
            for (i in 0..4) {
                val z = crystalZone((first+i)%5)
                g.useInstrument(z)
                assertEquals(i,g.keys.countOneBits())
                assertEquals(0,gate.exits and side)
                g.walkIn(z,false)
                g.awaitArrival()
                g.strike(g.fight.health)
                assertEquals(i+1,g.keys.countOneBits())
                assertTrue(Doors.open(Doors.inner[z],g.keys))
                assertEquals(0,gate.exits and side)
                assertTrue(g.pickupLabel.contains("CRYSTAL"))
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.drawPause(r,PausePage.SURFACE)
                    assertEquals(0,r.droppedCommandCount)
                    assertTrue((0 until r.commandCount).any { r.commandText(it) == "CRYSTALS" })
                }
                g.useInstrument(z)
                assertEquals(i+1,g.keys.countOneBits())
                assertFalse(w.cells[w.lairs[z]].boss)
            }
            assertEquals(Doors.ALL,g.keys)
            g.body.reset(gate.centerX,gate.y+16)
            repeat(GATE_DURATION) {
                g.update(idle)
                if (it < GATE_DURATION-1) {
                    assertEquals(0,gate.exits and side)
                    assertEquals(it+1,g.gateTicks)
                    r.beginFrame(320,240,true)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                    assertTrue((0 until r.commandCount).any { k ->
                        r.commandText(k) == if (it < GATE_HOLD+111) "HELL GATE" else "VIOLET DEEP"
                    })
                }
            }
            assertEquals(-1,g.gateTicks)
            assertTrue(gate.exits and side != 0)
            g.restoreGates()
            g.update(idle)
            assertEquals(-1,g.gateTicks)
            g.walkIn(3,false)
            assertFalse(g.inBattle)
            g.useInstrument(3)
            g.walkIn(3,false)
            assertTrue(g.hydraBattle)
            g.begin(first)
            assertEquals(0,g.skySeen or g.keys)
            assertEquals(0,gate.exits and side)
        }
    }
}
