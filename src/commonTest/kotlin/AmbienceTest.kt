package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputState
import kotlin.test.*

class AmbienceTest {
    private val pad = InputState()
    private val out = AudioContext(16)

    private fun notes(game: Astra, ticks: Int): List<Int> {
        val result = mutableListOf<Int>()
        repeat(ticks) {
            out.beginFrame()
            game.audio(out)
            for (i in 0 until out.commandCount) {
                if (out.commandField(i,0) == AudioCommandType.PLAY_SOUND) result.add(out.commandField(i,1))
            }
            assertEquals(0,out.droppedCommandCount)
        }
        return result
    }

    @Test fun doorsAndBattlesChangeOnTheNextKickWithoutResettingTheClock() {
        val g = Astra()
        val score = Score()
        fun enter(id: Int) {
            val c = g.world.cells[id]
            g.body.reset(c.x+80,c.y+16)
            g.update(pad)
            assertSame(c,g.here)
        }
        val hits = mutableMapOf<Int,MutableList<Int>>()
        val kicks = mutableListOf<Int>()
        repeat(336) { t ->
            val w = g.world
            when (t) {
                3 -> { g.begin(1); enter(w.entrances[0]) }
                35, 73 -> enter(w.cells[w.entrances[0]].door)
                46 -> enter(w.entrances[0]) // Cancel the first request before the beat.
                111 -> enter(w.cells[w.backDoors[0]].door)
                132 -> enter(w.entrances[4])
                161 -> g.pausePage = PausePage.entries.first()
                187 -> g.pausePage = null
                192 -> { g.awaken(5); enter(w.lairs[5]); g.awaitArrival() }
                246 -> g.title = true
            }
            out.beginFrame()
            score.play(g,out)
            assertEquals(0,out.droppedCommandCount)
            assertTrue(out.commandCount <= 3)
            for (i in 0 until out.commandCount) {
                if (out.commandField(i,0) != AudioCommandType.PLAY_SOUND) continue
                val id = out.commandField(i,1)
                if (id == AudioAssetId.sound("drum0")) kicks.add(t)
                hits.getOrPut(id) { mutableListOf() }.add(t)
            }
        }
        assertEquals((0 until 336 step 28).toList(),kicks)
        assertEquals(listOf(28,84),hits[AudioAssetId.sound("low0")].orEmpty())
        assertEquals(listOf(42,70,126),hits[AudioAssetId.sound("bass0")].orEmpty())
        assertEquals(listOf(98,210,238),hits[AudioAssetId.sound("bass2")].orEmpty())
        assertEquals(listOf(154,182),hits[AudioAssetId.sound("bass1")].orEmpty())
    }

    @Test fun pauseKeepsTheSameBeatAndNotesAcrossPagesAndResume() {
        val playing = Astra().apply { begin(1) }
        val browsing = Astra().apply { begin(1) }
        assertEquals(notes(playing,53),notes(browsing,53))
        for (page in PausePage.entries) {
            browsing.pausePage = page
            val clock = browsing.tick
            repeat(271) { browsing.update(pad) }
            assertEquals(clock,browsing.tick)
            val soundtrack = notes(browsing,271)
            assertTrue(soundtrack.size > 8)
            assertEquals(notes(playing,271),soundtrack)
        }
        browsing.pausePage = null
        assertEquals(notes(playing,300),notes(browsing,300))
    }

    @Test fun pacingAcrossAnEdgeLeavesMusicAndSkyAloneInBothDirections() {
        val g = Astra().apply { begin(2) }
        val east = g.world.cells[14*Atlas.COLS+13]
        val west = g.world.cells[east.id-1]
        assertEquals(0,east.zone)
        assertEquals(2,west.zone)
        g.world.cells[g.world.lairs[0]].boss = false
        g.restoreGates()
        g.grace = 9999
        fun stand(x: Int, ticks: Int) {
            g.body.reset(x,east.y+16)
            repeat(ticks) { g.update(pad) }
        }
        for (dir in listOf(1,-1)) {
            val old = if (dir == 1) east else west
            val next = if (dir == 1) west else east
            stand(old.centerX,72)
            repeat(8) {
                stand(east.x-8*dir,30)
                assertSame(next,g.here)
                assertSame(old,g.backdrop)
                stand(east.x+8*dir,3)
            }
            stand(east.x-8*dir,71)
            assertSame(old,g.backdrop)
            val cue = notes(g,260)
            assertTrue(AudioAssetId.sound("accent${old.zone}") in cue)
            assertFalse(AudioAssetId.sound("accent${next.zone}") in cue)
            g.update(pad)
            assertSame(next,g.backdrop)
            assertTrue(AudioAssetId.sound("accent${next.zone}") in notes(g,260))
        }
    }
}
