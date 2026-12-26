package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class PlaytestTest {
    private fun pad(vararg buttons: InputButton) = InputState().apply { for (b in buttons) set(b) }
    private val idle = pad()

    private fun Astralia.enterArena(zone: Int, east: Boolean = false) {
        val room = world.cells[world.lairs[zone]]
        body.reset(room.x+if (east) 480 else 80,room.y+16)
        update(idle)
        awaitArrival()
    }

    @Test fun tidemotherClearSurvivesADeathAndNeverPointsBackToHer() {
        for (east in listOf(false,true)) {
            val g = Astralia().apply { begin(0x1af142) }
            g.enterArena(0)
            g.strike(g.fight.health)
            val a = g.world
            val back = a.cells[a.backDoors[1]]
            assertTrue(g.doorHint(back).contains("TIDEMOTHER"))
            assertFalse(a.accessible(4,g.keys))
            g.enterArena(1,east)
            g.strike(g.fight.health)
            assertFalse(a.cells[a.lairs[1]].boss)
            assertTrue(g.doorHint(back).contains("ENTER"))
            g.owned = Relic.PLUME // Even without Prism, a clear is permanent.
            g.selected = 0
            g.enterArena(2)
            g.health = 1
            g.grace = 0
            g.hostileHit(g.body.x,g.body.y+10)
            repeat(DEATH_DURATION-1) { g.update(idle) }
            assertEquals(a.lairs[1],g.here.id)
            assertFalse(g.inBattle)
            assertTrue(a.accessible(4,g.keys))
            assertTrue(Doors.open(back.lock,g.keys,0))
            for (c in a.cells) if (a.accessible(c.zone,g.keys)) {
                assertFalse(a.frontierHint(c,g.keys).contains("TIDEMOTHER"))
                if (c.door >= 0) assertFalse(g.doorHint(c).contains("TIDEMOTHER"))
            }
            g.begin(0x1af142)
            assertTrue(a.cells[a.lairs[1]].boss)
            g.owned = Relic.PRISM or Relic.ORBIT
            g.body.gear = Gear.ECHO or Gear.RIPPLE
            assertFalse(a.accessible(4,g.keys) || a.accessible(5,g.keys))
            for (z in 0..3) assertFalse(Doors.open(Doors.inner[z],g.keys,g.gear))
        }
    }

    @Test fun hintsUseTheOtherSideOfTheBorderAndOnlyNameMissingKeys() {
        val a = Atlas().apply { generate(1) }
        val c = a.cells.first { it.zone == 1 && it.exits and Way.E != 0 }
        c.links = Way.E
        c.exits = 0
        val next = a.cells[c.id+1]
        next.zone = 5
        assertEquals("SEALED   DEFEAT ASH STAG",a.frontierHint(c,Doors.TIDE))
        next.zone = 3
        assertEquals("SEALED   NEED FROST",a.frontierHint(c,Doors.TIDE or Relic.BLOOM))
        assertEquals("SEALED   NEED BLOOM",a.frontierHint(c,Doors.TIDE or Relic.FROST))
    }

    @Test fun heldDropCrossesThreePlatformsAtSpeedButNeverDashesOnLanding() {
        val g = Astralia().apply { begin(1) }
        val c = g.world.cells[g.world.ascent]
        val b = g.body
        b.gear = Gear.SLIDE or Gear.JETS
        b.reset(c.centerX,c.y+256)
        g.update(idle)
        val drop = pad(DOWN,A)
        var last = b.y
        var speed = 0
        repeat(80) {
            g.update(drop)
            if (b.y > c.y+16) {
                assertTrue(!b.grounded && b.y < last && b.vy < 0 && b.vy <= speed)
                speed = b.vy
            }
            assertEquals(0,b.slide)
            assertFalse(b.jumped)
            assertEquals(c.centerX,b.x)
            last = b.y
        }
        assertTrue(b.grounded)
        assertEquals(c.y+16,b.y)
        assertEquals(-Runner.FALL,speed)
        g.update(idle)
        g.update(drop)
        assertTrue(b.slide > 0)
    }

    @Test fun lowDashFollowsFacingAndRunningAddsThirtyPixels() {
        val g = Astralia().apply { begin(1) }
        val start = g.here
        val b = g.body
        b.gear = Gear.SLIDE or Gear.BOOSTER
        for (run in listOf(false,true)) {
            b.reset(start.x+260,start.y+16)
            val p = pad(LEFT)
            if (run) p.set(Z)
            repeat(25) { g.update(p) }
            assertEquals(-1,b.face)
            val before = b.x
            p.set(LEFT,false)
            p.set(DOWN)
            p.set(A)
            g.update(p)
            assertTrue(b.slide > 0 && !b.jumped)
            repeat(28) { g.update(idle) }
            assertEquals(if (run) 130 else 100,before-b.x)
        }
    }

    @Test fun dashIntoBothKindsOfRefugeAndComeBackOut() {
        val g = Astralia().apply { begin(0x1af142) }
        val rooms = g.world.cells.filter { it.trail == Trail.REFUGE }
        assertEquals(6,rooms.size)
        assertEquals(setOf(Way.W,Way.E),rooms.map { it.links }.toSet())
        for (c in rooms) {
            assertTrue(c.secret && !g.mapped(c))
            val east = c.links == Way.W
            val forward = if (east) RIGHT else LEFT
            val back = if (east) LEFT else RIGHT
            g.body.reset(c.x+if (east) 20 else 300,c.y+16)
            g.health = 1
            val move = pad(forward)
            repeat(36) { g.update(move) }
            val stop = g.body.x
            assertEquals(c.x+if (east) 57 else 263,stop)
            g.body.gear = Gear.SLIDE
            g.update(pad(DOWN,A))
            repeat(54) { g.update(move) }
            assertEquals(g.capacity,g.health)
            assertEquals("REFUGE",g.pickupTitle)
            assertFalse(c.cache)
            val retreat = pad(back)
            repeat(80) { g.update(retreat) }
            g.update(pad(DOWN,A))
            repeat(20) { g.update(idle) }
            assertTrue(if (east) g.body.x < stop else g.body.x > stop)
        }
    }

    @Test fun strafeLocksFacingAndShotsWhileRunningAndJumpingBackwards() {
        val g = Astralia().apply { begin(1) }
        g.body.reset(g.here.x+225,g.here.y+16)
        val move = pad(LEFT,R,B,Z)
        repeat(32) { g.update(move) }
        assertTrue(g.body.x < g.here.centerX && g.body.vx < -Runner.WALK)
        move.set(A)
        repeat(12) { g.update(move) }
        assertTrue(!g.body.grounded && g.body.vx < 0)
        assertEquals(1,g.body.face)
        assertTrue(g.shots.any { it.life > 0 })
        assertTrue(g.shots.filter { it.life > 0 }.all { it.dx == 256 && it.dy == 0 })
        move.set(R,false)
        g.update(move)
        assertEquals(-1,g.body.face)
    }

    @Test fun allFourShortcutsRespectUnlocksAndToggleBackToPulse() {
        val g = Astralia().apply { begin(1) }
        val buttons = listOf(C_UP,C_DOWN,C_LEFT,C_RIGHT)
        val beams = listOf(Relic.ECHO,Relic.RIPPLE,Relic.PRISM,Relic.ORBIT)
        for (button in buttons) {
            g.update(pad(button))
            assertEquals(0,g.selected)
        }
        g.owned = Relic.PRISM or Relic.ORBIT
        g.body.gear = Gear.ECHO or Gear.RIPPLE
        for (i in buttons.indices) {
            g.update(idle)
            repeat(4) { g.update(pad(buttons[i])) }
            assertEquals(beams[i],g.selected)
            g.update(idle)
            g.update(pad(buttons[i]))
            assertEquals(0,g.selected)
        }
    }

    @Test fun heavyBeamCadenceIncludesFirefly() {
        val shoot = pad(B)
        for ((kind,ticks) in listOf(Relic.PRISM to 24,Relic.ECHO to 17,Relic.RIPPLE to 15,Relic.ORBIT to 15,0 to 10)) {
            for (boost in listOf(0,3)) {
                val g = Astralia().apply { begin(1) }
                g.selected = kind
                if (boost > 0) g.body.gear = Gear.RAPID
                repeat(ticks-boost+1) {
                    g.update(shoot)
                    assertEquals(it == 0 || it == ticks-boost,g.recoil == 3)
                }
            }
        }
    }

    @Test fun phaseBreakCancelsActiveAttacksAndRestartsWithATell() {
        for (zone in 0..5) {
            val g = Astralia().apply { begin(42) }
            g.enterArena(zone)
            val f = g.fight
            f.special(GuardianAttack.ICE,g.target,g.body.x)
            f.emit(g.body.x,g.body.y+10,0,0)
            if (zone == 3) for (part in 0..2) g.strike(99,part)
            else g.strike(f.maximum/2+1)
            assertEquals(120,f.phaseTicks)
            val clock = f.patternTick
            repeat(120) {
                g.update(idle)
                assertEquals(clock,f.patternTick)
                assertTrue(f.petals.all { it.life == 0 } && f.laser.remaining == 0)
                assertTrue(f.hazard.attack == null && !f.bodyAttack)
            }
            var warned = false
            var waited = false
            repeat(320) {
                g.update(idle)
                if (f.windup > 0 || f.warning > 0 || f.hazard.attack != null && !f.hazard.live) warned = true
                if (f.recovery == 60) waited = true
                if (f.bodyAttack || f.petals.any { it.life > 0 } || f.hazard.live) assertTrue(warned)
            }
            assertTrue(warned && waited,"zone $zone")
        }
    }

    @Test fun everyUpgradeHasAnOnScreenBannerAndMovesLivesInTheFooter() {
        val r = RenderContext(512)
        for (keys in listOf(false,true)) {
            val g = Astralia(keyboardHints=keys).apply { begin(1) }
            fun checkBanner() {
                assertTrue(g.pickupTicks > 0)
                r.beginFrame(320,240,!keys)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                val lines = (0 until r.commandCount).map { r.commandText(it) }
                for (line in listOf(g.pickupTitle,g.pickupLabel,g.pickupHint)) {
                    assertTrue(line.isNotBlank() && line in lines && line.length <= 46,line)
                }
            }
            for (c in g.world.cells) if (c.item != 0) {
                c.enemy = false
                g.body.reset(c.itemX,c.itemY-15)
                g.update(idle)
                assertEquals(0,c.item)
                checkBanner()
            }
            assertEquals(Gear.COUNT,g.gear.countOneBits())
            for (z in listOf(0,1,2,4,5)) {
                g.enterArena(z)
                g.strike(g.fight.health)
                checkBanner()
            }
            g.inventory.refresh(g.gear,g.owned)
            g.pausePage = PausePage.INVENTORY
            r.beginFrame(320,240,!keys)
            g.draw(r)
            val moves = (0 until r.commandCount).single { r.commandText(it) == "MOVES" }
            assertEquals(218,r.commandField(moves,2))
        }
    }
}
