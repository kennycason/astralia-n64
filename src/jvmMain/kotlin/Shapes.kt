package game.astralia

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Candidate passages drawn at half scale directly from the in-game colliders. */
internal fun drawShapes(world: Atlas, file: File) {
    val image = BufferedImage(1144, 1402, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON)
    val void = Color(0x0c0b20)
    val mint = Color(0x64f8d8)
    val bright = Color(0xe5d7ff)
    val rock = Color(0x82629d)
    val bg = arrayOf(0x532741,0x104349,0x572925,0x352450,0x264129,0x183452)
    fun label(text: String, x: Int, y: Int, size: Int, color: Color) {
        g.font = Font("SansSerif",Font.BOLD,size)
        g.color = color
        g.drawString(text,x,y)
    }
    g.color = void
    g.fillRect(0,0,image.width,image.height)
    label("Astralia   /   Passage study",42,53,29,bright)
    label("SEED  ${world.seed.toString(16).uppercase().padStart(6,'0')}",970,51,16,mint)
    val names = arrayOf("Bell Court","Hourglass shaft","Twin plinths","Ghost City","Hive galleries","Dynamo lift",
        "Long ridge","Saddle","Banked turn","Overlook")
    val rim = Color(0xff9e87)
    g.stroke = BasicStroke(2f)
    val used = mutableSetOf<Int>()
    for (i in names.indices) {
        val c = world.cells.filter { cell ->
            cell.zone >= 0 && cell.lair < 0 && cell.col in 1 until Atlas.COLS-1 &&
            cell.row in 1 until Atlas.ROWS-1 && when(i) {
                0 -> cell.room == 0 && cell.kind == Place.CITY && cell.exits and Way.N != 0
                1 -> cell.exits and Way.N != 0 && cell.kind == Place.PASSAGE &&
                    (0 until cell.count).count { cell.blocks[it].shape == WorldArt.CRAG } == 2
                2 -> (0 until cell.count).count {
                    cell.blocks[it].shape == WorldArt.ROCK && cell.blocks[it].bottom == cell.y+16
                } == 2
                3 -> cell.kind == Place.CITY && cell.zone == 3 && !cell.interior
                4 -> cell.kind == Place.HIVE && !cell.interior
                5 -> cell.kind == Place.WORKS && cell.room >= 0 && cell.lift >= 0
                6 -> cell.contour == Contour.RIDGE_WEST
                7 -> cell.contour == Contour.SADDLE && cell.basin == 0
                8 -> cell.contour == Contour.WEST_BANK || cell.contour == Contour.EAST_BANK
                else -> cell.basin == 1 && cell.contour == Contour.PEAK
            }
        }.maxByOrNull { cell ->
            (if (cell.zone in used) 0 else 10) + (if (cell.zone == i) 2 else 0) +
                (if (cell.exits.countOneBits() > 1) 1 else 0) +
                (if (cell.exits and Way.N != 0 && cell.exits and Way.S != 0) 2 else 0)
        }
        val caption = if (c != null) names[i] else "Passage"
        val focus = c ?: world.cells.first { it.zone == i%Atlas.ZONES && it.lair < 0 }
        used.add(focus.zone)
        val x = 42+i%2*544
        val y = 112+i/2*248
        label(caption,x,y-12,18,bright)
        label("${Atlas.names[focus.zone]}   /   ${focus.col}, ${focus.row}",x+287,y-12,14,mint)
        g.clipRect(x,y,512,208)
        val left = focus.x-if (focus.contour == Contour.RIDGE_WEST) 192 else 352
        val top = focus.y+328
        world.visit(left,top-416,left+1024,top) { a ->
            val x0 = x+(a.x-left)/2
            val y0 = y+(top-a.y-240)/2
            g.color = Color(bg[a.zone])
            g.fillRect(x0,y0,160,120)
            for (j in 0 until a.count) {
                val b = a.blocks[j]
                val u = x+(b.left-left)/2
                val v = y+(top-b.top)/2
                g.color = if (b.oneWay) Color(0x324770) else rock
                g.fillRect(u,v,b.width/2,b.height/2)
                g.color = when {
                    j == a.lift -> Color(0xff8f55)
                    b.oneWay -> mint
                    b.shape == WorldArt.TUNNEL -> Color(0xffc151)
                    else -> bright
                }
                if (b.width > b.height) g.fillRect(u,v,b.width/2,2)
            }
            if (a.ramp) {
                val line = a.contour
                val base = y0+112
                for (j in 0 until line.segments) {
                    val l = x0+(line.x(j)+a.rampOffset)/2
                    val r = x0+(line.x(j+1)+a.rampOffset)/2
                    val p = base-line.height(j)/2
                    val q = base-line.height(j+1)/2
                    g.color = rock
                    g.fillPolygon(intArrayOf(l,r,r,l),intArrayOf(p,q,base+2,base+2),4)
                    g.color = rim
                    g.drawLine(l,p,r,q)
                }
            }
        }
        g.clip = null
    }
    label("Run along coral slopes, drop through mint ledges, ride orange lifts and dash under gold arches.",42,1366,17,bright)
    g.dispose()
    check(ImageIO.write(image,"png",file))
}
