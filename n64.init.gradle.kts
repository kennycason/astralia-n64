// Register this game only in the engine invocation that received this script.
gradle.settingsEvaluated {
    if (rootProject.name == "kengine") {
        val gameDir = File(requireNotNull(providers.gradleProperty("kengineGameDir").orNull) {
            "Pass -PkengineGameDir=/absolute/path/to/astralia"
        })
        require(gameDir.isAbsolute && gameDir.resolve("n64.gradle.kts").isFile) {
            "Expected an absolute path to the folder containing n64.gradle.kts"
        }
        val path = ":games:external-astralia"
        check(findProject(path) == null) { "$path is already registered" }
        include(path)
        project(path).projectDir = gameDir
        project(path).buildFileName = "n64.gradle.kts"
    }
}

// The external game's final Kotlin/Native link runs in the engine project.
// Scope optimization to the Astralia cartridges, including the replays
// so its frame timings reflect the playable build.
gradle.beforeProject {
    if (path == ":kengine-n64") {
        val optimize = providers.gradleProperty("astralia.optimize").orNull != "false"
        tasks.withType<Exec>().configureEach {
            if (name == "compileAstraliaKotlinStatic" || name == "compileAstraliaReplayKotlinStatic" ||
                name == "compileAstraliaCrossingsKotlinStatic") {
                inputs.property("astralia.optimized", optimize)
                if (optimize) argumentProviders.add(CommandLineArgumentProvider { listOf("-opt") })
            }
        }
    }
}
