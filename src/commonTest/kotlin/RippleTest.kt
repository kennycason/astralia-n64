package game.astra

import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class RippleTest {
    private val game = Astra()
    private val shot = Bolt()

    @Test fun strandsCrossTwiceWithoutProjectileSprites() {
        shot.fire(0,0,256,0,Relic.RIPPLE)
        shot.life -= 16
        for (capacity in listOf(512,220,128)) {
            val r = RenderContext(capacity)
            r.beginFrame(320,240)
            game.drawRipple(r,shot,160,120)
            assertEquals(0,r.droppedCommandCount)
            val sides = mutableListOf<Int>()
            val hues = mutableSetOf<Int>()
            for (i in 0 until r.commandCount) {
                val type = r.commandField(i,0)
                assertTrue(type == RenderCommandType.DRAW_LINE || type == RenderCommandType.DRAW_TRIANGLE)
                val color = r.commandField(i,5)
                if (type == RenderCommandType.DRAW_LINE && color == -1) {
                    val y = r.commandField(i,4)
                    val side = y.compareTo(120)
                    if (side != 0 && side != sides.lastOrNull()) sides.add(side)
                } else hues.add(color)
            }
            assertEquals(listOf(-1,1,-1),sides)
            assertTrue(hues.size >= 8)
        }
    }

    @Test fun chargedAndOrdinaryShotsRotateWithAimAndLeaveNoCenterOrb() {
        val r = RenderContext(512)
        for (charged in listOf(true,false)) for (u in listOf(-181,0,181)) {
            val v = if (u == 0) 256 else 181
            shot.fire(0,0,u,v,Relic.RIPPLE,charged)
            shot.life -= 12
            r.beginFrame(320,240)
            game.drawRipple(r,shot,160,120)
            assertTrue(r.commandCount > 0)
            assertTrue((0 until r.commandCount).any { r.commandField(it,4) > 150 })
            assertEquals(charged,(0 until r.commandCount).any { r.commandField(it,5) == GOLD })
            assertFalse((0 until r.commandCount).any { r.commandField(it,0) == RenderCommandType.DRAW_SPRITE })
        }
    }
}
