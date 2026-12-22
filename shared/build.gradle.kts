import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/*
 * The whole game, for Android and for the browser (Kotlin Multiplatform + Compose Multiplatform).
 *
 *  src/commonMain   plain Kotlin that needs nothing from a platform
 *  src/sharedMain   the game itself: compiled for both targets against the same few class names.
 *                   On Android those are the system's own (android.graphics.Canvas, org.json...);
 *                   in the browser they come from the :webshim module
 *  src/androidMain  Android only: camera and hand tracking, Nearby, the updater, AudioTrack...
 *  src/wasmJsMain   browser only: Web Audio, localStorage, the page around the game
 */
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

// Build number from GitHub Actions (fallback 1 for local builds).
val runNumber: Int = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain {
            kotlin.srcDir("src/sharedMain/kotlin")
            dependencies {
                api(libs.androidx.core.ktx)
                implementation(libs.androidx.lifecycle.runtime.ktx)
                implementation(libs.androidx.lifecycle.runtime.compose)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.activity.compose)
                implementation(project.dependencies.platform(libs.androidx.compose.bom))
                implementation(libs.androidx.compose.ui)
                implementation(libs.androidx.compose.ui.graphics)
                implementation(libs.androidx.compose.foundation)
                implementation(libs.androidx.compose.material3)
                implementation(libs.androidx.camera.core)
                implementation(libs.androidx.camera.camera2)
                implementation(libs.androidx.camera.lifecycle)
                implementation(libs.androidx.camera.view)
                implementation(libs.mediapipe.tasks.vision)
                implementation(libs.play.services.nearby)
                implementation(libs.androidx.datastore.preferences)
                implementation(libs.androidx.appcompat)
            }
        }
        getByName("androidUnitTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.ui.test.junit4)
        }
    }
}

android {
    namespace = "com.spellcast.duel"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        buildConfigField("int", "VERSION_CODE", "$runNumber")
        buildConfigField("String", "VERSION_NAME", "\"1.0.$runNumber\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                System.getProperty("test.forks")?.let { v -> it.maxParallelForks = v.toInt() }
                // Lets a balance run focus on some bosses: -DbossBalance.only=VAMPIRE,BAT_KING
                System.getProperty("bossBalance.only")?.let { v -> it.systemProperty("bossBalance.only", v) }
                System.getProperty("bossBalance.trace")?.let { v -> it.systemProperty("bossBalance.trace", v) }
                System.getProperty("bossBalance.noSig")?.let { v -> it.systemProperty("bossBalance.noSig", v) }
                System.getProperty("bossBalance.adapt")?.let { v -> it.systemProperty("bossBalance.adapt", v) }
                System.getProperty("snap.bosses")?.let { v -> it.systemProperty("snap.bosses", v) }
                System.getProperty("attack.only")?.let { v -> it.systemProperty("attack.only", v) }
                System.getProperty("rush.only")?.let { v -> it.systemProperty("rush.only", v) }
                System.getProperty("hero.only")?.let { v -> it.systemProperty("hero.only", v) }
                System.getProperty("late.only")?.let { v -> it.systemProperty("late.only", v) }
                System.getProperty("cost.probe")?.let { v -> it.systemProperty("cost.probe", v) }
                System.getProperty("spell.group")?.let { v -> it.systemProperty("spell.group", v) }
                System.getProperty("spell.sheets")?.let { v -> it.systemProperty("spell.sheets", v) }
                System.getProperty("gfx.tag")?.let { v -> it.systemProperty("gfx.tag", v) }
                System.getProperty("sound.dump")?.let { v -> it.systemProperty("sound.dump", v) }
            }
        }
    }
}

dependencies {
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
