package com.carbonvpn.app.core

import android.content.Context
import java.io.File

/**
 * vc165: every engine core is bundled inside the base APK again.
 *
 * The vc163 downloadable split "core packs" are deleted completely:
 * no RoyaCore split APKs, no PackageInstaller split sessions, no
 * core-manifest download. Amir's phone showed a Play Protect security
 * scan from vc163 on, while vc162 (all cores bundled) installed with
 * no scan; vc165 restores the vc162 structure while keeping arm64
 * under 200MB (geo data downloads on demand, facet icons resampled).
 * This object only resolves a bundled native library file.
 */
object BundledCores {
    /** Exact Persian blocker when a core is absent for this ABI. */
    fun missingMessage(lib: String): String =
        "هسته $lib برای معماری گوشی تو داخل برنامه نیست."

    /** Real bundled library/executable file, or null when this ABI
     * does not ship that core (its card is hidden on such devices). */
    fun file(context: Context, lib: String): File? {
        val dir = context.applicationInfo.nativeLibraryDir ?: return null
        val f = File(dir, lib)
        return if (f.isFile && f.length() > 0) f else null
    }

    fun requireFile(context: Context, lib: String): File =
        file(context, lib) ?: throw IllegalStateException(missingMessage(lib))

    /** Load a bundled JNI library. */
    fun loadLibrary(context: Context, name: String) {
        try {
            System.loadLibrary(name)
            return
        } catch (_: UnsatisfiedLinkError) {
        }
        val f = file(context, "lib$name.so")
        if (f != null) {
            System.load(f.absolutePath)
            return
        }
        throw UnsatisfiedLinkError(missingMessage("lib$name.so"))
    }
}
