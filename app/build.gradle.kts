plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

apply(from = rootProject.file("gradle/env-loader.gradle.kts"))

@Suppress("UNCHECKED_CAST")
val resolveConfigValue = extra["resolveConfigValue"] as (String, String) -> String
@Suppress("UNCHECKED_CAST")
val escapeBuildConfigString = extra["escapeBuildConfigString"] as (String) -> String

android {
    namespace = "com.elurbano.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.elurbano.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val apiTimeoutMs = resolveConfigValue("API_TIMEOUT_MS", "10000").toLongOrNull() ?: 10000L
        val maxBusSpeedKmh = resolveConfigValue("MAX_BUS_SPEED_KMH", "60").toIntOrNull() ?: 60
        val anomalySpeedKmh = resolveConfigValue("ANOMALY_SPEED_KMH", "70").toIntOrNull() ?: 70
        val staticSpeedThresholdKmh = resolveConfigValue("STATIC_SPEED_THRESHOLD_KMH", "6").toIntOrNull() ?: 6
        val staticWindowMinutes = resolveConfigValue("STATIC_WINDOW_MINUTES", "15").toIntOrNull() ?: 15
        val privacySaltVersion = escapeBuildConfigString(resolveConfigValue("PRIVACY_SALT_VERSION", "v1"))

        buildConfigField("long", "API_TIMEOUT_MS", "${apiTimeoutMs}L")
        buildConfigField("int", "MAX_BUS_SPEED_KMH", "$maxBusSpeedKmh")
        buildConfigField("int", "ANOMALY_SPEED_KMH", "$anomalySpeedKmh")
        buildConfigField("int", "STATIC_SPEED_THRESHOLD_KMH", "$staticSpeedThresholdKmh")
        buildConfigField("int", "STATIC_WINDOW_MINUTES", "$staticWindowMinutes")
        buildConfigField("String", "PRIVACY_SALT_VERSION", "\"$privacySaltVersion\"")
    }

    buildTypes {
        debug {
            val debugApiUrl = escapeBuildConfigString(
                resolveConfigValue("API_BASE_URL", "https://staging-api.elurbano.com/v1")
            )
            val debugEnv = escapeBuildConfigString(resolveConfigValue("ENVIRONMENT", "development"))
            val debugLogs = resolveConfigValue("ENABLE_LOGS", "true").toBooleanStrictOrNull() ?: true

            buildConfigField("String", "API_BASE_URL", "\"$debugApiUrl\"")
            buildConfigField("String", "ENVIRONMENT", "\"$debugEnv\"")
            buildConfigField("boolean", "ENABLE_LOGS", "$debugLogs")
            manifestPlaceholders["ADMOB_APP_ID"] = "ca-app-pub-3940256099942544~3347511713"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            val releaseApiUrl = escapeBuildConfigString(
                resolveConfigValue("API_BASE_URL", "https://api.elurbano.com/v1")
            )
            buildConfigField("String", "API_BASE_URL", "\"$releaseApiUrl\"")
            buildConfigField("String", "ENVIRONMENT", "\"production\"")
            buildConfigField("boolean", "ENABLE_LOGS", "false")

            val isReleaseRequested = gradle.startParameter.taskNames.any { taskName ->
                taskName.contains("release", ignoreCase = true) ||
                    taskName in setOf("build", "assemble", "bundle")
            }
            val releaseAdmobAppId = resolveConfigValue("ADMOB_APP_ID", "")
            if (releaseAdmobAppId.isBlank()) {
                if (isReleaseRequested) {
                    throw GradleException(
                        "ADMOB_APP_ID es obligatorio para builds de release. Configúralo en .env, gradle.properties o como variable de entorno."
                    )
                }
            } else {
                manifestPlaceholders["ADMOB_APP_ID"] = releaseAdmobAppId
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlinOptions {
        jvmTarget = "21"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

val syncCatalogoRutas = tasks.register<Copy>("syncCatalogoRutas") {
    description = "Sincroniza docs/data/catalogo_rutas.json hacia app/src/main/assets/catalogo_rutas.json"
    from(rootProject.file("docs/data/catalogo_rutas.json"))
    into(layout.projectDirectory.dir("src/main/assets"))
    rename { "catalogo_rutas.json" }
}

tasks.named("preBuild").configure {
    dependsOn(syncCatalogoRutas)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.osmdroid.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.firestore)
    implementation(libs.play.services.ads)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.security.crypto)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
