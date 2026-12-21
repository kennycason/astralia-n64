package game.astralia

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Designer reference at one pixel per game pixel, using the actual collision bounds. */
fun main(args: Array<String>) {
    val w = Garden.width
    val h = Garden.height
    val image = BufferedImage(w + 64, h + 144, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    val mint = Color(0x44ffe0)
    val pink = Color(0xff669a)
    val gold = Color(0xffce61)
    val white = Color(0xf3efff)
    val dim = Color(0x9e9bc1)
    val ink = Color(0x110e24)
    fun text(s: String, x: Int, y: Int, c: Color, size: Int = 14, center: Boolean = false) {
        g.color = c
        g.font = Font("SansSerif", Font.BOLD, size)
        g.drawString(s, if (center) x - g.fontMetrics.stringWidth(s) / 2 else x, y)
    }
    fun gem(x: Int, y: Int, c: Color) {
        g.color = c
        g.fillPolygon(intArrayOf(x-8,x,x+8,x), intArrayOf(y,y-12,y,y+12), 4)
        g.color = white
        g.fillPolygon(intArrayOf(x-8,x,x), intArrayOf(y,y-12,y), 3)
    }
    g.color = ink
    g.fillRect(0, 0, image.width, image.height)
    g.translate(32, 80)
    text("Astralia", 0, -31, white, 29)
    text("GARDEN  /  ${Garden.columns} × ${Garden.rows} AREAS     •     16 PX GRID", w - 357, -33, mint, 15)
    for (a in Garden.areas) {
        val x = a.x
        val y = h - a.y - 240
        g.color = Color(if (a.row % 2 == 0) 0x222040 else 0x31204a)
        g.fillRect(x, y, 320, 240)
        g.color = Color(255,255,255,12)
        for (i in 1..19) g.drawLine(x+i*16,y,x+i*16,y+240)
        for (i in 1..14) g.drawLine(x,y+i*16,x+320,y+i*16)
        g.color = Color(0x655581)
        g.drawRect(x, y, 320, 240)
        val inset = a.blocks.filter { it.tileY * 16 + it.height > 208 }.maxOfOrNull { it.right - x } ?: 0
        text("${a.col},${a.row}", x+inset+12, y+24, dim, 13)
        text(a.name, x+inset+47, y+24, white)
    }
    for (a in Garden.areas) {
        for (b in a.blocks) {
            val y = h-b.top
            g.color = Color(0x54598b)
            g.fillRect(b.left, y, b.width, b.height)
            g.color = mint
            g.fillRect(b.left, y, b.width, 3)
            if (b.shape == Art.SEAL) {
                for (i in 0..5) g.fillRect(b.left+5+i*10, y+4, 3, 58)
                g.color = ink
                g.fillRect(b.left,y+18,b.width,24)
                text("←  VEIL", b.left+32, y+35, mint, 13, true)
            }
        }
        for (m in a.marks) {
            val x = m.x
            val y = h-m.y
            when (m.kind) {
                Mark.ROOT, Mark.CROWN -> {
                    val root = m.kind == Mark.ROOT
                    val c = if (root) mint else pink
                    val lastClip = g.clip
                    g.clipRect(x-18,y-48,36,48)
                    g.color = c
                    g.fillRoundRect(x-17,y-47,34,56,33,33)
                    g.color = ink
                    g.fillRoundRect(x-13,y-43,26,54,26,26)
                    g.color = c
                    g.fillRect(x-17,y-3,34,3)
                    g.clip = lastClip
                    gem(x,y-25,c)
                    text(if (root) "ROOT" else "CROWN", x,y-56,c,14,true)
                }
                Mark.MOTH -> {
                    g.color = pink
                    g.fillPolygon(intArrayOf(x-20,x,x+20,x),intArrayOf(y-11,y-5,y-11,y+9),4)
                    g.color = ink
                    g.fillOval(x-7,y-7,14,14)
                    g.color = gold
                    g.fillOval(x-3,y-3,6,6)
                }
                else -> {
                    val c = when (m.kind) { Relic.PRISM -> mint; Relic.ORBIT -> pink; else -> gold }
                    val name = when (m.kind) { Relic.PRISM -> "PRISM"; Relic.ORBIT -> "ORBIT"; else -> "PLUME" }
                    gem(x,y,c)
                    text(name,x,y-19,c,14,true)
                }
            }
        }
    }
    g.color = ink
    g.fillRect(0,h,w,16)
    g.color = mint
    g.fillRect(0,h,w,3)
    g.color = white
    g.fillOval(Garden.START-5,h-12,10,10)
    text("START",Garden.START,h-18,white,13,true)
    text("PLUME   /   Second jump",0,h+40,gold,16)
    text("PRISM   /   Open the Veil from the east and return to Root",w/4,h+40,mint,16)
    text("ORBIT   /   Cross the canopy to Crown",w-330,h+40,pink,16)
    g.dispose()
    val target = File(args.single())
    target.parentFile.mkdirs()
    ImageIO.write(image, "png", target)
}
