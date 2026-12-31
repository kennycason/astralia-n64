package game.astra

import com.kengine.render.RenderContext

// Only the distant horizon scrolls at a fraction of walking speed. Repeat
// a 480px skyline so it keeps moving in the same direction across rooms.
internal fun Astra.panorama(r: RenderContext) {
    val c = backdrop
    if (c.interior) {
        // Four identical open bays frame the district sky. Wrap by one
        // bay at a time, well outside both edges of the visible area.
        val shift = 60-cameraX/4%120
        if (r.supportsWorld3D) window.anchored(r,WorldArt.GALLERY,cameraX+shift,cameraY,180)
        else r.gallery(160+shift)
        return
    }
    val landscape = when {
        c.zone == 1 || c.room == 0 && c.row == world.cells[world.coast].row -> WorldArt.COAST
        c.room == 0 || c.kind == Place.CITY || c.kind == Place.TERRACE -> WorldArt.CITY
        else -> return
    }
    val scroll = cameraX/3
    val y = cameraY-54
    for (i in 0..1) {
        val x = cameraX-scroll%480+480*i
        if (x < cameraX-408 || x > cameraX+408) continue
        if (r.supportsWorld3D) window.anchored(r,landscape,x,y,150)
        else r.skyline(x-cameraX+160,landscape == WorldArt.COAST)
    }
}

private fun RenderContext.gallery(center: Int) {
    val stone = 0xff321926.toInt()
    val edge = 0xff69415e.toInt()
    fillRect(0,0,320,29,stone)
    fillRect(0,197,320,43,stone)
    fillRect(0,197,320,2,edge)
    for (i in -2..2) {
        val x = center+i*120
        if (x !in -60..380) continue
        drawTriangle(x-60,28,x,28,x,84,stone)
        drawTriangle(x,28,x+60,28,x,84,stone)
        fillRect(x-7,40,14,160,stone)
        fillRect(x-5,77,2,113,edge)
        fillRect(x-12,74,24,3,edge)
        fillRect(x-10,186,20,3,edge)
    }
}

private fun RenderContext.skyline(x: Int, coast: Boolean) {
    val shade = if (coast) 0xff46221b.toInt() else 0xff32172a.toInt()
    for (j in -4..4) {
        val u = x+54*j
        if (u !in -52..372) continue
        val h = 123+(j+4)*41%52
        if (coast) {
            drawTriangle(u-48,200,u+12,h,u+44,200,shade)
            drawTriangle(u+12,h,u+44,200,u+20,200,0xff583722.toInt())
            fillRect(u-27,200,54,40,shade)
            fillRect(u-16,194+j%3,25,1,0xff806a55.toInt())
        } else {
            fillRect(u-15,h,30,240-h,shade)
            drawTriangle(u-20,h,u,h-47,u+20,h,shade)
            for (k in 0..2) fillRect(u-9+8*k,h+9,3,12,0xff8a5294.toInt())
        }
    }
}

// Plants only grow on permanent ground. A landing in an open shaft, a
// moving deck or a sealed hatch must never leave a floating row of stems.
internal val Chunk.hasSoil get() = links and Way.S == 0 && kind != Place.CHIMNEY &&
    kind != Place.WORKS && !eastTower && kind != Place.RELAY && !slideGate && !crossing

private val Chunk.vaulted get() = kind == Place.CITY && (zone == 0 || zone == 3)
private val Chunk.cave get() = kind == Place.PASSAGE || kind == Place.GROTTO

internal fun Astra.surroundings(r: RenderContext, c: Chunk) {
    val u = c.centerX
    val floor = c.y+16
    if (c.kind == Place.WORKS || c.kind == Place.CHIMNEY || c.eastTower || c.kind == Place.RELAY) {
        if (r.supportsWorld3D) {
            window.anchored(r,WorldArt.WORKS,u,c.y,60)
            if (c.kind == Place.WORKS) {
                val angle = c.crankPhase(tick)*4
                window.anchored(r,WorldArt.GEAR,u-38,c.y+112,25,yaw=256,pitch=angle)
                window.anchored(r,WorldArt.GEAR,u+38,c.y+112,25,yaw=256,pitch=(43-angle) and 1023)
                val lift = c.blocks[c.lift]
                window.anchored(r,Art.PRISM,u,lift.top-10,7,550,yaw=angle)
            } else if (c.kind != Place.CHIMNEY) {
                window.anchored(r,WorldArt.GEAR,u+52,c.y+122,32,1850,yaw=256,pitch=(tick*2) and 1023)
            }
        }
        return
    }
    val x = u-cameraX+160
    val y = cameraY+120-floor
    if (c.vaulted) {
        val hanging = c.links and Way.S != 0
        if (r.supportsWorld3D) {
            val model = if (hanging) WorldArt.TRACERY else WorldArt.LANCET
            window.anchored(r,model,u,c.y,78)
        } else r.arcade(x,y,hanging)
    } else if (c.cave && c.exits and Way.N == 0) {
        val mouth = c.kind == Place.GROTTO || c.rollingCave && c.contour != Contour.CAVE_MIDDLE
        if (c.rollingCave) {
            val rock = when (c.contour) {
                Contour.CAVE_WEST -> WorldArt.GROTTO_WEST
                Contour.CAVE_EAST -> WorldArt.GROTTO_EAST
                else -> WorldArt.GROTTO_INNER
            }
            if (r.supportsWorld3D) window.anchored(r,rock,u,c.y,110)
            else {
                val l = if (rock == WorldArt.GROTTO_WEST) x else x-160
                val w = if (mouth) 160 else 320
                r.fillRect(l,y-224,w,224,0xff3d211b.toInt())
                for (i in 0..3) {
                    val a = l+w*i/4
                    r.drawTriangle(a,y,a+13,y-171+i*21,a+47,y,0xff644329.toInt())
                    r.fillRect(a+17,y-161+i*21,2,107-i*21,0xff976b36.toInt())
                }
            }
        }
        if (r.supportsWorld3D) {
            window.anchored(r,if (mouth) WorldArt.MOUTH else WorldArt.CAVE,u,c.y+240,52)
        } else {
            for (j in 0..9) {
                if (mouth && j in 3..6) continue
                val l = x-160+j*32
                val length = 39+(j*37+c.variant*13)%43
                r.drawTriangle(l,y-224,l+32,y-224,l+10,y-224+length,INK)
            }
        }
    }
    if (!c.hasSoil || c.vaulted) return

    // Full-width foliage takes a single draw on flat stretches.
    // Steep and narrow sites need individual roots sampled along the grade.
    val grove = !c.ramp && !c.cave && c.door < 0
    if (grove && r.supportsWorld3D) {
        val plant = if (c.zone == 0) Art.LOTUS else WorldArt.GROWTH+c.zone
        window.anchored(r,plant,u,floor,40,720+c.variant%5*55)
        if (c.kind == Place.GROVE || c.kind == Place.HIVE) {
            val offset = if (c.col%2 == 0) 66 else -66
            window.anchored(r,WorldArt.FRONDS,u+offset,floor,9)
        }
        return
    }
    val count = when {
        c.door >= 0 -> 2
        grove -> 6
        c.rollingCave || c.cave && !c.ramp -> 3
        else -> 5
    }
    for (j in 0 until count) {
        val roll = (c.id*19+c.variant*43+j*61)%97
        val local = if (count == 2) 40+j*240 else (j*2+1)*160/count+roll%19-9
        val px = c.x+local
        if (px !in cameraX-197..cameraX+197) continue
        val rise = c.rampRise(px)
        val size = if (grove) 700+roll*5 else 390+roll*4
        if (r.supportsWorld3D) {
            window.anchored(r,WorldArt.SPROUT+c.zone,px,floor+rise,22,size)
        } else {
            val h = size/11
            val a = x-160+local
            val b = y-rise
            r.drawTriangle(a-5,b,a+roll%13-6,b-h,a+5,b,INK)
            r.drawTriangle(a,b-h/3,a+if (j%2 == 0) 15 else -15,b-h*3/4,a,b-h/2,rockColors[c.zone])
            r.fillRect(a+roll%13-7,b-h,3,3,Atlas.colors[c.zone])
        }
    }
}

private fun RenderContext.arcade(x: Int, y: Int, hanging: Boolean) {
    if (hanging) fillRect(x-1,y-224,3,100,VIOLET)
    for (s in -1..1 step 2) {
        val u = x+106*s
        fillRect(u-7,y-224,14,if (hanging) 120 else 240,INK)
        drawTriangle(u,y-119,u,y-224,x,y-224,INK)
        drawTriangle(x,y-131,x+44*s,y-101,x,y-55,0xff593167.toInt())
        drawTriangle(x,y-126,x+31*s,y-101,x,y-96,0xffa565b7.toInt())
        fillRect(x+22*s,y-95,3,24,0xffab8ec2.toInt())
    }
}
