package com.fuck.vipcrack.module;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.widget.TextView;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.Reflect;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.WeakHashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * NewHook (com.Lwely.vip) membership patch for LSPosed.
 *
 * <p>Two processes are involved:</p>
 * <ul>
 *   <li>{@code com.Lwely.vip}: the NewHook manager itself. License hooks are
 *   installed directly and the membership card UI is updated.</li>
 *   <li>{@code com.njh.biubiu}: the target app that hosts NewHook as an embedded
 *   libxposed module. Its classes live in a separate class loader, so the
 *   loader is captured and license hooks are installed into that loader.</li>
 * </ul>
 *
 * <p>Runtime class names are the original obfuscated DEX names. The obfuscator
 * renames classes between releases, so every hook accepts both generations and
 * is installed only on the class that actually exists.</p>
 */
public final class NewHookPatcher {

    public static final String MODULE_PACKAGE = "com.Lwely.vip";
    public static final String TARGET_PACKAGE = "com.njh.biubiu";

    private static final String SCOPE = "NewHook";

    private static volatile String[] sVipTexts;
    private static final Object LOADER_LOCK = new Object();
    private static final WeakHashMap<ClassLoader, Boolean> CAPTURED_LOADERS =
            new WeakHashMap<ClassLoader, Boolean>();
    private static final ThreadLocal<Boolean> INSTALLING = new ThreadLocal<Boolean>();

    private NewHookPatcher() {
    }

    public static void install(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if (loadPackageParam == null || loadPackageParam.packageName == null) {
            return;
        }
        final String packageName = loadPackageParam.packageName;
        HookLog.info(SCOPE, "========== load package=" + packageName
                + " process=" + loadPackageParam.processName
                + " classLoader=" + loadPackageParam.classLoader);
        if (TARGET_PACKAGE.equals(packageName)) {
            installLoaderCapture(loadPackageParam.classLoader, packageName);
            return;
        }
        if (!MODULE_PACKAGE.equals(packageName)) {
            return;
        }
        try {
            installLicenseHooks(loadPackageParam.classLoader, packageName);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "installLicenseHooks failed", error);
        }
        try {
            installMineUi(loadPackageParam.classLoader);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "installMineUi failed", error);
        }
    }

    // ------------------------------------------------------------------
    // License / gate hooks
    // ------------------------------------------------------------------

    /**
     * LSPosed loads libxposed modules into an in-memory module class loader.
     * NewHook's classes are not visible from the host app's PathClassLoader.
     * Watch class loads in the host process, capture NewHook's own loader, and
     * install hooks on the real classes there.
     */
    private static void installLoaderCapture(final ClassLoader appLoader, final String packageName) {
        XC_MethodHook watcher = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    if (param.args == null || param.args.length < 1) {
                        return;
                    }
                    Object firstArg = param.args[0];
                    if (!(firstArg instanceof String)) {
                        return;
                    }
                    String name = (String) firstArg;
                    if (!name.startsWith("com.Lwely.vip.")) {
                        return;
                    }
                    Object result = param.getResult();
                    if (!(result instanceof Class)) {
                        return;
                    }
                    ClassLoader loader = ((Class<?>) result).getClassLoader();
                    if (loader == null || loader == appLoader
                            || loader == NewHookPatcher.class.getClassLoader()) {
                        return;
                    }
                    synchronized (LOADER_LOCK) {
                        if (CAPTURED_LOADERS.containsKey(loader)) {
                            return;
                        }
                        CAPTURED_LOADERS.put(loader, Boolean.TRUE);
                    }
                    HookLog.info(SCOPE, "[" + packageName + "] captured NewHook module loader "
                            + loader + " via " + name);
                    if (Boolean.TRUE.equals(INSTALLING.get())) {
                        return;
                    }
                    INSTALLING.set(Boolean.TRUE);
                    try {
                        installLicenseHooks(loader, packageName);
                    } catch (Throwable error) {
                        HookLog.error(SCOPE, "[" + packageName
                                + "] installLicenseHooks(module loader) failed", error);
                    } finally {
                        INSTALLING.remove();
                    }
                } catch (Throwable error) {
                    HookLog.error(SCOPE, "[" + packageName + "] loader watcher error", error);
                }
            }
        };
        try {
            XposedBridge.hookAllMethods(ClassLoader.class, "loadClass", watcher);
            HookLog.info(SCOPE, "[" + packageName + "] ClassLoader.loadClass watcher installed, self="
                    + NewHookPatcher.class.getClassLoader());
        } catch (Throwable error) {
            HookLog.error(SCOPE, "[" + packageName + "] cannot install loader watcher", error);
        }
    }

    private static void installLicenseHooks(ClassLoader classLoader, String packageName) {
        Class<?> nativeState = Reflect.findClass(classLoader, "com.Lwely.vip.OoOooO0O");
        HookLog.info(SCOPE, "[" + packageName + "] com.Lwely.vip.OoOooO0O -> "
                + Reflect.describe(nativeState));
        if (nativeState != null) {
            try {
                XposedHelpers.findAndHookMethod(nativeState, "OOOO", int.class, long.class,
                        int.class, long.class, new XC_MethodReplacement() {
                            @Override
                            protected Object replaceHookedMethod(MethodHookParam param) {
                                int query = ((Integer) param.args[0]).intValue();
                                long first = ((Long) param.args[1]).longValue();
                                int second = ((Integer) param.args[2]).intValue();
                                long third = ((Long) param.args[3]).longValue();
                                int result = fakeLicenseState(query, second);
                                HookLog.limited(SCOPE, "license-state",
                                        "OoOooO0O.OOOO(" + query + "," + first + ","
                                                + second + "," + third + ") -> " + result);
                                return Integer.valueOf(result);
                            }
                        });
                HookLog.info(SCOPE, "[" + packageName + "] hooked OoOooO0O.OOOO(IJIJ)I");
            } catch (Throwable error) {
                HookLog.error(SCOPE, "[" + packageName + "] hook OOOO failed", error);
            }
            try {
                XposedHelpers.findAndHookMethod(nativeState, "OOoo", new XC_MethodReplacement() {
                    @Override
                    protected Object replaceHookedMethod(MethodHookParam param) {
                        HookLog.limited(SCOPE, "crash-trap",
                                "OoOooO0O.OOoo() crash-trap suppressed");
                        return null;
                    }
                });
                HookLog.info(SCOPE, "[" + packageName + "] hooked OoOooO0O.OOoo()V (no-op)");
            } catch (Throwable error) {
                HookLog.error(SCOPE, "[" + packageName + "] hook OOoo failed", error);
            }
            try {
                XposedHelpers.findAndHookMethod(nativeState, "OOOo", new XC_MethodReplacement() {
                    @Override
                    protected Object replaceHookedMethod(MethodHookParam param) {
                        return Boolean.TRUE;
                    }
                });
                HookLog.info(SCOPE, "[" + packageName + "] hooked OoOooO0O.OOOo()Z -> true");
            } catch (Throwable error) {
                HookLog.error(SCOPE, "[" + packageName + "] hook OOOo failed", error);
            }
        }

        Class<?> moduleBase = findModuleBase(classLoader, packageName);
        HookLog.info(SCOPE, "[" + packageName + "] module base -> " + Reflect.describe(moduleBase));
        for (String gateName : new String[]{"oOo0OoO", "oOo0Ooo"}) {
            Class<?> gate = Reflect.findClass(classLoader, gateName);
            HookLog.info(SCOPE, "[" + packageName + "] " + gateName + " -> " + Reflect.describe(gate));
            if (gate == null) {
                continue;
            }
            // 3.1.8 keeps the old name around as a decoy without any gate
            // methods; do not try to hook it.
            if (!Reflect.hasDeclaredMethod(gate, "isVip")
                    || !Reflect.hasDeclaredMethod(gate, "isLifeTimeVip")) {
                HookLog.info(SCOPE, "[" + packageName + "] " + gateName
                        + " is not the authorization gate, skipped");
                continue;
            }
            hookBoolConstant(gate, "isVip", null, Boolean.FALSE, packageName);
            hookBoolConstant(gate, "isLifeTimeVip", null, Boolean.FALSE, packageName);
            try {
                XposedHelpers.findAndHookMethod(gate, "OOoo", boolean.class,
                        new XC_MethodReplacement() {
                            @Override
                            protected Object replaceHookedMethod(MethodHookParam param) {
                                HookLog.limited(SCOPE, "gate-ignore:" + clsName(param),
                                        clsName(param) + ".OOoo(" + param.args[0] + ") suppressed");
                                return null;
                            }
                        });
                HookLog.info(SCOPE, "[" + packageName + "] hooked " + gateName + ".OOoo(Z)V (no-op)");
            } catch (Throwable error) {
                HookLog.error(SCOPE, "[" + packageName + "] hook " + gateName + ".OOoo failed", error);
            }
            // OOOo(OOOoo00O) is only needed in the hooked target process (the
            // module entry gate). Its parameter type is the libxposed module base
            // class, which is not loadable from NewHook's own process. Never
            // enumerate getDeclaredMethods() here: ART resolves every signature,
            // including that missing class.
            if (moduleBase != null) {
                hookBoolConstant(gate, "OOOo", moduleBase, Boolean.FALSE, packageName);
            }
        }
        if (moduleBase != null) {
            installReadyBypass(moduleBase, packageName);
        }

        Class<?> environment = Reflect.findClass(classLoader, "Ooo00Oo");
        HookLog.info(SCOPE, "[" + packageName + "] Ooo00Oo -> " + Reflect.describe(environment));
        if (environment != null) {
            hookBoolConstant(environment, "OOOO", null, Boolean.FALSE, packageName);
        }
    }

    /** Mirrors the native state machine values that mean "licensed" to Java. */
    // Package-private: covered directly by NewHookPolicyTest.
    static int fakeLicenseState(int query, int subCommand) {
        if (query == 3) {
            switch (subCommand) {
                case 0:
                    return 45;
                case 1:
                    return 122;
                case 2:
                    return 19;
                case 3:
                    return 81;
                default:
                    return 0;
            }
        }
        if (query == 1) {
            return 1;
        }
        // Query 2 is the native state-machine gate: a non-zero answer makes the
        // Java layer continue to its online refresh branch instead of forcing
        // the cached "not entitled" result.
        if (query == 2) {
            return 2;
        }
        if (query == 0) {
            return 1;
        }
        return 0;
    }

    /**
     * The entry gate is heavily flow-obfuscated and mixes timing/opaque
     * predicates beyond the license state machine. Skip it and forward
     * onPackageReady(param) directly to the concrete module's OOOO(param),
     * where the real feature hooks are installed.
     */
    private static void installReadyBypass(final Class<?> moduleBase, final String packageName) {
        try {
            Method readyMethod = null;
            for (Method method : moduleBase.getDeclaredMethods()) {
                if ("onPackageReady".equals(method.getName())
                        && method.getParameterTypes().length == 1) {
                    readyMethod = method;
                    break;
                }
            }
            if (readyMethod == null) {
                HookLog.info(SCOPE, "[" + packageName + "] onPackageReady method NOT FOUND on "
                        + moduleBase.getName());
                return;
            }
            final Class<?> readyClass = readyMethod.getParameterTypes()[0];
            final Method enterMethod = XposedHelpers.findMethodExact(moduleBase, "OOOO", readyClass);
            XposedBridge.hookMethod(readyMethod, new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) {
                    Object module = param.thisObject;
                    String moduleName = module == null ? "null" : module.getClass().getName();
                    try {
                        enterMethod.invoke(module, param.args[0]);
                    } catch (Throwable error) {
                        Throwable cause = error.getCause();
                        HookLog.error(SCOPE, "BYPASS onPackageReady(" + moduleName
                                + ") -> OOOO threw " + error
                                + (cause == null ? "" : " cause=" + cause), error);
                    }
                    return null;
                }
            });
            HookLog.info(SCOPE, "[" + packageName + "] hooked " + readyMethod
                    + " -> direct OOOO(param)");
        } catch (Throwable error) {
            HookLog.error(SCOPE, "[" + packageName + "] hook onPackageReady failed", error);
        }
    }

    /**
     * Picks the class that really is the module entry point. 3.1.8 ships both
     * OOOoo00o (the libxposed base) and an unrelated class under the old
     * OOOoo00O name, so choose by behaviour (has onPackageReady), not by order.
     */
    private static Class<?> findModuleBase(ClassLoader classLoader, String packageName) {
        for (String name : new String[]{"OOOoo00o", "OOOoo00O"}) {
            Class<?> candidate = Reflect.findClass(classLoader, name);
            if (candidate == null) {
                continue;
            }
            try {
                for (Method method : candidate.getDeclaredMethods()) {
                    if ("onPackageReady".equals(method.getName())
                            && method.getParameterTypes().length == 1) {
                        return candidate;
                    }
                }
            } catch (Throwable error) {
                HookLog.error(SCOPE, "[" + packageName + "] inspecting " + name + " failed", error);
            }
        }
        return null;
    }

    private static void hookBoolConstant(Class<?> type, String name, Class<?> parameterType,
                                         final Boolean value, final String packageName) {
        try {
            if (parameterType == null) {
                XposedHelpers.findAndHookMethod(type, name, new XC_MethodReplacement() {
                    @Override
                    protected Object replaceHookedMethod(MethodHookParam param) {
                        HookLog.limited(SCOPE, "constant:" + clsName(param) + "." + name,
                                clsName(param) + "." + methodName(param) + "() -> " + value);
                        return value;
                    }
                });
            } else {
                XposedHelpers.findAndHookMethod(type, name, parameterType,
                        new XC_MethodReplacement() {
                            @Override
                            protected Object replaceHookedMethod(MethodHookParam param) {
                                HookLog.limited(SCOPE, "constant:" + clsName(param) + "." + name,
                                        clsName(param) + "." + methodName(param) + "(...) -> " + value);
                                return value;
                            }
                        });
            }
            HookLog.info(SCOPE, "[" + packageName + "] hooked " + type.getName() + "." + name
                    + " -> " + value);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "[" + packageName + "] hook " + type.getName() + "." + name
                    + " failed", error);
        }
    }

    private static String clsName(XC_MethodHook.MethodHookParam param) {
        try {
            return param.method.getDeclaringClass().getSimpleName();
        } catch (Throwable ignored) {
            return "?";
        }
    }

    private static String methodName(XC_MethodHook.MethodHookParam param) {
        try {
            return param.method.getName();
        } catch (Throwable ignored) {
            return "?";
        }
    }

    // ------------------------------------------------------------------
    // Membership card UI in the NewHook manager process
    // ------------------------------------------------------------------

    private static void installMineUi(ClassLoader classLoader) {
        Class<?> runnableClass = null;
        for (String candidate : new String[]{"oO0000o", "oO0000O"}) {
            Class<?> type = Reflect.findClass(classLoader, candidate);
            HookLog.info(SCOPE, "UI candidate " + candidate + " -> " + Reflect.describe(type));
            if (type == null) {
                continue;
            }
            try {
                // 3.1.8 still has a class named oO0000O, but it is now an
                // OnClickListener. Only the class carrying run()V is the card updater.
                Method run = type.getDeclaredMethod("run");
                if (Modifier.isStatic(run.getModifiers())
                        || run.getReturnType() != void.class
                        || run.getParameterTypes().length != 0) {
                    continue;
                }
            } catch (Throwable notIt) {
                continue;
            }
            runnableClass = type;
            break;
        }
        if (runnableClass == null) {
            HookLog.info(SCOPE, "UI runnable NOT FOUND");
            return;
        }
        final String rawName = runnableClass.getName();
        XposedHelpers.findAndHookMethod(runnableClass, "run", new XC_MethodReplacement() {
            @Override
            protected Object replaceHookedMethod(MethodHookParam param) {
                try {
                    Object self = param.thisObject;
                    Activity activity = findActivity(self, 0);
                    HookLog.limited(SCOPE, "ui-run", "UI run() intercepted, activity=" + activity);
                    if (activity == null) {
                        return null;
                    }
                    String[] texts = getVipTexts();
                    setText(activity, "mine_vip_wm", texts[0]);
                    setText(activity, "mine_vip_title", texts[1]);
                    setText(activity, "mine_vip_sub", texts[2]);
                } catch (Throwable error) {
                    HookLog.error(SCOPE, "UI replace error", error);
                }
                return null;
            }
        });
        HookLog.info(SCOPE, "hooked " + rawName + ".run() -> permanent membership card");
    }

    private static String[] getVipTexts() {
        // 3.1.8 changed the string decoder, so the old ciphertext no longer maps
        // to readable text. Use literal UI copy; javac stores it as UTF-8 in
        // DEX and TextView.setText accepts it directly.
        String[] cached = sVipTexts;
        if (cached != null) {
            return cached;
        }
        String[] created = new String[]{"永久会员", "永久有效 · 已解锁全部功能", "永久有效"};
        sVipTexts = created;
        return created;
    }

    @SuppressLint("DiscouragedApi")
    private static void setText(Activity activity, String idName, String text) {
        try {
            // View ids are owned by the target APK and are deliberately looked
            // up by name: they are not part of this module's R class.
            int id = activity.getResources().getIdentifier(idName, "id", activity.getPackageName());
            TextView view = id == 0 ? null : (TextView) activity.findViewById(id);
            HookLog.limited(SCOPE, "set-text:" + idName,
                    "setText " + idName + " id=" + id + " view=" + view + " text=" + text);
            if (view != null) {
                view.setText(text);
            }
        } catch (Throwable error) {
            HookLog.error(SCOPE, "setText " + idName + " error", error);
        }
    }

    /** Finds the Activity held behind the synthetic fields of the runnable. */
    private static Activity findActivity(Object object, int depth) {
        if (object == null || depth > 3) {
            return null;
        }
        if (object instanceof Activity) {
            return (Activity) object;
        }
        String className = object.getClass().getName();
        if (className.startsWith("java.") || className.startsWith("android.")
                || className.startsWith("androidx.")) {
            return null;
        }
        Class<?> type = object.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    Object value = field.get(object);
                    if (value == null || value == object) {
                        continue;
                    }
                    Activity activity = findActivity(value, depth + 1);
                    if (activity != null) {
                        return activity;
                    }
                } catch (Throwable ignored) {
                    // Inaccessible or synthetic field; keep searching.
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }
}
