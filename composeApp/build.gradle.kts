import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Copy

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

version = "2.2.0"

val cargoHome = System.getenv("CARGO_HOME")?.let(::File)
    ?: File(System.getProperty("user.home"), ".cargo")
val cargoExecutable = cargoHome.resolve("bin/cargo.exe").takeIf { it.isFile }?.absolutePath ?: "cargo"
val cargoAvailable = File(cargoExecutable).isFile ||
    System.getenv("PATH").orEmpty().split(File.pathSeparator)
        .any { File(it, "cargo.exe").isFile || File(it, "cargo").isFile }
val rustToolchain = providers.gradleProperty("rustToolchain")
    .orElse(providers.environmentVariable("KMPWINGET_RUST_TOOLCHAIN"))
    .orNull
val helperProjectDir = rootProject.layout.projectDirectory.dir("tools/kmpwinget-helper")
val helperSource = helperProjectDir.file("target/release/kmpwinget-helper.exe")
val appResourcesDir = layout.buildDirectory.dir("appResources")
val generatedChangelogDir = layout.buildDirectory.dir("generated/changelog")

val generateChangelog = tasks.register<Exec>("generateChangelog") {
    group = "build"
    description = "Generates the shared app changelog from git history."
    commandLine(
        "python",
        rootProject.file("scripts/changelog.py"),
        "--version", project.version.toString(),
        "--output", generatedChangelogDir.get().file("changelog.json").asFile.absolutePath
    )
    inputs.file(rootProject.file("scripts/changelog.py"))
    inputs.files(rootProject.file("gradle/libs.versions.toml"))
    inputs.property("appVersion", project.version.toString())
    outputs.file(generatedChangelogDir.map { it.file("changelog.json") })
}

val buildRustHelper = tasks.register<Exec>("buildRustHelper") {
    group = "build"
    description = "Builds the Rust Windows helper used for WUA and cleanup work."
    workingDir = helperProjectDir.asFile
    val command = mutableListOf(cargoExecutable)
    if (!rustToolchain.isNullOrBlank()) {
        command += "+$rustToolchain"
    }
    command += listOf("build", "--release")
    commandLine(command)
    inputs.dir(helperProjectDir.dir("src"))
    inputs.file(helperProjectDir.file("Cargo.toml"))
    inputs.file(helperProjectDir.file("Cargo.lock"))
    outputs.file(helperSource)
    onlyIf { cargoAvailable }
}

val copyRustHelper = tasks.register<Copy>("copyRustHelper") {
    group = "build"
    description = "Copies the Rust helper into the packaged application resources."
    dependsOn(buildRustHelper)
    from(helperSource)
    into(appResourcesDir.map { it.dir("windows").dir("bin") })
    onlyIf { helperSource.asFile.isFile }
}

tasks.named("assemble") {
    dependsOn(copyRustHelper)
}

tasks.matching {
    it.name == "run" ||
        it.name == "prepareAppResources" ||
        it.name == "desktopProcessResources" ||
        it.name.startsWith("createDistributable") ||
        it.name.startsWith("package")
}.configureEach {
    dependsOn(copyRustHelper, generateChangelog)
}

kotlin {
    jvm("desktop")
    
    sourceSets {
        val desktopMain by getting
        
        desktopMain.resources.srcDir(generatedChangelogDir)
        
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.viewmodel)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.jna)
            implementation(libs.jna.platform)
        }
    }
}


compose.desktop {
    application {
        mainClass = "com.velocity.kmpwinget.MainKt"
        jvmArgs(
            "-Xms64m",
            "-Xmx768m",
            "-XX:+UseG1GC",
            "-Dfile.encoding=UTF-8"
        )

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi)
            packageName = "kmpwinget"
            vendor = "Trishiraj"
            packageVersion = project.version.toString()
            description = "A Package manager app made with kotlin multiplatform for windows that leverages Winget"
            copyright = "© 2024 - 25 Trishiraj. All rights reserved."
            appResourcesRootDir.set(appResourcesDir)
            includeAllModules = false
            modules(
                "java.base",
                "java.desktop",
                "java.logging",
                "java.management",
                "java.naming",
                "java.net.http",
                "java.prefs",
                "jdk.charsets",
                "jdk.unsupported"
            )
            windows {
                iconFile.set(project.file("kmp-winget.ico"))
                upgradeUuid = "996e0739-7f6b-4022-b35a-8aef171389a0"
                dirChooser = true
                menuGroup = "KMP Winget"
                shortcut = true
                menu = true
            }

            buildTypes.release.proguard {
                isEnabled = true
                optimize = true
                obfuscate = true
                configurationFiles.from("src/desktopMain/proguard-rules.pro")
            }
        }
    }
}
