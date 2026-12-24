package game.astralia

import com.kengine.PortableGame
import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.math.abs

class StatsGame : PortableGame by MainGame(diagnostics = true)

class MainGame(internal val diagnostics: Boolean = false) : PortableGame {
    internal val body = Runner()
    internal val aim = Aim()
    internal val shots = Array(12) { Bolt() }
    internal val moths = Array(Garden.moths.size) { Moth(Garden.moths[it]) }
    internal val explored = BooleanArray(Garden.rows * Garden.columns)
    internal var owned = 0
        private set
    internal var selected = 0
        private set
    internal var opened = false
        private set
    internal var ending = 0
        private set
    internal var health = 3
        private set
    internal var invulnerable = 0
        private set
    internal var cameraX = 160
        private set
    internal var cameraY = 78
        private set
    internal var tick = 0
        private set
    internal var near = 0
        private set
    internal var message = ""
        private set
    internal var notice = 0
        private set
    internal var intro = 360
        private set
    internal var firing = false
        private set
    internal val palm get() = body.y + if (body.crouched) 15 else 24
    internal val pose get() = if (ending != 0) Art.KNEEL else body.pose(firing)
    private var previous = 0
    private var cooldown = 0
    private var fx = 0
    private val sounds = intArrayOf(AudioAssetId.sound("spring"), AudioAssetId.sound("pulse"),
        AudioAssetId.sound("cell"), AudioAssetId.sound("open"))

    internal fun has(item: Int) = owned and item != 0

    private fun respawn() {
        body.reset()
        cameraX = 160
        cameraY = 78
        health = 3
        invulnerable = 0
        firing = false
        near = 0
        cooldown = 0
        for (bolt in shots) bolt.life = 0
    }

    private fun reset() {
        respawn()
        owned = 0
        opened = false
        selected = 0
        ending = 0
        tick = 0
        notice = 0
        intro = 360
        for (m in moths) m.alive = true
        explored.fill(false)
    }

    private fun tell(text: String) {
        message = text
        notice = 155
    }

    private fun nextItem() {
        selected = when {
            selected != Relic.PRISM && has(Relic.PRISM) -> Relic.PRISM
            selected != Relic.ORBIT && has(Relic.ORBIT) -> Relic.ORBIT
            else -> 0
        }
        if (owned and (Relic.PRISM or Relic.ORBIT) == 0) tell("SEEK PRISM OR ORBIT")
    }

    override fun update(input: InputState) {
        fx = 0
        val pressed = input.mask and previous.inv()
        previous = input.mask
        if (pressed and InputState.bitFor(InputButton.START) != 0) {
            reset()
            return
        }
        tick = (tick + 1) and 4095
        if (ending != 0) return
        if (intro > 0) intro--
        if (notice > 0) notice--
        if (cooldown > 0) cooldown--
        if (invulnerable > 0) invulnerable--
        if (pressed and InputState.bitFor(InputButton.C_LEFT) != 0) nextItem()
        if (pressed and InputState.bitFor(InputButton.C_DOWN) != 0) selected = 0

        var dir = input.axis(InputButton.LEFT, InputButton.RIGHT)
        if (abs(input.leftStickX) > 300) dir = if (input.leftStickX > 0) 1 else -1
        firing = input.isPressed(InputButton.B)
        val down = input.isPressed(InputButton.DOWN) || input.leftStickY < -400
        val angle = input.isPressed(InputButton.L) || input.isPressed(InputButton.R)
        val look = dir == 0 && (down || input.isPressed(InputButton.UP) || input.leftStickY > 400)
        val crouch = down && !(firing && input.leftStickY < -250)
        body.step(dir, input.isPressed(InputButton.Z), crouch,
            pressed and InputState.bitFor(InputButton.A) != 0, input.isPressed(InputButton.A),
            firing || angle || look, has(Relic.PLUME), opened)
        if (body.jumped) fx = fx or 1
        aim.update(input, body, firing)
        if (firing && cooldown == 0) shoot()
        visitMoths(cameraX, cameraY, 210, 160) { it.fly(tick) }
        for (bolt in shots) bolt.advance(this)
        visitMoths(body.x, body.y + 19, 16, 26) { m ->
            if (invulnerable > 0) return@visitMoths
            if (abs(m.x - body.x) < 16 && m.y > body.y - 6 && m.y < body.y + body.height + 6) {
                health--
                invulnerable = 100
                if (health == 0) {
                    respawn()
                    tell("BREATHE AGAIN   RELICS KEPT")
                    return
                }
            }
        }
        val area = Garden.area(body.x, body.y)
        if (area != null) explored[area.row * Garden.columns + area.col] = true
        near = 0
        Garden.visit(body.x - 24, body.y - 10, body.x + 24, body.y + body.height + 10) { a ->
            for (m in a.marks) {
                if (abs(body.x - m.x) > 21 || m.y !in body.y - 9..body.y + body.height + 9) continue
                when (m.kind) {
                    Mark.MOTH -> continue
                    Mark.ROOT, Mark.CROWN -> if (body.grounded) near = m.kind
                    else -> if (!has(m.kind)) collect(m.kind)
                }
            }
        }
        if (near != 0 && !firing && pressed and InputState.bitFor(InputButton.UP) != 0) {
            val key = if (near == Mark.ROOT) Relic.PRISM else Relic.ORBIT
            if (selected == key) {
                ending = near
                fx = fx or 8
                for (b in shots) b.life = 0
            } else tell(if (key == Relic.PRISM) "ROOT NEEDS PRISM" else "CROWN NEEDS ORBIT")
        }
        // A continuous camera follows the feet, regardless of the current area.
        cameraX = track(cameraX, (body.x + 36 * body.face).coerceIn(160, Garden.width - 160))
        cameraY = track(cameraY, (body.y + 39).coerceIn(78, Garden.height - 83))
    }

    // A moth's flight is bounded by its nest. Query only cells that could intersect.
    internal inline fun visitMoths(x: Int, y: Int, rx: Int, ry: Int, action: (Moth) -> Unit) {
        Garden.visit(x - rx - 32, y - ry - 16, x + rx + 32, y + ry + 16) { area ->
            for (nest in area.marks) if (nest.kind == Mark.MOTH) {
                val moth = moths[nest.index]
                if (moth.alive) action(moth)
            }
        }
    }

    private fun track(value: Int, target: Int): Int {
        val delta = target - value
        return value + if (abs(delta) < 6) delta.coerceIn(-1, 1) else (delta / 6).coerceIn(-7, 7)
    }

    private fun collect(item: Int) {
        intro = 0
        owned = owned or item
        if (item != Relic.PLUME) selected = item
        tell(when (item) {
            Relic.PLUME -> "PLUME   JUMP AGAIN IN AIR"
            Relic.PRISM -> "PRISM   SHOOT THE VEIL FROM EAST"
            else -> "ORBIT   SEEK THE EASTERN CROWN"
        })
        chime()
    }

    internal fun openSeal() {
        if (opened) return
        opened = true
        tell("VEIL OPEN   RETURN TO THE ROOT")
        fx = fx or 8
    }

    internal fun chime() { fx = fx or 4 }

    private fun launch(dx: Int, dy: Int) {
        for (bolt in shots) if (bolt.life == 0) {
            bolt.fire(body.x, palm, dx, dy, selected, flight = 38)
            return
        }
    }

    private fun shoot() {
        val x = aim.x
        val y = aim.y
        launch(x, y)
        if (selected == Relic.ORBIT) {
            // Rotate the outer rays by approximately 15 degrees.
            launch((247 * x - 66 * y) / 256, (247 * y + 66 * x) / 256)
            launch((247 * x + 66 * y) / 256, (247 * y - 66 * x) / 256)
        }
        cooldown = if (selected == Relic.ORBIT) 14 else 10
        fx = fx or 2
    }

    override fun audio(audio: AudioContext) {
        for (i in sounds.indices) if (fx and (1 shl i) != 0) audio.playSound(sounds[i], if (i == 1) 45 else if (i == 0) 90 else 142)
        fx = 0
    }

    override fun draw(render: RenderContext) {
        render.clear(0xff30160e.toInt())
        if (render.supportsWorld3D) drawWorld(render) else drawFlat(render)
        drawHud(render)
    }

    override fun cleanup() {}
}
