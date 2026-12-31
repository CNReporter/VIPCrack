package com.fuck.vipcrack.core.compat;

import java.lang.reflect.Method;

/** Small reflection/hook lookup subset used by the adapters. */
public final class XposedHelpers {

    private XposedHelpers() {
    }

    public static Method findMethodExact(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            Method method = type.getDeclaredMethod(name, parameterTypes);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException error) {
            NoSuchMethodError missing = new NoSuchMethodError(
                    type.getName() + "#" + name + "(" + parameterTypes.length + " params)");
            missing.initCause(error);
            throw missing;
        }
    }

    public static Method findAndHookMethod(Class<?> type, String name,
                                           Object... parameterTypesAndCallback) {
        if (parameterTypesAndCallback == null || parameterTypesAndCallback.length == 0
                || !(parameterTypesAndCallback[parameterTypesAndCallback.length - 1]
                instanceof XC_MethodHook)) {
            throw new IllegalArgumentException("Last argument must be an XC_MethodHook");
        }
        int parameterCount = parameterTypesAndCallback.length - 1;
        Class<?>[] parameterTypes = new Class<?>[parameterCount];
        for (int index = 0; index < parameterCount; index++) {
            parameterTypes[index] = resolveType(parameterTypesAndCallback[index]);
        }
        XC_MethodHook callback = (XC_MethodHook) parameterTypesAndCallback[parameterCount];
        Method method = findMethodExact(type, name, parameterTypes);
        XposedBridge.hookMethod(method, callback);
        return method;
    }

    private static Class<?> resolveType(Object value) {
        if (value instanceof Class) {
            return (Class<?>) value;
        }
        if ("int".equals(value)) {
            return int.class;
        }
        if ("long".equals(value)) {
            return long.class;
        }
        if ("boolean".equals(value)) {
            return boolean.class;
        }
        if ("byte".equals(value)) {
            return byte.class;
        }
        if ("short".equals(value)) {
            return short.class;
        }
        if ("char".equals(value)) {
            return char.class;
        }
        if ("float".equals(value)) {
            return float.class;
        }
        if ("double".equals(value)) {
            return double.class;
        }
        if ("void".equals(value)) {
            return void.class;
        }
        throw new IllegalArgumentException("Unsupported parameter type: " + value);
    }
}
