package game.astra

import com.kengine.render.RenderAssetId
import com.kengine.render.RenderContext
import com.kengine.render.drawCenteredText
import com.kengine.render.drawDecimalRight
import com.kengine.render.drawStar
import com.kengine.render.textWidth

internal enum class PausePage(val label: String) {
    SURFACE("SURFACE"), INTERIOR("INTERIOR"), INVENTORY("INVENTORY"), SETTINGS("SETTINGS");

    fun next(backwards: Boolean): PausePage {
        val step = if (backwards) entries.size-1 else 1
        return entries[(ordinal+step)%entries.size]
    }
}

internal const val PANEL = 0xff40221d.toInt()
internal const val RULE = 0xff694039.toInt()

internal fun RenderContext.key(label: String, x: Int, y: Int, color: Int) {
    val w = textWidth(label)+6
    fillRect(x,y-2,w,11,color)
    drawText(label,x+3,y,INK,1)
}

private fun Astra.settings(r: RenderContext) {
    r.drawText(if (hard) "HARD RUN" else "CHILL RUN",36,39,if (hard) PINK else MINT,1)
    r.drawText("TIME",131,39,VIOLET,1)
    r.runClock(runTicks,132,52)
    r.drawText("DEATHS",236,39,VIOLET,1)
    r.drawDecimalRight(minOf(999,deaths),260,52,PALE)
    r.drawText("GEAR",36,52,VIOLET,1)
    r.drawDecimalRight(gear.countOneBits(),78,52,PALE)
    r.drawText("/",78,52,VIOLET,1)
    r.drawDecimalRight(if (world.ascended) Gear.COUNT+1 else Gear.COUNT,96,52,VIOLET)
    for (row in 0..1) {
        val y = 68+row*50
        val selected = row == settingsRow
        r.fillRect(34,y,252,46,if (selected) PANEL else INK)
        if (selected) r.fillRect(34,y,2,46,if (row == 0) MINT else PINK)
        r.drawText(if (row == 0) "WARP TO START" else if (save.enabled) "SAVE AND QUIT" else "RETURN TO TITLE",48,y+7,PALE,1)
        if (selected && confirming) {
            r.drawText(if (row == 0) "WARP NOW?" else if (save.enabled) "SAVE AND QUIT?" else "END THIS RUN?",48,y+27,VIOLET,1)
            if (leaveFocus) r.key("YES",187,y+27,PINK) else r.drawText("YES",190,y+27,VIOLET,1)
            if (leaveFocus) r.drawText("NO",242,y+27,VIOLET,1) else r.key("NO",239,y+27,MINT)
        } else {
            r.drawText(when {
                row == 0 -> "KEEP GEAR AND PROGRESS"
                !save.enabled -> "DISCARD THIS RUN"
                save.failed -> "SAVE FAILED   SELECT TO RETRY"
                hard -> "ONE LIFE   RESUME ONCE AT CHECKPOINT"
                else -> "CONTINUE FROM LAST CHECKPOINT"
            },48,y+27,if (save.failed && row == 1) PINK else VIOLET,1)
        }
    }
    if (settingsRow == 2) {
        r.fillRect(34,168,252,35,PANEL)
        r.fillRect(34,168,2,35,MINT)
    }
    timerOption(r,48,180,settingsRow == 2)
    r.center(when {
        keyboardHints -> "SPACE SELECT   K BACK"
        streamed -> "A SELECT  B BACK   L TRACK  HOLD L 3S ON/OFF"
        else -> "A SELECT   B BACK"
    },218,PALE)
}

internal fun Astra.drawPause(r: RenderContext, page: PausePage) {
    r.clear(INK)
    r.key(if (keyboardHints) "Q" else if (streamed) "Z" else "L",17,14,VIOLET)
    r.key(if (keyboardHints) "E" else "R",291,14,VIOLET)
    r.drawTriangle(33,17,37,13,37,21,VIOLET)
    r.drawTriangle(287,17,283,13,283,21,VIOLET)
    r.fillRect(18,26,284,1,RULE)
    for (i in PausePage.entries.indices) {
        val tab = PausePage.entries[i]
        val x = 69+i*62
        if (tab == page) r.fillRect(x-28,25,56,2,MINT)
        val label = if (tab == PausePage.INTERIOR && here.cosmic) "EMPYREAN" else tab.label
        r.drawCenteredText(label,x,14,if (tab == page) MINT else VIOLET)
    }
    r.fillRect(18,211,284,1,RULE)
    if (page == PausePage.INVENTORY) {
        if (showMoves) drawMoves(r) else drawInventory(r)
    } else if (page == PausePage.SETTINGS) {
        settings(r)
    } else {
        chart(r,page == PausePage.INTERIOR)
        r.drawText("TIME",19,218,MINT,1)
        r.runClock(runTicks,50,218)
        r.drawText(if (keyboardHints) "ENTER OR SPACE TO RESUME" else "START OR A TO RESUME",
            if (keyboardHints) 156 else 180,218,PALE,1)
    }
}

private fun RenderContext.position(x: Int, y: Int) {
    fillRect(x-2,y-2,9,8,PALE)
    fillRect(x-1,y-1,7,6,INK)
    fillRect(x+1,y+1,3,2,PALE)
}

private fun RenderContext.door(x: Int, y: Int, open: Boolean) {
    fillRect(x,y-1,5,6,if (open) PALE else PINK)
    fillRect(x+1,y+1,3,4,INK)
}

private fun RenderContext.cross(x: Int, y: Int) {
    fillRect(x,y+1,5,2,MINT)
    fillRect(x+2,y,1,5,MINT)
}

private val skulls = RenderAssetId.sprite("skulls")

// The west half owns the fight state even when only the east half is mapped.
private fun RenderContext.mapSkull(x: Int, y: Int, alive: Boolean) {
    drawSprite(skulls,x-4,y-3,9,7,frame=if (alive) 0 else 1)
}

private fun RenderContext.itemDot(x: Int, y: Int) {
    // Lotus Dusk is pink too. Give every dot a contrasting background.
    fillRect(x,y,5,4,INK)
    fillRect(x+1,y+1,3,2,PINK)
}

private fun RenderContext.legend(local: Boolean) {
    position(18,201)
    drawText("YOU",28,200,PALE,1)
    if (local) {
        cross(58,201)
        drawText("SIGNAL",68,200,PALE,1)
    } else {
        mapSkull(55,203,true)
        drawText("BOSS",62,200,PALE,1)
        mapSkull(95,203,false)
        drawText("BEATEN",102,200,MINT,1)
        cross(231,201)
        drawText("LIFE",239,200,PALE,1)
    }
    val open = if (local) 127 else 144
    val locked = if (local) 187 else 181
    door(open,201,true)
    drawText("DOOR",open+8,200,PALE,1)
    door(locked,201,false)
    drawText("LOCKED",locked+8,200,PALE,1)
    val gear = if (local) 264 else 274
    fillRect(gear,201,5,4,PINK)
    drawText("ITEM",gear+8,200,PALE,1)
}

// Keep the player centered. The court, vault and neighboring districts'
// interiors share rows of atlas storage but have no walking links.
internal fun Astra.minimap(r: RenderContext, top: Int) {
    val left = 245
    r.fillRect(left-3,top,69,39,INK)
    r.fillRect(left-3,top,69,1,dim[here.zone])
    r.fillRect(left-3,top+38,69,1,dim[here.zone])
    val x0 = maxOf(0,here.col-3)
    val y1 = minOf(if (here.tower) Tower.Y+Tower.HEIGHT-1 else Atlas.ROWS-1,here.row+2)
    for (row in maxOf(if (here.tower) Tower.Y else 0,here.row-2)..y1) {
        for (col in x0..minOf(here.stride-1,here.col+3)) {
            val c = world.at(col,row)
            if (here.cosmic != c.cosmic || !mapped(c) || here.interior && (c.zone != here.zone || c.vault != here.vault)) continue
            val x = left+1+(col-here.col+3)*9
            val y = top+3+(here.row-row+2)*7
            val color = if (c.seen) Atlas.colors[c.zone] else dim[c.zone]
            r.fillRect(x,y,7,5,color)
            if (col > x0 && c.exits and Way.W != 0 && mapped(world.cells[c.id-1]))
                r.fillRect(x-2,y+1,2,3,color)
            if (row < y1 && c.exits and Way.N != 0 && mapped(world.cells[c.id+c.stride]))
                r.fillRect(x+2,y-2,3,2,color)
            if (c === here) continue
            if (c.door >= 0 || world.skyThreshold(c) || c.id == world.tower.home) {
                r.door(x+1,y,if (c.id == world.tower.home) homeward else Doors.open(c.lock,keys))
                continue
            }
            val mark = when {
                c.prize -> PINK
                c.chart || c.shard || c.shrine || c.instrument && !hasSkyMemory(c.zone) -> MINT
                else -> continue
            }
            r.fillRect(x+1,y,5,5,INK)
            r.fillRect(x+2,y+1,3,3,mark)
        }
    }
    if (!here.interior) for (i in 0 until (if (here.cosmic) 1 else Atlas.ZONES)) {
        val id = if (here.cosmic) world.tower.hall else world.lairs[i]
        val c = world.cells[id]
        val dx = c.col-here.col
        val dy = here.row-c.row
        if (dx !in -4..3 || dy !in -2..2 || !mapped(c) && !mapped(world.cells[id+1])) continue
        // Keep the skull inside the frame if only one half is on screen.
        val center = when (here.id) {
            id -> left+40
            id+1 -> left+22
            else -> left+35+dx*9
        }
        r.mapSkull(center.coerceIn(left+4,left+58),top+19+dy*7,c.boss)
    }
    // Give the first uncharted room a compass. Only show ordinary,
    // open passages. A hidden tunnel never gets a pointer.
    val cx = left+31
    val cy = top+19
    for (d in -1..1 step 2) {
        val horizontal = if (d < 0) Way.W else Way.E
        if (here.seals and here.exits.inv() and horizontal != 0) r.fillRect(cx+5*d,cy-1,2,3,PINK)
        else if (here.cracks and horizontal != 0) r.fillRect(cx+5*d,cy-1,1,3,GOLD)
        else if (here.exits and horizontal != 0) {
            val next = world.cells[here.id+d]
            if (!next.secret && !mapped(next)) r.fillRect(cx+6*d-1,cy-1,3,2,MINT)
        }
        val vertical = if (d < 0) Way.N else Way.S
        if (here.seals and here.exits.inv() and vertical != 0) r.fillRect(cx-1,cy+4*d,3,2,PINK)
        else if (here.exits and vertical != 0) {
            val next = world.cells[here.id-d*here.stride]
            if (!next.secret && !mapped(next)) r.fillRect(cx-1,cy+5*d,3,2,MINT)
        }
    }
    r.position(cx-2,cy-1)
}

private val Chunk.shaftOnly get() = exits and (Way.W or Way.E) == 0
private fun Astra.upLink(c: Chunk) = c.exits and Way.N != 0 && mapped(world.cells[c.id+c.stride])

// One rectangle can paint a straight shaft or a row of adjacent rooms
// with the same upper edge. Count the extra splits caused by exploration
// separately. On a very fragmented chart, simplify distant districts
// before sacrificing a single link, seal, marker or label to the host command limit.
private fun Astra.surfaceTerrain(r: RenderContext) {
    mapSplits.fill(0)
    // Legend, player, headings, Echo and the timer take up to 41 commands.
    // Leave space for the crystal row, gate and one court beacon as well.
    val available = r.budget.remaining
    var cost = 66
    for (c in world.cells) {
        if (c.row >= Atlas.SURFACE) break
        if (!mapped(c)) {
            if (c.prize && charts and (1 shl c.zone) != 0) cost += 2
            continue
        }
        val previous = when {
            c.shaftOnly && c.exits and Way.S != 0 -> world.cells[c.id-Atlas.COLS]
            c.exits and Way.W != 0 -> world.cells[c.id-1]
            else -> null
        }
        if (previous == null || previous.zone != c.zone || !mapped(previous) ||
            (if (c.shaftOnly) !previous.shaftOnly else upLink(c) != upLink(previous))) cost++
        else if (previous.seen != c.seen) {
            cost++
            mapSplits[c.zone]++
        }
        if (c.door >= 0 || c.prize) cost += 2
        if (c.shrine) cost += 3
        if (c.seen && c.cracks and Way.E != 0) cost++
        cost += (c.seals and c.exits.inv()).countOneBits()
    }
    for (id in world.lairs) {
        val hall = world.cells[id]
        if (hasSkyMemory(hall.zone) || mapped(hall) || mapped(world.cells[id+1])) cost += 2
    }
    var detail = -1
    val focus = if (here.cosmic) 3 else here.zone
    while (cost > available) {
        var z = focus
        for (i in mapSplits.indices) if (i != focus && mapSplits[i] > 0 &&
            (z == focus || mapSplits[i] > mapSplits[z])) z = i
        if (mapSplits[z] == 0) break
        cost -= mapSplits[z]
        mapSplits[z] = 0
        detail = detail and (1 shl z).inv()
    }
    var through = -1
    for (c in world.cells) {
        if (c.row >= Atlas.SURFACE) break
        if (c.id <= through || !mapped(c)) continue
        val shade = detail and (1 shl c.zone) != 0
        val color = if (shade && c.seen) Atlas.colors[c.zone] else dim[c.zone]
        val x = 25+c.col*6
        val y = 46+(Atlas.SURFACE-1-c.row)*5
        var end = c
        if (c.shaftOnly) {
            if (c.exits and Way.S != 0) {
                val below = world.cells[c.id-Atlas.COLS]
                if (below.shaftOnly && below.zone == c.zone && mapped(below) &&
                    (!shade || below.seen == c.seen)) continue
            }
            var rise = 0
            while (upLink(end)) {
                val next = world.cells[end.id+Atlas.COLS]
                if (!next.shaftOnly || next.zone != c.zone || shade && next.seen != c.seen) {
                    rise++
                    break
                }
                rise += 5
                end = next
            }
            r.fillRect(x,y-rise,5,4+rise,color)
        } else {
            val west = if (c.exits and Way.W != 0 && mapped(world.cells[c.id-1])) 1 else 0
            val north = upLink(c)
            while (end.exits and Way.E != 0) {
                val next = world.cells[end.id+1]
                if (next.zone != c.zone || shade && next.seen != c.seen ||
                    !mapped(next) || upLink(next) != north) break
                end = next
            }
            through = end.id
            val rise = if (north) 1 else 0
            r.fillRect(x-west,y-rise,5+west+6*(end.id-c.id),4+rise,color)
        }
    }
}

private fun Astra.chart(r: RenderContext, local: Boolean) {
    val z = here.zone
    val known = charts and (1 shl z) != 0
    r.drawText("SEED",229,33,VIOLET,1)
    r.hexSeed(seed,260,33,PALE)
    if (local && here.cosmic) return skyChart(r)
    // No silhouette, links or loot for unseen rooms before finding a map.
    var rooms = 0
    if (!local) surfaceTerrain(r)
    for (c in world.cells) {
        if (c.cosmic || c.interior != local || local && c.zone != z) continue
        if (!mapped(c)) {
            // A chart exposes the prize, but leaves its secret route to find.
            if (!local && c.prize && charts and (1 shl c.zone) != 0)
                r.itemDot(25+c.col*6,46+(Atlas.SURFACE-1-c.row)*5)
            continue
        }
        rooms++
        val x = if (local) 78 + (c.col-z*6-1)*36 else 25+c.col*6
        val y = when {
            !local -> 46+(Atlas.SURFACE-1-c.row)*5
            c.vault -> 75-(c.row-Atlas.VAULT)*23
            else -> 178-(c.row-Atlas.COURT)*20
        }
        val width = if (local) 22 else 5
        val height = if (local) 14 else 4
        if (local) {
            val west = if (c.exits and Way.W != 0 && mapped(world.cells[c.id-1])) 14 else 0
            val north = if (!upLink(c)) 0 else if (c.vault) 9 else 6
            val color = if (c.seen) Atlas.colors[c.zone] else dim[c.zone]
            if (west > 0) r.fillRect(x-west,y+5,west,4,color)
            if (north > 0) r.fillRect(x+9,y-north,4,north,color)
            r.fillRect(x,y,width,height,color)
            if (c.wingGate > 0 && known) {
                for (i in 0..c.wingGate) r.fillRect(x+6+i*4,y-4,2,3,if (c.switchX != 0) GOLD else MINT)
            }
        }
        val u = x+(width-5)/2
        val v = y+(height-4)/2
        when {
            c.door >= 0 -> r.door(u,v,Doors.open(c.lock,keys))
            c.chart || c.shard || c.instrument && !hasSkyMemory(z) -> {
                r.fillRect(u-1,v-2,7,8,INK)
                r.cross(u,v)
            }
            c.prize && !local -> r.itemDot(u,v)
            c.prize -> {
                r.fillRect(u-2,v-2,9,8,INK)
                r.fillRect(u,v,5,4,PINK)
            }
            c.shrine -> {
                r.fillRect(u,v,5,4,INK)
                r.cross(u,v)
            }
        }
        if (c.seen && c.cracks and Way.E != 0) r.fillRect(x+width,y+height/2,2,2,GOLD)
        if (local && c === here) r.position(u,v)
        if (!local && c.seals != 0) {
            val closed = c.seals and c.exits.inv()
            if (closed and Way.E != 0) r.fillRect(x+5,y,1,4,PINK)
            if (closed and Way.W != 0 && !mapped(world.cells[c.id-1])) r.fillRect(x-1,y,1,4,PINK)
            if (closed and Way.N != 0) r.fillRect(x,y-1,5,1,PINK)
            if (closed and Way.S != 0 && !mapped(world.cells[c.id-Atlas.COLS])) r.fillRect(x,y+4,5,1,PINK)
        }
    }
    if (!local) {
        for (id in world.lairs) {
            val c = world.cells[id]
            if (!hasSkyMemory(c.zone) && !mapped(c) && !mapped(world.cells[id+1])) continue
            val x = 30+c.col*6
            val y = 48+(Atlas.SURFACE-1-c.row)*5
            if (here.lair == id) {
                // Frame the skull and underline the occupied half of the hall.
                r.fillRect(x-5,y-4,11,9,PALE)
                r.fillRect(x-4,y-3,9,7,INK)
                r.fillRect(if (here === c) x-4 else x+1,y+5,4,1,PALE)
            }
            r.mapSkull(x,y,c.boss)
            if (c.boss && hasSkyMemory(c.zone)) r.drawTriangle(x-3,y-8,x+3,y-8,x,y-4,GOLD)
        }
        surfaceQuest(r)
        if (!here.cosmic && !here.interior && here.lair < 0) r.position(25+here.col*6,46+(Atlas.SURFACE-1-here.row)*5)
    }
    val name = if (here.id == world.deepGate) "HELL GATE" else here.placeName()
    r.drawText(name,19,33,Atlas.colors[z],1)
    val context = when {
        here.cosmic -> "YOU ARE ABOVE"
        local != here.interior -> if (local) "YOU ARE OUTSIDE" else "YOU ARE INSIDE"
        name != Atlas.names[z] -> Atlas.names[z]
        else -> ""
    }
    if (context.isNotEmpty()) r.drawText(context,126,33,VIOLET,1)
    when {
        rooms == 0 -> {
            r.center("NO INTERIOR VISITED",99,PALE)
            r.center("ENTER A GATEHOUSE TO START THIS MAP.",116,VIOLET)
        }
        local -> {
            r.drawText("SKY",19,160,VIOLET,1)
            r.drawText("MEMORIES",19,170,VIOLET,1)
            r.drawDecimalRight(skySeen.countOneBits(),25,183,MINT)
            r.drawText("/6",25,183,PALE,1)
            if (here.vault || memories and (1 shl z) != 0)
                r.center(Doors.vaults[z],93,VIOLET)
            else if (known && !Doors.open(Doors.inner[z],keys))
                r.center("VAULT",93,VIOLET)
            val status = when {
                memories and (1 shl z) != 0 -> "MEMORY RECOVERED"
                !hasSkyMemory(z) -> wakeHint(z)
                !known -> "FIND THE MAP SIGNAL"
                Doors.open(Doors.inner[z],keys) -> "VAULT OPEN"
                else -> Doors.requirement(Doors.inner[z],keys)
            }
            r.center(status,105,MINT)
        }
        rooms == 1 && here.id == world.start -> {
            r.center("EXPLORE TO REVEAL ROOMS.",92,PALE)
            r.center("FIND A MAP SIGNAL IN EACH DISTRICT.",109,VIOLET)
        }
    }
    if (!local && seekingEcho && keys != Doors.ALL) {
        val shaft = world.cells[world.junction]
        val x = 27+shaft.col*6
        val y = 46+(Atlas.SURFACE-1-shaft.row)*5
        r.drawTriangle(x-4,y-4,x,y-10,x+4,y-4,MINT)
        if (!world.cells[world.lairs[z]].boss)
            r.drawText("ECHO ABOVE THE JUNCTION",158,187,MINT,1)
    }
    if (rooms > 0) r.legend(local)
}

// Sky memories disclose a single skull, not the rooms leading to it.
// Once you have seen a sleeping shutter, a gold arrow marks its court.
private fun Astra.surfaceQuest(r: RenderContext) {
    val z = here.zone
    val wins = keys
    val gate = world.cells[world.deepGate]
    if (mapped(gate) || wins != 0) {
        val x = 27+gate.col*6
        val y = 48+(Atlas.SURFACE-1-gate.row)*5
        r.fillRect(x-4,y-4,9,9,INK)
        r.crystal(x,y,3,wins == Doors.ALL,4)
    }
    r.drawText("CRYSTALS",19,187,VIOLET,1)
    if (world.ascended) {
        r.drawDecimalRight(6,79,187,PALE)
        r.drawText("/6",79,187,PALE,1)
        for (i in 0..5) r.crystal(100+i*11,190,if (i == 5) 3 else crystalZone(i),true,4)
        val iris = world.cells[world.lairs[3]]
        val x = 30+iris.col*6
        val y = 48+(Atlas.SURFACE-1-iris.row)*5
        r.drawTriangle(x-3,y-5,x+3,y-5,x,y-10,GOLD)
        r.drawText("EMPYREAN ABOVE IRIS",167,187,MINT,1)
        return
    }
    r.drawDecimalRight(wins.countOneBits(),79,187,PALE)
    r.drawText("/5",79,187,PALE,1)
    for (i in 0..4) {
        val district = crystalZone(i)
        val filled = wins and Doors.inner[district] != 0
        if (filled) r.crystal(100+i*11,190,district,true,4)
        else r.fillRect(98+i*11,189,5,3,RULE)
    }
    val lair = world.cells[world.lairs[z]]
    val middle = 158
    when {
        wins == Doors.ALL && z != 3 -> r.drawText("HELL GATE   VIOLET DEEP",middle,187,MINT,1)
        !lair.boss -> if (!seekingEcho) r.drawText("CRYSTAL CLAIMED",middle,187,MINT,1)
        hasSkyMemory(z) -> {
            r.drawText("AWAKE",middle,187,GOLD,1)
            r.drawText(Atlas.guardians[z],middle+38,187,PALE,1)
        }
        else -> {
            val court = world.cells[world.entrances[z]]
            if (mapped(court) || world.sawApproach(z)) {
                val x = 27+court.col*6
                val y = 48+(Atlas.SURFACE-1-court.row)*5
                r.drawTriangle(x-4,y-9,x+4,y-9,x,y-4,GOLD)
                if (!mapped(court)) r.door(x-2,y-2,true)
            }
            r.drawText("FIND",middle,187,GOLD,1)
            r.drawText(Doors.courts[z],middle+32,187,PALE,1)
        }
    }
}

// One dot per discovered room with a separate strip for the Sun Shrine.
// Only draw links between known rooms so blind branches stay mysterious.
private fun Astra.skyChart(r: RenderContext) {
    val charted = charts and Tower.MAP != 0
    r.drawText(here.placeName(),19,33,PALE,1)
    val line = here.thought()
    if (line.isNotEmpty()) r.drawText(line,19,44,MINT,1)
    r.drawText("WHITE TOWER",22,59,GOLD,1)
    r.drawText(if (charted) "MAPPED" else "EXPLORING",22,72,MINT,1)
    r.drawText(if (homeward) "WAY HOME" else "THE WITNESS",22,92,PINK,1)
    r.drawText("STILL POINT",22,108,GOLD,1)
    r.drawStar(13,111,4,GOLD)
    r.mapSkull(11,95,!homeward)
    r.drawText("SUN SHRINE",22,128,PALE,1)
    for (i in 0..6) {
        val c = world.cells[Empyrean.cell(Empyrean.SHRINE+i)]
        if (!c.seen && !charted) continue
        val x = 21+i*10
        r.fillRect(x,141,9,5,if (c.seen) MINT else VIOLET)
        if (c === here) r.position(x+2,142)
    }
    r.drawText("WEST   IRIS",22,166,GOLD,1)
    for (i in 0..3) {
        r.fillRect(23+i*16,180,15,5,VIOLET)
        if (here.id == Empyrean.ENTRY+i) r.position(28+i*16,180)
    }
    val base = 195
    for (id in Tower.BASE until Tower.BASE+Tower.SIZE) {
        val c = world.cells[id]
        if (!mapped(c)) continue
        val x = 121+c.col*15
        val y = base-c.floor*6
        val color = if (c.seen) MINT else VIOLET
        if (c.links and Way.W != 0 && mapped(world.cells[id-1])) r.fillRect(x-5,y+1,5,2,color)
        if (c.links and Way.N != 0 && mapped(world.cells[id+Tower.WIDTH])) r.fillRect(x+4,y-2,2,2,color)
        r.fillRect(x,y,10,4,color)
        when {
            c === here -> r.position(x+2,y)
            id == world.tower.hall -> r.mapSkull(x+3,y+1,c.boss)
            id == world.tower.rest || id == world.tower.bellRoom && !c.enemy -> r.drawStar(x+5,y+1,5,GOLD)
            c.door >= 0 || id == world.tower.home -> r.door(x+2,y,true)
            c.chart -> r.cross(x+2,y)
            c.item != 0 || c.shrine -> r.itemDot(x+2,y)
            c.trial -> r.fillRect(x+3,y,4,4,PINK)
        }
    }
}
