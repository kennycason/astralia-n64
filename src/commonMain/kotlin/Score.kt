package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioContext
import com.kengine.audio.MusicLoop
import com.kengine.audio.StepPattern
import com.kengine.audio.StepSequencer

// One clock runs through title, rooms, fights and pause. Four sixteenths
// per beat at 60 Hz gives 128.57 BPM. Drift uses the same grid in drift.py.
private const val STEP = 7
private const val BEAT = STEP * 4
private const val SILENCE = 6
private const val FADE = 6
private val pulse = StepPattern(STEP, 16, 1)

// Keep each district's melodic grouping over a straight kick. These map
// sixteenths to note columns. The anvil keeps its 3 + 2 + 2 accents.
private class Song(val harmony: String, val down: String, val answer: String,
                   vararg val bars: String) {
    val grid = when (bars[0].length) {
        6 -> "0--1-2--3--4-5--"
        7 -> "0-1-2-3--4-5--6-"
        8 -> "0-1-2-3-4-5-6-7-"
        10 -> "0-12-3-45-67-8-9"
        else -> error("Unsupported melodic grouping")
    }

    init {
        require(harmony.length == bars.size && down.length == 8 && answer.length == 8)
        for (bar in bars) require(bar.length == bars[0].length)
    }
}

// D3 F G A C D E F G A Bb C5. L/M/H play the local instrument.
// The two rhythm rows alternate between bars on the intervening
// sixteenths. * answers the lead, + plucks a chord tone, h opens the hat.
// The same rising figure opens both sides of the last threshold.
private val ascent = Song("06245103","-+h-*-h+","h--+h-+h",
    "L--3-6-8","b--9--H-","-6-4-2--","3----M--",
    "L--3-6-8","a-86--4-","-3--1--3","5---H---")
// The sea turns upside down in groups of three. At the summit the
// figure stretches out over suspended chords, then falls quiet at home.
private val inverse = Song("43501320","h-+--*h-","-+h--h+*",
    "H-8-6-","4-3L--","M--53-","1---3-","H-b-9-","8-65--","3-1-3-","L-----")
private val lastLight = Song("23140510","--+--h*-","h--+-*h+",
    "L---3-5-","8--9--H-","a--9--8-","6-----5-","3--5-8--","b---H---","8-6---3-","5-------")
private val home = Song("2103","--------","--------",
    "3---5---","8-----6-","3---1---","5-------")
private val witness = Song("06423150","h+h*-+hh","+hh+h*++",
    "L-36-8-b","H-9-8M6-","5-86-43-","L-1-3-5-",
    "L-36-8-b","H-a98-6-","4-3-1M3-","5---3-10")

private val songs = arrayOf(
    // Lotus Dusk. A soft lute answers a descending call.
    Song("012354102310415042314050","-h--*+h-","*-h+-h-+",
        "L--M--H-", "-M-L--3-", "1--4--6-", "8---6-4-",
        "3-5--8--", "2---1-3-", "a--9--7-", "-6--5---",
        "L--M--H-", "-M-L--6-", "5-3---1-", "0--3--5-",
        "2---8-a-", "-9-7-5--", "6-83----", "5-----3-",
        "L--M--H-", "M-7--L--", "b---8-6-", "a--5----",
        "-2-5--8-", "9-75-3--", "3---6--4", "5-------"),
    // Tidal Vault. Drips fall between groups of three.
    Song("430143502340135014204350","*-+h---h","-h--*+h+",
        "H-ML--", "H-M-L-", "0-3--5", "7--a-9",
        "8--5-3", "2-4-6-", "3--6-8", "7-5---",
        "H-ML--", "H-ML-5", "a-85-2", "-5---3",
        "5-a-97", "8-b-86", "3--28-", "5---0-",
        "H-ML--", "8--M-L", "-4-79-", "5---3-",
        "25--87", "-6--4-", "3-68-9", "5-----"),
    // Cinder Wood. Struck metal marks the piston in 3 + 2 + 2.
    Song("050416541304654002504150","h*h--+h+","h-+h*-hh",
        "M-MH-L-", "M--H-L-", "0-37-50", "2--5-2-",
        "1-51-a-", "2--5--2", "3-63-8-", "2--1-0-",
        "M-MH-L-", "M-86-LL", "0--30-5", "2-52-a-",
        "a--85-2", "-3-83-5", "2-25-82", "0--0-3-",
        "M-MH-L-", "L-M-HHM", "3-638--", "-50-3-0",
        "2-8-52-", "1-5-a75", "3-6-83-", "0--0---"),
    // Violet Deep. Low distorted pulse under a falling figure.
    Song("605461504601645064056130","--h+*-h+","*h--h++h",
        "L---HM--", "L---H-M-", "8--6--3-", "5-2-----",
        "a--b-a8-", "7--5--1-", "6-8--6-3", "0---3--5",
        "L---HM--", "-L--H-5-", "0-0---9-", "-1-57-5-",
        "8---2-5-", "a---8-2-", "3-5-8--3", "0-------",
        "L---HM--", "-L-H-M--", "0-3----5", "-6-3--8-",
        "2---8-ab", "a75--1--", "4--6-8--", "5-3-0---"),
    // Spore Hollow. Hollow wood, pairs of five and a late low answer.
    Song("140314254103124542314030","*-+--h+h","h+*-h-+-",
        "-LH-M--LH-", "M----L-M--", "0-37--9--5", "4--2--4-6-",
        "a-97----5-", "2--5-8-5--", "1-46--9--7", "8--6-3----",
        "-LH-M--LH-", "-M-57-L-M-", "3-57--9-53", "4--68--4--",
        "a--57--a-9", "7--49--7-4", "2-5-8a--52", "3-5--8----",
        "-LH-M--LH-", "H--M-L----", "-4-68--b8-", "a----5-1--",
        "8-52--8-5-", "0-35--7--9", "b--8--64--", "5---3--0--"),
    // Rime Choir. A high glass bell tolls over open fifths.
    Song("253014304312531012530420","-*--+-h-","h-+*-h-+",
        "M-----H-", "L---M---", "b--8-6--", "7---5---",
        "a---9-7-", "8--5--3-", "4-6--8--", "9----5--",
        "M-----H-", "-L--M---", "a-7---5-", "7--4--9-",
        "8----3-5", "6--8----", "7--5--a-", "9-------",
        "M-----H-", "L----M--", "-8--6-3-", "4--8----",
        "5-7---9-", "a--8--5-", "7---4---", "5-------")
)

// Indoors the same pulse recedes under longer rests and softer answers.
private val courts = arrayOf(
    Song("21034510","--*---+-","-+--*---",
        "L---M-H-", "5--7--a-", "9-7--5--", "4---8--6",
        "5--8--a-", "8--5--3-", "1-5--7-9", "5-------"),
    Song("43421350","-*-+----","---*--+-",
        "H--M-L", "-6-84-", "2-58--", "7--4-1",
        "-5--a-", "b-8-6-", "3-5--8", "5-----"),
    Song("01354050","*---+-h-","--*--h--",
        "M-H--LM", "5-7--15", "6-8--46", "8--53--",
        "2-5-82-", "3--50-3", "8-53--2", "0------"),
    Song("64016540","---*---+","*--+----",
        "L----H--", "M-2---5-", "7-----3-", "-1-5--a-",
        "8---5---", "-3-5--8-", "a-8--5--", "0-------"),
    Song("14230145","-*---+--","---+--*-",
        "L-H--M--L-", "-2-5--8-a-", "9--7-4----", "6-8--b-8--",
        "9--5---3-5", "7--a---7--", "8-52--5-8-", "3----5----"),
    Song("23104530","--+---*-","---*-+--",
        "M--H-L", "8---6-", "a-7--5", "9-----",
        "5--8-a", "8--5--", "b-8-6-", "5-----")
)

private val vaults = arrayOf(
    Song("04102530","--*-----","-----*--",
        "0---3-5-", "2----8--", "5--1--3-", "0-------",
        "1---4-7-", "3--2--3-", "4-6--4--", "5---0---"),
    Song("14304250","*-------","---*----",
        "5--1--", "2-5--8", "6--4--", "3-----",
        "-2--5-", "-1--4-", "3--8-5", "0-----"),
    Song("60546150","----*--+","-*------",
        "2--5--2", "0--3---", "3-5--8-", "5---2--",
        "2--8--5", "1-5--7-", "3---2--", "0------"),
    Song("60614650","----*---","*-------",
        "2-------", "0---5---", "8---2---", "1--5--1-",
        "2--5---8", "a---8---", "3--2----", "0-------"),
    Song("41302450","*----+--","------*-",
        "2----5-8--", "1--5---7--", "4----6-8--", "3--5------",
        "1--4--7-4-", "2--5--8---", "3----5--3-", "0---------"),
    Song("12403150","--*-----","-----*--",
        "5---7---", "4----9--", "2---5-8-", "3-------",
        "4--6---8", "7---5---", "3--5--8-", "5-----0-")
)

// Shorter call-and-response ostinatos leave space for each guardian's cues.
private val battles = arrayOf(
    Song("0450","h-*h+h-h","*+h--h+h", "0-35-75-", "2--5-8-5", "363-8--6", "5--30-3-"),
    Song("4305","h-+*h-h+","*hh+h-h-", "258-5-", "864-2-", "035-79", "8-6-3-"),
    Song("0650","hh+h*-h+","h+*hh-h+", "003-750", "22a-82-", "336-983", "05-30--"),
    Song("6065","h*-+h+hh","+hh*h-h+", "2-2-a8-2", "0-0-95-0", "2-2-ba8-", "3-683---"),
    Song("4103","h*+h--hh","+*hh+h-+", "2-528-52--", "1-51a-75--", "0-357-95--", "4-684--2--"),
    Song("2510","-h*hh+h-","h-+*hh-+", "1-4-9--b", "3-6-8--9", "1-5-a--7", "0-3-5---")
)

// Each cue keeps its authored balance. The cartridge mixer limits the
// combined peak when shots, a monster and the drum kit hit together.
internal fun mixLevel(level: Int) = (level*5/3).coerceAtMost(AudioContext.MAX_VOLUME)
internal fun AudioContext.cue(asset: Int, level: Int) = playSound(asset,mixLevel(level))

internal class Score {
    private val drift = AudioAssetId.music("drift")
    private val pads = IntArray(7) { AudioAssetId.music("pad$it") }
    private val keys = IntArray(12) { AudioAssetId.sound("key$it") }
    private val bass = IntArray(7) { AudioAssetId.sound("bass$it") }
    private val drums = IntArray(3) { AudioAssetId.sound("drum$it") }
    private val low = IntArray(Atlas.ZONES) { AudioAssetId.sound("low$it") }
    private val high = IntArray(Atlas.ZONES) { AudioAssetId.sound("high$it") }
    private val accents = IntArray(Atlas.ZONES) { AudioAssetId.sound("accent$it") }
    private val sequencer = StepSequencer()

    // An N64 buffer spans about 2.4 game ticks. Two ticks at zero could
    // disappear between polls, letting a chord cut off mid-wave. Leave
    // room for a mixer poll even when four updates share a frame.
    private val music = MusicLoop(fadeStep = mixLevel(21), silentTicks = SILENCE)

    // The gate climbs an open chord. The Witness gives it back in reverse.
    fun crystalNote(audio: AudioContext, index: Int) {
        val pitch = when (index) { 0 -> 0; 1 -> 3; 2 -> 5; 3 -> 6; 4 -> 8; else -> 11 }
        audio.cue(keys[pitch],120)
    }

    private var playing: Song? = null
    private var zone = 0
    private var bar = 0
    private var beat = 0
    private var driftFade = 0

    private fun requested(g: Astra, z: Int): Song? = when {
        g.title || g.complete || g.releaseTicks >= 0 -> null
        g.inBattle -> if (g.target.cosmic) witness else battles[z]
        g.here.temple || g.here.cosmic && g.homeward -> home
        g.here.cosmic && g.backdrop.sky >= 5 -> lastLight
        g.here.cosmic && g.backdrop.sky >= 3 -> inverse
        g.here.cosmic -> ascent
        g.here.vault -> vaults[z]
        g.here.interior -> courts[z]
        else -> songs[z]
    }

    fun play(g: Astra, audio: AudioContext) {
        sequencer.tick(pulse)
        val time = sequencer.tickInBar % BEAT
        val district = if (g.inBattle) g.target.zone else g.backdrop.zone
        val z = if (district == Empyrean.ZONE) 5 else district
        val next = requested(g,z)
        // Let the outgoing pad reach silence before starting the pre-rendered
        // title loop. A return to gameplay while waiting cancels this fade.
        if (next != null) driftFade = 0
        if (time == 0) {
            val current = playing
            if (current !== next && (next != null || driftFade >= FADE+SILENCE)) {
                playing = next
                zone = z
                bar = 0
                beat = 0
            } else if (current != null && ++beat == 4) {
                beat = 0
                bar = (bar+1) % current.bars.size
            }
        }

        val song = playing
        if (song == null) {
            val loud = g.title || g.endingTick >= Finale.DAWN
            val level = if (loud) 106 else 34
            val fade = if (next == null) FADE else (BEAT-time-SILENCE).coerceIn(0,FADE)
            music.sustain(audio,drift,mixLevel(level*fade/FADE))
            if (time == 0) audio.cue(drums[0],if (loud) 100 else 34)
            return
        }
        val chord = song.harmony[bar]-'0'
        val battle = song === witness || song === battles[zone]
        val quiet = song === courts[zone] || song === vaults[zone] || song === home
        val reveal = battle && g.arrivalTicks > 0
        val final = song === witness && g.fight.transcendent
        val breakdown = reveal || final && g.fight.phaseTicks > 0 ||
            g.deathTicks > 0 || g.gateTicks > 0 || next == null
        val volume = when {
            breakdown -> 38
            g.paused || quiet -> 65
            battle -> 83
            else -> 92
        }
        // Duck the pad under every kick. Let the next chord open into
        // the offbeat, with six silent ticks for the cartridge audio buffer.
        val changing = beat == 3 && song.harmony[(bar+1)%song.bars.size] != song.harmony[bar]
        val rise = minOf(12, time/3*3)
        val fall = if (changing || next !== song) (BEAT-time-SILENCE).coerceIn(0,12) else 12
        if (next == null) driftFade++
        music.sustain(audio,pads[chord],mixLevel(volume*minOf(rise,fall)/12))
        if (time == 0) {
            val kick = when {
                breakdown || song === home -> 38
                g.paused -> 68
                quiet -> if (song === vaults[zone]) 57 else 73
                battle -> 116
                else -> 106
            }
            audio.cue(drums[0],kick)
        }
        if (breakdown) return

        // A slightly late clap leaves the attack of the kick exposed.
        if (time == 1 && sequencer.step/4%2 == 1 && !quiet)
            audio.cue(drums[1],if (battle) 94 else 79)
        if (!sequencer.onStep) return
        val step = beat*4+sequencer.step%4
        val column = song.grid[step]
        val late = battle && g.fight.secondPhase
        if (time == BEAT/2) {
            val level = when {
                song === home -> 30
                g.paused || quiet -> 53
                battle -> 94
                else -> 83
            }
            audio.cue(bass[chord],level)
        }
        if (column != '-') melody(audio,song,column-'0',quiet)
        if (step%2 == 1) {
            val pattern = if (bar%2 == 0) song.down else song.answer
            val hit = when {
                final && step%4 == 1 -> '+'
                late && step >= 13 -> if (step == 13) 'h' else 'c'
                song === songs[zone] && bar%8 >= 4 && step%4 == 3 -> '+'
                else -> pattern[step/2]
            }
            when (hit) {
                '*' -> audio.cue(accents[zone],if (quiet) 41 else 62)
                'h' -> audio.cue(drums[2],if (quiet) 31 else if (battle) 71 else 57)
                'c' -> audio.cue(drums[1],75)
                '+' -> {
                    val tone = arpeggios[chord][(step/2+bar)%4]-'0'
                    audio.cue(keys[tone],if (final) 84 else if (quiet) 38 else 52+bar%4*6)
                }
            }
        }
    }

    private fun melody(audio: AudioContext, song: Song, column: Int, quiet: Boolean) {
        val written = song.bars[bar][column]
        val note = if (song === songs[zone] && bar%8 >= 2 && written in '0'..'9') {
            when (zone) {
                0 -> if (column == 0) 'L' else written
                1 -> if (column%3 == 2) 'H' else written
                2 -> if (column == 3 || column == 5) 'M' else written
                3 -> if (column%4 == 0) 'L' else written
                4 -> if (column%5 == 1) 'M' else written
                else -> if (column == 0 || column == 6) 'H' else written
            }
        } else written
        val lead = when (note) {
            'L' -> low[zone]
            'M' -> accents[zone]
            'H' -> high[zone]
            else -> 0
        }
        if (lead != 0) audio.cue(lead,if (quiet) 62 else 86)
        else if (note != '-') {
            val index = when (note) { 'a' -> 10; 'b' -> 11; else -> note-'0' }
            audio.cue(keys[index],if (quiet) 53 else 76)
        }
    }
}

private val arpeggios = arrayOf("3579","5379","3479","4685","2578","3568","2848")
