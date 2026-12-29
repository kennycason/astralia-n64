package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderAssetId
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class ExplorationTest {
    private val idle = InputState()
    private fun pad(vararg buttons: InputButton) = InputState().apply { for (b in buttons) set(b) }
    private fun Astralia.visit(c: Chunk) {
        body.reset(c.centerX,c.y+16)
        update(idle)
        assertSame(c,here)
    }

    @Test fun chartIsRegionalAndMemoryIsOncePerRun() {
        val g = Astralia()
        g.begin(42)
        val cells = g.world.cells
        assertEquals(1,cells.count { g.mapped(it) })
        val sign = cells.first { it.zone == 0 && it.chart }
        g.visit(sign)
        assertEquals(1,g.charts)
        for (c in cells) assertEquals(c.id == g.world.start || c.zone == 0 && !c.vault && !c.secret,g.mapped(c))
        assertTrue(cells.count { it.seen } == 2)
        val memory = cells.first { it.zone == 0 && it.shard }
        g.visit(memory)
        assertEquals(1,g.memories)
        assertEquals(6,g.capacity)
        assertEquals(g.capacity,g.health)
        g.visit(memory)
        assertEquals(6,g.capacity)
        for (c in cells) assertEquals(c.id == g.world.start || c.zone == 0 && !c.secret,g.mapped(c))
        val hidden = cells.first { it.zone == 0 && it.trail == Trail.VENT }
        g.visit(hidden)
        assertTrue(g.mapped(hidden))
        assertFalse(g.mapped(cells.first { it.zone == 0 && it.trail == Trail.PRIZE }))
        g.begin(42)
        assertTrue(sign.chart && memory.shard)
        assertEquals(0,g.charts or g.memories)
        assertEquals(5,g.capacity)
        assertEquals(1,cells.count { g.mapped(it) })
    }

    @Test fun sealedDoorAimingHeldStickAndPause() {
        val g = Astralia()
        g.begin(0x1af142)
        val outside = g.world.cells[g.world.entrances[0]]
        val inside = g.world.cells[outside.door]
        val up = pad(InputButton.UP)
        val stick = InputState().apply { setLeftStick(0,900) }
        assertEquals(0,outside.lock)
        g.visit(outside)
        g.update(pad(InputButton.UP,InputButton.B))
        assertTrue(g.shots.any { it.life > 0 })
        assertEquals(0,g.crossing)
        g.update(idle)
        g.health = 3
        g.update(stick)
        assertEquals(Doors.DURATION,g.crossing)
        g.update(pad(InputButton.START,InputButton.Z))
        repeat(30) { g.update(idle) }
        assertEquals(Doors.DURATION,g.crossing)
        g.update(pad(InputButton.START))
        repeat(50) { g.update(stick) }
        assertSame(inside,g.here)
        assertEquals(0,g.crossing)
        assertEquals(3,g.health)
        assertTrue(g.shots.all { it.life == 0 })
        assertTrue(g.nearDoor)
        g.update(idle)
        repeat(50) { g.update(up) }
        assertSame(outside,g.here)
        assertEquals(3,g.health)
        val vault = g.world.cells[g.world.backDoors[0]]
        g.visit(vault)
        g.update(up)
        assertEquals(0,g.crossing)
        assertTrue(g.notice.contains("DEFEAT THE LANTERN"))
    }

    @Test fun aDeeperFlickCanOpenTheDoorAfterAimingWithDigitalUpHeld() {
        val g = Astralia().apply { begin(0x1af142) }
        g.visit(g.world.cells[g.world.entrances[0]])
        val input = pad(InputButton.UP,InputButton.R)
        input.setLeftStick(0,450)
        g.update(input)
        assertEquals(0,g.crossing)
        input.set(InputButton.R,false)
        input.setLeftStick(0,650)
        g.update(input)
        assertEquals(0,g.crossing)
        input.setLeftStick(0,651)
        g.update(input)
        assertEquals(Doors.DURATION,g.crossing)
        repeat(Doors.DURATION+5) { g.update(input) }
        assertTrue(g.here.interior)
        assertEquals(0,g.crossing)
    }

    @Test fun allDoorPairsWorkBothWaysAfterVictoriesWithoutAnyGear() {
        val g = Astralia()
        g.begin(8871)
        for (z in listOf(0,1,2,4,5)) g.world.cells[g.world.lairs[z]].boss = false
        g.world.unlock(g.keys)
        val up = pad(InputButton.UP)
        for (c in g.world.cells) if (c.door >= 0) {
            g.visit(c)
            assertTrue(g.nearDoor)
            g.update(up)
            repeat(Doors.DURATION) { g.update(idle) }
            assertEquals(c.door,g.here.id)
            assertTrue(g.nearDoor)
            assertEquals(g.here.centerX,g.cameraX)
            assertTrue(g.body.grounded)
        }
    }

    @Test fun minimapTracksDiscoveryWithoutShowingSecretsOrOtherFloors() {
        val g = Astralia().apply { begin(0x1af142) }
        val r = RenderContext(512)
        val cells = g.world.cells
        fun map() {
            r.beginFrame(320,240)
            g.minimap(r,9)
            assertEquals(0,r.droppedCommandCount)
            for (i in 0 until r.commandCount) {
                assertTrue(r.commandField(i,1) >= 242 && r.commandField(i,1)+r.commandField(i,3) <= 311)
                assertTrue(r.commandField(i,2) >= 9 && r.commandField(i,2)+r.commandField(i,4) <= 48)
            }
        }
        fun color(c: Chunk): Int? {
            val x = 273+(c.col-g.here.col)*9
            val y = 26+(g.here.row-c.row)*7
            val i = (0 until r.commandCount).firstOrNull {
                r.commandField(it,1) == x && r.commandField(it,2) == y &&
                    r.commandField(it,3) == 7 && r.commandField(it,4) == 5
            } ?: return null
            return r.commandField(i,5)
        }
        val start = g.here
        val east = cells[start.id+1]
        map()
        assertEquals(Atlas.colors[0],color(start))
        assertNull(color(east))
        g.visit(cells.first { it.chart && it.zone == 0 })
        g.visit(start)
        map()
        assertEquals(dim[0],color(east))
        g.visit(east)
        map()
        assertEquals(Atlas.colors[0],color(start))
        val vent = cells.first { it.trail == Trail.VENT && it.zone == 0 }
        val runway = cells[vent.id+if (cells[vent.id+1].trail == Trail.RUNWAY) 1 else -1]
        g.visit(vent)
        map()
        assertNull(color(runway))
        g.visit(runway)
        map()
        assertEquals(Atlas.colors[0],color(vent))
        g.visit(cells.first { it.shard && it.zone == 4 })
        val court = cells.first { it.roost && it.interior && it.zone == 4 }
        g.visit(court)
        map()
        assertNull(color(cells[court.id+Atlas.COLS]))
        for (page in listOf(null,PausePage.INTERIOR,PausePage.SURFACE)) {
            g.pausePage = page
            r.beginFrame(320,240,true)
            g.draw(r)
            assertEquals(page != null,(0 until r.commandCount).any { r.commandText(it) == court.placeName() })
        }
    }

    private fun RenderContext.skulls(frame: Int, x: Int? = null, y: Int? = null) =
        (0 until commandCount).count { i ->
            commandField(i,0) == RenderCommandType.DRAW_SPRITE &&
                commandField(i,6) == RenderAssetId.sprite("skulls") && commandField(i,7) == frame &&
                (x == null || commandField(i,1) == x) && (y == null || commandField(i,2) == y)
        }

    @Test fun aSignalMarksEveryUncollectedSiteAndOneSkullPerArena() {
        val g = Astralia().apply { begin(0x1af142) }
        val cells = g.world.cells
        val r = RenderContext(512)
        fun surface() {
            r.beginFrame(320,240)
            g.drawPause(r,PausePage.SURFACE)
            assertEquals(0,r.droppedCommandCount)
        }
        fun rect(x: Int, y: Int, width: Int, height: Int, color: Int) =
            (0 until r.commandCount).count { i ->
                r.commandField(i,0) == RenderCommandType.FILL_RECT &&
                    r.commandField(i,1) == x && r.commandField(i,2) == y &&
                    r.commandField(i,3) == width && r.commandField(i,4) == height &&
                    r.commandField(i,5) == color
            }
        fun dot(c: Chunk) = rect(26+c.col*6,47+(Atlas.SURFACE-1-c.row)*5,3,2,PINK)
        fun skull(c: Chunk, frame: Int = 0) = r.skulls(frame,26+c.col*6,45+(Atlas.SURFACE-1-c.row)*5)
        val gear = cells.filter { it.item != 0 && !it.interior }
        assertEquals(13,gear.size)
        val pieces = cells.filter { it.heartPiece }
        assertEquals(12,pieces.size)
        surface()
        for (c in gear+pieces) assertEquals(0,dot(c))
        for (id in g.world.lairs) {
            assertEquals(0,skull(cells[id]))
            assertEquals(0,skull(cells[id],1))
        }
        g.visit(cells.first { it.zone == 0 && it.chart })
        surface()
        for (c in gear+pieces) assertEquals(if (c.zone == 0) 1 else 0,dot(c))
        val slide = gear.single { it.item == Gear.SLIDE }
        g.body.reset(slide.itemX,slide.y+16)
        g.update(idle)
        assertTrue(g.body.hasSlide)
        for (c in cells) if (c.chart) g.visit(c)
        surface()
        for (c in gear+pieces) assertEquals(if (c === slide) 0 else 1,dot(c))
        val refuge = pieces.first { it.trail == Trail.REFUGE }
        g.body.reset(refuge.pickupX,refuge.y+16)
        g.update(idle)
        assertEquals(1,g.heartPieces)
        surface()
        for (c in pieces) assertEquals(if (c === refuge) 0 else 1,dot(c))
        for (id in g.world.lairs) assertEquals(1,skull(cells[id]))
        g.awaken(0)
        val first = cells[g.world.lairs[0]]
        val approach = cells[first.id-1]
        g.visit(approach)
        r.beginFrame(320,240)
        g.minimap(r,9)
        assertEquals(1,r.skulls(0,285,25))
        assertEquals(0,r.skulls(1))
        g.visit(first)
        repeat(ARRIVAL) { g.update(idle) }
        g.strike(999)
        assertFalse(first.boss)
        g.visit(approach)
        surface()
        assertEquals(0,skull(first))
        assertEquals(1,skull(first,1))
        r.beginFrame(320,240)
        g.minimap(r,9)
        assertEquals(0,r.skulls(0))
        assertEquals(1,r.skulls(1,285,25))
        // When standing inside, the neighboring half carries the skull.
        for (half in 0..1) {
            g.visit(cells[first.id+half])
            r.beginFrame(320,240)
            g.minimap(r,9)
            assertEquals(1,r.skulls(1,281-18*half,25))
            surface()
            assertEquals(1,skull(first,1))
            val y = 48+(Atlas.SURFACE-1-first.row)*5
            assertEquals(1,rect(25+first.col*6,y-4,11,9,PALE))
            assertEquals(1,rect(26+first.col*6+half*5,y+5,4,1,PALE))
        }
        g.begin(0x1af142)
        val east = cells[g.world.lairs[0]+1]
        east.seen = true
        surface()
        assertEquals(1,skull(cells[east.id-1]))
        assertEquals(0,skull(cells[east.id-1],1))
    }

    @Test fun fragmentedChartsKeepEverySkullAndTheLegendWithinBudget() {
        val g = Astralia()
        val r = RenderContext(512)
        for (seed in listOf(1,0x1af142,1842679,5987122,Atlas.MAX_SEED)) {
            g.begin(seed)
            for (c in g.world.cells) if (c.chart) g.visit(c)
            for (c in g.world.cells) if (c.zone >= 0) c.seen = c.id%2 == 0
            for (beaten in 0..g.world.lairs.size) {
                if (beaten > 0) g.world.cells[g.world.lairs[beaten-1]].boss = false
                r.beginFrame(320,240,true)
                g.drawPause(r,PausePage.SURFACE)
                assertEquals(0,r.droppedCommandCount)
                // One sample of each sprite in the legend.
                assertEquals(g.world.lairs.size-beaten+1,r.skulls(0))
                assertEquals(beaten+1,r.skulls(1))
                for (label in listOf("BOSS","BEATEN","ITEM","TIME"))
                    assertTrue((0 until r.commandCount).any { r.commandText(it) == label })
            }
        }
    }

    @Test fun surfaceDetailAdaptsToTheActualCommandBuffer() {
        val g = Astralia().apply { begin(0x1af142) }
        for (c in g.world.cells) if (c.chart) g.visit(c)
        for (c in g.world.cells) if (c.zone >= 0) c.seen = c.id%2 == 0
        fun chart(capacity: Int): RenderContext {
            val r = RenderContext(capacity)
            r.beginFrame(320,240,true)
            g.drawPause(r,PausePage.SURFACE)
            assertEquals(0,r.budget.totalDropped,"capacity $capacity")
            assertEquals(g.world.lairs.size+1,r.skulls(0))
            assertTrue((0 until r.commandCount).any { r.commandText(it) == "TIME" })
            return r
        }
        val full = chart(1024)
        val small = chart(full.commandCount-1)
        assertTrue(small.commandCount < full.commandCount)
    }

    @Test fun noHiddenMapLeaksAndNoDroppedCommands() {
        val r = RenderContext(512)
        val g = Astralia()
        for (seed in intArrayOf(1,0x1af142,0xabcdef)) {
            g.begin(seed)
            g.pausePage = PausePage.SURFACE
            r.beginFrame(320,240)
            g.draw(r)
            // Inspect the actual map instead of counting the header, legend
            // and controls. Only the start room and player may be drawn.
            val x = 25+g.here.col*6
            val y = 46+(Atlas.SURFACE-1-g.here.row)*5
            var marks = 0
            var emptySockets = 0
            for (i in 0 until r.commandCount) {
                if (r.commandField(i,0) != RenderCommandType.FILL_RECT) continue
                if (r.commandField(i,2) == 189 && r.commandField(i,5) == RULE) {
                    assertEquals(98+11*emptySockets++,r.commandField(i,1))
                    continue
                }
                if (r.commandField(i,2) !in 43..194) continue
                val left = r.commandField(i,1)
                val top = r.commandField(i,2)
                assertTrue(left >= x-2 && left+r.commandField(i,3) <= x+7)
                assertTrue(top >= y-2 && top+r.commandField(i,4) <= y+6)
                marks++
            }
            assertTrue(marks > 0)
            assertEquals(5,emptySockets)
            assertEquals(0,r.droppedCommandCount)
            g.pausePage = null
            g.world.unlock(Doors.ALL)
            for (c in g.world.cells) if (c.zone >= 0) {
                c.seen = true
                g.cameraX = c.centerX
                g.cameraY = c.y+120
                if (c.door >= 0 || c.shard || c.chart) g.visit(c)
                r.beginFrame(320,240)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
            for (interior in listOf(false,true)) for (confirming in listOf(false,true)) {
                g.pausePage = if (interior) PausePage.INTERIOR else PausePage.SURFACE
                g.confirming = confirming
                r.beginFrame(320,240)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
            }
        }
    }
}
