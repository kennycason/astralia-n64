package game.astralia

import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Draw the same generated links and optional shortcuts the ROM uses. */
fun main(args: Array<String>) {
    val world = Atlas()
    world.generate(args[1].toInt(16))
    world.unlock(Doors.ALL)
    val image = BufferedImage(1360, 1308, BufferedImage.TYPE_INT_RGB)
    val g = image.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    val ink = Color(0x110f24)
    val paper = Color(0xfcf5ff)
    val mist = Color(0xbab4d6)
    val gold = Color(0xffd25d)
    val mint = Color(0x6afde6)
    val hues = arrayOf(Color(0xff72b6),Color(0x4ce6d6),Color(0xff9461),Color(0xcc9fff),Color(0xc5ff64),Color(0x82eaff))
    val fills = arrayOf(Color(0x83365f),Color(0x166563),Color(0x853e32),Color(0x533a8a),Color(0x416537),Color(0x284e81))
    fun text(s: String, x: Int, y: Int, size: Int, color: Color, bold: Boolean = false) {
        g.color = color
        g.font = Font("SansSerif", if (bold) Font.BOLD else Font.PLAIN, size)
        g.drawString(s,x,y)
    }
    fun piece(x: Int, y: Int) {
        g.color = Color(0xff60bf)
        g.fillOval(x-7,y-5,8,8)
        g.fillOval(x-1,y-5,8,8)
        g.fillPolygon(intArrayOf(x-7,x+7,x),intArrayOf(y-1,y-1,y+6),3)
        g.color = paper
        g.fillRect(x-4,y-3,2,2)
    }
    fun gate(x: Int, y: Int) {
        g.color = ink
        g.fillRect(x-8,y-9,17,19)
        g.color = hues[3]
        g.fillPolygon(intArrayOf(x,x+8,x),intArrayOf(y-9,y,y+9),3)
        g.color = paper
        g.fillPolygon(intArrayOf(x,x-8,x),intArrayOf(y-9,y,y+9),3)
    }
    fun skull(x: Int, y: Int) {
        g.color = ink
        g.fillRect(x-9,y-8,18,16)
        g.color = Color.WHITE
        g.fillRect(x-5,y-7,10,14)
        g.fillRect(x-7,y-5,14,8)
        g.color = ink
        for (d in listOf(-1,1)) {
            g.fillRect(x+d*3-2,y-3,4,4)
            g.fillRect(x+d*2-1,y+4,2,3)
        }
    }
    g.color = ink
    g.fillRect(0,0,image.width,image.height)
    val count = world.cells.count { it.zone >= 0 }
    val seed = world.seed.toString(16).uppercase().padStart(6,'0')
    text("Astralia",36,59,32,paper,true)
    text("SEED  $seed      •      $count SCREENS",755,55,17,mist,true)
    for (c in world.cells) {
        if (c.zone < 0 || c.interior) continue
        val x = 45 + 22*c.col
        val y = 105 + 23*(Atlas.SURFACE-1-c.row)
        // Pale bridges are guardian seals, including the five-boss final border.
        if (c.links and Way.E != 0) {
            g.color = if (c.seals and Way.E != 0) paper else hues[c.zone]
            g.fillRect(x+7,y-2,9,5)
        }
        if (c.links and Way.N != 0) {
            g.color = if (c.seals and Way.N != 0) paper else hues[c.zone]
            if (c.wingGate > 0) g.color = mint
            g.fillRect(x-2,y-18,5,11)
        }
        if (c.cracks and Way.E != 0) {
            g.color = gold
            g.fillRect(x+11,y-4,3,9)
        }
        g.color = fills[c.zone]
        if (c.room < 0 && c.kind == Place.PASSAGE) {
            g.color = hues[c.zone]
            g.fillRoundRect(x-7,y-7,15,15,9,9)
        } else g.fillRoundRect(x-9,y-9,18,18,5,5)
        g.color = hues[c.zone]
        if (c.kind != Place.PASSAGE) g.drawRoundRect(x-9,y-9,18,18,5,5)
        if (c.id == world.deepGate) gate(x,y)
        if (c.heartPiece) piece(x,y)
        if (c.slideGate) {
            g.color = gold
            g.fillRect(x-6,y+if (c.heartPiece) 6 else -1,13,3)
        } else if (c.climb) {
            text(when (c.kind) {
                Place.ASCENT -> "2"
                Place.NEEDLE -> "W"
                else -> "↑"
            },x-6,y+5,13,mint,true)
        } else if (c.trail == Trail.RUNWAY || c.trail == Trail.BREACH) {
            if (c.switchX != 0) {
                g.color = gold
                g.fillRect(x-6,y+5,13,3)
            }
            text((c.wingGate+1).toString(),x-4,y+4,12,mint,true)
        } else if (c.door >= 0) {
            g.color = if (world.entrances[c.zone] == c.id) paper else gold
            g.fillRoundRect(x-6,y-7,12,14,5,5)
            g.color = ink
            g.fillRect(x-3,y-2,6,9)
        } else if (c.id == world.start) {
            g.color = paper
            g.fillOval(x-8,y-8,16,16)
        } else if (c.item != 0) {
            g.color = Color(0xff60bf)
            g.fillOval(x-10,y-10,20,20)
            val label = Gear.letter(c.item)
            text(label,x-6,y+5,14,ink,true)
        }
        else if (c.shrine) {
            g.color = Color(0x56ffdf)
            g.fillRect(x-8,y-3,16,6)
            g.fillRect(x-3,y-8,6,16)
        }
    }
    // Both rooms and their bridges must be in place before merging the pair.
    for (id in world.lairs) {
        val c = world.cells[id]
        val x = 45 + 22*c.col
        val y = 105 + 23*(Atlas.SURFACE-1-c.row)
        g.color = fills[c.zone]
        g.fillRoundRect(x-9,y-9,40,18,5,5)
        g.color = hues[c.zone]
        g.drawRoundRect(x-9,y-9,40,18,5,5)
        skull(x+11,y)
    }
    val col = 1050
    val rewards = arrayOf("Plume  /  Signal Shaft opens","Prism  /  Triple damage","Orbit  /  Three-way shot",
        "Defeat all five to enter","Bloom  /  Healing drops","Frost  /  Slower bullets")
    val order = intArrayOf(0,1,4,2,5,3)
    for ((index,i) in order.withIndex()) {
        val y = 104 + 78*index
        text(Atlas.names[i],col,y,17,hues[i],true)
        text(Atlas.guardians[i],col,y+21,14,paper,true)
        text(rewards[i],col,y+42,16,mist)
    }
    g.color = paper
    g.fillOval(col,570,16,16)
    text("Start",col+30,584,16,paper)
    skull(col+8,612)
    text("Boss hall",col+30,618,16,paper)
    g.color = paper
    g.fillRect(col,642,16,8)
    text("Guardian seal",col+30,652,16,paper)
    g.color = gold
    g.fillRect(col+6,674,4,12)
    text("Breakable wall",col+30,686,16,paper)
    g.color = Color(0x56ffdf)
    g.fillRect(col,711,16,6)
    g.fillRect(col+5,706,6,16)
    text("Heart shrine",col+30,720,16,paper)
    g.color = Color(0xff60bf)
    g.fillOval(col,740,16,16)
    text("Coil  /  Firefly  /  Ward  /  Echo",col+30,754,16,paper)
    text("Booster  /  Slide  /  Halo  /  Lance",col+30,776,16,paper)
    text("Jets  /  Breaker  /  Pinion  /  Kinetic",col+30,798,15,paper)
    text("R  Ripple     M  Seeker     U  High Jump",col+30,820,14,paper)
    piece(51,763)
    text("Heart piece",68,768,16,paper)
    text("W   Wall jump       ↑   Vertical burst       Gold bar   Slide",225,768,16,mist)
    gate(806,763)
    text("Hell Gate  /  5 crystals",824,768,16,paper)
    text("Beyond the gates",36,813,26,paper,true)
    text("White doors lead to courts. Gold doors lead to vaults.  +  Map signal     ★  Memory",328,811,16,mist)
    val keys = arrayOf("The Lantern","Tidemother","Ash Stag","All five","The Mycelium","Bell Warden")
    for ((index,z) in order.withIndex()) {
        val left = 36+(index%3)*436
        val top = 840+(index/3)*202
        g.color = Color(0x1c1834)
        g.fillRoundRect(left,top,416,184,18,18)
        text(Atlas.names[z],left+17,top+26,16,hues[z],true)
        text("Vault   /   ${keys[z]}",left+214,top+26,14,gold)
        text(Doors.courts[z],left+17,top+55,13,paper,true)
        text(Doors.vaults[z],left+230,top+55,13,paper,true)
        for (c in world.cells) {
            if (c.zone != z || !c.interior) continue
            val x = left+35+(c.col-z*6-1)*33 + if (c.vault) 208 else 0
            val rise = if (c.vault) 32 else 27
            val y = top+157-rise*(c.row-(if (c.vault) Atlas.VAULT else Atlas.COURT))-(if (c.vault) 22 else 0)
            g.color = hues[z]
            if (c.links and Way.E != 0) g.fillRect(x+8,y-1,16,3)
            if (c.links and Way.N != 0) {
                if (c.wingGate > 0) g.color = Color(0x6afde6)
                g.fillRect(x-1,y-rise+8,3,rise-16)
            }
            if (c.cracks and Way.E != 0) {
                g.color = gold
                g.fillRect(x+15,y-6,3,12)
            }
            g.color = fills[z]
            g.fillRoundRect(x-12,y-10,24,20,6,6)
            when {
                c.door >= 0 -> {
                    g.color = if (c.door == world.entrances[z]) paper else gold
                    g.fillRoundRect(x-6,y-7,12,14,5,5)
                    g.color = ink
                    g.fillRect(x-3,y-2,6,9)
                }
                c.item != 0 -> text(Gear.letter(c.item),x-5,y+6,16,Color(0xff60bf),true)
                c.chart -> text("+",x-8,y+6,19,Color(0x6afde6),true)
                c.shard || c.instrument -> text("★",x-7,y+6,17,gold)
            }
        }
    }
    text("Slide under a gold bar. Boost across an underlined number. Try 2 or 3 jumps on mint climbs, or burst straight up.",38,1276,18,mist)
    g.dispose()
    val output = File(args[0])
    output.parentFile.mkdirs()
    check(ImageIO.write(image,"png",output))
    drawShapes(world, File(args[2]))
    println("Seed $seed   $count rooms   ${world.cells.count { it.cracks and Way.E != 0 }} breakable walls   $output")
}
