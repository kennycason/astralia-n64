package game.astralia

import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BellWardenTest {
    // Exercises the command stream for a long run. Only a console or emulator
    // can check whether the video hardware actually presents those frames.
    @Test fun sustainedCombatKeepsDrawingAndRespondingAcrossThe34MinuteMark() {
        val g = Astralia().apply { begin(0x1af142) }
        g.awaken(5)
        val c = g.world.cells[g.world.lairs[5]]
        g.body.reset(c.x+80,c.y+16)
        g.cameraX = c.centerX
        g.cameraY = c.y+102
        g.owned = Relic.ECHO
        g.selected = Relic.ECHO
        g.capacity = 10
        val pad = InputState()
        val audio = AudioContext(16)
        val render = RenderContext(512)
        var previous = 0
        var still = 0
        var lastHit = 0
        var lastHurt = 0
        val duration = 36*60*60
        repeat(duration) { tick ->
            // Hold both combatants alive for 18 minutes of each phase.
            g.health = 9
            val hp = if (tick < duration/2) g.fight.maximum else g.fight.maximum/3
            if (tick > 0) g.fight.health = hp
            pad.reset()
            pad.set(if (tick%160 < 80) InputButton.LEFT else InputButton.RIGHT)
            pad.set(InputButton.B)
            pad.set(InputButton.A,tick%51 < 25)
            pad.set(InputButton.UP,tick%54 < 11)
            g.update(pad)
            if (g.fight.health < hp) lastHit = tick
            if (g.health < 9) lastHurt = tick
            audio.beginFrame()
            g.audio(audio)
            render.beginFrame(320,240,true)
            g.draw(render)
            assertTrue(g.inBattle)
            assertEquals(0,render.droppedCommandCount)
            assertEquals(0,audio.droppedCommandCount)
            var hash = 0
            for (i in 0 until render.commandCount) for (field in 0 until RenderContext.FIELD_COUNT) {
                hash = 31*hash + render.commandField(i,field)
            }
            still = if (hash == previous) still+1 else 0
            assertTrue(still < 60, "Unchanged combat commands at tick $tick")
            previous = hash
        }
        assertEquals(duration,g.runTicks)
        assertTrue(lastHit > 34*60*60)
        assertTrue(lastHurt > 34*60*60)
    }
}
