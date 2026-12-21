package game.astralia

import com.kengine.render.RenderContext
import com.kengine.render.RenderAssetId
import kotlin.math.abs

private val petals = RenderAssetId.sprite("petals")
private val dim = intArrayOf(0xff683264.toInt(),0xff675325.toInt(),0xff334577.toInt(),0xff744336.toInt(),0xff31562f.toInt(),0xff764626.toInt())
private const val VIOLET = 0xffe8a9be.toInt()

internal fun RenderContext.center(s: String, y: Int, color: Int, size: Int = 1) =
    drawText(s, 160 - s.length * 3 * size, y, color, size)

private fun Astralia.chart(r: RenderContext) {
    r.clear(INK)
    r.drawText("DREAM ATLAS", 31, 29, MINT, 1)
    r.drawText("SEED", 223, 29, VIOLET, 1)
    r.hexSeed(seed,252,29,PALE)
    val z = here.zone
    val local = interiorMap
    val known = charts and (1 shl z) != 0
    // Keep the atlas honest. An unvisited room has no silhouette, links,
    // or loot markers until this district's transmitter has been found.
    r.drawText(if (local) "C <>  SURFACE" else "C <>  INTERIOR",213,12,VIOLET,1)
    if (known) r.fillRect(20,13,5,5,MINT)
    var any = false
    for (c in world.cells) {
        if (c.interior != local || local && c.zone != z || !mapped(c)) continue
        any = true
        val x = if (local) 78 + (c.col-z*6-1)*36 else 24+c.col*7
        val y = if (local) 178 - (c.row-Atlas.COURT)*23 - (if (c.vault) 11 else 0) else 46+(Atlas.SURFACE-1-c.row)*6
        val w = if (local) 14 else 2
        val h = if (local) 9 else 2
        val west = if (c.exits and Way.W != 0 && mapped(world.cells[c.id-1])) w else 0
        val north = if (c.exits and Way.N != 0 && mapped(world.cells[c.id+Atlas.COLS])) h else 0
        val color = if (c.seen) Atlas.colors[c.zone] else dim[c.zone]
        val width = if (local) 22 else 5
        val height = if (local) 14 else 4
        if (local) {
            if (west > 0) r.fillRect(x-west,y+5,west,4,color)
            if (north > 0) r.fillRect(x+9,y-north,4,north,color)
            r.fillRect(x,y,width,height,color)
        } else r.fillRect(x-west,y-north,width+west,height+north,color)
        val u = x+(width-5)/2
        val v = y+(height-4)/2
        when {
            c.door >= 0 -> {
                val open = Doors.open(c.lock,owned,gear)
                r.fillRect(u,v-1,5,6,if (open) PALE else PINK)
                r.fillRect(u+1,v+1,3,4,INK)
            }
            c.chart || c.shard -> {
                r.fillRect(u-1,v-2,7,8,INK)
                r.fillRect(u+2,v-1,1,6,MINT)
                r.fillRect(u,v+1,5,2,MINT)
            }
            c.boss -> r.fillRect(u,v,5,4,GOLD)
            c.item != 0 -> r.fillRect(u,v,5,4,PINK)
            c.shrine -> {
                r.fillRect(u,v+1,5,2,MINT)
                r.fillRect(u+2,v,1,5,MINT)
            }
        }
        if (c.seen && c.cracks and Way.E != 0) r.fillRect(x+width,y+height/2,2,2,GOLD)
        if (c === here) {
            r.fillRect(u-2,v-2,9,8,PALE)
            r.fillRect(u-1,v-1,7,6,INK)
            r.fillRect(u+1,v+1,3,2,PALE)
        }
    }
    r.drawText(if (local && any) Doors.courts[z] else Atlas.names[z],31,12,Atlas.colors[z],1)
    if (!any) r.center("NO SIGNAL   FIND A GATEHOUSE",110,VIOLET)
    if (local && any) {
        if (here.vault || memories and (1 shl z) != 0)
            r.center(Doors.vaults[z],98,VIOLET)
        val status = when {
            memories and (1 shl z) != 0 -> "MEMORY RECOVERED"
            known && Doors.open(Doors.inner[z],owned,gear) -> "VAULT OPEN"
            known -> Doors.requirement(Doors.inner[z])
            else -> "SEEK THE SIGNAL"
        }
        r.center(status,110,MINT)
    }
    r.drawText("YOU",24,201,PALE,1)
    r.drawText(if (local) "SIGNAL" else "GUARDIAN",57,201,if (local) MINT else GOLD,1)
    r.drawText("DOOR",121,201,PALE,1)
    r.drawText("LOCKED",158,201,PINK,1)
    if (!local) {
        r.drawText("HEART",209,201,MINT,1)
        r.drawText("GEAR",256,201,PINK,1)
    } else r.drawText(if (known) "MAP ONLINE" else "NO MAP DATA",215,201,if (known) MINT else VIOLET,1)
    var gearX = 112
    for (i in 0 until Gear.COUNT) {
        val bit = 1 shl i
        if (gear and bit != 0) {
            r.drawText(Gear.letter(bit),gearX,29,if (bit == Gear.BOOSTER) GOLD else MINT,1)
            gearX += 9
        }
    }
    if (confirming) {
        r.fillRect(34,74,252,90,INK)
        r.fillRect(34,74,252,2,PINK)
        r.fillRect(34,162,252,2,PINK)
        r.center("END THIS RUN?",87,PALE,2)
        r.center("ALL CURRENT PROGRESS WILL BE LOST",114,VIOLET)
        r.drawText("CANCEL",75,140,if (leaveFocus) VIOLET else MINT,1)
        r.drawText("END RUN",203,140,if (leaveFocus) PINK else VIOLET,1)
        r.fillRect(if (leaveFocus) 191 else 63,141,5,5,if (leaveFocus) PINK else MINT)
    } else {
        r.drawText("RESUME",58,216,if (leaveFocus) VIOLET else MINT,1)
        r.drawText("RETURN TO TITLE",182,216,if (leaveFocus) GOLD else VIOLET,1)
        r.fillRect(if (leaveFocus) 170 else 46,217,5,5,if (leaveFocus) GOLD else MINT)
    }
}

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
            when (c.kind) {
                Place.WORKS -> {
                    val angle = c.crankPhase(tick)*4
                    r.drawMesh3D(WorldArt.WORKS,u,c.y,-54,scale=1200)
                    r.drawMesh3D(WorldArt.GEAR,u-38,c.y+112,-25,256,angle)
                    r.drawMesh3D(WorldArt.GEAR,u+38,c.y+112,-25,256,(43-angle) and 1023)
                    val lift = c.blocks[c.lift]
                    r.drawMesh3D(Art.PRISM,u,lift.top-10,-7,angle,scale=550)
                }
                Place.CITY -> r.drawMesh3D(WorldArt.CITY,u,c.y,-91,scale=1130)
                Place.CHIMNEY -> r.drawMesh3D(WorldArt.WORKS,u,c.y+12,-38,scale=910)
                Place.PASSAGE -> {
                    // Leave open shafts clear of the cave floor and roof.
                    val shaft = c.exits and (Way.N or Way.S) != 0
                    if (!shaft) r.drawMesh3D(WorldArt.CAVE,u,c.y,-112,scale=1160)
                    if (shaft || c.variant%3 != 1) r.drawMesh3D(plant,u,c.y+12,-63,scale=730)
                }
                else -> {
                    r.drawMesh3D(plant,u,c.y+16,-83)
                    if (c.door < 0 && (c.kind == Place.GROVE || c.kind == Place.HIVE)) {
                        r.drawMesh3D(plant,u+84,c.y+9,-40,scale=610)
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
                if (hydraBattle && b.shape == WorldArt.STEP) {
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
        if (c.item != 0) {
            val x = c.itemX
            val y = c.itemY + abs((tick and 63)-32)/10
            if (r.supportsWorld3D) {
                val model = when (c.item) {
                    Gear.BOOSTER, Gear.SLIDE, Gear.JETS, Gear.PINION -> Art.PLUME
                    Gear.WARD, Gear.HALO -> Art.PRISM
                    else -> Art.ORBIT
                }
                r.drawMesh3D(model,x,y,6,(tick*8) and 1023)
            } else r.fillRect(l+x-6,floor-y-8,12,16,PINK)
            val letter = Gear.letter(c.item)
            r.fillRect(l+x-6,floor-y-28,12,12,INK)
            r.drawText(letter,l+x-3,floor-y-25,PINK,1)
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
        if (c.enemy || c.boss && c !== target) {
            creature(r,c,c === target && fight.time > 0)
        }
    }
    // The boss can be more than a screen away from its anchor cell.
    if (inBattle || target.enemy) {
        if (fight.warning > 0) {
            val x = l + fight.mark
            val y = floor-target.y-20
            r.fillRect(x-18,y,36,3,if (fight.warning < 12) PINK else GOLD)
            r.fillRect(x-2,y-11,4,9,PALE)
        }
        if (hydraBattle) drawHydra(r) else if (inBattle) creature(r,target,true)
    }
}

private fun Astralia.creature(r: RenderContext, c: Chunk, active: Boolean) {
    val x = if (active) fight.x else if (c.boss) c.x+160 else fight.enemyX(c,0)
    val y = if (active) fight.y else if (c.boss) c.y+98 else fight.enemyY(c,0)
    val radius = if (c.boss) 76 else 25
    if (abs(x-cameraX) > 160+radius || abs(y-cameraY) > 120+radius) return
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
    else -> GOLD
}

private fun Astralia.actors(r: RenderContext) {
    val l = 160-cameraX
    val f = 120+cameraY
    val x = body.x+l
    val facing = if (aim.locked && aim.x != 0) aim.x.compareTo(0) else body.face
    val y = f-body.y
    if (r.supportsWorld3D) {
        if (grace == 0 || grace and 4 == 0 || grace > 65) {
            val pitch = when {
                body.burst > 0 -> tick * 76 and 1023
                body.spinning -> body.spin
                else -> 0
            }
            r.drawMesh3D(body.pose(firing),body.x,body.y+19,5,if (facing > 0) 256 else 768,pitch)
        }
    } else {
        val h = body.height
        r.fillRect(x-5,y-h,10,h,0xff699aef.toInt())
        r.fillRect(x-6,y-h,12,5,INK)
        r.fillRect(x-6,y-13,12,6,PINK)
        r.fillRect(x+facing*4-2,y-h+6,4,3,PALE)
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
    for (p in fight.petals) if (p.life > 0) {
        val cx = l+p.x
        val cy = f-p.y
        if (cx !in -4..324 || cy !in -4..244) continue
        if (r.supportsWorld3D) r.drawSprite(petals,cx-4,cy-4,8,8,frame=target.zone)
        else {
            r.fillRect(cx-4,cy-4,8,8,INK)
            r.fillRect(cx-3,cy-3,6,6,if (target.zone == 2) 0xff40ecb4.toInt() else 0xff4848ff.toInt())
            r.fillRect(cx-1,cy-1,2,2,PALE)
        }
    }
}

internal fun Astralia.drawAstralia(r: RenderContext) {
    if (map) {
        chart(r)
        return
    }
    if (title) return front(r)
    r.clear(INK)
    scenery(r)
    weather(r)
    window.stone(r,cameraX,cameraY,here.zone,tick)
    actors(r)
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
        r.fillRect(42,72,236,86,INK)
        r.center("THE EYE OPENS",87,GOLD,2)
        r.center(if (gear and Gear.ECHO != 0) "TWO MINDS   ONE HORIZON" else "SIX GUARDIANS AT REST",117,MINT)
        r.center("START   RETURN TO TITLE",138,PALE)
        return
    }
    val top = if (stats) 27 else 9
    r.fillRect(9,top,116,20,INK)
    val spacing = minOf(10,54/capacity)
    for (i in 0 until capacity) r.fillRect(15+i*spacing,top+5,spacing-2,7,if (i < health) PINK else 0xff60444b.toInt())
    val weapon = when (selected) { Relic.PRISM -> "PRISM"; Relic.ORBIT -> "ORBIT"; Relic.ECHO -> "ECHO"; else -> "PULSE" }
    r.drawText(weapon,73,top+5,if (owned and 1 == 0) GOLD else MINT,1)
    if (aim.locked && !hydraBattle) {
        r.fillRect(131,top,56,16,INK)
        r.center("AIM",top+4,MINT)
    }
    if (gear and Gear.WARD != 0) r.fillRect(119,top+4,3,9,if (ward == 0) MINT else VIOLET)
    val duration = if (gear and Gear.COIL != 0) 360 else 210
    val charge = if (body.bank > 0) body.bank*108/duration else body.speedTicks*108/body.chargeTime
    r.fillRect(13,top+15,108,2,dim[here.zone])
    r.fillRect(13,top+15,charge,2,if (body.bank > 0) GOLD else MINT)
    for (i in 0 until body.airJumps) {
        val x = 12+i*10
        val tint = if (i < body.remainingJumps) MINT else dim[here.zone]
        r.drawTriangle(x,top+26,x+4,top+21,x+8,top+26,tint)
    }
    r.fillRect(193,9,118,17,INK)
    val location = here.placeName()
    r.drawText(location,200,14,Atlas.colors[here.zone],1)
    val text = when {
        hydraBattle && fight.hydra.exposed -> "IRIS   EYE EXPOSED"
        inBattle -> Atlas.guardians[target.zone]
        nearDoor && body.bank == 0 && timer <= 90 -> doorHint(here)
        body.bank > 0 -> "CHARGED   AIM AND PRESS A"
        body.boosted && here.cracks != 0 && body.hasBreaker -> "BOOST THROUGH THE GOLD CRACK"
        here.underpass && !body.hasSlide -> "FIND SLIDE   WEST OF START WITH Z"
        here.underpass && !body.boosted -> "SLIDE   MOVE AND TAP DOWN"
        timer > 90 && body.hasSlide && here.interior -> notice
        body.boosted -> "DOWN   STORE BURST"
        here.kind == Place.CHIMNEY -> "WALL JUMP   PRESS AWAY + A"
        timer > 0 -> notice
        here.id == world.start && gear and Gear.ECHO == 0 && body.hasBooster -> "A SIGNAL ABOVE   CLIMB THE SHAFT"
        here.id == world.start && gear and Gear.ECHO != 0 && !body.hasBreaker -> "BREAKER   WEST TO THE MOON ARCHIVE"
        here.item == Gear.JETS -> "JET WINGS   TOUCH THE CRYSTAL"
        here.item == Gear.BREAKER -> "BREAKER   TOUCH THE CRYSTAL"
        here.item == Gear.SLIDE -> "SLIDE   TOUCH THE GOLD CRYSTAL"
        here.chart -> "STEP INTO THE SIGNAL   AREA MAP"
        here.shard -> "MEMORY   GAIN ONE HEART"
        here.door >= 0 -> doorHint(here)
        here.shrine -> "HEART SHRINE   TOUCH THE MINT GEM"
        here.item == Gear.BOOSTER -> "JUMP FOR SPEED BOOSTER"
        here.links != here.exits -> when (here.zone) {
            0 -> "SEALED   SEEK THE LANTERN"
            1 -> "SEALED   SEEK TIDEMOTHER"
            2 -> "SEALED   SEEK ASH STAG"
            else -> "SEALED   NEED BLOOM AND FROST"
        }
        here.row == Atlas.COURT+1 && world.cells[here.id+Atlas.COLS].item == Gear.JETS ->
            "JET WINGS   ONE FLOOR UP"
        here.cracks != 0 && !body.hasBreaker -> "BREAKER   SEEK THE MOON ARCHIVE"
        here.cracks != 0 -> "GOLD CRACK   HOLD Z TO BREAK"
        here.exits and Way.S != 0 -> "DOWN + A   DROP"
        here.exits and Way.N != 0 -> "CLIMB   JUMP THROUGH THE STEPS"
        else -> ""
    }
    if (inBattle) {
        r.fillRect(73,211,174,20,INK)
        r.center(text,214,GOLD)
        r.fillRect(77,224,maxOf(1,166*fight.health/fight.maximum),4,if (fight.secondPhase) PINK else GOLD)
    } else if (text.isNotEmpty()) {
        r.fillRect(152-text.length*3,214,16+text.length*6,15,INK)
        r.center(text,218,if (body.bank > 0) GOLD else PALE)
    }
}
