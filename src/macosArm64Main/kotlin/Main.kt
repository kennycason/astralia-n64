import com.kengine.GameLoop
import com.kengine.PortableGameAdapter
import com.kengine.PortableGameRunner
import com.kengine.createGameContext
import game.astralia.MainGame
import game.astralia.Astralia
import com.kengine.PortableGame
import com.kengine.input.InputButton
import com.kengine.input.InputState
import com.kengine.input.keyboard.useKeyboardContext
import com.kengine.render.PortableSpriteRegistry

// The stock desktop adapter aliases Shift to L/R. Keep it as run here, reserving Q/E for aim.
private class MacControls(private val game: PortableGame) : PortableGame by game {
    override fun update(input: InputState) {
        useKeyboardContext {
            if (keyboard.isLShiftPressed() || keyboard.isRShiftPressed()) {
                input.set(InputButton.Z)
                input.set(InputButton.L, keyboard.isQPressed())
                input.set(InputButton.R, keyboard.isEPressed())
            }
            input.set(InputButton.C_LEFT, keyboard.isCPressed())
            input.set(InputButton.C_RIGHT, keyboard.isVPressed())
        }
        game.update(input)
    }
}

fun main(args: Array<String>) {
    val smoke = "--smoke" in args
    val garden = "--garden" in args
    val title = if (garden) "Astralia • Garden" else "Astralia"
    fun game() = MacControls(if (garden) MainGame() else Astralia(keyboardHints = true))
    createGameContext(title = title, width = 320, height = 240) {
        if (smoke) {
            // Drive the adapter directly so failures propagate to the test process.
            val preview = game()
            val sprites = PortableSpriteRegistry().registerAssetsFromFilePaths(preview.assets)
            val adapter = PortableGameAdapter(preview, spriteRegistry = sprites, commandCapacity = 512)
            var presented = false
            try {
                GameLoop(
                    frameRate = 60,
                    update = adapter::update,
                    draw = {
                        adapter.draw()
                        check(adapter.droppedRenderCommands == 0)
                        presented = true
                        isRunning = false
                    }
                ).start()
                check(presented) { "The loop exited before drawing a frame" }
            } finally {
                adapter.cleanup()
            }
        } else {
            PortableGameRunner(commandCapacity = 512) { game() }
        }
    }
    if (smoke) println("First frame submitted")
}
