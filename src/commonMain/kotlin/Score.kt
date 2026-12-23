package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext

// One eighth note per column, D3 F G A C D E F G A Bb C5. An asterisk plays
// the district's own instrument in place of a drum, leaving a voice for FX.
private class Song(val ticks: Int, val harmony: String, val down: String, val answer: String,
                   vararg val bars: String)

private val songs = arrayOf(
    // Lotus Dusk. A soft lute answers a descending call.
    Song(22,"0123541042314050","0---*---","--*--1--",
        "5--9--7-", "-5-4--3-", "1--4--6-", "8---6-4-",
        "3-5--8--", "2---1-3-", "a--9--7-", "-6--5---",
        "2--5-8-7", "4-7--9--", "b---8-6-", "a--5----",
        "-2-5--8-", "9-75-3--", "3---6--4", "5-------"),
    // Tidal Vault. Drips fall between groups of three.
    Song(18,"4301435014204350","0-*1--","-*--1*",
        "2-5-8-", "6-4--2", "0-3--5", "7--a-9",
        "8--5-3", "2-4-6-", "3--6-8", "7-5---",
        "a-75--", "8--52-", "-4-79-", "5---3-",
        "25--87", "-6--4-", "3-68-9", "5-----"),
    // Cinder Wood. Struck metal marks the piston in 3 + 2 + 2.
    Song(15,"0504165402504150","2--*-0-","*0-1-2-",
        "0-30-5-", "3--6-3-", "0-37-50", "2--5-2-",
        "1-51-a-", "2--5--2", "3-63-8-", "2--1-0-",
        "0-5-730", "1-4-971", "3-638--", "-50-3-0",
        "2-8-52-", "1-5-a75", "3-6-83-", "0--0---"),
    // Violet Deep. Low distorted pulse under a falling figure.
    Song(17,"6054615064056130","0-2-*---","*--1--2-",
        "a--8--5-", "9-7--5--", "8--6--3-", "5-2-----",
        "a--b-a8-", "7--5--1-", "6-8--6-3", "0---3--5",
        "2---a-8-", "-2-5-8--", "0-3----5", "-6-3--8-",
        "2---8-ab", "a75--1--", "4--6-8--", "5-3-0---"),
    // Spore Hollow. Hollow wood, pairs of five and a late low answer.
    Song(16,"1403142542314030","-1--*---2-","*-0--*--1-",
        "1-5--a-9--", "8--5-2--5-", "0-37--9--5", "4--2--4-6-",
        "a-97----5-", "2--5-8-5--", "1-46--9--7", "8--6-3----",
        "2-58---2-5", "7--9-74---", "-4-68--b8-", "a----5-1--",
        "8-52--8-5-", "0-35--7--9", "b--8--64--", "5---3--0--"),
    // Rime Choir. A high glass bell tolls over open fifths.
    Song(24,"2530143012530420","*----1--","---*----",
        "9---b-9-", "8--6----", "b--8-6--", "7---5---",
        "a---9-7-", "8--5--3-", "4-6--8--", "9----5--",
        "a--7---5", "9----b--", "-8--6-3-", "4--8----",
        "5-7---9-", "a--8--5-", "7---4---", "5-------")
)

// Shorter call-and-response ostinatos leave space for each guardian's cues.
private val battles = arrayOf(
    Song(14,"0450","0-1-*--1","*-0-1-2-", "0-35-75-", "2--5-8-5", "363-8--6", "5--30-3-"),
    Song(13,"4305","0-1*-1","*-20-1", "258-5-", "864-2-", "035-79", "8-6-3-"),
    Song(11,"0650","2-0*-01","*201-2-", "003-750", "22a-82-", "336-983", "05-30--"),
    Song(11,"6065","*--20-1-","0-2-*-2-", "2-2-a8-2", "0-0-95-0", "2-2-ba8-", "3-683---"),
    Song(12,"4103","*-1-02--1-","0--*-01-2-", "2-528-52--", "1-51a-75--", "0-357-95--", "4-684--2--"),
    Song(15,"2510","*--1-0--","0-1--*1-", "1-4-9--b", "3-6-8--9", "1-5-a--7", "0-3-5---")
)

internal class Score {
    private val drift = AudioAssetId.music("drift")
    private val pads = IntArray(7) { AudioAssetId.music("pad$it") }
    private val keys = IntArray(12) { AudioAssetId.sound("key$it") }
    private val drums = IntArray(3) { AudioAssetId.sound("drum$it") }
    private val accents = IntArray(Atlas.ZONES) { AudioAssetId.sound("accent$it") }
    private var current: Song? = null
    private var bar = 0
    private var column = 0
    private var age = 0
    private var duration = 0
    private var playing = 0
    private var level = 0

    fun play(g: Astralia, audio: AudioContext) {
        if (g.title || g.complete) {
            val gain = if (g.title || g.endingTick >= Finale.DAWN) 106 else 34
            if (playing != drift || level != gain) audio.loopMusic(drift,gain)
            level = gain
            playing = drift
            current = null
            return
        }
        val z = if (g.inBattle) g.target.zone else g.here.zone
        val song = if (g.inBattle) battles[z] else songs[z]
        if (song !== current) {
            current = song
            bar = 0
            column = 0
            age = 0
        }
        val beat = song.down.length
        val line = if (g.here.vault && !g.inBattle) (bar+8)%16 else bar
        val chord = pads[song.harmony[line]-'0']
        if (age == 0) duration = song.ticks + if (g.here.vault) 3 else 0
        // Reusing the same ID changes the volume without restarting the pad.
        val edge = minOf(column*duration+age,(beat-column)*duration-age)
        val volume = if (g.paused) 32 else if (g.here.vault) 62 else 82
        val gain = volume * minOf(12,edge/3*3) / 12
        if (playing != chord || gain != level) {
            audio.loopMusic(chord,gain)
            playing = chord
            level = gain
        }
        if (age == 0 && !g.paused) {
            val note = song.bars[line][column]
            val quiet = g.here.interior && !g.inBattle
            if (note != '-') {
                val index = if (note == 'a') 10 else if (note == 'b') 11 else note-'0'
                audio.playSound(keys[index],if (quiet) 48 else 61)
            }
            val rhythm = if (line%2 == 0) song.down else song.answer
            val drum = rhythm[column]
            if (drum == '*') audio.playSound(accents[z],if (quiet) 39 else 66)
            else if (!quiet && drum != '-') audio.playSound(drums[drum-'0'],if (g.inBattle) 82 else 57)
            else if (g.inBattle && g.fight.secondPhase && column%2 == 0) audio.playSound(drums[2],57)
        }
        if (++age == duration) {
            age = 0
            if (++column == beat) {
                column = 0
                bar = (bar+1)%song.bars.size
            }
        }
    }
}
