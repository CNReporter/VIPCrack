package com.fuck.vipcrack.module;

import android.annotation.SuppressLint;
import android.os.Process;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.Reflect;
import com.fuck.vipcrack.core.TargetPackages;
import com.fuck.vipcrack.core.TargetVersion;
import com.fuck.vipcrack.core.compat.LoadPackageParam;
import com.fuck.vipcrack.core.compat.XC_MethodHook;
import com.fuck.vipcrack.core.compat.XposedBridge;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;


/**
 * OPPO Health (com.heytap.health) watch-face store local unlock.
 *
 * <p>Target: OPPO Health 6.13.2. The native detail/install flow is:
 * StoreDetailActivity -> z.W() -> n.accept() -> mj0.f.b(uniqueId, false) ->
 * installer.core.q.n(). The paid/free state travels through the beans below
 * before it is sent to the watch as Proto$WfPayInfo, where 2 means free.</p>
 *
 * <p>Besides the pay-state rewrite, this module keeps the optional watch-model
 * spoof and signed store header injection from the standalone module. The
 * configuration file names are intentionally unchanged so existing setups
 * keep working.</p>
 */
// The legacy standalone module documents these exact paths, including the
// external config file; changing them would silently stop reading user configs.
@SuppressLint("SdCardPath")
public final class HeytapHealthHook {

    public static final String PACKAGE = TargetPackages.HEYTAP_HEALTH;

    /** Target builds this adapter was verified against (newest first). */
    static final String[] TARGET_VERSION_NAMES = {"6.14.4_b0ae967_261228", "6.13.2"};

    private static final String SCOPE = "HeytapHealth";
    private static final int PAY_STATUS_FREE = 2;

    private static volatile String sDataDir = "/data/user/0/com.heytap.health";
    private static volatile String sDeDataDir = "/data/user_de/0/com.heytap.health";

    // Legacy names are kept for compatibility with the standalone module.
    private static final String HEADER_CFG_NAME = "heytap_fuck_headers.txt";
    private static final String HEADER_CFG_EXTERNAL =
            "/sdcard/Android/data/com.heytap.health/files/heytap_fuck_headers.txt";
    private static final String DEFAULT_HEADER_CFG =
            "deviceModel=OWW261\nskuCode=OWW261/00000011\n";
    private static final String DEVICE_CFG_NAME = "heytap_fuck_cfg.txt";
    private static final String DEVICE_CFG_EXTERNAL =
            "/sdcard/Android/data/com.heytap.health/files/" + DEVICE_CFG_NAME;
    // Obfuscated class names differ between OPPO Health releases; every
    // candidate is tried in order and matched by method signature.
    private static final String[] HEADER_CLASS_CANDIDATES = {"l71.a", "x1.d"};
    private static final String[] DEVICE_INFO_CLASS_CANDIDATES = {
            "com.heytap.health.watchface.business.store.n0",
            "com.heytap.health.watchface.business.store.p0"
    };
    private static final String[] PROTO_FIELDS = {
            "Model", "DeviceCategory", "ScreenTypeValue", "ScreenType", "ScreenHeight", "ScreenWidth",
            "Sku", "SkuId", "FirmwareVersion", "DeviceAppVersion", "DeviceName", "ProductId",
            "OsVersion", "RomVersion", "Mac", "DisplayName", "WatchType"
    };

    private static final AtomicInteger HEADER_CALLS = new AtomicInteger();
    private static final AtomicInteger DEVICE_CALLS = new AtomicInteger();

    private HeytapHealthHook() {
    }

    public static void install(LoadPackageParam loadPackageParam) {
        TargetVersion.check(SCOPE, loadPackageParam.packageName, -1, TARGET_VERSION_NAMES);
        HookLog.info(SCOPE, "loading into " + loadPackageParam.packageName
                + " process=" + loadPackageParam.processName);
        ClassLoader classLoader = loadPackageParam.classLoader;

        // Seed the header-spoof configuration in the app's own uid; no root needed.
        ensureHeaderConfig(loadPackageParam);

        // 1) Network/home card model.
        String item = "com.heytap.health.watchface.network.bean.WatchFaceHomeCard$Item";
        hookIntGetter(classLoader, item, "getPay");
        hookBoolGetter(classLoader, item, "isNoPay");
        hookIntSetter(classLoader, item, "setPay");

        // 2) Base watch-face bean (installed faces / style lists).
        String base = "com.heytap.health.watchface.adaptation.base.BaseWatchFaceBean";
        hookIntGetter(classLoader, base, "getPay");
        hookBoolGetter(classLoader, base, "isNoPay");
        hookIntSetter(classLoader, base, "setPay");

        // 3) Download/install task bean.
        String download = "com.heytap.health.watchface.business.store.bean.WfDownloadInfoBean";
        hookIntGetter(classLoader, download, "getPayStatus");
        hookBoolGetter(classLoader, download, "isNoPay");
        hookIntSetter(classLoader, download, "setPayStatus");

        // 4) Server pay-status mapper: List<AppPayInfoDto> -> Integer pay.
        hookPayMapper(classLoader);

        // 5) H5 store device-info spoof.
        hookDeviceInfo(classLoader);

        // 6) Native store request header spoof.
        hookStoreHeaders(classLoader);
    }

    // ---------------------------------------------------------------------
    // Native store request header spoof
    // ---------------------------------------------------------------------

    /**
     * The module runs inside the com.heytap.health process, so the config file
     * is created with the app uid. Lines are key=value pairs written into the
     * x1.d.E header TreeMap. {@code enabled=false} (or {@code spoof=off})
     * disables only the model spoof; pay unlock stays active.
     */
    private static void ensureHeaderConfig(LoadPackageParam loadPackageParam) {
        try {
            if (loadPackageParam.appInfo != null) {
                if (loadPackageParam.appInfo.dataDir != null) {
                    sDataDir = loadPackageParam.appInfo.dataDir;
                }
                if (loadPackageParam.appInfo.deviceProtectedDataDir != null) {
                    sDeDataDir = loadPackageParam.appInfo.deviceProtectedDataDir;
                }
            }
        } catch (Throwable error) {
            HookLog.error(SCOPE, "HEADERCFG appInfo error", error);
        }
        try {
            for (String path : headerConfigPaths()) {
                File existing = new File(path);
                if (existing.isFile() && existing.length() > 0) {
                    return;
                }
            }
            File internal = new File(sDataDir + "/files/" + HEADER_CFG_NAME);
            File directory = internal.getParentFile();
            if (directory != null && !directory.exists()) {
                directory.mkdirs();
            }
            byte[] data = DEFAULT_HEADER_CFG.getBytes(StandardCharsets.UTF_8);
            File temp = new File(directory, HEADER_CFG_NAME + ".tmp." + Process.myPid());
            try (FileOutputStream output = new FileOutputStream(temp)) {
                output.write(data);
                output.flush();
            }
            if (!temp.renameTo(internal)) {
                try (FileOutputStream output = new FileOutputStream(internal)) {
                    output.write(data);
                    output.flush();
                }
                temp.delete();
            }
            HookLog.info(SCOPE, "HEADERCFG auto-created " + internal.getAbsolutePath()
                    + " bytes=" + internal.length() + " uid=" + Process.myUid());
        } catch (Throwable error) {
            HookLog.error(SCOPE, "HEADERCFG auto-create error", error);
        }
    }

    private static String[] headerConfigPaths() {
        return configPaths(HEADER_CFG_NAME, HEADER_CFG_EXTERNAL);
    }

    private static String[] deviceConfigPaths() {
        return configPaths(DEVICE_CFG_NAME, DEVICE_CFG_EXTERNAL);
    }

    private static String[] configPaths(String fileName, String external) {
        return new String[]{
                sDataDir + "/files/" + fileName,
                sDeDataDir + "/files/" + fileName,
                external
        };
    }

    private static void hookStoreHeaders(ClassLoader classLoader) {
        final String key = "storeHeaders";
        try {
            Method target = null;
            for (String className : HEADER_CLASS_CANDIDATES) {
                Class<?> type = Reflect.findClass(classLoader, className);
                if (type == null) {
                    continue;
                }
                for (Method method : type.getDeclaredMethods()) {
                    Class<?>[] parameters = method.getParameterTypes();
                    if (method.getReturnType() == TreeMap.class
                            && parameters.length == 2 && parameters[0] == boolean.class
                            && parameters[1] == boolean.class) {
                        target = method;
                        break;
                    }
                }
                if (target != null) {
                    break;
                }
            }
            if (target == null) {
                throw new NoSuchMethodException("store header builder (boolean,boolean)->TreeMap");
            }
            XposedBridge.hookMethod(target, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object result = param.getResult();
                    if (!(result instanceof TreeMap)) {
                        return;
                    }
                    @SuppressWarnings("unchecked")
                    TreeMap<String, String> headers = (TreeMap<String, String>) result;
                    int call = HEADER_CALLS.incrementAndGet();
                    if (call <= 4) {
                        HookLog.info(SCOPE, "HEADERS#" + call + " z4=" + param.args[0]
                                + " z6=" + param.args[1] + " map=" + headers);
                    }
                    try {
                        String applied = applyHeaderConfig(headers);
                        if (applied.length() > 0 && call <= 8) {
                            HookLog.info(SCOPE, "HEADERS NOW#" + call + " cfg=[" + applied
                                    + "] map=" + headers);
                        }
                    } catch (Throwable error) {
                        HookLog.error(SCOPE, "HEADERS cfg error", error);
                    }
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + target);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    private static String applyHeaderConfig(TreeMap<String, String> map) throws Exception {
        for (String path : headerConfigPaths()) {
            List<String> lines = readConfigLines(path);
            if (lines.isEmpty()) {
                continue;
            }
            boolean enabled = true;
            List<String[]> entries = new ArrayList<String[]>();
            for (String line : lines) {
                String[] pair = splitConfigLine(line);
                if (pair == null) {
                    continue;
                }
                if (pair[0].equalsIgnoreCase("enabled") || pair[0].equalsIgnoreCase("spoof")) {
                    enabled = !isFalseValue(pair[1]);
                } else {
                    entries.add(pair);
                }
            }
            if (!enabled) {
                return "enabled=false(spoof off);";
            }
            if (entries.isEmpty()) {
                continue;
            }
            StringBuilder applied = new StringBuilder();
            for (String[] entry : entries) {
                map.put(entry[0], entry[1]);
                applied.append(entry[0]).append('=').append(entry[1]).append(';');
            }
            return applied.toString();
        }
        return "";
    }

    /** Reads a config file, ignoring blanks and comments; missing or empty files yield no lines. */
    private static List<String> readConfigLines(String path) throws IOException {
        List<String> lines = new ArrayList<String>();
        File file = new File(path);
        if (!file.isFile() || file.length() == 0 || !file.canRead()) {
            return lines;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.length() > 0 && !line.startsWith("#")) {
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    private static String[] splitConfigLine(String line) {
        int equals = line.indexOf('=');
        if (equals <= 0) {
            return null;
        }
        String key = line.substring(0, equals).trim();
        if (key.length() == 0) {
            return null;
        }
        return new String[]{key, line.substring(equals + 1).trim()};
    }

    // ---------------------------------------------------------------------
    // H5 store device spoof
    // ---------------------------------------------------------------------

    private static void hookDeviceInfo(ClassLoader classLoader) {
        final String key = "deviceInfo";
        try {
            Method target = null;
            for (String className : DEVICE_INFO_CLASS_CANDIDATES) {
                Class<?> type = Reflect.findClass(classLoader, className);
                if (type == null) {
                    continue;
                }
                for (Method method : type.getDeclaredMethods()) {
                    Class<?> returnType = method.getReturnType();
                    if ("a".equals(method.getName()) && method.getParameterTypes().length == 1
                            && returnType != void.class && !returnType.isPrimitive()) {
                        target = method;
                        break;
                    }
                }
                if (target != null) {
                    break;
                }
            }
            if (target == null) {
                throw new NoSuchMethodException("store deviceInfo bean converter");
            }
            XposedBridge.hookMethod(target, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object bean = param.getResult();
                    if (bean == null) {
                        HookLog.info(SCOPE, "deviceInfo: converter returned null");
                        return;
                    }
                    boolean first = DEVICE_CALLS.incrementAndGet() <= 3;
                    try {
                        if (first) {
                            Object proto = (param.args != null && param.args.length > 0)
                                    ? param.args[0] : null;
                            HookLog.info(SCOPE, "deviceInfo ORIG bean=" + dumpBean(bean));
                            HookLog.info(SCOPE, "deviceInfo ORIG proto="
                                    + dumpProto(proto, PROTO_FIELDS));
                        }
                        String applied = applyDeviceConfig(bean);
                        if (first || applied.length() > 0) {
                            HookLog.info(SCOPE, "deviceInfo NOW bean=" + dumpBean(bean)
                                    + (applied.length() > 0 ? " cfg=[" + applied + "]" : " cfg=[none]"));
                        }
                    } catch (Throwable error) {
                        HookLog.error(SCOPE, "deviceInfo hook error", error);
                    }
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + target);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    private static String applyDeviceConfig(Object bean) throws Exception {
        StringBuilder applied = new StringBuilder();
        for (String path : deviceConfigPaths()) {
            List<String[]> entries = new ArrayList<String[]>();
            for (String line : readConfigLines(path)) {
                String[] pair = splitConfigLine(line);
                if (pair != null) {
                    entries.add(pair);
                }
            }
            if (entries.isEmpty()) {
                continue;
            }
            for (String[] entry : entries) {
                String key = entry[0];
                String value = entry[1];
                String setter = "set" + Character.toUpperCase(key.charAt(0)) + key.substring(1);
                for (Method method : bean.getClass().getMethods()) {
                    if (!method.getName().equals(setter)
                            || method.getParameterTypes().length != 1) {
                        continue;
                    }
                    // Conversion errors are per-entry; the rest of the config still applies.
                    try {
                        Object argument = convertConfigValue(method.getParameterTypes()[0], value);
                        method.invoke(bean, argument);
                        applied.append(key).append('=').append(value).append(';');
                    } catch (Throwable error) {
                        HookLog.error(SCOPE, "deviceInfo cfg " + key + " error", error);
                    }
                    break;
                }
            }
            break;
        }
        return applied.toString();
    }

    // Package-private: covered directly by HeytapConfigPolicyTest.
    static Object convertConfigValue(Class<?> parameterType, String value) {
        if (parameterType == int.class || parameterType == Integer.class) {
            return Integer.valueOf(value);
        }
        if (parameterType == long.class || parameterType == Long.class) {
            return Long.valueOf(value);
        }
        if (parameterType == boolean.class || parameterType == Boolean.class) {
            return Boolean.valueOf(value);
        }
        return value;
    }

    private static String dumpBean(Object bean) {
        StringBuilder builder = new StringBuilder();
        for (String name : new String[]{
                "getDeviceModel", "getDeviceType", "getFirmwareVersion", "getFirmwareId",
                "getHealthVersion", "getShape", "getOsVersion", "getDeviceAppVersion", "getSkuCode",
                "getSkuIdUrl", "getStatusBarHeight", "getScreen", "getPhoneSupportAbilitys", "getOs",
                "getRegion", "getCh", "getLang", "getSource", "getDeviceId"}) {
            try {
                Method getter = bean.getClass().getMethod(name);
                builder.append(name.substring(3)).append('=').append(getter.invoke(bean)).append(' ');
            } catch (Throwable ignored) {
                // Optional field on this bean version.
            }
        }
        return builder.toString();
    }

    private static String dumpProto(Object proto, String[] fields) {
        if (proto == null) {
            return "null";
        }
        StringBuilder builder = new StringBuilder();
        for (String field : fields) {
            try {
                Method getter = proto.getClass().getMethod("get" + field);
                if (getter.getParameterTypes().length != 0) {
                    continue;
                }
                builder.append(field).append('=').append(getter.invoke(proto)).append(' ');
            } catch (Throwable ignored) {
                // Optional field on this protobuf version.
            }
        }
        return builder.toString();
    }

    // ---------------------------------------------------------------------
    // Pay-state hooks
    // ---------------------------------------------------------------------

    private static void hookPayMapper(ClassLoader classLoader) {
        String key = "mj0.e#apply";
        try {
            Class<?> type = Class.forName("mj0.e", false, classLoader);
            Method method = type.getDeclaredMethod("apply", Object.class);
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object original = param.getResult();
                    param.setResult(Integer.valueOf(PAY_STATUS_FREE));
                    HookLog.limited(SCOPE, "pay-mapper",
                            "mj0.e.apply result " + original + " -> " + PAY_STATUS_FREE);
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + method);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    private static void hookIntGetter(ClassLoader classLoader, final String className,
                                      final String methodName) {
        String key = className + "#" + methodName;
        try {
            Class<?> type = Class.forName(className, false, classLoader);
            Method method = Reflect.declaredMethod(type, methodName);
            if (method.getReturnType() != int.class) {
                HookLog.info(SCOPE, "hook FAILED " + key + " unexpected return "
                        + method.getReturnType());
                return;
            }
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object original = param.getResult();
                    param.setResult(Integer.valueOf(PAY_STATUS_FREE));
                    HookLog.limited(SCOPE, key, key + " " + original + " -> " + PAY_STATUS_FREE);
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + method);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    private static void hookBoolGetter(ClassLoader classLoader, final String className,
                                       final String methodName) {
        String key = className + "#" + methodName;
        try {
            Class<?> type = Class.forName(className, false, classLoader);
            Method method = Reflect.declaredMethod(type, methodName);
            if (method.getReturnType() != boolean.class) {
                HookLog.info(SCOPE, "hook FAILED " + key + " unexpected return "
                        + method.getReturnType());
                return;
            }
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object original = param.getResult();
                    param.setResult(Boolean.FALSE);
                    HookLog.limited(SCOPE, key, key + " " + original + " -> false");
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + method);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    private static void hookIntSetter(ClassLoader classLoader, final String className,
                                      final String methodName) {
        String key = className + "#" + methodName;
        try {
            Class<?> type = Class.forName(className, false, classLoader);
            Method method = Reflect.declaredMethod(type, methodName, int.class);
            XposedBridge.hookMethod(method, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    Object original = (param.args != null && param.args.length > 0)
                            ? param.args[0] : "?";
                    if (param.args != null && param.args.length > 0) {
                        param.args[0] = Integer.valueOf(PAY_STATUS_FREE);
                    }
                    HookLog.limited(SCOPE, key, key + "(" + original + ") -> ("
                            + PAY_STATUS_FREE + ")");
                }
            });
            HookLog.limited(SCOPE, key, "hooked " + method);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "hook FAILED " + key, error);
        }
    }

    // Package-private: covered directly by HeytapConfigPolicyTest.
    static boolean isFalseValue(String value) {
        return value != null && (value.equalsIgnoreCase("false") || value.equals("0")
                || value.equalsIgnoreCase("off") || value.equalsIgnoreCase("no"));
    }
}
