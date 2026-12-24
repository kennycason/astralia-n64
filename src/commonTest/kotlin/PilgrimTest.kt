package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class PilgrimTest {
    @Test fun bothHostsAndTheSunriseShowTheSameIdleSamurai() {
        val game = Astralia().apply { begin(1) }
        val frame = RenderContext(512)
        val hero = RenderContext(80)
        val t = 24
        game.tick = t

        fun checkScene(x: Int, feet: Int) {
            hero.beginFrame(320,240,false)
            Pilgrim().draw(hero,x,feet,1,t)
            assertTrue(hero.commandCount > 0)
            assertEquals(0,hero.droppedCommandCount)
            for (world in listOf(false,true)) {
                frame.beginFrame(320,240,world)
                game.draw(frame)
                assertEquals(0,frame.droppedCommandCount)
                assertTrue((0..frame.commandCount-hero.commandCount).any { start ->
                    (0 until hero.commandCount).all { i ->
                        (0..7).all { k -> hero.commandField(i,k) == frame.commandField(start+i,k) }
                    }
                }, "Missing idle pose at ($x,$feet) in world=$world")
            }
        }

        checkScene(160+game.body.x-game.cameraX,120+game.cameraY-game.body.y)
        game.complete = true
        val pad = InputState()
        repeat(Finale.DAWN+t) { game.update(pad) }
        checkScene(85,169)
    }

    @Test fun motionMirrorsAroundTheFeetWithinTheDrawBudget() {
        val game = Astralia().apply { begin(1) }
        val b = game.body
        val right = RenderContext(80)
        val left = RenderContext(80)
        fun checkPose(t: Int, aim: Aim? = null) {
            right.beginFrame(320,240,true)
            left.beginFrame(320,240,false)
            game.pilgrim.draw(right,160,150,1,t,b,aim)
            game.pilgrim.draw(left,160,150,-1,t,b,aim)
            assertEquals(0,right.droppedCommandCount)
            assertEquals(0,left.droppedCommandCount)
            assertEquals(right.commandCount,left.commandCount)
            for (i in 0 until right.commandCount) {
                val type = right.commandField(i,0)
                val rect = type == RenderCommandType.FILL_RECT
                assertTrue(rect || type == RenderCommandType.DRAW_TRIANGLE)
                for (k in 0..7) {
                    val value = right.commandField(i,k)
                    val mirror = when {
                        rect && k == 1 -> 320-value-right.commandField(i,3)
                        !rect && (k == 1 || k == 3 || k == 6) -> 320-value
                        else -> value
                    }
                    assertEquals(mirror,left.commandField(i,k))
                }
            }
        }
        val pad = InputState().apply { set(InputButton.R); set(InputButton.UP) }
        game.aim.focus(pad,b)
        checkPose(0,game.aim)
        b.gear = Gear.SLIDE
        repeat(30) {
            b.step(1,true,false,false,false,false)
            checkPose(it)
        }
        b.step(1,true,true,false,false,false)
        assertTrue(b.slide > 0)
        checkPose(30)
        repeat(24) {
            b.step(1,true,false,it == 0,true,false)
            assertTrue(b.spinning)
            checkPose(31+it)
        }
    }

    @Test fun aShotKicksTheGauntletWithoutMovingTheLaunchPoint() {
        val game = Astralia().apply { begin(1) }
        val pad = InputState().apply { set(InputButton.B) }
        val y = game.palm
        for (kick in 3 downTo 0) {
            game.update(pad)
            assertEquals(kick,game.recoil)
            assertEquals(y,game.shots.first().y)
        }
    }
}
