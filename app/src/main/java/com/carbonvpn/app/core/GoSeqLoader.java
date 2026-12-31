package com.carbonvpn.app.core;

import android.util.Log;

import java.io.FileInputStream;

/**
 * Process-aware gomobile library loader (vc72 URnetwork crash fix).
 *
 * URnetwork and zedcore/libbox are both gomobile libraries: they share the
 * identical Java bridge class {@code go.Seq} and both native libraries
 * export {@code Java_go_Seq_*}. The stock {@code go.Seq} static initializer
 * always calls {@code System.loadLibrary("gojni")}, so in the isolated
 * {@code :urnetwork} process it loaded zedcore's Go runtime as well as
 * URnetwork's, and URnetwork refnums could be handed to the wrong runtime,
 * killing the process natively when the URnetwork page opened.
 *
 * At build time the {@code patchZedcoreSeq} Gradle task rewrites that one
 * call in {@code go.Seq.<clinit>} to {@link #load()}. Here the library is
 * chosen by process: {@code :urnetwork} loads only {@code liburnetwork.so},
 * every other process loads only {@code libgojni.so} exactly as before.
 * This class must never reference {@code go.*} or SDK classes, or it would
 * trigger the very class initialization it is called from.
 */
public final class GoSeqLoader {
    private GoSeqLoader() {
    }

    public static void load() {
        String process = processName();
        String library = process.endsWith(":urnetwork") ? "urnetwork" : "gojni";
        Log.d("Roya/URnetwork", "go.Seq loading lib" + library + ".so in process " + process);
        System.loadLibrary(library);
    }

    public static boolean isUrnetworkProcess() {
        return processName().endsWith(":urnetwork");
    }

    public static String processName() {
        try (FileInputStream in = new FileInputStream("/proc/self/cmdline")) {
            byte[] buffer = new byte[256];
            int read = in.read(buffer);
            if (read <= 0) return "";
            int end = 0;
            while (end < read && buffer[end] != 0) end++;
            return new String(buffer, 0, end, "UTF-8");
        } catch (Throwable ignored) {
            return "";
        }
    }
}
