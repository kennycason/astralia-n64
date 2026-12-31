package game.astra

import com.kengine.audio.AudioAssetId
import com.kengine.audio.AudioCommandType
import com.kengine.audio.AudioContext
import com.kengine.input.InputButton
import com.kengine.input.InputButton.*
import com.kengine.input.InputState
import com.kengine.render.RenderCommandType
import com.kengine.render.RenderContext
import kotlin.test.*

class SoundtrackTest {
    private val game = Astra(streamed = true)
    private val pad = InputState()
    private val audio = AudioContext(16)
    private val screen = RenderContext(512)
    private var playing = 0
    private var stops = 0
    private var effects = 0
    private fun tick(button: InputButton? = null) {
        pad.reset()
        if (button != null) pad.set(button)
        game.update(pad)
        audio.beginFrame()
        game.audio(audio)
        assertEquals(0,audio.droppedCommandCount)
        for (i in 0 until audio.commandCount) when (audio.commandField(i,0)) {
            AudioCommandType.LOOP_MUSIC -> playing = audio.commandField(i,1)
            AudioCommandType.PLAY_SOUND -> effects++
            AudioCommandType.STOP_MUSIC -> { stops++; playing = 0 }
        }
    }
    private fun labels(): List<String> {
        screen.beginFrame(320,240,true)
        game.draw(screen)
        assertEquals(0,screen.droppedCommandCount)
        return (0 until screen.commandCount).filter { screen.commandField(it,0)==RenderCommandType.DRAW_TEXT }
            .map { screen.commandText(it) }
    }
    private fun tap(b: InputButton) { tick(b); tick() }

    @Test fun shortPressCyclesOnReleaseAndAutoExpires() {
        tick()
        for (song in listOf("sky","undertow","afterglow","here","sea","machine","mirrors")) {
            tap(L)
            repeat(25) { tick() }
            assertEquals(AudioAssetId.music(song),playing)
        }
        tap(L)
        assertTrue("AUTO" in labels())
        repeat(72) { tick() }
        assertFalse("AUTO" in labels())
        assertEquals(AudioAssetId.music("sky"),playing)
    }

    @Test fun threeSecondHoldTogglesOncePreservingTrackAndEffects() {
        tap(L)
        tap(L)
        repeat(179) { tick(L) }
        assertEquals(AudioAssetId.music("undertow"),playing)
        tick(L)
        assertEquals(0,playing)
        assertTrue("MUSIC OFF" in labels())
        repeat(190) { tick(L) }
        tick()
        assertEquals(1,stops)
        assertEquals(0,playing)
        game.begin(1)
        tick(B)
        assertTrue(effects > 0)
        assertEquals(0,playing)
        repeat(180) { tick(L) }
        tick()
        assertEquals(AudioAssetId.music("undertow"),playing)
        assertTrue("MUSIC ON" in labels())
        assertFalse("PULSE" in labels())
    }

    @Test fun autoFollowsDistrictAndTowerWhileManualPersists() {
        game.begin(1)
        game.world.openEmpyrean()
        val tracks = listOf("sky","undertow","afterglow","machine","here","sea","mirrors")
        for ((z,song) in tracks.withIndex()) {
            val c = if (z == Empyrean.ZONE) game.world.cells[game.world.tower.rest]
                else game.world.cells.first { it.zone == z && it.shrine }
            game.body.reset(c.centerX,c.y+16)
            repeat(36) { tick() }
            assertEquals(z, game.here.zone)
            assertEquals(AudioAssetId.music(song),playing,song)
        }
        tap(L)
        repeat(26) { tick() }
        assertEquals(AudioAssetId.music("sky"),playing)
        assertTrue("THE SKY BELOW" in labels())
        repeat(60) { tick() }
        assertFalse("THE SKY BELOW" in labels())
    }

    @Test fun musicDoesNotEditSeedOrChangePausePage() {
        tap(DOWN)
        val seed = game.seed
        tap(L)
        assertEquals(seed,game.seed)
        tap(Z)
        assertNotEquals(seed,game.seed)
        tap(R)
        assertEquals(seed,game.seed)
        tap(START)
        tap(START)
        assertEquals(PausePage.SURFACE,game.pausePage)
        tap(L)
        assertEquals(PausePage.SURFACE,game.pausePage)
        tap(Z)
        assertEquals(PausePage.SETTINGS,game.pausePage)
        tap(Z)
        assertEquals(PausePage.INVENTORY,game.pausePage)
        tick(C_UP)
        assertTrue(game.showMoves)
    }

    @Test fun trianglesAlternateAndFitBeforeWardAtFullCapacity() {
        for (count in listOf(5,22,99)) {
            game.capacity = count
            game.health = count
            screen.beginFrame(320,240,true)
            game.lifeMeter(screen,9)
            assertEquals(count,screen.commandCount)
            for (i in 0 until count) {
                assertEquals(RenderCommandType.DRAW_TRIANGLE,screen.commandField(i,0))
                assertTrue(screen.commandField(i,6) < 119)
                assertEquals(i%2==0,screen.commandField(i,2) > screen.commandField(i,4))
            }
        }
        for (i in 0..31) {
            val color = game.lifeColor(i)
            for (shift in 0..16 step 8) assertTrue(((color ushr shift) and 255) >= 85)
        }
        val c = game.lifeColor(0)
        game.tick += 10
        assertNotEquals(c,game.lifeColor(0))
    }
}
