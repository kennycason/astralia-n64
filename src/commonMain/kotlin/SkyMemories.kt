package game.astralia

import com.kengine.render.RenderAssetId
import com.kengine.render.RenderContext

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
        r.star(x,y,8,MINT)
        r.star(x,y,4,PALE)
    }
    // Keep each machine moving even after its memory has been read.
    when (c.zone) {
        0 -> r.star(x+38,floor-96,4+wave[t and 31]/85,PALE)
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
            r.star(x+u,floor-68+wave[(a+8) and 31]/11+u/3,3,GOLD)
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
    val title: String, val first: String, val second: String,
    val horizon: Int, val points: IntArray
)

// Ordered pairs trace the drawing. Repeated points close a shape or
// branch off an existing star without building paths in the frame loop.
private val sky = arrayOf(
    SkyMemory("THE KITE",
        "I FOUND A SPOOL OF THREAD IN THE GEARS.",
        "WAS SOMEONE TRYING TO HOLD ON TO THE SKY?",
        0xff993b82.toInt(),
        intArrayOf(175,32,211,52,175,85,146,46,175,32,175,85,153,98,155,115,123,127)),
    SkyMemory("THE MINNOW",
        "A SILVER FISH LIVED IN THE COOLING TANK.",
        "IT FOLLOWED MY LIGHT FROM END TO END.",
        0xff97712c.toInt(),
        intArrayOf(104,78,142,48,186,56,216,90,241,62,241,107,216,90,167,109,126,101,104,78)),
    SkyMemory("THE MOTH",
        "A MOTH LANDED ON MY ONLY WORKING LENS.",
        "FOR ONE NIGHT I HAD WINGS.",
        0xff6141bd.toInt(),
        intArrayOf(168,73,122,38,105,58,130,86,124,109,146,118,168,73,212,38,230,58,206,86,212,109,190,118,168,73)),
    SkyMemory("THE BELL",
        "THE LAST BELL RANG LONG AFTER THEY LEFT.",
        "I KEPT THE NOTE SO I COULD SING IT BACK.",
        0xffab4268.toInt(),
        intArrayOf(115,103,136,79,144,48,166,36,191,48,199,79,219,103,115,103,153,103,166,119,181,103)),
    SkyMemory("THE SEED",
        "A ROOT SLIPPED THROUGH A CRACK IN MY CASE.",
        "I MOVED A WIRE TO GIVE IT ROOM.",
        0xff797237.toInt(),
        intArrayOf(159,124,167,88,126,77,105,49,145,55,167,88,181,51,223,34,205,71,167,88)),
    SkyMemory("THE SWALLOW",
        "I COUNTED THE BIRDS WHEN WINTER CAME.",
        "IN SPRING I KNEW WHICH ONE WAS MISSING.",
        0xffc27c59.toInt(),
        intArrayOf(96,47,133,58,164,87,192,51,238,40,202,77,168,96,145,120,151,92,116,78,96,47))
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
    val index = world.skyMemories[here.zone]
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
    for (i in 2 until p.size step 2) {
        val x = p[i-2]
        val y = p[i-1]+drift
        val progress = (t-2*i+4).coerceIn(0,4)
        if (progress > 0) r.drawLine(x+offset,y,x+offset+(p[i]-x)*progress/4,
            y+(p[i+1]+drift-y)*progress/4,MINT)
    }
    for (i in p.indices step 2) {
        val y = p[i+1]+drift
        val radius = if (t in 2*i..2*i+6) 7 else if (i%6 == 0) 4 else 2
        r.star(p[i]+offset,y,radius,if (t >= 2*i) PALE else VIOLET)
        r.fillRect(p[i]+offset-1,y-1,3,3,GOLD)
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
    r.healthNumber(skySeen.countOneBits(),44,12,PALE)
    r.drawText("/6",44,12,PALE,1)
    r.fillRect(139,151,42,13,INK)
    r.center("ASTRA",154,MINT)
    r.center(memory.title,167,GOLD,2)
    r.center(memory.first,186,PALE)
    r.center(memory.second,198,PALE)
    r.drawText(if (newSkyMemory) "SKY MEMORY   HEALTH RESTORED" else "SKY MEMORY   REPLAY",15,219,MINT,1)
    val key = if (keyboardHints) "SPACE   BACK" else "A   BACK"
    r.drawText(key,305-key.length*6,219,VIOLET,1)
}
