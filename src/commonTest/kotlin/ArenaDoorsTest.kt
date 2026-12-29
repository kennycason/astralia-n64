package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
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
                        if (game.here.lair >= 0 && (!game.inBattle || game.arrivalTicks > REVEAL)) {
                            // A nearby young hydra uses the same mesh at half scale.
                            if (mesh != WorldArt.HYDRA || frame.commandField(i,6) >= 900)
                                assertNotEquals(WorldArt.GUARDIAN+game.here.zone,mesh)
                        }
                        if (mesh == WorldArt.FLOOR || mesh == WorldArt.BRIDGE) ground = true
                    }
                    RenderCommandType.DRAW_TEXT -> assertFalse(frame.commandText(i).contains("GUARDIAN"))
                }
            }
            assertEquals(world,sky)
            // A descent from the upper shaft can put the floor below the viewport.
            if (world && game.here.lair >= 0 && game.cameraY-game.here.y <= 136) assertTrue(ground)
        }
    }

    @Test fun eachEntranceHasOneVoiceAndAPauseSafeRevealBeforeCombat() {
        val audio = AudioContext()
        val pause = InputState().apply { set(START) }
        val shoot = InputState().apply { set(B) }
        val voices = (0..5).map { AudioAssetId.sound("growl$it") }
        for (z in 0..5) {
            val g = Astralia().apply { begin(1) }
            g.awaken(z)
            val c = g.world.cells[g.world.lairs[z]]
            g.body.reset(c.x+80,c.y+16)
            g.cameraX = c.centerX
            g.cameraY = c.y+102
            val heard = mutableListOf<Int>()
            var gate = 0
            repeat(ARRIVAL+4) { t ->
                g.update(shoot)
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
                for (i in 0 until audio.commandCount) {
                    if (audio.commandField(i,0) != AudioCommandType.PLAY_SOUND) continue
                    val id = audio.commandField(i,1)
                    if (id in voices) heard.add(id)
                    if (id == AudioAssetId.sound("passage")) gate++
                }
                if (t == 6) {
                    val left = g.arrivalTicks
                    g.update(pause)
                    repeat(30) { g.update(idle) }
                    g.update(pause)
                    assertEquals(left,g.arrivalTicks)
                }
                checkScene(g)
                if (g.arrivalTicks > 0) {
                    g.strike(99)
                    assertEquals(g.fight.maximum,g.fight.health)
                    assertTrue(g.fight.petals.all { it.life == 0 })
                    assertTrue(g.shots.all { it.life == 0 })
                }
            }
            assertEquals(1,gate)
            assertEquals(listOf(voices[z]),heard)
            assertTrue(g.fight.time > 1 && g.shots.any { it.life > 0 })
        }
    }

    @Test fun shaftsWaitForBootsAndHelmetToClearTheShutter() {
        for (above in listOf(true,false)) {
            val g = Astralia().apply { begin(1) }
            g.awaken(1)
            val c = g.world.cells[g.world.lairs[1]+if (above) 0 else 1]
            val outside = g.world.cells[c.id+if (above) Atlas.COLS else -Atlas.COLS]
            val gate = if (above) Way.N else Way.S
            // Build an ordinary approach even if the seed placed a
            // crumbling bridge in the cell we borrow for this fixture.
            outside.kind = Place.HALL
            outside.zone = c.zone
            outside.links = if (above) Way.S else Way.N
            c.links = c.links or gate
            g.owned = 31
            g.world.unlock(Doors.ALL)
            g.body.reset(c.centerX,c.y+if (above) 256 else -64)
            g.cameraX = c.centerX
            g.cameraY = g.body.y+60
            val jump = InputState().apply { set(A); set(DOWN,above) }
            if (above) g.update(idle)
            var straddled = false
            var frames = 0
            while (!g.inBattle && frames++ < 60) {
                val before = g.body.y
                g.update(jump)
                assertTrue(abs(g.body.y-before) <= 10)
                val feet = g.body.y-c.y
                if (g.here == c && feet !in 16..224-Runner.HEIGHT) straddled = true
                assertEquals(feet in 16..224-Runner.HEIGHT,g.inBattle)
                if (g.here == c) checkScene(g)
            }
            assertTrue(straddled && g.inBattle)
            assertEquals(gate,c.gates and gate)
            g.awaitArrival()
            g.strike(g.fight.health)
            assertEquals(gate,c.exits and gate)
        }
    }

    @Test fun bothApproachesLockOnceThePlayerClearsTheSkull() {
        val g = Astralia()
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) for (z in 0..5) for (d in listOf(1,-1)) {
            g.begin(seed)
            g.owned = 31
            g.world.unlock(Doors.ALL)
            g.awaken(z)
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
            var steps = 0
            while (!g.inBattle && steps++ < 90) {
                val x = g.body.x
                g.update(walk)
                assertEquals(0,g.crossing)
                assertTrue(abs(g.body.x-x) <= 2)
                val depth = if (d == 1) g.body.x-west.x else east.x+320-g.body.x
                assertEquals(depth >= 56,g.inBattle)
                if (steps%10 == 0) checkScene(g)
            }
            assertSame(entry,g.here,"seed $seed zone $z direction $d")
            assertTrue(g.inBattle)
            assertEquals(ARRIVAL-1,g.arrivalTicks)
            repeat(g.arrivalTicks) {
                if (it%4 == 0) checkScene(g)
                g.update(idle)
                assertEquals(1,g.fight.time)
            }
            assertEquals(Way.E,west.exits)
            assertEquals(Way.W,east.exits)
            assertTrue(west.gates and Way.W != 0 && east.gates and Way.E != 0)
            val run = InputState().apply { set(into); set(Z) }
            repeat(180) {
                g.update(run)
                if (it%10 == 0) checkScene(g)
            }
            assertTrue(g.inBattle)
            assertEquals(if (d == 1) east.x+297 else west.x+23,g.body.x)
            g.strike(g.fight.health)
            assertFalse(g.inBattle)
            assertEquals(0,west.gates or east.gates)
            assertTrue(west.exits and Way.W != 0 && east.exits and Way.E != 0)
            repeat(g.irisFall) { g.update(idle) }
            if (!g.complete) {
                repeat(20) { g.update(run) }
                assertSame(g.world.cells[if (d == 1) east.id+1 else west.id-1],g.here)
                checkScene(g)
            }
        }
    }
}
