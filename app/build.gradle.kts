plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.silva.nexvue"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.silva.nexvue"
        minSdk = 26
        targetSdk = 35
        versionCode = 22
        versionName = "0.9.2"
        manifestPlaceholders["nexvueLabel"] = "Nexvue"
    }

    // Clave de firma fija (secretos del repositorio en GitHub). Con la misma clave, cada versión nueva
    // se instala encima de la anterior y conserva los datos; sin ella Android exige desinstalar.
    val keystoreFile = providers.environmentVariable("NEXVUE_KEYSTORE_FILE").orNull
    val keystorePassword = providers.environmentVariable("NEXVUE_KEYSTORE_PASSWORD").orNull?.trim()?.takeIf(String::isNotEmpty)
    if (keystoreFile != null && keystorePassword == null) {
        throw GradleException("Falta NEXVUE_KEYSTORE_PASSWORD (está vacío): no se firmará con una clave provisional.")
    }
    signingConfigs {
        if (keystoreFile != null && keystorePassword != null) create("nexvue") {
            storeFile = file(keystoreFile)
            storePassword = keystorePassword
            keyAlias = "nexvue"
            keyPassword = keystorePassword
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("nexvue")?.let { signingConfig = it }
            if (providers.gradleProperty("nexvueEditorialReview").orNull == "true") {
                applicationIdSuffix = ".editorial"
                manifestPlaceholders["nexvueLabel"] = "Nexvue Diseño"
            } else if (providers.gradleProperty("nexvuePlayerReview").orNull == "true") {
                applicationIdSuffix = ".player"
                manifestPlaceholders["nexvueLabel"] = "Nexvue Premium Prueba"
            } else if (providers.gradleProperty("nexvuePremiumReview").orNull == "true") {
                applicationIdSuffix = ".premium"
                manifestPlaceholders["nexvueLabel"] = "Nexvue Premium"
            } else if (providers.gradleProperty("nexvueFigmaReview").orNull == "true") {
                applicationIdSuffix = ".figma"
                manifestPlaceholders["nexvueLabel"] = "Nexvue Figma"
            } else if (providers.gradleProperty("nexvueSideBySide").orNull == "true") {
                applicationIdSuffix = ".preview"
                manifestPlaceholders["nexvueLabel"] = "Nexvue Prueba"
            }
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }

    packaging {
        resources.excludes += setOf(
            "META-INF/DEPENDENCIES",
            "META-INF/LICENSE*",
            "META-INF/NOTICE*",
            "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
        )
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-svg:2.7.0")

    val media3 = "1.5.1"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-session:$media3")
    implementation("androidx.media3:media3-ui:$media3")
}
