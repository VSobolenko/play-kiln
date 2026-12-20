import java.util.Properties

// Factory commands:
// ./gradlew assembleDebug                    (sideload APK)
// ./gradlew bundleRelease                    (Play AAB)
// ./gradlew lint
// ./gradlew :app:generateBaselineProfile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    // Navigation 3's `rememberNavBackStack` stores the back stack through its own serializer, so the
    // destination keys are `@Serializable`. The configuration is the one the published reference slot
    // already runs; see `.cursor/rules/ui-ux-baseline.mdc`.
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
    // Room's processor. KSP is pinned to the Kotlin strategy in use — AGP 9's built-in Kotlin —
    // and is never mixed with the standalone Kotlin Android plugin (annex A §A.13).
    // KSP drift is silent: the build succeeds, the processor does not run, and the generated class
    // is missing later. `:app:kspDebugKotlin` in the build log is the evidence it ran.
    alias(libs.plugins.ksp)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
val hasReleaseKeystore = keystorePropertiesFile.isFile

if (hasReleaseKeystore) {
    keystorePropertiesFile.inputStream().use(keystoreProperties::load)
}

android {
    namespace = "com.gexetr.barstock"
    compileSdk = 37
    // Pinned by AGENTS.md "Required toolchain" and declared here so the pin is read from the
    // artifact rather than left as prose no program enforces.
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.gexetr.barstock"
        minSdk = 26
        // annex A §A.13/§A.23: `37` is this project's chosen target and is declared only after the
        // API-37 behaviour-change gate (tasks 1.10) passes; until that gate has a recorded reading
        // the declared value stays at Play's current floor. The two numbers answer different
        // questions and are never conflated.
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }

    }

    // The shipped locales are `en-US` (default) + `ru-RU` (annex A §A.1, DEV-002). Declared here as
    // well as in `res/xml/locales_config.xml` so per-app language switching lists only what the app
    // actually translates.
    androidResources {
        localeFilters += setOf("en", "ru")
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                // Gradle's file(...) resolves relative paths against this module directory.
                storeFile = file(requireNotNull(keystoreProperties.getProperty("storeFile")) {
                    "keystore.properties must define storeFile"
                })
                storePassword = requireNotNull(keystoreProperties.getProperty("storePassword")) {
                    "keystore.properties must define storePassword"
                }
                keyAlias = requireNotNull(keystoreProperties.getProperty("keyAlias")) {
                    "keystore.properties must define keyAlias"
                }
                keyPassword = requireNotNull(keystoreProperties.getProperty("keyPassword")) {
                    "keystore.properties must define keyPassword"
                }
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )

            // Play uploads require a real upload key configured in keystore.properties.
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                // Development only: Play requires a real upload key for release uploads.
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // With AGP 9 built-in Kotlin, jvmTarget follows compileOptions.targetCompatibility.

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
            )
        }
        jniLibs {
            // useLegacyPackaging = false keeps 16 KB page-size compatibility for native libraries.
            useLegacyPackaging = false
        }
    }

    testOptions {
        unitTests {
            // The domain suite is JVM-only and must never need a device (annex A §A.7, §A.13).
            isIncludeAndroidResources = false
            isReturnDefaultValues = false
        }
    }

    sourceSets {
        // The exported schema JSON is the artifact a migration test reads. Putting it on the
        // androidTest asset path is what lets `MigrationTestHelper` open the previous version
        // without a hand-copied file drifting from the generated one.
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
        lintConfig = file("../lint.xml")
    }
}

// Room's exported schemas are a build input, not a cache: `schemas/` is committed so a migration
// test can read v1 after the entity changes (annex A §A.13).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    // AppCompatDelegate.setApplicationLocales — in-app language picker host (AppCompatActivity).
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    // Pane strategies for tablets (annex A §A.9: two panes above 840 dp).
    implementation(libs.androidx.compose.material3.adaptive.navigation3)
    // `NavigationSuiteScaffold` — the explicit artifact annex A §A.13 requires rather than a
    // hand-rolled navigation rail.
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.profileinstaller)

    // Local source of truth (annex A §A.13). Schema exported to app/schemas, versioned from v1.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // The one QR path (annex A §A.12, annex D §D38): CameraX capture + the BUNDLED ML Kit model.
    // `play-services-mlkit-barcode-scanning` must never appear here — it downloads its model and
    // therefore fails on a clean install in airplane mode.
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)

    // Play Billing: one-time, non-consumable `pro_lifetime` (annex A §A.10). The capability owns
    // connection, acknowledgement and offline entitlement state; the slot owns policy and copy.
    implementation(libs.capability.core)
    implementation(libs.capability.billing)
    implementation(libs.billing.ktx)

    // Soft rating prompts: ReviewManagerFactory → requestReviewFlow → launchReviewFlow.
    implementation(libs.play.review.ktx)

    // Compose apps do not use Fragment; this constraint only raises the Billing transitive above
    // Play's dependency floor (androidx.fragment:fragment 1.9.1, dependency-freshness rule).
    constraints {
        api(libs.androidx.fragment) {
            because("Play's dependency floor requires androidx.fragment:fragment 1.9.1 or newer")
        }
    }

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)

    baselineProfile(project(":baselineprofile"))
}

baselineProfile {
    // Generation needs an attached emulator/device and is not part of a normal build.
    saveInSrc = true
    mergeIntoMain = true
}
