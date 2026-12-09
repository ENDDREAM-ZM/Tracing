import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

val appId: String = (findProperty("appId") as String?)
    ?: keystoreProps.getProperty("appId")
    ?: run {
        throw GradleException(
            """
            |未指定应用包名（applicationId）。
            |
            |  通过命令行传入：
            |    ./gradlew :app:assembleSystemRelease -PappId=com.example.tracing
            |
            |  或写进 android/keystore.properties：
            |    appId=com.example.tracing
            |
            |注意：包名必须与高德开放平台申请 Key 时填写的包名一致，
            |供高德定位版使用。系统定位版可任意填写。
            |
            |""".trimMargin()
        )
    }

if (!appId.matches(Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$"))) {
    throw GradleException("包名格式不合法：$appId（示例：com.example.tracing）")
}

val aggregate = gradle.startParameter.taskNames.any { t ->
    val n = t.substringAfterLast(":").lowercase()
    n == "assemble" || n == "assemblerelease" || n == "assembledebug" || n == "build"
}
if (aggregate) {
    throw GradleException(
        """
        |必须指定定位方案，二选一，没有默认值：
        |
        |  系统定位（不需要 SDK、不需要 Key）：
        |    ./gradlew :app:assembleSystemRelease
        |
        |  高德定位（需自行到高德开放平台申请 SDK 与 Key）：
        |    ./gradlew :app:assembleAmapRelease
        |
        |""".trimMargin()
    )
}

android {
    namespace = "com.enddream.tracing"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = appId
        minSdk = 28
        targetSdk = 36
        versionCode = 330
        versionName = "1.6.0"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        create("release") {
            if (keystoreProps.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    flavorDimensions += "loc"

    productFlavors {
        create("system") {
            dimension = "loc"
            manifestPlaceholders["amapKey"] = ""
        }
        create("amap") {
            dimension = "loc"
            manifestPlaceholders["amapKey"] =
                keystoreProps.getProperty("amapKey") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            if (keystoreProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES", "META-INF/*.kotlin_module")
        }
        jniLibs {
            useLegacyPackaging = true
        }
        dex {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.github.kyant0:backdrop:2.0.0")
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.3")
    implementation("top.yukonga.miuix.kmp:miuix-blur:0.9.3")
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.3")
}

dependencies {
    "amapImplementation"(files("libs/amap-location-11.3.101.jar"))
}
