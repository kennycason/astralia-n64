package game.astralia

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.test.*

class BelfryTest {
    private val idle = InputState()
    private val jump = InputState().apply { set(A) }

    @Test fun aShortTapIsUnchangedAndHoldingJumpOnlyBoostsTheGroundLaunch() {
        val map = Atlas().apply { generate(1) }
        val room = map.cells[map.lairs[1]]
        fun peak(gear: Int, hold: Int): Int {
            val body = Runner(map).apply {
                this.gear = gear
                reset(room.centerX,room.y+16)
            }
            var peak = 0
            repeat(125) { t ->
                body.step(0,false,false,t == 0,t < hold,false)
                peak = maxOf(peak,body.y-room.y-16)
                assertEquals(body.airJumps,body.remainingJumps)
            }
            assertTrue(body.grounded && !body.lifting)
            return peak
        }
        val gear = Gear.HIGH_JUMP or Gear.JETS or Gear.PINION
        for (ticks in 1..10) assertEquals(peak(0,ticks),peak(gear,ticks))
        assertEquals(111,peak(0,90))
        assertEquals(156,peak(gear,90))
        val b = Runner(map).apply { this.gear = gear; reset(room.centerX,room.y+16) }
        b.step(0,false,false,true,true,false)
        repeat(14) { b.step(0,false,false,false,true,false) }
        assertTrue(b.lifting)
        b.step(0,false,false,false,false,false)
        repeat(20) { t ->
            b.step(0,false,false,t == 0,true,false)
            assertFalse(b.lifting)
            assertEquals(1,b.remainingJumps)
        }
        assertEquals(Runner.JUMP-20*Runner.GRAVITY,b.vy)
    }

    @Test fun theFoundryGuardAndHighShelfBothMatterAndTheRewardOpensNoWingGates() {
        val g = Astralia()
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            g.owned = Relic.PLUME
            g.world.cells[g.world.lairs[0]].boss = false
            g.world.unlock(g.keys)
            val c = g.world.cells.single { it.item == Gear.HIGH_JUMP }
            assertTrue(c.belfry && c.sunblade && c.enemy && c.zone == 2)
            assertEquals(g.world.cells[g.world.entrances[2]].door+2*Atlas.COLS,c.id)
            g.body.reset(c.centerX,c.y+176)
            g.update(idle)
            assertEquals(0,g.gear)
            g.strike(g.fight.maximum)
            g.body.reset(c.centerX,c.y+16)
            repeat(95) { g.update(jump) }
            assertTrue(g.body.grounded)
            assertEquals(0,g.gear)
            g.body.gear = Gear.JETS
            g.world.unlock(g.keys)
            val exits = g.world.cells.map { it.exits }
            g.update(idle)
            repeat(105) { g.update(if (it == 39) idle else jump) }
            assertEquals(Gear.HIGH_JUMP or Gear.JETS,g.gear)
            assertEquals(1,g.body.airJumps)
            assertEquals("HIGH JUMP",g.pickupTitle)
            assertEquals(exits,g.world.cells.map { it.exits })
            assertEquals(c.y+176,g.body.y)
            g.update(InputState().apply { set(START) })
            assertSame(Item.HIGH_JUMP,g.inventory.current)
        }
    }

    @Test fun theFerryCarriesAnIdlePlayerBothWaysAndReleasesOnJumpOrDrop() {
        val a = Atlas().apply { generate(0x1af142); unlock(Doors.ALL) }
        val player = Runner(a)
        val c = a.cells.first { it.ferry }
        val deck = c.blocks[c.lift]
        player.reset(deck.left+64,deck.top)
        var left = deck.left
        var right = deck.left
        repeat(512) { t ->
            a.moveLifts(t,player)
            player.step(0,false,false,false,false,false)
            assertEquals(deck.left+64,player.x)
            assertEquals(deck.top,player.y)
            left = minOf(left,deck.left)
            right = maxOf(right,deck.left)
        }
        assertEquals(128,right-left)
        for (drop in listOf(false,true)) {
            player.reset(deck.left+64,deck.top)
            player.step(0,false,false,false,false,false)
            player.step(0,false,drop,true,true,false)
            val x = player.x
            repeat(8) { t ->
                a.moveLifts(t,player)
                player.step(0,false,false,false,true,false)
                assertEquals(x,player.x)
                assertEquals(drop,player.y < deck.top)
            }
        }
    }

    @Test fun theCrestShortcutWorksInBothDirections() {
        val a = Atlas().apply { generate(0x1af142); unlock(Doors.ALL) }
        val b = Runner(a)
        for (c in a.cells.filter { it.basin == 2 && it.lift < 0 }) {
            val x = c.x+c.summit
            for (gear in listOf(0,Gear.HIGH_JUMP)) {
                b.gear = gear
                b.reset(x,c.y+40)
                repeat(124) { b.step(0,false,false,it == 0,true,false) }
                assertEquals(c.y+if (gear == 0) 40 else 184,b.y)
                assertTrue(b.grounded)
            }
            b.step(0,false,true,true,true,false)
            repeat(70) { b.step(0,false,false,false,false,false) }
            assertEquals(c.y+40,b.y)
        }
    }

    @Test fun theSunbladeLocksAndReturnsEvenWhenFrostIsActive() {
        val a = Atlas().apply { generate(0x1af142) }
        val b = Runner(a)
        val fight = Patterns()
        val c = a.cells.single { it.belfry }
        for (frost in listOf(false,true)) {
            b.reset(c.x+60,c.y+16)
            fight.enter(c,b,31)
            var warned = 0
            var maximum = 0
            var turning = false
            var back = false
            repeat(180) {
                fight.update(c,b,frost)
                if (fight.warning > 0) {
                    warned++
                    assertEquals(c.x+60,fight.mark)
                    b.reset(c.x+260,c.y+16)
                }
                val shot = fight.petals[0]
                if (shot.life > 0) {
                    assertEquals(1,fight.petals.count { it.life > 0 })
                    maximum = maxOf(maximum,abs(shot.x-c.centerX))
                    if (shot.x == fight.mark && shot.y == fight.markY) turning = true
                    if (turning && shot.x > c.centerX-8) back = true
                }
            }
            assertEquals(34,warned)
            assertEquals(100,maximum)
            assertTrue(back)
            assertEquals(0,fight.petals[0].life)
        }
    }

    @Test fun newSpecialsHaveAVisibleTellAndAnEquipmentFreeDodge() {
        val a = Atlas().apply { generate(1) }
        val room = a.cells[a.lairs[3]]
        val h = GuardianHazard()
        val b = Runner(a)
        val r = RenderContext(512)
        for (special in listOf(GuardianAttack.SURF,GuardianAttack.ANTLERS,
                GuardianAttack.CANOPY,GuardianAttack.CHIMES,GuardianAttack.ECLIPSE)) {
            for (pos in listOf(23,320,617)) for (dodge in listOf(false,true)) {
                b.reset(room.x+pos,room.y+16)
                val at = if (special == GuardianAttack.ANTLERS)
                    b.x+if (pos < 320) 52 else -52 else b.x
                h.start(special,room,at,true)
                var hit = false
                repeat(special.windup+special.duration) { t ->
                    val crouch = special == GuardianAttack.ANTLERS || special == GuardianAttack.CANOPY
                    val move = special == GuardianAttack.ECLIPSE
                    val jump = dodge && !crouch && !move && t >= 23
                    val dir = if (dodge && move && abs(b.x-h.sidestepX()) > 5)
                        (h.sidestepX()-b.x).compareTo(0) else 0
                    b.step(dir,false,dodge && crouch,jump && t == 23,jump,false)
                    r.beginFrame(320,240,true)
                    h.draw(r,b.x,room.y+108)
                    if (t < special.windup) {
                        assertFalse(h.hits(b))
                        assertTrue(r.commandCount > 0)
                    }
                    assertEquals(0,r.droppedCommandCount)
                    if (h.hits(b)) hit = true
                    h.step()
                }
                assertEquals(!dodge,hit,"$special from $pos")
                assertNull(h.attack)
            }
        }
    }

    @Test fun secondPhasesAlternateSkillsAndFitBothRenderers() {
        val g = Astralia()
        val r = RenderContext(512)
        for (hard in listOf(false,true)) {
            val casts = mutableSetOf<GuardianAttack>()
            var highBeam = false
            for (z in 0..5) {
                g.begin(0x1af142,hard)
                g.owned = 31
                g.world.unlock(Doors.ALL)
                g.awaken(z)
                val c = g.world.cells[g.world.lairs[z]]
                g.body.reset(c.centerX,c.y+16)
                g.update(idle)
                g.awaitArrival()
                g.grace = 1800
                val f = g.fight
                if (z == 3) {
                    val h = f.hydra
                    assertTrue(h.hp.all { it == h.crownLife })
                    assertEquals(hard,h.crownLife > Hydra.CROWN_HP)
                    for (i in 0..2) g.strike(h.crownLife,i)
                    assertTrue(h.exposed)
                } else g.strike(f.maximum/2+1)
                repeat(1600) {
                    g.update(idle)
                    if (f.laser.remaining > 0 && f.laser.cue == "DUCK") highBeam = true
                    val kind = f.hazard.attack ?: return@repeat
                    assertTrue(f.petals.none { it.life > 0 })
                    if (f.hazard.live) casts.add(kind)
                    for (mesh in listOf(false,true)) {
                        r.beginFrame(320,240,mesh)
                        g.draw(r)
                        assertEquals(0,r.droppedCommandCount,"$kind frame $it")
                    }
                }
            }
            assertTrue(highBeam)
            assertEquals(GuardianAttack.entries.toSet(),casts)
        }
    }
}
