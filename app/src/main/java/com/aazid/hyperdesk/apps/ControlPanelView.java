package com.aazid.hyperdesk.apps;

import android.content.Context;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.settings.SettingsCategory;
import com.aazid.hyperdesk.utils.SystemTrayHelper;

public class ControlPanelView {

    public static View create(Context context, BuiltInAppFactory.AppHostBridge bridge) {
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(color(context, R.color.art_window_bg));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14));
        scroll.addView(root);

        // Header
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundResource(R.drawable.bg_win11_card);
        header.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.bottomMargin = dp(context, 10);
        header.setLayoutParams(hLp);

        ImageView icon = new ImageView(context);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(context, 36), dp(context, 36));
        iLp.setMarginEnd(dp(context, 12));
        icon.setLayoutParams(iLp);
        icon.setImageResource(R.drawable.ic_control_panel);
        header.addView(icon);

        LinearLayout titleBox = new LinearLayout(context);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(context);
        tvTitle.setText("Adjust your device and HyperDesk settings");
        tvTitle.setTextSize(14.5f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(color(context, R.color.art_text_primary));
        titleBox.addView(tvTitle);

        TextView tvDesc = new TextView(context);
        tvDesc.setText("Classic Control Panel quick access to system, appearance, programs, and utilities");
        tvDesc.setTextSize(11.5f);
        tvDesc.setTextColor(color(context, R.color.art_text_secondary));
        titleBox.addView(tvDesc);
        header.addView(titleBox);
        root.addView(header);

        addCategoryPair(context, root,
                R.drawable.ic_system_info, "System & Security",
                "System Information · Task Manager · Privacy",
                () -> {
                    if (bridge != null) bridge.openBuiltInApp("system_info");
                },
                R.drawable.ic_palette, "Appearance & Theme",
                "Light/Dark mode, accent color, wallpaper",
                () -> openSettings(bridge, SettingsCategory.APPEARANCE.name()));

        addCategoryPair(context, root,
                R.drawable.ic_desktop_workspace, "Desktop & Icons",
                "Grid density, spacing, labels, desktop widgets",
                () -> openSettings(bridge, SettingsCategory.DESKTOP.name()),
                R.drawable.ic_taskbar, "Taskbar & Start Menu",
                "Position, alignment, tray & pinned apps",
                () -> openSettings(bridge, SettingsCategory.TASKBAR.name()));

        addCategoryPair(context, root,
                R.drawable.ic_app_installer, "Programs & APK Installer",
                "Install APK packages & manage installed apps",
                () -> {
                    if (bridge != null) bridge.openBuiltInApp("app_installer");
                },
                R.drawable.ic_window, "Display & Windows",
                "Scaling, orientation, floating & snap layout",
                () -> openSettings(bridge, SettingsCategory.WINDOWS.name()));

        addCategoryPair(context, root,
                R.drawable.ic_storage, "Storage & Backup",
                "Layout snapshots, JSON export & recycle bin",
                () -> openSettings(bridge, SettingsCategory.STORAGE.name()),
                R.drawable.ic_language, "Clock & Language",
                "English / Bahasa Indonesia & regional formats",
                () -> openSettings(bridge, SettingsCategory.LANGUAGE.name()));

        addCategoryPair(context, root,
                R.drawable.ic_shield, "Privacy & Permissions",
                "Storage, Notification bridge & system access",
                () -> openSettings(bridge, SettingsCategory.PRIVACY.name()),
                R.drawable.ic_app_settings, "Android System Settings",
                "Wi-Fi, Bluetooth, Display & Apps in Android",
                () -> SystemTrayHelper.openAndroidSettings(context, Settings.ACTION_SETTINGS));

        return scroll;
    }

    private static void openSettings(BuiltInAppFactory.AppHostBridge bridge, String categoryName) {
        if (bridge != null) {
            bridge.openSettingsCategory(categoryName);
        }
    }

    private static void addCategoryPair(Context context, LinearLayout parent,
                                        int icon1, String title1, String desc1, Runnable act1,
                                        int icon2, String title2, String desc2, Runnable act2) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(context, 8);
        row.setLayoutParams(rLp);

        View left = makeCard(context, icon1, title1, desc1, act1);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        lLp.setMarginEnd(dp(context, 4));
        left.setLayoutParams(lLp);

        View right = makeCard(context, icon2, title2, desc2, act2);
        LinearLayout.LayoutParams rtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        rtLp.setMarginStart(dp(context, 4));
        right.setLayoutParams(rtLp);

        row.addView(left);
        row.addView(right);
        parent.addView(row);
    }

    private static View makeCard(Context context, int iconRes, String title, String desc, Runnable action) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_win11_card);
        card.setPadding(dp(context, 11), dp(context, 12), dp(context, 11), dp(context, 12));
        card.setClickable(true);
        card.setFocusable(true);

        ImageView iv = new ImageView(context);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(context, 30), dp(context, 30));
        iLp.setMarginEnd(dp(context, 10));
        iv.setLayoutParams(iLp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageResource(iconRes);
        card.addView(iv);

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(context);
        tvTitle.setText(title);
        tvTitle.setTextSize(12.5f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(color(context, R.color.art_accent));
        textCol.addView(tvTitle);

        TextView tvDesc = new TextView(context);
        tvDesc.setText(desc);
        tvDesc.setTextSize(11f);
        tvDesc.setTextColor(color(context, R.color.art_text_secondary));
        textCol.addView(tvDesc);

        card.addView(textCol);
        card.setOnClickListener(v -> action.run());
        return card;
    }

    private static int color(Context context, int resId) {
        return context.getResources().getColor(resId);
    }

    private static int dp(Context context, int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
