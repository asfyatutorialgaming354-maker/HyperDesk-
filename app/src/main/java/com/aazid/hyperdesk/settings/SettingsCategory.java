package com.aazid.hyperdesk.settings;

import android.content.Context;

import com.aazid.hyperdesk.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public enum SettingsCategory {
    HOME(R.string.cat_home_title, R.string.cat_home_desc, R.drawable.ic_home, "home beranda overview device status"),
    PROFILE(R.string.cat_profile_title, R.string.cat_profile_desc, R.drawable.ic_user_avatar, "profile user avatar account username device name"),
    APPEARANCE(R.string.cat_appearance_title, R.string.cat_appearance_desc, R.drawable.ic_palette, "appearance theme dark light accent color transparency rounded corners shadow font scale preview"),
    DESKTOP(R.string.cat_desktop_title, R.string.cat_desktop_desc, R.drawable.ic_desktop_workspace, "desktop wallpaper grid icon spacing label auto arrange context menu widget backup"),
    TASKBAR(R.string.cat_taskbar_title, R.string.cat_taskbar_desc, R.drawable.ic_taskbar, "taskbar position top bottom size transparency auto hide center search clock battery wifi notification pinned"),
    START_MENU(R.string.cat_start_menu_title, R.string.cat_start_menu_desc, R.drawable.ic_start_win11, "start menu layout pinned recommended recent suggestions profile power animation"),
    DISPLAY(R.string.cat_display_title, R.string.cat_display_desc, R.drawable.ic_brightness, "display resolution scaling orientation portrait landscape density font fullscreen preview"),
    APPS(R.string.cat_apps_title, R.string.cat_apps_desc, R.drawable.ic_grid, "applications installed default launcher icon shortcut pinned recent launch behavior info"),
    WINDOWS(R.string.cat_windows_title, R.string.cat_windows_desc, R.drawable.ic_window, "window management floating size animation transparency snap layout shadow switcher position"),
    BROWSER(R.string.cat_browser_title, R.string.cat_browser_desc, R.drawable.ic_browser, "browser search engine homepage download theme desktop mode privacy cache history bookmark popup"),
    FILE_MANAGER(R.string.cat_files_title, R.string.cat_files_desc, R.drawable.ic_folder, "file manager default folder grid list hidden sort preview storage download"),
    NOTIFICATIONS(R.string.cat_notifications_title, R.string.cat_notifications_desc, R.drawable.ic_bell, "notification center popup app bridge badge sound dnd do not disturb"),
    PRIVACY(R.string.cat_privacy_title, R.string.cat_privacy_desc, R.drawable.ic_shield, "privacy security permission clear data temporary patch"),
    PERFORMANCE(R.string.cat_performance_title, R.string.cat_performance_desc, R.drawable.ic_speed, "performance low ram animation background loading cache battery cpu memory"),
    STORAGE(R.string.cat_storage_title, R.string.cat_storage_desc, R.drawable.ic_storage, "storage backup snapshot json export import cache"),
    LANGUAGE(R.string.cat_language_title, R.string.cat_language_desc, R.drawable.ic_language, "language bahasa indonesia english locale"),
    ABOUT(R.string.cat_about_title, R.string.cat_about_desc, R.drawable.ic_info, "about hyperdesk version 1.0.1 developer art project github open source license");

    public final int titleRes;
    public final int descRes;
    public final int iconRes;
    public final String keywords;

    SettingsCategory(int titleRes, int descRes, int iconRes, String keywords) {
        this.titleRes = titleRes;
        this.descRes = descRes;
        this.iconRes = iconRes;
        this.keywords = keywords;
    }

    public static SettingsCategory[] getMainNavCategories() {
        return new SettingsCategory[]{
                HOME, PROFILE, APPEARANCE, DESKTOP, TASKBAR, START_MENU,
                DISPLAY, APPS, WINDOWS, BROWSER, FILE_MANAGER,
                NOTIFICATIONS, PRIVACY, PERFORMANCE, STORAGE, LANGUAGE
        };
    }

    public static SettingsCategory[] getHomeGridCategories() {
        return new SettingsCategory[]{
                PROFILE, APPEARANCE, DESKTOP, TASKBAR, START_MENU,
                DISPLAY, APPS, WINDOWS, BROWSER, FILE_MANAGER,
                NOTIFICATIONS, PRIVACY, PERFORMANCE, STORAGE, LANGUAGE, ABOUT
        };
    }

    public static class SearchEntry {
        public final SettingsCategory category;
        public final int titleRes;
        public final String extraKeywords;

        public SearchEntry(SettingsCategory category, int titleRes, String extraKeywords) {
            this.category = category;
            this.titleRes = titleRes;
            this.extraKeywords = extraKeywords;
        }
    }

    public static List<SearchEntry> buildSearchIndex() {
        List<SearchEntry> list = new ArrayList<>();
        for (SettingsCategory cat : values()) {
            list.add(new SearchEntry(cat, cat.titleRes, cat.keywords));
        }
        // Specific searchable setting items across categories
        list.add(new SearchEntry(PROFILE, R.string.lbl_profile_picture, "avatar foto gambar"));
        list.add(new SearchEntry(PROFILE, R.string.lbl_username, "nama pengguna edit profile"));
        list.add(new SearchEntry(APPEARANCE, R.string.lbl_choose_mode, "light dark mode system default tema"));
        list.add(new SearchEntry(APPEARANCE, R.string.settings_accent_color, "warna aksen blue emerald crimson"));
        list.add(new SearchEntry(APPEARANCE, R.string.lbl_transparency_effects, "acrylic glass blur"));
        list.add(new SearchEntry(APPEARANCE, R.string.lbl_rounded_corners, "sudut membulat"));
        list.add(new SearchEntry(APPEARANCE, R.string.lbl_font_size, "ukuran font text"));
        list.add(new SearchEntry(DESKTOP, R.string.lbl_wallpaper_preset, "wallpaper background foto"));
        list.add(new SearchEntry(DESKTOP, R.string.lbl_desktop_icon_size, "ikon desktop size"));
        list.add(new SearchEntry(DESKTOP, R.string.lbl_auto_arrange, "auto arrange grid spacing"));
        list.add(new SearchEntry(DESKTOP, R.string.lbl_desktop_widgets, "sticky note monitor widget"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_taskbar_position, "posisi taskbar top bottom"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_taskbar_auto_hide, "sembunyikan otomatis auto hide"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_taskbar_centered, "centered icons rata tengah"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_taskbar_auto_add_new, "auto add new app apk pin taskbar"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_taskbar_show_recent, "recent apps terbaru taskbar"));
        list.add(new SearchEntry(TASKBAR, R.string.lbl_restore_default_taskbar, "restore default taskbar reset pins"));
        list.add(new SearchEntry(START_MENU, R.string.lbl_start_layout, "start menu layout pinned"));
        list.add(new SearchEntry(DISPLAY, R.string.lbl_screen_orientation, "orientasi portrait landscape"));
        list.add(new SearchEntry(DISPLAY, R.string.lbl_fullscreen_mode, "layar penuh immersive"));
        list.add(new SearchEntry(APPS, R.string.lbl_installed_apps, "aplikasi terpasang uninstall"));
        list.add(new SearchEntry(APPS, R.string.lbl_default_launcher_status, "default home launcher"));
        list.add(new SearchEntry(APPS, R.string.lbl_ai_section_title, "hyperdesk ai assistant asisten suara voice"));
        list.add(new SearchEntry(APPS, R.string.lbl_ai_api_key, "api key token openai gemini groq openrouter endpoint"));
        list.add(new SearchEntry(APPS, R.string.lbl_ai_model, "ai model chat llm temperature"));
        list.add(new SearchEntry(WINDOWS, R.string.lbl_floating_window, "jendela mengambang resize"));
        list.add(new SearchEntry(WINDOWS, R.string.lbl_snap_layout, "snap layout split"));
        list.add(new SearchEntry(BROWSER, R.string.lbl_search_engine, "google duckduckgo bing brave ecosia"));
        list.add(new SearchEntry(BROWSER, R.string.lbl_clear_cache, "hapus cache cookies history"));
        list.add(new SearchEntry(BROWSER, R.string.lbl_manage_bookmarks, "bookmark popup"));
        list.add(new SearchEntry(FILE_MANAGER, R.string.lbl_fm_show_hidden, "file tersembunyi sort grid"));
        list.add(new SearchEntry(NOTIFICATIONS, R.string.lbl_dnd_shortcut, "jangan ganggu dnd"));
        list.add(new SearchEntry(PRIVACY, R.string.lbl_clear_temp_data, "izin permission security keamanan"));
        list.add(new SearchEntry(PERFORMANCE, R.string.lbl_low_ram, "ram baterai cpu"));
        list.add(new SearchEntry(STORAGE, R.string.settings_backup_export, "json backup restore export import"));
        list.add(new SearchEntry(LANGUAGE, R.string.lbl_selected_language, "bahasa indonesia english"));
        list.add(new SearchEntry(ABOUT, R.string.lbl_about_version, "version 1.0.1 developer github license"));
        return list;
    }

    public static List<SearchEntry> search(Context context, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        List<SearchEntry> out = new ArrayList<>();
        if (q.isEmpty()) return out;
        for (SearchEntry entry : buildSearchIndex()) {
            String title = context.getString(entry.titleRes).toLowerCase(Locale.US);
            String catTitle = context.getString(entry.category.titleRes).toLowerCase(Locale.US);
            String catDesc = context.getString(entry.category.descRes).toLowerCase(Locale.US);
            if (title.contains(q)
                    || catTitle.contains(q)
                    || catDesc.contains(q)
                    || entry.extraKeywords.toLowerCase(Locale.US).contains(q)) {
                out.add(entry);
            }
        }
        return out;
    }
}
