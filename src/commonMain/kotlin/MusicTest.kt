package game.astra

import com.kengine.PortableGame
import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.audio.MusicLoop
import com.kengine.input.InputButton
import com.kengine.input.InputEdges
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import com.kengine.storage.PortableStorage

/** Audition complete tracks across room changes without the live sequencer. */
internal class MusicTest(private val game: Astra) : PortableGame by game {
    private val tracks = intArrayOf(AudioAssetId.music("sky"), AudioAssetId.music("here"))
    private val edges = InputEdges()
    private val loop = MusicLoop(fadeStep = 17, silentTicks = 6)
    private var track = 0
    private val titleControl get() = game.title && !game.seedFocus && !game.runOver

    // Never access an existing playtest save, even on a host with global storage.
    override fun attachStorage(storage: PortableStorage) = Unit

    override fun update(input: InputState) {
        edges.update(input)
        if (titleControl && edges.justPressed(InputButton.L) ||
            game.paused && edges.justPressed(InputButton.C_UP)) {
            track = (track + 1) % tracks.size
        }
        game.update(input)
    }

    override fun audio(audio: AudioContext) {
        loop.sustain(audio, tracks[track], 197)
        game.playEffects(audio)
    }

    override fun draw(render: RenderContext) {
        game.draw(render)
        if (titleControl || game.paused) {
            val y = if (titleControl) 68 else 230
            render.fillRect(44,y-2,232,11,INK)
            render.key(if (titleControl) "L" else "C UP",52,y,MINT)
            render.drawText("TRACK",85,y,VIOLET,1)
            render.drawText(if (track == 0) "01  THE SKY BELOW" else "02  ALREADY HERE",142,y,PALE,1)
        }
    }
}
