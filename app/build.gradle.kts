import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// The release signing key lives OUTSIDE the project (never committed): by default in
// <home>/.ben-signing/keystore.properties (storeFile, storePassword, keyAlias, keyPassword).
// Another location can be given with -PbenSigning=<path to keystore.properties>.
val signingProps: Properties? = run {
    val path = (findProperty("benSigning") as String?)
        ?: "${System.getProperty("user.home")}/.ben-signing/keystore.properties"
    val file = File(path)
    if (file.isFile) Properties().apply { file.inputStream().use { load(it) } } else null
}

android {
    namespace = "com.example.ben"
    compileSdk {
        // GeckoView 160 requires compiling against API 37.2 (a minor SDK release).
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.example.ben"
        minSdk = 31
        targetSdk = 37
        // Bump `revision` for every build installed on the phone: 1 → "1.01", 2 → "1.02", …
        val revision = 89
        versionCode = 100 + revision
        versionName = "1.%02d".format(revision)

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // GeckoView ships its engine (~150 MB) for 4 CPU types. Real phones are arm64,
        // so only that one is packaged. To test on a PC emulator, add "x86_64" here.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        if (signingProps != null) {
            create("release") {
                storeFile = File(signingProps.getProperty("storeFile"))
                storePassword = signingProps.getProperty("storePassword")
                keyAlias = signingProps.getProperty("keyAlias")
                keyPassword = signingProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (signingProps != null) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn("Ben: no signing key found (see app/build.gradle.kts); the release APK will be unsigned.")
            }
            // -PreleaseTest: installs next to the everyday Ben as "com.example.ben.releasetest"
            // (a different key can't update the debug build, and uninstalling it would wipe its data).
            if (hasProperty("releaseTest")) {
                applicationIdSuffix = ".releasetest"
                versionNameSuffix = "-test"
            }
            // R8 shrinks and optimises the whole app. Libraries bring their own keep rules
            // (GeckoView, Room, Compose); Ben's own are in src/main/keepRules/. (The template's
            // packageScope = androidx/kotlin only crashed at start: IllegalAccessError in kotlin.sequences.)
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        // Android's default skips asset folders starting with "_", but uBlock Origin keeps its
        // texts in "_locales" and won't start without them. Same list as the default, minus that rule.
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~"
    }
}

// Room writes its database layout here, so future changes can be migrated safely.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.geckoview)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}