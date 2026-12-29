package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.test.*

class CavernTest {
    private val idle = InputState()
    private fun pad(vararg buttons: InputButton) = InputState().apply { for (b in buttons) set(b) }

    private fun Astralia.take(item: Int) {
        val c = world.cells.first { it.item == item }
        if (c.enemy) {
            body.reset(c.centerX,c.y+16)
            update(idle)
            strike(fight.health)
        }
        body.reset(c.itemX,c.itemY-15)
        update(idle)
        assertTrue(gear and item != 0)
    }

    @Test fun bothArmsOfTheJunctionStayVisibleBelowTheShaft() {
        val g = Astralia()
        g.begin(0x1af142)
        g.world.unlock(Doors.LANTERN)
        val root = g.world.cells[g.world.junction]
        val shaft = g.world.cells[root.id+Atlas.COLS]
        for (sign in listOf(-1,1)) {
            val arm = g.world.cells[root.id+sign]
            val rock = g.world.cells[shaft.id+sign]
            for (here in listOf(root,shaft,arm)) {
                for (height in 130..350 step 11) {
                    g.window.update(g.world,here,root.centerX+sign*47,root.y+height)
                    assertTrue(g.window.shows(arm))
                    assertTrue(g.window.shows(shaft))
                    assertTrue(g.window.shows(root))
                    assertFalse(g.window.shows(rock))
                }
            }
        }
    }

    @Test fun climbingAndDroppingDoesNotSnapOrLoseThePlayer() {
        val g = Astralia()
        g.begin(0x1af142)
        g.world.unlock(Doors.LANTERN)
        val c = g.world.cells[g.world.junction]
        g.cameraX = c.centerX
        g.cameraY = c.y+105
        g.body.reset(c.centerX,c.y+16)
        val jump = pad(InputButton.A)
        val down = pad(InputButton.A,InputButton.DOWN)
        val r = RenderContext(512)
        fun step(p: InputState) {
            val x = g.cameraX
            val y = g.cameraY
            g.update(p)
            assertEquals(x,g.cameraX)
            assertTrue(abs(g.cameraY-y) <= 6)
            assertTrue(g.body.y-g.cameraY in -104..65)
            r.beginFrame(320,240)
            g.draw(r)
            assertTrue(g.window.shows(g.here))
            assertEquals(0,r.droppedCommandCount)
        }
        repeat(3) { repeat(95) { step(if (it < 87) jump else idle) } }
        assertEquals(Place.CHIMNEY,g.here.kind)
        repeat(3) { repeat(80) { step(if (it == 0) down else idle) } }
        assertSame(c,g.here)
        assertEquals(c.y+16,g.body.y)
    }

    @Test fun slideIsLearnedAndWorksFromAStoppedGateOnBothSides() {
        val g = Astralia()
        g.begin(1)
        val gate = g.world.cells.first { it.zone >= 0 && it.underpass && it.variant == 4 && it.trail != Trail.REFUGE }
        for (direction in listOf(-1,1)) {
            val p = pad(if (direction == 1) InputButton.RIGHT else InputButton.LEFT)
            for (learned in listOf(false,true)) {
                g.begin(1)
                if (learned) g.take(Gear.SLIDE)
                g.body.reset(gate.centerX-direction*99,gate.y+16)
                repeat(60) { g.update(p) }
                assertEquals(39,(gate.centerX-g.body.x)*direction)
                p.set(InputButton.DOWN)
                p.set(InputButton.A,learned)
                g.update(p)
                assertEquals(learned,g.body.slide > 0)
                p.set(InputButton.A,false)
                p.set(InputButton.DOWN,false)
                repeat(42) { g.update(p) }
                assertEquals(learned,(g.body.x-gate.centerX)*direction > 45)
                assertFalse(g.body.crouched)
            }
        }
    }

    @Test fun plantBeforeFiringAndKeepTheReticleThroughNeutral() {
        val g = Astralia()
        g.begin(1)
        val run = pad(InputButton.Z,InputButton.RIGHT)
        repeat(15) { g.update(run) }
        val x = g.body.x
        run.set(InputButton.R)
        run.set(InputButton.Z,false)
        repeat(12) { g.update(run) }
        assertEquals(x,g.body.x)
        assertEquals(0,g.body.vx)
        assertEquals(256,g.aim.x)
        assertEquals(0,g.aim.y)
        assertTrue(g.shots.all { it.life == 0 })
        val aim = pad(InputButton.R)
        aim.setLeftStick(-600,800)
        g.update(aim)
        aim.setLeftStick(0,0)
        aim.set(InputButton.B)
        g.update(aim)
        val b = g.shots.single { it.life > 0 }
        assertEquals(-153,b.dx)
        assertEquals(204,b.dy)
        assertEquals(x,g.body.x)
        aim.set(InputButton.R,false)
        aim.setLeftStick(1000,0)
        repeat(6) { g.update(aim) }
        assertTrue(g.body.x > x)
    }

    @Test fun lanceChargesWhileAimingAndDischargesOnFire() {
        val g = Astralia()
        g.begin(1)
        val start = g.here
        g.take(Gear.LANCE)
        g.body.reset(start.centerX,start.y+16)
        val p = pad(InputButton.R,InputButton.RIGHT)
        repeat(Bolt.CHARGE) { g.update(p) }
        assertEquals(Bolt.CHARGE,g.chargeTicks)
        p.set(InputButton.B)
        g.update(p)
        assertEquals(0,g.chargeTicks)
        assertTrue(g.shots.single { it.life > 0 }.charged)
        repeat(10) { g.update(p) }
        assertTrue(g.shots.any { it.life > 0 && !it.charged })
        g.update(idle)
        assertEquals(0,g.chargeTicks)
    }

    @Test fun haloClearsIncomingShotsOnlyWhileSpinning() {
        val g = Astralia()
        g.begin(1)
        g.take(Gear.HALO)
        g.awaken(0)
        val lair = g.world.cells[g.world.lairs[0]]
        g.body.reset(lair.x+80,lair.y+16)
        g.update(idle)
        g.awaitArrival()
        g.grace = 0
        val p = g.fight.petals[0]
        p.px = g.body.x*256
        p.py = (g.body.y+20)*256
        p.life = 10
        g.update(pad(InputButton.A,InputButton.RIGHT))
        assertTrue(g.body.spinning && g.haloFlash > 0)
        assertEquals(0,p.life)
        assertEquals(g.capacity,g.health)
        p.life = 10
        g.update(pad(InputButton.B))
        assertFalse(g.body.spinning)
        assertEquals(g.capacity-1,g.health)
    }

    @Test fun hydraHasThreeIndependentCrownsAndAShieldedCore() {
        val g = Astralia()
        g.begin(42)
        g.openDeep()
        val c = g.world.cells[g.world.lairs[3]]
        g.body.reset(c.x+140,c.y+16)
        g.update(idle)
        g.awaitArrival()
        val f = g.fight
        val h = f.hydra
        assertTrue(g.hydraBattle)
        g.strike(500,Hydra.CORE)
        assertEquals(Hydra.LIFE,f.health)
        for (i in listOf(1,2,0)) {
            assertEquals(i,h.partAt(f,h.x[i],h.y[i],4,4))
            assertEquals(-1,h.partAt(f,f.x,f.y,4,4))
            val before = f.health
            g.strike(99,i)
            assertEquals(before-Hydra.CROWN_HP,f.health)
            assertEquals(-1,h.partAt(f,h.x[i],h.y[i],4,4))
            assertFalse(g.complete)
        }
        assertTrue(h.exposed)
        assertEquals(Hydra.CORE,h.partAt(f,f.x,f.y,4,4))
        repeat(Patterns.PHASE_BREAK) {
            g.update(idle)
            assertTrue(f.petals.none { it.life > 0 })
        }
        repeat(50) { g.update(idle) }
        assertTrue(f.petals.any { it.life > 0 })
        assertTrue(h.flash.all { it == 0 })
        g.strike(f.health,Hydra.CORE)
        assertFalse(g.complete)
        assertTrue(g.world.ascended)
    }

    @Test fun weatherAndStoneFitBothRenderersAtCorners() {
        val g = Astralia()
        g.begin(0x1af142)
        g.world.unlock(Doors.ALL)
        val r = RenderContext(512)
        for (c in g.world.cells) if (c.zone >= 0) {
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            for (horizontal in listOf(-1,1)) for (vertical in listOf(-1,1)) {
                g.cameraX = c.centerX+horizontal*103
                g.cameraY = c.y+120+vertical*94
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                }
            }
        }
    }

    @Test fun localEnemiesUseDistinctAttacksAndTheSharedPool() {
        val world = Atlas().apply { generate(0x1af142) }
        val f = Patterns()
        val b = Runner(world)
        for (z in 0..6) {
            val c = world.cells.first { it.enemy && it.medium == null && !it.sunblade &&
                (if (z == 6) it.sentry else it.zone == z && !it.sentry && !it.mutation) }
            b.reset(c.centerX-48,c.y+16)
            f.enter(c,b)
            var warned = false
            var spread = 0
            var gravity = 0
            repeat(144) {
                f.update(c,b,false)
                if (f.warning > 0) warned = true
                spread = maxOf(spread,f.petals.count { it.life > 0 })
                for (p in f.petals) if (p.life > 0) gravity = minOf(gravity,p.gravity)
            }
            assertEquals(z == 0 || z == 5,warned)
            assertEquals(z == 4 || z == 5,gravity < 0)
            assertTrue(spread >= listOf(0,3,2,2,5,3,8)[z],"zone $z, pool $spread")
        }
    }
}
