@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package game.astralia

import com.kengine.PortableGame
import kengine.n64host.kengine_n64_session_seed
import kotlin.random.Random

// Only the default title rolls need a platform seed. World generation uses
// the six digits on screen, so player-entered codes work across platforms.
class Cartridge : PortableGame by Astralia(rolls = Random(kengine_n64_session_seed()))
class AstraliaStats : PortableGame by Astralia(true, Random(kengine_n64_session_seed()))
