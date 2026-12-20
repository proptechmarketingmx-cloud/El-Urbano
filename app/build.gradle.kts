plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

val dotEnvValues: Map<String, String> = run {
    val envFile = rootProject.file(".env")
    if (!envFile.exists()) {
        emptyMap()
    } else {
        envFile.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
            .associate { line ->
                val idx = line.indexOf('=')
                val key = line.substring(0, idx).trim()
                val rawValue = line.substring(idx + 1).trim()
                val unquoted = if (rawValue.startsWith("\"") && rawValue.endsWith("\"") && rawValue.length >= 2) {
                    rawValue.substring(1, rawValue.length - 1)
                } else {
                    rawValue.substringBefore(" #").trim()
                }
                key to unquoted
            }
    }
}

fun resolveConfigValue(key: String, defaultValue: String): String =
    providers.gradleProperty(key).orNull?.takeIf { it.isNotBlank() }
        ?: providers.environmentVariable(key).orNull?.takeIf { it.isNotBlank() }
        ?: dotEnvValues[key]?.takeIf { it.isNotBlank() }
        ?: defaultValue

fun escapeBuildConfigString(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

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

            val releaseAdmobAppId = resolveConfigValue("ADMOB_APP_ID", "")
            manifestPlaceholders["ADMOB_APP_ID"] = releaseAdmobAppId.ifBlank { "__MISSING_ADMOB_APP_ID__" }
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

val validateReleaseAdmobId = tasks.register("validateReleaseAdmobId") {
    description = "Valida fail-fast que ADMOB_APP_ID exista antes de generar builds de release"
    val admobIdProvider = providers.gradleProperty("ADMOB_APP_ID")
        .orElse(providers.environmentVariable("ADMOB_APP_ID"))
        .orElse(providers.provider { dotEnvValues["ADMOB_APP_ID"].orEmpty() })
    doLast {
        if (admobIdProvider.getOrElse("").isBlank()) {
            throw GradleException(
                "ADMOB_APP_ID debe proporcionarse como propiedad de Gradle (-PADMOB_APP_ID=...) o variable de entorno para builds de release"
            )
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(syncCatalogoRutas)
}

tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateReleaseAdmobId)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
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

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
