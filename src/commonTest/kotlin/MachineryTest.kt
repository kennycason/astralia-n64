package game.astra

import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class MachineryTest {
    @Test fun bothMachinesAppearInClearLanesAndLeaveSafeApproaches() {
        val w = Atlas()
        val body = Runner(w)
        val saw = mutableSetOf<Int>()
        val arcs = mutableSetOf<Int>()
        repeat(32) { seed ->
            w.generate(seed)
            w.openEmpyrean()
            w.unlock(Doors.ALL)
            for (c in w.cells) {
                val trap = c.trap.toInt()
                if (trap != RAIL_SAW && trap != ARC) continue
                assertFalse(c.trial || c.shrine || c.chart || c.crossing || c.cache || c.lair >= 0)
                assertTrue(c.links and Way.S == 0 && c.door < 0 && c.item == 0)
                for (side in listOf(-1,1)) {
                    body.reset(c.centerX+side*72,c.y+16)
                    assertFalse((0..127).any { c.ventHits(body,it) })
                }
                if (trap == RAIL_SAW) {
                    saw.add(c.zone)
                    for (tick in 0..127) {
                        val x = c.sawX(tick)
                        assertTrue(x in c.centerX-24..c.centerX+24)
                        body.reset(x,c.y+16)
                        assertTrue(c.ventHits(body,tick))
                        body.reset(x,c.y+49)
                        assertFalse(c.ventHits(body,tick))
                    }
                } else {
                    arcs.add(c.zone)
                    val first = (0..127).single { c.erupting(it) }
                    body.reset(c.centerX,c.y+16)
                    for (dt in -34..93) assertEquals(dt in 0..35,c.ventHits(body,first+dt))
                    body.reset(c.centerX,c.y+43)
                    assertFalse(c.ventHits(body,first))
                }
            }
        }
        assertEquals((0..6).toSet(),saw)
        assertEquals(saw,arcs)
    }

    @Test fun refillsHealOneInBothWorldsAndOnlyUpgradesHaveStatues() {
        val g = Astra().apply { begin(1); world.openEmpyrean(); restoreGates() }
        val r = RenderContext(512)
        val capacity = g.capacity
        for (tower in listOf(false,true)) {
            val c = g.world.cells.first { it.tower == tower && it.cache && !it.heartPiece && !it.enemy && it.links and Way.S == 0 }
            g.body.reset(c.pickupX,c.y+16)
            g.health = capacity-2
            g.grace = 100
            g.update(InputState())
            assertEquals(capacity-1,g.health)
            assertEquals(capacity,g.capacity)
            assertFalse(c.cache)
            assertEquals(0,g.heartPieces)
            r.beginFrame(320,240,true)
            g.drawLifePickup(r,c)
            assertEquals(2,r.commandCount)
        }
        for (c in g.world.cells.filter { it.shrine || it.heartPiece }) {
            r.beginFrame(320,240,true)
            g.drawLifePickup(r,c)
            assertTrue(r.commandCount > 2)
        }
    }
}
