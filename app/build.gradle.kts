plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "org.jasonagibson.sproutpals"
    // 37: the Compose libraries from the 2026.09 BOM need it to compile. Only what the app is
    // built against; minSdk (which phones can install it) is unchanged.
    // 37.1 (12-09): Compose ui-tooling-data 1.13.0 (BOM 2026.11.01) fails checkDebugAarMetadata on 37.0.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "org.jasonagibson.sproutpals"
        minSdk = 34
        targetSdk = 36
        // Bump on every release: the updater compares this number with version.json.
        versionCode = 17
        versionName = "0.17"

        // Where the game lives online: self-update files and the friends API.
        // Override for a test server with  ./gradlew -PserverBase=https://example.test/game ...
        val serverBase = (project.findProperty("serverBase") as String?) ?: "https://jasonagibson.zapto.org/game"
        buildConfigField("String", "SERVER_BASE", "\"$serverBase\"")
    }

    // Release signing. The key file lives outside the repo (~/.android-keys); its password comes from
    // Proton Pass through an environment variable (see release.ps1), never from a file.
    val releaseKey = file("${System.getProperty("user.home")}/.android-keys/sproutpals-release.jks")
    val releasePassword = System.getenv("SPROUT_KEYSTORE_PASSWORD")?.takeIf { !it.startsWith("pass://") }
    signingConfigs {
        if (releaseKey.exists() && releasePassword != null) {
            create("release") {
                storeFile = releaseKey
                storePassword = releasePassword
                keyAlias = "sproutpals"
                keyPassword = releasePassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        // For BuildConfig.VERSION_CODE (updater) and BuildConfig.DEBUG (time warp).
        buildConfig = true
    }
}

dependencies {
    // Android lint runs with its own copy of these libraries (androidLintTool), separate from the
    // build tools in the top-level build.gradle.kts: same minimum versions, same security reasons.
    // Lint only runs on the build machine; none of this ships in the app.
    constraints {
        add("androidLintTool", "org.bouncycastle:bcprov-jdk18on:1.87")
        add("androidLintTool", "org.bouncycastle:bcpkix-jdk18on:1.87")
        add("androidLintTool", "org.bouncycastle:bcutil-jdk18on:1.87")
        add("androidLintTool", "org.apache.commons:commons-lang3:3.22.0")
        add("androidLintTool", "org.apache.httpcomponents:httpclient:4.5.14")
        // lint's copy was guava 33.4.0-jre too (./gradlew :app:dependencies, 2026-11-19)
        add("androidLintTool", "com.google.guava:guava:33.8.0-jre")
    }
    // the game itself (rules, screens, drawing) - shared with the iPhone app
    implementation(project(":shared"))
    implementation(libs.kotlinx.datetime)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
