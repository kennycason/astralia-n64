package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import com.kengine.render.elapsedTimeWidth
import kotlin.test.*

class GameplayTest {
    private val idle = InputState()
    private fun pad(vararg keys: InputButton) = InputState().apply { for (key in keys) set(key) }

    private fun Astralia.tap(key: InputButton) {
        update(pad(key))
        update(idle)
    }

    private fun Astralia.frame(mesh: Boolean = true): RenderContext {
        val r = RenderContext(512)
        r.beginFrame(320,240,mesh)
        draw(r)
        assertEquals(0,r.droppedCommandCount)
        return r
    }

    private fun RenderContext.textAt(x: Int, y: Int): String = buildString {
        for (i in 0 until commandCount) {
            if (commandField(i,0) == RenderCommandType.DRAW_TEXT &&
                commandField(i,1) in x..x+47 && commandField(i,2) == y) append(commandText(i))
        }
    }

    @Test fun clockShowsHundredthsAndAddsHoursWithoutDroppingMinutes() {
        val r = RenderContext(32)
        fun check(ticks: Int, value: String) {
            for (scale in 1..2) {
                r.beginFrame(320,240)
                r.runClock(ticks,0,0,scale)
                val text = (0 until r.commandCount).joinToString("") { r.commandText(it) }
                assertEquals(value,text)
                val last = r.commandCount-1
                assertEquals(elapsedTimeWidth(ticks,scale),r.commandField(last,1)+6*scale)
            }
        }
        val hour = 3600*60
        check(0,"00:00.00")
        check(1,"00:00.01")
        check(30,"00:00.50")
        check(hour-1,"59:59.98")
        check(hour,"1:00:00.00")
        check(2*hour+62*60+15,"2:01:02.25")
        check(10*hour+63*60+26,"10:01:03.43")
        check(100*hour,"100:00:00.00")
    }

    @Test fun seedEditorUnderlineTracksEachPaddedHexDigit() {
        val g = Astralia()
        g.tap(DOWN)
        g.seed = 0xabc
        for (digit in 0..5) {
            g.tap(RIGHT)
            val r = g.frame()
            val x = 157+7*digit
            assertEquals("000ABC",r.textAt(157,160))
            assertTrue((0 until r.commandCount).any {
                r.commandField(it,0) == RenderCommandType.FILL_RECT &&
                    r.commandField(it,1) == x && r.commandField(it,2) == 170 &&
                    r.commandField(it,3) == 5 && r.commandField(it,5) == GOLD
            })
            assertTrue((0 until r.commandCount).any {
                r.commandField(it,1) == x && r.commandField(it,2) == 160 &&
                    r.commandText(it) == "000ABC"[digit].toString()
            })
        }
    }

    @Test fun recordUsesGoldHundredthsAndRightAlignsZeroDeaths() {
        val g = Astralia().apply { begin(0xabc) }
        repeat(63) { g.update(idle) }
        g.complete = true
        repeat(40) { g.update(idle) }
        val r = g.frame()
        val row = (0 until r.commandCount).filter {
            r.commandField(it,0) == RenderCommandType.DRAW_TEXT && r.commandField(it,2) == 119
        }
        assertEquals("00:01.05",row.dropLast(1).joinToString("") { r.commandText(it) })
        assertEquals(54,r.commandField(row.first(),1))
        assertEquals(GOLD,r.commandField(row[7],5))
        assertEquals("0",r.commandText(row.last()))
        assertEquals(249,r.commandField(row.last(),1))
        assertEquals("000ABC",r.textAt(122,168))
    }

    @Test fun titleAndSettingsShareOneSessionClockAndBothMapsAlwaysShowIt() {
        val g = Astralia()
        assertTrue(g.showTimer)
        repeat(3) { g.tap(DOWN) }
        assertEquals(3,g.titleRow)
        g.tap(LEFT)
        assertFalse(g.showTimer)
        g.tap(START)
        repeat(60) { g.update(idle) }
        assertEquals("",g.frame().textAt(131,15))
        val ticks = g.runTicks
        g.tap(START)
        val worldTick = g.tick
        for (time in listOf("00:01.05","00:01.08")) {
            assertEquals(time,g.frame().textAt(50,218))
            g.tap(C_RIGHT)
        }
        assertEquals(PausePage.SURFACE,g.pausePage)
        g.tap(L)
        g.tap(DOWN)
        g.tap(DOWN)
        g.tap(A)
        assertTrue(g.showTimer)
        assertFalse(g.confirming)
        assertEquals(ticks+14,g.runTicks)
        assertEquals(worldTick,g.tick)
        g.tap(START)
        g.update(pad(Z,R,LEFT))
        val frame = g.frame()
        assertEquals("00:01.30",frame.textAt(131,15))
        assertFalse((0 until frame.commandCount).any {
            frame.commandField(it,0) == RenderCommandType.FILL_RECT &&
                frame.commandField(it,1) == 131 && frame.commandField(it,2) == 24
        })
        assertFalse((0 until frame.commandCount).any { frame.commandText(it) in listOf("AIM","STRAFE") })
        g.tap(START)
        g.tap(L)
        g.tap(DOWN)
        g.tap(DOWN)
        g.tap(LEFT)
        g.tap(UP)
        g.tap(A)
        g.tap(LEFT)
        g.tap(A)
        assertTrue(g.title)
        assertFalse(g.showTimer)
        g.tap(START)
        assertFalse(g.showTimer)
        assertEquals(1,g.runTicks)
        assertTrue(Astralia().showTimer)
    }

    @Test fun timerCountsEveryPausedTickWithoutMovingThePlayerOrUsingTheBank() {
        val g = Astralia().apply { begin(1) }
        g.body.gear = Gear.BOOSTER
        val run = pad(Z,RIGHT)
        repeat(95) { g.update(run) }
        g.update(pad(DOWN))
        val ticks = g.runTicks
        val x = g.body.x
        g.tap(START)
        for (page in PausePage.entries) {
            assertEquals(page,g.pausePage)
            repeat(58) { g.update(idle) }
            g.tap(R)
        }
        assertEquals(ticks+242,g.runTicks)
        assertEquals(x,g.body.x)
        assertEquals(g.body.bankDuration,g.body.bank)
    }

    @Test fun downStoresAtFullSpeedThroughStrafeAimFireAndStickInput() {
        val g = Astralia()
        for (mode in 0..5) {
            g.begin(1)
            g.body.gear = Gear.BOOSTER
            val run = pad(Z,RIGHT)
            if (mode == 0) run.set(R)
            repeat(95) { g.update(run) }
            assertTrue(g.body.boosted)
            val tap = when (mode) {
                0 -> pad(Z,RIGHT,R,DOWN) // R held throughout the run
                1 -> pad(Z,RIGHT,R,DOWN) // R and Down pressed together
                2 -> pad(Z,R,B).apply { setLeftStick(720,-680) }
                3 -> pad(Z,B).apply { setLeftStick(0,-900) }
                4 -> pad(R,DOWN)
                else -> {
                    g.update(pad(Z,RIGHT,A))
                    assertFalse(g.body.grounded)
                    pad(Z,RIGHT,DOWN)
                }
            }
            g.update(tap)
            assertEquals(g.body.bankDuration,g.body.bank,"mode $mode")
            assertEquals(0,g.body.burst)
            assertFalse(g.body.boosted)
            g.update(tap)
            assertEquals(g.body.bankDuration-1,g.body.bank)
            g.update(idle)
            g.update(pad(R,Z,UP))
            assertEquals(25,g.body.burst)
            assertEquals(0,g.body.bank)
        }
    }

    @Test fun aLiveBurstCanReachTheTripleJumpBridgeWithoutWings() {
        val g = Astralia().apply { begin(1) }
        val base = g.world.cells.first { it.wingGate == 2 && it.switchX == 0 && it.trail == Trail.RUNWAY }
        g.body.gear = Gear.BOOSTER
        g.body.reset(base.x+24,base.y+16)
        val run = pad(RIGHT,Z)
        repeat(68) { g.update(run) }
        assertSame(base,g.here)
        assertTrue(g.body.boosted)
        g.update(pad(UP,Z,R))
        assertEquals(25,g.body.burst)
        repeat(50) { g.update(idle) }
        assertSame(g.world.cells[base.id+Atlas.COLS],g.here)
        assertTrue(g.body.grounded && g.here.trial && !g.here.shielded)
        assertEquals(0,g.body.airJumps)
    }

    @Test fun guardIgnoresFireFromBelowAndClosesTheBridgeOnlyAfterEntry() {
        val g = Astralia().apply { begin(1) }
        val c = g.world.cells.first { it.trial && it.zone == 1 }
        val base = g.world.cells[c.id-Atlas.COLS]
        g.body.gear = Gear.MISSILES
        g.body.reset(c.centerX,base.y+16)
        val shoot = pad(UP,B,R)
        repeat(165) { g.update(shoot) }
        assertSame(base,g.here)
        assertEquals(0,c.wounds)
        val bolt = Bolt()
        bolt.fire(c.centerX,c.y-2,0,256,Relic.PRISM,true)
        bolt.advance(g)
        assertEquals(0,bolt.life)
        g.body.reset(c.centerX,c.y+6)
        g.update(idle)
        assertTrue(c.shielded)
        assertEquals(0,g.fight.time)
        g.body.reset(c.centerX,c.y+16)
        g.update(idle)
        assertEquals(Way.S,c.gates)
        assertEquals(0,c.exits)
        assertEquals(0,base.exits and Way.N)
        assertTrue(g.fight.maximum > MediumEnemy.BELL_JELLY.life+4)
        val drop = pad(DOWN,A)
        repeat(18) { g.update(drop) }
        assertSame(c,g.here)
        assertTrue(g.body.y >= c.y+16)
        g.strike(g.fight.health)
        assertFalse(c.enemy)
        assertEquals(c.links,c.exits)
        assertTrue(base.exits and Way.N != 0)
        assertTrue(c.item != 0)
        repeat(110) { g.update(idle) }
        repeat(32) { g.update(drop) }
        assertSame(base,g.here)
    }

    @Test fun allGuardEntrancesReopenAndADeathOrWarpCannotStrandThePlayer() {
        val g = Astralia()
        for (seed in listOf(0,1,42,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            val trials = g.world.cells.filter { it.trial }
            assertEquals(11,trials.size)
            for (c in trials) {
                val side = c.links
                assertTrue(side == Way.S || c.belfry && side in listOf(Way.W,Way.E))
                val neighbor = g.world.cells[c.id+when (side) {
                    Way.S -> -Atlas.COLS
                    Way.W -> -1
                    else -> 1
                }]
                val before = neighbor.exits
                g.body.reset(c.centerX,c.y+16)
                g.update(idle)
                assertEquals(side,c.gates)
                assertNotEquals(before,neighbor.exits)
                g.strike(g.fight.health)
                assertEquals(side,c.exits)
                assertEquals(before,neighbor.exits)
                assertEquals(0,c.gates)
            }
        }
        g.begin(1)
        val c = g.world.cells.first { it.trial }
        repeat(2) { pass ->
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            assertFalse(c.shielded)
            if (pass == 0) {
                g.grace = 0
                g.health = 1
                g.hostileHit(g.body.x,g.palm)
                repeat(DEATH_DURATION) { g.update(idle) }
            } else {
                g.tap(START)
                repeat(3) { if (g.pausePage != PausePage.SETTINGS) g.tap(R) }
                assertEquals(PausePage.SETTINGS,g.pausePage)
                g.tap(A)
                g.tap(LEFT)
                g.tap(A)
            }
            assertEquals(g.world.start,g.here.id)
            assertEquals(c.links,c.exits)
            assertTrue(c.shielded)
        }
    }

    private fun Astralia.sounds(): List<Int> {
        val audio = AudioContext()
        audio(audio)
        assertEquals(0,audio.droppedCommandCount)
        return (0 until audio.commandCount).filter {
            audio.commandField(it,0) == AudioCommandType.PLAY_SOUND
        }.map { audio.commandField(it,1) }
    }

    @Test fun aRecentMapPickupCannotHideTheFirstFloorWarning() {
        val g = Astralia().apply { begin(1) }
        val map = g.world.cells.first { it.chart }
        g.body.reset(map.centerX,map.y+16)
        g.update(idle)
        assertTrue(g.pickupTicks > 0)
        val room = g.world.cells.first { it.trial }
        g.body.reset(room.centerX,room.y+16)
        g.update(idle)
        val frame = g.frame()
        val labels = (0 until frame.commandCount).map { frame.commandText(it) }
        assertFalse(g.pickupTitle in labels)
        assertTrue("DEFEAT THE GUARD TO REOPEN THE EXIT" in labels)
    }

    @Test fun floorTellsStayPutAndGiveTimeToDodgeBeforeDamage() {
        for (move in listOf(false,true)) {
            val g = Astralia().apply { begin(1) }
            val c = g.world.cells.first { it.trial && it.zone == 2 && !it.belfry }
            g.body.reset(c.centerX,c.y+16)
            g.cameraX = c.centerX
            g.cameraY = c.y+110
            g.grace = 0
            g.update(idle)
            val start = g.fight.trapX
            val input = if (move) pad(RIGHT) else idle
            repeat(RISE-1) {
                g.update(input)
                assertEquals(start,g.fight.trapX)
                assertEquals(g.capacity,g.health)
                g.frame(it%2 == 0)
            }
            g.update(input)
            assertTrue(AudioAssetId.sound("vent") in g.sounds())
            assertEquals(g.capacity-(if (move) 0 else 1),g.health)
            for (i in 0..20) {
                g.update(input)
                g.frame(i%2 == 0)
                assertEquals(g.capacity-(if (move) 0 else 1),g.health)
            }
        }
    }

    @Test fun corridorVentsCycleBetweenSafeFloorAndAJumpableHazard() {
        val atlas = Atlas()
        val body = Runner(atlas)
        val districts = mutableSetOf<Int>()
        for (seed in 1..24) {
            atlas.generate(seed)
            for (c in atlas.cells) if (c.floorVent) {
                districts.add(c.zone)
                val start = (0 until 128).single { c.erupting(it) }
                val x = c.centerX+if (c.variant and 1 == 0) 35 else -35
                body.reset(x,c.y+16)
                assertFalse(c.ventHits(body,start-1))
                assertTrue(c.ventHits(body,start))
                assertFalse(c.ventHits(body,start+24))
                body.reset(x,c.y+90)
                assertFalse(c.ventHits(body,start+8))
            }
        }
        assertEquals(setOf(2,3,4,5),districts)
    }

    @Test fun wallJetsAndSpikesWarnFirstAndLeaveTheMiddleAndFloorClear() {
        val a = Atlas()
        val b = Runner(a)
        val sides = mutableSetOf<Int>()
        val zones = mutableSetOf<Int>()
        for (seed in 1..24) {
            a.generate(seed)
            for (c in a.cells) if (c.wallVent) {
                val side = c.ventSide.toInt()
                sides.add(side)
                zones.add(c.zone)
                val start = (0 until 128).single { c.erupting(it) }
                val face = if (side == Way.W) c.x+16 else c.x+304
                val dir = if (side == Way.W) 1 else -1
                val y = c.y+if (c.variant and 1 == 0) 84 else 144
                b.reset(face+dir*Runner.RADIUS,y-12)
                assertFalse(c.ventHits(b,start-1))
                assertTrue(c.ventHits(b,start))
                assertFalse(c.ventHits(b,start+24))
                b.reset(face+dir*48,y-12)
                assertFalse(c.ventHits(b,start))
                assertTrue(c.ventHits(b,start+8))
                b.reset(face+dir*60,y-12)
                assertFalse(c.ventHits(b,start+8))
                b.reset(face+dir*Runner.RADIUS,c.y+16)
                assertFalse(c.ventHits(b,start+8))
            }
        }
        assertEquals(setOf(Way.W,Way.E),sides)
        assertEquals(setOf(1,2,3,4,5),zones)
    }

    @Test fun monsterHitsAndBossTellsPlayOnceAndTheHitFollowsTheCrown() {
        val g = Astralia().apply { begin(1) }
        val c = g.world.cells.first { it.trial && it.zone == 1 }
        g.body.reset(c.centerX,c.y+16)
        g.update(idle)
        g.strike(1)
        assertTrue(AudioAssetId.sound("thud") in g.sounds())
        g.strike(1)
        assertFalse(AudioAssetId.sound("thud") in g.sounds())
        g.strike(g.fight.health)
        assertTrue(AudioAssetId.sound("crumble") in g.sounds())
        g.awaken(3)
        val boss = g.world.cells[g.world.lairs[3]]
        g.body.reset(boss.x+80,boss.y+16)
        g.update(idle)
        g.awaitArrival()
        var calls = 0
        repeat(30) {
            g.update(idle)
            calls += g.sounds().count { it == AudioAssetId.sound("roar") }
        }
        assertEquals(1,calls)
        g.strike(1,2)
        assertEquals(g.fight.hydra.x[2],g.impactX)
        assertEquals(g.fight.hydra.y[2],g.impactY)
        assertTrue(g.impactTicks > 0)
        g.body.gear = Gear.WARD
        g.grace = 0
        g.hostileHit(g.body.x,g.palm)
        assertTrue(AudioAssetId.sound("ward") in g.sounds())
        assertEquals(0,g.lostHearts)
    }
}
