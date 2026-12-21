package game.astralia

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

    private fun Astralia.take(item: Int) {
        val c = world.cells.single { it.item == item }
        body.reset(c.itemX,c.itemY-15)
        update(idle)
        assertEquals(0,c.item)
        assertEquals(item,gear and item)
    }

    @Test fun jetHintHasPriorityOverOptionalGoldCracks() {
        val g = Astralia()
        g.begin(0x1af142)
        val chart = g.world.cells.first { it.zone == 0 && it.chart }
        g.body.reset(chart.centerX,chart.y+16)
        repeat(160) { g.update(idle) }
        val r = RenderContext(512)
        r.beginFrame(320,240)
        g.draw(r)
        assertTrue((0 until r.commandCount).any { r.commandText(it) == "JET WINGS   ONE FLOOR UP" })
    }

    @Test fun airPickupsStackInEitherOrderAndPlumeOnlyOpensTheFrontiers() {
        val g = Astralia()
        for (first in listOf(Gear.JETS,Gear.PINION)) {
            g.begin(0x1af142)
            val c = g.world.cells[g.world.lairs[0]]
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            g.strike(g.fight.maximum)
            assertEquals(Relic.PLUME,g.owned)
            assertTrue(g.world.accessible(1,g.owned) && g.world.accessible(2,g.owned))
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

    @Test fun neitherBoostNorStoredBurstBreaksAGoldWallWithoutBreaker() {
        val g = Astralia()
        val run = InputState().apply { set(InputButton.RIGHT); set(InputButton.Z) }
        val down = InputState().apply { set(InputButton.DOWN) }
        val launch = InputState().apply { set(InputButton.RIGHT); set(InputButton.A) }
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
        val g = Astralia()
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
            a.unlock(31)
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
        val g = Astralia()
        val drift = AudioAssetId.music("drift")
        g.audio(audio)
        assertEquals(drift,audio.commandField(0,1))
        assertEquals(106,audio.commandField(0,2))
        g.begin(0x1af142)
        val arrangements = mutableSetOf<List<Int>>()
        for (z in 0..5) {
            val c = g.world.cells.first { it.zone == z && !it.interior && !it.enemy && it.lair < 0 }
            g.body.reset(c.centerX,c.y+16)
            g.update(idle)
            val notes = mutableListOf<Int>()
            val chords = mutableSetOf<Int>()
            repeat(3200) {
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
                for (i in 0 until audio.commandCount) {
                    val id = audio.commandField(i,1)
                    assertNotEquals(drift,id)
                    if (audio.commandField(i,0) == AudioCommandType.PLAY_SOUND) notes.add(id)
                    else chords.add(id)
                }
            }
            assertTrue(chords.size >= 4 && notes.size >= 32)
            assertTrue(arrangements.add(notes))
        }
        g.title = true
        audio.beginFrame()
        g.audio(audio)
        assertEquals(drift,audio.commandField(0,1))
        assertEquals(106,audio.commandField(0,2))
    }
}
