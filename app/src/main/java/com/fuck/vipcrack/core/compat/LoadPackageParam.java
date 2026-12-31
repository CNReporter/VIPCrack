package com.fuck.vipcrack.core.compat;

import android.content.pm.ApplicationInfo;

/** Immutable package snapshot passed to the adapter installers. */
public final class LoadPackageParam {

    public final String packageName;
    public final String processName;
    public final ClassLoader classLoader;
    public final ApplicationInfo appInfo;

    public LoadPackageParam(String packageName, String processName, ClassLoader classLoader,
                            ApplicationInfo appInfo) {
        this.packageName = packageName;
        this.processName = processName;
        this.classLoader = classLoader;
        this.appInfo = appInfo;
    }
}
