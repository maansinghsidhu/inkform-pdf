import com.diffplug.spotless.LineEnding
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

android {
    namespace = "io.appfactory.inkform"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.appfactory.inkform"
        minSdk = 26
        targetSdk = 35
        versionCode = 10000
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "BILLING_ENABLED", "false")
    }

    // Reproducible F-Droid builds: omit encrypted Google dependency block
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += listOf("traineddata")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
        }
        create("play") {
            dimension = "distribution"
            applicationId = "com.inkformpdf"
            val webClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?) ?: ""
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$webClientId\"")
            buildConfigField(
                "String",
                "FIREBASE_TENANT_ID",
                "\"${project.findProperty("FIREBASE_TENANT_ID") ?: "inkform-pdf-jpsxt"}\"",
            )
            buildConfigField(
                "String",
                "FIRESTORE_DATABASE_ID",
                "\"${project.findProperty("FIRESTORE_DATABASE_ID") ?: "inkform-pdf"}\"",
            )
        }
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    signingConfigs {
        if (keystorePropsFile.exists()) {
            val props = Properties().apply { keystorePropsFile.inputStream().use { load(it) } }
            create("release") {
                storeFile = file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (signingConfigs.findByName("release") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Prevent parallel KSP tasks from racing while exporting the same Room schema JSON across flavors.
tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

spotless {
    lineEndings = LineEnding.UNIX
    kotlin {
        target("src/**/*.kt")
        ktlint("1.4.1").editorConfigOverride(
            mapOf(
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
            ),
        )
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // Strict flavor isolation:
    // foss = 100% open-source Apache-2.0 Tesseract 5 OCR + pure Kotlin geometry detector (zero Google blobs)
    // play = Google ML Kit Text Recognition v2 + Credential Manager + Google ID + Firebase Auth/Firestore/Config/Crashlytics
    "fossImplementation"(libs.tesseract4android)
    "playImplementation"(libs.mlkit.text.recognition)
    "playImplementation"(libs.androidx.credentials)
    "playImplementation"(libs.androidx.credentials.play.services.auth)
    "playImplementation"(libs.google.identity.googleid)
    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.auth)
    "playImplementation"(libs.firebase.firestore)
    "playImplementation"(libs.firebase.config)
    "playImplementation"(libs.firebase.crashlytics)
    "playImplementation"(libs.guava)
    "playImplementation"(libs.kotlinx.coroutines.play.services)
    "playImplementation"("com.google.android.play:review-ktx:2.0.2")

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}

val requestedPlayTask =
    gradle.startParameter.taskNames.isEmpty() ||
        gradle.startParameter.taskNames.any { it.contains("play", ignoreCase = true) }

if (file("src/play/google-services.json").exists() && requestedPlayTask) {
    apply(plugin = "com.google.gms.google-services")
    tasks.configureEach {
        if (name.contains("Foss", ignoreCase = true) && name.contains("GoogleServices", ignoreCase = true)) {
            enabled = false
        }
    }
}
