import java.security.KeyStore
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.aether.launcher"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.aether.launcher"
        minSdk = 26
        targetSdk = 37
        versionCode = 12
        versionName = "0.11.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signed with the debug key so the release APK installs for testing.
            // Swap in your own signing config before publishing.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        // The shell service Shizuku runs for Power mode talks over AIDL.
        aidl = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

/*
 * Every Aether build so far was signed with the certificate below. A phone only takes an update
 * signed with the same key as the app it has, so a release signed with any other key stops at
 * "App not installed". The key itself stays on the build machine, never in this public repo:
 * whoever holds it can replace the installed launcher. This check refuses to package a release
 * with a different key. To move to a new key on purpose (every phone then uninstalls once),
 * build with -Paether.newKey=true.
 */
val checkReleaseKey = tasks.register("checkReleaseKey") {
    val expected = "35a0403ad5911bd966a716a7d9eae888a23ab2b508c50e45b631d83d91b5ef33"
    val keystore = android.signingConfigs.getByName("debug").storeFile
        ?: File(System.getenv("ANDROID_USER_HOME") ?: "${System.getProperty("user.home")}/.android", "debug.keystore")
    val alias = android.signingConfigs.getByName("debug").keyAlias ?: "androiddebugkey"
    val password = android.signingConfigs.getByName("debug").storePassword ?: "android"
    val newKey = providers.gradleProperty("aether.newKey").isPresent
    inputs.property("expected", expected)
    doLast {
        if (newKey) return@doLast
        check(keystore.isFile) { "No signing key at $keystore. Restore Aether's key there, or phones will refuse the update." }
        val store = KeyStore.getInstance(KeyStore.getDefaultType())
        keystore.inputStream().use { store.load(it, password.toCharArray()) }
        val cert = store.getCertificate(alias) ?: error("No key named $alias in $keystore")
        val sha = MessageDigest.getInstance("SHA-256").digest(cert.encoded).joinToString("") { "%02x".format(it) }
        check(sha == expected) {
            "The signing key at $keystore is not Aether's (certificate $sha, expected $expected). " +
                "An APK signed with it would not install over the Aether already on a phone."
        }
    }
}
tasks.matching { it.name == "packageRelease" }.configureEach { dependsOn(checkReleaseKey) }
checkReleaseKey.configure { mustRunAfter(tasks.matching { it.name == "validateSigningRelease" }) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    // Any Google font on demand, through the Play services font provider.
    implementation("androidx.compose.ui:ui-text-google-fonts")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    // QR codes for share cards, made and read on the phone (no camera, no network).
    implementation("com.google.zxing:core:3.5.4")
    // Power mode: shell-level switches through Shizuku, which the user runs on the phone.
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // JVM UI tests: Robolectric renders the real Compose UI to PNG screenshots.
    testImplementation(composeBom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
