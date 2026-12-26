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
val runNumber: Int = (System.getenv("SPELLCAST_BUILD") ?: System.getenv("GITHUB_RUN_NUMBER"))?.toIntOrNull() ?: 1

/**
 * The browser has no Android resources: this writes the R and BuildConfig objects the shared code
 * uses, and both languages' texts from the same strings.xml files.
 */
abstract class WebResources : DefaultTask() {
    @get:InputFile abstract val english: RegularFileProperty
    @get:InputFile abstract val hebrew: RegularFileProperty
    @get:Input abstract val build: Property<Int>
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    private fun read(f: File): Map<String, String> {
        val nodes = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getElementsByTagName("string")
        val out = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) nodes.item(i).let { out[it.attributes.getNamedItem("name").nodeValue] = unescape(it.textContent) }
        return out
    }

    private fun unescape(raw: String): String {
        val s = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) raw.substring(1, raw.length - 1) else raw
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i++]
            if (c != '\\' || i >= s.length) { sb.append(c); continue }
            when (val n = s[i++]) {
                'n' -> sb.append('\n')
                't' -> sb.append('\t')
                'u' -> { sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4 }
                else -> sb.append(n)
            }
        }
        return sb.toString()
    }

    private fun literal(s: String) = buildString {
        append('"')
        for (c in s) when (c) {
            '"', '\\', '$' -> append('\\').append(c)
            '\n' -> append("\\n")
            else -> if (c < ' ') append("\\u").append(c.code.toString(16).padStart(4, '0')) else append(c)
        }
        append('"')
    }

    @TaskAction fun write() {
        val en = read(english.get().asFile)
        val he = read(hebrew.get().asFile)
        val dir = outputDir.get().asFile.also { it.deleteRecursively(); it.mkdirs() }
        val sep = "\u0001"
        File(dir, "R.kt").writeText(buildString {
            append("package com.spellcast.duel\n\nobject R {\n    object string {\n")
            en.keys.forEachIndexed { i, k -> append("        const val ").append(k).append(" = ").append(i).append('\n') }
            append("    }\n}\n")
        })
        File(dir, "Texts.kt").writeText(
            "package com.spellcast.duel\n\ninternal const val TEXTS_EN = " + literal(en.values.joinToString(sep)) +
                "\ninternal const val TEXTS_HE = " + literal(en.keys.joinToString(sep) { he[it] ?: en.getValue(it) }) + "\n"
        )
        File(dir, "BuildConfig.kt").writeText(
            "package com.spellcast.duel\n\nobject BuildConfig {\n    const val VERSION_CODE = ${build.get()}\n    const val VERSION_NAME = \"1.0.${build.get()}\"\n}\n"
        )
    }
}

val webResources = tasks.register<WebResources>("webResources") {
    english.set(file("src/androidMain/res/values/strings.xml"))
    hebrew.set(file("src/androidMain/res/values-iw/strings.xml"))
    build.set(runNumber)
    outputDir.set(layout.buildDirectory.dir("generated/web"))
}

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
                // Online battles: straight from phone to phone.
                implementation(libs.webrtc.android)
                implementation(libs.androidx.datastore.preferences)
                implementation(libs.androidx.appcompat)
                // Gift codes: signatures and QR codes.
                implementation(libs.tink.android)
                implementation(libs.zxing.core)
            }
        }
        val wasmJsMain by getting {
            kotlin.srcDir("src/sharedMain/kotlin")
            kotlin.srcDir(webResources.map { it.outputDir })
            dependencies {
                api(project(":webshim"))
                implementation(libs.jb.lifecycle.runtime.compose)
                implementation(libs.jb.material.icons.core)
                // Gift codes: signatures, and making and reading QR codes.
                implementation(npm("@noble/curves", "2.5.2"))
                implementation(npm("qrcode-generator", "2.0.4"))
                implementation(npm("jsqr", "1.4.0"))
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
                // -Dtest.events prints every finished test, to follow a long run.
                if (System.getProperty("test.events") != null) it.testLogging { events("passed", "failed", "skipped") }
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
                System.getProperty("meet.port")?.let { v -> it.systemProperty("meet.port", v) }
                System.getProperty("meet.dir")?.let { v -> it.systemProperty("meet.dir", v) }
                // The trailer's rendering tool (trailer/make.sh).
                for (k in listOf("mode", "format", "only", "every", "out", "run")) System.getProperty("trailer.$k")?.let { v -> it.systemProperty("trailer.$k", v) }
                for (k in listOf("tag", "only", "kind", "frames")) System.getProperty("bg.$k")?.let { v -> it.systemProperty("bg.$k", v) }
            }
        }
    }
}

dependencies {
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// No names of screens and source files in the published game.
composeCompiler { includeTraceMarkers.set(false) }
