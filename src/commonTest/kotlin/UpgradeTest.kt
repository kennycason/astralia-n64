package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputState
import com.kengine.input.InputButton
import com.kengine.render.RenderContext
import kotlin.test.*

class UpgradeTest {
    private val idle = InputState()
    private val jump = InputState().apply { set(InputButton.A) }

    private fun Astra.take(item: Int) {
        val c = world.cells.single { it.item == item }
        body.reset(c.itemX,c.itemY-15)
        update(idle)
        assertEquals(0,c.item)
        assertEquals(item,gear and item)
    }

    @Test fun jetHintHasPriorityOverOptionalGoldCracks() {
        val g = Astra()
        g.begin(0x1af142)
        val chart = g.world.cells.first { it.zone == 0 && it.chart }
        g.body.reset(chart.centerX,chart.y+16)
        repeat(160) { g.update(idle) }
        val r = RenderContext(512)
        r.beginFrame(320,240)
        g.draw(r)
        assertTrue((0 until r.commandCount).any { r.commandText(it) == "JET WINGS   ONE FLOOR UP" })
    }

    @Test fun airPickupsStackInEitherOrderAndTheLanternUnlocksTheShaft() {
        val g = Astra()
        for (first in listOf(Gear.JETS,Gear.PINION)) {
            g.begin(0x1af142)
            g.awaken(0)
            val c = g.world.cells[g.world.lairs[0]]
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            g.awaitArrival()
            g.strike(g.fight.maximum)
            assertEquals(Relic.PLUME,g.owned)
            assertEquals(Doors.LANTERN,g.keys)
            for (n in 0..2) {
                if (n == 1) g.take(first)
                if (n == 2) g.take(Gear.JETS xor Gear.PINION xor first)
                val root = g.world.cells[g.world.start]
                g.body.reset(root.x+54,root.y+16)
                assertEquals(n,g.body.airJumps)
                g.update(jump)
                assertTrue(g.body.jumped)
                for (i in 1..3) {
                    g.update(idle)
                    g.update(jump)
                    assertEquals(i<=n,g.body.jumped)
                    assertEquals(maxOf(0,n-i),g.body.remainingJumps)
                }
                repeat(80) { g.update(idle) }
                assertTrue(g.body.grounded)
                assertEquals(n,g.body.remainingJumps)
            }
            g.begin(0x1af142)
            assertEquals(0,g.body.airJumps)
        }
    }

    @Test fun wingTrialsNeedTheClimbAndTheGuardBeforeAwardingGear() {
        val g = Astra()
        val drop = InputState().apply { set(InputButton.DOWN); set(InputButton.A) }
        for (first in listOf(Gear.JETS,Gear.PINION)) {
            g.begin(0x1af142)
            g.owned = 31
            g.world.unlock(Doors.ALL)
            val trials = g.world.cells.filter { it.wingGate > 0 && it.trail != Trail.RUNWAY }
            assertEquals(5,trials.size)
            for (wings in 0..2) {
                if (wings == 1) g.take(first)
                if (wings == 2) g.take(Gear.JETS xor Gear.PINION xor first)
                for (base in trials) {
                    val prize = g.world.cells[base.id+Atlas.COLS]
                    assertTrue(base.exits and Way.N != 0 && prize.exits and Way.S != 0)
                    assertFalse(base.blocks.take(base.count).any {
                        !it.oneWay && it.width == 320 && it.bottom == base.y+224
                    })
                    if (wings < base.wingGate) {
                        g.body.reset(base.centerX,base.y+16)
                        g.update(idle)
                        repeat(150) { t -> g.update(if (wings == 1 && t == 39) idle else jump) }
                        assertSame(base,g.here)
                        continue
                    }
                    if (wings > base.wingGate) continue
                    g.body.reset(base.centerX,base.y+16)
                    g.update(idle)
                    // Hold almost to the apex, release for a tick and jump again.
                    repeat(if (wings == 1) 135 else 175) { t ->
                        g.update(if (t%40 == 39 && t < wings*40) idle else jump)
                    }
                    if (wings == 1) {
                        assertEquals(base.y+176,g.body.y)
                        g.update(idle)
                        repeat(85) { g.update(jump) }
                    }
                    assertSame(prize,g.here)
                    assertTrue(g.body.grounded && prize.enemy)
                    val item = prize.item
                    val right = InputState().apply { set(InputButton.RIGHT) }
                    repeat(40) { g.update(right) }
                    assertTrue(kotlin.math.abs(g.body.x-prize.itemX) < 10)
                    assertTrue(item != 0 && g.gear and item == 0)
                    g.strike(g.fight.health)
                    g.update(idle)
                    assertEquals(item,g.gear and item)
                    assertEquals(0,prize.item)
                    assertFalse(prize.cache)
                    // Return to the middle, over the landing below the bridge.
                    val left = InputState().apply { set(InputButton.LEFT) }
                    repeat(45) { g.update(left) }
                    g.update(drop)
                    repeat(65) { g.update(idle) }
                    assertSame(base,g.here)
                }
            }
        }
    }

    @Test fun airPickupsAnnounceTheMoveAndHowToUseIt() {
        val r = RenderContext(512)
        for (keys in listOf(false,true)) {
            val g = Astra(keyboardHints=keys).apply { begin(1) }
            assertEquals(0,g.body.airJumps)
            for (item in listOf(Gear.JETS,Gear.PINION)) {
                g.take(item)
                r.beginFrame(320,240,!keys)
                g.draw(r)
                val labels = (0 until r.commandCount).map { r.commandText(it) }
                assertTrue((if (item == Gear.JETS) "JET WINGS ACQUIRED" else "PINION ACQUIRED") in labels)
                assertTrue((if (item == Gear.JETS) "DOUBLE JUMP" else "TRIPLE JUMP") in labels)
                assertTrue((if (keys) "PRESS SPACE AGAIN IN THE AIR" else "PRESS A AGAIN IN THE AIR") in labels)
                assertEquals(0,r.droppedCommandCount)
                repeat(210) { g.update(idle) }
                assertEquals(0,g.pickupTicks)
            }
        }
    }

    private fun storedBurst(): Astra {
        val g = Astra().apply { begin(1) }
        g.body.gear = Gear.BOOSTER
        val run = InputState().apply { set(InputButton.RIGHT); set(InputButton.Z) }
        repeat(95) { g.update(run) }
        g.update(InputState().apply { set(InputButton.DOWN) })
        assertEquals(210,g.body.bank)
        return g
    }

    @Test fun storedChargeSurvivesDoorAndUpWithRStillLaunches() {
        val g = storedBurst()
        val door = g.world.cells[g.world.entrances[0]]
        val b = g.body
        b.translate(door.centerX-b.x,door.y+16-b.y)
        g.update(idle)
        assertTrue(g.nearDoor)
        g.timer = 0
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        assertTrue((0 until r.commandCount).any { r.commandText(it) == g.doorHint(door) })
        val remaining = b.bank
        assertTrue(remaining > 0)
        val up = InputState().apply { set(InputButton.UP) }
        g.update(up)
        assertEquals(Doors.DURATION,g.crossing)
        repeat(Doors.DURATION) { g.update(up) }
        assertEquals(door.door,g.here.id)
        assertEquals(remaining,b.bank)
        g.update(idle)
        up.set(InputButton.R)
        g.update(up)
        assertEquals(0,g.crossing)
        assertTrue(b.burst > 0 && b.vy > 0 && b.bank == 0)
    }

    @Test fun jumpAndSteerWithAStoredBurstThenLaunchAlongTheStick() {
        val g = storedBurst()
        val pad = InputState().apply { set(InputButton.A); set(InputButton.LEFT) }
        g.update(pad)
        assertTrue(g.body.jumped)
        repeat(10) { g.update(pad) }
        assertFalse(g.body.grounded)
        assertEquals(0,g.body.burst)
        assertEquals(199,g.body.bank)
        pad.reset()
        pad.setLeftStick(800,600)
        g.update(pad)
        assertEquals(204,g.burstAim.x)
        assertEquals(153,g.burstAim.y)
        pad.set(InputButton.R)
        g.update(pad)
        assertEquals(0,g.body.bank)
        assertEquals(25,g.body.burst)
        assertEquals(2040,g.body.vx)
        assertEquals(1530,g.body.vy)
        assertFalse(g.aim.planted)
    }

    @Test fun directionalRWhileRunningLaunchesStoredAndLiveCharges() {
        val pad = InputState().apply { set(InputButton.R); set(InputButton.Z); set(InputButton.LEFT) }
        val g = storedBurst()
        g.update(pad)
        assertEquals(25,g.body.burst)
        assertEquals(-2560,g.body.vx)
        assertEquals(0,g.body.bank)
        g.begin(1)
        g.body.gear = Gear.BOOSTER
        pad.reset()
        pad.set(InputButton.Z)
        pad.set(InputButton.RIGHT)
        repeat(95) { g.update(pad) }
        assertTrue(g.body.boosted)
        pad.set(InputButton.R)
        g.update(pad)
        assertEquals(25,g.body.burst)
        assertEquals(2560,g.body.vx)
    }

    @Test fun neutralRBeforeMovingStillStrafesWithoutSpendingTheBank() {
        val g = storedBurst()
        val pad = InputState().apply { set(InputButton.R); set(InputButton.Z) }
        g.update(pad)
        pad.set(InputButton.LEFT)
        repeat(15) { g.update(pad) }
        assertTrue(g.aim.locked && !g.aim.planted && g.body.vx < 0)
        assertTrue(g.body.bank > 0 && g.body.burst == 0)
    }

    @Test fun neutralShoulderStillAimsAndDownwardBurstsNeedAir() {
        val g = storedBurst()
        g.body.gear = g.gear or Gear.LANCE
        val pad = InputState().apply { set(InputButton.R); setLeftStick(50,-60) }
        g.update(pad)
        pad.setLeftStick(-1000,0)
        repeat(Bolt.CHARGE) { g.update(pad) }
        assertTrue(g.aim.locked && g.aim.planted && g.body.bank > 0)
        assertEquals(-256,g.aim.x)
        assertEquals(Bolt.CHARGE,g.chargeTicks)
        pad.reset()
        pad.set(InputButton.DOWN)
        g.update(pad)
        pad.set(InputButton.R)
        g.update(pad)
        assertTrue(g.body.bank > 0)
        repeat(15) { g.update(jump) }
        g.update(pad)
        assertEquals(-2560,g.body.vy)
        assertEquals(0,g.body.vx)
        assertEquals(0,g.body.bank)
    }

    @Test fun storingAgainRefreshesTheWholeCoilCharge() {
        val g = Astra().apply { begin(1) }
        g.body.gear = Gear.BOOSTER or Gear.COIL
        val run = InputState().apply { set(InputButton.RIGHT); set(InputButton.Z) }
        val down = InputState().apply { set(InputButton.DOWN) }
        repeat(2) {
            repeat(82) { g.update(run) }
            g.update(down)
            assertEquals(360,g.body.bank)
        }
    }

    @Test fun aHeldDropCannotEnterBreakerClimbsFromAbove() {
        val a = Atlas()
        val runner = Runner(a).apply { gear = Gear.BOOSTER or Gear.JETS or Gear.PINION or Gear.SLIDE }
        for (seed in listOf(1,42,0x1af142,Atlas.MAX_SEED)) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            for (base in a.cells.filter { it.trail == Trail.BREACH }) {
                val prize = a.cells[base.id+Atlas.COLS]
                // Start a fall over the full width, even if the cell above
                // the roof contains no floor of its own.
                for (u in listOf(32,160,288)) {
                    runner.reset(prize.x+u,prize.y+288)
                    repeat(60) { runner.step(0,false,true,false,true,false) }
                    assertTrue(runner.y >= prize.y+240)
                }
                val d = if (base.cracks == Way.W) 1 else -1
                val approach = a.cells[base.id-d]
                assertTrue(a.gearWall(approach,if (d > 0) Way.E else Way.W))
                runner.reset(approach.centerX-134*d,approach.y+16)
                repeat(100) { runner.step(d,true,false,false,false,false) }
                assertSame(approach,a.cell(runner.x,runner.y))
                assertEquals(Way.N,base.exits)
            }
        }
    }

    @Test fun neitherBoostNorStoredBurstBreaksAGoldWallWithoutBreaker() {
        val g = Astra()
        val run = InputState().apply { set(InputButton.RIGHT); set(InputButton.Z) }
        val down = InputState().apply { set(InputButton.DOWN) }
        val launch = InputState().apply { set(InputButton.RIGHT); set(InputButton.R) }
        for (burst in listOf(false,true)) for (learned in listOf(false,true)) {
            g.begin(0x1af142)
            g.take(Gear.BOOSTER)
            if (learned) g.take(Gear.BREAKER)
            val c = g.world.cells.first { it.zone == 0 && it.cracks and Way.E != 0 }
            g.body.reset(c.x+26,c.y+16)
            repeat(67) { g.update(run) }
            assertTrue(g.body.boosted)
            if (burst) {
                g.update(down)
                assertTrue(g.body.bank > 0)
                g.update(launch)
                assertTrue(g.body.burst > 0)
            }
            repeat(24) { g.update(run) }
            assertEquals(learned,c.exits and Way.E != 0)
            assertEquals(learned,g.body.x > c.x+320)
            assertEquals(learned,g.breachTicks > 0)
        }
    }

    @Test fun kineticCutsTheChargeInHalfAndDoesNotGrantBreaker() {
        val g = Astra()
        g.begin(70)
        g.take(Gear.BOOSTER)
        val root = g.world.cells[g.world.start]
        val run = InputState().apply { set(InputButton.RIGHT); set(InputButton.Z) }
        fun charge(): Int {
            g.body.reset(root.x+26,root.y+16)
            var ticks = 0
            while (!g.body.boosted && ticks < 95) {
                g.update(run)
                if (g.body.speedTicks > 0) ticks++
            }
            return ticks
        }
        assertEquals(24,charge())
        g.take(Gear.KINETIC)
        assertEquals(12,charge())
        assertFalse(g.body.hasBreaker)
    }

    @Test fun featuresStayAwayFromEntrancesAndWarnBeforeHitting() {
        val a = Atlas()
        val b = Runner(a)
        val seen = mutableSetOf<Int>()
        for (seed in 1..20) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            for (c in a.cells) if (c.feature) {
                assertTrue(c.door < 0 && c.shortcutWalls == 0 && c.item == 0 && c.lair < 0)
                if (!seen.add(c.zone)) continue
                b.reset(c.x+72,c.y+16)
                val t = 256-((c.id*31) and 255)
                when (c.zone) {
                    2 -> {
                        assertFalse(c.hazardHits(b,t+45))
                        assertTrue(c.hazardHits(b,t+64))
                        b.reset(c.x+72,c.y+96)
                        assertFalse(c.hazardHits(b,t+64))
                    }
                    5 -> {
                        assertFalse(c.hazardHits(b,t+55))
                        assertTrue(c.hazardHits(b,t+89))
                    }
                    3 -> {
                        assertFalse(c.hazardHits(b,t))
                        assertTrue(c.hazardHits(b,t+112))
                    }
                    1,4 -> {
                        assertTrue(c.lift >= 0)
                        val deck = c.blocks[c.lift]
                        b.reset(c.centerX,deck.top)
                        var low = deck.top
                        var high = deck.top
                        repeat(256) {
                            a.moveLifts(it,b)
                            low = minOf(low,deck.top)
                            high = maxOf(high,deck.top)
                            assertEquals(deck.top,b.y)
                        }
                        assertTrue(high-low >= 50)
                    }
                }
            }
        }
        assertEquals(6,seen.size)
    }

    @Test fun lateRouteIncreasesPressureAndEveryHunterAttacks() {
        val a = Atlas().apply { generate(0x1af142) }
        val p = Patterns()
        val b = Runner(a)
        for (z in 0..5) {
            val c = a.cells.first { it.zone == z && it.enemy && it.mutation }
            b.reset(c.centerX-85,c.y+16)
            p.enter(c,b)
            val hp = p.maximum
            val early = p.pressure
            p.enter(c,b,if (z == 3) 31 else 15)
            if (z in 1..2 || z >= 4) {
                assertTrue(p.pressure > early)
                assertTrue(p.maximum > hp)
            }
            var volleys = 0
            repeat(320) {
                p.update(c,b,false)
                if (p.petals.any { it.life == 194 }) volleys++
            }
            assertTrue(volleys >= 2,"zone $z")
        }
    }

    @Test fun sixScoresKeepPlayingAcrossBarsAndReturnToDrift() {
        val audio = AudioContext(16)
        val g = Astra()
        val drift = AudioAssetId.music("drift")
        g.audio(audio)
        assertEquals(drift,audio.commandField(0,1))
        assertEquals(176,audio.commandField(0,2))
        g.begin(0x1af142)
        val arrangements = mutableSetOf<List<Int>>()
        for (z in 0..5) {
            val c = g.world.cells.first { it.zone == z && !it.interior && !it.enemy && it.lair < 0 }
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            val notes = mutableListOf<Int>()
            val opening = mutableSetOf<Int>()
            val chords = mutableSetOf<Int>()
            repeat(3200) {
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
                for (i in 0 until audio.commandCount) {
                    val id = audio.commandField(i,1)
                    if (id == drift) {
                        assertTrue(z == 0 && it < 28 && audio.commandField(i,2) < 176)
                        continue
                    }
                    if (audio.commandField(i,0) == AudioCommandType.PLAY_SOUND) {
                        notes.add(id)
                        if (it < 28+2*112) opening.add(id)
                    }
                    else chords.add(id)
                }
            }
            assertTrue(chords.size >= 4 && notes.size >= 32)
            for (voice in listOf("low","accent","high")) {
                val id = AudioAssetId.sound("$voice$z")
                assertTrue(id in opening && notes.count { it == id } >= 2,"$voice in zone $z")
            }
            assertTrue(arrangements.add(notes))
        }
        g.title = true
        repeat(12+28) {
            audio.beginFrame()
            g.audio(audio)
            if (audio.commandCount > 0 && audio.commandField(0,1) == drift) {
                assertEquals(0,(1+6*3200+it)%28)
                assertEquals(176,audio.commandField(0,2))
                return
            }
        }
        fail("The title score did not resume after the fade")
    }

    @Test fun everyChordChangeLeavesTimeForTheMixerToReachSilence() {
        val audio = AudioContext(16)
        val g = Astra().apply { begin(1) }
        var playing = 0
        var gain = 0
        var silent = 0
        var changes = 0
        repeat(7200) { t ->
            if (t == 2017 || t == 5921) g.title = true
            if (t == 2093 || t == 6038) g.begin(1)
            audio.beginFrame()
            g.audio(audio)
            for (i in 0 until audio.commandCount) {
                if (audio.commandField(i,0) != AudioCommandType.LOOP_MUSIC) continue
                val next = audio.commandField(i,1)
                if (playing != 0 && playing != next) {
                    assertTrue(silent >= 6,"Only $silent quiet ticks before change at $t")
                    changes++
                }
                playing = next
                gain = audio.commandField(i,2)
            }
            silent = if (gain == 0) silent+1 else 0
        }
        assertTrue(changes > 30)
    }
}
