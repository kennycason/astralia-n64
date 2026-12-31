package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class CourseTest {
    private fun pad(vararg keys: InputButton) = InputState().apply { for (key in keys) set(key) }
    private val idle = pad()

    private fun game(seed: Int = 0x1af142) = Astra().apply {
        begin(seed)
        world.unlock(Doors.ALL)
    }

    private fun Astra.visit(c: Chunk, x: Int = c.centerX) {
        body.reset(x,c.y+16)
        update(idle)
        assertSame(c,here)
    }

    @Test fun highShelvesUseAnAirJumpAndGiveThePieceOnLanding() {
        val g = game()
        val hold = pad(A)
        for (c in g.world.cells.filter { it.kind == Place.ASCENT }) {
            val shelf = c.blocks[c.count-1]
            val top = g.world.cells[c.id+Atlas.COLS]
            g.visit(c)
            repeat(95) { g.update(hold) }
            assertEquals(c.y+16,g.body.y)
            g.update(idle)
            g.body.gear = Gear.JETS
            repeat(40) { g.update(hold) }
            g.update(idle)
            repeat(95) { g.update(hold) }
            assertTrue(g.body.grounded)
            assertEquals(shelf.top,g.body.y)
            g.health = 1
            g.update(idle)
            repeat(50) { g.update(hold) }
            assertSame(top,g.here)
            assertFalse(g.body.grounded)
            assertTrue(top.heartPiece)
            assertEquals(1,g.health)
            repeat(45) { g.update(hold) }
            assertEquals(top.y+16,g.body.y)
            assertFalse(top.heartPiece)
            assertEquals(g.capacity,g.health)
            g.update(idle)
            val drop = pad(DOWN,A)
            repeat(80) { g.update(drop) }
            assertEquals(c.y+16,g.body.y)
            g.body.gear = 0
        }
        assertEquals(2,g.heartPieces)
    }

    @Test fun theRunwaysAllowStoredVerticalBurstsInBothDirections() {
        val g = game()
        g.body.gear = Gear.BOOSTER
        for (c in g.world.cells.filter { it.kind == Place.RUNWAY }) for (right in listOf(false,true)) {
            val dir = if (right) RIGHT else LEFT
            val run = pad(Z,dir)
            g.visit(c,c.x+if (right) 28 else 292)
            var t = 0
            while (!g.body.boosted && t++ < 90) g.update(run)
            assertTrue(g.body.boosted)
            g.update(pad(Z,dir,DOWN))
            assertTrue(g.body.bank > 0)
            g.update(pad(R,UP))
            assertTrue(g.body.burst > 0)
            repeat(60) { g.update(idle) }
            assertTrue(g.body.grounded)
            assertEquals(c.y+256,g.body.y)
            assertEquals(Place.SUMMIT,g.here.kind)
        }
    }

    @Test fun wingsAndPinionCanSkipTheBoosterAtALaunchWell() {
        val g = game()
        val c = g.world.cells.first { it.kind == Place.RUNWAY }
        g.visit(c)
        g.body.gear = Gear.JETS or Gear.PINION
        val jump = pad(A)
        repeat(2) {
            repeat(39) { g.update(jump) }
            g.update(idle)
        }
        assertSame(c,g.here)
        repeat(90) { g.update(jump) }
        assertTrue(g.body.grounded)
        assertEquals(c.y+256,g.body.y)
        assertEquals(1,g.heartPieces)
    }

    @Test fun twoWallKicksClearTheChimneyWithoutGear() {
        val g = game()
        for (c in g.world.cells.filter { it.kind == Place.NEEDLE }) {
            g.visit(c)
            val jump = pad(A)
            repeat(14) { g.update(jump) }
            for (side in listOf(RIGHT,LEFT)) {
                val x = c.centerX + if (side == RIGHT) 25 else -25
                val steer = pad(A,side)
                var t = 0
                while (g.body.x != x && t++ < 40) g.update(steer)
                assertEquals(x,g.body.x)
                g.update(pad(side))
                g.update(pad(A,if (side == RIGHT) LEFT else RIGHT))
                assertTrue(g.body.jumped)
            }
            repeat(96) { g.update(jump) }
            assertTrue(g.body.grounded)
            assertEquals(c.y+256,g.body.y)
            assertEquals(Place.SUMMIT,g.here.kind)
        }
    }

    @Test fun stayInThePitDuringHitGraceAndJumpOutInEitherDirection() {
        val g = game()
        for (c in g.world.cells.filter { it.course && it.crossing }) for (dir in listOf(-1,1)) {
            g.health = g.capacity
            g.grace = 0
            g.visit(c)
            assertEquals(g.capacity-1,g.health)
            assertEquals(c.centerX,g.body.x)
            assertTrue(g.body.grounded)
            val grace = g.grace
            repeat(grace-1) { g.update(idle) }
            assertEquals(g.capacity-1,g.health)
            g.update(idle)
            assertEquals(g.capacity-2,g.health)
            val walk = pad(if (dir > 0) RIGHT else LEFT)
            repeat(8) { g.update(walk) }
            val jump = pad(A,if (dir > 0) RIGHT else LEFT)
            g.update(jump)
            assertTrue(g.body.jumped)
            var t = 0
            while (!g.body.grounded && (g.body.x-c.centerX)*dir <= 160-c.pitBank && t++ < 100) g.update(jump)
            assertTrue(g.here === c,"room ${c.id} x=${g.body.x-c.x}")
            assertTrue(g.body.y > c.y+16 || (g.body.x-c.centerX)*dir >= 160-c.pitBank)
            assertFalse(c.pitHits(g.body,g.tick))
        }
    }

    @Test fun openAndDeepCrossingsLeaveRoomToRunAndSpikesReachEveryDistrict() {
        val a = Atlas()
        val b = Runner(a)
        val zones = mutableSetOf<Int>()
        var total = 0
        var bare = 0
        var single = 0
        for (seed in 0..29) {
            a.generate(seed)
            for (c in a.cells) {
                if (c.spikeBed) {
                    zones.add(c.zone)
                    b.reset(c.x+208,c.y+16)
                    assertTrue(c.ventHits(b,0) && c.ventHits(b,90))
                    b.reset(c.x+208,c.y+36)
                    assertFalse(c.ventHits(b,0))
                    b.reset(c.pickupX,c.y+16)
                    assertFalse(c.ventHits(b,0))
                }
                if (!c.crossing) continue
                total++
                val shelves = (0 until c.count).count { c.blocks[it].oneWay }
                if (c.openGap) {
                    assertEquals(0,shelves)
                    bare++
                }
                if (c.pitBank == 40) {
                    assertEquals(1,shelves)
                    if (c.zone == 2 || c.zone == 3) {
                        b.reset(c.centerX,c.y+16+23)
                        assertTrue((0..127).all { c.pitHits(b,it) })
                    }
                }
                if (shelves == 1) single++
            }
        }
        assertTrue(bare*3 > total && (bare+single)*5 > total*4)
        assertEquals((0..5).toSet(),zones)
    }

    @Test fun solidBanksContainTheWholeTideAndLeaveDryRespawns() {
        val a = Atlas().apply { generate(1) }
        val b = Runner(a)
        for (zone in 1..3) {
            val pools = a.cells.filter { it.zone == zone && it.crossing }
            assertTrue(pools.isNotEmpty())
            for (c in pools) {
                val floor = c.y+16
                val rim = c.rampRise(c.x+c.pitBank-1)
                assertTrue(rim > 4)
                assertEquals(rim,c.rampRise(c.x+320-c.pitBank))
                for (right in listOf(false,true)) {
                    assertEquals(0,c.rampRise(c.x+if (right) 310 else 10))
                    val edge = c.x+if (right) 319-c.pitBank else c.pitBank
                    b.reset(edge,floor)
                    assertTrue((0..255).all { c.pitHits(b,it) })
                    b.reset(edge,floor+rim-4) // Leave room for the wave tips too.
                    assertTrue((0..255).none { c.pitHits(b,it) })
                    b.reset(edge+if (right) 1 else -1,floor)
                    assertTrue((0..255).none { c.pitHits(b,it) })
                }
            }
        }
    }

    @Test fun longSpireRunsStayOptionalAndEndInOneReward() {
        val a = Atlas()
        var longest = 0
        for (seed in 0..24) {
            a.generate(seed)
            for (z in 0 until Atlas.ZONES) {
                val end = a.cells.single { it.zone == z && it.climb }
                val direction = if (end.links and Way.W != 0) -1 else 1
                val top = a.cells[end.id+Atlas.COLS]
                assertTrue(top.heartPiece && top.links == Way.S && top.room == end.room)
                var crossings = 0
                var brittle = 0
                var c = a.cells[end.id+direction]
                while (c.course) {
                    assertTrue(c.crossing && c.room == end.room && c.links == (Way.W or Way.E))
                    if (c.kind == Place.CRUMBLE) brittle++
                    crossings++
                    c = a.cells[c.id+direction]
                }
                assertEquals(1,brittle)
                assertTrue(crossings in 1..when (z) { 0 -> 4; 1,2 -> 5; else -> 6 })
                longest = maxOf(longest,crossings)
            }
        }
        assertEquals(6,longest)
    }

    @Test fun aBrittleShelfWaitsForContactThenDropsAndReturns() {
        val g = game()
        val c = g.world.cells.first { it.kind == Place.CRUMBLE }
        val count = c.count
        val deck = c.blocks[count-1]
        g.visit(c,c.x+28)
        repeat(120) { g.update(idle) }
        assertEquals(0,c.crumble.toInt())
        g.body.reset(c.centerX,deck.top)
        repeat(31) { g.update(idle) }
        assertEquals(count,c.count)
        g.update(idle)
        assertEquals(count-1,c.count)
        assertFalse(g.body.grounded)
        repeat(76) { g.update(idle) }
        assertEquals(c.centerX,g.body.x)
        assertEquals(count,c.count)
        assertEquals(0,c.crumble.toInt())
        assertSame(deck,c.blocks[c.count-1])
    }

    @Test fun dryCrumbleLedgesVaryBySeedButStayPutWhenGatesOpen() {
        val a = Atlas()
        val layouts = mutableSetOf<List<Int>>()
        for (seed in 0..7) {
            a.generate(seed)
            a.openEmpyrean()
            a.unlock(0,false)
            fun layout() = a.cells.map { c ->
                if (c.crumbleSlot < 0) -1 else c.crumbleDeck.left+Atlas.WIDTH*c.crumbleDeck.top
            }
            val locked = layout()
            assertTrue(layouts.add(locked))
            a.unlock(Doors.ALL)
            assertEquals(locked,layout())
            val dry = a.cells.filter { it.crumbleSlot >= 0 && !it.crossing && it.trap.toInt() == 0 }
            assertEquals((0..Empyrean.ZONE).toSet(),dry.map { it.zone }.toSet())
            assertTrue(dry.count { !it.interior && !it.tower } > 80)
            assertTrue(dry.count { it.interior } > 15)
            assertTrue(dry.count { it.tower } > 15)
            assertTrue(dry.any { it.links and Way.N != 0 } && dry.any { it.links and Way.N == 0 })
            for (c in dry) {
                assertTrue(c.crumbleDeck.oneWay && c.crumbleDeck.bottom > c.y)
                assertTrue(c.lift < 0 && c.lair < 0 && !c.climb && !c.guarded && !c.instrument)
                assertTrue(c.id != a.start && c.door < 0 && c.shortcutWalls == 0)
                assertEquals(0,a.boosterRoute.way(c.id) or a.skillRoute.way(c.id))
            }
        }
    }

    @Test fun twoLowerStepsCanFallAndRecoverIndependentlyOffscreen() {
        val a = Atlas().apply { generate(1) }
        val b = Runner(a)
        val rooms = a.cells.filter { it.crumbleSlot >= 0 && it.crumbleSlot < it.count-1 && !it.crossing }
        val first = rooms.first { it.crumbleDeck.width == 96 }
        val next = rooms.first { it.crumbleDeck.width == 128 }
        val before = first.blocks.take(first.count)
        val deck = first.crumbleDeck
        val second = next.crumbleDeck
        var tick = 0
        fun waitOn(d: Block, time: Int) {
            b.reset(d.left+d.width/2,d.top)
            repeat(time) { a.moveLifts(tick++,b) }
        }
        waitOn(before.last(),40)
        assertEquals(0,first.crumble.toInt())
        waitOn(deck,10)
        waitOn(second,22)
        assertSame(deck,first.crumbleDeck)
        assertEquals(before.toSet()-deck,first.blocks.take(first.count).toSet())
        assertEquals(22,next.crumble.toInt())
        b.reset(a.cells[a.start].centerX,a.cells[a.start].y+16)
        repeat(76) { a.moveLifts(tick++,b) }
        assertEquals(before,first.blocks.take(first.count))
        assertEquals(0,first.crumble.toInt())
        assertEquals(98,next.crumble.toInt())
        assertFalse(second in next.blocks.take(next.count))
        repeat(10) { a.moveLifts(tick++,b) }
        assertEquals(0,next.crumble.toInt())
        assertSame(second,next.blocks[next.crumbleSlot.toInt()])
        waitOn(deck,32)
        a.unlock(Doors.ALL)
        assertEquals(0,first.crumble.toInt())
        waitOn(first.crumbleDeck,1)
        assertEquals(1,first.crumble.toInt())
    }

    @Test fun cracksFitBothLedgeWidthsAndTheFallHasOneLocalSound() {
        val g = game()
        val r = RenderContext(512)
        val audio = AudioContext(16)
        val sound = AudioAssetId.sound("crumble")
        for (width in listOf(96,128)) {
            val c = g.world.cells.first { it.crumbleSlot >= 0 && !it.crossing && !it.enemy &&
                it.trap.toInt() == 0 && it.crumbleDeck.width == width && it.crumbleDeck.bottom < it.y+110 }
            val d = c.crumbleDeck
            g.visit(c)
            g.body.reset(d.left+width/2,d.top)
            fun checkStripe(color: Int) {
                g.cameraX = c.centerX
                g.cameraY = c.y+120
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount)
                    assertTrue((0 until r.commandCount).any {
                        r.commandField(it,0) == RenderCommandType.FILL_RECT &&
                            r.commandField(it,1) == d.left-c.x && r.commandField(it,2) == c.y+240-d.top &&
                            r.commandField(it,3) == width && r.commandField(it,5) == color
                    })
                }
            }
            checkStripe(GOLD)
            repeat(36) { t ->
                g.update(idle)
                audio.beginFrame()
                g.audio(audio)
                assertEquals(if (t == 31) 1 else 0,(0 until audio.commandCount).count { audio.commandField(it,1) == sound })
                if (t == 30) checkStripe(PINK)
                if (t == 31) assertFalse(g.body.grounded)
            }
            assertTrue(g.body.y < d.top)
        }
    }

    @Test fun everyDistrictOffersTwoPermanentPiecesEvenAtFullHealth() {
        val g = game()
        val pieces = g.world.cells.filter { it.heartPiece }
        for (z in 0 until Atlas.ZONES) {
            val pair = pieces.filter { it.zone == z }
            assertEquals(1,pair.count { it.trail == Trail.REFUGE })
            assertEquals(1,pair.count { it.kind == Place.SUMMIT })
            val course = g.world.cells.filter { it.zone == z && it.course }
            assertEquals(1,course.count { it.climb })
            assertEquals(1,course.count { it.kind == Place.CRUMBLE })
            assertTrue(course.size in 3..8)
        }
        for ((i,c) in pieces.withIndex()) {
            assertTrue(c.prize)
            g.visit(c,c.pickupX)
            assertFalse(c.prize)
            assertEquals(i+1,g.heartPieces)
            assertEquals(5+(i+1)/3,g.capacity)
            assertEquals(g.capacity,g.health)
            g.world.unlock(Doors.ALL)
            g.update(idle)
            assertFalse(c.prize)
        }
        assertEquals(9,g.capacity)
        assertEquals(0,g.gear or g.memories or g.skySeen)
        g.begin(0x1af142)
        assertEquals(0,g.heartPieces)
        assertEquals(5,g.capacity)
        assertTrue(pieces.all { it.heartPiece })
    }

    @Test fun switchbacksCanBeClimbedInBothOrientationsWithNoUpgrades() {
        val a = Atlas()
        val b = Runner(a)
        val orientations = mutableSetOf<Int>()
        for (seed in 0..8) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            for (c in a.cells) if (c.kind == Place.SWITCHBACK) {
                val first = c.blocks[c.count-2]
                val second = c.blocks[c.count-1]
                val dir = if (first.left < second.left) -1 else 1
                orientations.add(dir)
                b.reset(c.centerX,c.y+16)
                fun hop(steer: Int, ticks: Int, height: Int) {
                    repeat(95) {
                        b.step(if (it < ticks) steer else 0,false,false,it == 0,true,false)
                    }
                    assertEquals(height,b.y,"seed $seed room ${c.id}, x=${b.x-c.x}")
                    assertTrue(b.grounded)
                }
                hop(dir,28,first.top)
                hop(-dir,63,second.top)
                hop(dir,30,c.y+256)
            }
        }
        assertEquals(2,orientations.size)
    }

    @Test fun ordinaryJumpsCrossTheHazardsInEitherDirection() {
        val a = Atlas()
        val b = Runner(a)
        for (seed in 0..8) {
            a.generate(seed)
            a.openEmpyrean()
            a.unlock(Doors.ALL)
            for (c in a.cells) if (c.crossing) for (dir in listOf(-1,1)) {
                b.reset(c.x+if (dir < 0) 315 else 5,c.y+16)
                // Allow the brittle shelf to return before turning back.
                repeat(110) { a.moveLifts(it,b) }
                var t = 0
                var jumps = 0
                // Run across bare gaps. On the longer pools take off from
                // the lip with a shorter jump to land on the lone shelf.
                val highBank = c.pitBank == 40 && c.ramp
                val takeoff = if (c.openGap) c.pitBank-20 else if (highBank) 34 else 21
                while ((b.x-c.centerX)*dir < 160-c.pitBank && t++ < 300) {
                    a.moveLifts(t,b)
                    val jump = (b.x-c.centerX)*dir >= takeoff-160 && b.grounded
                    if (jump) jumps++
                    val brake = !c.openGap && c.kind == Place.CROSSING && c.pitBank == 56 && jumps == 1 && t > 27
                    val hold = !highBank || jumps > 1 || t < 45
                    b.step(if (brake) 0 else dir,c.openGap,false,jump,hold,false)
                    assertFalse(c.pitHits(b,t),"seed $seed room ${c.id}, x=${b.x-c.x}")
                }
                assertTrue(t < 300)
                if (c.openGap) assertEquals(1,jumps)
            }
        }
    }

    @Test fun newRoomsFitBothRenderers() {
        val r = RenderContext(512)
        for (seed in listOf(1,42,0x1af142)) {
            val g = game(seed)
            g.capacity = 21
            g.health = 21
            for (c in g.world.cells) if (c.course || c.crossing || c.wallVent || c.spikeBed || c.kind == Place.SWITCHBACK) {
                g.visit(c,c.x+32)
                g.cameraX = c.centerX
                g.cameraY = c.y+105
                for (mesh in listOf(false,true)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount,"seed $seed room ${c.id}")
                }
            }
        }
    }
}
