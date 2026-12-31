package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

// Isolated combat checks start after the real gate animation.
internal fun Astra.awaitArrival() {
    assertTrue(inBattle)
    val idle = InputState()
    repeat(arrivalTicks) { update(idle) }
    assertEquals(0,arrivalTicks)
}

class EncounterTest {
    private val idle = InputState()

    @Test fun theLanternNeedsFourClimbsButNoGear() {
        val g = Astra()
        val pad = InputState()
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            g.awaken(0)
            val arena = g.world.cells[g.world.lairs[0]]
            pad.reset()
            pad.set(InputButton.RIGHT)
            pad.set(InputButton.Z)
            repeat(520) { g.update(pad) }
            assertFalse(g.inBattle)
            assertEquals(g.world.ascent,g.here.id)
            assertEquals(0,g.gear)
            var t = 0
            while (!g.inBattle && t < 3400) {
                pad.reset()
                g.followLanternRoute(pad,t++)
                g.update(pad)
            }
            assertSame(arena,g.target,"seed $seed cell ${g.here.id} at ${g.body.x},${g.body.y}")
            assertEquals(0,g.gear)
            assertEquals(42,g.fight.health)
        }
    }

    @Test fun guardianLifeStillScalesWithTheRoute() {
        val a = Atlas().apply { generate(1) }
        val b = Runner(a)
        val f = Patterns()
        val early = intArrayOf(42,90,96,324,180,186)
        val later = intArrayOf(42,114,120,324,216,222)
        for (z in 0..5) {
            val c = a.cells[a.lairs[z]]
            f.enter(c,b)
            assertEquals(early[z],f.maximum)
            f.enter(c,b,if (z in 1..2) 7 else 15)
            assertEquals(later[z],f.maximum)
        }
    }

    @Test fun oneJumpAndDigitalAimCanClearTheLanternWithoutTakingAHit() {
        val g = Astra()
        val pad = InputState()
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) {
            g.begin(seed)
            g.awaken(0)
            var t = 0
            while (!g.inBattle && t < 3400) {
                pad.reset()
                g.followLanternRoute(pad,t++)
                g.update(pad)
            }
            assertTrue(g.inBattle && g.gear == 0)
            g.awaitArrival()
            val entryHealth = g.health
            var sawSweep = false
            var sawColumn = false
            var elapsed = 0
            while (g.inBattle && elapsed < 1500) {
                val laser = g.fight.laser
                pad.reset()
                if (laser.vertical && laser.remaining > Laser.LIVE+17) {
                    sawColumn = true
                    pad.set(InputButton.RIGHT)
                } else {
                    // Observe a full cycle before finishing the fight.
                    pad.set(InputButton.B,sawColumn || g.fight.health > 26)
                    pad.set(InputButton.R,g.fight.y > g.palm+31)
                    pad.set(InputButton.UP,g.fight.y > g.palm+31)
                    pad.set(InputButton.RIGHT,g.fight.y > g.palm+31)
                }
                val sweep = !laser.vertical && laser.remaining in 1..Laser.LIVE+20
                if (sweep) sawSweep = true
                pad.set(InputButton.A,sweep || g.fight.phaseTicks == 0 && (g.fight.patternTick%540 in 78..119 || g.fight.patternTick%540 in 322..363))
                g.update(pad)
                assertEquals(if (g.inBattle) entryHealth else g.capacity,g.health,"seed $seed frame $elapsed")
                elapsed++
            }
            assertTrue(sawSweep && sawColumn)
            assertEquals(Relic.PLUME,g.owned)
        }
    }

    @Test fun ordinaryBossMovementCannotHurtThePlayerOnContact() {
        val g = Astra().apply { begin(1) }
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        g.body.reset(c.x+80,c.y+16)
        g.update(idle)
        g.awaitArrival()
        g.grace = 0
        repeat(30) {
            // Keep overlapping the moving eye before its first projectile.
            g.body.reset(g.fight.x,g.fight.y-18)
            g.update(idle)
            assertEquals(g.capacity,g.health)
        }
    }

    @Test fun arenaShaftsCloseInBothDirectionsAndReopenWithTheirOriginalLinks() {
        val a = Atlas()
        val b = Runner(a).apply { gear = Gear.JETS or Gear.PINION }
        var shafts = 0
        for (seed in listOf(1,0x1af142,Atlas.MAX_SEED)) {
            a.generate(seed)
            val arena = a.cells[a.lairs[1]]
            val above = a.cells[arena.id+Atlas.COLS]
            val below = a.cells[arena.id+1-Atlas.COLS]
            above.zone = arena.zone
            below.zone = arena.zone
            above.links = Way.S
            below.links = Way.N
            arena.links = arena.links or Way.N
            a.cells[arena.id+1].links = a.cells[arena.id+1].links or Way.S
            a.unlock(Doors.ALL)
            val original = a.cells.map { it.exits }
            for (id in a.lairs) {
                val west = a.cells[id]
                a.sealArena(west)
                for (i in 0..1) {
                    val c = a.cells[id+i]
                    val seam = if (i == 0) Way.E else Way.W
                    assertEquals(seam,c.exits)
                    assertEquals(original[c.id] and seam.inv(),c.gates)
                    if (c.gates and (Way.N or Way.S) == 0) continue
                    shafts = shafts or c.gates
                    b.reset(c.centerX,c.y+16)
                    repeat(160) { t ->
                        val jump = t == 1 || t == 45 || t == 90
                        b.step(0,false,t == 1,jump,true,false)
                        assertTrue(b.y in c.y+16..c.y+224-Runner.HEIGHT)
                    }
                }
                a.unlock(Doors.ALL)
                assertEquals(original,a.cells.map { it.exits })
                assertTrue(a.cells.all { it.gates == 0 })
            }
        }
        assertTrue(shafts and Way.N != 0 && shafts and Way.S != 0)
    }

    @Test fun theLanternShowsNameAndProportionalMeterWithoutNumbers() {
        val g = Astra().apply { begin(1) }
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        g.body.reset(c.x+80,c.y+16)
        g.update(idle)
        g.awaitArrival()
        val r = RenderContext(512)
        for (hp in listOf(42,35,9,1)) {
            if (hp < g.fight.health) g.strike(g.fight.health-hp)
            r.beginFrame(320,240,true)
            g.draw(r)
            val text = (0 until r.commandCount).joinToString("") { r.commandText(it) }
            assertTrue("THE LANTERN" in text)
            assertFalse("/" in text)
            assertTrue((0 until r.commandCount).any {
                r.commandField(it,1) == 77 && r.commandField(it,2) == 224 &&
                    r.commandField(it,3) == 166*hp/42 && r.commandField(it,5) == if (hp <= 21) PINK else GOLD
            })
        }
    }

    @Test fun firingUpTheShaftWoundsTheVisibleSentryBeforeEntry() {
        val g = Astra().apply { begin(1) }
        g.owned = Relic.PLUME
        g.world.cells[g.world.lairs[0]].boss = false
        g.world.unlock(g.keys)
        val root = g.world.cells[g.world.junction]
        val upper = g.world.cells[root.id+Atlas.COLS]
        upper.enemy = true
        upper.variant = 5-upper.id%5
        assertTrue(upper.sentry)
        val x = upper.centerX
        g.body.reset(x,root.y+176)
        g.cameraX = x
        g.cameraY = upper.y+10
        g.window.update(g.world,root,g.cameraX,g.cameraY)
        assertTrue(g.window.shows(upper))
        val pad = InputState().apply { set(InputButton.UP); set(InputButton.B) }
        g.update(pad)
        repeat(15) { g.update(idle) }
        assertSame(root,g.target)
        assertEquals(1,upper.wounds)
        assertTrue(g.impactTicks > 0)
        g.body.reset(x,upper.y+16)
        g.update(idle)
        assertSame(upper,g.target)
        assertEquals(g.fight.maximum-1,g.fight.health)
        g.strike(1)
        g.body.reset(x,root.y+176)
        g.update(idle)
        g.health--
        g.owned = Relic.BLOOM
        g.fight.emit(x,root.y+100,0,0)
        val shot = Bolt()
        shot.fire(x,upper.y-8,0,256,Relic.PRISM)
        repeat(16) { shot.advance(g) }
        assertFalse(upper.enemy)
        assertTrue(upper.cache)
        assertSame(root,g.target)
        assertTrue(g.fight.petals.any { it.life != 0 })
        g.begin(1)
        assertEquals(0,upper.wounds)
    }

    @Test fun wallsAndClosedPassagesStillBlockDistantShots() {
        val g = Astra().apply { begin(1) }
        g.owned = Relic.PLUME
        g.world.cells[g.world.lairs[0]].boss = false
        g.world.unlock(g.keys)
        val root = g.world.cells[g.world.junction]
        val upper = g.world.cells[root.id+Atlas.COLS]
        upper.enemy = true
        val shot = Bolt()
        root.exits = root.exits and Way.N.inv()
        shot.fire(root.centerX,upper.y-5,0,256,0)
        shot.advance(g)
        assertEquals(0,shot.life)
        root.exits = root.exits or Way.N
        shot.fire(root.x+64,upper.y-5,0,256,0)
        shot.advance(g)
        assertEquals(0,shot.life)
        assertEquals(0,upper.wounds)
    }

    @Test fun shotsCannotLeaveThroughTheSealedArenaEntrance() {
        val g = Astra().apply { begin(1) }
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        val west = g.world.cells[c.id-1]
        assertTrue(c.exits and Way.W != 0)
        west.enemy = true
        g.body.reset(c.x+80,c.y+16)
        g.update(idle)
        g.awaitArrival()
        val shot = Bolt()
        shot.fire(c.x+2,g.enemyY(west),-256,0,0,charged=true)
        repeat(35) { shot.advance(g) }
        assertTrue(west.enemy)
        assertEquals(0,shot.life)
        assertSame(c,g.target)
        assertEquals(g.fight.maximum,g.fight.health)
        assertTrue(g.inBattle)
    }

    @Test fun geyserWarningsAllowMovementBeforeTheDamageWindow() {
        val g = Astra().apply { begin(1) }
        g.awaken(1)
        val c = g.world.cells[g.world.lairs[1]]
        g.body.reset(c.x+160,c.y+16)
        g.update(idle)
        g.awaitArrival()
        g.grace = 0
        val hazard = g.fight.hazard
        repeat(12) { g.update(idle) }
        assertEquals(GuardianAttack.GEYSERS,hazard.attack)
        repeat(GuardianAttack.GEYSERS.windup-1) { g.update(idle) }
        assertEquals(g.capacity,g.health)
        g.update(idle)
        assertTrue(hazard.live)
        assertEquals(g.capacity-1,g.health)
        g.body.reset(c.x+211,c.y+16)
        assertFalse(hazard.hits(g.body))
        repeat(GuardianAttack.GEYSERS.duration) { g.update(idle) }
        assertFalse(hazard.live)
        g.strike(g.fight.maximum)
        assertNull(hazard.attack)
    }

    @Test fun guardiansSignalEachCycleAndLeaveOpenSpaceInBothPhases() {
        val a = Atlas().apply { generate(1) }
        val b = Runner(a)
        val f = Patterns()
        for (z in 0..5) for (late in listOf(false,true)) {
            val c = a.cells[a.lairs[z]]
            b.reset(c.x+80,c.y+16)
            f.enter(c,b,31)
            if (late) {
                f.health = f.maximum/2
                if (z == 3) for (head in 0..2) f.hydra.damage(head,99)
            }
            var cues = 0
            var peak = 0
            var quiet = 0
            var casts = 0
            var marked = false
            var attacks = 0
            repeat(1440) {
                f.update(c,b,true)
                val active = f.petals.count { it.life > 0 }
                if (f.laser.remaining > 0) assertEquals(0,active,"zone $z at ${f.time}")
                if (f.warning > 0) marked = true
                if (f.bodyAttack) {
                    assertTrue(marked)
                    attacks++
                } else if (f.warning == 0) marked = false
                if (f.warning > 0 || f.windup > 0 || f.hydra.windup.any { it > 0 } ||
                    f.laser.remaining > Laser.LIVE || f.hazard.attack != null && !f.hazard.live) cues++
                if (active == 0 && !f.laser.live && !f.hazard.live) quiet++
                if (f.laser.remaining == Laser.LIVE || f.hazard.age == f.hazard.attack?.windup) casts++
                peak = maxOf(peak,active)
                assertTrue(f.hydra.windup.count { it > 0 } <= 1)
            }
            assertTrue(cues >= 100,"zone $z late $late cues $cues")
            assertTrue(peak in 1..6,"zone $z late $late peak $peak")
            assertTrue(quiet >= 60,"zone $z late $late quiet $quiet")
            assertEquals(z == 2 || z == 5,attacks > 0)
            assertTrue(casts >= if (z == 0 || z == 2 || z == 3) 2 else 4,"zone $z casts $casts")
        }
    }

    @Test fun anOrdinaryJumpClearsTheLanternBeam() {
        for (jump in listOf(false,true)) {
            val g = Astra().apply { begin(1) }
            g.awaken(0)
            val c = g.world.cells[g.world.lairs[0]]
            g.body.reset(c.x+80,c.y+16)
            // Isolate the low beam from the opening aimed shot.
            g.grace = 210
            g.update(idle)
            g.awaitArrival()
            repeat(201) { g.update(idle) }
            assertEquals(Laser.LIVE+20,g.fight.laser.remaining)
            val pad = InputState().apply { set(InputButton.A,jump) }
            repeat(35) { g.update(pad) }
            assertFalse(g.fight.laser.live)
            assertEquals(if (jump) g.capacity else g.capacity-1,g.health)
        }
    }

    @Test fun guardianBurstsStayAtTheLastHitAndLeaveTheGatesOpen() {
        val g = Astra()
        val r = RenderContext(512)
        val pause = InputState().apply { set(InputButton.START) }
        val colors = mutableSetOf<Int>()
        for (z in listOf(0,1,2,4,5)) {
            g.begin(1)
            g.awaken(z)
            val c = g.world.cells[g.world.lairs[z]]
            g.body.reset(c.x+420,c.y+16)
            g.cameraX = c.x+360
            g.cameraY = c.y+109
            g.update(idle)
            g.awaitArrival()
            val x = g.fight.x
            val y = g.fight.y
            g.strike(g.fight.maximum)
            assertFalse(g.inBattle || g.complete)
            assertEquals(0,c.gates)
            val burst = g.guardianBurst
            assertTrue(colors.add(Atlas.colors[burst.zone]))
            g.update(pause)
            g.update(idle)
            g.update(pause)
            repeat(GuardianBurst.END) { t ->
                assertEquals(t,burst.age)
                assertEquals(x,burst.x)
                assertEquals(y,burst.y)
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                }
                g.update(idle)
            }
            r.beginFrame(320,240,true)
            burst.draw(r,g)
            assertEquals(0,r.commandCount)
        }
    }

    @Test fun exposedEyeWeavesAndAlternatesDodgesWithFullWarnings() {
        val a = Atlas().apply { generate(42) }
        val c = a.cells[a.lairs[3]]
        val body = Runner(a).apply { reset(c.centerX,c.y+16) }
        val p = Patterns()
        p.enter(c,body,31)
        for (i in 0..2) p.hydra.damage(i,Hydra.CROWN_HP)
        p.health = Hydra.CORE_HP
        val cues = mutableListOf<String>()
        var lo = p.x
        var hi = p.x
        var rests = 0
        repeat(2*(200+3*p.restTicks)) {
            val x = p.x
            val y = p.y
            p.update(c,body,true)
            assertTrue(kotlin.math.abs(x-p.x) <= 3 && kotlin.math.abs(y-p.y) <= 3)
            hi = maxOf(hi,p.x)
            lo = minOf(lo,p.x)
            if (p.recovery == p.restTicks) rests++
            val attack = p.hazard.attack
            if (attack != null && p.hazard.age == 0) cues.add(attack.cue)
            if (p.laser.remaining == Laser.WARNING+Laser.LIVE) cues.add(p.laser.cue)
            if (attack != null || p.laser.remaining > 0) assertTrue(p.petals.none { it.life > 0 })
            if (attack != null) assertEquals(0,p.laser.remaining)
        }
        assertEquals(listOf("JUMP THE RING","STEP ASIDE","FIND THE GAP","DUCK"),cues)
        assertEquals(6,rests)
        assertTrue(hi-lo >= 100)
    }

    @Test fun irisBreaksApartInTheEastHalfThenRevealsTheSky() {
        val g = Astra().apply { begin(1) }
        g.openDeep()
        val c = g.world.cells[g.world.lairs[3]]
        g.body.gear = Gear.ECHO
        g.body.reset(c.x+420,c.y+16)
        g.cameraX = g.body.x
        g.cameraY = c.y+106
        g.update(idle)
        g.awaitArrival()
        for (i in 0..2) g.strike(99,i)
        val x = g.fight.x
        g.strike(Hydra.CORE_HP,Hydra.CORE)
        assertFalse(g.complete)
        assertTrue(g.world.ascended)
        assertEquals(-1,c.door)
        assertTrue(g.world.skyThreshold(g.world.cells[c.id+1]))
        assertEquals(x,g.fight.x)
        val r = RenderContext(512)
        val audio = AudioContext(16)
        val lines = mutableSetOf<String>()
        repeat(Finale.IRIS+Empyrean.RELEASE+Finale.REST+2) {
            if (it == Finale.IRIS) {
                assertEquals(0,g.irisFall)
                assertEquals("SIXTH CRYSTAL",g.pickupTitle)
                g.visitWitness()
                g.strike(g.fight.health)
            }
            if (it == Finale.IRIS+Empyrean.RELEASE) g.chooseHome()
            for (mesh in listOf(false,true)) {
                r.beginFrame(320,240,mesh)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                for (i in 0 until r.commandCount) lines.add(r.commandText(i))
            }
            audio.beginFrame()
            g.audio(audio)
            assertEquals(0,audio.droppedCommandCount)
            g.update(idle)
        }
        assertFalse("RELEASE B" in lines)
        assertFalse("NOTHING AND EVERYTHING" in lines)
        assertTrue("I HAVE SEEN ENOUGH." in lines)
        assertTrue("LET US GO HOME. I WILL MAKE TEA FOR TWO." in lines)
        assertTrue("START   RETURN TO TITLE" in lines)
        g.update(InputState().apply { set(InputButton.START) })
        assertTrue(g.title)
        assertEquals(0,g.endingTick)
    }

    @Test fun bellWardenAddsAFillWithoutMovingTheKickOrCrowdingOutCombat() {
        val g = Astra().apply { begin(0x1af142) }
        g.awaken(5)
        val arena = g.world.cells[g.world.lairs[5]]
        g.body.reset(arena.x+80,arena.y+16)
        g.update(idle)
        g.awaitArrival()
        val drums = List(3) { AudioAssetId.sound("drum$it") }
        val audio = AudioContext()
        fun firstBar(): List<Int> {
            val score = Score()
            val hits = mutableListOf<Int>()
            val kicks = mutableListOf<Int>()
            repeat(4*28) {
                audio.beginFrame()
                score.play(g,audio)
                assertEquals(0,audio.droppedCommandCount)
                assertTrue(audio.commandCount <= 3)
                for (i in 0 until audio.commandCount) {
                    val index = drums.indexOf(audio.commandField(i,1))
                    if (index == 0) kicks.add(it)
                    if (index >= 0) hits.add(index)
                }
            }
            assertEquals(listOf(0,28,56,84),kicks)
            return hits
        }
        val first = firstBar()
        g.fight.health = g.fight.maximum/2
        val second = firstBar()
        assertEquals(first+1,second)
    }

    @Test fun eachSurfaceCourtVaultAndGuardianHasItsOwnMusicAndDistrictVoice() {
        val g = Astra().apply { begin(1) }
        val audio = AudioContext()
        val scores = mutableSetOf<List<Int>>()
        for (z in 0..5) for (location in 0..3) {
            val battle = location == 3
            if (battle) g.awaken(z)
            val c = when (location) {
                0 -> g.world.cells[g.world.entrances[z]]
                1 -> g.world.cells[g.world.cells[g.world.entrances[z]].door]
                2 -> g.world.cells[g.world.cells[g.world.backDoors[z]].door]
                else -> g.world.cells[g.world.lairs[z]]
            }
            g.body.reset(c.x+80,c.y+16)
            g.update(idle)
            if (battle) g.awaitArrival()
            assertEquals(battle,g.inBattle)
            val notes = mutableListOf<Int>()
            val kick = AudioAssetId.sound("drum0")
            // Sample an integral number of beats in every location so the
            // next comparison begins at the same point in the shared clock.
            repeat(180*28) { t ->
                audio.beginFrame()
                g.audio(audio)
                var kicks = 0
                for (i in 0 until audio.commandCount) {
                    if (audio.commandField(i,0) == AudioCommandType.PLAY_SOUND) notes.add(audio.commandField(i,1))
                    if (audio.commandField(i,1) == kick) kicks++
                }
                assertEquals(if (t%28 == 0) 1 else 0,kicks)
                assertEquals(0,audio.droppedCommandCount)
                assertTrue(audio.commandCount <= 3)
            }
            assertTrue(AudioAssetId.sound("accent$z") in notes)
            assertTrue(scores.add(notes))
        }
    }
}
