plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
gradle.buildFinished {
    failure?.let {
        var msg = it.message ?: ""
        var cause = it.cause
        while (cause != null) { msg += " | CAUSE: " + (cause.message ?: cause.toString()); cause = cause.cause }
        println("::error title=BUILDFAIL::" + msg.replace("\n", " | ").take(3000))
    }
}
