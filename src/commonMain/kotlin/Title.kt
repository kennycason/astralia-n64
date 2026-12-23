package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

private val hex = arrayOf("0","1","2","3","4","5","6","7","8","9","A","B","C","D","E","F")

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
    r.center("BEGIN",139,if (seedFocus) LILAC else MINT,2)
    val color = if (seedFocus) GOLD else LILAC
    r.drawText("SEED",122,171,color,1)
    r.hexSeed(seed,157,171,color)
    if (seedFocus && seedDigit >= 0) r.fillRect(157+7*seedDigit,181,5,1,GOLD)
    val y = if (seedFocus) 174 else 145
    val d = (if (seedFocus) 51 else 43) + abs((menuTick and 63)-32)/10
    val accent = if (seedFocus) GOLD else MINT
    r.star(160-d,y,4,accent)
    r.star(160+d,y,4,accent)
}
