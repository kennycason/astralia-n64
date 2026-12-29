package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderAssetId
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class InventoryTest {
    private val idle = InputState()
    private val r = RenderContext(512)

    private fun Astralia.tap(vararg keys: InputButton) {
        update(InputState().apply { for (key in keys) set(key) })
        if (paused) update(idle)
    }

    private fun Astralia.openInventoryFromSurface() {
        assertEquals(PausePage.SURFACE,pausePage)
        tap(R)
        tap(R)
        assertEquals(PausePage.INVENTORY,pausePage)
    }

    private fun Astralia.labels(): List<String> {
        r.beginFrame(320,240,!keyboardHints)
        draw(r)
        assertEquals(0,r.droppedCommandCount)
        val text = mutableListOf<String>()
        for (i in 0 until r.commandCount) {
            if (r.commandField(i,0) != RenderCommandType.DRAW_TEXT) continue
            val line = r.commandText(i)
            val x = r.commandField(i,1)
            val y = r.commandField(i,2)
            val size = r.commandField(i,3)
            assertTrue(x >= 12 && x+line.length*6*size <= 308,"$line at $x")
            assertTrue(y >= 8 && y+7*size <= 232,"$line at $y")
            if (pausePage == PausePage.INVENTORY && y in 139..184 && x > 132)
                assertTrue(x >= 137 && x+line.length*6 <= 302,line)
            text.add(line)
        }
        return text
    }

    private fun gearSprites() = (0 until r.commandCount).filter {
        r.commandField(it,0) == RenderCommandType.DRAW_SPRITE &&
            r.commandField(it,6) == RenderAssetId.sprite("gear")
    }

    private fun checkGear(gear: Int, size: Int) {
        val sprite = gearSprites().single()
        assertEquals(gear.countTrailingZeroBits(),r.commandField(sprite,7))
        assertEquals(size,r.commandField(sprite,3))
        assertEquals(size,r.commandField(sprite,4))
    }

    @Test fun pickupArtAppearsAtTheItemOnlyAfterItsGuardFalls() {
        val g = Astralia().apply { begin(1) }
        val rooms = g.world.cells.filter { it.item != 0 }
        assertEquals(Gear.COUNT,rooms.map { it.item }.distinct().size)
        for (c in rooms) {
            val gear = c.item
            g.body.reset(if (c.enemy) c.centerX else c.itemX+48,c.y+16)
            g.update(idle)
            g.cameraX = c.centerX
            g.cameraY = c.y+110
            if (c.enemy) {
                r.beginFrame(320,240,true)
                g.draw(r)
                assertTrue(gearSprites().isEmpty())
                g.strike(g.fight.health)
            }
            for (mesh in listOf(true,false)) {
                r.beginFrame(320,240,mesh)
                g.draw(r)
                assertEquals(0,r.droppedCommandCount)
                checkGear(gear,24)
                val sprite = gearSprites().single()
                assertEquals(c.itemX-g.cameraX+160,r.commandField(sprite,1)+12)
                assertTrue(r.commandField(sprite,2)+12 in (g.cameraY+117-c.itemY)..(g.cameraY+120-c.itemY))
            }
        }
    }

    @Test fun newRunShowsOnlyPulseAndNewestPickupGetsFocus() {
        val g = Astralia()
        g.begin(1)
        g.tap(START)
        assertEquals(listOf("SURFACE","INTERIOR","INVENTORY","SETTINGS"),g.labels().drop(2).take(4))
        g.openInventoryFromSurface()
        g.tap(UP)
        assertEquals(1,g.inventory.count)
        val labels = g.labels()
        assertTrue("EQUIPPED BEAM" in labels)
        assertTrue(Item.entries.drop(1).none { it.label in labels })
        g.tap(B)
        val booster = g.world.cells.single { it.item == Gear.BOOSTER }
        g.body.reset(booster.itemX,booster.y+96)
        g.update(idle)
        g.tap(START)
        g.openInventoryFromSurface()
        assertEquals(Item.BOOSTER,g.inventory.current)
        assertEquals(2,g.inventory.count)
        assertTrue("SPEED BOOSTER" in g.labels())
        g.tap(DOWN)
        assertEquals(Item.PULSE,g.inventory.current)
        g.tap(START)
        g.update(idle)
        g.tap(START)
        g.openInventoryFromSurface()
        assertEquals(Item.PULSE,g.inventory.current)
        g.begin(42)
        g.tap(START)
        g.openInventoryFromSurface()
        assertEquals(1,g.inventory.count)
        assertFalse("SPEED BOOSTER" in g.labels())
    }

    @Test fun loopThroughAllItemsWithoutFiringOrChangingWeapons() {
        for (keys in listOf(false,true)) {
            val g = Astralia(keyboardHints=keys)
            g.begin(1)
            g.body.gear = (1 shl Gear.COUNT)-1
            g.owned = 31
            g.tap(START,Z)
            g.openInventoryFromSurface()
            val seen = mutableSetOf<Item>()
            val tick = g.tick
            assertEquals(1+Gear.COUNT+5,g.inventory.count)
            repeat(g.inventory.count) {
                val item = g.inventory.current
                assertTrue(seen.add(item))
                val labels = g.labels()
                assertTrue(item.label in labels)
                if (item.gear != 0) checkGear(item.gear,48)
                else assertTrue(gearSprites().isEmpty())
                assertTrue((if (keys) "ENTER" else "START") in labels)
                assertEquals(item.beam > 0,"EQUIP" in labels)
                if (item == Item.BOOSTER) {
                    assertTrue(labels.any { it.contains(if (keys) "SHIFT" else "HOLD Z") })
                    assertTrue((if (keys) "SHIFT + E CAN STAY HELD." else "Z AND R CAN STAY HELD.") in labels)
                    assertTrue((if (keys) "AIM AND TAP E TO BURST." else "AIM AND TAP R TO BURST.") in labels)
                }
                if (item == Item.JETS) assertTrue("YOU CAN NOW TRIPLE JUMP." in labels)
                if (item.beam < 0) g.tap(A)
                g.tap(DOWN)
            }
            assertEquals(Item.entries.toSet(),seen)
            assertEquals(Item.PULSE,g.inventory.current)
            g.tap(UP)
            assertEquals(Item.FROST,g.inventory.current)
            assertEquals(tick,g.tick)
            assertTrue(g.shots.all { it.life == 0 })
            assertEquals(0,g.selected)
            assertFalse(g.confirming || g.leaveFocus)
        }
    }

    @Test fun holdingRunInInventoryShowsTheMoveListWithoutChangingTheSelection() {
        for (keys in listOf(true,false)) {
            val g = Astralia(keyboardHints=keys)
            g.begin(1)
            g.body.gear = Gear.BOOSTER
            g.tap(START)
            g.openInventoryFromSurface()
            g.update(InputState().apply { set(Z); set(DOWN) })
            assertTrue("MOVEMENT" in g.labels())
            assertTrue((if (keys) "DOWN + SPACE TO DROP" else "DOWN + A TO DROP") in g.labels())
            g.update(idle)
            assertTrue("ITEM" in g.labels())
            assertEquals(Item.PULSE,g.inventory.current)
        }
    }

    @Test fun equipOnlyOwnedBeamsWithADeliberatePress() {
        val g = Astralia()
        g.begin(1)
        g.body.gear = Gear.ECHO
        g.owned = Relic.PLUME or Relic.ORBIT
        g.tap(START)
        g.openInventoryFromSurface()
        assertEquals(4,g.inventory.count)
        assertFalse("PRISM" in g.labels())
        g.tap(A,DOWN)
        assertEquals(0,g.selected)
        assertEquals(Item.ECHO,g.inventory.current)
        g.tap(A)
        assertEquals(Relic.ECHO,g.selected)
        assertTrue("EQUIPPED BEAM" in g.labels())
        g.tap(RIGHT)
        g.tap(A)
        assertEquals(Relic.ORBIT,g.selected)
        g.tap(DOWN)
        g.tap(A)
        assertEquals(Relic.ORBIT,g.selected)
        g.tap(DOWN)
        g.tap(A)
        assertEquals(0,g.selected)
        g.tap(START)
        assertFalse(g.paused || g.title)
        assertEquals(0,g.selected)
    }

    @Test fun onlyTheFocusedAnswerHasAFilledBackground() {
        val g = Astralia().apply { begin(1) }
        g.tap(START)
        g.tap(L)
        for (row in 0..1) {
            if (row == 1) g.tap(DOWN)
            g.tap(A)
            for (key in listOf(null,LEFT,RIGHT)) {
                if (key != null) g.tap(key)
                val yes = key == LEFT
                val text = g.labels()
                assertTrue("YES" in text && "NO" in text)
                val lines = (0 until r.commandCount).filter {
                    r.commandField(it,0) == RenderCommandType.FILL_RECT &&
                        r.commandField(it,2) == 93+row*50 && r.commandField(it,4) == 11
                }
                assertEquals(1,lines.size)
                assertEquals(if (yes) 187 else 239,r.commandField(lines.single(),1))
                assertEquals(if (yes) PINK else MINT,r.commandField(lines.single(),5))
            }
            g.tap(B)
        }
    }

    @Test fun tabsAndConfirmationCannotAccidentallyEndARun() {
        val g = Astralia()
        g.begin(1)
        val c = g.world.cells.first { it.zone == 0 && it.interior && it.door >= 0 }
        g.body.reset(c.centerX,c.y+16)
        g.update(idle)
        g.tap(START)
        assertEquals(PausePage.INTERIOR,g.pausePage)
        g.tap(RIGHT)
        assertFalse(g.leaveFocus)
        g.tap(R)
        assertEquals(PausePage.INVENTORY,g.pausePage)
        g.tap(R,A)
        assertEquals(PausePage.SETTINGS,g.pausePage)
        assertFalse(g.leaveFocus || g.confirming)
        g.tap(R)
        assertEquals(PausePage.SURFACE,g.pausePage)
        g.tap(C_RIGHT)
        assertEquals(PausePage.INTERIOR,g.pausePage)
        g.tap(C_LEFT)
        assertEquals(PausePage.SURFACE,g.pausePage)
        g.tap(L)
        assertEquals(PausePage.SETTINGS,g.pausePage)
        g.tap(DOWN)
        g.tap(A)
        g.tap(L)
        g.tap(C_RIGHT)
        assertTrue(g.confirming && !g.leaveFocus)
        assertEquals(PausePage.SETTINGS,g.pausePage)
        assertTrue("NO" in g.labels() && "YES" in g.labels())
        g.tap(B)
        assertTrue(g.paused && !g.confirming)
        g.tap(START)
        assertFalse(g.paused || g.title)
        g.update(idle)
        g.tap(START)
        assertEquals(PausePage.INTERIOR,g.pausePage)
    }
}
