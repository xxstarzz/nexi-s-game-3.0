import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.compose") version "1.13.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
}

group = "com.example.nexisplayground"
version = "1.0.0"

val sharedAndroidMain = layout.projectDirectory.dir("../app/src/main/java")
val sharedAndroidDrawables = layout.projectDirectory.dir("../app/src/main/res/drawable")

sourceSets {
    main {
        kotlin {
            srcDir("src/main/kotlin")
            srcDir(sharedAndroidMain)
            // Exclude Android-only implementations; desktop replacements live in src/main/kotlin.
            exclude("com/example/MainActivity.kt")
            exclude("com/example/data/GamePrefs.kt")
            exclude("com/example/game/GameViewModel.kt")
        }
        resources {
            srcDir(sharedAndroidDrawables)
            exclude("*.xml")
        }
    }
    create("capture") {
        kotlin.srcDir("src/capture/kotlin")
        compileClasspath += main.get().output + main.get().compileClasspath
        runtimeClasspath += output + main.get().output + main.get().runtimeClasspath
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.ui:ui-graphics:1.13.0")
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.jetbrains.skiko:skiko-awt-runtime-all:0.156.1")
}

compose.desktop {
    application {
        mainClass = "com.example.desktop.DesktopMainKt"
        jvmArgs += listOf("-Dsun.java2d.dpiaware=true")

        nativeDistributions {
            targetFormats(TargetFormat.Exe, TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            modules("java.desktop", "java.logging", "jdk.crypto.ec", "jdk.unsupported")
            packageName = "NexisPlayground"
            packageVersion = "1.0.0"
            description = "Nexi's Playground - Action Roguelite Arena Survival"
            vendor = "Nexi's Playground"
            copyright = "Copyright (c) 2026 Nexi's Playground"

            windows {
                iconFile.set(project.file("src/main/resources/images/nexi_app_icon.ico"))
                console = false
                menu = true
                menuGroup = "Nexi's Playground"
                shortcut = true
                upgradeUuid = "9f7d8b3a-4c2e-4f10-8a55-3e91b8e74c01"
            }
            linux {
                iconFile.set(project.file("src/main/resources/images/nexi_app_icon.png"))
            }
        }
    }
}

tasks.register<JavaExec>("captureScreenshots") {
    group = "verification"
    description = "Renders 1280x720 desktop UI screenshots offscreen via ImageComposeScene."
    dependsOn("captureClasses")
    classpath = sourceSets["capture"].runtimeClasspath
    mainClass.set("com.example.desktop.CaptureScreenshotsKt")
    jvmArgs("-Djava.awt.headless=true")
}

tasks.register<Jar>("packageUniversalJar") {
    group = "compose desktop"
    description = "Packages a self-contained cross-platform runnable JAR with all native binaries (Windows x64/arm64, Linux, macOS)."
    archiveBaseName.set("NexisPlayground")
    archiveClassifier.set("universal")
    archiveVersion.set("1.0.0")
    destinationDirectory.set(file("build/compose/jars"))
    manifest {
        attributes["Main-Class"] = "com.example.desktop.DesktopMainKt"
    }
    from(sourceSets["main"].output)
    dependsOn(configurations["runtimeClasspath"])
    from({
        configurations["runtimeClasspath"].filter { it.name.endsWith(".jar") }.map { zipTree(it) }
    }) {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }
}

