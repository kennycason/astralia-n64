package game.astralia

import com.kengine.PortableFrameDriver
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import kotlin.test.*

class MainGameTest {
    private fun input(vararg buttons: InputButton): InputState =
        InputState().apply { for (button in buttons) set(button) }

    @Test fun routesAreContinuousOnBothRenderers() {
        val replay = Replay()
        val game = replay.game
        val world = PortableFrameDriver(replay, supportsWorld3D = true)
        val preview = Replay()
        val flat = PortableFrameDriver(preview)
        val pad = InputState()
        repeat(Replay.LENGTH * 2) { i ->
            val oldX = game.cameraX
            val oldY = game.cameraY
            val tick = i % Replay.LENGTH
            world.step(pad)
            flat.step(pad)
            if (tick != Replay.LENGTH - 1) {
                assertTrue(kotlin.math.abs(oldX - game.cameraX) <= 7)
                assertTrue(kotlin.math.abs(oldY - game.cameraY) <= 7)
            }
            assertEquals(game.body.x, preview.game.body.x)
            assertEquals(game.body.y, preview.game.body.y)
            assertEquals(game.owned, preview.game.owned)
            assertEquals(0, world.render.droppedCommandCount)
            assertEquals(0, flat.render.droppedCommandCount)
            assertEquals(0, world.audio.droppedCommandCount)
            assertEquals(RenderCommandType.DRAW_WORLD_3D, world.render.commandField(1, 0))
            when (tick) {
                24 -> assertEquals(Art.KNEEL, game.pose)
                91 -> assertEquals(Art.TUCK, game.pose)
                150 -> assertEquals(Relic.PLUME, game.owned)
                960 -> {
                    assertEquals(if (i < Replay.LENGTH) Mark.ROOT else Mark.CROWN, game.ending)
                    assertEquals(game.ending, preview.game.ending)
                    assertEquals(i < Replay.LENGTH, game.opened)
                }
                Replay.LENGTH - 1 -> {
                    assertEquals(Garden.START, game.body.x)
                    assertEquals(0, game.owned)
                    assertEquals(0, game.selected)
                    assertEquals(0, game.ending)
                }
            }
            assertFalse(replay.failed || preview.failed, "Replay failed at $i")
        }
    }

    private fun jump(held: Int): Int {
        val body = Runner()
        var peak = 0
        repeat(120) {
            body.step(0,false,false,it==0,it<held,false)
            peak = maxOf(peak, body.y)
            assertTrue(body.vy >= -Runner.FALL)
        }
        assertTrue(body.grounded)
        assertEquals(0,body.y)
        return peak
    }

    @Test fun heightAndRelease() {
        assertEquals(4, jump(1))
        assertEquals(27, jump(6))
        assertEquals(111, jump(120))
    }

    @Test fun speedBrakeAndAirControl() {
        val body = Runner()
        body.step(1,false,false,false,false,false)
        assertEquals(48,body.vx)
        repeat(12) { body.step(1,false,false,false,false,false) }
        assertEquals(512, body.vx)
        body.step(-1,false,false,false,false,false)
        assertEquals(Art.BRAKE,body.pose(false))
        repeat(20) { body.step(0,false,false,false,false,false) }
        assertEquals(0,body.vx)
        body.reset(30)
        repeat(45) { body.step(1,true,false,false,false,false) }
        assertEquals(1024,body.vx)
        body.step(1,true,false,true,true,false)
        assertTrue(body.spinning)
        assertEquals(1024,body.vx)
        repeat(30) { body.step(-1,false,false,false,true,false) }
        assertTrue(body.vx < 0)
        body.step(-1,false,false,false,true,true)
        assertFalse(body.spinning)
    }

    @Test fun ceilingAndNoDoubleJump() {
        val body = Runner()
        body.reset(240)
        var peak = 0
        repeat(9) {
            body.step(0, false, false, it == 0, true, false)
            peak = maxOf(peak, body.y)
        }
        assertEquals(48 - Runner.HEIGHT, peak)
        assertTrue(body.vy < 0)
        body.step(0,false,false,true,true,false)
        assertFalse(body.jumped)
        repeat(60) { body.step(0,false,false,false,false,false) }
        assertTrue(body.grounded)
    }

    @Test fun wallKickAndCrouch() {
        val body = Runner()
        body.reset(633)
        body.step(0,false,true,false,false,false)
        assertTrue(body.crouched)
        body.step(1,false,false,true,true,false)
        assertTrue(body.spinning)
        assertEquals(633,body.x)
        body.step(-1,false,false,false,false,false)
        body.step(-1,false,false,true,true,false)
        assertTrue(body.jumped && body.vy > 0 && body.vx < 0)
    }

    @Test fun stickAimOnlyWhenShooting() {
        val g = MainGame()
        val pad = InputState().apply { setLeftStick(800, 600) }
        g.update(pad)
        assertEquals(0, g.aim.x)
        assertEquals(0, g.aim.y)
        pad.set(InputButton.B)
        g.update(pad)
        val b = g.shots.first { it.life > 0 }
        assertEquals(204, b.dx)
        assertEquals(153, b.dy)
        assertTrue(b.x > g.body.x && b.y > g.palm)
        pad.setLeftStick(-1000, -110)
        g.update(pad)
        assertTrue(g.aim.x < -250 && g.aim.y in -31..-26)
        pad.setLeftStick(0, -850)
        g.update(pad)
        assertEquals(-256, g.aim.y)
        assertFalse(g.body.crouched)
        pad.set(InputButton.B, false)
        g.update(pad)
        assertEquals(0, g.aim.y)
        assertTrue(g.body.crouched)
    }

    @Test fun shoulderAnglesAndSpinBreak() {
        for (button in listOf(InputButton.L, InputButton.R)) {
            val g = MainGame()
            g.update(input(InputButton.RIGHT, InputButton.A))
            assertTrue(g.body.spinning)
            g.update(input(button, InputButton.A))
            assertFalse(g.body.spinning)
            assertTrue(g.body.vy > 0)
            g.update(input(button, InputButton.A, InputButton.B))
            assertEquals(181, g.aim.x)
            assertEquals(if (button == InputButton.L) -181 else 181, g.aim.y)
        }
        val g = MainGame()
        g.update(input(InputButton.RIGHT, InputButton.A))
        g.update(input(InputButton.DOWN, InputButton.A))
        assertFalse(g.body.spinning || g.body.crouched)
        repeat(100) { g.update(input(InputButton.DOWN)) }
        assertTrue(g.body.crouched)
    }

    @Test fun jumpAgainOnlyWithPlumeAndOncePerFlight() {
        val b = Runner()
        b.step(0,false,false,true,true,false)
        b.step(0,false,false,false,false,false)
        b.step(0,false,false,true,true,false)
        assertFalse(b.jumped)
        b.step(0,false,false,true,true,false,plume=true)
        assertTrue(b.jumped)
        b.step(0,false,false,false,false,false)
        b.step(0,false,false,true,true,false,plume=true)
        assertFalse(b.jumped)
    }

    @Test fun itemSelectionUsesEdgesAndLeavesReservedButtonsFree() {
        val g = MainGame()
        g.body.reset(1168,64)
        g.update(InputState())
        g.body.reset(128,336)
        g.update(InputState())
        assertEquals(Relic.ORBIT, g.selected)
        repeat(4) { g.update(input(InputButton.C_LEFT)) }
        assertEquals(Relic.PRISM, g.selected)
        g.update(input(InputButton.C_DOWN))
        assertEquals(0, g.selected)
        g.update(input(InputButton.C_UP, InputButton.C_RIGHT))
        assertEquals(0, g.selected)
        g.update(input(InputButton.C_LEFT))
        g.update(InputState())
        g.update(input(InputButton.C_LEFT, InputButton.B))
        assertEquals(Relic.ORBIT, g.selected)
        assertEquals(3, g.shots.count { it.life > 0 })
    }

    @Test fun sealBlocksFromWestAndOnlyOpensForAnEastPrismHit() {
        val g = MainGame()
        val b = Bolt()
        b.fire(600, 23, 256, 0, Relic.PRISM)
        repeat(10) { b.advance(g) }
        assertFalse(g.opened)
        assertEquals(0, b.life)
        b.fire(750, 23, -256, 0, 0)
        repeat(10) { b.advance(g) }
        assertFalse(g.opened)
        g.body.reset(633)
        repeat(12) { g.update(input(InputButton.RIGHT)) }
        assertEquals(633, g.body.x)
        b.fire(750, 23, -256, 0, Relic.PRISM)
        repeat(10) { b.advance(g) }
        assertTrue(g.opened)
        repeat(50) { g.update(input(InputButton.RIGHT)) }
        assertTrue(g.body.x > Garden.seal.right)
        b.fire(750, 23, -256, 0, 0)
        repeat(15) { b.advance(g) }
        assertTrue(b.x < 640 && b.life > 0)
    }

    @Test fun seamQueriesAndGatedShrines() {
        val visited = mutableSetOf<String>()
        Garden.visit(312, 233, 324, 244) { visited.add(it.name) }
        assertEquals(4, visited.size)
        assertNull(Garden.area(-1, 10))
        val g = MainGame()
        g.body.reset(32)
        g.update(input(InputButton.UP))
        assertEquals(0, g.ending)
        g.body.reset(1168, 352)
        g.update(InputState())
        g.update(input(InputButton.UP))
        assertEquals(0, g.ending)
    }
}
