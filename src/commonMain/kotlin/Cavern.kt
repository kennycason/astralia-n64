package game.astralia

import com.kengine.render.RenderContext
import kotlin.math.abs

// Keep the framing of the horizontal passage while the player walks under a
// shaft. Follow actual motion instead of turning the camera on each wall kick.
internal class CavernCamera {
    private var pan = 0
    private var rise = 0
    private var lead = 0

    fun reset() {
        pan = 0
        rise = 0
        lead = 0
    }

    private fun ease(distance: Int, speed: Int, limit: Int): Int {
        if (distance == 0) return 0
        val goal = (distance/6 + distance.compareTo(0)).coerceIn(-limit,limit)
        val next = speed + (goal-speed).coerceIn(-1,1)
        return if (distance > 0) minOf(distance,next) else maxOf(distance,next)
    }

    fun follow(g: Astralia) {
        val p = g.body
        val c = g.here
        val limit = if (p.burst > 0) 10 else 6
        val ahead = if (g.aim.planted || !p.grounded) 0 else (p.vx/16).coerceIn(-35,35)
        lead += (ahead-lead).coerceIn(-2,2)
        val wantedX = when {
            c.instrument || c.trial && c.gates != 0 -> c.centerX
            g.hydraBattle -> p.x+((g.fight.x-p.x)*3/4).coerceIn(-103,103)
            g.inBattle -> p.x+((g.fight.x-p.x)/2).coerceIn(-92,92)
            g.guardianBurst.age < GuardianBurst.FLASH+10 && c.lair >= 0 ->
                p.x+((g.guardianBurst.x-p.x)/2).coerceIn(-92,92)
            else -> p.x+lead
        }
        // Allow enough of the adjacent stone to frame the cavern. Ease toward
        // the column center *before* reaching the narrow part of a vertical exit.
        val x = if (g.inBattle) wantedX.coerceIn(g.target.x+160,g.target.x+480) else frameX(c,wantedX)
        val above = p.y-c.y > 144 && c.exits and Way.N != 0
        val below = p.y-c.y < 96 && c.exits and Way.S != 0
        val tx = if (above || below) {
            val other = g.world.cells[c.id+if (above) Atlas.COLS else -Atlas.COLS]
            val gap = if (above) c.y+240-p.y else p.y-c.y
            x + (frameX(other,wantedX)-x)*(96-gap)/192
        } else x
        // A normal jump through an intersection stays in the vertical dead
        // zone. Landing on a higher shelf, climbing or falling moves the view.
        val ty = when {
            c.instrument || c.trial && c.gates != 0 -> c.y+110
            c.climb && p.grounded && p.y == c.y+16 -> c.y+107
            c.belfry -> c.y+124+(p.y-c.y-76).coerceIn(0,100)/3
            g.hydraBattle -> (g.target.y+110).coerceIn(p.y-36,p.y+94)
            g.inBattle -> (g.target.y+102).coerceIn(p.y-36,p.y+86)
            !p.grounded -> g.cameraY.coerceIn(p.y-22,p.y+88)
            else -> p.y+86 - (p.y-c.y-16).coerceIn(0,80)*3/4
        }
        pan = ease(tx-g.cameraX,pan,limit)
        rise = ease(ty-g.cameraY,rise,limit)
        g.cameraX += pan
        g.cameraY += rise
    }

    private fun frameX(c: Chunk, x: Int): Int {
        val west = if (c.exits and Way.W == 0) c.x+106 else c.x-36
        val east = if (c.exits and Way.E == 0) c.x+214 else c.x+356
        return x.coerceIn(west,east)
    }
}

// A one-screen viewport overlaps at most four cells. Only the connected
// component containing the player is visible. Its shape stays the same when
// crossing the seam, even when the upper row has a different set of exits.
internal class CavernWindow {
    private var col = 0
    private var row = 0
    private var visible = 0
    private var lensX = 0
    private var originX = 0
    private var originY = 0

    // The N64 host always draws the world mesh at (0,0,0). Use the sky
    // there and keep every GL translation local, even at the atlas edges.
    // The parallax offset cancels on all instances except the sky itself.
    fun beginScene(r: RenderContext, cx: Int, cy: Int, zone: Int) {
        // A distant moon should keep drifting west as we run east, even
        // across the old 512px turnarounds. Keep the atlas edges in view.
        val pan = (cx-Atlas.WIDTH/2)/144
        lensX = cx
        originX = cx-pan
        originY = cy
        r.drawWorld3D(WorldArt.SKY+zone,pan,0,300,512,0,500)
    }

    fun mesh(r: RenderContext, id: Int, x: Int, y: Int, z: Int, yaw: Int = 0, pitch: Int = 0, scale: Int = 1000) {
        r.drawMesh3D(id,x-originX,y-originY,z,yaw,pitch,scale)
    }

    // At depth zero the 300-unit camera projects one pixel per world unit.
    // Recess an object for occlusion while keeping its attachment on that
    // plane. Correct the camera-relative translation as well as the size.
    private fun offset(n: Int, depth: Int) = (n*depth+150*n.compareTo(0))/300

    fun anchored(r: RenderContext, id: Int, x: Int, y: Int, depth: Int, scale: Int = 1000,
                 yaw: Int = 0, pitch: Int = 0) {
        mesh(r,id,x+offset(x-lensX,depth),y+offset(y-originY,depth),
            -depth,yaw,pitch,scale+offset(scale,depth))
    }

    fun update(world: Atlas, here: Chunk, cx: Int, cy: Int) {
        col = if (cx < 160) -1 else (cx-160)/320
        row = if (cy < 120) -1 else (cy-120)/240
        val east = cx+159 >= (col+1)*320
        val north = cy+119 >= (row+1)*240
        val dx = here.col-col
        val dy = here.row-row
        visible = if (dx in 0..1 && dy in 0..1) 1 shl (dx+dy*2) else 0
        repeat(3) {
            val before = visible
            for (i in 0..3) if (visible and (1 shl i) != 0) {
                val side = i and 1
                val level = i shr 1
                val c = world.cells[(row+level)*Atlas.COLS+col+side]
                if (east && c.exits and (Way.E shr side) != 0)
                    visible = visible or (1 shl (i xor 1))
                if (north && c.exits and (Way.N shr level) != 0)
                    visible = visible or (1 shl (i xor 2))
            }
            if (before == visible) return
        }
    }

    fun shows(c: Chunk): Boolean {
        val x = c.col-col
        val y = c.row-row
        return x in 0..1 && y in 0..1 && visible and (1 shl (x+y*2)) != 0
    }

    fun stone(r: RenderContext, cx: Int, cy: Int, zone: Int, tick: Int) {
        for (i in 0..3) {
            if (visible and (1 shl i) != 0) continue
            val worldX = col+(i and 1)
            val worldY = row+(i shr 1)
            val x = worldX*320-cx+160
            val y = cy+120-(worldY+1)*240
            if (x <= -320 || x >= 320 || y <= -240 || y >= 240) continue
            r.fillRect(x,y,320,240,INK)
            // Fractures, facets and breathing geodes are fixed to world space.
            // Only submit pieces intersecting the screen, even along thin edges.
            for (j in 0..4) for (k in 0..3) {
                val u = x+j*64
                val v = y+k*60
                if (u !in -63..319 || v !in -59..239) continue
                val seed = ((j+worldX*5)*37+(k-worldY*4)*71+zone*13) and 63
                val a = u+12+seed%39
                val b = v+12+seed%35
                if (a >= 0) r.drawTriangle(u,v,a,b,u,v+60,0xff402221.toInt())
                if (b < 240) r.drawTriangle(u,v+60,a,b,u+64,v+60,0xff301722.toInt())
                if (a < 320) r.drawTriangle(u+64,v,a,b,u+64,v+60,0xff351c27.toInt())
                if (seed%3 != 0 || a !in -8..327 || b !in -6..251) continue
                r.drawTriangle(a-6,b+5,a,b-12,a+6,b+5,rockColors[zone])
                r.drawTriangle(a-2,b+2,a,b-12,a+4,b-1,if ((tick/8+seed) and 31 < 4)
                    Atlas.colors[zone] else 0xff8a5777.toInt())
                r.fillRect(a+6,b-7,2,3,rockColors[zone])
            }
        }
    }
}

internal val rockColors = intArrayOf(0xff603565.toInt(),0xff715232.toInt(),0xff364479.toInt(),
    0xff753950.toInt(),0xff515b31.toInt(),0xff77452f.toInt())
