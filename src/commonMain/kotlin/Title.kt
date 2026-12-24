package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

private val hex = arrayOf("0","1","2","3","4","5","6","7","8","9","A","B","C","D","E","F")

private fun RenderContext.twoDigits(n: Int, x: Int, y: Int) {
    drawText(hex[n/10%10],x,y,PALE,2)
    drawText(hex[n%10],x+12,y,PALE,2)
}

internal fun RenderContext.runClock(ticks: Int, x: Int, y: Int) {
    val seconds = ticks/60
    for (i in 0..2) {
        val n = when (i) { 0 -> seconds/3600; 1 -> seconds/60%60; else -> seconds%60 }
        val u = x+i*18
        drawText(hex[n/10%10],u,y,PALE,1)
        drawText(hex[n%10],u+6,y,PALE,1)
        if (i < 2) {
            fillRect(u+14,y+1,2,2,VIOLET)
            fillRect(u+14,y+5,2,2,VIOLET)
        }
    }
}

internal fun Astralia.runRecord(r: RenderContext) {
    val t = endingTick-Finale.RECORD
    r.clear(INK)
    r.verticalGradient(NIGHT,INDIGO)
    for (i in 0..39) {
        val x = (i*137+17)%320
        val y = (i*i*9+17*i+240-t/4)%240
        if (x !in 35..285 || y !in 33..210) r.fillRect(x,y,2,2,VIOLET)
    }
    for (i in 0..5) r.star(100+i*24,38,5+wave[(t/4+i*4) and 31]/100,Atlas.colors[i])
    r.center("GUARDIANS AT REST",58,PALE,2)
    r.fillRect(42,85,236,1,RULE)
    r.drawText("CLEAR TIME",54,100,MINT,1)
    r.drawText("DEATHS",215,100,PINK,1)
    val seconds = runTicks/60
    r.twoDigits(seconds/3600,54,119)
    r.twoDigits(seconds/60%60,90,119)
    r.twoDigits(seconds%60,126,119)
    for (x in 82..118 step 36) {
        r.fillRect(x,122,3,3,GOLD)
        r.fillRect(x,128,3,3,GOLD)
    }
    val count = minOf(9999,deaths)
    var div = 1000
    for (i in 0..3) {
        if (count >= div || div == 1) r.drawText(hex[count/div%10],213+i*12,119,PALE,2)
        div /= 10
    }
    r.fillRect(42,151,236,1,RULE)
    r.drawText("SEED",91,168,VIOLET,1)
    r.hexSeed(seed,122,168,PALE)
    r.drawText(if (hard) "HARD" else "CHILL",187,168,if (hard) PINK else MINT)
    r.center("DAWN APPROACHES",199,GOLD)
    if (t < 20) {
        r.fillRect(0,0,160-8*t,240,PALE)
        r.fillRect(160+8*t,0,160-8*t,240,PALE)
    }
}

internal fun RenderContext.hexSeed(seed: Int, x: Int, y: Int, color: Int) {
    for (i in 0..5) drawText(hex[(seed ushr (20-i*4)) and 15],x+i*7,y,color,1)
}

// Reuse the atlas glyphs. Never format a fresh string in the frame loop.
internal fun RenderContext.healthNumber(value: Int, right: Int, y: Int, tint: Int) {
    if (value >= 100) drawText(hex[value/100],right-18,y,tint,1)
    if (value >= 10) drawText(hex[value/10%10],right-12,y,tint,1)
    drawText(hex[value%10],right-6,y,tint,1)
}

private const val INDIGO = 0xff311316.toInt()
private const val NIGHT = 0xff1e0b0c.toInt()
private const val LILAC = 0xfff4c7d9.toInt()
private val wordmark = arrayOf("A","S","T","R","A","L","I","A")
internal fun RenderContext.star(x: Int,y: Int,r: Int,color: Int) {
    drawTriangle(x,y-r,x-2,y,x+2,y,color)
    drawTriangle(x-2,y,x+2,y,x,y+r,color)
    fillRect(x-r,y,r*2+1,1,color)
}

// The warm and cool halves of the same eclipse meet over the machine valley.
internal fun Astralia.front(r: RenderContext) {
    r.clear(NIGHT)
    r.verticalGradient(NIGHT,0xff91347b.toInt())
    for (i in 0..58) {
        val x = 8 + (i*137+17)%304
        val y = 7 + (i*i*11+i*29)%107
        if (y in 73..112 && x in 40..280) continue
        val light = if ((menuTick+i*31) and 127 < 16) PALE else 0xffb47991.toInt()
        r.fillRect(x,y,if (i%8==0) 2 else 1,1,light)
    }
    for (i in 0..31) {
        val ax = wave[(i+8) and 31]
        val ay = wave[i]
        val bx = wave[(i+9) and 31]
        val by = wave[(i+1) and 31]
        val tint = if (i in 8..23) PINK else MINT
        r.drawTriangle(160,45,160+24*ax/256,45+24*ay/256,160+24*bx/256,45+24*by/256,tint)
        if (i%2==0) r.fillRect(159+48*ax/256,45+ay/24+ax/8,2,2,tint)
    }
    for (i in 0..31) {
        r.drawTriangle(160,43,160+22*wave[(i+8) and 31]/256,43+22*wave[i]/256,
            160+22*wave[(i+9) and 31]/256,43+22*wave[(i+1) and 31]/256,INDIGO)
    }
    r.star(160,45,9+abs((menuTick and 127)-64)/21,GOLD)
    r.star(110,32,3,MINT)
    r.star(214,59,3,PINK)
    // Mountains behind two opposing skylines. Keep the title and menu clear.
    for (i in 0..12) {
        val x = i*26
        val y = 164-abs(x-160)/4+(i*47)%22
        r.drawTriangle(x-55,218,x,y,x+55,218,0xff672d58.toInt())
    }
    for (side in 0..1) {
        for (i in 0..7) {
            val x = if (side==0) i*13 else 307-i*13
            val y = 118+i*10+(i*11+side*13)%25
            val light = if (side==0) PINK else MINT
            r.fillRect(x,y,14,220-y,INDIGO)
            r.fillRect(x+4,y-13,2,13,INDIGO)
            r.fillRect(x+4,y-14,2,2,light)
            r.fillRect(x+7,y+5,2,3,light)
        }
    }
    r.fillRect(0,201,320,39,NIGHT)
    for (i in 0..25) {
        val y = 201+i*29%35
        val x = (i*83+menuTick/6)%304
        r.fillRect(x,y,5+i%11,1,if (x<160) 0xff552347.toInt() else 0xff503629.toInt())
    }
    for (i in wordmark.indices) {
        val x = 52 + i*28
        r.drawText(wordmark[i],x,84,INDIGO,4)
        r.drawText(wordmark[i],x,81,PALE,4)
    }
    if (runOver) {
        r.center("GAME OVER",123,PINK,2)
        r.center("HARD RUN   ONE LIFE",145,PALE)
        r.runClock(runTicks,137,160)
        for (i in 0 until Atlas.ZONES) {
            val x = 110+i*20
            if (world.cells[world.lairs[i]].boss) r.fillRect(x-2,177,5,3,VIOLET)
            else r.star(x,178,6,Atlas.colors[i])
        }
        r.center(if (keyboardHints) "SPACE TO RETURN" else "A TO RETURN",191,MINT)
        r.drawText("SEED",123,210,VIOLET,1)
        r.hexSeed(seed,157,210,PALE)
        return
    }
    r.fillRect(63,126,194,77,INK)
    r.center("BEGIN",133,if (titleRow == 0) MINT else LILAC,2)
    val color = if (seedFocus) GOLD else LILAC
    r.drawText("SEED",122,160,color,1)
    r.hexSeed(seed,157,160,color)
    if (seedFocus && seedDigit >= 0) r.fillRect(157+7*seedDigit,170,5,1,GOLD)
    r.drawText("MODE",96,184,if (titleRow == 2) GOLD else LILAC,1)
    r.drawText("CHILL",140,184,if (hard) VIOLET else MINT,1)
    r.drawText("HARD",194,184,if (hard) PINK else VIOLET,1)
    r.fillRect(if (hard) 194 else 140,194,if (hard) 23 else 29,1,if (hard) PINK else MINT)
    val y = when (titleRow) { 0 -> 139; 1 -> 163; else -> 187 }
    r.star(75,y,4,if (titleRow == 0) MINT else GOLD)
    r.star(245,y,4,if (titleRow == 0) MINT else GOLD)
    r.center(if (hard) "TOUGHER FOES   ONE LIFE" else "CHECKPOINTS ENABLED",216,PALE)
}
