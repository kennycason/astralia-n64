package game.astralia

import com.kengine.render.RenderContext

private const val SILK = 0xff4349ff.toInt()
private const val PLATE = 0xff783739.toInt()
private const val EDGE = 0xffdb7b77.toInt()

// Profile for the flat host and the overlook at dawn. Mirror around the
// boots so the blade, scarf, crest and firing wrist all change sides together.
internal fun RenderContext.pilgrim(x: Int, y: Int, d: Int, h: Int, t: Int, step: Int, fire: Boolean) {
    val brow = y-h+4
    val shoulder = brow+9
    val waist = y-h/2+1
    val tail = shoulder+wave[(t/3) and 31]/75
    drawTriangle(x-3*d,shoulder,x-15*d,tail-5,x-28*d,tail+1,SILK)
    drawTriangle(x,shoulder-3,x,shoulder+1,x-23*d,tail+6,PINK)
    drawTriangle(x-3*d,shoulder-3,x-16*d,tail-5,x-13*d,tail,SILK)
    for (s in -1..1 step 2) {
        val foot = x+s*(3+step)
        drawTriangle(x-5,waist,x+5,waist,foot,y,INK)
        fillRect(foot-2,y-6,5,6,INK)
        fillRect(foot-2+d,y-1,6,1,GOLD)
        fillRect(foot-1,y-6,2,3,MINT)
    }
    drawTriangle(x-23*d,waist-7,x,waist-2,x,waist+1,INK)
    drawTriangle(x-23*d,waist-7,x-4*d,waist-1,x-4*d,waist,MINT)
    fillRect(x-5,shoulder-2,10,waist-shoulder+7,INK)
    fillRect(x-5,waist-1,10,2,SILK)
    fillRect(x-1,waist-1,3,2,GOLD)
    drawTriangle(x-7*d,waist+6,x-4*d,waist+1,x+6*d,waist+3,PLATE)
    val fist = x+d*(if (fire) 13 else 6)
    val palm = if (fire) shoulder+3 else waist
    drawTriangle(x-3,shoulder,x+3,shoulder,fist,palm+2,PLATE)
    fillRect(fist-2,palm-2,4,4,MINT)
    fillRect(x-5,shoulder,7,4,PLATE)
    fillRect(x-5,shoulder+3,7,1,GOLD)
    fillRect(x-6,brow-2,12,10,INK)
    drawTriangle(x-9*d,brow+6,x-d,brow-6,x+9*d,brow,PLATE)
    drawTriangle(x-6*d,brow+2,x-d,brow-5,x-2*d,brow-1,EDGE)
    drawTriangle(x+2*d,brow-1,x-4*d,brow-8,x+4*d,brow-3,PALE)
    drawTriangle(x+2*d,brow-1,x+10*d,brow-9,x+6*d,brow-2,GOLD)
    drawTriangle(x,brow+2,x+7*d,brow+1,x+4*d,brow+5,MINT)
    fillRect(x-3*d-1,brow+2,2,2,GOLD)
    fillRect(x-6,brow+7,12,2,SILK)
}
