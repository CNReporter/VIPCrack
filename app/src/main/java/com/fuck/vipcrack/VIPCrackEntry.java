package com.fuck.vipcrack;

import com.fuck.vipcrack.core.HookLog;
import com.fuck.vipcrack.core.ScopePolicy;
import com.fuck.vipcrack.core.compat.LoadPackageParam;
import com.fuck.vipcrack.core.compat.XposedFramework;
import com.fuck.vipcrack.module.AppShareHook;
import com.fuck.vipcrack.module.HeytapHealthHook;
import com.fuck.vipcrack.module.NewHookPatcher;
import com.fuck.vipcrack.module.YunGuaKaHook;

import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam;
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam;

/**
 * Single libxposed API 102 entry point. The static scope lives in
 * {@code META-INF/xposed/scope.list}; {@link ScopePolicy} checks every callback
 * against the same list before any hook is installed.
 */
public final class VIPCrackEntry extends XposedModule {

    private static final String SCOPE = "Entry";

    private volatile String processName = "";

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        XposedFramework.attach(this);
        processName = param.getProcessName();
        HookLog.info(SCOPE, "libxposed module loaded process=" + processName
                + " framework=" + getFrameworkName() + " " + getFrameworkVersion());
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        final String packageName = param.getPackageName();
        if (!ScopePolicy.supports(packageName)) {
            return;
        }
        final LoadPackageParam loadPackageParam = new LoadPackageParam(
                packageName, processName, param.getClassLoader(), param.getApplicationInfo());
        HookLog.info(SCOPE, "dispatching " + packageName + " process=" + processName);
        try {
            dispatch(packageName, loadPackageParam);
        } catch (Throwable error) {
            HookLog.error(SCOPE, "initialization failed for " + packageName, error);
        }
    }

    private static void dispatch(String packageName, LoadPackageParam loadPackageParam) {
        if (YunGuaKaHook.PACKAGE.equals(packageName)) {
            YunGuaKaHook.install(loadPackageParam);
        } else if (AppShareHook.PACKAGE.equals(packageName)) {
            AppShareHook.install(loadPackageParam.classLoader);
        } else if (NewHookPatcher.MODULE_PACKAGE.equals(packageName)) {
            NewHookPatcher.install(loadPackageParam);
        } else if (HeytapHealthHook.PACKAGE.equals(packageName)) {
            HeytapHealthHook.install(loadPackageParam);
        }
    }
}
