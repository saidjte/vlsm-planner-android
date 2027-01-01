import java.util.Properties
import java.io.FileInputStream

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Signature release : lit keystore.properties (jamais commité).
val keystoreProperties = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) load(FileInputStream(f))
}

android {
    namespace = "com.vlsm.planner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.vlsm.planner"
        minSdk = 26 // PdfDocument + FileProvider + modern Storage Access Framework
        targetSdk = 34
        versionCode = 6
        versionName = "1.3.1"
    }

    signingConfigs {
        create("release") {
            if (keystoreProperties.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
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
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    testOptions {
        unitTests {
            // Robolectric : lance la vraie Activity avec les vraies ressources.
            isIncludeAndroidResources = true
        }
    }
}

// Robolectric offline : le jar android-all est pré-téléchargé pour
// éviter les limites de débit de Maven Central dans la sandbox de build.
// Emplacement durable (hors /tmp, recyclé) : ../robolectric-jars,
// surchargeable via la variable d'environnement ROBOLECTRIC_JARS.
tasks.withType<Test>().configureEach {
    val jarsDir = System.getenv("ROBOLECTRIC_JARS")
        ?: rootProject.file("../robolectric-jars").absolutePath
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", jarsDir)
}

dependencies {
    // Core AndroidX
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0") // per-app language (setApplicationLocales)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")

    // Jetpack Compose — Material Design 3
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // No heavy third-party libraries: PDF uses android.graphics.pdf.PdfDocument,
    // CSV is hand-written, exports go through SAF (CreateDocument) + FileProvider.

    // Launch smoke test (Robolectric + Compose UI test) — catches theme /
    // resource / composition crashes before delivery.
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.12.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
