# Astra 64

Built with Astra 6.3 and Kengine in Kotlin/Native.

Astra sees a blue sea through her visor. Echo, her floating companion,
hears it. They follow the same tide
through a vast machine, each wondering what lies beyond the world their
senses make. Why does anything exist? How could it? And of all the skies
there might have been, why this one?

Astra 64 is a side-scrolling Nintendo 64 metroidvania. Six biomes share one
continuous surface. Tunnels link broad chambers and narrow climbs. In each
biome a pair of gatehouses leads into a building with a hidden vault. Drift
through petals, rain, sparks, spores and snow, then follow the lights inside.
Beyond the six districts, a final climb leads into the Empyrean.
The hand-built [Garden](GARDEN.md) is also playable separately.

## Begin a run

**New Run** starts the six-digit hexadecimal seed shown on the title screen.
Above **New Run**, the starting district appears beside a gold seed name.
For example, `000000` starts in Lotus Dusk and is called **Silent Universe**.
Try `000001` for a different map in the same district. The 4,096 names
can repeat, so share the six digits to replay an exact map.

The game rolls once when you reach the title. Move Down to **Seed** to
edit it or to **Mode** to choose **CHILL** or **HARD**. Both use the
same world for a given seed. CHILL has checkpoints. HARD gives enemies and
guardians more life, reduces the grace period after a hit, and ends the
run on death. Select **New Run** or press Start to play. The HARD results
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
| Change just that digit | R / Z | E / Q |
| Return to New Run | Up or A | Up or Space |

Hold a C-button for repeat. For the map below, use Right to select each digit
and R or Z to dial in **1AF142**. Values wrap from FFFFFF to 000000.

### Pause and inventory

**Start** pauses or resumes, even while holding Z. Pause opens the map
for your current location. Use **Z / R** to move between **Surface**,
**Interior**, **Inventory** and **Settings**. To reach Inventory, press R twice
from Surface or once from Interior.
On Mac, use **Enter** to pause and **Q / E** to change pages.

Both maps show elapsed time to hundredths of a second in the bottom left.
The clock reads `MM:SS.XX` for the first hour, then adds hours, as in `1:03:27.50`.
The clock keeps running at 60 ticks per second on every pause page.
Enemies, movement and stored bursts stay frozen while you browse.
**Show Timer** also puts the clock between your health and the minimap.
It starts on. Change it on the title screen or in **Settings** with
Left for off, Right for on, or A to toggle. This choice lasts until you
quit or power off. Each new run starts at zero.

Each of the 19 gear pickups has its own floating icon. Inventory shows
a larger version. The map keeps the contents of pink dots
a surprise.

Each pickup gets a winged banner at the bottom for a few seconds. It stays
there as you jump or fall, leaving your health and minimap visible. Check Inventory for the beam name.
Inventory starts with Pulse and shows only what you have collected. It
highlights your latest pickup. Move up or down to read what each item
does and how to use it. The gold star marks the equipped beam. Press
**A** (Space on Mac) on another beam to equip it. Browsing keeps your
current weapon, and passive effects work automatically.
Hold **C-up** (Shift on Mac) in Inventory for a movement guide. Release it
to keep browsing. Movement tips appear once per run, even across deaths.
You can always check a locked doorway or a sealed passage again.

**Settings** shows your mode, gear count, elapsed time and deaths.
Use it to warp to your starting room or **Save and Quit**.
Warp keeps gear, health, and the current checkpoint.
Both confirmations open on **No**. Only the selected answer has a
colored box. Press Left to highlight **Yes**, then A to confirm. B backs
out and Start resumes play.

## Saving and continuing

One run fits in the save slot. **Continue** shows its checkpoint district,
mode, seed and time. Select **New Run** to edit a fresh seed. Press B on
the New Run row to go back. Replacing a save requires a separate **Yes**.
Choosing to go home at the end of the game clears the slot.

- **CHILL** autosaves when you start, find upgrades, awaken a guardian,
  open a shortcut, reach a checkpoint, defeat a guardian or die. Exploration
  changes are also saved periodically. Use **Save and Quit** in Settings
  to capture the latest time and progress before leaving.
- **HARD** only saves through **Save and Quit**. Continue consumes the
  suspension before play resumes. Death or powering down during active play
  ends the attempt. You can suspend again while alive.
- Both modes resume at a safe checkpoint with your saved health, time,
  death count, equipment and permanent world changes. Fights start fresh.
  If Save and Quit fails you stay in Settings and can retry.

The regular ROM requests 32 KiB cartridge SRAM. On a flashcart, use its
normal save flush procedure before switching games or powering down.
Keep the ROM name stable in emulators that name saves after the ROM.
The Mac preview uses `~/.kengine/saves/astra-64/run.dat`. Stats and replay
builds don't access the run. [RunSave.kt](src/commonMain/kotlin/RunSave.kt)
stores a versioned snapshot in 1,958 bytes. The White Tower uses three
bitmaps in the space previously occupied by the three sky rows. Continue
can read a v0.23 run. It keeps the bridge, Still Point and post-Witness
checkpoints and generates an unexplored tower for the same seed. Once
saved in the new format, a run needs the newer ROM.

## First steps

For a guided first run, try `1AF142` in **Lotus Dusk**. For an immediate
choice, try one of the other four starting districts. The arrows beside
the minimap point toward two upgrades, each two to five screens away.
Gold **Z** leads to the Speed Booster. Mint **S** leads to Slide or **J**
to Jet Wings. You can take either first, turn back for the other or
leave both behind. After you collect one, the other arrow guides you
back along the same path to the fork. Use **Settings** to warp back
to the start if you wander off the marked paths.

| Seed | Starting district | Route to Z | Other upgrade |
|---|---|---|---|
| `000002` | Tidal Vault | Drop two floors | Climb two floors for Slide |
| `000003` | Cinder Wood | Climb two floors and head left two screens | Head right two screens for Jet Wings |
| `000004` | Spore Hollow | Head right one screen and drop one floor | Drop three floors for Slide |
| `000005` | Rime Choir | Drop, go right, then drop again | Climb, go left, then climb two floors for Jet Wings |

Hold Down + A to drop through striped platforms. Release before the
ledge you want to land on. Look for the remaining movement upgrade
one floor above **MAP** inside **Star Observatory** in Lotus Dusk.
You can take on the five outer guardians in any order. Each one sleeps
until you tap **Up** at the instrument on the top floor of its court.
You can wake several before choosing your first fight. Spore Hollow
and Rime Choir have tougher enemies even when you start there.

### Lotus Dusk opening

1. Head east with **Pulse**. The seed changes the starting scenery and the
   length of the first two stretches. Climb at the far end, then head west
   to the bronze wheel in **Dusk Relay**. Jump onto the first shelf for the
   **Speed Booster**, marked by two mint arrows pointing right. It’s six
   to nine screen transitions from the start.
2. Keep heading west and climb again. At the junction, walk left past
   **Star Observatory**. Look for the **Slide** icon, an arrow under a
   low ceiling, in the alcove one screen beyond its front door.
3. Return to the gatehouse. Stand in the doorway, release B and R and tap
   Up or flick the stick up. Inside, walk right toward the middle of the
   building. Climb one floor and walk into the
   **MAP** signal. Press Start to open the atlas and C-left or
   C-right to switch between the surface and the local interior.
   **Climb one more floor directly above MAP** to find **Jet Wings**.
   Release A, then press A again in the air to jump a second time.
   On `1AF142`, go one screen left from Jet Wings. Climb the overlapping
   ledges and jump through the ceiling into the telescope room. Stand
   at the telescope and tap **Up** to wake **The Lantern**. Press **A**
   to leave the sky, then hold **Down + A** to drop back through the floor.
4. Return outside and go east through the junction. Pass the Petal Mantis
   and climb **East Tower** at the big bronze wheel. Double back left
   through **Bell Court**, climb again, then head right across the rooftops.
   The lights in **Lantern Walk** lead to **The Lantern**. Walking past the
   skull locks the doors. You can reach this fight with ordinary jumps and
   win with Pulse. Hold **R + B** and aim diagonally up toward the eye
   on the D-pad. Jump over the floor sweep. When the Lantern dips, aim
   straight ahead. Step out of the marked column before the lines meet.
5. Defeat the Lantern to earn **Plume** and open **Signal Shaft**.
   The optional **Echo** beam is above the Lotus Dusk junction. Follow the mint
   arrow on the surface map to the junction one screen east of Star
   Observatory. Climb through the rising arrows into the shaft. Jump into one wall, release A,
   then press away and A in either order. Hold A for height. Alternate sides
   to reach **The Dynamo**. Touch the bouncing beam icon to meet **Echo**.
   Echo follows Astra and lends her a beam. Try bouncing a shot off the wall.
   Stand above the shaft and hold Down + A to return. You can save the
   wall jumps for later.
6. Look for **Breaker**, the cracked gold block, behind a padlock on the
   Lotus Dusk surface. Defeating the Lantern opens this room and both doors
   to **Moon Archive**. Use Breaker to smash gold cracks with a charged run
   or burst. Cross the vault to find Echo’s memory and another way outside.
7. The other districts may be closer than you think. Follow open tunnels
   into **Tidal Vault**, **Cinder Wood**, **Spore Hollow** or **Rime Choir**.
   You can face any of their guardians first, even before the Lantern.
   Find **Pinion** in Undertow after Tidemother and **Kinetic** outside
   in Cinder Wood after Ash Stag. For **High Jump**, climb the Foundry
   and follow the upper hall back toward the entrance side.
8. Each outer victory gives you a crystal along with your relic. The
   diamond on the surface map marks the one **Hell Gate** into **Violet
   Deep**. The gate can sit in a wall, a floor or a ceiling. Each socket
   lights up in the defeated guardian’s color. A closed gate names a
   guardian you still need to defeat.
9. Bring all five crystals to the **Hell Gate**. When you reach its
   approach, the sealed doors stay in view for one second. The crystals
   then fly into their sockets and the doors part. The passage stays
   open for the rest of the run. Inside Violet Deep,
   climb **Empty Cathedral**. Tap **Up** at the orrery to awaken **Iris,
   Night Hydra** and open the way to her hall.
10. Break the crowns and defeat the eye to earn the **sixth crystal**.
    In the **right half of Iris’s hall**, jump onto the raised bridge and
    run right through the arch into the **Empyrean**. Walk left through
    the same arch to return. The floor below still leads through the hall.
11. Keep walking east. Stand under the turning star and tap **Up** to
    enter the **White Tower**. Find a path to the crown and the Witness.

### Reading the atlas

The upper-right minimap shows seven screens across and five high. The
white square stays centered on you. Mint tabs point into unexplored open
passages and gold ticks mark cracked walls. Guardian warnings take this
corner during fights. Pause to see your location name and the full map.

The atlas begins with one screen. Walking reveals each screen you visit.
A **MAP** signal fills in the surface and court of its biome. Bright rooms
are explored and dim ones are newly charted. The vault stays hidden until
you explore it or find its **vault memory**. This reveals the rest of the
vault, adds one life triangle to your maximum and refills your health once per run.
A district signal marks each remaining surface upgrade and Life Shard
with a pink dot. A lone dot in the dark hints at a hidden prize. You still have to
find the way in. Hidden weapon paths and health refuges appear as you
walk into them. You can finish the game with Pulse.

White marks your position. The surface map tracks the five outer crystals.
After Iris it shows all six and a gold arrow over her broken skull.
In the Empyrean, pause for a separate map. The tower starts blank.
Rooms turn mint as you explore. Look for a glowing cross at the end of
a low side passage to reveal the rest of the tower in violet. Stars
mark the Still Point and the Quiet Bell once you clear it. The left
side shows the approach and Sun Shrine. A room’s thought appears
under its name.
The Hell Gate appears when you map its approach or earn your first crystal.
A gold arrow points to the local court once you map its door or encounter
a sleeping guardian’s shutter. Using the instrument moves that arrow to
the guardian’s skull, even if you haven't explored the route yet.
After the fight, a broken mint skull marks the same arena
on the surface map and minimap. While you're inside, a white frame
surrounds the skull and a short line marks your half of the arena.
Mint crosses mark Life Star shrines.
Pale arches are open doors and pink arches are locked. A pink bar across
a passage marks a guardian seal. Gatehouses and passage locks name the
guardian to defeat. Gold cracks and low vents lead to optional routes.
Each Life Star refills your health and adds a triangle. Two or three mint ticks
below a gear room suggest a jump sequence. Gold ticks there point to a
floor switch. A vertical burst can clear the gap even without wings.

### Sky memories

Look for the destination name above each gatehouse. **Star Observatory**
is the building in Lotus Dusk one screen west of the junction below Signal
Shaft. Each district has its own building with an instrument on the top
floor. The interior map marks an unused instrument with a mint cross.
Climb the two overlapping platforms below it, then jump through the floor.

Stand by the instrument and tap **Up** to see the district guardian in
the stars. Each instrument holds a two-line reflection on perception,
existence or what survives a life. You can find the outer five in any
order. The seed changes the climb. Each constellation stays with its
guardian. The Cistern always shows Tidemother’s jellyfish. The first viewing refills your health
and opens every approach to that guardian, including shafts. The fight
starts when you cross the threshold in the arena. You can revisit the sky
at any time. The run timer keeps counting while you read.

Press **A**, **B** or **Start** to return. Hold **Down + A** to drop back
through the floor. The **Interior** page tracks the six sky memories.
The six vault memories and all 19 gear pickups remain separate.

<details>
<summary>All six interior routes and their keys</summary>

Each court has a front door and an upper door into the vault. Defeating
an outer guardian opens that district’s vault from the court and from a
second gatehouse outside. In Violet Deep the five crystals already open
both buildings. All three doors work both ways.

| Biome | Court | Instrument | Front door | Vault | Vault opens after |
|---|---|---|---|---|---|
| Lotus Dusk | Star Observatory | Telescope | Open | Moon Archive | The Lantern |
| Tidal Vault | The Cistern | Tide wheel | Open | Undertow | Tidemother |
| Cinder Wood | The Foundry | Solar forge | Open | Black Kiln | Ash Stag |
| Spore Hollow | Orchid Court | Dream orchid | Open | Root Memory | The Mycelium |
| Rime Choir | Glass Station | Glass organ | Open | The Still Sea | Bell Warden |
| Violet Deep | Empty Cathedral | Orrery | All five victories | Quiet Machine | All five victories |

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
Defeated enemies burst into colored shards. Listen for a short cry when a
monster winds up and a deeper roar from a guardian. A bright spark marks
each hit, including hits on individual hydra crowns.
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
double jump to the high shelf for **High Jump**. A wall kick can also get
you up there. Hold jump from the ground for a longer ascent. Look for the
gold trails under your boots.

### Medium enemies

Each district has one medium species. The first mantis is one screen east
of the junction below Signal Shaft. Others patrol open stretches and guard
gear. Their health bar appears after the first hit. You can pass a patrol
and come back to finish the fight. Only the mantis dash and reaper drop
hurt on contact.

The ten guarded climbs and the Belfry are duels. Cross the gold line to
engage the guard. Shots from outside cannot hurt it. The entrance turns
pink and seals behind you until the guard falls. An exclamation mark
warns you where a column of flame or spikes will erupt. The mark stays
where it first appeared, so you can step aside or jump over it. Watch
for the same warning over fixed vents in some later passages.

In shafts, a dotted arrow from the wall marks the full reach of a flame
jet or a row of spikes. The arrow flashes pink before the trap fires.
Climb near the middle or wait for the spikes to pull back. You can run
under both kinds of trap.

Watch for spinning saws on short rails and paired lightning nodes in
the six districts and the White Tower. Jump across the rail when the saw
moves toward you. Dots travel inward from both nodes for just over half
a second before the lightning strikes. Jump the arc or wait outside the
nodes until the flash ends. The violet nodes are safe while they recharge.

Medium patrols, duel guards and archangels have double their base health
after district, victory and difficulty bonuses. Their attack timing
and damage stay the same.

| District | Enemy | How to dodge |
|---|---|---|
| Lotus Dusk | Petal Mantis | Watch the arrows along the floor. Jump when it opens its blades and dashes. |
| Tidal Vault | Bell Jelly | Two bubbles dip and rise as they drift apart. Stay in the gap or jump over one. |
| Cinder Wood | Kiln Crab | Watch the raised claw and dotted line. Jump the low shot and duck the high one. |
| Spore Hollow | Briar Maw | Step off the marked roots before the thorns shoot up. |
| Rime Choir | Frost Owl | Wait for the dotted sightline, then move away from the crosshair. |
| Violet Deep | Chain Reaper | Step outside the marked column. Shoot as it reels itself back up. |

### The six districts and the Empyrean

Each district has a second family of enemies. Aim for the golden eye in the
middle.

### Soundtrack

The N64 soundtrack starts in **Auto** with The Sky Below on the title
screen. In play, the music follows the district sky once you cross the
boundary. Stepping back before the sky changes keeps the current track.

| Area | Track |
|---|---|
| Lotus Dusk | The Sky Below |
| Tidal Vault | Undertow |
| Cinder Wood | Afterglow |
| Spore Hollow | Already Here |
| Rime Choir | The Still Sea |
| Violet Deep | Quiet Machine |
| White Tower and the Empyrean | Infinite Mirrors |

Tap **L** to pick a song in table order, then return to **Auto** after
Infinite Mirrors. A selected song loops across areas, battles and menus.
Hold **L for three seconds** to switch music off or back on. The game
remembers the selection while muted. Effects and crystal notes still play.
Track names and mode changes appear for 1.2 seconds. Restarting the ROM
resets the selection to Auto.

### District landmarks

Inside a gatehouse, the district sky shows through a row of pointed
windows. A pair of amber lamps marks the inside of the doorway. Dust
drifts across the room.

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
| Lotus Dusk | The Lantern | Jump a low sweep, duck a high one and sidestep the column | Plume, access to Signal Shaft, Moon Archive and Breaker |
| Tidal Vault | Tidemother | Sidestep the geysers. Jump the wave coming from the arrows | Prism triples shot damage |
| Spore Hollow | The Mycelium | Leave the marked beds. Crouch under the descending canopy | Bloom adds healing drops while you’re hurt |
| Cinder Wood | Ash Stag | Jump the charge and low shockwaves. Duck the flying antlers | Orbit fires three shots |
| Rime Choir | Bell Warden | Evade the slam and falling ice. Jump as the two chimes meet | Frost slows hostile bullets by 25% |
| Violet Deep | Iris, Night Hydra | Break all three crowns. Jump the ring or move into the mint gap | Sixth crystal and sky bridge |
| The Empyrean | The Witness | Move out of the beam. Watch the orbits tighten before dodging the volley | The walk home |

Guardian victories raise the pressure on routes outside Lotus Dusk. Later enemies fire earlier, aimed shots move faster and
the grace period after a hit falls from 90 ticks to 60 on CHILL. Gear and
extra life triangles never raise the difficulty. The Lantern rests for a second
between sequences. Later guardians recover more quickly, down to two
thirds of a second for Iris on CHILL. Shots already in flight keep moving.
At half health the first five guardians clear their attacks and give you two
seconds to reposition. Watch for a pulsing ring and a second growl. Iris
takes the same break when the last crown falls. On HARD the four middle guardians can mix in their alternate
specials from the first half. Release aim and fire to crouch with Down.
The laser's dotted center stays fixed. Its two warning lines
close in for three quarters of a second before the beam fires for a quarter
second. You can cross the lines safely while they close. The upper right
shows which way to dodge. Stray bullets clear when a beam is marked.
In the second half of Spore Hollow, Rime Choir, Violet Deep and Empyrean fights,
**X2** warns that the marked attack costs two life triangles.
You can pass through a moving guardian safely except during the Ash Stag's
marked charge and the Bell Warden's downward slam.

Iris's three crowns take turns. Pink fires a fan, mint marks a laser column
and gold lobs five arcing shots. Each has a separate health bar. Destroy
a crown to silence it. Once all three fall, the eye weaves across the hall.
Dodge the first fan and keep moving as the eye aims a second one at your
new position. Jump the ring and sidestep the column. On the next pass,
find the mint gap and duck the high beam. Each crown has 60 health on
CHILL and the eye has 144.

The **White Tower** rises 25 floors. Two routes wind up through the
Ivory Halls, Choir of Wings, the Inverse, the Golden Tide and Infinite
Mirrors. Galleries connect the routes every few floors. Steer between
staggered platforms or use your wings to skip a landing. Ordinary jumps
are enough to climb. Hold **Down + A** to fall through several platforms
and release to catch the next one.

Three optional archangels guard dead ends. Their doors close once you
step inside. One guards a Life Star. Another awakens the **Quiet Bell**,
refilling health and giving you a checkpoint halfway up. The **Holy Beam**
can turn up in a side chapel anywhere from the lower galleries to the
upper reaches. Its archangel moves with it. The seed fixes its location.
Saves that already opened the tower in v0.24 keep the original chapel.
The **Still Point** restores health and sets a checkpoint before the last hall.

For the **Sun Shrine**, follow a side branch about halfway up the tower.
The door can be on either side. Tap **Up** under the star to enter. The spring is
three rooms west of the entrance. The throne is three rooms east. Jump
the raised altar on the way. Tap **Up** at the throne to sit and recover
all your health. Each line of the meditation gets about 3½ seconds. A, B or
Start ends it early. You can visit before or after the Witness.

Aim for the jewel in each angel. The wings and halo are safe to pass
through. Watch for a pink flash before the attack.

| Angel | Attack | Opening |
|---|---|---|
| Seraph | Three aimed shots | Change direction after the wings fold. |
| Wheel | Two rings of shots | Step through the first gap, then move over for the second. |
| Cantor | Five falling notes | Leave the spot where you stood when the warning began. |

The Witness has 480 health on CHILL and 576 on HARD. Aim at the mask.
When the third eye opens and the rings draw in, prepare to dodge the
volley. At half health the mask falls away and the second phase begins.
Aim for the light in the figure’s chest. Watch for a second fan from
the opposite side, an extra ring of shots, the converging chimes and
the opening in the eclipse.

After the Witness dissolves and the crystals rise, walk east to the
house. You can still turn back. **Tap Up at the light** when you are
ready to go home. That stops the clock, including time spent in menus,
retries and the final walk. Your time, deaths, seed,
gear percentage and memory count appear before sunrise. Finish without
dying for a winged emblem and a different sunrise animation. Finding Echo
changes who comes home with Astra in either ending.
Start skips ahead to the closing scene. Press Start there to
return to the title.

The guardian's gold life meter turns pink at half health.
Skulls above the doorways mark both ends of a hall. Horns mark the
fight with Iris. You can turn back under the skull. Once you move
fully inside, the shutters fall and the shafts close. The guardian growls. Shards gather around an eye that bursts open
to reveal the guardian. You can move and aim during the reveal. Attacks
on both sides wait until it ends. Both halves of
the 640 × 240 arena stay connected, so you can run the full width without
resetting the fight. Each of the first five guardians bursts into its district
color. Victory immediately reopens the doors and refills your health.
If you die, the approach reopens and the guardian is at full health on your
next visit.

Red sparks and embers falling from the life meter signal damage. A mint ring means
Sun Ward blocked the hit. At zero health, Astra bursts into shards and
a blue spark rises from the spot. The return takes about two and a half seconds.

**Progress lasts for this run.** In CHILL, death returns you to the last
guardian you defeated or the start. Above Iris the sky bridge, Quiet Bell and Still Point
serve as checkpoints. You keep equipped weapons, relics, gear, life upgrades, Life Shards, cleared
enemies, shortcuts, maps, awakenings, crystals and memories. Reusing the seed recreates the
same layout with fresh encounters.

<details>
<summary>Full map for seed 1AF142 (spoilers)</summary>

<img src="docs/astra-64-1AF142.png" width="100%" alt="Seed 1AF142 has 637 screens and 13 breakable walls across the surface, six courts and their vaults."/>

</details>

## Controls

The N64 column describes the seven-song cartridge. In builds with the
sequenced score, L goes back a page, lowers the selected seed digit and
aims diagonally down while firing. Hold Z for the Inventory guide in those
builds. The Mac preview uses the keyboard column.

| Action | N64 | Mac keyboard |
|---|---|---|
| Move | D-pad or stick | Arrows or WASD |
| Run | Hold Z while moving | Shift |
| Store a Speed Booster burst | Tap Down at full speed | Tap Down or S at full speed |
| Burst at full speed or from storage | Aim and tap R, even with Z held | Aim and tap E, even with Shift held |
| Jump, hold for height | A | Space or J |
| Fire continuously | Hold B | K or B |
| Strafe while keeping your facing | Hold Z + R | Hold Shift + E |
| Plant feet and aim | Hold R and aim with stick or D-pad | Hold E and use arrows |
| Aim diagonally down | Hold R and point diagonally down while firing | Q while firing |
| Low dash after collecting Slide | Down + A on solid ground | Down + Space |
| Echo / Ripple | C-up / C-down | U / I |
| Prism / Orbit | C-left / C-right | C / V |
| Return to Pulse | Tap the selected beam’s C-button again | Tap its key again |
| Crouch | Down while still | Down or S |
| Drop through mint platforms | Hold Down + A | Hold Down + Space |
| Enter a door or use an instrument while grounded, with B and R released | Tap Up or flick the stick up | Up or W |
| Leave a sky memory or meditation | A, B or Start | Space, K or Enter |
| Pause or resume | Start | Enter |
| Next track or Auto | Tap L | — |
| Toggle music | Hold L for 3 seconds | — |
| Change pause page | Z / R | Q / E |
| Swap the two maps directly | C-left or C-right | C or V |
| Browse inventory | Stick or D-pad up / down | Up / Down |
| Show movement guide in Inventory | Hold C-up | Hold Shift |
| Equip a highlighted beam | A | Space |
| Choose / back out of a pause menu | A / B | Space / K |

### Aim and movement

- **Free aim** with B and the stick. Horizontal input also steers Astra.
- **Strafe** by facing a target, holding Z + R and moving away. Keep B held
  to fire. On the D-pad, Up or Down angles shots while you strafe.
- **Plant** by holding R with Z released. Use the stick or eight D-pad
  directions. Centering the stick keeps the reticle steady. Keep R held
  and toggle Z to switch modes. At full speed or with a stored burst, press R at neutral
  before aiming to save the charge. In the air you keep your momentum.
  A shot, a shoulder button or looking vertically breaks a spin.
- **Wall jump** is available from the start. Touch a wall in the air,
  release A, then press away and A again. You have a quarter second after
  wall contact. Either input can come up to five frames before the other,
  and you can hold away the whole time. A wall kick preserves spare jumps.
  Hold Z through contact and takeoff to carry your running speed and
  active blue boost away from the wall. Release Z for a shorter kick.
- **High Jump** extends a held ground jump from 111 to 156 pixels at rest.
  Tap A for a short hop. Wall kicks and air jumps keep their usual height.
  Any move that reaches a high landing works, even before you find wings.
- **Air jump** by releasing A and pressing it again. You start with one
  jump and can wall kick immediately. Jet Wings and Pinion each give one
  extra jump in either order. A winged banner announces double or triple
  jump. Mint chevrons below the health bar count the jumps left. Touch the
  ground to refill them.
- **Slide** under a low gate. On solid ground, press
  Down + A to dash 100 pixels in the direction you face. A running start
  extends the dash to 130 pixels. Keep moving to crawl out under a low roof.
- **Drop** through a striped platform with Down + A. Hold both to keep
  falling through the next ledges. Release either to catch the next one.
  Landing on solid ground ends the fall. Press A again to dash.

### Equipment

Look for stacked chevrons beyond cracked walls on the surface and on
the upper floors of Orchid Court and Glass Station. Mint chevrons show
the height of the climb. For two chevrons, double
jump to the shelf, then jump to the bridge. For three, chain all three
jumps from the floor, pressing again near the top of each jump. Beat the
guard to reveal the pickup on the right. Drop back through the bridge with
**Down + A**. All five climbs are optional.

| Guide key | Pickup | Where to look | Effect |
|---|---|---|---|
| Z | Speed Booster | First shelf at Dusk Relay on Lotus starts, otherwise the gold Z route | Hold Z in one direction. After 24 ticks at running speed, tap Down to store a burst. |
| S | Slide | West of Star Observatory on Lotus starts, otherwise the mint S route or above MAP in the Observatory | Fits under the low gold gates. |
| J | Jet Wings | Mint J route when present, otherwise above MAP in Star Observatory | One extra jump in the air. |
| B | Breaker | Lotus Dusk surface, after the Lantern | Boosted runs and stored bursts shatter gold cracks. |
| P | Pinion | Undertow, upper gallery | Adds another air jump. With J you can triple jump. |
| U | High Jump | The Belfry, upper Foundry | Hold A from the ground to jump higher without spending an air jump. |
| K | Kinetic | Cinder Wood surface, after Ash Stag | Charges the booster in 12 ticks. Boost and burst hits deal eight damage instead of five. |
| H | Halo | Orchid Court, triple jump | Spin jumps clear nearby enemy shots. Breaking spin ends the shield. |
| L | Lance | Glass Station, triple jump | Hold R for 0.7 seconds until the reticle turns gold. Press B for five extra damage on the center shot. |
| E | Echo | The Dynamo, above Signal Shaft after defeating the Lantern | A direct hit deals 1× damage. Every bounce adds 1×, so three bounces deal 4×. |
| C | Coil | Lotus Dusk surface, Breaker and double jump | Extends the stored burst from 3.5 to 6 seconds. |
| F | Firefly | Tidal Vault surface, Breaker and double jump | Shortens time between shots by three ticks for all weapons. |
| W | Sun Ward | Cinder Wood surface, Breaker and double jump | Absorbs one hit, then recharges in eight seconds. A mint line beside your weapon means it is ready. |
| R | Ripple | Lotus Dusk surface. Slide under a low gold gate, climb the shaft and defeat the Petal Mantis. | Rainbow and white waves cross as the beam expands. It pierces wisps and stops at walls. |
| H | Holy Beam | Defeat the archangel in the hidden beam chapel of the White Tower. | Pierces ordinary enemies for four damage. Deals seven to the Witness. Equips on pickup. Use Inventory to switch back. |
| M | Seeker pods | Hidden climbs in Tidal, Cinder, Spore and Rime | Each pod adds one simultaneous homing missile, up to four. |

At 60 ticks per second, Pulse fires every 10 ticks, Orbit and Ripple
every 15, Echo every 17, Holy every 18 and Prism every 24. Firefly takes three ticks off
each interval. Prism deals three damage per hit.

Beams travel up to 540 pixels. Echo can travel up to 864 pixels and keeps
ricocheting until it hits a target or runs out of time. Its trail turns gold
at 4× damage. Each further bounce still adds 1×. Lance adds five damage once on hit.

### Life Shards and high ledges

The life meter uses alternating upright and inverted triangles. The colors
cycle across your remaining health. Empty triangles are dark. A small, loose rainbow
triangle restores one unit of health, whether you find it in the world,
in the tower or after defeating an enemy.

Each district hides **two Life Shards**. Slide into a refuge for one.
Climb the Heart Spire for the other. Look for a large, faceted triangle
mounted on the same statue as a **Life Star**. One shard refills your
health. Three form a complete star. Each star adds one triangle to your
maximum for the rest of the run. Inventory tracks all 12 shards and shows
your progress toward the next star. You can collect shards at full health.

The route to each spire spans three to eight screens. The longest routes
link six crossings before the climb. Jump over pink spikes, bubbling
yellow-orange acid in Tidal Vault and red lava in Cinder Wood and Violet
Deep. The sloped stone banks stay dry even at high tide.

Gaps range from 176 to 240 pixels. Take a running jump over the open
ones. The longest pits are deeper and have a single landing off to one
side.

Watch for **cracked gold ledges** in ordinary passages, on climbs, in
building interiors and in the White Tower. A gold ledge flashes pink
when stepped on and gives way after just over half a second. Mint dots
mark where it will return. Each room has at most one of these ledges,
so you can wait on another step or go straight into your next jump.

If you fall in, keep moving and jump out. You take damage where you land
and can take another hit when the grace period ends. Look for pink spikes
with white edges in the pits and on shorter stretches of floor in galleries
and overlooks. The spikes stand 20 to 28 pixels tall.

| Districts | Climb | Try this |
|---|---|---|
| Lotus Dusk and Tidal Vault | Hanging Garden | Double jump onto the high shelf. Jump again to reach the shard. |
| Cinder Wood and Spore Hollow | Launch Well | Run with **Z**, tap **Down** at full speed, then **Up + R** to launch. A triple jump works too. |
| Rime Choir and Violet Deep | Needle Shaft | Jump up the middle, steer into a wall, then tap away and **A**. Alternate walls to climb. |

Hold **Down + A** to drop through a landing on the return trip. In
ordinary shafts with alternating platforms, steer toward each ledge as
you jump. You can reach these ledges with a single jump.

### Hidden weapon paths

Look for the short gold lip and moving lights under a wall. Face the
opening and press **Down + A**. Low passages lead to a refuge, a guarded
weapon or a shortcut. A solid plinth is an invitation to jump over it.
In Cinder Wood and Rime Choir, keep running with **Z** to hit the gold plate at full
speed. You can back up to the tunnel for another attempt. Gold arrows turn
mint once the plate opens the ceiling.

Double jump to a shelf in Lotus, Tidal and Cinder. Triple jump straight to
the bridge in Spore and Rime. Defeat the guard for the weapon, then drop
through the bridge. You can collect the four pods in any order. Hold fire
with any beam to send missiles after distinct visible targets. Each pip
under the weapon name represents one pod. Pink means its missile is flying.
With no target in sight, one missile flies ahead in your aim direction.
Watch its mint trail curve toward a target as it appears. If the beam
destroys the target first, the missile searches for another.

### Speed Booster

Hold **Z** and run until mint streaks appear. Aim with the stick or D-pad
and tap **R** to launch immediately, even with **Z** held.

To save a full charge, tap **Down** or flick the stick down. This works
while running, firing or holding **Z + R**, and after carrying full speed
into a jump. A fresh Down tap takes priority if you press R at the same
time. Pressing **Down + A** together still slides or drops through a ledge.

Gold sparks orbit you while the charge is stored. You can move and jump
with **A**. Release **B** and **R**, then tap **Up** in a doorway to
carry the charge through. **Up + R** still launches you vertically.
Aim and tap **R** to launch in other directions. The arrow previews the
direction, including downward in the air. On Mac, use **Shift**, **Down**,
**Space** and **E**.

Both the booster and burst can damage enemies. Gold cracks require
Breaker even with Echo or Kinetic. For a running start, back up to the far
end of the room and hold Z toward the crack. A pink diamond in the crack
marks a sealed outdoor climb. Smash the wall, double jump to the high
shelf and beat the guard for gear. Plain gold cracks open shortcuts with
another way around. All of these walls are optional.

## Build and test

Use JDK 17, Kotlin 2.5.0 and Kengine with `n64Main` and `realTimeClock` support
at `../kengine`, or set its path in `kengine.local`.
See [Kengine's N64 instructions](../kengine/docs/NINTENDO_64.md)
for the console compiler and Docker setup. Use an **8 MB** configuration for
Astra 64. The Apple Silicon preview needs Xcode and Homebrew SDL3,
SDL3_image and SDL3_ttf. It uses the same simulation with silent 2D graphics.

```sh
./gradlew jvmTest macosArm64Test
./gradlew runDebugExecutableMacosArm64
./build-n64.sh
./build-n64.sh -Pastra.replay=true
./build-n64.sh -Pastra.crossings=true
./gradlew dreamAtlas -Pastra.seed=1AF142
```

- `build/n64/astra-64.z64` is the playable game. Add
  `-Pastra.stats=true` to show performance counters. The game and replay
  use Kotlin/Native optimization by default. Pass `-Pastra.optimize=false`
  to compare an unoptimized build.
- The playable build includes the [seven songs](#soundtrack) when all
  seven WAV masters are together in `~/Music/Astra-64` or the project’s
  `music/` folder, checked in that order. Replace spaces with hyphens
  in the titles, for example `The-Sky-Below.wav`. Use
  `-Pastra.soundtrackDir=/path/to/masters` to change that folder and
  `-Pastra.soundtrack=true` to require every file. The cartridge streams
  stereo IMA ADPCM and retains SRAM saves and the real-time clock.
  With missing masters, the default build falls back to the sequenced
  score. Use `-Pastra.soundtrack=false` to select it explicitly. Stats,
  replay and crossing builds also use the sequencer.
- `./build-n64.sh -Pastra.musicDir="$HOME/Music/Astra-64"` builds
  `build/n64/astra-64-music.z64`, a separate listening test with no saves.
  Supply local masters named `The-Sky-Below.wav` and `Already-Here.wav`.
  The first track starts at the title. Press **L** outside the Seed row
  or **C-Up** while paused to fade to the other track. The selected song
  loops across rooms, battles and menus. Effects and crystal notes still play.
  This two-song test streams uncompressed PCM.
- `build/n64/astra-64-crossings.z64` checks the two northwest exits from
  Lotus Dusk on seed `000002`. It starts after The Lantern with Plume,
  Speed Booster, Slide and Jet Wings. It slides into Cinder Wood and back,
  skips to the higher approach, then crosses into Spore Hollow and back.
  Each 860-tick lap takes about 14.3 seconds at 60 Hz. The district name
  appears below the health bar. Restart the ROM to exercise first-time
  mesh recording again. Later laps reuse the display lists.
- `build/n64/astra-64-replay.z64` loops a 25,532-tick diagnostic. It collects
  the Speed Booster at Dusk Relay, runs west and climbs to Star Observatory,
  collects Slide outside, finds the map inside, checks both atlas pages and climbs for Jet Wings.
  It skips to a low gate and slides under it. After editing the seed,
  it resumes at the junction with Plume to test the wall jumps in Signal
  Shaft, picks up Echo, opens the confirmation and cancels. It skips travel
  to collect Breaker, sprints through a gold wall and visits each district's
  crested hunter and medium enemy.
  The diagnostic pre-activates each guardian’s instrument before testing
  its arena. A fresh run collects the booster, stores a burst, jumps, launches with R,
  climbs East Tower and Bell Court, fights The Lantern and checks the earned
  Plume in Inventory. It skips travel between the later halls and walks past
  each western skull to start the fight. It uses controller inputs against
  every guardian. It watches the Hell Gate open, closes in on each
  hydra head and jumps as the eye aims. It collects six Life Stars and six vault memories,
  crosses the raised bridge, enters the White Tower, collects its map
  and samples five tiers before skipping to the Still Point. After the Witness
  fight it walks home, taps Up and plays through the results and sunrise
  before starting the next lap.
- `dreamAtlas` exports `docs/astra-64-<seed>.png` with every gate open and
  `docs/caves-<seed>.png` with ten examples from the same collision data.
- `./build-n64.sh -Pastra.garden=true` builds Garden with its own mesh
  bank. Add `-Pastra.replay=true` for `astra-64-garden-replay.z64`.
  Pass `--garden` to the compiled Mac executable for the Garden preview.

### Reading the diagnostics

The main, crossings and Garden routes use Kengine's `PortableReplay`.
A missed checkpoint or dropped render or audio command sets **FAIL** for
the rest of the run, even across laps. The replay label itself counts
toward the render limit. The main replay test uses the N64 limits of
512 render commands per draw and 16 audio commands per tick.

In the performance overlay, `CMD=210/446+0` means 210 render commands
this frame, a peak of 446 and zero drops since boot. `A` shows the same
figures for audio, counting every simulation tick. The top line turns red
after a drop. Audio playback can still underrun with zero command drops.

`MIN` is the lowest sampled free heap in KiB. `S` counts simulation ticks
skipped when the game falls more than four ticks behind. The main replay
generates a world four times per lap, at the start, after the seed edit,
before the enemy tour and before the boss route. Watch for changes in
`S` between those points to spot delays during play.

## Extending the world

[Atlas.kt](src/commonMain/kotlin/Atlas.kt) shares one Kengine `HexSeedCode(6)`
between the title editor and map exporter. The title gets its suggestions
from a separate session stream. Each generation attempt resets the atlas's
`XorShift32` from the displayed code and the attempt number. This keeps
`000000` playable and makes retries independent of earlier runs. Preserve
the order of `choose` calls when a change should keep existing layouts.
Even `choose(1)` advances the stream. [AstraTest.kt](src/commonTest/kotlin/AstraTest.kt)
checks layouts from before the migration, including `0D49F6`, which takes
five retries.

The surface uses a 45 × 28 grid of 320 × 240 cells.
Each seed places six clusters of chambers with varying
widths and heights. Tunnels grow through free cells from the reachable
side of the network. A live arena stops that search so no guardian blocks
the path to another first fight. Later passes add longer branches,
loop nearby tunnels back into galleries and put refills at blind ends.
Each seal covers both directions of one crossing. The generator keeps
one crossing to Violet Deep on the Empty Cathedral side of Iris’s hall.
It checks the five outer courts with all halls blocked, moving a front
door if it would strand the instrument behind its own guardian.
[Crystals.kt](src/commonMain/kotlin/Crystals.kt) draws the sleeping
shutters, sockets and gate. [AwakeningTest.kt](src/commonTest/kotlin/AwakeningTest.kt)
checks the instrument controls, entrances, crystals and the Hell Gate.

[Empyrean.kt](src/commonMain/kotlin/Empyrean.kt) opens the high bridge and
Sun Shrine after Iris falls. [Tower.kt](src/commonMain/kotlin/Tower.kt)
uses an independent seeded generator and a 12 × 25 grid above the atlas.
The original six districts keep their room IDs. Active rooms share a
reusable pool of collision blocks. [TowerView.kt](src/commonMain/kotlin/TowerView.kt)
draws the facade, waterfalls, eclipse, mirrors and final transformation.
[Choir.kt](src/commonMain/kotlin/Choir.kt) draws the angels and
[Shrine.kt](src/commonMain/kotlin/Shrine.kt) draws the temple.

[WhiteTowerTest.kt](src/commonTest/kotlin/WhiteTowerTest.kt) checks
alternate routes, rewards, the map, Holy Beam placement and damage, the
half-health transformation and save migration.
[MachineryTest.kt](src/commonTest/kotlin/MachineryTest.kt) checks rail
travel, arc warnings, safe approaches and one-unit healing in both worlds.
[EmpyreanTest.kt](src/commonTest/kotlin/EmpyreanTest.kt) checks the bridge,
climbing and descending every shaft, the Sun Shrine round trip, the three
angel attacks, sustained Ripple fire, the summit, music, command budgets
and the walk home. The seed maps above show the six districts before the
bridge opens.

The generator checks both ends of a possible Slide shortcut with all
such tunnels closed. Each spire has one entrance and stays within its
district. Crowded layouts retry deterministically until every district
has a spire and a refuge. Once all six spires fit, the generator extends
their approaches into unused space without rolling the main routes again.
The new gate and court rules can give a seed
a different map in v0.19 than it had in v0.18.

Thirteen of the eighteen gear upgrades are outdoors. Each district
has at most one gear pickup across its court and vault. Map signals and
memories are separate from the gear count.

An overlook joins six screens across two levels. Run and jump across the
gaps above, or drop to the floor and climb the side ledges. Tidal Vault,
Violet Deep and Rime Choir have moving ferries at the far end. Jump from
the crest to reach the center ledge with High Jump. In Tidal Vault and
Spore Hollow the ledge also dips within reach of an ordinary jump. Some
upper routes loop back to another passage or a neighboring district.

[Contour.kt](src/commonMain/kotlin/Contour.kt) defines each slope as a
series of points. Feet, shots, scenery and the passage diagram all use
those points. The Lotus switchback has a saddle west of Dusk Relay.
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
export marks each pair with a white skull. [ArenaDoors.kt](src/commonMain/kotlin/ArenaDoors.kt)
draws the skulls and shutters using the same exits as collision checks.
[ArenaDoorsTest.kt](src/commonTest/kotlin/ArenaDoorsTest.kt) checks entry
through both doors and the shafts, the pause behavior during the reveal,
and the sound cue for each guardian.

Two more bands hold the courts (up to 5 × 3 screens plus the instrument
room and optional guard room above) and vaults (up to 5 × 2).
Empty rows and columns keep their edges out of the surface
camera. `sanctuary` connects each district to its two interiors with three
door pairs. [Doors.kt](src/commonMain/kotlin/Doors.kt) defines the locks
and names. [ExplorationTest.kt](src/commonTest/kotlin/ExplorationTest.kt)
checks both directions, held inputs, map visibility and the render budget.

Run `python3 -B tools/skulls.py` with Pillow to rebuild the
[guardian map icons](assets/skulls.png).

[SkyMemories.kt](src/commonMain/kotlin/SkyMemories.kt) draws the six instruments
and constellations. Run `python3 -B tools/instruments.py` with Pillow to rebuild
[the instrument sheet](assets/instruments.png). [SkyMemoryTest.kt](src/commonTest/kotlin/SkyMemoryTest.kt)
checks the guardian drawings across seeds, climbs, map markers, activation and one-time healing.

[Title.kt](src/commonMain/kotlin/Title.kt) sets the clock colors and the
seven-pixel spacing shared by the seed digits and their cursor. Kengine's
`drawElapsedTime`, `drawHex` and `drawDecimalRight` reuse one string per
glyph. Budget one text command for each digit and separator. Use
`elapsedTimeWidth` to size the clock panel as hours accumulate. Labels
keep N64's six-pixel cells, including spaces, on the 320 × 240 canvas.

[Pause.kt](src/commonMain/kotlin/Pause.kt) draws the maps and exit prompt.
The surface chart uses `render.budget.remaining` to simplify distant
terrain first. Include new markers in the estimate in `surfaceTerrain`
to keep space for the player, boss icons, timer and legend.
[Inventory.kt](src/commonMain/kotlin/Inventory.kt) builds a list from the
current gear and relics when play pauses. [ItemIcons.kt](src/commonMain/kotlin/ItemIcons.kt)
shares the 24×24 gear icons between gameplay and inventory. Run
`python3 tools/gear.py` with Pillow to regenerate [the sheet](assets/gear.png).
Frames follow the gear bits in [Atlas.kt](src/commonMain/kotlin/Atlas.kt).
[InventoryTest.kt](src/commonTest/kotlin/InventoryTest.kt) checks pickup
visibility, navigation, beam selection and text bounds for both control schemes.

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

<img src="docs/caves-1AF142.png" width="100%" alt="Ten passages from Astra 64’s collision data, including a long ridge, a saddle and a banked turn."/>

[RoomShapes.kt](src/commonMain/kotlin/RoomShapes.kt) lays out the ledges
and rock formations inside each screen. The generator reserves space for
enemies and pickups before building terrain so that unlocking a frontier
after clearing a room preserves the layout. To add room shapes, extend the
variant selection and `terrain` together.
Budget nine collision blocks per cell. Keep ordinary rises below the
111-pixel single-jump peak. Switchbacks require steering between ledges.
[Courses.kt](src/commonMain/kotlin/Courses.kt) defines the spire climbs,
rising acid, lava and fragile ledges. [CourseTest.kt](src/commonTest/kotlin/CourseTest.kt)
checks crossings in both directions, wall jumps, stored bursts, double jumps,
landing rewards and both renderers. The optional Signal Shaft uses wall kicks. Every south exit needs a
landing and each breakable wall needs space to build speed. Add input tests
to [AstraTest.kt](src/commonTest/kotlin/AstraTest.kt) or
[SignalTest.kt](src/commonTest/kotlin/SignalTest.kt). The JVM
[atlas tests](src/jvmTest/kotlin/AtlasTest.kt) check reciprocal links,
the starting district and both routes from each fork, all five possible
first fights, court instruments, the single Hell Gate and pickup landings
across 10,001 sampled seeds.
[OpeningTest.kt](src/commonTest/kotlin/OpeningTest.kt) plays both first
pickup choices on seeds `000002` and `000003` with controller inputs.
For each seed, they also run through the three diamond-marked walls
and check that the new passages stay open. On seed `1AF142`
there are 160 distinct interior layouts in the non-boss screens, comparing
platform and obstacle bounds without the floor, ceiling, walls or scenery.

[Astra.kt](src/commonMain/kotlin/Astra.kt) and Garden's
[MainGame.kt](src/commonMain/kotlin/MainGame.kt) sample Kengine's
`InputEdges` at the start of each tick. Keep this ahead of early returns
so holding Start through a pause or R through a landing never creates a
second press. A door accepts a fresh Up or a stick crossing above 650 on
the 0–1000 upward scale. The stick can cross that threshold while the
N64 host already reports digital Up. The seed editor uses `InputRepeat`
to step immediately, wait 24 ticks, then repeat every four ticks.

[Combat.kt](src/commonMain/kotlin/Combat.kt) uses the stick's squared
length for the aim and burst thresholds, then its integer length for the
direction. Keep the facing, grounded and strafe rules here when changing
how Astra aims.

[Runner.kt](src/commonMain/kotlin/Runner.kt) uses fixed-point motion at 60
simulation ticks per second. Rendering can run slower. [Patterns.kt](src/commonMain/kotlin/Patterns.kt)
reuses 40 hostile projectiles. [Hydra.kt](src/commonMain/kotlin/Hydra.kt)
shares each crown’s coordinates between rendering, collisions and the replay.
With the N64 runtime's `gc=noop`, reuse buffers for both the frame loop and
world generation. For stepped drawing loops, use a closed range such as
`0..31 step 4`. In the optimized N64 build, `0 until 32 step 4` constructs
range objects on every draw. [CavernTest.kt](src/commonTest/kotlin/CavernTest.kt)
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
Run `python3 tools/dawn.py` with Pillow to rebuild the sunrise hair frames.
[RunSaveTest.kt](src/commonTest/kotlin/RunSaveTest.kt) covers all four endings,
cold starts, overwrite protection, failed saves and HARD suspensions.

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

[Soundtrack.kt](src/commonMain/kotlin/Soundtrack.kt) chooses one of seven
streams and uses Kengine's `MusicLoop` to fade between selections.
[SoundtrackTest.kt](src/commonTest/kotlin/SoundtrackTest.kt) covers all
districts, the tower, controls, temporary labels and the life meter.

For the sequenced score, [Score.kt](src/commonMain/kotlin/Score.kt) defines a 24-bar surface theme,
two eight-bar interior themes and a four-bar guardian theme per district.
Kengine's `StepSequencer` advances at 60 ticks per second. All themes
share a 16-step pattern with seven ticks per sixteenth note, or 128.57 BPM.
The kick lands every 28 ticks, with bass halfway between kicks. A change
of room starts the new melody at the next kick. The clap stays on beats
two and four. Give each bar one harmony digit and keep the melody rows
at six, seven, eight or ten notes per song. Two alternating eight-character
rows add percussion, plucks and local instruments between eighth notes.
Each district repeats its opening call every eight bars on a lute, water
drop, anvil, bass pulse, hollow log or glass bell. The same instrument
plays a variation inside the court. Electric keys, moving bass chords
and a kick, clap and hi-hat kit carry the surface and battle themes.
Guardians add a hi-hat and clap fill at half health.
The surface themes trade phrases with their local instrument and change
the drum pattern in the second half of each eight-bar call. The Empyrean
has three climbing themes, a separate duel and a quiet four-bar walk
home. The Hell Gate plays a rising chord and the Witness returns it in
reverse. [AmbienceTest.kt](src/commonTest/kotlin/AmbienceTest.kt)
checks that pausing keeps the beat and that walking along a district edge
leaves the score and the sky together. The change takes 24 ticks and 48
pixels of travel into the room, or 72 ticks if you stop near the edge.

On N64, Astra 64 uses Kengine’s CPU mixer. In the sequenced score,
channel zero sustains a chord
while seven channels share percussion, melody and effects. Kengine's
`MusicLoop` fades the outgoing chord by 35 volume units per tick and
holds it at zero for six ticks so a buffer refill can pick up the fade.
Astra 64 scales authored levels by 5/3. The mixer smooths voice changes
and limits combined peaks. Run `python3 tools/score.py` to regenerate
the 577,692-byte PCM bank. Keep the number of instruments in sync with
`n64.gradle.kts`.

Run `python3 tools/growls.py` to regenerate the six guardian voices in
`assets/score`. They add 301,648 bytes of mono PCM to the N64 bank.
Run `python3 tools/combat.py` to rebuild the eight short combat effects
(63,816 bytes). [CombatSounds.kt](src/commonMain/kotlin/CombatSounds.kt)
uses one `SoundCueSlot` for these effects. Impacts share a seven-tick
cooldown and calls share a 36-tick cooldown. Calls and warnings take
priority over impacts. A guardian's entrance growl mutes that tick's
selection. [CombatSoundsTest.kt](src/commonTest/kotlin/CombatSoundsTest.kt)
checks these rules.
Run `python3 tools/resonance.py` to rebuild the low pickup, doorway and
signal chords independently of the title music and Garden. Run
`python3 tools/forge.py` to regenerate the Garden pilgrim GLB, sound cues and
eight-bar title loop. Run `python3 tools/drift.py` to regenerate only the
14.93-second loop. Keep its beat length in sync with `Score.kt`, which
plays the kick live. Pulse sweeps from 180 to 66 Hz with a quiet attack.
[BakeWorld.kt](src/jvmMain/kotlin/BakeWorld.kt) builds the mesh
header. Run `python3 tools/petals.py` with Pillow to regenerate
`assets/petals.png` for both hosts. The first 16 frames animate two poses
for each hostile shot. Four beam cores follow. Astra 64 uses 59 of the
64 resident mesh slots. [Cavern.kt](src/commonMain/kotlin/Cavern.kt) uses the district sky
as the world mesh and offsets instances relative to it. Young hydras share
the crown model with Iris. A single scale mesh makes up her necks and body.
