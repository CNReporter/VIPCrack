package com.fuck.vipcrack.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Package names of all supported target apps. Kept in {@code core} so adapters
 * and {@link ScopePolicy} share one source of truth without core importing
 * {@code module}.
 */
public final class TargetPackages {

    public static final String YUNGUAKA = "com.boktime.steamx";
    public static final String APPSHARE = "info.muge.appshare";
    public static final String NEWHOOK = "com.Lwely.vip";
    public static final String HEYTAP_HEALTH = "com.heytap.health";

    /** Order must match {@code META-INF/xposed/scope.list}. */
    public static final List<String> ALL = Collections.unmodifiableList(Arrays.asList(
            YUNGUAKA, APPSHARE, NEWHOOK, HEYTAP_HEALTH));

    private TargetPackages() {
    }
}
