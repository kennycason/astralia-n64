package game.astra

import com.kengine.render.RenderAssetId
import com.kengine.render.RenderContext
import kotlin.math.abs

private val dawnHair = RenderAssetId.sprite("dawn")
private const val SILK = 0xff4349ff.toInt()
private const val PLATE = 0xff783739.toInt()
private const val EDGE = 0xffdb7b77.toInt()
private const val INDIGO_MAIL = 0xff4c2526.toInt()

// One articulated profile for the expedition and the ridge at dawn. The
// local origin is the sash. Positive x faces forward, positive y points down.
// Reuse the transform on every limb, including the boots during a somersault.
internal class Pilgrim {
    private var x = 0
    private var y = 0
    private var facing = 1
    private var cosine = 256
    private var sine = 0
    private var plate = PLATE
    private var edge = EDGE

    private fun u(a: Int, b: Int) = x+facing*((a*cosine-b*sine+128) shr 8)
    private fun v(a: Int, b: Int) = y+((a*sine+b*cosine+128) shr 8)

    private fun RenderContext.tri(a: Int, b: Int, c: Int, d: Int, e: Int, f: Int, color: Int) {
        drawTriangle(u(a,b),v(a,b),u(c,d),v(c,d),u(e,f),v(e,f),color)
    }

    private fun RenderContext.box(a: Int, b: Int, w: Int, h: Int, color: Int) {
        if (sine == 0 && cosine == 256) {
            fillRect(x+if (facing > 0) a else -a-w,y+b,w,h,color)
        } else {
            tri(a,b,a+w,b,a,b+h,color)
            tri(a+w,b,a+w,b+h,a,b+h,color)
        }
    }

    fun draw(
        r: RenderContext, center: Int, feet: Int, direction: Int, tick: Int,
        body: Runner? = null, aim: Aim? = null, recoil: Int = 0,
        flash: Boolean = false, collapse: Int = 0
    ) {
        val pose = body?.pose(aim != null) ?: Art.IDLE
        val roll = pose == Art.TUCK
        val bursting = body != null && body.burst > 0
        val slide = pose == WorldArt.SLIDE
        val low = pose == Art.KNEEL || slide
        val run = pose in Art.RUN.firstMeshId until Art.RUN.firstMeshId+Art.RUN.frameCount
        val walk = pose in Art.WALK.firstMeshId until Art.WALK.firstMeshId+Art.WALK.frameCount
        val distance = body?.stridePixels ?: 0
        val stride = if (walk) distance and 31 else distance shr 1
        val bob = abs(wave[(stride+10) and 31])
        val waist = when {
            roll -> 19
            slide -> 6
            low -> 8
            pose == Art.LAND -> 12
            pose == Art.BRAKE -> 14
            run -> 15+bob/96
            walk -> 17+bob/180
            else -> 18
        }
        val lean = when {
            slide -> -5
            low -> 3
            roll -> 2
            run -> if (body != null && body.boosted) 7 else 5
            walk -> 2
            pose == Art.BRAKE -> -5
            pose == Art.LAND -> 4
            pose == Art.RISE -> 2
            pose == Art.DESCEND -> -1
            else -> 0
        }
        // Tip the crest out of the gauntlet's path for overhead shots.
        val tilt = if (aim == null) 0 else ((aim.y-96)/28).coerceIn(0,3)
        val head = lean-(lean+4)*tilt/3
        val angle = when {
            !roll || body == null -> 0
            bursting -> (tick*76 shr 5) and 31
            else -> body.spin shr 5
        }
        // The tucked limbs already compact the silhouette. Only shrink for a burst.
        val scale = (if (bursting) 218 else 256)-collapse*12
        facing = direction
        x = center
        y = feet-waist
        sine = wave[angle]*scale/256
        cosine = wave[(angle+8) and 31]*scale/256
        plate = if (flash) EDGE else PLATE
        edge = if (flash) PALE else EDGE

        val breath = if (pose == Art.IDLE && wave[(tick/4) and 31] > 140) 1 else 0
        val brow = when {
            roll -> -9
            low -> -11
            pose == Art.LAND -> -14
            else -> -16-breath
        }
        val neck = brow+8
        r.streamers(head,neck,tick,pose,run,walk)
        val swing = when {
            run -> wave[(stride+11) and 31]/32
            walk -> wave[(stride+8) and 31]/52
            else -> 0
        }
        if ((run || walk) && aim == null) {
            val hand = lean+2+swing
            r.link(lean,neck+3,hand,-abs(swing)/2,2,INDIGO_MAIL)
            r.box(hand-2,-abs(swing)/2-2,4,4,plate)
        }
        // The rear leg passes behind the sash and the front leg.
        when {
            roll -> {
                r.leg(-1,-8,3,-3,11)
                r.leg(1,10,-3,8,8)
            }
            slide -> {
                r.leg(-1,1,2,-8,waist)
                r.leg(1,10,1,18,waist)
            }
            low || pose == Art.LAND -> {
                r.leg(-1,-2,waist-3,-10,waist)
                r.leg(1,9,0,8,waist)
            }
            pose == Art.BRAKE -> {
                r.leg(-1,-3,6,-6,waist)
                r.leg(1,9,4,14,waist)
            }
            pose == Art.RISE -> {
                r.leg(-1,-3,7,-9,17)
                r.leg(1,9,0,6,10)
            }
            pose == Art.DESCEND -> {
                r.leg(-1,-6,5,-10,12)
                r.leg(1,6,7,6,waist)
            }
            walk || run -> {
                r.stride(-1,(stride+16) and 31,waist,run)
                r.stride(1,stride,waist,run)
            }
            else -> {
                r.leg(-1,-4,8,-5,waist)
                r.leg(1,4,8,4,waist)
            }
        }
        r.sword(if (roll) -15 else -24,if (low || run) -3 else -6)
        r.armor(head,neck,slide)
        r.helmet(head,brow,low || roll,tilt)
        val palm = if (body == null) 0 else waist-body.palmHeight
        r.arm(head,neck,aim,recoil,swing,palm,roll,walk || run)
    }

    // Rear view at dawn. Both hands lift the helm, then the right carries it
    // down by the rim. The scarf and hair trail the same westward breeze.
    fun unmask(r: RenderContext, center: Int, feet: Int, age: Int) {
        x = center
        y = feet-18
        facing = 1
        cosine = 256
        sine = 0
        plate = PLATE
        edge = EDGE
        val reach = minOf(30,age)
        val lift = (age-30).coerceIn(0,30)
        val carry = (age-60).coerceIn(0,26)
        val drop = (age-86).coerceIn(0,40)
        val hx = carry*17/26-drop/10
        val hy = -16-lift/3+carry/5+drop*26/40
        r.streamers(0,-8,age+84,Art.IDLE,false,false)
        r.leg(-1,-4,9,-5,18)
        r.leg(1,4,9,5,18)
        r.armor(0,-8,false)
        r.box(-6,-9,12,2,SILK)
        for (side in -1..1 step 2) {
            val handX = if (side > 0 && age >= 60) 7+carry/4-drop/12 else side*7
            val handY = if (side < 0 && age >= 60) minOf(3,-20+(age-60)*2/3)
                else 3-reach*15/30-lift/3+carry/5+drop/2
            val elbowX = side*(9+minOf(3,(3-handY)/4))
            val elbowY = (handY-5)/2
            r.link(side*5,-6,elbowX,elbowY,2,INDIGO_MAIL)
            r.link(elbowX,elbowY,handX,handY,2,PLATE)
            r.box(side*6-3,-8,6,4,PLATE)
            r.box(side*6-3,-8,6,1,EDGE)
            r.box(side*6-3,-5,6,1,GOLD)
            r.box(handX-2,handY-2,4,4,MINT)
        }
        if (age >= 35) {
            val frame = if (age < 63) (age-35)/7 else 4+((age-63)/10 and 7)
            r.drawSprite(dawnHair,x-23,y-20,36,32,frame=frame)
        }
        if (age >= 95) r.helmet(hx,hy,false,0)
        else {
            r.box(hx-7,hy-2,14,10,INK)
            r.tri(hx-9,hy+5,hx,hy-6,hx+9,hy+5,PLATE)
            for (side in -1..1 step 2) {
                r.tri(hx,hy,hx+side*9,hy-9,hx+side*6,hy+1,if (side < 0) PALE else GOLD)
                r.box(hx+side*5-1,hy+3,2,2,GOLD)
            }
            r.box(hx-7,hy+6,14,1,EDGE)
        }
    }

    private fun RenderContext.streamers(a: Int, b: Int, t: Int, pose: Int, run: Boolean, walk: Boolean) {
        val wind = run || pose == WorldArt.SLIDE || pose == Art.TUCK
        val phase = (if (wind) t else if (walk) t/2 else t/3) and 31
        val mid = b-3+wave[phase]/110
        val drop = when (pose) {
            Art.RISE -> 9
            Art.DESCEND -> -11
            Art.TUCK -> 10
            WorldArt.SLIDE -> -8
            else -> if (wind) -5 else 0
        }
        val tip = b+drop+wave[(phase+24) and 31]/85
        val end = a-if (pose == Art.TUCK) 17 else if (wind) 38 else 29
        val bend = (end+a)/2
        // The narrower tail catches up a few ticks after each fold.
        val tail = b+drop+(if (wind) 6 else 11)+wave[(phase+18) and 31]/80
        val fold = (tail+b)/2
        tri(a,b-2,a,b+1,bend,fold+2,PINK)
        tri(a,b-2,bend,fold+2,bend,fold-2,PINK)
        tri(bend,fold-2,bend,fold+2,end+4,tail,PINK)
        tri(a,b+1,bend,mid-2,bend-2,mid+4,SILK)
        tri(bend,mid-2,bend-2,mid+4,end,tip,SILK)
        tri(bend,mid-2,a-2,b-1,a,b+1,SILK)
        tri(bend,mid-2,end,tip,bend+5,mid,PINK)
    }

    private fun RenderContext.sword(end: Int, tip: Int) {
        link(end,tip,3,1,2,INK)
        tri(end,tip-1,end,tip+1,-3,0,MINT)
        box(end-1,tip-1,2,2,GOLD)
    }

    private fun RenderContext.armor(a: Int, neck: Int, slide: Boolean) {
        tri(-5,2,a-6,neck-1,a+5,neck-1,INK)
        tri(a+5,neck-1,5,2,-5,2,INK)
        val hem = if (slide) 4 else 7
        tri(-6,1,5,1,-8,hem,plate)
        tri(5,1,-8,hem,7,5,INDIGO_MAIL)
        tri(-6,1,-8,hem,-4,2,edge)
        box(-5,-1,11,2,SILK)
        box(0,-1,3,2,GOLD)
    }

    // During stance the foot travels back at ground speed. On the return
    // stroke the heel clears the floor and the knee leads the next step.
    private fun RenderContext.stride(side: Int, phase: Int, waist: Int, run: Boolean) {
        val step = when {
            !run -> abs(phase-16)-8
            phase <= 12 -> 12-phase*2
            phase < 18 -> -12
            else -> (phase-18)*24/14-12
        }
        val lift = if (run) wave[maxOf(0,phase-12)*16/20]*8/256
            else wave[maxOf(0,phase-16)]*5/256
        val knee = step/2+2+lift*maxOf(0,phase-16)/11
        leg(side,knee,waist/2-lift/2,step,waist-lift)
    }

    // Offset both ends of a segment along its short axis. This keeps
    // a bent elbow or a horizontal shin solid at native resolution.
    private fun RenderContext.link(a: Int, b: Int, c: Int, d: Int, radius: Int, color: Int) {
        val horizontal = abs(c-a) > abs(d-b)
        val dx = if (horizontal) 0 else radius
        val dy = if (horizontal) radius else 0
        tri(a-dx,b-dy,a+dx,b+dy,c-dx,d-dy,color)
        tri(c-dx,d-dy,c+dx,d+dy,a+dx,b+dy,color)
    }

    private fun RenderContext.leg(side: Int, kneeX: Int, kneeY: Int, bootX: Int, sole: Int) {
        val cloth = if (side < 0) INDIGO_MAIL else INK
        link(side*3,1,kneeX,kneeY,3,cloth)
        link(kneeX,kneeY,bootX,sole-3,2,cloth)
        box(kneeX-2,kneeY-1,5,3,cloth)
        box(bootX-2,sole-5,5,5,INK)
        box(bootX-1,sole-6,2,3,MINT)
        box(bootX-2,sole-1,6,1,GOLD)
    }

    private fun RenderContext.arm(
        a: Int, neck: Int, aim: Aim?, kick: Int, swing: Int, palm: Int, roll: Boolean, moving: Boolean
    ) {
        val shoulder = neck+2
        val reach = 16-kick
        val up = aim != null && aim.y > 140
        val handX = when {
            aim != null -> maxOf(7,abs(aim.x)*reach/256)
            roll -> 7
            moving -> a+2-swing*5/4
            else -> a+7
        }
        val handY = when {
            aim != null -> palm-aim.y*reach/256
            roll -> 4
            moving -> if (swing > 0) 1-swing/3 else 1+swing*3/4
            else -> 0
        }
        val elbow = when {
            up -> maxOf(9,handX)
            aim != null -> maxOf(8,(a+handX)/2)
            moving -> a-4-swing/2
            else -> a+3
        }
        val bend = if (aim == null) 1 else (shoulder+handY)/2+2
        link(a,shoulder,elbow,bend,2,INDIGO_MAIL)
        link(elbow,bend,handX,handY,2,plate)
        tri(elbow-1,bend,elbow+1,bend-2,handX,handY-1,edge)
        box(handX-2,handY-2,4,4,if (kick > 0 && aim != null) PALE else MINT)
        // The shoulder stays mounted below the scarf while the wrist aims.
        box(a-5,shoulder,8,4,plate)
        box(a-5,shoulder,7,1,edge)
        box(a-5,shoulder+3,8,1,GOLD)
    }

    private fun RenderContext.helmet(a: Int, b: Int, compact: Boolean, tilt: Int) {
        box(a-6,b-2,12,10,INK)
        tri(a-9,b+6,a-1,b-6,a+9,b,plate)
        tri(a-6,b+2,a-1,b-5,a-2,b-1,edge)
        val height = if (compact) 6 else 9
        tri(a+2,b-1,a-4-tilt,b-height+1,a+4,b-3,PALE)
        tri(a+2,b-1,a+10-tilt,b-height,a+6,b-2,GOLD)
        tri(a,b+2,a+7,b+1-tilt/2,a+4,b+5,MINT)
        box(a+1,b+2,5,1,MINT)
        box(a+4,b+2-tilt/2,2,1,PALE)
        box(a-4,b+2,2,2,GOLD)
        box(a-6,b+7,12,2,SILK)
    }
}
