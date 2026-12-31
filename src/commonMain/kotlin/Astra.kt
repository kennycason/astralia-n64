package game.astra

import com.kengine.PortableGame
import com.kengine.storage.NoOpPortableStorage
import com.kengine.storage.PortableStorage
import com.kengine.assets.PortableAssetCatalog
import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputEdges
import com.kengine.input.InputRepeat
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.random.Random

class Astra(
    internal val stats: Boolean = false,
    private val rolls: Random = Random.Default,
    internal val keyboardHints: Boolean = false,
    internal val streamed: Boolean = false
) : PortableGame {
    override val assets: PortableAssetCatalog get() = AstraArt
    internal val world = Atlas()
    internal val body = Runner(world)
    internal val pilgrim = Pilgrim()
    internal val aim = Aim()
    internal val burstAim = Aim()
    internal var pickupTitle = ""
        private set
    internal var pickupLabel = ""
        private set
    internal var pickupHint = ""
        private set
    internal var pickupTicks = 0
        private set
    // Allow a switch to rapid Orbit while older Echo shots are still flying.
    internal val shots = Array(21) { Bolt() }
    internal val missiles = MissileRack()
    internal val counterfire = Counterfire()
    internal val missileCount get() = (gear and Gear.MISSILES).countOneBits()
    internal val fight = Patterns()
    internal val guardianBurst = GuardianBurst()
    internal var here = world.cells[0]
        private set
    internal var backdrop = here
        private set
    private var settling = 0
    // 0 is waiting for the player, positive ticks animate the sockets, -1 is open.
    internal var gateTicks = 0
        private set
    internal val homeward get() = world.ascended && !world.cells[world.tower.hall].boss
    internal val nearHome get() = here.id == world.tower.home && homeward && atCenter
    // The camera cell and the encounter have different lifetimes.
    internal var target = here
        private set
    internal var inBattle = false
        private set
    internal var arrivalTicks = 0
        private set
    // Session preference. Both menus control the same HUD, even between runs.
    internal var showTimer = true
        private set
    internal var runTicks = 0
        private set
    internal var deaths = 0
        private set
    internal var deathTicks = 0
        private set
    internal var reviveTicks = 0
        private set
    internal var hitTicks = 0
        private set
    internal var lostHearts = 0
        private set
    internal val sparks = Array(6) { Shards() }
    private var nextSpark = 0
    internal val lessons = Lessons()
    internal var showMoves = false
        private set
    private val fighting get() = inBattle || target.enemy && !target.shielded
    internal val hydraBattle get() = inBattle && target.zone == 3
    internal val gear get() = body.gear
    internal val seekingEcho get() = keys and Doors.LANTERN != 0 && gear and Gear.ECHO == 0
    internal var ward = 0
    internal var chargeTicks = 0
        private set
    internal var haloFlash = 0
        private set
    internal var title = true
    internal var pausePage: PausePage? = null
    internal val paused get() = pausePage != null
    internal val inventory = Inventory()
    internal val mapSplits = IntArray(Atlas.ZONES)
    internal var charts = 0
        private set
    internal var heartPieces = 0
        private set
    internal var memories = 0
        private set
    internal var crossing = 0
        private set
    internal var skySeen = 0
        private set
    internal var skyTime = -1
        private set
    internal var newSkyMemory = false
        private set
    private val atCenter get() = body.grounded && body.burst == 0 && body.y == here.y+16 &&
        abs(body.x-here.centerX) <= 32
    internal val nearDoor get() = here.door >= 0 && atCenter
    internal val nearThrone get() = here.throne && atCenter
    internal val nearInstrument get() = here.instrument && atCenter
    internal fun hasSkyMemory(z: Int) = skySeen and (1 shl z) != 0
    internal fun mapped(c: Chunk) = c.zone >= 0 && (c.cosmic && !c.tower || c.seen || !c.secret &&
        (if (c.vault) memories else charts) and (1 shl c.zone) != 0)
    internal var irisFall = 0
        private set
    internal var releaseTicks = -1
        private set
    internal var complete = false
    internal var endingTick = 0
        private set
    internal var seed = 1
    internal var owned = 0
    // The arena is the authoritative record of a kill. Equipping or
    // acquiring a beam cannot open a frontier, even during a warp or retry.
    internal val keys: Int get() {
        var cleared = 0
        for (z in world.lairs.indices) {
            if (z != 3 && !world.cells[world.lairs[z]].boss) cleared = cleared or Doors.inner[z]
        }
        return cleared
    }
    internal var selected = 0
    internal var capacity = 5
    internal var health = 5
    internal var grace = 0
    internal var tick = 0
    internal var impactTicks = 0
        private set
    internal var impactX = 0
        private set
    internal var impactY = 0
        private set
    internal val window = CavernWindow()
    private val camera = CavernCamera()
    internal var cameraX = 0
    internal var cameraY = 0
    internal var breachX = 0
        private set
    internal var breachY = 0
        private set
    internal var breachTicks = 0
        private set
    internal var firing = false
    internal val palm get() = body.y + body.palmHeight
    internal var notice = ""
    internal var timer = 0
    private var checkpoint = 0
    private var cooldown = 0
    internal var recoil = 0
        private set
    private val edges = InputEdges()
    internal var titleRow = 0
        private set
    internal val seedFocus get() = titleRow == 1
    internal var hard = false
        private set
    internal var runOver = false
        private set
    internal var settingsRow = 0
        private set
    internal var seedDigit = -1
    internal var menuTick = 0
    internal var leaveFocus = false
    internal var confirming = false
    private val seedRepeat = InputRepeat(delayTicks=24,intervalTicks=4)
    private var fx = 0
    private val soundtrack = if (streamed) Soundtrack() else null
    private val previousButton = if (streamed) InputButton.Z else InputButton.L
    private val score = Score()
    private val combatSounds = CombatSounds()
    private val growls = IntArray(Atlas.ZONES) { AudioAssetId.sound("growl$it") }
    private val sounds = intArrayOf(AudioAssetId.sound("spring"), AudioAssetId.sound("pulse"),
        AudioAssetId.sound("dew"), AudioAssetId.sound("bloom"), AudioAssetId.sound("bank"),
        AudioAssetId.sound("launch"), AudioAssetId.sound("hurt"), AudioAssetId.sound("passage"),
        AudioAssetId.sound("signal"))
    private val levels = intArrayOf(66, 43, 69, 104, 72, 98, 95, 86, 94)

    internal val save = RunSave()
    internal var choosingRun = false
        private set
    private var dirty = false
    internal var explored = false
    override val storageNamespace get() = "astra-64"

    override fun attachStorage(storage: PortableStorage) {
        if (stats || storage === NoOpPortableStorage) return
        save.attach(storage)
        choosingRun = save.available
    }

    private fun resumeRun() {
        // A HARD suspension is a single-use ticket. Leave it on the menu
        // if the host cannot remove it. erase keeps the decoded bytes.
        if (save.hard && !save.erase()) return
        begin(save.seed,save.hard)
        runTicks = save.ticks
        deaths = save.deaths
        body.gear = save.gear
        owned = save.owned
        selected = save.selected
        charts = save.charts
        memories = save.memories
        skySeen = save.skySeen
        capacity = save.capacity
        heartPieces = save.pieces
        gateTicks = if (save.gateOpen) -1 else 0
        lessons.seen = save.lessons
        checkpoint = save.restore(world)
        restoreGates()
        spawn()
        health = save.health
        ward = save.ward
        inventory.refresh(gear,owned)
        dirty = false
        explored = false
        tell(if (hard) "HARD   ONE LIFE   RUN RESUMED" else "CHECKPOINT RESTORED")
    }

    private fun startRun() {
        if (save.occupied && !confirming) {
            confirming = true
            leaveFocus = false
            return
        }
        confirming = false
        leaveFocus = false
        if (hard && !save.erase()) return
        begin(seed,hard)
    }

    init { showTitle() }

    private fun showTitle(rollSeed: Boolean = true) {
        title = true
        choosingRun = save.available
        pausePage = null
        complete = false
        endingTick = 0
        titleRow = 0
        confirming = false
        leaveFocus = false
        seedRepeat.reset()
        seedDigit = -1
        menuTick = 0
        if (rollSeed) seed = Atlas.seedCode.suggest(rolls,seed)
    }

    private fun timerInput() {
        when {
            edges.justPressed(InputButton.LEFT) -> showTimer = false
            edges.justPressed(InputButton.RIGHT) -> showTimer = true
            edges.justPressed(InputButton.A) -> showTimer = !showTimer
        }
    }

    private fun titleInput(pad: InputState) {
        menuTick = (menuTick+1) and 8191
        if (runOver) {
            if (edges.justPressed(InputButton.A) || edges.justPressed(InputButton.START) || edges.justPressed(InputButton.B)) {
                runOver = false
                menuTick = 0
            }
            return
        }
        val accept = edges.justPressed(InputButton.A) || edges.justPressed(InputButton.START)
        if (choosingRun) {
            when {
                edges.justPressed(InputButton.UP) || edges.justPressed(InputButton.B) -> titleRow = 0
                edges.justPressed(InputButton.DOWN) -> titleRow = 1
                accept && titleRow == 0 -> resumeRun()
                accept -> {
                    choosingRun = false
                    titleRow = 0
                }
            }
            return
        }
        if (confirming) {
            when {
                edges.justPressed(InputButton.B) -> confirming = false
                edges.justPressed(InputButton.LEFT) -> leaveFocus = true
                edges.justPressed(InputButton.RIGHT) -> leaveFocus = false
                accept -> if (leaveFocus) startRun() else confirming = false
            }
            return
        }
        when {
            edges.justPressed(InputButton.B) -> {
                if (titleRow == 0) choosingRun = save.available
                titleRow = 0
            }
            edges.justPressed(InputButton.UP) -> titleRow = maxOf(0,titleRow-1)
            edges.justPressed(InputButton.DOWN) -> titleRow = minOf(3,titleRow+1)
            titleRow == 2 && edges.justPressed(InputButton.LEFT) -> hard = false
            titleRow == 2 && edges.justPressed(InputButton.RIGHT) -> hard = true
            titleRow == 2 && edges.justPressed(InputButton.A) -> hard = !hard
            edges.justPressed(InputButton.START) -> return startRun()
            titleRow == 3 -> timerInput()
            edges.justPressed(InputButton.A) -> if (seedFocus) titleRow = 0 else startRun()
        }
        // Optional digit editing makes a friend's six-digit code practical
        // to enter. C always steps the full value by 1 or 100.
        val code = Atlas.seedCode
        if (!seedFocus) seedDigit = -1
        else if (edges.justPressed(InputButton.LEFT)) seedDigit = if (seedDigit <= 0) code.digits-1 else seedDigit-1
        else if (edges.justPressed(InputButton.RIGHT)) seedDigit = (seedDigit+1)%code.digits
        else if (edges.justPressed(previousButton) || edges.justPressed(InputButton.R)) {
            if (seedDigit < 0) seedDigit = 0
            seed = code.stepDigit(seed,seedDigit,pad.axis(previousButton,InputButton.R))
        }
        // Only the highlighted seed accepts C input. The displayed value is
        // the exact value passed to generation, including leading zeroes.
        val held = if (!seedFocus) 0 else pad.axis(InputButton.C_DOWN,InputButton.C_UP) +
            100*pad.axis(InputButton.C_LEFT,InputButton.C_RIGHT)
        val step = seedRepeat.update(held)
        if (step != 0) {
            seedDigit = -1
            seed = code.step(seed,step)
        }
    }

    private fun pauseInput(page: PausePage) {
        showMoves = page == PausePage.INVENTORY && edges.isHeld(if (streamed) InputButton.C_UP else InputButton.Z)
        val back = edges.justPressed(InputButton.B)
        val accept = edges.justPressed(InputButton.A)
        val previousPage = edges.justPressed(previousButton)
        val nextPage = edges.justPressed(InputButton.R)
        val before = edges.justPressed(InputButton.LEFT) || edges.justPressed(InputButton.UP)
        val after = edges.justPressed(InputButton.RIGHT) || edges.justPressed(InputButton.DOWN)
        when {
            edges.justPressed(InputButton.START) || back && !confirming -> {
                pausePage = null
                confirming = false
                leaveFocus = false
            }
            back -> {
                confirming = false
                leaveFocus = false
            }
            !confirming && previousPage != nextPage -> {
                pausePage = page.next(previousPage)
                settingsRow = 0
            }
            page == PausePage.SETTINGS -> when {
                confirming && before != after -> leaveFocus = before
                confirming && accept -> {
                    if (leaveFocus) {
                        if (settingsRow == 0) warpToStart()
                        else if (save.write(this,checkpoint)) showTitle()
                    }
                    confirming = false
                    leaveFocus = false
                }
                confirming -> Unit
                edges.justPressed(InputButton.UP) -> settingsRow = maxOf(0,settingsRow-1)
                edges.justPressed(InputButton.DOWN) -> settingsRow = minOf(2,settingsRow+1)
                settingsRow == 2 -> timerInput()
                accept -> confirming = true
            }
            page == PausePage.INVENTORY && !showMoves -> when {
                before != after -> inventory.move(if (before) -1 else 1)
                accept && inventory.current.beam >= 0 -> selected = inventory.current.beam
            }
            page == PausePage.INVENTORY -> Unit
            edges.justPressed(InputButton.C_RIGHT) || edges.justPressed(InputButton.C_LEFT) ->
                pausePage = if (page == PausePage.SURFACE) PausePage.INTERIOR else PausePage.SURFACE
            accept -> pausePage = null
        }
    }

    internal fun restoreGates() {
        world.unlock(keys,deepOpen = gateTicks < 0)
        world.closeSleeping(skySeen)
    }

    internal fun awaken(zone: Int) {
        if (hasSkyMemory(zone)) return
        dirty = true
        skySeen = skySeen or (1 shl zone)
        restoreGates()
    }

    private fun warpToStart() {
        val hearts = health
        val shield = ward
        restoreGates()
        crossing = 0
        spawn(world.start)
        health = hearts
        ward = shield
        pausePage = null
        reviveTicks = 24
        tell("RETURNED TO START   GEAR KEPT")
    }

    internal fun begin(value: Int, hardMode: Boolean = false) {
        dirty = true
        explored = false
        choosingRun = false
        hard = hardMode
        runOver = false
        fight.hard = hard
        world.generate(value)
        seed = value
        selected = 0
        owned = 0
        pausePage = null
        inventory.reset()
        leaveFocus = false
        confirming = false
        title = false
        complete = false
        endingTick = 0
        capacity = 5
        heartPieces = 0
        body.gear = 0
        charts = 0
        memories = 0
        gateTicks = 0
        irisFall = 0
        releaseTicks = -1
        skySeen = 0
        world.closeSleeping(skySeen)
        skyTime = -1
        newSkyMemory = false
        crossing = 0
        checkpoint = world.start
        tick = 0
        runTicks = 0
        deaths = 0
        lessons.reset()
        spawn()
        tell(when (world.skillRoute.item) {
            Gear.JETS -> "CHOOSE A PATH   Z BOOSTER   J JET WINGS"
            Gear.SLIDE -> "CHOOSE A PATH   Z BOOSTER   S SLIDE"
            else -> "HEAD EAST   CLIMB AT THE END"
        })
    }

    private fun spawn(at: Int = checkpoint) {
        val c = world.cells[at]
        body.reset(if (at == world.start) c.pickupX else c.x+80, c.y+16)
        health = capacity
        deathTicks = 0
        reviveTicks = 0
        hitTicks = 0
        lostHearts = 0
        grace = 90
        firing = false
        aim.release()
        burstAim.release()
        pickupTicks = 0
        chargeTicks = 0
        haloFlash = 0
        breachTicks = 0
        impactTicks = 0
        combatSounds.reset()
        guardianBurst.age = GuardianBurst.END
        for (s in sparks) s.remaining = 0
        cooldown = 0
        recoil = 0
        missiles.clear()
        counterfire.clear()
        for (b in shots) b.life = 0
        camera.reset()
        cameraX = c.x + 160
        cameraY = c.y + 105
        ward = 0
        enter(c,true)
    }

    private fun enter(c: Chunk, reset: Boolean = false) {
        if (here.trial && here.gates != 0 && here !== c) world.trialDoor(here,false)
        if (c.cosmic && c !== here) {
            timer = 0
            if (c.id == Empyrean.ENTRY && !here.cosmic) tell("THE EMPYREAN")
            else if (!c.seen && c.lair < 0 && !c.enemy && !c.crossing) {
                val line = c.thought()
                if (line.isNotEmpty()) tell(line)
            }
        }
        if (c.id == world.tower.rest && c.cosmic && !c.seen) {
            dirty = true
            checkpoint = c.id
            health = capacity
            fx = fx or 256
            tell("THE STILL POINT   HEALTH RESTORED")
        }
        // A real walk crosses at a shared edge. A respawn, door or direct
        // relocation already has its own cut and should start in the new scene.
        if (reset || here.interior != c.interior || here.cosmic != c.cosmic ||
            abs(here.col-c.col)+abs(here.row-c.row) != 1) {
            backdrop = c
            settling = 0
        } else if (here.zone != c.zone || c.cosmic && (here.sky != c.sky)) settling = 0
        here = c
        if (!c.seen) explored = true
        c.seen = true
        val lair = if (c.lair >= 0) world.cells[c.lair] else c
        val next = if (lair.boss) lair else c
        if (!reset && next === target) return
        // A direct relocation (e.g. a diagnostic visit) must not strand a
        // sealed room. Ordinary movement is stopped by the arena terrain.
        if (!reset && inBattle) restoreGates()
        inBattle = false
        arrivalTicks = 0
        target = next
        fight.enter(next,body,owned)
    }

    // A brief step across a district line leaves the score and sky alone.
    // Stay for 24 ticks and move inside, or linger for a little over a second.
    private fun settleScene() {
        val c = here
        if (inBattle || c.zone == backdrop.zone && (!c.cosmic ||
            c.sky == backdrop.sky)) {
            backdrop = c
            settling = 0
            return
        }
        val depth = if (c.row != backdrop.row) minOf(body.y-c.y,c.y+240-body.y)
            else minOf(body.x-c.x,c.x+320-body.x)
        if (++settling >= 72 || settling >= 24 && depth >= 48) {
            backdrop = c
            settling = 0
        }
    }

    // The raised lane shares the same screen coordinates on both sides.
    // Translate the camera with the runner, without a door animation or reset.
    private fun crossSkyBridge(previousX: Int) {
        if (!world.skyThreshold(here) || body.y-here.y !in 96..186) return
        // Cross the far pier to change skies. Reversing inside the arch
        // cannot switch back until the other pier is reached.
        val mid = here.centerX + if (here.cosmic) -40 else 40
        if (here.cosmic) {
            if (previousX < mid || body.x >= mid) return
        } else if (previousX >= mid || body.x < mid) return
        val dest = world.cells[if (here.cosmic) world.lairs[3]+1 else Empyrean.ENTRY]
        val dx = dest.x-here.x
        val dy = dest.y-here.y
        body.translate(dx,dy)
        cameraX += dx
        cameraY += dy
        for (b in shots) b.life = 0
        missiles.clear()
        counterfire.clear()
        if (dest.cosmic && !dest.seen) {
            checkpoint = dest.id
            dirty = true
        }
        pickupTicks = 0
        if (!dest.cosmic) tell("VIOLET DEEP")
        fx = fx or 128
    }

    internal fun explode(x: Int, y: Int, zone: Int) {
        sparks[nextSpark].start(x,y,zone)
        nextSpark = (nextSpark+1)%sparks.size
    }

    // Wait until the whole player has cleared a doorway or shaft before
    // rebuilding the colliders. Never move the player to start the fight.
    private fun crossThreshold() {
        if (body.x-target.x !in 56..584 || body.y-target.y !in 16..224-Runner.HEIGHT) return
        inBattle = true
        arrivalTicks = ARRIVAL
        guardianBurst.age = GuardianBurst.END
        world.sealArena(target)
        fight.enter(target,body,owned)
        fight.update(target,body,owned and Relic.FROST != 0)
        missiles.clear()
        counterfire.clear()
        for (b in shots) b.life = 0
        fx = fx or 128
        timer = 0
    }

    private fun startTrial(c: Chunk) {
        if (c.archangel && body.x-c.x !in 24..296) return
        if (body.y < c.y+16 || c.belfry && body.x-c.x !in 36..284) return
        world.trialDoor(c,true)
        fight.enter(c,body,owned)
        missiles.clear()
        counterfire.clear()
        for (b in shots) b.life = 0
        fx = fx or 128
        tell("DEFEAT THE GUARD TO REOPEN THE EXIT")
    }

    private fun collect(c: Chunk) {
        val item = c.item
        if (item == 0 || c.enemy || c.belfry && body.y < c.y+176 || abs(body.x-c.itemX) > 19 ||
            body.y > c.itemY+12 || body.y+body.height < c.itemY-12) return
        body.gear = gear or item
        c.item = 0
        val found = inventory.found(gear = item)
        if (item == Gear.JETS || item == Gear.PINION) {
            announce(if (body.airJumps == 2) "TRIPLE JUMP" else "DOUBLE JUMP",
                if (keyboardHints) "PRESS SPACE AGAIN IN THE AIR" else "PRESS A AGAIN IN THE AIR",
                if (item == Gear.JETS) "JET WINGS ACQUIRED" else "PINION ACQUIRED")
            return
        }
        if (found.beam >= 0) selected = found.beam
        val hint = when (item) {
            Gear.BOOSTER -> if (world.start == world.coast) "HEAD WEST AND CLIMB"
                else if (keyboardHints) "HOLD SHIFT TO BUILD SPEED" else "HOLD Z TO BUILD SPEED"
            Gear.SLIDE -> if (keyboardHints) "DOWN + SPACE   DASH UNDER LOW GATES" else "DOWN + A   DASH UNDER LOW GATES"
            Gear.HIGH_JUMP -> if (keyboardHints) "HOLD SPACE FROM THE GROUND" else "HOLD A FROM THE GROUND"
            Gear.BREAKER -> "BOOST THROUGH GOLD CRACKS"
            Gear.KINETIC -> "FASTER CHARGE   HARDER HITS"
            Gear.HALO -> "SPIN JUMPS ERASE SHOTS"
            Gear.LANCE -> if (keyboardHints) "HOLD E TO CHARGE   K TO FIRE" else "HOLD R TO CHARGE   B TO FIRE"
            Gear.RAPID -> "ALL BEAMS FIRE FASTER"
            Gear.WARD -> "ABSORBS A HIT EVERY EIGHT SECONDS"
            Gear.COIL -> "STORED BURSTS LAST SIX SECONDS"
            Gear.HOLY -> "PIERCES FOES   SEARS THE WITNESS"
            Gear.RIPPLE -> if (keyboardHints) "I   EXPANDING WAVE BEAM" else "C-DOWN   EXPANDING WAVE BEAM"
            Gear.ECHO -> if (keyboardHints) "U   BOUNCE SHOTS FOR MORE DAMAGE" else "C-UP   BOUNCE SHOTS FOR MORE DAMAGE"
            else -> when (missileCount) {
                1 -> if (keyboardHints) "HOLD K TO FIRE MISSILES" else "HOLD B TO FIRE MISSILES"
                2 -> "LOCK ON TO TWO TARGETS"
                3 -> "LOCK ON TO THREE TARGETS"
                else -> "LOCK ON TO FOUR TARGETS"
            }
        }
        announce(found.label,hint,when {
            item == Gear.ECHO -> "COMPANION FOUND   BEAM EQUIPPED"
            found.beam >= 0 -> "BEAM EQUIPPED"
            else -> "NEW GEAR ACQUIRED"
        })
    }

    private fun announce(title: String, hint: String, label: String, duration: Int = 210) {
        dirty = true
        pickupTitle = title
        pickupHint = hint
        pickupLabel = label
        pickupTicks = duration
        timer = 0
        fx = fx or 256
    }

    private fun doorStep() {
        if (--crossing != Doors.DURATION/2) return
        val dest = world.cells[here.door]
        body.reset(dest.centerX,dest.y+16,keepCharge = true)
        firing = false
        aim.release()
        chargeTicks = 0
        haloFlash = 0
        breachTicks = 0
        cooldown = 0
        recoil = 0
        missiles.clear()
        counterfire.clear()
        for (b in shots) b.life = 0
        camera.reset()
        cameraX = dest.centerX
        cameraY = dest.y+106
        grace = maxOf(grace,45)
        val firstVisit = !dest.seen
        enter(dest,true)
        pickupTicks = 0
        val needsMap = !dest.cosmic && dest.interior && !dest.vault && charts and (1 shl dest.zone) == 0 && firstVisit
        tell(when {
            !needsMap -> dest.placeName()
            dest.row == Atlas.COURT -> "SEEK THE SIGNAL   ONE LEVEL UP"
            else -> "SEEK THE SIGNAL   ONE LEVEL DOWN"
        })
    }

    private fun discover(c: Chunk) {
        if (abs(body.x-c.centerX) > 22 || body.y !in c.y..c.y+54) return
        if (c.chart) {
            c.chart = false
            charts = charts or (1 shl c.zone)
            if (c.tower) {
                announce("WHITE TOWER","THE CROWN WAITS ABOVE","TOWER MAP",150)
                return
            }
            val hint = when (world.cells[c.id+Atlas.COLS].item) {
                Gear.JETS -> "JET WINGS ABOVE"
                Gear.SLIDE -> "SLIDE ABOVE"
                else -> if (keyboardHints) "ENTER TO VIEW" else "START TO VIEW"
            }
            announce("AREA MAP",hint,"SIGNAL FOUND",150)
        }
        if (c.shard) {
            c.shard = false
            memories = memories or (1 shl c.zone)
            capacity++
            health = capacity
            announce("MEMORY",Doors.memories[c.zone],"MAX HEALTH INCREASED",260)
        }
    }

    private fun tell(message: String) {
        notice = message
        timer = 150
    }

    // A hunter can fire back from its resting pose across an open seam.
    internal fun enemyX(c: Chunk) = if (c === target && fight.time > 0) fight.x else fight.enemyX(c,0)
    internal fun enemyY(c: Chunk) = if (c === target && fight.time > 0) fight.y else fight.enemyY(c,0)

    internal fun strike(damage: Int, part: Int = -1, victim: Chunk = target) {
        if (victim.boss && (!inBattle || arrivalTicks > 0 || victim !== target)) return
        if (!victim.boss && !victim.enemy || victim.shielded) return
        val wasLate = if (hydraBattle) fight.hydra.exposed else fight.secondPhase
        val hit = if (victim.boss && hydraBattle && part >= 0) fight.hydra.damage(part,damage) else damage
        if (hit == 0) return
        val crown = victim.boss && hydraBattle && part in 0..2
        if (crown && fight.hydra.hp[part] == 0) {
            combatSounds.defeat()
            if (part == 1) fight.laser.clear()
            if (fight.hydra.exposed) for (p in fight.petals) p.life = 0
        }
        impactX = if (crown) fight.hydra.x[part] else enemyX(victim)
        impactY = if (crown) fight.hydra.y[part] else enemyY(victim)
        impactTicks = 9
        combatSounds.hit(victim.boss || victim.trial || hit > 1)
        if (victim.enemy) {
            victim.wounds += hit
            if (victim.wounds < fight.enemyLife(victim,owned)) counterfire.alert(victim)
        }
        if (victim === target) {
            fight.health = maxOf(0,fight.health-hit)
            fight.flash = 5
            if (fight.health > 0) {
                if (victim.boss && !wasLate && (if (hydraBattle) fight.hydra.exposed else fight.secondPhase)) {
                    fight.changePhase(victim.zone)
                    fx = fx or 512
                }
                return
            }
            for (p in fight.petals) p.life = 0
        } else if (victim.wounds < fight.enemyLife(victim,owned)) return
        if (victim.boss) {
            fight.laser.clear()
            fight.hazard.clear()
            inBattle = false
            victim.boss = false
            dirty = true
            checkpoint = victim.id
            health = capacity
            if (victim.cosmic || victim.zone == 3) {
                if (victim.cosmic) {
                    releaseTicks = 0
                } else {
                    if (keys == Doors.ALL) world.openEmpyrean()
                    restoreGates()
                    irisFall = Finale.IRIS
                }
                firing = false
                aim.release()
                for (b in shots) b.life = 0
                missiles.clear()
                fx = 32
                // Keep the dying eye in place, even in the eastern half.
                return
            }
            val reward = Atlas.rewards[victim.zone]
            owned = owned or reward
            restoreGates()
            val found = inventory.found(relic = reward)
            if (found.beam >= 0) selected = found.beam
            val hint = when (reward) {
                Relic.PLUME -> "ECHO UP SIGNAL SHAFT   LOTUS DUSK"
                Relic.PRISM -> "UNDERTOW OPEN   TRIPLE DAMAGE"
                Relic.ORBIT -> "BLACK KILN OPEN   KINETIC UNSEALED"
                Relic.BLOOM -> "ROOT MEMORY OPEN   FOES DROP LIFE"
                else -> "STILL SEA OPEN   SLOWS ENEMY SHOTS"
            }
            val label = when (keys.countOneBits()) {
                1 -> "CRYSTAL 1 OF 5"
                2 -> "CRYSTAL 2 OF 5"
                3 -> "CRYSTAL 3 OF 5"
                4 -> "CRYSTAL 4 OF 5"
                else -> "5 CRYSTALS   SEEK THE HELL GATE"
            }
            announce(found.label,hint,label,260)
            guardianBurst.start(victim.zone,fight)
            if (here !== victim) enter(here,true)
        } else {
            combatSounds.defeat()
            explode(impactX,impactY,victim.zone)
            impactTicks = 0
            if (victim.trial) {
                world.trialDoor(victim,false)
                tell("GUARD DEFEATED   EXIT OPEN")
            }
            if (victim.trial) dirty = true else explored = true
            victim.enemy = false
            counterfire.forget(victim)
            if (victim.id == world.tower.bellRoom) {
                health = capacity
                if (!world.cells[world.tower.rest].seen && !homeward) checkpoint = victim.id
                tell("THE QUIET BELL   HEALTH RESTORED")
                fx = fx or 256
            } else if (victim.item != 0) {
                fx = fx or 256
            } else if (!victim.shrine && health < capacity && (victim.variant % 3 == 0 || owned and Relic.BLOOM != 0)) victim.cache = true
        }
    }

    private fun hurt(damage: Int = 1) {
        if (deathTicks != 0 || grace > 0 || body.burst > 0) return
        hitTicks = 36
        if (gear and Gear.WARD != 0 && ward == 0) {
            ward = 480
            lostHearts = 0
            grace = 45
            combatSounds.block()
            return
        }
        grace = 90 - fight.pressure*6 - if (hard) 12 else 0
        fx = fx or 64
        lostHearts = minOf(health,damage)
        health -= lostHearts
        if (health == 0) {
            dirty = true
            deaths++
            deathTicks = 1
            firing = false
            aim.release()
            missiles.clear()
            counterfire.clear()
            for (b in shots) b.life = 0
            for (p in fight.petals) p.life = 0
            fight.laser.clear()
            fight.hazard.clear()
        }
    }

    // Freeze the camera and the encounter until the last spark goes out.
    // Respawning here preserves the last guardian checkpoint and all gear.
    private fun deathStep() {
        when (++deathTicks) {
            10 -> fx = 32
            28 -> fx = 64
            82 -> fx = 128
            DEATH_DURATION -> {
                if (hard) {
                    showTitle(rollSeed=false)
                    runOver = true
                    return
                }
                if (inBattle || here.trial) restoreGates()
                spawn()
                reviveTicks = 24
                fx = 4
                tell("BREATHE AGAIN   RELICS KEPT")
            }
        }
    }

    internal fun hostileHit(x: Int, y: Int): Boolean {
        val dx = x-body.x
        val dy = y-body.y-body.height/2
        if (body.spinning && gear and Gear.HALO != 0 && dx*dx+dy*dy <= 26*26) {
            haloFlash = 9
            return true
        }
        if (abs(dx) >= 8 || y !in body.y+1..body.y+body.height-1) return false
        hurt()
        return true
    }

    private fun launch(dx: Int, dy: Int, charged: Boolean = false): Boolean {
        for (b in shots) if (b.life == 0) {
            b.fire(body.x, palm, dx, dy, selected,charged)
            return true
        }
        return false
    }

    override fun update(input: InputState) {
        step(soundtrack?.controls(input) ?: input)
        if (title || complete || hard || !save.enabled) return
        // Coalesce pickups, deaths and gate changes within one simulation tick.
        // Quiet exploration needs at most one deferred write every 30 seconds.
        if (dirty || explored && runTicks%1800 == 0) {
            save.write(this,checkpoint)
            dirty = false
            explored = false
        }
    }

    private fun step(input: InputState) {
        fx = 0
        combatSounds.step()
        edges.update(input)
        val jump = edges.justPressed(InputButton.A)
        val start = edges.justPressed(InputButton.START)
        val run = input.isPressed(InputButton.Z)
        val use = edges.justPressed(InputButton.UP) || edges.justTilted(InputButton.UP,650)
        if (title) return titleInput(input)
        if (complete) {
            if (start) {
                if (endingTick >= Finale.REST) showTitle() else endingTick = Finale.REST
                return
            }
            endingTick++
            if (endingTick == Finale.REST+8192) endingTick = Finale.REST
            if (endingTick == Finale.DAWN) fx = 256
            return
        }
        // The run clock includes every menu tick, even when the HUD is hidden.
        runTicks++
        if (skyTime >= 0) {
            if (start || jump || edges.justPressed(InputButton.B) ||
                here.throne && skyTime >= Empyrean.MEDITATION-1) skyTime = -1
            else skyTime = (skyTime+1) and 8191
            return
        }
        val page = pausePage
        if (page != null) return pauseInput(page)
        if (deathTicks > 0) {
            deathStep()
            return
        }
        if (gateTicks > 0) {
            gateTicks++
            when (gateTicks-GATE_HOLD) {
                20,40,60,80,100 -> fx = 1024
                112 -> fx = 32
                GATE_OPENING -> {
                    dirty = true
                    gateTicks = -1
                    restoreGates()
                    grace = maxOf(grace,60)
                    fx = 128
                }
            }
            return
        }
        if (start && irisFall == 0 && releaseTicks < 0) {
            showMoves = false
            pausePage = if (here.interior || here.cosmic) PausePage.INTERIOR else PausePage.SURFACE
            inventory.refresh(gear,owned)
            settingsRow = 0
            leaveFocus = false
            confirming = false
            return
        }
        if (irisFall > 0) {
            if (--irisFall == 0) {
                enter(here,true)
                announce("SIXTH CRYSTAL","CROSS THE HIGH BRIDGE TO THE RIGHT","THE EMPYREAN OPENS",210)
                fx = 256
            } else if (irisFall%18 == 0) fx = 64
            return
        }
        if (releaseTicks >= 0) {
            tick = (tick+1) and 8191
            // Follow the actual impact, even after a shot across the arena.
            cameraX += (fight.x.coerceIn(target.x+160,target.x+480)-cameraX).coerceIn(-9,9)
            cameraY += (target.y+110-cameraY).coerceIn(-4,4)
            when (++releaseTicks) {
                12,24,36,48,60 -> combatSounds.defeat()
                72 -> fx = 32
                102,118,134,150,166,182 -> fx = 1024
                Empyrean.RELEASE -> {
                    releaseTicks = -1
                    restoreGates()
                    enter(here,true)
                    impactTicks = 0
                    hitTicks = 0
                    tell("THE WAY HOME LIES EAST")
                }
            }
            return
        }
        if (crossing > 0) return doorStep()
        if (nearHome && use && !jump && !input.isPressed(InputButton.B)) {
            save.erase()
            complete = true
            fx = 256
            return
        }
        // Doors and instruments require a fresh Up, separate from aiming.
        if (use && (nearDoor || nearInstrument || nearThrone) && !inBattle && !jump && !input.isPressed(InputButton.B) &&
            !input.isPressed(InputButton.R) &&
            body.slide == 0 && abs(input.leftStickX) < 400) {
            if (nearThrone) {
                skyTime = 0
                health = capacity
                timer = 0
                fx = 256
                return
            }
            if (nearInstrument) {
                newSkyMemory = !hasSkyMemory(here.zone)
                if (newSkyMemory) {
                    awaken(here.zone)
                    health = capacity
                }
                skyTime = 0
                fx = fx or if (newSkyMemory) 256 else 128
                return
            }
            if (Doors.open(here.lock,keys)) {
                crossing = Doors.DURATION
                fx = fx or 128
                return
            }
            tell(Doors.requirement(here.lock,keys))
        }
        tick = (tick+1) and 8191
        world.moveLifts(tick,body)
        if (here.crumble.toInt() == CRUMBLE_BREAK) combatSounds.ledgeFalls()
        if (timer > 0) timer--
        if (pickupTicks > 0) pickupTicks--
        if (grace > 0) grace--
        if (hitTicks > 0) hitTicks--
        if (reviveTicks > 0) reviveTicks--
        if (ward > 0) ward--
        if (haloFlash > 0) haloFlash--
        if (breachTicks > 0) breachTicks--
        if (impactTicks > 0) impactTicks--
        for (s in sparks) if (s.remaining > 0) s.remaining--
        if (guardianBurst.age < GuardianBurst.END) {
            when (++guardianBurst.age) {
                11, 22 -> fx = fx or 64
                GuardianBurst.FLASH -> fx = fx or 32
            }
        }
        if (cooldown > 0) cooldown--
        if (recoil > 0) recoil--
        val beam = when {
            edges.justPressed(InputButton.C_UP) && gear and Gear.ECHO != 0 -> Relic.ECHO
            edges.justPressed(InputButton.C_LEFT) && owned and Relic.PRISM != 0 -> Relic.PRISM
            edges.justPressed(InputButton.C_RIGHT) && owned and Relic.ORBIT != 0 -> Relic.ORBIT
            edges.justPressed(InputButton.C_DOWN) && gear and Gear.RIPPLE != 0 -> Relic.RIPPLE
            else -> 0
        }
        if (beam != 0) selected = if (selected == beam) 0 else beam

        // Read the tap before aiming or firing filters Down out of movement.
        val downInput = input.isDirectionPressed(InputButton.DOWN,400)
        val storing = body.canStore(downInput,jump)
        val bank = body.bank
        val ready = bank > 0 || body.boosted
        if (ready) burstAim.pointBurst(input,body.grounded) else burstAim.release()
        // A new directional tap wins over strafe. Holding R at neutral first
        // still leaves the charge available while aiming or backing away.
        val burstDirection = if (ready && !storing && edges.justPressed(InputButton.R) &&
            !input.isPressed(InputButton.L) && (burstAim.x != 0 || burstAim.y != 0))
            burstAim else null
        firing = input.isPressed(InputButton.B) && body.burst == 0
        if (burstDirection != null || body.burst > 0) aim.release() else aim.focus(input,body)
        val dir = if (aim.planted) 0 else input.horizontalDirection(300)
        if (aim.planted && !storing) body.plantFeet()
        val up = !aim.locked && input.isDirectionPressed(InputButton.UP,400)
        val holdJump = input.isPressed(InputButton.A)
        val down = !aim.planted && downInput &&
            (holdJump || !aim.locked && !(firing && input.leftStickY < -250))
        val shoulder = input.isPressed(InputButton.L) || input.isPressed(InputButton.R)
        val burst = body.burst
        val previousX = body.x
        body.step(dir, run, down, jump, holdJump,
            firing || shoulder || dir == 0 && (up || down), launch = burstDirection, strafe = aim.locked,
            storeDown = downInput)
        if (body.shattered) {
            dirty = true
            breachTicks = 25
            breachX = (body.x+160)/320*320
            breachY = body.y+19
            fx = fx or 32
            val beyond = world.cell(breachX+body.vx.compareTo(0),body.y)
            tell(if (beyond.trail == Trail.BREACH) "GEAR CHAMBER OPEN" else "SHORTCUT OPEN")
        }
        if (body.jumped) fx = fx or if (body.wingTicks == 16) 4 else 1
        if (body.bank > bank) fx = fx or 16
        if (body.burst > burst) fx = fx or 32
        crossSkyBridge(previousX)
        // Feet can be below a bridge while the head crosses into the next cell.
        val c = world.cell(body.x,body.y)
        if (c !== here) enter(c)
        if (!inBattle && target.boss && (target.cosmic || hasSkyMemory(target.zone))) crossThreshold()
        settleScene()
        if (gateTicks == 0 && c.id == world.deepGate && keys == Doors.ALL && !inBattle) {
            gateTicks = 1
            pickupTicks = 0
            fx = 128
            return
        }
        if (c.shielded) startTrial(c)
        if (world.lightSwitch(c,body)) {
            fx = fx or 256
            explode(body.x,c.y+32,c.zone)
            dirty = true
            tell("SKY LOCK OPEN")
        }
        collect(c)
        if (c.chart || c.shard) discover(c)
        val atShrine = abs(body.x - c.pickupX) < 18 && body.y < c.y+47
        if (c.shrine && !c.enemy && atShrine) {
            c.shrine = false
            capacity++
            health = capacity
            announce("LIFE STAR","HEALTH RESTORED","MAX HEALTH INCREASED")
        }
        if (c.heartPiece && atShrine && body.grounded) {
            c.cache = false
            heartPieces++
            val madeHeart = heartPieces%3 == 0
            if (madeHeart) capacity++
            health = capacity
            val hint = when (heartPieces%3) {
                1 -> "LIFE SHARD   1 OF 3"
                2 -> "LIFE SHARD   2 OF 3"
                else -> "LIFE STAR   MAX HEALTH INCREASED"
            }
            announce(if (c.trail == Trail.REFUGE) "REFUGE" else "HEART SPIRE",hint,"HEALTH RESTORED")
        } else if (c.cache && !c.trial && !c.heartPiece && atShrine && health < capacity) {
            c.cache = false
            explored = true
            health++
            fx = fx or 4
        }
        firing = firing && body.burst == 0
        aim.update(input,body,firing)
        chargeTicks = if (aim.locked && gear and Gear.LANCE != 0)
            minOf(Bolt.CHARGE,chargeTicks+1) else 0
        if (arrivalTicks > 0) {
            // Give the gate a downbeat of its own. Movement, aiming and
            // pause stay live while both sides wait for the reveal.
            if (--arrivalTicks == ARRIVAL-10) fx = fx or 512
            lessons.update(this)
            camera.follow(this)
            return
        }
        if (firing && cooldown == 0) {
            val x = aim.x
            val y = aim.y
            if (launch(x,y,chargeTicks == Bolt.CHARGE)) {
                chargeTicks = 0
                recoil = 3
            }
            if (selected == Relic.ORBIT) {
                launch((247*x-66*y)/256, (247*y+66*x)/256)
                launch((247*x+66*y)/256, (247*y-66*x)/256)
            }
            cooldown = when (selected) {
                Relic.PRISM -> 24
                Relic.ECHO -> 17
                Relic.HOLY -> 18
                Relic.ORBIT, Relic.RIPPLE -> 15
                else -> 10
            }
            if (gear and Gear.RAPID != 0) cooldown -= 3
            fx = fx or 2
        }
        if (fighting) {
            val wasWarning = fight.warning > 0
            fight.update(target,body,owned and Relic.FROST != 0)
            if (!wasWarning && fight.warning > 0 || fight.windup == 1 ||
                fight.laser.remaining == Laser.WARNING+Laser.LIVE ||
                fight.hazard.attack != null && fight.hazard.age == 0 ||
                hydraBattle && fight.hydra.windup.any { it == 1 } ||
                !inBattle && fight.launched && target.medium == null) combatSounds.call(target)
        }
        if (c.erupting(tick) || c.trial && fight.trapAge == RISE) combatSounds.erupt()
        val attack = fight.hazard.attack
        if (fight.laser.remaining == Laser.LIVE || attack != null && fight.hazard.age == attack.windup) fx = fx or 32
        for (b in shots) b.advance(this)
        if (irisFall > 0 || releaseTicks >= 0) return
        if (missileCount > 0) missiles.update(this)
        if (irisFall > 0 || releaseTicks >= 0) return
        if (!inBattle) counterfire.update(this)
        if (deathTicks > 0) return
        for (i in 0..2) if (c.wisps and (1 shl i) != 0) {
            val x = c.wispX(i,tick)
            val y = c.wispY(i,tick)
            if (abs(x-body.x) <= 14 && y in body.y-5..body.y+body.height+5) {
                if (body.burst > 0 || body.boosted) scatter(c,i)
                else if (grace == 0) {
                    hurt()
                    if (deathTicks > 0) return
                }
            }
        }
        // Player shots above may already have ended the encounter.
        if (fighting) {
            if (target.trial && fight.trapHits(target,body)) {
                hurt()
                if (deathTicks > 0) return
            }
            val medium = target.medium
            val rx = if (inBattle) 27 else medium?.rx ?: 12
            val ry = if (inBattle) 27 else medium?.ry ?: 12
            val part = if (hydraBattle) fight.hydra.partAt(fight,body.x,body.y+body.height/2,6,body.height/2)
                else -1
            val contact = if (hydraBattle) part >= 0 else abs(body.x-fight.x) < rx+6 &&
                body.y < fight.y+ry && body.y+body.height > fight.y-ry
            if (contact) {
                if (body.burst > 0 || body.boosted) {
                    if (fight.flash == 0) strike(if (gear and Gear.KINETIC != 0) 8 else 5,part)
                } else if (fight.bodyAttack || !inBattle && medium == null) hurt()
            }
            if (irisFall > 0 || releaseTicks >= 0 || deathTicks > 0) return
            if (inBattle && (fight.laser.hits(body) || fight.hazard.hits(body))) {
                hurt(if (target.zone >= 3 && fight.secondPhase) 2 else 1)
                if (deathTicks > 0) return
            }
            for (p in fight.petals) if (p.life > 0 && hostileHit(p.x,p.y)) {
                p.life = 0
                if (deathTicks > 0) return
            }
        }
        // Keep steering and jumping out of a pit. Normal hit grace spaces
        // out damage while the player is still below the surface.
        if (!inBattle && (c.pitHits(body,tick) || c.feature && c.hazardHits(body,tick) || c.ventHits(body,tick))) {
            hurt()
            if (deathTicks > 0) return
        }
        lessons.update(this)
        camera.follow(this)
    }

    override fun audio(audio: AudioContext) {
        if (soundtrack == null) score.play(this,audio) else soundtrack.play(this,audio)
        playEffects(audio)
    }

    internal fun playEffects(audio: AudioContext) {
        if (fx and 1024 != 0)
            score.crystalNote(audio,if (gateTicks > 0) (gateTicks-GATE_HOLD)/20-1 else 5-(releaseTicks-102)/16)
        for (i in sounds.indices) if (fx and (1 shl i) != 0) audio.cue(sounds[i], levels[i])
        if (fx and 512 != 0) audio.cue(growls[if (target.cosmic) 5 else target.zone],136)
        combatSounds.play(audio,fx and 512 != 0 || complete)
        fx = 0
    }

    override fun draw(render: RenderContext) {
        drawAstra(render)
        soundtrack?.draw(this,render)
    }
    override fun cleanup() {}
}
