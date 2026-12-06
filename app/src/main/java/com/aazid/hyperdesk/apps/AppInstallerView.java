package com.aazid.hyperdesk.apps;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.aazid.hyperdesk.FileManager;
import com.aazid.hyperdesk.R;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppInstallerView {

    public static View create(Context context, BuiltInAppFactory.AppHostBridge bridge) {
        FileManager fm = new FileManager(context);
        ExecutorService exec = Executors.newSingleThreadExecutor();
        Handler main = new Handler(Looper.getMainLooper());

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(color(context, R.color.art_window_bg));
        root.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));

        // Top toolbar
        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundResource(R.drawable.bg_win11_card);
        top.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.bottomMargin = dp(context, 10);
        top.setLayoutParams(tLp);

        ImageView headerIcon = new ImageView(context);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
        hLp.setMarginEnd(dp(context, 10));
        headerIcon.setLayoutParams(hLp);
        headerIcon.setImageResource(R.drawable.ic_app_installer);
        top.addView(headerIcon);

        TextView tvStatus = new TextView(context);
        tvStatus.setText("Scanning APK packages…");
        tvStatus.setTextSize(12.5f);
        tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
        tvStatus.setTextColor(color(context, R.color.art_text_primary));
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(tvStatus);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Button btnPerm = makeBtn(context, "Sources", false);
            LinearLayout.LayoutParams pLp = (LinearLayout.LayoutParams) btnPerm.getLayoutParams();
            pLp.setMarginEnd(dp(context, 6));
            btnPerm.setLayoutParams(pLp);
            btnPerm.setOnClickListener(v -> {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
                    i.setData(Uri.parse("package:" + context.getPackageName()));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(context, "Open Settings > Install unknown apps", Toast.LENGTH_SHORT).show();
                }
            });
            top.addView(btnPerm);
        }

        Button btnScan = makeBtn(context, "Rescan", true);
        top.addView(btnScan);
        root.addView(top);

        ScrollView scroll = new ScrollView(context);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        Runnable scanApks = () -> {
            tvStatus.setText("Scanning storage for .apk installers…");
            listContainer.removeAllViews();
            exec.execute(() -> {
                List<FileManager.FileNode> apks = fm.findApkFiles(fm.getRootDirectory(), 4);
                main.post(() -> {
                    listContainer.removeAllViews();
                    tvStatus.setText(apks.size() + " APK package" + (apks.size() == 1 ? "" : "s") + " found");
                    if (apks.isEmpty()) {
                        LinearLayout empty = new LinearLayout(context);
                        empty.setOrientation(LinearLayout.VERTICAL);
                        empty.setGravity(Gravity.CENTER);
                        empty.setPadding(dp(context, 20), dp(context, 40), dp(context, 20), dp(context, 40));

                        TextView tvEmpty = new TextView(context);
                        tvEmpty.setText("No .apk files found in Internal Storage.\nDownload an APK or browse with File Explorer to install.");
                        tvEmpty.setGravity(Gravity.CENTER);
                        tvEmpty.setTextSize(12.5f);
                        tvEmpty.setTextColor(color(context, R.color.art_text_secondary));
                        empty.addView(tvEmpty);

                        Button btnOpenDownloads = makeBtn(context, "Open Downloads", true);
                        LinearLayout.LayoutParams dLp = (LinearLayout.LayoutParams) btnOpenDownloads.getLayoutParams();
                        dLp.topMargin = dp(context, 12);
                        btnOpenDownloads.setLayoutParams(dLp);
                        btnOpenDownloads.setOnClickListener(v -> {
                            if (bridge != null) bridge.openFolderInExplorer("downloads");
                        });
                        empty.addView(btnOpenDownloads);
                        listContainer.addView(empty);
                        return;
                    }

                    PackageManager pm = context.getPackageManager();
                    for (FileManager.FileNode node : apks) {
                        File apkFile = node.localFile;
                        if (apkFile == null) continue;

                        LinearLayout card = new LinearLayout(context);
                        card.setOrientation(LinearLayout.HORIZONTAL);
                        card.setGravity(Gravity.CENTER_VERTICAL);
                        card.setBackgroundResource(R.drawable.bg_win11_card);
                        card.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
                        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        cLp.bottomMargin = dp(context, 6);
                        card.setLayoutParams(cLp);

                        ImageView ivApk = new ImageView(context);
                        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(context, 34), dp(context, 34));
                        iLp.setMarginEnd(dp(context, 10));
                        ivApk.setLayoutParams(iLp);
                        ivApk.setScaleType(ImageView.ScaleType.FIT_CENTER);

                        String appTitle = node.name;
                        String pkgMeta = FileManager.formatSize(node.size);
                        Drawable apkIcon = null;
                        try {
                            PackageInfo pkgInfo = pm.getPackageArchiveInfo(apkFile.getAbsolutePath(), 0);
                            if (pkgInfo != null && pkgInfo.applicationInfo != null) {
                                pkgInfo.applicationInfo.sourceDir = apkFile.getAbsolutePath();
                                pkgInfo.applicationInfo.publicSourceDir = apkFile.getAbsolutePath();
                                CharSequence lbl = pm.getApplicationLabel(pkgInfo.applicationInfo);
                                if (lbl != null && lbl.length() > 0) appTitle = lbl.toString().trim();
                                String ver = pkgInfo.versionName != null ? ("v" + pkgInfo.versionName + " · ") : "";
                                pkgMeta = pkgInfo.packageName + " · " + ver + FileManager.formatSize(node.size);
                                apkIcon = pm.getApplicationIcon(pkgInfo.applicationInfo);
                            }
                        } catch (Exception ignored) {
                        }
                        if (apkIcon != null) {
                            ivApk.setImageDrawable(apkIcon);
                        } else {
                            ivApk.setImageResource(R.drawable.ic_apk);
                        }
                        card.addView(ivApk);

                        LinearLayout metaCol = new LinearLayout(context);
                        metaCol.setOrientation(LinearLayout.VERTICAL);
                        metaCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                        TextView tvName = new TextView(context);
                        tvName.setText(appTitle);
                        tvName.setTextSize(13f);
                        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                        tvName.setTextColor(color(context, R.color.art_text_primary));
                        tvName.setSingleLine(true);
                        metaCol.addView(tvName);

                        TextView tvMeta = new TextView(context);
                        tvMeta.setText(pkgMeta);
                        tvMeta.setTextSize(11f);
                        tvMeta.setTextColor(color(context, R.color.art_text_secondary));
                        tvMeta.setSingleLine(true);
                        metaCol.addView(tvMeta);
                        card.addView(metaCol);

                        Button btnInstall = makeBtn(context, "Install", true);
                        btnInstall.setOnClickListener(v -> {
                            try {
                                fm.openExternalFile(apkFile);
                            } catch (Exception e) {
                                Toast.makeText(context, "Unable to open APK installer", Toast.LENGTH_SHORT).show();
                            }
                        });
                        card.addView(btnInstall);

                        listContainer.addView(card);
                    }
                });
            });
        };

        btnScan.setOnClickListener(v -> scanApks.run());
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                exec.shutdownNow();
            }
        });

        scanApks.run();
        return root;
    }

    private static Button makeBtn(Context context, String text, boolean primary) {
        Button b = new Button(context);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(11f);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(context, 10), 0, dp(context, 10), 0);
        b.setBackgroundResource(primary ? R.drawable.bg_button_primary : R.drawable.bg_button_subtle);
        b.setTextColor(primary ? 0xFFFFFFFF : color(context, R.color.art_text_primary));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 30)));
        return b;
    }

    private static int color(Context context, int resId) {
        return context.getResources().getColor(resId);
    }

    private static int dp(Context context, int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
