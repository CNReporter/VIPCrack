package com.fuck.vipcrack.module;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.TargetPackages;
import com.fuck.vipcrack.core.TargetVersion;
import com.fuck.vipcrack.core.compat.LoadPackageParam;
import com.fuck.vipcrack.core.compat.XC_MethodHook;
import com.fuck.vipcrack.core.compat.XposedBridge;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * AppShare (info.muge.appshare) local VIP enabler.
 *
 * <p>Target build: 6.0.1.beta.1 (versionCode 426). R8 renames the app's classes
 * and even the public MMKV wrappers, but the native MMKV primitives, MMKV keys
 * and the serialized-Boolean format stay stable. Persistence hooks are therefore
 * keyed on the MMKV key instead of obfuscated class or method names.</p>
 *
 * <p>All changes are client-side state rewrites. They do not grant any
 * server-side entitlement.</p>
 */
public final class AppShareHook {

    public static final String PACKAGE = TargetPackages.APPSHARE;

    /** Target build this adapter was verified against. */
    static final String TARGET_VERSION_NAME = "6.0.1.beta.1";
    static final long TARGET_VERSION_CODE = 426;

    private static final String SCOPE = "AppShare";

    private static final String KEY_IS_VIP = "2f629fa7908b159df22149c11088b46a";
    private static final String KEY_IS_TRIAL_VIP = "d0c33a4bcbb253670316d99e00a87b2c";
    private static final String KEY_IS_LIFETIME_VIP = "79a2d39f0720a13c9cfa837e6756cbc2";
    private static final String KEY_VIP_LAST_UPDATE = "9a67b4c6cb6465debee203baf924fd85";

    /** Serialized java.lang.Boolean.TRUE in ObjectOutputStream format. */
    private static final byte[] SERIALIZED_TRUE = hex(
            "aced0005737200116a6176612e6c616e672e426f6f6c65616e"
                    + "cd207280d59cfaee0200015a000576616c7565787001");

    /** Serialized java.lang.Boolean.FALSE in ObjectOutputStream format. */
    private static final byte[] SERIALIZED_FALSE = hex(
            "aced0005737200116a6176612e6c616e672e426f6f6c65616e"
                    + "cd207280d59cfaee0200015a000576616c7565787000");

    private AppShareHook() {
    }

    public static void install(LoadPackageParam loadPackageParam) {
        final ClassLoader classLoader = loadPackageParam.classLoader;
        TargetVersion.check(SCOPE, loadPackageParam.packageName,
                TARGET_VERSION_CODE, TARGET_VERSION_NAME);
        HookLog.info(SCOPE, "installing hooks for " + PACKAGE);
        installMmkv(classLoader);
        installSyncVipAdState(classLoader);
        installVipState(classLoader);
        installMeData(classLoader);
        installVipDescription(classLoader);
        installUserSerializer(classLoader);
        installConfigVipGetters(classLoader);
        installVideoAdCooldown(classLoader);
        installCheckupRadar(classLoader);
        installArchiveOverview(classLoader);
        installPushMembership(classLoader);
        HookLog.info(SCOPE, "hook installation finished");
    }

    /**
     * 6.0.1.beta.1: the checkup radar is computed locally in p.llloo1 from
     * server batches. CheckupRadarResponse.o0l1 is the formal-membership flag.
     * When false the client leaves only the first two entries of each category
     * unlocked. Force it, and each item lock flag, before aggregation.
     */
    private static void installCheckupRadar(ClassLoader classLoader) {
        try {
            final Class<?> responseClass = Class.forName(
                    "info.muge.appshare.beans.CheckupRadarResponse", false, classLoader);
            final Class<?> summaryClass = Class.forName(
                    "info.muge.appshare.beans.CheckupRadarSummary", false, classLoader);
            final Class<?> itemClass = Class.forName(
                    "info.muge.appshare.beans.CheckupRadarItem", false, classLoader);
            final Field formalVip = responseClass.getDeclaredField("o0l1");
            final Field summary = responseClass.getDeclaredField("l1l0");
            final Field items = responseClass.getDeclaredField("llolo");
            final Field itemLocked = itemClass.getDeclaredField("l1l0");
            final Field unlocked = summaryClass.getDeclaredField("o0ll01");
            final Field locked = summaryClass.getDeclaredField("lllool");
            final Field matched = summaryClass.getDeclaredField("l1l0");
            final Field submitted = summaryClass.getDeclaredField("o0l1");
            for (Field field : new Field[]{
                    formalVip, summary, items, itemLocked, unlocked, locked, matched, submitted}) {
                field.setAccessible(true);
            }
            int hooked = 0;
            for (final Constructor<?> constructor : responseClass.getDeclaredConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length != 3 || parameters[0] != boolean.class) {
                    continue;
                }
                XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Object response = param.thisObject;
                            Object itemList = items.get(response);
                            int lockedBefore = 0;
                            int freeNow = 0;
                            if (itemList instanceof java.util.List) {
                                for (Object item : (java.util.List<?>) itemList) {
                                    if (item == null || !itemClass.isInstance(item)) {
                                        continue;
                                    }
                                    if (itemLocked.getBoolean(item)) {
                                        lockedBefore++;
                                    }
                                    try {
                                        itemLocked.setBoolean(item, false);
                                    } catch (Throwable error) {
                                        HookLog.error(SCOPE, "failed to unlock radar item", error);
                                    }
                                    if (!itemLocked.getBoolean(item)) {
                                        freeNow++;
                                    }
                                }
                            }
                            // Rewrite first; diagnostics must never prevent it.
                            boolean wasFormalVip = formalVip.getBoolean(response);
                            formalVip.setBoolean(response, true);
                            try {
                                Object summaryObject = summary.get(response);
                                String detail = "formalVip=" + wasFormalVip
                                        + ",items=" + (itemList instanceof java.util.List
                                        ? ((java.util.List<?>) itemList).size() : -1)
                                        + (summaryObject == null ? ""
                                        : ",submitted=" + submitted.getInt(summaryObject)
                                        + ",matched=" + matched.getInt(summaryObject)
                                        + ",unlocked=" + unlocked.getInt(summaryObject)
                                        + ",locked=" + locked.getInt(summaryObject))
                                        + ",itemLocked=" + lockedBefore
                                        + ",itemFreeNow=" + freeNow;
                                logOnce("CheckupRadarResponse", detail + " -> formalVip=true");
                            } catch (Throwable ignored) {
                                logOnce("CheckupRadarResponse", "formalVip=" + wasFormalVip + " -> true");
                            }
                        } catch (Throwable error) {
                            HookLog.error(SCOPE, "failed to inspect radar response", error);
                        }
                    }
                });
                hooked++;
            }
            HookLog.info(SCOPE, "hooked CheckupRadarResponse constructors=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook checkup radar", error);
        }
    }

    /**
     * Startup and home gates read cached VIP flags from p.mn2. Those getters can
     * return their defaults before the asynchronous VIP refresh lands.
     */
    private static void installConfigVipGetters(ClassLoader classLoader) {
        try {
            Class<?> configClass = Class.forName("p.mn2", false, classLoader);
            hookTrueGetter(configClass, "lo1o0o", "mn2.isVip");
            hookTrueGetter(configClass, "lool0", "mn2.isLifetimeVip");
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook config VIP getters", error);
        }
    }

    /**
     * Cloud archive overview carries the server membership snapshot and slot
     * capacity. Force the membership flags while keeping the real slot list.
     */
    private static void installArchiveOverview(ClassLoader classLoader) {
        try {
            final Class<?> overviewClass = Class.forName(
                    "info.muge.appshare.http.requests.AppConfigSlotsOverview", false, classLoader);
            final Field formal = overviewClass.getDeclaredField("o00l0o");
            final Field lifetime = overviewClass.getDeclaredField("o101o0");
            final Field maxSlots = overviewClass.getDeclaredField("l0011");
            final Field accessible = overviewClass.getDeclaredField("l111l");
            final Field slots = overviewClass.getDeclaredField("l01ol1");
            for (Field field : new Field[]{formal, lifetime, maxSlots, accessible, slots}) {
                field.setAccessible(true);
            }
            int hooked = 0;
            for (final Constructor<?> constructor : overviewClass.getDeclaredConstructors()) {
                if (constructor.getParameterCount() != 7) {
                    continue;
                }
                XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Object overview = param.thisObject;
                            boolean wasFormal = formal.getBoolean(overview);
                            boolean wasLifetime = lifetime.getBoolean(overview);
                            int wasMax = maxSlots.getInt(overview);
                            int wasAccessible = accessible.getInt(overview);
                            formal.setBoolean(overview, true);
                            lifetime.setBoolean(overview, true);
                            maxSlots.setInt(overview, Math.max(10, wasMax));
                            accessible.setInt(overview, Math.max(10, wasAccessible));
                            try {
                                Object slotList = slots.get(overview);
                                logOnce("ArchiveOverview", "formal=" + wasFormal
                                        + ",lifetime=" + wasLifetime + ",max=" + wasMax
                                        + ",accessible=" + wasAccessible
                                        + ",slots=" + (slotList instanceof java.util.List
                                        ? ((java.util.List<?>) slotList).size() : -1)
                                        + " -> formal=true,lifetime=true,max="
                                        + maxSlots.getInt(overview)
                                        + ",accessible=" + accessible.getInt(overview));
                            } catch (Throwable ignored) {
                                // Diagnostics must not affect the rewrite.
                            }
                        } catch (Throwable error) {
                            HookLog.error(SCOPE, "failed to force archive overview", error);
                        }
                    }
                });
                hooked++;
            }
            HookLog.info(SCOPE, "hooked AppConfigSlotsOverview constructors=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook archive overview", error);
        }
    }

    /**
     * Geek push membership gate: p.nc5.o101o0() returns the response's
     * isFormalVip flag when a SubscribePushConfigResponse is present.
     * maxChannels is response.llolo. Force entitlement while preserving the
     * user's selected channels.
     */
    private static void installPushMembership(ClassLoader classLoader) {
        try {
            final Class<?> responseClass = Class.forName(
                    "info.muge.appshare.beans.SubscribePushConfigResponse", false, classLoader);
            final Field formal = responseClass.getDeclaredField("o0l1");
            final Field maxChannels = responseClass.getDeclaredField("llolo");
            formal.setAccessible(true);
            maxChannels.setAccessible(true);
            int hooked = 0;
            for (final Constructor<?> constructor : responseClass.getDeclaredConstructors()) {
                XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Object response = param.thisObject;
                            boolean wasFormal = formal.getBoolean(response);
                            int wasMaxChannels = maxChannels.getInt(response);
                            formal.setBoolean(response, true);
                            maxChannels.setInt(response, Math.max(3, wasMaxChannels));
                            try {
                                logOnce("PushResponse", "formal=" + wasFormal
                                        + ",maxChannels=" + wasMaxChannels + " -> formal=true,maxChannels="
                                        + maxChannels.getInt(response));
                            } catch (Throwable ignored) {
                                // Diagnostics must not affect the rewrite.
                            }
                        } catch (Throwable error) {
                            HookLog.error(SCOPE, "failed to force push membership", error);
                        }
                    }
                });
                hooked++;
            }
            HookLog.info(SCOPE, "hooked SubscribePushConfigResponse constructors=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook push membership", error);
        }
    }

    private static void hookTrueGetter(Class<?> type, String name, String label) {
        try {
            final Method method = type.getDeclaredMethod(name);
            method.setAccessible(true);
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object before = param.getResult();
                    if (!Boolean.TRUE.equals(before)) {
                        logOnce(label, "was=" + before + " -> true");
                    }
                    param.setResult(Boolean.TRUE);
                }
            });
            HookLog.info(SCOPE, "hooked " + label);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook " + label, error);
        }
    }

    /**
     * Rewarded-video ViewModel p.ad6: the countdown StateFlow is field ol01l0
     * (p.r85). sync l111l() computes the remaining seconds and starts a ticker
     * job. Cancel that job and publish an immediate zero state after sync.
     */
    private static void installVideoAdCooldown(ClassLoader classLoader) {
        try {
            final Class<?> viewModelClass = Class.forName("p.ad6", false, classLoader);
            final Class<?> stateClass = Class.forName("p.r85", false, classLoader);
            final Method sync = viewModelClass.getDeclaredMethod("l111l");
            final Field stateField = viewModelClass.getDeclaredField("ol01l0");
            final Field jobField = viewModelClass.getDeclaredField("l010lo");
            final Method setValue = stateClass.getMethod("lo1o11", Object.class);
            final Method getValue = stateClass.getMethod("getValue");
            stateField.setAccessible(true);
            jobField.setAccessible(true);
            setValue.setAccessible(true);
            getValue.setAccessible(true);
            XposedBridge.hookMethod(sync, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Object viewModel = param.thisObject;
                        Object state = stateField.get(viewModel);
                        Object job = jobField.get(viewModel);
                        Object before = null;
                        if (state != null) {
                            try {
                                before = getValue.invoke(state);
                            } catch (Throwable ignored) {
                                // Diagnostic only.
                            }
                        }
                        if (job != null) {
                            cancelCoroutine(job);
                        }
                        if (state != null) {
                            setValue.invoke(state, Integer.valueOf(0));
                        }
                        logOnce("VideoAdViewModel.l111l", "was=" + before
                                + ",job=" + (job != null) + " -> countdown 0, job cancelled");
                    } catch (Throwable error) {
                        HookLog.error(SCOPE, "failed to force video ad countdown", error);
                    }
                }
            });
            HookLog.info(SCOPE, "hooked p.ad6.l111l (video ad cooldown)");
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook video ad cooldown", error);
        }
    }

    private static void cancelCoroutine(Object job) {
        try {
            for (Method method : job.getClass().getMethods()) {
                String name = method.getName();
                if (("cancel".equals(name) || "l111l".equals(name))
                        && method.getParameterTypes().length == 1
                        && method.getReturnType() == void.class) {
                    try {
                        method.invoke(job, new Object[]{null});
                    } catch (Throwable ignored) {
                        // Try the next overload.
                    }
                }
            }
        } catch (Throwable error) {
            HookLog.error(SCOPE, "cancelCoroutine failed", error);
        }
    }

    /**
     * Lifetime VIP is persisted by p.eg6.oo0ol1(boolean), which writes config
     * key 79a2... Force the written value so memory and disk stay consistent
     * with the forced getters.
     */
    private static void installVipState(ClassLoader classLoader) {
        try {
            Class<?> stateClass = Class.forName("p.eg6", false, classLoader);
            final Method lifetime = stateClass.getDeclaredMethod("oo0ol1", boolean.class);
            lifetime.setAccessible(true);
            XposedBridge.hookMethod(lifetime, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    logOnce("eg6.oo0ol1", "was=" + param.args[0] + " -> true");
                    param.args[0] = Boolean.TRUE;
                }
            });
            HookLog.info(SCOPE, "hooked p.eg6.oo0ol1(boolean) -> lifetimeVip=true");
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook VIP state", error);
        }
    }

    /** Me header/profile bean: argument 10 is the final boolean isVip. */
    private static void installMeData(ClassLoader classLoader) {
        try {
            Class<?> type = Class.forName(
                    "info.muge.appshare.view.main.child.me.FragmentMeData", false, classLoader);
            int hooked = 0;
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length == 11 && parameters[10] == boolean.class) {
                    XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            logOnce("FragmentMeData.<init>", "isVip was=" + param.args[10] + " -> true");
                            param.args[10] = Boolean.TRUE;
                        }
                    });
                    hooked++;
                }
            }
            HookLog.info(SCOPE, "hooked FragmentMeData constructors=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook me data", error);
        }
    }

    /**
     * VipDescription is the server response trusted by VipRequest. Its synthetic
     * constructor carries (mask, ..., vipType(int), endTime(long), ...).
     * Force type=2 and the far-future sentinel used by the lifetime check.
     */
    private static void installVipDescription(ClassLoader classLoader) {
        try {
            Class<?> type = Class.forName(
                    "info.muge.appshare.view.user.vip.beans.VipDetail$VipDescription",
                    false, classLoader);
            int hooked = 0;
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                Class<?>[] parameters = constructor.getParameterTypes();
                if (parameters.length == 14 && parameters[11] == int.class
                        && parameters[12] == long.class) {
                    XposedBridge.hookMethod(constructor, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            logOnce("VipDescription.<init>", "vipType=" + param.args[11]
                                    + ",endTime=" + param.args[12] + " -> 2,9000000000");
                            param.args[0] = Integer.valueOf(
                                    ((Integer) param.args[0]).intValue() | 1024 | 2048);
                            param.args[11] = Integer.valueOf(2);
                            param.args[12] = Long.valueOf(9000000000L);
                        }
                    });
                    hooked++;
                }
            }
            HookLog.info(SCOPE, "hooked VipDescription constructors=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook VIP description", error);
        }
    }

    /** User bean fields are public after R8; force them after each JSON parse. */
    private static void installUserSerializer(ClassLoader classLoader) {
        try {
            Class<?> userClass = Class.forName("info.muge.appshare.beans.User", false, classLoader);
            final Field vipType = userClass.getDeclaredField("o1ol1");
            final Field vipEndTime = userClass.getDeclaredField("l11ll1");
            vipType.setAccessible(true);
            vipEndTime.setAccessible(true);
            Class<?> serializerClass = Class.forName(
                    "info.muge.appshare.beans.User$$serializer", false, classLoader);
            int hooked = 0;
            for (Method method : serializerClass.getDeclaredMethods()) {
                if ("deserialize".equals(method.getName())
                        && method.getParameterTypes().length == 1) {
                    XposedBridge.hookMethod(method, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            Object result = param.getResult();
                            if (result != null && userClass.isInstance(result)) {
                                try {
                                    logOnce("User.deserialize", "vipType was=" + vipType.getInt(result)
                                            + ",endTime=" + vipEndTime.getLong(result)
                                            + " -> 2,9000000000");
                                    vipType.setInt(result, 2);
                                    vipEndTime.setLong(result, 9000000000L);
                                } catch (Throwable error) {
                                    HookLog.error(SCOPE, "failed to patch User", error);
                                }
                            }
                        }
                    });
                    hooked++;
                }
            }
            HookLog.info(SCOPE, "hooked User.deserialize methods=" + hooked);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook User serializer", error);
        }
    }

    private static String keyName(String key) {
        if (KEY_IS_VIP.equals(key)) {
            return "isVip";
        }
        if (KEY_IS_TRIAL_VIP.equals(key)) {
            return "isTrialVip";
        }
        if (KEY_IS_LIFETIME_VIP.equals(key)) {
            return "isLifetimeVip";
        }
        return null;
    }

    private static String keyOf(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object argument : args) {
            if (argument instanceof String) {
                return (String) argument;
            }
        }
        return null;
    }

    // Package-private: covered directly by AppSharePolicyTest.
    static Boolean forcedBool(Object[] args) {
        String key = keyOf(args);
        if (key == null) {
            return null;
        }
        if (KEY_IS_VIP.equals(key) || KEY_IS_LIFETIME_VIP.equals(key)) {
            return Boolean.TRUE;
        }
        if (KEY_IS_TRIAL_VIP.equals(key)) {
            return Boolean.FALSE;
        }
        return null;
    }

    static byte[] forcedBytes(Object[] args) {
        String key = keyOf(args);
        if (key == null) {
            return null;
        }
        if (KEY_IS_VIP.equals(key) || KEY_IS_LIFETIME_VIP.equals(key)) {
            return SERIALIZED_TRUE;
        }
        if (KEY_IS_TRIAL_VIP.equals(key)) {
            return SERIALIZED_FALSE;
        }
        return null;
    }

    /**
     * Hook both the private native MMKV primitives (JNI names survive R8) and
     * the obfuscated public wrappers selected by signature.
     */
    private static void installMmkv(ClassLoader classLoader) {
        try {
            Class<?> mmkvClass = Class.forName("com.tencent.mmkv.MMKV", false, classLoader);
            int hooked = 0;
            for (final Method method : mmkvClass.getDeclaredMethods()) {
                String name = method.getName();
                Class<?>[] parameters = method.getParameterTypes();
                Class<?> returnType = method.getReturnType();
                boolean isNative = Modifier.isNative(method.getModifiers());
                try {
                    if ("decodeBytes".equals(name) && parameters.length == 2
                            && parameters[0] == long.class && parameters[1] == String.class) {
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                byte[] forced = forcedBytes(param.args);
                                if (forced != null) {
                                    logOnce("native.decodeBytes:" + keyName(keyOf(param.args)),
                                            "forced " + (forced == SERIALIZED_TRUE ? "TRUE" : "FALSE"));
                                    param.setResult(forced.clone());
                                }
                            }
                        });
                        hooked++;
                    } else if ("encodeBytes".equals(name) && parameters.length == 3
                            && parameters[0] == long.class && parameters[1] == String.class
                            && parameters[2] == byte[].class) {
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                byte[] forced = forcedBytes(param.args);
                                if (forced != null) {
                                    logOnce("native.encodeBytes:" + keyName(keyOf(param.args)), "clamped");
                                    param.args[2] = forced.clone();
                                }
                            }
                        });
                        hooked++;
                    } else if ("decodeBool".equals(name) && parameters.length == 3
                            && parameters[0] == long.class && parameters[1] == String.class
                            && parameters[2] == boolean.class) {
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                Boolean forced = forcedBool(param.args);
                                if (forced != null) {
                                    param.setResult(forced);
                                }
                            }
                        });
                        hooked++;
                    } else if ("encodeBool".equals(name) && parameters.length == 3
                            && parameters[0] == long.class && parameters[1] == String.class
                            && parameters[2] == boolean.class) {
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                Boolean forced = forcedBool(param.args);
                                if (forced != null) {
                                    param.args[2] = forced;
                                }
                            }
                        });
                        hooked++;
                    } else if ("containsKey".equals(name) && parameters.length == 2
                            && parameters[0] == long.class && parameters[1] == String.class) {
                        XposedBridge.hookMethod(method, new XC_MethodHook() {
                            @Override
                            protected void beforeHookedMethod(MethodHookParam param) {
                                if (forcedBool(param.args) != null) {
                                    param.setResult(Boolean.TRUE);
                                }
                            }
                        });
                        hooked++;
                    } else if (!isNative) {
                        if (returnType == byte[].class && parameters.length == 1
                                && parameters[0] == String.class) {
                            XposedBridge.hookMethod(method, new XC_MethodHook() {
                                @Override
                                protected void beforeHookedMethod(MethodHookParam param) {
                                    byte[] forced = forcedBytes(param.args);
                                    if (forced != null) {
                                        logOnce("wrap." + name + "(String)->byte[]:"
                                                        + keyName(keyOf(param.args)),
                                                "forced " + (forced == SERIALIZED_TRUE ? "TRUE" : "FALSE"));
                                        param.setResult(forced.clone());
                                    }
                                }
                            });
                            hooked++;
                        } else if (returnType == boolean.class && parameters.length == 1
                                && parameters[0] == String.class) {
                            XposedBridge.hookMethod(method, new XC_MethodHook() {
                                @Override
                                protected void beforeHookedMethod(MethodHookParam param) {
                                    Boolean forced = forcedBool(param.args);
                                    if (forced != null) {
                                        logOnce("wrap." + name + "(String)->boolean:"
                                                        + keyName(keyOf(param.args)),
                                                "-> " + forced);
                                        param.setResult(forced);
                                    }
                                }
                            });
                            hooked++;
                        } else if (returnType == void.class && parameters.length == 2
                                && parameters[0] == String.class && parameters[1] == byte[].class) {
                            XposedBridge.hookMethod(method, new XC_MethodHook() {
                                @Override
                                protected void beforeHookedMethod(MethodHookParam param) {
                                    byte[] forced = forcedBytes(param.args);
                                    if (forced != null) {
                                        logOnce("wrap." + name + "(String,byte[]):"
                                                        + keyName(keyOf(param.args)),
                                                "clamped");
                                        param.args[1] = forced.clone();
                                    }
                                }
                            });
                            hooked++;
                        }
                    }
                } catch (Throwable error) {
                    HookLog.error(SCOPE, "failed to hook MMKV#" + name, error);
                }
            }
            HookLog.info(SCOPE, "hooked " + hooked + " MMKV accessors");
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook MMKV", error);
        }
    }

    /**
     * Sync path p.ll0lll.o00o10(boolean isVip, Boolean trial, boolean, int).
     * isVip writes key ...58, trial writes key ...59 when isVip is true.
     */
    private static void installSyncVipAdState(ClassLoader classLoader) {
        try {
            Class<?> type = Class.forName("p.ll0lll", false, classLoader);
            Method found = null;
            for (Method candidate : type.getDeclaredMethods()) {
                Class<?>[] parameters = candidate.getParameterTypes();
                if (parameters.length == 4 && parameters[0] == boolean.class
                        && parameters[1] == Boolean.class
                        && parameters[2] == boolean.class && parameters[3] == int.class) {
                    found = candidate;
                    break;
                }
            }
            if (found == null) {
                HookLog.error(SCOPE, "failed to locate syncVipAdState method", new NoSuchMethodException());
                return;
            }
            final Method method = found;
            HookLog.info(SCOPE, "hooked " + type.getName() + "#" + method.getName());
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    logOnce("syncVipAdState", "z=" + param.args[0] + ",trial=" + param.args[1]
                            + " -> true,false");
                    param.args[0] = Boolean.TRUE;
                    param.args[1] = Boolean.FALSE;
                }
            });
        } catch (Throwable error) {
            HookLog.error(SCOPE, "failed to hook syncVipAdState", error);
        }
    }

    private static void logOnce(String key, String detail) {
        HookLog.once(SCOPE, key, "CALL " + key + " " + detail);
    }

    static byte[] hex(String value) {
        int length = value.length() / 2;
        byte[] output = new byte[length];
        for (int i = 0; i < length; i++) {
            output[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
        }
        return output;
    }
}
