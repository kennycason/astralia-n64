package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawDecimalRight
import com.kengine.render.drawElapsedTime
import com.kengine.render.drawHex
import com.kengine.render.drawStar
import com.kengine.render.elapsedTimeWidth
import kotlin.math.abs

private const val SEED_ADVANCE = 7

internal fun RenderContext.hexSeed(seed: Int, x: Int, y: Int, color: Int) =
    drawHex(seed,x,y,color,digitCount=Atlas.seedCode.digits,advance=SEED_ADVANCE)

internal fun RenderContext.runClock(ticks: Int, x: Int, y: Int, scale: Int = 1) =
    drawElapsedTime(ticks,x,y,PALE,scale,accentColor=if (scale == 2) GOLD else VIOLET)

internal fun Astra.timerOption(r: RenderContext, x: Int, y: Int, selected: Boolean) {
    r.drawText("SHOW TIMER",x,y,if (selected) GOLD else PALE,1)
    r.drawText("OFF",x+81,y,if (showTimer) VIOLET else PINK,1)
    r.drawText("ON",x+110,y,if (showTimer) MINT else VIOLET,1)
    r.fillRect(if (showTimer) x+110 else x+81,y+10,if (showTimer) 11 else 17,1,if (showTimer) MINT else PINK)
}

internal fun Astra.runRecord(r: RenderContext) {
    val t = endingTick
    r.clear(INK)
    r.verticalGradient(NIGHT,INDIGO)
    for (i in 0..39) {
        val x = (i*137+17)%320
        val y = (i*i*9+17*i+240-t/4)%240
        if (x !in 35..285 || y !in 33..210) r.fillRect(x,y,2,2,VIOLET)
    }
    for (i in 0..5) r.drawStar(100+i*24,38,5+wave[(t/4+i*4) and 31]/100,Atlas.colors[i])
    r.center("GUARDIANS AT REST",58,PALE,2)
    r.fillRect(42,85,236,1,RULE)
    r.drawText("CLEAR TIME",54,100,MINT,1)
    r.drawText("DEATHS",215,100,PINK,1)
    r.runClock(runTicks,54,119,2)
    r.drawDecimalRight(minOf(9999,deaths),261,119,PALE,2)
    r.fillRect(42,151,236,1,RULE)
    r.drawText("SEED",91,168,VIOLET,1)
    r.hexSeed(seed,122,168,PALE)
    r.drawText(if (hard) "HARD" else "CHILL",187,168,if (hard) PINK else MINT)
    r.drawText("GEAR",83,184,MINT,1)
    r.drawDecimalRight(gear.countOneBits()*100/(Gear.COUNT+1),131,184,PALE)
    r.drawText("%",132,184,PALE,1)
    r.drawText("MEMORIES",159,184,VIOLET,1)
    r.drawDecimalRight(memories.countOneBits(),220,184,PALE)
    r.drawText("/6",221,184,PALE,1)
    if (deaths == 0) {
        for (side in -1..1 step 2) {
            val x = 160+side*43
            r.drawTriangle(x,208,x+side*17,201,x+side*8,210,GOLD)
            r.drawTriangle(x,211,x+side*11,211,x+side*4,214,PINK)
            r.drawStar(x,208,5,PALE)
        }
        r.center("DEATHLESS",205,GOLD)
    } else r.center("DAWN APPROACHES",205,GOLD)
    if (t < 20) {
        r.fillRect(0,0,160-8*t,240,PALE)
        r.fillRect(160+8*t,0,160-8*t,240,PALE)
    }
}

private const val INDIGO = 0xff311316.toInt()
private const val NIGHT = 0xff1e0b0c.toInt()
private const val LILAC = 0xfff4c7d9.toInt()
private val wordmark = arrayOf("A","S","T","R","A"," ","6","4")

// The warm and cool halves of the same eclipse meet over the machine valley.
internal fun Astra.front(r: RenderContext) {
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
    r.drawStar(160,45,9+abs((menuTick and 127)-64)/21,GOLD)
    r.drawStar(110,32,3,MINT)
    r.drawStar(214,59,3,PINK)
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
        r.drawText(wordmark[i],x,81,if (i >= 6) GOLD else PALE,4)
    }
    if (runOver) {
        r.center("GAME OVER",123,PINK,2)
        r.center("HARD RUN   ONE LIFE",145,PALE)
        r.runClock(runTicks,160-elapsedTimeWidth(runTicks)/2,160)
        for (i in 0 until Atlas.ZONES) {
            val x = 110+i*20
            if (world.cells[world.lairs[i]].boss) r.fillRect(x-2,177,5,3,VIOLET)
            else r.drawStar(x,178,6,Atlas.colors[i])
        }
        r.center(if (keyboardHints) "SPACE TO RETURN" else "A TO RETURN",191,MINT)
        r.drawText("SEED",123,210,VIOLET,1)
        r.hexSeed(seed,157,210,PALE)
        return
    }
    if (choosingRun) {
        r.fillRect(52,114,216,98,INK)
        val y = if (titleRow == 0) 129 else 195
        r.drawStar(76,y,5,GOLD)
        r.drawStar(244,y,5,GOLD)
        r.center("CONTINUE",123,if (titleRow == 0) MINT else LILAC,2)
        r.center(Atlas.names[save.district],144,Atlas.colors[save.district])
        r.drawText(if (save.hard) "HARD" else "CHILL",75,158,if (save.hard) PINK else MINT,1)
        r.hexSeed(save.seed,119,158,VIOLET)
        r.runClock(save.ticks,174,158)
        r.fillRect(71,177,178,1,RULE)
        r.center("NEW RUN",188,if (titleRow == 1) MINT else LILAC,2)
        r.center(when {
            save.failed -> "SAVE FAILED   TRY AGAIN"
            titleRow == 1 -> "CHOOSE SEED AND MODE"
            save.hard -> "ONE LIFE   RESUME ONCE"
            else -> "RESUME AT CHECKPOINT"
        },219,if (save.failed) PINK else PALE)
        return
    }
    if (confirming) {
        r.fillRect(43,119,234,89,INK)
        r.center(if (save.invalid) "REPLACE UNREADABLE SAVE?" else "REPLACE SAVED RUN?",133,PINK)
        if (save.available) r.hexSeed(save.seed,139,151,PALE)
        if (leaveFocus) r.key("YES",108,181,PINK) else r.drawText("YES",111,181,VIOLET,1)
        if (leaveFocus) r.drawText("NO",195,181,VIOLET,1) else r.key("NO",192,181,MINT)
        r.center(if (keyboardHints) "K   CANCEL" else "B   CANCEL",219,PALE)
        return
    }
    val district = Atlas.startZone(seed)
    val region = Atlas.names[district]
    val first = seedModifier(seed)
    val last = seedSubject(seed)
    val half = (region.length+first.length+last.length+4)*3
    val x = 160-half
    val divider = x+region.length*6+8
    r.fillRect(x-6,112,2*half+12,13,INK)
    r.drawText(region,x,115,Atlas.colors[district],1)
    r.drawStar(divider,118,3,VIOLET)
    r.drawText(first,divider+10,115,GOLD,1)
    r.drawText(last,divider+16+first.length*6,115,GOLD,1)
    r.fillRect(63,126,194,87,INK)
    r.center("NEW RUN",133,if (titleRow == 0) MINT else LILAC,2)
    val color = if (seedFocus) GOLD else LILAC
    r.drawText("SEED",122,160,color,1)
    r.hexSeed(seed,157,160,color)
    if (seedFocus && seedDigit >= 0) r.fillRect(157+SEED_ADVANCE*seedDigit,170,5,1,GOLD)
    r.drawText("MODE",96,179,if (titleRow == 2) GOLD else LILAC,1)
    r.drawText("CHILL",140,179,if (hard) VIOLET else MINT,1)
    r.drawText("HARD",194,179,if (hard) PINK else VIOLET,1)
    r.fillRect(if (hard) 194 else 140,189,if (hard) 23 else 29,1,if (hard) PINK else MINT)
    timerOption(r,96,197,titleRow == 3)
    val y = when (titleRow) { 0 -> 139; 1 -> 163; 2 -> 182; else -> 200 }
    r.drawStar(75,y,4,if (titleRow == 0) MINT else GOLD)
    r.drawStar(245,y,4,if (titleRow == 0) MINT else GOLD)
    r.center(when {
        save.failed -> "SAVE FAILED   TRY AGAIN"
        save.invalid -> "SAVE UNREADABLE   NEW RUN TO REPLACE"
        save.available && titleRow == 0 -> if (keyboardHints) "K   BACK TO CONTINUE" else "B   BACK TO CONTINUE"
        seedFocus && streamed -> "LEFT RIGHT   DIGIT      Z R   CHANGE"
        titleRow == 3 -> "RUN TIME ALWAYS ON PAUSE MAP"
        hard && save.enabled -> "ONE LIFE   SAVE AND QUIT ONLY"
        hard -> "TOUGHER FOES   ONE LIFE"
        save.enabled -> "AUTOSAVE   CHECKPOINTS ENABLED"
        else -> "CHECKPOINTS ENABLED"
    },219,PALE)
}
