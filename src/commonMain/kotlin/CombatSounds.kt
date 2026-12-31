package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.audio.SoundCue
import com.kengine.audio.SoundCueSlot

// Impacts share a seven-tick cooldown. Calls share a longer one, and
// the latest warning or call takes precedence over an impact.
private fun impact(name: String, level: Int) =
    SoundCue(AudioAssetId.sound(name),mixLevel(level),group=0,cooldownTicks=7)
private fun voice(name: String, level: Int) =
    SoundCue(AudioAssetId.sound(name),mixLevel(level),priority=1,group=1,cooldownTicks=36)

private val tink = impact("tink",46)
private val thud = impact("thud",54)
private val shriek = voice("shriek",52)
private val snarl = voice("snarl",60)
private val roar = voice("roar",76)
private val vent = SoundCue(AudioAssetId.sound("vent"),mixLevel(62),priority=1)
private val crumble = SoundCue(AudioAssetId.sound("crumble"),mixLevel(70),priority=1)
private val looseStone = SoundCue(AudioAssetId.sound("crumble"),mixLevel(38))
private val ward = SoundCue(AudioAssetId.sound("ward"),mixLevel(76),priority=1)

internal class CombatSounds {
    private val slot = SoundCueSlot(cooldownGroups=2)

    fun reset() = slot.reset()
    fun step() = slot.beginTick()

    fun hit(heavy: Boolean) { slot.offer(if (heavy) thud else tink) }

    fun call(c: Chunk) {
        slot.offer(when {
            c.boss -> roar
            c.cosmic || c.zone == 1 || c.zone == 5 || c.zone == 0 && c.medium == null -> shriek
            else -> snarl
        })
    }

    fun erupt() { slot.offer(vent) }
    fun ledgeFalls() { slot.offer(looseStone) }
    fun defeat() { slot.offer(crumble) }
    fun block() { slot.offer(ward) }

    fun play(audio: AudioContext, growling: Boolean) = slot.play(audio,muted=growling)
}
