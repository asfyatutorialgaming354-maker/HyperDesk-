package com.aazid.hyperdesk.apps;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.WindowManager;
import com.aazid.hyperdesk.model.WindowInfo;
import com.aazid.hyperdesk.utils.IconCache;
import com.aazid.hyperdesk.utils.SystemTrayHelper;

import java.util.List;

public class TaskManagerView {

    public static View create(Context context, BuiltInAppFactory.AppHostBridge bridge) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(color(context, R.color.art_window_bg));
        root.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));

        // Performance overview card
        LinearLayout perfCard = new LinearLayout(context);
        perfCard.setOrientation(LinearLayout.VERTICAL);
        perfCard.setBackgroundResource(R.drawable.bg_win11_card);
        perfCard.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.bottomMargin = dp(context, 10);
        perfCard.setLayoutParams(pLp);

        LinearLayout perfTop = new LinearLayout(context);
        perfTop.setOrientation(LinearLayout.HORIZONTAL);
        perfTop.setGravity(Gravity.CENTER_VERTICAL);

        ImageView ivTm = new ImageView(context);
        LinearLayout.LayoutParams tmLp = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
        tmLp.setMarginEnd(dp(context, 10));
        ivTm.setLayoutParams(tmLp);
        ivTm.setImageResource(R.drawable.ic_task_manager);
        perfTop.addView(ivTm);

        LinearLayout perfMeta = new LinearLayout(context);
        perfMeta.setOrientation(LinearLayout.VERTICAL);
        perfMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvPerfTitle = new TextView(context);
        tvPerfTitle.setText("Processes & Performance");
        tvPerfTitle.setTextSize(13.5f);
        tvPerfTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvPerfTitle.setTextColor(color(context, R.color.art_text_primary));
        perfMeta.addView(tvPerfTitle);

        TextView tvRam = new TextView(context);
        tvRam.setTextSize(11.5f);
        tvRam.setTextColor(color(context, R.color.art_text_secondary));
        perfMeta.addView(tvRam);
        perfTop.addView(perfMeta);

        Button btnTrim = makeBtn(context, "Optimize RAM", false);
        LinearLayout.LayoutParams trLp = (LinearLayout.LayoutParams) btnTrim.getLayoutParams();
        trLp.setMarginEnd(dp(context, 6));
        btnTrim.setLayoutParams(trLp);
        perfTop.addView(btnTrim);

        Button btnRefresh = makeBtn(context, "Refresh", true);
        perfTop.addView(btnRefresh);
        perfCard.addView(perfTop);

        ProgressBar pbRam = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        pbRam.setMax(100);
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 8));
        pbLp.topMargin = dp(context, 8);
        pbRam.setLayoutParams(pbLp);
        perfCard.addView(pbRam);
        root.addView(perfCard);

        TextView tvWinHeader = new TextView(context);
        tvWinHeader.setText("Running Windows");
        tvWinHeader.setTextSize(12f);
        tvWinHeader.setTypeface(null, android.graphics.Typeface.BOLD);
        tvWinHeader.setTextColor(color(context, R.color.art_accent));
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.bottomMargin = dp(context, 6);
        tvWinHeader.setLayoutParams(wLp);
        root.addView(tvWinHeader);

        ScrollView scroll = new ScrollView(context);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        Runnable render = () -> {
            int ramPct = SystemTrayHelper.getRamUsagePercent(context);
            pbRam.setProgress(ramPct);
            tvRam.setText(SystemTrayHelper.getRamSummary(context)
                    + " · CPU: " + Runtime.getRuntime().availableProcessors() + " cores"
                    + " · Battery: " + SystemTrayHelper.getBatteryLevel(context) + "%");

            listContainer.removeAllViews();
            List<WindowInfo> windows = BuiltInAppFactory.safeWindows(bridge);
            tvWinHeader.setText("Running Windows (" + windows.size() + ")");

            if (windows.isEmpty()) {
                TextView empty = new TextView(context);
                empty.setText("No active floating windows running.");
                empty.setTextSize(12.5f);
                empty.setTextColor(color(context, R.color.art_text_secondary));
                empty.setPadding(dp(context, 8), dp(context, 16), dp(context, 8), dp(context, 16));
                listContainer.addView(empty);
                return;
            }

            for (WindowInfo win : windows) {
                LinearLayout row = new LinearLayout(context);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(R.drawable.bg_win11_card);
                row.setPadding(dp(context, 10), dp(context, 9), dp(context, 10), dp(context, 9));
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = dp(context, 6);
                row.setLayoutParams(rLp);

                ImageView iv = new ImageView(context);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(context, 26), dp(context, 26));
                ivLp.setMarginEnd(dp(context, 10));
                iv.setLayoutParams(ivLp);
                if (win.iconResId != 0) iv.setImageResource(win.iconResId);
                row.addView(iv);

                LinearLayout col = new LinearLayout(context);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvName = new TextView(context);
                tvName.setText(win.title);
                tvName.setTextSize(13f);
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                tvName.setTextColor(color(context, R.color.art_text_primary));
                tvName.setSingleLine(true);
                col.addView(tvName);

                String status = win.isMinimized ? "Minimized" : (win.isMaximized ? "Maximized" : "Running");
                TextView tvState = new TextView(context);
                tvState.setText(status + " · " + win.appKey);
                tvState.setTextSize(10.5f);
                tvState.setTextColor(color(context, R.color.art_text_secondary));
                tvState.setSingleLine(true);
                col.addView(tvState);
                row.addView(col);

                Button btnFocus = makeBtn(context, win.isMinimized ? "Restore" : "Focus", false);
                LinearLayout.LayoutParams fLp = (LinearLayout.LayoutParams) btnFocus.getLayoutParams();
                fLp.setMarginEnd(dp(context, 6));
                btnFocus.setLayoutParams(fLp);
                btnFocus.setOnClickListener(v -> {
                    if (bridge != null) bridge.focusWindow(win);
                });
                row.addView(btnFocus);

                Button btnEnd = makeBtn(context, "End Task", true);
                btnEnd.setOnClickListener(v -> {
                    if (bridge != null) bridge.closeWindow(win);
                });
                row.addView(btnEnd);

                listContainer.addView(row);
            }
        };

        btnRefresh.setOnClickListener(v -> render.run());
        btnTrim.setOnClickListener(v -> {
            IconCache.getInstance(context).clear();
            System.gc();
            render.run();
            Toast.makeText(context, "Memory cache cleared", Toast.LENGTH_SHORT).show();
        });

        WindowManager.WindowChangeListener listener = render::run;
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                if (bridge != null) bridge.addWindowChangeListener(listener);
                render.run();
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                if (bridge != null) bridge.removeWindowChangeListener(listener);
            }
        });

        render.run();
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
