package com.aazid.hyperdesk.settings;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.aazid.hyperdesk.AppManager;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.ai.AiApiClient;
import com.aazid.hyperdesk.ai.AiVoiceController;
import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.model.DesktopItem;
import com.aazid.hyperdesk.utils.ClipboardHelper;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.DisplayProfileHelper;
import com.aazid.hyperdesk.utils.IconCache;
import com.aazid.hyperdesk.utils.LocaleHelper;
import com.aazid.hyperdesk.utils.ReceiverCompat;
import com.aazid.hyperdesk.utils.SystemTrayHelper;
import com.aazid.hyperdesk.utils.ThemeHelper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SettingsPagesRenderer {

    public interface SettingsHost {
        void navigateTo(SettingsCategory category);
        void rerenderCurrentPage();
        void refreshSidebar();
        void recreateUi();
        void pickProfileAvatar();
        void pickCustomWallpaper();
        void pickCustomAppIcon(AppEntry app);
        void launchExportBackup();
        void launchImportBackup();
        int getPreviewThemeMode();
        void setPreviewThemeMode(int mode);
        String getPendingLanguageCode();
        void setPendingLanguageCode(String code);
    }

    private static final String GITHUB_REPO_URL = "https://github.com/ArtProject01-newera/HyperDesk-new-1";

    private final Activity activity;
    private final ConfigManager config;
    private final AppManager appManager;
    private final SettingsUiBuilder ui;
    private final SettingsHost host;

    private String appSearchQuery = "";

    public SettingsPagesRenderer(Activity activity, ConfigManager config, AppManager appManager,
                                 SettingsUiBuilder ui, SettingsHost host) {
        this.activity = activity;
        this.config = config;
        this.appManager = appManager;
        this.ui = ui;
        this.host = host;
    }

    public void renderCategory(LinearLayout container, SettingsCategory category) {
        container.removeAllViews();
        switch (category) {
            case HOME: renderHome(container); break;
            case PROFILE: renderProfile(container); break;
            case APPEARANCE: renderAppearance(container); break;
            case DESKTOP: renderDesktop(container); break;
            case TASKBAR: renderTaskbar(container); break;
            case START_MENU: renderStartMenu(container); break;
            case DISPLAY: renderDisplay(container); break;
            case APPS: renderApps(container); break;
            case WINDOWS: renderWindows(container); break;
            case BROWSER: renderBrowser(container); break;
            case FILE_MANAGER: renderFileManager(container); break;
            case NOTIFICATIONS: renderNotifications(container); break;
            case PRIVACY: renderPrivacy(container); break;
            case PERFORMANCE: renderPerformance(container); break;
            case STORAGE: renderStorage(container); break;
            case LANGUAGE: renderLanguage(container); break;
            case ABOUT: renderAbout(container); break;
        }
    }

    public void renderSearchResults(LinearLayout container, String query) {
        container.removeAllViews();
        List<SettingsCategory.SearchEntry> results = SettingsCategory.search(activity, query);
        if (results.isEmpty()) {
            ui.addInfoCard(container, R.drawable.ic_search,
                    activity.getString(R.string.settings_search_results_title),
                    activity.getString(R.string.settings_search_empty, query));
            return;
        }
        for (SettingsCategory.SearchEntry entry : results) {
            String title = activity.getString(entry.titleRes);
            String catTitle = activity.getString(entry.category.titleRes);
            ui.addNavRowCard(container, entry.category.iconRes, title,
                    catTitle + " · " + activity.getString(entry.category.descRes),
                    () -> host.navigateTo(entry.category));
        }
    }

    private void renderHome(LinearLayout c) {
        // User Profile Card
        LinearLayout profileCard = new LinearLayout(activity);
        profileCard.setOrientation(LinearLayout.HORIZONTAL);
        profileCard.setGravity(Gravity.CENTER_VERTICAL);
        profileCard.setBackgroundResource(R.drawable.bg_win11_card);
        profileCard.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pLp.bottomMargin = dp(10);
        profileCard.setLayoutParams(pLp);

        ImageView ivAvatar = new ImageView(activity);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        aLp.setMarginEnd(dp(14));
        ivAvatar.setLayoutParams(aLp);
        ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bindAvatarImage(ivAvatar);
        profileCard.addView(ivAvatar);

        LinearLayout pMeta = new LinearLayout(activity);
        pMeta.setOrientation(LinearLayout.VERTICAL);
        pMeta.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvName = new TextView(activity);
        tvName.setText(config.getUserName());
        tvName.setTextSize(16f);
        tvName.setTextColor(color(R.color.art_text_primary));
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);
        pMeta.addView(tvName);

        TextView tvSub = new TextView(activity);
        tvSub.setText(config.getDeviceName() + " · " + config.getUserSubtitle());
        tvSub.setTextSize(12f);
        tvSub.setTextColor(color(R.color.art_text_secondary));
        pMeta.addView(tvSub);
        profileCard.addView(pMeta);

        ImageView chev = new ImageView(activity);
        chev.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
        chev.setImageResource(R.drawable.ic_chevron_right);
        profileCard.addView(chev);
        profileCard.setOnClickListener(v -> host.navigateTo(SettingsCategory.PROFILE));
        c.addView(profileCard);

        // Device Information Overview
        ui.addSectionHeader(c, activity.getString(R.string.sec_device_overview));
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        boolean isDefaultHome = SystemTrayHelper.isHyperDeskDefaultLauncher(activity);
        ui.addInfoCard(c, R.drawable.ic_system_info, config.getDeviceName(),
                "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ") · "
                        + dm.widthPixels + "×" + dm.heightPixels + " px\n"
                        + SystemTrayHelper.getRamSummary(activity) + " · " + SystemTrayHelper.getStorageSummary() + "\n"
                        + (isDefaultHome ? activity.getString(R.string.default_launcher_active)
                        : activity.getString(R.string.default_launcher_inactive)));

        ui.addSectionHeader(c, activity.getString(R.string.sec_quick_access));
        for (SettingsCategory cat : SettingsCategory.getHomeGridCategories()) {
            ui.addNavRowCard(c, cat.iconRes,
                    activity.getString(cat.titleRes),
                    activity.getString(cat.descRes),
                    () -> host.navigateTo(cat));
        }
    }

    private void renderProfile(LinearLayout c) {
        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackgroundResource(R.drawable.bg_win11_card);
        hero.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.bottomMargin = dp(10);
        hero.setLayoutParams(hLp);

        ImageView ivAvatar = new ImageView(activity);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(dp(56), dp(56));
        aLp.setMarginEnd(dp(14));
        ivAvatar.setLayoutParams(aLp);
        ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bindAvatarImage(ivAvatar);
        hero.addView(ivAvatar);

        LinearLayout info = new LinearLayout(activity);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvUser = new TextView(activity);
        tvUser.setText(config.getUserName());
        tvUser.setTextSize(17f);
        tvUser.setTextColor(color(R.color.art_text_primary));
        tvUser.setTypeface(null, android.graphics.Typeface.BOLD);
        info.addView(tvUser);

        TextView tvDev = new TextView(activity);
        tvDev.setText(config.getDeviceName() + " · " + config.getUserSubtitle());
        tvDev.setTextSize(12.5f);
        tvDev.setTextColor(color(R.color.art_text_secondary));
        info.addView(tvDev);
        hero.addView(info);
        c.addView(hero);

        ui.addDualActionCard(c, R.drawable.ic_photos,
                activity.getString(R.string.lbl_profile_picture),
                activity.getString(R.string.lbl_profile_picture_desc),
                activity.getString(R.string.lbl_choose_image), true, host::pickProfileAvatar,
                activity.getString(R.string.lbl_reset), false, () -> {
                    config.setUserAvatarUri("");
                    host.refreshSidebar();
                    host.rerenderCurrentPage();
                });

        ui.addActionCard(c, R.drawable.ic_user_avatar,
                activity.getString(R.string.lbl_edit_profile),
                activity.getString(R.string.lbl_username) + ": " + config.getUserName()
                        + "\n" + activity.getString(R.string.lbl_device_name) + ": " + config.getDeviceName(),
                activity.getString(R.string.lbl_edit), true, this::showEditProfileDialog);

        ui.addInfoCard(c, R.drawable.ic_info,
                activity.getString(R.string.lbl_account_info),
                activity.getString(R.string.lbl_account_info_desc));

        ui.addSwitchCard(c, R.drawable.ic_start_win11,
                activity.getString(R.string.lbl_show_profile_start),
                activity.getString(R.string.lbl_show_profile_start_desc),
                config.isShowProfileInStart(), checked -> config.setShowProfileInStart(checked));

        ui.addSwitchCard(c, R.drawable.ic_system_info,
                activity.getString(R.string.lbl_show_device_name),
                activity.getString(R.string.lbl_show_device_name_desc),
                config.isShowDeviceName(), checked -> config.setShowDeviceName(checked));
    }

    private void renderAppearance(LinearLayout c) {
        int previewMode = host.getPreviewThemeMode();
        boolean pending = previewMode != config.getThemeMode();
        String[] modeLabels = new String[]{"System Default", "Light Mode", "Dark Mode"};
        int safeMode = Math.max(0, Math.min(2, previewMode));

        ui.addLiveThemePreviewCard(
                c,
                safeMode,
                config.getAccentColorKey(),
                config.getWallpaperKey(),
                config.getWallpaperUri(),
                config.isTransparencyEnabled(),
                config.isRoundedCornersEnabled(),
                config.isWindowShadowEnabled(),
                pending,
                modeLabels[safeMode],
                () -> {
                    config.setThemeMode(safeMode);
                    ThemeHelper.applyNightMode(config);
                    host.recreateUi();
                });

        ui.addDropdownCard(c, R.drawable.ic_palette,
                activity.getString(R.string.lbl_choose_mode),
                activity.getString(R.string.lbl_choose_mode_desc),
                modeLabels, safeMode, idx -> {
                    host.setPreviewThemeMode(idx);
                    host.rerenderCurrentPage();
                });

        ui.addAccentColorCard(c, config.getAccentColorKey(), accentKey -> {
            config.setAccentColorKey(accentKey);
            host.refreshSidebar();
            host.rerenderCurrentPage();
        });

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_transparency_effects),
                activity.getString(R.string.lbl_transparency_effects_desc),
                config.isTransparencyEnabled(), checked -> {
                    config.setTransparencyEnabled(checked);
                    host.rerenderCurrentPage();
                });

        ui.addSwitchCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_rounded_corners),
                activity.getString(R.string.lbl_rounded_corners_desc),
                config.isRoundedCornersEnabled(), checked -> {
                    config.setRoundedCornersEnabled(checked);
                    host.rerenderCurrentPage();
                });

        ui.addSwitchCard(c, R.drawable.ic_speed,
                activity.getString(R.string.lbl_ui_animations),
                activity.getString(R.string.lbl_ui_animations_desc),
                !config.isReduceAnimations(), checked -> config.setReduceAnimations(!checked));

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_window_shadow),
                activity.getString(R.string.lbl_window_shadow_desc),
                config.isWindowShadowEnabled(), checked -> {
                    config.setWindowShadowEnabled(checked);
                    host.rerenderCurrentPage();
                });

        String[] fontLabels = new String[]{"Small", "Normal", "Large", "Extra Large"};
        ui.addDropdownCard(c, R.drawable.ic_text_editor,
                activity.getString(R.string.lbl_font_size),
                activity.getString(R.string.lbl_font_size_desc),
                fontLabels, config.getFontSizeMode(), idx -> config.setFontSizeMode(idx));

        ui.addSliderCard(c, R.drawable.ic_brightness,
                activity.getString(R.string.lbl_ui_scale),
                activity.getString(R.string.lbl_ui_scale_desc, config.getDisplayScalePercent()),
                75, 140, config.getDisplayScalePercent(), "%",
                (value, finished) -> {
                    if (finished) {
                        config.setDisplayScalePercent(value);
                        host.rerenderCurrentPage();
                    }
                });
    }

    private void renderDesktop(LinearLayout c) {
        String[] wallKeys = new String[]{"bloom", "midnight", "sunrise", "emerald"};
        String[] wallLabels = new String[]{"Windows Bloom", "Midnight Blue", "Warm Sunrise", "Emerald Aurora"};
        int curWallIdx = 0;
        for (int i = 0; i < wallKeys.length; i++) {
            if (wallKeys[i].equals(config.getWallpaperKey())) { curWallIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_photos,
                activity.getString(R.string.lbl_wallpaper_preset),
                config.getWallpaperUri().isEmpty() ? wallLabels[curWallIdx] : "Custom image selected",
                wallLabels, curWallIdx, idx -> {
                    config.setWallpaperUri("");
                    config.setWallpaperKey(wallKeys[idx]);
                    host.rerenderCurrentPage();
                });

        ui.addDualActionCard(c, R.drawable.ic_photos,
                activity.getString(R.string.lbl_custom_wallpaper),
                config.getWallpaperUri().isEmpty() ? "Using built-in wallpaper" : config.getWallpaperUri(),
                activity.getString(R.string.lbl_choose_image), true, host::pickCustomWallpaper,
                activity.getString(R.string.lbl_reset), false, () -> {
                    config.setWallpaperUri("");
                    host.rerenderCurrentPage();
                });

        String[] iconSizes = new String[]{"Small", "Medium", "Large"};
        ui.addDropdownCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_desktop_icon_size),
                "Adjust icon dimensions on the desktop grid",
                iconSizes, config.getIconSizeMode(), idx -> config.setIconSizeMode(idx));

        String[] gridModes = new String[]{"Compact (More icons)", "Standard", "Spacious"};
        ui.addDropdownCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_desktop_grid),
                "Configure desktop cell column & row density",
                gridModes, config.getDesktopGridDensity(), idx -> config.setDesktopGridDensity(idx));

        String[] spacingModes = new String[]{"Tight", "Balanced", "Relaxed"};
        ui.addDropdownCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_icon_spacing),
                "Adjust breathing space between desktop icons",
                spacingModes, config.getDesktopIconSpacing(), idx -> config.setDesktopIconSpacing(idx));

        ui.addSwitchCard(c, R.drawable.ic_text_editor,
                activity.getString(R.string.lbl_icon_label),
                activity.getString(R.string.lbl_icon_label_desc),
                config.isShowDesktopLabels(), checked -> config.setShowDesktopLabels(checked));

        ui.addSwitchCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_auto_arrange),
                activity.getString(R.string.lbl_auto_arrange_desc),
                config.isAutoArrangeDesktop(), checked -> config.setAutoArrangeDesktop(checked));

        ui.addSwitchCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_show_desktop_icons),
                activity.getString(R.string.lbl_show_desktop_icons_desc),
                config.isShowDesktopIcons(), checked -> config.setShowDesktopIcons(checked));

        ui.addSwitchCard(c, R.drawable.ic_list,
                activity.getString(R.string.lbl_desktop_context_menu),
                activity.getString(R.string.lbl_desktop_context_menu_desc),
                config.isDesktopContextMenuEnabled(), checked -> config.setDesktopContextMenuEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_system_info,
                activity.getString(R.string.lbl_desktop_widgets),
                activity.getString(R.string.lbl_desktop_widgets_desc),
                config.isShowDesktopWidgets(), checked -> config.setShowDesktopWidgets(checked));

        ui.addActionCard(c, R.drawable.ic_add,
                activity.getString(R.string.lbl_add_widget_now),
                "Place System Monitor, Sticky Note, or Quick Tools onto workspace " + (config.getActiveWorkspace() + 1),
                activity.getString(R.string.lbl_add_widget_now), false, this::showAddWidgetDialog);

        ui.addDualActionCard(c, R.drawable.ic_storage,
                "Desktop Layout Backup",
                "Save or restore desktop shortcuts, widgets, and export/import full JSON configuration",
                activity.getString(R.string.lbl_backup_layout), true, () -> {
                    boolean ok = config.backupDesktopLayout();
                    toast(ok ? "Desktop snapshot saved" : "Desktop layout is empty");
                },
                activity.getString(R.string.lbl_restore_layout), false, () -> {
                    boolean ok = config.restoreDesktopLayout();
                    toast(ok ? "Desktop snapshot restored" : "No saved snapshot found");
                });

        ui.addDualActionCard(c, R.drawable.ic_download,
                "JSON Backup & Restore",
                "Save all launcher settings to a portable .json file",
                activity.getString(R.string.settings_backup_export), true, host::launchExportBackup,
                activity.getString(R.string.settings_backup_import), false, host::launchImportBackup);
    }

    private void renderTaskbar(LinearLayout c) {
        String[] posLabels = new String[]{"Bottom", "Top"};
        int posIdx = "top".equals(config.getTaskbarPosition()) ? 1 : 0;
        ui.addDropdownCard(c, R.drawable.ic_taskbar,
                activity.getString(R.string.lbl_taskbar_position),
                "Dock the taskbar along the bottom or top edge",
                posLabels, posIdx, idx -> config.setTaskbarPosition(idx == 1 ? "top" : "bottom"));

        String[] sizeLabels = new String[]{"Compact (44dp)", "Standard (52dp)", "Large (60dp)"};
        ui.addDropdownCard(c, R.drawable.ic_taskbar,
                activity.getString(R.string.lbl_taskbar_size),
                "Adjust taskbar bar height and touch targets",
                sizeLabels, config.getTaskbarSizeMode(), idx -> config.setTaskbarSizeMode(idx));

        ui.addSwitchCard(c, R.drawable.ic_palette,
                activity.getString(R.string.lbl_taskbar_transparency),
                "Use translucent acrylic surface on the taskbar",
                config.isTaskbarTransparent(), checked -> config.setTaskbarTransparent(checked));

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_taskbar_auto_hide),
                activity.getString(R.string.lbl_taskbar_auto_hide_desc),
                config.isTaskbarAutoHide(), checked -> config.setTaskbarAutoHide(checked));

        ui.addSwitchCard(c, R.drawable.ic_taskbar,
                activity.getString(R.string.lbl_taskbar_centered),
                "Center Start Menu and pinned apps like Windows 11",
                config.isTaskbarCentered(), checked -> config.setTaskbarCentered(checked));

        ui.addSwitchCard(c, R.drawable.ic_search,
                activity.getString(R.string.lbl_taskbar_search),
                "Show quick Search button on the taskbar",
                config.isTaskbarShowSearch(), checked -> config.setTaskbarShowSearch(checked));

        ui.addSwitchCard(c, R.drawable.ic_clock,
                activity.getString(R.string.lbl_taskbar_clock),
                "Display system clock & date in the system tray",
                config.isTaskbarShowClock(), checked -> config.setTaskbarShowClock(checked));

        ui.addSwitchCard(c, R.drawable.ic_battery,
                activity.getString(R.string.lbl_taskbar_battery),
                "Display battery percentage & charging state",
                config.isTaskbarShowBattery(), checked -> config.setTaskbarShowBattery(checked));

        ui.addSwitchCard(c, R.drawable.ic_wifi,
                activity.getString(R.string.lbl_taskbar_wifi),
                "Display Wi-Fi connectivity status icon",
                config.isTaskbarShowWifi(), checked -> config.setTaskbarShowWifi(checked));

        ui.addSwitchCard(c, R.drawable.ic_bell,
                activity.getString(R.string.lbl_taskbar_notifs),
                "Display Notification Center bell and unread badge",
                config.isTaskbarShowNotifications(), checked -> config.setTaskbarShowNotifications(checked));

        ui.addSwitchCard(c, R.drawable.ic_app_installer,
                activity.getString(R.string.lbl_taskbar_auto_add_new),
                activity.getString(R.string.lbl_taskbar_auto_add_new_desc),
                config.isTaskbarAutoAddNewApps(), checked -> config.setTaskbarAutoAddNewApps(checked));

        ui.addSwitchCard(c, R.drawable.ic_history,
                activity.getString(R.string.lbl_taskbar_show_recent),
                activity.getString(R.string.lbl_taskbar_show_recent_desc),
                config.isTaskbarShowRecentApps(), checked -> config.setTaskbarShowRecentApps(checked));

        ui.addActionCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_pinned_apps),
                config.getPinnedApps().size() + " apps pinned to Taskbar & Start",
                activity.getString(R.string.lbl_manage), true, this::showPinnedAppsManagerDialog);

        ui.addActionCard(c, R.drawable.ic_refresh,
                activity.getString(R.string.lbl_restore_default_taskbar),
                activity.getString(R.string.lbl_restore_default_taskbar_desc),
                activity.getString(R.string.lbl_reset), false, () -> {
                    config.restoreDefaultTaskbar(appManager.buildVerifiedDefaultTaskbarPins());
                    toast(activity.getString(R.string.taskbar_default_restored));
                    host.rerenderCurrentPage();
                });
    }

    private void renderStartMenu(LinearLayout c) {
        String[] layoutLabels = new String[]{"Default (Balanced)", "More Pins (Extra columns)", "Compact (Hide Recommended)"};
        ui.addDropdownCard(c, R.drawable.ic_start_win11,
                activity.getString(R.string.lbl_start_layout),
                "Choose how pinned and recommended apps appear in Start",
                layoutLabels, config.getStartMenuLayout(), idx -> config.setStartMenuLayout(idx));

        ui.addActionCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_pinned_apps),
                config.getPinnedApps().size() + " pinned apps",
                activity.getString(R.string.lbl_manage), true, this::showPinnedAppsManagerDialog);

        ui.addSwitchCard(c, R.drawable.ic_bookmark,
                activity.getString(R.string.lbl_start_recommended),
                "Display frequently launched apps in Start Menu",
                config.isStartShowRecommended(), checked -> config.setStartShowRecommended(checked));

        ui.addSwitchCard(c, R.drawable.ic_history,
                activity.getString(R.string.lbl_start_recent),
                "Display recently opened files in the Recommended list",
                config.isStartShowRecent(), checked -> config.setStartShowRecent(checked));

        ui.addSwitchCard(c, R.drawable.ic_search,
                activity.getString(R.string.lbl_start_suggestions),
                "Offer web search fallback when pressing Search in Start",
                config.isStartSearchSuggestions(), checked -> config.setStartSearchSuggestions(checked));

        ui.addSwitchCard(c, R.drawable.ic_user_avatar,
                activity.getString(R.string.lbl_show_profile_start),
                activity.getString(R.string.lbl_show_profile_start_desc),
                config.isShowProfileInStart(), checked -> config.setShowProfileInStart(checked));

        ui.addSwitchCard(c, R.drawable.ic_power,
                activity.getString(R.string.lbl_start_power),
                "Show Power & Session options button in Start footer",
                config.isStartShowPowerMenu(), checked -> config.setStartShowPowerMenu(checked));

        ui.addSwitchCard(c, R.drawable.ic_speed,
                activity.getString(R.string.lbl_start_animation),
                "Animate Start Menu opening and closing",
                config.isStartMenuAnimation(), checked -> config.setStartMenuAnimation(checked));
    }

    private void renderDisplay(LinearLayout c) {
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        float refreshRate = 60f;
        try {
            android.view.Display display = activity.getWindowManager().getDefaultDisplay();
            if (display != null) refreshRate = display.getRefreshRate();
        } catch (Exception ignored) {
        }

        ui.addDisplayLayoutPreviewCard(c, dm.widthPixels, dm.heightPixels,
                config.getDisplayScalePercent(), config.getTaskbarPosition(), config.isFullscreenMode());

        ui.addInfoCard(c, R.drawable.ic_brightness,
                activity.getString(R.string.lbl_display_resolution),
                dm.widthPixels + " × " + dm.heightPixels + " px · "
                        + Math.round(dm.widthPixels / dm.density) + " × " + Math.round(dm.heightPixels / dm.density) + " dp · "
                        + dm.densityDpi + " dpi (" + String.format(Locale.US, "%.0f Hz", refreshRate) + ")");

        String[] profileKeys = new String[]{
                DisplayProfileHelper.PROFILE_AUTO,
                DisplayProfileHelper.PROFILE_PHONE_COMPACT,
                DisplayProfileHelper.PROFILE_PHONE_STANDARD,
                DisplayProfileHelper.PROFILE_TABLET_HD,
                DisplayProfileHelper.PROFILE_DESKTOP_PC
        };
        String[] profileLabels = new String[]{
                DisplayProfileHelper.getProfileDisplayLabel(activity, DisplayProfileHelper.PROFILE_AUTO),
                DisplayProfileHelper.getProfileDisplayLabel(activity, DisplayProfileHelper.PROFILE_PHONE_COMPACT),
                DisplayProfileHelper.getProfileDisplayLabel(activity, DisplayProfileHelper.PROFILE_PHONE_STANDARD),
                DisplayProfileHelper.getProfileDisplayLabel(activity, DisplayProfileHelper.PROFILE_TABLET_HD),
                DisplayProfileHelper.getProfileDisplayLabel(activity, DisplayProfileHelper.PROFILE_DESKTOP_PC)
        };
        int pIdx = 0;
        for (int i = 0; i < profileKeys.length; i++) {
            if (profileKeys[i].equals(config.getDisplayProfile())) { pIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_display_density),
                "Current multiplier: " + String.format(Locale.US, "%.2fx", DisplayProfileHelper.getProfileMultiplier(activity, config)),
                profileLabels, pIdx, idx -> {
                    config.setDisplayProfile(profileKeys[idx]);
                    host.rerenderCurrentPage();
                });

        ui.addSliderCard(c, R.drawable.ic_brightness,
                activity.getString(R.string.settings_display_profile),
                activity.getString(R.string.lbl_ui_scale_desc, config.getDisplayScalePercent()),
                75, 140, config.getDisplayScalePercent(), "%",
                (val, finished) -> {
                    if (finished) {
                        config.setDisplayScalePercent(val);
                        host.rerenderCurrentPage();
                    }
                });

        String[] orientLabels = new String[]{"Auto-Rotate (System)", "Locked Portrait", "Locked Landscape"};
        ui.addDropdownCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_screen_orientation),
                "Control desktop rotation lock",
                orientLabels, config.getScreenOrientationMode(), idx -> config.setScreenOrientationMode(idx));

        String[] fontLabels = new String[]{"Small (0.9x)", "Normal (1.0x)", "Large (1.12x)", "Extra Large (1.24x)"};
        ui.addDropdownCard(c, R.drawable.ic_text_editor,
                activity.getString(R.string.lbl_font_size),
                activity.getString(R.string.lbl_font_size_desc),
                fontLabels, config.getFontSizeMode(), idx -> config.setFontSizeMode(idx));

        ui.addSwitchCard(c, R.drawable.ic_maximize,
                activity.getString(R.string.lbl_fullscreen_mode),
                activity.getString(R.string.lbl_fullscreen_mode_desc),
                config.isFullscreenMode(), checked -> {
                    config.setFullscreenMode(checked);
                    host.rerenderCurrentPage();
                });

        ui.addActionCard(c, R.drawable.ic_info,
                activity.getString(R.string.lbl_display_notice),
                activity.getString(R.string.lbl_display_notice_desc),
                activity.getString(R.string.lbl_open_android_settings), false,
                () -> SystemTrayHelper.openAndroidSettings(activity, Settings.ACTION_DISPLAY_SETTINGS));
    }

    private void renderApps(LinearLayout c) {
        boolean isDefaultHome = SystemTrayHelper.isHyperDeskDefaultLauncher(activity);
        ui.addActionCard(c, R.drawable.ic_home,
                activity.getString(R.string.lbl_default_launcher_status),
                isDefaultHome ? activity.getString(R.string.default_launcher_active)
                        : activity.getString(R.string.default_launcher_inactive),
                activity.getString(R.string.set_default_launcher), !isDefaultHome,
                () -> SystemTrayHelper.openAndroidSettings(activity, Settings.ACTION_HOME_SETTINGS));

        ui.addSwitchCard(c, R.drawable.ic_webapp,
                activity.getString(R.string.lbl_webapp_floating),
                "Launch web shortcuts and searches inside floating windows",
                config.isWebAppFloatingDefault(), checked -> config.setWebAppFloatingDefault(checked));

        ui.addSwitchCard(c, R.drawable.ic_shield,
                activity.getString(R.string.lbl_confirm_external),
                "Prompt confirmation before leaving HyperDesk for an external Android app",
                config.isConfirmExternalLaunch(), checked -> config.setConfirmExternalLaunch(checked));

        ui.addActionCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_pinned_apps),
                config.getPinnedApps().size() + " pinned applications",
                activity.getString(R.string.lbl_manage), true, this::showPinnedAppsManagerDialog);

        // Recent launch stats
        List<AppEntry> rec = appManager.getRecommendedApps();
        StringBuilder recText = new StringBuilder();
        for (AppEntry e : rec) {
            if (e.launchCount > 0) {
                if (recText.length() > 0) recText.append("\n");
                recText.append("• ").append(e.label).append(" (").append(e.launchCount).append("×)");
            }
        }
        ui.addActionCard(c, R.drawable.ic_history,
                activity.getString(R.string.lbl_recent_apps_stats),
                recText.length() > 0 ? recText.toString() : "No app launch history recorded yet.",
                activity.getString(R.string.lbl_reset), false, () -> {
                    config.clearLaunchCounts();
                    toast("Launch statistics reset");
                    host.rerenderCurrentPage();
                });

        renderAiSettingsSection(c);

        // Searchable Installed Apps Section
        ui.addSectionHeader(c, activity.getString(R.string.lbl_installed_apps));

        LinearLayout searchRow = new LinearLayout(activity);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setBackgroundResource(R.drawable.bg_win11_input);
        searchRow.setPadding(dp(12), dp(6), dp(12), dp(6));
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        srLp.bottomMargin = dp(10);
        searchRow.setLayoutParams(srLp);

        EditText etAppFilter = new EditText(activity);
        etAppFilter.setBackground(null);
        etAppFilter.setHint("Filter installed & built-in apps…");
        etAppFilter.setText(appSearchQuery);
        etAppFilter.setSelection(appSearchQuery.length());
        etAppFilter.setTextSize(13f);
        etAppFilter.setSingleLine(true);
        etAppFilter.setTextColor(color(R.color.art_text_primary));
        etAppFilter.setHintTextColor(color(R.color.art_text_secondary));
        etAppFilter.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        searchRow.addView(etAppFilter);
        c.addView(searchRow);

        LinearLayout listHost = new LinearLayout(activity);
        listHost.setOrientation(LinearLayout.VERTICAL);
        c.addView(listHost);

        Runnable populateAppsList = () -> {
            listHost.removeAllViews();
            List<AppEntry> matches = appManager.searchApps(appSearchQuery);
            int cap = Math.min(matches.size(), 30);
            if (matches.isEmpty()) {
                ui.addInfoCard(listHost, R.drawable.ic_grid, "No apps found", "Try a different app name or package.");
                return;
            }
            for (int i = 0; i < cap; i++) {
                AppEntry app = matches.get(i);
                LinearLayout rowCard = new LinearLayout(activity);
                rowCard.setOrientation(LinearLayout.HORIZONTAL);
                rowCard.setGravity(Gravity.CENTER_VERTICAL);
                rowCard.setBackgroundResource(R.drawable.bg_win11_card);
                rowCard.setPadding(dp(14), dp(10), dp(14), dp(10));
                LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rcLp.bottomMargin = dp(6);
                rowCard.setLayoutParams(rcLp);

                ImageView iv = new ImageView(activity);
                LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(32), dp(32));
                iLp.setMarginEnd(dp(12));
                iv.setLayoutParams(iLp);
                appManager.bindAppIcon(iv, app);
                rowCard.addView(iv);

                LinearLayout txtCol = new LinearLayout(activity);
                txtCol.setOrientation(LinearLayout.VERTICAL);
                txtCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvName = new TextView(activity);
                tvName.setText(app.label);
                tvName.setTextSize(13.5f);
                tvName.setTextColor(color(R.color.art_text_primary));
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                txtCol.addView(tvName);

                TextView tvPkg = new TextView(activity);
                tvPkg.setText(app.isBuiltin ? ("Built-in · " + app.builtinKey) : app.packageName);
                tvPkg.setTextSize(11f);
                tvPkg.setTextColor(color(R.color.art_text_secondary));
                txtCol.addView(tvPkg);

                rowCard.addView(txtCol);

                ImageView chev = new ImageView(activity);
                chev.setLayoutParams(new LinearLayout.LayoutParams(dp(16), dp(16)));
                chev.setImageResource(R.drawable.ic_chevron_right);
                rowCard.addView(chev);

                rowCard.setOnClickListener(v -> showAppActionsDialog(app));
                listHost.addView(rowCard);
            }
            if (matches.size() > cap) {
                ui.addInfoCard(listHost, R.drawable.ic_info,
                        "Showing first " + cap + " of " + matches.size() + " apps",
                        "Type in the filter box above to narrow down specific packages.");
            }
        };

        populateAppsList.run();
        etAppFilter.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                appSearchQuery = s.toString();
                populateAppsList.run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void renderWindows(LinearLayout c) {
        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_floating_window),
                "Open built-in apps inside resizable desktop windows instead of maximized",
                config.isFloatingWindowEnabled(), checked -> config.setFloatingWindowEnabled(checked));

        String[] sizeLabels = new String[]{"Compact", "Standard", "Large", "Maximized"};
        ui.addDropdownCard(c, R.drawable.ic_maximize,
                activity.getString(R.string.lbl_default_window_size),
                "Initial size for newly opened windows",
                sizeLabels, config.getDefaultWindowSize(), idx -> config.setDefaultWindowSize(idx));

        ui.addSwitchCard(c, R.drawable.ic_speed,
                activity.getString(R.string.lbl_window_animation),
                "Animate windows smoothly when opening",
                config.isWindowAnimationEnabled(), checked -> config.setWindowAnimationEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_palette,
                activity.getString(R.string.lbl_window_transparency),
                "Apply subtle acrylic translucency to window chrome",
                config.isWindowTransparencyEnabled(), checked -> config.setWindowTransparencyEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_snap_left,
                activity.getString(R.string.lbl_snap_layout),
                "Enable left/right titlebar snap buttons and screen-edge snapping",
                config.isSnapLayoutEnabled(), checked -> config.setSnapLayoutEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_window_shadow),
                activity.getString(R.string.lbl_window_shadow_desc),
                config.isWindowShadowEnabled(), checked -> config.setWindowShadowEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_list,
                activity.getString(R.string.lbl_window_switching),
                "Show Window Switcher button on the taskbar",
                config.isWindowSwitchingEnabled(), checked -> config.setWindowSwitchingEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_remember_window_pos),
                "Restore each app window to its last dragged coordinates and size",
                config.isRememberWindowPosition(), checked -> config.setRememberWindowPosition(checked));
    }

    private void renderBrowser(LinearLayout c) {
        String[] engines = new String[]{"google", "duckduckgo", "bing", "brave", "ecosia"};
        String[] engineLabels = new String[]{"Google", "DuckDuckGo", "Microsoft Bing", "Brave Search", "Ecosia"};
        int eIdx = 0;
        for (int i = 0; i < engines.length; i++) {
            if (engines[i].equals(config.getBrowserSearchEngine())) { eIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_search,
                activity.getString(R.string.lbl_search_engine),
                engineLabels[eIdx],
                engineLabels, eIdx, idx -> config.setBrowserSearchEngine(engines[idx]));

        ui.addActionCard(c, R.drawable.ic_browser,
                activity.getString(R.string.lbl_homepage),
                config.getBrowserHomepage(),
                activity.getString(R.string.lbl_edit), false, this::showEditHomepageDialog);

        String[] dlFolders = new String[]{"Downloads", "Documents", "Pictures"};
        int dlIdx = 0;
        for (int i = 0; i < dlFolders.length; i++) {
            if (dlFolders[i].equalsIgnoreCase(config.getBrowserDownloadFolder())) { dlIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_download,
                activity.getString(R.string.lbl_download_location),
                "Public Android directory used by browser downloads",
                dlFolders, dlIdx, idx -> config.setBrowserDownloadFolder(dlFolders[idx]));

        String[] bThemes = new String[]{"Follow HyperDesk Theme", "Light Web Pages", "Dark Web Pages (API 33+)"};
        ui.addDropdownCard(c, R.drawable.ic_palette,
                activity.getString(R.string.lbl_browser_theme),
                "Preferred web page color scheme",
                bThemes, config.getBrowserThemeMode(), idx -> config.setBrowserThemeMode(idx));

        ui.addSwitchCard(c, R.drawable.ic_desktop_workspace,
                activity.getString(R.string.lbl_browser_desktop_mode),
                "Request desktop sites by default when opening tabs",
                config.isBrowserDesktopModeDefault(), checked -> config.setBrowserDesktopModeDefault(checked));

        ui.addSwitchCard(c, R.drawable.ic_history,
                activity.getString(R.string.lbl_browser_history_save),
                "Record visited sites in browser history",
                config.isBrowserSaveHistory(), checked -> config.setBrowserSaveHistory(checked));

        ui.addSwitchCard(c, R.drawable.ic_shield,
                activity.getString(R.string.lbl_browser_cookies),
                "Allow third-party site cookies inside WebView",
                config.isBrowserThirdPartyCookies(), checked -> config.setBrowserThirdPartyCookies(checked));

        ui.addSwitchCard(c, R.drawable.ic_browser,
                activity.getString(R.string.lbl_browser_js),
                "Run JavaScript on loaded web pages",
                config.isBrowserJsEnabled(), checked -> config.setBrowserJsEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_browser_popups),
                "Allow sites to open JavaScript pop-up windows",
                config.isBrowserAllowPopups(), checked -> config.setBrowserAllowPopups(checked));

        ui.addDualActionCard(c, R.drawable.ic_delete,
                activity.getString(R.string.lbl_clear_cache),
                "History entries: " + config.getBrowserHistory().length() + " · Clear WebView cache & history",
                activity.getString(R.string.lbl_clear_cache), false, () -> {
                    clearWebViewCacheAndCookies(false);
                    toast("Browser cache cleared");
                },
                activity.getString(R.string.lbl_clear_history), false, () -> {
                    config.clearBrowserHistory();
                    toast("Browser history cleared");
                    host.rerenderCurrentPage();
                });

        ui.addActionCard(c, R.drawable.ic_bookmark,
                activity.getString(R.string.lbl_manage_bookmarks),
                config.getBookmarks().length() + " saved bookmarks",
                activity.getString(R.string.lbl_manage), true, this::showBookmarksManagerDialog);
    }

    private void renderFileManager(LinearLayout c) {
        String[] folderKeys = new String[]{"root", "downloads", "documents", "pictures", "music", "videos"};
        String[] folderLabels = new String[]{"Internal Storage Root", "Downloads", "Documents", "Pictures", "Music", "Videos"};
        int fIdx = 0;
        for (int i = 0; i < folderKeys.length; i++) {
            if (folderKeys[i].equals(config.getFmDefaultFolder())) { fIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_folder,
                activity.getString(R.string.lbl_fm_default_folder),
                folderLabels[fIdx],
                folderLabels, fIdx, idx -> config.setFmDefaultFolder(folderKeys[idx]));

        String[] viewModes = new String[]{"List View", "Grid View"};
        ui.addDropdownCard(c, R.drawable.ic_grid,
                activity.getString(R.string.lbl_fm_view_mode),
                "Default layout when opening File Manager",
                viewModes, config.isFmGridView() ? 1 : 0, idx -> config.setFmGridView(idx == 1));

        ui.addSwitchCard(c, R.drawable.ic_file_manager,
                activity.getString(R.string.lbl_fm_show_hidden),
                "Show dotfiles and hidden folders in directory listings",
                config.isFmShowHiddenFiles(), checked -> config.setFmShowHiddenFiles(checked));

        String[] sortLabels = new String[]{"Name (A–Z)", "Size (Largest First)", "Date Modified (Newest)"};
        ui.addDropdownCard(c, R.drawable.ic_list,
                activity.getString(R.string.lbl_fm_sort),
                sortLabels[config.getFmSortMode()],
                sortLabels, config.getFmSortMode(), idx -> config.setFmSortMode(idx));

        ui.addSwitchCard(c, R.drawable.ic_photos,
                activity.getString(R.string.lbl_fm_preview),
                "Decode APK app icons & preview metadata in file listings",
                config.isFmFilePreviewEnabled(), checked -> config.setFmFilePreviewEnabled(checked));

        renderStorageBarCard(c);

        ui.addInfoCard(c, R.drawable.ic_download,
                activity.getString(R.string.lbl_download_location),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath());
    }

    private void renderNotifications(LinearLayout c) {
        ui.addSwitchCard(c, R.drawable.ic_bell,
                activity.getString(R.string.lbl_notif_center),
                "Enable Notification Center panel and status bar counter",
                config.isNotifCenterEnabled(), checked -> config.setNotifCenterEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_notif_popup),
                "Allow popup alert banners for launcher notifications",
                config.isNotifPopupEnabled(), checked -> config.setNotifPopupEnabled(checked));

        boolean hasListener = hasNotificationListenerAccess();
        ui.addSwitchCard(c, R.drawable.ic_bell,
                activity.getString(R.string.lbl_notif_bridge),
                hasListener ? "Android Notification Listener connected"
                        : "Requires Android Notification Access permission",
                config.isNotifAppBridgeEnabled(), checked -> config.setNotifAppBridgeEnabled(checked));

        ui.addActionCard(c, R.drawable.ic_shield,
                activity.getString(R.string.notifications_enable_access),
                hasListener ? activity.getString(R.string.lbl_granted) : activity.getString(R.string.lbl_not_granted),
                activity.getString(R.string.lbl_open_android_settings), !hasListener,
                () -> SystemTrayHelper.openAndroidSettings(activity, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));

        ui.addSwitchCard(c, R.drawable.ic_add,
                activity.getString(R.string.lbl_notif_badge),
                "Show red unread count badges on desktop & Start Menu icons",
                config.isNotifBadgeEnabled(), checked -> config.setNotifBadgeEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_volume,
                activity.getString(R.string.lbl_notif_sound),
                "Play sound alerts for internal HyperDesk notifications",
                config.isNotifSoundEnabled(), checked -> config.setNotifSoundEnabled(checked));

        String dndStatus = getDndStatusSummary();
        ui.addActionCard(c, R.drawable.ic_bell,
                activity.getString(R.string.lbl_dnd_shortcut),
                dndStatus,
                activity.getString(R.string.lbl_open_android_settings), false, this::openDndSettings);
    }

    private void renderPrivacy(LinearLayout c) {
        boolean notifGranted = hasNotificationListenerAccess();
        ui.addActionCard(c, R.drawable.ic_bell,
                activity.getString(R.string.lbl_perm_notif),
                notifGranted ? activity.getString(R.string.lbl_granted) : activity.getString(R.string.lbl_not_granted),
                activity.getString(R.string.lbl_manage), !notifGranted,
                () -> SystemTrayHelper.openAndroidSettings(activity, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));

        boolean storageGranted = hasAllFilesAccess();
        ui.addActionCard(c, R.drawable.ic_folder,
                activity.getString(R.string.lbl_perm_storage),
                storageGranted ? activity.getString(R.string.lbl_granted) : activity.getString(R.string.lbl_not_granted),
                activity.getString(R.string.lbl_manage), !storageGranted, this::openStoragePermissionSettings);

        boolean writeSettingsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.System.canWrite(activity);
        ui.addActionCard(c, R.drawable.ic_brightness,
                activity.getString(R.string.lbl_perm_write_settings),
                writeSettingsGranted ? activity.getString(R.string.lbl_granted) : activity.getString(R.string.lbl_not_granted),
                activity.getString(R.string.lbl_manage), !writeSettingsGranted,
                () -> SystemTrayHelper.requestWriteSettingsPermission(activity));

        boolean btGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ContextCompat.checkSelfPermission(activity, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        ui.addActionCard(c, R.drawable.ic_bluetooth,
                activity.getString(R.string.lbl_perm_bluetooth),
                btGranted ? activity.getString(R.string.lbl_granted) : activity.getString(R.string.lbl_not_granted),
                activity.getString(R.string.lbl_open_android_settings), false, () -> appManager.openAppInfo(activity.getPackageName()));

        ui.addActionCard(c, R.drawable.ic_app_settings,
                activity.getString(R.string.lbl_app_permissions_page),
                "Inspect or revoke any Android permission granted to HyperDesk",
                activity.getString(R.string.open), false, () -> appManager.openAppInfo(activity.getPackageName()));

        ui.addSwitchCard(c, R.drawable.ic_history,
                activity.getString(R.string.lbl_browser_history_save),
                "Browser privacy setting (also editable in Browser Settings)",
                config.isBrowserSaveHistory(), checked -> config.setBrowserSaveHistory(checked));

        ui.addActionCard(c, R.drawable.ic_delete,
                activity.getString(R.string.lbl_clear_temp_data),
                "Clear icon cache, browser cache & history, recent files list, and clipboard history",
                activity.getString(R.string.lbl_clear), false, () -> new AlertDialog.Builder(activity)
                        .setTitle(R.string.lbl_clear_temp_data)
                        .setMessage("This clears cached icons, browser cache/history, recent file shortcuts, and clipboard history without deleting personal files or desktop layouts.")
                        .setPositiveButton(R.string.lbl_clear, (d, w) -> {
                            IconCache.getInstance(activity).clear();
                            clearWebViewCacheAndCookies(true);
                            config.clearBrowserHistory();
                            config.clearRecentFiles();
                            ClipboardHelper.getInstance().clearFileClipboard();
                            toast("Temporary launcher data cleared");
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());

        ui.addInfoCard(c, R.drawable.ic_shield,
                activity.getString(R.string.lbl_privacy_disclosure),
                activity.getString(R.string.lbl_privacy_disclosure_desc));

        String secPatch = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? Build.VERSION.SECURITY_PATCH : "Pre-M API";
        ui.addInfoCard(c, R.drawable.ic_info,
                activity.getString(R.string.lbl_security_info),
                "Android " + Build.VERSION.RELEASE + " · Security Patch: " + secPatch
                        + "\nDefault Home Launcher: "
                        + (SystemTrayHelper.isHyperDeskDefaultLauncher(activity) ? "Active" : "Inactive"));
    }

    private void renderPerformance(LinearLayout c) {
        ui.addSwitchCard(c, R.drawable.ic_speed,
                activity.getString(R.string.lbl_low_ram),
                activity.getString(R.string.lbl_low_ram_desc),
                config.isLowRamMode(activity), checked -> {
                    config.setLowRamMode(checked);
                    if (checked) IconCache.getInstance(activity).clear();
                });

        ui.addSwitchCard(c, R.drawable.ic_window,
                activity.getString(R.string.lbl_reduce_anim),
                "Disable window and overlay transition animations",
                config.isReduceAnimations(), checked -> config.setReduceAnimations(checked));

        ui.addSwitchCard(c, R.drawable.ic_refresh,
                activity.getString(R.string.lbl_bg_loading),
                "Allow pre-decoding icons smoothly in background threads",
                config.isBackgroundIconPreload(), checked -> config.setBackgroundIconPreload(checked));

        ui.addActionCard(c, R.drawable.ic_delete,
                activity.getString(R.string.lbl_clear_icon_cache),
                "Free in-memory and disk bitmap caches safely without touching user data",
                activity.getString(R.string.lbl_clear), false, () -> {
                    IconCache.getInstance(activity).clear();
                    toast("Icon cache cleared");
                });

        int ramPct = SystemTrayHelper.getRamUsagePercent(activity);
        String abis = Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && Build.SUPPORTED_ABIS.length > 0
                ? Build.SUPPORTED_ABIS[0] : Build.CPU_ABI;
        ui.addProgressCard(c, R.drawable.ic_system_info,
                "RAM & CPU",
                SystemTrayHelper.getRamSummary(activity) + " · " + Runtime.getRuntime().availableProcessors() + " CPU cores (" + abis + ")",
                ramPct, ramPct + "%");

        int batPct = SystemTrayHelper.getBatteryLevel(activity);
        boolean charging = SystemTrayHelper.isBatteryCharging(activity);
        float tempC = getBatteryTempCelsius();
        ui.addProgressCard(c, R.drawable.ic_battery,
                "Battery Status",
                (charging ? "Charging" : "Discharging")
                        + (tempC > 0 ? String.format(Locale.US, " · %.1f °C", tempC) : ""),
                batPct, batPct + "%");

        renderStorageBarCard(c);
    }

    private void renderStorage(LinearLayout c) {
        renderStorageBarCard(c);

        ui.addDualActionCard(c, R.drawable.ic_desktop_workspace,
                "Desktop Layout Snapshot",
                "Local backup of shortcuts and widgets inside HyperDesk",
                activity.getString(R.string.lbl_backup_layout), true, () -> {
                    boolean ok = config.backupDesktopLayout();
                    toast(ok ? "Desktop snapshot saved" : "Desktop layout is empty");
                },
                activity.getString(R.string.lbl_restore_layout), false, () -> {
                    boolean ok = config.restoreDesktopLayout();
                    toast(ok ? "Desktop snapshot restored" : "No snapshot available");
                });

        ui.addDualActionCard(c, R.drawable.ic_download,
                "Full Configuration Backup (.json)",
                "Export or import all HyperDesk settings, bookmarks, notes, and shortcuts",
                activity.getString(R.string.settings_backup_export), true, host::launchExportBackup,
                activity.getString(R.string.settings_backup_import), false, host::launchImportBackup);

        ui.addActionCard(c, R.drawable.ic_delete,
                activity.getString(R.string.lbl_clear_icon_cache),
                "Clear decoded bitmap cache to free temporary storage",
                activity.getString(R.string.lbl_clear), false, () -> {
                    IconCache.getInstance(activity).clear();
                    toast("Cache cleared");
                });
    }

    private void renderLanguage(LinearLayout c) {
        String[] codes = new String[]{LocaleHelper.LANG_SYSTEM, LocaleHelper.LANG_ENGLISH, LocaleHelper.LANG_INDONESIAN};
        String[] labels = new String[]{"System Default", "English", "Bahasa Indonesia"};
        String pending = host.getPendingLanguageCode();
        int idx = 0;
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(pending)) { idx = i; break; }
        }

        ui.addDropdownCard(c, R.drawable.ic_language,
                activity.getString(R.string.lbl_selected_language),
                "Selected: " + labels[idx],
                labels, idx, chosen -> {
                    host.setPendingLanguageCode(codes[chosen]);
                    host.rerenderCurrentPage();
                });

        boolean changed = !pending.equals(config.getLanguageCode());
        ui.addActionCard(c, R.drawable.ic_check,
                activity.getString(R.string.lbl_apply_language),
                activity.getString(R.string.lbl_language_restart_hint),
                activity.getString(R.string.lbl_apply_language), true, () -> {
                    config.setLanguageCode(pending);
                    LocaleHelper.applyLanguage(config);
                    host.recreateUi();
                });

        if (!changed) {
            ui.addInfoCard(c, R.drawable.ic_info,
                    activity.getString(R.string.lbl_applied),
                    "Current active language: " + labels[idx]);
        }
    }

    private void renderAbout(LinearLayout c) {
        LinearLayout hero = new LinearLayout(activity);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackgroundResource(R.drawable.bg_win11_card);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.bottomMargin = dp(10);
        hero.setLayoutParams(hLp);

        ImageView logo = new ImageView(activity);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        lLp.setMarginEnd(dp(16));
        logo.setLayoutParams(lLp);
        logo.setImageResource(R.drawable.ic_start_win11);
        hero.addView(logo);

        LinearLayout meta = new LinearLayout(activity);
        meta.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(activity);
        title.setText("HyperDesk");
        title.setTextSize(20f);
        title.setTextColor(color(R.color.art_text_primary));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        meta.addView(title);

        TextView ver = new TextView(activity);
        ver.setText(activity.getString(R.string.lbl_about_version) + "\n"
                + activity.getString(R.string.lbl_about_developer));
        ver.setTextSize(12.5f);
        ver.setTextColor(color(R.color.art_text_secondary));
        meta.addView(ver);

        hero.addView(meta);
        c.addView(hero);

        ui.addInfoCard(c, R.drawable.ic_info,
                "HyperDesk Desktop Environment",
                activity.getString(R.string.lbl_about_desc));

        ui.addActionCard(c, R.drawable.ic_browser,
                activity.getString(R.string.lbl_github_repo),
                GITHUB_REPO_URL,
                activity.getString(R.string.open), true, () -> openUrlExternal(GITHUB_REPO_URL));

        ui.addActionCard(c, R.drawable.ic_shield,
                activity.getString(R.string.lbl_open_source_info),
                "Open Source software by Art Project. View license details and attribution.",
                activity.getString(R.string.open), false, () -> new AlertDialog.Builder(activity)
                        .setTitle(R.string.lbl_open_source_info)
                        .setMessage("HyperDesk v1.0.1\nDeveloper: Art Project (ArtProject · AlfaDesk Team)\n\n"
                                + "Built with AndroidX AppCompat, Material Components, RecyclerView, and DocumentFile.\n"
                                + "Repository: " + GITHUB_REPO_URL)
                        .setPositiveButton(R.string.ok, null)
                        .show());

        ui.addActionCard(c, R.drawable.ic_refresh,
                activity.getString(R.string.lbl_check_version),
                "Installed version: 1.0.1 (versionCode 2) · Target Android SDK 35",
                activity.getString(R.string.lbl_check_version), false, () -> new AlertDialog.Builder(activity)
                        .setTitle(R.string.lbl_check_version)
                        .setMessage("Installed Build: HyperDesk v1.0.1 (Build 2)\n"
                                + "Android API: " + Build.VERSION.SDK_INT + " (" + Build.VERSION.RELEASE + ")\n\n"
                                + "You can check GitHub Releases for newer builds.")
                        .setPositiveButton("Open GitHub Releases", (d, w) -> openUrlExternal(GITHUB_REPO_URL + "/releases"))
                        .setNegativeButton(R.string.ok, null)
                        .show());
    }

    // ---- Shared Helper Dialogs & Widgets ----

    private void renderStorageBarCard(LinearLayout c) {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long total = stat.getBlockCountLong() * stat.getBlockSizeLong();
            long avail = stat.getAvailableBlocksLong() * stat.getBlockSizeLong();
            long used = Math.max(0, total - avail);
            int pct = total > 0 ? (int) Math.min(100, (used * 100L) / total) : 0;
            double usedGb = used / (1024.0 * 1024.0 * 1024.0);
            double totalGb = total / (1024.0 * 1024.0 * 1024.0);
            double freeGb = avail / (1024.0 * 1024.0 * 1024.0);
            ui.addProgressCard(c, R.drawable.ic_storage,
                    activity.getString(R.string.cat_storage_title),
                    String.format(Locale.US, "%.1f GB used of %.1f GB (%.1f GB free)", usedGb, totalGb, freeGb),
                    pct, pct + "%");
        } catch (Exception e) {
            ui.addInfoCard(c, R.drawable.ic_storage,
                    activity.getString(R.string.cat_storage_title),
                    SystemTrayHelper.getStorageSummary());
        }
    }

    private void showEditProfileDialog() {
        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(4));

        EditText etUser = new EditText(activity);
        etUser.setHint(R.string.lbl_username);
        etUser.setText(config.getUserName());
        form.addView(etUser);

        EditText etDev = new EditText(activity);
        etDev.setHint(R.string.lbl_device_name);
        etDev.setText(config.getDeviceName());
        form.addView(etDev);

        EditText etSub = new EditText(activity);
        etSub.setHint(R.string.lbl_profile_subtitle);
        etSub.setText(config.getUserSubtitle());
        form.addView(etSub);

        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_edit_profile)
                .setView(form)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String u = etUser.getText().toString().trim();
                    String dv = etDev.getText().toString().trim();
                    String sb = etSub.getText().toString().trim();
                    if (!u.isEmpty()) config.setUserName(u);
                    if (!dv.isEmpty()) config.setDeviceName(dv);
                    if (!sb.isEmpty()) config.setUserSubtitle(sb);
                    host.refreshSidebar();
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showAddWidgetDialog() {
        String[] labels = new String[]{"System Monitor Widget", "Sticky Note Widget", "Quick Tools Widget"};
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_add_widget_now)
                .setItems(labels, (d, which) -> {
                    int ws = config.getActiveWorkspace();
                    List<DesktopItem> items = config.loadDesktopItems();
                    DesktopItem widget;
                    if (which == 0) widget = DesktopItem.createSystemWidget(0, 0, ws);
                    else if (which == 1) widget = DesktopItem.createNoteWidget("Tap to write a quick note…", 0, 0, ws);
                    else widget = DesktopItem.createToolsWidget(0, 0, ws);
                    items.add(widget);
                    config.saveDesktopItems(items);
                    config.setShowDesktopWidgets(true);
                    toast(labels[which] + " added to Desktop");
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPinnedAppsManagerDialog() {
        List<AppEntry> all = appManager.getCachedApps();
        List<AppEntry> availableApps = new ArrayList<>();
        for (AppEntry a : all) {
            if (appManager.isAppAvailable(a.getUniqueKey())) {
                availableApps.add(a);
            }
        }
        List<String> pinned = new ArrayList<>(config.getPinnedApps());
        String[] labels = new String[availableApps.size()];
        boolean[] checked = new boolean[availableApps.size()];
        for (int i = 0; i < availableApps.size(); i++) {
            AppEntry a = availableApps.get(i);
            labels[i] = a.label;
            checked[i] = pinned.contains(a.getUniqueKey());
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_pinned_apps)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.save, (d, w) -> {
                    List<String> selectedSet = new ArrayList<>();
                    for (int i = 0; i < availableApps.size(); i++) {
                        if (checked[i]) selectedSet.add(availableApps.get(i).getUniqueKey());
                    }
                    // Preserve user's existing pinned order, then append newly checked items
                    List<String> ordered = new ArrayList<>();
                    for (String prev : pinned) {
                        if (selectedSet.contains(prev) && !ordered.contains(prev)) {
                            ordered.add(prev);
                        }
                    }
                    for (String sel : selectedSet) {
                        if (!ordered.contains(sel)) {
                            ordered.add(sel);
                        }
                    }
                    config.savePinnedApps(ordered);
                    toast("Saved " + ordered.size() + " pinned apps");
                    host.rerenderCurrentPage();
                })
                .setNeutralButton(R.string.lbl_taskbar_reorder, (d, w) -> showReorderPinnedAppsDialog())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showReorderPinnedAppsDialog() {
        List<String> pinned = new ArrayList<>(config.getPinnedApps());
        if (pinned.isEmpty()) {
            toast("No pinned apps to reorder");
            return;
        }
        String[] labels = new String[pinned.size()];
        for (int i = 0; i < pinned.size(); i++) {
            String key = pinned.get(i);
            AppEntry app = appManager.findByKey(key);
            String title = app != null ? app.label : key;
            labels[i] = (i + 1) + ". " + title;
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_taskbar_reorder)
                .setItems(labels, (dialog, index) -> {
                    String selectedKey = pinned.get(index);
                    AppEntry app = appManager.findByKey(selectedKey);
                    String title = app != null ? app.label : selectedKey;
                    List<String> actions = new ArrayList<>();
                    if (index > 0) actions.add(activity.getString(R.string.taskbar_move_left));
                    if (index < pinned.size() - 1) actions.add(activity.getString(R.string.taskbar_move_right));
                    actions.add(activity.getString(R.string.taskbar_unpin));

                    new AlertDialog.Builder(activity)
                            .setTitle(title)
                            .setItems(actions.toArray(new String[0]), (d2, actIdx) -> {
                                String chosen = actions.get(actIdx);
                                if (chosen.equals(activity.getString(R.string.taskbar_move_left))) {
                                    config.movePinnedApp(index, index - 1);
                                } else if (chosen.equals(activity.getString(R.string.taskbar_move_right))) {
                                    config.movePinnedApp(index, index + 1);
                                } else {
                                    config.unpinApp(selectedKey);
                                }
                                host.rerenderCurrentPage();
                                showReorderPinnedAppsDialog();
                            })
                            .setNegativeButton(R.string.cancel, (d2, w2) -> showReorderPinnedAppsDialog())
                            .show();
                })
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private void showAppActionsDialog(AppEntry app) {
        boolean isPinned = config.getPinnedApps().contains(app.getUniqueKey());
        List<String> actions = new ArrayList<>();
        actions.add(isPinned ? "Unpin from Start & Taskbar" : "Pin to Start & Taskbar");
        actions.add("Add Shortcut to Desktop");
        actions.add("Rename Shortcut");
        actions.add("Change Custom Icon");
        actions.add("Reset Custom Name & Icon");
        if (app.isResolvedExternal()) {
            actions.add("Open Application Info");
            actions.add("Uninstall App");
        }
        new AlertDialog.Builder(activity)
                .setTitle(app.label)
                .setItems(actions.toArray(new String[0]), (d, which) -> {
                    if (which == 0) {
                        config.togglePinnedApp(app.getUniqueKey());
                        toast(isPinned ? "Unpinned " + app.label : "Pinned " + app.label);
                    } else if (which == 1) {
                        int ws = config.getActiveWorkspace();
                        List<DesktopItem> items = config.loadDesktopItems();
                        DesktopItem item;
                        if (app.isBuiltin) {
                            item = DesktopItem.createBuiltin(app.label, app.builtinKey, 0, 0, ws);
                        } else if (app.isExternalPreset) {
                            item = DesktopItem.createPreset(app.label, app.presetKey, 0, 0, ws);
                        } else {
                            item = DesktopItem.createApp(app.label, app.packageName, app.activityName, 0, 0, ws);
                        }
                        items.add(item);
                        config.saveDesktopItems(items);
                        toast("Added " + app.label + " to Desktop");
                    } else if (which == 2) {
                        EditText input = new EditText(activity);
                        input.setText(app.label);
                        new AlertDialog.Builder(activity)
                                .setTitle("Rename Shortcut")
                                .setView(input)
                                .setPositiveButton(R.string.save, (d2, w2) -> {
                                    String name = input.getText().toString().trim();
                                    config.setCustomAppLabel(app.getUniqueKey(), name);
                                    if (!name.isEmpty()) app.label = name;
                                    host.rerenderCurrentPage();
                                })
                                .setNegativeButton(R.string.cancel, null)
                                .show();
                    } else if (which == 3) {
                        host.pickCustomAppIcon(app);
                    } else if (which == 4) {
                        config.setCustomIconUri(app.getUniqueKey(), "");
                        config.setCustomAppLabel(app.getUniqueKey(), "");
                        if (app.originalLabel != null && !app.originalLabel.isEmpty()) app.label = app.originalLabel;
                        toast("Shortcut restored to default");
                        host.rerenderCurrentPage();
                    } else if (app.isResolvedExternal() && which == 5) {
                        appManager.openAppInfo(app.packageName);
                    } else if (app.isResolvedExternal() && which == 6) {
                        appManager.uninstallApp(app.packageName);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditHomepageDialog() {
        EditText input = new EditText(activity);
        input.setText(config.getBrowserHomepage());
        input.setSingleLine(true);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_homepage)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    config.setBrowserHomepage(input.getText().toString());
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBookmarksManagerDialog() {
        JSONArray arr = config.getBookmarks();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) {
                labels.add(o.optString("title", o.optString("url")) + " — " + o.optString("url"));
            }
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_manage_bookmarks)
                .setPositiveButton("Add Bookmark", (d, w) -> showAddBookmarkDialog())
                .setNegativeButton(R.string.cancel, null);

        if (labels.isEmpty()) {
            b.setMessage("No bookmarks saved yet.");
        } else {
            b.setItems(labels.toArray(new String[0]), (d, which) -> {
                JSONArray next = new JSONArray();
                for (int i = 0; i < arr.length(); i++) {
                    if (i != which) next.put(arr.opt(i));
                }
                config.saveBookmarks(next);
                toast("Bookmark removed");
                host.rerenderCurrentPage();
            });
        }
        b.show();
    }

    private void showAddBookmarkDialog() {
        LinearLayout form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(4));
        EditText etTitle = new EditText(activity);
        etTitle.setHint("Title");
        EditText etUrl = new EditText(activity);
        etUrl.setHint("https://example.com");
        form.addView(etTitle);
        form.addView(etUrl);

        new AlertDialog.Builder(activity)
                .setTitle("Add Bookmark")
                .setView(form)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String u = etUrl.getText().toString().trim();
                    if (u.isEmpty()) return;
                    if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
                    String t = etTitle.getText().toString().trim();
                    if (t.isEmpty()) t = u;
                    try {
                        JSONArray arr = config.getBookmarks();
                        JSONObject bm = new JSONObject();
                        bm.put("title", t);
                        bm.put("url", u);
                        arr.put(bm);
                        config.saveBookmarks(arr);
                        host.rerenderCurrentPage();
                    } catch (Exception ignored) {
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void clearWebViewCacheAndCookies(boolean clearCookies) {
        try {
            WebView temp = new WebView(activity);
            temp.clearCache(true);
            temp.clearFormData();
            temp.destroy();
            if (clearCookies) {
                CookieManager.getInstance().removeAllCookies(null);
                CookieManager.getInstance().flush();
            }
        } catch (Exception ignored) {
        }
    }

    private boolean hasNotificationListenerAccess() {
        try {
            String enabled = Settings.Secure.getString(activity.getContentResolver(), "enabled_notification_listeners");
            return enabled != null && enabled.contains(activity.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return ContextCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void openStoragePermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                i.setData(Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(i);
                return;
            } catch (Exception ignored) {
            }
        }
        appManager.openAppInfo(activity.getPackageName());
    }

    private String getDndStatusSummary() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            NotificationManager nm = (NotificationManager) activity.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                int filter = nm.getCurrentInterruptionFilter();
                boolean dndOn = filter != NotificationManager.INTERRUPTION_FILTER_ALL;
                boolean access = nm.isNotificationPolicyAccessGranted();
                return "Do Not Disturb: " + (dndOn ? "Active" : "Off")
                        + " · Policy Access: " + (access ? "Granted" : "System managed");
            }
        }
        return "Open Android Sound & Do Not Disturb settings";
    }

    private void openDndSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                activity.startActivity(new Intent("android.settings.NOTIFICATION_POLICY_ACCESS_SETTINGS"));
                return;
            } catch (Exception ignored) {
            }
        }
        SystemTrayHelper.openAndroidSettings(activity, Settings.ACTION_SOUND_SETTINGS);
    }

    private float getBatteryTempCelsius() {
        try {
            Intent status = ReceiverCompat.readStickyBroadcast(activity, Intent.ACTION_BATTERY_CHANGED);
            if (status != null) {
                int tenths = status.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
                return tenths / 10f;
            }
        } catch (Exception ignored) {
        }
        return 0f;
    }

    private void openUrlExternal(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            activity.startActivity(i);
        } catch (Exception e) {
            toast("No browser app available");
        }
    }

    private void bindAvatarImage(ImageView iv) {
        String uri = config.getUserAvatarUri();
        if (uri != null && !uri.isEmpty()) {
            Bitmap bmp = IconCache.loadBitmapFromUri(activity, uri, 192);
            if (bmp != null) {
                iv.setImageBitmap(bmp);
                return;
            }
        }
        iv.setImageResource(R.drawable.ic_user_avatar);
    }

    private void renderAiSettingsSection(LinearLayout c) {
        TextView anchor = ui.addSectionHeader(c, activity.getString(R.string.lbl_ai_section_title));
        anchor.setId(R.id.art_ai_settings_anchor);

        ui.addActionCard(c, R.drawable.ic_hyperdesk_ai,
                activity.getString(R.string.lbl_ai_name),
                config.getAiName(),
                activity.getString(R.string.lbl_edit), false, this::showEditAiNameDialog);

        String[] aiLangCodes = new String[]{"id", "en"};
        String[] aiLangLabels = new String[]{"Bahasa Indonesia", "English"};
        int lIdx = "en".equalsIgnoreCase(config.getAiLanguage()) ? 1 : 0;
        ui.addDropdownCard(c, R.drawable.ic_language,
                activity.getString(R.string.lbl_ai_language),
                activity.getString(R.string.lbl_ai_language_desc),
                aiLangLabels, lIdx, idx -> config.setAiLanguage(aiLangCodes[idx]));

        String[] aiThemes = new String[]{"Follow HyperDesk Theme", "Light Mode", "Dark Mode"};
        ui.addDropdownCard(c, R.drawable.ic_palette,
                activity.getString(R.string.lbl_ai_theme),
                activity.getString(R.string.lbl_ai_theme_desc),
                aiThemes, config.getAiThemeMode(), idx -> config.setAiThemeMode(idx));

        ui.addSwitchCard(c, R.drawable.ic_volume,
                activity.getString(R.string.lbl_ai_voice_enabled),
                activity.getString(R.string.lbl_ai_voice_enabled_desc),
                config.isAiVoiceEnabled(), checked -> config.setAiVoiceEnabled(checked));

        ui.addSwitchCard(c, R.drawable.ic_mic,
                activity.getString(R.string.lbl_ai_auto_speak),
                activity.getString(R.string.lbl_ai_auto_speak_desc),
                config.isAiAutoSpeak(), checked -> config.setAiAutoSpeak(checked));

        String[] voiceKeys = new String[]{
                AiVoiceController.VOICE_BALANCED,
                AiVoiceController.VOICE_WARM,
                AiVoiceController.VOICE_CRISP
        };
        String[] voiceLabels = new String[]{"Balanced", "Warm", "Crisp"};
        int vIdx = 0;
        for (int i = 0; i < voiceKeys.length; i++) {
            if (voiceKeys[i].equals(config.getAiVoiceProfile())) { vIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_volume,
                activity.getString(R.string.lbl_ai_voice_profile),
                voiceLabels[vIdx],
                voiceLabels, vIdx, idx -> config.setAiVoiceProfile(voiceKeys[idx]));

        String[] providerKeys = new String[]{
                AiApiClient.PROVIDER_OPENAI,
                AiApiClient.PROVIDER_GEMINI,
                AiApiClient.PROVIDER_GROQ,
                AiApiClient.PROVIDER_OPENROUTER,
                AiApiClient.PROVIDER_CUSTOM
        };
        String[] providerLabels = new String[]{
                "OpenAI Compatible",
                "Google Gemini",
                "Groq",
                "OpenRouter",
                "Custom Endpoint"
        };
        int pIdx = 0;
        for (int i = 0; i < providerKeys.length; i++) {
            if (providerKeys[i].equals(config.getAiProvider())) { pIdx = i; break; }
        }
        ui.addDropdownCard(c, R.drawable.ic_browser,
                activity.getString(R.string.lbl_ai_provider),
                providerLabels[pIdx],
                providerLabels, pIdx, idx -> {
                    String chosen = providerKeys[idx];
                    config.setAiProvider(chosen);
                    if (!AiApiClient.PROVIDER_CUSTOM.equals(chosen)) {
                        config.setAiEndpoint(AiApiClient.getDefaultEndpointForProvider(chosen));
                        config.setAiModel(AiApiClient.getDefaultModelForProvider(chosen));
                    }
                    host.rerenderCurrentPage();
                });

        ui.addActionCard(c, R.drawable.ic_browser,
                activity.getString(R.string.lbl_ai_endpoint),
                config.getAiEndpoint(),
                activity.getString(R.string.lbl_edit), false, this::showEditAiEndpointDialog);

        ui.addActionCard(c, R.drawable.ic_settings,
                activity.getString(R.string.lbl_ai_model),
                config.getAiModel(),
                activity.getString(R.string.lbl_edit), false, this::showEditAiModelDialog);

        String maskedKey = config.hasAiApiKey()
                ? config.getMaskedAiApiKey()
                : activity.getString(R.string.lbl_ai_api_key_empty);
        ui.addActionCard(c, R.drawable.ic_shield,
                activity.getString(R.string.lbl_ai_api_key),
                maskedKey,
                activity.getString(R.string.lbl_manage), !config.hasAiApiKey(), this::showEditAiApiKeyDialog);

        String connStatus = getAiConnectionSummary();
        ui.addActionCard(c, R.drawable.ic_wifi,
                activity.getString(R.string.lbl_ai_test_connection),
                connStatus,
                activity.getString(R.string.lbl_ai_test_btn), true, this::runAiConnectionTest);

        int chatCount = config.loadAiSessions().size();
        ui.addActionCard(c, R.drawable.ic_delete,
                activity.getString(R.string.lbl_ai_clear_history),
                chatCount + " saved AI chat sessions",
                activity.getString(R.string.lbl_clear), false, () -> new AlertDialog.Builder(activity)
                        .setTitle(R.string.lbl_ai_clear_history)
                        .setMessage(R.string.lbl_ai_clear_history_confirm)
                        .setPositiveButton(R.string.lbl_clear, (d, w) -> {
                            config.clearAllAiHistory();
                            toast(activity.getString(R.string.ai_history_cleared_toast));
                            host.rerenderCurrentPage();
                        })
                        .setNegativeButton(R.string.cancel, null)
                        .show());
    }

    private String getAiConnectionSummary() {
        boolean local = false;
        try {
            Uri uri = Uri.parse(config.getAiEndpoint());
            local = AiApiClient.isLocalHost(uri.getHost());
        } catch (Exception ignored) {
        }
        if (!config.hasAiApiKey() && !local) {
            return activity.getString(R.string.ai_status_no_key_id);
        }
        if (!local && !AiApiClient.isNetworkAvailable(activity)) {
            return activity.getString(R.string.ai_status_offline_id);
        }
        return activity.getString(R.string.ai_status_ready_id) + " · " + config.getAiModel();
    }

    private void runAiConnectionTest() {
        toast(activity.getString(R.string.lbl_ai_testing));
        new AiApiClient().testConnection(
                activity,
                config.getAiEndpoint(),
                config.getAiApiKey(),
                config.getAiModel(),
                config.getAiName(),
                config.getAiLanguage(),
                result -> {
                    if (activity.isFinishing()) return;
                    new AlertDialog.Builder(activity)
                            .setTitle(R.string.lbl_ai_test_connection)
                            .setMessage(result.success
                                    ? ("Connected! Reply: " + result.text)
                                    : ("Connection failed (" + result.errorType + "): " + result.errorMessage))
                            .setPositiveButton(R.string.ok, null)
                            .show();
                }
        );
    }

    private void showEditAiNameDialog() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setText(config.getAiName());
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_ai_name)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    config.setAiName(input.getText().toString());
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditAiEndpointDialog() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setText(config.getAiEndpoint());
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_ai_endpoint)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String url = input.getText().toString().trim();
                    if (!AiApiClient.isValidEndpointUrl(url)) {
                        toast(activity.getString(R.string.lbl_ai_endpoint_invalid));
                        return;
                    }
                    config.setAiEndpoint(url);
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditAiModelDialog() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setText(config.getAiModel());
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_ai_model)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    config.setAiModel(input.getText().toString());
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditAiApiKeyDialog() {
        EditText input = new EditText(activity);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setHint(config.hasAiApiKey()
                ? activity.getString(R.string.lbl_ai_api_key_replace_hint)
                : activity.getString(R.string.lbl_ai_api_key_enter_hint));
        new AlertDialog.Builder(activity)
                .setTitle(R.string.lbl_ai_api_key)
                .setMessage(R.string.lbl_ai_api_key_security_note)
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String entered = input.getText().toString().trim();
                    if (!entered.isEmpty()) {
                        boolean ok = config.saveAiApiKey(entered);
                        toast(ok ? activity.getString(R.string.lbl_ai_api_key_saved) : "Unable to store API key");
                        host.rerenderCurrentPage();
                    }
                })
                .setNeutralButton(R.string.lbl_clear, (d, w) -> {
                    config.clearAiApiKey();
                    toast(activity.getString(R.string.lbl_ai_api_key_cleared));
                    host.rerenderCurrentPage();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int dp(int v) {
        return Math.round(v * activity.getResources().getDisplayMetrics().density);
    }

    private int color(int resId) {
        return activity.getResources().getColor(resId);
    }

    private void toast(String msg) {
        Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
    }
}
