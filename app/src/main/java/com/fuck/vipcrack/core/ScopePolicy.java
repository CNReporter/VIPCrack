package com.fuck.vipcrack.core;

import java.util.List;

/**
 * Runtime whitelist for package dispatch. It must stay identical, in order, to
 * {@code META-INF/xposed/scope.list}; {@code ScopePolicyTest} enforces this.
 */
public final class ScopePolicy {

    public static final List<String> PACKAGES = TargetPackages.ALL;

    private ScopePolicy() {
    }

    public static boolean supports(String packageName) {
        return packageName != null && PACKAGES.contains(packageName);
    }
}
