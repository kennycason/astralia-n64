package game.astra

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.*

class SceneryTest {
    private val r = RenderContext(512)

    // Project the anchor independently, using the camera and mesh commands
    // delivered to the GL host. At 320x240 the focal length is 120*500/200.
    private fun screen(i: Int, axis: Int, camera: Int = 0): Int {
        val distance = r.commandField(camera,3)-r.commandField(i,3)
        val offset = r.commandField(i,axis)-r.commandField(camera,axis)
        return (offset*300.0/distance).roundToInt()
    }

    @Test fun plantsStayOnTheProfileWhilePanningAndClimbing() {
        val g = Astra().apply { begin(0x1af142) }
        var single = 0
        var groves = 0
        var open = 0
        for (keys in listOf(0,Doors.ALL)) {
            g.world.unlock(keys)
            for (c in g.world.cells) {
                if (c.zone < 0) continue
                for (shift in -120..120 step 60) {
                    g.cameraX = c.centerX+shift
                    g.cameraY = c.y+120-shift/2
                    r.beginFrame(320,240)
                    g.window.beginScene(r,g.cameraX,g.cameraY,c.zone)
                    g.surroundings(r,c)
                    for (i in 1 until r.commandCount) {
                        if (r.commandField(i,0) != RenderCommandType.DRAW_MESH_3D) continue
                        val mesh = r.commandField(i,5)
                        val sprout = mesh == WorldArt.SPROUT+c.zone
                        if (!sprout && mesh != WorldArt.FRONDS && mesh != Art.LOTUS &&
                            mesh !in WorldArt.GROWTH+1 until WorldArt.GROWTH+Atlas.ZONES) continue
                        assertEquals(0,c.links and Way.S)
                        if (sprout) single++ else {
                            groves++
                            assertFalse(c.ramp)
                        }
                        val x = g.cameraX+screen(i,1)
                        val y = g.cameraY+screen(i,2)
                        assertTrue(x in c.x until c.x+320)
                        assertEquals(c.y+16+c.rampRise(x),y,"cell ${c.id}, mesh $mesh, shift $shift")
                    }
                }
                if (c.links and Way.S != 0) open++
            }
        }
        assertTrue(single > 100 && groves > 100 && open > 100)
    }

    @Test fun horizonsMoveMoreSlowlyAndKeepCoveringTheCameraAcrossRepeats() {
        val g = Astra().apply { begin(0x1af142); world.unlock(Doors.ALL) }
        for (landscape in listOf(WorldArt.COAST,WorldArt.CITY)) {
            val c = g.world.cells.first {
                if (landscape == WorldArt.COAST) it.zone == 1 && !it.interior && it.lair < 0
                else it.room == 0 && it.kind == Place.CITY
            }
            g.body.reset(c.centerX,c.y+16)
            g.update(InputState())
            assertSame(c,g.here)
            var previous = Int.MIN_VALUE
            for (cx in 160..Atlas.WIDTH-160 step 30) {
                g.cameraX = cx
                g.cameraY = c.y+110
                r.beginFrame(320,240)
                g.window.beginScene(r,cx,g.cameraY,c.zone)
                assertTrue(r.commandField(0,1) >= previous)
                previous = r.commandField(0,1)
                g.panorama(r)
                var right = -160
                for (i in 1 until r.commandCount) {
                    assertEquals(landscape,r.commandField(i,5))
                    val x = screen(i,1)
                    assertEquals(0,(x+cx/3)%480)
                    assertTrue(x-240 <= right)
                    right = x+240
                }
                assertTrue(right >= 160)
            }
        }
    }

    @Test fun courtAndVaultWindowsFrameTheSkyOnlyIndoors() {
        val g = Astra().apply { begin(1) }
        for (z in 0 until Atlas.ZONES) {
            val front = g.world.cells[g.world.entrances[z]]
            val back = g.world.cells[g.world.backDoors[z]]
            for (c in listOf(front,g.world.cells[front.door],g.world.cells[back.door],back)) {
                g.body.reset(c.centerX,c.y+16)
                g.update(InputState())
                assertSame(c,g.backdrop)
                // This diagnostic relocation bypasses the normal door camera cut.
                g.cameraX = c.centerX
                g.cameraY = c.y+120
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                    if (!mesh) continue
                    val camera = (0 until r.commandCount).single {
                        r.commandField(it,0) == RenderCommandType.DRAW_WORLD_3D
                    }
                    assertEquals(WorldArt.SKY+z,r.commandField(camera,6))
                    val doorway = if (c.interior) WorldArt.PORTAL else WorldArt.GATEHOUSE
                    assertTrue((1 until r.commandCount).any {
                        r.commandField(it,0) == RenderCommandType.DRAW_MESH_3D &&
                            r.commandField(it,5) == doorway
                    })
                    val gallery = (1 until r.commandCount).filter {
                        r.commandField(it,0) == RenderCommandType.DRAW_MESH_3D &&
                            r.commandField(it,5) == WorldArt.GALLERY
                    }
                    assertEquals(if (c.interior) 1 else 0,gallery.size)
                    if (c.interior) assertTrue(abs(screen(gallery.single(),1,camera)) <= 60)
                }
            }
        }
    }

    @Test fun caveRunsJoinAtFullSpeedAndKeepTheSkyAtTheirMouths() {
        val g = Astra()
        val a = g.world
        fun longCave(c: Chunk) = c.contour == Contour.CAVE_WEST && a.cells[c.id+1].contour == Contour.CAVE_MIDDLE
        for (seed in 1..32) {
            g.begin(seed)
            if (a.cells.any(::longCave)) break
        }
        a.unlock(Doors.ALL)
        val west = a.cells.first(::longCave)
        val east = a.cells.drop(west.id).first { it.contour == Contour.CAVE_EAST }
        val b = g.body
        b.gear = Gear.BOOSTER
        b.reset(west.x+16,west.y+16)
        g.cameraX = west.x+16
        g.cameraY = west.y+102
        val run = InputState().apply {
            set(InputButton.RIGHT)
            set(InputButton.Z)
        }
        var frames = 0
        var peak = 0
        while (b.x < east.x+300) {
            val oldY = g.cameraY
            g.update(run)
            assertTrue(++frames < 500 && b.grounded && g.here.rollingCave)
            assertTrue(abs(g.cameraY-oldY) <= 6)
            val id = when (g.here) {
                west -> WorldArt.GROTTO_WEST
                east -> WorldArt.GROTTO_EAST
                else -> WorldArt.GROTTO_INNER
            }
            for (world in listOf(true,false)) {
                r.beginFrame(320,240,world)
                g.draw(r)
                peak = maxOf(peak,r.commandCount)
                assertEquals(0,r.droppedCommandCount)
                if (world) assertTrue((0 until r.commandCount).any {
                    r.commandField(it,0) == RenderCommandType.DRAW_MESH_3D && r.commandField(it,5) == id
                })
            }
        }
        assertTrue(b.boosted)
        println("Cave traversal peak $peak/512 commands")
    }
}
