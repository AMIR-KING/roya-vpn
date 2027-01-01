import java.io.ByteArrayInputStream
import java.util.Base64
import java.awt.Color as AwtColor
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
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
        minSdk = 25 // vc105: official Proton vpn-core-internal declares minSdk 25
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
    // vc163: geoip/geosite are downloaded on demand (GeoAutoFetch), not bundled.

    val buildingBundle = gradle.startParameter.taskNames.any { it.contains("bundle", ignoreCase = true) }
    splits {
        abi {
            isEnable = !buildingBundle
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = false // vc161: universal merged from arm64+armeabi splits in CI
        }
    }

    // Carbon: Tor and its bridges were ZedSecure's and are not used; flag SVGs MUST ship (every flag fell back to a pale code when ignored); the engine reads the geo
    // files from the app's assets, so their second copy as libxraygeo*.so is left out too.
    androidResources { localeFilters += listOf("en", "fa", "es", "ru", "zh"); ignoreAssetsPatterns += listOf("tor", "geoip.dat", "geosite.dat", "geo.source") }

    packaging {
        jniLibs {
            // Roya VPN: Tor + bridges (obfs4/Snowflake/Conjure) ship in the APK like ZedSecure.
            // vc165: every engine core is bundled in the base APK again
            // (no downloadable split packs); only duplicate geo copies,
            // the deleted Mihomo core and the unused zeptun.so stay out.
            excludes += listOf("**/libxraygeoip.so", "**/libxraygeosite.so", "**/libzeptun.so", "**/libmihomo.so")
            // URnetwork native lib renamed to liburnetwork.so in CI so it coexists with zedcore libgojni.so (vc68).
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // Tables of Picnic, a signature scheme that nothing here uses.
            excludes += "org/bouncycastle/pqc/**"
            // vc162: Proton AAR also ships a macOS dylib; Android must not carry it.
            excludes += listOf("darwin-aarch64/**", "**/*.dylib")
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
                    // vc161: keep every ABI the SDK ships (arm64/armeabi/x86_64), rename each.
                    val name = if (e.name.startsWith("jni/") && e.name.endsWith("/libgojni.so"))
                        e.name.removeSuffix("libgojni.so") + "liburnetwork.so" else e.name
                    zout.putNextEntry(ZipEntry(name))
                    zin.getInputStream(e).copyTo(zout)
                    zout.closeEntry()
                }
            }
        }
    }
}

// vc72 URnetwork page-crash root fix: URnetwork and zedcore/libbox are both
// gomobile libraries sharing the identical Java bridge class go.Seq, whose
// stock static initializer always loads libgojni.so. In the isolated
// :urnetwork process that loaded zedcore's Go runtime next to URnetwork's,
// and URnetwork refnums could reach the wrong runtime, killing the process
// natively when the page opened. This task rewrites that single
// System.loadLibrary("gojni") call in go.Seq.<clinit> (inside zedcore's
// classes.jar) to GoSeqLoader.load(), which picks liburnetwork.so in
// :urnetwork and libgojni.so everywhere else. Nothing else in the class or
// the AAR is touched; the build fails loudly if the call is not found
// exactly once, so a future zedcore update cannot silently lose the fix.
fun patchGoSeqClass(bytes: ByteArray): ByteArray {
    fun u2(offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
    require(
        bytes.size > 10 && bytes[0] == 0xCA.toByte() && bytes[1] == 0xFE.toByte() &&
            bytes[2] == 0xBA.toByte() && bytes[3] == 0xBE.toByte(),
    ) { "go/Seq.class: bad magic" }
    val cpCount = u2(8)
    val utf8 = HashMap<Int, String>()
    val entries = HashMap<Int, IntArray>()
    var pos = 10
    var i = 1
    while (i < cpCount) {
        val tag = bytes[pos].toInt() and 0xFF
        pos++
        when (tag) {
            1 -> {
                val len = u2(pos); pos += 2
                utf8[i] = String(bytes, pos, len, Charsets.UTF_8); pos += len
                entries[i] = intArrayOf(tag, 0, 0)
            }
            7, 8, 16, 19, 20 -> { entries[i] = intArrayOf(tag, u2(pos), 0); pos += 2 }
            9, 10, 11, 12, 17, 18 -> { entries[i] = intArrayOf(tag, u2(pos), u2(pos + 2)); pos += 4 }
            3, 4 -> { entries[i] = intArrayOf(tag, 0, 0); pos += 4 }
            5, 6 -> { entries[i] = intArrayOf(tag, 0, 0); pos += 8; i++ }
            15 -> { entries[i] = intArrayOf(tag, 0, 0); pos += 3 }
            else -> error("go/Seq.class: unknown constant pool tag $tag")
        }
        i++
    }
    val cpEnd = pos
    fun utf8Index(value: String): Int =
        utf8.entries.firstOrNull { it.value == value }?.key
            ?: error("go/Seq.class: missing Utf8 $value")
    fun entryIndex(tag: Int, a: Int, b: Int): Int =
        entries.entries.firstOrNull { it.value[0] == tag && it.value[1] == a && it.value[2] == b }?.key
            ?: error("go/Seq.class: missing constant pool entry tag=$tag a=$a b=$b")
    val stringIndex = entryIndex(8, utf8Index("gojni"), 0)
    val systemClass = entryIndex(7, utf8Index("java/lang/System"), 0)
    val nameAndType = entryIndex(12, utf8Index("loadLibrary"), utf8Index("(Ljava/lang/String;)V"))
    val loadLibraryRef = entryIndex(10, systemClass, nameAndType)
    val pattern = if (stringIndex < 256) {
        byteArrayOf(0x12, stringIndex.toByte(), 0xB8.toByte(),
            (loadLibraryRef shr 8).toByte(), loadLibraryRef.toByte())
    } else {
        byteArrayOf(0x13, (stringIndex shr 8).toByte(), stringIndex.toByte(), 0xB8.toByte(),
            (loadLibraryRef shr 8).toByte(), loadLibraryRef.toByte())
    }
    var patternAt = -1
    var matches = 0
    for (start in cpEnd..bytes.size - pattern.size) {
        if (pattern.indices.all { bytes[start + it] == pattern[it] }) {
            matches++
            patternAt = start
        }
    }
    require(matches == 1) {
        "go/Seq.class: expected exactly one System.loadLibrary(\"gojni\") call, found $matches"
    }
    // Append constant-pool entries for GoSeqLoader.load()V; existing indices
    // do not move, so every other reference in the class stays valid.
    val base = cpCount
    val extra = ByteArrayOutputStream()
    fun writeU2(value: Int) { extra.write(value shr 8); extra.write(value) }
    fun writeUtf8(value: String) {
        val encoded = value.toByteArray(Charsets.UTF_8)
        extra.write(1); writeU2(encoded.size); extra.write(encoded)
    }
    writeUtf8("com/carbonvpn/app/core/GoSeqLoader") // base
    extra.write(7); writeU2(base) // Class, base + 1
    writeUtf8("load") // base + 2
    writeUtf8("()V") // base + 3
    extra.write(12); writeU2(base + 2); writeU2(base + 3) // NameAndType, base + 4
    extra.write(10); writeU2(base + 1); writeU2(base + 4) // Methodref, base + 5
    val newRef = base + 5
    val out = ByteArrayOutputStream()
    out.write(bytes, 0, 8)
    out.write((cpCount + 6) shr 8); out.write(cpCount + 6)
    out.write(bytes, 10, cpEnd - 10)
    out.write(extra.toByteArray())
    val rest = bytes.copyOfRange(cpEnd, bytes.size)
    val rel = patternAt - cpEnd
    rest[rel] = 0xB8.toByte()
    rest[rel + 1] = (newRef shr 8).toByte()
    rest[rel + 2] = newRef.toByte()
    for (k in 3 until pattern.size) rest[rel + k] = 0 // nop padding
    out.write(rest)
    return out.toByteArray()
}

fun patchGoSeqInJar(jarBytes: ByteArray): ByteArray {
    val out = ByteArrayOutputStream()
    var patched = false
    ZipOutputStream(out).use { zout ->
        ZipInputStream(ByteArrayInputStream(jarBytes)).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                var content = zin.readBytes()
                if (entry.name == "go/Seq.class") {
                    content = patchGoSeqClass(content)
                    patched = true
                }
                zout.putNextEntry(ZipEntry(entry.name))
                zout.write(content)
                zout.closeEntry()
                entry = zin.nextEntry
            }
        }
    }
    require(patched) { "zedcore classes.jar has no go/Seq.class" }
    return out.toByteArray()
}

val patchedZedcoreAar = layout.buildDirectory.file("generated/zedcore/zedcore.aar")
val patchZedcoreSeq = tasks.register("patchZedcoreSeq") {
    val input = layout.projectDirectory.file("libs/zedcore.aar")
    inputs.file(input)
    outputs.file(patchedZedcoreAar)
    doLast {
        val out = patchedZedcoreAar.get().asFile
        out.parentFile.mkdirs()
        ZipFile(input.asFile).use { zin ->
            ZipOutputStream(out.outputStream().buffered()).use { zout ->
                val entries = zin.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    zout.putNextEntry(ZipEntry(e.name))
                    if (e.name == "classes.jar") {
                        zout.write(patchGoSeqInJar(zin.getInputStream(e).readBytes()))
                    } else {
                        zin.getInputStream(e).copyTo(zout)
                    }
                    zout.closeEntry()
                }
            }
        }
        println("patchZedcoreSeq: go.Seq now loads its gomobile library via GoSeqLoader (process-aware)")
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

    // Patched copy: go.Seq loads liburnetwork.so in :urnetwork, libgojni.so elsewhere (vc72).
    implementation(files(patchedZedcoreAar).builtBy(patchZedcoreSeq))
    // URnetwork official SDK (MPL-2.0) v2026.12.30, fetched by CI from urnetwork/build.
    implementation(files(urnetworkAar).builtBy(renameUrnetworkLib))
    // Roya vc56: official AmneziaWG engine (Apache-2.0), AWG only.
    implementation(project(":amneziawg-tunnel"))
    // vc105: official Proton ProTUN core (GPL-3.0), Stealth TLS443.
    implementation("me.proton.vpn:vpn-core-internal:6.0.2-1.0.64")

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

// vc160 Roya logo: exact all-blue faceted R, white inside, no orange anywhere.
// Decodes tools/roya-logo.png.b64 and replaces launcher + in-app logos.
val applyRoyaLogo = tasks.register("applyRoyaLogo") {
    doLast {
        val b64 = rootProject.file("tools/roya-logo.png.b64").readText().replace("\\s".toRegex(), "")
        val bytes = Base64.getDecoder().decode(b64)
        val src = ImageIO.read(ByteArrayInputStream(bytes))
        fun save(path: String, size: Int) {
            val out = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
            val g = out.createGraphics()
            g.color = AwtColor.WHITE; g.fillRect(0, 0, size, size)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.drawImage(src, 0, 0, size, size, null); g.dispose()
            val f = file(path); f.parentFile.mkdirs()
            ImageIO.write(out, "png", f)
        }
        listOf("mdpi" to 48, "hdpi" to 72, "xhdpi" to 96, "xxhdpi" to 144, "xxxhdpi" to 192).forEach { (d, s) ->
            save("src/main/res/mipmap-$d/ic_launcher.png", s)
            save("src/main/res/mipmap-$d/ic_launcher_round.png", s)
        }
        listOf("ic_roya_logo.png", "ic_roya_logo_rounded.png", "ic_roya_logo_small.png", "ic_splash_logo.png", "ic_launcher_transparent.png", "ic_roya_logo_notification.png")
            .forEach { save("src/main/res/drawable-nodpi/$it", 512) }
        save("src/main/res/drawable-xxxhdpi/ic_launcher_foreground.png", 432)
        save("src/main/res/drawable-xxxhdpi/ic_launcher_monochrome.png", 432)
        val bg = BufferedImage(432, 432, BufferedImage.TYPE_INT_RGB)
        val g = bg.createGraphics(); g.color = AwtColor.WHITE; g.fillRect(0, 0, 432, 432); g.dispose()
        ImageIO.write(bg, "png", file("src/main/res/drawable-xxxhdpi/ic_launcher_background.png"))
        file("src/main/res/drawable-nodpi/ic_launcher_ice.jpg").delete()
        // vc160: in-app OrigamiMark uses the same all-blue logo.
        save("../shared/src/commonMain/composeResources/drawable/ic_origami.png", 512)
        // Exact icon picker restore: original 12 icons keep their own
        // shape/size/colors/order. ONLY two pixel classes change:
        //  (1) orange-tip pixels (hue 0.03..0.12, sat>0.45, bright>0.45)
        //      -> same saturation/brightness, hue of the icon's own
        //      color family (gray for black/white);
        //  (2) inside/outside background pixels (transparent, or
        //      near-white sat<0.08 bright>0.92) -> pure white.
        // Every other pixel is copied byte-identical (alpha kept), so
        // nothing pales, shrinks or redraws. Idempotent: a recolored
        // tip is outside the orange range (gold/orange map to
        // themselves) and white stays white, so rebuilds never drift.
        fun recolor(path: String, targetHue: Float?, grayFactor: Float = 0f, sourcePath: String = path) {
            val f = file(path); if (!f.exists()) return
            val srcFile = file(sourcePath).takeIf { it.exists() } ?: f
            val img = ImageIO.read(srcFile) ?: return
            // vc165 size: facet icons display at <=72dp; 256px stays
            // sharp on the phone and keeps arm64 under 200MB with all
            // cores bundled. Same shape/colors/order, only resampled.
            val scale = if (maxOf(img.width, img.height) > 256) 256.0 / maxOf(img.width, img.height) else 1.0
            val outW = (img.width * scale).toInt().coerceAtLeast(1)
            val outH = (img.height * scale).toInt().coerceAtLeast(1)
            val scaled = BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB)
            val sg = scaled.createGraphics()
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            sg.drawImage(img, 0, 0, outW, outH, null); sg.dispose()
            val out = BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB)
            for (y in 0 until outH) for (x in 0 until outW) {
                val argb = scaled.getRGB(x, y)
                val a = (argb ushr 24) and 0xFF
                var r = (argb shr 16) and 0xFF; var g = (argb shr 8) and 0xFF; var b = argb and 0xFF
                val hsb = AwtColor.RGBtoHSB(r, g, b, null)
                when {
                    a < 128 -> { r = 255; g = 255; b = 255 }
                    hsb[0] in 0.03f..0.12f && hsb[1] > 0.45f && hsb[2] > 0.45f -> {
                        if (targetHue == null) {
                            val v = (hsb[2] * 255 * grayFactor).toInt().coerceIn(0, 255); r = v; g = v; b = v
                        } else {
                            val c = AwtColor.HSBtoRGB(targetHue, hsb[1], hsb[2])
                            r = (c shr 16) and 0xFF; g = (c shr 8) and 0xFF; b = c and 0xFF
                        }
                    }
                    hsb[1] < 0.08f && hsb[2] > 0.92f -> { r = 255; g = 255; b = 255 }
                    else -> Unit // byte-identical original pixel
                }
                out.setRGB(x, y, (0xFF shl 24) or (r shl 16) or (g shl 8) or b)
            }
            ImageIO.write(out, "png", f)
        }
        val hues = mapOf(
            "blue" to 0.58f, "green" to 0.36f, "purple" to 0.75f, "red" to 0f,
            "gold" to 0.12f, "pink" to 0.92f, "turquoise" to 0.50f, "orange" to 0.07f, "mask" to 0.58f,
        )
        hues.forEach { (name, hue) ->
            // Facet tile is its own source: tinted tile background
            // (near-white class) becomes white, R pixels identical.
            recolor("src/main/res/drawable-nodpi/ic_roya_facet_$name.png", hue)
            recolor("../shared/src/commonMain/composeResources/drawable/ic_roya_facet_$name.png", hue)
            recolor("src/main/res/drawable-nodpi/ic_roya_${name}_bgwhite.png", hue)
            recolor("src/main/res/drawable-nodpi/ic_roya_${name}_bgwhite_fg.png", hue)
        }
        recolor("src/main/res/drawable-nodpi/ic_roya_bird.png", 0.58f)
        recolor("../shared/src/commonMain/composeResources/drawable/ic_roya_bird.png", 0.58f)
        // Black/white keep their OWN original R; only the orange tip
        // becomes gray and the background white (never derived from blue).
        // Black tile background is dark, so its facet takes the R from
        // its own *_bgwhite asset (same original R, white inside);
        // white tile is its own source like the colored tiles.
        listOf("black" to 0.35f, "white" to 0.82f).forEach { (name, factor) ->
            val bgWhite = "src/main/res/drawable-nodpi/ic_roya_${name}_bgwhite.png"
            val facetSource = if (name == "black") bgWhite else "src/main/res/drawable-nodpi/ic_roya_facet_$name.png"
            recolor("src/main/res/drawable-nodpi/ic_roya_facet_$name.png", null, factor, sourcePath = facetSource)
            recolor("../shared/src/commonMain/composeResources/drawable/ic_roya_facet_$name.png", null, factor, sourcePath = facetSource)
            recolor(bgWhite, null, factor)
            recolor("src/main/res/drawable-nodpi/ic_roya_${name}_bgwhite_fg.png", null, factor)
        }
    }
}
tasks.named("preBuild") { dependsOn(applyRoyaLogo) }
