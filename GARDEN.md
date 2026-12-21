# Astralia — Garden

[Return to Astralia](README.md)

A side-scrolling N64 metroidvania prototype. A barefoot pilgrim follows a trail of light
through a garden suspended between dusk and sleep. Two shrines offer different ways
to wake up.

<img src="docs/garden.png" width="100%" alt="Four columns and two rows of continuous terrain. Start in First Breath. The Veil separates the lower path from Glass Garden. Moon Well and the Crown are above."/>

## Play

| Action | N64 | Mac preview |
|---|---|---|
| Move | D-pad or stick | Arrows or WASD |
| Jump, hold for height | A | Space or J |
| Run | Z | Shift |
| Fire | B | K or B |
| Angle down / up | L / R | Q / E |
| Next collected weapon | C-left | C |
| Unequip to Pulse | C-down | I or Y |
| Crouch | Down while stationary | Down or S |
| Use a shrine | Press Up with the matching weapon selected | Up or W |
| Restart and clear progress | Start | Return |

While firing, point the stick for free aim. The horizontal component also steers the
pilgrim. L or R locks the shot to a diagonal. With digital controls, Up shoots
vertically, Down fires down in the air and a crouch lowers horizontal shots.
C-up and C-right are free.

Jump while moving to spin. Firing, a shoulder button or a vertical look breaks the
spin. To kick off a wall, reach it during a spin, release jump, then press away and
jump again. Moths take one shot. Contact costs one of three health diamonds.
Losing the last one returns you to the start with your relics, explored cells and
opened shortcut intact. Progress lasts until restart or power-off.

### Find the two paths

1. Jump onto the first platform and take the golden **Plume**. Release A and
   press it again in midair for a second jump. Aim for the raised platform in Still Water.
2. For **Root**, go east over the central tower. Collect **Prism** on the low
   platform in Glass Garden. Return along the floor and shoot left at the cyan
   side of the Veil with Prism. Walk through the shortcut to the starting shrine.
3. For **Crown**, turn back from Still Water and climb west through Ascent to
   Moon Well. Collect **Orbit** for a three-way shot. Go east across the high
   platforms to the pink shrine. Press Up at either shrine with its relic equipped.

## Edit the world

Edit [GardenLayout.kt](src/commonMain/kotlin/GardenLayout.kt) and run
`./gradlew worldMap` to regenerate [the map](docs/garden.png). Each area is
20 × 15 tiles, with 16 pixels per tile. Both grid and local coordinates start at
the bottom left. X grows east and Y grows up. A new column might start with

```kotlin
Area(4, 0, "ECHO BANK", Art.REEDS,
    arrayOf(Block(6, 4, Art.LEDGE)),
    arrayOf(Landmark(Mark.MOTH, 9, 8))),
```

Here the platform begins at world pixel (1376, 64). A ledge is eight tiles wide
and one high. Keep each block within its cell. Abutting pieces can form a continuous
surface. The body, camera and shots always use global coordinates. The layout
sets the grid bounds, and an absent cell inside those bounds is empty space.
The entire bottom edge is walkable. The current puzzle has one seal and two shrines.

[World.kt](src/commonMain/kotlin/World.kt) indexes the cells and validates their
bounds. Collision checks visit the cells touched by a movement or projectile.
[View.kt](src/commonMain/kotlin/View.kt) draws the camera neighborhood, including
a margin for parallax. The minimap follows the player in a window of up to 7 × 3 cells.
Relics and enemies have state independent of the camera. The grid and shared art
stay in RAM. Adding another placement of an existing mesh consumes no new GL mesh slot.
For larger regions, budget unique art separately and extend the distant sky in
[BakeWorld.kt](src/jvmMain/kotlin/BakeWorld.kt) when the world outgrows it.

## Build and verify

Use JDK 17, Kotlin 2.5.0 and a matching Kengine checkout at `../kengine` or a
path in `kengine.local`. For [N64 setup](../kengine/docs/NINTENDO_64.md) use
the unified console compiler fork, Docker and Kengine's fixed update host.
On Apple Silicon the optional silent 2D preview needs Xcode and Homebrew
SDL3, SDL3_image and SDL3_ttf.

```sh
./gradlew jvmTest macosArm64Test worldMap
./gradlew linkDebugExecutableMacosArm64
build/bin/macosArm64/debugExecutable/astralia.kexe --garden
./build-n64.sh -Pastralia.garden=true
./build-n64.sh -Pastralia.garden=true -Pastralia.replay=true
```

The playable ROM is `build/n64/astralia-garden.z64`. The optional
`-Pastralia.stats=true` flag enables counters on the playable build.
`build/n64/astralia-garden-replay.z64` alternates between a D-pad Root route and a
stick Crown route. Each lasts 1080 simulation ticks. It keeps **FAIL** visible
if a checkpoint, reset or render budget check fails.

[Runner.kt](src/commonMain/kotlin/Runner.kt) uses 1/256-pixel fixed point at
60 Hz. Reuse buffers and avoid allocating objects every tick on the N64
`gc=noop` runtime. `python3 tools/forge.py` regenerates the original pilgrim rig
and audio. Garden and Astralia bake separate mesh banks.
