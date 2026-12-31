package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.RenderAssetId
import com.kengine.render.drawCenteredText
import com.kengine.render.drawStar
import com.kengine.render.elapsedTimeWidth
import com.kengine.render.textWidth
import kotlin.math.abs

private val petals = RenderAssetId.sprite("petals")

internal fun RenderContext.projectile(x: Int, y: Int, frame: Int) =
    drawSprite(petals,x-6,y-6,12,12,frame=frame)

internal val dim = intArrayOf(0xff683264.toInt(),0xff675325.toInt(),0xff334577.toInt(),0xff744336.toInt(),0xff31562f.toInt(),0xff764626.toInt(),0xff98436b.toInt())
internal const val VIOLET = 0xffe8a9be.toInt()

internal fun RenderContext.center(s: String, y: Int, color: Int, size: Int = 1) =
    drawCenteredText(s, 160, y, color, size)

// Draw on the collision plane. Split each face into lit and shaded facets
// and run a continuous district-colored lip across every change of grade.
private fun RenderContext.slope(c: Chunk, x: Int, y: Int) {
    val line = c.contour
    val edge = Atlas.colors[c.zone]
    for (i in 0 until line.segments) {
        val l = x+line.x(i)
        val r = x+line.x(i+1)
        if (r < 0 || l >= 320) continue
        val a = y-line.height(i)
        val b = y-line.height(i+1)
        if (minOf(a,b) >= 240) continue
        val foot = y+3
        val mid = l+(r-l)*(3+(i+c.variant)%3)/8
        drawTriangle(l,a,r,b,mid,foot,rockColors[c.zone])
        drawTriangle(l,a,mid,foot,l,foot,dim[c.zone])
        drawTriangle(r,b,r,foot,mid,foot,0xff34203a.toInt())
        // A little seam of crystals inside the deeper faces.
        if (line.height(i)+line.height(i+1) >= 80 && (i+c.variant)%2 == 0) {
            val v = (a+b)/2+15
            val u = (l+r)/2
            drawTriangle(u-6,v+5,u+4,v-7,u+2,v+5,dim[c.zone])
            drawTriangle(u-6,v+5,u+4,v-7,u-2,v+3,edge)
            fillRect(u+5,v+6,3,2,VIOLET)
        }
        if (a == b) fillRect(l,a,r-l,3,edge)
        else {
            drawTriangle(l,a,r,b,l,a+3,edge)
            drawTriangle(l,a+3,r,b,r,b+3,edge)
        }
    }
}

private fun Astra.scenery(r: RenderContext) {
    val z = backdrop.zone
    if (r.supportsWorld3D) window.beginScene(r,cameraX,cameraY,z)
    else r.verticalGradient(INK,dim[z])
    val l = 160-cameraX
    val floor = 120+cameraY
    window.update(world,here,cameraX,cameraY)
    panorama(r)
    world.visit(cameraX-160,cameraY-120,cameraX+159,cameraY+119) { c ->
        if (!window.shows(c)) return@visit
        surroundings(r,c)
        for (i in 0 until c.count) {
            val b = c.blocks[i]
            if (abs(b.left+b.width/2-cameraX) > 175+b.width/2 || abs(b.bottom+b.height/2-cameraY) > 135+b.height/2) continue
            // The lintel and portcullis share the arena's wall collider.
            if (c.lair >= 0 && b.shape == WorldArt.WALL) continue
            if (b.shape == WorldArt.TUNNEL && b.height > 48) {
                val x = b.left+l
                val y = floor-b.top
                r.fillRect(x,y,64,b.height-48,INK)
                for (k in 0..3) {
                    val u = x+k*16
                    r.drawTriangle(u,y,u+16,y,u+5,y+108+k%2*17,dim[c.zone])
                    r.fillRect(u+4,y+61+k%2*19,2,10,VIOLET)
                }
            }
            if (r.supportsWorld3D) {
                // Recess the shaft bridge so even the raised arrows (+6)
                // stay behind the player and both adjoining rock faces.
                if ((hydraBattle || irisFall > 0) && b.shape == WorldArt.STEP) {
                    window.anchored(r,b.shape,b.left,b.bottom,30)
                } else {
                    val depth = if (c.kind == Place.CHIMNEY && b.oneWay) -8 else 0
                    val mesh = if (b.shape == WorldArt.WALL && b.height == 240) WorldArt.SHAFT_WALL else b.shape
                    if (depth == 0) window.mesh(r,mesh,b.left,b.bottom,0)
                    else window.anchored(r,mesh,b.left,b.bottom,-depth)
                }
            } else {
                val x = b.left+l
                val y = floor-b.top
                r.fillRect(x,y,b.width,b.height,INK)
                if (b.shape == WorldArt.WALL) {
                    // Carry the same broken rock seam through stacked walls.
                    for (j in 0..5) {
                        val a = y+b.height*j/6
                        val z = y+b.height*(j+1)/6
                        if (a >= 240 || z < 0) continue
                        val tip = x+if (j%2 == 0) 4 else 13
                        r.drawTriangle(x,a,tip,z,x,z,rockColors[c.zone])
                        r.drawTriangle(x+16,z,tip,a,x+16,a,dim[c.zone])
                    }
                } else r.fillRect(x,y,b.width,3,if (b.oneWay) MINT else VIOLET)
            }
        }
        if (c.ramp) {
            val x = c.x+l
            val y = floor-c.y-16
            r.slope(c,x+c.rampOffset,y)
            if (c.basin == 2) for (i in 0..2) {
                val v = y-78-10*i-(tick/3)%10
                val u = x+c.summit
                for (d in -1..1 step 2) r.drawTriangle(u,v-6,u+8*d,v,u,v-2,if (i == 2) GOLD else PALE)
            }
        }
        if (c.ferry) {
            val deck = c.blocks[c.lift]
            val u = deck.left+l+64
            val v = floor-deck.bottom
            r.fillRect(u-64,v,128,2,Atlas.colors[c.zone])
            for (d in -1..1 step 2) {
                r.drawTriangle(u+d*58,v,u+d*40,v,u+d*49,v+7,GOLD)
                r.fillRect(u+d*49-1,v+9,2,3+(tick/3)%6,MINT)
            }
        }
        if (c.lair >= 0) arenaDoors(r,c)
        else if (!inBattle && !hasSkyMemory(c.zone)) {
            val side = world.sleepingSide(c)
            if (side != 0) sleepingDoor(r,c,side)
        }
        if (c.seals != 0) guardianDoors(r,c)
        if (!inBattle) {
            roomLights(r,c)
            if (c.crossing || c.climb) drawCourse(r,c)
            if (c.trap.toInt() != 0 || c.trial && c.shielded) drawTraps(r,c)
            if (c.feature || c.id == world.coast && c.kind == Place.TERRACE) drawFeature(r,c)
        }
        if (c.crumbleSlot >= 0) drawCrumble(r,c)
        if (c.instrument) instrument(r,c)
        if (world.skyThreshold(c)) {
            if (irisFall == 0) skyGate(r,c)
        } else if (c.door >= 0 || c.chart || c.shard) landmark(r,c)
        if (c.cracks != 0) {
            for (side in 0..1) if (c.cracks and (1 shl side) != 0) {
                val x = l + c.x + if (side == 0) 8 else 312
                val y = floor - c.y - 48
                if (x in -6..326 && y in -24..264) {
                    for (i in -2..2) r.fillRect(x-2+(i%2)*3,y+i*9,4,8,if (i==0) PALE else GOLD)
                    if (world.gearWall(c,1 shl side)) {
                        r.drawTriangle(x-6,y+4,x,y-3,x+6,y+4,PALE)
                        r.drawTriangle(x-6,y+4,x,y+11,x+6,y+4,PINK)
                    }
                }
            }
        }
        if (c.id == world.junction && seekingEcho) {
            val x = l+c.centerX
            for (i in 0..2) {
                val y = floor-c.y-108-13*i-(tick/3)%13
                for (s in -1..1 step 2)
                    r.drawTriangle(x,y-8,x+s*11,y+2,x,y-2,if (i == 2) PALE else MINT)
            }
        }
        if (c.wingGate > 0) {
            val open = c.exits and Way.N != 0 && c.switchX == 0
            val tint = if (c.switchX != 0) GOLD else if (open) MINT else PINK
            val x = l+c.centerX
            val y = floor-c.y-91
            for (i in 0..c.wingGate) {
                val v = y-i*14
                val color = if (open && (tick/10)%(c.wingGate+2) == i) PALE else tint
                for (d in -1..1 step 2) {
                    r.drawTriangle(x,v-8,x+12*d,v+2,x,v-2,color)
                }
            }
        }
        if (c.item != 0 && !c.enemy) {
            val x = l+c.itemX
            val y = floor-c.itemY-abs((tick and 63)-32)/10
            r.gearIcon(c.item,x,y)
            val glint = 4-abs((tick and 31)-16)/2
            if (glint > 1) r.drawStar(x+if (tick and 32 == 0) 12 else -12,y-8,glint,PALE)
        }
        if (c.shrine) {
            if (r.supportsWorld3D) {
                window.anchored(r,Art.ROOT,c.pickupX,c.y+16,8)
                window.mesh(r,Art.PRISM,c.pickupX,c.y+37+abs((tick and 63)-32)/5,2,(tick*6) and 1023)
            } else {
                r.fillRect(l+c.pickupX-5,floor-c.y-50,10,30,MINT)
                r.fillRect(l+c.pickupX-15,floor-c.y-40,30,10,MINT)
            }
        }
        if (c.heartPiece) drawHeartPiece(r,c)
        else if (c.cache) {
            if (r.supportsWorld3D) window.mesh(r,Art.PLUME,c.pickupX,c.y+34,0,(tick*8) and 1023,scale=600)
            else r.fillRect(l+c.pickupX-4,floor-c.y-38,8,8,GOLD)
        }
        if (c.slideGate) {
            val u = l+c.x+c.tunnelLeft+32
            val v = floor-c.y-16
            for (side in -1..1 step 2) {
                // A short overhanging lip outlines the 32px dash opening.
                val edge = u+side*32
                r.fillRect(minOf(edge,edge+side*12),v-35,13,3,GOLD)
                r.fillRect(edge-1,v-43,3,10,GOLD)
                for (j in 0..2) r.fillRect(edge+side*(4+j*5),v-20,2,2,
                    if ((tick/8)%3 == 2-j) PALE else Atlas.colors[c.zone])
            }
        }
        if (c.switchX != 0) {
            val u = l+c.switchX
            val v = floor-c.y-16
            val d = if (c.switchX > c.centerX) 1 else -1
            r.fillRect(u-20,v-5,40,6,GOLD)
            for (i in 0..2) {
                val a = u+(i-1)*11*d
                r.drawTriangle(a,v-19,a+8*d,v-14,a,v-9,if ((tick/10)%3 == i) PALE else GOLD)
            }
        }
        if (c.wisps != 0) drawWisps(r,c)
        if (c.enemy) creature(r,c,c === target && fight.time > 0)
    }
    // The boss can be more than a screen away from its anchor cell.
    if (arrivalTicks > 0) {
        if (arrivalTicks <= REVEAL) {
            if (hydraBattle) drawHydra(r) else creature(r,target,true)
        }
        drawArrival(r)
    } else if (inBattle || target.enemy) {
        if (fight.warning > 0 && target.medium == null && !target.sunblade) {
            val x = l + fight.mark
            val y = floor-target.y-20
            val tint = if (fight.warning < 12) PINK else GOLD
            if (inBattle && target.zone == 2) {
                val dir = (fight.mark-fight.x).compareTo(0)
                for (i in 16..abs(fight.mark-fight.x)-1 step 24) {
                    val u = l+fight.x+dir*i
                    r.drawTriangle(u,y-6,u+dir*6,y-3,u,y,tint)
                }
            }
            val radius = if (inBattle && target.zone == 5) 27 else 18
            r.fillRect(x-radius,y,2*radius,3,tint)
            r.fillRect(x-2,y-11,4,9,PALE)
        }
        if (hydraBattle) drawHydra(r) else if (inBattle) creature(r,target,true)
        if (inBattle && fight.phaseTicks > 0) {
            val d = 34+fight.phaseTicks%40
            val tint = if (fight.phaseTicks%40 < 20) GOLD else PINK
            for (i in 0..31 step 2) {
                val a = (tick/2+i) and 31
                r.fillRect(l+fight.x+wave[a]*d/256-2,floor-fight.y+wave[(a+8) and 31]*d/256-2,4,4,tint)
            }
        }
        if (inBattle && fight.windup > 0) {
            val d = 52-fight.windup
            for (i in 0..31 step 4) {
                r.fillRect(l+fight.x+wave[i]*d/256-1,floor-fight.y+wave[(i+8) and 31]*d/256-1,
                    3,3,if (fight.windup < 21) GOLD else PALE)
            }
        }
    }
}

private fun Astra.creature(r: RenderContext, c: Chunk, active: Boolean) {
    val x = enemyX(c)
    val y = enemyY(c)
    val medium = c.medium
    val radius = if (c.boss) 76 else if (medium != null) 56 else 25
    // A distant owl or plant can still mark a spot inside the viewport.
    if (!(active && medium != null) &&
        (abs(x-cameraX) > 160+radius || abs(y-cameraY) > 120+radius)) return
    if (medium != null) {
        drawMedium(r,c,medium,x-cameraX+160,cameraY+120-y,active)
        return
    }
    if (c.sunblade) {
        drawSunblade(r,c,x-cameraX+160,cameraY+120-y,active)
        return
    }
    if (!c.boss && c.sentry) {
        val u = x-cameraX+160
        val v = cameraY+120-y
        if (r.supportsWorld3D) window.mesh(r,Art.PRISM,x,y,5,(tick*7) and 1023,scale=1150)
        else r.fillRect(u-7,v-12,15,24,MINT)
        for (i in 0..31 step 8) {
            val phase = (tick/3+i) and 31
            val a = u+wave[phase]/13
            val b = v+wave[(phase+8) and 31]/13
            r.drawTriangle(a-4,b,a+4,b,a,b+8,Atlas.colors[c.zone])
            r.fillRect(a-2,b-2,5,4,PALE)
        }
        r.fillRect(u-7,v-4,15,8,INK)
        r.fillRect(u-3,v-2,6,4,if (active && fight.flash > 0) PALE else PINK)
        return
    }
    if (!c.boss && c.mutation) {
        r.drawHunter(c.zone, x-cameraX+160, cameraY+120-y, tick+c.id*7, active && fight.flash > 0)
        return
    }
    val model = when {
        c.boss -> WorldArt.GUARDIAN+c.zone
        c.zone == 3 -> WorldArt.HYDRA
        c.zone > 0 -> WorldArt.CREATURE+c.zone-1
        tick and 8 == 0 -> Art.MOTH
        else -> Art.FLAP
    }
    if (r.supportsWorld3D) {
        val pulse = if (active && fight.flash > 0) 130 else 0
        window.mesh(r,model,x,y,5,scale=(if (c.zone == 3 && !c.boss) 515 else 958) + pulse + abs((tick and 63)-32)*3)
    } else {
        val sx = x-cameraX+160
        val sy = 120+cameraY-y
        r.drawTriangle(sx-radius,sy-8,sx+radius,sy-8,sx,sy+radius/2,Atlas.colors[c.zone])
        r.fillRect(sx-8,sy-10,16,16,INK)
        r.fillRect(sx-3,sy-6,6,7,GOLD)
    }
}

private fun beamColor(beam: Int) = when (beam) {
    Relic.HOLY -> PALE
    Relic.PRISM -> MINT
    Relic.ORBIT -> PINK
    Relic.ECHO -> 0xffffbd83.toInt()
    Relic.RIPPLE -> 0xffffad36.toInt()
    else -> GOLD
}

private fun Astra.actors(r: RenderContext) {
    val l = 160-cameraX
    val f = 120+cameraY
    val x = body.x+l
    val y = f-body.y
    val point = if (firing || aim.locked) aim else null
    val facing = if (point != null && point.x != 0) point.x.compareTo(0) else body.face
    val flash = hitTicks > 29 || grace in 1..65 && grace and 4 != 0
    pilgrim.draw(r,x,y,facing,tick,body,point,recoil,flash)
    if (body.lifting) {
        for (d in -1..1 step 2) {
            val u = x+5*d
            val length = 12+wave[(tick*3+d*5) and 31]/41
            r.drawTriangle(u-3,y-3,u+3,y-3,u+d*5,y+length,GOLD)
            r.drawTriangle(u-1,y-3,u+2,y-3,u+d,y+length/2,PALE)
            r.fillRect(u+d*7,y+length+3,2,3,MINT)
        }
    }
    if (body.wingTicks > 0) {
        val t = 16-body.wingTicks
        val tint = if (body.airJumps == 2 && body.remainingJumps == 0) GOLD else MINT
        for (i in 0..1) {
            val s = i*2-1
            for (j in 0..2) {
                val u = x+s*(9+t+j*2)
                val v = y-20+t+j*4
                r.drawTriangle(u,v,u+s*body.wingTicks,v-17+t+j*3,u,v+4,tint)
            }
        }
    }
    if (impactTicks > 0) {
        val u = l+impactX
        val v = f-impactY
        val d = (if (inBattle) 33 else 25)-impactTicks*2
        if (impactTicks >= 6) r.drawStar(u,v,2*impactTicks-6,PALE)
        for (i in 0..31 step 4) {
            val a = wave[i]
            val b = wave[(i+8) and 31]
            val dx = u+a*d/256
            val dy = v+b*d/256
            r.drawTriangle(dx-b/128,dy+a/128,dx+b/128,dy-a/128,
                dx+a*impactTicks/256,dy+b*impactTicks/256,if (impactTicks > 5) PALE else GOLD)
        }
    }
    if (breachTicks > 0) {
        val t = 25-breachTicks
        for (i in 0..11) {
            val u = l+breachX+wave[(i*3) and 31]*t/85
            val v = f-breachY+wave[(i*3+8) and 31]*t/70+t*t/8
            r.drawTriangle(u-3,v,u+3,v,u,v-2-breachTicks/4,if (i%3 == 0) PALE else GOLD)
        }
    }
    if (body.boosted || body.burst > 0 || body.slide > 0) {
        val color = if (body.burst > 0 || body.boosted && body.hasBreaker) GOLD else MINT
        for (i in 1..6) {
            val dx = body.vx * i / 256
            val dy = body.vy * i / 256
            r.fillRect(x-dx-2,y+dy-9-(i*13+tick)%10,4,2,color)
        }
    }
    if (body.bank > 0 || body.boosted) chargeLight(r,x,y-body.height/2)
    if (gear and Gear.HALO != 0 && (body.spinning || haloFlash > 0)) {
        val radius = 26 + haloFlash
        for (i in 0..31 step 2) {
            val a = (i+tick) and 31
            r.fillRect(x-1+wave[a]*radius/256,y-20+wave[(a+8) and 31]*radius/256,
                3,2,if (haloFlash > 0) PALE else MINT)
        }
    }
    if (gear and Gear.ECHO != 0) {
        // Echo floats over Astra's shoulder and lights up when equipped.
        val sx = x-facing*17+abs((tick and 63)-32)/7
        val sy = y-body.height-3-abs((tick and 127)-64)/10
        r.fillRect(sx-4,sy-3,9,7,INK)
        r.fillRect(sx-3,sy-2,7,5,MINT)
        r.fillRect(sx-1+facing,sy-1,3,3,if (selected == Relic.ECHO) PALE else INK)
        r.fillRect(sx-7,sy,2,1,VIOLET)
        r.fillRect(sx+6,sy,2,1,VIOLET)
    }
    val light = beamColor(selected)
    for (b in shots) if (b.life > 0 && abs(b.x-cameraX) < 165 && abs(b.y-cameraY) < 125) {
        val col = beamColor(b.kind)
        r.beamTrail(b,l+b.x,f-b.y)
        if (b.charged) {
            for (j in 1..4) {
                val size = 7-j
                r.fillRect(l+b.x-b.dx*j/48-size,f-b.y+b.dy*j/48-size,2*size,2*size,
                    if (j == 1) PALE else GOLD)
            }
        }
        r.fillRect(l+b.x-b.dx/40-2,f-b.y+b.dy/40-2,4,4,col)
        val frame = when (b.kind) {
            Relic.PRISM, Relic.RIPPLE -> 17
            Relic.ORBIT -> 18
            Relic.ECHO -> 19
            else -> 16
        }
        r.projectile(l+b.x,f-b.y,frame)
    }
    if (point != null) {
        r.fillRect(x+aim.x/10-1,f-palm-aim.y/10-1,3,3,light)
        val tx = x + aim.x*42/256
        val ty = f-palm-aim.y*42/256
        if (chargeTicks > 0) {
            for (i in 0 until chargeTicks*16/Bolt.CHARGE) {
                val a = i*2
                r.fillRect(tx+wave[a]/29-1,ty-wave[(a+8) and 31]/29-1,2,2,
                    if (chargeTicks == Bolt.CHARGE) GOLD else MINT)
            }
        }
        r.fillRect(tx-5,ty,3,1,PALE)
        r.fillRect(tx+3,ty,3,1,PALE)
        r.fillRect(tx,ty-5,1,3,PALE)
        r.fillRect(tx,ty+3,1,3,PALE)
    }
    missiles.draw(r,cameraX,cameraY)
    counterfire.draw(this,r)
    for (p in fight.petals) if (p.life > 0) {
        val cx = l+p.x
        val cy = f-p.y
        if (cx !in -4..324 || cy !in -4..244) continue
        val medium = target.medium
        if (target.sunblade) r.glaive(cx,cy,p.life,PINK)
        else if (medium != null) r.mediumShot(medium,p,cx,cy)
        else r.projectile(cx,cy,target.zone+8*((p.life/6) and 1))
    }
}

// Leave the minimap fog intact. Each sign points just one screen ahead.
private fun Astra.routeSign(r: RenderContext, route: OpeningRoute, other: OpeningRoute,
                               x: Int, y: Int, color: Int) {
    if (route.item == 0 || gear and route.item != 0) return
    var way = route.way(here.id)
    if (way == 0 && gear and other.item != 0) way = other.way(here.id,back = true)
    if (way == 0) return
    r.fillRect(x-14,y-9,23,19,INK)
    r.drawText(Gear.letter(route.item),x-11,y-3,color,1)
    when (way) {
        Way.W -> r.drawTriangle(x-4,y,x+3,y-4,x+3,y+4,color)
        Way.E -> r.drawTriangle(x+6,y,x-1,y-4,x-1,y+4,color)
        Way.N -> r.drawTriangle(x+1,y-5,x-3,y+2,x+5,y+2,color)
        Way.S -> r.drawTriangle(x+1,y+5,x-3,y-2,x+5,y-2,color)
    }
}

internal fun Astra.drawAstra(r: RenderContext) {
    val page = pausePage
    if (page != null) return drawPause(r,page)
    if (title) return front(r)
    if (skyTime >= 0) return if (here.throne) meditate(r) else skyView(r)
    if (complete && endingTick >= Finale.DAWN) return horizon(r)
    if (complete) return runRecord(r)
    if (gateTicks > 0) return openingGate(r)
    r.clear(INK)
    if (here.cosmic) drawEmpyrean(r) else {
        scenery(r)
        weather(r)
        window.stone(r,cameraX,cameraY,backdrop.zone,tick)
    }
    if (releaseTicks >= 0) {
        actors(r)
        return unmakeWitness(r)
    }
    if (deathTicks > 0) return drawDeath(r)
    guardianBurst.draw(r,this)
    for (s in sparks) if (s.remaining > 0) s.draw(r,cameraX,cameraY)
    actors(r)
    // A guard can occupy the marked column. Keep its warning in front.
    if (here.trial && !here.shielded) drawTraps(r,here)
    if (inBattle && arrivalTicks == 0) {
        fight.laser.draw(r,cameraX,cameraY)
        fight.hazard.draw(r,cameraX,cameraY)
    }
    if (hitTicks > 0) hitFeedback(r)
    if (crossing > 0) {
        // The actual room swap happens behind a closed pair of shutters.
        val half = Doors.DURATION/2
        val extent = minOf(half,half-abs(crossing-half)+2)
        val d = 120*extent/half
        r.fillRect(0,0,320,d,INK)
        r.fillRect(0,240-d,320,d,INK)
        r.fillRect(0,d,320,1,PINK)
        r.fillRect(0,239-d,320,1,MINT)
        return
    }
    if (irisFall > 0) {
        shatter(r)
        return
    }
    val top = if (stats) 27 else 9
    r.fillRect(9,top,116,20,INK)
    val spacing = minOf(10,54/capacity)
    val pipWidth = maxOf(1,spacing-2)
    for (i in 0 until capacity) {
        val color = when {
            i < health -> if (hitTicks > 30 && lostHearts != 0) PALE else PINK
            hitTicks > 0 && i < health+lostHearts -> if (hitTicks > 24) PALE else GOLD
            else -> 0xff60444b.toInt()
        }
        val x = 15+i*spacing
        r.fillRect(x,top+5,pipWidth,7,color)
        if (hitTicks > 0 && i >= health && i < health+lostHearts) {
            r.fillRect(x,top+5,pipWidth,7-hitTicks/5,0xff60444b.toInt())
            val age = 36-hitTicks
            if (age < 18) for (s in -1..1 step 2) {
                val u = x+spacing/2+s*(age/2+1)
                r.fillRect(u,top+8+age*age/15,2,3-age/6,if (s < 0) PINK else GOLD)
            }
        }
    }
    if (save.failed) r.key("SAVE FAILED",15,top+33,PINK)
    val weapon = when (selected) { Relic.HOLY -> "HOLY"; Relic.PRISM -> "PRISM"; Relic.ORBIT -> "ORBIT"; Relic.ECHO -> "ECHO"; Relic.RIPPLE -> "RIPPLE"; else -> "PULSE" }
    for (i in 0 until missileCount) r.fillRect(114-i*6,top+23,4,3,if (i < missiles.active) PINK else GOLD)
    r.drawText(weapon,73,top+5,if (owned and 1 == 0) GOLD else MINT,1)
    if (showTimer) {
        val width = elapsedTimeWidth(runTicks)
        val panel = maxOf(50,width+6)
        // Keep the route signs and boss prompts clear even on 100-hour runs.
        val y = if (127+panel <= 191) top else top+21
        r.fillRect(127,y,panel,20,INK)
        r.runClock(runTicks,127+(panel-width)/2,y+6)
    }
    if (gear and Gear.WARD != 0) r.fillRect(119,top+4,3,9,if (ward == 0) MINT else VIOLET)
    val charge = if (body.bank > 0) body.bank*108/body.bankDuration else body.speedTicks*108/body.chargeTime
    r.fillRect(13,top+15,108,2,dim[here.zone])
    r.fillRect(13,top+15,charge,2,if (body.bank > 0) GOLD else MINT)
    for (i in 0 until body.airJumps) {
        val x = 12+i*10
        val tint = if (i < body.remainingJumps) MINT else dim[here.zone]
        r.drawTriangle(x,top+26,x+4,top+21,x+8,top+26,tint)
    }
    val warning = when {
        !inBattle || arrivalTicks > 0 -> ""
        fight.phaseTicks > 0 && target.cosmic && fight.transcendent -> "THE SELF"
        fight.phaseTicks > 0 -> if (hydraBattle) "EYE OPENING" else "PHASE TWO"
        fight.laser.remaining > 0 -> fight.laser.cue
        fight.hazard.attack != null -> fight.hazard.attack?.cue.orEmpty()
        fight.bodyAttack -> "DANGER"
        fight.warning > 0 && target.zone == 2 -> "JUMP THE CHARGE"
        fight.warning > 0 && target.zone == 5 -> "MOVE ASIDE"
        else -> ""
    }
    if (!inBattle) {
        minimap(r,top)
        routeSign(r,world.boosterRoute,world.skillRoute,205,top+9,GOLD)
        routeSign(r,world.skillRoute,world.boosterRoute,230,top+9,MINT)
    } else if (warning.isNotEmpty()) {
        r.fillRect(188,top,123,20,INK)
        val live = fight.laser.live || fight.hazard.live || fight.bodyAttack
        r.drawText(warning,190,top+6,if (live) PINK else GOLD,1)
        if ((fight.laser.remaining > 0 || fight.hazard.attack != null) && target.zone >= 3 && fight.secondPhase)
            r.drawText("X2",295,top+19,PINK,1)
    }
    // A recent pickup must never cover the marked floor of a duel.
    val showPickup = pickupTicks > 0 && !inBattle && !here.trial && !nearInstrument
    if (showPickup) pickupBanner(r)
    val text = when {
        hydraBattle && fight.hydra.exposed -> "IRIS   EYE EXPOSED"
        inBattle && target.cosmic && fight.transcendent -> "THE WITNESS   SELF"
        inBattle -> Atlas.guardians[target.zone]
        showPickup -> ""
        here.archangel && here.trial -> "ARCHANGEL"
        here.shielded -> "STEP INSIDE TO CHALLENGE THE GUARD"
        !here.cosmic && !hasSkyMemory(here.zone) && world.sleepingSide(here) != 0 && !nearDoor ->
            wakeHint(here.zone)
        nearInstrument ->
            if (hasSkyMemory(here.zone)) "UP   REPLAY SKY MEMORY" else Instruments.prompts[here.zone]
        nearDoor && (here.cosmic || timer <= 90) -> doorHint(here)
        here.id == world.deepGate && !nearDoor -> if (keys == Doors.ALL) "HELL GATE OPEN   VIOLET DEEP"
            else world.frontierHint(here,keys)
        nearThrone -> "UP   SIT AND MEDITATE"
        nearHome -> "UP   GO HOME"
        here.id == world.tower.home -> here.thought()
        timer > 0 -> notice
        here.cosmic && here.lair >= 0 && homeward -> "EAST   THE WAY HOME"
        here.cosmic && (here.exits and Way.N != 0 || here.room == Empyrean.FOYER) -> here.thought()
        here.cosmic -> ""
        world.ascended && here.lair == world.lairs[3] -> "EAST ON THE HIGH BRIDGE   EMPYREAN"
        here.id == world.coast && seekingEcho -> "ECHO   CLIMB EAST THEN WEST TO THE SHAFT"
        here.id == world.junction && seekingEcho -> "CLIMB HERE   ECHO BEAM ABOVE"
        here.id == world.junction-Atlas.COLS && seekingEcho -> "UP TO SIGNAL SHAFT   ECHO BEAM"
        here.id == world.junction && keys and Doors.LANTERN == 0 ->
            if (!hasSkyMemory(0)) "WEST   WAKE THE LANTERN AT STAR OBSERVATORY"
            else if (body.y > here.y+72) "SIGNAL SHAFT   DEFEAT THE LANTERN" else "WEST   OBSERVATORY     EAST   LANTERN"
        here.interior && here.exits and Way.N != 0 && world.cells[here.id+Atlas.COLS].instrument &&
            !hasSkyMemory(here.zone) -> "CLIMB TO WAKE THE GUARDIAN"
        here.switchX != 0 -> "SKY LOCK   BOOST OVER THE GOLD PLATE"
        here.slideGate && !body.hasSlide -> slideHint
        here.slideGate -> if (keyboardHints) "DOWN + SPACE   LOW DASH" else "DOWN + A   LOW DASH"
        here.links != here.exits -> world.frontierHint(here,keys)
        world.gearWall(here,Way.E) || world.gearWall(here,Way.W) ->
            if (body.hasBreaker) "GEAR   BOOST THROUGH THE CRACK" else "GEAR   NEED BREAKER"
        lessons.text.isNotEmpty() -> lessons.text
        here.cracks != 0 && !body.hasBreaker -> "SHORTCUT   NEED BREAKER"
        else -> ""
    }
    if (inBattle) {
        r.fillRect(73,211,174,20,INK)
        r.center(text,214,GOLD)
        r.fillRect(77,224,166,4,RULE)
        r.fillRect(77,224,maxOf(1,166*fight.health/fight.maximum),4,if (fight.secondPhase) PINK else GOLD)
    } else if (text.isNotEmpty()) {
        val y = if (here.trial) top+40 else 214
        val width = textWidth(text)
        r.fillRect(152-width/2,y,16+width,15,INK)
        r.center(text,y+4,if (body.bank > 0) GOLD else PALE)
    }
    if (reviveTicks > 0) drawReturn(r)
}
