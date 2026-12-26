package game.astralia

import com.kengine.render.RenderContext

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
    val w = label.length*6+6
    fillRect(x,y-2,w,11,color)
    drawText(label,x+3,y,INK,1)
}

private fun Astralia.settings(r: RenderContext) {
    r.drawText(if (hard) "HARD RUN" else "CHILL RUN",36,39,if (hard) PINK else MINT,1)
    r.drawText("TIME",131,39,VIOLET,1)
    r.runClock(runTicks,132,52)
    r.drawText("DEATHS",236,39,VIOLET,1)
    r.healthNumber(minOf(999,deaths),260,52,PALE)
    r.drawText("GEAR",36,52,VIOLET,1)
    r.healthNumber(gear.countOneBits(),78,52,PALE)
    r.drawText("/",78,52,VIOLET,1)
    r.healthNumber(Gear.COUNT,96,52,VIOLET)
    for (row in 0..1) {
        val y = 70+row*64
        val selected = row == settingsRow
        r.fillRect(34,y,252,57,if (selected) PANEL else INK)
        if (selected) r.fillRect(34,y,2,57,if (row == 0) MINT else PINK)
        r.drawText(if (row == 0) "WARP TO START" else "RETURN TO TITLE",48,y+10,PALE,1)
        if (selected && confirming) {
            r.drawText(if (row == 0) "WARP NOW?" else "END THIS RUN?",48,y+31,VIOLET,1)
            if (leaveFocus) r.key("YES",187,y+31,PINK) else r.drawText("YES",190,y+31,VIOLET,1)
            if (leaveFocus) r.drawText("NO",242,y+31,VIOLET,1) else r.key("NO",239,y+31,MINT)
        } else {
            r.drawText(if (row == 0) "KEEP GEAR AND PROGRESS" else "DISCARD THIS RUN",48,y+31,VIOLET,1)
        }
    }
    r.center(if (keyboardHints) "SPACE SELECT   K BACK" else "A SELECT   B BACK",218,PALE)
}

internal fun Astralia.drawPause(r: RenderContext, page: PausePage) {
    r.clear(INK)
    r.key(if (keyboardHints) "Q" else "L",17,14,VIOLET)
    r.key(if (keyboardHints) "E" else "R",291,14,VIOLET)
    r.drawTriangle(33,17,37,13,37,21,VIOLET)
    r.drawTriangle(287,17,283,13,283,21,VIOLET)
    r.fillRect(18,26,284,1,RULE)
    for (i in PausePage.entries.indices) {
        val tab = PausePage.entries[i]
        val x = 69+i*62
        if (tab == page) r.fillRect(x-28,25,56,2,MINT)
        r.drawText(tab.label,x-tab.label.length*3,14,if (tab == page) MINT else VIOLET,1)
    }
    r.fillRect(18,211,284,1,RULE)
    if (page == PausePage.INVENTORY) {
        if (showMoves) drawMoves(r) else drawInventory(r)
    } else if (page == PausePage.SETTINGS) {
        settings(r)
    } else {
        chart(r,page == PausePage.INTERIOR)
        r.center(if (keyboardHints) "ENTER OR SPACE TO RESUME" else "START OR A TO RESUME",218,PALE)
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

private fun RenderContext.legend(local: Boolean) {
    position(21,201)
    drawText("YOU",31,200,PALE,1)
    if (local) cross(58,201) else fillRect(58,201,5,4,GOLD)
    drawText(if (local) "SIGNAL" else "BOSS",68,200,PALE,1)
    val open = if (local) 127 else 113
    val locked = if (local) 187 else 156
    door(open,201,true)
    drawText("DOOR",open+10,200,PALE,1)
    door(locked,201,false)
    drawText("LOCKED",locked+10,200,PALE,1)
    if (!local) {
        cross(211,201)
        drawText("HEART",221,200,PALE,1)
    }
    fillRect(264,201,5,4,PINK)
    drawText("GEAR",274,200,PALE,1)
}

private fun Astralia.chart(r: RenderContext, local: Boolean) {
    val z = here.zone
    val known = charts and (1 shl z) != 0
    r.drawText("SEED",229,33,VIOLET,1)
    r.hexSeed(seed,260,33,PALE)
    // No silhouette, links or loot for unseen rooms before finding a map.
    var rooms = 0
    var paintedThrough = -1
    for (c in world.cells) {
        if (c.interior != local || local && c.zone != z || !mapped(c)) continue
        rooms++
        val x = if (local) 78 + (c.col-z*6-1)*36 else 25+c.col*6
        val y = when {
            !local -> 46+(Atlas.SURFACE-1-c.row)*5
            c.vault -> 75-(c.row-Atlas.VAULT)*23
            else -> 178-(c.row-Atlas.COURT)*20
        }
        val w = if (local) 14 else 1
        val h = if (!local) 1 else if (c.vault) 9 else 6
        val west = if (c.exits and Way.W != 0 && mapped(world.cells[c.id-1])) w else 0
        val north = if (c.exits and Way.N != 0 && mapped(world.cells[c.id+Atlas.COLS])) h else 0
        val color = if (c.seen) Atlas.colors[c.zone] else dim[c.zone]
        val width = if (local) 22 else 5
        val height = if (local) 14 else 4
        if (local) {
            if (west > 0) r.fillRect(x-west,y+5,west,4,color)
            if (north > 0) r.fillRect(x+9,y-north,4,north,color)
            r.fillRect(x,y,width,height,color)
            if (c.wingGate > 0 && north == 0 && known) {
                for (i in 0..c.wingGate) r.fillRect(x+8+i*3,y-4,2,3,PINK)
            }
        } else if (c.id > paintedThrough) {
            // Paint level runs in one command. Keep vertical exits and
            // visited/unvisited boundaries distinct, then add each icon.
            var end = c
            if (north == 0) while (end.exits and Way.E != 0) {
                val next = world.cells[end.id+1]
                if (next.zone != c.zone || next.seen != c.seen || !mapped(next) ||
                    next.exits and Way.N != 0) break
                end = next
            }
            paintedThrough = end.id
            r.fillRect(x-west,y-north,width+west+6*(end.id-c.id),height+north,color)
        }
        val u = x+(width-5)/2
        val v = y+(height-4)/2
        when {
            c.door >= 0 -> r.door(u,v,Doors.open(c.lock,keys,gear))
            c.chart || c.shard -> {
                r.fillRect(u-1,v-2,7,8,INK)
                r.cross(u,v)
            }
            c.lair >= 0 && world.cells[c.lair].boss -> r.fillRect(u,v,5,4,GOLD)
            c.item != 0 -> {
                if (local) r.fillRect(u-2,v-2,9,8,INK)
                r.fillRect(u,v,5,4,PINK)
            }
            c.shrine -> r.cross(u,v)
        }
        if (c.seen && c.cracks and Way.E != 0) r.fillRect(x+width,y+height/2,2,2,GOLD)
        if (c === here) r.position(u,v)
    }
    val name = if (local && rooms > 0) Doors.courts[z] else Atlas.names[z]
    r.drawText(name,19,33,Atlas.colors[z],1)
    if (local != here.interior && rooms > 0) {
        r.drawText(if (local) "YOU ARE OUTSIDE" else "YOU ARE INSIDE",126,33,VIOLET,1)
    }
    when {
        rooms == 0 -> {
            r.center("NO INTERIOR VISITED",99,PALE)
            r.center("ENTER A GATEHOUSE TO START THIS MAP.",116,VIOLET)
        }
        local -> {
            if (here.vault || memories and (1 shl z) != 0)
                r.center(Doors.vaults[z],93,VIOLET)
            else if (known && !Doors.open(Doors.inner[z],keys,gear))
                r.center("VAULT",93,VIOLET)
            val status = when {
                memories and (1 shl z) != 0 -> "MEMORY RECOVERED"
                !known -> "FIND THE MAP SIGNAL"
                Doors.open(Doors.inner[z],keys,gear) -> "VAULT OPEN"
                else -> Doors.requirement(Doors.inner[z],keys)
            }
            r.center(status,105,MINT)
        }
        rooms == 1 && here.id == world.start -> {
            r.center("EXPLORE TO REVEAL ROOMS.",92,PALE)
            r.center("FIND A MAP SIGNAL IN EACH DISTRICT.",109,VIOLET)
        }
    }
    if (!local && seekingEcho) {
        val shaft = world.cells[world.junction]
        val x = 27+shaft.col*6
        val y = 46+(Atlas.SURFACE-1-shaft.row)*5
        r.drawTriangle(x-4,y-4,x,y-10,x+4,y-4,MINT)
        r.center("ECHO ABOVE THE JUNCTION",187,MINT)
    }
    if (rooms > 0) r.legend(local)
}
