package com.fuck.vipcrack.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Hides or restores the launcher entry without disabling the activity itself.
 *
 * <p>The launcher icon is owned by the {@code .ui.LauncherActivity} alias.
 * While the alias is disabled, {@link MainActivity} stays enabled and the
 * always-on {@code .ui.ModuleInfoActivity} alias keeps
 * {@code getLaunchIntentForPackage} working, so LSPosed, system settings and
 * other external entries can still open the module.</p>
 */
public final class LauncherIconController {

    // The class name stays in the source namespace even for the .debug applicationId.
    private static final String LAUNCHER_ALIAS_CLASS = "com.fuck.vipcrack.ui.LauncherActivity";

    private LauncherIconController() {
    }

    public static boolean isLauncherVisible(Context context) {
        final int state = context.getPackageManager()
                .getComponentEnabledSetting(launcherAlias(context));
        return state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                || state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
    }

    public static void setLauncherVisible(Context context, boolean visible) {
        final PackageManager packageManager = context.getPackageManager();
        final ComponentName alias = launcherAlias(context);
        packageManager.setComponentEnabledSetting(alias,
                visible ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP);
    }

    private static ComponentName launcherAlias(Context context) {
        return new ComponentName(context.getPackageName(), LAUNCHER_ALIAS_CLASS);
    }
}
