plugins { kotlin("multiplatform") version "2.5.0" }
repositories { mavenCentral() }
kotlin {
    jvm()
    macosArm64 {
        binaries.executable {
            entryPoint = "main"
            linkerOpts("-L/opt/homebrew/lib", "-lSDL3", "-lSDL3_image", "-lSDL3_ttf", "-Wl,-rpath,/opt/homebrew/lib")
        }
    }
    sourceSets {
        commonMain.dependencies { implementation("local.kengine:kengine-core:dev") }
        commonTest.dependencies { implementation(kotlin("test")) }
        macosArm64Main.dependencies { implementation("local.kengine:kengine:dev") }
    }
}

val jvmMain = kotlin.targets.getByName("jvm").compilations.getByName("main")
val mode = if (providers.gradleProperty("astralia.garden").orNull == "true") "garden" else "astralia"
val roomHeader = layout.buildDirectory.file("generated/n64/$mode/kengine_n64_world_mesh.h")
tasks.register<JavaExec>("bakeWorld") {
    group = "n64"
    classpath(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass.set("game.astralia.BakeWorldKt")
    val model = layout.projectDirectory.file("assets/astralia.glb")
    if (mode == "garden") inputs.file(model)
    outputs.file(roomHeader)
    if (mode == "astralia") outputs.file(layout.buildDirectory.file("generated/n64/astralia/petals.png"))
    systemProperty("java.awt.headless", "true")
    args(roomHeader.get().asFile.absolutePath, model.asFile.absolutePath, mode)
}

val atlasSeed = providers.gradleProperty("astralia.seed").orElse("1AF142").map {
    require(it.length in 1..6 && it.all { ch -> ch.digitToIntOrNull(16) != null }) { "Expected up to six hexadecimal digits" }
    it.uppercase().padStart(6,'0')
}
val atlasMap = layout.projectDirectory.file("docs/astralia-${atlasSeed.get()}.png")
tasks.register<JavaExec>("dreamAtlas") {
    group = "game"
    classpath(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass.set("game.astralia.AtlasMapKt")
    systemProperty("java.awt.headless", "true")
    inputs.property("seed", atlasSeed)
    outputs.file(atlasMap)
    val rooms = layout.projectDirectory.file("docs/caves-${atlasSeed.get()}.png")
    outputs.file(rooms)
    args(atlasMap.asFile.absolutePath, atlasSeed.get(), rooms.asFile.absolutePath)
}

val gardenMap = layout.projectDirectory.file("docs/garden.png")
tasks.register<JavaExec>("worldMap") {
    group = "game"
    classpath(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass.set("game.astralia.WorldMapKt")
    systemProperty("java.awt.headless", "true")
    outputs.file(gardenMap)
    args(gardenMap.asFile.absolutePath)
}
