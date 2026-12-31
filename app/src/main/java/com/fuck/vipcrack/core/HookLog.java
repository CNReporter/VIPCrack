package com.fuck.vipcrack.core;

import android.util.Log;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.fuck.vipcrack.core.compat.XposedBridge;

/**
 * Unified logging for all VIPCrack modules.
 *
 * <p>Output is mirrored to Logcat and the LSPosed log. High-frequency hook
 * callbacks use {@link #limited(String, String, String)} to avoid flooding the
 * log buffer.</p>
 */
public final class HookLog {

    private static final String TAG = "VIPCrack";
    private static final int MAX_REPEATS = 6;

    private static final ConcurrentHashMap<String, AtomicInteger> COUNTERS =
            new ConcurrentHashMap<String, AtomicInteger>();
    private static final Set<String> ONCE_KEYS =
            Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    private HookLog() {
    }

    public static void info(String scope, String message) {
        String line = "[" + scope + "] " + message;
        try {
            Log.i(TAG, line);
        } catch (Throwable ignored) {
            // Logcat may be unavailable in some early-boot or isolated processes.
        }
        try {
            XposedBridge.log(TAG + ": " + line);
        } catch (Throwable ignored) {
            // Never let diagnostics break a hook.
        }
    }

    public static void once(String scope, String key, String message) {
        if (ONCE_KEYS.add(scope + ':' + key)) {
            info(scope, message);
        }
    }

    public static void limited(String scope, String key, String message) {
        String counterKey = scope + ':' + key;
        AtomicInteger counter = COUNTERS.get(counterKey);
        if (counter == null) {
            AtomicInteger created = new AtomicInteger();
            AtomicInteger previous = COUNTERS.putIfAbsent(counterKey, created);
            counter = previous != null ? previous : created;
        }
        if (counter.incrementAndGet() <= MAX_REPEATS) {
            info(scope, message);
        }
    }

    public static void error(String scope, String action, Throwable error) {
        String line = "[" + scope + "] " + action + ": " + error;
        try {
            Log.e(TAG, line, error);
        } catch (Throwable ignored) {
            // See info().
        }
        try {
            XposedBridge.log(TAG + ": " + line);
        } catch (Throwable ignored) {
            // See info().
        }
    }
}
