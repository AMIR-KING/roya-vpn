import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import com.android.build.api.variant.FilterConfiguration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}
val hasReleaseKeystore = keystorePropertiesFile.exists()

android {
    namespace = "com.carbonvpn.app"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        // Side by side with the current Carbon while the rebuild is tested; becomes
        // com.carbonvpn.app when it replaces it.
        applicationId = "com.royavpn.android" // Carbon 3's package: v4 installs over it (same key)
        minSdk = 24
        targetSdk = 36
        versionCode = (project.property("carbon.versionCode") as String).toInt()
        // Test builds beside the installed Carbon: ./gradlew assembleRelease -Pcarbon.appIdSuffix=.next
        (project.findProperty("carbon.appIdSuffix") as String?)?.let { applicationIdSuffix = it }
        versionName = project.property("carbon.versionName") as String

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
                // Roya VPN vc46: Xiaomi/HyperOS rejected the v2-only vc45 package as invalid.
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Carbon has always been signed with this PC's debug key; keep it so updates install.
            signingConfig = if (hasReleaseKeystore) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets.getByName("main").assets.directories.add(
        rootProject.file("shared/build/composeResForAndroid").path,
    )
    sourceSets.getByName("main").assets.directories.add(file("geo").path)

    val buildingBundle = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
    splits {
        abi {
            isEnable = !buildingBundle
            reset()
            include("arm64-v8a")
            isUniversalApk = false // Carbon 3 shipped a universal APK too
        }
    }

    // Carbon: Tor and its bridges were ZedSecure's and are not used; flag SVGs MUST ship (every flag fell back to a pale code when ignored); the engine reads the geo
    // files from the app's assets, so their second copy as libxraygeo*.so is left out too.
    androidResources { localeFilters += listOf("en", "fa", "es", "ru", "zh"); ignoreAssetsPatterns += listOf("tor") }

    packaging {
        jniLibs {
            // Roya VPN: Tor + bridges (obfs4/Snowflake/Conjure) ship in the APK like ZedSecure.
            excludes += listOf("**/libxraygeoip.so", "**/libxraygeosite.so", "**/libzeptun.so")
            // URnetwork native lib renamed to liburnetwork.so in CI so it coexists with zedcore libgojni.so (vc68).
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Tables of Picnic, a signature scheme that nothing here uses.
            excludes += "org/bouncycastle/pqc/**"
        }
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Carbon's per-ABI codes (base * 10 + ABI), so a build installs over Carbon 3.x (3000 + ABI).
val abiVersionCodeOffsets = mapOf("armeabi-v7a" to 1, "x86" to 2, "arm64-v8a" to 3, "x86_64" to 4)
androidComponents {
    onVariants { variant ->
        val base = (project.property("carbon.versionCode") as String).toInt()
        variant.outputs.forEach { output ->
            val abi = output.filters.firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }?.identifier
            output.versionCode.set(base) // Roya VPN: exact versionCode from gradle.properties
        }
    }
}

configurations.configureEach {
    resolutionStrategy {
        force(
            "org.jetbrains.kotlin:kotlin-stdlib:${libs.versions.kotlin.get()}",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk7:${libs.versions.kotlin.get()}",
            "org.jetbrains.kotlin:kotlin-stdlib-jdk8:${libs.versions.kotlin.get()}",
        )
    }
}

tasks.matching {
    it.name.matches(Regex("merge.*Assets")) || it.name.contains("lint", ignoreCase = true)
}.configureEach {
    dependsOn(":shared:copyComposeResForAndroid")
}


// vc68: URnetwork SDK and zedcore both ship gomobile libgojni.so. Rename the
// SDK native lib to liburnetwork.so at build time so both coexist in the APK;
// UrnetworkController loads it explicitly. Works in CI and locally.
val urnetworkAar = layout.buildDirectory.file("generated/urnetwork/URnetworkSdk.aar")
val renameUrnetworkLib = tasks.register("renameUrnetworkLib") {
    val input = layout.projectDirectory.file("libs/URnetworkSdk.aar")
    inputs.file(input)
    outputs.file(urnetworkAar)
    doLast {
        val out = urnetworkAar.get().asFile
        out.parentFile.mkdirs()
        ZipFile(input.asFile).use { zin ->
            ZipOutputStream(out.outputStream().buffered()).use { zout ->
                val entries = zin.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.name.startsWith("jni/") && e.name != "jni/arm64-v8a/libgojni.so" && e.name != "jni/arm64-v8a/liburnetwork.so") continue
                    val name = if (e.name == "jni/arm64-v8a/libgojni.so") "jni/arm64-v8a/liburnetwork.so" else e.name
                    zout.putNextEntry(ZipEntry(name))
                    zin.getInputStream(e).copyTo(zout)
                    zout.closeEntry()
                }
            }
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(project(":shared"))
    implementation(project(":carbon-engine"))
    // Carbon Global (Foxy): Mozilla's control plane, encrypted token storage, HTTP/3 relay.
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0")
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("androidx.browser:browser:1.9.0")
    implementation("tech.kwik:kwik:0.12.3")

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)

    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)

    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bouncycastle)
    // Its Bouncy Castle is the same library under another name.
    implementation(libs.libadb) { exclude(group = "org.bouncycastle") }
    implementation(libs.conscrypt)

    implementation(files("libs/zedcore.aar"))
    // URnetwork official SDK (MPL-2.0) v2026.12.30, fetched by CI from urnetwork/build.
    implementation(files(urnetworkAar).builtBy(renameUrnetworkLib))
    // Roya vc56: official AmneziaWG engine (Apache-2.0), AWG only.
    implementation(project(":amneziawg-tunnel"))

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
}
