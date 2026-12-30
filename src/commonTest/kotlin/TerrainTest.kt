package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class TerrainTest {
    private fun Chunk.floorAt(x: Int) = y+16+rampRise(x)

    @Test fun walkSprintAndBoostTrackEveryContourInBothDirections() {
        val a = Atlas()
        val b = Runner(a)
        val seen = mutableSetOf<Contour>()
        for (seed in listOf(0,1,0x1af142,Atlas.MAX_SEED)) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            for (c in a.cells) {
                if (!c.ramp || c.rampRise(c.x) > 0 && c.links and Way.W != 0) continue
                var east = c
                seen.add(c.contour)
                while (east.links and Way.E != 0 && east.rampRise(east.x+320) > 0) {
                    east = a.cells[east.id+1]
                    seen.add(east.contour)
                }
                for (dir in listOf(1,-1)) for (speed in listOf(2,4,6)) {
                    val start = if (dir == 1) c.x+23 else east.x+297
                    val finish = if (dir == 1) east.x+297 else c.x+23
                    b.gear = if (speed == 6) Gear.BOOSTER else 0
                    b.reset(start,(if (dir == 1) c else east).floorAt(start))
                    var frames = 0
                    var fastest = 0
                    while ((finish-b.x)*dir > 0) {
                        b.step(dir,speed > 2,false,false,false,false)
                        val cell = a.cell(b.x,c.y)
                        check(++frames < 200*(east.col-c.col+1) && b.grounded && !b.landed && b.y == cell.floorAt(b.x)) {
                            "seed $seed, cell ${cell.id} ${cell.contour}, speed ${speed*dir}, x ${b.x}, y ${b.y}"
                        }
                        fastest = maxOf(fastest,b.vx*dir)
                    }
                    assertEquals(speed*Runner.ONE,fastest)
                }
            }
        }
        val expected = with(Contour) {
            setOf(CREST,WIDE_CREST,FOOTHILLS,SADDLE,TERRACES,MESA,PEAK,SCARP,WEST_BANK,EAST_BANK,
                CAVE_WEST,CAVE_MIDDLE,CAVE_EAST,RIDGE_WEST,RIDGE_EAST)
        }
        val banks = (1..2).flatMap { z -> (0..5).map { v ->
            Chunk(0).apply { zone = z; kind = Place.CROSSING; variant = v }.pitContour()
        } }.toSet()
        assertEquals(6,banks.size)
        assertEquals(expected+banks,seen)
    }

    @Test fun burstCrossesTheCrownWithoutLosingSpeedOrContact() {
        val a = Atlas().apply { generate(0x1af142); unlock(Doors.ALL) }
        val west = a.cells.first { it.contour == Contour.RIDGE_WEST }
        val east = a.cells[west.id+1]
        val b = Runner(a).apply { gear = Gear.BOOSTER }
        for (dir in listOf(1,-1)) {
            val pad = InputState().apply { set(if (dir > 0) InputButton.RIGHT else InputButton.LEFT) }
            val aim = Aim().apply { pointBurst(pad,true) }
            b.reset(if (dir > 0) west.x+20 else east.x+300,west.y+16)
            repeat(68) { b.step(dir,true,false,false,false,false) }
            assertTrue(b.boosted)
            b.step(0,false,true,false,false,false)
            val start = b.x
            assertTrue((east.x-start)*dir > 0)
            repeat(26) {
                b.step(dir,false,false,false,false,false,launch=if (it == 0) aim else null)
                val c = if (b.x < east.x) west else east
                assertEquals(start+dir*10*(it+1),b.x)
                assertTrue(b.grounded)
                assertEquals(c.floorAt(b.x),b.y)
            }
            assertTrue((b.x-east.x)*dir > 0)
        }
    }

    @Test fun lowDashJumpAndBeamMeetTheSameSteepFace() {
        val g = Astralia().apply { begin(0x1af142); world.unlock(Doors.ALL) }
        val c = g.world.cells.first { it.contour == Contour.SCARP && it.basin == 0 }
        val b = g.body
        b.gear = Gear.SLIDE
        b.reset(c.x+16,c.y+16)
        repeat(20) {
            b.step(0,false,true,it == 0,true,false)
            assertTrue(b.grounded && b.crouched)
            assertEquals(c.floorAt(b.x),b.y)
        }
        assertEquals(c.y+88,b.y)
        b.step(0,false,false,true,true,false)
        assertTrue(b.jumped && !b.grounded)
        repeat(100) { b.step(0,false,false,false,true,false) }
        assertTrue(b.grounded)
        assertEquals(c.floorAt(b.x),b.y)

        val bolt = Bolt()
        val y = c.y+52
        bolt.fire(c.x+20,y,256,0,0)
        repeat(10) {
            bolt.advance(g)
            assertEquals(y >= c.floorAt(bolt.x),bolt.life > 0)
        }
        assertEquals(0,bolt.life)
    }

    @Test fun dropsReturnToTheOverlookSlopeAndTheSideDecksAreReachable() {
        val a = Atlas().apply { generate(0x1af142); unlock(Doors.ALL) }
        val b = Runner(a)
        for (c in a.cells.filter { it.basin == 1 }) {
            val floor = c.floorAt(c.centerX)
            b.reset(c.centerX,floor)
            repeat(96) { b.step(0,false,false,it == 0,true,false) }
            assertEquals(c.blocks[c.count-3].top,b.y)
            repeat(75) { b.step(0,false,true,it == 0,true,false) }
            assertEquals(floor,b.y)
            assertTrue(b.grounded)
            for (dir in listOf(-1,1)) {
                b.reset(c.centerX,floor)
                repeat(96) { b.step(0,false,false,it == 0,true,false) }
                repeat(96) { b.step(if (it < 18) dir else 0,false,false,it == 0,true,false) }
                assertEquals(c.blocks[c.count-1].top,b.y)
                assertTrue(b.grounded)
                repeat(96) { b.step(if (it < 18) dir else 0,false,false,it == 0,true,false) }
                assertEquals(c.y+256,b.y)
                assertTrue(b.grounded)
            }
        }
    }

    @Test fun crestAndSeamViewsFitBothRenderers() {
        val g = Astralia().apply { begin(0x1af142); world.unlock(Doors.ALL) }
        val r = RenderContext(512)
        val idle = InputState()
        var count = 0
        var peak = 0
        for (c in g.world.cells) {
            if (!c.ramp) continue
            count++
            val line = c.contour
            for (i in 0..line.segments) {
                val x = c.x+(line.x(i)+c.rampOffset).coerceIn(23,297)
                g.body.reset(x,c.floorAt(x))
                g.update(idle)
                assertSame(c,g.here)
                g.cameraX = if (line.x(i) == 320) c.x+320 else x
                g.cameraY = c.y+102+c.rampRise(x)/4
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                    peak = maxOf(peak,r.commandCount)
                }
            }
        }
        assertTrue(count >= 40)
        println("Seed 1AF142, $count screens with slopes, peak draw commands $peak/512")
    }

    @Test fun exposedShaftWallsReachTheSeamInBothRenderers() {
        val g = Astralia().apply { begin(0x1af142); world.unlock(Doors.ALL) }
        val c = g.world.cells.first { c ->
            c.zone >= 0 && !c.enemy && (0 until c.count).any {
                c.blocks[it].shape == WorldArt.WALL && c.blocks[it].height == 240
            }
        }
        val idle = InputState()
        g.body.reset(c.centerX,c.y+16)
        g.update(idle)
        g.cameraX = c.centerX
        g.cameraY = c.y+120
        val r = RenderContext(512)
        for (mesh in listOf(false,true)) {
            r.beginFrame(320,240,mesh)
            g.draw(r)
            assertEquals(0,r.droppedCommandCount)
            assertTrue((0 until r.commandCount).any {
                if (mesh) r.commandField(it,0) == RenderCommandType.DRAW_MESH_3D &&
                    r.commandField(it,5) == WorldArt.SHAFT_WALL
                else r.commandField(it,0) == RenderCommandType.FILL_RECT &&
                    r.commandField(it,2) == 0 && r.commandField(it,3) == 16 && r.commandField(it,4) == 240
            })
        }
    }
}
