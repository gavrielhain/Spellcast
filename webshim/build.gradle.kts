import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

/*
 * The browser's version of the few Android and Java classes the shared game code uses
 * (android.graphics on Skia, org.json, java.time, DataStore on localStorage...). Same names, same
 * behavior, only the members the game needs. Android itself never sees this module.
 */
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        compilerOptions {
            // Lets System, Math and String.format sit in the packages that are always imported, as on the JVM.
            freeCompilerArgs.addAll("-Xallow-kotlin-package", "-Xsuppress-warning=NOTHING_TO_INLINE")
        }
    }
    sourceSets {
        wasmJsMain.dependencies {
            api(compose.runtime)
            api(compose.foundation)
            api(compose.ui)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.browser)
        }
        wasmJsTest.dependencies { implementation(kotlin("test")) }
    }
}
