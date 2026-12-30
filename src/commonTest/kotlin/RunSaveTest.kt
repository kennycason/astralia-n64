package game.astra

import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderAssetId
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import com.kengine.storage.InMemoryPortableStorage
import com.kengine.storage.PortableStorage
import kotlin.test.*

class RunSaveTest {
    private class Store : PortableStorage {
        val disk = InMemoryPortableStorage(1968)
        var writes = 0
        var blocked = false
        override fun load(key: String) = disk.load(key)
        override fun delete(key: String) = !blocked && disk.delete(key)
        override fun save(key: String, value: ByteArray): Boolean {
            writes++
            return !blocked && disk.save(key,value)
        }
    }
    private val store = Store()
    private val idle = InputState()
    private fun boot() = Astra().apply { attachStorage(store) }
    private fun Astra.press(key: InputButton) {
        update(idle)
        update(InputState().apply { set(key) })
    }
    private fun Astra.quit() {
        press(START)
        if (pausePage == PausePage.INTERIOR) press(L)
        press(L)
        assertEquals(PausePage.SETTINGS,pausePage)
        press(DOWN)
        press(A)
        assertTrue(confirming && !leaveFocus)
        press(LEFT)
        press(A)
    }
    private fun Astra.die() {
        grace = 0
        health = 1
        hostileHit(body.x,body.y+4)
        assertEquals(1,deaths)
    }
    private fun Astra.visit(c: Chunk) {
        body.reset(c.x+80,c.y+16)
        update(idle)
        assertSame(c,here)
    }
    private val r = RenderContext(512)
    private fun Astra.labels(): List<String> {
        r.beginFrame(320,240,true)
        draw(r)
        assertEquals(0,r.droppedCommandCount)
        return (0 until r.commandCount).map { r.commandText(it) }
    }

    @Test fun continueRestoresWorldAndInventoryWithoutRestoringCombat() {
        val g = boot()
        g.seed = 0x1af142
        g.press(START)
        assertEquals(1,store.writes)
        repeat(100) { g.update(idle) }
        assertEquals(1,store.writes)
        val w = g.world
        val wall = w.cells.first { it.cracks and Way.E != 0 }
        assertTrue(w.breakThrough(wall.centerX,wall.y+20,1))
        w.cells.first { it.enemy }.enemy = false
        w.cells.first { it.shrine }.shrine = false
        w.cells.first { it.wisps != 0 }.wisps = 0
        for (c in w.cells) {
            c.switchX = 0
            if (c.item == Gear.ECHO) c.item = 0
        }
        g.body.gear = Gear.ECHO
        g.awaken(1)
        g.visit(w.cells[w.lairs[1]])
        g.awaitArrival()
        g.strike(g.fight.health)
        g.update(idle)
        assertTrue(boot().save.available)
        g.selected = Relic.ECHO
        g.health = 3
        g.quit()
        assertTrue(g.title && g.choosingRun)
        val h = boot()
        assertTrue("CONTINUE" in h.labels())
        h.press(START)
        assertEquals(0x1af142,h.seed)
        assertEquals(g.runTicks,h.runTicks)
        assertEquals(g.gear,h.gear)
        assertEquals(Relic.ECHO,h.selected)
        assertEquals(Relic.PRISM,h.owned)
        assertEquals(Doors.TIDE,h.keys)
        assertEquals(g.skySeen,h.skySeen)
        assertEquals(3,h.health)
        assertEquals(w.lairs[1],h.here.id)
        assertFalse(h.inBattle)
        assertEquals(0,h.arrivalTicks)
        assertFalse(h.shots.any { it.life != 0 })
        for (c in w.cells) {
            val d = h.world.cells[c.id]
            assertEquals(c.seen,d.seen)
            assertEquals(c.item,d.item)
            assertEquals(c.links,d.links)
            assertEquals(c.exits,d.exits)
            assertEquals(c.switchX,d.switchX)
            assertEquals(c.enemy,d.enemy)
            assertEquals(c.shrine,d.shrine)
            assertEquals(c.wisps,d.wisps)
            assertEquals(c.cache,d.cache)
        }
    }

    @Test fun mapMemoryHeartsAndHellGatePersistWithoutSavingLiveShutters() {
        val g = boot()
        g.seed = 1
        g.press(START)
        val w = g.world
        val chart = w.cells.first { it.chart }
        val memory = w.cells.first { it.shard }
        val piece = w.cells.first { it.heartPiece }
        for (c in listOf(chart,memory,piece)) {
            g.body.reset(if (c === piece) c.pickupX else c.centerX,c.y+16)
            g.update(idle)
        }
        assertEquals(1,g.heartPieces)
        assertEquals(1 shl chart.zone,g.charts)
        assertEquals(1 shl memory.zone,g.memories)
        g.openDeep()
        g.visit(w.cells[w.deepGate])
        repeat(GATE_DURATION-1) { g.update(idle) }
        assertEquals(-1,g.gateTicks)
        val h = boot()
        h.press(A)
        assertEquals(-1,h.gateTicks)
        assertEquals(Doors.ALL,h.keys)
        assertEquals(g.capacity,h.capacity)
        assertEquals(g.memories,h.memories)
        assertEquals(g.charts,h.charts)
        assertEquals(g.heartPieces,h.heartPieces)
        assertFalse(h.world.cells[piece.id].cache)
        assertFalse(h.world.cells[chart.id].chart)
        assertFalse(h.world.cells[memory.id].shard)
        assertEquals(w.cells[w.deepGate].exits,h.world.cells[w.deepGate].exits)
    }

    @Test fun overwriteDefaultsToNoAndBackPreservesOldSeed() {
        val g = boot()
        g.seed = 0
        g.press(A)
        val old = store.load("run")
        val h = boot()
        h.press(DOWN)
        h.press(A)
        h.seed = Atlas.MAX_SEED
        h.press(START)
        assertTrue(h.confirming && !h.leaveFocus)
        assertTrue("REPLACE SAVED RUN?" in h.labels())
        h.press(A)
        assertContentEquals(old,store.load("run"))
        h.press(B)
        assertTrue(h.choosingRun)
        h.press(DOWN)
        h.press(A)
        h.press(A)
        h.press(LEFT)
        h.press(A)
        assertEquals(Atlas.MAX_SEED,boot().save.seed)
        assertEquals(0,h.deaths)
    }

    @Test fun unreadableDataAndDiskFailuresDoNotSilentlyDiscardRuns() {
        val g = boot()
        g.press(A)
        val bytes = store.load("run")!!
        bytes[900] = (bytes[900].toInt() xor 1).toByte()
        store.save("run",bytes)
        val h = boot()
        assertTrue(h.save.invalid && !h.choosingRun)
        h.press(A)
        assertTrue(h.confirming)
        h.press(LEFT)
        h.press(A)
        val previous = store.load("run")
        store.blocked = true
        h.quit()
        assertTrue(h.paused && h.save.failed)
        assertTrue("SAVE FAILED   SELECT TO RETRY" in h.labels())
        assertContentEquals(previous,store.load("run"))
        store.blocked = false
        h.press(A)
        h.press(LEFT)
        h.press(A)
        assertTrue(h.title && h.save.available && !h.save.failed)
        store.save("run",byteArrayOf(1,2))
        assertTrue(boot().save.invalid)
    }

    @Test fun hardSuspendCanOnlyBeResumedOnce() {
        val g = boot()
        g.press(DOWN)
        g.press(DOWN)
        g.press(RIGHT)
        g.press(START)
        assertTrue(g.hard)
        assertFalse(boot().save.available)
        g.quit()
        val h = boot()
        assertTrue(h.save.hard)
        store.blocked = true
        h.press(A)
        assertTrue(h.title && h.save.failed)
        store.blocked = false
        h.press(A)
        assertTrue(h.hard && !h.title)
        assertFalse(boot().save.available)
        h.die()
        repeat(DEATH_DURATION) { h.update(idle) }
        assertTrue(h.runOver)
        assertFalse(boot().save.available)
    }

    @Test fun chillDeathAndTheWalkAfterWitnessSurviveColdBootUntilHome() {
        val g = boot()
        g.press(START)
        g.die()
        g.update(idle)
        val h = boot()
        h.press(A)
        assertEquals(1,h.deaths)
        assertEquals(h.capacity,h.health)
        h.openDeep()
        h.visit(h.world.cells[h.world.lairs[3]])
        h.awaitArrival()
        for (i in 0..2) h.strike(99,i)
        h.strike(h.fight.health,Hydra.CORE)
        h.update(idle)
        val sky = boot()
        sky.press(START)
        assertTrue(sky.world.ascended)
        sky.visit(sky.world.cells[sky.world.tower.rest])
        sky.visitWitness()
        sky.strike(sky.fight.health)
        sky.update(idle)
        val last = boot()
        last.press(START)
        assertTrue(last.homeward)
        assertEquals(last.world.tower.hall,last.here.id)
        last.chooseHome()
        assertFalse(boot().save.occupied)
    }

    @Test fun fourEndingsKeepEchoIndependentOfDeathlessRevealEvenOnSkip() {
        for (linked in listOf(true,false)) for (deathless in listOf(true,false)) {
            val g = Astra().apply { begin(1) }
            if (!deathless) g.die()
            if (linked) g.body.gear = Gear.ECHO
            g.complete = true
            assertEquals(deathless,"DEATHLESS" in g.labels())
            g.press(START)
            assertEquals(linked,"LET US GO HOME. I WILL MAKE TEA FOR TWO." in g.labels())
            assertEquals(deathless,(0 until r.commandCount).any {
                r.commandField(it,0) == RenderCommandType.DRAW_SPRITE &&
                    r.commandField(it,6) == RenderAssetId.sprite("dawn")
            })
        }
    }
}
