package com.fuck.vipcrack.core;

import com.fuck.vipcrack.module.AppShareHook;
import com.fuck.vipcrack.module.HeytapHealthHook;
import com.fuck.vipcrack.module.NewHookPatcher;
import com.fuck.vipcrack.module.YunGuaKaHook;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Runtime whitelist for package dispatch. It must stay identical, in order, to
 * {@code META-INF/xposed/scope.list}; {@code ScopePolicyTest} enforces this.
 */
public final class ScopePolicy {

    public static final List<String> PACKAGES = Collections.unmodifiableList(Arrays.asList(
            YunGuaKaHook.PACKAGE,
            AppShareHook.PACKAGE,
            NewHookPatcher.MODULE_PACKAGE,
            HeytapHealthHook.PACKAGE));

    private ScopePolicy() {
    }

    public static boolean supports(String packageName) {
        return packageName != null && PACKAGES.contains(packageName);
    }
}
