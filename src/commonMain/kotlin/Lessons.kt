package game.astralia

import com.kengine.render.RenderContext

private enum class Lesson(val pad: String, val keys: String = pad) {
    SPEED("FULL SPEED   TAP DOWN TO STORE A BURST"),
    BURST("BURST READY   DIRECTION + R","BURST READY   DIRECTION + E"),
    WALL("WALL JUMP   AWAY + A","WALL JUMP   AWAY + SPACE"),
    DROP("HOLD DOWN + A TO KEEP DROPPING","HOLD DOWN + SPACE TO KEEP DROPPING"),
    CLIMB("CLIMB   JUMP THROUGH THE STEPS"),
    OVERLOOK("HOLD RUN AND JUMP ACROSS THE GAP"),
    BASIN("CLIMB THE SIDE LEDGES TO GO BACK UP"),
    CREST("HIGH JUMP   HOLD A ON THE CREST","HIGH JUMP   HOLD SPACE ON THE CREST"),
    DOUBLE("DOUBLE JUMP TO THE HIGH LEDGE"),
    TRIPLE("TRIPLE JUMP TO THE BRIDGE"),
    SHRINE("HEART SHRINE   TOUCH THE MINT GEM"),
    MEMORY("MEMORY   GAIN ONE HEART"),
    TRIAL("DEFEAT THE GUARD FOR GEAR"),
    MAP("STEP INTO THE SIGNAL   AREA MAP"),
    TOWER("LANTERN   CLIMB THE EAST TOWER"),
    WEST("LANTERN   WEST TO THE STEPS"),
    ROOF("LANTERN   EAST ACROSS THE ROOFTOPS"),
    TURN("CLIMB HERE   THEN HEAD WEST"),
    RELAY("SPEED BOOSTER   WEST TO DUSK RELAY"),
    FORK("CLIMB TO THE OBSERVATORY AND TOWER"),
    WINGS("JET WINGS   ONE FLOOR UP"),
    CRYSTAL("JUMP FOR THE SPEED BOOSTER")
}

// Remember lessons across deaths. Time and consume them in update only,
// even on frames that the renderer skips.
internal class Lessons {
    private var seen = 0
    private var current: Lesson? = null
    private var left = 0
    var text = ""
        private set

    fun reset() {
        seen = 0
        current = null
        left = 0
        text = ""
    }

    fun update(g: Astralia) {
        val c = g.here
        val next = when {
            g.inBattle || g.pickupTicks > 0 || g.timer > 0 || g.nearDoor -> null
            g.target.boss -> null
            c.switchX != 0 || c.links != c.exits || c.underpass && !g.body.hasSlide -> null
            g.body.bank > 0 -> Lesson.BURST
            c.wingGate > 0 && c.exits and Way.N != 0 -> if (c.wingGate == 1) Lesson.DOUBLE else Lesson.TRIPLE
            (c.guarded || c.belfry) && c.enemy -> Lesson.TRIAL
            c.item == Gear.BOOSTER -> Lesson.CRYSTAL
            g.body.boosted -> Lesson.SPEED
            c.kind == Place.CHIMNEY -> Lesson.WALL
            c.id == g.world.ascent -> Lesson.TURN
            c.id == g.world.ascent+Atlas.COLS && !g.body.hasBooster -> Lesson.RELAY
            c.id == g.world.junction-Atlas.COLS -> Lesson.FORK
            c.room == 0 && g.owned and Relic.PLUME == 0 -> when {
                c.id == g.world.junction+3 -> Lesson.TOWER
                c.id == g.world.junction+3+Atlas.COLS -> Lesson.WEST
                c.row == g.world.cells[g.world.lairs[0]].row -> Lesson.ROOF
                else -> null
            }
            c.row == Atlas.COURT+1 && g.world.cells[c.id+Atlas.COLS].item == Gear.JETS -> Lesson.WINGS
            c.chart -> Lesson.MAP
            c.shard -> Lesson.MEMORY
            c.shrine -> Lesson.SHRINE
            c.basin >= 4 -> Lesson.OVERLOOK
            c.basin == 2 && g.gear and Gear.HIGH_JUMP != 0 -> Lesson.CREST
            c.basin == 2 -> Lesson.BASIN
            c.exits and Way.S != 0 -> Lesson.DROP
            c.exits and Way.N != 0 -> Lesson.CLIMB
            else -> null
        }
        if (next !== current) {
            current = next
            left = 0
            if (next != null) {
                val bit = 1 shl next.ordinal
                if (seen and bit == 0) left = 150
                seen = seen or bit
            }
        }
        text = if (next == null || left <= 0) "" else if (g.keyboardHints) next.keys else next.pad
        if (left > 0) left--
    }
}

internal fun Astralia.drawMoves(r: RenderContext) {
    val keys = keyboardHints
    r.center("MOVEMENT",40,MINT,2)
    r.center(if (keys) "HOLD SHIFT TO RUN   SPACE TO JUMP" else "HOLD Z TO RUN   A TO JUMP",70,PALE)
    r.center("STRIPED LEDGES   HOLD TO KEEP DROPPING",89,PALE)
    r.center(if (keys) "DOWN + SPACE TO DROP" else "DOWN + A TO DROP",103,GOLD)
    r.center("WALL JUMP   ALWAYS AVAILABLE",120,MINT)
    r.center("TOUCH A WALL AND RELEASE JUMP",133,PALE)
    r.center("PRESS AWAY AND JUMP AGAIN",146,GOLD)
    r.center(if (keys) "E STRAFE   Q + E AIM IN PLACE" else "R STRAFE   L + R AIM IN PLACE",163,PALE)
    r.center(if (body.hasSlide) {
        if (keys) "DOWN + SPACE ON SOLID GROUND TO SLIDE" else "DOWN + A ON SOLID GROUND TO SLIDE"
    } else "LEARN SLIDE IN STAR OBSERVATORY",178,GOLD)
    r.center("UP AT A DOOR TO ENTER",193,PALE)
    r.center(if (keys) "RELEASE SHIFT FOR INVENTORY" else "RELEASE Z FOR INVENTORY",218,MINT)
}
