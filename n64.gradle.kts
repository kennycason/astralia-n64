plugins { id("kengine.n64-game") }

val replay = providers.gradleProperty("astra.replay").orNull == "true"
val stats = providers.gradleProperty("astra.stats").orNull == "true"
val garden = providers.gradleProperty("astra.garden").orNull == "true"
val crossings = providers.gradleProperty("astra.crossings").orNull == "true"
require(!crossings || (!garden && !replay)) { "Build the crossing trace separately from Garden or the full replay" }
kengineN64 {
    artifactBaseName.set(when {
        garden -> if (replay) "astra-64-garden-replay" else "astra-64-garden"
        crossings -> "astra-64-crossings"
        replay -> "astra-64-replay"
        else -> "astra-64"
    })
    if (!garden) version.set("3.0.0")
    displayName.set(if (garden) "Astra 64 Garden" else "Astra 64")
    mainClass.set(when {
        garden && replay -> "game.astra.Replay"
        garden && stats -> "game.astra.StatsGame"
        garden -> "game.astra.MainGame"
        crossings -> "game.astra.CrossingReplay"
        replay -> "game.astra.AstraReplay"
        stats -> "game.astra.AstraStats"
        else -> "game.astra.Cartridge"
    })
    realTimeClock.set(!garden && !replay && !crossings)
    sram.set(!garden && !replay && !crossings && !stats)
    updateHz.set(60)
    cpuAudioMixer.set(!garden)
    showPerformanceOverlay.set(replay || stats || crossings)
    val art = if (garden) "garden" else "astra-64"
    worldMeshHeader.set(layout.buildDirectory.file("generated/n64/$art/kengine_n64_world_mesh.h"))
    val accents = if (garden) listOf("cell", "open") else listOf("dew", "bloom", "signal", "passage")
    for (name in listOf("spring", "pulse", "bank", "launch", "hurt") + accents) {
        sound(name) { source.set(project.file("assets/$name.wav")) }
    }
    if (!garden) {
        music("drift") { source.set(project.file("assets/drift.wav")) }
        for (i in 0..6) music("pad$i") { source.set(project.file("assets/score/pad$i.wav")) }
        for (i in 0..6) sound("bass$i") { source.set(project.file("assets/score/bass$i.wav")) }
        for (i in 0..11) sound("key$i") { source.set(project.file("assets/score/key$i.wav")) }
        for (i in 0..2) sound("drum$i") { source.set(project.file("assets/score/drum$i.wav")) }
        for (i in 0..5) for (voice in listOf("low","accent","high")) {
            sound("$voice$i") { source.set(project.file("assets/score/$voice$i.wav")) }
        }
        for (i in 0..5) sound("growl$i") { source.set(project.file("assets/score/growl$i.wav")) }
        for (name in listOf("tink", "thud", "ward", "vent", "shriek", "snarl", "roar", "crumble")) {
            sound(name) { source.set(project.file("assets/score/$name.wav")) }
        }
        spriteSheet("dawn") {
            source.set(project.file("assets/dawn.png"))
            tileWidth.set(36)
            tileHeight.set(32)
            columns.set(4)
        }
        spriteSheet("gear") {
            source.set(project.file("assets/gear.png"))
            tileWidth.set(24)
            tileHeight.set(24)
            columns.set(6)
        }
        spriteSheet("instruments") {
            source.set(project.file("assets/instruments.png"))
            tileWidth.set(56)
            tileHeight.set(56)
            columns.set(3)
        }
        spriteSheet("skulls") {
            source.set(project.file("assets/skulls.png"))
            tileWidth.set(9)
            tileHeight.set(7)
            columns.set(2)
        }
        spriteSheet("petals") {
            source.set(project.file("assets/petals.png"))
            tileWidth.set(12)
            tileHeight.set(12)
            columns.set(5)
        }
    }
}
