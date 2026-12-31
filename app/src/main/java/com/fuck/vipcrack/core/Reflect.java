package com.fuck.vipcrack.core;

import java.lang.reflect.Method;

/** Small reflection helpers shared by the hook modules. */
public final class Reflect {

    private Reflect() {
    }

    public static Class<?> findClass(ClassLoader classLoader, String name) {
        try {
            return Class.forName(name, false, classLoader);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static Method declaredMethod(Class<?> type, String name, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Method method = type.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method;
    }

    public static boolean hasDeclaredMethod(Class<?> type, String name, Class<?>... parameterTypes) {
        try {
            type.getDeclaredMethod(name, parameterTypes);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String describe(Class<?> type) {
        if (type == null) {
            return "NOT FOUND";
        }
        return type.getName() + "@" + type.getClassLoader();
    }
}
