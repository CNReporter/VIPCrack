package com.fuck.vipcrack;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.module.AppShareHook;
import com.fuck.vipcrack.module.HeytapHealthHook;
import com.fuck.vipcrack.module.NewHookPatcher;
import com.fuck.vipcrack.module.YunGuaKaHook;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Single LSPosed entry point. The module scope is declared in
 * {@code res/values/arrays.xml}; the same package names are checked here before
 * any hook is installed.
 */
public final class VIPCrackEntry implements IXposedHookLoadPackage {

    private static final String SCOPE = "Entry";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        if (loadPackageParam == null || loadPackageParam.packageName == null) {
            return;
        }
        final String packageName = loadPackageParam.packageName;
        if (!isSupported(packageName)) {
            return;
        }

        HookLog.info(SCOPE, "dispatching " + packageName + " process=" + loadPackageParam.processName);
        try {
            if (YunGuaKaHook.PACKAGE.equals(packageName)) {
                YunGuaKaHook.install(loadPackageParam);
            } else if (AppShareHook.PACKAGE.equals(packageName)) {
                AppShareHook.install(loadPackageParam.classLoader);
            } else if (NewHookPatcher.MODULE_PACKAGE.equals(packageName)
                    || NewHookPatcher.TARGET_PACKAGE.equals(packageName)) {
                NewHookPatcher.install(loadPackageParam);
            } else if (HeytapHealthHook.PACKAGE.equals(packageName)) {
                HeytapHealthHook.install(loadPackageParam);
            }
        } catch (Throwable error) {
            HookLog.error(SCOPE, "initialization failed for " + packageName, error);
        }
    }

    private static boolean isSupported(String packageName) {
        return YunGuaKaHook.PACKAGE.equals(packageName)
                || AppShareHook.PACKAGE.equals(packageName)
                || NewHookPatcher.MODULE_PACKAGE.equals(packageName)
                || NewHookPatcher.TARGET_PACKAGE.equals(packageName)
                || HeytapHealthHook.PACKAGE.equals(packageName);
    }
}
