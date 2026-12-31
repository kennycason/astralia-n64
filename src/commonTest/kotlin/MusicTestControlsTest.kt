package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import kotlin.test.*

class MusicTestControlsTest {
    @Test fun selectionRespectsSeedEditingAndPauseAndKeepsEffects() {
        val game = Astra()
        val rom = MusicTest(game)
        val pad = InputState()
        val out = AudioContext(16)
        val heard = mutableListOf<Int>()
        val effects = mutableListOf<Int>()
        fun tick(button: InputButton? = null) {
            pad.reset()
            if (button != null) pad.set(button)
            rom.update(pad)
            out.beginFrame()
            rom.audio(out)
            assertEquals(0, out.droppedCommandCount)
            for (i in 0 until out.commandCount) {
                val id = out.commandField(i,1)
                when (out.commandField(i,0)) {
                    AudioCommandType.LOOP_MUSIC -> if (heard.lastOrNull() != id) heard.add(id)
                    AudioCommandType.PLAY_SOUND -> effects.add(id)
                }
            }
        }
        val sky = AudioAssetId.music("sky")
        val here = AudioAssetId.music("here")
        tick()
        tick(InputButton.DOWN)
        assertTrue(game.seedFocus)
        val seed = game.seed
        tick(InputButton.L)
        assertNotEquals(seed, game.seed)
        repeat(25) { tick() }
        assertEquals(listOf(sky), heard)
        tick(InputButton.UP)
        repeat(30) { tick(InputButton.L) }
        assertEquals(listOf(sky, here), heard)
        tick(InputButton.START)
        assertFalse(game.title)
        tick()
        tick(InputButton.B)
        repeat(30) { tick() }
        assertTrue(effects.isNotEmpty())
        assertFalse(AudioAssetId.sound("drum0") in effects)
        tick(InputButton.START)
        assertTrue(game.paused)
        repeat(30) { tick(InputButton.C_UP) }
        assertEquals(listOf(sky, here, sky), heard)
        assertTrue(game.paused)
    }
}
