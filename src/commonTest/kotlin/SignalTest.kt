package game.astra

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class SignalTest {
    private val map by lazy { Atlas().apply { generate(1) } }

    private fun atWall(side: Int, gear: Int = 0): Runner {
        val shaft = map.cells[map.junction+Atlas.COLS]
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

    @Test fun holdingRunMirrorsTheApproachSpeedThroughABufferedWallKick() {
        val c = map.cells[map.start]
        c.count = 0
        c.block(WorldArt.FLOOR,0,0,320,16)
        for (x in listOf(0,304)) c.block(WorldArt.WALL,x,16,16,224)
        for (side in listOf(-1,1)) for (boost in listOf(false,true)) {
            for (release in listOf(false,true)) for (early in listOf(false,true)) {
                val b = Runner(map)
                if (boost) b.gear = Gear.BOOSTER or Gear.KINETIC
                b.reset(c.centerX-side*126,c.y+16)
                for (t in 0 until 90) {
                    val jump = b.grounded && (b.x-c.centerX)*side >= 72
                    if (jump) assertEquals(side*(if (boost) 6*Runner.ONE else Runner.DASH),b.vx)
                    b.step(side,true,false,jump,true,false)
                    if (!b.grounded && b.vx == 0) break
                }
                assertFalse(b.grounded)
                assertEquals(0,b.vx)
                b.step(side,!release,false,early,true,false)
                b.step(-side,true,false,!early,true,false)
                val speed = if (release) 2*Runner.ONE+0x80 else if (boost) 6*Runner.ONE else Runner.DASH
                assertEquals(-side*speed,b.vx)
                assertEquals(boost && !release,b.boosted)
                assertTrue(b.vy > 0)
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
        val g = Astra().apply { begin(1) }
        val shaft = g.world.cells[g.world.junction+Atlas.COLS]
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

    @Test fun theSignalHatchStaysSolidUntilTheLanternFalls() {
        val g = Astra().apply { begin(1) }
        val c = g.world.cells[g.world.junction]
        val shaft = g.world.cells[c.id+Atlas.COLS]
        assertEquals(0,c.exits and Way.N)
        assertEquals(0,shaft.exits and Way.S)
        g.body.reset(c.centerX,c.y+176)
        g.body.gear = Gear.JETS or Gear.HIGH_JUMP
        val jump = InputState().apply { set(InputButton.A) }
        repeat(50) {
            g.update(jump)
            assertSame(c,g.here)
            assertTrue(g.body.y+g.body.height <= c.y+224)
        }
        g.awaken(0)
        val west = g.world.cells[g.world.lairs[0]]
        g.body.reset(west.x+80,west.y+16)
        g.update(InputState())
        g.awaitArrival()
        g.strike(g.fight.health)
        assertEquals(Way.N,c.exits and Way.N)
        assertEquals(Way.S,shaft.exits and Way.S)
    }

    @Test fun climbToEchoWithPlumeAndNoJumpGear() {
        val g = Astra()
        g.begin(0x1af142)
        val c = g.world.cells[g.world.junction]
        g.owned = Relic.PLUME
        g.world.cells[g.world.lairs[0]].boss = false
        g.world.unlock(g.keys)
        g.body.reset(c.x+80,c.y+16)
        val p = InputState()
        val b = g.body
        // Walk from the junction to the center of Signal Shaft.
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
        assertEquals(Relic.PLUME,g.owned)
        assertEquals(Place.WORKS,g.here.kind)
        assertTrue(g.gear and Gear.ECHO != 0)
        assertEquals(Relic.ECHO,g.selected)
        g.owned = Relic.PRISM or Relic.ORBIT
        for ((button,expected) in listOf(InputButton.C_LEFT to Relic.PRISM,InputButton.C_RIGHT to Relic.ORBIT,
            InputButton.C_UP to Relic.ECHO)) {
            p.set(button)
            g.update(p)
            p.reset()
            g.update(p)
            assertEquals(expected,g.selected)
        }
    }

    @Test fun echoBuildsDamageOnSuccessiveWallsAndResetsOnReuse() {
        val g = Astra().apply { begin(1) }
        val shaft = g.world.cells[g.world.junction+Atlas.COLS]
        shaft.sunblade = true
        val bolt = Bolt()
        for (charged in listOf(false,true)) for (walls in 0..12) {
            // Let Echo cross the empty shaft until the target enters the firing lane.
            shaft.enemy = false
            shaft.wounds = 0
            bolt.fire(shaft.centerX,g.enemyY(shaft),256,0,Relic.ECHO,charged)
            repeat(walls) {
                val before = bolt.dx
                while (bolt.life > 0 && bolt.dx == before) bolt.advance(g)
                assertEquals(-before,bolt.dx)
                assertTrue(bolt.life > 0)
            }
            shaft.enemy = true
            repeat(4) { bolt.advance(g) }
            val expected = 1 + walls + if (charged) 5 else 0
            assertEquals(expected,shaft.wounds,"walls=$walls charged=$charged")
            assertEquals(0,bolt.life)
        }
    }

    private fun openFiringLane() = Astra().apply {
        begin(1)
        for (i in 0..3) {
            val room = world.cells[here.id+i]
            room.exits = Way.E or Way.W
            room.count = 0
            room.enemy = false
            room.wisps = 0
            room.contour = Contour.FLAT
        }
    }

    @Test fun beamsReachBeyondOneScreenAndEchoHasExtraFlightTime() {
        val g = openFiringLane()
        val c = g.here
        val bolt = Bolt()
        for (kind in intArrayOf(Relic.ECHO,0,Relic.PRISM,Relic.ORBIT,Relic.RIPPLE)) {
            bolt.fire(c.centerX,c.y+80,256,0,kind)
            val ticks = if (kind == Relic.ECHO) 96 else 60
            repeat(ticks-1) { bolt.advance(g) }
            assertEquals(1,bolt.life)
            bolt.advance(g)
            assertEquals(0,bolt.life)
            assertEquals(c.centerX+9*ticks,bolt.x)
            assertEquals(if (kind == Relic.PRISM) 3 else 1,bolt.power)
        }
    }

    @Test fun switchingFromRapidEchoToOrbitKeepsEveryShotInTheVolley() {
        val g = openFiringLane()
        g.here.step(96,80)
        g.body.reset(g.here.centerX,g.here.y+96)
        g.body.gear = Gear.ECHO or Gear.RAPID
        g.owned = Relic.ORBIT
        g.selected = Relic.ECHO
        val fire = InputState().apply { set(InputButton.B) }
        repeat(42) { g.update(fire) }
        g.selected = Relic.ORBIT
        repeat(49) { g.update(fire) }
        assertEquals(3,g.shots.count { it.kind == Relic.ECHO && it.life > 0 })
        assertEquals(15,g.shots.count { it.kind == Relic.ORBIT && it.life > 0 })
    }

    @Test fun echoExpiresEvenBetweenWallsAndCannotBypassBreaker() {
        val g = Astra()
        g.begin(0)
        val c = g.world.cells[g.world.junction]
        val bolt = Bolt()
        val porch = g.world.cells[c.id-2]
        assertEquals(Gear.SLIDE,porch.item)
        bolt.fire(porch.x+21,porch.y+48,-256,0,Relic.ECHO)
        bolt.advance(g)
        assertEquals(256,bolt.dx)
        assertTrue(porch.exits and Way.W == 0)
        bolt.fire(c.x+160,c.y+300,256,0,Relic.ECHO)
        repeat(5) { bolt.advance(g) }
        assertTrue(bolt.dx < 0 && bolt.life > 0)
        repeat(90) { bolt.advance(g) }
        assertEquals(1,bolt.life)
        bolt.advance(g)
        assertEquals(0,bolt.life)
        val gap = g.world.cells.first { it.cracks and Way.E != 0 }
        for (kind in intArrayOf(0,Relic.PRISM,Relic.ORBIT,Relic.ECHO)) {
            bolt.fire(gap.x+300,gap.y+40,256,0,kind)
            bolt.advance(g)
            assertEquals(0,gap.exits and Way.E)
        }
        assertEquals(0,g.world.cells[gap.id+1].exits and Way.W)
        g.world.unlock(Doors.ALL)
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

    @Test fun seedLabelsUseBothHalvesOfTheCodeAndAllWordPairs() {
        val labels = mutableSetOf<String>()
        val subjects = mutableSetOf<String>()
        for (seed in 0..4095) {
            val first = seedModifier(seed)
            val last = seedSubject(seed)
            subjects.add(last)
            assertTrue(labels.add("$first $last"))
            assertTrue(first.length+last.length <= 18)
            assertNotEquals(first,seedModifier(seed+1))
            assertNotEquals(last,seedSubject(seed+1))
        }
        assertTrue("ASTRA" in subjects && "UNIVERSE" in subjects)
        for (digit in 0..5) {
            val seed = 1 shl (4*digit)
            assertNotEquals(seedModifier(0)+seedSubject(0),seedModifier(seed)+seedSubject(seed))
        }
    }

    @Test fun titleAndPauseFitTheConsoleBuffer() {
        val g = Astra()
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        // Exclude the second copy of the title used for its shadow.
        val text = (0 until r.commandCount).filter { r.commandField(it,2) != 84 }
            .joinToString("") { r.commandText(it) }
        val district = Atlas.names[Atlas.startZone(g.seed)]
        val code = g.seed.toString(16).uppercase().padStart(6,'0')
        assertEquals("ASTRA 64"+district+seedModifier(g.seed)+seedSubject(g.seed)+"NEW RUNSEED"+code+"MODECHILLHARDSHOW TIMEROFFONCHECKPOINTS ENABLED",text)
        assertEquals(0,r.droppedCommandCount)
        g.begin(0x1af142)
        g.pausePage = PausePage.SETTINGS
        g.world.unlock(Doors.ALL)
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
