package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class SignalTest {
    private val map by lazy { Atlas().apply { generate(1) } }

    private fun atWall(side: Int, gear: Int = 0): Runner {
        val shaft = map.cells[map.start+Atlas.COLS]
        val b = Runner(map)
        b.gear = gear
        b.reset(shaft.centerX,shaft.y+16)
        repeat(30) { b.step(side,false,false,it == 0,true,false) }
        assertEquals(shaft.centerX+side*25,b.x)
        assertFalse(b.grounded)
        b.step(side,false,false,false,false,false)
        return b
    }

    @Test fun eitherInputCanLeadAWallKickOnBothWalls() {
        for (side in listOf(-1,1)) for (gear in listOf(0,Gear.JETS,Gear.JETS or Gear.PINION)) {
            for (lead in -5..5) {
                val b = atWall(side,gear)
                for (t in minOf(0,lead)..maxOf(0,lead)) {
                    val dir = if (t == lead) -side else if (t < lead-1) side else 0
                    b.step(dir,false,false,t == 0,t >= 0,false)
                }
                val label = "wall=$side gear=$gear turn=$lead"
                assertEquals(-side*(2*Runner.ONE+0x80),b.vx,label)
                assertTrue(b.vy > 0,label)
                assertEquals(-side,b.face,label)
                assertEquals(b.airJumps,b.remainingJumps,label)
                assertEquals(0,b.wingTicks,label)
                repeat(30) {
                    b.step(-side,false,false,false,true,false)
                    assertFalse(b.jumped,label)
                }
            }
        }
    }

    @Test fun wallContactAndEarlyPressExpireIndependently() {
        for (delay in 15..16) {
            val b = atWall(-1)
            repeat(delay-1) { b.step(1,false,false,false,false,false) }
            b.step(1,false,false,true,true,false)
            assertEquals(delay == 15,b.jumped)
        }
        val b = atWall(1)
        repeat(6) { b.step(1,false,false,it == 0,true,false) }
        b.step(-1,false,false,false,true,false)
        assertFalse(b.jumped)
        assertTrue(b.vy < 0)
    }

    @Test fun quickTapsSurviveTheStickDeadZoneButTurningBackCancelsAFlick() {
        val g = Astralia().apply { begin(1) }
        val shaft = g.world.cells[g.world.start+Atlas.COLS]
        val pad = InputState()
        fun input(x: Int, a: Boolean) {
            pad.setLeftStick(x,0)
            pad.set(InputButton.A,a)
            g.update(pad)
        }
        g.body.reset(shaft.centerX,shaft.y+16)
        repeat(30) { input(-900,true) }
        input(-900,false)
        input(-240,true)
        input(80,false)
        input(700,false)
        assertTrue(g.body.jumped && g.body.vx > 0 && g.body.vy > 0)
        input(700,false)
        assertTrue(g.body.vy <= 0)

        val b = atWall(1)
        b.step(-1,false,false,false,false,false)
        b.step(1,false,false,false,false,false)
        b.step(0,false,false,true,true,false)
        assertFalse(b.jumped)
    }

    @Test fun aLateTurnKeepsAnOrdinaryWingJumpAndAnEarlyTurnCannotStackLift() {
        for (delay in 5..6) {
            val b = atWall(1,Gear.JETS)
            repeat(delay) {
                b.step(1,false,false,it == 0,true,false)
                assertEquals(it == 0,b.jumped)
                assertEquals(0,b.remainingJumps)
            }
            val rise = b.vy
            b.step(-1,false,false,false,true,false)
            assertTrue(b.vy in 1 until rise)
            assertEquals(if (delay == 5) 1 else 0,b.remainingJumps)
        }
    }

    @Test fun climbToAstraWithoutPowers() {
        val g = Astralia()
        g.begin(0x1af142)
        val c = g.here
        val p = InputState()
        val b = g.body
        // Walk from spawn to the center of the first shaft.
        p.set(InputButton.RIGHT)
        repeat(43) { g.update(p) }
        p.reset()
        repeat(10) { g.update(p) }
        assertTrue(b.x-c.x in 149..171)
        for (i in 1..3) {
            repeat(95) {
                p.set(InputButton.A,it < 87)
                g.update(p)
            }
            assertEquals(c.y+16+i*80,b.y)
        }
        assertEquals(Place.CHIMNEY,g.here.kind)
        var side = -1
        var jump = true
        var kicks = 0
        repeat(170) {
            p.reset()
            if (b.y < c.y+496) {
                if (!jump) {
                    side = -side
                    jump = true
                    kicks++
                } else if (b.vx == 0 && !b.grounded) jump = false
                p.set(if (side < 0) InputButton.LEFT else InputButton.RIGHT)
                p.set(InputButton.A,jump)
            }
            g.update(p)
        }
        assertTrue(kicks >= 2)
        assertEquals(0,g.owned)
        assertEquals(Place.WORKS,g.here.kind)
        assertTrue(g.gear and Gear.ECHO != 0)
        assertEquals(Relic.ECHO,g.selected)
        g.owned = Relic.PRISM or Relic.ORBIT
        for (expected in intArrayOf(Relic.PRISM,Relic.ORBIT,Relic.ECHO)) {
            p.set(InputButton.C_LEFT)
            g.update(p)
            p.reset()
            g.update(p)
            assertEquals(expected,g.selected)
        }
    }

    @Test fun echoReflectsOnceAndCannotBypassBreaker() {
        val g = Astralia()
        g.begin(0)
        val c = g.here
        val bolt = Bolt()
        val porch = g.world.cells[c.id-1]
        assertEquals(g.world.entrances[0],porch.id)
        bolt.fire(porch.x+21,porch.y+48,-256,0,Relic.ECHO)
        bolt.advance(g)
        assertEquals(256,bolt.dx)
        assertTrue(porch.exits and Way.W == 0)
        bolt.fire(c.x+160,c.y+300,256,0,Relic.ECHO)
        repeat(5) { bolt.advance(g) }
        assertTrue(bolt.dx < 0 && bolt.life > 0)
        repeat(10) { bolt.advance(g) }
        assertEquals(0,bolt.life)
        val gap = g.world.cells.first { it.cracks and Way.E != 0 }
        for (kind in intArrayOf(0,Relic.PRISM,Relic.ORBIT,Relic.ECHO)) {
            bolt.fire(gap.x+300,gap.y+40,256,0,kind)
            bolt.advance(g)
            assertEquals(0,gap.exits and Way.E)
        }
        assertEquals(0,g.world.cells[gap.id+1].exits and Way.W)
        g.world.unlock(31)
        assertEquals(Way.E,gap.cracks and Way.E)
    }

    @Test fun rideAndDropFromAMovingDeck() {
        val a = Atlas()
        a.generate(42)
        val c = a.cells.first { it.lift >= 0 && !it.ferry && it.exits and Way.N == 0 }
        val deck = c.blocks[c.lift]
        val p = Runner(a)
        p.reset(c.x+160,deck.top)
        val start = p.y
        var moved = false
        repeat(512) {
            a.moveLifts(it,p)
            p.step(0,false,false,false,false,false)
            assertEquals(deck.top,p.y)
            assertTrue(p.grounded)
            if (p.y != start) moved = true
        }
        assertTrue(moved)
        p.step(0,false,true,true,true,true)
        assertTrue(p.y < deck.top && !p.grounded)
    }

    @Test fun titleAndPauseFitTheConsoleBuffer() {
        val g = Astralia()
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        // Exclude the second copy of the title used for its shadow.
        val text = (0 until r.commandCount).filter { r.commandField(it,2) != 84 }
            .joinToString("") { r.commandText(it) }
        assertEquals("ASTRALIABEGINSEED"+g.seed.toString(16).uppercase().padStart(6,'0')+"MODECHILLHARDCHECKPOINTS ENABLED",text)
        assertEquals(0,r.droppedCommandCount)
        g.begin(0x1af142)
        g.pausePage = PausePage.SETTINGS
        g.world.unlock(31)
        for (c in g.world.cells) c.seen = true
        for (confirm in listOf(false,true)) {
            g.confirming = confirm
            r.beginFrame(320,240,true)
            g.draw(r)
            assertEquals(0,r.droppedCommandCount)
            val labels = (0 until r.commandCount).map { r.commandText(it) }
            assertTrue("WARP TO START" in labels && "RETURN TO TITLE" in labels)
            assertEquals(confirm,"YES" in labels)
            assertEquals(confirm,"NO" in labels)
        }
    }
}
