package com.fuck.vipcrack.core.compat;

import java.lang.reflect.Executable;
import java.lang.reflect.Member;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface;

/** Minimal replacement for the legacy bridge, backed only by libxposed API 102. */
public final class XposedBridge {

    private XposedBridge() {
    }

    public static void hookMethod(Member method, XC_MethodHook callback) {
        if (!(method instanceof Executable)) {
            throw new IllegalArgumentException("Not an executable: " + method);
        }
        if (callback == null) {
            throw new IllegalArgumentException("callback == null");
        }
        XposedFramework.require()
                .hook((Executable) method)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept(callback);
    }

    public static void hookAllMethods(Class<?> type, String methodName, XC_MethodHook callback) {
        for (Method method : type.getDeclaredMethods()) {
            if (method.getName().equals(methodName)) {
                hookMethod(method, callback);
            }
        }
    }

    public static void log(String message) {
        XposedFramework.log(message);
    }
}
