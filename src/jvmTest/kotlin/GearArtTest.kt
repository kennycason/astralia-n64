package game.astra

import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GearArtTest {
    @Test fun dawnHasFourUnfurlingFramesAndEightWindFrames() = checkFrames("dawn",12)

    @Test fun everyPickupHasDistinctVisibleArtAndATransparentBackground() {
        checkFrames("gear",Gear.COUNT)
    }

    @Test fun everyInstrumentHasItsOwnArt() {
        checkFrames("instruments",Atlas.ZONES)
    }

    @Test fun liveAndBeatenGuardiansHaveDifferentMarkers() {
        checkFrames("skulls",2)
    }

    @Test fun projectilePairsAndBeamCoresAreDistinct() = checkFrames("petals",20)

    private fun checkFrames(id: String, count: Int) {
        val sheet = Astra().assets.spriteSheets.single { it.id == id }
        val image = ImageIO.read(File(sheet.source))
        val w = sheet.tileWidth
        val h = sheet.tileHeight
        assertEquals(sheet.columns*w,image.width)
        assertEquals(count*w*h,image.width*image.height)
        val tiles = mutableSetOf<List<Int>>()
        for (frame in 0 until count) {
            val x = frame%sheet.columns*w
            val y = frame/sheet.columns*h
            val pixels = image.getRGB(x,y,w,h,null,0,w)
            assertTrue(pixels.any { it ushr 24 == 255 })
            assertTrue(pixels.any { it ushr 24 == 0 })
            assertTrue(tiles.add(pixels.toList()),"Duplicate frame $frame")
        }
    }
}
