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
        val sw = java.io.StringWriter()
        it.printStackTrace(java.io.PrintWriter(sw))
        sw.toString().lines().filter { l -> l.contains(".kt") }.take(25).forEach { l ->
            println("::error title=STACK::" + l.trim().take(500))
        }
        runCatching {
            val home = java.io.File(System.getProperty("user.home"), ".gradle")
            val found = mutableListOf<String>()
            home.walkTopDown().maxDepth(6).filter { it.isFile && it.length() in 1..20_000_000 && (it.name.endsWith(".log") || it.name.endsWith(".out.log")) }
                .forEach { f ->
                    runCatching {
                        f.readLines().filter { l -> l.contains("e: file:") || l.contains(".kt:") && l.contains("error") }
                            .forEach { l -> found.add(l.trim().take(500)) }
                    }
                }
            found.distinct().take(25).forEach { l -> println("::error title=KOTLIN::" + l) }
        }
    }
}
