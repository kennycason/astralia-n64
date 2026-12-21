# Astralia · v3

Experiment with OpenAI's Astra building a game in Kotlin Native (Kengine)

A human climbs toward a signal in a silent machine. An AI called Astra has
spent years listening to the gears. She knows how to send a pulse through
solid rock, but she has never seen the sky. Together they can reach places
neither could reach alone.

Astralia is a side-scrolling Nintendo 64 metroidvania. Six biomes share one
continuous surface. Tunnels link broad chambers and narrow climbs. In each
biome a pair of gatehouses leads into a building with a hidden vault. Drift
through petals, rain, sparks, spores and snow, then follow the lights inside.
The hand-built [Garden](GARDEN.md) is also playable separately.

## Begin a run

**Begin** starts the six-digit hexadecimal seed shown on the title screen.
The game rolls once when you reach the title. Press A or Start to begin.
To edit the seed, move Down to **Seed**.

The [N64 entry point](src/n64Main/kotlin/Cartridge.kt) seeds the title rolls
with libdragon entropy and the cartridge clock when available. On emulators
without a clock, a cold boot can repeat the first roll. Entering the same
six digits always recreates the same world, regardless of the clock.

| On the Seed row | N64 | Mac keyboard |
|---|---|---|
| Add or subtract 1 | C-up / C-down | U / I |
| Add or subtract 100 in decimal | C-right / C-left | V / C |
| Choose a hex digit | Right / Left | Right / Left |
| Change just that digit | R / L | E / Q |
| Return to Begin | Up or A | Up or Space |

Hold a C-button for repeat. For the map below, use Right to select each digit
and the shoulders to dial in **1AF142**. Values wrap from FFFFFF to 000000.

**Start pauses or resumes, even while holding Z.** To leave an active run,
press Start, choose **Return to Title** with Right or Down, and press A.
The confirmation opens on **Cancel**. Choose **End Run** and press A again
to discard the run. B backs out and Start resumes play.

## First steps

1. Jump up and right to the floating **Z** for the Speed Booster. You can
   run without it.
2. Walk left past your starting point to the lit gatehouse. Stand in the
   doorway, release B and R and tap Up or flick the stick up. The Speed Booster
   lets you enter **Star Observatory**.
3. Walk right on the ground floor to collect **S** for Slide. Keep going
   toward the middle of the building. Climb one floor and walk into the
   **MAP** signal. Press Start to open the atlas and C-left or
   C-right to switch between the surface and the local interior.
   **Climb one more floor directly above MAP** to find **J** for Jet Wings.
   Release A, then press A again in the air to jump a second time.
4. Return through the same door. Above the starting ledges, line up with
   the middle of Signal Shaft. Jump into one wall, release A, then press
   away and jump again. Alternate sides to reach **The Dynamo**. Touch **E**
   to meet Astra. She follows you and links **Echo**. Try bouncing a shot off
   the wall. Stand above the shaft and press Down + A to return.
5. With Echo, the upper door in Star Observatory opens into **Moon Archive**.
   Climb the first shaft inside, then move right for **B**, the Breaker.
   You can now smash gold cracks with a charged run or burst. Find Astra’s
   memory there, or cross the vault to another way outside.
6. To pursue the guardians, walk east from the start into **The Lantern**.
   Hold R to stand still, aim at its eye and press B. Release R to dodge.
   Win **Plume** to open both frontiers. The air jumps come from gear.
7. Explore **Tidal Vault → Spore Hollow** and **Cinder Wood → Rime Choir**
   in either order. Look for **Pinion** inside Undertow and **Kinetic**
   in the Black Kiln. Bring **Bloom** and **Frost** to **Violet Deep**.

### Reading the atlas

The atlas begins with one screen. Walking reveals each screen you visit.
A **MAP** signal fills in the surface and court of its biome. Bright rooms
are explored and dim ones are newly charted. The vault stays hidden until
you explore it or find its **memory**. Each memory reveals the rest of that
vault, adds one heart to your maximum and refills your health once per run.

White marks your position. Pale arches are open doors and pink arches are
locked. Stand in a doorway to read which ability it needs. On the surface,
gold marks guardians, mint crosses mark heart shrines and pink squares mark
equipment. Each shrine refills your health and adds a heart.

<details>
<summary>All six interior routes and their keys</summary>

Each court has a front door, an upper door into the vault and a way home
through the vault’s far end. The vault key also opens the far gatehouse
from outside. All three doors work both ways.

| Biome | Court | Front door | Vault | Vault key |
|---|---|---|---|---|
| Lotus Dusk | Star Observatory | Speed Booster | Moon Archive | Echo |
| Tidal Vault | The Cistern | Plume | Undertow | Prism |
| Cinder Wood | The Foundry | Plume | Black Kiln | Orbit |
| Spore Hollow | Orchid Court | Prism | Root Memory | Bloom |
| Rime Choir | Glass Station | Orbit | The Still Sea | Frost |
| Violet Deep | Empty Cathedral | Bloom and Frost | Quiet Machine | Echo |

</details>

### Reading the enemies

Watch for a ground mark before a moth dives or the ice falls. Jump over the
two low waves in Cinder Wood and stay clear of falling spores in Spore Hollow.
Rays fire from alternating wings. Young hydras track you with a series of shots.
The sentries with four orbiting blades fire two rings. Move into a new gap
between volleys.

### The six districts

Each district has a second family of enemies. Aim for the golden eye in the
middle. Area music follows the district, thins out indoors and speeds up
during a guardian fight. The atlas softens it. Drift returns at the ending.

| District | Landmark | Hunter |
|---|---|---|
| Lotus Dusk | Paper lanterns float up from Lantern Walk. | Seed skimmers bank to one side, spit and dive low. |
| Tidal Vault | Ride the rising platform in Tide Stairs. The Cistern has a split lower floor. | Nautiluses fire two offset rings. |
| Cinder Wood | Gold marks close in before each flame in Ember Flue. The Foundry doubles back above its lifts. | Kiln hoppers lob two volleys of embers. |
| Spore Hollow | A platform rises on roots. Climb the separate upper cells of Orchid Court from below. | Bladders scatter low arcs, then aim a thorn at you. |
| Rime Choir | Watch the marked landing lanes in Icefall. Cross above the gap in Glass Station. | Ice mirrors fire sheets of shards and a rotating cross. |
| Violet Deep | Jump over the moving blade in the Loom. Explore both spires of the Empty Cathedral. | Loom spiders mark a column, then drop a lattice with one open lane. |

### Guardians

| Biome | Guardian | What to watch for | Reward |
|---|---|---|---|
| Lotus Dusk | The Lantern | Rotating rings, then aimed shots | Plume opens Tidal Vault and Cinder Wood |
| Tidal Vault | Tidemother | Falling curtains and fans | Prism doubles shot damage |
| Spore Hollow | The Mycelium | A moving colony and arcing spores | Bloom makes every defeated enemy drop health while you’re hurt |
| Cinder Wood | Ash Stag | A marked charge followed by a leap | Orbit fires three shots |
| Rime Choir | Bell Warden | A tracking slam and floor waves | Frost slows hostile bullets by 25% |
| Violet Deep | Iris, Night Hydra | Three independent heads guarding a central eye | The ending |

Victories outside the starting district raise the pressure on the
remaining routes. Later enemies fire earlier, aimed shots move faster and
the grace period after a hit falls from 90 ticks to 60. Gear and extra
hearts never raise the difficulty. The first five guardians change attacks
at half health. Iris has three
crowns. Pink fires a fan, mint releases a spiral and gold rains arcing
shots. Each crown has its own health bar and flashes before its volley.
Destroy a crown to stop its attack. The last one exposes the eye.

Both halves of a 640 × 240
arena share the same boss, health bar, projectiles and attack timing. You can
retreat 160 pixels past the ends or 128 pixels above or below the arena.
A deeper retreat, entering another guardian's arena or dying resets the fight.

**Progress lasts for this run.** Death returns you to the last defeated guardian
or the start. You keep equipped weapons, relics, gear, extra hearts, cleared
enemies, shortcuts, maps and memories. Reusing the seed recreates the
same layout with fresh encounters. Powering off clears progress.

<details>
<summary>Full map for seed 1AF142 (spoilers)</summary>

<img src="docs/astralia-1AF142.png" width="100%" alt="Seed 1AF142 has 428 screens and 18 shortcuts across the surface, six courts and their vaults."/>

</details>

## Controls

| Action | N64 | Mac keyboard |
|---|---|---|
| Move | D-pad or stick | Arrows or WASD |
| Run | Hold Z while moving | Shift |
| Jump, hold for height | A | Space or J |
| Fire continuously | Hold B | K or B |
| Plant feet and aim | Hold R, aim with stick or D-pad | Hold E and use arrows |
| Aim diagonally down | L while firing | Q while firing |
| Slide after collecting S | Move and tap Down | Move and tap Down or S |
| Cycle collected weapons | C-left | C |
| Return to Pulse | C-down | I or Y |
| Crouch | Down while still | Down or S |
| Drop through a mint platform | Down + A | Down + Space |
| Enter a door while grounded, with B and R released | Tap Up or flick the stick up | Up or W |
| Map or resume | Start | Return |
| Switch atlas pages while paused | C-left or C-right | C or V |
| Choose / back out of a pause menu | A / B | Space / K |

### Aim and movement

- **Free aim** with B and the stick. Horizontal input also steers the pilgrim.
- **Plant** by holding R. Aim before shooting and center the stick to keep
  the reticle steady. B fires. Even with Z held, you stay put until you
  release R. In the air you keep your momentum.
- **Digital aim** uses the eight D-pad directions while planted. R alone
  starts diagonally up and L points diagonally down. A shot, a shoulder
  button or looking vertically breaks a spin.
- **Wall jump** by touching a wall in the air, releasing A, then pressing away
  and jumping again within 12 ticks. A wall kick preserves any spare jumps.
- **Air jump** by releasing A and pressing it again. Jet Wings and Pinion
  each give one extra jump in either order. Mint chevrons below the health
  bar count the jumps left. Touch the ground to refill them.
- **Slide** after learning it in Star Observatory. Tap Down while walking
  or press toward a low gate and tap Down against it. Hold the direction
  to crawl out. A full speed charge takes priority and stores a burst.

### Equipment

| Map letter | Pickup | Where to look | Effect |
|---|---|---|---|
| Z | Speed Booster | Starting shelf | Hold Z in one direction. After 24 ticks at running speed, tap Down to store a burst. |
| S | Slide | Star Observatory, ground floor | Fits under the low gold gates. |
| J | Jet Wings | Star Observatory, directly above MAP | One extra jump in the air. |
| B | Breaker | Moon Archive, upper gallery | Boosted runs and stored bursts shatter gold cracks. |
| P | Pinion | Undertow, upper gallery | Adds another air jump. With J you can triple jump. |
| K | Kinetic | Black Kiln, upper gallery | Charges the booster in 12 ticks. Boost and burst hits deal eight damage instead of five. |
| H | Halo | Spore Hollow | Spin jumps clear nearby enemy shots. Breaking spin ends the shield. |
| L | Lance | Rime Choir | Hold R for 0.7 seconds until the reticle turns gold. Press B for five extra damage on the center shot. |
| E | Echo | Above Signal Shaft | Opens the Moon Archive. Bounces once and deals triple damage after reflection. |
| C | Coil | Lotus Dusk | Extends the stored burst from 3.5 to 6 seconds. |
| F | Firefly | Tidal Vault | Shortens time between shots by three ticks for all weapons. |
| W | Sun Ward | Cinder Wood | Absorbs one hit, then recharges in eight seconds. A mint line beside your weapon means it is ready. |

With a gold charge, press **A** with Left, Right, Up or an upward diagonal
to launch. Both the booster and burst can damage enemies. Gold cracks require
Breaker even with Echo or Kinetic. For a running start, back up to the far
end of the room and hold Z toward the crack. Every mandatory route can be reached without breaking a shortcut.

## Build and test

Use JDK 17, Kotlin 2.5.0 and Kengine with `n64Main` and `realTimeClock` support
at `../kengine`, or set its path in `kengine.local`.
See [Kengine's N64 instructions](../kengine/docs/NINTENDO_64.md)
for the console compiler and Docker setup. Use an **8 MB** configuration for
Astralia. The Apple Silicon preview needs Xcode and Homebrew SDL3,
SDL3_image and SDL3_ttf. It uses the same simulation with silent 2D graphics.

```sh
./gradlew jvmTest macosArm64Test
./gradlew runDebugExecutableMacosArm64
./build-n64.sh
./build-n64.sh -Pastralia.replay=true
./gradlew dreamAtlas -Pastralia.seed=1AF142
```

- `build/n64/astralia.z64` is the playable game. Add
  `-Pastralia.stats=true` to show performance counters. The game and replay
  use Kotlin/Native optimization by default. Pass `-Pastralia.optimize=false`
  to compare an unoptimized build.
- `build/n64/astralia-replay.z64` loops a 7,224-tick diagnostic. It takes
  the Speed Booster west to Star Observatory, enters the gatehouse, finds
  Slide and the map, checks both atlas pages and climbs for Jet Wings.
  It skips to a low gate
  and slides under it. It then edits the seed, climbs Signal Shaft, picks
  up Echo, opens the confirmation and cancels. It skips travel to collect
  Breaker, sprints through a gold wall and visits each new hunter.
  A fresh run collects the
  booster, stores and launches a burst, fights The Lantern and opens the
  atlas. It skips travel between the later lairs and fights each guardian
  with controller inputs, targeting each hydra head before the eye.
  **FAIL** stays visible if a checkpoint or render budget check fails.
- `dreamAtlas` exports `docs/astralia-<seed>.png` with every gate open and
  `docs/caves-<seed>.png` with six examples from the same collision data.
- `./build-n64.sh -Pastralia.garden=true` builds Garden with its own mesh
  bank. Pass `--garden` to the compiled Mac executable for the Garden preview.

## Extending the world

[Atlas.kt](src/commonMain/kotlin/Atlas.kt) uses a 39 × 24 surface grid of
320 × 240 cells. The origin is at the lower left. Each of the six districts places four
chambers up to four screens wide. Ledges separate the decks in tall chambers.
The Hive and Ghost City can rise three levels. Bent tunnels connect them,
with dead ends or breakable shortcuts branching off the shafts. Each frontier
has a single crossing. Breaking a wall never bypasses a relic gate.

Two more bands hold the courts (up to 5 × 3 screens each) and vaults
(up to 5 × 2). Empty rows and columns keep their edges out of the surface
camera. `sanctuary` connects each district to its two interiors with three
door pairs. [Doors.kt](src/commonMain/kotlin/Doors.kt) defines the locks
and names. [ExplorationTest.kt](src/commonTest/kotlin/ExplorationTest.kt)
checks both directions, held inputs, map visibility and the render budget.

The machine halls use two counter-rotating gears and a moving lift with the
same period. The platform carries the player until a jump or drop.

[Cavern.kt](src/commonMain/kotlin/Cavern.kt) uses a vertical dead zone to
keep the camera steady as the player jumps under a shaft. The viewport
can touch up to four grid cells. Follow their open exits from the player’s
cell and fill disconnected corners with faceted stone. That keeps the
cavern visible on the way into a shaft. [Atmosphere.kt](src/commonMain/kotlin/Atmosphere.kt)
anchors glints, cave drips, swarms and vents to the terrain.

<img src="docs/caves-1AF142.png" width="100%" alt="Six examples from Astralia’s collision data including Signal Shaft, a Dynamo lift, the Hive and Ghost City."/>

To add room shapes, extend the variant selection and `terrain` together.
Budget nine collision blocks per cell. Leave x = 160 clear for normal upward
routes and keep rises below the 111-pixel single-jump peak. The optional
Signal Shaft specifically requires wall kicks. Every south exit needs a
landing and each breakable wall needs space to build speed. Add input tests
to [AstraliaTest.kt](src/commonTest/kotlin/AstraliaTest.kt) or
[SignalTest.kt](src/commonTest/kotlin/SignalTest.kt). The JVM
[atlas tests](src/jvmTest/kotlin/AtlasTest.kt) check reciprocal links,
both progression orders and pickup landings across 10,001 sampled seeds.
They sample movement and obstacle traversal separately.

[Runner.kt](src/commonMain/kotlin/Runner.kt) uses fixed-point motion at 60
simulation ticks per second. Rendering can run slower. [Patterns.kt](src/commonMain/kotlin/Patterns.kt)
reuses 40 hostile projectiles. [Hydra.kt](src/commonMain/kotlin/Hydra.kt)
shares each crown’s coordinates between rendering, collisions and the replay.
With the N64 runtime's `gc=noop`, reuse buffers for both the frame loop and
world generation. [CavernTest.kt](src/commonTest/kotlin/CavernTest.kt)
covers the junction, stationary aim, gear, enemy attacks and the hydra.

[Features.kt](src/commonMain/kotlin/Features.kt) shares hazard positions
between the renderer and damage checks. [Hunters.kt](src/commonMain/kotlin/Hunters.kt)
draws the six additional enemies with triangles and rectangles, leaving
the mesh bank unchanged. [UpgradeTest.kt](src/commonTest/kotlin/UpgradeTest.kt)
exercises both air pickup orders, gold walls, lift motion, hazard timing,
route difficulty, all six scores and the return to Drift.

[Score.kt](src/commonMain/kotlin/Score.kt) sequences six sixteen-bar
arrangements at 60 ticks per second. Each uses eight written bars followed
by a variation. Channel zero sustains a chord while the remaining three
channels share percussion, plucked notes and effects. Run
`python3 tools/score.py` to regenerate the 597,116-byte PCM bank from
scratch. Keep the number of instruments in sync with `n64.gradle.kts`.

Run `python3 tools/resonance.py` to rebuild the low pickup, doorway and
signal chords independently of the title music and Garden. Run
`python3 tools/forge.py` to regenerate the animated GLB, sound cues and
16-second, 90 BPM synth loop. Pulse sweeps from 180 to 66 Hz with a quiet
attack. [BakeWorld.kt](src/jvmMain/kotlin/BakeWorld.kt) builds the mesh
header and a ten-frame projectile sheet. Astralia fills all 64 resident
mesh slots. The gatehouses reuse the world anchor mesh. Young hydras share
the crown model with Iris. A single scale mesh makes up her necks and body.
