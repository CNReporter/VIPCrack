package com.fuck.vipcrack.ui;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.fuck.vipcrack.R;

/**
 * Small, dependency-free control and information screen. The only user-facing
 * runtime option is hiding or restoring the launcher icon; Hook adapters remain
 * declaratively configured.
 */
public final class MainActivity extends Activity {

    private static final int COLOR_BG = 0xFF0B1020;
    private static final int COLOR_SURFACE = 0xFF141C32;
    private static final int COLOR_STROKE = 0xFF263454;
    private static final int COLOR_TEXT_PRIMARY = 0xFFF4F7FF;
    private static final int COLOR_TEXT_SECONDARY = 0xFF9AA8C7;
    private static final int COLOR_TEXT_MUTED = 0xFF74829E;
    private static final int COLOR_CYAN = 0xFF22D3EE;
    private static final int COLOR_GREEN = 0xFF34D399;
    private static final int COLOR_PURPLE = 0xFF9D8CFF;
    private static final int COLOR_AMBER = 0xFFFBBF24;

    private static final int MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP_CONTENT = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int REQUEST_NOTIFICATION_PERMISSION = 1001;

    private Button launcherToggleButton;
    private TextView launcherStatus;
    private boolean pendingLauncherHide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0B1020, 0xFF11182C, 0xFF09101C}));

        final LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        final int horizontal = dp(22);
        content.setPadding(horizontal, dp(28), horizontal, dp(36));
        scroll.addView(content, new ScrollView.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
        applySystemBarInsets(scroll);

        addHeader(content);
        addSectionTitle(content, R.string.ui_section_launcher, 30f);
        addLauncherCard(content);
        addSectionTitle(content, R.string.ui_section_modules, 30f);
        addModuleCard(content, R.string.module_ygk_number, R.string.module_ygk_name,
                R.string.ui_badge_native, COLOR_CYAN,
                R.string.module_ygk_package, R.string.module_ygk_desc);
        addModuleCard(content, R.string.module_appshare_number, R.string.module_appshare_name,
                R.string.ui_badge_java, COLOR_GREEN,
                R.string.module_appshare_package, R.string.module_appshare_desc);
        addModuleCard(content, R.string.module_newhook_number, R.string.module_newhook_name,
                R.string.ui_badge_java, COLOR_PURPLE,
                R.string.module_newhook_package, R.string.module_newhook_desc);
        addModuleCard(content, R.string.module_oppo_number, R.string.module_oppo_name,
                R.string.ui_badge_java, COLOR_AMBER,
                R.string.module_oppo_package, R.string.module_oppo_desc);

        addSectionTitle(content, R.string.ui_section_usage, 28f);
        addStep(content, R.string.ui_step_1_number, R.string.ui_step_1);
        addStep(content, R.string.ui_step_2_number, R.string.ui_step_2);
        addStep(content, R.string.ui_step_3_number, R.string.ui_step_3);
        addNotice(content);
        addFooter(content);

        setContentView(scroll);
        refreshLauncherUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (launcherToggleButton != null) {
            refreshLauncherUi();
        }
    }

    // ------------------------------------------------------------------
    // Sections
    // ------------------------------------------------------------------

    private void addLauncherCard(LinearLayout parent) {
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(18));
        card.setBackground(rounded(COLOR_SURFACE, 18f, COLOR_STROKE));
        card.setElevation(dp(2));

        final TextView title = text(getString(R.string.ui_launcher_title), 16f,
                COLOR_TEXT_PRIMARY, true, "sans-serif");
        card.addView(title, wrapParams());

        final TextView description = text(getString(R.string.ui_launcher_desc), 13f,
                COLOR_TEXT_SECONDARY, false, "sans-serif");
        description.setLineSpacing(0f, 1.3f);
        addWithTop(card, description, 8f);

        launcherStatus = text("", 12.5f, COLOR_GREEN, true, "sans-serif");
        addWithTop(card, launcherStatus, 14f);

        launcherToggleButton = new Button(this);
        launcherToggleButton.setAllCaps(false);
        launcherToggleButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        launcherToggleButton.setTextColor(COLOR_TEXT_PRIMARY);
        launcherToggleButton.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        launcherToggleButton.setOnClickListener(view -> toggleLauncherVisibility());
        final LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        buttonParams.topMargin = dp(14);
        card.addView(launcherToggleButton, buttonParams);

        parent.addView(card, topParams(12f));
    }

    private void refreshLauncherUi() {
        final boolean visible = LauncherIconController.isLauncherVisible(this);
        launcherStatus.setText(visible
                ? R.string.ui_launcher_status_visible
                : R.string.ui_launcher_status_hidden);
        launcherStatus.setTextColor(visible ? COLOR_GREEN : COLOR_AMBER);
        launcherToggleButton.setText(visible
                ? R.string.launcher_hide
                : R.string.launcher_restore);
        final int accent = visible ? COLOR_AMBER : COLOR_GREEN;
        launcherToggleButton.setBackground(rounded(withAlpha(accent, 0x24),
                14f, withAlpha(accent, 0x99)));
    }

    private void toggleLauncherVisibility() {
        if (!LauncherIconController.isLauncherVisible(this)) {
            try {
                LauncherIconController.setLauncherVisible(this, true);
                refreshLauncherUi();
                Toast.makeText(this, R.string.launcher_restored_toast, Toast.LENGTH_SHORT).show();
            } catch (RuntimeException error) {
                Toast.makeText(this, R.string.launcher_update_failed, Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingLauncherHide = true;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATION_PERMISSION);
            return;
        }
        hideLauncherIfRecoverable();
    }

    private void hideLauncherIfRecoverable() {
        final NotificationManager notifications =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (notifications == null || !notifications.areNotificationsEnabled()) {
            Toast.makeText(this, R.string.launcher_notifications_disabled,
                    Toast.LENGTH_LONG).show();
            return;
        }
        try {
            LauncherIconController.setLauncherVisible(this, false);
            refreshLauncherUi();
            Toast.makeText(this, R.string.launcher_hidden_toast, Toast.LENGTH_SHORT).show();
        } catch (RuntimeException error) {
            Toast.makeText(this, R.string.launcher_update_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_NOTIFICATION_PERMISSION) {
            return;
        }
        final boolean granted = grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (!pendingLauncherHide) {
            return;
        }
        pendingLauncherHide = false;
        if (granted) {
            hideLauncherIfRecoverable();
        } else {
            Toast.makeText(this, R.string.launcher_permission_needed,
                    Toast.LENGTH_LONG).show();
        }
    }

    private void addHeader(LinearLayout parent) {
        final TextView eyebrow = text(getString(R.string.ui_eyebrow), 11f,
                COLOR_CYAN, true, "sans-serif");
        eyebrow.setLetterSpacing(0.16f);
        eyebrow.setGravity(Gravity.CENTER);
        eyebrow.setPadding(dp(12), dp(7), dp(12), dp(7));
        eyebrow.setBackground(rounded(withAlpha(COLOR_CYAN, 0x1C), 999f,
                withAlpha(COLOR_CYAN, 0x55)));
        parent.addView(eyebrow, wrapParams());

        final TextView title = text("VIPCrack", 42f, COLOR_TEXT_PRIMARY, true, "sans-serif");
        addWithTop(parent, title, 18f);

        final TextView version = text(
                getString(R.string.ui_version, versionName()), 12.5f,
                COLOR_TEXT_SECONDARY, false, "sans-serif");
        version.setLetterSpacing(0.02f);
        addWithTop(parent, version, 8f);

        final TextView subtitle = text(getString(R.string.ui_hero_subtitle), 15.5f,
                COLOR_TEXT_PRIMARY, false, "sans-serif");
        subtitle.setLineSpacing(0f, 1.3f);
        addWithTop(parent, subtitle, 20f);
    }

    private void addModuleCard(LinearLayout parent,
                               int numberRes, int nameRes, int badgeRes, int badgeColor,
                               int packageRes, int descriptionRes) {
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(18));
        card.setBackground(rounded(COLOR_SURFACE, 18f, COLOR_STROKE));
        card.setElevation(dp(2));

        final LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        final TextView number = text(getString(numberRes), 12f, badgeColor, true,
                "monospace");
        number.setLetterSpacing(0.08f);
        final LinearLayout.LayoutParams numberParams = wrapParams();
        numberParams.rightMargin = dp(10);
        header.addView(number, numberParams);

        final TextView name = text(getString(nameRes), 18f, COLOR_TEXT_PRIMARY, true,
                "sans-serif");
        header.addView(name, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f));

        final TextView badge = text(getString(badgeRes), 9.5f, badgeColor, true,
                "sans-serif");
        badge.setLetterSpacing(0.12f);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(9), dp(4), dp(9), dp(4));
        badge.setBackground(rounded(withAlpha(badgeColor, 0x1C), 999f,
                withAlpha(badgeColor, 0x66)));
        final LinearLayout.LayoutParams badgeParams = wrapParams();
        badgeParams.leftMargin = dp(10);
        header.addView(badge, badgeParams);
        card.addView(header, new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT));

        final TextView packageName = text(getString(packageRes), 12f, badgeColor, false,
                "monospace");
        packageName.setAlpha(0.92f);
        addWithTop(card, packageName, 9f);

        final TextView description = text(getString(descriptionRes), 14f,
                COLOR_TEXT_SECONDARY, false, "sans-serif");
        description.setLineSpacing(0f, 1.28f);
        addWithTop(card, description, 10f);

        parent.addView(card, topParams(12f));
    }

    private void addStep(LinearLayout parent, int numberRes, int textRes) {
        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);

        final TextView number = text(getString(numberRes), 11.5f, COLOR_CYAN, true,
                "monospace");
        number.setGravity(Gravity.CENTER);
        number.setPadding(dp(9), dp(5), dp(9), dp(5));
        number.setBackground(rounded(withAlpha(COLOR_CYAN, 0x1C), 12f,
                withAlpha(COLOR_CYAN, 0x55)));
        row.addView(number, wrapParams());

        final TextView body = text(getString(textRes), 14f, COLOR_TEXT_SECONDARY, false,
                "sans-serif");
        body.setLineSpacing(0f, 1.3f);
        final LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f);
        bodyParams.leftMargin = dp(12);
        row.addView(body, bodyParams);

        parent.addView(row, topParams(12f));
    }

    private void addNotice(LinearLayout parent) {
        final LinearLayout notice = new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(dp(18), dp(16), dp(18), dp(18));
        notice.setBackground(rounded(0xFF151B2B, 18f, withAlpha(COLOR_AMBER, 0x40)));

        final TextView title = text(getString(R.string.ui_notice_title), 14f,
                COLOR_AMBER, true, "sans-serif");
        notice.addView(title, wrapParams());

        final TextView body = text(getString(R.string.ui_notice_body), 13f,
                COLOR_TEXT_SECONDARY, false, "sans-serif");
        body.setLineSpacing(0f, 1.35f);
        addWithTop(notice, body, 8f);

        parent.addView(notice, topParams(28f));
    }

    private void addFooter(LinearLayout parent) {
        final TextView footer = text(getString(R.string.ui_footer), 11f,
                COLOR_TEXT_MUTED, false, "sans-serif");
        footer.setGravity(Gravity.CENTER);
        footer.setLetterSpacing(0.03f);
        parent.addView(footer, topParams(26f));
    }

    private void addSectionTitle(LinearLayout parent, int titleRes, float topDp) {
        final TextView title = text(getString(titleRes), 17f, COLOR_TEXT_PRIMARY, true,
                "sans-serif");
        addWithTop(parent, title, topDp);
    }

    // ------------------------------------------------------------------
    // Layout helpers
    // ------------------------------------------------------------------

    private TextView text(String value, float sizeSp, int color, boolean bold, String family) {
        final TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(family, bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setIncludeFontPadding(false);
        return view;
    }

    private GradientDrawable rounded(int fillColor, float radiusDp, int strokeColor) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setColor(fillColor);
        drawable.setCornerRadius(dp(radiusDp));
        drawable.setStroke(Math.max(1, dp(1f)), strokeColor);
        return drawable;
    }

    private void addWithTop(LinearLayout parent, TextView child, float topDp) {
        final LinearLayout.LayoutParams params = wrapParams();
        params.topMargin = dp(topDp);
        parent.addView(child, params);
    }

    private LinearLayout.LayoutParams topParams(float topDp) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(topDp);
        return params;
    }

    private LinearLayout.LayoutParams wrapParams() {
        return new LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private void applySystemBarInsets(final ScrollView scroll) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            scroll.setOnApplyWindowInsetsListener((view, windowInsets) -> {
                final Insets bars = windowInsets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return windowInsets;
            });
        } else {
            scroll.setFitsSystemWindows(true);
        }
    }

    @SuppressWarnings("deprecation")
    private String versionName() {
        try {
            if (Build.VERSION.SDK_INT >= 33) {
                return getPackageManager().getPackageInfo(
                        getPackageName(), PackageManager.PackageInfoFlags.of(0)).versionName;
            }
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable ignored) {
            return "1.0.0";
        }
    }
}
