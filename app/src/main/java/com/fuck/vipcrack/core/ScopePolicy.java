package com.fuck.vipcrack.core;

import com.fuck.vipcrack.module.AppShareHook;
import com.fuck.vipcrack.module.HeytapHealthHook;
import com.fuck.vipcrack.module.NewHookPatcher;
import com.fuck.vipcrack.module.YunGuaKaHook;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Single source of truth for runtime dispatch. The same ordered list is stored
 * in {@code META-INF/xposed/scope.list} as the static candidate scope, while
 * this whitelist is the runtime guard against unexpected package callbacks.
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
