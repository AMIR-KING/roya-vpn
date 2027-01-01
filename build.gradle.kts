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
val capturedErrors = java.util.Collections.synchronizedList(mutableListOf<String>())
val captureListener = org.gradle.internal.logging.events.OutputEventListener { event ->
    val msg = (event as? org.gradle.internal.logging.events.LogEvent)?.message ?: ""
    if (msg.contains(".kt") && (msg.contains("error") || msg.contains("e:") || msg.contains("Unresolved") || msg.contains("unresolved"))) {
        capturedErrors.add(msg.replace("\n", " | ").take(600))
    }
}
runCatching { logging.addStandardOutputListener(captureListener) }
runCatching { logging.addStandardErrorListener(captureListener) }
allprojects {
    runCatching { logging.addStandardOutputListener(captureListener) }
    runCatching { logging.addStandardErrorListener(captureListener) }
}
gradle.buildFinished {
    capturedErrors.distinct().take(25).forEach {
        println("::error title=KOTLIN::" + it)
    }
    failure?.let {
        var msg = it.message ?: ""
        var cause = it.cause
        while (cause != null) { msg += " | CAUSE: " + (cause.message ?: cause.toString()); cause = cause.cause }
        println("::error title=BUILDFAIL::" + msg.replace("\n", " | ").take(3000))
    }
}
