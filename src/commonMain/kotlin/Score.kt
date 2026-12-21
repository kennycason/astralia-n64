package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext

// An eighth note per column. Notes run D3 F G A C D E F G A Bb C5.
// A sustained voicing on channel zero leaves three mixer channels for
// short notes, drum hits and game sounds. All scores share the same bank.
private class Song(val ticks: Int, val harmony: String, val drums: String, vararg val bars: String)

private val songs = arrayOf(
    // Lotus Dusk: spacious, with a descending answer every other bar.
    Song(22,"01235410","0---0---",
        "5--9--7-", "-5-4--3-", "1--4--6-", "8---6-4-",
        "3-5--8--", "2---1-3-", "a--9--7-", "-6--5---"),
    // Tidal Vault: a swaying six, one phrase responding to the previous one.
    Song(18,"43014350","0--1--",
        "2-5-8-", "6-4--2", "0-3--5", "7--a-9",
        "8--5-3", "2-4-6-", "3--6-8", "7-5---"),
    // Cinder Wood: uneven groups of 3 + 2 + 2 against the piston.
    Song(15,"05041654","2--1-0-",
        "0-30-5-", "3--6-3-", "0-37-50", "2--5-2-",
        "1-51-a-", "2--5--2", "3-63-8-", "2--1-0-"),
    // Violet Deep: a falling figure over a half-time heartbeat.
    Song(17,"60546150","0-2---1-",
        "a--8--5-", "9-7--5--", "8--6--3-", "5-2-----",
        "a--b-a8-", "7--5--1-", "6-8--6-3", "0---3--5"),
    // Spore Hollow: overlapping groups of five and a late low answer.
    Song(16,"14031425","-1--0---2-",
        "1-5--a-9--", "8--5-2--5-", "0-37--9--5", "4--2--4-6-",
        "a-97----5-", "2--5-8-5--", "1-46--9--7", "8--6-3----"),
    // Rime Choir: high, widely separated notes above open fifths.
    Song(24,"25301430","0----1--",
        "9---b-9-", "8--6----", "b--8-6--", "7---5---",
        "a---9-7-", "8--5--3-", "4-6--8--", "9----5--")
)

internal class Score {
    private val drift = AudioAssetId.music("drift")
    private val pads = IntArray(7) { AudioAssetId.music("pad$it") }
    private val keys = IntArray(12) { AudioAssetId.sound("key$it") }
    private val drums = IntArray(3) { AudioAssetId.sound("drum$it") }
    private var zone = -1
    private var bar = 0
    private var column = 0
    private var age = 0
    private var duration = 0
    private var playing = 0
    private var level = 0

    fun play(g: Astralia, audio: AudioContext) {
        if (g.title || g.complete) {
            if (playing != drift) audio.loopMusic(drift,106)
            playing = drift
            zone = -1
            return
        }
        val z = if (g.inBattle) g.target.zone else g.here.zone
        val song = songs[z]
        if (z != zone) {
            zone = z
            bar = 0
            column = 0
            age = 0
        }
        val beat = song.drums.length
        val line = bar and 7
        val chord = pads[song.harmony[line]-'0']
        if (age == 0) duration = when {
            g.inBattle -> if (g.hydraBattle) 11 else 13 + z%3
            g.here.vault -> song.ticks+3
            else -> song.ticks
        }
        // Ramp down before changing the audio source. Reusing the same ID
        // adjusts the volume of the looping waveform without restarting it.
        val edge = minOf(column*duration+age,(beat-column)*duration-age)
        val volume = if (g.map) 32 else if (g.here.vault) 62 else 82
        val gain = volume * minOf(12,edge/3*3) / 12
        if (playing != chord || gain != level) {
            audio.loopMusic(chord,gain)
            playing = chord
            level = gain
        }
        if (age == 0 && !g.map) {
            val note = song.bars[line][column]
            val drum = song.drums[column]
            val quiet = g.here.interior && !g.inBattle
            if (note != '-') {
                val index = if (note == 'a') 10 else if (note == 'b') 11 else note-'0'
                audio.playSound(keys[index],if (quiet) 48 else 61)
            } else if ((bar >= 8 || g.here.vault) && column == beat-2) {
                // A lower countermelody on the repeat.
                audio.playSound(keys["0134232"[song.harmony[line]-'0']-'0'],39)
            }
            if (!quiet && drum != '-') audio.playSound(drums[drum-'0'],if (g.inBattle) 88 else 57)
            else if (g.inBattle && column%2 == 0)
                audio.playSound(drums[if (g.fight.secondPhase) 2 else 1],65)
        }
        if (++age == duration) {
            age = 0
            if (++column == beat) {
                column = 0
                bar = (bar+1) and 15
            }
        }
    }
}
