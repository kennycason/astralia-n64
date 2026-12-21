package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class ExplorationTest {
    private val idle = InputState()
    private fun pad(vararg buttons: InputButton) = InputState().apply { for (b in buttons) set(b) }
    private fun Astralia.visit(c: Chunk) {
        body.reset(c.centerX,c.y+16)
        update(idle)
        assertSame(c,here)
    }

    @Test fun chartIsRegionalAndMemoryIsOncePerRun() {
        val g = Astralia()
        g.begin(42)
        val cells = g.world.cells
        assertEquals(1,cells.count { g.mapped(it) })
        val sign = cells.first { it.zone == 0 && it.chart }
        g.visit(sign)
        assertEquals(1,g.charts)
        for (c in cells) assertEquals(c.zone == 0 && !c.vault,g.mapped(c))
        assertTrue(cells.count { it.seen } == 2)
        val memory = cells.first { it.zone == 0 && it.shard }
        g.visit(memory)
        assertEquals(1,g.memories)
        assertEquals(6,g.capacity)
        assertEquals(g.capacity,g.health)
        g.visit(memory)
        assertEquals(6,g.capacity)
        for (c in cells) assertEquals(c.zone == 0,g.mapped(c))
        g.begin(42)
        assertTrue(sign.chart && memory.shard)
        assertEquals(0,g.charts or g.memories)
        assertEquals(5,g.capacity)
        assertEquals(1,cells.count { g.mapped(it) })
    }

    @Test fun sealedDoorAimingHeldStickAndPause() {
        val g = Astralia()
        g.begin(0x1af142)
        val outside = g.world.cells[g.world.entrances[0]]
        val inside = g.world.cells[outside.door]
        val up = pad(InputButton.UP)
        val stick = InputState().apply { setLeftStick(0,900) }
        g.visit(outside)
        g.update(up)
        assertEquals(0,g.crossing)
        assertTrue(g.notice.contains("SEALED"))
        val booster = g.world.cells[g.world.start]
        g.body.reset(booster.itemX,booster.y+96)
        g.update(idle)
        g.visit(outside)
        g.update(pad(InputButton.UP,InputButton.B))
        assertTrue(g.shots.any { it.life > 0 })
        assertEquals(0,g.crossing)
        g.update(idle)
        g.health = 3
        g.update(stick)
        assertEquals(Doors.DURATION,g.crossing)
        g.update(pad(InputButton.START,InputButton.Z))
        repeat(30) { g.update(idle) }
        assertEquals(Doors.DURATION,g.crossing)
        g.update(pad(InputButton.START))
        repeat(50) { g.update(stick) }
        assertSame(inside,g.here)
        assertEquals(0,g.crossing)
        assertEquals(3,g.health)
        assertTrue(g.shots.all { it.life == 0 })
        assertTrue(g.nearDoor)
        g.update(idle)
        repeat(50) { g.update(up) }
        assertSame(outside,g.here)
        assertEquals(3,g.health)
        val vault = g.world.cells[g.world.backDoors[0]]
        g.visit(vault)
        g.update(up)
        assertEquals(0,g.crossing)
        assertTrue(g.notice.contains("ECHO"))
    }

    @Test fun allDoorPairsWorkBothWaysWithGearAndNoNewCheckpoints() {
        val g = Astralia()
        g.begin(8871)
        g.owned = 31
        g.world.unlock(g.owned)
        for (item in listOf(Gear.BOOSTER,Gear.ECHO)) {
            val c = g.world.cells.first { it.item == item }
            g.body.reset(c.itemX,c.itemY-14)
            g.update(idle)
        }
        val up = pad(InputButton.UP)
        for (c in g.world.cells) if (c.door >= 0) {
            g.visit(c)
            assertTrue(g.nearDoor)
            g.update(up)
            repeat(Doors.DURATION) { g.update(idle) }
            assertEquals(c.door,g.here.id)
            assertTrue(g.nearDoor)
            assertEquals(g.here.centerX,g.cameraX)
            assertTrue(g.body.grounded)
        }
    }

    @Test fun noHiddenMapLeaksAndNoDroppedCommands() {
        val r = RenderContext(512)
        val g = Astralia()
        for (seed in intArrayOf(1,0x1af142,0xabcdef)) {
            g.begin(seed)
            g.map = true
            r.beginFrame(320,240)
            g.draw(r)
            assertTrue(r.commandCount < 45)
            g.map = false
            g.world.unlock(31)
            for (c in g.world.cells) if (c.zone >= 0) {
                c.seen = true
                g.cameraX = c.centerX
                g.cameraY = c.y+120
                if (c.door >= 0 || c.shard || c.chart) g.visit(c)
                r.beginFrame(320,240)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
            g.map = true
            for (interior in listOf(false,true)) for (confirming in listOf(false,true)) {
                g.interiorMap = interior
                g.confirming = confirming
                r.beginFrame(320,240)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
        }
    }
}
