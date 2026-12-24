package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import kotlin.test.*

class LabyrinthTest {
    private val idle = InputState()
    private fun pad(button: InputButton) = InputState().apply { set(button) }
    private fun Astralia.tap(button: InputButton) {
        update(pad(button))
        update(idle)
    }

    @Test fun hardModeEndsOnDeathAndRetainsTheSeedForARetry() {
        val g = Astralia().apply { seed = 0x1af142 }
        g.tap(DOWN)
        g.tap(DOWN)
        g.tap(RIGHT)
        assertTrue(g.hard)
        g.tap(START)
        val start = g.here
        assertEquals(0x1af142,g.world.seed)
        g.health = 1
        g.grace = 0
        g.hostileHit(g.body.x,g.body.y+18)
        repeat(DEATH_DURATION-1) { g.update(idle) }
        assertTrue(g.title && g.runOver)
        assertEquals(0x1af142,g.seed)
        g.tap(A)
        assertFalse(g.runOver)
        g.tap(START)
        assertTrue(g.hard)
        assertSame(start,g.here)
        assertEquals(0,g.deaths)
        assertEquals(g.capacity,g.health)
    }

    @Test fun warpPreservesProgressAndRestoresTheArenaExits() {
        val g = Astralia().apply { begin(1,hardMode=true) }
        val arena = g.world.cells[g.world.lairs[0]]
        g.body.reset(arena.x+125,arena.y+16)
        g.update(idle)
        g.summon()
        g.body.gear = Gear.BOOSTER
        g.health = 3
        g.tap(START)
        g.tap(L)
        assertEquals(PausePage.SETTINGS,g.pausePage)
        assertEquals(0,g.settingsRow)
        g.tap(A)
        g.tap(A)
        assertTrue(g.paused && g.inBattle)
        g.tap(A)
        g.tap(LEFT)
        g.tap(A)
        assertFalse(g.paused || g.inBattle)
        assertEquals(g.world.start,g.here.id)
        assertEquals(3,g.health)
        assertEquals(Gear.BOOSTER,g.gear)
        assertEquals(0,g.deaths)
        assertEquals(0,arena.gates)
    }

    @Test fun theHydraNeedsTwoSeparateUpPresses() {
        val g = Astralia().apply { begin(0x1af142) }
        g.owned = 31
        g.world.unlock(31)
        val entry = g.world.cells[g.world.guardianDoors[3]]
        g.body.reset(entry.centerX,entry.y+16)
        g.update(idle)
        g.tap(B)
        assertSame(entry,g.here)
        assertEquals(0,g.crossing)
        repeat(40) { g.update(pad(UP)) }
        val west = g.here
        assertTrue(west.annex && west.boss && !g.inBattle)
        val right = pad(RIGHT)
        repeat(60) { if (!g.nearAltar) g.update(right) }
        g.update(pad(R))
        assertTrue(g.nearAltar)
        repeat(24) { g.update(pad(B)) }
        assertFalse(g.inBattle)
        g.tap(UP)
        assertTrue(g.hydraBattle)
        assertEquals(184,g.fight.maximum)
    }

    @Test fun theOverlookHasARunningJumpAndLowRoute() {
        val map = Atlas().apply { generate(0x1af142); unlock(31) }
        val high = map.cells.first { it.basin == 5 }
        val low = map.cells[high.id-Atlas.COLS]
        val runner = Runner(map).apply { gear = Gear.BOOSTER }
        for (direction in intArrayOf(-1,1)) {
            runner.reset(low.x+160-direction*114,low.y+16)
            var peak = 0
            repeat(78) {
                runner.step(direction,true,false,false,false,false)
                assertTrue(runner.grounded)
                peak = maxOf(peak,runner.y-low.y)
            }
            assertEquals(40,peak)
            assertTrue((runner.x-low.centerX)*direction > 85)
        }
        runner.reset(high.x+22,high.y+16)
        repeat(23) { runner.step(1,true,false,false,false,false) }
        repeat(125) { runner.step(if (runner.x < high.x+220) 1 else 0,true,false,it == 0,true,false) }
        assertEquals(high.y+16,runner.y)
        assertTrue(runner.grounded)
        assertTrue(runner.x in high.x+225..high.x+395,"landed at ${runner.x-high.x}")
        repeat(110) { runner.step(if (runner.x > high.centerX) -1 else 0,false,false,false,false,false) }
        assertTrue(runner.y < high.y)
    }
}
