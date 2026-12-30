package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import kotlin.test.Test
import kotlin.test.assertTrue

class AtlasTest {
    private val Chunk.breakerRoom get() = trail == Trail.BREACH || trail == Trail.LOFT

    @Test fun movementCannotCrossSealedEdgesOrTheRim() {
        val a = Atlas()
        val body = Runner(a).apply { gear = Gear.BOOSTER }
        val aim = Aim()
        val pad = InputState()
        val random = kotlin.random.Random(180)
        for (seed in listOf(1, 43, 873, 4019, 9999)) {
            a.generate(seed)
            for (keys in intArrayOf(0, Doors.LANTERN, Doors.LANTERN or Doors.TIDE or Doors.STAG, Doors.ALL)) {
                a.unlock(keys)
                for (c in a.cells) if (a.accessible(c.zone,keys)) {
                    body.reset(if (c.kind == Place.CHIMNEY || c.exits and Way.S != 0) c.x+160 else c.x+80,c.y+16)
                    var old = c
                    repeat(12) {
                        val dir = random.nextInt(-1,2)
                        val jump = random.nextBoolean()
                        val down = random.nextInt(4) == 0
                        val up = !down && random.nextBoolean()
                        pad.set(InputButton.UP,up)
                        pad.set(InputButton.LEFT,dir < 0)
                        pad.set(InputButton.RIGHT,dir > 0)
                        aim.pointBurst(pad,body.grounded)
                        repeat(random.nextInt(5,60)) { tick ->
                            body.step(dir,true,down,jump && tick == 0,jump,down,
                                launch=if (tick == 0 && !jump && body.bank > 0) aim else null)
                            val here = a.cell(body.x,body.y)
                            if (old !== here) {
                                val side = when (here.id-old.id) {
                                    1 -> Way.E
                                    -1 -> Way.W
                                    Atlas.COLS -> Way.N
                                    -Atlas.COLS -> Way.S
                                    else -> 0
                                }
                                // Diagonal transitions can take two open edges in a single tick.
                                val horizontal = if (here.col > old.col) Way.E else Way.W
                                val vertical = if (here.row > old.row) Way.N else Way.S
                                val middle = a.cells[old.row*Atlas.COLS + here.col]
                                check(a.accessible(here.zone,keys) && (old.exits and side != 0 ||
                                    (side == 0 && old.exits and horizontal != 0 && middle.exits and vertical != 0))) {
                                    "Seed $seed keys $keys crossed ${old.id} -> ${here.id} at ${body.x} ${body.y}"
                                }
                                old = here
                            }
                        }
                    }
                }
            }
        }
    }

    @Test fun enterFromBothSidesAndPassEveryObstacle() {
        val a = Atlas()
        val player = Runner(a)
        val used = BooleanArray(12*2)
        var plinths = 0
        var spires = 0
        for (seed in 1..16) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            for (c in a.cells) {
                if (c.zone < 0 || c.lair >= 0 || c.exits and Way.N != 0) continue
                val rocks = c.blocks.take(c.count).filter { it.shape == WorldArt.ROCK }
                if (c.room >= 0 && rocks.isEmpty()) continue
                if (rocks.size == 2) {
                    if (rocks[0].left == rocks[1].left) spires++ else plinths++
                }
                val tunnel = (0 until c.count).any { c.blocks[it].shape == WorldArt.TUNNEL }
                player.gear = if (tunnel) Gear.SLIDE else 0
                for (sign in intArrayOf(1,-1)) {
                    val entrance = if (sign > 0) Way.W else Way.E
                    if (c.exits and entrance == 0) continue
                    used[c.variant*2 + if (sign > 0) 0 else 1] = true
                    val x = c.x + if (sign > 0) 8 else 312
                    player.reset(x,c.y+16)
                    val distance = if (rocks.size == 2) 270 else 201
                    for (t in 0..220) {
                        val jump = player.grounded && rocks.any {
                            val gap = if (sign > 0) it.left-player.x else player.x-it.right
                            it.top > player.y && gap in 0..30
                        }
                        player.step(sign,false,tunnel && t==47,jump || tunnel && t==47,true,false)
                        if ((player.x-x)*sign >= distance) break
                    }
                    check((player.x-x)*sign >= distance && player.y >= c.y+16) {
                        "seed $seed, variant ${c.variant}, side $sign, cell ${c.id}, local ${player.x-c.x} ${player.y-c.y}"
                    }
                }
            }
        }
        assertTrue(used.all { it })
        assertTrue(spires > 0 && plinths > 0)
    }

    @Test fun roomShapesStayVariedAndStableAfterClearingTheMap() {
        val a = Atlas()
        fun interior(c: Chunk) = c.blocks.take(c.count)
            .filter { it.shape != WorldArt.WALL && it.bottom-c.y in 1..223 }
            .sortedWith(compareBy({ it.bottom }, { it.left }))
            .map { listOf(it.left-c.x,it.bottom-c.y,it.width,it.height) }
        for (seed in listOf(0,1,0x1af142,0x154fed,Atlas.MAX_SEED)) {
            a.generate(seed)
            a.unlock(Doors.ALL)
            val rooms = a.cells.filter { it.zone >= 0 && it.lair < 0 }
            val before = rooms.map(::interior)
            // Count only distinct collision layouts, ignoring scenery, exits
            // and enemies. The original halls produced about 50 per world.
            val count = before.distinct().size
            check(count >= 80) { "Only $count layouts in seed $seed" }
            println("Seed $seed, $count distinct layouts in ${rooms.size} non-boss screens")
            for (c in rooms) {
                c.enemy = false
                c.shrine = false
                c.item = 0
                c.cache = false
                c.chart = false
                c.shard = false
            }
            a.unlock(Doors.ALL)
            for ((i,c) in rooms.withIndex()) {
                check(before[i] == interior(c)) { "Terrain shifted in seed $seed, cell ${c.id}" }
            }
        }
    }

    @Test fun closedShaftSidesAlwaysHaveStoneOrALandingAtTheJoin() {
        val a = Atlas()
        for (seed in listOf(0,1,0x1af142,0x154fed,Atlas.MAX_SEED)) {
            a.generate(seed)
            for (keys in listOf(0,Doors.ALL)) {
                a.unlock(keys)
                for (c in a.cells) {
                    if (c.lair >= 0 || c.kind == Place.CHIMNEY || c.exits and Way.S == 0) continue
                    val blocks = c.blocks.take(c.count)
                    for (side in listOf(Way.W,Way.E)) {
                        if (c.exits and side != 0) continue
                        val edge = c.x+if (side == Way.W) 0 else 304
                        val wall = blocks.single { it.shape == WorldArt.WALL && it.left == edge }
                        check(wall.top == c.y+240)
                        check(wall.bottom == c.y || blocks.any {
                            it.bottom == c.y && it.top == wall.bottom && it.left <= edge && it.right >= edge+16
                        }) { "Gap at seed $seed, cell ${c.id}, side $side" }
                    }
                }
            }
        }
    }

    private fun checkOpening(atlas: Atlas, steps: IntArray) {
        val start = atlas.cells[atlas.start]
        val coastal = start.zone == 0
        check(start.zone == Atlas.startZone(atlas.seed) && start.zone != 3)
        check(!start.enemy && start.wisps == 0 && !start.feature && !start.ramp && start.lair < 0)
        check(start.item == 0 && start.door < 0 && !start.secret && !start.underpass)
        check((0 until start.count).any { k ->
            val b = start.blocks[k]
            b.top == start.y+16 && start.pickupX-Runner.RADIUS >= b.left && start.pickupX+Runner.RADIUS <= b.right
        })
        if (coastal) {
            check(atlas.start == atlas.coast && atlas.boosterRoute.item == 0 && atlas.skillRoute.item == 0)
        } else {
            val boost = atlas.boosterRoute.way(start.id)
            val skill = atlas.skillRoute.way(start.id)
            check(boost != skill && atlas.boosterRoute.item == Gear.BOOSTER)
            check(atlas.skillRoute.item == Gear.SLIDE || atlas.skillRoute.item == Gear.JETS)
            for (route in arrayOf(atlas.boosterRoute,atlas.skillRoute)) {
                var room = start
                var distance = 0
                while (room.item != route.item) {
                    val way = route.way(room.id)
                    check(way.countOneBits() == 1 && room.exits and way != 0)
                    check(++distance <= OpeningRoute.LIMIT)
                    val k = way.countTrailingZeroBits()
                    room = atlas.cells[room.id+steps[k]]
                    check(room.zone == start.zone && !room.secret && !room.underpass && room.lair < 0)
                    check(room.medium == null && !room.sunblade && room.wingGate == 0)
                    check(route.way(room.id,back = true) == 1 shl (k xor 1))
                }
                check(distance >= 2 && !room.enemy && room.wisps == 0 && route.way(room.id) == 0)
            }
        }
    }

    private fun checkCoast(atlas: Atlas, steps: IntArray, coastal: Boolean) {
        val seed = atlas.seed
        val lantern = atlas.cells[atlas.lairs[0]]
        check(lantern.row == atlas.cells[atlas.coast].row+4)
        // The coast is still a continuous switchback on every map.
        var approach = atlas.coast
        var previous = -1
        var distance = 0
        while (approach != atlas.junction) {
            val c = atlas.cells[approach]
            check(c.zone == 0 && c.lair < 0 && c.door < 0 && !c.underpass && !c.shrine)
            check(c.item == if (coastal && c.id == atlas.relay) Gear.BOOSTER else 0)
            if (c.id == atlas.relay) check(distance >= 6)
            var next = -1
            for (k in steps.indices) if (c.links and (1 shl k) != 0 && c.id+steps[k] != previous) {
                check(next == -1) { "Opening shortcut in seed $seed at ${c.id}" }
                next = c.id+steps[k]
            }
            check(next >= 0 && ++distance <= 15)
            previous = approach
            approach = next
        }
        check(distance >= 10 && (coastal || atlas.cells[atlas.relay].cache))
        check(atlas.cells[atlas.junction].exits and Way.N == 0)
        for (step in intArrayOf(1,1,1,Atlas.COLS,-1,Atlas.COLS)) {
            val c = atlas.cells[approach]
            check(c.lair < 0 && !c.underpass && (!c.enemy || !c.sentry))
            val side = when (step) { 1 -> Way.E; -1 -> Way.W; else -> Way.N }
            check(c.exits and side != 0)
            approach += step
        }
        check(approach < lantern.id && atlas.cells[lantern.id-1].feature)
        check(atlas.cells[atlas.junction+1].medium == MediumEnemy.PETAL_MANTIS)
        for (id in approach until lantern.id) check(atlas.cells[id].exits and Way.E != 0)
    }

    @Test fun sampledSeedsHaveFreeRoutesReciprocalSealsAndOptionalRewards() {
        val atlas = Atlas()
        val steps = intArrayOf(-1, 1, -Atlas.COLS, Atlas.COLS)
        val queue = IntArray(atlas.cells.size)
        val seen = BooleanArray(queue.size)
        // Stop at sleeping halls and do not use vaults or slide shortcuts.
        // On the last leg start at the gate and stay inside Violet Deep.
        fun traceApproaches(start: Int, deep: Boolean) {
            queue[0] = start
            seen.fill(false)
            seen[start] = true
            var read = 0
            var tail = 1
            while (read < tail) {
                val c = atlas.cells[queue[read++]]
                if (!deep) check(c.zone != 3)
                if (c.lair >= 0 || c.slideGate) continue
                if (c.id == atlas.entrances[c.zone] && (!deep || c.zone == 3)) {
                    check(Doors.open(c.lock,if (deep) Doors.ALL else 0))
                    seen[c.door] = true
                    queue[tail++] = c.door
                }
                for (k in steps.indices) if (c.exits and (1 shl k) != 0) {
                    val id = c.id+steps[k]
                    if (!seen[id] && (!deep || atlas.cells[id].zone == 3)) {
                        seen[id] = true
                        queue[tail++] = id
                    }
                }
            }
        }
        val patrols = IntArray(Atlas.ZONES)
        val runner = Runner(atlas).apply { gear = Gear.BOOSTER or Gear.BREAKER }
        val origins = BooleanArray(Atlas.SURFACE*Atlas.COLS)
        val openings = mutableSetOf<Pair<Int,Int>>()
        val districts = IntArray(Atlas.ZONES)
        val routes = Array(Atlas.ZONES) { mutableSetOf<Int>() }
        var small = queue.size
        var large = 0
        for (i in 0..10_000) {
            val seed = when (i) {
                1 -> 0xffffff
                2 -> 0x1af142
                else -> i * 0x61c887 and Atlas.MAX_SEED
            }
            atlas.generate(seed)
            origins[atlas.start] = true
            val start = atlas.cells[atlas.start]
            val coastal = start.zone == 0
            districts[start.zone]++
            checkOpening(atlas,steps)
            if (coastal) {
                openings.add((atlas.ascent-atlas.start) to (atlas.ascent+Atlas.COLS-atlas.relay))
            } else {
                val boost = atlas.boosterRoute.way(start.id)
                val skill = atlas.skillRoute.way(start.id)
                routes[start.zone].add(boost or (skill shl 4) or (atlas.skillRoute.item shl 8))
            }
            checkCoast(atlas,steps,coastal)
            check(atlas.cells.count { it.interior && it.wingGate == 2 } == 2)
            check(atlas.cells.count { it.trail == Trail.BREACH } == 3) { "Missing outdoor climb in seed $seed" }
            check(atlas.cells.count { !it.interior && it.item != 0 } == 13)
            for (base in atlas.cells) if (base.trail == Trail.BREACH) {
                val prize = atlas.cells[base.id+Atlas.COLS]
                check(base.links == Way.N && base.wingGate == 1 && base.cracks.countOneBits() == 1)
                check(prize.trail == Trail.LOFT && prize.links == Way.S && prize.cracks == 0)
                check(base.door < 0 && prize.door < 0 && !prize.interior)
                check(base.blocks[0].shape == WorldArt.FLOOR)
                check((0 until prize.count).any { k ->
                    val roof = prize.blocks[k]
                    !roof.oneWay && roof.bottom == prize.y+224 && roof.width == 320
                })
            }
            check(atlas.cells.count { it.trail == Trail.PRIZE } == 5)
            check(atlas.cells.count { it.trail == Trail.SPUR } >= 48)
            patrols.fill(0)
            var trials = 0
            for (c in atlas.cells) {
                if (c.trial) {
                    trials++
                    check(c.shielded && c.exits == c.links && c.shortcutWalls == 0)
                    check(if (c.belfry) c.links == Way.W || c.links == Way.E else c.links == Way.S)
                }
                if (c.spikeBed) {
                    check(c.id != atlas.start && !c.interior && c.lair < 0 && c.medium == null)
                    check(c.basin == 3 || c.links == (Way.W or Way.E))
                    check(c.seals == 0 && c.shortcutWalls == 0 && !c.ramp && !c.feature)
                    check(c.item == 0 && c.door < 0 && !c.shrine && c.wingGate == 0)
                    check(atlas.boosterRoute.way(c.id) == 0 && atlas.skillRoute.way(c.id) == 0)
                }
                if (c.ventSide != 0) {
                    check(c.seals == 0 && c.shortcutWalls == 0)
                    if (c.floorVent) check(c.zone >= 2 && c.links == (Way.W or Way.E))
                    else {
                        check(c.wallVent && c.zone >= 1 && c.links and Way.N != 0)
                        check(c.links and c.ventSide == 0 && !c.enemy && c.wisps == 0)
                        check(!c.course && c.wingGate == 0 && c.kind != Place.CHIMNEY && c.kind != Place.SWITCHBACK)
                    }
                    check(c.id != atlas.start && c.lair < 0 && !c.interior && !c.ramp && !c.feature)
                    check(c.item == 0 && c.door < 0 && !c.shrine && !c.cache && c.medium == null)
                    check(atlas.boosterRoute.way(c.id) == 0 && atlas.skillRoute.way(c.id) == 0)
                }
                if (c.ramp) {
                    check(!c.enemy && c.wisps == 0 && !c.shrine && c.item == 0 && !c.cache && c.door < 0)
                    check(!c.feature && !c.secret && c.shortcutWalls == 0 && c.links and Way.S == 0)
                    if (c.links and Way.E != 0)
                        check(c.rampRise(c.x+320) == atlas.cells[c.id+1].rampRise(c.x+320))
                    if (c.links and Way.W != 0)
                        check(c.rampRise(c.x) == atlas.cells[c.id-1].rampRise(c.x))
                }
                if (c.wisps != 0) {
                    check(c.zone >= 0 && !c.secret && !c.feature && !c.underpass)
                    check(c.medium == null && c.lair < 0 && c.door < 0 && c.wingGate == 0)
                    check(!c.shrine && !c.chart && !c.shard && c.item == 0)
                }
                if (c.trail == Trail.ALCOVE) check(c.links == c.seals && c.seals.countOneBits() == 1)
                for (d in steps.indices) if (c.links and (1 shl d) != 0) {
                    val other = atlas.cells[c.id+steps[d]]
                    val sealed = c.seals and (1 shl d) != 0
                    check(sealed == (other.seals and (1 shl (d xor 1)) != 0))
                    if (c.zone != other.zone && (c.zone == 3 || other.zone == 3)) {
                        check(sealed && atlas.sealKey(c,1 shl d) == Doors.ALL)
                    }
                }
                val kind = c.medium
                if (kind != null) {
                    check(kind.ordinal == c.zone && c.enemy && !c.sentry && !c.mutation)
                    if (c.guarded) {
                        check(c.item != 0 && c.links == Way.S && atlas.cells[c.id-Atlas.COLS].wingGate != 0)
                        continue
                    }
                    check((c.id == atlas.junction+1 || c.room != atlas.cells[atlas.lairs[c.zone]].room) && c.lair < 0)
                    check(!c.feature && !c.underpass && c.kind != Place.CHIMNEY && c.kind != Place.WORKS)
                    check(c.zone != 0 || !c.interior || c.vault)
                    check(c.door < 0 && !c.chart && !c.shard && !c.cache && !c.shrine && c.item == 0)
                    check(c.links and (Way.W or Way.E) != 0)
                    if (c.col > 0) check(atlas.cells[c.id-1].medium == null)
                    if (c.links and Way.N != 0) check(atlas.cells[c.id+Atlas.COLS].medium == null)
                    for (j in 0 until c.count) {
                        val b = c.blocks[j]
                        check(b.oneWay || b.left >= c.x+304 || b.right <= c.x+16 ||
                            b.top <= c.y+16 || b.bottom >= c.y+224)
                    }
                    patrols[c.zone]++
                }
                if (c.cracks and Way.E != 0) {
                    val east = atlas.cells[c.id+1]
                    check(c.zone == east.zone && c.zone >= 0 && !c.boss && !east.boss)
                    check(east.cracks and Way.W != 0 && c.links and Way.E == 0)
                }
            }
            check(trials == 11)
            check(patrols.all { it in 3..7 }) { "Patrols in seed $seed ${patrols.toList()}" }
            for (z in 0 until Atlas.ZONES) check(atlas.cells.count { it.zone == z && it.shrine && !it.enemy && !it.boss } == 1)
            for (id in atlas.lairs) {
                val c = atlas.cells[id]
                check(c.boss && c.lair == id && atlas.cells[id+1].lair == id)
                for (j in id..id+1) {
                    val half = atlas.cells[j]
                    check(half.row < Atlas.SURFACE && half.door < 0 && half.shortcutWalls == 0)
                    check(half.links and (Way.W or Way.E) == (Way.W or Way.E))
                    check(!half.enemy && half.item == 0 && !half.feature && half.basin == 0)
                    val side = if (j == id) -1 else 1
                    val approach = atlas.cells[j+side]
                    val edge = half.centerX+side*160
                    check(approach.zone == half.zone)
                    check((0 until approach.count).any { k ->
                        val b = approach.blocks[k]
                        b.top == half.y+16 && edge in b.left..b.right &&
                            edge+side*32 in b.left..b.right
                    }) { "Missing landing for seed $seed, door $j" }
                }
            }
            for (z in 0 until Atlas.ZONES) {
                val first = atlas.entrances[z]
                queue[0] = first
                seen.fill(false)
                seen[first] = true
                var end = 1
                var head = 0
                while (head < end) {
                    val c = atlas.cells[queue[head++]]
                    for (i in steps.indices) {
                        if (c.links and (1 shl i) == 0) continue
                        val next = c.id+steps[i]
                        if (!seen[next] && atlas.cells[next].zone == z && atlas.cells[next].row < Atlas.SURFACE) {
                            seen[next] = true
                            queue[end++] = next
                        }
                    }
                }
                check(end == atlas.cells.count { it.zone == z && it.row < Atlas.SURFACE && !it.breakerRoom }) {
                    "Disconnected surface in zone $z for seed $seed"
                }
            }
            for (gear in intArrayOf(Gear.BOOSTER,Gear.RAPID,Gear.WARD,Gear.COIL,Gear.ECHO,Gear.SLIDE,Gear.HALO,Gear.LANCE,Gear.JETS,Gear.BREAKER,Gear.PINION,Gear.KINETIC,Gear.RIPPLE,Gear.SEEKER,Gear.SALVO,Gear.SWARM,Gear.BARRAGE,Gear.HIGH_JUMP)) {
                check(atlas.cells.count { it.item == gear } == 1)
            }
            for (z in 0 until Atlas.ZONES) {
                val front = atlas.cells[atlas.entrances[z]]
                val back = atlas.cells[atlas.backDoors[z]]
                check(front.zone == z && back.zone == z && front !== back)
                check(!front.interior && !back.interior && front.door >= 0 && back.door >= 0)
                check(atlas.cells.count { it.zone == z && it.chart } == 1)
                check(atlas.cells.count { it.zone == z && it.interior && it.item != 0 } <= 1)
                check(back.lock == Doors.inner[z])
                check(front.lock == if (z == 3) Doors.ALL else 0)
                check(atlas.cells.count { it.zone == z && it.shard } == 1)
                val top = atlas.cells.single { it.zone == z && it.instrument }
                check(top.row == Atlas.COURT+3 && top.links == Way.S && top.door < 0)
                check(!top.enemy && !top.guarded && top.wisps == 0 && top.item == 0)
                check(atlas.cells.count { it.zone == z && it.door >= 0 } == 6)
            }
            // Both halves of the Observatory gateway are open with no gear.
            val porch = atlas.cells[atlas.junction-1]
            val front = atlas.cells[porch.door]
            check(porch.lock == 0 && porch.links == (Way.E or Way.W))
            check(front.links and Way.E != 0)
            val alcove = atlas.cells[porch.id-1]
            check(if (coastal) alcove.item == Gear.SLIDE else alcove.item == 0 && alcove.cache)
            check(!front.underpass && !atlas.cells[front.id+1].underpass)
            val station = atlas.cells[front.id+Atlas.COLS+2]
            check(station.chart && station.exits and Way.N != 0)
            check(atlas.cells[station.id+Atlas.COLS].item ==
                if (atlas.skillRoute.item == Gear.JETS) Gear.SLIDE else Gear.JETS)
            for (c in atlas.cells) {
                if (c.item == Gear.BREAKER) check(c.trail == Trail.ALCOVE && c.zone == 0)
                if (c.item == Gear.PINION) check(c.vault && c.zone == 1)
                if (c.item == Gear.KINETIC) check(c.trail == Trail.ALCOVE && c.zone == 2)
                if (c.feature) check(c.item == 0 && c.door < 0 && c.lair < 0 && !c.underpass && c.shortcutWalls == 0)
            }
            // A live arena cannot be used as a through route. Each of the
            // five guardians must be a possible first fight with no gear.
            traceApproaches(atlas.start,deep=false)
            for (z in atlas.lairs.indices) {
                val id = atlas.lairs[z]
                check((seen[id] || seen[id+1]) == (z != 3)) { "First fight $z in seed $seed" }
            }
            check(seen[porch.id])
            // No first fight may depend on another one. A sealed floor
            // hatch, secret vent or dormant hall cannot be used en route.
            for (z in atlas.entrances.indices) if (z != 3)
                check(seen[atlas.entrances[z]]) { "Court $z blocked on seed $seed" }
            for (c in atlas.cells) if (c.instrument)
                check(seen[c.id] == (c.zone != 3)) { "Instrument ${c.zone} in seed $seed" }
            var seams = 0
            for (c in atlas.cells) if (c.zone == 3 && !c.interior) {
                for (k in steps.indices) if (c.links and (1 shl k) != 0) {
                    val neighbor = atlas.cells[c.id+steps[k]]
                    if (neighbor.zone != 3) {
                        check(neighbor.id == atlas.deepGate)
                        if (k >= 2) check(!neighbor.enemy && neighbor.wisps == 0 && !neighbor.slideGate)
                        seams++
                    }
                }
            }
            check(seams == 1)
            for (c in atlas.cells) if (!c.interior && (c.item == Gear.BOOSTER ||
                c.item == Gear.SLIDE || c.item == Gear.JETS)) check(seen[c.id])
            val size = atlas.cells.count { it.zone >= 0 }
            val extra = atlas.cells.count { it.course }
            check(extra in Atlas.ZONES*3..Atlas.ZONES*8 && size-extra <= 690)
            check(atlas.cells.count { it.heartPiece } == 2*Atlas.ZONES)
            small = minOf(small, size)
            large = maxOf(large, size)
            var broken = false
            for (route in intArrayOf(0,1,2,4,8,16,15,23,27,29,30,31)) {
                val keys = (if (route and 1 != 0) Doors.LANTERN else 0) or
                    (if (route and 2 != 0) Doors.TIDE else 0) or (if (route and 4 != 0) Doors.STAG else 0) or
                    (if (route and 8 != 0) Doors.MYCELIUM else 0) or (if (route and 16 != 0) Doors.WARDEN else 0)
                // Open only the three dedicated chambers. Recheck all later
                // unlocks to catch doors that reseal after a boss.
                if (route == 15) for (base in atlas.cells) if (base.trail == Trail.BREACH) {
                    val d = if (base.cracks == Way.W) 1 else -1
                    val start = base.centerX-d*(320+134)
                    runner.reset(start,base.y+16)
                    repeat(92) { runner.step(d,true,false,false,false,false) }
                    check(atlas.cell(runner.x,runner.y) === base) { "Blocked run-up in seed $seed at ${base.id}" }
                }
                if (route == 15) broken = true
                atlas.unlock(keys)
                if (keys == Doors.ALL) {
                    traceApproaches(atlas.deepGate,deep=true)
                    val orrery = atlas.cells.single { it.zone == 3 && it.instrument }
                    check(seen[orrery.id]) { "Orrery behind Iris in seed $seed" }
                }
                var n = 1
                var j = 0
                queue[0] = atlas.start
                seen.fill(false)
                seen[atlas.start] = true
                while (j < n) {
                    val i = queue[j++]
                    val c = atlas.cells[i]
                    check(c.zone >= 0)
                    // No movement gear or beam is needed to enter a court.
                    if (c.door >= 0 && Doors.open(c.lock,keys) && !seen[c.door]) {
                        queue[n++] = c.door
                        seen[c.door] = true
                    }
                    for (k in 0..3) if (c.exits and (1 shl k) != 0) {
                        val to = i + steps[k]
                        check(atlas.cells[to].exits and (1 shl (k xor 1)) != 0)
                        if (!seen[to]) {
                            queue[n++] = to
                            seen[to] = true
                        }
                    }
                }
                for (c in atlas.cells) {
                    if (c.door >= 0) {
                        val d = atlas.cells[c.door]
                        check(d.zone == c.zone && d.door == c.id && d.lock == c.lock)
                        check(!c.enemy && c.lair < 0 && !c.shrine && c.item == 0)
                    }
                    if (c.shrine || c.cache || c.item != 0 || c.door >= 0 || c.chart || c.shard) {
                        val x = when {
                            c.door >= 0 || c.chart || c.shard -> c.centerX
                            c.item != 0 -> c.itemX
                            else -> c.pickupX
                        }
                        val y = c.y + if (c.belfry && c.item != 0) 176 else if (c.item == Gear.BOOSTER) 96 else 16
                        check((0 until c.count).any { k ->
                            val b = c.blocks[k]
                            b.top == y && x - Runner.RADIUS >= b.left && x + Runner.RADIUS <= b.right
                        }) { "No landing under pickup in seed $seed, keys $keys, cell ${c.id}" }
                    }
                    val allowed = c.zone >= 0 && (c.zone != 3 || route == 31)
                    val aboveHatch = c.id == atlas.junction+Atlas.COLS || c.id == atlas.junction+2*Atlas.COLS
                    val reachable = allowed && (!c.breakerRoom || broken) &&
                        (!aboveHatch || keys and Doors.LANTERN != 0) &&
                        (c.trail != Trail.ALCOVE && !c.vault || Doors.open(Doors.inner[c.zone],keys))
                    check(seen[c.id] == reachable) { "seed $seed, keys $keys, cell ${c.id}" }
                }
                for (z in 0 until Atlas.ZONES) check(atlas.cells[atlas.lairs[z]].boss && atlas.cells[atlas.lairs[z]].zone == z)
            }
        }
        println("Sampled seeds passed. Active cell counts $small..$large.")
        println("Starts by district ${districts.toList()}, distinct exit and gear choices ${routes.map { it.size }}")
        for (z in districts.indices) {
            assertTrue(if (z == 3) districts[z] == 0 else districts[z] in 1700..2300)
            if (z != 0 && z != 3) assertTrue(routes[z].size >= 16)
        }
        assertTrue(origins.count { it } >= 50)
        assertTrue(openings.size >= 4)
        assertTrue(small >= 300 && large <= 690+Atlas.ZONES*8 && large > small)
    }
}
