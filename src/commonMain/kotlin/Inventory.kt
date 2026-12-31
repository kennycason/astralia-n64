package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawCenteredText
import com.kengine.render.drawDecimalRight
import com.kengine.render.drawStar

// Acquisition and firing use different flags. Echo is found as gear but
// selected as a beam. Passive relics should never be selectable as weapons.
internal enum class Item(val label: String, val gear: Int = 0, val relic: Int = 0, val beam: Int = -1) {
    PULSE("PULSE",beam=0),
    ECHO("ECHO",gear=Gear.ECHO,beam=Relic.ECHO),
    PRISM("PRISM",relic=Relic.PRISM,beam=Relic.PRISM),
    ORBIT("ORBIT",relic=Relic.ORBIT,beam=Relic.ORBIT),
    HOLY("HOLY BEAM",gear=Gear.HOLY,beam=Relic.HOLY),
    RIPPLE("RIPPLE",gear=Gear.RIPPLE,beam=Relic.RIPPLE),
    SEEKER("TIDE SEEKER",gear=Gear.SEEKER),
    SALVO("ASH SEEKER",gear=Gear.SALVO),
    SWARM("SPORE SEEKER",gear=Gear.SWARM),
    BARRAGE("RIME SEEKER",gear=Gear.BARRAGE),
    BOOSTER("SPEED BOOSTER",gear=Gear.BOOSTER),
    SLIDE("SLIDE",gear=Gear.SLIDE),
    JETS("JET WINGS",gear=Gear.JETS),
    HIGH_JUMP("HIGH JUMP",gear=Gear.HIGH_JUMP),
    PINION("PINION",gear=Gear.PINION),
    BREAKER("BREAKER",gear=Gear.BREAKER),
    COIL("COIL",gear=Gear.COIL),
    KINETIC("KINETIC",gear=Gear.KINETIC),
    RAPID("FIREFLY",gear=Gear.RAPID),
    WARD("SUN WARD",gear=Gear.WARD),
    HALO("HALO",gear=Gear.HALO),
    LANCE("LANCE",gear=Gear.LANCE),
    PLUME("PLUME",relic=Relic.PLUME),
    BLOOM("BLOOM",relic=Relic.BLOOM),
    FROST("FROST",relic=Relic.FROST)
}

internal class Inventory {
    private val items = Array(Item.entries.size) { Item.PULSE }
    private var focus = Item.PULSE
    var count = 1
        private set
    var cursor = 0
        private set
    val current get() = items[cursor]
    operator fun get(index: Int) = items[index]

    fun reset() {
        count = 1
        cursor = 0
        focus = Item.PULSE
    }

    fun found(gear: Int = 0, relic: Int = 0): Item {
        for (i in Item.entries.indices) {
            val item = Item.entries[i]
            if (item.gear == gear && item.relic == relic) {
                focus = item
                return item
            }
        }
        error("Unknown pickup")
    }

    // Rebuild only on pause. Store the item itself across pauses so adding
    // an earlier row never changes what the player was reading.
    fun refresh(gear: Int, owned: Int) {
        count = 0
        cursor = 0
        for (i in Item.entries.indices) {
            val item = Item.entries[i]
            if (gear and item.gear != item.gear || owned and item.relic != item.relic) continue
            if (item == focus) cursor = count
            items[count++] = item
        }
    }

    fun move(step: Int) {
        cursor = (cursor+step+count)%count
        focus = current
    }
}

private const val ROWS = 8
private const val DETAIL = 219

internal fun Astra.drawInventory(r: RenderContext) {
    val inv = inventory
    val item = inv.current
    val first = (inv.cursor-3).coerceIn(0,maxOf(0,inv.count-ROWS))
    val last = minOf(first+ROWS,inv.count)
    r.fillRect(131,36,1,166,RULE)
    r.drawText("ITEM",19,37,VIOLET,1)
    r.drawDecimalRight(inv.cursor+1,99,37,PALE)
    r.drawText("/",99,37,VIOLET,1)
    r.drawDecimalRight(inv.count,if (inv.count >= 10) 117 else 111,37,VIOLET)
    for (i in first until last) {
        val row = inv[i]
        val y = 56+19*(i-first)
        val active = i == inv.cursor
        if (active) {
            r.fillRect(16,y-4,107,15,PANEL)
            r.fillRect(16,y-4,2,15,MINT)
        }
        when {
            row.beam == selected -> r.drawStar(26,y+3,4,GOLD)
            row.gear != 0 -> r.drawText(Gear.letter(row.gear),24,y,if (active) MINT else VIOLET,1)
            else -> r.fillRect(25,y+2,3,3,if (row.beam >= 0) GOLD else PINK)
        }
        r.drawText(row.label,36,y,if (active) MINT else PALE,1)
    }
    if (first > 0) r.drawTriangle(64,49,68,46,72,49,VIOLET)
    if (last < inv.count) r.drawTriangle(64,201,68,204,72,201,VIOLET)
    if (inv.count == 1) {
        r.drawText("NEW GEAR WILL",21,83,VIOLET,1)
        r.drawText("APPEAR HERE.",21,96,VIOLET,1)
    }

    val tint = when {
        item.beam >= 0 -> GOLD
        item.relic != 0 -> PINK
        else -> MINT
    }
    r.itemIcon(item,DETAIL,64,tint)
    r.drawCenteredText(item.label,DETAIL,94,PALE,2)
    val kind = when {
        item.beam == selected -> "EQUIPPED BEAM"
        item.beam >= 0 -> "BEAM"
        item.gear and Gear.MISSILES != 0 -> "MISSILE POD"
        item.relic != 0 -> "PASSIVE RELIC"
        item == Item.WARD && ward > 0 -> "RECHARGING"
        item == Item.WARD -> "SHIELD READY"
        item == Item.KINETIC || item == Item.RAPID || item == Item.COIL || item == Item.HALO -> "PASSIVE GEAR"
        else -> "GEAR"
    }
    r.drawCenteredText(kind,DETAIL,118,tint)
    describe(r,item)
    r.drawText("LIFE SHARDS",158,200,VIOLET,1)
    val pieces = if (heartPieces == 12) 3 else heartPieces%3
    for (i in 0..2) {
        val x = 277+i*6
        r.drawTriangle(x-3,207,x,200,x+3,207,if (i < pieces) lifeColor(i*10) else RULE)
    }
    r.drawDecimalRight(heartPieces,250,200,PINK)
    r.drawText("/12",250,200,PALE,1)
    if (inv.count > 1) {
        r.drawTriangle(15,221,19,217,23,221,VIOLET)
        r.drawTriangle(15,223,19,227,23,223,VIOLET)
        r.drawText("BROWSE",28,218,PALE,1)
    }
    if (item.beam >= 0 && item.beam != selected) {
        r.key(if (keyboardHints) "SPACE" else "A",if (keyboardHints) 72 else 90,218,GOLD)
        r.drawText("EQUIP",if (keyboardHints) 112 else 106,218,GOLD,1)
    }
    r.key(if (keyboardHints) "SHIFT" else if (streamed) "C UP" else "Z",if (keyboardHints || streamed) 150 else 153,218,MINT)
    r.drawText("MOVES",if (keyboardHints || streamed) 190 else 170,218,PALE,1)
    r.key(if (keyboardHints) "ENTER" else "START",228,218,VIOLET)
    r.drawText("RESUME",268,218,PALE,1)
}

// The console font is six pixels wide. Each line has room for 27 letters.
// Keep the instructions as literals, including alternative keyboard bindings.
private fun RenderContext.lines(a: String, b: String, c: String = "", d: String = "") {
    drawCenteredText(a,DETAIL,139,PALE)
    drawCenteredText(b,DETAIL,154,PALE)
    if (c.isNotEmpty()) drawCenteredText(c,DETAIL,169,PALE)
    if (d.isNotEmpty()) drawCenteredText(d,DETAIL,184,PALE)
}

private fun Astra.describe(r: RenderContext, item: Item) {
    val keys = keyboardHints
    when (item) {
        Item.PULSE -> r.lines("YOUR STARTING BEAM.",
            if (keys) "HOLD K TO FIRE." else "HOLD B TO FIRE.",
            if (keys) "E AIM   SHIFT + E STRAFE." else "R AIM   Z + R STRAFE.",
            "RESELECT A BEAM FOR PULSE.")
        Item.HOLY -> r.lines("LIGHT THROUGH MATTER.", "PIERCES ORDINARY FOES.",
            "BURNS THE WITNESS.", "EQUIP FROM INVENTORY.")
        Item.ECHO -> r.lines("ECHO FLIES BESIDE YOU.",
            "DIRECT HIT   1X DAMAGE", "BOUNCE FOR 2X, 3X OR 4X.",
            if (keys) "U   ECHO / PULSE" else "C-UP   ECHO / PULSE")
        Item.PRISM -> r.lines("SLOW AND POWERFUL.",
            "SHOTS DEAL TRIPLE DAMAGE.",
            if (keys) "C   PRISM / PULSE" else "C-LEFT   PRISM / PULSE")
        Item.ORBIT -> r.lines("FIRES THREE SHOTS AT ONCE.",
            if (keys) "V   ORBIT / PULSE" else "C-RIGHT   ORBIT / PULSE")
        Item.RIPPLE -> r.lines("EXPANDS AS IT TRAVELS.",
            "PIERCES SWARMS OF WISPS.", "SOLID WALLS STOP THE WAVE.",
            if (keys) "I   RIPPLE / PULSE" else "C-DOWN   RIPPLE / PULSE")
        Item.SEEKER, Item.SALVO, Item.SWARM, Item.BARRAGE -> r.lines(
            if (keys) "HOLD K TO FIRE MISSILES." else "HOLD B TO FIRE MISSILES.",
            "SEEKS A NEW TARGET ON KILL.",
            "EACH POD ADDS ONE LOCK.", when (missileCount) {
                1 -> "CAPACITY   1 OF 4"
                2 -> "CAPACITY   2 OF 4"
                3 -> "CAPACITY   3 OF 4"
                else -> "CAPACITY   4 OF 4"
            })
        Item.BOOSTER -> r.lines(if (keys) "HOLD SHIFT WHILE MOVING." else "HOLD Z WHILE MOVING.",
            "TAP DOWN TO STORE SPEED.",
            if (keys) "SHIFT + E CAN STAY HELD." else "Z AND R CAN STAY HELD.",
            if (keys) "AIM AND TAP E TO BURST." else "AIM AND TAP R TO BURST.")
        Item.SLIDE -> r.lines(if (keys) "DOWN + SPACE ON THE FLOOR" else "DOWN + A ON THE FLOOR",
            "DASHES UNDER LOW GATES.", "RUN TO DASH FARTHER.", "LOOK FOR A GOLD LIP.")
        Item.HIGH_JUMP -> r.lines(if (keys) "HOLD SPACE FROM THE FLOOR" else "HOLD A FROM THE FLOOR",
            "TO RISE HIGHER.", "TAP FOR A SHORT HOP.", "SAVES YOUR AIR JUMPS.")
        Item.JETS, Item.PINION -> r.lines("ADDS ONE MIDAIR JUMP.",
            if (keys) "RELEASE SPACE AND PRESS" else "RELEASE A AND PRESS",
            "IT AGAIN IN THE AIR.",
            if (body.airJumps == 2) "YOU CAN NOW TRIPLE JUMP." else "LAND TO RESET YOUR JUMP.")
        Item.BREAKER -> r.lines("SHATTERS GOLD CRACKS.",
            "HIT THE WALL AT FULL", "BOOST OR LAUNCH A BURST", "STRAIGHT INTO IT.")
        Item.COIL -> r.lines("STORED BURSTS LAST", "6 SECONDS INSTEAD OF 3.5.",
            "TAP DOWN AT FULL SPEED", "TO STORE ONE.")
        Item.KINETIC -> r.lines("BOOST CHARGES TWICE AS", "FAST. BOOST AND BURST",
            "HITS DEAL 8 DAMAGE", "INSTEAD OF 5.")
        Item.RAPID -> r.lines("ALL BEAMS FIRE FASTER.",
            if (keys) "HOLD K TO KEEP FIRING." else "HOLD B TO KEEP FIRING.")
        Item.WARD -> r.lines("BLOCKS ONE HIT, THEN", "RECHARGES IN 8 SECONDS.",
            "THE MINT BAR BY YOUR", "BEAM MEANS IT IS READY.")
        Item.HALO -> r.lines("JUMP WHILE MOVING TO", "SPIN AWAY ENEMY SHOTS.",
            "AIMING OR FIRING ENDS", "THE SPIN.")
        Item.LANCE -> r.lines(if (keys) "HOLD E UNTIL THE RETICLE" else "HOLD R UNTIL THE RETICLE",
            if (keys) "TURNS GOLD. PRESS K" else "TURNS GOLD. PRESS B",
            "TO ADD 5 DAMAGE TO", "THE CENTER SHOT.")
        Item.PLUME -> r.lines("LANTERN DEFEATED.", "ECHO IS UP SIGNAL SHAFT", "ONE SCREEN EAST OF THE", "STAR OBSERVATORY.")
        Item.BLOOM -> r.lines("WHILE YOU ARE HURT,", "EVERY ENEMY YOU DEFEAT", "DROPS A LIFE TRIANGLE.")
        Item.FROST -> r.lines("ENEMY SHOTS MOVE", "A QUARTER SLOWER.", "ALWAYS ACTIVE.")
    }
}
