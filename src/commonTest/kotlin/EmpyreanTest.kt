package game.astralia

import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

internal fun Astralia.openDeep() {
    for (z in world.lairs.indices) {
        if (z != 3) world.cells[world.lairs[z]].boss = false
        awaken(z)
    }
    restoreGates()
}

internal fun Astralia.visitWitness() {
    val hall = world.cells[Empyrean.HALL]
    body.reset(hall.x+92,hall.y+16)
    cameraX = hall.centerX
    cameraY = hall.y+104
    update(InputState())
    awaitArrival()
    assertTrue(inBattle && target.cosmic)
}

class EmpyreanTest {
    private fun pad(vararg keys: InputButton) = InputState().apply { for (key in keys) set(key) }
    private val idle = pad()
    private fun Astralia.visit(c: Chunk, x: Int = c.centerX) {
        body.reset(x,c.y+16)
        cameraX = c.centerX
        cameraY = c.y+105
        update(idle)
        assertSame(c,here)
    }

    private fun sky(seed: Int = 1) = Astralia().apply {
        begin(seed)
        assertFalse(world.ascended)
        openDeep()
        assertFalse(world.ascended)
        val iris = world.cells[world.lairs[3]]
        visit(iris)
        awaitArrival()
        for (i in 0..2) strike(99,i)
        strike(fight.health,Hydra.CORE)
        assertTrue(world.ascended)
        repeat(Finale.IRIS) { update(idle) }
    }

    @Test fun haloIsTwoWayAndStartingAgainRemovesTheWholeSky() {
        for (seed in listOf(0,1,2,0x1af142,Atlas.MAX_SEED)) {
            val g = sky(seed)
            val w = g.world
            val iris = w.cells[w.lairs[3]]
            val entry = w.cells[Empyrean.ENTRY]
            assertEquals(Empyrean.ROOMS,w.cells.count { it.cosmic })
            g.body.gear = Gear.JETS
            for (dest in listOf(entry,iris,entry)) {
                assertTrue(g.nearDoor)
                g.update(pad(UP))
                repeat(Doors.DURATION+1) { g.update(idle) }
                assertSame(dest,g.here)
                assertEquals(Gear.JETS,g.gear)
                assertEquals(Doors.ALL,g.keys)
                assertFalse(g.inBattle || g.complete)
            }
            g.update(pad(START))
            assertEquals(PausePage.INTERIOR,g.pausePage)
            val r = RenderContext(512)
            for (page in PausePage.entries) {
                g.pausePage = page
                r.beginFrame(320,240,true)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                val labels = (0 until r.commandCount).map { r.commandText(it) }
                if (page == PausePage.INTERIOR) assertTrue("THE WITNESS" in labels)
                if (page == PausePage.SURFACE) assertTrue("EMPYREAN ABOVE IRIS" in labels)
            }
            g.begin(seed)
            assertFalse(w.ascended || w.cells.any { it.cosmic || it.portal })
            assertEquals(-1,g.releaseTicks)
            assertEquals(0,g.irisFall)
        }
    }

    @Test fun bothWellsCanBeClimbedAndDescendedWithoutGear() {
        for (seed in 0..7) {
            val g = sky(seed)
            for (room in listOf(3,7)) {
                val c = g.world.cells[Empyrean.cell(room)]
                g.visit(c)
                val up = pad(A)
                repeat(3) {
                    repeat(86) { g.update(up) }
                    g.update(idle)
                    assertEquals(c.y+96+80*it,g.body.y,"seed $seed well $room jump $it")
                }
                assertEquals(room+1,g.here.room)
                val down = pad(DOWN,A)
                repeat(95) { g.update(down) }
                assertEquals(c.y+16,g.body.y)
                assertSame(c,g.here)
            }
        }
    }

    @Test fun stillPointRestoresHealthAndTheWitnessWaitsForRelease() {
        val g = sky()
        g.health = 1
        g.visit(g.world.cells[Empyrean.REST])
        assertEquals(g.capacity,g.health)
        g.visitWitness()
        g.grace = 0
        g.health = 1
        g.hostileHit(g.body.x,g.body.y+4)
        repeat(DEATH_DURATION) { g.update(idle) }
        assertEquals(Empyrean.REST,g.here.id)
        assertTrue(g.world.cells[Empyrean.HALL].boss)
        g.visitWitness()
        g.strike(g.fight.health)
        val held = pad(B)
        repeat(200) { g.update(held) }
        assertFalse(g.complete)
        assertEquals(0,g.releaseTicks)
        repeat(90) { g.update(idle) }
        repeat(50) { g.update(held) }
        assertEquals(90,g.releaseTicks)
        repeat(90) { g.update(idle) }
        assertTrue(g.complete)
    }

    @Test fun theClimbAndBothPhasesFitTheCartridgeBuffers() {
        val r = RenderContext(512)
        val audio = AudioContext(16)
        for (seed in listOf(0,1,0x1af142)) {
            val g = sky(seed)
            g.owned = 31
            g.selected = Relic.ORBIT
            g.body.gear = (1 shl Gear.COUNT)-1
            g.capacity = 21
            g.health = 21
            fun checkFrame() {
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount,"room ${g.here.room} tick ${g.tick} mesh $mesh")
                }
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
            }
            for (i in 0..10) {
                val c = g.world.cells[Empyrean.cell(i)]
                g.visit(c,c.x+28)
                for (pan in -152..152 step 19) {
                    g.cameraX = c.centerX+pan
                    checkFrame()
                }
            }
            val hall = g.world.cells[Empyrean.HALL]
            g.visit(hall,hall.x+80)
            val shoot = pad(R,B,UP)
            repeat(1560) {
                g.fight.health = if (it < 800) 360 else 170
                if (it == 800) g.fight.changePhase(Empyrean.ZONE)
                g.update(shoot)
                checkFrame()
            }
            assertTrue(g.inBattle)
            g.visit(g.world.cells[Empyrean.HALL+1])
            checkFrame()
        }
    }

    @Test fun theClimbAndDuelPlayDifferentScoresAcrossTheLoop() {
        val g = sky()
        val audio = AudioContext(16)
        fun notes(): List<Int> {
            val sample = mutableListOf<Int>()
            repeat(1700) {
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
                for (i in 0 until audio.commandCount) sample.add(audio.commandField(i,1))
            }
            assertTrue(sample.distinct().size > 10)
            return sample
        }
        g.visit(g.world.cells[Empyrean.ENTRY])
        val climb = notes()
        g.visitWitness()
        assertNotEquals(climb,notes())
    }
}
