package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import kotlin.test.*

class CombatSoundsTest {
    private val cues = CombatSounds()
    private val audio = AudioContext(1)

    private fun expect(name: String? = null, growling: Boolean = false) {
        audio.beginFrame()
        cues.play(audio,growling)
        assertEquals(0,audio.droppedCommandCount)
        assertEquals(if (name == null) 0 else 1,audio.commandCount)
        if (name != null) {
            assertEquals(AudioCommandType.PLAY_SOUND,audio.commandField(0,0))
            assertEquals(AudioAssetId.sound(name),audio.commandField(0,1))
        }
    }

    @Test fun warningWinsRegardlessOfHitOrderAndKeepsTheImpactCooldown() {
        cues.step()
        cues.hit(false)
        cues.erupt()
        expect("vent")
        repeat(6) {
            cues.step()
            cues.hit(true)
            expect()
        }
        cues.step()
        cues.block()
        cues.hit(false)
        expect("ward")
        cues.step()
        cues.hit(true)
        expect("thud")
        assertEquals(90,audio.commandField(0,2))
    }

    @Test fun callsShareTheirOwnCooldownAndNeverEchoAfterAGrowl() {
        val enemy = Chunk(0).apply { zone = 1 }
        cues.step()
        cues.call(enemy)
        expect(growling=true)
        expect()
        enemy.boss = true
        repeat(35) {
            cues.step()
            cues.call(enemy)
            if (it == 0) cues.hit(false)
            expect(if (it == 0) "tink" else null)
        }
        cues.step()
        cues.call(enemy)
        expect("roar")
        cues.reset()
        enemy.boss = false
        cues.call(enemy)
        expect("shriek")
        cues.reset()
        enemy.zone = 2
        cues.call(enemy)
        expect("snarl")
        cues.step()
        cues.block()
        cues.defeat()
        expect("crumble")
    }
}
