plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.koinCompiler) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
}

val gitVersionCode: Provider<Int> = providers.gradleProperty("app.versionCode")
    .map { it.trim() }
    .filter { it.isNotEmpty() }
    .map { it.toInt() }
    .orElse(
        providers.exec {
            commandLine("git", "rev-list", "--count", "--first-parent", "HEAD")
        }.standardOutput.asText.map {
            it.trim().toInt()
        }
    )

// git describe --tags --match "v[0-9]*"
val gitVersionName: Provider<String> = providers.exec {
    commandLine("git", "describe", "--tags", "--match", "v[0-9]*")
}.standardOutput.asText.map {
    it.trim().trimStart('v') // Remove prefix 'vx.x.x'
}

val gitVersionNameShort: Provider<String> = gitVersionName.map { it.substringBefore("-") }

extra["gitVersionCode"] = gitVersionCode
extra["gitVersionName"] = gitVersionName
extra["gitVersionNameShort"] = gitVersionNameShort
