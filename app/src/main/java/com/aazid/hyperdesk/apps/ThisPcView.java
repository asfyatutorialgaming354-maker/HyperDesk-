package com.aazid.hyperdesk.apps;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import com.aazid.hyperdesk.FileManager;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.SystemTrayHelper;

import java.util.Locale;

public class ThisPcView {

    public static View create(Context context, BuiltInAppFactory.AppHostBridge bridge) {
        ConfigManager config = new ConfigManager(context);

        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(context.getResources().getColor(R.color.art_window_bg));
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14));
        scroll.addView(root);

        // Header Banner
        LinearLayout header = makeCard(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        ImageView pcIcon = new ImageView(context);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(context, 42), dp(context, 42));
        iconLp.setMarginEnd(dp(context, 12));
        pcIcon.setLayoutParams(iconLp);
        pcIcon.setImageResource(R.drawable.ic_this_pc);
        header.addView(pcIcon);

        LinearLayout headerText = new LinearLayout(context);
        headerText.setOrientation(LinearLayout.VERTICAL);
        headerText.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(context);
        tvTitle.setText(config.getDeviceName() + " · This PC");
        tvTitle.setTextSize(15.5f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setTextColor(color(context, R.color.art_text_primary));
        headerText.addView(tvTitle);

        TextView tvSub = new TextView(context);
        tvSub.setText(Build.MANUFACTURER + " " + Build.MODEL
                + " · Android " + Build.VERSION.RELEASE
                + " · " + Runtime.getRuntime().availableProcessors() + " Cores");
        tvSub.setTextSize(12f);
        tvSub.setTextColor(color(context, R.color.art_text_secondary));
        headerText.addView(tvSub);
        header.addView(headerText);

        Button btnSysInfo = makeButton(context, "Properties", false);
        btnSysInfo.setOnClickListener(v -> {
            if (bridge != null) bridge.openBuiltInApp("system_info");
        });
        header.addView(btnSysInfo);
        root.addView(header);

        // Folders Section
        root.addView(makeSectionHeader(context, "Folders"));
        addFolderRow(context, root,
                R.drawable.ic_file_explorer, "Internal Storage", "Browse all files & directories",
                R.drawable.ic_downloads_app, "Downloads", "Saved downloads & packages",
                () -> openFolder(bridge, "root"),
                () -> openFolder(bridge, "downloads"));

        addFolderRow(context, root,
                R.drawable.ic_folder, "Documents", "Text, PDFs & office files",
                R.drawable.ic_photos, "Pictures", "Images & screenshots",
                () -> openFolder(bridge, "documents"),
                () -> openFolder(bridge, "pictures"));

        addFolderRow(context, root,
                R.drawable.ic_music, "Music", "Audio tracks & recordings",
                R.drawable.ic_video, "Videos", "Movies & video clips",
                () -> openFolder(bridge, "music"),
                () -> openFolder(bridge, "videos"));

        // Devices & Drives Section
        root.addView(makeSectionHeader(context, "Devices and drives"));
        LinearLayout driveCard = makeCard(context);
        driveCard.setOrientation(LinearLayout.VERTICAL);

        LinearLayout driveTop = new LinearLayout(context);
        driveTop.setOrientation(LinearLayout.HORIZONTAL);
        driveTop.setGravity(Gravity.CENTER_VERTICAL);

        ImageView driveIcon = new ImageView(context);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(context, 34), dp(context, 34));
        dLp.setMarginEnd(dp(context, 12));
        driveIcon.setLayoutParams(dLp);
        driveIcon.setImageResource(R.drawable.ic_storage);
        driveTop.addView(driveIcon);

        LinearLayout driveMeta = new LinearLayout(context);
        driveMeta.setOrientation(LinearLayout.VERTICAL);
        driveMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        long total = 0L;
        long avail = 0L;
        int pct = 0;
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            total = stat.getBlockCountLong() * stat.getBlockSizeLong();
            avail = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
            long used = Math.max(0L, total - avail);
            pct = total > 0 ? (int) Math.min(100, (used * 100L) / total) : 0;
        } catch (Exception ignored) {
        }

        TextView tvDriveName = new TextView(context);
        tvDriveName.setText("Local Disk (C:) · Internal Storage");
        tvDriveName.setTextSize(13.5f);
        tvDriveName.setTypeface(null, android.graphics.Typeface.BOLD);
        tvDriveName.setTextColor(color(context, R.color.art_text_primary));
        driveMeta.addView(tvDriveName);

        TextView tvDriveSpace = new TextView(context);
        tvDriveSpace.setText(total > 0
                ? String.format(Locale.US, "%s free of %s (%d%% used)",
                FileManager.formatSize(avail), FileManager.formatSize(total), pct)
                : SystemTrayHelper.getStorageSummary());
        tvDriveSpace.setTextSize(11.5f);
        tvDriveSpace.setTextColor(color(context, R.color.art_text_secondary));
        driveMeta.addView(tvDriveSpace);
        driveTop.addView(driveMeta);

        Button btnExplore = makeButton(context, "Open", true);
        btnExplore.setOnClickListener(v -> openFolder(bridge, "root"));
        driveTop.addView(btnExplore);
        driveCard.addView(driveTop);

        ProgressBar pbStorage = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        pbStorage.setMax(100);
        pbStorage.setProgress(pct);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 8));
        pbLp.topMargin = dp(context, 10);
        pbStorage.setLayoutParams(pbLp);
        driveCard.addView(pbStorage);

        driveCard.setOnClickListener(v -> openFolder(bridge, "root"));
        root.addView(driveCard);

        // Live Memory & System Card
        LinearLayout memCard = makeCard(context);
        memCard.setOrientation(LinearLayout.HORIZONTAL);
        memCard.setGravity(Gravity.CENTER_VERTICAL);

        ImageView memIcon = new ImageView(context);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(dp(context, 30), dp(context, 30));
        mLp.setMarginEnd(dp(context, 12));
        memIcon.setLayoutParams(mLp);
        memIcon.setImageResource(R.drawable.ic_task_manager);
        memCard.addView(memIcon);

        LinearLayout memMeta = new LinearLayout(context);
        memMeta.setOrientation(LinearLayout.VERTICAL);
        memMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvRamTitle = new TextView(context);
        tvRamTitle.setText("System Memory & Processes");
        tvRamTitle.setTextSize(13f);
        tvRamTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvRamTitle.setTextColor(color(context, R.color.art_text_primary));
        memMeta.addView(tvRamTitle);

        TextView tvRamSub = new TextView(context);
        tvRamSub.setText(SystemTrayHelper.getRamSummary(context)
                + " · Battery " + SystemTrayHelper.getBatteryLevel(context) + "%");
        tvRamSub.setTextSize(11.5f);
        tvRamSub.setTextColor(color(context, R.color.art_text_secondary));
        memMeta.addView(tvRamSub);
        memCard.addView(memMeta);

        Button btnTaskMgr = makeButton(context, "Task Manager", false);
        btnTaskMgr.setOnClickListener(v -> {
            if (bridge != null) bridge.openBuiltInApp("task_manager");
        });
        memCard.addView(btnTaskMgr);
        root.addView(memCard);

        return scroll;
    }

    private static void openFolder(BuiltInAppFactory.AppHostBridge bridge, String folderCategory) {
        if (bridge != null) {
            bridge.openFolderInExplorer(folderCategory);
        }
    }

    private static void addFolderRow(Context context, LinearLayout parent,
                                     int icon1, String title1, String desc1,
                                     int icon2, String title2, String desc2,
                                     Runnable action1, Runnable action2) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(context, 8);
        row.setLayoutParams(rLp);

        View left = makeTile(context, icon1, title1, desc1, action1);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lLp.setMarginEnd(dp(context, 4));
        left.setLayoutParams(lLp);

        View right = makeTile(context, icon2, title2, desc2, action2);
        LinearLayout.LayoutParams rtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rtLp.setMarginStart(dp(context, 4));
        right.setLayoutParams(rtLp);

        row.addView(left);
        row.addView(right);
        parent.addView(row);
    }

    private static View makeTile(Context context, int iconRes, String title, String desc, Runnable action) {
        LinearLayout tile = new LinearLayout(context);
        tile.setOrientation(LinearLayout.HORIZONTAL);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setBackgroundResource(R.drawable.bg_win11_card);
        tile.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
        tile.setClickable(true);
        tile.setFocusable(true);

        ImageView iv = new ImageView(context);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
        iLp.setMarginEnd(dp(context, 10));
        iv.setLayoutParams(iLp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageResource(iconRes);
        tile.addView(iv);

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView tvT = new TextView(context);
        tvT.setText(title);
        tvT.setTextSize(12.5f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setTextColor(color(context, R.color.art_text_primary));
        tvT.setSingleLine(true);
        col.addView(tvT);

        TextView tvD = new TextView(context);
        tvD.setText(desc);
        tvD.setTextSize(10.5f);
        tvD.setTextColor(color(context, R.color.art_text_secondary));
        tvD.setSingleLine(true);
        col.addView(tvD);

        tile.addView(col);
        tile.setOnClickListener(v -> action.run());
        return tile;
    }

    private static TextView makeSectionHeader(Context context, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(color(context, R.color.art_accent));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(context, 6);
        lp.bottomMargin = dp(context, 6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private static LinearLayout makeCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setBackgroundResource(R.drawable.bg_win11_card);
        card.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(context, 8);
        card.setLayoutParams(lp);
        return card;
    }

    private static Button makeButton(Context context, String label, boolean primary) {
        Button btn = new Button(context);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(11.5f);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        btn.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        btn.setBackgroundResource(primary ? R.drawable.bg_button_primary : R.drawable.bg_button_subtle);
        btn.setTextColor(primary ? 0xFFFFFFFF : color(context, R.color.art_text_primary));
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 32)));
        return btn;
    }

    private static int color(Context context, int resId) {
        return context.getResources().getColor(resId);
    }

    private static int dp(Context context, int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
