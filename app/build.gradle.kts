plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.eroldizdar.dstore"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.eroldizdar.dstore"
        minSdk = 24
        targetSdk = 36
        versionCode = 6
        versionName = "1.0.5"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        aidl = false
        buildConfig = false
        shaders = false
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

val buildDirFile = layout.buildDirectory.asFile.get()
val appVersionName: String = android.defaultConfig.versionName ?: "1.0.0"

tasks.register("copyRenameApk") {
    val buildDir = buildDirFile
    val ver = appVersionName
    doLast {
        val debugApk = File(buildDir, "outputs/apk/debug/app-debug.apk")
        if (debugApk.exists()) {
            val destination = File(buildDir, "outputs/apk/debug/DStore-v$ver.apk")
            debugApk.copyTo(destination, overwrite = true)
            println("APK copied: ${destination.absolutePath}")
        }
        val releaseApk = File(buildDir, "outputs/apk/release/app-release-unsigned.apk")
        if (releaseApk.exists()) {
            val destination = File(buildDir, "outputs/apk/release/DStore-v$ver.apk")
            releaseApk.copyTo(destination, overwrite = true)
            println("APK copied: ${destination.absolutePath}")
        }
    }
}

tasks.matching { it.name.startsWith("assemble") }.configureEach {
    finalizedBy("copyRenameApk")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("com.caverock:androidsvg-aar:1.4")

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("org.json:json:20240303")
}
