package com.fuck.vipcrack.core.compat;

import android.content.pm.ApplicationInfo;

/** Immutable package snapshot passed to the existing adapter installers. */
public final class LoadPackageParam {

    public final String packageName;
    public final String processName;
    public final ClassLoader classLoader;
    public final ApplicationInfo appInfo;
    public final boolean isFirstApplication;

    public LoadPackageParam(String packageName, String processName, ClassLoader classLoader,
                            ApplicationInfo appInfo, boolean isFirstApplication) {
        this.packageName = packageName;
        this.processName = processName;
        this.classLoader = classLoader;
        this.appInfo = appInfo;
        this.isFirstApplication = isFirstApplication;
    }
}
