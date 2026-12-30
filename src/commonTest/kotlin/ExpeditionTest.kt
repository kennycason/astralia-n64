package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.test.*

class ExpeditionTest {
    private fun pad(vararg buttons: InputButton) = InputState().apply { for (b in buttons) set(b) }
    private val idle = pad()
    private val fire = pad(InputButton.B)
    private val jump = pad(InputButton.A)
    private val pause = pad(InputButton.START)

    @Test fun slideSprintClimbAndDropOnAllFiveHiddenRoutes() {
        val g = Astralia()
        var sides = 0
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            g.owned = 31
            for (base in g.world.cells.filter { it.trail == Trail.RUNWAY }) {
                val east = base.links and Way.W != 0
                sides = sides or if (east) 1 else 2
                val vent = g.world.cells[base.id+if (east) -1 else 1]
                val tip = g.world.cells[base.id+Atlas.COLS]
                assertTrue(vent.underpass && vent.secret && tip.guarded && tip.secret)
                val forward = if (east) InputButton.RIGHT else InputButton.LEFT
                val back = if (east) InputButton.LEFT else InputButton.RIGHT
                val wings = base.wingGate
                g.body.gear = Gear.BOOSTER or Gear.JETS or (if (wings == 2) Gear.PINION else 0)
                g.world.unlock(Doors.ALL)
                g.body.reset(vent.x+if (east) 24 else 296,vent.y+16)
                val walk = pad(forward)
                repeat(80) { g.update(walk) }
                assertEquals(39,abs(g.body.x-vent.centerX))
                assertFalse(base.seen)
                g.body.gear = g.gear or Gear.SLIDE
                g.update(pad(forward,InputButton.DOWN,InputButton.A))
                assertTrue(g.body.slide > 0)
                val sprint = pad(forward,InputButton.Z)
                val plate = base.switchX
                if (plate != 0) {
                    repeat(140) { g.update(walk) }
                    assertEquals(plate,base.switchX)
                    assertTrue(base.blocks.take(base.count).any { it.bottom == base.y+224 && !it.oneWay })
                    val retreat = pad(back)
                    repeat(150) { g.update(retreat) }
                }
                repeat(125) { g.update(sprint) }
                assertSame(base,g.here)
                assertEquals(0,base.switchX,"zone ${base.zone}, x ${g.body.x-base.x}")
                assertFalse(tip.seen)
                val retreat = pad(back)
                repeat(74) { g.update(retreat) }
                g.update(pad(InputButton.L,InputButton.R))
                assertTrue(abs(g.body.x-base.centerX) <= 8)
                repeat(if (wings == 1) 135 else 175) { t ->
                    g.update(if (t%40 == 39 && t < wings*40) idle else jump)
                }
                if (wings == 1) {
                    assertEquals(base.y+176,g.body.y)
                    g.update(idle)
                    repeat(85) { g.update(jump) }
                }
                assertSame(tip,g.here)
                assertTrue(g.body.grounded && tip.enemy)
                val item = tip.item
                val right = pad(InputButton.RIGHT)
                repeat(40) { g.update(right) }
                assertTrue(abs(g.body.x-tip.itemX) <= 18)
                assertTrue(item != 0 && g.gear and item == 0)
                g.strike(g.fight.health)
                assertTrue(g.sparks.any { it.remaining > 0 })
                g.update(idle)
                assertEquals(item,g.gear and item)
                assertFalse(tip.cache)
                g.update(pad(InputButton.DOWN,InputButton.A))
                repeat(84) { g.update(idle) }
                assertSame(base,g.here)
            }
        }
        assertEquals(3,sides)
    }

    @Test fun homingVolleyUsesIndependentLocksAndNeverExceedsPods() {
        val g = Astralia()
        val upgrades = intArrayOf(Gear.SWARM,Gear.BARRAGE,Gear.SEEKER,Gear.SALVO)
        var pods = 0
        for (n in 0..4) {
            g.begin(0x1af142)
            if (n > 0) pods = pods or upgrades[n-1]
            g.body.gear = pods
            g.world.unlock(Doors.ALL)
            val c = g.world.cells.first { it.zone == 3 && it.wisps == 7 && it.links and Way.S == 0 }
            g.body.reset(c.x+40,c.y+16)
            g.cameraX = c.centerX
            g.cameraY = c.y+102
            g.update(fire)
            assertTrue(g.shots.any { it.life > 0 })
            assertEquals(n,g.missiles.active)
            repeat(MissileRack.FLIGHT) {
                g.update(idle)
                assertTrue(g.missiles.active <= n)
            }
            assertEquals(0,g.missiles.active)
            if (n == 4) assertTrue(c.wisps.countOneBits() <= 1)
        }
    }

    @Test fun rippleExpandsAndPiercesFliers() {
        val g = Astralia().apply { begin(0x1af142) }
        val c = g.world.cells.first { it.wisps == 7 }
        c.enemy = false
        val shot = Bolt()
        val y = c.wispY(1,g.tick)+23
        shot.fire(c.wispX(1,g.tick)-99,y,256,0,Relic.RIPPLE)
        assertEquals(6,shot.radius)
        repeat(11) { shot.advance(g) }
        assertEquals(23,shot.radius)
        assertEquals(0,c.wisps and 2)
        assertTrue(shot.life > 0 && g.sparks.any { it.remaining > 0 })
    }

    @Test fun theArenaStaysOpenUntilThePlayerClearsTheThreshold() {
        val g = Astralia().apply { begin(1) }
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        g.body.reset(c.x+8,c.y+16)
        repeat(22) { g.update(fire) }
        assertEquals(c.x+8,g.body.x)
        assertFalse(g.inBattle)
        assertEquals(c.links,c.exits)
        val left = pad(InputButton.LEFT)
        repeat(20) { g.update(left) }
        assertNotSame(c,g.here)
        val right = pad(InputButton.RIGHT)
        repeat(100) { if (!g.inBattle) g.update(right) }
        assertTrue(g.inBattle)
        assertTrue(g.body.x-c.x in 56..58)
        assertEquals(Way.E,c.exits)
    }

    @Test fun fullSpeedAndStoredBurstHintsEachAppearOncePerRun() {
        val g = Astralia().apply { begin(1) }
        val run = pad(InputButton.RIGHT,InputButton.Z)
        val store = pad(InputButton.DOWN)
        g.body.gear = Gear.BOOSTER
        val c = g.world.cells[g.world.start+1]
        repeat(2) { pass ->
            g.timer = 0
            g.body.reset(c.x+24,c.y+16)
            repeat(70) { g.update(run) }
            assertTrue(g.body.boosted)
            assertEquals(pass == 0,g.lessons.text.contains("FULL SPEED"))
            g.update(store)
            assertTrue(g.body.bank > 0)
            assertEquals(pass == 0,g.lessons.text.contains("BURST READY"))
        }
    }

    @Test fun arrivalFreezesInMenusWhileTheClockRunsUntilTheFinale() {
        val g = Astralia().apply { begin(1) }
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        fun visit() {
            g.body.reset(c.x+80,c.y+16)
            g.timer = 0
            g.update(idle)
        }
        visit()
        assertEquals(ARRIVAL-1,g.arrivalTicks)
        g.update(pause)
        repeat(100) { g.update(idle) }
        g.update(pause)
        assertEquals(103,g.runTicks)
        assertEquals(ARRIVAL-1,g.arrivalTicks)
        g.awaitArrival()
        g.health = 1
        g.grace = 0
        repeat(400) { if (g.deaths == 0) g.update(idle) }
        assertEquals(1,g.deaths)
        repeat(DEATH_DURATION-1) { g.update(idle) }
        assertFalse(g.inBattle)
        visit()
        assertEquals("",g.lessons.text)
        g.openDeep()
        val lair = g.world.cells[g.world.lairs[3]]
        g.body.reset(lair.x+80,lair.y+16)
        g.update(idle)
        g.awaitArrival()
        for (i in 0..2) g.strike(Hydra.CROWN_HP,i)
        g.strike(g.fight.health,Hydra.CORE)
        val iris = g.runTicks
        repeat(Finale.IRIS) { g.update(idle) }
        assertEquals(iris+Finale.IRIS,g.runTicks)
        g.visitWitness()
        g.strike(g.fight.health)
        repeat(Empyrean.RELEASE) { g.update(idle) }
        g.chooseHome()
        assertTrue(g.complete)
        val ticks = g.runTicks
        repeat(40) { g.update(idle) }
        assertEquals(ticks,g.runTicks)
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        val text = (0 until r.commandCount).map { r.commandText(it) }
        assertTrue("CLEAR TIME" in text && "DEATHS" in text)
        g.begin(1)
        assertEquals(0,g.deaths)
        assertEquals(0,g.runTicks)
        g.awaken(0)
        visit()
        assertEquals(ARRIVAL-1,g.arrivalTicks)
    }
}
