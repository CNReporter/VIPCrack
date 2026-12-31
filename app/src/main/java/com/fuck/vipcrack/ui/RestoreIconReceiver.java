package com.fuck.vipcrack.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.fuck.vipcrack.R;

/** Handles the notification action that restores the hidden launcher icon. */
public final class RestoreIconReceiver extends BroadcastReceiver {

    private static final String TAG = "VIPCrack";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !LauncherIconController.ACTION_RESTORE_ICON.equals(intent.getAction())) {
            return;
        }
        try {
            LauncherIconController.setLauncherVisible(context, true);
            Toast.makeText(context, R.string.launcher_restored_toast, Toast.LENGTH_SHORT).show();
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to restore launcher icon", error);
            Toast.makeText(context, R.string.launcher_update_failed, Toast.LENGTH_LONG).show();
        }
    }
}
