package game.astra

import com.kengine.n64.N64Glb
import com.kengine.n64.N64World
import com.kengine.n64.N64World.Mesh
import com.kengine.n64.N64World.Point
import java.io.File
import kotlin.math.*

private const val NIGHT = 0x100f27
private const val STEEL = 0x354771
private const val SLATE = 0x22264b
private const val AQUA = 0x44ffe0
private const val ICE = 0xb8f4ff
private const val GOLD = 0xffb921
private const val RED = 0xff408f

fun main(args: Array<String>) {
    val room = N64World()
    val garden = args[2] == "garden"
    room.mesh(Art.LOTUS) { lotus(garden=garden) }
    room.mesh(Art.ROOT) { arch(AQUA) }
    room.mesh(Art.MOTH) { moth(1) }
    room.mesh(Art.FLAP) { moth(-1) }
    room.mesh(Art.PLUME) { gem(GOLD, 8, 14) }
    room.mesh(Art.PRISM) { gem(AQUA, 10, 14) }
    room.mesh(Art.ORBIT) { gem(RED, 10, 14) }
    if (garden) {
        val pilot = N64Glb(File(args[1]), unitsPerMeter = 1.0)
        println(pilot.report())
        for (i in Art.IDLE..Art.FIRE) room.pose(i, pilot, "Stances", (i - Art.IDLE) / 16.0)
        room.animation(Art.WALK, pilot, "Stride")
        room.animation(Art.RUN, pilot, "Sprint")
        room.mesh(Art.SKY) { dusk() }
        room.mesh(Art.PLATE) { stone(64, 100, -100) }
        room.mesh(Art.LEDGE) { stone(128, 16, 0) }
        room.mesh(Art.SPINE) { stone(64, 176, 0) }
        room.mesh(Art.REEDS) { reeds() }
        room.mesh(Art.STARS) {
            for (i in 0..4) {
                val x = i * 64 - 128
                val y = 90 + i * 79 % 128
                val color = if (i % 2 == 0) 0xae76be else 0x668cca
                panel(x-1,y,x+1,320,0,0x372d60)
                quad(color,Point(x,y+15,1),Point(x+4,y,1),Point(x,y-15,1),Point(x-4,y,1))
                quad(color,Point(x,y+3,2),Point(x+12,y,2),Point(x,y-3,2),Point(x-12,y,2))
                panel(x-1,y-35,x+1,y-31,1,ICE)
            }
        }
        room.mesh(Art.SEAL) {
            panel(0, 0, 64, 64, -9, 0x463075)
            for (i in 0..6) panel(4+i*9, 0, 6+i*9, 64, 0, 0x8664bc)
            panel(58, 0, 64, 64, 3, AQUA)
            eye(32, 31, 9, AQUA)
        }
        room.mesh(Art.CROWN) { arch(RED) }
        room.mesh(Art.PULSE) { gem(GOLD, 4, 4) }
        room.mesh(Art.RAY) { gem(AQUA, 6, 6) }
        room.mesh(Art.STAR) { gem(RED, 4, 4) }
        room.mesh(Art.SHADOW) {
            quad(NIGHT,Point(-12,0,0),Point(0,0,-8),Point(12,0,0),Point(0,0,8))
        }
    } else {
        room.mesh(WorldArt.GATEHOUSE) { gatehouse() }
        room.mesh(WorldArt.PORTAL) { portal() }
        room.mesh(WorldArt.FLOOR) { ledge(320, false) }
        room.mesh(WorldArt.BRIDGE) { ledge(320, true) }
        room.mesh(WorldArt.WALL) { cliff(224) }
        room.mesh(WorldArt.SHAFT_WALL) { cliff(240) }
        room.mesh(WorldArt.STEP) { ledge(128, true) }
        room.mesh(WorldArt.TUNNEL) {
            box(0,0,-8,64,48,2,SLATE)
            panel(1,0,63,4,4,GOLD)
            panel(1,45,63,48,4,ICE)
            eye(32,24,6,GOLD)
        }
        room.mesh(WorldArt.SHELF) { ledge(96,true) }
        room.mesh(WorldArt.CRAG) { rock(128,64,true) }
        room.mesh(WorldArt.ROCK) { rock(64,48,false) }
        room.mesh(WorldArt.CAVE) { grotto(false) }
        room.mesh(WorldArt.MOUTH) { grotto(true) }
        room.mesh(WorldArt.GROTTO_WEST) { cavern(-1) }
        room.mesh(WorldArt.GROTTO_INNER) { cavern(0) }
        room.mesh(WorldArt.GROTTO_EAST) { cavern(1) }
        room.mesh(WorldArt.COAST) { coast() }
        room.mesh(WorldArt.LANCET) { lancet(false) }
        room.mesh(WorldArt.TRACERY) { lancet(true) }
        room.mesh(WorldArt.GEAR) { cog() }
        room.mesh(WorldArt.WORKS) { engineHouse() }
        room.mesh(WorldArt.FRONDS) { fronds() }
        room.mesh(WorldArt.CITY) { city() }
        room.mesh(WorldArt.GALLERY) { gallery() }
        for (z in 0 until Atlas.ZONES) {
            room.mesh(WorldArt.SKY+z) { horizon(z) }
            if (z > 0) room.mesh(WorldArt.GROWTH+z) { flora(z) }
            room.mesh(WorldArt.SPROUT+z) { if (z == 0) lotus(single=true) else flora(z,true) }
            room.mesh(WorldArt.GUARDIAN+z) { guardian(z) }
            if (z > 0) room.mesh(WorldArt.CREATURE+z-1) { creature(z) }
        }
    }
    println(room.report())
    val header = File(args[0])
    header.parentFile.mkdirs()
    header.writeText(room.header())
}

private fun Mesh.panel(l: Int, b: Int, r: Int, t: Int, z: Int, rgb: Int) {
    quad(rgb,Point(l,b,z),Point(r,b,z),Point(r,t,z),Point(l,t,z))
}

private fun Mesh.disk(x: Int, y: Int, z: Int, radius: Int, rgb: Int) {
    fun rim(i: Int): Point {
        val angle = i * PI / 14
        return Point(x + (radius*cos(angle)).roundToInt(), y + (radius*sin(angle)).roundToInt(), z)
    }
    for (i in 0..27) triangle(rgb,Point(x,y,z),rim(i),rim(i+1))
}

private fun Mesh.dusk() {
    // Sky, satellite and terrain are on separate depth planes for parallax.
    val shades = intArrayOf(0xfd8977,0xea707d,0xd55a83,0xb34985,0x914084,
        0x793c82,0x5e357c,0x493071,0x392968,0x2d2559,0x241e50,0x211a46,0x19153b)
    for (i in shades.indices) panel(-1100,i*68-220,2300,i*68-152,-1450,shades[i])
    panel(-1100,-740,2300,-220,-1450,shades[0])
    panel(-1100,664,2300,1250,-1450,0x141335)
    for (i in 0 until 76) {
        val x = i*283%2500-620
        val y = 174 + (i*167)%880
        val w = if (i%5==0) 6 else 3
        panel(x-w,y-w,x+w,y+w,-1310,0xffddc5)
    }
    // Non-overlapping rings retain their colors on the N64 depth buffer.
    fun rim(i: Int, r: Int): Point {
        val a = i * PI / 16
        return Point(460 + (r*cos(a)).roundToInt(), 276 + (r*sin(a)).roundToInt(), -1150)
    }
    fun band(r: Int, radius: Int, color: Int) {
        for (i in 0..31) quad(color, rim(i,r), rim(i+1,r), rim(i+1,radius), rim(i,radius))
    }
    band(201, 211, 0xe35791)
    band(154, 175, 0xff8c64)
    band(102, 154, 0xffbe76)
    band(66, 102, 0xffe7a3)
    disk(460,276,-1150,67,0x582863)
    disk(447,295,-1010,18,0xfff3b1)
    disk(1100,362,-940,49,0xeba1cb)
    for (i in 0..13) {
        val x = -540 + i*178
        val y = 40 + i*79%184
        val z = -715 + i*11
        triangle(0x58366d,Point(x-220,-245,z),Point(x,y,z),Point(x+226,-245,z))
        triangle(0x9e5482,Point(x,y,z+15),Point(x+65,-160,z+15),Point(x+178,-148,z+15))
    }
    for (i in 0..19) {
        val x = i * 100 - 375
        val y = 12 + i*79%103
        val z = -400 + i*6
        panel(x,-128,x+62,y,z,0x322552)
        panel(x+12,y,x+51,y+18,z,0x322552)
        panel(x+17,y+18,x+20,y+39,z,0x322552)
        panel(x+6,y-10,x+39,y-6,z+10,0xe66f8d)
        panel(x+51,y-47,x+56,y-6,z+10,0x5c477f)
    }
}

private fun Mesh.stone(width: Int, height: Int, base: Int) {
    val top = base + height
    box(0, base, -20, width, top, 15, 0x4f4682)
    panel(0, base, width, top - 5, 17, SLATE)
    panel(0, top - 4, width, top - 1, 18, AQUA)
    panel(0, top - 1, width, top, 19, ICE)
    for (x in 8 until width step 16) {
        val y = top - 7
        triangle(if (x % 32 == 8) GOLD else STEEL, Point(x-4,y,20),Point(x+4,y,20),Point(x,y-6,20))
    }
    if (height <= 16) return
    for (x in 0 until width step 32) {
        panel(x+2,base,x+30,top-16,20,NIGHT)
        panel(x+4,base,x+7,top-18,22,STEEL)
        panel(x+22,base,x+26,top-28,22,0x432b68)
    }
    if (height > 120) {
        eye(32, 110, 26, GOLD)
        for (y in 12..90 step 18) panel(31,y,33,y+6,26,GOLD)
    }
}

private fun Mesh.gem(color: Int, w: Int, h: Int) {
    val ring = arrayOf(Point(w,0,0),Point(0,0,w),Point(-w,0,0),Point(0,0,-w))
    for (i in ring.indices) {
        val a = ring[i]
        val b = ring[(i+1)%4]
        triangle(if (i%2==0) 0xfff6bd else color, a,b,Point(0,h,0))
        triangle(if (i%2==0) color else 0x983878, b,a,Point(0,-h,0))
    }
}

private fun Mesh.eye(x: Int, y: Int, z: Int, light: Int) {
    quad(light,Point(x-15,y,z),Point(x,y+10,z),Point(x+15,y,z),Point(x,y-10,z))
    quad(NIGHT,Point(x-5,y,z+1),Point(x,y+9,z+1),Point(x+5,y,z+1),Point(x,y-9,z+1))
    panel(x-1,y-3,x+2,y+3,z+2,ICE)
}

private fun Mesh.arch(light: Int) {
    panel(-21,0,21,52,-10,NIGHT)
    triangle(NIGHT,Point(-21,52,-10),Point(21,52,-10),Point(0,73,-10))
    for (s in listOf(-1,1)) {
        val x = s*21
        box(x-3,0,-10,x+3,52,0,STEEL)
        panel(x-1,0,x+1,52,1,light)
        quad(light,Point(x,50,2),Point(0,70,2),Point(0,74,2),Point(x,54,2))
        triangle(light,Point(x-3,52,0),Point(x+3,52,0),Point(x,66,0))
    }
    eye(0,49,3,light)
}

private fun Mesh.moth(flap: Int) {
    for (s in listOf(-1,1)) {
        triangle(0x663285,Point(0,-4,-2),Point(s*24,flap*17,-2),Point(s*18,-11,-2))
        triangle(RED,Point(0,0,-1),Point(s*24,flap*17,-1),Point(s*13,flap*2,-1))
        triangle(AQUA,Point(s*10,-2,0),Point(s*20,-7,0),Point(s*12,-14,0))
    }
    quad(NIGHT,Point(-17,0,1),Point(0,13,1),Point(17,0,1),Point(0,-13,1))
    eye(0,0,2,GOLD)
}

private fun Mesh.lotus(single: Boolean = false, garden: Boolean = false) {
    // Dark silhouettes anchor the luminous petals behind the playable plane.
    val spread = if (single) 0 else 3
    for (i in -spread..spread) {
        val x = i*43
        val y = if (single) 57 else 35+abs(i)*24
        panel(x-4,-12,x+4,y,if (garden) -10 else 0,0x331952)
        quad(0x4b2769,Point(x,y-15,0),Point(x-21,y+16,0),Point(x,y+50,0),Point(x+21,y+16,0))
        for (s in listOf(-1,1)) {
            triangle(0x752962,Point(x,y-11,2),Point(x+s*36,y+34,2),Point(x+s*7,y+19,2))
            triangle(0xaa5698,Point(x,y-11,4),Point(x+s*19,y+16,4),Point(x,y+6,4))
        }
        panel(x-2,y+12,x+2,y+21,6,0xf3948d)
    }
}

private fun Mesh.reeds() {
    for (i in -4..4) {
        val x = i*34
        val y = 38+(i+4)*87%150
        panel(x-3,-10,x+3,y,-6,0x271943)
        panel(x-1,0,x+1,y,0,0x44618a)
        quad(0x174869,Point(x,y-18,2),Point(x-11,y,2),Point(x,y+22,2),Point(x+11,y,2))
        triangle(0x39cfc5,Point(x-6,y,3),Point(x,y+16,3),Point(x+6,y,3))
        panel(x-1,y+28,x+1,y+32,4,ICE)
    }
}

private val hue = intArrayOf(0xff568d,0x52ffca,0xff962e,0xd59dff,0xc5ff64,0x82eaff)
private val deep = intArrayOf(0x502660,0x104262,0x612038,0x372669,0x113737,0x203a6a)
private val haze = intArrayOf(0xdd668b,0x197d89,0xe35849,0x840e30,0x4d247d,0x446499)

private fun Mesh.ledge(w: Int, pass: Boolean) {
    // Separate bands avoid depth ties across the full width of a platform.
    panel(0,0,w,3,0,0x57547a)
    panel(0,3,w,13,0,if (pass) 0x3b3865 else 0x211c44)
    panel(0,13,w,16,0,if (pass) AQUA else 0xb5a0da)
    for (x in 16 until w step 32) {
        if (pass) triangle(ICE,Point(x-5,11,6),Point(x,6,6),Point(x+5,11,6))
        else panel(x-2,6,x+2,11,3,0x696592)
    }
}

private fun Mesh.horizon(z: Int) {
    // A moving backdrop anchored to the camera keeps coordinates small in a large world.
    fun mix(a: Int, b: Int, t: Int): Int {
        fun channel(n: Int) = (((a shr n and 255)*(16-t) + (b shr n and 255)*t)/16) shl n
        return channel(16) or channel(8) or channel(0)
    }
    for (i in 0..16) panel(-820,i*50-420,820,i*50-370,-520,mix(haze[z],0x0b0b28,i))
    // Pinpricks and wandering satellites above the ridge.
    for (i in 0..6) {
        val u = (i*219+z*37)%930-465
        val v = (i*133+57*z)%220+42
        val n = if (i%3 == 0) 10 else 6
        val color = if (i%2 == 0) 0xdaa5ce else 0x8ee2dd
        quad(color,Point(u,v-n,-450),Point(u-2,v,-450),Point(u,v+n,-450),Point(u+2,v,-450))
        panel(u-n+2,v-1,u+n-2,v+1,-448,color)
    }
    for (i in 0..39) {
        val x = (i*193)%1100-550
        val y = (i*101)%490-140
        panel(x,y,x+4,y+4,-440,if (i%3 == 0) hue[z] else 0xffdcce)
    }
    val x = if (z%2 == 0) 126 else -131
    val y = 96
    if (z == 1) {
        storm()
        return
    } else if (z == 3) {
        ossuary()
        return
    } else if (z == 4) {
        for (i in -1..1) sporeEye(i*283+36,if (i == 0) 104 else 173,if (i == 0) 128 else 82,i == 0)
    } else if (z == 5) {
        aurora()
    } else {
        disk(x,y,-400,108,hue[z])
        disk(x,y,-370,92,if (z == 0) 0xffd275 else deep[z])
        disk(x,y,-340,68,if (z == 0) 0x692860 else hue[z])
        disk(x-5,y+9,-310,50,NIGHT)
        disk(x-16,y+29,-288,11,ICE)
        if (z == 0) {
            for (i in 0..26) {
                val a = i*PI/13.5
                val u = x+(141*cos(a)).roundToInt()
                val v = y+(30*sin(a)).roundToInt()+(u-x)/3
                panel(u-2,v-2,u+2,v+2,if (i<14) -409 else -282,if (i%3==0) AQUA else 0xe49acb)
            }
        }
    }
    for (i in 0..12) {
        val l = i*78-480
        val h = i*137%131 - 58
        triangle(deep[z],Point(l-104,-302,-238),Point(l,h,-238),Point(l+106,-302,-238))
        triangle(0x1e193b,Point(l+24,-309,-207),Point(l+62,h-55,-207),Point(l+164,-309,-207))
    }
}

// Paint these at bake time. They share the same six sky and foliage
// slots as the quieter districts and need no per-frame geometry uploads.
private val spectrum = intArrayOf(0xff5989,0xff9452,0xffdf73,0x67efaf,0x3bcaf7,0x7968ed,0xd868f6)

private fun Mesh.aurora() {
    // A continuous folded ribbon and its reflection in the hanging ice.
    fun point(i: Int, band: Int): Point {
        val crest = 144 + 64*sin(i*0.39+0.8) + 24*cos(i*0.66)
        val width = 12 + 4*sin(i*0.53)
        return Point(-432+i*36,(crest+(3-band)*width).roundToInt(),-400)
    }
    for (i in 0 until 24) {
        for (j in spectrum.indices)
            quad(spectrum[j],point(i,j),point(i+1,j),point(i+1,j+1),point(i,j+1))
        val p = point(i,7)
        if (i%3 != 2) {
            val k = i*5%7
            val x = -432+i*36
            val h = 110+i*59%136
            triangle(0x284d91,Point(x-23,340,-423),Point(x+30,340,-423),Point(x+22,h,-423))
            triangle(0x5180bc,Point(x+28,340,-420),Point(x+8,340,-420),Point(x+22,h,-420))
            val y = p.y-16-i*11%46
            panel(x-1,y,x+1,p.y,-397,0x7e9ed7)
            quad(spectrum[k],Point(x,y-13,-390),Point(x-6,y,-390),Point(x,y+13,-390),Point(x+6,y,-390))
        }
    }
}

private fun Mesh.sporeEye(x: Int, y: Int, radius: Int, clockwise: Boolean) {
    val colors = intArrayOf(0x922cb3,0x47135d,0x1eb5ac,0x23617f,0xe541a8,0x59166f)
    fun petal(i: Int, layer: Int): Point {
        val a = i*PI/12+layer*(if (clockwise) 0.32 else -0.32)
        val r = radius*(1.0-0.145*layer)*(if (i%2 == 0) 1.18 else 0.91)
        return Point(x+(r*cos(a)).roundToInt(),y+(r*sin(a)).roundToInt(),-392+4*layer)
    }
    for (j in colors.indices) for (i in 0..23)
        triangle(colors[j],Point(x,y,-392+4*j),petal(i,j),petal(i+1,j))
    quad(0xb2ee60,Point(x-35,y,-364),Point(x,y+19,-364),Point(x+35,y,-364),Point(x,y-19,-364))
    quad(0x241642,Point(x-8,y,-361),Point(x,y+18,-361),Point(x+8,y,-361),Point(x,y-18,-361))
    panel(x-4,y+5,x+1,y+10,-358,ICE)
}

// The red eclipse frames a horned skull. Keep the bottom third dark so
// floor hazards, the runner and the Hydra's attack markers read clearly.
private fun Mesh.ossuary() {
    val x = -94
    val y = 108
    val ash = 0x100b20
    disk(x,y,-406,151,0x94102f)
    disk(x,y,-398,139,0xfe4639)
    disk(x,y,-386,118,ash)
    for (i in -6..6) {
        val u = 76*i
        val h = 59+(i+6)*71%94
        triangle(0x410d2c,Point(u-72,-214,-337),Point(u,h,-337),Point(u+47,-214,-337))
        triangle(0xa41933,Point(u-11,h-34,-334),Point(u,h,-334),Point(u+9,h-81,-334))
    }
    skull(x,y,-310,3)
    for (i in -6..6) {
        val u = i*65
        val h = -102+(i+6)*47%58
        triangle(ash,Point(u-62,-272,-236),Point(u,h+80,-236),Point(u+49,-272,-236))
        triangle(0xe32425,Point(u-25,-253,-228),Point(u,h,-228),Point(u+6,-253,-228))
        triangle(0xff7738,Point(u-8,-254,-220),Point(u,h-32,-220),Point(u+4,-254,-220))
    }
}

private fun Mesh.skull(x: Int, y: Int, z: Int, scale: Int) {
    fun p(u: Int, v: Int, layer: Int) = Point(x+u*scale,y+v*scale,z+layer)
    val bone = if (scale == 1) 0x95627b else 0xc07178
    val shade = 0x6b304f
    val dark = 0x160e23
    for (d in -1..1 step 2) {
        if (scale > 1) {
            quad(shade,p(d*15,4,0),p(d*28,5,0),p(d*38,24,0),p(d*13,14,0))
            triangle(bone,p(d*25,13,1),p(d*38,24,1),p(d*41,47,1))
            triangle(bone,p(d*19,8,1),p(d*25,13,1),p(d*32,15,1))
        }
        quad(bone,p(0,20,2),p(d*13,18,2),p(d*21,6,2),p(0,0,2))
        quad(bone,p(0,2,2),p(d*21,6,2),p(d*16,-11,2),p(0,-15,2))
        triangle(shade,p(d*20,6,3),p(d*16,-11,3),p(d*9,-10,3))
        quad(dark,p(d*3,0,5),p(d*16,6,5),p(d*14,-5,5),p(d*5,-8,5))
        triangle(0xff3828,p(d*6,-3,6),p(d*12,0,6),p(d*9,-5,6))
        for (k in 0..1) {
            val a = d*(1+6*k)
            quad(bone,p(a,-12,3),p(a+d*4,-11,3),p(a+d*4,-17,3),p(a,-20,3))
        }
    }
    triangle(dark,p(0,-6,5),p(-3,-12,5),p(3,-12,5))
}

private fun Mesh.bones(single: Boolean) {
    val spread = if (single) 0 else 2
    for (i in -spread..spread) {
        val x = i*73
        val h = 36+(i+2)*47%68
        if (i%2 == 0) {
            // Black iron pikes with burnt edges.
            triangle(0x140c22,Point(x-16,0,0),Point(x+5,h+30,0),Point(x+13,0,0))
            triangle(0x912438,Point(x+5,h+30,1),Point(x+5,h-23,1),Point(x+9,h-42,1))
            continue
        }
        panel(x-3,0,x+3,h,0,0x784258)
        for (d in -1..1 step 2) for (j in 0..3) {
            val y = h-22-j*10
            val end = x+d*(25-j*3)
            quad(0x945368,Point(x,y,1),Point(end,y-4,1),Point(end,y-9,1),Point(x,y-4,1))
            triangle(0x72304d,Point(end,y-4,2),Point(end,y-9,2),Point(end-d*4,y-17,2))
        }
        skull(x,h,2,1)
    }
}

private fun Mesh.flora(z: Int, single: Boolean = false) {
    if (z == 3) return bones(single)
    val spread = if (single) 0 else 3
    for (i in -spread..spread) {
        val x = 45*i
        val h = if (single) 77 else 28 + (i+3)*109%113
        val tilt = if (single) 11 else (i%2)*12
        when (z) {
            1 -> { // Kelp spires and suspended air bubbles.
                quad(0x164e65,Point(x-6,0,0),Point(x+6,0,0),Point(x+tilt+8,h,0),Point(x+tilt-7,h,0))
                for (s in listOf(-1,1)) triangle(0x267c86,Point(x,h/3,2),Point(x+s*23,h/2+19,2),Point(x,h/2,2))
                panel(x+tilt-3,h,x+tilt+3,h+6,2,0x38cca8)
                panel(x-9,h+25,x-6,h+28,2,0x77ded9)
            }
            2 -> { // Forked obsidian trunks.
                triangle(0x39142f,Point(x-18,0,0),Point(x+8,0,0),Point(x+tilt,h+42,0))
                for (s in listOf(-1,1)) triangle(0x581c33,Point(x,h/2,1),Point(x+s*30,h+28,1),Point(x,h,1))
                panel(x,h-17,x+3,h,3,0xe85729)
            }
            4 -> {
                val tint = if (i%2 == 0) 0xc3379f else 0x209d9e
                quad(0x251740,Point(x-8,0,0),Point(x+4,0,0),Point(x+10,h,0),Point(x,h,0))
                panel(x+1,h-24,x+4,h,2,tint)
                triangle(0x501761,Point(x-26,h,3),Point(x+4,h-13,3),Point(x+34,h,3))
                quad(tint,Point(x-26,h,4),Point(x-6,h+19,4),Point(x+12,h+22,4),Point(x+34,h,4))
                for (d in -1..1) {
                    val u = x+4+d*12
                    val v = h+11-abs(d)*5
                    quad(if (d == 0) 0xc6ef69 else 0x562457,Point(u-4,v,6),Point(u,v-5,6),Point(u+4,v,6),Point(u,v+5,6))
                }
            }
            5 -> {
                val u = x+tilt
                triangle(0x20366a,Point(x-26,0,0),Point(u,h+28,0),Point(x+18,0,0))
                triangle(0x4267a6,Point(x-22,8,3),Point(u,h+28,3),Point(u,h/2,3))
                triangle(spectrum[i+3],Point(x-10,h/2+18,5),Point(u,h+28,5),Point(u,h/2+9,5))
                panel(u-2,h+34,u+1,h+38,6,ICE)
            }
            else -> { // Crystals.
                quad(0x3d296c,Point(x-17,h/2,0),Point(x,0,0),Point(x+19,h/2,0),Point(x,h+20,0))
                triangle(0x8365bd,Point(x-17,h/2,2),Point(x,h+20,2),Point(x-6,h/2+8,2))
                panel(x-2,h+33,x+2,h+38,2,0xddadff)
            }
        }
    }
}

private fun Mesh.guardian(z: Int) {
    if (z == 3) return hydraCrown()
    if (z == 4) return colony()
    if (z == 5) return bell()
    val tint = hue[z]
    for (s in listOf(-1,1)) {
        when (z) {
            0 -> for (i in 0..3) { // A many-winged lantern.
                val t = 52 - i*23
                triangle(deep[z],Point(0,0,-5),Point(s*(66-i*4),t,-5),Point(s*36,t-24,-5))
                triangle(tint,Point(s*20,0,-3),Point(s*(66-i*4),t,-3),Point(s*42,t-13,-3))
            }
            1 -> for (i in 1..4) {
                val x = s*11*i
                quad(0x258694,Point(x-5,14,-4),Point(x+4,12,-4),Point(x+s*9,-34-i*4,-4),Point(x,-17,-4))
                triangle(tint,Point(x,-20,-2),Point(x+s*9,-34-i*4,-2),Point(x+s*5,-52-i*3,-2))
            }
            2 -> {
                triangle(0xff6a22,Point(s*7,0,-5),Point(s*54,65,-5),Point(s*42,5,-5))
                for (i in 1..3) triangle(GOLD,Point(s*31,i*9,-3),Point(s*28,i*15+23,-3),Point(s*48,i*11,-3))
                triangle(tint,Point(s*14,0,0),Point(s*44,-6,0),Point(s*18,-43,0))
            }
        }
    }
    if (z == 1) {
        for (s in listOf(-1,1)) {
            quad(0x24adbb,Point(0,42,0),Point(s*33,27,0),Point(s*53,-5,0),Point(0,-5,0))
            triangle(0x89ffca,Point(0,42,4),Point(s*27,24,4),Point(s*45,0,4))
            panel(s*11-3,6,s*11+3,15,6,NIGHT)
            panel(s*11-1,10,s*11+1,14,9,ICE)
        }
        panel(-52,-7,52,-3,9,0xb8fcf5)
        return
    }
    if (z == 2) {
        for (s in listOf(-1,1)) {
            quad(if (s > 0) 0xe0ac82 else 0xffe1a1,Point(0,26,2),Point(s*26,12,2),Point(s*11,-22,2),Point(0,-29,2))
            triangle(NIGHT,Point(s*20,9,7),Point(s*5,3,7),Point(s*13,-4,7))
            panel(s*13-2,1,s*13+2,5,10,RED)
        }
        triangle(NIGHT,Point(-6,-17,10),Point(6,-17,10),Point(0,-23,10))
        return
    }
    disk(0,0,1,32,tint)
    disk(0,0,5,27,NIGHT)
    eye(0,0,10,if (z==2) GOLD else ICE)
    for (s in listOf(-1,1)) triangle(tint,Point(-6,s*16,11),Point(6,s*16,11),Point(0,s*23,11))
}

// The Violet Deep enemies are young hydras. They share a crown mesh
// with Iris so the articulated neck and root fit the same 64-slot bank.
private fun Mesh.hydraScale() {
    for (s in listOf(-1,1)) {
        quad(0x291348,Point(0,20,0),Point(17*s,7,0),Point(14*s,-10,1),Point(0,-19,1))
        triangle(0x7c48ad,Point(0,12,4),Point(19*s,8,4),Point(0,-12,4))
        triangle(0x4f2f85,Point(0,-11,7),Point(12*s,4,7),Point(0,8,7))
        triangle(0xcb81e5,Point(0,11,9),Point(13*s,8,9),Point(0,6,9))
    }
}

private fun Mesh.hydraCrown() {
    for (s in listOf(-1,1)) {
        // Back-swept horns, a layered gill fan and hooked ivory fangs.
        triangle(0x7f37ae,Point(8*s,8,-4),Point(33*s,29,-4),Point(24*s,-3,-4))
        triangle(0xff6ca5,Point(8*s,8,-2),Point(33*s,29,-2),Point(19*s,8,-2))
        for (i in 0..2) {
            val y = 12-i*10
            triangle(if (i==1) 0xe05baf else 0x7954d3,
                Point(12*s,y,0),Point((37-i*4)*s,y-3,0),Point(10*s,y-15,0))
        }
        quad(0x412575,Point(0,21,3),Point(23*s,7,3),Point(13*s,-15,3),Point(0,-21,3))
        triangle(0xa38af8,Point(0,21,5),Point(23*s,7,5),Point(0,10,5))
        triangle(0xf9a350,Point(0,18,8),Point(5*s,13,8),Point(0,8,8))
        triangle(0x150e2e,Point(0,-22,7),Point(15*s,-8,7),Point(0,-7,7))
        triangle(ICE,Point(7*s,-8,10),Point(14*s,-7,10),Point(9*s,-20,10))
        triangle(RED,Point(0,-25,12),Point(12*s,-14,12),Point(0,-18,12))
    }
    quad(NIGHT,Point(0,11,12),Point(18,4,12),Point(0,-7,12),Point(-18,4,12))
    eye(0,2,15,GOLD)
}

private fun Mesh.creature(z: Int) {
    if (z == 3) return hydraScale()
    for (s in listOf(-1,1)) {
        when (z) {
            1 -> triangle(AQUA,Point(0,-7,0),Point(s*26,10,0),Point(s*7,9,0))
            2 -> for (i in 0..2) triangle(GOLD,Point(s*i*7,-7,0),Point(s*(i*7+4),15-i*4,0),Point(s*(i*7+7),-9,0))
            4 -> {
                triangle(0xd3ff54,Point(0,22,0),Point(s*24,1,0),Point(0,0,0))
                triangle(0x438057,Point(0,0,0),Point(s*18,0,0),Point(s*9,-18,0))
            }
            5 -> triangle(0x88d4f8,Point(0,-24,0),Point(s*16,7,0),Point(0,19,0))
            else -> triangle(0x8752dc,Point(s*16,0,0),Point(0,s*21,0),Point(-s*16,0,0))
        }
    }
    eye(0,0,3,hue[z])
}

// Keep the boundaries on the player plane all the way to the next
// block. The zigzag seam breaks up long uninterrupted shaft walls.
private fun Mesh.cliff(h: Int) {
    var a = Point(7,0,0)
    for (i in 0..5) {
        val lo = i*h/6
        val hi = (i+1)*h/6
        val b = Point(if (i == 5) 7 else if (i%2 == 0) 13 else 4,hi,0)
        val l = Point(0,lo,0)
        val r = Point(16,lo,0)
        val u = Point(0,hi,0)
        val v = Point(16,hi,0)
        triangle(0x302444,l,a,b)
        triangle(if (i%2 == 0) 0x695689 else 0x433963,l,b,u)
        triangle(0x211936,a,r,v)
        triangle(if (i%2 == 0) 0x44305d else 0x635080,a,v,b)
        a = b
    }
}

private fun Mesh.rock(w: Int, h: Int, roof: Boolean) {
    panel(0,0,w,h,0,0x211936)
    for (i in 0 until w/16) {
        val x = i*16
        val y = if (roof) 5+(i*19)%22 else h-(i*13)%18
        triangle(0x594773,Point(x,if (roof) h else 0,3),Point(x+16,if (roof) h else 0,3),Point(x+8,y,3))
        triangle(0x373253,Point(x,0,6),Point(x+9,h,6),Point(x+16,h/2,6))
    }
    if (roof) panel(0,0,w,3,9,0x91749c) else panel(0,h-3,w,h,9,0xffb56d)
}

// Cut a ragged opening at the outside end of each cave. The continuous
// blue seam at the back of the chamber is lit by falling water.
private fun Mesh.cavern(open: Int) {
    val left = if (open == -1) 0 else -160
    val right = if (open == 1) 0 else 160
    val rim = intArrayOf(146,110,82,59,26,14,27,39,74,108,146)
    for (i in 0..9) {
        val y = i*24
        val c = when (i) {
            0,1 -> 0x122039
            2,3 -> 0x245577
            4 -> 0x21476d
            5 -> 0x20395b
            6 -> 0x18284b
            else -> 0x151936
        }
        panel(left,y,right,y+24,0,c)
        if (open != 0) {
            quad(c,Point(0,y,0),Point(0,y+24,0),Point(open*rim[i+1],y+24,0),Point(open*rim[i],y,0))
        }
    }
    val spans = (right-left)/40
    for (i in 0 until spans) {
        val x = left+i*40
        val h = 82+(i*47+open*13)%59
        triangle(0x193552,Point(x,32,1),Point(x+26,h,1),Point(x+40,32,1))
        triangle(0x16203b,Point(x,240,1),Point(x+32,112+i*29%74,1),Point(x+40,240,1))
        if (i%3 == 1) {
            panel(x+6,58,x+16,170,2,0x316f8b)
            panel(x+7,58,x+9,167,3,0x59a7ac)
            panel(x+21,56,x+23,175,2,0x4386a0)
            panel(x+2,58,x+27,61,4,0x78b4c1)
            triangle(0x141b35,Point(x-10,203,5),Point(x+34,185,5),Point(x+2,151,5))
        }
        val top = 58+i*17%26
        triangle(0x10182f,Point(x,0,5),Point(x+29,top,5),Point(x+42,0,5))
        panel(x+4,52,x+16+i*7%19,54,6,0x4583a4)
    }
    if (open != 0) {
        // Taper the ceiling and the sill back toward the open sky.
        triangle(0x14142d,Point(0,120,7),Point(open*140,240,7),Point(0,240,7))
        triangle(0x182643,Point(0,104,7),Point(open*148,0,7),Point(0,0,7))
        triangle(0x254066,Point(0,117,8),Point(open*39,161,8),Point(open*22,105,8))
    }
}

// The lip hangs directly from the roof. Open up the center of a cave
// mouth to frame the landscape behind it.
private fun Mesh.grotto(mouth: Boolean) {
    for (i in 0..9) {
        val x = -160+i*32
        val center = minOf(i,9-i)
        val length = if (mouth) 94-center*21 else 38+(i*47)%48
        val tip = x+6+(17*i)%20
        val y = -length
        triangle(0x312445,Point(x,0,0),Point(x+32,0,0),Point(tip,y,0))
        triangle(0x473050,Point(x,0,1),Point(tip,y,1),Point(tip-4,y/2,1))
        if (center >= 3 && mouth) continue
        val lip = y*2/3
        quad(0x19152f,Point(x,0,2),Point(x+32,0,2),Point(x+32,lip+14,2),Point(x,lip,2))
        triangle(0x21182f,Point(x+3,lip+4,3),Point(x+16,lip+12,3),Point(x+10,lip-16,3))
        if (i%3 == 0) panel(tip-2,y+7,tip+1,y+11,4,0x878bbf)
    }
}

private fun Mesh.bell() {
    for (s in listOf(-1,1)) {
        quad(0x334979,Point(0,42,0),Point(s*25,24,0),Point(s*36,-19,0),Point(0,-23,0))
        triangle(0x8ec8f0,Point(s*20,24,5),Point(s*24,-18,5),Point(s*33,-18,5))
        for (i in 0..2) {
            val y = i*13
            triangle(if (i==1) ICE else 0x43abdf,Point(s*25,y-12,1),Point(s*61,y+16,1),Point(s*39,y-19,1))
        }
    }
    panel(-5,35,5,48,3,GOLD)
    panel(-9,39,9,44,5,ICE)
    panel(-42,-24,42,-16,10,0x6ee9ff)
    panel(-44,-28,44,-24,12,0x164570)
    disk(0,-29,7,9,GOLD)
    quad(ICE,Point(0,22,6),Point(12,4,6),Point(0,-11,6),Point(-12,4,6))
    triangle(NIGHT,Point(0,15,10),Point(-6,0,10),Point(6,0,10))
}

private fun Mesh.colony() {
    for (s in listOf(-1,1)) {
        for (i in 0..2) {
            val x = s*(19+i*15)
            val y = 20-i*11
            triangle(0x413c53,Point(0,-4,1),Point(x,y,1),Point(x,-31,1))
            triangle(0x59cf98,Point(x,-30,4),Point(x+s*14,-12,4),Point(x,-8,4))
        }
        quad(0x387755,Point(0,2,5),Point(s*51,-2,5),Point(s*26,31,5),Point(0,41,5))
        triangle(0xb2ee68,Point(0,41,9),Point(s*36,22,9),Point(s*51,-2,9))
        triangle(0xf8cf89,Point(0,-7,10),Point(s*51,-2,10),Point(s*34,7,10))
        for (i in 0..2) panel(s*(9+9*i)-2,20-i*4,s*(9+9*i)+2,25-i*4,13,0xf5ecda)
    }
    panel(-11,-22,11,-9,10,NIGHT)
    for (i in -1..1) panel(i*6-1,-18,i*6+2,-9,13,0xd1ff58)
}

// A YZ wheel turned to face the camera by yaw. Pitch then spins its axle.
private fun Mesh.cog() {
    fun point(step: Int, radius: Int, depth: Int): Point {
        val a = step*PI/24.0
        return Point(-depth,(radius*sin(a)).roundToInt(),(radius*cos(a)).roundToInt())
    }
    fun band(i: Int,j: Int,a: Int,b: Int,d: Int,tint: Int) =
        quad(tint,point(i,a,d),point(j,a,d),point(j,b,d),point(i,b,d))
    for (i in 0 until 48 step 2) {
        band(i,i+2,30,37,0,0x704056)
        band(i,i+2,33,35,2,0xcb7356)
        if (i%4==0) band(i,i+2,36,42,1,0xae6049)
        if (i%8==0) band(i,i+2,7,31,1,0x884558)
        if (i%4==0) {
            triangle(0x3c2844,Point(-3,0,0),point(i,12,3),point(i+4,12,3))
            band(i,i+4,5,8,4,0xffb154)
        }
    }
    band(0,2,25,30,5,AQUA)
}

private fun Mesh.engineHouse() {
    panel(-160,-10,160,248,0,0x141229)
    for (i in -3..3) {
        val x = i*48
        panel(x-15,0,x+14,240,1,0x2d2849)
        panel(x-14,0,x-12,240,3,0x5b4263)
        for (y in 26..226 step 64) panel(x-12,y,x+12,y+5,4,0x473959)
        for (y in 35..204 step 80) panel(x-6,y,x+6,y+2,5,0x8ec0bf)
    }
    for (s in listOf(-1,1)) {
        val x = s*118
        panel(x-7,0,x+7,240,8,0x352539)
        panel(x-4,0,x+3,240,9,0x93594d)
        for (y in 46..215 step 60) panel(x-10,y,x+10,y+8,11,0x542f45)
    }
    panel(-100,13,100,20,8,0x533b54)
    panel(-93,15,93,17,9,0xffad62)
}

// The first mesh also establishes the camera at the world origin. All
// playable terrain starts two rows above it. Reuse this slot at doorways.
private fun Mesh.gatehouse() {
    // Stepped silhouette with paired observatory towers and inset lanterns.
    for (s in listOf(-1,1)) {
        for (j in 0..2) {
            val x = s*(45+24*j)
            val h = 116-j*28 + if (s < 0 && j == 1) 14 else 0
            panel(x-12,-12,x+12,h-6,-24,0x1e163b)
            panel(x-12,h-6,x+12,h,-24,0x594273)
            triangle(0x45305f,Point(x-13,h,-24),Point(x+13,h,-24),Point(x,h+26,-24))
            panel(x-1,h+26,x+1,h+39,-24,0xd3a5ed)
            val light = if (s < 0) 0xff639f else 0x53e8d7
            panel(x-2,h+37,x+2,h+41,-18,light)
            for (k in 1..3) {
                val y = h-18*k
                panel(x-4,y-5,x-1,y+2,-6,if (k == 1) light else 0x714778)
                panel(x+2,y-5,x+5,y+2,-6,0x745496)
            }
        }
    }
    panel(-38,-8,38,96,-16,0x271a40)
    triangle(0x4e346d,Point(-43,102,-16),Point(43,102,-16),Point(0,141,-16))
    panel(-41,96,41,102,-16,0x896298)
    doorway()
    // Eclipse and four-pointed star echo the title without changing it.
    disk(0,103,-5,20,0xf36eaa)
    disk(1,104,5,16,0x170f31)
    triangle(0xffcf6f,Point(-10,104,16),Point(10,104,16),Point(0,102,16))
    quad(0xffe9aa,Point(0,115,16),Point(2,104,16),Point(0,93,16),Point(-2,104,16))
}

// The reverse side has the same opening, with twin lanterns in place of
// the towers. Leave the rest of the bay open to the distant gallery.
private fun Mesh.portal() {
    panel(-32,-8,32,62,-12,0x281931)
    triangle(0x281931,Point(-36,62,-12),Point(36,62,-12),Point(0,94,-12))
    for (s in listOf(-1,1)) {
        val x = s*39
        quad(0xc18476,Point(0,94,-9),Point(x,62,-9),Point(x,58,-9),Point(0,90,-9))
        panel(x-1,54,x+1,65,-5,0xfaac76)
        quad(0xf28356,Point(x,57,-4),Point(x+5,47,-4),Point(x,37,-4),Point(x-5,47,-4))
        panel(x-2,43,x+2,52,-2,0xffefb4)
        panel(x-5,53,x+5,55,-2,0xc18476)
    }
    doorway()
}

private fun Mesh.doorway() {
    panel(-26,-8,26,56,-7,0x6b467a)
    triangle(0x9a619a,Point(-26,56,-7),Point(26,56,-7),Point(0,78,-7))
    panel(-21,-8,21,54,1,0x0b0a22)
    triangle(0x0b0a22,Point(-21,54,1),Point(21,54,1),Point(0,71,1))
    for (s in listOf(-1,1)) {
        val x = s*25
        panel(x-2,0,x+2,57,3,if (s < 0) 0xfa6899 else AQUA)
        panel(x-5,0,x+5,7,4,0x9377a5)
    }
}

// A pearly moon behind long, torn storm clouds. The nearer basalt and
// surf travel on a separate, repeating strip below this sky.
private fun Mesh.storm() {
    disk(-114,92,-411,128,0x295976)
    disk(-114,92,-407,110,0x47929e)
    disk(-114,92,-403,96,0x9bdee1)
    for (i in 0..18) {
        val x = i*157%930-520
        val y = 28+i*43%206
        val c = if (i%3 == 0) 0x203452 else 0x285373
        val w = 78+i*41%148
        quad(c,Point(x,y,-370),Point(x+w,y+3,-370),Point(x+w/2,y+19,-370),Point(x+22,y+12,-370))
        panel(x+28,y-5,x+w/2,y-2,-369,0x548399)
    }
    for (i in -6..6) {
        val x = i*78
        val h = 14+(i+7)*43%95
        triangle(0x153450,Point(x-115,-112,-274),Point(x,h,-274),Point(x+62,-112,-274))
        triangle(0x275471,Point(x-108,-111,-272),Point(x,h,-272),Point(x-33,-50,-272))
        panel(x-27,-82,x+47,-78,-270,0x4b99a6)
    }
}

private fun Mesh.coast() {
    panel(-240,-100,240,12,0,0x13283e)
    panel(-240,10,240,13,1,0x478995)
    for (i in 0..26) {
        val x = i*71%446-230
        val y = 7-i*17%71
        panel(x,y,x+7+i*7%17,y+1,2,if (i%3 == 0) 0x68bfbe else 0x2d566d)
    }
    for (i in 0..12) {
        val x = i*37-238
        val h = 12+abs(i-6)*10+(i*19)%32
        val w = 14+i*11%22
        val a = maxOf(-240,x-w)
        val b = minOf(240,x+w)
        quad(0x132136,Point(a,-18,3),Point(x,h,3),Point(b-6,h-14,3),Point(b,-18,3))
        triangle(0x255264,Point(a,-18,4),Point(x,h,4),Point(x+5,h-26,4))
        triangle(0x497383,Point(x,h,5),Point(x+4,h-21,5),Point(b-6,h-14,5))
        panel(a,-18,b,-16,6,0x32637c)
    }
    // A crooked signal mast on an outcrop with broken guy wires.
    panel(-135,50,-130,132,7,0x11162b)
    panel(-144,107,-121,111,8,0x32324c)
    triangle(0x131628,Point(-133,120,8),Point(-164,69,8),Point(-162,69,8))
    triangle(0x131628,Point(-131,124,8),Point(-98,49,8),Point(-96,49,8))
    panel(-135,131,-130,136,9,0xff9870)
    panel(-134,133,-131,136,10,0xffedba)
}

private fun Mesh.city() {
    panel(-240,-88,240,9,0,0x181329)
    for (i in -4..4) {
        val x = i*53
        val h = 25+(i+5)*71%78
        val peak = h+30+(i+4)*17%51
        panel(x-19,-42,x+19,h,1,0x281a3b)
        panel(x-19,-42,x-14,h,2,0x523152)
        panel(x-23,h-4,x+23,h+1,3,0x89506c)
        triangle(0x231735,Point(x-24,h,2),Point(x,peak,2),Point(x+24,h,2))
        triangle(0x66375c,Point(x-24,h,3),Point(x,peak,3),Point(x-10,h,3))
        panel(x-1,peak-3,x+1,peak+12,4,0xbb7592)
        if (i%2 == 0) triangle(0xe24e76,Point(x,peak+10,5),Point(x+20,peak+15,5),Point(x,peak+3,5))
        for (j in -1..1) {
            val u = x+10*j
            panel(u-2,h-24,u+2,h-11,5,if ((i+j)%3 == 0) 0xffbc83 else 0x855879)
        }
        if (i < 4) {
            panel(x+19,12,x+34,19,3,0x241a37)
            triangle(0x241a37,Point(x+19,0,3),Point(x+19,12,3),Point(x+32,12,3))
        }
    }
}

// Open arches in the middle distance. The sky, moon and district colors
// stay visible through the windows, even in the underground vaults.
private fun Mesh.gallery() {
    val stone = 0x261932
    val edge = 0x5e4169
    panel(-240,91,240,124,0,stone)
    panel(-240,-124,240,-77,0,stone)
    panel(-240,-80,240,-77,1,edge)
    for (x in -240..240 step 120) {
        panel(x-7,-79,x+7,54,0,stone)
        panel(x-5,-69,x-3,43,1,edge)
        panel(x+4,-69,x+6,43,1,0x422750)
        for (s in listOf(-1,1)) {
            val knee = x+s*26
            val tip = x+s*60
            quad(stone,Point(x,26,0),Point(knee,69,0),Point(knee,91,0),Point(x,91,0))
            triangle(stone,Point(knee,69,0),Point(tip,91,0),Point(knee,91,0))
            quad(edge,Point(x,26,1),Point(knee,69,1),Point(knee,72,1),Point(x,30,1))
            quad(edge,Point(knee,69,1),Point(tip,91,1),Point(tip,94,1),Point(knee,72,1))
        }
        for (y in listOf(-70,43)) panel(x-12,y,x+12,y+3,2,edge)
        quad(0xaa7494,Point(x,54,2),Point(x+3,63,2),Point(x,72,2),Point(x-3,63,2))
    }
}

// A tall lancet of stained glass with a six-petal rose, framed by
// pointed arches. The open bays on both sides reveal the moving skyline.
private fun Mesh.lancet(hanging: Boolean) {
    val bottom = if (hanging) 130 else 0
    for (s in listOf(-1,1)) {
        val x = s*117
        panel(x-12,bottom,x+12,240,0,0x1c132e)
        panel(x-8,bottom,x-3,226,1,0x422344)
        panel(x+6,bottom,x+8,225,1,0x6d3657)
        for (y in listOf(17,32,154,166)) if (y >= bottom) panel(x-17,y,x+17,y+6,2,0x513052)
        if (hanging) {
            triangle(0x492446,Point(x-12,bottom,3),Point(x+12,bottom,3),Point(x,104,3))
            panel(x-2,104,x+2,111,4,0xffb672)
        }
        quad(0x1b132c,Point(x,148,3),Point(x,240,3),Point(0,240,3),Point(57*s,216,3))
        quad(0x784461,Point(x,149,4),Point(x,153,4),Point(57*s,220,4),Point(57*s,216,4))
        quad(0x784461,Point(57*s,216,4),Point(57*s,220,4),Point(0,240,4),Point(0,236,4))
        triangle(0x25142d,Point(x,164,4),Point(x,240,4),Point(160*s,240,4))
        panel(s*88-1,104,s*88+1,196,5,0x70465d)
        panel(s*88-6,103,s*88+6,106,6,0x865563)
        triangle(0xff9861,Point(s*88-3,106,7),Point(s*88,118,7),Point(s*88+4,106,7))
    }
    if (hanging) {
        panel(-3,173,3,240,2,0x684462)
        triangle(0x85527b,Point(-8,125,2),Point(8,125,2),Point(0,100,2))
    } else {
        panel(-44,0,44,156,1,0x19112b)
        triangle(0x19112b,Point(-44,156,1),Point(0,213,1),Point(44,156,1))
    }
    if (!hanging) for (i in -2..2) {
        val x = i*15
        val y = 118-abs(i)*10
        val tint = if (i%2 == 0) 0x523072 else 0x84335c
        panel(x-6,24,x+6,y,2,tint)
        triangle(tint,Point(x-6,y,2),Point(x,y+16,2),Point(x+6,y,2))
        panel(x-3,47,x-1,y-9,3,0xb45577)
    }
    disk(0,155,3,35,0xa66873)
    disk(0,155,4,32,0x261332)
    for (i in 0..5) {
        fun petal(t: Double, radius: Int) = Point((radius*cos((i+t)*PI/3)).roundToInt(),
            155+(radius*sin((i+t)*PI/3)).roundToInt(),5)
        quad(if (i%2 == 0) 0xf36d80 else 0x906ccb,
            petal(0.0,5),petal(-0.4,19),petal(0.0,31),petal(0.4,19))
    }
    quad(0xffce7e,Point(-7,155,6),Point(0,164,6),Point(7,155,6),Point(0,146,6))
}

private fun Mesh.fronds() {
    for (i in -4..4) {
        val x = i*13
        val y = 6+(i+6)*31%18
        val l = if (i%2==0) 9 else -8
        triangle(0x12162e,Point(x-10,-12,0),Point(x+l,y,0),Point(x+12,-12,0))
        triangle(0x1b3b4b,Point(x+1,0,1),Point(x+l,y,1),Point(x+6,0,1))
        if (i%3==0) panel(x+l,y,x+l+2,y+2,2,0x64c6a3)
    }
}
