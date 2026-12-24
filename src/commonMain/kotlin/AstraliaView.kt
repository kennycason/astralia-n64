package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.RenderAssetId
import kotlin.math.abs

private val petals = RenderAssetId.sprite("petals")
internal val dim = intArrayOf(0xff683264.toInt(),0xff675325.toInt(),0xff334577.toInt(),0xff744336.toInt(),0xff31562f.toInt(),0xff764626.toInt())
internal const val VIOLET = 0xffe8a9be.toInt()

internal fun RenderContext.center(s: String, y: Int, color: Int, size: Int = 1) =
    drawText(s, 160 - s.length * 3 * size, y, color, size)

private fun Astralia.scenery(r: RenderContext) {
    val z = here.zone
    if (r.supportsWorld3D) {
        r.drawWorld3D(WorldArt.GATEHOUSE,cameraX,cameraY,300,512,0,500)
        r.drawMesh3D(WorldArt.SKY+z, cameraX + abs((cameraX and 1023)-512)/5-51, cameraY, 0)
    } else r.verticalGradient(INK,dim[z])
    val l = 160-cameraX
    val floor = 120+cameraY
    window.update(world,here,cameraX,cameraY)
    world.visit(cameraX-160,cameraY-120,cameraX+159,cameraY+119) { c ->
        if (!window.shows(c)) return@visit
        if (r.supportsWorld3D) {
            val plant = if (c.zone == 0) Art.LOTUS else WorldArt.GROWTH+c.zone
            val u = c.x+160
            when {
                c.kind == Place.WORKS -> {
                    val angle = c.crankPhase(tick)*4
                    r.drawMesh3D(WorldArt.WORKS,u,c.y,-54,scale=1200)
                    r.drawMesh3D(WorldArt.GEAR,u-38,c.y+112,-25,256,angle)
                    r.drawMesh3D(WorldArt.GEAR,u+38,c.y+112,-25,256,(43-angle) and 1023)
                    val lift = c.blocks[c.lift]
                    r.drawMesh3D(Art.PRISM,u,lift.top-10,-7,angle,scale=550)
                }
                c.kind == Place.CITY && c.zone < 3 -> r.drawMesh3D(WorldArt.CITY,u,c.y,-91,scale=1050+70*(c.col%4))
                c.kind == Place.CHIMNEY -> r.drawMesh3D(WorldArt.WORKS,u,c.y+12,-38,scale=910)
                c.eastTower -> {
                    r.drawMesh3D(WorldArt.WORKS,u,c.y,-59,scale=1200)
                    r.drawMesh3D(WorldArt.GEAR,u+52,c.y+122,-32,256,(tick*2) and 1023,scale=1850)
                    r.drawMesh3D(plant,u,c.y+12,-16,scale=490)
                }
                c.room == 0 && c.kind == Place.GROVE && c.row == world.cells[world.lairs[0]].row -> {
                    // Looking back over Bell Court from the high path.
                    r.drawMesh3D(WorldArt.CITY,u,c.y-14,-114,scale=860)
                    r.drawMesh3D(plant,u-58,c.y+7,-46,scale=590)
                }
                c.kind == Place.PASSAGE -> {
                    // Leave open shafts clear of the cave floor and roof.
                    val shaft = c.exits and (Way.N or Way.S) != 0
                    if (!shaft) r.drawMesh3D(WorldArt.CAVE,u,c.y,-112,scale=1160)
                    if (shaft || c.variant%3 != 1) {
                        val flank = if (c.variant%2 == 0) -48 else 48
                        r.drawMesh3D(plant,u+flank,c.y+12,-63,scale=580+c.variant%4*110)
                    }
                }
                else -> {
                    val size = if (c.lair >= 0) 1000 else 790+c.variant%5*105
                    r.drawMesh3D(plant,u,c.y+16,-83,scale=size)
                    if (c.door < 0 && (c.kind == Place.GROVE || c.kind == Place.HIVE)) {
                        val flank = if (c.variant%2 == 0) -84 else 84
                        r.drawMesh3D(plant,u+flank,c.y+9,-40,scale=610)
                        if (c.exits and Way.S == 0) {
                            val offset = if (c.col%2 == 0) 66 else -66
                            r.drawMesh3D(WorldArt.FRONDS,u+offset,c.y+6,18)
                        }
                    }
                }
            }
        } else {
            for (i in 0..6) {
                val x = c.x+20+i*44+l
                val y = floor-c.y-16
                r.drawTriangle(x-15,y,x+15,y,x,y-40-(i*73+c.variant*11)%100,dim[c.zone])
            }
        }
        for (i in 0 until c.count) {
            val b = c.blocks[i]
            if (abs(b.left+b.width/2-cameraX) > 175+b.width/2 || abs(b.bottom+b.height/2-cameraY) > 135+b.height/2) continue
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
                if ((hydraBattle || complete) && b.shape == WorldArt.STEP) {
                    // Keep the shelf behind the necks. Compensate for moving
                    // it 10% farther from the lens so its hitbox stays exact.
                    r.drawMesh3D(b.shape,b.left+(b.left-cameraX)/10,b.bottom+(b.bottom-cameraY)/10,
                        -30,scale=1100)
                } else {
                    val depth = if (c.kind == Place.CHIMNEY && b.oneWay) -8 else 0
                    r.drawMesh3D(b.shape,b.left,b.bottom,depth)
                }
            } else {
                r.fillRect(b.left+l,floor-b.top,b.width,b.height,INK)
                r.fillRect(b.left+l,floor-b.top,b.width,3,if (b.oneWay) MINT else VIOLET)
            }
        }
        if (c.ramp) {
            val x = c.x+l
            val y = floor-c.y-16
            val slope = 0xff453455.toInt()
            val a = x+c.summit-c.plateau
            val b = x+c.summit+c.plateau
            val color = Atlas.colors[c.zone]
            r.drawTriangle(a-80,y,a,y-24,a,y,slope)
            r.fillRect(a,y-24,b-a,24,slope)
            r.drawTriangle(b,y-24,b+80,y,b,y,slope)
            r.drawTriangle(a-80,y,a,y-24,a,y-20,color)
            r.fillRect(a,y-24,b-a,4,color)
            r.drawTriangle(b,y-24,b+80,y,b,y-20,color)
            for (i in 0..3) {
                val u = c.summit-60+40*i
                r.fillRect(x+u,y-c.rampRise(c.x+u)+8,9,2,0xff76546a.toInt())
            }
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
        guardianSigns(r,c)
        if (c.gates != 0) drawGates(r,c)
        if (!inBattle) {
            roomLights(r,c)
            if (c.feature) drawFeature(r,c)
        }
        if (c.door >= 0 || c.chart || c.shard) landmark(r,c)
        if (c.cracks != 0) {
            for (side in 0..1) if (c.cracks and (1 shl side) != 0) {
                val x = l + c.x + if (side == 0) 8 else 312
                val y = floor - c.y - 48
                if (x in -6..326 && y in -24..264) {
                    for (i in -2..2) r.fillRect(x-2+(i%2)*3,y+i*9,4,8,if (i==0) PALE else GOLD)
                }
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
            val x = c.itemX
            val y = c.itemY + abs((tick and 63)-32)/10
            if (r.supportsWorld3D) {
                val model = when (c.item) {
                    Gear.BOOSTER, Gear.SLIDE, Gear.JETS, Gear.PINION, Gear.HIGH_JUMP -> Art.PLUME
                    Gear.WARD, Gear.HALO -> Art.PRISM
                    else -> Art.ORBIT
                }
                r.drawMesh3D(model,x,y,6,(tick*8) and 1023)
            } else r.fillRect(l+x-6,floor-y-8,12,16,PINK)
            val letter = Gear.letter(c.item)
            val labelX = if (c.belfry) l+x+19 else l+x
            val labelY = if (c.belfry) floor-y-6 else floor-y-28
            r.fillRect(labelX-6,labelY,12,12,INK)
            r.drawText(letter,labelX-3,labelY+3,PINK,1)
        }
        if (c.shrine) {
            if (r.supportsWorld3D) {
                r.drawMesh3D(Art.ROOT,c.pickupX,c.y+16,-8)
                r.drawMesh3D(Art.PRISM,c.pickupX,c.y+37+abs((tick and 63)-32)/5,2,(tick*6) and 1023)
            } else {
                r.fillRect(l+c.pickupX-5,floor-c.y-50,10,30,MINT)
                r.fillRect(l+c.pickupX-15,floor-c.y-40,30,10,MINT)
            }
        }
        if (c.cache) {
            if (r.supportsWorld3D) r.drawMesh3D(Art.PLUME,c.pickupX,c.y+34,0,(tick*8) and 1023,scale=600)
            else r.fillRect(l+c.pickupX-4,floor-c.y-38,8,8,GOLD)
        }
        if (c.trail == Trail.VENT) {
            val u = l+c.centerX
            val v = floor-c.y-16
            for (side in -1..1 step 2) {
                for (j in 0..2) r.fillRect(u+side*(37+j*4),v-22-j*6,2,3,Atlas.colors[c.zone])
                r.fillRect(u+side*28,v-12,2,8,if (tick and 32 == 0) GOLD else VIOLET)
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
        if (c.enemy) {
            creature(r,c,c === target && fight.time > 0)
        } else if (!inBattle && c.lair >= 0 && world.cells[c.lair].boss) {
            drawAltar(r,c)
        }
    }
    // The boss can be more than a screen away from its anchor cell.
    if (inBattle || target.enemy) {
        if (fight.warning > 0 && target.medium == null && !target.sunblade) {
            val x = l + fight.mark
            val y = floor-target.y-20
            val tint = if (fight.warning < 12) PINK else GOLD
            if (inBattle && target.zone == 2) {
                val dir = (fight.mark-fight.x).compareTo(0)
                for (i in 16 until abs(fight.mark-fight.x) step 24) {
                    val u = l+fight.x+dir*i
                    r.drawTriangle(u,y-6,u+dir*6,y-3,u,y,tint)
                }
            }
            val radius = if (inBattle && target.zone == 5) 27 else 18
            r.fillRect(x-radius,y,2*radius,3,tint)
            r.fillRect(x-2,y-11,4,9,PALE)
        }
        if (hydraBattle) drawHydra(r) else if (inBattle) creature(r,target,true)
        if (inBattle && fight.windup > 0) {
            val d = 52-fight.windup
            for (i in 0..31 step 4) {
                r.fillRect(l+fight.x+wave[i]*d/256-1,floor-fight.y+wave[(i+8) and 31]*d/256-1,
                    3,3,if (fight.windup < 21) GOLD else PALE)
            }
        }
    }
}

private fun Astralia.creature(r: RenderContext, c: Chunk, active: Boolean) {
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
        if (r.supportsWorld3D) r.drawMesh3D(Art.PRISM,x,y,5,(tick*7) and 1023,scale=1150)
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
        r.drawMesh3D(model,x,y,5,scale=(if (c.zone == 3 && !c.boss) 515 else 958) + pulse + abs((tick and 63)-32)*3)
    } else {
        val sx = x-cameraX+160
        val sy = 120+cameraY-y
        r.drawTriangle(sx-radius,sy-8,sx+radius,sy-8,sx,sy+radius/2,Atlas.colors[c.zone])
        r.fillRect(sx-8,sy-10,16,16,INK)
        r.fillRect(sx-3,sy-6,6,7,GOLD)
    }
}

private fun beamColor(beam: Int) = when (beam) {
    Relic.PRISM -> MINT
    Relic.ORBIT -> PINK
    Relic.ECHO -> 0xffffbd83.toInt()
    Relic.RIPPLE -> 0xffffad36.toInt()
    else -> GOLD
}

private fun Astralia.actors(r: RenderContext) {
    val l = 160-cameraX
    val f = 120+cameraY
    val x = body.x+l
    val facing = if (aim.locked && aim.x != 0) aim.x.compareTo(0) else body.face
    val y = f-body.y
    // The N64 batches all meshes before the 2D layer. Draw the foreground
    // pilgrim on that layer too while crossing a large silhouette.
    val overlap = target.enemy && target.medium != null && abs(body.x-fight.x) < 48 &&
        body.y < fight.y+32 && body.y+body.height > fight.y-36
    if (r.supportsWorld3D && !overlap) {
        if (hitTicks > 0 || grace == 0 || grace and 4 == 0 || grace > 65) {
            val pitch = when {
                body.burst > 0 -> tick * 76 and 1023
                body.spinning -> body.spin
                else -> 0
            }
            r.drawMesh3D(body.pose(firing),body.x,body.y+19,5,if (facing > 0) 256 else 768,pitch)
        }
    } else {
        val step = if (body.grounded) wave[(tick*(if (body.boosted) 2 else 1)) and 31]*abs(body.vx)/58000 else 4
        r.pilgrim(x,y,facing,body.height,tick,step,firing)
    }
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
        val d = 24-impactTicks*2
        for (i in 0..31 step 4) {
            r.fillRect(l+impactX+wave[i]*d/256-1,f-impactY+wave[(i+8) and 31]*d/256-1,
                3,3,if (impactTicks > 5) PALE else GOLD)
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
        // Astra orbits over the shoulder and opens her eye when Echo is selected.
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
        if (r.supportsWorld3D) {
            val frame = when (b.kind) { Relic.PRISM -> 7; Relic.ORBIT -> 8; Relic.ECHO -> 9; else -> 6 }
            r.drawSprite(petals,l+b.x-4,f-b.y-4,8,8,frame=frame)
        } else r.fillRect(l+b.x-3,f-b.y-3,6,6,col)
    }
    if (firing || aim.planted) {
        for (i in 1..2) r.fillRect(x+aim.x*i/22-1,f-palm-aim.y*i/22-1,3,3,light)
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
        else if (r.supportsWorld3D) r.drawSprite(petals,cx-4,cy-4,8,8,frame=target.zone)
        else {
            r.fillRect(cx-4,cy-4,8,8,INK)
            r.fillRect(cx-3,cy-3,6,6,if (target.zone == 2) 0xff40ecb4.toInt() else 0xff4848ff.toInt())
            r.fillRect(cx-1,cy-1,2,2,PALE)
        }
    }
}

internal fun Astralia.drawAstralia(r: RenderContext) {
    val page = pausePage
    if (page != null) return drawPause(r,page)
    if (title) return front(r)
    if (complete && endingTick >= Finale.DAWN) return horizon(r)
    if (complete && endingTick >= Finale.RECORD) return runRecord(r)
    r.clear(INK)
    scenery(r)
    weather(r)
    window.stone(r,cameraX,cameraY,here.zone,tick)
    if (deathTicks > 0) return drawDeath(r)
    guardianBurst.draw(r,cameraX,cameraY)
    for (s in sparks) if (s.remaining > 0) s.draw(r,cameraX,cameraY)
    actors(r)
    if (inBattle) {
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
    if (complete) {
        shatter(r)
        return
    }
    val top = if (stats) 27 else 9
    r.fillRect(9,top,116,20,INK)
    val spacing = minOf(10,54/capacity)
    for (i in 0 until capacity) {
        val color = when {
            i < health -> if (hitTicks > 30 && lostHearts != 0) PALE else PINK
            hitTicks > 0 && i < health+lostHearts -> if (hitTicks > 24) PALE else GOLD
            else -> 0xff60444b.toInt()
        }
        val x = 15+i*spacing
        r.fillRect(x,top+5,spacing-2,7,color)
        if (hitTicks > 0 && i >= health && i < health+lostHearts)
            r.fillRect(x,top+5,spacing-2,7-hitTicks/5,0xff60444b.toInt())
    }
    val weapon = when (selected) { Relic.PRISM -> "PRISM"; Relic.ORBIT -> "ORBIT"; Relic.ECHO -> "ECHO"; Relic.RIPPLE -> "RIPPLE"; else -> "PULSE" }
    for (i in 0 until missileCount) r.fillRect(114-i*6,top+23,4,3,if (i < missiles.active) PINK else GOLD)
    r.drawText(weapon,73,top+5,if (owned and 1 == 0) GOLD else MINT,1)
    if (aim.locked && !hydraBattle) {
        r.fillRect(131,top,56,16,INK)
        r.center("AIM",top+4,MINT)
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
    r.fillRect(181,9,130,17,INK)
    val warning = when {
        !inBattle -> ""
        fight.laser.remaining > 0 -> fight.laser.cue
        fight.hazard.attack != null -> fight.hazard.attack?.cue.orEmpty()
        fight.bodyAttack -> "DANGER"
        fight.warning > 0 && target.zone == 2 -> "JUMP THE CHARGE"
        fight.warning > 0 && target.zone == 5 -> "MOVE ASIDE"
        else -> ""
    }
    if (warning.isNotEmpty()) r.drawText(warning,186,14,if (fight.laser.live || fight.hazard.live || fight.bodyAttack) PINK else GOLD,1)
    else r.drawText(here.placeName(),186,14,Atlas.colors[here.zone],1)
    if (inBattle && (fight.laser.remaining > 0 || fight.hazard.attack != null) && target.zone >= 3 && fight.secondPhase)
        r.drawText("X2",295,28,PINK,1)
    if (jumpNotice > 0 && !inBattle && !nearAltar && here.id != world.guardianDoors[here.zone]) jumpBanner(r)
    val text = when {
        hydraBattle && fight.hydra.exposed -> "IRIS   EYE EXPOSED"
        inBattle -> Atlas.guardians[target.zone]
        nearAltar && here.zone == 3 -> "UP   BEGIN FINAL BATTLE"
        nearAltar -> "UP   CHALLENGE THE GUARDIAN"
        nearDoor && here.id == world.guardianDoors[here.zone] -> doorHint(here)
        jumpNotice > 0 -> ""
        nearDoor && body.bank == 0 && timer <= 90 -> doorHint(here)
        timer > 0 -> notice
        here.switchX != 0 -> "SKY LOCK   BOOST OVER THE GOLD PLATE"
        here.wingGate > body.airJumps -> if (here.wingGate == 1)
            "NEED DOUBLE JUMP   JET WINGS OR PINION" else "NEED TRIPLE JUMP   JET WINGS AND PINION"
        here.underpass && !body.hasSlide -> "SEALED   NEED SLIDE"
        here.links != here.exits -> when (here.zone) {
            0 -> "SEALED   SEEK THE LANTERN"
            1 -> "SEALED   SEEK TIDEMOTHER"
            2 -> "SEALED   SEEK ASH STAG"
            else -> "SEALED   NEED BLOOM AND FROST"
        }
        lessons.text.isNotEmpty() -> lessons.text
        here.cracks != 0 && !body.hasBreaker -> "SEALED   NEED BREAKER"
        else -> ""
    }
    if (inBattle) {
        r.fillRect(73,211,174,20,INK)
        r.center(text,214,GOLD)
        r.fillRect(77,224,166,4,RULE)
        r.fillRect(77,224,maxOf(1,166*fight.health/fight.maximum),4,if (fight.secondPhase) PINK else GOLD)
    } else if (text.isNotEmpty()) {
        r.fillRect(152-text.length*3,214,16+text.length*6,15,INK)
        r.center(text,218,if (body.bank > 0) GOLD else PALE)
    }
    if (reviveTicks > 0) drawReturn(r)
}
