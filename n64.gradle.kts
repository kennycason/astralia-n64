plugins { id("kengine.n64-game") }

val replay = providers.gradleProperty("astralia.replay").orNull == "true"
val stats = providers.gradleProperty("astralia.stats").orNull == "true"
val garden = providers.gradleProperty("astralia.garden").orNull == "true"
val crossings = providers.gradleProperty("astralia.crossings").orNull == "true"
require(!crossings || (!garden && !replay)) { "Build the crossing trace separately from Garden or the full replay" }
kengineN64 {
    artifactBaseName.set(when {
        garden -> if (replay) "astralia-garden-replay" else "astralia-garden"
        crossings -> "astralia-crossings"
        replay -> "astralia-replay"
        else -> "astralia"
    })
    if (!garden) version.set("3.0.0")
    displayName.set(if (garden) "Astralia Garden" else "Astralia")
    mainClass.set(when {
        garden && replay -> "game.astralia.Replay"
        garden && stats -> "game.astralia.StatsGame"
        garden -> "game.astralia.MainGame"
        crossings -> "game.astralia.CrossingReplay"
        replay -> "game.astralia.AstraliaReplay"
        stats -> "game.astralia.AstraliaStats"
        else -> "game.astralia.Cartridge"
    })
    realTimeClock.set(!garden && !replay && !crossings)
    updateHz.set(60)
    cpuAudioMixer.set(!garden)
    showPerformanceOverlay.set(replay || stats || crossings)
    val art = if (garden) "garden" else "astralia"
    worldMeshHeader.set(layout.buildDirectory.file("generated/n64/$art/kengine_n64_world_mesh.h"))
    val accents = if (garden) listOf("cell", "open") else listOf("dew", "bloom", "signal", "passage")
    for (name in listOf("spring", "pulse", "bank", "launch", "hurt") + accents) {
        sound(name) { source.set(project.file("assets/$name.wav")) }
    }
    if (!garden) {
        music("drift") { source.set(project.file("assets/drift.wav")) }
        for (i in 0..6) music("pad$i") { source.set(project.file("assets/score/pad$i.wav")) }
        for (i in 0..11) sound("key$i") { source.set(project.file("assets/score/key$i.wav")) }
        for (i in 0..2) sound("drum$i") { source.set(project.file("assets/score/drum$i.wav")) }
        for (i in 0..5) for (voice in listOf("low","accent","high")) {
            sound("$voice$i") { source.set(project.file("assets/score/$voice$i.wav")) }
        }
        for (i in 0..5) sound("growl$i") { source.set(project.file("assets/score/growl$i.wav")) }
        for (name in listOf("tink", "thud", "ward", "vent", "shriek", "snarl", "roar", "crumble")) {
            sound(name) { source.set(project.file("assets/score/$name.wav")) }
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
            source.set(layout.buildDirectory.file("generated/n64/astralia/petals.png"))
            tileWidth.set(8)
            tileHeight.set(8)
            columns.set(10)
        }
    }
}
