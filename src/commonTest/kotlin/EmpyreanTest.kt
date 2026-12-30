package game.astralia

import com.kengine.audio.AudioAssetId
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

internal fun Astralia.chooseHome() {
    val c = world.cells[Empyrean.HOME]
    body.reset(c.centerX,c.y+16)
    update(InputState())
    assertTrue(nearHome)
    assertFalse(complete)
    update(InputState().apply { set(UP) })
    assertTrue(complete)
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

    @Test fun highBridgeIsTwoWayAndStartingAgainRemovesTheWholeSky() {
        for (seed in listOf(0,1,2,0x1af142,Atlas.MAX_SEED)) {
            val g = sky(seed)
            val w = g.world
            val iris = w.cells[w.lairs[3]+1]
            val entry = w.cells[Empyrean.ENTRY]
            assertEquals(Empyrean.ROOMS,w.cells.count { it.cosmic })
            g.body.gear = Gear.JETS
            g.visit(iris,iris.centerX-54)
            val jump = pad(A)
            repeat(87) { g.update(jump) }
            assertEquals(iris.y+96,g.body.y)
            for (dest in listOf(entry,iris,entry)) {
                assertFalse(g.nearDoor)
                val right = dest === entry
                val walk = pad(if (right) RIGHT else LEFT)
                repeat(72) {
                    val dx = g.body.x-g.here.centerX
                    val cx = g.cameraX-g.here.centerX
                    g.update(walk)
                    assertEquals(0,g.crossing)
                    assertTrue(kotlin.math.abs(dx-(g.body.x-g.here.centerX)) <= 2)
                    assertTrue(kotlin.math.abs(cx-(g.cameraX-g.here.centerX)) <= 6)
                    assertEquals(g.here.y+96,g.body.y)
                }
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
            assertFalse(w.ascended || w.cells.any { it.cosmic || w.skyThreshold(it) })
            assertEquals(-1,g.releaseTicks)
            assertEquals(0,g.irisFall)
        }
    }

    @Test fun theLowerFloorStillPassesUnderTheBridgeAndReversingInsideTheArchKeepsTheSky() {
        val g = sky()
        val bridge = g.world.cells[g.world.lairs[3]+1]
        g.visit(bridge,bridge.centerX-100)
        val right = pad(RIGHT)
        val left = pad(LEFT)
        repeat(98) { g.update(right) }
        assertSame(bridge,g.here)
        assertTrue(g.body.x > bridge.centerX+50)
        g.body.reset(bridge.centerX-24,bridge.y+96)
        repeat(8) {
            repeat(22) { g.update(right) }
            repeat(22) { g.update(left) }
            assertSame(bridge,g.here)
        }
        repeat(54) { g.update(right) }
        assertEquals(Empyrean.ENTRY,g.here.id)
        assertEquals(Runner.WALK,g.body.vx)
    }

    @Test fun allFourWellsCanBeClimbedAndDescendedWithoutGear() {
        for (seed in 0..7) {
            val g = sky(seed)
            for (room in listOf(5,9,16,19)) {
                val c = g.world.cells[Empyrean.cell(room)]
                g.visit(c)
                val up = pad(A)
                repeat(3) {
                    repeat(86) { g.update(up) }
                    g.update(idle)
                    assertEquals(c.y+96+80*it,g.body.y,"seed $seed well $room jump $it")
                }
                assertEquals(c.id+Atlas.COLS,g.here.id)
                val down = pad(DOWN,A)
                repeat(95) { g.update(down) }
                assertEquals(c.y+16,g.body.y)
                assertSame(c,g.here)
            }
        }
    }

    @Test fun witnessKeepsTheHardModeBonusOnTheReducedBaseLife() {
        val g = sky()
        g.visitWitness()
        assertEquals(324,g.fight.maximum)
        val fight = Patterns().apply { hard = true }
        fight.enter(g.target,g.body,31)
        assertEquals(388,fight.maximum)
    }

    @Test fun stillPointRestoresHealthAndTheWalkHomeWaitsForThePlayer() {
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
        repeat(Empyrean.RELEASE) {
            assertEquals(it,g.releaseTicks)
            g.update(held)
        }
        assertEquals(-1,g.releaseTicks)
        assertFalse(g.complete)
        assertTrue(g.homeward)
        val walk = pad(RIGHT)
        repeat(720) { g.update(if (g.nearHome) idle else walk) }
        assertTrue(g.nearHome)
        assertFalse(g.complete)
        g.update(pad(UP))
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
            for (i in 0 until Empyrean.ROOMS) {
                val c = g.world.cells[Empyrean.cell(i)]
                if (c.lair >= 0) continue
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
                g.fight.health = if (it < 800) g.fight.maximum else g.fight.maximum/2-10
                if (it == 800) g.fight.changePhase(Empyrean.ZONE)
                g.update(shoot)
                checkFrame()
            }
            assertTrue(g.inBattle)
            g.visit(g.world.cells[Empyrean.HALL+1])
            checkFrame()
            g.strike(g.fight.health)
            repeat(Empyrean.RELEASE) {
                checkFrame()
                g.update(shoot)
            }
            assertTrue(g.homeward && !g.complete)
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
            if (g.homeward) {
                // The last four bars deliberately leave out the drum kit.
                for (pitch in listOf(1,3,5,6,8)) assertTrue(AudioAssetId.sound("key$pitch") in sample)
                for (i in 0..2) assertFalse(AudioAssetId.sound("drum$i") in sample)
            } else assertTrue(sample.distinct().size > 10)
            return sample
        }
        val scores = mutableSetOf<List<Int>>()
        for (id in listOf(Empyrean.ENTRY,Empyrean.cell(10),Empyrean.REST)) {
            g.visit(g.world.cells[id])
            assertTrue(scores.add(notes()))
        }
        g.visitWitness()
        assertTrue(scores.add(notes()))
        g.strike(g.fight.health)
        repeat(Empyrean.RELEASE) { g.update(idle) }
        assertTrue(scores.add(notes()))
    }
}
