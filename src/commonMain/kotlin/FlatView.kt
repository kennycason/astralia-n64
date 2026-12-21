package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

/** Playable 2D preview for hosts without the N64 GL mesh command. */
internal fun MainGame.drawFlat(r: RenderContext) {
    val offset = 160 - cameraX
    val floor = 120 + cameraY
    val navy = 0xff2a1812.toInt()
    val mint = 0xffdeff5a.toInt()
    val blue = 0xff6898ef.toInt()
    val coral = 0xff635aff.toInt()
    val gold = 0xff51c7ff.toInt()
    val pale = 0xffedfff2.toInt()
    r.verticalGradient(0xff35131b.toInt(), 0xffcb6343.toInt())
    val moon = 216 + offset / 6
    val cy = 72 + (floor - 198) / 5
    for (j in -18..18) {
        var w = 0
        while (w*w + j*j <= 324) w++
        r.fillRect(moon-w*2, cy+j*2, w*4, 2, if (j < 2) 0xff9aeaff.toInt() else 0xff739cff.toInt())
    }
    for (i in 0..13) {
        val px = i * 60 + offset / 3
        val py = 90 + (floor - 198) / 3 + i * 29 % 65
        r.drawTriangle(px - 80, floor, px, py, px + 80, floor, 0xff80462b.toInt())
        r.drawTriangle(px - 80, floor, px, py, px + 10, floor, 0xff583124.toInt())
    }
    for (i in 0..15) {
        val px = i * 68 + offset * 2 / 3
        val py = floor - 25 - i * 47 % 80
        r.fillRect(px, py, 40, floor - py, 0xff472326.toInt())
        r.fillRect(px + 3, py + 5, 18, 2, mint)
    }
    r.fillRect(0, floor, 320, 240, navy)
    r.fillRect(0, floor, 320, 3, mint)
    for (i in 0..15) r.fillRect((offset % 24) + i * 24, floor + 6, 20, 5, blue)
    Garden.visit(cameraX - 220, cameraY - 170, cameraX + 220, cameraY + 170) { area ->
        for (d in area.blocks) {
            if (opened && d.shape == Art.SEAL) continue
            val x = d.left + offset
            val y = floor - d.top
            r.fillRect(x, y, d.width, d.height, navy)
            r.fillRect(x, y, d.width, 3, mint)
            r.fillRect(x + 2, y + 6, d.width - 4, 4, blue)
            if (d.shape == Art.SEAL) for (i in 0..5) r.fillRect(x+4+i*10,y+7,4,57,mint)
            else r.fillRect(x + 6, y + 7, 9, 3, gold)
        }
        for (m in area.marks) {
            if (!show(m)) continue
            val x = m.x + offset
            val y = floor - m.y
            when (m.kind) {
                Mark.MOTH -> {
                    val moth = moths[m.index]
                    val a = moth.x + offset
                    val b = floor - moth.y
                    val h = if (tick and 8 == 0) 12 else -4
                    r.drawTriangle(a,b+6,a-19,b-h,a+19,b-h,coral)
                    r.fillRect(a-7,b-6,14,12,navy)
                    r.fillRect(a-4,b-3,8,6,gold)
                    r.fillRect(a-1,b-3,2,6,navy)
                }
                Mark.ROOT, Mark.CROWN -> {
                    val light = if (m.kind == Mark.ROOT) mint else PINK
                    r.fillRect(x-18,y-44,36,44,light)
                    r.drawTriangle(x-18,y-44,x,y-60,x+18,y-44,light)
                    r.fillRect(x-14,y-40,28,40,navy)
                    r.drawTriangle(x-7,y-32,x+7,y-32,x,y-21,light)
                }
                else -> {
                    val light = if (m.kind == Relic.PLUME) gold else if (m.kind == Relic.ORBIT) PINK else mint
                    val cy = floor - floatY(m)
                    r.drawTriangle(x,cy-13,x-8,cy,x+8,cy,pale)
                    r.drawTriangle(x,cy+13,x-8,cy,x+8,cy,light)
                }
            }
        }
    }
    for (bolt in shots) if (bolt.life > 0) {
        val color = if (bolt.kind == Relic.ORBIT) PINK else if (bolt.kind == Relic.PRISM) mint else gold
        r.fillRect(offset+bolt.x-3, floor-bolt.y-3, 6, 6, color)
    }
    if (invulnerable and 4 != 0) return
    val b = body
    val x = offset + b.x
    val y = floor - b.y
    if (b.spinning) {
        r.drawTriangle(x - 14, y - 19, x, y - 33, x + 14, y - 19, mint)
        r.drawTriangle(x - 14, y - 19, x, y - 5, x + 14, y - 19, blue)
        r.fillRect(x + abs(b.spin - 512) / 32 - 10, y - 21, 6, 5, coral)
    } else {
        val top = y - if (ending != 0) 24 else b.height
        val stride = if (b.vx == 0) 3 else abs(b.x % 20 - 10) - 5
        for (i in -1..1 step 2) {
            r.drawTriangle(x - 4, top + 16, x + 5, top + 16, x + i * stride * 2, y, blue)
            r.fillRect(x + i * stride * 2 - 4, y - 5, 9, 5, blue)
        }
        r.fillRect(x - 6, top + 10, 12, 10, blue)
        r.fillRect(x-7, top, 14, 11, navy)
        r.fillRect(x-3, top-5, 6, 6, navy)
        r.fillRect(x+b.face*3-4, top+3, 8, 7, blue)
        r.fillRect(x+b.face*5-1, top+4, 2, 2, pale)
        r.fillRect(x-6,top+16,12,6,coral)
        r.drawTriangle(x, top+16, x-b.face*16, top+12, x-b.face*7, top+20, coral)
    }
}
