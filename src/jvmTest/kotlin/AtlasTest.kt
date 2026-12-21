package game.astralia

import kotlin.test.Test
import kotlin.test.assertTrue

class AtlasTest {
    @Test fun movementCannotCrossSealedEdgesOrTheRim() {
        val a = Atlas()
        val body = Runner(a).apply { gear = Gear.BOOSTER }
        val random = kotlin.random.Random(180)
        for (seed in listOf(1, 43, 873, 4019, 9999)) {
            a.generate(seed)
            for (keys in intArrayOf(0, 1, 7, 31)) {
                a.unlock(keys)
                for (c in a.cells) if (a.accessible(c.zone,keys)) {
                    body.reset(if (c.exits and Way.S != 0) c.x+160 else c.x+80,c.y+16)
                    var old = c
                    repeat(12) {
                        val dir = random.nextInt(-1,2)
                        val jump = random.nextBoolean()
                        val down = random.nextInt(4) == 0
                        val up = !down && random.nextBoolean()
                        repeat(random.nextInt(5,60)) { tick ->
                            body.step(dir,true,down,jump && tick == 0,jump,down,keys != 0,up=up)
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
        val player = Runner(a).apply { gear = gear or Gear.SLIDE }
        val used = BooleanArray(12*2)
        for (seed in 1..16) {
            a.generate(seed)
            a.unlock(31)
            for (c in a.cells) {
                if (c.zone < 0 || c.lair >= 0 || c.exits and Way.N != 0 || c.room >= 0) continue
                for (sign in intArrayOf(1,-1)) {
                    val entrance = if (sign > 0) Way.W else Way.E
                    if (c.exits and entrance == 0) continue
                    used[c.variant*2 + if (sign > 0) 0 else 1] = true
                    val rock = (0 until c.count).any { c.blocks[it].shape == WorldArt.ROCK }
                    val tunnel = (0 until c.count).any { c.blocks[it].shape == WorldArt.TUNNEL }
                    val x = c.x + if (sign > 0) 8 else 312
                    player.reset(x,c.y+16)
                    for (t in 0..155) {
                        player.step(sign,false,tunnel && t==47,rock && t==39,rock,false)
                        if ((player.x-x)*sign >= 201) break
                    }
                    check((player.x-x)*sign >= 201 && player.y >= c.y+16) {
                        "seed $seed, variant ${c.variant}, side $sign, cell ${c.id}, local ${player.x-c.x} ${player.y-c.y}"
                    }
                }
            }
        }
        assertTrue(used.all { it })
    }

    @Test fun sampledSeedsHaveReciprocalLinksAndBothProgressionOrders() {
        val atlas = Atlas()
        val steps = intArrayOf(-1, 1, -Atlas.COLS, Atlas.COLS)
        val queue = IntArray(atlas.cells.size)
        val seen = BooleanArray(queue.size)
        var small = queue.size
        var large = 0
        for (i in 0..10_000) {
            val seed = when (i) {
                1 -> 0xffffff
                2 -> 0x1af142
                else -> i * 0x61c887 and Atlas.MAX_SEED
            }
            atlas.generate(seed)
            for (c in atlas.cells) {
                if (c.cracks and Way.E != 0) {
                    val east = atlas.cells[c.id+1]
                    check(c.zone == east.zone && c.zone >= 0 && !c.boss && !east.boss)
                    check(east.cracks and Way.W != 0 && c.links and Way.E == 0)
                }
            }
            for (z in 0 until Atlas.ZONES) check(atlas.cells.count { it.zone == z && it.shrine && !it.enemy && !it.boss } == 1)
            for (id in atlas.lairs) {
                val c = atlas.cells[id]
                check(c.boss && c.lair == id && atlas.cells[id+1].lair == id && c.links and Way.E != 0)
            }
            for (gear in intArrayOf(Gear.BOOSTER,Gear.RAPID,Gear.WARD,Gear.COIL,Gear.ECHO,Gear.SLIDE,Gear.HALO,Gear.LANCE,Gear.JETS,Gear.BREAKER,Gear.PINION,Gear.KINETIC)) {
                check(atlas.cells.count { it.item == gear } == 1)
            }
            for (z in 0 until Atlas.ZONES) {
                val front = atlas.cells[atlas.entrances[z]]
                val back = atlas.cells[atlas.backDoors[z]]
                check(front.zone == z && back.zone == z && front !== back)
                check(!front.interior && !back.interior && front.door >= 0 && back.door >= 0)
                check(atlas.cells.count { it.zone == z && it.chart } == 1)
                check(atlas.cells.count { it.zone == z && it.shard } == 1)
                check(atlas.cells.count { it.zone == z && it.door >= 0 } == 6)
            }
            // The lesson and both halves of the west gateway must precede
            // every possible slide gate, including a start at column one.
            val porch = atlas.cells[atlas.start-1]
            val front = atlas.cells[porch.door]
            check(porch.lock == Doors.BOOST && porch.links and Way.E != 0)
            check(front.links and Way.E != 0 && atlas.cells[front.id+1].item == Gear.SLIDE)
            check(!front.underpass && !atlas.cells[front.id+1].underpass)
            val station = atlas.cells[front.id+Atlas.COLS+2]
            check(station.chart && station.exits and Way.N != 0)
            check(atlas.cells[station.id+Atlas.COLS].item == Gear.JETS)
            for (c in atlas.cells) {
                if (c.item == Gear.BREAKER) check(c.vault && c.zone == 0)
                if (c.item == Gear.PINION) check(c.vault && c.zone == 1)
                if (c.item == Gear.KINETIC) check(c.vault && c.zone == 2)
                if (c.feature) check(c.item == 0 && c.door < 0 && c.lair < 0 && !c.underpass && c.shortcutWalls == 0)
            }
            val size = atlas.cells.count { it.zone >= 0 }
            small = minOf(small, size)
            large = maxOf(large, size)
            for (keys in intArrayOf(0,1,3,5,7,11,15,21,23,31)) {
                atlas.unlock(keys)
                var n = 1
                var j = 0
                queue[0] = atlas.start
                seen.fill(false)
                seen[atlas.start] = true
                while (j < n) {
                    val i = queue[j++]
                    val c = atlas.cells[i]
                    check(c.zone >= 0)
                    // With all optional gear, only the current relics limit doors.
                    if (c.door >= 0 && Doors.open(c.lock,keys,Gear.BOOSTER or Gear.ECHO) && !seen[c.door]) {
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
                        val y = c.y + if (c.item == Gear.BOOSTER) 96 else 16
                        check((0 until c.count).any { k ->
                            val b = c.blocks[k]
                            b.top == y && x - Runner.RADIUS >= b.left && x + Runner.RADIUS <= b.right
                        }) { "No landing under pickup in seed $seed, keys $keys, cell ${c.id}" }
                    }
                    val allowed = when (c.zone) {
                        0 -> true
                        1, 2 -> keys > 0
                        4 -> keys and 2 != 0
                        5 -> keys and 4 != 0
                        3 -> keys == 31
                        else -> false
                    }
                    val reachable = allowed && (!c.vault || Doors.open(Doors.inner[c.zone],keys,Gear.BOOSTER or Gear.ECHO))
                    check(seen[c.id] == reachable) { "seed $seed, keys $keys, cell ${c.id}" }
                }
                for (z in 0 until Atlas.ZONES) check(atlas.cells[atlas.lairs[z]].boss && atlas.cells[atlas.lairs[z]].zone == z)
            }
        }
        println("Sampled seeds passed. Active cell counts $small..$large.")
        assertTrue(small >= 300 && large <= 500 && large > small)
    }
}
