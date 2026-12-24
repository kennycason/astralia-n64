package game.astralia

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.test.*

class ArenaDoorsTest {
    private val frame = RenderContext(512)
    private val idle = InputState()

    private fun checkScene(game: Astralia) {
        for (world in listOf(true,false)) {
            frame.beginFrame(320,240,world)
            game.draw(frame)
            assertTrue(game.window.shows(game.here))
            assertEquals(0,frame.droppedCommandCount)
            var sky = false
            var ground = false
            for (i in 0 until frame.commandCount) {
                when (frame.commandField(i,0)) {
                    RenderCommandType.DRAW_WORLD_3D -> {
                        assertEquals(WorldArt.SKY+game.here.zone,frame.commandField(i,6))
                        assertTrue(abs(frame.commandField(i,1)) <= 51)
                        assertEquals(0,frame.commandField(i,2))
                        sky = true
                    }
                    RenderCommandType.DRAW_MESH_3D -> {
                        assertTrue(sky)
                        assertTrue(abs(frame.commandField(i,1)) < 800)
                        assertTrue(abs(frame.commandField(i,2)) < 480)
                        val mesh = frame.commandField(i,5)
                        if (mesh == WorldArt.FLOOR || mesh == WorldArt.BRIDGE) ground = true
                    }
                    RenderCommandType.DRAW_TEXT -> assertFalse(frame.commandText(i).contains("GUARDIAN"))
                }
            }
            assertEquals(world,sky)
            if (world && game.here.lair >= 0) assertTrue(ground)
        }
    }

    @Test fun bothApproachesStayInViewAndOnlyTheSealLocksTheRoom() {
        val g = Astralia()
        val up = InputState().apply { set(UP) }
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) for (z in 0..5) for (d in listOf(1,-1)) {
            g.begin(seed)
            g.owned = 31
            g.world.unlock(31)
            val west = g.world.cells[g.world.lairs[z]]
            val east = g.world.cells[west.id+1]
            val entry = if (d == 1) west else east
            val outside = g.world.cells[entry.id-d]
            val start = if (d == 1) west.x-24 else east.x+344
            g.body.reset(start,west.y+16+outside.rampRise(start))
            g.cameraX = start
            g.cameraY = west.y+102
            g.grace = 999
            g.timer = 0
            val into = if (d == 1) RIGHT else LEFT
            val walk = InputState().apply { set(into); set(UP) }
            g.update(idle)
            assertSame(outside,g.here)
            checkScene(g)
            repeat(90) {
                g.update(walk)
                assertEquals(0,g.crossing)
                assertFalse(g.inBattle)
                if (it%10 == 0) checkScene(g)
            }
            assertSame(entry,g.here,"seed $seed zone $z direction $d")
            assertTrue(g.nearAltar,"seed $seed zone $z side $d at ${g.body.x-entry.x},${g.body.y-entry.y}")
            g.update(idle)
            val x = g.body.x
            g.update(up)
            assertTrue(g.inBattle)
            assertEquals(x,g.body.x)
            assertEquals(Way.E,west.exits)
            assertEquals(Way.W,east.exits)
            assertTrue(west.gates and Way.W != 0 && east.gates and Way.E != 0)
            val run = InputState().apply { set(into); set(Z) }
            repeat(167) {
                g.update(run)
                if (it%10 == 0) checkScene(g)
            }
            assertTrue(g.inBattle)
            assertEquals(if (d == 1) east.x+297 else west.x+23,g.body.x)
            g.strike(g.fight.health)
            assertFalse(g.inBattle)
            assertEquals(0,west.gates or east.gates)
            assertTrue(west.exits and Way.W != 0 && east.exits and Way.E != 0)
            if (!g.complete) {
                repeat(20) { g.update(run) }
                assertSame(g.world.cells[if (d == 1) east.id+1 else west.id-1],g.here)
                checkScene(g)
            }
        }
    }
}
