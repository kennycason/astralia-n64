package game.astra

import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import com.kengine.storage.InMemoryPortableStorage
import kotlin.test.*

class WhiteTowerTest {
    private val idle = InputState()
    private fun tower() = Astra().apply {
        begin(1)
        openDeep()
        world.cells[world.lairs[3]].boss = false
        world.openEmpyrean()
        restoreGates()
    }

    private fun Astra.visit(c: Chunk, x: Int = c.centerX) {
        body.reset(x,c.y+16)
        grace = 500
        update(idle)
        assertSame(c,here)
    }

    @Test fun bothRoutesReachTheCrownWithoutAnyGuardOrSecret() {
        val w = Atlas()
        val layouts = mutableSetOf<List<Int>>()
        val beamFloors = mutableSetOf<Int>()
        for (seed in 0..63) {
            w.generate(seed)
            w.openEmpyrean()
            w.unlock(Doors.ALL)
            val active = w.cells.filter { it.tower && it.cosmic }
            assertTrue(active.size > 90)
            assertEquals(setOf(0,1,2),active.filter { it.archangel }.map { it.choir }.toSet())
            assertEquals(3,active.count { it.trial })
            assertEquals(1,active.count { it.chart })
            assertEquals(1,active.count { it.shrine && it.archangel })
            val beam = active.single { it.item == Gear.HOLY }
            assertTrue(beam.archangel && beam.trial && !beam.cache && !beam.shrine)
            assertTrue(beam.links == Way.W || beam.links == Way.E)
            beamFloors.add(beam.floor)
            assertTrue(layouts.add(active.map { it.id }))
            val reachable = mutableSetOf<Int>()
            fun explore(c: Chunk) {
                if (c.archangel || !reachable.add(c.id)) return
                assertTrue(c.tower && c.cosmic)
                for (side in listOf(Way.E,Way.W,Way.N,Way.S)) if (c.exits and side != 0) {
                    val delta = when (side) { Way.E -> 1; Way.W -> -1; Way.N -> c.stride; else -> -c.stride }
                    val next = w.cells[c.id+delta]
                    assertTrue(next.links and (1 shl (side.countTrailingZeroBits() xor 1)) != 0)
                    explore(next)
                }
            }
            explore(w.cells[Tower.FOOT])
            assertEquals(active.size-3,reachable.size)
            assertTrue(w.tower.rest in reachable && w.tower.portal in reachable)
            for (floor in 0..22) assertEquals(2,active.count { it.floor == floor && it.links and Way.N != 0 })
        }
        assertTrue(beamFloors.any { it < 5 } && beamFloors.any { it > 18 },beamFloors.toString())
    }

    @Test fun openedTowersKeepTheOriginalChapelAcrossRepeatedSaves() {
        val disk = InMemoryPortableStorage(1968)
        var g = Astra().apply {
            begin(1)
            openDeep()
            world.cells[world.lairs[3]].boss = false
            world.openEmpyrean(shuffleBeam = false)
            restoreGates()
            attachStorage(disk)
        }
        val original = g.world.cells.single { it.item == Gear.HOLY }
        assertTrue(original.floor in 15..17)
        repeat(2) {
            assertTrue(g.save.write(g,Empyrean.ENTRY))
            g = Astra().apply { attachStorage(disk); update(InputState().apply { set(START) }) }
            val beam = g.world.cells.single { it.item == Gear.HOLY }
            assertEquals(original.id,beam.id)
            assertTrue(beam.trial && !beam.cache && !g.world.tower.shuffledBeam)
        }
    }

    @Test fun enterExploreAndMapTheTowerThenReturnToTheBridge() {
        val g = tower()
        val w = g.world
        val up = InputState().apply { set(UP) }
        fun cross(id: Int) {
            g.update(up)
            assertEquals(Doors.DURATION,g.crossing)
            repeat(Doors.DURATION) { g.update(idle) }
            assertEquals(id,g.here.id)
        }
        g.visit(w.cells[Tower.DOOR])
        assertFalse(w.cells.any { it.tower && g.mapped(it) })
        cross(Tower.FOOT)
        assertEquals(1,w.cells.count { it.tower && g.mapped(it) })
        cross(Tower.DOOR)
        cross(Tower.FOOT)
        g.visit(w.cells.single { it.tower && it.chart })
        assertTrue(w.cells.filter { it.tower && it.cosmic }.all { g.mapped(it) })
        assertFalse(w.cells[w.tower.hall].seen)
        g.update(InputState().apply { set(START) })
        assertEquals(PausePage.INTERIOR,g.pausePage)
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        assertEquals(0,r.droppedCommandCount)
        assertTrue((0 until r.commandCount).any { r.commandText(it) == "MAPPED" })
    }

    @Test fun guardedRewardsAndFogSurviveContinueWithinOneSaveSlot() {
        val g = tower()
        val disk = InMemoryPortableStorage(1968)
        g.attachStorage(disk)
        val cells = g.world.cells
        val life = cells.single { it.tower && it.shrine }
        val beam = cells.single { it.item == Gear.HOLY }
        val capacity = g.capacity
        for (c in listOf(life,beam)) {
            g.visit(c,c.pickupX)
            assertTrue(c.trial && c.exits == 0)
            assertEquals(0,g.gear and Gear.HOLY)
            if (c === life) assertEquals(capacity,g.capacity)
            g.strike(g.fight.health)
            g.update(idle)
            assertFalse(c.enemy)
            assertEquals(c.links,c.exits)
        }
        assertEquals(capacity+1,g.capacity)
        assertEquals(Relic.HOLY,g.selected)
        g.visit(cells.single { it.tower && it.chart })
        assertTrue(g.save.write(g,Empyrean.ENTRY))
        val restored = Astra().apply { attachStorage(disk); update(InputState().apply { set(START) }) }
        assertEquals(Empyrean.ENTRY,restored.here.id)
        assertEquals(Relic.HOLY,restored.selected)
        assertEquals(Gear.HOLY,restored.gear and Gear.HOLY)
        assertEquals(capacity+1,restored.capacity)
        assertTrue(restored.charts and Tower.MAP != 0)
        for (c in cells.filter { it.tower }) {
            val next = restored.world.cells[c.id]
            assertEquals(c.seen,next.seen)
            assertEquals(c.enemy,next.enemy)
            assertEquals(c.shrine,next.shrine)
            assertEquals(c.item,next.item)
            assertFalse(next.chart)
        }
    }

    @Test fun lightPiercesOrdinaryEnemiesOnceAndDealsSevenToTheWitness() {
        val g = tower()
        val c = g.world.cells.first { it.tower && it.enemy && !it.archangel }
        g.visit(c)
        val b = Bolt()
        val before = g.fight.health
        b.fire(g.enemyX(c),g.enemyY(c),256,0,Relic.HOLY)
        repeat(3) { b.advance(g) }
        assertTrue(b.life > 0)
        assertEquals(before-4,g.fight.health)
        g.visitWitness()
        b.fire(g.fight.x,g.fight.y,256,0,Relic.HOLY)
        b.advance(g)
        assertEquals(g.fight.maximum-7,g.fight.health)
        assertEquals(0,b.life)
        g.strike(g.fight.health-g.fight.maximum/2-1)
        assertFalse(g.fight.secondPhase)
        g.strike(1)
        assertTrue(g.fight.secondPhase && g.fight.phaseTicks > 0)
        val r = RenderContext(512)
        r.beginFrame(320,240,true)
        g.draw(r)
        assertTrue((0 until r.commandCount).any { r.commandText(it) == "THE SELF" })
        repeat(Patterns.PHASE_BREAK) { g.update(idle) }
        g.strike(g.fight.health-g.fight.maximum/4)
        assertEquals(0,g.fight.phaseTicks)
    }

    @Test fun optionalBellSavesTheMiddleOfTheClimb() {
        val g = tower()
        val disk = InMemoryPortableStorage(1968)
        g.attachStorage(disk)
        val bell = g.world.cells[g.world.tower.bellRoom]
        g.visit(bell)
        g.health = 1
        g.strike(g.fight.health)
        g.update(idle)
        assertEquals(g.capacity,g.health)
        val h = Astra().apply { attachStorage(disk); update(InputState().apply { set(START) }) }
        assertEquals(bell.id,h.here.id)
        assertFalse(h.here.enemy)
        assertEquals(h.here.links,h.here.exits)
    }

    @Test fun previousSkySaveMigratesWithoutTreatingOldRoomsAsTowerBits() {
        val g = tower()
        val disk = InMemoryPortableStorage(1968)
        g.attachStorage(disk)
        assertTrue(g.save.write(g,g.world.tower.rest))
        // v0.23 stored one byte per cell in the three original sky rows.
        val bytes = disk.load("run")!!
        assertEquals(1958,bytes.size)
        bytes[0] = 1
        val sky = 84+Atlas.COLS*Atlas.SURFACE
        bytes.fill(0,sky,sky+135)
        bytes[sky+20] = 1
        bytes[sky+121] = 5
        var hash = 0x811c9dc5.toInt()
        for (i in 8 until bytes.size) hash = (hash xor (bytes[i].toInt() and 255))*16777619
        for (i in 0..3) bytes[4+i] = (hash ushr (8*i)).toByte()
        assertTrue(disk.save("run",bytes))
        val h = Astra().apply { attachStorage(disk); update(InputState().apply { set(START) }) }
        assertEquals(h.world.tower.rest,h.here.id)
        assertTrue(h.world.cells[Empyrean.ENTRY].seen)
        assertTrue(h.world.cells[Empyrean.cell(Empyrean.SHRINE)].cache)
        assertEquals(3,h.world.cells.count { it.archangel && it.enemy })
        assertEquals(1,h.world.cells.count { it.tower && it.seen })
        assertTrue(h.save.write(h,h.here.id))
        assertEquals(2,disk.load("run")!![0].toInt())
    }
}
