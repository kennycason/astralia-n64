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
The game rolls once when you reach the title. Move Down to **Seed** to
edit it or to **Mode** to choose **CHILL** or **HARD**. Both use the same
world for a given seed. CHILL has checkpoints. HARD gives enemies and
guardians more life, reduces the grace period after a hit, and ends the
run on death. Select **Begin** or press Start to play. The HARD results
show your time and a star for each guardian defeated. The seed stays
selected for a retry.

The [N64 entry point](src/n64Main/kotlin/Cartridge.kt) seeds the title rolls
with libdragon entropy and the cartridge clock when available. On emulators
without a clock, a cold boot can repeat the first roll. Entering the same
six digits recreates the same world within a build. Changes to the room
generator can give that seed a different map in a later build.

| On the Seed row | N64 | Mac keyboard |
|---|---|---|
| Add or subtract 1 | C-up / C-down | U / I |
| Add or subtract 100 in decimal | C-right / C-left | V / C |
| Choose a hex digit | Right / Left | Right / Left |
| Change just that digit | R / L | E / Q |
| Return to Begin | Up or A | Up or Space |

Hold a C-button for repeat. For the map below, use Right to select each digit
and the shoulders to dial in **1AF142**. Values wrap from FFFFFF to 000000.

### Pause and inventory

**Start** pauses or resumes, even while holding Z. Pause opens the map
for your current location. Use **L / R** to move between **Surface**,
**Interior**, **Inventory** and **Settings**. To reach Inventory, press R twice
from Surface or once from Interior.
On Mac, use **Enter** to pause and **Q / E** to change pages.

A winged banner announces each pickup and tells you how to use it. It
moves out of your way as you jump. Inventory starts with Pulse and shows only what you have collected. It
highlights your latest pickup. Move up or down to read what each item
does and how to use it. The gold star marks the equipped beam. Press
**A** (Space on Mac) on another beam to equip it. Browsing keeps your
current weapon, and passive effects work automatically.
Hold **Z** (Shift on Mac) in Inventory for a movement guide. Release it
to keep browsing. Movement tips appear once per run, even across deaths.
You can always check a locked doorway or a sealed passage again.

**Settings** shows your mode, gear count, elapsed time and deaths.
Use it to warp to your starting room or return to the title.
Warp keeps gear, health, and the current checkpoint. Return to Title ends
the run. Both confirmations open on **No**. Only the selected answer has a
colored box. Press Left to highlight **Yes**, then A to confirm. B backs
out and Start resumes play.

## First steps

1. Head east with **Pulse**. The seed changes the starting scenery and the
   length of the first two stretches. Climb at the far end, then head west
   to the bronze wheel in **Dusk Relay**. Jump onto the first shelf for the
   floating **Z**, the Speed Booster. It’s six to nine screen transitions
   from the start.
2. Keep heading west and climb again. At the junction, go one screen left
   to the lit gatehouse. Stand in the doorway, release B and R and tap Up
   or flick the stick up. The Speed Booster lets you enter **Star Observatory**.
3. Walk right on the ground floor to collect **S** for Slide. Keep going
   toward the middle of the building. Climb one floor and walk into the
   **MAP** signal. Press Start to open the atlas and C-left or
   C-right to switch between the surface and the local interior.
   **Climb one more floor directly above MAP** to find **J** for Jet Wings.
   Release A, then press A again in the air to jump a second time.
   Try it one screen to the right, under the two mint chevrons. Land on
   the high shelf, jump again and defeat the mantis for **C**, the Coil.
4. Return outside and go east through the junction. Pass the Petal Mantis
   and climb **East Tower** at the big bronze wheel. Double back left
   through **Bell Court**, climb again, then head right across the rooftops.
   The lights in **Lantern Walk** lead to **The Lantern**. Walking past the
   skull locks the doors. You can reach this fight with ordinary jumps and
   win with Pulse. Face the eye and hold **R + Up + B** on the D-pad to shoot diagonally up.
   Jump over the floor sweep. When the Lantern dips, release Up and keep
   firing straight ahead. Step out of the marked column before the lines meet.
5. **Plume** opens both frontiers, Moon Archive and **Signal Shaft**.
   The optional **Echo** beam is above the starting area. Follow the mint
   arrow on the surface map to the junction one screen east of Star
   Observatory. Climb through the rising arrows into the shaft. Jump into one wall, release A,
   then press away and A in either order. Hold A for height. Alternate sides
   to reach **The Dynamo**. Touch **E** to meet Astra. She follows you and
   links **Echo**. Try bouncing a shot off the wall. Stand above the shaft
   and hold Down + A to return. You can save the wall jumps for later.
6. With Plume, take the upper door in Star Observatory to **Moon Archive**.
   Climb the first shaft inside, then move right for **B**, the Breaker.
   You can now smash gold cracks with a charged run or burst. Find Astra’s
   memory there, or cross the vault to another way outside.
7. Explore **Tidal Vault → Spore Hollow** and **Cinder Wood → Rime Choir**
   in either order. Look for **Pinion** inside Undertow and **Kinetic**
   in the Black Kiln. For **High Jump**, climb the Foundry and follow the
   upper hall back toward the entrance side. Bring **Bloom** and **Frost** to **Violet Deep**.

### Reading the atlas

The atlas begins with one screen. Walking reveals each screen you visit.
A **MAP** signal fills in the surface and court of its biome. Bright rooms
are explored and dim ones are newly charted. The vault stays hidden until
you explore it or find its **memory**. Each memory reveals the rest of that
vault, adds one heart to your maximum and refills your health once per run.
Hidden weapon paths and health refuges appear as you walk into them.
You can finish the game with Pulse. Gates check guardian victories or key items.

White marks your position. Pale arches are open doors and pink arches are
locked. Stand in a doorway to read which ability it needs. On the surface,
gold marks undefeated guardians, mint crosses mark heart shrines and pink
squares mark equipment. Cleared halls return to their district color.
Each shrine refills your health and adds a heart. On the
interior map, two or three pink ticks below a gear room mark the jumps
needed to reach it. They become a connecting line once you have the wings.

<details>
<summary>All six interior routes and their keys</summary>

Each court has a front door, an upper door into the vault and a way home
through the vault’s far end. The vault key also opens the far gatehouse
from outside. All three doors work both ways.

| Biome | Court | Front door | Vault | Vault key |
|---|---|---|---|---|
| Lotus Dusk | Star Observatory | Speed Booster | Moon Archive | Plume |
| Tidal Vault | The Cistern | Plume | Undertow | Tidemother defeated |
| Cinder Wood | The Foundry | Plume | Black Kiln | Ash Stag defeated |
| Spore Hollow | Orchid Court | Tidemother defeated | Root Memory | Bloom |
| Rime Choir | Glass Station | Ash Stag defeated | The Still Sea | Frost |
| Violet Deep | Empty Cathedral | Bloom and Frost | Quiet Machine | Bloom and Frost |

</details>

### Reading the enemies

Watch for a ground mark before a moth dives or the ice falls. Jump over the
two low waves in Cinder Wood and stay clear of falling spores in Spore Hollow.
Rays fire from alternating wings. Young hydras track you with a series of shots.
The sentries with four orbiting blades fire two rings. Move into a new gap
between volleys.

You can hit regular enemies in adjoining rooms through open passages and
one-way ledges. Look for a burst of sparks on impact. Wounds carry over
when you climb into the room. Surviving enemies can shoot back through
that same passage. Watch for an exclamation mark and a dotted sightline.
When the dots turn pink, move out of the way. Solid walls stop the shot.
Defeated enemies burst into colored shards.
Look out for diving wisps alone or in groups of up to three. Each takes one hit.
You can also scatter them with a boosted run. A gold eye marks a sleeping
guardian's lair.

### Sunblades

Look for a horned mask holding a spinning blade in the five districts beyond
Lotus Dusk. Its dotted path locks in place before the throw. Leave the pink
mark and watch for the blade on the return arc. Jump the first low cut. If
you stay on the floor for the next throw, you can crouch under the high cut.
Frost slows both halves of the flight.

One guards the **Belfry** at the top of the Foundry. Shoot the mask, then
double jump to the high shelf to collect **U**. A wall kick can also get
you up there. Hold jump from the ground for a longer ascent. Look for the
gold trails under your boots.

### Medium enemies

Each district has one medium species. The first mantis is one screen east
of the junction below Signal Shaft. Others patrol open stretches and guard gear. Their health bar
appears after the first hit. You can always move past them and come back
to finish the fight. Only the mantis dash and reaper drop hurt on contact.

| District | Enemy | How to dodge |
|---|---|---|
| Lotus Dusk | Petal Mantis | Watch the arrows along the floor. Jump when it opens its blades and dashes. |
| Tidal Vault | Bell Jelly | Two bubbles dip and rise as they drift apart. Stay in the gap or jump over one. |
| Cinder Wood | Kiln Crab | Watch the raised claw and dotted line. Jump the low shot and duck the high one. |
| Spore Hollow | Briar Maw | Step off the marked roots before the thorns shoot up. |
| Rime Choir | Frost Owl | Wait for the dotted sightline, then move away from the crosshair. |
| Violet Deep | Chain Reaper | Step outside the marked column. Shoot as it reels itself back up. |

### The six districts

Each district has a second family of enemies. Aim for the golden eye in the
middle. Each district has its own instrument, with separate themes for the
surface, court, vault and guardian. The music softens on the atlas. Drift
returns at the ending.

The opening shore and Tidal Vault look out over a line of broken cliffs
and a signal mast. Watch the distant lights move behind the pillars of
Bell Court and the Empty Cathedral. Some passages lead into long caves
where you can sprint past blue waterfalls and back into daylight.

| District | Landmark | Hunter |
|---|---|---|
| Lotus Dusk | Paper lanterns float up from Lantern Walk. | Seed skimmers bank to one side, spit and dive low. |
| Tidal Vault | Ride the rising platform in Tide Stairs. The Cistern has a split lower floor. | Nautiluses fire two offset rings. |
| Cinder Wood | Gold marks close in before each flame in Ember Flue. The Foundry doubles back above its lifts. | Kiln hoppers lob two volleys of embers. |
| Spore Hollow | Kaleidoscopic eyes bloom above the mushroom caps. Climb Orchid Court from below. | Bladders scatter low arcs, then aim a thorn at you. |
| Rime Choir | A rainbow winds through the hanging ice. Watch the landing lanes in Icefall. | Ice mirrors fire sheets of shards and a rotating cross. |
| Violet Deep | A horned skull eclipses the sky above the bone fields. Jump over the blade in the Loom. | Loom spiders mark a column, then drop a lattice with one open lane. |

### Guardians

| Biome | Guardian | What to watch for | Reward |
|---|---|---|---|
| Lotus Dusk | The Lantern | Jump a low sweep, duck a high one and sidestep the column | Plume opens Signal Shaft, Tidal Vault and Cinder Wood |
| Tidal Vault | Tidemother | Sidestep the geysers. Jump the wave coming from the arrows | Prism triples shot damage |
| Spore Hollow | The Mycelium | Leave the marked beds. Crouch under the descending canopy | Bloom adds healing drops while you’re hurt |
| Cinder Wood | Ash Stag | Jump the charge and low shockwaves. Duck the flying antlers | Orbit fires three shots |
| Rime Choir | Bell Warden | Evade the slam and falling ice. Jump as the two chimes meet | Frost slows hostile bullets by 25% |
| Violet Deep | Iris, Night Hydra | Break all three crowns. Jump the ring or move into the mint gap | The ending |

Victories outside the starting district raise the pressure on the
remaining routes. Later enemies fire earlier, aimed shots move faster and
the grace period after a hit falls from 90 ticks to 60 on CHILL. Gear and
extra hearts never raise the difficulty. Guardians take a one-second
breather between attack sequences. Shots already in flight keep moving.
At half health the first five guardians clear their attacks and give you two
seconds to reposition. Watch for a pulsing ring and a second growl. Iris
takes the same break when the last crown falls. On HARD the four middle guardians can mix in their alternate
specials from the first half. Release aim and fire to crouch with Down.
The laser's dotted center stays fixed. Its two warning lines
close in for three quarters of a second before the beam fires for a quarter
second. You can cross the lines safely while they close. The upper right
shows which way to dodge. Stray bullets clear when a beam is marked.
In the second half of Spore Hollow, Rime Choir and Violet Deep fights,
**X2** warns that the marked attack costs two hearts.
You can pass through a moving guardian safely except during the Ash Stag's
marked charge and the Bell Warden's downward slam.

Iris's three crowns take turns. Pink fires a fan, mint marks a laser column
and gold lobs five arcing shots. Each has a separate health bar. Destroy
a crown to silence it. The last one exposes the eye. After the final blast,
the game shows your clear time, deaths and seed before sunrise. Time counts
active simulation ticks, including retries and door transitions. Pausing and
the ending stop the clock. Start skips ahead to the closing scene. Press
Start there to return to the title.

The guardian's gold life meter turns pink at half health.
Skulls above the doorways mark both ends of a hall. Horns mark the
final fight with Iris. You can turn back under the skull. Once you move
fully inside, the shutters fall and the shafts close. The music fades
under the guardian’s growl. Shards gather around an eye that bursts open
to reveal the guardian. You can move and aim during the reveal. Attacks
on both sides wait until it ends. Both halves of
the 640 × 240 arena stay connected, so you can run the full width without
resetting the fight. Each of the first five guardians bursts into its district
color. Victory immediately reopens the doors and refills your health.
If you die, the approach reopens and the guardian is at full health on your
next visit.

Red sparks and a flash in the heart meter signal damage. A mint ring means
Sun Ward blocked the hit. At zero hearts, the pilgrim bursts into shards and
a blue spark rises from the spot. The return takes about two and a half seconds.

**Progress lasts for this run.** In CHILL, death returns you to the last defeated guardian
or the start. You keep equipped weapons, relics, gear, extra hearts, cleared
enemies, shortcuts, maps and memories. Reusing the seed recreates the
same layout with fresh encounters. Powering off clears progress.

<details>
<summary>Full map for seed 1AF142 (spoilers)</summary>

<img src="docs/astralia-1AF142.png" width="100%" alt="Seed 1AF142 has 606 screens and 10 shortcuts across the surface, six courts and their vaults."/>

</details>

## Controls

| Action | N64 | Mac keyboard |
|---|---|---|
| Move | D-pad or stick | Arrows or WASD |
| Run | Hold Z while moving | Shift |
| Store a Speed Booster burst | Tap Down at full speed | Tap Down or S at full speed |
| Launch a stored burst | Aim with the stick or D-pad, then tap R | Hold a direction and tap E |
| Jump, hold for height | A | Space or J |
| Fire continuously | Hold B | K or B |
| Strafe while keeping your facing | Hold R | Hold E |
| Plant feet and aim | Hold L + R, aim with stick or D-pad | Hold Q + E and use arrows |
| Aim diagonally down | L while firing | Q while firing |
| Low dash after collecting Slide | Down + A on solid ground | Down + Space |
| Echo / Ripple | C-up / C-down | U / I |
| Prism / Orbit | C-left / C-right | C / V |
| Return to Pulse | Tap the selected beam’s C-button again | Tap its key again |
| Crouch | Down while still | Down or S |
| Drop through mint platforms | Hold Down + A | Hold Down + Space |
| Enter a door while grounded, with B and R released | Tap Up or flick the stick up | Up or W |
| Pause or resume | Start | Enter |
| Change pause page | L / R | Q / E |
| Swap the two maps directly | C-left or C-right | C or V |
| Browse inventory | Stick or D-pad up / down | Up / Down |
| Show movement guide in Inventory | Hold Z | Hold Shift |
| Equip a highlighted beam | A | Space |
| Choose / back out of a pause menu | A / B | Space / K |

### Aim and movement

- **Free aim** with B and the stick. Horizontal input also steers the pilgrim.
- **Strafe** by facing a target, holding R and moving away. Keep B held to
  fire. On the D-pad, Up or Down angles shots while you strafe. If you
  have a stored burst, press R at neutral before moving to avoid launching.
- **Plant** with L + R for precise aim. Use the stick or eight D-pad
  directions. Centering the stick keeps the reticle steady. In the air you
  keep your momentum. A shot, a shoulder button or looking vertically
  breaks a spin.
- **Wall jump** is available from the start. Touch a wall in the air,
  release A, then press away and A again. You have a quarter second after
  wall contact. Either input can come up to five frames before the other,
  and you can hold away the whole time. A wall kick preserves spare jumps.
- **High Jump** extends a held ground jump from 111 to 156 pixels at rest.
  Tap A for a short hop. Wall kicks and air jumps keep their usual height.
  Wing locks still require Jet Wings or Pinion.
- **Air jump** by releasing A and pressing it again. You start with one
  jump and can wall kick immediately. Jet Wings and Pinion each give one
  extra jump in either order. A winged banner announces double or triple
  jump. Mint chevrons below the health bar count the jumps left. Touch the
  ground to refill them.
- **Slide** after learning it in Star Observatory. On solid ground, press
  Down + A to dash 100 pixels in the direction you face. A running start
  extends the dash to 130 pixels. Keep moving to crawl out under a low roof.
- **Drop** through a striped platform with Down + A. Hold both to keep
  falling through the next ledges. Release either to catch the next one.
  Landing on solid ground ends the fall. Press A again to dash.

### Equipment

Look for stacked chevrons on the upper floor of a court. Pink means you
need another air jump. Mint means you can climb. For two chevrons, double
jump to the shelf, then jump to the bridge. For three, chain all three
jumps from the floor, pressing again near the top of each jump. Beat the
guard to reveal a crystal on the right. Drop back through the bridge with
**Down + A**. All five climbs are optional.

| Map letter | Pickup | Where to look | Effect |
|---|---|---|---|
| Z | Speed Booster | Dusk Relay, first shelf | Hold Z in one direction. After 24 ticks at running speed, tap Down to store a burst. |
| S | Slide | Star Observatory, ground floor | Fits under the low gold gates. |
| J | Jet Wings | Star Observatory, directly above MAP | One extra jump in the air. |
| B | Breaker | Moon Archive, upper gallery | Boosted runs and stored bursts shatter gold cracks. |
| P | Pinion | Undertow, upper gallery | Adds another air jump. With J you can triple jump. |
| U | High Jump | The Belfry, upper Foundry | Hold A from the ground to jump higher without spending an air jump. |
| K | Kinetic | Black Kiln, upper gallery | Charges the booster in 12 ticks. Boost and burst hits deal eight damage instead of five. |
| H | Halo | Orchid Court, triple jump | Spin jumps clear nearby enemy shots. Breaking spin ends the shield. |
| L | Lance | Glass Station, triple jump | Hold R for 0.7 seconds until the reticle turns gold. Press B for five extra damage on the center shot. |
| E | Echo | The Dynamo, above Signal Shaft after earning Plume | A direct hit deals 1× damage. Every bounce adds 1×, so three bounces deal 4×. |
| C | Coil | Star Observatory, double jump | Extends the stored burst from 3.5 to 6 seconds. |
| F | Firefly | The Cistern, double jump | Shortens time between shots by three ticks for all weapons. |
| W | Sun Ward | The Foundry, double jump | Absorbs one hit, then recharges in eight seconds. A mint line beside your weapon means it is ready. |
| R | Ripple | Hidden Lotus Dusk climb | Expanding red and blue waves pierce wisps. Walls stop them. |
| M | Seeker pods | Hidden climbs in Tidal, Cinder, Spore and Rime | Each pod adds one simultaneous homing missile, up to four. |

At 60 ticks per second, Pulse fires every 10 ticks, Orbit and Ripple
every 15, Echo every 17 and Prism every 24. Firefly takes three ticks off
each interval. Prism deals three damage per hit.

Beams travel up to 540 pixels. Echo can travel up to 864 pixels and keeps
ricocheting until it hits a target or runs out of time. Its trail turns gold
at 4× damage. Each further bounce still adds 1×. Lance adds five damage once on hit.

### Hidden weapon paths

Look for the short gold lip and moving lights under a wall. Face the
opening and press **Down + A**. Some passages hide a refuge where you can
refill all missing hearts once. Others lead to a guarded weapon.
In Cinder Wood and Rime Choir, keep running with **Z** to hit the gold plate at full
speed. You can back up to the tunnel for another attempt. Gold arrows turn
mint once you have opened the ceiling and collected enough air jumps.

Double jump to a shelf in Lotus, Tidal and Cinder. Triple jump straight to
the bridge in Spore and Rime. Defeat the guard for the weapon, then drop
through the bridge. You can collect the four pods in any order. Hold fire
with any beam to send missiles after distinct visible targets. Each pip
under the weapon name represents one pod. Pink means its missile is flying.
With no target in sight, one missile flies ahead in your aim direction.
Watch its mint trail curve toward a target as it appears. If the beam
destroys the target first, the missile searches for another.

### Speed Booster

Hold **Z** and run until the mint bar fills and mint streaks appear. Tap
**Down** on the ground to store the burst. Gold sparks orbit you while the
gold bar counts down. You can turn, move and jump with **A** while charged.
Point the stick or D-pad to preview the direction with a gold arrow, then
tap **R** to launch. The stick follows your exact angle. In the air you
can also launch downward. On Mac, use **Shift**, **Down**, **Space** and **E**.

Both the booster and burst can damage enemies. Gold cracks require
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
- `build/n64/astralia-replay.z64` loops a 19,974-tick diagnostic. It collects
  the Speed Booster at Dusk Relay, runs west and climbs to Star Observatory,
  finds Slide and the map, checks both atlas pages and climbs for Jet Wings.
  It skips to a low gate and slides under it. After editing the seed,
  it resumes at the junction with Plume to test the wall jumps in Signal
  Shaft, picks up Echo, opens the confirmation and cancels. It skips travel
  to collect Breaker, sprints through a gold wall and visits each district's
  crested hunter and medium enemy.
  A fresh run collects the booster, stores a burst, jumps, launches with R,
  climbs East Tower and Bell Court, fights The Lantern and checks the earned
  Plume in Inventory. It skips travel between the later halls and walks past
  each western skull to start the fight. It uses controller inputs against
  every guardian, targeting each hydra head before the eye. It
  plays through the collapse, results and sunrise before starting the next lap.
  **FAIL** stays visible if a checkpoint or render budget check fails.
- `dreamAtlas` exports `docs/astralia-<seed>.png` with every gate open and
  `docs/caves-<seed>.png` with ten examples from the same collision data.
- `./build-n64.sh -Pastralia.garden=true` builds Garden with its own mesh
  bank. Pass `--garden` to the compiled Mac executable for the Garden preview.

## Extending the world

[Atlas.kt](src/commonMain/kotlin/Atlas.kt) uses a 45 × 28 surface grid of
320 × 240 cells. Each seed rearranges the districts and offsets their
chambers. Relic gates control access at the borders. More than one route
can link neighboring regions. Each district belongs to one connected
surface area, with branches that can extend across its original bounds.

An overlook joins six screens across two levels. Run and jump across the
gaps above, or drop to the floor and climb the side ledges. Tidal Vault,
Violet Deep and Rime Choir have moving ferries at the far end. Jump from
the crest to reach the center ledge with High Jump. In Tidal Vault and
Spore Hollow the ledge also dips within reach of an ordinary jump. Some
upper routes loop back to another passage or a neighboring district.

[Contour.kt](src/commonMain/kotlin/Contour.kt) defines each slope as a
series of points. Feet, shots, scenery and the passage diagram all use
those points. The first switchback has a saddle west of Dusk Relay.
Look for banks under vertical turns, terraces at the Spore Hollow overlook
and a sharp peak in Rime Choir. Two clear passages can share a ridge that
rises 96 pixels and stays level across the join. Keep a level strip at
each open edge wider than a single 10-pixel burst step. The generator
can join adjacent passages into a rolling cave. It places matching
32-pixel shoulders between its entrance, interior and exit screens.

[TerrainTest.kt](src/commonTest/kotlin/TerrainTest.kt) covers each profile
in both directions, bursts over the crest, drops and projectile impacts.
An exposed wall beside a central shaft landing fills all 240 pixels. A
wall resting on a floor uses the shorter 224-pixel mesh.

All six fights take place in two adjoining surface cells. The atlas
export marks each pair with a gold diamond. [ArenaDoors.kt](src/commonMain/kotlin/ArenaDoors.kt)
draws the skulls and shutters using the same exits as collision checks.
[ArenaDoorsTest.kt](src/commonTest/kotlin/ArenaDoorsTest.kt) checks entry
through both doors and the shafts, the pause behavior during the reveal,
and the sound cue for each guardian.

Two more bands hold the courts (up to 5 × 3 screens plus a guarded room
above) and vaults (up to 5 × 2). Empty rows and columns keep their edges out of the surface
camera. `sanctuary` connects each district to its two interiors with three
door pairs. [Doors.kt](src/commonMain/kotlin/Doors.kt) defines the locks
and names. [ExplorationTest.kt](src/commonTest/kotlin/ExplorationTest.kt)
checks both directions, held inputs, map visibility and the render budget.

[Pause.kt](src/commonMain/kotlin/Pause.kt) draws the maps and exit prompt.
[Inventory.kt](src/commonMain/kotlin/Inventory.kt) builds a list from the
current gear and relics when play pauses. Its [icons](src/commonMain/kotlin/ItemIcons.kt)
use screen-space shapes. [InventoryTest.kt](src/commonTest/kotlin/InventoryTest.kt)
checks navigation, beam selection and text bounds for both control schemes.

The machine halls use two counter-rotating gears and a moving lift with the
same period. The platform carries the player until a jump or drop.

[Cavern.kt](src/commonMain/kotlin/Cavern.kt) uses a vertical dead zone to
keep the camera steady as the player jumps under a shaft. The viewport
can touch up to four grid cells. Follow their open exits from the player’s
cell and fill disconnected corners with faceted stone. That keeps the
cavern visible on the way into a shaft. [Atmosphere.kt](src/commonMain/kotlin/Atmosphere.kt)
anchors glints, cave drips, swarms and vents to the terrain.

[Scenery.kt](src/commonMain/kotlin/Scenery.kt) scrolls the coast and
city skyline at one third of the camera’s horizontal speed. The moon
moves more slowly. Use `CavernWindow.anchored` for anything that touches
the terrain. It compensates for depth in both position and scale. On
slopes each plant has its own root sampled from the ground profile. Flat
groves share one mesh. Open shafts use hanging windows and clear landings.
[SceneryTest.kt](src/commonTest/kotlin/SceneryTest.kt) projects the mesh
commands back into screen coordinates and checks roots and skyline seams.

<img src="docs/caves-1AF142.png" width="100%" alt="Ten passages from Astralia’s collision data, including a long ridge, a saddle and a banked turn."/>

[RoomShapes.kt](src/commonMain/kotlin/RoomShapes.kt) lays out the ledges
and rock formations inside each screen. The generator reserves space for
enemies and pickups before building terrain so that unlocking a frontier
after clearing a room preserves the layout. To add room shapes, extend the
variant selection and `terrain` together.
Budget nine collision blocks per cell. Leave x = 160 clear for normal upward
routes and keep rises below the 111-pixel single-jump peak. The optional
Signal Shaft specifically requires wall kicks. Every south exit needs a
landing and each breakable wall needs space to build speed. Add input tests
to [AstraliaTest.kt](src/commonTest/kotlin/AstraliaTest.kt) or
[SignalTest.kt](src/commonTest/kotlin/SignalTest.kt). The JVM
[atlas tests](src/jvmTest/kotlin/AtlasTest.kt) check reciprocal links,
both progression orders and pickup landings across 10,001 sampled seeds.
They sample movement and obstacle traversal separately. On seed `1AF142`
there are over 100 distinct interior layouts in the non-boss screens, comparing
platform and obstacle bounds without the floor, ceiling, walls or scenery.

[Runner.kt](src/commonMain/kotlin/Runner.kt) uses fixed-point motion at 60
simulation ticks per second. Rendering can run slower. [Patterns.kt](src/commonMain/kotlin/Patterns.kt)
reuses 40 hostile projectiles. [Hydra.kt](src/commonMain/kotlin/Hydra.kt)
shares each crown’s coordinates between rendering, collisions and the replay.
With the N64 runtime's `gc=noop`, reuse buffers for both the frame loop and
world generation. [CavernTest.kt](src/commonTest/kotlin/CavernTest.kt)
covers the junction, precision aim, gear, enemy attacks and the hydra.
[EncounterTest.kt](src/commonTest/kotlin/EncounterTest.kt) checks shots
across rooms, guardian timing, laser collisions, music and the ending.
[PlaytestTest.kt](src/commonTest/kotlin/PlaytestTest.kt) checks phase breaks,
gate hints after a death, held drops, strafing, dash refuges, pickup
banners, weapon shortcuts and fire rates.
[ExpeditionTest.kt](src/commonTest/kotlin/ExpeditionTest.kt) checks the
hidden routes with controller inputs, homing capacity, Ripple, dormant
arenas, one-time tips and the run clock.
[RebirthTest.kt](src/commonTest/kotlin/RebirthTest.kt) covers damage,
checkpoint returns, attacks across passages and missile targeting.
[LabyrinthTest.kt](src/commonTest/kotlin/LabyrinthTest.kt) covers HARD mode,
the Settings warp, guardian entrance input, and the overlook routes.
[BelfryTest.kt](src/commonTest/kotlin/BelfryTest.kt) checks High Jump,
the Sunblade’s return arc, ferry rides, second-phase attacks and dodges
from the center and both edges of an arena.

[Pilgrim.kt](src/commonMain/kotlin/Pilgrim.kt) draws the same samurai in
the expedition and the sunrise scene. The character renders in front of
the 3D scenery on both hosts. The boots follow distance traveled, the
gauntlet follows the firing direction, and the scarf follows the jump.

[Features.kt](src/commonMain/kotlin/Features.kt) shares hazard positions
between the renderer and damage checks. [Hunters.kt](src/commonMain/kotlin/Hunters.kt)
draws the crested hunters. [MediumEnemy.kt](src/commonMain/kotlin/MediumEnemy.kt)
defines the medium enemies, their silhouettes and attack cues. Both draw
with triangles and rectangles, leaving the mesh bank unchanged.
[MediumEnemyTest.kt](src/commonTest/kotlin/MediumEnemyTest.kt) checks
dodges with starting equipment, damage across rooms and the draw budget.
[UpgradeTest.kt](src/commonTest/kotlin/UpgradeTest.kt)
exercises both air pickup orders, gold walls, lift motion, hazard timing,
route difficulty, all six scores and the return to Drift.

[Score.kt](src/commonMain/kotlin/Score.kt) sequences a 24-bar surface theme,
two eight-bar interior themes and a four-bar guardian theme per district
at 60 ticks per second.
Each district repeats its opening call every eight bars on a lute, water
drop, anvil, bass pulse, hollow log or glass bell. The same instrument
plays a variation inside the court. Channel zero sustains a chord while
seven channels share percussion, plucked notes and effects in the N64 GL
host. Keep the outgoing chord at zero gain for six ticks before switching
samples so a buffer refill can pick up the fade. The final mix applies
a shared 4/3 gain (about +2.5 dB) to music and effects after fades. Run
`python3 tools/score.py` to regenerate the 670,300-byte PCM bank from
scratch. Keep the number of instruments in sync with `n64.gradle.kts`.

Run `python3 tools/growls.py` to regenerate the six guardian voices in
`assets/score`. They add 301,648 bytes of mono PCM to the N64 bank.
Run `python3 tools/resonance.py` to rebuild the low pickup, doorway and
signal chords independently of the title music and Garden. Run
`python3 tools/forge.py` to regenerate the Garden pilgrim GLB, sound cues and
16-second, 90 BPM synth loop. Pulse sweeps from 180 to 66 Hz with a quiet
attack. [BakeWorld.kt](src/jvmMain/kotlin/BakeWorld.kt) builds the mesh
header and a ten-frame projectile sheet. Astralia uses 57 of the 64 resident
mesh slots. [Cavern.kt](src/commonMain/kotlin/Cavern.kt) uses the district sky
as the world mesh and offsets instances relative to it. Young hydras share
the crown model with Iris. A single scale mesh makes up her necks and body.
