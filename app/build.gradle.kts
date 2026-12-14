import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.mitype.xiaoaitweaks"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.mitype.xiaoaitweaks"
        minSdk = 26
        targetSdk = 37
        versionCode = 4
        versionName = "1.2.0"
    }

    val releaseKey = rootProject.file(".signing/mitype.p12")
    if (releaseKey.isFile) {
        val releaseSigning = signingConfigs.create("release") {
            storeFile = releaseKey
            storeType = "PKCS12"
            storePassword = rootProject.file(".signing/password").readText().trim()
            keyAlias = "mitype"
            keyPassword = storePassword
        }
        buildTypes.getByName("release").signingConfig = releaseSigning
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.3")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.3")
    implementation("org.luckypray:dexkit:2.1.0")
    testImplementation("junit:junit:4.13.2")
    compileOnly(project(":xposed-stubs"))
}
