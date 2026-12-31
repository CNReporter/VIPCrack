package com.fuck.vipcrack.core.compat;

import android.util.Log;

import io.github.libxposed.api.XposedInterface;

/**
 * Bridges the module's compatibility helpers to the libxposed API 102 instance
 * owned by the module entry point.
 */
public final class XposedFramework {

    private static volatile XposedInterface sFramework;

    private XposedFramework() {
    }

    public static void attach(XposedInterface framework) {
        if (framework == null) {
            throw new IllegalArgumentException("framework == null");
        }
        sFramework = framework;
    }

    static XposedInterface require() {
        XposedInterface framework = sFramework;
        if (framework == null) {
            throw new IllegalStateException("libxposed framework is not attached");
        }
        return framework;
    }

    static void log(String message) {
        XposedInterface framework = sFramework;
        if (framework == null) {
            return;
        }
        try {
            framework.log(Log.INFO, "VIPCrack", message);
        } catch (Throwable ignored) {
            // Diagnostics must never break a hook.
        }
    }
}
