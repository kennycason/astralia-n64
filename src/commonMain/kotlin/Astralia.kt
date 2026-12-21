package game.astralia

import com.kengine.PortableGame
import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs
import kotlin.random.Random

class Astralia(internal val stats: Boolean = false, private val rolls: Random = Random.Default) : PortableGame {
    internal val world = Atlas()
    internal val body = Runner(world)
    internal val aim = Aim()
    internal val shots = Array(10) { Bolt() }
    internal val fight = Patterns()
    internal var here = world.cells[0]
        private set
    // The camera cell and the encounter have different lifetimes.
    internal var target = here
        private set
    internal val inBattle get() = target.boss
    internal val hydraBattle get() = inBattle && target.zone == 3
    internal val gear get() = body.gear
    internal var ward = 0
    internal var chargeTicks = 0
        private set
    internal var haloFlash = 0
        private set
    internal var title = true
    internal var map = false
    internal var charts = 0
        private set
    internal var memories = 0
        private set
    internal var interiorMap = false
    internal var crossing = 0
        private set
    private var stickUp = false
    internal val nearDoor get() = here.door >= 0 && body.grounded && body.burst == 0 &&
        body.y == here.y+16 && abs(body.x-here.centerX) <= 32
    internal fun mapped(c: Chunk) = c.zone >= 0 && (c.seen ||
        (if (c.vault) memories else charts) and (1 shl c.zone) != 0)
    internal var complete = false
    internal var seed = 1
    internal var owned = 0
    internal var selected = 0
    internal var capacity = 5
    internal var health = 5
    internal var grace = 0
    internal var tick = 0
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
    internal val palm get() = body.y + if (body.crouched) 14 else 24
    internal var notice = ""
    internal var timer = 0
    private var checkpoint = 0
    private var cooldown = 0
    private var previous = 0
    internal var seedFocus = false
    internal var seedDigit = -1
    internal var menuTick = 0
    internal var leaveFocus = false
    internal var confirming = false
    private var repeatTicks = 0
    private var repeatStep = 0
    private var fx = 0
    private val score = Score()
    private val sounds = intArrayOf(AudioAssetId.sound("spring"), AudioAssetId.sound("pulse"),
        AudioAssetId.sound("dew"), AudioAssetId.sound("bloom"), AudioAssetId.sound("bank"),
        AudioAssetId.sound("launch"), AudioAssetId.sound("hurt"), AudioAssetId.sound("passage"),
        AudioAssetId.sound("signal"))
    private val levels = intArrayOf(66, 43, 69, 104, 72, 98, 95, 86, 94)

    init { showTitle() }

    private fun showTitle() {
        title = true
        map = false
        complete = false
        seedFocus = false
        confirming = false
        leaveFocus = false
        repeatStep = 0
        seedDigit = -1
        menuTick = 0
        val roll = rolls.nextInt(Atlas.MAX_SEED+1)
        seed = if (roll == seed) (roll+1) and Atlas.MAX_SEED else roll
    }

    private fun titleInput(pad: InputState, pressed: Int) {
        menuTick = (menuTick+1) and 8191
        if (pressed.hit(InputButton.UP) || pressed.hit(InputButton.B)) seedFocus = false
        else if (pressed.hit(InputButton.DOWN)) seedFocus = true
        else if (pressed.hit(InputButton.A) || pressed.hit(InputButton.START)) {
            if (seedFocus) seedFocus = false else begin(seed)
        }
        // Optional digit editing makes a friend's six-digit code practical
        // to enter. C always steps the full value by 1 or 100.
        if (!seedFocus) seedDigit = -1
        else if (pressed.hit(InputButton.LEFT)) seedDigit = if (seedDigit <= 0) 5 else seedDigit-1
        else if (pressed.hit(InputButton.RIGHT)) seedDigit = (seedDigit+1)%6
        else if (pressed.hit(InputButton.L) || pressed.hit(InputButton.R)) {
            if (seedDigit < 0) seedDigit = 0
            val shift = (5-seedDigit)*4
            val nibble = ((seed ushr shift)+pad.axis(InputButton.L,InputButton.R)) and 15
            seed = (seed and (15 shl shift).inv()) or (nibble shl shift)
        }
        // Only the highlighted seed accepts C input. The displayed value is
        // the exact value passed to generation, including leading zeroes.
        val step = if (!seedFocus) 0 else pad.axis(InputButton.C_DOWN,InputButton.C_UP) +
            100*pad.axis(InputButton.C_LEFT,InputButton.C_RIGHT)
        if (step == 0) repeatStep = 0
        else if (step != repeatStep || --repeatTicks <= 0) {
            seedDigit = -1
            seed = (seed+step) and Atlas.MAX_SEED
            repeatTicks = if (step != repeatStep) 24 else 4
            repeatStep = step
        }
    }

    // Start is always safe, even if the player is still holding Run.
    // Moving and accepting on the same tick cannot advance two menu states.
    private fun pauseInput(pressed: Int) {
        when {
            pressed.hit(InputButton.START) -> map = false
            pressed.hit(InputButton.B) -> if (confirming) {
                confirming = false
                leaveFocus = false
            } else map = false
            !confirming && (pressed.hit(InputButton.C_RIGHT) || pressed.hit(InputButton.C_LEFT)) ->
                interiorMap = !interiorMap
            pressed.hit(InputButton.LEFT) || pressed.hit(InputButton.UP) -> leaveFocus = false
            pressed.hit(InputButton.RIGHT) || pressed.hit(InputButton.DOWN) -> leaveFocus = true
            pressed.hit(InputButton.A) -> when {
                !leaveFocus -> if (confirming) confirming = false else map = false
                confirming -> showTitle()
                else -> {
                    confirming = true
                    leaveFocus = false
                }
            }
        }
    }

    private fun Int.hit(button: InputButton) = this and InputState.bitFor(button) != 0

    internal fun begin(value: Int) {
        world.generate(value)
        seed = value
        selected = 0
        owned = 0
        map = false
        title = false
        complete = false
        capacity = 5
        body.gear = 0
        charts = 0
        memories = 0
        crossing = 0
        interiorMap = false
        checkpoint = world.start
        tick = 0
        spawn()
        tell("JUMP FOR SPEED BOOSTER    EAST TO FIGHT")
    }

    private fun spawn() {
        val c = world.cells[checkpoint]
        body.reset(c.x + 80, c.y + 16)
        health = capacity
        grace = 90
        firing = false
        aim.release()
        chargeTicks = 0
        haloFlash = 0
        breachTicks = 0
        cooldown = 0
        for (b in shots) b.life = 0
        camera.reset()
        cameraX = c.x + 160
        cameraY = c.y + 105
        ward = 0
        enter(c,true)
    }

    private fun enter(c: Chunk, reset: Boolean = false) {
        here = c
        c.seen = true
        val lair = if (c.lair >= 0) world.cells[c.lair] else c
        if (!reset && inBattle && (!lair.boss || lair === target) &&
            body.x in target.x-160..target.x+800 && body.y in target.y-128..target.y+368) return
        val next = if (lair.boss) lair else c
        if (!reset && next === target) return
        target = next
        fight.enter(next,body,owned)
        if (next.boss) tell(Atlas.guardians[next.zone])
    }

    private fun collect(c: Chunk) {
        val item = c.item
        if (item == 0 || abs(body.x-c.itemX) > 19 ||
            body.y > c.itemY+12 || body.y+body.height < c.itemY-12) return
        body.gear = gear or item
        c.item = 0
        fx = fx or 8
        when (item) {
            Gear.BOOSTER -> {
                tell("SPEED BOOSTER   WEST TO OBSERVATORY")
            }
            Gear.SLIDE -> {
                tell("SLIDE   MOVE AND TAP DOWN")
            }
            Gear.JETS, Gear.PINION -> tell(when {
                body.airJumps == 2 -> "TRIPLE JUMP   TWO AIR JUMPS"
                item == Gear.JETS -> "JET WINGS   PRESS A AGAIN IN AIR"
                else -> "PINION   EXTRA JUMP   SEEK JET WINGS"
            })
            Gear.BREAKER -> tell("BREAKER   BOOST THROUGH GOLD CRACKS")
            Gear.KINETIC -> tell("KINETIC   FASTER CHARGE   HARDER HITS")
            Gear.HALO -> tell("HALO   SPIN JUMPS ERASE SHOTS")
            Gear.LANCE -> tell("LANCE   HOLD R TO CHARGE   B TO FIRE")
            Gear.RAPID -> tell("FIREFLY   RAPID FIRE")
            Gear.WARD -> tell("SUN WARD   ABSORBS A HIT")
            Gear.COIL -> tell("COIL   LONGER STORED BURST")
            Gear.ECHO -> {
                selected = Relic.ECHO
                tell("ASTRA ONLINE   ECHO BEAM LINKED")
            }
        }
    }

    private fun doorStep() {
        if (--crossing != Doors.DURATION/2) return
        val dest = world.cells[here.door]
        body.reset(dest.centerX,dest.y+16)
        firing = false
        aim.release()
        chargeTicks = 0
        haloFlash = 0
        breachTicks = 0
        cooldown = 0
        for (b in shots) b.life = 0
        camera.reset()
        cameraX = dest.centerX
        cameraY = dest.y+106
        grace = maxOf(grace,45)
        enter(dest,true)
        val needsMap = dest.interior && !dest.vault && charts and (1 shl dest.zone) == 0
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
            fx = fx or 256
            tell(if (c.zone == 0 && gear and Gear.JETS == 0) "MAP FOUND   JET WINGS ABOVE"
                else "AREA MAP FOUND   START THEN C TO SWAP")
        }
        if (c.shard) {
            c.shard = false
            memories = memories or (1 shl c.zone)
            capacity++
            health = capacity
            fx = fx or 256
            tell(Doors.memories[c.zone])
            timer = 260
        }
    }

    private fun tell(message: String) {
        notice = message
        timer = 150
    }

    internal fun strike(damage: Int, part: Int = -1) {
        val victim = target
        if (!victim.boss && !victim.enemy) return
        val hit = if (hydraBattle && part >= 0) fight.hydra.damage(part,damage) else damage
        if (hit == 0) return
        fight.health -= hit
        fight.flash = 5
        if (fight.health > 0) return
        for (p in fight.petals) p.life = 0
        if (victim.boss) {
            victim.boss = false
            checkpoint = victim.id
            health = capacity
            fx = fx or 8
            owned = owned or Atlas.rewards[victim.zone]
            when (victim.zone) {
                0 -> tell("PLUME   TIDAL AND CINDER OPEN")
                1 -> { selected = Relic.PRISM; tell("PRISM   SPORE HOLLOW OPEN") }
                2 -> { selected = Relic.ORBIT; tell("ORBIT   RIME CHOIR OPEN") }
                4 -> tell("BLOOM   DEFEATED FOES CAN HEAL")
                5 -> tell("FROST   SLOWS ENEMY SHOTS")
                else -> complete = true
            }
            world.unlock(owned)
            if (here !== victim) enter(here,true)
        } else {
            victim.enemy = false
            if (health < capacity && (victim.variant % 3 == 0 || owned and Relic.BLOOM != 0)) victim.cache = true
        }
    }

    private fun hurt() {
        if (grace > 0 || body.burst > 0) return
        if (gear and Gear.WARD != 0 && ward == 0) {
            ward = 480
            grace = 45
            fx = fx or 4
            return
        }
        grace = 90 - fight.pressure*6
        fx = fx or 64
        if (--health == 0) {
            spawn()
            tell("BREATHE AGAIN   RELICS KEPT")
        }
    }

    private fun launch(dx: Int, dy: Int, charged: Boolean = false): Boolean {
        for (b in shots) if (b.life == 0) {
            b.fire(body.x, palm, dx, dy, selected,charged)
            return true
        }
        return false
    }

    override fun update(input: InputState) {
        fx = 0
        val pressed = input.mask and previous.inv()
        previous = input.mask
        val jump = pressed and InputState.bitFor(InputButton.A) != 0
        val start = pressed and InputState.bitFor(InputButton.START) != 0
        val run = input.isPressed(InputButton.Z)
        val pointUp = input.leftStickY > 650
        val useDoor = pressed.hit(InputButton.UP) || pointUp && !stickUp
        stickUp = pointUp
        if (title) return titleInput(input,pressed)
        if (map) return pauseInput(pressed)
        if (complete) {
            if (start) showTitle()
            return
        }
        if (start) {
            map = true
            interiorMap = here.interior
            leaveFocus = false
            confirming = false
            return
        }
        if (crossing > 0) return doorStep()
        // Require a new upward press at the threshold. A held stick cannot
        // bounce between rooms, or take a door while aiming a shot or burst.
        if (useDoor && nearDoor && !inBattle && !jump && !input.isPressed(InputButton.B) &&
            !input.isPressed(InputButton.R) &&
            body.bank == 0 && body.slide == 0 && abs(input.leftStickX) < 400) {
            if (Doors.open(here.lock,owned,gear)) {
                crossing = Doors.DURATION
                fx = fx or 128
                return
            }
            tell(Doors.requirement(here.lock))
        }
        tick = (tick+1) and 8191
        world.moveLifts(tick,body)
        if (timer > 0) timer--
        if (grace > 0) grace--
        if (ward > 0) ward--
        if (haloFlash > 0) haloFlash--
        if (breachTicks > 0) breachTicks--
        if (cooldown > 0) cooldown--
        if (pressed and InputState.bitFor(InputButton.C_LEFT) != 0) {
            // Cycle every acquired beam, even when all three are present.
            val available = owned or (if (gear and Gear.ECHO != 0) Relic.ECHO else 0)
            val beams = available and (Relic.PRISM or Relic.ORBIT or Relic.ECHO)
            val higher = beams and (selected*2-1).inv()
            selected = (if (higher == 0) beams else higher).takeLowestOneBit()
        }
        if (pressed and InputState.bitFor(InputButton.C_DOWN) != 0) selected = 0

        firing = input.isPressed(InputButton.B) && body.burst == 0
        aim.focus(input,body)
        val dir = when {
            aim.planted -> 0
            input.leftStickX > 300 -> 1
            input.leftStickX < -300 -> -1
            else -> input.axis(InputButton.LEFT,InputButton.RIGHT)
        }
        if (aim.planted) body.plantFeet()
        val up = !aim.locked && (input.isPressed(InputButton.UP) || input.leftStickY > 400)
        val down = !aim.locked && (input.isPressed(InputButton.DOWN) || input.leftStickY < -400) &&
            !(firing && input.leftStickY < -250)
        val shoulder = input.isPressed(InputButton.L) || input.isPressed(InputButton.R)
        val bank = body.bank
        val burst = body.burst
        body.step(dir, run, down, jump, input.isPressed(InputButton.A),
            firing || shoulder || dir == 0 && (up || down), up = up)
        if (body.shattered) {
            breachTicks = 25
            breachX = (body.x+160)/320*320
            breachY = body.y+19
            fx = fx or 32
            tell("SHORTCUT OPEN")
        }
        if (body.jumped) fx = fx or if (body.wingTicks == 16) 4 else 1
        if (body.bank > bank) {
            fx = fx or 16
            if (gear and Gear.COIL != 0) body.extendCharge()
        }
        if (body.burst > burst) fx = fx or 32
        // Feet can be below a bridge while the head crosses into the next cell.
        val c = world.cell(body.x,body.y)
        // Continue checking the retreat margin even while still in the
        // neighboring cell. Backstepping across a seam cannot heal a boss.
        if (c !== here || inBattle && c.lair != target.id) enter(c)
        collect(c)
        if (c.chart || c.shard) discover(c)
        val atShrine = abs(body.x - c.pickupX) < 18 && body.y < c.y+47
        if (c.shrine && atShrine) {
            c.shrine = false
            capacity++
            health = capacity
            fx = fx or 8
            tell("HEART SHRINE   LIFE EXTENDED")
        }
        if (c.cache && atShrine && health < capacity) {
            c.cache = false
            health++
            fx = fx or 4
        }
        firing = firing && body.burst == 0
        aim.update(input,body,firing)
        chargeTicks = if (aim.planted && gear and Gear.LANCE != 0)
            minOf(Bolt.CHARGE,chargeTicks+1) else 0
        if (firing && cooldown == 0) {
            val x = aim.x
            val y = aim.y
            if (launch(x,y,chargeTicks == Bolt.CHARGE)) chargeTicks = 0
            if (selected == Relic.ORBIT) {
                launch((247*x-66*y)/256, (247*y+66*x)/256)
                launch((247*x+66*y)/256, (247*y-66*x)/256)
            }
            cooldown = if (selected == Relic.ORBIT) 15 else 10
            if (gear and Gear.RAPID != 0) cooldown -= 3
            fx = fx or 2
        }
        if (inBattle || target.enemy) fight.update(target,body,owned and Relic.FROST != 0)
        for (b in shots) b.advance(this)
        if (inBattle || target.enemy) {
            val r = if (inBattle) 27 else 12
            val part = if (hydraBattle) fight.hydra.partAt(fight,body.x,body.y+body.height/2,6,body.height/2)
                else -1
            val contact = if (hydraBattle) part >= 0 else abs(body.x-fight.x) < r+6 &&
                body.y < fight.y+r && body.y+body.height > fight.y-r
            if (contact) {
                if (body.burst > 0 || body.boosted) {
                    if (fight.flash == 0) strike(if (gear and Gear.KINETIC != 0) 8 else 5,part)
                } else hurt()
            }
            if (c !== here) return
            val shield = body.spinning && gear and Gear.HALO != 0
            for (p in fight.petals) if (p.life > 0) {
                val dx = p.x-body.x
                val dy = p.y-body.y-body.height/2
                if (shield && dx*dx+dy*dy <= 26*26) {
                    p.life = 0
                    haloFlash = 9
                } else if (abs(dx) < 8 && p.y in body.y+1..body.y+body.height-1) {
                    p.life = 0
                    hurt()
                    if (c !== here) return
                }
            }
        }
        if (!inBattle && c.feature && c.hazardHits(body,tick)) {
            hurt()
            if (c !== here) return
        }
        camera.follow(this)
    }

    override fun audio(audio: AudioContext) {
        score.play(this,audio)
        for (i in sounds.indices) if (fx and (1 shl i) != 0) audio.playSound(sounds[i], levels[i])
        fx = 0
    }

    override fun draw(render: RenderContext) = drawAstralia(render)
    override fun cleanup() {}
}
