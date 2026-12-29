package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext

// One eighth note per column, D3 F G A C D E F G A Bb C5. An asterisk plays
// the district's own instrument in place of a drum, leaving a voice for FX.
// L, M, H play that instrument in three registers. A short call returns
// every eight bars and fragments of it follow the player indoors.
private class Song(val ticks: Int, val harmony: String, val down: String, val answer: String,
                   vararg val bars: String)

private val songs = arrayOf(
    // Lotus Dusk. A soft lute answers a descending call.
    Song(22,"012354102310415042314050","0---*---","--*--1--",
        "L--M--H-", "-M-L--3-", "1--4--6-", "8---6-4-",
        "3-5--8--", "2---1-3-", "a--9--7-", "-6--5---",
        "L--M--H-", "-M-L--6-", "5-3---1-", "0--3--5-",
        "2---8-a-", "-9-7-5--", "6-83----", "5-----3-",
        "L--M--H-", "M-7--L--", "b---8-6-", "a--5----",
        "-2-5--8-", "9-75-3--", "3---6--4", "5-------"),
    // Tidal Vault. Drips fall between groups of three.
    Song(18,"430143502340135014204350","0-*1--","-*--1*",
        "H-ML--", "H-M-L-", "0-3--5", "7--a-9",
        "8--5-3", "2-4-6-", "3--6-8", "7-5---",
        "H-ML--", "H-ML-5", "a-85-2", "-5---3",
        "5-a-97", "8-b-86", "3--28-", "5---0-",
        "H-ML--", "8--M-L", "-4-79-", "5---3-",
        "25--87", "-6--4-", "3-68-9", "5-----"),
    // Cinder Wood. Struck metal marks the piston in 3 + 2 + 2.
    Song(15,"050416541304654002504150","2--*-0-","*0-1-2-",
        "M-MH-L-", "M--H-L-", "0-37-50", "2--5-2-",
        "1-51-a-", "2--5--2", "3-63-8-", "2--1-0-",
        "M-MH-L-", "M-86-LL", "0--30-5", "2-52-a-",
        "a--85-2", "-3-83-5", "2-25-82", "0--0-3-",
        "M-MH-L-", "L-M-HHM", "3-638--", "-50-3-0",
        "2-8-52-", "1-5-a75", "3-6-83-", "0--0---"),
    // Violet Deep. Low distorted pulse under a falling figure.
    Song(17,"605461504601645064056130","0-2-*---","*--1--2-",
        "L---HM--", "L---H-M-", "8--6--3-", "5-2-----",
        "a--b-a8-", "7--5--1-", "6-8--6-3", "0---3--5",
        "L---HM--", "-L--H-5-", "0-0---9-", "-1-57-5-",
        "8---2-5-", "a---8-2-", "3-5-8--3", "0-------",
        "L---HM--", "-L-H-M--", "0-3----5", "-6-3--8-",
        "2---8-ab", "a75--1--", "4--6-8--", "5-3-0---"),
    // Spore Hollow. Hollow wood, pairs of five and a late low answer.
    Song(16,"140314254103124542314030","-1--*---2-","*-0--*--1-",
        "-LH-M--LH-", "M----L-M--", "0-37--9--5", "4--2--4-6-",
        "a-97----5-", "2--5-8-5--", "1-46--9--7", "8--6-3----",
        "-LH-M--LH-", "-M-57-L-M-", "3-57--9-53", "4--68--4--",
        "a--57--a-9", "7--49--7-4", "2-5-8a--52", "3-5--8----",
        "-LH-M--LH-", "H--M-L----", "-4-68--b8-", "a----5-1--",
        "8-52--8-5-", "0-35--7--9", "b--8--64--", "5---3--0--"),
    // Rime Choir. A high glass bell tolls over open fifths.
    Song(24,"253014304312531012530420","*----1--","---*----",
        "M-----H-", "L---M---", "b--8-6--", "7---5---",
        "a---9-7-", "8--5--3-", "4-6--8--", "9----5--",
        "M-----H-", "-L--M---", "a-7---5-", "7--4--9-",
        "8----3-5", "6--8----", "7--5--a-", "9-------",
        "M-----H-", "L----M--", "-8--6-3-", "4--8----",
        "5-7---9-", "a--8--5-", "7---4---", "5-------")
)

// Inside the gatehouses the pulse drops out. The quieter vault answers
// each court with its own tempo and a lower register.
private val courts = arrayOf(
    Song(19,"21034510","*----*--","---*----",
        "L---M-H-", "5--7--a-", "9-7--5--", "4---8--6",
        "5--8--a-", "8--5--3-", "1-5--7-9", "5-------"),
    Song(17,"43421350","-*-*--","----*-",
        "H--M-L", "-6-84-", "2-58--", "7--4-1",
        "-5--a-", "b-8-6-", "3-5--8", "5-----"),
    Song(16,"01354050","*--*---","--*--*-",
        "M-H--LM", "5-7--15", "6-8--46", "8--53--",
        "2-5-82-", "3--50-3", "8-53--2", "0------"),
    Song(21,"64016540","*-------","---*--*-",
        "L----H--", "M-2---5-", "7-----3-", "-1-5--a-",
        "8---5---", "-3-5--8-", "a-8--5--", "0-------"),
    Song(18,"14230145","--*--*----","*------*--",
        "L-H--M--L-", "-2-5--8-a-", "9--7-4----", "6-8--b-8--",
        "9--5---3-5", "7--a---7--", "8-52--5-8-", "3----5----"),
    Song(21,"23104530","*-----","---*--",
        "M--H-L", "8---6-", "a-7--5", "9-----",
        "5--8-a", "8--5--", "b-8-6-", "5-----")
)

private val vaults = arrayOf(
    Song(25,"04102530","--*-----","-----*--",
        "0---3-5-", "2----8--", "5--1--3-", "0-------",
        "1---4-7-", "3--2--3-", "4-6--4--", "5---0---"),
    Song(22,"14304250","*-----","--*---",
        "5--1--", "2-5--8", "6--4--", "3-----",
        "-2--5-", "-1--4-", "3--8-5", "0-----"),
    Song(20,"60546150","*----*-","---*---",
        "2--5--2", "0--3---", "3-5--8-", "5---2--",
        "2--8--5", "1-5--7-", "3---2--", "0------"),
    Song(24,"60614650","----*---","*-------",
        "2-------", "0---5---", "8---2---", "1--5--1-",
        "2--5---8", "a---8---", "3--2----", "0-------"),
    Song(21,"41302450","*--------*","-----*----",
        "2----5-8--", "1--5---7--", "4----6-8--", "3--5------",
        "1--4--7-4-", "2--5--8---", "3----5--3-", "0---------"),
    Song(27,"12403150","--*-----","------*-",
        "5---7---", "4----9--", "2---5-8-", "3-------",
        "4--6---8", "7---5---", "3--5--8-", "5-----0-")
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

// About +2.5 dB on the cartridge. Apply at the output so envelopes,
// rests and the six silent ticks between loops keep their authored timing.
internal fun mixLevel(level: Int) = (level*4/3).coerceAtMost(AudioContext.MAX_VOLUME)
internal fun AudioContext.cue(asset: Int, level: Int) = playSound(asset,mixLevel(level))

// Raise the melody and harmony another 25% over effects. Leave drums at
// cue level for headroom when a downbeat, shot and hit coincide.
private fun musicLevel(level: Int) = (level*5/3).coerceAtMost(AudioContext.MAX_VOLUME)
private fun AudioContext.note(asset: Int, level: Int) = playSound(asset,musicLevel(level))

internal class Score {
    private val drift = AudioAssetId.music("drift")
    private val pads = IntArray(7) { AudioAssetId.music("pad$it") }
    private val keys = IntArray(12) { AudioAssetId.sound("key$it") }
    private val drums = IntArray(3) { AudioAssetId.sound("drum$it") }
    private val low = IntArray(Atlas.ZONES) { AudioAssetId.sound("low$it") }
    private val high = IntArray(Atlas.ZONES) { AudioAssetId.sound("high$it") }
    private val accents = IntArray(Atlas.ZONES) { AudioAssetId.sound("accent$it") }
    private var current: Song? = null
    private var bar = 0
    private var column = 0
    private var age = 0
    private var playing = 0
    private var level = 0
    private var quietTicks = 0

    // An N64 buffer spans about 2.4 game ticks. Two ticks at zero could
    // disappear between polls, letting a chord cut off mid-wave. Leave
    // room for a mixer poll even when four updates share a frame.
    private fun sustain(audio: AudioContext, chord: Int, gain: Int) {
        val changing = playing != 0 && playing != chord && quietTicks < 6
        val next = if (changing) playing else chord
        val volume = if (changing) maxOf(0,level-21) else gain
        if (playing != next || level != volume) audio.loopMusic(next,musicLevel(volume))
        quietTicks = if (volume > 0) 0 else minOf(6,quietTicks+1)
        playing = next
        level = volume
    }

    fun play(g: Astralia, audio: AudioContext) {
        if (g.title || g.complete) {
            val gain = if (g.title || g.endingTick >= Finale.DAWN) 106 else 34
            sustain(audio,drift,gain)
            current = null
            return
        }
        val z = if (g.inBattle) g.target.zone else g.here.zone
        if (g.arrivalTicks > 0) {
            // Give the gate and the voice space before the first beat.
            sustain(audio,pads[battles[z].harmony[0]-'0'],if (g.paused) 14 else 28)
            current = null
            return
        }
        val song = when {
            g.inBattle -> battles[z]
            g.here.vault -> vaults[z]
            g.here.interior -> courts[z]
            else -> songs[z]
        }
        if (song !== current) {
            current = song
            bar = 0
            column = 0
            age = 0
        }
        val beat = song.down.length
        val chord = pads[song.harmony[bar]-'0']
        val duration = song.ticks
        // Reusing the same ID changes the volume without restarting the pad.
        val edge = minOf(column*duration+age,((beat-column)*duration-age-4).coerceAtLeast(0))
        val volume = if (g.deathTicks > 0) 18 else if (g.paused) 32 else if (g.here.vault) 62 else 82
        val gain = volume * minOf(12,edge/3*3) / 12
        sustain(audio,chord,gain)
        if (age == 0 && !g.paused && g.deathTicks == 0) {
            val note = song.bars[bar][column]
            val quiet = g.here.interior && !g.inBattle
            val lead = when (note) {
                'L' -> low[z]
                'M' -> accents[z]
                'H' -> high[z]
                else -> 0
            }
            if (lead != 0) audio.note(lead,if (quiet) 60 else 87)
            else if (note != '-') {
                val index = if (note == 'a') 10 else if (note == 'b') 11 else note-'0'
                audio.note(keys[index],if (quiet) 48 else 61)
            }
            val rhythm = if (bar%2 == 0) song.down else song.answer
            val drum = rhythm[column]
            if (drum == '*') {
                if (lead == 0) audio.note(accents[z],if (quiet) 39 else 66)
            } else if (!quiet && drum != '-') audio.cue(drums[drum-'0'],if (g.inBattle) 82 else 57)
            else if (g.inBattle && g.fight.secondPhase && column%2 == 0) audio.cue(drums[2],57)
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
