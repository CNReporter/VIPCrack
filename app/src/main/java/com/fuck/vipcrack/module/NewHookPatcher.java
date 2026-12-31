package com.fuck.vipcrack.module;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.widget.TextView;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.Reflect;
import com.fuck.vipcrack.core.TargetPackages;
import com.fuck.vipcrack.core.TargetVersion;
import com.fuck.vipcrack.core.compat.LoadPackageParam;
import com.fuck.vipcrack.core.compat.XC_MethodHook;
import com.fuck.vipcrack.core.compat.XC_MethodReplacement;
import com.fuck.vipcrack.core.compat.XposedHelpers;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;


/**
 * NewHook ({@code com.Lwely.vip}) membership patch for LSPosed.
 *
 * <p>VIPCrack patches only the NewHook manager itself. Its license hooks are
 * installed directly in the {@code com.Lwely.vip} process and the membership
 * card UI is updated there. Other apps that embed NewHook are deliberately not
 * scope targets and are never patched by this adapter.</p>
 *
 * <p>Runtime class names are the original obfuscated DEX names. The obfuscator
 * renames classes between releases, so every hook accepts both generations and
 * is installed only on the class that actually exists.</p>
 */
public final class NewHookPatcher {

    public static final String MODULE_PACKAGE = TargetPackages.NEWHOOK;

    /** Target builds this adapter was verified against. */
    static final String[] TARGET_VERSION_NAMES = {"3.1.8", "3.1.2"};

    private static final String SCOPE = "NewHook";

    // 3.1.8 changed the string decoder, so the old ciphertext no longer maps to
    // readable text. Literal UI copy is stored as UTF-8 in DEX and accepted by
    // TextView.setText directly.
    private static final String[] VIP_TEXTS = {
            "永久会员", "永久有效 · 已解锁全部功能", "永久有效"};

    private NewHookPatcher() {
    }

    public static void install(LoadPackageParam loadPackageParam) {
        if (loadPackageParam == null || loadPackageParam.packageName == null) {
            return;
        }
        final String packageName = loadPackageParam.packageName;
        if (!MODULE_PACKAGE.equals(packageName)) {
            return;
        }
        TargetVersion.check(SCOPE, packageName, -1, TARGET_VERSION_NAMES);
        HookLog.info(SCOPE, "========== load package=" + packageName
                + " process=" + loadPackageParam.processName
                + " classLoader=" + loadPackageParam.classLoader);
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
            hookBoolConstant(gate, "isVip", Boolean.FALSE, packageName);
            hookBoolConstant(gate, "isLifeTimeVip", Boolean.FALSE, packageName);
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
        }

        Class<?> environment = Reflect.findClass(classLoader, "Ooo00Oo");
        HookLog.info(SCOPE, "[" + packageName + "] Ooo00Oo -> " + Reflect.describe(environment));
        if (environment != null) {
            hookBoolConstant(environment, "OOOO", Boolean.FALSE, packageName);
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

    private static void hookBoolConstant(Class<?> type, String name,
                                         final Boolean value, final String packageName) {
        try {
            XposedHelpers.findAndHookMethod(type, name, new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) {
                    HookLog.limited(SCOPE, "constant:" + clsName(param) + "." + name,
                            clsName(param) + "." + methodName(param) + "() -> " + value);
                    return value;
                }
            });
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
                    setText(activity, "mine_vip_wm", VIP_TEXTS[0]);
                    setText(activity, "mine_vip_title", VIP_TEXTS[1]);
                    setText(activity, "mine_vip_sub", VIP_TEXTS[2]);
                } catch (Throwable error) {
                    HookLog.error(SCOPE, "UI replace error", error);
                }
                return null;
            }
        });
        HookLog.info(SCOPE, "hooked " + rawName + ".run() -> permanent membership card");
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
