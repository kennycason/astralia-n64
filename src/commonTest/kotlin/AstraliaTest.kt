package game.astralia

import com.kengine.PortableFrameDriver
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import kotlin.test.*

class AstraliaTest {
    private fun press(vararg keys: InputButton) = InputState().apply { for (k in keys) set(k) }
    private fun atlas() = Atlas().apply { generate(1) }
    private fun launch(vararg keys: InputButton) = Aim().apply { pointBurst(press(*keys),true) }

    @Test fun chargeStoreBurstAndTimeout() {
        val a = atlas()
        val c = a.cells[a.start]
        val b = Runner(a).apply { gear = Gear.BOOSTER }
        repeat(2) { lap ->
            b.reset(c.x+80,c.y+16)
            repeat(95) { b.step(1,true,false,false,false,false) }
            assertTrue(b.boosted && b.vx == 6*Runner.ONE)
            b.step(0,false,true,false,false,true)
            assertTrue(b.bank == 210 && !b.boosted && b.vx == 0)
            val x = b.x
            if (lap == 0) {
                b.step(1,false,false,false,false,false,launch=launch(InputButton.RIGHT))
                repeat(25) { b.step(0,false,false,false,false,false) }
                assertEquals(x+260,b.x)
                assertEquals(0,b.bank)
                assertEquals(0,b.burst)
            } else {
                repeat(210) { b.step(0,false,false,false,false,false) }
                assertEquals(0,b.bank)
                b.step(0,false,false,true,true,true,launch=launch(InputButton.UP))
                assertEquals(0,b.burst)
                assertTrue(b.jumped)
            }
        }
    }

    @Test fun burstStopsAtAClosedWall() {
        val a = atlas()
        val c = a.cells[a.start]
        val b = Runner(a).apply { gear = Gear.BOOSTER }
        b.reset(c.x+80,c.y+16)
        repeat(95) { b.step(1,true,false,false,false,false) }
        b.step(0,false,true,false,false,true)
        val d = a.cells[a.start+1]
        d.block(WorldArt.WALL,208,16,16,224)
        b.step(1,false,false,false,false,false,launch=launch(InputButton.RIGHT))
        repeat(32) { b.step(0,false,false,false,false,false) }
        assertEquals(d.x+208-Runner.RADIUS,b.x)
        assertEquals(0,b.burst)
    }

    @Test fun slideStaysLowUnderARoofThenStands() {
        val a = atlas()
        val c = a.cells.first { it.trail == Trail.VENT }
        val b = Runner(a).apply { gear = Gear.BOOSTER; gear = gear or Gear.SLIDE }
        b.reset(c.x+28,c.y+16)
        repeat(17) { b.step(1,true,false,false,false,false) }
        b.step(1,true,true,true,true,true)
        assertTrue(b.slide > 0)
        assertEquals(WorldArt.SLIDE,b.pose(false))
        repeat(22) { b.step(1,false,false,false,false,false) }
        assertTrue(b.crouched && b.x in c.x+128..c.x+192)
        b.step(1,false,false,true,true,false)
        assertFalse(b.jumped)
        repeat(36) { b.step(1,false,false,false,false,false) }
        assertFalse(b.crouched)
        assertTrue(b.x > c.x + 200)
    }

    @Test fun climbAndDropAcrossEveryTemplate() {
        val a = Atlas()
        for (seed in listOf(1,0x1af142,0x154fed,0,Atlas.MAX_SEED)) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            checkClimbs(a)
        }
    }

    private fun checkClimbs(a: Atlas) {
        val types = mutableSetOf<Int>()
        val b = Runner(a)
        for (c in a.cells) if (c.exits and Way.N != 0 && c.kind != Place.CHIMNEY && c.kind != Place.SWITCHBACK && !c.climb && c.basin == 0 && c.wingGate == 0) {
            types.add(c.variant)
            b.reset(c.x+160,c.y+16)
            val heights = listOf(c.y+16, c.blocks[c.count-2].top, c.blocks[c.count-1].top, c.y+256)
            for (level in 1..3) {
                repeat(95) { b.step(0,false,false,it==0,true,false) }
                assertEquals(heights[level],b.y,"seed ${a.seed} cell ${c.id} at level $level")
                assertTrue(b.grounded)
            }
            for (level in 2 downTo 0) {
                repeat(80) { b.step(0,false,it==0,it==0,it==0,true) }
                assertEquals(heights[level],b.y,"seed ${a.seed} cell ${c.id} at level $level")
            }
        }
        assertEquals(12,types.size)
    }

    @Test fun onlyAChargedRunnerCanBreakShortcutsFromEitherDirection() {
        val a = atlas()
        for (dir in listOf(1,-1)) {
            val side = if (dir > 0) Way.E else Way.W
            val back = if (dir > 0) Way.W else Way.E
            val c = a.cells.first { it.cracks and side != 0 }
            val next = a.cells[c.id+dir]
            val b = Runner(a).apply { gear = Gear.BOOSTER or Gear.BREAKER }
            val x = c.x + if (dir > 0) 26 else 294
            b.reset(x,c.y+16)
            repeat(180) { b.step(dir,false,false,false,false,false) }
            assertEquals(c.x + if (dir > 0) 297 else 23,b.x)
            assertTrue(c.exits and side == 0 && next.exits and back == 0)
            b.reset(x,c.y+16)
            var opened = 0
            repeat(92) {
                b.step(dir,true,false,false,false,false)
                if (b.shattered) opened++
            }
            assertEquals(1,opened)
            assertSame(next,a.cell(b.x,b.y))
            a.unlock(Doors.ALL)
            assertTrue(c.exits and side != 0 && next.exits and back != 0)
            a.generate(1)
            assertTrue(c.cracks and side != 0 && next.cracks and back != 0)
        }
    }

    @Test fun wallKickAndVerticalBurst() {
        val a = atlas()
        val c = a.cells.first { it.zone == 0 && it.exits and Way.W == 0 }
        val b = Runner(a).apply { gear = Gear.BOOSTER }
        b.reset(c.x+23,c.y+16)
        b.step(-1,false,false,true,true,false)
        repeat(5) { b.step(0,false,false,false,false,false) }
        b.step(1,false,false,true,true,false)
        assertTrue(b.jumped && b.vx > 0 && b.vy > 0)
        val start = a.cells[a.start]
        for (dir in 0..1) {
            b.reset(start.x+80,start.y+16)
            repeat(95) { b.step(1,true,false,false,false,false) }
            b.step(0,false,true,false,false,true)
            val x = b.x
            val y = b.y
            val aim = if (dir == 0) launch(InputButton.UP) else launch(InputButton.UP,InputButton.RIGHT)
            b.step(dir,false,false,false,false,false,launch=aim)
            assertEquals(25,b.burst)
            assertEquals(x + dir*7,b.x)
            assertEquals(y + if (dir == 0) 10 else 7,b.y)
            assertEquals(0,b.bank)
        }
    }

    @Test fun holdingRWhileTogglingZSwitchesBetweenFreeAimAndStrafe() {
        val g = Astralia()
        g.begin(1)
        val fire = press(InputButton.B,InputButton.R)
        g.update(fire)
        assertEquals(181,g.aim.y)
        fire.set(InputButton.R,false)
        fire.set(InputButton.L,false)
        fire.setLeftStick(800,600)
        repeat(16) { g.update(fire) }
        val x = g.body.x
        fire.set(InputButton.R)
        repeat(15) { g.update(fire) }
        assertEquals(x,g.body.x)
        assertEquals(204,g.aim.x)
        assertEquals(153,g.aim.y)
        fire.setLeftStick(0,0)
        g.update(fire)
        assertEquals(153,g.aim.y)
        fire.set(InputButton.Z)
        fire.setLeftStick(-900,0)
        repeat(15) { g.update(fire) }
        val stop = g.body.x
        assertTrue(stop < x && g.body.vx < 0)
        assertTrue(g.aim.locked && !g.aim.planted)
        assertEquals(256,g.aim.x)
        fire.set(InputButton.Z,false)
        g.update(fire)
        assertTrue(g.aim.planted)
        assertEquals(stop,g.body.x)
        assertEquals(0,g.body.vx)
        assertEquals(-256,g.aim.x)
        fire.setLeftStick(0,-1000)
        g.update(fire)
        assertEquals(-256,g.aim.y)
        assertFalse(g.body.crouched)
        g.update(InputState())
        assertFalse(g.aim.locked)
        g.update(press(InputButton.B,InputButton.L))
        assertEquals(-181,g.aim.y)
    }

    @Test fun runningAcrossBothArenaScreensCannotLeaveOrResetTheGuardian() {
        val g = Astralia()
        g.begin(1)
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        val east = g.world.cells[c.id+1]
        val westDoor = g.world.cells[c.id-1]
        val right = press(InputButton.RIGHT,InputButton.Z)
        val left = press(InputButton.LEFT,InputButton.Z)
        g.body.gear = Gear.BOOSTER or Gear.BREAKER
        g.body.reset(c.x-26,c.y+16)
        repeat(42) { g.update(right) }
        assertTrue(g.inBattle)
        g.awaitArrival()
        assertTrue(g.inBattle)
        assertTrue(c.gates and Way.W != 0)
        assertEquals(0,westDoor.exits and Way.E)
        g.strike(3)
        val wounded = g.fight.health
        val t = g.fight.time
        repeat(160) { g.update(right) }
        assertSame(east,g.here)
        assertEquals(c.x+617,g.body.x)
        repeat(100) { g.update(left) }
        g.update(press(InputButton.DOWN))
        g.update(press(InputButton.LEFT,InputButton.R))
        assertTrue(g.body.burst > 0)
        repeat(58) { g.update(left) }
        assertEquals(c.x+23,g.body.x)
        assertEquals(0,g.body.burst)
        assertEquals(0,g.breachTicks)
        assertEquals(t+320,g.fight.time)
        assertTrue(g.inBattle)
        assertEquals(wounded,g.fight.health)
        g.strike(wounded)
        assertFalse(g.inBattle)
        assertTrue(westDoor.exits and Way.E != 0)
        repeat(20) { g.update(left) }
        assertSame(westDoor,g.here)
    }

    @Test fun respawnReopensTheApproachForAnotherTry() {
        val g = Astralia()
        val p = InputState()
        g.begin(1)
        g.awaken(0)
        val c = g.world.cells[g.world.lairs[0]]
        val exits = c.exits
        g.body.reset(c.x+1,c.y+16)
        g.update(p)
        assertEquals(c.x+1,g.body.x)
        assertFalse(g.inBattle)
        g.body.reset(c.x+85,c.y+16)
        g.update(p)
        g.awaitArrival()
        g.strike(2)
        g.grace = 0
        g.health = 1
        g.fight.emit(g.body.x,g.body.y+10,0,0)
        g.update(p)
        assertEquals(1,g.deathTicks)
        repeat(DEATH_DURATION-1) { g.update(p) }
        assertEquals(g.world.start,g.here.id)
        assertEquals(0,c.gates)
        assertEquals(exits,c.exits)
        g.body.reset(c.x+80,c.y+16)
        g.update(p)
        g.awaitArrival()
        assertTrue(g.inBattle)
        assertEquals(g.fight.maximum,g.fight.health)
    }

    @Test fun equipmentIsPhysicalAndOneUsePerRun() {
        val g = Astralia()
        g.begin(1)
        assertFalse(g.body.hasBooster)
        val p = InputState()
        for (i in intArrayOf(Gear.BOOSTER,Gear.COIL,Gear.RAPID,Gear.WARD,Gear.ECHO)) {
            val c = g.world.cells.first { it.item == i }
            if (c.enemy) {
                g.body.reset(c.centerX,c.y+16)
                g.update(InputState())
                g.strike(g.fight.health)
            }
            g.body.reset(c.itemX,c.itemY-20)
            g.update(p)
            assertEquals(0,c.item)
            assertTrue(g.gear and i != 0)
        }
        assertTrue(g.body.hasBooster)
        g.begin(1)
        assertFalse(g.body.hasBooster)
        assertEquals(0,g.gear)
    }

    @Test fun optionalGearChangesMovementShotsAndDamage() {
        val g = Astralia()
        g.begin(1)
        val idle = InputState()
        val start = g.here
        val fire = press(InputButton.B)
        repeat(8) { g.update(fire) }
        assertEquals(1,g.shots.count { it.life > 0 })
        for (item in intArrayOf(Gear.BOOSTER,Gear.COIL,Gear.RAPID,Gear.WARD)) {
            val c = g.world.cells.first { it.item == item }
            if (c.enemy) {
                g.body.reset(c.centerX,c.y+16)
                g.update(InputState())
                g.strike(g.fight.health)
            }
            g.body.reset(c.itemX,c.itemY-20)
            g.update(idle)
        }
        for (bolt in g.shots) bolt.life = 0
        g.body.reset(start.x+80,start.y+16)
        repeat(8) { g.update(fire) }
        assertEquals(2,g.shots.count { it.life > 0 })

        // The two test shots alert the mantis across the seam. Save the
        // ward for the controlled hits below while measuring run speed.
        g.grace = 100
        val sprint = press(InputButton.RIGHT,InputButton.Z)
        repeat(95) { g.update(sprint) }
        assertTrue(g.body.boosted)
        g.update(press(InputButton.DOWN))
        assertEquals(360,g.body.bank)

        // Simulate direct hits at a safe distance from the Lantern itself.
        g.awaken(0)
        val arena = g.world.cells[g.world.lairs[0]]
        g.body.reset(arena.x+80,arena.y+16)
        g.update(idle)
        g.awaitArrival()
        fun hit() {
            g.grace = 0
            g.fight.petals.first().apply {
                px = g.body.x * Runner.ONE
                py = (g.body.y+10) * Runner.ONE
                dx = 0
                dy = 0
                gravity = 0
                life = 10
            }
            g.update(idle)
        }
        hit()
        assertEquals(g.capacity,g.health)
        assertEquals(480,g.ward)
        hit()
        assertEquals(g.capacity-1,g.health)
        // Isolate the ward timer from the next round of attacks.
        g.grace = 480
        repeat(480) { g.update(idle) }
        assertEquals(0,g.ward)
        hit()
        assertEquals(g.capacity-1,g.health)
        assertEquals(480,g.ward)
    }

    @Test fun sharedCodesKeepTheirOriginalLayoutsAcrossRerolls() {
        val world = Atlas()
        // Record the full layout plus the original map outside the optional
        // spires. Extending a spire must preserve the rest of a shared seed.
        fun check(code: String, start: Int, booster: Int, layout: Int, main: Int) {
            val seed = Atlas.seedCode.parse(code)
            world.generate(seed)
            assertEquals(seed,world.seed)
            assertEquals(start,world.start,code)
            assertEquals(Atlas.startZone(seed),world.cells[start].zone,code)
            assertEquals(Gear.BOOSTER,world.cells[booster].item,code)
            var hash = 1
            var outside = 1
            for (c in world.cells) if (c.zone >= 0) {
                fun add(value: Int) {
                    hash = hash*31+value
                    if (!c.course) outside = outside*31+value
                }
                add(c.id)
                add(c.zone)
                add(c.room)
                add(c.links)
                add(c.exits)
                add(c.gates)
                add(c.kind)
                add(c.variant)
                add(c.door)
                add(c.item)
                add(if (c.enemy) 1 else 0)
                add(c.lair)
            }
            assertEquals(main,outside,code)
            assertEquals(layout,hash,code)
        }
        check("000000",61,107,-215590905,-1925364062)
        check("000002",434,344,2113073661,-918616800)
        check("1AF142",6,52,1777836569,-1170165124)
        check("FFFFFF",247,294,-2022929958,467957799)
        check("0D49F6",426,337,-889331964,-2007350349) // Five rejected layouts before success.
        check("000000",61,107,-215590905,-1925364062)
    }

    @Test fun bootRandomnessOnlySelectsTheSuggestedWorld() {
        val first = Astralia(rolls = kotlin.random.Random(15))
        val second = Astralia(rolls = kotlin.random.Random(16))
        assertNotEquals(first.seed,second.seed)
        val code = first.seed
        second.seed = code
        for (game in listOf(first,second)) {
            game.update(press(InputButton.START))
            assertEquals(code,game.world.seed)
        }
        for (c in first.world.cells) {
            val other = second.world.cells[c.id]
            assertEquals(c.links,other.links)
            assertEquals(c.variant,other.variant)
            assertEquals(c.item,other.item)
        }
    }

    @Test fun titleRollIsStableAndOnlySeedFocusEditsIt() {
        val g = Astralia()
        val none = InputState()
        fun tap(key: InputButton) {
            g.update(press(key))
            g.update(none)
        }
        val roll = g.seed
        assertTrue(roll in 0..Atlas.MAX_SEED)
        repeat(200) { g.update(none) }
        tap(InputButton.C_UP)
        assertEquals(roll,g.seed)
        tap(InputButton.DOWN)
        assertTrue(g.seedFocus)
        g.seed = 0xffffff
        tap(InputButton.C_UP)
        assertEquals(0,g.seed)
        tap(InputButton.C_DOWN)
        assertEquals(0xffffff,g.seed)
        for (nibble in intArrayOf(1,10,15,1,4,2)) {
            tap(InputButton.RIGHT)
            repeat((nibble+1)%16) { tap(InputButton.R) }
        }
        assertEquals(0x1AF142,g.seed)
        tap(InputButton.C_RIGHT)
        assertEquals(0x1AF142+100,g.seed)
        tap(InputButton.C_LEFT)
        assertEquals(0x1AF142,g.seed)
        tap(InputButton.UP)
        tap(InputButton.A)
        assertEquals(0x1AF142,g.world.seed)
        assertFalse(g.title)
    }

    @Test fun seedRepeatKeepsItsCadenceAndRestartsAfterLeavingTheRow() {
        val g = Astralia()
        g.seed = 0xffffff
        g.update(press(InputButton.DOWN))
        val pad = press(InputButton.C_UP)
        repeat(24) { g.update(pad) }
        assertEquals(0,g.seed)
        repeat(4) { g.update(pad) }
        assertEquals(1,g.seed)
        g.update(pad)
        assertEquals(2,g.seed)
        pad.set(InputButton.C_RIGHT)
        g.update(pad)
        assertEquals(103,g.seed)
        pad.set(InputButton.UP)
        repeat(30) { g.update(pad) }
        assertFalse(g.seedFocus)
        assertEquals(103,g.seed)
        pad.set(InputButton.UP,false)
        pad.set(InputButton.DOWN)
        g.update(pad)
        assertTrue(g.seedFocus)
        assertEquals(204,g.seed)
    }

    @Test fun startAndRunCanNeverDiscardASeed() {
        val g = Astralia()
        g.begin(0x1af142)
        fun tap(vararg keys: InputButton) {
            g.update(press(*keys))
            g.update(InputState())
        }
        tap(InputButton.Z,InputButton.START)
        val t = g.tick
        repeat(20) { g.update(press(InputButton.Z,InputButton.RIGHT)) }
        assertTrue(g.paused && !g.leaveFocus)
        assertEquals(t,g.tick)
        tap(InputButton.Z,InputButton.START)
        assertFalse(g.title || g.paused)
        tap(InputButton.START)
        tap(InputButton.L)
        assertEquals(PausePage.SETTINGS,g.pausePage)
        tap(InputButton.DOWN)
        tap(InputButton.A)
        assertTrue(g.confirming && !g.leaveFocus)
        tap(InputButton.A)
        assertTrue(g.paused && !g.confirming && !g.title)
        tap(InputButton.A)
        tap(InputButton.LEFT)
        tap(InputButton.B)
        assertFalse(g.confirming || g.title)
        tap(InputButton.A)
        tap(InputButton.LEFT)
        tap(InputButton.A)
        assertTrue(g.title && !g.paused && !g.seedFocus)
        assertNotEquals(0x1af142,g.seed)
    }

    @Test fun guardiansFireAndOpenVioletInDifferentOrders() {
        for (order in listOf(listOf(0,1,4,2,5,3),listOf(0,2,5,1,4,3),listOf(5,4,2,1,0,3))) {
            val g = Astralia()
            g.begin(257)
            val render = PortableFrameDriver(g,supportsWorld3D=true,renderCapacity=512)
            val p = InputState()
            for (z in order) {
                g.awaken(z)
                val c = g.world.cells[g.world.lairs[z]]
                assertTrue(g.world.accessible(z,g.keys))
                g.body.reset(c.x+80,c.y+16)
                g.update(p)
                g.awaitArrival()
                var max = 0
                repeat(230) {
                    render.step(p)
                    max = maxOf(max,g.fight.petals.count { it.life > 0 })
                    assertEquals(0,render.render.droppedCommandCount)
                }
                assertTrue(max in 1..6,"zone $z max $max")
                g.strike(g.fight.maximum)
                assertFalse(c.boss)
                if (z != 3) {
                    assertTrue(Doors.open(Doors.inner[z],g.keys))
                    assertEquals(g.keys == Doors.ALL,g.pickupLabel == "5 CRYSTALS   SEEK THE HELL GATE")
                }
                assertTrue(g.fight.petals.none { it.life > 0 })
            }
            assertFalse(g.complete)
            assertTrue(g.world.ascended)
            assertEquals(31,g.owned)
        }
    }

    @Test fun lifeShrinesCanOnlyBeClaimedOncePerSeedRoll() {
        val g = Astralia()
        val pad = InputState()
        repeat(2) {
            g.begin(1)
            assertEquals(5,g.capacity)
            for (z in 0 until Atlas.ZONES) {
                val c = g.world.cells.first { it.zone == z && it.shrine }
                g.body.reset(c.pickupX,c.y+16)
                g.health = 1
                repeat(5) { g.update(pad) }
                assertEquals(6+z,g.capacity)
                assertEquals(g.capacity,g.health)
                assertFalse(c.shrine)
            }
        }
    }

    @Test fun seedTwoNorthwestCrossingsWithLanternGear() {
        val replay = CrossingReplay()
        val host = PortableFrameDriver(replay,supportsWorld3D=true,renderCapacity=512,audioCapacity=16)
        val pad = InputState()
        val game = replay.game
        assertEquals(2,game.world.seed)
        assertEquals(Doors.LANTERN,game.keys)
        assertEquals(Relic.PLUME,game.owned)
        assertTrue(game.body.hasSlide && game.body.airJumps == 1)
        repeat(3) {
            val visits = mutableListOf<Int>()
            val skies = mutableListOf<Int>()
            var delayed = 0
            var slides = 0
            repeat(CrossingReplay.LENGTH) { tick ->
                host.step(pad)
                val zone = game.here.zone
                if (visits.lastOrNull() != zone) visits.add(zone)
                if (game.body.slide > 0) slides++
                val r = host.render
                val world = (0 until r.commandCount).first { r.commandField(it,0) == RenderCommandType.DRAW_WORLD_3D }
                val sky = r.commandField(world,6)-WorldArt.SKY
                assertEquals(game.backdrop.zone,sky)
                if (skies.lastOrNull() != sky) skies.add(sky)
                if (sky != zone) delayed++
                if (tick == 52 || tick == 502) assertEquals(0,sky)
                if (tick == 75 || tick == 525) assertEquals(zone,sky)
                assertEquals(0,host.audio.droppedCommandCount)
                assertFalse(replay.failed,"tick $tick, cell ${game.here.id}")
            }
            assertEquals(listOf(0,2,0,4,0),visits)
            assertTrue(delayed >= 2*23)
            // The last turn ends close to the seam. Wait out the dwell.
            repeat(72) {
                game.update(pad)
                if (skies.last() != game.backdrop.zone) skies.add(game.backdrop.zone)
            }
            assertEquals(visits,skies)
            assertTrue(slides > 0)
        }
    }

    @Test fun controllerReplayAndAudio() {
        val replay = AstraliaReplay()
        val host = PortableFrameDriver(replay,supportsWorld3D=true,renderCapacity=512,audioCapacity=16)
        val p = InputState()
        repeat(2 * AstraliaReplay.LENGTH) { frame ->
            host.step(p)
            if (frame == 0) assertEquals(AudioCommandType.LOOP_MUSIC,host.audio.commandField(0,0))
            assertEquals(0,host.audio.droppedCommandCount)
            assertFalse(replay.failed, "tick $frame, relics ${replay.game.owned}, boss hp ${replay.game.fight.health}, location ${replay.game.here.id}, gear ${replay.game.gear}, px ${replay.game.body.x}, py ${replay.game.body.y}, speed ${replay.game.body.vx}")
        }
        assertTrue(host.render.budget.peak in 200..host.render.budget.capacity)
        assertTrue(host.audio.budget.peak in 1..host.audio.budget.capacity)
        assertEquals(0,host.render.budget.totalDropped)
        assertEquals(0,host.audio.budget.totalDropped)
        val g = Astralia()
        val audio = AudioContext()
        g.begin(1)
        g.audio(audio)
        audio.beginFrame()
        g.update(press(InputButton.B))
        g.audio(audio)
        assertEquals(1,audio.commandCount)
        assertEquals(AudioAssetId.sound("pulse"),audio.commandField(0,1))
        assertEquals(71,audio.commandField(0,2))
    }
}
