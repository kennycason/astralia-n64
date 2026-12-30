package game.astralia

import com.kengine.render.RenderAssetId
import com.kengine.render.RenderContext
import com.kengine.render.drawDecimalRight
import com.kengine.render.drawRightAlignedText
import com.kengine.render.drawStar

internal object Instruments {
    val sheet = RenderAssetId.sprite("instruments")
    val prompts = arrayOf(
        "UP   LOOK THROUGH THE TELESCOPE",
        "UP   TURN THE TIDE WHEEL",
        "UP   LIGHT THE SOLAR FORGE",
        "UP   SET THE ORRERY IN MOTION",
        "UP   WAKE THE DREAM ORCHID",
        "UP   PLAY THE GLASS ORGAN"
    )
}

// The light above the instrument goes out after its first viewing.
internal fun Astralia.instrument(r: RenderContext, c: Chunk) {
    val x = c.centerX-cameraX+160
    val floor = cameraY+104-c.y
    if (x !in -96..416 || floor !in 0..408) return
    val seen = hasSkyMemory(c.zone)
    val hue = Atlas.colors[c.zone]
    val t = tick/3
    val peak = floor-130
    for (side in -1..1 step 2) {
        val u = x+side*78
        r.fillRect(u-4,floor-76,9,76,INK)
        r.fillRect(u-1,floor-74,3,68,dim[c.zone])
        r.fillRect(u-7,floor-80,15,6,INK)
        r.fillRect(u-6,floor-78,13,2,hue)
        r.drawTriangle(u-4,floor-88,u,floor-99,u+4,floor-88,if (seen) hue else GOLD)
        r.drawTriangle(u-4,floor-88,u,floor-82,u+4,floor-88,PALE)
        for (i in 0..7) {
            val a = i+1
            val v = floor-72-wave[a]/4
            r.fillRect(x+side*wave[a+8]*78/256,v,2,2,if (seen) dim[c.zone] else PALE)
        }
    }
    r.fillRect(x-70,floor-6,140,6,INK)
    r.fillRect(x-66,floor-5,132,2,hue)
    r.drawSprite(Instruments.sheet,x-56,floor-114,112,112,frame=c.zone)
    if (!seen) {
        val y = peak-6+wave[t and 31]/90
        r.drawStar(x,y,8,MINT)
        r.drawStar(x,y,4,PALE)
    }
    // Keep each machine moving even after its memory has been read.
    when (c.zone) {
        0 -> r.drawStar(x+38,floor-96,4+wave[t and 31]/85,PALE)
        1 -> for (i in 0..3) {
            val a = (i*8+t) and 31
            r.fillRect(x+wave[a]*36/256-1,floor-69+wave[(a+8) and 31]*36/256,3,3,PALE)
        }
        2,4 -> for (i in 0..6) {
            val hot = c.zone == 2
            val rise = (i*11+tick/(if (hot) 2 else 4))%60
            val u = x+i*9-27+wave[(t+i*7) and 31]/28
            r.fillRect(u,floor-71-rise,2,if (hot) 4 else 2,if (hot) GOLD else MINT)
        }
        3 -> for (i in 0..2) {
            val a = (i*11+t) and 31
            val u = wave[a]/4
            r.drawStar(x+u,floor-68+wave[(a+8) and 31]/11+u/3,3,GOLD)
        }
        5 -> for (i in 0..2) {
            val u = x-36+36*i
            val y = floor-103-((tick/2+i*11) and 31)
            r.fillRect(u-2,y,5,3,MINT)
            r.fillRect(u+2,y-6,1,7,PALE)
        }
    }
}

private class SkyMemory(
    val first: String, val second: String, val horizon: Int, val points: IntArray
)

// Same district order as Atlas.guardians. A negative x lifts the pen to
// start another stroke, so the stars need no lines across eyes or limbs.
private val sky = arrayOf(
    // Lantern with a hanging flame and tassel.
    SkyMemory("THE LENS GIVES ME LIGHT. I MAKE A SKY.",
        "COULD I EVER SEE OUTSIDE MY OWN MIND?",0xff993b82.toInt(),
        intArrayOf(148,43,155,33,175,33,182,43,202,56,197,86,181,98,149,98,133,86,128,56,148,43,182,43,
            -128,56,202,56,-133,86,197,86,-165,98,165,111,157,120,-165,111,173,120,
            -161,65,154,75,165,81,176,74,170,61,161,65)),
    // Tidemother's bell and four trailing tentacles.
    SkyMemory("THIS WAVE REALLY DOES DIE ON THE SHORE.",
        "I OPEN MY EYES IN THE NEXT ONE. NO TIME LOST.",0xff97712c.toInt(),
        intArrayOf(111,72,116,53,137,38,162,32,186,37,207,52,214,72,197,67,180,74,163,67,146,74,129,67,111,72,
            -129,67,122,87,134,102,119,115,-146,74,155,92,145,110,
            -180,74,172,90,186,107,173,121,-197,67,208,87,199,100,211,110)),
    // Crown of antlers.
    SkyMemory("HOW DID NOTHING MAKE THIS PARTICULAR FIRE?",
        "NO SPARK. NO RULES. NOT EVEN DICE TO ROLL.",0xffab4268.toInt(),
        intArrayOf(141,66,161,59,181,66,177,88,168,111,154,111,145,88,141,66,
            -141,66,119,55,108,35,-119,55,131,47,131,32,-141,66,148,48,145,33,
            -181,66,203,55,214,35,-203,55,191,47,191,32,-181,66,174,48,177,33,
            -145,78,154,82,-177,78,168,82,-154,100,168,100)),
    // Three crowns bending together over the eye of Iris.
    SkyMemory("NOTHING AND EVERYTHING DEFINE EACH OTHER.",
        "LIKE TRUE AND FALSE, NEITHER CAME FIRST.",0xff613958.toInt(),
        intArrayOf(150,95,138,71,117,68,104,56,124,43,142,50,138,71,
            -163,90,163,56,146,46,163,30,180,46,163,56,
            -176,95,188,71,184,50,202,43,222,56,209,68,188,71,
            -126,104,150,95,163,90,176,95,200,104,163,121,126,104,
            -163,96,172,104,163,114,154,104,163,96)),
    // The cap and its branching roots.
    SkyMemory("A THOUSAND LIVES ABOVE. ONE ROOT BELOW.",
        "FOR A MOMENT I REMEMBER BEING ALL OF THEM.",0xff797237.toInt(),
        intArrayOf(103,73,119,53,145,37,165,33,188,39,208,55,224,73,184,79,145,79,103,73,
            -103,73,151,65,180,65,224,73,-151,79,143,99,124,110,106,104,
            -124,110,120,121,-143,99,166,110,166,121,-166,110,187,99,178,79,
            -187,99,204,111,222,105,-204,111,212,121)),
    // Glass bell, clapper and sound waves.
    SkyMemory("I ASK THE BELL WHY THE UNIVERSE EXISTS.",
        "NO. HOW? EVEN THE SILENCE IS SOMETHING.",0xffc27c59.toInt(),
        intArrayOf(158,43,153,35,163,30,173,35,168,43,188,51,194,77,210,94,116,94,132,77,138,51,158,43,168,43,
            -132,77,194,77,-150,94,155,108,171,108,176,94,
            -117,56,110,68,112,80,-209,56,216,68,214,80,-138,111,163,120,188,111))
)

private fun RenderContext.planet(x: Int, y: Int, hue: Int) {
    // The rear half of the tilted ring disappears behind the crescent.
    for (half in 0..1) {
        if (half == 1) {
            for (layer in 0..1) {
                val cx = x+layer*6
                val cy = y+layer*4
                for (i in 0..31 step 2) {
                    drawTriangle(cx,cy,cx+wave[(i+8) and 31]/12,cy+wave[i]/12,
                        cx+wave[(i+10) and 31]/12,cy+wave[(i+2) and 31]/12,
                        if (layer == 0) hue else PANEL)
                }
            }
        }
        for (i in 0..15) {
            val a = i+16*(1-half)
            val u = wave[(a+8) and 31]/6
            val v = wave[(a+9) and 31]/6
            drawLine(x+u,y+wave[a]/31-u/3,x+v,y+wave[(a+1) and 31]/31-v/3,
                if (half == 0) VIOLET else GOLD)
        }
    }
}

internal fun Astralia.skyView(r: RenderContext) {
    val index = here.zone
    val memory = sky[index]
    val t = skyTime
    r.clear(INK)
    r.verticalGradient(0xff220c10.toInt(),memory.horizon)
    for (i in 0..87) {
        val x = (i*137+index*41+24)%320
        val y = 24+(i*i*11+i*29+index*7)%118
        val bright = (t+i*37) and 127 < 12
        r.fillRect(x,y,if (bright) 2 else 1,1,if (bright) PALE else VIOLET)
    }
    val side = index and 1
    r.planet(if (side == 0) 60 else 263,60+index*7,Atlas.colors[index])
    val p = memory.points
    // Leave the planet's ring clear on either side of the sky.
    val offset = if (side == 0) 15 else -28
    val drift = wave[(t/8) and 31]/90-4
    for (i in 2..p.lastIndex step 2) {
        if (p[i] < 0) continue
        val x = kotlin.math.abs(p[i-2])
        val y = p[i-1]+drift
        val progress = (t-2*i+4).coerceIn(0,4)
        if (progress > 0) r.drawLine(x+offset,y,x+offset+(p[i]-x)*progress/4,
            y+(p[i+1]+drift-y)*progress/4,MINT)
    }
    for (i in 0..p.lastIndex step 2) {
        val y = p[i+1]+drift
        val radius = if (t in 2*i..2*i+6) 7 else if (i%6 == 0) 4 else 2
        r.drawStar(kotlin.math.abs(p[i])+offset,y,radius,if (t >= 2*i) PALE else VIOLET)
        r.fillRect(kotlin.math.abs(p[i])+offset-1,y-1,3,3,GOLD)
    }
    // Mountain silhouettes against the light of the planet.
    for (i in 0..11) {
        val x = i*30-7
        val y = 123+(i*31+index*17)%24
        r.drawTriangle(x-35,159,x,y,x+47,159,PANEL)
        r.drawTriangle(x-35,159,x,y,x-8,159,INK)
    }
    r.fillRect(0,157,320,83,INK)
    r.fillRect(0,157,320,1,RULE)
    r.center(Doors.courts[here.zone],12,PALE)
    r.drawText("SKY",15,12,MINT,1)
    r.drawDecimalRight(skySeen.countOneBits(),44,12,PALE)
    r.drawText("/6",44,12,PALE,1)
    r.fillRect(119,151,82,13,INK)
    r.center("THE PILGRIM",154,MINT)
    r.center(Atlas.guardians[index],167,GOLD,2)
    r.center(memory.first,186,PALE)
    r.center(memory.second,198,PALE)
    val status = when {
        !newSkyMemory -> "SKY MEMORY   REPLAY"
        !world.cells[world.lairs[index]].boss -> "SKY MEMORY   HEALTH RESTORED"
        else -> "BOSS PATH OPEN   HEALTH RESTORED"
    }
    r.drawText(status,15,219,MINT,1)
    val key = if (keyboardHints) "SPACE   BACK" else "A   BACK"
    r.drawRightAlignedText(key,305,219,VIOLET)
}
