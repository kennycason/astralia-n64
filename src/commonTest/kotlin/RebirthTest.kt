package game.astralia

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class RebirthTest {
    private val idle = InputState()
    private val fire = InputState().apply { set(B) }
    private val r = RenderContext(512)

    @Test fun lethalHitHoldsTheSceneThenReturnsToTheLatestCheckpoint() {
        val g = Astralia().apply { begin(1) }
        g.awaken(0)
        val home = g.world.cells[g.world.lairs[0]]
        g.body.reset(home.x+80,home.y+16)
        g.update(idle)
        g.awaitArrival()
        g.strike(g.fight.health)
        g.awaken(1)
        val c = g.world.cells[g.world.lairs[1]]
        g.body.reset(c.x+398,c.y+16)
        g.cameraX = c.x+411
        g.cameraY = c.y+115
        g.body.gear = Gear.JETS or Gear.SEEKER
        g.update(idle)
        g.awaitArrival()
        val held = InputState().apply { set(A); set(RIGHT); set(B) }
        repeat(15) { g.update(held) }
        assertFalse(g.body.grounded)
        g.health = 1
        g.grace = 0
        g.fight.emit(g.body.x,g.body.y+18,0,0)
        g.update(held)
        val x = g.body.x
        val y = g.body.y
        val cx = g.cameraX
        val cy = g.cameraY
        val time = g.fight.time
        held.set(START)
        for (age in 1 until DEATH_DURATION) {
            assertEquals(age,g.deathTicks)
            assertEquals(0,g.health)
            assertEquals(1,g.deaths)
            assertSame(c,g.target)
            assertTrue(g.inBattle && !g.paused)
            assertEquals(time,g.fight.time)
            assertEquals(x,g.body.x)
            assertEquals(y,g.body.y)
            assertEquals(cx,g.cameraX)
            assertEquals(cy,g.cameraY)
            assertEquals(0,g.missiles.active)
            for (threeD in listOf(false,true)) {
                r.beginFrame(320,240,threeD)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                if (age == 10) assertTrue((0 until r.commandCount).any {
                    r.commandField(it,1) == x-cx+160-85 && r.commandField(it,2) == cy+120-y-g.body.height/2
                })
            }
            g.update(held)
        }
        assertSame(home,g.here)
        assertEquals(0,g.deathTicks)
        assertEquals(1,g.deaths)
        assertEquals(g.capacity,g.health)
        assertFalse(g.inBattle)
        assertEquals(0,c.gates)
        assertEquals(Gear.JETS or Gear.SEEKER,g.gear)
        assertEquals(Relic.PLUME,g.owned)
    }

    @Test fun wardAndDamageHaveDistinctReactionsAndGraceIgnoresRepeatHits() {
        val g = Astralia().apply { begin(1) }
        g.body.gear = Gear.WARD
        g.grace = 0
        fun hit() = assertTrue(g.hostileHit(g.body.x,g.body.y+19))
        hit()
        assertEquals(36,g.hitTicks)
        assertEquals(0,g.lostHearts)
        assertEquals(g.capacity,g.health)
        repeat(45) { g.update(idle) }
        hit()
        assertEquals(1,g.lostHearts)
        assertEquals(36,g.hitTicks)
        g.update(idle)
        hit()
        assertEquals(35,g.hitTicks)
        assertEquals(g.capacity-1,g.health)
        repeat(35) { g.update(idle) }
        assertEquals(0,g.hitTicks)
    }

    @Test fun theMantisAnswersAcrossAnOpenSeamAndItsWarningCanBeDodged() {
        for (dodge in listOf(false,true)) {
            val g = Astralia().apply { begin(1) }
            val root = g.world.cells[g.world.junction]
            val mantis = g.world.cells[root.id+1]
            g.body.reset(root.x+280,root.y+16)
            g.grace = 0
            g.cameraX = g.body.x
            g.cameraY = root.y+102
            g.update(fire)
            repeat(30) { g.update(idle) }
            assertEquals(1,mantis.wounds)
            assertSame(root,g.here)
            r.beginFrame(320,240,true)
            g.draw(r)
            // The alert above the mantis is drawn as a stem and a dot.
            val x = g.enemyX(mantis)-g.cameraX+160
            val y = g.cameraY+120-g.enemyY(mantis)-50
            assertTrue((0 until r.commandCount).any {
                r.commandField(it,1) == x-1 && r.commandField(it,2) == y-7 &&
                    r.commandField(it,3) == 3 && r.commandField(it,4) == 7
            })
            val jump = InputState().apply { set(A,dodge) }
            repeat(85) { g.update(if (it in 30..70) jump else idle) }
            assertSame(root,g.here)
            assertEquals(if (dodge) g.capacity else g.capacity-1,g.health)
        }
    }

    @Test fun hostileShotsRespectClosedPassages() {
        val g = Astralia().apply { begin(1) }
        val root = g.here
        val right = g.world.cells[root.id+1]
        right.exits = right.exits and Way.W.inv()
        val shot = Bolt()
        shot.fire(right.x+2,right.y+35,-86,0,RETURN_SHOT)
        shot.advance(g)
        assertEquals(0,shot.life)
    }

    @Test fun aPodCanScoutAnEmptyRoomAndLockOntoAnArrivingFlier() {
        val g = Astralia().apply { begin(1) }
        val c = g.here
        c.variant = 0
        g.body.gear = Gear.SEEKER
        g.update(fire)
        assertEquals(1,g.missiles.active)
        // Isolate the rocket. The arriving target is above the firing lane.
        for (b in g.shots) b.life = 0
        repeat(4) { g.update(idle) }
        c.wisps = 2
        repeat(48) { g.update(idle) }
        assertEquals(0,c.wisps)
        assertEquals(0,g.missiles.active)
    }

    @Test fun rapidRippleWithFourRocketsFitsBothRenderers() {
        val g = Astralia().apply { begin(0x1af142) }
        g.owned = 31
        g.world.unlock(Doors.ALL)
        g.body.gear = (1 shl Gear.COUNT)-1
        g.selected = Relic.RIPPLE
        val room = g.world.cells.first { it.zone == 3 && it.wisps == 7 && it.links and Way.S == 0 }
        g.body.reset(room.x+40,room.y+16)
        g.cameraX = room.centerX
        g.cameraY = room.y+102
        repeat(120) { tick ->
            g.update(fire)
            if (tick == 0) assertEquals(4,g.missiles.active)
            for (threeD in listOf(false,true)) {
                r.beginFrame(320,240,threeD)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
        }
    }

    @Test fun aMissileRetargetsWhenTheBeamWinsTheRace() {
        val g = Astralia().apply { begin(1) }
        val c = g.here
        c.variant = 0
        c.wisps = 6
        g.body.gear = Gear.SEEKER
        g.update(fire)
        for (b in g.shots) b.life = 0
        repeat(5) { g.update(idle) }
        // Remove the first lock after launch, as a faster shot would.
        g.scatter(c,1)
        g.update(idle)
        assertEquals(1,g.missiles.active)
        repeat(60) { g.update(idle) }
        assertEquals(0,c.wisps)
    }
}
