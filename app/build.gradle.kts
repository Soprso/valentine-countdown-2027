import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
fun signingValue(key: String, env: String): String? =
    keystoreProperties.getProperty(key) ?: System.getenv(env)

val releaseStoreFile = signingValue("storeFile", "VALENTINE_KEYSTORE_PATH")
val releaseStorePassword = signingValue("storePassword", "VALENTINE_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "VALENTINE_KEY_ALIAS")
val releaseKeyPassword = signingValue("keyPassword", "VALENTINE_KEY_PASSWORD")
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { !it.isNullOrBlank() }

// ---------------------------------------------------------------------------
// AdMob configuration.
//
// Release defaults are the production Valentine AdMob identifiers. They can be
// overridden with Gradle properties or environment variables without editing
// source. Debug builds always use Google's official test identifiers.
//   VALENTINE_ADMOB_APP_ID, VALENTINE_REWARDED_AD_UNIT_ID
// ---------------------------------------------------------------------------
val productionAdmobAppId = providers.gradleProperty("VALENTINE_ADMOB_APP_ID")
    .orElse(providers.environmentVariable("VALENTINE_ADMOB_APP_ID"))
    .getOrElse("ca-app-pub-3016810609761058~8049434187")
val productionRewardedAdUnitId = providers.gradleProperty("VALENTINE_REWARDED_AD_UNIT_ID")
    .orElse(providers.environmentVariable("VALENTINE_REWARDED_AD_UNIT_ID"))
    .getOrElse("ca-app-pub-3016810609761058/1676878780")
val debugAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val debugRewardedAdUnitId = "ca-app-pub-3940256099942544/5224354917"

android {
    namespace = "com.shadowstudiolabs.valentinecountdown"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.shadowstudiolabs.valentinecountdown"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        manifestPlaceholders["admobAppId"] = productionAdmobAppId
        buildConfigField(
            "String",
            "REWARDED_AD_UNIT_ID",
            "\"$productionRewardedAdUnitId\""
        )
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            manifestPlaceholders["admobAppId"] = debugAdmobAppId
            buildConfigField(
                "String",
                "REWARDED_AD_UNIT_ID",
                "\"$debugRewardedAdUnitId\""
            )
            isMinifyEnabled = false
            isShrinkResources = false
        }
        release {
            manifestPlaceholders["admobAppId"] = productionAdmobAppId
            buildConfigField(
                "String",
                "REWARDED_AD_UNIT_ID",
                "\"$productionRewardedAdUnitId\""
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += listOf("jpg", "jpeg", "webp", "mp3", "ttf", "png")
    }

    // The project-level card folders are packaged as Android assets. The
    // runtime discovery code reads standard/rare/epic/legendary/mythic
    // directly from this source directory after every rebuild.
    sourceSets["main"].assets.srcDir(rootProject.file("assets/images"))

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.coil.core)
    implementation(libs.coil.compose)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.common)

    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    testImplementation(libs.junit)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
