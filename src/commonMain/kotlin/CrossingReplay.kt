package game.astralia

import com.kengine.PortableGame
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext

/** Seed 000002. Skip travel to the two northwest approaches, then use
 * controller input through the scenery, score and camera transitions. */
class CrossingReplay : PortableGame {
    companion object {
        private const val CINDER = 14 * Atlas.COLS + 13
        private const val SPORE = 19 * Atlas.COLS + 14
        private const val FIRST = 450
        const val LENGTH = FIRST + 360
    }

    internal val game = Astralia(true)
    private val pad = InputState()
    private var frame = 0
    var failed = false
        private set

    init {
        game.begin(2)
        game.world.cells[game.world.lairs[0]].boss = false
        game.owned = Relic.PLUME
        game.body.gear = Gear.BOOSTER or Gear.SLIDE or Gear.JETS
        game.world.unlock(game.keys)
    }

    override fun update(input: InputState) {
        val cinder = frame < FIRST
        val t = if (cinder) frame else frame-FIRST
        val approach = game.world.cells[if (cinder) CINDER else SPORE]
        if (t == 0) {
            game.body.reset(approach.x+40,approach.y+16)
            game.cameraX = approach.centerX
            game.cameraY = approach.y+102
        }
        pad.reset()
        if (t in 30 until (if (cinder) 421 else 310)) {
            pad.set(if (t < 215) InputButton.LEFT else InputButton.RIGHT)
            pad.set(InputButton.Z)
        }
        if (cinder && (t == 70 || t == 365)) {
            pad.set(InputButton.DOWN)
            pad.set(InputButton.A)
        }
        game.update(pad)
        if (t == 210 && game.here.id != approach.id - (if (cinder) 3 else 2) ||
            t == (if (cinder) FIRST-1 else LENGTH-FIRST-1) && game.here !== approach) failed = true
        frame = (frame+1)%LENGTH
    }

    override fun draw(render: RenderContext) {
        game.draw(render)
        render.drawText(if (failed) "FAIL" else Atlas.names[game.here.zone],12,52,PALE,1)
        if (render.droppedCommandCount != 0) failed = true
    }

    override fun audio(audio: AudioContext) = game.audio(audio)
    override fun cleanup() = game.cleanup()
}
