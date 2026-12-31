package game.astra

import com.kengine.render.RenderContext
import com.kengine.render.drawCenteredText
import com.kengine.render.drawSpark
import com.kengine.render.textWidth
import kotlin.math.abs

private const val AMBER = 0xff6cb6ff.toInt()
private const val GLASS = 0xffc59684.toInt()
private const val PETAL = 0xffba81ed.toInt()

private val spectrum = intArrayOf(PINK,AMBER,GOLD,MINT,0xfff7ca3b.toInt(),VIOLET,PETAL)

// The arch is a baked mesh. Its lock and floating dial are kept on the same
// plane as the player, so their screen position also marks the interaction.
internal fun Astra.landmark(r: RenderContext, c: Chunk) {
    val x = c.centerX-cameraX+160
    val floor = cameraY+120-c.y-16
    if (x !in -120..440 || floor !in 0..412) return
    val phase = (tick/4+c.col) and 31
    if (c.door >= 0) {
        if (r.supportsWorld3D) {
            val model = if (c.interior) WorldArt.PORTAL else WorldArt.GATEHOUSE
            window.anchored(r,model,c.centerX,c.y+16,30)
        } else {
            if (c.interior) {
                r.fillRect(x-32,floor-65,64,65,INK)
                r.drawTriangle(x-36,floor-65,x,floor-95,x+36,floor-65,INK)
                for (s in -1..1 step 2) {
                    r.fillRect(x+s*37-3,floor-63,6,14,AMBER)
                    r.fillRect(x+s*37-1,floor-60,2,8,PALE)
                }
            } else {
                r.fillRect(x-54,floor-97,108,97,INK)
                r.drawTriangle(x-63,floor-94,x,floor-149,x+63,floor-94,INK)
                r.drawSpark(x,floor-101,9,GOLD)
            }
            r.fillRect(x-24,floor-63,48,63,GLASS)
            r.fillRect(x-20,floor-59,40,59,INK)
        }
        // Name the destination on approach, including behind a locked gate.
        val dest = world.cells[c.door]
        if (c === here && dest.interior) {
            val name = if (dest.vault) Doors.vaults[dest.zone] else Doors.courts[dest.zone]
            val half = 5+textWidth(name)/2
            val u = x.coerceIn(half+10,310-half)
            val v = (floor-167).coerceIn(51,168)
            r.fillRect(u-half,v,2*half,14,INK)
            r.fillRect(u-half,v+13,2*half,1,Atlas.colors[dest.zone])
            r.drawCenteredText(name,u,v+3,PALE)
        }
        val open = Doors.open(c.lock,keys)
        val y = floor-51+wave[phase]/110
        if (open) {
            val glow = if (nearDoor && c === here) GOLD else MINT
            r.fillRect(x-7,y+5,15,2,INK)
            for (i in 0..5) {
                r.fillRect(x-i-1,y+i,2,2,glow)
                r.fillRect(x+i,y+i,2,2,glow)
            }
            for (i in 0..5) {
                val a = (i*5+phase) and 31
                r.fillRect(x+wave[a]/15,floor-5-((i*7+tick/3)%40),1,2,if (i%2 == 0) MINT else PETAL)
            }
        } else {
            // Bars retract completely after the district guardian falls.
            for (i in -2..2) {
                r.fillRect(x+7*i-2,floor-60,5,60,INK)
                r.fillRect(x+7*i-1,floor-58,2,58,Atlas.colors[c.zone])
            }
            r.fillRect(x-19,floor-38,38,8,INK)
            r.fillRect(x-18,floor-35,36,2,PINK)
            r.padlock(x,floor-34,PALE)
        }
        return
    }
    val color = if (c.chart) MINT else GOLD
    val y = floor-37+wave[phase]/69
    r.fillRect(x-19,floor-4,38,4,INK)
    r.fillRect(x-15,floor-6,30,2,color)
    for (s in 0..1) {
        val dx = if (s == 0) -14 else 14
        r.fillRect(x+dx-1,floor-22,3,16,INK)
        r.fillRect(x+dx-1,floor-24,3,3,color)
    }
    for (i in 0..11) {
        val a = (phase+i*32/12) and 31
        val dx = wave[a]/11
        r.fillRect(x+dx,y+wave[(a+8) and 31]/16+dx/3,2,2,if (i%2==0) color else PETAL)
    }
    if (c.shard) {
        lifePickup(r,x,y,true)
        return
    }
    r.drawTriangle(x-9,y,x,y-13,x+9,y,INK)
    r.drawTriangle(x-9,y,x,y+13,x+9,y,INK)
    r.drawSpark(x,y,5,color)
    if (c.chart) {
        r.fillRect(x-13,y-29,27,11,INK)
        r.drawText("MAP",x-8,y-27,MINT,1)
    }
}

// A pair of parallax layers synthesized from integer time and camera position.
// No particle objects, random draws or render-time string building on the N64.
internal fun Astra.weather(r: RenderContext) {
    val z = backdrop.zone
    val rain = backdrop.kind == Place.GROTTO || z == 1 && !backdrop.interior
    val sheltered = backdrop.kind == Place.WORKS || backdrop.kind == Place.CHIMNEY ||
        backdrop.kind == Place.PASSAGE || backdrop.interior
    if (z == 1 && backdrop.vault) {
        // Reflections below the walkable causeway. The ripples follow the
        // bottom deck, so climbing out of the channel leaves them behind.
        val water = cameraY+120 - Atlas.VAULT*240-12
        if (water in 0..239) {
            r.fillRect(0,water,320,240-water,0xff49331d.toInt())
            for (i in 0..15) {
                val x = (i*57+tick/4-cameraX/2+8192)%320
                r.fillRect(x,water+2+i*7%19,3+i%12,1,if (i%2 == 0) 0xff947e3c.toInt() else GLASS)
            }
        }
    }
    val wind = wave[(tick/64) and 31]
    val count = when {
        sheltered -> 8
        inBattle -> 10
        rain -> 29 + wind/32
        else -> 19
    }
    for (i in 0 until count) {
        val near = i and 1
        val sx = i*197 + (i*i*13) + 49 - cameraX/(4-near*2)
        val sy = i*113 + i*i*7 + cameraY/(4-near*2)
        val phase = (tick/8 + i*7) and 31
        val sway = wave[phase]/30
        val x: Int
        val y: Int
        when {
            sheltered -> {
                x = (sx+tick/8+sway) and 511
                y = (sy-tick/16+sway) and 255
                r.fillRect(x,y,1,1,if (i%3 == 0) PETAL else GLASS)
            }
            rain -> {
                // A wind-blown squall over the Tidal Vault.
                x = (sx-tick*(near+1)/2+wind/8) and 511
                y = (sy+tick*(near+3)) and 255
                if (x < 320 && y < 224) r.fillRect(x,y,1,3+near*3,if (near == 0) GLASS else 0xffc59d65.toInt())
            }
            z == 2 -> {
                x = (sx+tick/2+sway) and 511
                y = (sy-tick*(near+1)/2) and 255
                r.fillRect(x,y,1,2+near,if (near == 0) AMBER else 0xff566ada.toInt())
            }
            z == 3 -> {
                x = (sx+tick/6+sway) and 511
                y = (sy-tick*(near+1)/3) and 255
                r.fillRect(x,y,1,1+near*2,if (phase < 9) AMBER else 0xff3629ea.toInt())
            }
            z == 5 -> {
                x = (sx+tick/4+wind/6+sway) and 511
                y = (sy+tick*(near+1)/2) and 255
                r.fillRect(x,y,1+near,1+near,if (near == 0) GLASS else 0xfffdddc6.toInt())
            }
            else -> {
                // Petals, rising spores, or slow pinpoints over the city.
                x = (sx+tick/(4-near*2)+wind/6+sway) and 511
                y = (sy+(if (z == 4) -tick/4 else tick/8)+sway) and 255
                val tint = if (z == 4) spectrum[phase/5] else if (near == 1) PETAL else GLASS
                if (phase == 8 && i%3 == 0) r.drawSpark(x,y,2,PALE)
                else r.fillRect(x,y,1+near,1,tint)
            }
        }
    }
}

// Local effects belong to the terrain and stay in place as the camera
// crosses a seam. Reserve the arena for attack tells and projectile trails.
internal fun Astra.roomLights(r: RenderContext, c: Chunk) {
    val start = c.x+160-cameraX
    val deck = cameraY+104-c.y
    val t = tick+c.id*37
    if (c.rollingCave && r.supportsWorld3D) {
        // Glints run down the seams in the far wall. Hide their lower
        // ends where the walking surface rises above the waterline.
        val left = if (c.contour == Contour.CAVE_WEST) 160 else 0
        val count = if (c.contour == Contour.CAVE_MIDDLE) 3 else 1
        for (i in 0 until count) {
            val u = left+48+120*i
            val level = 156-((t*2+i*39)%94)
            if (level < 24+c.rampRise(c.x+u) || start+u !in 0..319) continue
            r.fillRect(start+u,deck+16-level,2,5,GLASS)
        }
    }
    if (c.room == 0 && c.kind == Place.CITY) {
        // Hang the bells from the side shelves, outside the climbing lane.
        for (i in 0 until c.count) {
            val b = c.blocks[i]
            if (b.shape != WorldArt.SHELF || b.bottom == c.y) continue
            val x = b.left+b.width/2-cameraX+160
            val y = cameraY+120-b.bottom
            if (x !in -15..334 || y !in -38..239) continue
            val swing = wave[(t/5+i*11) and 31]/55
            r.fillRect(x-1,y,3,9,AMBER)
            r.fillRect(x-4,y+7,9,5,INK)
            r.drawTriangle(x,y+5,x-13,y+26,x+13,y+26,INK)
            r.drawTriangle(x,y+7,x-10,y+24,x+10,y+24,0xff3358af.toInt())
            r.fillRect(x-5,y+13,11,9,AMBER)
            r.fillRect(x-4,y+14,2,6,PALE)
            r.fillRect(x-12,y+23,25,2,GOLD)
            r.fillRect(x+swing-2,y+26,5,4,AMBER)
            r.fillRect(x+swing,y+30,1,7,PINK)
        }
    }
    if (c.kind == Place.PASSAGE || c.kind == Place.CHIMNEY || c.kind == Place.GROTTO) {
        // Small deposits embedded along the wall, with a bead of water
        // traveling down to the nearest solid floor in the wetter caves.
        for (side in 0..1) {
            if (c.exits and (1 shl side) != 0) continue
            val u = start+if (side == 0) 8 else 312
            if (u !in 0..319) continue
            for (i in 0..4) {
                val y = deck-20-i*40
                val w = (t/9+i*5+side*13) and 31
                if (w in 0..6) r.drawSpark(u,y,if (w == 3) 3 else 1,Atlas.colors[c.zone])
            }
        }
        if (c.exits and (Way.N or Way.S) == 0 && c.zone != 2) {
            val u = start+if (c.variant%2 == 0) 67 else 252
            if (u !in 0..319) return
            val d = t and 127
            val rise = c.rampRise(c.x+u-start)
            val roof = if (c.ramp) 208 else when (c.variant) { 4,11 -> 96; 0,7,9,10 -> 144; else -> 208 }
            if (d < 52) {
                val y = deck-roof+(roof-rise)*d*d/(52*52)
                r.fillRect(u,y,1,4,GLASS)
                r.fillRect(u-1,y+3,3,2,0xffce9672.toInt())
            } else if (d < 69) {
                val offset = d-52
                r.fillRect(u-offset,deck-rise-1,3,1,GLASS)
                r.fillRect(u+offset,deck-rise-1,3,1,GLASS)
            }
        }
        return
    }
    if (c.kind == Place.WORKS || c.zone == 2) {
        // Stagger the smoldering seams between neighboring furnaces.
        for (i in 0..2) {
            val x = start+49+i*99
            if (x !in 0..319 || deck !in 0..300) continue
            val d = (t+47*i) and 127
            val ground = deck-c.rampRise(c.x+x-start)
            r.fillRect(x-8,ground+4,17,2,if (d < 42) AMBER else 0xff46418c.toInt())
            if (d < 42) for (j in 0..2) {
                r.fillRect(x+wave[(d/3+9*j) and 31]/29,ground-2-d*(j+2)/3,1,3-j/2,
                    if (d < 16) GOLD else AMBER)
            }
        }
        return
    }
    when (c.zone) {
        0,4 -> {
            // Slow swarms gather in pairs near the flowers and hive lamps.
            for (i in 0..4) {
                val a = (t/7+i*13) and 31
                val u = start+42+i*58+wave[a]/15
                val v = deck-c.rampRise(c.x+u-start)-59-i*63%85+wave[(a*2+7) and 31]/21
                if (u !in 0..319 || v !in 0..239) continue
                val glow = if (c.zone == 4) 0xff8efbd1.toInt() else 0xff99cdff.toInt()
                if (a in 11..16) r.drawSpark(u,v,2,glow) else r.fillRect(u,v,2,1,glow)
                if (c.zone == 4) r.fillRect(u+wave[(a+8) and 31]/23,v+10,2,2,MINT)
            }
        }
        1 -> {
            for (i in 0..6) {
                val phase = (t/2+i*21) and 127
                val x = start+32+i*41+wave[(phase/4+i) and 31]/27
                val ground = deck-c.rampRise(c.x+x-start)
                val y = ground-phase
                if (x !in 0..319 || y !in 0..239) continue
                if (phase < 11) r.fillRect(x-phase,ground-2,phase*2+1,1,GLASS)
                else {
                    r.fillRect(x-2,y,1,3,GLASS)
                    r.fillRect(x-1,y-1,3,1,MINT)
                    r.fillRect(x+2,y,1,2,GLASS)
                }
            }
        }
        3 -> {
            // Embers lift off the lava, then fade at different heights.
            for (i in 0..7) {
                val n = (t/2+13*i) and 63
                val x = start+22+i*39+wave[(n+i*5) and 31]/27
                val y = deck-c.rampRise(c.x+x-start)-2-n*(1+i%3)
                if (x !in 0..319 || y !in 0..239) continue
                r.fillRect(x,y,1,if (n < 24) 4 else 2,if (n < 15) AMBER else 0xff4523ab.toInt())
            }
        }
        5 -> {
            // Frost glints ripple across the top of each crystal field.
            for (i in 0..15) {
                val a = (tick/6+i+c.col*16) and 31
                val x = start+9+i*20
                val y = deck-154+wave[a]/12
                if (x !in 0..319 || y !in 0..239) continue
                r.fillRect(x,y,1,8+wave[(a+8) and 31]/34,spectrum[(tick/9+i)%7])
                if (i%4 == 0) r.drawSpark(x,y,2,MINT)
            }
        }
    }
}
