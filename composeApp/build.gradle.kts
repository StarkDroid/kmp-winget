import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.File
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Copy

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

version = "2.4.1"

val cargoHome = System.getenv("CARGO_HOME")?.let(::File)
    ?: File(System.getProperty("user.home"), ".cargo")
val cargoExecutable = cargoHome.resolve("bin/cargo.exe").takeIf { it.isFile }?.absolutePath ?: "cargo"
val cargoAvailable = File(cargoExecutable).isFile ||
    System.getenv("PATH").orEmpty().split(File.pathSeparator)
        .any { File(it, "cargo.exe").isFile || File(it, "cargo").isFile }

fun findOnPath(name: String): File? {
    return System.getenv("PATH").orEmpty()
        .split(File.pathSeparator)
        .mapNotNull { directory -> File(directory, name).takeIf { it.isFile } }
        .firstOrNull()
}

fun detectMsvcLinker(): Boolean {
    if (findOnPath("link.exe") != null) return true

    val programFilesX86 = System.getenv("ProgramFiles(x86)") ?: "C:\\Program Files (x86)"
    val vswhere = File(programFilesX86, "Microsoft Visual Studio\\Installer\\vswhere.exe")
    if (vswhere.isFile) {
        try {
            val process = ProcessBuilder(
                vswhere.absolutePath,
                "-latest",
                "-products", "*",
                "-requires", "Microsoft.VisualStudio.Component.VC.Tools.x86.x64",
                "-property", "installationPath"
            ).redirectErrorStream(true).start()
            val output = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            if (output.isNotBlank()) return true
        } catch (_: Exception) {
        }
    }

    val vsRoots = listOfNotNull(
        System.getenv("ProgramFiles")?.let { File(it, "Microsoft Visual Studio") },
        File(programFilesX86, "Microsoft Visual Studio")
    )
    return vsRoots.any { root ->
        root.isDirectory && root.walkTopDown().maxDepth(5)
            .any { it.isDirectory && it.name == "MSVC" && it.parentFile?.name == "Tools" }
    }
}

fun detectMinGwGcc(): File? {
    findOnPath("x86_64-w64-mingw32-gcc.exe")?.let { return it }
    findOnPath("gcc.exe")?.let { return it }

    val localAppData = System.getenv("LOCALAPPDATA")
    val wingetPackages = localAppData?.let { File(it, "Microsoft\\WinGet\\Packages") }
    val wingetGcc = wingetPackages
        ?.listFiles()
        ?.filter { it.isDirectory && it.name.startsWith("BrechtSanders.WinLibs") }
        ?.asSequence()
        ?.map { File(it, "mingw64\\bin\\x86_64-w64-mingw32-gcc.exe") }
        ?.firstOrNull { it.isFile }
    if (wingetGcc != null) return wingetGcc

    val msysGcc = File("C:\\msys64\\mingw64\\bin\\x86_64-w64-mingw32-gcc.exe")
    return msysGcc.takeIf { it.isFile }
}

val mingwGcc = detectMinGwGcc()
val msvcLinker = detectMsvcLinker()
val rustToolchain = providers.gradleProperty("rustToolchain")
    .orElse(providers.environmentVariable("KMPWINGET_RUST_TOOLCHAIN"))
    .orNull
    ?: if (!msvcLinker && mingwGcc != null) "stable-x86_64-pc-windows-gnu" else null
val rustLinkerAvailable = msvcLinker || mingwGcc != null || !rustToolchain.isNullOrBlank()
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
    if (mingwGcc != null && rustToolchain?.contains("gnu") == true) {
        environment("PATH", "${mingwGcc.parentFile.absolutePath};${System.getenv("PATH").orEmpty()}")
    }
    inputs.dir(helperProjectDir.dir("src"))
    inputs.file(helperProjectDir.file("Cargo.toml"))
    inputs.file(helperProjectDir.file("Cargo.lock"))
    outputs.file(helperSource)
    onlyIf {
        val ready = cargoAvailable && rustLinkerAvailable
        if (!ready) {
            logger.warn(
                "Skipping the Rust helper: install Rust with a Windows linker, or add " +
                    "-PrustToolchain=stable-x86_64-pc-windows-gnu with MinGW."
            )
        }
        ready
    }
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
            implementation(libs.kotlinx.coroutines.core)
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
        val desktopTest by getting
        desktopTest.dependencies {
            implementation(kotlin("test"))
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
