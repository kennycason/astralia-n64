// Register this game only in the engine invocation that received this script.
gradle.settingsEvaluated {
    if (rootProject.name == "kengine") {
        val gameDir = File(requireNotNull(providers.gradleProperty("kengineGameDir").orNull) {
            "Pass -PkengineGameDir=/absolute/path/to/astra-64"
        })
        require(gameDir.isAbsolute && gameDir.resolve("n64.gradle.kts").isFile) {
            "Expected an absolute path to the folder containing n64.gradle.kts"
        }
        val path = ":games:external-astra-64"
        check(findProject(path) == null) { "$path is already registered" }
        include(path)
        project(path).projectDir = gameDir
        project(path).buildFileName = "n64.gradle.kts"
    }
}

// The external game's final Kotlin/Native link runs in the engine project.
// Scope optimization to the Astra 64 cartridges, including the replays
// so its frame timings reflect the playable build.
gradle.beforeProject {
    if (path == ":kengine-n64") {
        val optimize = providers.gradleProperty("astra.optimize").orNull != "false"
        tasks.withType<Exec>().configureEach {
            if (name == "compileAstra64KotlinStatic" || name == "compileAstra64ReplayKotlinStatic" ||
                name == "compileAstra64MusicKotlinStatic" || name == "compileAstra64CrossingsKotlinStatic") {
                inputs.property("astra.optimized", optimize)
                if (optimize) argumentProviders.add(CommandLineArgumentProvider { listOf("-opt") })
            }
        }
    }
}
