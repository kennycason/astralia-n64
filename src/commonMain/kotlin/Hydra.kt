package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

/** The three crowns shield Iris. All positions are shared by aim, hits and drawing. */
internal class Hydra {
    companion object {
        const val CORE = 3
        const val CROWN_HP = 60
        const val CORE_HP = 144
        const val LIFE = 3*CROWN_HP+CORE_HP
    }

    val x = IntArray(3)
    val y = IntArray(3)
    val hp = IntArray(3)
    val flash = IntArray(3)
    val windup = IntArray(3)
    val exposed get() = hp[0]+hp[1]+hp[2] == 0

    var crownLife = CROWN_HP
        private set
    private var eclipse = false
    private var singer = -1
    private var beat = 0

    fun reset(hard: Boolean = false) {
        singer = -1
        beat = 0
        eclipse = false
        crownLife = if (hard) CROWN_HP+CROWN_HP/5 else CROWN_HP
        hp.fill(crownLife)
        flash.fill(0)
        windup.fill(0)
    }

    fun update(p: Patterns, c: Chunk, body: Runner) {
        val t = p.patternTick
        if (exposed) {
            // Re-aim the second fan after the first dodge. Both spreads
            // finish before the ground attack, leaving its full warning.
            when (beat) {
                in 4..33 -> p.windup = beat-3
                34 -> p.fan(body,1)
                in 35..55 -> p.windup = beat-34
                56 -> {
                    p.fan(body,1)
                    p.recover()
                }
                58 -> p.special(if (eclipse) GuardianAttack.ECLIPSE else GuardianAttack.AFTERSHOCK,c,body.x)
                127 -> p.recover()
                139 -> if (eclipse) p.beam(c,false,c.y+49) else p.beam(c,true,body.x)
                199 -> {
                    eclipse = !eclipse
                    p.recover()
                }
            }
            beat = (beat+1)%200
            return
        }
        // One crown takes the lead at a time. A broken crown loses its turn.
        if (beat == 0) {
            do { singer = (singer+1)%3 } while (hp[singer] == 0)
            if (singer == 1) p.beam(c,true,body.x)
        }
        for (i in 0..2) {
            if (hp[i] == 0) continue
            windup[i] = if (i == singer && beat < Laser.WARNING) 30*(beat+1)/Laser.WARNING else 0
            x[i] = p.x + (i-1)*65 + p.drift(t+i*42,5)/16
            y[i] = p.y + (if (i == 1) 91 else 59) + p.drift(t+i*36,4)/20 + windup[i]/3
            if (i != singer || beat != Laser.WARNING) continue
            // Frost can keep a full arch aloft until the next crown sings.
            // Finish its turn before releasing another five-shot pattern.
            for (shot in p.petals) shot.life = 0
            when (i) {
                0 -> p.fan(body,2,x[i],y[i])
                2 -> for (j in -2..2)
                    p.emit(x[i],y[i],j*166+(body.x-x[i]).coerceIn(-174,174),305-abs(j)*32,-12)
            }
        }
        if (beat == 77) p.recover()
        beat = (beat+1)%78
    }

    // CORE is shielded while any crown lives. Excess damage cannot jump
    // from a dying head into the next one.
    fun damage(part: Int, amount: Int): Int {
        if (part == CORE) return if (exposed) amount else 0
        val hit = minOf(hp[part],amount)
        hp[part] -= hit
        if (hp[part] == 0) windup[part] = 0
        flash[part] = if (hp[part] == 0) 28 else 6
        if (exposed) beat = 0
        return hit
    }

    fun partAt(p: Patterns, u: Int, v: Int, rx: Int, ry: Int): Int {
        for (i in 0..2) {
            if (hp[i] > 0 && abs(u-x[i]) <= 21+rx && abs(v-y[i]) <= 20+ry) return i
        }
        if (exposed && abs(u-p.x) <= 30+rx && abs(v-p.y) <= 30+ry) return CORE
        return -1
    }

    fun firstLiving(): Int {
        for (i in 0..2) if (hp[i] > 0) return i
        return CORE
    }
}

private val crownLight = intArrayOf(PINK, MINT, GOLD)

internal fun Astralia.drawHydra(r: RenderContext) {
    val h = fight.hydra
    val l = 160-cameraX
    val f = 120+cameraY
    val x = fight.x
    val y = fight.y
    // Repeated overlapping scales form three articulated necks. Move the
    // bend, keeping each end fixed to the crown and shared root.
    for (i in 0..2) {
        val u = h.x[i]
        val v = h.y[i]
        if (h.hp[i] == 0) {
            if (h.flash[i] > 0) {
                val radius = 28-h.flash[i]
                for (j in 0..31 step 4) {
                    r.fillRect(l+u+wave[j]*radius/128,f-v+wave[(j+8) and 31]*radius/128-radius,3,3,crownLight[i])
                }
            }
            continue
        }
        val sway = wave[(tick/5+i*7) and 31]/25
        for (j in 1..4) {
            val a = x+(u-x)*j/5+(sway+(i-1)*15)*j*(5-j)/6
            val b = y+(v-y)*j/5
            if (r.supportsWorld3D) window.mesh(r,WorldArt.SCALE,a,b,-18+j*2,scale=1060-j*43)
            else r.fillRect(l+a-9,f-b-10,19,21,0xff934a77.toInt())
        }
        val charge = h.windup[i]
        val tint = if (h.flash[i] > 0) PALE else crownLight[i]
        if (r.supportsWorld3D) {
            window.mesh(r,WorldArt.HYDRA,u,v,0,scale=1000+charge*6+if (h.flash[i] > 0) 130 else 0)
        } else {
            r.drawTriangle(l+u-29,f-v-30,l+u+29,f-v-30,l+u,f-v+27,tint)
            r.fillRect(l+u-15,f-v-10,30,21,INK)
        }
        val pupil = (body.x-u).coerceIn(-60,60)/20
        r.fillRect(l+u-9,f-v-6,19,8,tint)
        r.fillRect(l+u+pupil-2,f-v-7,5,10,INK)
        // Each head has a separate health strip and a contracting tell.
        r.fillRect(l+u-11,f-v-32,22,4,INK)
        r.fillRect(l+u-10,f-v-31,(h.hp[i]*20+h.crownLife-1)/h.crownLife,2,tint)
        if (charge > 0) for (j in 0..31 step 4) {
            val d = 38-charge
            r.fillRect(l+u+wave[j]*d/256-1,f-v+wave[(j+8) and 31]*d/256-1,3,3,tint)
        }
    }
    val cx = x+l
    val cy = f-y
    if (r.supportsWorld3D) {
        window.mesh(r,WorldArt.SCALE,x,y,-3,scale=if (h.exposed) 2300 else 1970)
    } else r.fillRect(cx-29,cy-29,58,58,0xff793851.toInt())
    if (h.exposed) {
        r.drawTriangle(cx-19,cy,cx,cy-12,cx+19,cy,PALE)
        r.drawTriangle(cx-19,cy,cx,cy+12,cx+19,cy,PINK)
        r.fillRect(cx-4,cy-10,8,20,INK)
        r.fillRect(cx-1,cy-3,3,6,GOLD)
    } else for (i in 0..2) {
        val u = cx+12*(i-1)
        r.fillRect(u-3,cy-5,7,10,if (h.hp[i] > 0) crownLight[i] else INK)
    }
}
