package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext

// One extra voice per tick at most. Prioritize a warning over a barrage
// of overlapping impacts, and let the longer entrance growls play alone.
internal class CombatSounds {
    private enum class Cue(name: String, val level: Int) {
        TINK("tink",46), THUD("thud",54), SHRIEK("shriek",52), SNARL("snarl",60),
        ROAR("roar",76), VENT("vent",62), CRUMBLE("crumble",70), WARD("ward",76);

        val id = AudioAssetId.sound(name)
    }

    private var pending: Cue? = null
    private var impactWait = 0
    private var voiceWait = 0

    fun reset() {
        pending = null
        impactWait = 0
        voiceWait = 0
    }

    fun step() {
        pending = null
        if (impactWait > 0) impactWait--
        if (voiceWait > 0) voiceWait--
    }

    fun hit(heavy: Boolean) {
        if (impactWait > 0 || pending != null) return
        pending = if (heavy) Cue.THUD else Cue.TINK
        impactWait = 7
    }

    fun call(c: Chunk) {
        if (voiceWait > 0) return
        pending = when {
            c.boss -> Cue.ROAR
            c.zone == 1 || c.zone == 5 || c.zone == 0 && c.medium == null -> Cue.SHRIEK
            else -> Cue.SNARL
        }
        voiceWait = 36
    }

    fun erupt() { pending = Cue.VENT }
    fun defeat() { pending = Cue.CRUMBLE }
    fun block() { pending = Cue.WARD }

    fun play(audio: AudioContext, growling: Boolean) {
        val cue = pending ?: return
        if (!growling) audio.cue(cue.id,cue.level)
        pending = null
    }
}
