package com.fuck.vipcrack.module;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.TargetPackages;
import com.fuck.vipcrack.core.TargetVersion;
import com.fuck.vipcrack.core.compat.LoadPackageParam;


/**
 * YunGuaKa (com.boktime.steamx) local credit and activation-badge display hook.
 *
 * <p>The actual patch lives in the bundled arm64 native library
 * {@code libyunguakacrack.so}. The library waits for {@code libapp.so} to be
 * mapped, verifies the known RxInt setter prologue and installs the inline
 * trampoline. It changes the locally displayed credit, active days and the
 * local activation badge (status color and label); the server-side account
 * state and redemption requests are untouched.</p>
 */
public final class YunGuaKaHook {

    public static final String PACKAGE = TargetPackages.YUNGUAKA;

    /** Target build this adapter was verified against. */
    public static final String TARGET_VERSION_NAME = "1.1.14";

    private static final String SCOPE = "YunGuaKa";
    private static final String NATIVE_LIBRARY = "yunguakacrack";

    private YunGuaKaHook() {
    }

    public static void install(LoadPackageParam loadPackageParam) {
        TargetVersion.check(SCOPE, loadPackageParam.packageName, -1, TARGET_VERSION_NAME);
        try {
            // LSPosed resolves the module APK's native library directory for the
            // module class loader. Only arm64-v8a is packaged.
            System.loadLibrary(NATIVE_LIBRARY);
            HookLog.info(SCOPE, "native hook requested in " + loadPackageParam.processName);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "native library load failed (arm64-v8a is required)", error);
        }
    }
}
