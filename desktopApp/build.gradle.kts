import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.koinCompiler)
    alias(libs.plugins.composeHotReload)
}

@Suppress("UNCHECKED_CAST")
val gitVersionCode = rootProject.extra["gitVersionCode"] as Provider<Int>

@Suppress("UNCHECKED_CAST")
val gitVersionName = rootProject.extra["gitVersionName"] as Provider<String>

@Suppress("UNCHECKED_CAST")
val gitVersionNameShort = rootProject.extra["gitVersionNameShort"] as Provider<String>

kotlin {
    // JetBrains Runtime 25 is required for Compose Desktop AotPrebuild (Project Leyden AOT cache).
    jvmToolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
        vendor.set(JvmVendorSpec.JETBRAINS)
    }
}

dependencies {
    implementation(projects.composeApp)
    implementation(compose.desktop.currentOs) {
        exclude("org.jetbrains.compose.material")
    }

    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.toolingPreview)
    implementation(libs.compose.components.resources)
    implementation(libs.compose.components.uiToolingPreview)
//    implementation(libs.compose.material)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.logback)
//    implementation(libs.compose.components.splitpane)

    implementation(libs.kotlinx.coroutines.swing)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.core)
//    implementation(libs.koin.annotations)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)
//    implementation(libs.koin.compose.viewmodel.navigation)

    implementation(libs.ktor.client.cio)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.jna)
    implementation(libs.jna.platform)
    implementation(libs.composeNativeTray)
}

// Transitive dependencies pull in non-JPMS JNA artifacts alongside our JPMS ones;
// unify them to avoid duplicate classes/native libs in distributions and ProGuard errors.
configurations.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("net.java.dev.jna:jna"))
            .using(module("net.java.dev.jna:jna-jpms:${libs.versions.jna.get()}"))
        substitute(module("net.java.dev.jna:jna-platform"))
            .using(module("net.java.dev.jna:jna-platform-jpms:${libs.versions.jna.get()}"))
    }
}

// Keep the Rust native library outside composeApp-jvm.jar so JNA loads it directly from disk
// instead of extracting it to a new temp file on every launch.
val rustAppResourcesDir = layout.buildDirectory.dir("rustAppResources")

val prepareRustAppResources = tasks.register<Sync>("prepareRustAppResources") {
    group = "rust"
    description = "Copies built rustLib native library into Compose Desktop appResourcesRootDir."
    from(project(":composeApp").tasks.named("cargoBuildRustLib"))
    into(rustAppResourcesDir.map { it.dir("common") })
}

tasks.matching { it.name == "prepareAppResources" || it.name == "prepareReleaseAppResources" }.configureEach {
    dependsOn(prepareRustAppResources)
}

tasks.withType<JavaExec>().configureEach {
    dependsOn(prepareRustAppResources)
    val libDir = rustAppResourcesDir.map { it.dir("common").asFile.absolutePath }
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-Djna.library.path=${libDir.get()}")
    })
}

val desktopJbr25 = javaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(25))
    vendor.set(JvmVendorSpec.JETBRAINS)
}

compose.desktop {
    application {
        // Compose Desktop packaging defaults to the Gradle daemon JDK rather than kotlin.jvmToolchain;
        // bind javaHome to the resolved JBR 25 toolchain so AotPrebuild works regardless of daemon JDK.
        javaHome = desktopJbr25.get().metadata.installationPath.asFile.absolutePath
        mainClass = "world.hachimi.app.MainKt"
        // Use default G1GC rather than ZGC: on JDK 25, ZGC disables compressed oops and degrades
        // AOT-linked classes in the Leyden AOT cache.
        jvmArgs += listOf("-Xms128M", "-Xmx512M", "--enable-native-access=ALL-UNNAMED")

        buildTypes.release {
            proguard {
                version.set("7.9.1")
                isEnabled.set(true)
                obfuscate.set(false)
                optimize.set(false)
                configurationFiles.from(project.file("proguard-rules.pro"))
            }
            aot {
                mode = AotMode.AotPrebuild
            }
        }

        val flavor = project.findProperty("buildkonfig.flavor")

        // Installers compare these versions to decide whether a package upgrades the installed one,
        // so they must grow with every release. The tag version repeats between tags, and jpackage derives
        // the MSI ProductCode from it, so Windows refuses a second package with the same version.
        // Use the git commit count as the build component; the in-app version name stays the tag version.
        val (versionMajor, versionMinor) = gitVersionNameShort.get().split('.').plus("0").take(2)
        val windowsInstallerVersion = "$versionMajor.$versionMinor.${gitVersionCode.get()}"
        val macBuildVersion = gitVersionCode.get().toString()

        when (flavor) {
            "release" -> nativeDistributions {
                appResourcesRootDir.set(rustAppResourcesDir)
                targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
                packageName = "Hachimi World"
                vendor = "Hachimi World, NPO"
                copyright = "© 2025 Hachimi World Open Source Project"
                packageVersion = gitVersionNameShort.get()
                // No licenseFile: in a DMG it makes mounting wait for "Agree", which breaks the in-app updater

                modules("jdk.unsupported", "java.naming")

                windows {
                    upgradeUuid = "1544B476-25C9-4A01-705E-B374B14B2F1B"
                    packageVersion = windowsInstallerVersion
                    perUserInstall = true
                    dirChooser = false
                    shortcut = true
                    menu = true
                    iconFile.set(rootProject.file("icons/icon.ico"))
                }
                macOS {
                    appCategory = "public.app-category.entertainment"
                    packageName = "基米天堂"
                    dockName = "基米天堂"
                    bundleID = "world.hachimi.app"
                    packageBuildVersion = macBuildVersion
                    iconFile.set(rootProject.file("icons/icon.icns"))
                }
                linux {
                    packageName = "hachimi-world" // Linux does not support Chinese characters
                    iconFile.set(rootProject.file("icons/icon.png"))
                }
            }
            "beta" -> nativeDistributions {
                appResourcesRootDir.set(rustAppResourcesDir)
                targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
                packageName = "Hachimi World Beta"
                vendor = "Hachimi World, NPO"
                copyright = "© 2025 Hachimi World Open Source Project"
                packageVersion = gitVersionNameShort.get()

                modules("jdk.unsupported", "java.naming")

                windows {
                    upgradeUuid = "D4B7E912-6F3A-4C81-9E52-3A7B1C8D4F09"
                    packageVersion = windowsInstallerVersion
                    perUserInstall = true
                    dirChooser = false
                    shortcut = true
                    menu = true
                    iconFile.set(rootProject.file("icons/icon.ico"))
                }
                macOS {
                    appCategory = "public.app-category.entertainment"
                    packageName = "基米天堂 Beta"
                    dockName = "基米天堂 Beta"
                    bundleID = "world.hachimi.app.beta"
                    packageBuildVersion = macBuildVersion
                    iconFile.set(rootProject.file("icons/icon.icns"))
                }
                linux {
                    packageName = "hachimi-world-beta" // Linux does not support Chinese characters
                    iconFile.set(rootProject.file("icons/icon.png"))
                }
            }
            else -> nativeDistributions {
                appResourcesRootDir.set(rustAppResourcesDir)
                targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
                packageName = "Hachimi World Dev"
                vendor = "Hachimi World, NPO"
                copyright = "© 2025 Hachimi World Open Source Project"
                packageVersion = gitVersionNameShort.get()
                modules("jdk.unsupported", "java.naming")

                windows {
                    upgradeUuid = "8AD88FC9-A6A2-478D-9E80-FF735EE15785"
                    packageVersion = windowsInstallerVersion
                    perUserInstall = true
                    dirChooser = false
                    shortcut = true
                    menu = true
                    iconFile.set(rootProject.file("icons/icon.ico"))
                }
                macOS {
                    packageName = "基米天堂 Dev"
                    dockName = "基米天堂 Dev"
                    bundleID = "world.hachimi.app.dev"
                    packageBuildVersion = macBuildVersion
                    appCategory = "public.app-category.entertainment"
                    iconFile.set(rootProject.file("icons/icon.icns"))
                }
                linux {
                    packageName = "hachimi-world-dev" // Linux does not support Chinese characters
                    iconFile.set(rootProject.file("icons/icon.png"))
                }
            }
        }
    }
}
