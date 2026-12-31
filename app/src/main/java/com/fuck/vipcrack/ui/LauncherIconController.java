package com.fuck.vipcrack.ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;

import com.fuck.vipcrack.R;

/**
 * Hides or restores the launcher entry without disabling the activity itself.
 *
 * <p>The launcher icon is owned by the {@code .ui.LauncherActivity} alias. While
 * the alias is disabled, {@link MainActivity} remains enabled and an ongoing
 * notification keeps both an "open" and a "restore icon" action available.</p>
 */
public final class LauncherIconController {

    public static final String ACTION_RESTORE_ICON = "com.fuck.vipcrack.action.RESTORE_ICON";

    // The class name stays in the source namespace even for the .debug applicationId.
    private static final String LAUNCHER_ALIAS_CLASS = "com.fuck.vipcrack.ui.LauncherActivity";
    private static final String CHANNEL_ID = "vipcrack_icon_recovery";
    private static final int NOTIFICATION_ID = 0x56495043;
    private static final int PENDING_INTENT_FLAGS =
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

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
        if (visible) {
            packageManager.setComponentEnabledSetting(alias,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP);
            cancelRecoveryNotification(context);
        } else {
            // Post the recovery entry first so the icon is never hidden without it.
            showRecoveryNotification(context);
            try {
                packageManager.setComponentEnabledSetting(alias,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP);
            } catch (RuntimeException error) {
                cancelRecoveryNotification(context);
                throw error;
            }
        }
    }

    private static ComponentName launcherAlias(Context context) {
        return new ComponentName(context.getPackageName(), LAUNCHER_ALIAS_CLASS);
    }

    private static NotificationManager notificationManager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static void showRecoveryNotification(Context context) {
        final NotificationManager manager = notificationManager(context);
        if (manager == null) {
            throw new IllegalStateException("NotificationManager is unavailable");
        }

        final NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.launcher_channel_name),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(context.getString(R.string.launcher_channel_description));
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);

        final Intent openIntent = new Intent(context, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        final PendingIntent openPendingIntent = PendingIntent.getActivity(
                context, 0, openIntent, PENDING_INTENT_FLAGS);

        final Intent restoreIntent = new Intent(context, RestoreIconReceiver.class)
                .setAction(ACTION_RESTORE_ICON);
        final PendingIntent restorePendingIntent = PendingIntent.getBroadcast(
                context, 1, restoreIntent, PENDING_INTENT_FLAGS);
        final Notification.Action restoreAction = new Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_stat_vipcrack),
                context.getString(R.string.launcher_restore_action),
                restorePendingIntent).build();

        final String message = context.getString(R.string.launcher_notification_text);
        final Notification notification = new Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_vipcrack)
                .setContentTitle(context.getString(R.string.launcher_notification_title))
                .setContentText(message)
                .setStyle(new Notification.BigTextStyle().bigText(message))
                .setContentIntent(openPendingIntent)
                .setOngoing(true)
                .setAutoCancel(false)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(restoreAction)
                .build();
        manager.notify(NOTIFICATION_ID, notification);
    }

    private static void cancelRecoveryNotification(Context context) {
        final NotificationManager manager = notificationManager(context);
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
    }
}
