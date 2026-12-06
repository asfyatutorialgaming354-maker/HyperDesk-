package com.aazid.hyperdesk.apps;

import android.app.AlertDialog;
import android.content.Context;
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
import com.aazid.hyperdesk.model.RecycleBinEntry;
import com.aazid.hyperdesk.utils.RecycleBinManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecycleBinView {

    public static View create(Context context, BuiltInAppFactory.AppHostBridge bridge) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(color(context, R.color.art_window_bg));
        root.setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12));

        // Toolbar
        LinearLayout toolbar = new LinearLayout(context);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundResource(R.drawable.bg_win11_card);
        toolbar.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.bottomMargin = dp(context, 10);
        toolbar.setLayoutParams(tLp);

        ImageView icon = new ImageView(context);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
        iLp.setMarginEnd(dp(context, 10));
        icon.setLayoutParams(iLp);
        icon.setImageResource(R.drawable.ic_recycle_bin);
        toolbar.addView(icon);

        TextView tvSummary = new TextView(context);
        tvSummary.setTextSize(12.5f);
        tvSummary.setTypeface(null, android.graphics.Typeface.BOLD);
        tvSummary.setTextColor(color(context, R.color.art_text_primary));
        tvSummary.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        toolbar.addView(tvSummary);

        Button btnEmpty = makeBtn(context, "Empty Bin", false);
        toolbar.addView(btnEmpty);
        root.addView(toolbar);

        ScrollView scroll = new ScrollView(context);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        final Runnable[] renderHolder = new Runnable[1];
        renderHolder[0] = () -> {
            listContainer.removeAllViews();
            List<RecycleBinEntry> entries = RecycleBinManager.getEntries(context);
            long totalBytes = RecycleBinManager.getTotalSizeBytes(entries);
            tvSummary.setText(entries.size() + " items · " + FileManager.formatSize(totalBytes));
            btnEmpty.setEnabled(!entries.isEmpty());
            btnEmpty.setAlpha(entries.isEmpty() ? 0.5f : 1f);

            if (entries.isEmpty()) {
                LinearLayout emptyBox = new LinearLayout(context);
                emptyBox.setOrientation(LinearLayout.VERTICAL);
                emptyBox.setGravity(Gravity.CENTER);
                emptyBox.setPadding(dp(context, 20), dp(context, 48), dp(context, 20), dp(context, 48));

                ImageView ivEmpty = new ImageView(context);
                ivEmpty.setImageResource(R.drawable.ic_recycle_bin);
                ivEmpty.setAlpha(0.55f);
                emptyBox.addView(ivEmpty, new LinearLayout.LayoutParams(dp(context, 48), dp(context, 48)));

                TextView tvEmpty = new TextView(context);
                tvEmpty.setText("Recycle Bin is empty.\nDeleted desktop shortcuts and files moved to trash appear here.");
                tvEmpty.setGravity(Gravity.CENTER);
                tvEmpty.setTextSize(12.5f);
                tvEmpty.setTextColor(color(context, R.color.art_text_secondary));
                LinearLayout.LayoutParams eLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                eLp.topMargin = dp(context, 10);
                tvEmpty.setLayoutParams(eLp);
                emptyBox.addView(tvEmpty);

                listContainer.addView(emptyBox);
                return;
            }

            SimpleDateFormat df = new SimpleDateFormat("dd MMM HH:mm", Locale.getDefault());
            for (RecycleBinEntry entry : entries) {
                LinearLayout card = new LinearLayout(context);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.bg_win11_card);
                card.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
                LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cLp.bottomMargin = dp(context, 6);
                card.setLayoutParams(cLp);

                ImageView rowIcon = new ImageView(context);
                LinearLayout.LayoutParams riLp = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
                riLp.setMarginEnd(dp(context, 10));
                rowIcon.setLayoutParams(riLp);
                rowIcon.setImageResource(RecycleBinEntry.KIND_DESKTOP.equals(entry.kind)
                        ? R.drawable.ic_desktop_workspace : R.drawable.ic_folder);
                card.addView(rowIcon);

                LinearLayout info = new LinearLayout(context);
                info.setOrientation(LinearLayout.VERTICAL);
                info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvName = new TextView(context);
                tvName.setText(entry.title);
                tvName.setTextSize(13f);
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                tvName.setTextColor(color(context, R.color.art_text_primary));
                tvName.setSingleLine(true);
                info.addView(tvName);

                String sizePart = entry.sizeBytes > 0 ? (" · " + FileManager.formatSize(entry.sizeBytes)) : "";
                TextView tvMeta = new TextView(context);
                tvMeta.setText(entry.originalPath + sizePart + " · " + df.format(new Date(entry.deletedAtMs)));
                tvMeta.setTextSize(11f);
                tvMeta.setTextColor(color(context, R.color.art_text_secondary));
                info.addView(tvMeta);
                card.addView(info);

                Button btnRestore = makeBtn(context, "Restore", true);
                LinearLayout.LayoutParams rsLp = (LinearLayout.LayoutParams) btnRestore.getLayoutParams();
                rsLp.setMarginEnd(dp(context, 6));
                btnRestore.setLayoutParams(rsLp);
                btnRestore.setOnClickListener(v -> {
                    boolean ok = RecycleBinManager.restoreEntry(context, entry);
                    if (ok) {
                        Toast.makeText(context, context.getString(R.string.recycle_bin_restored, entry.title), Toast.LENGTH_SHORT).show();
                        if (bridge != null && RecycleBinEntry.KIND_DESKTOP.equals(entry.kind)) {
                            bridge.refreshDesktop();
                        }
                    } else {
                        Toast.makeText(context, "Unable to restore " + entry.title, Toast.LENGTH_SHORT).show();
                    }
                    renderHolder[0].run();
                });
                card.addView(btnRestore);

                Button btnDelete = makeBtn(context, "Delete", false);
                btnDelete.setOnClickListener(v -> {
                    RecycleBinManager.deleteForever(context, entry);
                    renderHolder[0].run();
                });
                card.addView(btnDelete);

                listContainer.addView(card);
            }
        };

        btnEmpty.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Empty Recycle Bin?")
                    .setMessage("All items in Recycle Bin will be permanently deleted.")
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        RecycleBinManager.emptyAll(context);
                        Toast.makeText(context, R.string.recycle_bin_emptied, Toast.LENGTH_SHORT).show();
                        renderHolder[0].run();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        renderHolder[0].run();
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
