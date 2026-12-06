package com.aazid.hyperdesk.settings;

import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.IconCache;
import com.aazid.hyperdesk.utils.ThemeHelper;

public class SettingsUiBuilder {

    public interface OnToggleListener {
        void onToggle(boolean checked);
    }

    public interface OnSelectListener {
        void onSelected(int index);
    }

    public interface OnSliderListener {
        void onChanged(int value, boolean fromUserFinished);
    }

    public interface OnAccentSelectedListener {
        void onAccentSelected(String accentKey);
    }

    private final Context context;
    private final ConfigManager config;

    public SettingsUiBuilder(Context context, ConfigManager config) {
        this.context = context;
        this.config = config;
    }

    private int dp(int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }

    private int color(int resId) {
        return context.getResources().getColor(resId);
    }

    private int getAccent() {
        return ThemeHelper.getAccentColor(context, config);
    }

    public TextView addSectionHeader(LinearLayout parent, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextSize(13f);
        tv.setTextColor(color(R.color.art_text_primary));
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        lp.bottomMargin = dp(8);
        tv.setLayoutParams(lp);
        parent.addView(tv);
        return tv;
    }

    private LinearLayout createCardShell() {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_win11_card);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    private LinearLayout createIconTextHeaderRow(int iconRes, String title, String subtitle) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        if (iconRes != 0) {
            ImageView iv = new ImageView(context);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(20), dp(20));
            ivLp.setMarginEnd(dp(14));
            iv.setLayoutParams(ivLp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setImageResource(iconRes);
            row.addView(iv);
        }

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textLp.setMarginEnd(dp(12));
        textCol.setLayoutParams(textLp);

        TextView tvTitle = new TextView(context);
        tvTitle.setText(title);
        tvTitle.setTextSize(14f);
        tvTitle.setTextColor(color(R.color.art_text_primary));
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.trim().isEmpty()) {
            TextView tvSub = new TextView(context);
            tvSub.setText(subtitle);
            tvSub.setTextSize(12f);
            tvSub.setTextColor(color(R.color.art_text_secondary));
            tvSub.setPadding(0, dp(2), 0, 0);
            textCol.addView(tvSub);
        }

        row.addView(textCol);
        return row;
    }

    public LinearLayout addNavRowCard(LinearLayout parent, int iconRes, String title, String subtitle, Runnable onClick) {
        LinearLayout card = createCardShell();
        card.setClickable(true);
        card.setFocusable(true);
        LinearLayout row = createIconTextHeaderRow(iconRes, title, subtitle);

        ImageView chevron = new ImageView(context);
        chevron.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        chevron.setImageResource(R.drawable.ic_chevron_right);
        chevron.setScaleType(ImageView.ScaleType.FIT_CENTER);
        row.addView(chevron);

        card.addView(row);
        card.setOnClickListener(v -> {
            if (onClick != null) onClick.run();
        });
        parent.addView(card);
        return card;
    }

    public LinearLayout addSwitchCard(LinearLayout parent, int iconRes, String title, String subtitle,
                                      boolean checked, OnToggleListener listener) {
        LinearLayout card = createCardShell();
        LinearLayout row = createIconTextHeaderRow(iconRes, title, subtitle);

        TextView tvState = new TextView(context);
        tvState.setText(checked ? R.string.lbl_enabled : R.string.lbl_disabled);
        tvState.setTextSize(12f);
        tvState.setTextColor(color(R.color.art_text_secondary));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.setMarginEnd(dp(8));
        tvState.setLayoutParams(stLp);
        row.addView(tvState);

        SwitchCompat sw = new SwitchCompat(context);
        sw.setChecked(checked);
        ThemeHelper.applySwitchAccent(sw, getAccent(), ThemeHelper.isDarkThemeActive(context, config));
        sw.setOnCheckedChangeListener((btn, isChecked) -> {
            tvState.setText(isChecked ? R.string.lbl_enabled : R.string.lbl_disabled);
            if (listener != null) listener.onToggle(isChecked);
        });
        row.addView(sw);

        card.setOnClickListener(v -> sw.toggle());
        card.addView(row);
        parent.addView(card);
        return card;
    }

    public LinearLayout addDropdownCard(LinearLayout parent, int iconRes, String title, String subtitle,
                                        String[] options, int selectedIndex, OnSelectListener listener) {
        LinearLayout card = createCardShell();
        LinearLayout row = createIconTextHeaderRow(iconRes, title, subtitle);

        int safeIdx = Math.max(0, Math.min(options.length - 1, selectedIndex));
        LinearLayout chip = new LinearLayout(context);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(R.drawable.bg_button_subtle);
        chip.setPadding(dp(12), dp(6), dp(10), dp(6));
        chip.setClickable(true);
        chip.setFocusable(true);

        TextView tvSelected = new TextView(context);
        tvSelected.setText(options[safeIdx]);
        tvSelected.setTextSize(12.5f);
        tvSelected.setTextColor(color(R.color.art_text_primary));
        tvSelected.setSingleLine(true);
        tvSelected.setEllipsize(TextUtils.TruncateAt.END);
        chip.addView(tvSelected);

        ImageView ivDrop = new ImageView(context);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(14), dp(14));
        dLp.setMarginStart(dp(6));
        ivDrop.setLayoutParams(dLp);
        ivDrop.setImageResource(R.drawable.ic_expand_more);
        chip.addView(ivDrop);

        View.OnClickListener openMenu = v -> {
            PopupMenu popup = new PopupMenu(context, chip);
            for (int i = 0; i < options.length; i++) {
                popup.getMenu().add(0, i, i, options[i]);
            }
            popup.setOnMenuItemClickListener(item -> {
                int idx = item.getItemId();
                if (idx >= 0 && idx < options.length) {
                    tvSelected.setText(options[idx]);
                    if (listener != null) listener.onSelected(idx);
                }
                return true;
            });
            popup.show();
        };

        chip.setOnClickListener(openMenu);
        card.setOnClickListener(openMenu);
        row.addView(chip);
        card.addView(row);
        parent.addView(card);
        return card;
    }

    public LinearLayout addSliderCard(LinearLayout parent, int iconRes, String title, String subtitle,
                                      int min, int max, int current, String unitSuffix, OnSliderListener listener) {
        LinearLayout card = createCardShell();
        LinearLayout row = createIconTextHeaderRow(iconRes, title, subtitle);

        TextView tvValue = new TextView(context);
        tvValue.setText(current + (unitSuffix != null ? unitSuffix : ""));
        tvValue.setTextSize(13f);
        tvValue.setTextColor(getAccent());
        tvValue.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(tvValue);
        card.addView(row);

        SeekBar sb = new SeekBar(context);
        sb.setMax(Math.max(1, max - min));
        sb.setProgress(Math.max(0, Math.min(max - min, current - min)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList tint = ColorStateList.valueOf(getAccent());
            sb.setProgressTintList(tint);
            sb.setThumbTintList(tint);
        }
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = dp(10);
        sb.setLayoutParams(sbLp);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = min + progress;
                tvValue.setText(val + (unitSuffix != null ? unitSuffix : ""));
                if (fromUser && listener != null) {
                    listener.onChanged(val, false);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                int val = min + seekBar.getProgress();
                if (listener != null) {
                    listener.onChanged(val, true);
                }
            }
        });
        card.addView(sb);
        parent.addView(card);
        return card;
    }

    public LinearLayout addActionCard(LinearLayout parent, int iconRes, String title, String subtitle,
                                      String buttonLabel, boolean primary, Runnable onClick) {
        LinearLayout card = createCardShell();
        LinearLayout row = createIconTextHeaderRow(iconRes, title, subtitle);

        Button btn = createStyledButton(buttonLabel, primary);
        btn.setOnClickListener(v -> {
            if (onClick != null) onClick.run();
        });
        row.addView(btn);
        card.addView(row);
        parent.addView(card);
        return card;
    }

    public LinearLayout addDualActionCard(LinearLayout parent, int iconRes, String title, String subtitle,
                                          String btn1Text, boolean btn1Primary, Runnable onBtn1,
                                          String btn2Text, boolean btn2Primary, Runnable onBtn2) {
        LinearLayout card = createCardShell();
        card.addView(createIconTextHeaderRow(iconRes, title, subtitle));

        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = dp(10);
        btnRow.setLayoutParams(brLp);

        Button b1 = createStyledButton(btn1Text, btn1Primary);
        b1.setOnClickListener(v -> { if (onBtn1 != null) onBtn1.run(); });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        b1Lp.setMarginEnd(dp(8));
        b1.setLayoutParams(b1Lp);
        btnRow.addView(b1);

        Button b2 = createStyledButton(btn2Text, btn2Primary);
        b2.setOnClickListener(v -> { if (onBtn2 != null) onBtn2.run(); });
        btnRow.addView(b2);

        card.addView(btnRow);
        parent.addView(card);
        return card;
    }

    public LinearLayout addInfoCard(LinearLayout parent, int iconRes, String title, String valueOrDesc) {
        LinearLayout card = createCardShell();
        card.addView(createIconTextHeaderRow(iconRes, title, valueOrDesc));
        parent.addView(card);
        return card;
    }

    public LinearLayout addProgressCard(LinearLayout parent, int iconRes, String title, String summary,
                                        int percent, String rightLabel) {
        LinearLayout card = createCardShell();
        LinearLayout row = createIconTextHeaderRow(iconRes, title, summary);

        if (rightLabel != null && !rightLabel.isEmpty()) {
            TextView tvRight = new TextView(context);
            tvRight.setText(rightLabel);
            tvRight.setTextSize(12.5f);
            tvRight.setTextColor(getAccent());
            tvRight.setTypeface(null, android.graphics.Typeface.BOLD);
            row.addView(tvRight);
        }
        card.addView(row);

        ProgressBar pb = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(Math.max(0, Math.min(100, percent)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            pb.setProgressTintList(ColorStateList.valueOf(getAccent()));
        }
        LinearLayout.LayoutParams pbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        pbLp.topMargin = dp(10);
        pb.setLayoutParams(pbLp);
        card.addView(pb);
        parent.addView(card);
        return card;
    }

    public LinearLayout addAccentColorCard(LinearLayout parent, String activeAccentKey, OnAccentSelectedListener listener) {
        LinearLayout card = createCardShell();
        LinearLayout headerRow = createIconTextHeaderRow(
                R.drawable.ic_palette,
                context.getString(R.string.settings_accent_color),
                context.getString(R.string.lbl_accent_color_desc));

        TextView tvActiveName = new TextView(context);
        tvActiveName.setText(activeAccentKey.toUpperCase(java.util.Locale.US));
        tvActiveName.setTextSize(12f);
        tvActiveName.setTextColor(color(R.color.art_text_secondary));
        tvActiveName.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvActiveName.setBackgroundResource(R.drawable.bg_button_subtle);
        headerRow.addView(tvActiveName);
        card.addView(headerRow);

        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(4);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gLp.topMargin = dp(12);
        grid.setLayoutParams(gLp);

        boolean dark = ThemeHelper.isDarkThemeActive(context, config);
        String[] keys = ThemeHelper.ACCENT_KEYS;
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            int swatchColor = ThemeHelper.resolveAccentColor(key, dark);
            boolean selected = key.equalsIgnoreCase(activeAccentKey);

            FrameLayout tile = new FrameLayout(context);
            GridLayout.LayoutParams tLp = new GridLayout.LayoutParams();
            tLp.width = 0;
            tLp.height = dp(42);
            tLp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            tLp.setMargins(dp(4), dp(4), dp(4), dp(4));
            tile.setLayoutParams(tLp);

            GradientDrawable gd = new GradientDrawable();
            gd.setShape(GradientDrawable.RECTANGLE);
            gd.setCornerRadius(dp(8));
            gd.setColor(swatchColor);
            if (selected) {
                gd.setStroke(dp(2), Color.WHITE);
            }
            tile.setBackground(gd);

            if (selected) {
                ImageView check = new ImageView(context);
                FrameLayout.LayoutParams cLp = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.TOP | Gravity.END);
                cLp.setMargins(0, dp(4), dp(4), 0);
                check.setLayoutParams(cLp);
                check.setImageResource(R.drawable.ic_check);
                tile.addView(check);
            }

            tile.setOnClickListener(v -> {
                if (listener != null) listener.onAccentSelected(key);
            });
            grid.addView(tile);
        }

        card.addView(grid);
        parent.addView(card);
        return card;
    }

    public LinearLayout addLiveThemePreviewCard(
            LinearLayout parent,
            int previewThemeMode,
            String previewAccentKey,
            String wallpaperKey,
            String wallpaperUri,
            boolean transparency,
            boolean rounded,
            boolean shadow,
            boolean hasPendingThemeChange,
            String modeLabel,
            Runnable onApplyTheme) {

        LinearLayout outer = createCardShell();

        FrameLayout stage = new FrameLayout(context);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(148));
        stage.setLayoutParams(stLp);
        stage.setBackgroundResource(R.drawable.bg_win11_preview_frame);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            stage.setClipToOutline(true);
        }

        ImageView ivWall = new ImageView(context);
        ivWall.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ivWall.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (wallpaperUri != null && !wallpaperUri.isEmpty()) {
            Bitmap bmp = IconCache.loadBitmapFromUri(context, wallpaperUri, 512);
            if (bmp != null) {
                ivWall.setImageBitmap(bmp);
            } else {
                ivWall.setImageResource(ThemeHelper.getWallpaperDrawableRes(wallpaperKey));
            }
        } else {
            ivWall.setImageResource(ThemeHelper.getWallpaperDrawableRes(wallpaperKey));
        }
        stage.addView(ivWall);

        boolean previewDark = ThemeHelper.isDarkModeValue(context, previewThemeMode);
        int winBg = previewDark
                ? (transparency ? 0xDD1E2634 : 0xFF1E2634)
                : (transparency ? 0xE6FFFFFF : 0xFFFFFFFF);
        int textMain = previewDark ? 0xFFF8FAFC : 0xFF0F172A;
        int textSub = previewDark ? 0xFF94A3B8 : 0xFF475569;
        int accent = ThemeHelper.resolveAccentColor(previewAccentKey, previewDark);

        LinearLayout miniWindow = new LinearLayout(context);
        miniWindow.setOrientation(LinearLayout.VERTICAL);
        miniWindow.setPadding(dp(14), dp(12), dp(14), dp(12));
        FrameLayout.LayoutParams mwLp = new FrameLayout.LayoutParams(dp(176), dp(96), Gravity.END | Gravity.BOTTOM);
        mwLp.setMargins(0, 0, dp(16), dp(22));
        miniWindow.setLayoutParams(mwLp);
        miniWindow.setBackground(ThemeHelper.createRoundedSolidDrawable(
                winBg, previewDark ? 0x44FFFFFF : 0x260F172A, dp(1), rounded ? dp(10) : 0f));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            miniWindow.setElevation(shadow ? dp(10) : 0f);
        }

        TextView mwTitle = new TextView(context);
        mwTitle.setText("HyperDesk Preview");
        mwTitle.setTextSize(11.5f);
        mwTitle.setTextColor(textMain);
        mwTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        miniWindow.addView(mwTitle);

        TextView mwSub = new TextView(context);
        mwSub.setText(modeLabel + " · " + previewAccentKey.toUpperCase(java.util.Locale.US));
        mwSub.setTextSize(10f);
        mwSub.setTextColor(textSub);
        miniWindow.addView(mwSub);

        View spacer = new View(context);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(1, 0, 1f));
        miniWindow.addView(spacer);

        View accentPill = new View(context);
        LinearLayout.LayoutParams apLp = new LinearLayout.LayoutParams(dp(56), dp(14));
        apLp.gravity = Gravity.END;
        accentPill.setLayoutParams(apLp);
        accentPill.setBackground(ThemeHelper.createRoundedSolidDrawable(
                accent, accent, 0, rounded ? dp(6) : 0f));
        miniWindow.addView(accentPill);

        stage.addView(miniWindow);

        // Mini taskbar bar at bottom of preview
        View miniTaskbar = new View(context);
        FrameLayout.LayoutParams tbLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(16), Gravity.BOTTOM);
        miniTaskbar.setLayoutParams(tbLp);
        miniTaskbar.setBackgroundColor(previewDark ? 0xCC111827 : 0xCCE2E8F0);
        stage.addView(miniTaskbar);

        outer.addView(stage);

        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fLp.topMargin = dp(10);
        footer.setLayoutParams(fLp);

        TextView tvStatus = new TextView(context);
        tvStatus.setText(hasPendingThemeChange
                ? context.getString(R.string.lbl_preview_pending, modeLabel)
                : context.getString(R.string.lbl_preview_synced));
        tvStatus.setTextSize(12f);
        tvStatus.setTextColor(hasPendingThemeChange ? accent : color(R.color.art_text_secondary));
        tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        footer.addView(tvStatus);

        if (hasPendingThemeChange) {
            Button btnApply = createStyledButton(context.getString(R.string.lbl_apply_theme), true);
            btnApply.setOnClickListener(v -> {
                if (onApplyTheme != null) onApplyTheme.run();
            });
            footer.addView(btnApply);
        }

        outer.addView(footer);
        parent.addView(outer);
        return outer;
    }

    public LinearLayout addDisplayLayoutPreviewCard(LinearLayout parent, int widthPx, int heightPx,
                                                    int scalePercent, String taskbarPos, boolean fullscreen) {
        LinearLayout card = createCardShell();
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.HORIZONTAL);
        body.setGravity(Gravity.CENTER_VERTICAL);

        FrameLayout monitor = new FrameLayout(context);
        int mW = widthPx >= heightPx ? dp(128) : dp(86);
        int mH = widthPx >= heightPx ? dp(78) : dp(112);
        LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(mW, mH);
        mLp.setMarginEnd(dp(16));
        monitor.setLayoutParams(mLp);
        monitor.setBackground(ThemeHelper.createRoundedSolidDrawable(
                color(R.color.art_surface_elevated), getAccent(), dp(2), dp(8)));

        View miniBar = new View(context);
        FrameLayout.LayoutParams barLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(10),
                "top".equals(taskbarPos) ? Gravity.TOP : Gravity.BOTTOM);
        barLp.setMargins(dp(4), dp(4), dp(4), dp(4));
        miniBar.setLayoutParams(barLp);
        miniBar.setBackgroundColor(getAccent());
        monitor.addView(miniBar);

        TextView tvMock = new TextView(context);
        tvMock.setText(scalePercent + "%");
        tvMock.setTextSize(12f);
        tvMock.setTextColor(color(R.color.art_text_primary));
        tvMock.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMock.setGravity(Gravity.CENTER);
        monitor.addView(tvMock, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        body.addView(monitor);

        LinearLayout metaCol = new LinearLayout(context);
        metaCol.setOrientation(LinearLayout.VERTICAL);
        metaCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvTitle = new TextView(context);
        tvTitle.setText(widthPx + " × " + heightPx + " px");
        tvTitle.setTextSize(15f);
        tvTitle.setTextColor(color(R.color.art_text_primary));
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        metaCol.addView(tvTitle);

        TextView tvDesc = new TextView(context);
        tvDesc.setText("UI Scale: " + scalePercent + "%\nTaskbar: " + taskbarPos.toUpperCase(java.util.Locale.US)
                + (fullscreen ? " · Fullscreen" : " · Standard Bars"));
        tvDesc.setTextSize(12f);
        tvDesc.setTextColor(color(R.color.art_text_secondary));
        tvDesc.setPadding(0, dp(4), 0, 0);
        metaCol.addView(tvDesc);

        body.addView(metaCol);
        card.addView(body);
        parent.addView(card);
        return card;
    }

    public Button createStyledButton(String label, boolean primary) {
        Button btn = new Button(context);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(12f);
        btn.setMinimumHeight(dp(34));
        btn.setMinHeight(dp(34));
        btn.setMinimumWidth(0);
        btn.setMinWidth(0);
        btn.setPadding(dp(14), dp(4), dp(14), dp(4));
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        if (primary) {
            btn.setBackground(ThemeHelper.createRoundedSolidDrawable(getAccent(), getAccent(), 0, dp(8)));
            btn.setTextColor(Color.WHITE);
        } else {
            btn.setBackgroundResource(R.drawable.bg_button_subtle);
            btn.setTextColor(color(R.color.art_text_primary));
        }
        return btn;
    }

    public void showChoiceDialog(String title, String[] labels, int checkedIndex, OnSelectListener listener) {
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    dialog.dismiss();
                    if (listener != null) listener.onSelected(which);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
