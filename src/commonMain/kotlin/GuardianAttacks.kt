package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.drawStar
import kotlin.math.abs

internal enum class GuardianAttack(val cue: String, val windup: Int, val duration: Int) {
    GEYSERS("DODGE THE GEYSERS",35,23),
    FAULT("JUMP THE SHOCKWAVE",28,42),
    SPORES("LEAVE THE SPORE BEDS",38,24),
    ICE("WATCH THE CEILING",37,25),
    AFTERSHOCK("JUMP THE RING",37,32),
    SURF("JUMP THE WAVE",32,38),
    ANTLERS("DUCK THE ANTLERS",33,36),
    CANOPY("DUCK THE CANOPY",36,26),
    CHIMES("JUMP THE CHIMES",33,30),
    ECLIPSE("FIND THE GAP",41,26)
}

internal class GuardianHazard {
    var attack: GuardianAttack? = null
        private set
    var age = 0
        private set
    private var left = 0
    private var deck = 0
    private var origin = 0
    private var lanes = 0
    private val inward get() = if (origin < left+320) 1 else -1
    private val gap get() = origin+inward*54
    val live get() = age >= (attack?.windup ?: Int.MAX_VALUE)

    fun start(kind: GuardianAttack, room: Chunk, x: Int, dense: Boolean) {
        attack = kind
        age = 0
        left = room.x
        deck = room.y+16
        lanes = when (kind) {
            GuardianAttack.SURF -> 1
            GuardianAttack.GEYSERS, GuardianAttack.SPORES, GuardianAttack.ICE -> if (dense) 3 else 2
            else -> 2
        }
        origin = x.coerceIn(left+34,left+606)
    }

    fun sidestepX(): Int = if (attack == GuardianAttack.ECLIPSE) gap
        else origin+if (origin-left <= 110) 51 else -51

    fun clear() { attack = null }

    fun step() {
        val kind = attack ?: return
        if (++age >= kind.windup+kind.duration) clear()
    }

    private fun laneX(kind: GuardianAttack, i: Int, elapsed: Int): Int {
        if (kind == GuardianAttack.SURF) return origin+inward*(126-elapsed*9)
        if (kind == GuardianAttack.CHIMES) return origin+(if (i == 0) -1 else 1)*(140-elapsed*10)
        if (kind == GuardianAttack.FAULT || kind == GuardianAttack.AFTERSHOCK || kind == GuardianAttack.ANTLERS) {
            val speed = if (kind == GuardianAttack.FAULT) 8 else 11
            return origin+(if (i == 0) -1 else 1)*(8+elapsed*speed)
        }
        val spread = if (kind == GuardianAttack.ICE) 114 else if (kind == GuardianAttack.SPORES) 80 else 112
        return origin+inward*i*spread
    }

    private fun width(kind: GuardianAttack) = when (kind) {
        GuardianAttack.GEYSERS -> 22
        GuardianAttack.FAULT, GuardianAttack.AFTERSHOCK -> 13
        GuardianAttack.SPORES -> 25
        GuardianAttack.ICE -> 18
        GuardianAttack.SURF -> 28
        GuardianAttack.CHIMES, GuardianAttack.ANTLERS -> 16
        GuardianAttack.CANOPY, GuardianAttack.ECLIPSE -> 0 // Curtains span the arena.
    }

    private fun low(kind: GuardianAttack, elapsed: Int) = when (kind) {
        GuardianAttack.ICE -> 180-elapsed*8
        GuardianAttack.ANTLERS -> 29
        GuardianAttack.CANOPY -> maxOf(29,192-elapsed*13)
        GuardianAttack.ECLIPSE -> maxOf(0,192-elapsed*16)
        else -> 0
    }

    private fun high(kind: GuardianAttack, elapsed: Int) = when (kind) {
        GuardianAttack.GEYSERS -> minOf(144,30+elapsed*12,(23-elapsed)*15+14)
        GuardianAttack.FAULT -> 25
        GuardianAttack.SPORES -> minOf(86,26+elapsed*5)
        GuardianAttack.ICE -> low(kind,elapsed)+28
        GuardianAttack.AFTERSHOCK -> 35
        GuardianAttack.SURF -> 54
        GuardianAttack.ANTLERS -> 52
        GuardianAttack.CHIMES -> 31
        GuardianAttack.CANOPY, GuardianAttack.ECLIPSE -> 208
    }

    fun hits(body: Runner): Boolean {
        val kind = attack ?: return false
        if (!live) return false
        val elapsed = age-kind.windup
        val base = deck+low(kind,elapsed)
        val tip = deck+high(kind,elapsed)
        if (body.y >= tip || body.y+body.height <= base) return false
        if (kind == GuardianAttack.CANOPY) return true
        if (kind == GuardianAttack.ECLIPSE) return abs(body.x-gap)+Runner.RADIUS > 34
        val reach = when (kind) {
            GuardianAttack.ICE -> width(kind)*(minOf(tip,body.y+body.height)-base)/(tip-base)
            GuardianAttack.CHIMES, GuardianAttack.ANTLERS -> width(kind)
            else -> width(kind)*(tip-maxOf(base,body.y))/(tip-base)
        }
        for (i in 0 until lanes) {
            val x = laneX(kind,i,elapsed)
            if (x in left+8..left+632 && abs(x-body.x) < reach+Runner.RADIUS) return true
        }
        return false
    }

    fun draw(r: RenderContext, cx: Int, cy: Int) {
        val kind = attack ?: return
        val color = when (kind) {
            GuardianAttack.GEYSERS -> MINT
            GuardianAttack.FAULT -> GOLD
            GuardianAttack.SPORES -> 0xff6effa6.toInt()
            GuardianAttack.ICE -> 0xffffbd83.toInt()
            GuardianAttack.AFTERSHOCK, GuardianAttack.ECLIPSE -> PINK
            GuardianAttack.SURF -> MINT
            GuardianAttack.ANTLERS -> GOLD
            GuardianAttack.CHIMES -> 0xffffbd83.toInt()
            GuardianAttack.CANOPY -> 0xff6effa6.toInt()
        }
        val elapsed = (age-kind.windup).coerceAtLeast(0)
        val floor = cy+120-deck
        if (kind == GuardianAttack.CANOPY || kind == GuardianAttack.ECLIPSE) {
            curtain(r,kind,elapsed,cx,floor,color)
            return
        }
        val w = width(kind)
        // Always show the approach even when the wave starts offscreen.
        if (!live && (kind == GuardianAttack.SURF || kind == GuardianAttack.CHIMES)) {
            val center = origin+160-cx
            for (i in 0 until lanes) {
                val d = if (kind == GuardianAttack.SURF) inward else if (i == 0) -1 else 1
                for (j in 1..4) {
                    val u = center+d*(j*26-age%16)
                    r.drawTriangle(u,floor-20,u,floor-8,u-10*d,floor-14,if (age%16 < 8) PALE else color)
                }
            }
        }
        for (i in 0 until lanes) {
            val worldX = laneX(kind,i,elapsed)
            val x = worldX+160-cx
            if (worldX !in left+8..left+632 || x !in -w..320+w) continue
            if (!live) {
                val tint = if (kind.windup-age < 12) PINK else color
                if (kind == GuardianAttack.ANTLERS) {
                    val d = if (i == 0) -1 else 1
                    for (j in 0..9) r.fillRect(x+d*j*18,floor-33,8,2,tint)
                    r.drawTriangle(x-6,floor-51,x+6,floor-51,x,floor-37,PALE)
                    continue
                }
                r.fillRect(x-w,floor-3,w*2,3,tint)
                r.drawTriangle(x-6,floor-4,x+6,floor-4,x,floor-12,tint)
                if (kind == GuardianAttack.ICE) {
                    r.drawTriangle(x-w,cy+120-deck-191,x+w,cy+120-deck-191,x,cy+120-deck-169,tint)
                    for (j in 1..5) r.fillRect(x-1,floor-j*28,3,5,tint)
                }
                continue
            }
            val y0 = floor-low(kind,elapsed)
            val y1 = floor-high(kind,elapsed)
            if (kind == GuardianAttack.ICE) {
                r.drawTriangle(x-w,y1,x+w,y1,x,y0,color)
                r.drawTriangle(x-w/2,y1,x+2,y1,x,y0-3,PALE)
                continue
            }
            if (kind == GuardianAttack.CHIMES) {
                for (d in -1..1 step 2) {
                    r.drawTriangle(x-w,y0-15,x+w,y0-15,x,y0-15+d*15,color)
                    r.drawTriangle(x-9,y0-15,x+9,y0-15,x,y0-15+d*9,INK)
                }
                r.drawStar(x,y0-15,6,PALE)
                continue
            }
            if (kind == GuardianAttack.ANTLERS) {
                val d = if (i == 0) -1 else 1
                r.drawTriangle(x-d*w,y0,x+d*w,y0,x-d*5,y0-8,color)
                for (j in 0..2) {
                    val u = x+d*(j-1)*10
                    val v = if (j == 1) y1 else y1+10
                    r.drawTriangle(u-4,y0,u+4,y0,u+5*d,v,color)
                    r.drawTriangle(u-d*3,y0,u,y0,u+5*d,v,PALE)
                }
                continue
            }
            if (kind == GuardianAttack.SURF) {
                val d = inward
                r.drawTriangle(x-w,y0,x+w,y0,x,y1,color)
                r.drawTriangle(x+d*26,y0,x,y1,x-d*14,y1+6,0xffb87832.toInt())
                r.drawTriangle(x,y1,x-d*17,y1+5,x-d*20,y1+17,PALE)
                r.drawTriangle(x,y1,x-d*14,y1+6,x+d*24,y0,PALE)
                for (j in 0..4) {
                    val u = x+d*(j*7-15)
                    r.fillRect(u,y1+4*j+wave[(elapsed+j*7) and 31]/36,4,3,PALE)
                }
                continue
            }
            r.drawTriangle(x-w,y0,x+w,y0,x,y1,color)
            r.drawTriangle(x-w/2,y0,x+w/2,y0,x-2,y1+3,PALE)
            if (kind == GuardianAttack.SPORES || kind == GuardianAttack.GEYSERS) {
                for (j in 0..5) {
                    val a = (elapsed*2+j*7) and 31
                    r.fillRect(x+wave[a]*w/216-2,y1+(y0-y1)*j/6,4,4,color)
                }
            }
        }
    }

    // A living ceiling leaves room to crouch. Iris instead splits the
    // curtain around a single safe lane. Keep the runner visible through it.
    private fun curtain(r: RenderContext, kind: GuardianAttack, t: Int, cx: Int, floor: Int, color: Int) {
        val split = kind == GuardianAttack.ECLIPSE
        val center = gap+160-cx
        val bottom = floor-if (live) low(kind,t) else if (split) 0 else 29
        val tint = if (live || kind.windup-age < 12) PINK else color
        if (split) {
            r.fillRect(center-34,floor-3,68,3,MINT)
            for (d in -1..1 step 2) {
                val edge = center+d*34
                r.fillRect(edge-1,floor-202,2,199,MINT)
                r.drawTriangle(edge-d*4,floor-23,edge-d*4,floor-11,edge-d*15,floor-17,PALE)
            }
        }
        val offset = left+160-cx
        for (i in 0 until (if (split) 2 else 1)) {
            val a = maxOf(0,if (i == 0) offset+16 else center+34)
            val b = minOf(320,if (split && i == 0) center-34 else offset+624)
            if (b <= a) continue
            if (live) {
                r.fillRect(a,bottom-5,b-a,5,color)
                r.fillRect(a,bottom-2,b-a,2,PALE)
            }
            for (x in a+8..b-8 step 18) {
                if (live) {
                    val y = bottom-5
                    r.drawTriangle(x-7,floor-208,x+7,floor-208,x,y,tint)
                    r.fillRect(x-1,floor-208,2,y-(floor-208),color)
                } else {
                    val v = floor-190+(x+age*3)%32
                    r.drawTriangle(x-6,v,x+6,v,x,v+10,tint)
                    r.fillRect(x-5,bottom-2,10,2,tint)
                }
            }
        }
    }
}
