package game.astralia

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class OpeningTest {
    private val render = RenderContext(512)
    private val idle = InputState()

    private fun Astralia.labels(): List<String> {
        render.beginFrame(320,240,true)
        draw(render)
        assertEquals(0,render.droppedCommandCount)
        return (0 until render.commandCount).map { render.commandText(it) }
    }

    @Test fun previewMatchesTheRunAndReusingTheAtlasResetsBothPaths() {
        val g = Astralia()
        val other = Astralia()
        for (seed in listOf(2,3,4,5,1,0x1af142,2)) {
            g.title = true
            g.seed = seed
            val expected = Atlas.startZone(seed)
            assertTrue(Atlas.names[expected] in g.labels())
            g.update(InputState().apply { set(START) })
            assertEquals(expected,g.here.zone)
            assertEquals(g.here.pickupX,g.body.x)
            assertEquals(g.here.y+16,g.body.y)
            val start = g.here
            val labels = g.labels()
            if (expected == 0) {
                assertTrue("HEAD EAST   CLIMB AT THE END" in labels)
                assertEquals(0,g.world.boosterRoute.way(start.id))
                assertEquals(0,g.world.skillRoute.way(start.id))
            } else {
                assertTrue("Z" in labels && Gear.letter(g.world.skillRoute.item) in labels)
                assertFalse("HEAD EAST   CLIMB AT THE END" in labels)
            }
            repeat(180) { g.update(idle) }
            assertSame(start,g.here)
            assertEquals(5,g.health)
            other.begin(seed,hardMode = true)
            assertEquals(other.here.id,start.id)
            for (c in g.world.cells) {
                val d = other.world.cells[c.id]
                assertEquals(d.links,c.links)
                assertEquals(d.item,c.item)
                assertEquals(other.world.boosterRoute.way(c.id),g.world.boosterRoute.way(c.id))
                assertEquals(other.world.skillRoute.way(c.id),g.world.skillRoute.way(c.id))
            }
        }
    }

    @Test fun observatoryAndMovementHintsFollowTheActualItems() {
        val g = Astralia()
        for (seed in 1..3) {
            g.begin(seed)
            val station = g.world.cells.single { it.zone == 0 && it.chart }
            val gear = g.world.cells[station.id+Atlas.COLS].item
            val location = when (seed) {
                1 -> "SLIDE   WEST OF STAR OBSERVATORY"
                2 -> "SLIDE   FOLLOW S FROM START"
                else -> "SLIDE   ABOVE MAP IN STAR OBSERVATORY"
            }
            assertEquals(location,g.slideHint)
            g.body.reset(station.centerX,station.y+16)
            g.update(idle)
            assertEquals(if (gear == Gear.SLIDE) "SLIDE ABOVE" else "JET WINGS ABOVE",g.pickupHint)
        }
    }

    // Play both choices from a fresh spawn, without moving the runner or
    // granting gear. Seed 2 is a shaft. Seed 3 has an upper return gallery.
    @Test fun eitherBranchCanProvideTheFirstPickup() {
        val g = Astralia()
        val pad = InputState()
        for (seed in 2..3) for (booster in listOf(false,true)) {
            g.begin(seed)
            val root = g.here
            g.update(idle)
            val skill = if (seed == 2) Gear.SLIDE else Gear.JETS
            var dropping = true
            var ticks = 0
            while (ticks++ < 690 && g.gear == 0) {
                val x = g.body.x-root.centerX
                val y = g.body.y-root.y
                val jump = g.body.grounded || g.body.vy > 0
                pad.reset()
                when {
                    seed == 2 && booster -> {
                        if (y < -400) dropping = false
                        if (y < -200 && x > -21) pad.set(LEFT)
                        if (dropping) pad.set(DOWN)
                        if (dropping || jump) pad.set(A)
                    }
                    seed == 2 -> if (jump) pad.set(A)
                    !booster -> {
                        pad.set(RIGHT)
                        pad.set(Z)
                    }
                    else -> {
                        if (y < 480 && x < -16) pad.set(RIGHT)
                        if (y >= 480 && x > -675) {
                            pad.set(LEFT)
                            pad.set(Z)
                        }
                        // Keep holding A through the crest of the last jump.
                        if (g.body.vy > 0 || g.body.grounded && (y < 480 || x < -585)) pad.set(A)
                    }
                }
                g.update(pad)
            }
            assertEquals(if (booster) Gear.BOOSTER else skill,g.gear,"Seed $seed at ${g.here.id}")
            val labels = g.labels()
            assertTrue(Gear.letter(if (booster) skill else Gear.BOOSTER) in labels)
            assertFalse(Gear.letter(g.gear) in labels)
            assertEquals(0,g.deaths)
        }
    }
}
