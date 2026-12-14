plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.koinCompiler)
    alias(libs.plugins.baselineprofile)
}

@Suppress("UNCHECKED_CAST")
val gitVersionCode = rootProject.extra["gitVersionCode"] as Provider<Int>

@Suppress("UNCHECKED_CAST")
val gitVersionName = rootProject.extra["gitVersionName"] as Provider<String>

@Suppress("UNCHECKED_CAST")
val gitVersionNameShort = rootProject.extra["gitVersionNameShort"] as Provider<String>

android {
    namespace = "world.hachimi.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "world.hachimi.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = 35
        versionCode = gitVersionCode.get()
        versionName = gitVersionName.get()
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (System.getenv("IS_CI") == "true") {
            register("release") {
                storeFile = file(System.getenv("ANDROID_KEYSTORE_FILE"))
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            if (System.getenv("IS_CI") == "true") {
                signingConfig = signingConfigs.getByName("release")
            }
            resValue("string", "app_name", "@string/app_name_base")
        }
        create("beta") {
            isMinifyEnabled = true
            if (System.getenv("IS_CI") == "true") {
                signingConfig = signingConfigs.getByName("release")
            }
            applicationIdSuffix = ".beta"
            resValue("string", "app_name", "@string/app_name_beta")
            matchingFallbacks += listOf("release")
        }
        create("preview") {
            isMinifyEnabled = true
            if (System.getenv("IS_CI") == "true") {
                signingConfig = signingConfigs.getByName("release")
            }
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "@string/app_name_dev")
            matchingFallbacks += listOf("release")
        }
        debug {
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "@string/app_name_dev")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        resValues = true
    }
}


dependencies {
    "baselineProfile"(project(":baselineprofile"))
    implementation(projects.composeApp)

    implementation(libs.androidx.profileinstaller)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.toolingPreview)
    implementation(libs.compose.components.resources)
    implementation(libs.compose.components.uiToolingPreview)


    implementation(libs.compose.material3)
    implementation(libs.compose.materialIconsExtended)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)

    implementation(libs.filekit.dialogs)
    implementation(libs.filekit.dialogs.compose)
    implementation(libs.filekit.coil)

    implementation(libs.koin.android)
    implementation(libs.koin.annotations)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.koin.compose.viewmodelNavigation)

//    implementation(libs.ktor.client.content.negotiation)
//    implementation(libs.ktor.client.encoding)
//    implementation(libs.ktor.serialization.kotlinx.json)

//    implementation(libs.kotlinx.coroutines.core)
//    implementation(libs.kotlinx.datetime)

//    implementation(libs.coil.compose)
//    implementation(libs.coil.network.ktor3)

//    implementation(libs.haze)
    implementation(libs.jetbrains.navigation3.ui)
    implementation(libs.jetbrains.material3.adaptiveNavigation3)
    implementation(libs.jetbrains.lifecycle.viewmodelNavigation3)


    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.dash)

//            implementation(libs.androidx.palette)
//            implementation(libs.androidx.palette.ktx)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.room.runtime)

    implementation(libs.ktor.client.cio)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.kotlin.test)
    debugImplementation(libs.compose.ui.tooling)
}