package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawCenteredText
import com.kengine.render.textWidth
import kotlin.math.abs

internal const val INK = 0xff251211.toInt()
internal const val GOLD = 0xff54caff.toInt()
internal const val MINT = 0xffddff54.toInt()
internal const val PALE = 0xffecffe0.toInt()
internal const val PINK = 0xffa452ff.toInt()

internal fun MainGame.show(m: Landmark): Boolean = when (m.kind) {
    Mark.MOTH -> moths[m.index].alive
    Mark.ROOT, Mark.CROWN -> true
    else -> !has(m.kind)
}
internal fun MainGame.floatY(m: Landmark) = m.y + abs((tick and 63) - 32) / 6 - 2

internal fun MainGame.drawWorld(r: RenderContext) {
    r.drawWorld3D(Art.SKY, cameraX, cameraY, 300, 512, 0, 500)
    if (cameraY < 135) {
        for (i in (cameraX - 190) / 64..(cameraX + 190) / 64) {
            r.drawMesh3D(Art.PLATE, i * 64, 0, 0)
        }
    }
    Garden.visit(cameraX - 296, cameraY - 246, cameraX + 296, cameraY + 246) { a ->
        r.drawMesh3D(a.scenery, a.x + 160, a.y, -85)
        for (b in a.blocks) {
            if (b.shape == Art.SEAL && opened) continue
            if (b.left <= cameraX + 185 && b.right >= cameraX - 185 &&
                b.bottom <= cameraY + 145 && b.top >= cameraY - 145) {
                r.drawMesh3D(b.shape, b.left, b.bottom, 0)
            }
        }
        for (m in a.marks) {
            if (!show(m) || abs(m.x - cameraX) > 220 || abs(m.y - cameraY) > 180) continue
            when (m.kind) {
                Mark.MOTH -> {
                    val moth = moths[m.index]
                    r.drawMesh3D(if (tick and 8 == 0) Art.MOTH else Art.FLAP, moth.x, moth.y, 0)
                }
                Mark.ROOT, Mark.CROWN ->
                    r.drawMesh3D(if (m.kind == Mark.ROOT) Art.ROOT else Art.CROWN, m.x, m.y, -14)
                else -> {
                    val mesh = when (m.kind) {
                        Relic.PLUME -> Art.PLUME
                        Relic.PRISM -> Art.PRISM
                        else -> Art.ORBIT
                    }
                    r.drawMesh3D(mesh, m.x, floatY(m), 0, (tick * 7) and 1023)
                }
            }
        }
    }
    for (bolt in shots) if (bolt.life > 0) {
        val mesh = when (bolt.kind) {
            Relic.PRISM -> Art.RAY
            Relic.ORBIT -> Art.STAR
            else -> Art.PULSE
        }
        r.drawMesh3D(mesh, bolt.x, bolt.y, 8)
    }
    val x = body.x
    val y = body.y
    var floor = 0
    Garden.solids(x, y - 135, x, y, opened) { if (y >= it.top) floor = maxOf(floor, it.top) }
    if (y - floor <= 130) r.drawMesh3D(Art.SHADOW, x, floor + 1, 0, scale = 1000 - 5 * (y - floor))
    if (invulnerable and 4 == 0) r.drawMesh3D(pose, x, y + 19, 0, if (body.face > 0) 256 else 768,
        if (body.spinning) body.spin else 0)
}

internal fun MainGame.drawHud(r: RenderContext) {
    val light = when (selected) {
        Relic.ORBIT -> PINK
        Relic.PRISM -> MINT
        else -> GOLD
    }
    if (firing && ending == 0) {
        // Project the channelled light onto the play plane. Nothing appears until B is held.
        val x = 160 + body.x - cameraX
        val y = 120 + cameraY - palm
        for (i in 1..3) {
            val distance = i * 7
            val w = if (i == 2) 2 else 1
            r.fillRect(x + aim.x * distance / 256 - w, y - aim.y * distance / 256 - w, 2*w+1, 2*w+1, light)
        }
        val tx = x + aim.x * 42 / 256
        val ty = y - aim.y * 42 / 256
        r.fillRect(tx - 5, ty, 3, 1, PALE)
        r.fillRect(tx + 3, ty, 3, 1, PALE)
        r.fillRect(tx, ty - 5, 1, 3, PALE)
        r.fillRect(tx, ty + 3, 1, 3, PALE)
    }
    val top = if (diagnostics) 28 else 9
    r.fillRect(9, top, 108, 17, INK)
    r.drawTriangle(117, top, 128, top, 117, top + 17, INK)
    r.fillRect(9, top, 2, 17, light)
    for (i in 0..2) {
        val x = 20 + i * 11
        val color = if (health > i) PINK else 0xff754d42.toInt()
        r.drawTriangle(x, top + 3, x - 4, top + 8, x + 4, top + 8, color)
        r.drawTriangle(x, top + 13, x - 4, top + 8, x + 4, top + 8, color)
    }
    if (has(Relic.PLUME)) {
        r.drawTriangle(52, top + 13, 54, top + 5, 61, top + 3, GOLD)
        r.drawTriangle(53, top + 13, 56, top + 8, 61, top + 8, GOLD)
    }
    val item = when (selected) {
        Relic.PRISM -> "PRISM"
        Relic.ORBIT -> "ORBIT"
        else -> "PULSE"
    }
    r.drawText(item, 68, top + 5, light, 1)
    // A scrolling 7 by 3 window keeps the map independent of world size.
    val col = body.x / 320
    val row = body.y / 240
    val cols = minOf(7, Garden.columns)
    val rows = minOf(3, Garden.rows)
    val left = (col - 3).coerceIn(0, Garden.columns - cols)
    val low = (row - 1).coerceIn(0, Garden.rows - rows)
    val mapX = 306 - cols * 12
    r.fillRect(mapX - 4, 8, cols * 12 + 8, rows * 8 + 7, INK)
    for (j in 0 until rows) for (i in 0 until cols) {
        val seen = explored[(low + j) * Garden.columns + left + i]
        val x = mapX + i * 12
        val y = 12 + (rows - 1 - j) * 8
        r.fillRect(x, y, 11, 7, if (seen) 0xff967153.toInt() else 0xff463230.toInt())
        if (col == left + i && row == low + j) {
            r.fillRect(x + (body.x % 320) / 40, y + 4 - (body.y % 240) / 50, 3, 3, PALE)
        }
    }
    if (ending != 0) {
        r.fillRect(42, 56, 236, 59, INK)
        r.fillRect(42, 56, 236, 2, light)
        val title = if (ending == Mark.ROOT) "THE ROOT WAKES" else "THE CROWN WAKES"
        r.drawCenteredText(title, 160, 68, light, 2)
        r.drawText("START TO BEGIN AGAIN", 100, 95, PALE, 1)
        return
    }
    val prompt = when {
        notice > 0 -> message
        near == Mark.ROOT -> if (selected == Relic.PRISM) "UP   AWAKEN ROOT" else "ROOT   OFFER PRISM"
        near == Mark.CROWN -> if (selected == Relic.ORBIT) "UP   AWAKEN CROWN" else "CROWN   OFFER ORBIT"
        !opened && body.y < 62 && abs(body.x - Garden.seal.left) < 110 ->
            if (body.x < Garden.seal.left) "SEALED   CROSS ABOVE" else "FIRE PRISM AT THE VEIL"
        intro > 180 -> if (r.supportsWorld3D) "A JUMP    Z RUN    B FIRE" else "SPACE JUMP   SHIFT RUN   K FIRE"
        intro > 0 -> "SEEK THE GOLDEN PLUME"
        else -> Garden.area(body.x, body.y)?.name ?: return
    }
    val width = textWidth(prompt)
    r.fillRect(153 - width / 2, 214, width + 14, 15, INK)
    r.drawCenteredText(prompt, 160, 218, if (notice > 0) GOLD else PALE)
}
