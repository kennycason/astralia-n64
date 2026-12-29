package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderAssetId
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class SkyMemoryTest {
    private val idle = InputState()
    private fun pad(vararg keys: InputButton) = InputState().apply { for (k in keys) set(k) }

    private fun Astralia.visit(c: Chunk) {
        body.reset(c.centerX,c.y+16)
        update(idle)
        cameraX = c.centerX
        cameraY = c.y+110
        assertSame(c,here)
    }

    private fun Astralia.frame(mesh: Boolean): RenderContext {
        val r = RenderContext(512)
        r.beginFrame(320,240,mesh)
        draw(r)
        assertEquals(0,r.droppedCommandCount)
        return r
    }

    private fun RenderContext.labels() = (0 until commandCount)
        .filter { commandField(it,0) == RenderCommandType.DRAW_TEXT }.map { commandText(it) }

    @Test fun eachCourtHasItsOwnInstrumentAndAllGatehousesNameTheirDestination() {
        val g = Astralia().apply { begin(0x1af142) }
        for (z in 0 until Atlas.ZONES) {
            for (outside in listOf(g.world.entrances[z],g.world.backDoors[z])) {
                val porch = g.world.cells[outside]
                g.visit(porch)
                val name = if (g.world.cells[porch.door].vault) Doors.vaults[z] else Doors.courts[z]
                for (mesh in listOf(false,true)) assertTrue(name in g.frame(mesh).labels())
            }
            val c = g.world.cells.single { it.zone == z && it.instrument }
            g.visit(c)
            for (mesh in listOf(false,true)) {
                val r = g.frame(mesh)
                assertTrue(Instruments.prompts[z] in r.labels())
                val device = (0 until r.commandCount).single {
                    r.commandField(it,0) == RenderCommandType.DRAW_SPRITE &&
                        r.commandField(it,6) == RenderAssetId.sprite("instruments")
                }
                assertEquals(z,r.commandField(device,7))
            }
        }
    }

    @Test fun repeatableLocationsAndNoGearRequiredToClimbOrReturn() {
        val w = Atlas()
        val runner = Runner(w)
        val layouts = mutableSetOf<List<Int>>()
        for (seed in listOf(0,1,2,3,4,5,42,0x1af142,Atlas.MAX_SEED)) {
            w.generate(seed)
            val positions = w.cells.filter { it.instrument }.map { it.id }
            layouts.add(positions)
            w.generate(seed)
            assertEquals(positions,w.cells.filter { it.instrument }.map { it.id })
            for (id in positions) {
                val c = w.cells[id]
                val base = w.cells[id-Atlas.COLS]
                runner.reset(base.centerX,base.y+16)
                repeat(3) {
                    runner.step(0,false,false,true,true,false)
                    assertTrue(runner.jumped)
                    var remaining = 100
                    while (!runner.grounded && remaining-- > 0)
                        runner.step(0,false,false,false,true,false)
                    assertTrue(runner.grounded,"seed $seed room $id step $it")
                    assertEquals(base.y+16+80*(it+1),runner.y)
                }
                assertSame(c,w.cell(runner.x,runner.y))
                runner.step(0,false,true,true,true,false)
                repeat(45) { runner.step(0,false,false,false,false,false) }
                assertSame(base,w.cell(runner.x,runner.y))
            }
        }
        assertTrue(layouts.size >= 2)
    }

    @Test fun theSameStarsAlwaysTraceTheLocalGuardian() {
        val g = Astralia()
        val constellations = mutableMapOf<String,List<List<Int>>>()
        for (seed in listOf(42,0,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            for (c in g.world.cells.filter { it.instrument }) {
                g.visit(c)
                g.update(pad(UP))
                repeat(180) { g.update(idle) }
                val r = g.frame(true)
                val name = Atlas.guardians[c.zone]
                assertTrue(name in r.labels())
                val lines = (0 until r.commandCount).filter {
                    r.commandField(it,0) == RenderCommandType.DRAW_LINE && r.commandField(it,5) == MINT
                }.map { i -> (1..4).map { r.commandField(i,it) } }
                assertTrue(lines.isNotEmpty())
                assertEquals(constellations.getOrPut(name) { lines },lines)
                g.update(pad(B))
            }
        }
        assertEquals(Atlas.ZONES,constellations.values.distinct().size)
    }

    @Test fun memoriesAwakenTheirGuardianAndOnlyRestoreHealthOncePerRun() {
        for (keyboard in listOf(false,true)) {
            val g = Astralia(keyboardHints=keyboard).apply { begin(42) }
            val titles = mutableSetOf<String>()
            for (z in 0 until Atlas.ZONES) {
                val c = g.world.cells.single { it.instrument && it.zone == z }
                g.visit(c)
                g.health = 1
                val up = pad(UP)
                g.update(up)
                assertTrue(g.newSkyMemory)
                assertEquals(g.capacity,g.health)
                assertEquals(z+1,g.skySeen.countOneBits())
                val ticks = g.runTicks
                val worldTick = g.tick
                repeat(90) { g.update(up) }
                assertEquals(90,g.skyTime)
                assertEquals(ticks+90,g.runTicks)
                assertEquals(worldTick,g.tick)
                for (mesh in listOf(false,true)) {
                    val r = g.frame(mesh)
                    val title = (0 until r.commandCount).single {
                        r.commandField(it,0) == RenderCommandType.DRAW_TEXT && r.commandField(it,3) == 2
                    }
                    assertEquals(Atlas.guardians[z],r.commandText(title))
                    if (mesh) assertTrue(titles.add(r.commandText(title)))
                    assertTrue(Doors.courts[z] in r.labels())
                    for (i in 0 until r.commandCount) if (r.commandField(i,0) == RenderCommandType.DRAW_TEXT) {
                        val x = r.commandField(i,1)
                        assertTrue(x >= 10 && x+r.commandText(i).length*6*r.commandField(i,3) <= 310)
                    }
                }
                g.update(pad(A))
                assertEquals(-1,g.skyTime)
                assertFalse(g.body.jumped)
                g.health = 2
                g.update(up)
                assertFalse(g.newSkyMemory)
                assertEquals(2,g.health)
                assertEquals(0,g.skyTime)
                g.update(pad(B))
                assertEquals(-1,g.skyTime)
                assertTrue(g.shots.all { it.life == 0 })
                assertEquals(0,g.memories or g.charts or g.gear or g.keys)
                assertEquals(5,g.capacity)
            }
            assertEquals(Atlas.ZONES,titles.size)
            g.begin(42)
            assertEquals(0,g.skySeen)
        }
    }

    @Test fun aDistrictSignalMarksTheUnclaimedRoomWithoutRevealingTheStoryOrVault() {
        val g = Astralia().apply { begin(1) }
        val c = g.world.cells.single { it.instrument && it.zone == 0 }
        val base = g.world.cells[c.id-Atlas.COLS]
        fun signal(): Boolean {
            val r = RenderContext(512)
            r.beginFrame(320,240)
            g.drawPause(r,PausePage.INTERIOR)
            assertEquals(0,r.droppedCommandCount)
            val x = 78+(c.col-1)*36+8
            val y = 178-(c.row-Atlas.COURT)*20+5
            return (0 until r.commandCount).any {
                r.commandField(it,0) == RenderCommandType.FILL_RECT &&
                    r.commandField(it,1) == x && r.commandField(it,2) == y+1 &&
                    r.commandField(it,3) == 5 && r.commandField(it,5) == MINT
            }
        }
        g.visit(base)
        assertFalse(signal())
        g.visit(g.world.cells.single { it.chart && it.zone == 0 })
        assertTrue(signal())
        g.visit(c)
        assertTrue(signal())
        g.update(pad(UP))
        g.update(pad(A))
        g.visit(base)
        assertFalse(signal())
        assertTrue(g.world.cells.none { it.vault && g.mapped(it) })
        assertTrue(g.world.cells.single { it.zone == 0 && it.shard }.vault)
    }

    @Test fun crossingTheInstrumentWhileAimingOrHoldingUpNeedsAFreshPress() {
        val g = Astralia().apply { begin(3) }
        val c = g.world.cells.first { it.instrument }
        val up = InputState().apply { setLeftStick(0,900) }
        g.body.reset(c.x+40,c.y+16)
        g.update(up)
        g.body.reset(c.centerX,c.y+16)
        g.update(up)
        for (button in listOf(R,B)) {
            g.update(idle)
            g.update(pad(UP,button))
            g.update(pad(UP))
        }
        assertEquals(-1,g.skyTime)
        assertEquals(0,g.skySeen)
        g.update(idle)
        g.update(up)
        assertEquals(0,g.skyTime)
        g.update(pad(START))
        assertFalse(g.paused)
        assertEquals(-1,g.skyTime)
    }
}
