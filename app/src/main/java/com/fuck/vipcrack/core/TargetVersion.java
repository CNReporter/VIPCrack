package com.fuck.vipcrack.core;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import java.lang.reflect.Method;

/**
 * Compares the running target app against the version an adapter was verified
 * against and logs the result once. A mismatch is reported but never blocks
 * hook installation: minor target updates often keep the same hooks working.
 */
public final class TargetVersion {

    private TargetVersion() {
    }

    /**
     * @param expectedCode  required versionCode, or {@code <= 0} to match any code
     * @param expectedNames accepted versionName values; empty matches any version
     *                      (diagnostic logging only)
     */
    public static void check(String scope, String packageName, long expectedCode,
                             String... expectedNames) {
        try {
            final PackageInfo info = packageInfo(packageName);
            if (info == null) {
                HookLog.once(scope, "target-version",
                        "unable to read target version of " + packageName);
                return;
            }
            final String actualName = info.versionName == null ? "?" : info.versionName;
            final long actualCode = code(info);
            if (matches(expectedCode, expectedNames, actualName, actualCode)) {
                HookLog.once(scope, "target-version", "target " + packageName
                        + " version " + actualName + " (" + actualCode + ")");
            } else {
                HookLog.once(scope, "target-version", "target version mismatch: expected "
                        + describe(expectedCode, expectedNames) + ", actual " + actualName
                        + " (" + actualCode + "); hooks still installed");
            }
        } catch (Throwable error) {
            HookLog.once(scope, "target-version",
                    "unable to read target version of " + packageName + ": " + error);
        }
    }

    static boolean matches(long expectedCode, String[] expectedNames,
                           String actualName, long actualCode) {
        if (expectedNames == null || expectedNames.length == 0) {
            return expectedCode <= 0;
        }
        boolean nameOk = false;
        for (String expected : expectedNames) {
            if (expected != null && expected.equals(actualName)) {
                nameOk = true;
                break;
            }
        }
        return nameOk && (expectedCode <= 0 || expectedCode == actualCode);
    }

    static String describe(long expectedCode, String... expectedNames) {
        if (expectedNames == null || expectedNames.length == 0) {
            return expectedCode > 0 ? String.valueOf(expectedCode) : "any";
        }
        StringBuilder out = new StringBuilder();
        for (String name : expectedNames) {
            if (out.length() > 0) {
                out.append(" / ");
            }
            out.append(name);
        }
        if (expectedCode > 0) {
            out.append(" (").append(expectedCode).append(')');
        }
        return out.toString();
    }

    @SuppressWarnings("deprecation")
    private static PackageInfo packageInfo(String packageName) throws Exception {
        final Class<?> activityThread = Class.forName("android.app.ActivityThread");
        final Object thread = activityThread.getDeclaredMethod("currentActivityThread").invoke(null);
        if (thread == null) {
            return null;
        }
        final Method getPackageManager = activityThread.getDeclaredMethod("getPackageManager");
        getPackageManager.setAccessible(true);
        final PackageManager manager = (PackageManager) getPackageManager.invoke(thread);
        return manager == null ? null : manager.getPackageInfo(packageName, 0);
    }

    @SuppressWarnings("deprecation")
    private static long code(PackageInfo info) {
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }
}
