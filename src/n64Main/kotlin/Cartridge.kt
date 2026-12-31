package game.astra

import com.kengine.PortableGame
import kengine.n64runtime.n64SessionRandom

// Only the default title rolls need a platform seed. World generation uses
// the six digits on screen, so player-entered codes work across platforms.
class Cartridge : PortableGame by Astra(rolls = n64SessionRandom())
class AstraStats : PortableGame by Astra(true, n64SessionRandom())

class MusicCartridge : PortableGame by MusicTest(Astra(rolls = n64SessionRandom()))
class SoundtrackCartridge : PortableGame by Astra(rolls = n64SessionRandom(), streamed = true)
