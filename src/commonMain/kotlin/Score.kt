package game.astralia

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext

// One eighth note per column, D3 F G A C D E F G A Bb C5. An asterisk plays
// the district's own instrument in place of a drum, leaving a voice for FX.
// L, M, H play that instrument in three registers. A short call returns
// every eight bars and fragments of it follow the player indoors.
private class Song(val ticks: Int, val harmony: String, val down: String, val answer: String,
                   vararg val bars: String)

// The same rising figure opens both sides of the last threshold.
private val ascent = Song(13,"06245103","0-2--*-2","--2-1-2-",
    "L--3-6-8","b--9--H-","-6-4-2--","3----M--",
    "L--3-6-8","a-86--4-","-3--1--3","5---H---")
private val witness = Song(9,"06423150","02201-2*","0-120201",
    "L-36-8-b","H-9-8M6-","5-86-43-","L-1-3-5-",
    "L-36-8-b","H-a98-6-","4-3-1M3-","5---3-10")

private val songs = arrayOf(
    // Lotus Dusk. A soft lute answers a descending call.
    Song(15,"012354102310415042314050","02120*12","0*12021-",
        "L--M--H-", "-M-L--3-", "1--4--6-", "8---6-4-",
        "3-5--8--", "2---1-3-", "a--9--7-", "-6--5---",
        "L--M--H-", "-M-L--6-", "5-3---1-", "0--3--5-",
        "2---8-a-", "-9-7-5--", "6-83----", "5-----3-",
        "L--M--H-", "M-7--L--", "b---8-6-", "a--5----",
        "-2-5--8-", "9-75-3--", "3---6--4", "5-------"),
    // Tidal Vault. Drips fall between groups of three.
    Song(14,"430143502340135014204350","02*12-","0*2122",
        "H-ML--", "H-M-L-", "0-3--5", "7--a-9",
        "8--5-3", "2-4-6-", "3--6-8", "7-5---",
        "H-ML--", "H-ML-5", "a-85-2", "-5---3",
        "5-a-97", "8-b-86", "3--28-", "5---0-",
        "H-ML--", "8--M-L", "-4-79-", "5---3-",
        "25--87", "-6--4-", "3-68-9", "5-----"),
    // Cinder Wood. Struck metal marks the piston in 3 + 2 + 2.
    Song(13,"050416541304654002504150","02-120*","021*012",
        "M-MH-L-", "M--H-L-", "0-37-50", "2--5-2-",
        "1-51-a-", "2--5--2", "3-63-8-", "2--1-0-",
        "M-MH-L-", "M-86-LL", "0--30-5", "2-52-a-",
        "a--85-2", "-3-83-5", "2-25-82", "0--0-3-",
        "M-MH-L-", "L-M-HHM", "3-638--", "-50-3-0",
        "2-8-52-", "1-5-a75", "3-6-83-", "0--0---"),
    // Violet Deep. Low distorted pulse under a falling figure.
    Song(14,"605461504601645064056130","0-12*012","0*1-0212",
        "L---HM--", "L---H-M-", "8--6--3-", "5-2-----",
        "a--b-a8-", "7--5--1-", "6-8--6-3", "0---3--5",
        "L---HM--", "-L--H-5-", "0-0---9-", "-1-57-5-",
        "8---2-5-", "a---8-2-", "3-5-8--3", "0-------",
        "L---HM--", "-L-H-M--", "0-3----5", "-6-3--8-",
        "2---8-ab", "a75--1--", "4--6-8--", "5-3-0---"),
    // Spore Hollow. Hollow wood, pairs of five and a late low answer.
    Song(14,"140314254103124542314030","021*20212-","0*12-021*2",
        "-LH-M--LH-", "M----L-M--", "0-37--9--5", "4--2--4-6-",
        "a-97----5-", "2--5-8-5--", "1-46--9--7", "8--6-3----",
        "-LH-M--LH-", "-M-57-L-M-", "3-57--9-53", "4--68--4--",
        "a--57--a-9", "7--49--7-4", "2-5-8a--52", "3-5--8----",
        "-LH-M--LH-", "H--M-L----", "-4-68--b8-", "a----5-1--",
        "8-52--8-5-", "0-35--7--9", "b--8--64--", "5---3--0--"),
    // Rime Choir. A high glass bell tolls over open fifths.
    Song(16,"253014304312531012530420","0*1-0212","021*0-12",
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
    Song(12,"0450","02120*12","0*120210", "0-35-75-", "2--5-8-5", "363-8--6", "5--30-3-"),
    Song(12,"4305","021*21","0*1201", "258-5-", "864-2-", "035-79", "8-6-3-"),
    Song(11,"0650","021*201","0*21012", "003-750", "22a-82-", "336-983", "05-30--"),
    Song(10,"6065","0*120210","02120*12", "2-2-a8-2", "0-0-95-0", "2-2-ba8-", "3-683---"),
    Song(12,"4103","0*12021012","021*201201", "2-528-52--", "1-51a-75--", "0-357-95--", "4-684--2--"),
    Song(12,"2510","021*0212","0*120210", "1-4-9--b", "3-6-8--9", "1-5-a--7", "0-3-5---")
)

// Each cue keeps its authored balance. The cartridge mixer limits the
// combined peak when shots, a monster and the drum kit hit together.
internal fun mixLevel(level: Int) = (level*5/3).coerceAtMost(AudioContext.MAX_VOLUME)
internal fun AudioContext.cue(asset: Int, level: Int) = playSound(asset,mixLevel(level))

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
        if (playing != next || level != volume) audio.loopMusic(next,mixLevel(volume))
        quietTicks = if (volume > 0) 0 else minOf(6,quietTicks+1)
        playing = next
        level = volume
    }

    fun play(g: Astralia, audio: AudioContext) {
        if (g.title || g.complete || g.releaseTicks >= 0) {
            val gain = if (g.title || g.endingTick >= Finale.DAWN) 106 else 34
            sustain(audio,drift,gain)
            current = null
            return
        }
        val zone = if (g.inBattle) g.target.zone else g.here.zone
        // Glass chimes share the Rime Choir bank.
        val z = if (zone == Empyrean.ZONE) 5 else zone
        val duel = if (zone == Empyrean.ZONE) witness else battles[z]
        if (g.arrivalTicks > 0) {
            // Give the gate and the voice space before the first beat.
            sustain(audio,pads[duel.harmony[0]-'0'],if (g.paused) 14 else 28)
            current = null
            return
        }
        val song = when {
            g.inBattle -> duel
            g.here.cosmic -> ascent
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
        val volume = if (g.deathTicks > 0) 18 else if (g.paused) 32 else if (g.here.vault) 64 else 89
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
            if (lead != 0) audio.cue(lead,if (quiet) 63 else 96)
            else if (note != '-') {
                val index = if (note == 'a') 10 else if (note == 'b') 11 else note-'0'
                audio.cue(keys[index],if (quiet) 57 else 86)
            }
            val rhythm = if (bar%2 == 0) song.down else song.answer
            // A kick-clap pickup in phase two replaces the last two hits
            // of each bar, leaving the same number of voices for combat.
            val drum = if (g.inBattle && g.fight.secondPhase && column >= beat-2) {
                if (column == beat-2) '0' else '1'
            } else rhythm[column]
            if (drum == '*') {
                if (lead == 0) audio.cue(accents[z],if (quiet) 39 else 66)
            } else if (!quiet && drum != '-') {
                val strength = if (drum == '2') 60 else if (g.inBattle) 105 else 95
                audio.cue(drums[drum-'0'],strength)
            }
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
