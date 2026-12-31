# وابستگی‌های Roya VPN — vc68 (2.5.13.38)

بررسی از سورس vc68؛ بدون تغییر کد و بدون بیلد. وضعیت «فعال» یعنی کد/باینری واقعاً در پروژه هست، نه لزوماً تأیید اتصال روی گوشی؛ «بدون تست» یعنی اثبات گوشی ندارد.

## جدول اصلی
| نام | نوع | نسخه/شناسه | مسیر | وضعیت |
|---|---|---|---|---|
| URnetworkSdk.aar | AAR | 26,731,141 بایت؛ SHA-256 `308a8da1b5a2bd78d1f2dee59a4ebae3a9f9fd2359fb75fdeafa3f34c3a2e9eb`؛ .so: jni/arm64-v8a/liburnetwork.so | `app/libs/URnetworkSdk.aar` | فعال/بدون تست گوشی |
| zedcore.aar | AAR | 179,035,492 بایت؛ SHA-256 `766cddd208b696cebc17a10283b2fabe96cc17c3cde04e772fea9c73d811c443`؛ .so: jni/arm64-v8a/libgojni.so, jni/armeabi-v7a/libgojni.so, jni/x86/libgojni.so, jni/x86_64/libgojni.so | `app/libs/zedcore.aar` | فعال/بدون تست گوشی |
| libaether.so | SO | 19,508,984 بایت؛ SHA-256 `116ba398d5fd83fd…` | `app/src/main/jniLibs/arm64-v8a/libaether.so` | فعال |
| libconjure.so | SO | 14,987,960 بایت؛ SHA-256 `5afd76b41d6352de…` | `app/src/main/jniLibs/arm64-v8a/libconjure.so` | فعال |
| libgeph.so | SO | 26,298,992 بایت؛ SHA-256 `655267330ff20d0e…` | `app/src/main/jniLibs/arm64-v8a/libgeph.so` | فعال |
| libhev-socks5-tunnel.so | SO | 358,272 بایت؛ SHA-256 `3347892d4d0ec148…` | `app/src/main/jniLibs/arm64-v8a/libhev-socks5-tunnel.so` | فعال |
| liblantern.so | SO | 72,433,176 بایت؛ SHA-256 `0eb5f8a5fb7fc161…` | `app/src/main/jniLibs/arm64-v8a/liblantern.so` | فعال |
| libobfs4proxy.so | SO | 18,796,056 بایت؛ SHA-256 `158ff05b6aac80e5…` | `app/src/main/jniLibs/arm64-v8a/libobfs4proxy.so` | فعال |
| libopenconnect.so | SO | 3,739,120 بایت؛ SHA-256 `1307849ded78ad84…` | `app/src/main/jniLibs/arm64-v8a/libopenconnect.so` | فعال |
| libsnispoof.so | SO | 8,713,048 بایت؛ SHA-256 `7ede3de2419af02b…` | `app/src/main/jniLibs/arm64-v8a/libsnispoof.so` | فعال |
| libtor.so | SO | 9,460,272 بایت؛ SHA-256 `8527143c54cbe8fb…` | `app/src/main/jniLibs/arm64-v8a/libtor.so` | فعال |
| libxray.so | SO | 35,162,808 بایت؛ SHA-256 `30b11a1d92c17103…` | `app/src/main/jniLibs/arm64-v8a/libxray.so` | فعال |
| libzedscan.so | SO | 2,061,176 بایت؛ SHA-256 `7c74e8236685508d…` | `app/src/main/jniLibs/arm64-v8a/libzedscan.so` | فعال |
| libzedscan_cli.so | SO | 1,975,256 بایت؛ SHA-256 `a03fda6e8c0e96ff…` | `app/src/main/jniLibs/arm64-v8a/libzedscan_cli.so` | فعال |
| libzeptun-jni.so | SO | 267,112 بایت؛ SHA-256 `b50e5d7653ae44f4…` | `app/src/main/jniLibs/arm64-v8a/libzeptun-jni.so` | فعال |
| libzeptun.so | SO | 267,768 بایت؛ SHA-256 `14d7e1df0d2af7c1…` | `app/src/main/jniLibs/arm64-v8a/libzeptun.so` | فعال |
| libwg.so / libwg-go.so / libwg-quick.so | SO (ساخته‌شده از ماژول) | arm64-v8a | `amneziawg-tunnel/` (خروجی build) | فعال/بدون تست کامل |
| liburnetwork.so | SO داخل AAR | 84,849,608 بایت، arm64-v8a | `app/libs/URnetworkSdk.aar!/jni/arm64-v8a/` | فعال/بدون تست گوشی |
| libgojni.so | SO داخل AAR | arm64-v8a/armeabi-v7a/x86/x86_64 | `app/libs/zedcore.aar!/jni/` | فعال |
| Xray | SO+Kotlin | libxray.so | `app/src/main/jniLibs + shared/…/Xray*` | فعال |
| sing-box | فقط فرمت/واردکردن کانفیگ | — | `shared (پارس JSON/deeplink sing-box)` | استاب/بدون هسته |
| WireGuard | Kotlin+AWG ماژول | — | `amneziawg-tunnel + shared WireGuard*` | فعال/بدون تست کامل |
| AmneziaWG | ماژول بومی | NDK 27.2.12479018 | `amneziawg-tunnel/` | فعال/بدون تست کامل |
| URnetwork | SDK رسمی AAR | v2026.12.30 (گزارش vc68) | `app/libs/URnetworkSdk.aar + Urnetwork*` | فعال/بدون تست گوشی |
| Proton | API/SRP/WireGuard Kotlin | AndroidVPN_5.10.31.0 در vc68 | `shared/…/Proton.kt, ProtonPage.kt` | فعال/بدون تست (5003 روی گوشی) |
| Windscribe | API/WireGuard Kotlin | — | `shared/…/Windscribe*` | فعال/بدون تست (کپچا) |
| Mozilla/Foxhole | نشست رسمی+تونل | — | `shared/…/Mozilla*/Foxhole*` | فعال/تأییدشده روی گوشی |
| Cloudflare WARP/MASQUE | Kotlin+kwik QUIC | kwik 0.12.3 | `shared/…/Masque*/Warp*` | فعال/بدون تست ترافیک |
| Psiphon | Kotlin (CDN fronting) | — | `shared/…/Psiphon*` | فعال/تأییدشده تاریخی |
| Lantern | SO | liblantern.so | `app/src/main/jniLibs` | فعال/تأییدشده روی گوشی |
| Geph | SO | libgeph.so | `app/src/main/jniLibs` | فعال/تأییدشده روی گوشی |
| Tor/WebTunnel | SO | libtor.so, libobfs4proxy.so, libconjure.so | `app/src/main/jniLibs` | فعال/WebTunnel تأییدشده |
| Outline | فرمت ss:// | — | `shared (پارس Shadowsocks)` | فعال به‌عنوان کانفیگ، SDK جدا ندارد |
| OpenConnect | SO | libopenconnect.so | `app/src/main/jniLibs` | فعال/بدون تست |
| Aether | SO | libaether.so | `app/src/main/jniLibs` | فعال/بدون تست پایدار |
| Serverless/SNI/DNS | Xray profiles+SO | libsnispoof.so | `shared + jniLibs` | فعال/بدون تست کامل |
| hev-socks5-tunnel | SO | libhev-socks5-tunnel.so | `app/src/main/jniLibs` | فعال |
| zedscan/zeptun | SO | libzedscan*.so, libzeptun*.so | `app/src/main/jniLibs` | فعال/بدون تست |

## Gradle — پلاگین‌ها و نسخه‌ها (`gradle/libs.versions.toml`)

```toml
[versions]
agp = "9.3.2"
kotlin = "2.2.10"

composeBom = "2026.09.00"
material3Expressive = "1.5.0-beta01"

coreKtx = "1.19.0"
activityCompose = "1.13.0"
lifecycle = "2.11.0"
splashscreen = "1.2.0"
datastore = "1.2.1"
navigation3 = "1.1.7"

coroutines = "1.11.0"
serializationJson = "1.11.0"

graphicsShapes = "1.1.0"

coil = "3.6.0"

composeMultiplatform = "1.12.1"
material3Multiplatform = "1.12.0-alpha03"
materialKolor = "5.0.1"
lifecycleMultiplatform = "2.9.1"

reorderable = "3.1.0"

bouncycastle = "1.85.2"
libadb = "3.1.1"
conscrypt = "2.5.3"

junit = "4.13.2"
androidxJunit = "1.3.0"
espressoCore = "3.7.0"
testRunner = "1.7.0"
testRules = "1.7.0"
robolectric = "4.16.1"

[libraries]
androidx-camera-core = { module = "androidx.camera:camera-core", version = "1.5.3" }
androidx-camera-camera2 = { module = "androidx.camera:camera-camera2", version = "1.5.3" }
androidx-camera-lifecycle = { module = "androidx.camera:camera-lifecycle", version = "1.5.3" }
zxing-core = { module = "com.google.zxing:core", version = "3.5.3" }
snakeyaml-engine = { module = "org.snakeyaml:snakeyaml-engine", version = "2.10" }
compose-native-tray = { module = "io.github.kdroidfilter:composenativetray", version = "1.3.3" }
jna = { module = "net.java.dev.jna:jna", version = "5.19.1" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-compose-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
androidx-compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
androidx-compose-animation = { group = "androidx.compose.animation", name = "animation" }

androidx-compose-material3 = { group = "androidx.compose.material3", name = "material3", version.ref = "material3Expressive" }
androidx-compose-material3-adaptive-navigation-suite = { group = "androidx.compose.material3", name = "material3-adaptive-navigation-suite", version.ref = "material3Expressive" }
androidx-graphics-shapes = { group = "androidx.graphics", name = "graphics-shapes", version.ref = "graphicsShapes" }
coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
coil-svg = { group = "io.coil-kt.coil3", name = "coil-svg", version.ref = "coil" }

compose-runtime = { group = "org.jetbrains.compose.runtime", name = "runtime", version.ref = "composeMultiplatform" }
compose-foundation = { group = "org.jetbrains.compose.foundation", name = "foundation", version.ref = "composeMultiplatform" }
compose-ui = { group = "org.jetbrains.compose.ui", name = "ui", version.ref = "composeMultiplatform" }
compose-animation = { group = "org.jetbrains.compose.animation", name = "animation", version.ref = "composeMultiplatform" }
compose-components-resources = { group = "org.jetbrains.compose.components", name = "components-resources", version.ref = "composeMultiplatform" }
compose-material3-mp = { group = "org.jetbrains.compose.material3", name = "material3", version.ref = "material3Multiplatform" }
lifecycle-viewmodel-compose-mp = { group = "org.jetbrains.androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleMultiplatform" }
lifecycle-runtime-compose-mp = { group = "org.jetbrains.androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycleMultiplatform" }
kotlinx-coroutines-swing = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-swing", version.ref = "coroutines" }
material-kolor = { group = "com.materialkolor", name = "material-kolor", version.ref = "materialKolor" }
reorderable = { group = "sh.calvin.reorderable", name = "reorderable", version.ref = "reorderable" }
backdrop = { module = "io.github.kyant0:backdrop", version = "2.0.1" }
jsch = { group = "com.github.mwiede", name = "jsch", version = "2.27.7" }

androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-core-splashscreen = { group = "androidx.core", name = "core-splashscreen", version.ref = "splashscreen" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycle" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-lifecycle-service = { group = "androidx.lifecycle", name = "lifecycle-service", version.ref = "lifecycle" }

androidx-navigation3-runtime = { group = "androidx.navigation3", name = "navigation3-runtime", version.ref = "navigation3" }
androidx-navigation3-ui = { group = "androidx.navigation3", name = "navigation3-ui", version.ref = "navigation3" }

androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }

kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "serializationJson" }

libadb = { group = "com.github.MuntashirAkon", name = "libadb-android", version.ref = "libadb" }
conscrypt = { group = "org.conscrypt", name = "conscrypt-android", version.ref = "conscrypt" }
bouncycastle = { group = "org.bouncycastle", name = "bcprov-jdk18on", version.ref = "bouncycastle" }

junit = { group = "junit", name = "junit", version.ref = "junit" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }
robolectric = { group = "org.robolectric", name = "robolectric", version.ref = "robolectric" }
androidx-junit = { group = "androidx.test.ext", name = "junit", version.ref = "androidxJunit" }
androidx-espresso-core = { group = "androidx.test.espresso", name = "espresso-core", version.ref = "espressoCore" }
androidx-test-runner = { group = "androidx.test", name = "runner", version.ref = "testRunner" }
androidx-test-rules = { group = "androidx.test", name = "rules", version.ref = "testRules" }

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
android-library = { id = "com.android.library", version.ref = "agp" }
android-kmp-library = { id = "com.android.kotlin.multiplatform.library", version.ref = "agp" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-jvm = { id = "org.jetbrains.kotlin.jvm", version.ref = "kotlin" }
kotlin-multiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
compose-multiplatform = { id = "org.jetbrains.compose", version.ref = "composeMultiplatform" }
```

## Gradle — وابستگی‌های مستقیم ماژول‌ها

### `app/build.gradle.kts`
- پلاگین‌ها: `alias(libs.plugins.android.application)`, `alias(libs.plugins.kotlin.compose)`, `alias(libs.plugins.kotlin.serialization)`
- `implementation(project(":shared"))`
- `implementation(project(":carbon-engine"))`
- `implementation("com.squareup.okhttp3:okhttp:4.12.0")`
- `implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0")`
- `implementation("androidx.security:security-crypto:1.1.0")`
- `implementation("androidx.browser:browser:1.9.0")`
- `implementation("tech.kwik:kwik:0.12.3")`
- `implementation(platform(libs.androidx.compose.bom))`
- `implementation(libs.androidx.compose.ui)`
- `implementation(libs.androidx.compose.ui.graphics)`
- `implementation(libs.androidx.compose.ui.tooling.preview)`
- `implementation(libs.androidx.compose.animation)`
- `implementation(libs.androidx.compose.material3)`
- `implementation(libs.androidx.compose.material3.adaptive.navigation.suite)`
- `implementation(libs.androidx.graphics.shapes)`
- `implementation(libs.coil.compose)`
- `implementation(libs.coil.svg)`
- `implementation(libs.zxing.core)`
- `implementation(libs.androidx.camera.core)`
- `implementation(libs.androidx.camera.camera2)`
- `implementation(libs.androidx.camera.lifecycle)`
- `implementation(libs.androidx.core.ktx)`
- `implementation(libs.androidx.core.splashscreen)`
- `implementation(libs.androidx.activity.compose)`
- `implementation(libs.androidx.lifecycle.runtime.ktx)`
- `implementation(libs.androidx.lifecycle.runtime.compose)`
- `implementation(libs.androidx.lifecycle.viewmodel.compose)`
- `implementation(libs.androidx.lifecycle.service)`
- `implementation(libs.androidx.navigation3.runtime)`
- `implementation(libs.androidx.navigation3.ui)`
- `implementation(libs.androidx.datastore.preferences)`
- `implementation(libs.kotlinx.coroutines.android)`
- `implementation(libs.kotlinx.serialization.json)`
- `implementation(libs.bouncycastle)`
- `implementation(libs.libadb) { exclude(group = "org.bouncycastle") }`
- `implementation(libs.conscrypt)`
- `implementation(files("libs/zedcore.aar"))`
- `implementation(files(urnetworkAar).builtBy(renameUrnetworkLib))`
- `implementation(project(":amneziawg-tunnel"))`
- `debugImplementation(libs.androidx.compose.ui.tooling)`
- `debugImplementation(libs.androidx.compose.ui.test.manifest)`
- `testImplementation(libs.junit)`
- `testImplementation(libs.robolectric)`
- `testImplementation(libs.kotlinx.coroutines.test)`
- `testImplementation(platform(libs.androidx.compose.bom))`
- `testImplementation(libs.androidx.compose.ui.test.junit4)`
- `androidTestImplementation(platform(libs.androidx.compose.bom))`
- `androidTestImplementation(libs.androidx.junit)`
- `androidTestImplementation(libs.androidx.espresso.core)`
- `androidTestImplementation(libs.androidx.compose.ui.test.junit4)`
- `androidTestImplementation(libs.androidx.test.runner)`
- `androidTestImplementation(libs.androidx.test.rules)`

### `shared/build.gradle.kts`
- پلاگین‌ها: `alias(libs.plugins.kotlin.multiplatform)`, `alias(libs.plugins.android.kmp.library)`, `alias(libs.plugins.compose.multiplatform)`, `alias(libs.plugins.kotlin.compose)`, `alias(libs.plugins.kotlin.serialization)`
- `implementation(libs.bouncycastle)`
- `api(libs.jsch)`
- `implementation(libs.zxing.core)`
- `implementation(libs.snakeyaml.engine)`
- `implementation(libs.compose.runtime)`
- `implementation(libs.compose.foundation)`
- `implementation(libs.compose.ui)`
- `implementation(libs.compose.animation)`
- `implementation(libs.compose.components.resources)`
- `implementation(libs.compose.material3.mp)`
- `implementation(libs.material.kolor)`
- `implementation(libs.lifecycle.viewmodel.compose.mp)`
- `implementation(libs.lifecycle.runtime.compose.mp)`
- `implementation(libs.coil.compose)`
- `implementation(libs.coil.svg)`
- `implementation(libs.androidx.graphics.shapes)`
- `implementation(libs.kotlinx.serialization.json)`
- `implementation(libs.reorderable)`
- `implementation(libs.bouncycastle)`
- `implementation(libs.backdrop)`
- `implementation(libs.kotlinx.coroutines.android)`
- `implementation(libs.androidx.compose.material3)`
- `implementation(libs.androidx.activity.compose)`
- `implementation(compose.desktop.currentOs)`
- `implementation(libs.kotlinx.coroutines.swing)`
- `implementation(kotlin("test-junit"))`

### `carbon-engine/build.gradle.kts`
- پلاگین‌ها: `alias(libs.plugins.android.library)`
- `implementation(libs.kotlinx.coroutines.android)`

### `amneziawg-tunnel/build.gradle.kts`
- پلاگین‌ها: `id("com.android.library")`
- `implementation("androidx.annotation:annotation:1.9.1")`
- `implementation("androidx.collection:collection:1.5.0")`
- `compileOnly("com.google.code.findbugs:jsr305:3.0.2")`
- `testImplementation("junit:junit:4.13.2")`

### `desktop/build.gradle.kts`
- پلاگین‌ها: `alias(libs.plugins.kotlin.jvm)`, `alias(libs.plugins.compose.multiplatform)`, `alias(libs.plugins.kotlin.compose)`
- `implementation(project(":shared"))`
- `implementation(compose.desktop.currentOs)`
- `implementation(libs.compose.material3.mp)`
- `implementation(libs.compose.components.resources)`
- `implementation(libs.lifecycle.viewmodel.compose.mp)`
- `implementation(libs.lifecycle.runtime.compose.mp)`
- `implementation(libs.coil.compose)`
- `implementation(libs.coil.svg)`
- `implementation(libs.compose.native.tray)`
- `implementation(libs.jna)`
- `implementation(libs.kotlinx.coroutines.swing)`
- `implementation(libs.kotlinx.serialization.json)`
- `testImplementation(kotlin("test"))`
- `testImplementation("org.jetbrains.compose.ui:ui-test:${libs.versions.composeMultiplatform.get()}")`
- `testImplementation("org.junit.platform:junit-platform-launcher")`

### `build.gradle.kts`
- پلاگین‌ها: `alias(libs.plugins.android.application) apply false`, `alias(libs.plugins.android.library) apply false`, `alias(libs.plugins.android.kmp.library) apply false`, `alias(libs.plugins.kotlin.multiplatform) apply false`, `alias(libs.plugins.kotlin.jvm) apply false`, `alias(libs.plugins.kotlin.compose) apply false`, `alias(libs.plugins.kotlin.serialization) apply false`, `alias(libs.plugins.compose.multiplatform) apply false`

### `settings.gradle.kts`
- پلاگین‌ها: —

مخازن (`settings.gradle.kts`): google(), mavenCentral(), gradlePluginPortal(), maven JetBrains Compose dev، jitpack فقط برای `com.github.MuntashirAkon.*` (libadb). ماژول‌ها: `:app`, `:carbon-engine`, `:shared`, `:amneziawg-tunnel` (desktop در settings نیست).

## AAR/JAR
فقط دو AAR سورسی در `app/libs` هست (جدول اصلی)؛ JAR سورسی جدا در پروژه نیست (JARهای `build/` خروجی بیلدند). پکیج اصلی URnetworkSdk: `com.bringyour`؛ zedcore: هسته Go (libgojni) با classes.jar کوچک.

## .so و ABI
همه .soهای سورسی فقط `arm64-v8a` هستند (`app/src/main/jniLibs/arm64-v8a`)؛ zedcore.aar چهار ABI دارد (arm64-v8a, armeabi-v7a, x86, x86_64) ولی خروجی نهایی vc68 عملاً arm64 است. URnetworkSdk فقط arm64-v8a دارد.

## مجوزها و Intentهای بیرونی (`app/src/main/AndroidManifest.xml`)

- مجوزها: INTERNET, ACCESS_NETWORK_STATE, CHANGE_NETWORK_STATE, ACCESS_WIFI_STATE, FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, POST_PROMOTED_NOTIFICATIONS, QUERY_ALL_PACKAGES, CAMERA, WRITE_SECURE_SETTINGS (حفاظت‌شده). `<queries>` جدا ندارد؛ QUERY_ALL_PACKAGES برای لیست برنامه‌ها/پروکسی هر برنامه است.
- Intent بیرونی: ACTION_VIEW (مرورگر/لینک، tg://proxy، deeplink کانفیگ‌ها: carbon/zedsecure/v2rayng/hiddify/sing-box/clash/vless/vmess/trojan/ss/hysteria/wireguard/awg/socks/snispoof و فایل .zsx)، ACTION_SEND/SEND_MULTIPLE (اشتراک‌گذاری)، Settings (تنظیمات برنامه/اعلان/باتری/بی‌سیم/دستگاه/توسعه‌دهنده)، QS_TILE_PREFERENCES، BOOT_COMPLETED. ورود Google/Apple و دایلر ندارد.
- نام پکیج‌های دیگر در کد عمدتاً فهرست برنامه‌های ایرانی برای مسیریابی/استثنا و مرورگرها (Chrome/Brave/Edge/Samsung) برای بازکردن لینک است، نه وابستگی اجرایی.

## خلاصه
برنامه در عمل به هسته‌های بومی arm64 (Xray, Lantern, Geph, Tor, Aether, OpenConnect, SNI, hev, zedcore/libgojni, URnetwork SDK, AmneziaWG) و APIهای Kotlin (Proton, Windscribe, Mozilla/Foxhole, Psiphon, WARP/MASQUE) وابسته است. sing-box و Outline هسته/SDK جدا ندارند و فقط فرمت کانفیگ‌اند. تأیید گوشی فقط برای Lantern, Geph, Psiphon, WebTunnel و Mozilla ثبت شده؛ بقیه فعالِ بدون تست یا نیمه‌کاره‌اند و نباید «وصل می‌شود» اعلام شوند.

## vc104 Mihomo

| libmihomo.so | SO رسمی MetaCubeX Mihomo v1.19.36 arm64 Android، GPL-3.0، بدون تغییر؛ asset SHA-256 `940699606b2e00110db6190615cac44201b7bc58ad3dac9bf5e0466a112782e2` | CI از release رسمی می‌گیرد و در `app/src/main/jniLibs/arm64-v8a/libmihomo.so` می‌گذارد | کد هست ولی تست/اتصال ندارد |

## vc105 Proton ProTUN / Stealth

| me.proton.vpn:vpn-core-internal:6.0.2-1.0.64 | AAR رسمی Proton از Maven Central، GPL-3.0؛ SHA-256 `1e1e02f8b80c8544c639d3589bae7f650ff1db82a99bad1e1dc8029943c38b3f` | `app/build.gradle.kts` | کد هست ولی تست/اتصال ندارد |
| me.proton.vpn:android-vpn-rust:1.0.64 | وابستگی رسمی ProTUN، GPL-3.0؛ SHA-256 `d760e1f4c95e90fa13c4b54120247237cfc0cd32328581599d3f11fda3690f6b`؛ کتابخانه بومی APK `libandroidvpnrust.so` است و libpvpnclient/ProTUN داخل آن است | transitive از vpn-core-internal | کد هست ولی تست/اتصال ندارد |
| JNA 5.16.0 / AndroidX Work 2.9.1 | وابستگی‌های transitive رسمی Proton | Maven Central | کد هست ولی تست/اتصال ندارد |
