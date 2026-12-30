package game.astralia

import com.kengine.PortableReplay
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext

/** Seed 000002. Skip travel to the two northwest approaches, then use
 * controller input through the scenery, score and camera transitions. */
class CrossingReplay : PortableReplay<Astralia>(Astralia(true)) {
    companion object {
        private const val CINDER = 14 * Atlas.COLS + 13
        private const val SPORE = 19 * Atlas.COLS + 14
        private const val FIRST = 450
        const val LENGTH = FIRST + 410
    }

    private val pad = InputState()
    private var frame = 0

    init {
        game.begin(2)
        game.world.cells[game.world.lairs[0]].boss = false
        game.owned = Relic.PLUME
        game.body.gear = Gear.BOOSTER or Gear.SLIDE or Gear.JETS
        game.restoreGates()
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
        val turn = if (cinder) 215 else 174
        if (t in 30 until (if (cinder) 421 else 390)) {
            pad.set(if (t < turn) InputButton.LEFT else InputButton.RIGHT)
            pad.set(InputButton.Z)
        }
        if (cinder && (t == 70 || t == 365)) {
            pad.set(InputButton.DOWN)
            pad.set(InputButton.A)
        }
        // Clear the open thorn bed at full speed, then turn on the far
        // bank. The return jump needs a longer hold from a slower start.
        if (!cinder && (t in 126..140 || t in 216..254)) pad.set(InputButton.A)
        game.update(pad)
        if (t == 210 && game.here.id != approach.id - (if (cinder) 3 else 2) ||
            t == (if (cinder) FIRST-1 else LENGTH-FIRST-1) && game.here !== approach) fail()
        frame = (frame+1)%LENGTH
    }

    override fun drawStatus(render: RenderContext) {
        render.drawText(if (failed) "FAIL" else Atlas.names[game.here.zone],12,52,PALE,1)
    }
}
