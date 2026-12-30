package game.astralia

import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.render.RenderContext
import kotlin.test.*

class MediumEnemyTest {
    private val idle = InputState()

    private fun Astralia.room(kind: MediumEnemy): Chunk {
        for (seed in 1..16) {
            begin(seed)
            world.unlock(Doors.ALL)
            val lane = world.cells.firstOrNull { c ->
                c.medium == kind && c.links == (Way.W or Way.E) &&
                    (kind != MediumEnemy.KILN_CRAB || c.blocks.take(c.count).none {
                        it.oneWay && c.x+72 in it.left until it.right && it.top in c.y+17..c.y+125
                    })
            }
            if (lane != null) return lane
        }
        error("No open lane for $kind")
    }

    @Test fun minibossLifeIncludesTheDistrictAndDuelBonusesBeforeScaling() {
        val a = Atlas().apply { generate(1) }
        val fight = Patterns()
        val mantis = a.cells.first { it.medium == MediumEnemy.PETAL_MANTIS && !it.trial }
        val jelly = a.cells.first { it.medium == MediumEnemy.BELL_JELLY && it.trial }
        val belfry = a.cells.single { it.belfry }
        val patrol = a.cells.first { it.sunblade && !it.trial && it.zone == 2 }
        assertEquals(9,fight.enemyLife(mantis,0))       // 6
        assertEquals(23,fight.enemyLife(jelly,0))       // 9 + 1 pressure + 5 guard
        assertEquals(17,fight.enemyLife(belfry,0))      // 5 + 1 pressure + 5 guard
        assertEquals(6,fight.enemyLife(patrol,0))
        fight.hard = true
        assertEquals(11,fight.enemyLife(mantis,31))
        assertEquals(44,fight.enemyLife(jelly,31))      // 9 + 9 pressure + 10 guard + 1 hard
        assertEquals(38,fight.enemyLife(belfry,31))
        assertEquals(15,fight.enemyLife(patrol,31))
    }

    @Test fun eachOpeningAttackCanBeAvoidedWithoutEquipment() {
        val g = Astralia()
        val pad = InputState()
        for (kind in MediumEnemy.entries) for (dodge in listOf(false,true)) {
            val c = g.room(kind)
            val spot = when (kind) {
                MediumEnemy.PETAL_MANTIS -> 180
                MediumEnemy.FROST_OWL -> 206
                MediumEnemy.CHAIN_REAPER, MediumEnemy.BRIAR_MAW -> 112
                else -> 72
            }
            g.body.reset(c.x+spot,c.y+16)
            g.grace = 0
            repeat(kind.cycle) { t ->
                pad.reset()
                if (dodge) when (kind) {
                    MediumEnemy.PETAL_MANTIS, MediumEnemy.KILN_CRAB -> pad.set(InputButton.A,t in 60..100)
                    MediumEnemy.BELL_JELLY -> pad.set(InputButton.A,t in 143..186)
                    MediumEnemy.CHAIN_REAPER, MediumEnemy.BRIAR_MAW -> pad.set(InputButton.RIGHT,t in 55..82)
                    MediumEnemy.FROST_OWL -> pad.set(InputButton.LEFT,t in 48..85)
                }
                g.update(pad)
                assertSame(c,g.here)
                assertFalse(g.inBattle)
                if (t < kind.cueAt+MediumEnemy.WARNING) assertEquals(g.capacity,g.health)
            }
            assertEquals(if (dodge) g.capacity else g.capacity-1,g.health,"$kind dodge=$dodge")
        }
    }

    @Test fun kilnCrabMarksTheHighShotAfterTheLowOne() {
        val g = Astralia()
        val jump = InputState().apply { set(InputButton.A) }
        val crouch = InputState().apply { set(InputButton.DOWN) }
        for (duck in listOf(false,true)) {
            val c = g.room(MediumEnemy.KILN_CRAB)
            g.body.reset(c.x+72,c.y+16)
            g.grace = 0
            repeat(240) { t ->
                g.update(if (t in 60..100) jump else if (duck && t >= 180) crouch else idle)
                if (g.fight.warning > 0) assertEquals(c.y+if (t < 132) 28 else 48,g.fight.markY)
            }
            assertEquals(if (duck) g.capacity else g.capacity-1,g.health)
        }
    }

    @Test fun shotsFromOutsideUseTheVisibleBodyAndWoundsSurviveLeaving() {
        val g = Astralia()
        val shot = Bolt()
        for (kind in MediumEnemy.entries) {
            val c = g.room(kind)
            val x = g.enemyX(c)
            val y = g.enemyY(c)
            shot.fire(c.x-1,y+kind.ry,256,0,0)
            repeat(32) { shot.advance(g) }
            assertEquals(1,c.wounds,kind.name)
            g.body.reset(c.x+50,c.y+16)
            g.update(idle)
            assertEquals(x,g.fight.x)
            assertEquals(y,g.fight.y)
            assertEquals(g.fight.enemyLife(c,0),g.fight.maximum)
            assertEquals(g.fight.maximum-1,g.fight.health)
            g.strike(2)
            val remaining = g.fight.health
            g.body.reset(c.x-18,c.y+16)
            g.update(idle)
            assertNotSame(c,g.here)
            g.body.reset(c.x+50,c.y+16)
            g.update(idle)
            assertEquals(remaining,g.fight.health)
            g.strike(remaining)
            assertFalse(c.enemy)
            assertFalse(g.inBattle)
            assertTrue(g.fight.petals.none { it.life > 0 })
            assertEquals(0,g.owned)
            assertEquals(c.links,c.exits)
        }
    }

    @Test fun bothRenderersFitTheBudgetThroughEachAttackAndRecovery() {
        val g = Astralia()
        val r = RenderContext(512)
        val aim = InputState().apply { set(InputButton.R) }
        val move = InputState().apply { set(InputButton.RIGHT) }
        for (kind in MediumEnemy.entries) {
            val c = g.room(kind)
            g.body.gear = (1 shl Gear.COUNT)-1
            g.body.reset(c.centerX,c.y+16)
            g.grace = 900
            g.cameraX = c.centerX
            g.cameraY = c.y+102
            var warned = 0
            var contact = false
            var peak = 0
            repeat(2*kind.cycle) { t ->
                // Step off the roots or the thorns hit and vanish on their first frame.
                g.update(if (kind == MediumEnemy.BRIAR_MAW && t%kind.cycle in 52..70) move else aim)
                if (t == 1) g.strike(2)
                if (g.fight.warning > 0) warned++
                if (g.fight.bodyAttack) contact = true
                peak = maxOf(peak,g.fight.petals.count { it.life > 0 })
                for (mesh in listOf(true,false)) {
                    r.beginFrame(320,240,mesh)
                    g.draw(r)
                    assertEquals(0,r.droppedCommandCount,"$kind tick $t")
                }
            }
            assertEquals(2*MediumEnemy.WARNING,warned)
            assertEquals(kind == MediumEnemy.PETAL_MANTIS || kind == MediumEnemy.CHAIN_REAPER,contact)
            assertTrue(if (contact) peak == 0 else peak in 1..2,"$kind peak $peak")
        }
    }
}
