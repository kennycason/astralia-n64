package game.astralia

import com.kengine.render.RenderContext

internal enum class PausePage(val label: String) {
    SURFACE("SURFACE"), INTERIOR("INTERIOR"), INVENTORY("INVENTORY");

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

private fun Astralia.choices(r: RenderContext, y: Int) {
    val first = if (confirming) "CANCEL" else "RESUME"
    val second = if (confirming) "END RUN" else "RETURN TO TITLE"
    val accent = if (leaveFocus) (if (confirming) PINK else GOLD) else MINT
    val button = if (keyboardHints) "SPACE" else "A"
    val x = if (confirming) 218 else 190
    val left = if (confirming) 76 else 58
    r.key(button,(if (leaveFocus) x else left)-button.length*6-11,y,accent)
    r.drawText(first,left,y,if (leaveFocus) VIOLET else accent,1)
    r.drawText(second,x,y,if (leaveFocus) accent else VIOLET,1)
    val middle = if (confirming) 160 else 138
    r.drawTriangle(middle+(if (leaveFocus) -5 else 5),y+3,middle,y-1,middle,y+7,VIOLET)
}

internal fun Astralia.drawPause(r: RenderContext, page: PausePage) {
    r.clear(INK)
    if (confirming) {
        // Only show controls that are active while deciding whether to leave.
        r.star(160,49,8,PINK)
        r.center("END THIS RUN?",70,PALE,2)
        r.center("YOUR PROGRESS WILL BE LOST.",100,VIOLET)
        r.drawText("SEED",126,119,VIOLET,1)
        r.hexSeed(seed,156,119,PALE)
        r.fillRect(32,144,256,1,RULE)
        choices(r,158)
        r.center(if (keyboardHints) "K TO GO BACK" else "B TO GO BACK",189,VIOLET)
        return
    }
    r.key(if (keyboardHints) "Q" else "L",17,14,VIOLET)
    r.key(if (keyboardHints) "E" else "R",291,14,VIOLET)
    r.drawTriangle(33,17,37,13,37,21,VIOLET)
    r.drawTriangle(287,17,283,13,283,21,VIOLET)
    r.fillRect(18,26,284,1,RULE)
    for (i in PausePage.entries.indices) {
        val tab = PausePage.entries[i]
        val x = 78+i*82
        if (tab == page) r.fillRect(x-33,25,66,2,MINT)
        r.drawText(tab.label,x-tab.label.length*3,14,if (tab == page) MINT else VIOLET,1)
    }
    r.fillRect(18,211,284,1,RULE)
    if (page == PausePage.INVENTORY) {
        if (showMoves) drawMoves(r) else drawInventory(r)
    } else {
        chart(r,page == PausePage.INTERIOR)
        choices(r,218)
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
        val x = if (local) 78 + (c.col-z*6-1)*36 else 24+c.col*7
        val y = when {
            !local -> 46+(Atlas.SURFACE-1-c.row)*6
            c.vault -> 75-(c.row-Atlas.VAULT)*23
            else -> 178-(c.row-Atlas.COURT)*20
        }
        val w = if (local) 14 else 2
        val h = if (!local) 2 else if (c.vault) 9 else 6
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
            r.fillRect(x-west,y-north,width+west+7*(end.id-c.id),height+north,color)
        }
        val u = x+(width-5)/2
        val v = y+(height-4)/2
        when {
            c.door >= 0 -> r.door(u,v,Doors.open(c.lock,owned,gear))
            c.chart || c.shard -> {
                r.fillRect(u-1,v-2,7,8,INK)
                r.cross(u,v)
            }
            c.boss -> r.fillRect(u,v,5,4,GOLD)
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
            else if (known && !Doors.open(Doors.inner[z],owned,gear))
                r.center("VAULT",93,VIOLET)
            val status = when {
                memories and (1 shl z) != 0 -> "MEMORY RECOVERED"
                !known -> "FIND THE MAP SIGNAL"
                Doors.open(Doors.inner[z],owned,gear) -> "VAULT OPEN"
                else -> Doors.requirement(Doors.inner[z])
            }
            r.center(status,105,MINT)
        }
        rooms == 1 && here.id == world.start -> {
            r.center("EXPLORE TO REVEAL ROOMS.",92,PALE)
            r.center("FIND A MAP SIGNAL IN EACH DISTRICT.",109,VIOLET)
        }
    }
    if (rooms > 0) r.legend(local)
}
