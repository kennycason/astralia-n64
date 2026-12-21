package game.astralia

import com.kengine.PortableGame
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext

/** Controller-only traversal. No warps or injected inventory. */
class Replay : PortableGame {
    internal val game = MainGame(diagnostics = true)
    private val sample = InputState()
    private var frame = 0
    private var analog = false
    internal var failed = false
        private set

    override fun update(input: InputState) {
        sample.reset()
        // Both routes collect the Plume, cross a cell edge and climb the middle shelf.
        val t = frame
        val right = t in 60..263 || if (analog) t in 528..800 else t in 264..606
        val left = if (analog) t in 264..517 else t in 607..909
        if (analog) sample.setLeftStick(if (right) 1000 else if (left) -1000 else 0, 0)
        else {
            sample.set(InputButton.RIGHT, right)
            sample.set(InputButton.LEFT, left)
        }
        sample.set(InputButton.DOWN, t in 14..27)
        val first = t in 76..130 || t in 169..213 || t in 219..263
        if (analog) {
            // Moon Well to Crown along the upper route.
            sample.set(InputButton.A, first || t in 279..313 || t in 318..367 || t in 420..464 ||
                t in 469..495 || t in 628..672 || t in 693..701 || t in 754..800)
            sample.set(InputButton.Z, t in 528..800)
            sample.set(InputButton.B, t in 673..753 || t in 801..840)
            sample.set(InputButton.UP, t == 872)
        } else {
            // Glass Garden to Root through the opened lower shortcut.
            sample.set(InputButton.A, first || t in 277..326 || t in 377..426)
            sample.set(InputButton.B, t in 392..426 || t in 607..909)
            sample.set(InputButton.Z, t in 607..909)
            sample.set(InputButton.UP, t == 934)
        }
        sample.set(InputButton.START, frame == LENGTH - 1)
        game.update(sample)
        val ok = when (t) {
            150 -> game.has(Relic.PLUME) && game.body.y == 64
            260 -> game.body.y == 144
            604 -> game.has(if (analog) Relic.ORBIT else Relic.PRISM)
            770 -> analog || game.opened
            960 -> game.ending == if (analog) Mark.CROWN else Mark.ROOT
            LENGTH - 1 -> game.ending == 0 && game.owned == 0 && !game.opened
            else -> true
        }
        if (!ok) failed = true
        frame++
        if (frame == LENGTH) {
            frame = 0
            analog = !analog
        }
    }

    override fun audio(audio: AudioContext) = game.audio(audio)
    override fun draw(render: RenderContext) {
        game.draw(render)
        if (render.droppedCommandCount != 0) failed = true
        render.drawText(if (failed) "FAIL" else if (analog) "STICK" else "PAD", 267, 40, -1, 1)
    }
    override fun cleanup() = game.cleanup()

    companion object { const val LENGTH = 1080 }
}
