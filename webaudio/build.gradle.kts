import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

/*
 * The browser's sound program: the game's sound engine alone, small, for the web workers that make
 * and mix the sound. Always built in its small production form; :web puts it beside the page.
 */
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("spellcast-audio")
        browser { commonWebpackConfig { outputFileName = "spellcast-audio.js" } }
        binaries.executable()
    }
    sourceSets {
        wasmJsMain.dependencies { implementation(project(":shared")) }
    }
}
