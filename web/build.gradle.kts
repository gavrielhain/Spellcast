import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.js.webpack.KotlinWebpackConfig

/*
 * The website: a thin shell around :shared. `gradle :web:wasmJsBrowserDistribution` makes the
 * files that are published, in web/build/dist/wasmJs/productionExecutable.
 */
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

val buildNumber = (System.getenv("SPELLCAST_BUILD") ?: System.getenv("GITHUB_RUN_NUMBER"))?.toIntOrNull() ?: 1

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("spellcast")
        browser {
            commonWebpackConfig { outputFileName = "spellcast.js" }
        }
        binaries.executable()
    }
    sourceSets {
        wasmJsMain.dependencies { implementation(project(":shared")) }
    }
}

// The page asks version.json for the newest build; the service worker names its store after it.
tasks.named<ProcessResources>("wasmJsProcessResources") {
    // The sound program for the web workers.
    from(project(":webaudio").layout.buildDirectory.dir("dist/wasmJs/productionExecutable")) {
        into("audio")
        exclude("*.map", "*.LICENSE.txt")
    }
    dependsOn(":webaudio:wasmJsBrowserDistribution")
    inputs.property("build", buildNumber)
    filesMatching(listOf("version.json", "sw.js")) { filter { it.replace("@BUILD@", "$buildNumber") } }
}

// The list of files the service worker keeps for playing without the internet.
for ((task, folder) in listOf("wasmJsBrowserDistribution" to "productionExecutable", "wasmJsBrowserDevelopmentExecutableDistribution" to "developmentExecutable")) {
    val site = layout.buildDirectory.dir("dist/wasmJs/$folder")
    tasks.matching { it.name == task }.configureEach {
        doLast {
            val dir = site.get().asFile
            val files = dir.walkTopDown().filter { it.isFile && it.extension != "map" && it.extension != "txt" && it.name !in listOf("sw.js", "version.json", "files.json") }
                .map { it.relativeTo(dir).invariantSeparatorsPath }.sorted().toList()
            File(dir, "files.json").writeText((listOf("./") + files).joinToString("\",\"", "[\"", "\"]\n"))
        }
    }
}
