package game.astralia

import com.kengine.PortableGame
import kengine.n64runtime.n64SessionRandom

// Only the default title rolls need a platform seed. World generation uses
// the six digits on screen, so player-entered codes work across platforms.
class Cartridge : PortableGame by Astralia(rolls = n64SessionRandom())
class AstraliaStats : PortableGame by Astralia(true, n64SessionRandom())
