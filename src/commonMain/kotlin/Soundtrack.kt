package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.audio.MusicLoop
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import com.kengine.render.textWidth

/** Session controls. The host owns one stream, including across pause and room changes. */
internal class Soundtrack {
    private val ids = intArrayOf(
        AudioAssetId.music("sky"), AudioAssetId.music("undertow"), AudioAssetId.music("afterglow"),
        AudioAssetId.music("here"), AudioAssetId.music("sea"), AudioAssetId.music("machine"),
        AudioAssetId.music("mirrors")
    )
    private val titles = arrayOf("THE SKY BELOW", "UNDERTOW", "AFTERGLOW", "ALREADY HERE",
        "THE STILL SEA", "QUIET MACHINE", "INFINITE MIRRORS")
    private val pad = InputState()
    private val loop = MusicLoop(fadeStep = 17, silentTicks = 6)
    private var held = 0
    private var manual = -1
    private var muted = false
    private var last = -1
    private var remaining = 0
    var label = ""
        private set

    private fun show(text: String) {
        label = text
        remaining = 72
    }

    fun controls(input: InputState): InputState {
        if (remaining > 0 && --remaining == 0) label = ""
        if (input.isPressed(InputButton.L)) {
            if (held < 180 && ++held == 180) {
                muted = !muted
                show(if (muted) "MUSIC OFF" else "MUSIC ON")
            }
        } else {
            if (held in 1..179) {
                if (muted) show("MUSIC OFF")
                else {
                    manual = if (manual == ids.lastIndex) -1 else manual+1
                    show(if (manual < 0) "AUTO" else titles[manual])
                    last = -1
                }
            }
            held = 0
        }
        pad.copyFrom(input)
        pad.set(InputButton.L,false)
        return pad
    }

    fun play(game: Astra, audio: AudioContext) {
        if (muted) {
            loop.stop(audio)
            return
        }
        // Violet Deep is zone 3 in the save format and sixth in the playlist.
        val track = when {
            manual >= 0 -> manual
            game.title -> 0
            game.here.cosmic -> 6
            else -> when (game.backdrop.zone) {
                1 -> 1
                2 -> 2
                4 -> 3
                5 -> 4
                3 -> 5
                else -> 0
            }
        }
        if (track != last && manual < 0 && (last >= 0 || remaining == 0)) show(titles[track])
        last = track
        loop.sustain(audio,ids[track],197)
    }

    fun draw(game: Astra, r: RenderContext) {
        if (remaining == 0) return
        val w = textWidth(label)+24
        val x = 160-w/2
        val y = when {
            game.title -> 68
            game.paused -> 29
            game.stats -> 57
            else -> 39
        }
        r.fillRect(x,y-3,w,13,INK)
        for (i in 0..2) {
            val h = 2+((remaining/5+i*2)%6)
            r.fillRect(x+4+i*3,y+7-h,2,h,MINT)
        }
        r.drawText(label,x+17,y,PALE,1)
    }
}
