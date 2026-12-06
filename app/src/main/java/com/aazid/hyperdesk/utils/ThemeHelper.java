package com.aazid.hyperdesk.utils;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.aazid.hyperdesk.R;

public class ThemeHelper {

    public static final String[] ACCENT_KEYS = new String[]{
            "blue", "indigo", "emerald", "crimson", "amber", "teal", "violet", "rose"
    };

    public static void applyNightMode(ConfigManager cfg) {
        int mode = cfg.getThemeMode();
        if (mode == 1) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == 2) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public static boolean isDarkThemeActive(Context context, ConfigManager cfg) {
        int mode = cfg != null ? cfg.getThemeMode() : 0;
        return isDarkModeValue(context, mode);
    }

    public static boolean isDarkModeValue(Context context, int mode) {
        if (mode == 2) return true;
        if (mode == 1) return false;
        if (context == null) return false;
        int uiMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static int resolveAccentColor(String key, boolean dark) {
        if ("indigo".equals(key)) return dark ? 0xFF818CF8 : 0xFF4F46E5;
        if ("emerald".equals(key)) return dark ? 0xFF34D399 : 0xFF059669;
        if ("crimson".equals(key)) return dark ? 0xFFF87171 : 0xFFDC2626;
        if ("amber".equals(key)) return dark ? 0xFFFBBF24 : 0xFFD97706;
        if ("teal".equals(key)) return dark ? 0xFF2DD4BF : 0xFF0D9488;
        if ("violet".equals(key)) return dark ? 0xFFA78BFA : 0xFF7C3AED;
        if ("rose".equals(key)) return dark ? 0xFFFB7185 : 0xFFE11D48;
        return dark ? 0xFF60CDFF : 0xFF0078D4;
    }

    public static int getAccentColor(Context context, ConfigManager cfg) {
        boolean dark = isDarkThemeActive(context, cfg);
        return resolveAccentColor(cfg != null ? cfg.getAccentColorKey() : "blue", dark);
    }

    public static int getWallpaperDrawableRes(String key) {
        if ("midnight".equals(key)) return R.drawable.bg_wallpaper_midnight;
        if ("sunrise".equals(key)) return R.drawable.bg_wallpaper_sunrise;
        if ("emerald".equals(key)) return R.drawable.bg_wallpaper_emerald;
        return R.drawable.bg_wallpaper_bloom;
    }

    public static void applyWallpaper(Context context, ImageView ivWallpaper, ConfigManager cfg) {
        if (ivWallpaper == null) return;
        String uri = cfg.getWallpaperUri();
        if (uri != null && !uri.isEmpty()) {
            Bitmap bmp = IconCache.loadBitmapFromUri(context, uri, 1280);
            if (bmp != null) {
                ivWallpaper.setImageBitmap(bmp);
                return;
            }
        }
        ivWallpaper.setImageResource(getWallpaperDrawableRes(cfg.getWallpaperKey()));
    }

    public static GradientDrawable createRoundedSolidDrawable(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    public static void applySwitchAccent(SwitchCompat sw, int accentColor, boolean dark) {
        if (sw == null) return;
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        int thumbUnchecked = dark ? 0xFFCBD5E1 : 0xFF64748B;
        int trackUnchecked = dark ? 0xFF334155 : 0xFFCBD5E1;
        int trackChecked = Color.argb(110, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor));
        ColorStateList thumbTint = new ColorStateList(states, new int[]{accentColor, thumbUnchecked});
        ColorStateList trackTint = new ColorStateList(states, new int[]{trackChecked, trackUnchecked});
        if (sw.getThumbDrawable() != null) {
            DrawableCompat.setTintList(DrawableCompat.wrap(sw.getThumbDrawable()), thumbTint);
        }
        if (sw.getTrackDrawable() != null) {
            DrawableCompat.setTintList(DrawableCompat.wrap(sw.getTrackDrawable()), trackTint);
        }
    }

    public static int getDesktopIconSizePx(Context context, ConfigManager cfg) {
        int mode = cfg.getIconSizeMode();
        int resId = R.dimen.desktop_icon_size_medium;
        if (mode == 0) resId = R.dimen.desktop_icon_size_small;
        else if (mode == 2) resId = R.dimen.desktop_icon_size_large;
        return context.getResources().getDimensionPixelSize(resId);
    }
}
