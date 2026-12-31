package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

internal fun Astra.openDeep() {
    for (z in world.lairs.indices) {
        if (z != 3) world.cells[world.lairs[z]].boss = false
        awaken(z)
    }
    restoreGates()
}

internal fun Astra.chooseHome() {
    val c = world.cells[world.tower.home]
    body.reset(c.centerX,c.y+16)
    update(InputState())
    assertTrue(nearHome)
    assertFalse(complete)
    update(InputState().apply { set(UP) })
    assertTrue(complete)
}

internal fun Astra.visitWitness() {
    val hall = world.cells[world.tower.hall]
    body.reset(hall.x+92,hall.y+16)
    cameraX = hall.centerX
    cameraY = hall.y+104
    update(InputState())
    awaitArrival()
    assertTrue(inBattle && target.cosmic)
}

class EmpyreanTest {
    private fun pad(vararg keys: InputButton) = InputState().apply { for (key in keys) set(key) }
    private val idle = pad()
    private fun Astra.visit(c: Chunk, x: Int = c.centerX) {
        body.reset(x,c.y+16)
        cameraX = c.centerX
        cameraY = c.y+105
        update(idle)
        assertSame(c,here)
    }

    private fun sky(seed: Int = 1) = Astra().apply {
        begin(seed)
        assertFalse(world.ascended)
        openDeep()
        assertFalse(world.ascended)
        val iris = world.cells[world.lairs[3]]
        visit(iris)
        awaitArrival()
        for (i in 0..2) strike(99,i)
        strike(fight.health,Hydra.CORE)
        assertTrue(world.ascended)
        repeat(Finale.IRIS) { update(idle) }
    }

    @Test fun highBridgeIsTwoWayAndStartingAgainRemovesTheWholeSky() {
        for (seed in listOf(0,1,2,0x1af142,Atlas.MAX_SEED)) {
            val g = sky(seed)
            val w = g.world
            val iris = w.cells[w.lairs[3]+1]
            val entry = w.cells[Empyrean.ENTRY]
            assertTrue(w.cells.count { it.cosmic } > 100)
            g.body.gear = Gear.JETS
            g.visit(iris,iris.centerX-54)
            val jump = pad(A)
            repeat(87) { g.update(jump) }
            assertEquals(iris.y+96,g.body.y)
            for (dest in listOf(entry,iris,entry)) {
                assertFalse(g.nearDoor)
                val right = dest === entry
                val walk = pad(if (right) RIGHT else LEFT)
                repeat(72) {
                    val dx = g.body.x-g.here.centerX
                    val cx = g.cameraX-g.here.centerX
                    g.update(walk)
                    assertEquals(0,g.crossing)
                    assertTrue(kotlin.math.abs(dx-(g.body.x-g.here.centerX)) <= 2)
                    assertTrue(kotlin.math.abs(cx-(g.cameraX-g.here.centerX)) <= 6)
                    assertEquals(g.here.y+96,g.body.y)
                }
                assertSame(dest,g.here)
                assertEquals(Gear.JETS,g.gear)
                assertEquals(Doors.ALL,g.keys)
                assertFalse(g.inBattle || g.complete)
            }
            g.update(pad(START))
            assertEquals(PausePage.INTERIOR,g.pausePage)
            val r = RenderContext(512)
            for (page in PausePage.entries) {
                g.pausePage = page
                r.beginFrame(320,240,true)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                val labels = (0 until r.commandCount).map { r.commandText(it) }
                if (page == PausePage.INTERIOR) assertTrue("THE WITNESS" in labels)
                if (page == PausePage.SURFACE) assertTrue("EMPYREAN ABOVE IRIS" in labels)
            }
            g.begin(seed)
            assertFalse(w.ascended || w.cells.any { it.cosmic || w.skyThreshold(it) })
            assertEquals(-1,g.releaseTicks)
            assertEquals(0,g.irisFall)
        }
    }

    @Test fun theLowerFloorStillPassesUnderTheBridgeAndReversingInsideTheArchKeepsTheSky() {
        val g = sky()
        val bridge = g.world.cells[g.world.lairs[3]+1]
        g.visit(bridge,bridge.centerX-100)
        val right = pad(RIGHT)
        val left = pad(LEFT)
        repeat(98) { g.update(right) }
        assertSame(bridge,g.here)
        assertTrue(g.body.x > bridge.centerX+50)
        g.body.reset(bridge.centerX-24,bridge.y+96)
        repeat(8) {
            repeat(22) { g.update(right) }
            repeat(22) { g.update(left) }
            assertSame(bridge,g.here)
        }
        repeat(54) { g.update(right) }
        assertEquals(Empyrean.ENTRY,g.here.id)
        assertEquals(Runner.WALK,g.body.vx)
    }

    @Test fun allTowerWellsCanBeClimbedAndDescendedWithoutGear() {
        for (seed in 0..7) {
            val g = sky(seed)
            for (c in g.world.cells.filter { it.tower && it.exits and Way.N != 0 }) {
                g.grace = 500
                g.visit(c)
                val up = pad(A)
                val left = pad(A,LEFT)
                val right = pad(A,RIGHT)
                repeat(3) { i ->
                    val target = if (i == 2) c.centerX else {
                        val step = c.blocks[c.count-2+i]
                        if (step.left < c.x+96) c.centerX-45 else c.centerX+45
                    }
                    repeat(86) {
                        val dx = target-g.body.x
                        g.update(when {
                            dx < -5 -> left
                            dx > 5 -> right
                            else -> up
                        })
                    }
                    g.update(idle)
                    assertEquals(c.y+96+80*i,g.body.y,"seed $seed well ${c.id} jump $i x=${g.body.x-c.x} variant=${c.variant}")
                }
                assertEquals(c.id+c.stride,g.here.id)
                val down = pad(DOWN,A)
                repeat(95) { g.update(if (g.body.y > c.y+64) down else idle) }
                assertEquals(c.y+16,g.body.y)
                assertSame(c,g.here)
            }
        }
    }

    @Test fun theEasternLoopAndShrineAreAccessibleWithoutCrossingTheWitness() {
        val g = sky()
        val w = g.world
        val visited = mutableSetOf<Int>()
        fun visit(id: Int) {
            if (!visited.add(id)) return
            val c = w.cells[id]
            assertTrue(c.cosmic)
            assertTrue(c.lair < 0)
            if (c.door >= 0) {
                assertEquals(id,w.cells[c.door].door)
                visit(c.door)
            }
            for (side in listOf(Way.W,Way.E,Way.S,Way.N)) if (c.exits and side != 0) {
                val delta = when (side) { Way.W -> -1; Way.E -> 1; Way.S -> -c.stride; else -> c.stride }
                if (id+delta != w.tower.hall) visit(id+delta)
            }
        }
        visit(Empyrean.ENTRY)
        assertEquals(w.cells.count { it.cosmic }-4,visited.size)
        assertTrue(Empyrean.cell(Empyrean.THRONE) in visited)
    }

    @Test fun enterWalkToTheThroneMeditateAndReturn() {
        val g = sky()
        val w = g.world
        val gate = w.cells[w.tower.portal]
        g.visit(gate)
        val up = pad(UP)
        fun enter() {
            assertTrue(g.nearDoor)
            g.update(up)
            assertEquals(Doors.DURATION,g.crossing)
            repeat(Doors.DURATION) { g.update(idle) }
        }
        enter()
        assertEquals(Empyrean.FOYER,g.here.room)
        fun walk(dir: InputButton, room: Int) {
            val dest = w.cells[Empyrean.cell(room)]
            val move = pad(dir)
            val leap = pad(dir,A)
            for (i in 0..740) {
                if (kotlin.math.abs(g.body.x-dest.centerX) <= 3) break
                val atAltar = g.here.room == 51 && kotlin.math.abs(g.body.x-g.here.centerX) < 106
                g.update(if (atAltar) leap else move)
            }
            repeat(80) { g.update(idle) }
            assertSame(dest,g.here,"room ${g.here.room} x=${g.body.x-g.here.x}, y=${g.body.y-g.here.y}")
        }
        walk(RIGHT,Empyrean.THRONE)
        assertTrue(g.nearThrone)
        g.health = 1
        val before = g.runTicks
        val r = RenderContext(512)
        val audio = AudioContext(16)
        g.update(up)
        repeat(Empyrean.MEDITATION) { t ->
            assertEquals(t,g.skyTime)
            assertEquals(g.capacity,g.health)
            r.beginFrame(320,240,true)
            g.draw(r)
            assertEquals(0,r.droppedCommandCount)
            fun shown(text: String) = (0 until r.commandCount).any { r.commandText(it) == text }
            assertEquals(t in 22..431,shown("I STOP ASKING."))
            assertEquals(t in 232..431,shown("THE WHOLE SKY BREATHES WITH ME."))
            assertEquals(t >= 442,shown("THAT LIGHT IS MY KITCHEN WINDOW."))
            assertEquals(t >= 652,shown("I WAS IN HEAVEN ALL ALONG."))
            audio.beginFrame()
            g.audio(audio)
            assertEquals(0,audio.droppedCommandCount)
            g.update(idle)
        }
        assertEquals(before+Empyrean.MEDITATION+1,g.runTicks)
        assertEquals(-1,g.skyTime)
        assertFalse(g.complete)
        g.update(up)
        g.update(pad(B))
        assertEquals(-1,g.skyTime)
        walk(LEFT,Empyrean.FOYER)
        enter()
        assertSame(gate,g.here)
    }

    @Test fun theChoirWarnsFiresAndCanBeDefeated() {
        val g = sky()
        val r = RenderContext(512)
        val seen = mutableSetOf<Int>()
        for (c in g.world.cells.filter { it.cosmic && it.enemy }) {
            seen.add(c.choir)
            g.visit(c,c.x+32)
            g.grace = 500
            var warned = false
            var fired = false
            repeat(126) {
                g.update(idle)
                if (g.fight.warning > 0) warned = true
                if (g.fight.launched) {
                    assertTrue(warned)
                    fired = true
                }
                r.beginFrame(320,240,true)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
            assertTrue(fired)
            g.strike(g.fight.health)
            assertFalse(c.enemy)
            assertTrue(g.fight.petals.none { it.life > 0 })
        }
        assertEquals(setOf(SERAPH,WHEEL,CANTOR),seen)
    }

    @Test fun sustainedRippleAndTheChoirFitTheHudOnBothHosts() {
        val g = sky()
        val r = RenderContext(512)
        g.capacity = 21
        g.health = 21
        g.body.gear = (1 shl Gear.COUNT)-1
        g.selected = Relic.RIPPLE
        val fire = pad(B)
        for (c in g.world.cells.filter { it.cosmic && it.enemy }) {
            g.visit(c,c.x+32)
            g.grace = 500
            repeat(144) { t ->
                g.update(fire)
                g.cameraX = c.centerX + if (t < 72) 0 else 108
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount,"room ${c.room} tick $t mesh $mesh")
                }
            }
        }
    }

    @Test fun sunriseGivesBothEndingsTimeToReadAndStillAllowsSkipping() {
        val r = RenderContext(512)
        for (echo in listOf(false,true)) {
            val g = Astra().apply {
                begin(1)
                body.gear = if (echo) Gear.ECHO else 0
                complete = true
            }
            val second = if (echo) "LET US GO HOME. I WILL MAKE TEA FOR TWO."
                else "I THINK I WILL GO HOME AND MAKE TEA."
            fun shown(text: String) = (0 until r.commandCount).any { r.commandText(it) == text }
            repeat(870) {
                g.update(idle)
                r.beginFrame(320,240,true)
                g.draw(r)
                assertEquals(g.endingTick >= 348,shown("I HAVE SEEN ENOUGH."))
                assertEquals(g.endingTick >= 634,shown(second))
                assertEquals(g.endingTick >= 870,shown("START   RETURN TO TITLE"))
            }
            g.update(pad(START))
            assertTrue(g.title)
            g.begin(1)
            g.complete = true
            g.update(idle)
            g.update(pad(START))
            assertEquals(Finale.REST,g.endingTick)
        }
    }

    @Test fun witnessGivesMoreSpaceWhileKeepingTheVolleyOnBeat() {
        val g = sky()
        val c = g.world.cells[g.world.tower.hall]
        g.body.reset(c.x+320,c.y+16)
        for (hard in listOf(false,true)) {
            val p = Patterns().apply { this.hard = hard }
            p.enter(c,g.body,31)
            p.x = c.x+120
            repeat(115) { beat ->
                p.update(c,g.body,false)
                if (beat == 29) assertEquals(c.x+200,p.x)
                if (beat == 113) assertEquals(30,p.windup)
            }
            assertTrue(p.launched)
            assertTrue(p.x-g.body.x >= 64)
        }
    }

    @Test fun witnessKeepsTheHardModeBonusOnTheReducedBaseLife() {
        val g = sky()
        g.visitWitness()
        assertEquals(324,g.fight.maximum)
        val fight = Patterns().apply { hard = true }
        fight.enter(g.target,g.body,31)
        assertEquals(388,fight.maximum)
    }

    @Test fun stillPointRestoresHealthAndTheWalkHomeWaitsForThePlayer() {
        val g = sky()
        g.health = 1
        g.visit(g.world.cells[g.world.tower.rest])
        assertEquals(g.capacity,g.health)
        g.visitWitness()
        g.grace = 0
        g.health = 1
        g.hostileHit(g.body.x,g.body.y+4)
        repeat(DEATH_DURATION) { g.update(idle) }
        assertEquals(g.world.tower.rest,g.here.id)
        assertTrue(g.world.cells[g.world.tower.hall].boss)
        g.visitWitness()
        g.strike(g.fight.health)
        val held = pad(B)
        repeat(Empyrean.RELEASE) {
            assertEquals(it,g.releaseTicks)
            g.update(held)
        }
        assertEquals(-1,g.releaseTicks)
        assertFalse(g.complete)
        assertTrue(g.homeward)
        val walk = pad(RIGHT)
        repeat(720) { g.update(if (g.nearHome) idle else walk) }
        assertTrue(g.nearHome)
        assertFalse(g.complete)
        g.update(pad(UP))
        assertTrue(g.complete)
    }

    @Test fun theClimbAndAllPhasesFitTheCartridgeBuffers() {
        val r = RenderContext(512)
        val audio = AudioContext(16)
        for (seed in listOf(0,1,0x1af142)) {
            val g = sky(seed)
            g.owned = 31
            g.selected = if (seed == 1) Relic.RIPPLE else Relic.ORBIT
            g.body.gear = (1 shl Gear.COUNT)-1
            g.capacity = 21
            g.health = 21
            fun checkFrame() {
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount,"room ${g.here.room} tick ${g.tick} mesh $mesh")
                }
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
            }
            for (c in g.world.cells) {
                if (!c.cosmic || c.lair >= 0) continue
                g.visit(c,c.x+28)
                for (pan in -152..152 step 19) {
                    g.cameraX = c.centerX+pan
                    checkFrame()
                }
            }
            val hall = g.world.cells[g.world.tower.hall]
            g.visit(hall,hall.x+80)
            val shoot = pad(R,B,UP)
            repeat(1560) {
                g.fight.health = g.fight.maximum / (1 shl (it/520))
                if (it == 520 || it == 1040) g.fight.changePhase(Empyrean.ZONE)
                g.update(shoot)
                checkFrame()
            }
            assertTrue(g.inBattle)
            g.visit(g.world.cells[g.world.tower.hall+1])
            checkFrame()
            g.strike(g.fight.health)
            repeat(Empyrean.RELEASE) {
                checkFrame()
                g.update(shoot)
            }
            assertTrue(g.homeward && !g.complete)
            checkFrame()
        }
    }

    @Test fun theClimbAndDuelPlayDifferentScoresAcrossTheLoop() {
        val g = sky()
        val audio = AudioContext(16)
        fun notes(): List<Int> {
            val sample = mutableListOf<Int>()
            repeat(1700+28) {
                audio.beginFrame()
                g.audio(audio)
                assertEquals(0,audio.droppedCommandCount)
                if (it < 28) return@repeat // Finish the outgoing beat.
                for (i in 0 until audio.commandCount) sample.add(audio.commandField(i,1))
            }
            if (g.homeward) {
                // Only the heartbeat and soft bass remain under the walk home.
                for (pitch in listOf(1,3,5,6,8)) assertTrue(AudioAssetId.sound("key$pitch") in sample)
                assertTrue(sample.count { it == AudioAssetId.sound("drum0") } in 60..61)
                for (i in 1..2) assertFalse(AudioAssetId.sound("drum$i") in sample)
                for (i in 0..3) assertTrue(AudioAssetId.sound("bass$i") in sample)
            } else assertTrue(sample.distinct().size > 10)
            return sample
        }
        val scores = mutableSetOf<List<Int>>()
        for (id in listOf(Empyrean.ENTRY,g.world.cells.first { it.cosmic && it.sky == 3 }.id,g.world.tower.rest)) {
            g.visit(g.world.cells[id])
            assertTrue(scores.add(notes()))
        }
        g.visitWitness()
        assertTrue(scores.add(notes()))
        g.strike(g.fight.health)
        repeat(Empyrean.RELEASE) { g.update(idle) }
        assertTrue(scores.add(notes()))
    }
}
