package com.aazid.hyperdesk.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import com.aazid.hyperdesk.ai.AiApiClient;
import com.aazid.hyperdesk.ai.AiSecureStorage;
import com.aazid.hyperdesk.ai.AiVoiceController;
import com.aazid.hyperdesk.model.AiSession;
import com.aazid.hyperdesk.model.DesktopItem;
import com.aazid.hyperdesk.model.WebAppEntry;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ConfigManager {
    private static final String PREF_NAME = "hyperdesk_config_v1";
    private static final String KEY_DESKTOP_ITEMS = "desktop_items";
    private static final String KEY_DESKTOP_BACKUP = "desktop_items_backup";
    private static final String KEY_PINNED_APPS = "pinned_apps";
    private static final String KEY_RECENT_FILES = "recent_files";
    private static final String KEY_APP_LAUNCH_COUNTS = "app_launch_counts";
    private static final String KEY_CUSTOM_ICONS = "custom_icons";
    private static final String KEY_BOOKMARKS = "browser_bookmarks";
    private static final String KEY_HISTORY = "browser_history";
    private static final String KEY_NOTES = "notes_json";
    private static final String KEY_CALENDAR_EVENTS = "calendar_events";
    private static final String KEY_THEME_MODE = "theme_mode"; // 0=system, 1=light, 2=dark
    private static final String KEY_WALLPAPER = "wallpaper_key";
    private static final String KEY_WALLPAPER_URI = "wallpaper_uri";
    private static final String KEY_ICON_SIZE = "icon_size"; // 0=small, 1=medium, 2=large
    private static final String KEY_TASKBAR_CENTER = "taskbar_center";
    private static final String KEY_REDUCE_ANIM = "reduce_animations";
    private static final String KEY_LOW_RAM = "low_ram_mode";
    private static final String KEY_USER_NAME = "user_profile_name";
    private static final String KEY_WORKSPACE_COUNT = "workspace_count";
    private static final String KEY_ACTIVE_WORKSPACE = "active_workspace";
    private static final String KEY_WORKSPACE_NAMES = "workspace_names";
    private static final String KEY_INITIALIZED = "desktop_initialized";
    private static final String KEY_APP_CATALOG_VERSION = "app_catalog_version";
    public static final int CURRENT_CATALOG_VERSION = 3;
    private static final String KEY_LANGUAGE_CODE = "language_code";
    private static final String KEY_DISPLAY_PROFILE = "display_profile";
    private static final String KEY_DISPLAY_SCALE = "display_scale_percent";
    private static final String KEY_ACCENT_COLOR = "accent_color_key";
    private static final String KEY_CUSTOM_LABELS = "custom_app_labels";
    private static final String KEY_WEB_APPS = "web_apps_json";

    // Profile Settings
    private static final String KEY_DEVICE_NAME = "device_profile_name";
    private static final String KEY_USER_SUBTITLE = "user_profile_subtitle";
    private static final String KEY_USER_AVATAR_URI = "user_avatar_uri";
    private static final String KEY_SHOW_PROFILE_IN_START = "show_profile_in_start";
    private static final String KEY_SHOW_DEVICE_NAME = "show_device_name";

    // Appearance Settings
    private static final String KEY_TRANSPARENCY_ENABLED = "appearance_transparency";
    private static final String KEY_ROUNDED_CORNERS = "appearance_rounded_corners";
    private static final String KEY_WINDOW_SHADOW = "appearance_window_shadow";
    private static final String KEY_FONT_SIZE_MODE = "appearance_font_size"; // 0=small, 1=normal, 2=large, 3=xl

    // Desktop Settings
    private static final String KEY_DESKTOP_GRID_DENSITY = "desktop_grid_density"; // 0=compact, 1=standard, 2=wide
    private static final String KEY_DESKTOP_ICON_SPACING = "desktop_icon_spacing"; // 0=compact, 1=normal, 2=relaxed
    private static final String KEY_SHOW_DESKTOP_LABELS = "desktop_show_labels";
    private static final String KEY_AUTO_ARRANGE_DESKTOP = "desktop_auto_arrange";
    private static final String KEY_SHOW_DESKTOP_ICONS = "desktop_show_icons";
    private static final String KEY_DESKTOP_CONTEXT_MENU = "desktop_context_menu";
    private static final String KEY_SHOW_DESKTOP_WIDGETS = "desktop_show_widgets";

    // Taskbar Settings
    private static final String KEY_TASKBAR_POSITION = "taskbar_position"; // "bottom" or "top"
    private static final String KEY_TASKBAR_SIZE = "taskbar_size_mode"; // 0=compact, 1=standard, 2=large
    private static final String KEY_TASKBAR_TRANSPARENCY = "taskbar_transparency";
    private static final String KEY_TASKBAR_AUTO_HIDE = "taskbar_auto_hide";
    private static final String KEY_TASKBAR_SHOW_SEARCH = "taskbar_show_search";
    private static final String KEY_TASKBAR_SHOW_CLOCK = "taskbar_show_clock";
    private static final String KEY_TASKBAR_SHOW_BATTERY = "taskbar_show_battery";
    private static final String KEY_TASKBAR_SHOW_WIFI = "taskbar_show_wifi";
    private static final String KEY_TASKBAR_SHOW_NOTIFS = "taskbar_show_notifs";
    private static final String KEY_TASKBAR_INITIALIZED = "taskbar_initialized";
    private static final String KEY_TASKBAR_AUTO_ADD_NEW = "taskbar_auto_add_new";
    private static final String KEY_TASKBAR_SHOW_RECENT = "taskbar_show_recent";
    private static final String KEY_RECENT_APPS = "taskbar_recent_apps_json";
    private static final String KEY_KNOWN_PACKAGES = "known_installed_packages";

    // Start Menu Settings
    private static final String KEY_START_MENU_LAYOUT = "start_menu_layout"; // 0=default, 1=more_pinned, 2=compact
    private static final String KEY_START_SHOW_RECOMMENDED = "start_show_recommended";
    private static final String KEY_START_SHOW_RECENT = "start_show_recent";
    private static final String KEY_START_SEARCH_SUGGESTIONS = "start_search_suggestions";
    private static final String KEY_START_SHOW_POWER = "start_show_power";
    private static final String KEY_START_ANIMATION = "start_menu_animation";

    // Display Settings
    private static final String KEY_SCREEN_ORIENTATION = "display_orientation"; // 0=auto, 1=portrait, 2=landscape
    private static final String KEY_FULLSCREEN_MODE = "display_fullscreen";

    // App Behavior
    private static final String KEY_WEBAPP_FLOATING_DEFAULT = "app_webapp_floating_default";
    private static final String KEY_CONFIRM_EXTERNAL_LAUNCH = "app_confirm_external_launch";

    // Window Management
    private static final String KEY_FLOATING_WINDOW_ENABLED = "window_floating_enabled";
    private static final String KEY_DEFAULT_WINDOW_SIZE = "window_default_size"; // 0=compact, 1=standard, 2=large, 3=maximized
    private static final String KEY_WINDOW_ANIMATION = "window_animation_enabled";
    private static final String KEY_WINDOW_TRANSPARENCY = "window_transparency_enabled";
    private static final String KEY_SNAP_LAYOUT_ENABLED = "window_snap_layout";
    private static final String KEY_WINDOW_SWITCHING_ENABLED = "window_switching_enabled";
    private static final String KEY_REMEMBER_WINDOW_POSITION = "window_remember_position";
    private static final String KEY_SAVED_WINDOW_BOUNDS = "window_saved_bounds_json";

    // Browser Settings
    private static final String KEY_BROWSER_SEARCH_ENGINE = "browser_search_engine";
    private static final String KEY_BROWSER_HOMEPAGE = "browser_homepage";
    private static final String KEY_BROWSER_DOWNLOAD_FOLDER = "browser_download_folder";
    private static final String KEY_BROWSER_THEME = "browser_theme_mode"; // 0=follow, 1=light, 2=dark
    private static final String KEY_BROWSER_DESKTOP_MODE = "browser_desktop_mode";
    private static final String KEY_BROWSER_SAVE_HISTORY = "browser_save_history";
    private static final String KEY_BROWSER_THIRD_PARTY_COOKIES = "browser_third_party_cookies";
    private static final String KEY_BROWSER_JS_ENABLED = "browser_js_enabled";
    private static final String KEY_BROWSER_ALLOW_POPUPS = "browser_allow_popups";

    // File Manager Settings
    private static final String KEY_FM_DEFAULT_FOLDER = "fm_default_folder"; // root, downloads, documents, pictures, music, videos
    private static final String KEY_FM_GRID_VIEW = "fm_grid_view";
    private static final String KEY_FM_SHOW_HIDDEN = "fm_show_hidden";
    private static final String KEY_FM_SORT_MODE = "fm_sort_mode"; // 0=name, 1=size, 2=date
    private static final String KEY_FM_FILE_PREVIEW = "fm_file_preview";

    // Notification Settings
    private static final String KEY_NOTIF_CENTER_ENABLED = "notif_center_enabled";
    private static final String KEY_NOTIF_POPUP_ENABLED = "notif_popup_enabled";
    private static final String KEY_NOTIF_APP_BRIDGE = "notif_app_bridge_enabled";
    private static final String KEY_NOTIF_BADGE_ENABLED = "notif_badge_enabled";
    private static final String KEY_NOTIF_SOUND_ENABLED = "notif_sound_enabled";

    // Performance Settings
    private static final String KEY_BACKGROUND_LOADING = "perf_background_loading";

    // HyperDesk AI Assistant Settings (API keys stay isolated in AiSecureStorage, never exported)
    private static final String KEY_AI_NAME = "ai_assistant_name";
    private static final String KEY_AI_LANGUAGE = "ai_language_code"; // "id" or "en"
    private static final String KEY_AI_THEME_MODE = "ai_theme_mode"; // 0=follow, 1=light, 2=dark
    private static final String KEY_AI_PROVIDER = "ai_api_provider";
    private static final String KEY_AI_ENDPOINT = "ai_api_endpoint";
    private static final String KEY_AI_MODEL = "ai_api_model";
    private static final String KEY_AI_VOICE_ENABLED = "ai_voice_enabled";
    private static final String KEY_AI_AUTO_SPEAK = "ai_auto_speak";
    private static final String KEY_AI_VOICE_PROFILE = "ai_voice_profile";
    private static final String KEY_AI_SESSIONS = "ai_chat_sessions_json";
    private static final String KEY_AI_ACTIVE_SESSION = "ai_active_session_id";

    private final SharedPreferences prefs;
    private final AiSecureStorage aiSecureStorage;

    public ConfigManager(Context context) {
        Context appCtx = context.getApplicationContext();
        this.prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.aiSecureStorage = new AiSecureStorage(appCtx);
    }

    public boolean isInitialized() {
        return prefs.getBoolean(KEY_INITIALIZED, false);
    }

    public void setInitialized(boolean initialized) {
        prefs.edit().putBoolean(KEY_INITIALIZED, initialized).apply();
    }

    public int getAppCatalogVersion() {
        return prefs.getInt(KEY_APP_CATALOG_VERSION, 1);
    }

    public void setAppCatalogVersion(int version) {
        prefs.edit().putInt(KEY_APP_CATALOG_VERSION, version).apply();
    }

    public List<DesktopItem> loadDesktopItems() {
        List<DesktopItem> list = new ArrayList<>();
        String raw = prefs.getString(KEY_DESKTOP_ITEMS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    list.add(DesktopItem.fromJson(obj));
                }
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    public void saveDesktopItems(List<DesktopItem> items) {
        JSONArray arr = new JSONArray();
        for (DesktopItem item : items) {
            try {
                arr.put(item.toJson());
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_DESKTOP_ITEMS, arr.toString()).apply();
    }

    public boolean backupDesktopLayout() {
        String current = prefs.getString(KEY_DESKTOP_ITEMS, "");
        if (current.isEmpty()) return false;
        prefs.edit().putString(KEY_DESKTOP_BACKUP, current).apply();
        return true;
    }

    public boolean restoreDesktopLayout() {
        String backup = prefs.getString(KEY_DESKTOP_BACKUP, "");
        if (backup.isEmpty()) return false;
        prefs.edit().putString(KEY_DESKTOP_ITEMS, backup).apply();
        return true;
    }

    public static List<String> getDefaultPinnedAppKeys() {
        List<String> out = new ArrayList<>();
        out.add("builtin:this_pc");
        out.add("builtin:file_manager");
        out.add("builtin:browser");
        out.add("preset:chrome");
        out.add("preset:google_search");
        out.add("preset:gallery");
        out.add("builtin:photos");
        out.add("builtin:music");
        out.add("builtin:notes");
        out.add("builtin:downloads");
        out.add("builtin:settings");
        return out;
    }

    public static boolean isRemovedLegacyAppKey(String key) {
        return "builtin:webapp_manager".equals(key)
                || "builtin:pdf".equals(key)
                || "builtin:text_editor".equals(key);
    }

    public static List<String> deduplicateKeys(List<String> keys) {
        List<String> out = new ArrayList<>();
        if (keys == null) return out;
        Set<String> seen = new LinkedHashSet<>();
        for (String k : keys) {
            if (k == null) continue;
            String trimmed = k.trim();
            if (trimmed.isEmpty() || isRemovedLegacyAppKey(trimmed)) continue;
            if (seen.add(trimmed)) {
                out.add(trimmed);
            }
        }
        return out;
    }

    public static List<String> reorderKeyList(List<String> keys, int fromIndex, int toIndex) {
        List<String> out = deduplicateKeys(keys);
        if (fromIndex < 0 || fromIndex >= out.size() || toIndex < 0 || toIndex >= out.size() || fromIndex == toIndex) {
            return out;
        }
        String moved = out.remove(fromIndex);
        out.add(toIndex, moved);
        return out;
    }

    public static List<String> prependRecentKey(List<String> existing, String key, int maxCount) {
        List<String> out = deduplicateKeys(existing);
        if (key == null || key.trim().isEmpty() || isRemovedLegacyAppKey(key.trim())) {
            return out;
        }
        String clean = key.trim();
        out.remove(clean);
        out.add(0, clean);
        if (maxCount > 0 && out.size() > maxCount) {
            return new ArrayList<>(out.subList(0, maxCount));
        }
        return out;
    }

    public boolean isTaskbarInitialized() {
        return prefs.getBoolean(KEY_TASKBAR_INITIALIZED, false);
    }

    public void setTaskbarInitialized(boolean initialized) {
        prefs.edit().putBoolean(KEY_TASKBAR_INITIALIZED, initialized).apply();
    }

    public boolean hasSavedPinnedApps() {
        return prefs.contains(KEY_PINNED_APPS);
    }

    public List<String> getPinnedApps() {
        if (!prefs.contains(KEY_PINNED_APPS)) {
            return getDefaultPinnedAppKeys();
        }
        String raw = prefs.getString(KEY_PINNED_APPS, "");
        if (raw.isEmpty()) {
            return isTaskbarInitialized() ? new ArrayList<>() : getDefaultPinnedAppKeys();
        }
        List<String> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String k = arr.optString(i);
                if (k != null && !k.isEmpty() && !isRemovedLegacyAppKey(k) && seen.add(k)) {
                    out.add(k);
                }
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void savePinnedApps(List<String> keys) {
        List<String> deduped = deduplicateKeys(keys);
        JSONArray arr = new JSONArray();
        for (String k : deduped) arr.put(k);
        prefs.edit().putString(KEY_PINNED_APPS, arr.toString()).apply();
    }

    public void pinApp(String key) {
        if (key == null || key.trim().isEmpty() || isRemovedLegacyAppKey(key.trim())) return;
        List<String> list = getPinnedApps();
        if (!list.contains(key)) {
            list.add(key);
            savePinnedApps(list);
        }
    }

    public void unpinApp(String key) {
        if (key == null || key.isEmpty()) return;
        List<String> list = getPinnedApps();
        if (list.remove(key)) {
            savePinnedApps(list);
        }
    }

    public void togglePinnedApp(String key) {
        List<String> list = getPinnedApps();
        if (list.contains(key)) {
            list.remove(key);
        } else {
            list.add(key);
        }
        savePinnedApps(list);
    }

    public boolean movePinnedApp(int fromIndex, int toIndex) {
        List<String> list = getPinnedApps();
        if (fromIndex < 0 || fromIndex >= list.size() || toIndex < 0 || toIndex >= list.size() || fromIndex == toIndex) {
            return false;
        }
        List<String> reordered = reorderKeyList(list, fromIndex, toIndex);
        savePinnedApps(reordered);
        return true;
    }

    public boolean movePinnedAppStep(String key, int delta) {
        if (key == null || key.isEmpty() || delta == 0) return false;
        List<String> list = getPinnedApps();
        int idx = list.indexOf(key);
        if (idx < 0) return false;
        int target = Math.max(0, Math.min(list.size() - 1, idx + delta));
        return movePinnedApp(idx, target);
    }

    public void removeTaskbarShortcut(String key) {
        unpinApp(key);
        removeRecentApp(key);
    }

    public void restoreDefaultTaskbar(List<String> verifiedDefaults) {
        List<String> next = (verifiedDefaults != null && !verifiedDefaults.isEmpty())
                ? deduplicateKeys(verifiedDefaults)
                : getDefaultPinnedAppKeys();
        savePinnedApps(next);
        setTaskbarInitialized(true);
    }

    public void recordRecentApp(String key) {
        if (key == null || key.trim().isEmpty() || isRemovedLegacyAppKey(key.trim())) return;
        List<String> next = prependRecentKey(getRecentApps(), key, 8);
        saveRecentApps(next);
    }

    public List<String> getRecentApps() {
        List<String> out = new ArrayList<>();
        String raw = prefs.getString(KEY_RECENT_APPS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            Set<String> seen = new LinkedHashSet<>();
            for (int i = 0; i < arr.length(); i++) {
                String k = arr.optString(i);
                if (k != null && !k.isEmpty() && !isRemovedLegacyAppKey(k) && seen.add(k)) {
                    out.add(k);
                }
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void saveRecentApps(List<String> keys) {
        List<String> deduped = deduplicateKeys(keys);
        JSONArray arr = new JSONArray();
        for (String k : deduped) arr.put(k);
        prefs.edit().putString(KEY_RECENT_APPS, arr.toString()).apply();
    }

    public void removeRecentApp(String key) {
        if (key == null || key.isEmpty()) return;
        List<String> list = getRecentApps();
        if (list.remove(key)) {
            saveRecentApps(list);
        }
    }

    public boolean hasKnownPackages() {
        return prefs.contains(KEY_KNOWN_PACKAGES);
    }

    public Set<String> getKnownPackages() {
        Set<String> stored = prefs.getStringSet(KEY_KNOWN_PACKAGES, null);
        return stored != null ? new HashSet<>(stored) : new HashSet<>();
    }

    public void saveKnownPackages(Set<String> pkgs) {
        Set<String> copy = pkgs != null ? new HashSet<>(pkgs) : new HashSet<>();
        prefs.edit().putStringSet(KEY_KNOWN_PACKAGES, copy).apply();
    }

    public List<DesktopItem> stripLegacyDefaultItems(List<DesktopItem> current) {
        List<DesktopItem> kept = new ArrayList<>();
        for (DesktopItem item : current) {
            if (item == null) continue;
            if (DesktopItem.TYPE_BUILTIN.equals(item.type)) {
                String k = item.builtinKey != null ? item.builtinKey : "";
                // Strip all old built-in default shortcuts so HyperDroid layout replaces them cleanly
                if ("webapp_manager".equals(k) || "pdf".equals(k) || "text_editor".equals(k)
                        || "file_manager".equals(k) || "browser".equals(k) || "notes".equals(k)
                        || "calculator".equals(k) || "photos".equals(k) || "music".equals(k)
                        || "calendar".equals(k) || "clock".equals(k) || "video".equals(k)
                        || "system_info".equals(k) || "settings".equals(k)) {
                    continue;
                }
            } else if (DesktopItem.TYPE_FOLDER.equals(item.type) && "Utilities".equals(item.title)) {
                boolean onlyLegacyChildren = true;
                for (DesktopItem c : item.children) {
                    if (c == null || !DesktopItem.TYPE_BUILTIN.equals(c.type)) {
                        onlyLegacyChildren = false;
                        break;
                    }
                    String ck = c.builtinKey != null ? c.builtinKey : "";
                    if (!"clock".equals(ck) && !"pdf".equals(ck) && !"text_editor".equals(ck) && !"video".equals(ck)) {
                        onlyLegacyChildren = false;
                        break;
                    }
                }
                if (onlyLegacyChildren) continue;
            } else if (DesktopItem.TYPE_WEB.equals(item.type)
                    && "Google".equals(item.title)
                    && "https://www.google.com".equalsIgnoreCase(item.url)) {
                continue;
            }
            kept.add(item);
        }
        return kept;
    }

    public void migratePinnedAppsForHyperDroid() {
        List<String> cur = getPinnedApps();
        List<String> defaults = getDefaultPinnedAppKeys();
        List<String> merged = new ArrayList<>(defaults);
        for (String k : cur) {
            if (k == null || k.isEmpty() || isRemovedLegacyAppKey(k)) continue;
            // Keep any external user-pinned apps (not old builtin defaults)
            if (!k.startsWith("builtin:") && !merged.contains(k)) {
                merged.add(k);
            }
        }
        savePinnedApps(merged);
    }

    public void addRecentFile(String path) {
        if (path == null || path.isEmpty()) return;
        List<String> recents = getRecentFiles();
        recents.remove(path);
        recents.add(0, path);
        if (recents.size() > 12) {
            recents = recents.subList(0, 12);
        }
        JSONArray arr = new JSONArray();
        for (String r : recents) arr.put(r);
        prefs.edit().putString(KEY_RECENT_FILES, arr.toString()).apply();
    }

    public List<String> getRecentFiles() {
        List<String> out = new ArrayList<>();
        String raw = prefs.getString(KEY_RECENT_FILES, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                out.add(arr.optString(i));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void clearRecentFiles() {
        prefs.edit().putString(KEY_RECENT_FILES, "[]").apply();
    }

    public void incrementLaunchCount(String appKey) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_APP_LAUNCH_COUNTS, "{}"));
            obj.put(appKey, obj.optInt(appKey, 0) + 1);
            prefs.edit().putString(KEY_APP_LAUNCH_COUNTS, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public int getLaunchCount(String appKey) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_APP_LAUNCH_COUNTS, "{}"));
            return obj.optInt(appKey, 0);
        } catch (JSONException e) {
            return 0;
        }
    }

    public void clearLaunchCounts() {
        prefs.edit().putString(KEY_APP_LAUNCH_COUNTS, "{}").apply();
    }

    public void setCustomIconUri(String appKey, String uri) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_CUSTOM_ICONS, "{}"));
            if (uri == null || uri.isEmpty()) obj.remove(appKey);
            else obj.put(appKey, uri);
            prefs.edit().putString(KEY_CUSTOM_ICONS, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public String getCustomIconUri(String appKey) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_CUSTOM_ICONS, "{}"));
            return obj.optString(appKey, "");
        } catch (JSONException e) {
            return "";
        }
    }

    public JSONArray getBookmarks() {
        try {
            return new JSONArray(prefs.getString(KEY_BOOKMARKS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public void saveBookmarks(JSONArray arr) {
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply();
    }

    public JSONArray getBrowserHistory() {
        try {
            return new JSONArray(prefs.getString(KEY_HISTORY, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public void addBrowserHistory(String title, String url) {
        if (!isBrowserSaveHistory()) return;
        JSONArray arr = getBrowserHistory();
        JSONArray next = new JSONArray();
        try {
            JSONObject item = new JSONObject();
            item.put("title", title != null ? title : url);
            item.put("url", url);
            item.put("time", System.currentTimeMillis());
            next.put(item);
            for (int i = 0; i < Math.min(arr.length(), 49); i++) {
                next.put(arr.get(i));
            }
            prefs.edit().putString(KEY_HISTORY, next.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public void clearBrowserHistory() {
        prefs.edit().putString(KEY_HISTORY, "[]").apply();
    }

    public String getNotesJson() {
        return prefs.getString(KEY_NOTES, "[]");
    }

    public void saveNotesJson(String json) {
        prefs.edit().putString(KEY_NOTES, json).apply();
    }

    public JSONObject getCalendarEvents() {
        try {
            return new JSONObject(prefs.getString(KEY_CALENDAR_EVENTS, "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    public void saveCalendarEvents(JSONObject obj) {
        prefs.edit().putString(KEY_CALENDAR_EVENTS, obj.toString()).apply();
    }

    public int getThemeMode() { return prefs.getInt(KEY_THEME_MODE, 0); }
    public void setThemeMode(int mode) { prefs.edit().putInt(KEY_THEME_MODE, mode).apply(); }

    public String getWallpaperKey() { return prefs.getString(KEY_WALLPAPER, "bloom"); }
    public void setWallpaperKey(String key) { prefs.edit().putString(KEY_WALLPAPER, key).apply(); }

    public String getWallpaperUri() { return prefs.getString(KEY_WALLPAPER_URI, ""); }
    public void setWallpaperUri(String uri) { prefs.edit().putString(KEY_WALLPAPER_URI, uri).apply(); }

    public int getIconSizeMode() { return prefs.getInt(KEY_ICON_SIZE, 1); }
    public void setIconSizeMode(int size) { prefs.edit().putInt(KEY_ICON_SIZE, size).apply(); }

    public boolean isTaskbarCentered() { return prefs.getBoolean(KEY_TASKBAR_CENTER, true); }
    public void setTaskbarCentered(boolean centered) { prefs.edit().putBoolean(KEY_TASKBAR_CENTER, centered).apply(); }

    public boolean isReduceAnimations() { return prefs.getBoolean(KEY_REDUCE_ANIM, false); }
    public void setReduceAnimations(boolean reduce) { prefs.edit().putBoolean(KEY_REDUCE_ANIM, reduce).apply(); }

    public boolean isLowRamMode(Context context) {
        if (prefs.contains(KEY_LOW_RAM)) {
            return prefs.getBoolean(KEY_LOW_RAM, false);
        }
        android.app.ActivityManager am = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        return am != null && am.isLowRamDevice();
    }

    public void setLowRamMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_LOW_RAM, enabled).apply();
    }

    public String getUserName() { return prefs.getString(KEY_USER_NAME, "HyperDesk User"); }
    public void setUserName(String name) { prefs.edit().putString(KEY_USER_NAME, name).apply(); }

    public String getDeviceName() {
        String def = (Build.MANUFACTURER != null ? Build.MANUFACTURER : "Android") + " " + (Build.MODEL != null ? Build.MODEL : "Desktop");
        return prefs.getString(KEY_DEVICE_NAME, def.trim());
    }
    public void setDeviceName(String name) { prefs.edit().putString(KEY_DEVICE_NAME, name).apply(); }

    public String getUserSubtitle() { return prefs.getString(KEY_USER_SUBTITLE, "Local Desktop Profile"); }
    public void setUserSubtitle(String subtitle) { prefs.edit().putString(KEY_USER_SUBTITLE, subtitle).apply(); }

    public String getUserAvatarUri() { return prefs.getString(KEY_USER_AVATAR_URI, ""); }
    public void setUserAvatarUri(String uri) { prefs.edit().putString(KEY_USER_AVATAR_URI, uri != null ? uri : "").apply(); }

    public boolean isShowProfileInStart() { return prefs.getBoolean(KEY_SHOW_PROFILE_IN_START, true); }
    public void setShowProfileInStart(boolean show) { prefs.edit().putBoolean(KEY_SHOW_PROFILE_IN_START, show).apply(); }

    public boolean isShowDeviceName() { return prefs.getBoolean(KEY_SHOW_DEVICE_NAME, true); }
    public void setShowDeviceName(boolean show) { prefs.edit().putBoolean(KEY_SHOW_DEVICE_NAME, show).apply(); }

    public int getWorkspaceCount() { return Math.max(1, prefs.getInt(KEY_WORKSPACE_COUNT, 2)); }
    public void setWorkspaceCount(int count) { prefs.edit().putInt(KEY_WORKSPACE_COUNT, Math.max(1, Math.min(6, count))).apply(); }

    public int getActiveWorkspace() { return prefs.getInt(KEY_ACTIVE_WORKSPACE, 0); }
    public void setActiveWorkspace(int idx) { prefs.edit().putInt(KEY_ACTIVE_WORKSPACE, idx).apply(); }

    public String getLanguageCode() { return prefs.getString(KEY_LANGUAGE_CODE, LocaleHelper.LANG_SYSTEM); }
    public void setLanguageCode(String code) { prefs.edit().putString(KEY_LANGUAGE_CODE, code).apply(); }

    public String getDisplayProfile() { return prefs.getString(KEY_DISPLAY_PROFILE, DisplayProfileHelper.PROFILE_AUTO); }
    public void setDisplayProfile(String profile) { prefs.edit().putString(KEY_DISPLAY_PROFILE, profile).apply(); }

    public int getDisplayScalePercent() { return prefs.getInt(KEY_DISPLAY_SCALE, 100); }
    public void setDisplayScalePercent(int pct) {
        int clamped = Math.max(75, Math.min(140, pct));
        prefs.edit().putInt(KEY_DISPLAY_SCALE, clamped).apply();
    }

    public String getAccentColorKey() { return prefs.getString(KEY_ACCENT_COLOR, "blue"); }
    public void setAccentColorKey(String key) { prefs.edit().putString(KEY_ACCENT_COLOR, key).apply(); }

    // Appearance
    public boolean isTransparencyEnabled() { return prefs.getBoolean(KEY_TRANSPARENCY_ENABLED, true); }
    public void setTransparencyEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_TRANSPARENCY_ENABLED, enabled).apply(); }

    public boolean isRoundedCornersEnabled() { return prefs.getBoolean(KEY_ROUNDED_CORNERS, true); }
    public void setRoundedCornersEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_ROUNDED_CORNERS, enabled).apply(); }

    public boolean isWindowShadowEnabled() { return prefs.getBoolean(KEY_WINDOW_SHADOW, true); }
    public void setWindowShadowEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_WINDOW_SHADOW, enabled).apply(); }

    public int getFontSizeMode() { return prefs.getInt(KEY_FONT_SIZE_MODE, 1); }
    public void setFontSizeMode(int mode) { prefs.edit().putInt(KEY_FONT_SIZE_MODE, Math.max(0, Math.min(3, mode))).apply(); }

    // Desktop
    public int getDesktopGridDensity() { return prefs.getInt(KEY_DESKTOP_GRID_DENSITY, 1); }
    public void setDesktopGridDensity(int mode) { prefs.edit().putInt(KEY_DESKTOP_GRID_DENSITY, Math.max(0, Math.min(2, mode))).apply(); }

    public int getDesktopIconSpacing() { return prefs.getInt(KEY_DESKTOP_ICON_SPACING, 1); }
    public void setDesktopIconSpacing(int mode) { prefs.edit().putInt(KEY_DESKTOP_ICON_SPACING, Math.max(0, Math.min(2, mode))).apply(); }

    public boolean isShowDesktopLabels() { return prefs.getBoolean(KEY_SHOW_DESKTOP_LABELS, true); }
    public void setShowDesktopLabels(boolean show) { prefs.edit().putBoolean(KEY_SHOW_DESKTOP_LABELS, show).apply(); }

    public boolean isAutoArrangeDesktop() { return prefs.getBoolean(KEY_AUTO_ARRANGE_DESKTOP, false); }
    public void setAutoArrangeDesktop(boolean auto) { prefs.edit().putBoolean(KEY_AUTO_ARRANGE_DESKTOP, auto).apply(); }

    public boolean isShowDesktopIcons() { return prefs.getBoolean(KEY_SHOW_DESKTOP_ICONS, true); }
    public void setShowDesktopIcons(boolean show) { prefs.edit().putBoolean(KEY_SHOW_DESKTOP_ICONS, show).apply(); }

    public boolean isDesktopContextMenuEnabled() { return prefs.getBoolean(KEY_DESKTOP_CONTEXT_MENU, true); }
    public void setDesktopContextMenuEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_DESKTOP_CONTEXT_MENU, enabled).apply(); }

    public boolean isShowDesktopWidgets() { return prefs.getBoolean(KEY_SHOW_DESKTOP_WIDGETS, true); }
    public void setShowDesktopWidgets(boolean show) { prefs.edit().putBoolean(KEY_SHOW_DESKTOP_WIDGETS, show).apply(); }

    // Taskbar
    public String getTaskbarPosition() { return prefs.getString(KEY_TASKBAR_POSITION, "bottom"); }
    public void setTaskbarPosition(String pos) { prefs.edit().putString(KEY_TASKBAR_POSITION, "top".equals(pos) ? "top" : "bottom").apply(); }

    public int getTaskbarSizeMode() { return prefs.getInt(KEY_TASKBAR_SIZE, 1); }
    public void setTaskbarSizeMode(int mode) { prefs.edit().putInt(KEY_TASKBAR_SIZE, Math.max(0, Math.min(2, mode))).apply(); }

    public boolean isTaskbarTransparent() { return prefs.getBoolean(KEY_TASKBAR_TRANSPARENCY, true); }
    public void setTaskbarTransparent(boolean transparent) { prefs.edit().putBoolean(KEY_TASKBAR_TRANSPARENCY, transparent).apply(); }

    public boolean isTaskbarAutoHide() { return prefs.getBoolean(KEY_TASKBAR_AUTO_HIDE, false); }
    public void setTaskbarAutoHide(boolean autoHide) { prefs.edit().putBoolean(KEY_TASKBAR_AUTO_HIDE, autoHide).apply(); }

    public boolean isTaskbarShowSearch() { return prefs.getBoolean(KEY_TASKBAR_SHOW_SEARCH, true); }
    public void setTaskbarShowSearch(boolean show) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_SEARCH, show).apply(); }

    public boolean isTaskbarShowClock() { return prefs.getBoolean(KEY_TASKBAR_SHOW_CLOCK, true); }
    public void setTaskbarShowClock(boolean show) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_CLOCK, show).apply(); }

    public boolean isTaskbarShowBattery() { return prefs.getBoolean(KEY_TASKBAR_SHOW_BATTERY, true); }
    public void setTaskbarShowBattery(boolean show) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_BATTERY, show).apply(); }

    public boolean isTaskbarShowWifi() { return prefs.getBoolean(KEY_TASKBAR_SHOW_WIFI, true); }
    public void setTaskbarShowWifi(boolean show) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_WIFI, show).apply(); }

    public boolean isTaskbarShowNotifications() { return prefs.getBoolean(KEY_TASKBAR_SHOW_NOTIFS, true); }
    public void setTaskbarShowNotifications(boolean show) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_NOTIFS, show).apply(); }

    public boolean isTaskbarAutoAddNewApps() { return prefs.getBoolean(KEY_TASKBAR_AUTO_ADD_NEW, true); }
    public void setTaskbarAutoAddNewApps(boolean autoAdd) { prefs.edit().putBoolean(KEY_TASKBAR_AUTO_ADD_NEW, autoAdd).apply(); }

    public boolean isTaskbarShowRecentApps() { return prefs.getBoolean(KEY_TASKBAR_SHOW_RECENT, true); }
    public void setTaskbarShowRecentApps(boolean showRecent) { prefs.edit().putBoolean(KEY_TASKBAR_SHOW_RECENT, showRecent).apply(); }

    // Start Menu
    public int getStartMenuLayout() { return prefs.getInt(KEY_START_MENU_LAYOUT, 0); }
    public void setStartMenuLayout(int layout) { prefs.edit().putInt(KEY_START_MENU_LAYOUT, Math.max(0, Math.min(2, layout))).apply(); }

    public boolean isStartShowRecommended() { return prefs.getBoolean(KEY_START_SHOW_RECOMMENDED, true); }
    public void setStartShowRecommended(boolean show) { prefs.edit().putBoolean(KEY_START_SHOW_RECOMMENDED, show).apply(); }

    public boolean isStartShowRecent() { return prefs.getBoolean(KEY_START_SHOW_RECENT, true); }
    public void setStartShowRecent(boolean show) { prefs.edit().putBoolean(KEY_START_SHOW_RECENT, show).apply(); }

    public boolean isStartSearchSuggestions() { return prefs.getBoolean(KEY_START_SEARCH_SUGGESTIONS, true); }
    public void setStartSearchSuggestions(boolean enabled) { prefs.edit().putBoolean(KEY_START_SEARCH_SUGGESTIONS, enabled).apply(); }

    public boolean isStartShowPowerMenu() { return prefs.getBoolean(KEY_START_SHOW_POWER, true); }
    public void setStartShowPowerMenu(boolean show) { prefs.edit().putBoolean(KEY_START_SHOW_POWER, show).apply(); }

    public boolean isStartMenuAnimation() { return prefs.getBoolean(KEY_START_ANIMATION, true); }
    public void setStartMenuAnimation(boolean anim) { prefs.edit().putBoolean(KEY_START_ANIMATION, anim).apply(); }

    // Display
    public int getScreenOrientationMode() { return prefs.getInt(KEY_SCREEN_ORIENTATION, 0); }
    public void setScreenOrientationMode(int mode) { prefs.edit().putInt(KEY_SCREEN_ORIENTATION, Math.max(0, Math.min(2, mode))).apply(); }

    public boolean isFullscreenMode() { return prefs.getBoolean(KEY_FULLSCREEN_MODE, false); }
    public void setFullscreenMode(boolean fs) { prefs.edit().putBoolean(KEY_FULLSCREEN_MODE, fs).apply(); }

    // Apps
    public boolean isWebAppFloatingDefault() { return prefs.getBoolean(KEY_WEBAPP_FLOATING_DEFAULT, true); }
    public void setWebAppFloatingDefault(boolean floating) { prefs.edit().putBoolean(KEY_WEBAPP_FLOATING_DEFAULT, floating).apply(); }

    public boolean isConfirmExternalLaunch() { return prefs.getBoolean(KEY_CONFIRM_EXTERNAL_LAUNCH, false); }
    public void setConfirmExternalLaunch(boolean confirm) { prefs.edit().putBoolean(KEY_CONFIRM_EXTERNAL_LAUNCH, confirm).apply(); }

    // Window Management
    public boolean isFloatingWindowEnabled() { return prefs.getBoolean(KEY_FLOATING_WINDOW_ENABLED, true); }
    public void setFloatingWindowEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_FLOATING_WINDOW_ENABLED, enabled).apply(); }

    public int getDefaultWindowSize() { return prefs.getInt(KEY_DEFAULT_WINDOW_SIZE, 1); }
    public void setDefaultWindowSize(int size) { prefs.edit().putInt(KEY_DEFAULT_WINDOW_SIZE, Math.max(0, Math.min(3, size))).apply(); }

    public boolean isWindowAnimationEnabled() { return prefs.getBoolean(KEY_WINDOW_ANIMATION, true); }
    public void setWindowAnimationEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_WINDOW_ANIMATION, enabled).apply(); }

    public boolean isWindowTransparencyEnabled() { return prefs.getBoolean(KEY_WINDOW_TRANSPARENCY, true); }
    public void setWindowTransparencyEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_WINDOW_TRANSPARENCY, enabled).apply(); }

    public boolean isSnapLayoutEnabled() { return prefs.getBoolean(KEY_SNAP_LAYOUT_ENABLED, true); }
    public void setSnapLayoutEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_SNAP_LAYOUT_ENABLED, enabled).apply(); }

    public boolean isWindowSwitchingEnabled() { return prefs.getBoolean(KEY_WINDOW_SWITCHING_ENABLED, true); }
    public void setWindowSwitchingEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_WINDOW_SWITCHING_ENABLED, enabled).apply(); }

    public boolean isRememberWindowPosition() { return prefs.getBoolean(KEY_REMEMBER_WINDOW_POSITION, true); }
    public void setRememberWindowPosition(boolean remember) { prefs.edit().putBoolean(KEY_REMEMBER_WINDOW_POSITION, remember).apply(); }

    public void saveWindowBounds(String appKey, int x, int y, int w, int h) {
        if (appKey == null || appKey.isEmpty() || !isRememberWindowPosition()) return;
        try {
            JSONObject all = new JSONObject(prefs.getString(KEY_SAVED_WINDOW_BOUNDS, "{}"));
            JSONObject b = new JSONObject();
            b.put("x", x);
            b.put("y", y);
            b.put("w", w);
            b.put("h", h);
            all.put(appKey, b);
            prefs.edit().putString(KEY_SAVED_WINDOW_BOUNDS, all.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public int[] getSavedWindowBounds(String appKey) {
        if (appKey == null || appKey.isEmpty() || !isRememberWindowPosition()) return null;
        try {
            JSONObject all = new JSONObject(prefs.getString(KEY_SAVED_WINDOW_BOUNDS, "{}"));
            JSONObject b = all.optJSONObject(appKey);
            if (b != null) {
                return new int[]{b.optInt("x", 0), b.optInt("y", 0), b.optInt("w", 0), b.optInt("h", 0)};
            }
        } catch (JSONException ignored) {
        }
        return null;
    }

    // Browser Settings
    public String getBrowserSearchEngine() { return prefs.getString(KEY_BROWSER_SEARCH_ENGINE, "google"); }
    public void setBrowserSearchEngine(String engine) { prefs.edit().putString(KEY_BROWSER_SEARCH_ENGINE, engine).apply(); }

    public String buildSearchUrl(String query) {
        String encoded = Uri.encode(query != null ? query.trim() : "");
        String engine = getBrowserSearchEngine();
        if ("duckduckgo".equals(engine)) return "https://duckduckgo.com/?q=" + encoded;
        if ("bing".equals(engine)) return "https://www.bing.com/search?q=" + encoded;
        if ("brave".equals(engine)) return "https://search.brave.com/search?q=" + encoded;
        if ("ecosia".equals(engine)) return "https://www.ecosia.org/search?q=" + encoded;
        return "https://www.google.com/search?q=" + encoded;
    }

    public String getBrowserHomepage() { return prefs.getString(KEY_BROWSER_HOMEPAGE, "https://www.google.com"); }
    public void setBrowserHomepage(String url) {
        String clean = (url == null || url.trim().isEmpty()) ? "https://www.google.com" : url.trim();
        prefs.edit().putString(KEY_BROWSER_HOMEPAGE, clean).apply();
    }

    public String getBrowserDownloadFolder() { return prefs.getString(KEY_BROWSER_DOWNLOAD_FOLDER, "Downloads"); }
    public void setBrowserDownloadFolder(String folder) { prefs.edit().putString(KEY_BROWSER_DOWNLOAD_FOLDER, folder).apply(); }

    public int getBrowserThemeMode() { return prefs.getInt(KEY_BROWSER_THEME, 0); }
    public void setBrowserThemeMode(int mode) { prefs.edit().putInt(KEY_BROWSER_THEME, Math.max(0, Math.min(2, mode))).apply(); }

    public boolean isBrowserDesktopModeDefault() { return prefs.getBoolean(KEY_BROWSER_DESKTOP_MODE, false); }
    public void setBrowserDesktopModeDefault(boolean enabled) { prefs.edit().putBoolean(KEY_BROWSER_DESKTOP_MODE, enabled).apply(); }

    public boolean isBrowserSaveHistory() { return prefs.getBoolean(KEY_BROWSER_SAVE_HISTORY, true); }
    public void setBrowserSaveHistory(boolean save) { prefs.edit().putBoolean(KEY_BROWSER_SAVE_HISTORY, save).apply(); }

    public boolean isBrowserThirdPartyCookies() { return prefs.getBoolean(KEY_BROWSER_THIRD_PARTY_COOKIES, true); }
    public void setBrowserThirdPartyCookies(boolean allow) { prefs.edit().putBoolean(KEY_BROWSER_THIRD_PARTY_COOKIES, allow).apply(); }

    public boolean isBrowserJsEnabled() { return prefs.getBoolean(KEY_BROWSER_JS_ENABLED, true); }
    public void setBrowserJsEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_BROWSER_JS_ENABLED, enabled).apply(); }

    public boolean isBrowserAllowPopups() { return prefs.getBoolean(KEY_BROWSER_ALLOW_POPUPS, false); }
    public void setBrowserAllowPopups(boolean allow) { prefs.edit().putBoolean(KEY_BROWSER_ALLOW_POPUPS, allow).apply(); }

    // File Manager Settings
    public String getFmDefaultFolder() { return prefs.getString(KEY_FM_DEFAULT_FOLDER, "root"); }
    public void setFmDefaultFolder(String key) { prefs.edit().putString(KEY_FM_DEFAULT_FOLDER, key).apply(); }

    public boolean isFmGridView() { return prefs.getBoolean(KEY_FM_GRID_VIEW, false); }
    public void setFmGridView(boolean grid) { prefs.edit().putBoolean(KEY_FM_GRID_VIEW, grid).apply(); }

    public boolean isFmShowHiddenFiles() { return prefs.getBoolean(KEY_FM_SHOW_HIDDEN, false); }
    public void setFmShowHiddenFiles(boolean show) { prefs.edit().putBoolean(KEY_FM_SHOW_HIDDEN, show).apply(); }

    public int getFmSortMode() { return prefs.getInt(KEY_FM_SORT_MODE, 0); }
    public void setFmSortMode(int mode) { prefs.edit().putInt(KEY_FM_SORT_MODE, Math.max(0, Math.min(2, mode))).apply(); }

    public boolean isFmFilePreviewEnabled() { return prefs.getBoolean(KEY_FM_FILE_PREVIEW, true); }
    public void setFmFilePreviewEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_FM_FILE_PREVIEW, enabled).apply(); }

    // Notifications
    public boolean isNotifCenterEnabled() { return prefs.getBoolean(KEY_NOTIF_CENTER_ENABLED, true); }
    public void setNotifCenterEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_NOTIF_CENTER_ENABLED, enabled).apply(); }

    public boolean isNotifPopupEnabled() { return prefs.getBoolean(KEY_NOTIF_POPUP_ENABLED, true); }
    public void setNotifPopupEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_NOTIF_POPUP_ENABLED, enabled).apply(); }

    public boolean isNotifAppBridgeEnabled() { return prefs.getBoolean(KEY_NOTIF_APP_BRIDGE, true); }
    public void setNotifAppBridgeEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_NOTIF_APP_BRIDGE, enabled).apply(); }

    public boolean isNotifBadgeEnabled() { return prefs.getBoolean(KEY_NOTIF_BADGE_ENABLED, true); }
    public void setNotifBadgeEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_NOTIF_BADGE_ENABLED, enabled).apply(); }

    public boolean isNotifSoundEnabled() { return prefs.getBoolean(KEY_NOTIF_SOUND_ENABLED, true); }
    public void setNotifSoundEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_NOTIF_SOUND_ENABLED, enabled).apply(); }

    // Performance
    public boolean isBackgroundIconPreload() { return prefs.getBoolean(KEY_BACKGROUND_LOADING, true); }
    public void setBackgroundIconPreload(boolean enabled) { prefs.edit().putBoolean(KEY_BACKGROUND_LOADING, enabled).apply(); }

    // HyperDesk AI Assistant
    public String getAiName() {
        String name = prefs.getString(KEY_AI_NAME, "HyperDesk AI");
        return (name == null || name.trim().isEmpty()) ? "HyperDesk AI" : name.trim();
    }
    public void setAiName(String name) {
        String clean = (name == null || name.trim().isEmpty()) ? "HyperDesk AI" : name.trim();
        prefs.edit().putString(KEY_AI_NAME, clean).apply();
    }

    public String getAiLanguage() {
        String lang = prefs.getString(KEY_AI_LANGUAGE, "id");
        return "en".equalsIgnoreCase(lang) ? "en" : "id";
    }
    public void setAiLanguage(String lang) {
        prefs.edit().putString(KEY_AI_LANGUAGE, "en".equalsIgnoreCase(lang) ? "en" : "id").apply();
    }

    public int getAiThemeMode() { return prefs.getInt(KEY_AI_THEME_MODE, 0); }
    public void setAiThemeMode(int mode) { prefs.edit().putInt(KEY_AI_THEME_MODE, Math.max(0, Math.min(2, mode))).apply(); }

    public String getAiProvider() { return prefs.getString(KEY_AI_PROVIDER, AiApiClient.PROVIDER_OPENAI); }
    public void setAiProvider(String provider) {
        String clean = (provider == null || provider.trim().isEmpty()) ? AiApiClient.PROVIDER_OPENAI : provider.trim();
        prefs.edit().putString(KEY_AI_PROVIDER, clean).apply();
    }

    public String getAiEndpoint() { return prefs.getString(KEY_AI_ENDPOINT, AiApiClient.ENDPOINT_OPENAI); }
    public void setAiEndpoint(String endpoint) {
        String clean = endpoint != null ? endpoint.trim() : "";
        if (clean.isEmpty()) clean = AiApiClient.getDefaultEndpointForProvider(getAiProvider());
        prefs.edit().putString(KEY_AI_ENDPOINT, clean).apply();
    }

    public String getAiModel() { return prefs.getString(KEY_AI_MODEL, "gpt-4o-mini"); }
    public void setAiModel(String model) {
        String clean = (model == null || model.trim().isEmpty()) ? AiApiClient.getDefaultModelForProvider(getAiProvider()) : model.trim();
        prefs.edit().putString(KEY_AI_MODEL, clean).apply();
    }

    public boolean isAiVoiceEnabled() { return prefs.getBoolean(KEY_AI_VOICE_ENABLED, true); }
    public void setAiVoiceEnabled(boolean enabled) { prefs.edit().putBoolean(KEY_AI_VOICE_ENABLED, enabled).apply(); }

    public boolean isAiAutoSpeak() { return prefs.getBoolean(KEY_AI_AUTO_SPEAK, false); }
    public void setAiAutoSpeak(boolean autoSpeak) { prefs.edit().putBoolean(KEY_AI_AUTO_SPEAK, autoSpeak).apply(); }

    public String getAiVoiceProfile() { return prefs.getString(KEY_AI_VOICE_PROFILE, AiVoiceController.VOICE_BALANCED); }
    public void setAiVoiceProfile(String profile) {
        String clean = (profile == null || profile.trim().isEmpty()) ? AiVoiceController.VOICE_BALANCED : profile.trim();
        prefs.edit().putString(KEY_AI_VOICE_PROFILE, clean).apply();
    }

    public String getAiApiKey() { return aiSecureStorage.getApiKey(); }
    public boolean saveAiApiKey(String key) { return aiSecureStorage.saveApiKey(key); }
    public boolean hasAiApiKey() { return aiSecureStorage.hasApiKey(); }
    public String getMaskedAiApiKey() { return aiSecureStorage.getMaskedApiKey(); }
    public void clearAiApiKey() { aiSecureStorage.clearApiKey(); }

    public List<AiSession> loadAiSessions() {
        List<AiSession> out = new ArrayList<>();
        String raw = prefs.getString(KEY_AI_SESSIONS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) out.add(AiSession.fromJson(obj));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void saveAiSessions(List<AiSession> sessions) {
        JSONArray arr = new JSONArray();
        if (sessions != null) {
            int limit = Math.min(20, sessions.size());
            for (int i = 0; i < limit; i++) {
                try {
                    arr.put(sessions.get(i).toJson());
                } catch (JSONException ignored) {
                }
            }
        }
        prefs.edit().putString(KEY_AI_SESSIONS, arr.toString()).apply();
    }

    public String getActiveAiSessionId() { return prefs.getString(KEY_AI_ACTIVE_SESSION, ""); }
    public void setActiveAiSessionId(String id) { prefs.edit().putString(KEY_AI_ACTIVE_SESSION, id != null ? id : "").apply(); }

    public void clearAllAiHistory() {
        prefs.edit()
                .putString(KEY_AI_SESSIONS, "[]")
                .remove(KEY_AI_ACTIVE_SESSION)
                .apply();
    }

    public void setCustomAppLabel(String appKey, String label) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_CUSTOM_LABELS, "{}"));
            if (label == null || label.trim().isEmpty()) obj.remove(appKey);
            else obj.put(appKey, label.trim());
            prefs.edit().putString(KEY_CUSTOM_LABELS, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public String getCustomAppLabel(String appKey) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_CUSTOM_LABELS, "{}"));
            return obj.optString(appKey, "");
        } catch (JSONException e) {
            return "";
        }
    }

    public String getWorkspaceName(int idx) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_WORKSPACE_NAMES, "{}"));
            String name = obj.optString(String.valueOf(idx), "");
            if (!name.isEmpty()) return name;
        } catch (JSONException ignored) {
        }
        return "Desktop " + (idx + 1);
    }

    public void setWorkspaceName(int idx, String name) {
        try {
            JSONObject obj = new JSONObject(prefs.getString(KEY_WORKSPACE_NAMES, "{}"));
            if (name == null || name.trim().isEmpty()) obj.remove(String.valueOf(idx));
            else obj.put(String.valueOf(idx), name.trim());
            prefs.edit().putString(KEY_WORKSPACE_NAMES, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public List<WebAppEntry> getWebApps() {
        List<WebAppEntry> out = new ArrayList<>();
        String raw = prefs.getString(KEY_WEB_APPS, "");
        if (raw.isEmpty()) {
            out.add(new WebAppEntry("Google", "https://www.google.com", true, true));
            out.add(new WebAppEntry("GitHub", "https://github.com", true, true));
            out.add(new WebAppEntry("Wikipedia", "https://www.wikipedia.org", true, true));
            return out;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(WebAppEntry.fromJson(o));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    public void saveWebApps(List<WebAppEntry> apps) {
        JSONArray arr = new JSONArray();
        if (apps != null) {
            for (WebAppEntry entry : apps) {
                try {
                    arr.put(entry.toJson());
                } catch (JSONException ignored) {
                }
            }
        }
        prefs.edit().putString(KEY_WEB_APPS, arr.toString()).apply();
    }

    public JSONObject exportAllToJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("version", 2);
        root.put(KEY_DESKTOP_ITEMS, new JSONArray(prefs.getString(KEY_DESKTOP_ITEMS, "[]")));
        root.put(KEY_PINNED_APPS, new JSONArray(prefs.getString(KEY_PINNED_APPS, "[]")));
        root.put(KEY_CUSTOM_ICONS, new JSONObject(prefs.getString(KEY_CUSTOM_ICONS, "{}")));
        root.put(KEY_CUSTOM_LABELS, new JSONObject(prefs.getString(KEY_CUSTOM_LABELS, "{}")));
        root.put(KEY_BOOKMARKS, getBookmarks());
        root.put(KEY_NOTES, new JSONArray(getNotesJson()));
        root.put(KEY_CALENDAR_EVENTS, getCalendarEvents());
        root.put(KEY_WEB_APPS, prefs.getString(KEY_WEB_APPS, ""));
        root.put(KEY_THEME_MODE, getThemeMode());
        root.put(KEY_WALLPAPER, getWallpaperKey());
        root.put(KEY_WALLPAPER_URI, getWallpaperUri());
        root.put(KEY_ICON_SIZE, getIconSizeMode());
        root.put(KEY_TASKBAR_CENTER, isTaskbarCentered());
        root.put(KEY_REDUCE_ANIM, isReduceAnimations());
        root.put(KEY_USER_NAME, getUserName());
        root.put(KEY_DEVICE_NAME, getDeviceName());
        root.put(KEY_USER_SUBTITLE, getUserSubtitle());
        root.put(KEY_USER_AVATAR_URI, getUserAvatarUri());
        root.put(KEY_SHOW_PROFILE_IN_START, isShowProfileInStart());
        root.put(KEY_SHOW_DEVICE_NAME, isShowDeviceName());
        root.put(KEY_WORKSPACE_COUNT, getWorkspaceCount());
        root.put(KEY_WORKSPACE_NAMES, new JSONObject(prefs.getString(KEY_WORKSPACE_NAMES, "{}")));
        root.put(KEY_LANGUAGE_CODE, getLanguageCode());
        root.put(KEY_DISPLAY_PROFILE, getDisplayProfile());
        root.put(KEY_DISPLAY_SCALE, getDisplayScalePercent());
        root.put(KEY_ACCENT_COLOR, getAccentColorKey());

        root.put(KEY_TRANSPARENCY_ENABLED, isTransparencyEnabled());
        root.put(KEY_ROUNDED_CORNERS, isRoundedCornersEnabled());
        root.put(KEY_WINDOW_SHADOW, isWindowShadowEnabled());
        root.put(KEY_FONT_SIZE_MODE, getFontSizeMode());

        root.put(KEY_DESKTOP_GRID_DENSITY, getDesktopGridDensity());
        root.put(KEY_DESKTOP_ICON_SPACING, getDesktopIconSpacing());
        root.put(KEY_SHOW_DESKTOP_LABELS, isShowDesktopLabels());
        root.put(KEY_AUTO_ARRANGE_DESKTOP, isAutoArrangeDesktop());
        root.put(KEY_SHOW_DESKTOP_ICONS, isShowDesktopIcons());
        root.put(KEY_DESKTOP_CONTEXT_MENU, isDesktopContextMenuEnabled());
        root.put(KEY_SHOW_DESKTOP_WIDGETS, isShowDesktopWidgets());

        root.put(KEY_TASKBAR_POSITION, getTaskbarPosition());
        root.put(KEY_TASKBAR_SIZE, getTaskbarSizeMode());
        root.put(KEY_TASKBAR_TRANSPARENCY, isTaskbarTransparent());
        root.put(KEY_TASKBAR_AUTO_HIDE, isTaskbarAutoHide());
        root.put(KEY_TASKBAR_SHOW_SEARCH, isTaskbarShowSearch());
        root.put(KEY_TASKBAR_SHOW_CLOCK, isTaskbarShowClock());
        root.put(KEY_TASKBAR_SHOW_BATTERY, isTaskbarShowBattery());
        root.put(KEY_TASKBAR_SHOW_WIFI, isTaskbarShowWifi());
        root.put(KEY_TASKBAR_SHOW_NOTIFS, isTaskbarShowNotifications());
        root.put(KEY_TASKBAR_AUTO_ADD_NEW, isTaskbarAutoAddNewApps());
        root.put(KEY_TASKBAR_SHOW_RECENT, isTaskbarShowRecentApps());
        root.put(KEY_RECENT_APPS, new JSONArray(prefs.getString(KEY_RECENT_APPS, "[]")));

        root.put(KEY_START_MENU_LAYOUT, getStartMenuLayout());
        root.put(KEY_START_SHOW_RECOMMENDED, isStartShowRecommended());
        root.put(KEY_START_SHOW_RECENT, isStartShowRecent());
        root.put(KEY_START_SEARCH_SUGGESTIONS, isStartSearchSuggestions());
        root.put(KEY_START_SHOW_POWER, isStartShowPowerMenu());
        root.put(KEY_START_ANIMATION, isStartMenuAnimation());

        root.put(KEY_SCREEN_ORIENTATION, getScreenOrientationMode());
        root.put(KEY_FULLSCREEN_MODE, isFullscreenMode());
        root.put(KEY_WEBAPP_FLOATING_DEFAULT, isWebAppFloatingDefault());
        root.put(KEY_CONFIRM_EXTERNAL_LAUNCH, isConfirmExternalLaunch());

        root.put(KEY_FLOATING_WINDOW_ENABLED, isFloatingWindowEnabled());
        root.put(KEY_DEFAULT_WINDOW_SIZE, getDefaultWindowSize());
        root.put(KEY_WINDOW_ANIMATION, isWindowAnimationEnabled());
        root.put(KEY_WINDOW_TRANSPARENCY, isWindowTransparencyEnabled());
        root.put(KEY_SNAP_LAYOUT_ENABLED, isSnapLayoutEnabled());
        root.put(KEY_WINDOW_SWITCHING_ENABLED, isWindowSwitchingEnabled());
        root.put(KEY_REMEMBER_WINDOW_POSITION, isRememberWindowPosition());

        root.put(KEY_BROWSER_SEARCH_ENGINE, getBrowserSearchEngine());
        root.put(KEY_BROWSER_HOMEPAGE, getBrowserHomepage());
        root.put(KEY_BROWSER_DOWNLOAD_FOLDER, getBrowserDownloadFolder());
        root.put(KEY_BROWSER_THEME, getBrowserThemeMode());
        root.put(KEY_BROWSER_DESKTOP_MODE, isBrowserDesktopModeDefault());
        root.put(KEY_BROWSER_SAVE_HISTORY, isBrowserSaveHistory());
        root.put(KEY_BROWSER_THIRD_PARTY_COOKIES, isBrowserThirdPartyCookies());
        root.put(KEY_BROWSER_JS_ENABLED, isBrowserJsEnabled());
        root.put(KEY_BROWSER_ALLOW_POPUPS, isBrowserAllowPopups());

        root.put(KEY_FM_DEFAULT_FOLDER, getFmDefaultFolder());
        root.put(KEY_FM_GRID_VIEW, isFmGridView());
        root.put(KEY_FM_SHOW_HIDDEN, isFmShowHiddenFiles());
        root.put(KEY_FM_SORT_MODE, getFmSortMode());
        root.put(KEY_FM_FILE_PREVIEW, isFmFilePreviewEnabled());

        root.put(KEY_NOTIF_CENTER_ENABLED, isNotifCenterEnabled());
        root.put(KEY_NOTIF_POPUP_ENABLED, isNotifPopupEnabled());
        root.put(KEY_NOTIF_APP_BRIDGE, isNotifAppBridgeEnabled());
        root.put(KEY_NOTIF_BADGE_ENABLED, isNotifBadgeEnabled());
        root.put(KEY_NOTIF_SOUND_ENABLED, isNotifSoundEnabled());
        root.put(KEY_BACKGROUND_LOADING, isBackgroundIconPreload());
        root.put(KEY_AI_NAME, getAiName());
        root.put(KEY_AI_LANGUAGE, getAiLanguage());
        root.put(KEY_AI_THEME_MODE, getAiThemeMode());
        root.put(KEY_AI_PROVIDER, getAiProvider());
        root.put(KEY_AI_ENDPOINT, getAiEndpoint());
        root.put(KEY_AI_MODEL, getAiModel());
        root.put(KEY_AI_VOICE_ENABLED, isAiVoiceEnabled());
        root.put(KEY_AI_AUTO_SPEAK, isAiAutoSpeak());
        root.put(KEY_AI_VOICE_PROFILE, getAiVoiceProfile());
        return root;
    }

    public boolean importAllFromJson(JSONObject root) {
        if (root == null) return false;
        SharedPreferences.Editor ed = prefs.edit();
        JSONArray desktopArr = root.optJSONArray(KEY_DESKTOP_ITEMS);
        if (desktopArr != null) ed.putString(KEY_DESKTOP_ITEMS, desktopArr.toString());
        JSONArray pinnedArr = root.optJSONArray(KEY_PINNED_APPS);
        if (pinnedArr != null && pinnedArr.length() > 0) ed.putString(KEY_PINNED_APPS, pinnedArr.toString());
        JSONObject iconsObj = root.optJSONObject(KEY_CUSTOM_ICONS);
        if (iconsObj != null) ed.putString(KEY_CUSTOM_ICONS, iconsObj.toString());
        JSONObject labelsObj = root.optJSONObject(KEY_CUSTOM_LABELS);
        if (labelsObj != null) ed.putString(KEY_CUSTOM_LABELS, labelsObj.toString());
        JSONArray bmArr = root.optJSONArray(KEY_BOOKMARKS);
        if (bmArr != null) ed.putString(KEY_BOOKMARKS, bmArr.toString());
        JSONArray notesArr = root.optJSONArray(KEY_NOTES);
        if (notesArr != null) ed.putString(KEY_NOTES, notesArr.toString());
        JSONObject calObj = root.optJSONObject(KEY_CALENDAR_EVENTS);
        if (calObj != null) ed.putString(KEY_CALENDAR_EVENTS, calObj.toString());
        if (root.has(KEY_WEB_APPS)) ed.putString(KEY_WEB_APPS, root.optString(KEY_WEB_APPS, ""));
        if (root.has(KEY_THEME_MODE)) ed.putInt(KEY_THEME_MODE, root.optInt(KEY_THEME_MODE, 0));
        if (root.has(KEY_WALLPAPER)) ed.putString(KEY_WALLPAPER, root.optString(KEY_WALLPAPER, "bloom"));
        if (root.has(KEY_WALLPAPER_URI)) ed.putString(KEY_WALLPAPER_URI, root.optString(KEY_WALLPAPER_URI, ""));
        if (root.has(KEY_ICON_SIZE)) ed.putInt(KEY_ICON_SIZE, root.optInt(KEY_ICON_SIZE, 1));
        if (root.has(KEY_TASKBAR_CENTER)) ed.putBoolean(KEY_TASKBAR_CENTER, root.optBoolean(KEY_TASKBAR_CENTER, true));
        if (root.has(KEY_REDUCE_ANIM)) ed.putBoolean(KEY_REDUCE_ANIM, root.optBoolean(KEY_REDUCE_ANIM, false));
        if (root.has(KEY_USER_NAME)) ed.putString(KEY_USER_NAME, root.optString(KEY_USER_NAME, "HyperDesk User"));
        if (root.has(KEY_DEVICE_NAME)) ed.putString(KEY_DEVICE_NAME, root.optString(KEY_DEVICE_NAME, getDeviceName()));
        if (root.has(KEY_USER_SUBTITLE)) ed.putString(KEY_USER_SUBTITLE, root.optString(KEY_USER_SUBTITLE, "Local Desktop Profile"));
        if (root.has(KEY_USER_AVATAR_URI)) ed.putString(KEY_USER_AVATAR_URI, root.optString(KEY_USER_AVATAR_URI, ""));
        if (root.has(KEY_SHOW_PROFILE_IN_START)) ed.putBoolean(KEY_SHOW_PROFILE_IN_START, root.optBoolean(KEY_SHOW_PROFILE_IN_START, true));
        if (root.has(KEY_SHOW_DEVICE_NAME)) ed.putBoolean(KEY_SHOW_DEVICE_NAME, root.optBoolean(KEY_SHOW_DEVICE_NAME, true));
        if (root.has(KEY_WORKSPACE_COUNT)) ed.putInt(KEY_WORKSPACE_COUNT, root.optInt(KEY_WORKSPACE_COUNT, 2));
        JSONObject wsNamesObj = root.optJSONObject(KEY_WORKSPACE_NAMES);
        if (wsNamesObj != null) ed.putString(KEY_WORKSPACE_NAMES, wsNamesObj.toString());
        if (root.has(KEY_LANGUAGE_CODE)) ed.putString(KEY_LANGUAGE_CODE, root.optString(KEY_LANGUAGE_CODE, LocaleHelper.LANG_SYSTEM));
        if (root.has(KEY_DISPLAY_PROFILE)) ed.putString(KEY_DISPLAY_PROFILE, root.optString(KEY_DISPLAY_PROFILE, DisplayProfileHelper.PROFILE_AUTO));
        if (root.has(KEY_DISPLAY_SCALE)) ed.putInt(KEY_DISPLAY_SCALE, root.optInt(KEY_DISPLAY_SCALE, 100));
        if (root.has(KEY_ACCENT_COLOR)) ed.putString(KEY_ACCENT_COLOR, root.optString(KEY_ACCENT_COLOR, "blue"));

        if (root.has(KEY_TRANSPARENCY_ENABLED)) ed.putBoolean(KEY_TRANSPARENCY_ENABLED, root.optBoolean(KEY_TRANSPARENCY_ENABLED, true));
        if (root.has(KEY_ROUNDED_CORNERS)) ed.putBoolean(KEY_ROUNDED_CORNERS, root.optBoolean(KEY_ROUNDED_CORNERS, true));
        if (root.has(KEY_WINDOW_SHADOW)) ed.putBoolean(KEY_WINDOW_SHADOW, root.optBoolean(KEY_WINDOW_SHADOW, true));
        if (root.has(KEY_FONT_SIZE_MODE)) ed.putInt(KEY_FONT_SIZE_MODE, root.optInt(KEY_FONT_SIZE_MODE, 1));

        if (root.has(KEY_DESKTOP_GRID_DENSITY)) ed.putInt(KEY_DESKTOP_GRID_DENSITY, root.optInt(KEY_DESKTOP_GRID_DENSITY, 1));
        if (root.has(KEY_DESKTOP_ICON_SPACING)) ed.putInt(KEY_DESKTOP_ICON_SPACING, root.optInt(KEY_DESKTOP_ICON_SPACING, 1));
        if (root.has(KEY_SHOW_DESKTOP_LABELS)) ed.putBoolean(KEY_SHOW_DESKTOP_LABELS, root.optBoolean(KEY_SHOW_DESKTOP_LABELS, true));
        if (root.has(KEY_AUTO_ARRANGE_DESKTOP)) ed.putBoolean(KEY_AUTO_ARRANGE_DESKTOP, root.optBoolean(KEY_AUTO_ARRANGE_DESKTOP, false));
        if (root.has(KEY_SHOW_DESKTOP_ICONS)) ed.putBoolean(KEY_SHOW_DESKTOP_ICONS, root.optBoolean(KEY_SHOW_DESKTOP_ICONS, true));
        if (root.has(KEY_DESKTOP_CONTEXT_MENU)) ed.putBoolean(KEY_DESKTOP_CONTEXT_MENU, root.optBoolean(KEY_DESKTOP_CONTEXT_MENU, true));
        if (root.has(KEY_SHOW_DESKTOP_WIDGETS)) ed.putBoolean(KEY_SHOW_DESKTOP_WIDGETS, root.optBoolean(KEY_SHOW_DESKTOP_WIDGETS, true));

        if (root.has(KEY_TASKBAR_POSITION)) ed.putString(KEY_TASKBAR_POSITION, root.optString(KEY_TASKBAR_POSITION, "bottom"));
        if (root.has(KEY_TASKBAR_SIZE)) ed.putInt(KEY_TASKBAR_SIZE, root.optInt(KEY_TASKBAR_SIZE, 1));
        if (root.has(KEY_TASKBAR_TRANSPARENCY)) ed.putBoolean(KEY_TASKBAR_TRANSPARENCY, root.optBoolean(KEY_TASKBAR_TRANSPARENCY, true));
        if (root.has(KEY_TASKBAR_AUTO_HIDE)) ed.putBoolean(KEY_TASKBAR_AUTO_HIDE, root.optBoolean(KEY_TASKBAR_AUTO_HIDE, false));
        if (root.has(KEY_TASKBAR_SHOW_SEARCH)) ed.putBoolean(KEY_TASKBAR_SHOW_SEARCH, root.optBoolean(KEY_TASKBAR_SHOW_SEARCH, true));
        if (root.has(KEY_TASKBAR_SHOW_CLOCK)) ed.putBoolean(KEY_TASKBAR_SHOW_CLOCK, root.optBoolean(KEY_TASKBAR_SHOW_CLOCK, true));
        if (root.has(KEY_TASKBAR_SHOW_BATTERY)) ed.putBoolean(KEY_TASKBAR_SHOW_BATTERY, root.optBoolean(KEY_TASKBAR_SHOW_BATTERY, true));
        if (root.has(KEY_TASKBAR_SHOW_WIFI)) ed.putBoolean(KEY_TASKBAR_SHOW_WIFI, root.optBoolean(KEY_TASKBAR_SHOW_WIFI, true));
        if (root.has(KEY_TASKBAR_SHOW_NOTIFS)) ed.putBoolean(KEY_TASKBAR_SHOW_NOTIFS, root.optBoolean(KEY_TASKBAR_SHOW_NOTIFS, true));
        if (root.has(KEY_TASKBAR_AUTO_ADD_NEW)) ed.putBoolean(KEY_TASKBAR_AUTO_ADD_NEW, root.optBoolean(KEY_TASKBAR_AUTO_ADD_NEW, true));
        if (root.has(KEY_TASKBAR_SHOW_RECENT)) ed.putBoolean(KEY_TASKBAR_SHOW_RECENT, root.optBoolean(KEY_TASKBAR_SHOW_RECENT, true));
        JSONArray recentAppsArr = root.optJSONArray(KEY_RECENT_APPS);
        if (recentAppsArr != null) ed.putString(KEY_RECENT_APPS, recentAppsArr.toString());

        if (root.has(KEY_START_MENU_LAYOUT)) ed.putInt(KEY_START_MENU_LAYOUT, root.optInt(KEY_START_MENU_LAYOUT, 0));
        if (root.has(KEY_START_SHOW_RECOMMENDED)) ed.putBoolean(KEY_START_SHOW_RECOMMENDED, root.optBoolean(KEY_START_SHOW_RECOMMENDED, true));
        if (root.has(KEY_START_SHOW_RECENT)) ed.putBoolean(KEY_START_SHOW_RECENT, root.optBoolean(KEY_START_SHOW_RECENT, true));
        if (root.has(KEY_START_SEARCH_SUGGESTIONS)) ed.putBoolean(KEY_START_SEARCH_SUGGESTIONS, root.optBoolean(KEY_START_SEARCH_SUGGESTIONS, true));
        if (root.has(KEY_START_SHOW_POWER)) ed.putBoolean(KEY_START_SHOW_POWER, root.optBoolean(KEY_START_SHOW_POWER, true));
        if (root.has(KEY_START_ANIMATION)) ed.putBoolean(KEY_START_ANIMATION, root.optBoolean(KEY_START_ANIMATION, true));

        if (root.has(KEY_SCREEN_ORIENTATION)) ed.putInt(KEY_SCREEN_ORIENTATION, root.optInt(KEY_SCREEN_ORIENTATION, 0));
        if (root.has(KEY_FULLSCREEN_MODE)) ed.putBoolean(KEY_FULLSCREEN_MODE, root.optBoolean(KEY_FULLSCREEN_MODE, false));
        if (root.has(KEY_WEBAPP_FLOATING_DEFAULT)) ed.putBoolean(KEY_WEBAPP_FLOATING_DEFAULT, root.optBoolean(KEY_WEBAPP_FLOATING_DEFAULT, true));
        if (root.has(KEY_CONFIRM_EXTERNAL_LAUNCH)) ed.putBoolean(KEY_CONFIRM_EXTERNAL_LAUNCH, root.optBoolean(KEY_CONFIRM_EXTERNAL_LAUNCH, false));

        if (root.has(KEY_FLOATING_WINDOW_ENABLED)) ed.putBoolean(KEY_FLOATING_WINDOW_ENABLED, root.optBoolean(KEY_FLOATING_WINDOW_ENABLED, true));
        if (root.has(KEY_DEFAULT_WINDOW_SIZE)) ed.putInt(KEY_DEFAULT_WINDOW_SIZE, root.optInt(KEY_DEFAULT_WINDOW_SIZE, 1));
        if (root.has(KEY_WINDOW_ANIMATION)) ed.putBoolean(KEY_WINDOW_ANIMATION, root.optBoolean(KEY_WINDOW_ANIMATION, true));
        if (root.has(KEY_WINDOW_TRANSPARENCY)) ed.putBoolean(KEY_WINDOW_TRANSPARENCY, root.optBoolean(KEY_WINDOW_TRANSPARENCY, true));
        if (root.has(KEY_SNAP_LAYOUT_ENABLED)) ed.putBoolean(KEY_SNAP_LAYOUT_ENABLED, root.optBoolean(KEY_SNAP_LAYOUT_ENABLED, true));
        if (root.has(KEY_WINDOW_SWITCHING_ENABLED)) ed.putBoolean(KEY_WINDOW_SWITCHING_ENABLED, root.optBoolean(KEY_WINDOW_SWITCHING_ENABLED, true));
        if (root.has(KEY_REMEMBER_WINDOW_POSITION)) ed.putBoolean(KEY_REMEMBER_WINDOW_POSITION, root.optBoolean(KEY_REMEMBER_WINDOW_POSITION, true));

        if (root.has(KEY_BROWSER_SEARCH_ENGINE)) ed.putString(KEY_BROWSER_SEARCH_ENGINE, root.optString(KEY_BROWSER_SEARCH_ENGINE, "google"));
        if (root.has(KEY_BROWSER_HOMEPAGE)) ed.putString(KEY_BROWSER_HOMEPAGE, root.optString(KEY_BROWSER_HOMEPAGE, "https://www.google.com"));
        if (root.has(KEY_BROWSER_DOWNLOAD_FOLDER)) ed.putString(KEY_BROWSER_DOWNLOAD_FOLDER, root.optString(KEY_BROWSER_DOWNLOAD_FOLDER, "Downloads"));
        if (root.has(KEY_BROWSER_THEME)) ed.putInt(KEY_BROWSER_THEME, root.optInt(KEY_BROWSER_THEME, 0));
        if (root.has(KEY_BROWSER_DESKTOP_MODE)) ed.putBoolean(KEY_BROWSER_DESKTOP_MODE, root.optBoolean(KEY_BROWSER_DESKTOP_MODE, false));
        if (root.has(KEY_BROWSER_SAVE_HISTORY)) ed.putBoolean(KEY_BROWSER_SAVE_HISTORY, root.optBoolean(KEY_BROWSER_SAVE_HISTORY, true));
        if (root.has(KEY_BROWSER_THIRD_PARTY_COOKIES)) ed.putBoolean(KEY_BROWSER_THIRD_PARTY_COOKIES, root.optBoolean(KEY_BROWSER_THIRD_PARTY_COOKIES, true));
        if (root.has(KEY_BROWSER_JS_ENABLED)) ed.putBoolean(KEY_BROWSER_JS_ENABLED, root.optBoolean(KEY_BROWSER_JS_ENABLED, true));
        if (root.has(KEY_BROWSER_ALLOW_POPUPS)) ed.putBoolean(KEY_BROWSER_ALLOW_POPUPS, root.optBoolean(KEY_BROWSER_ALLOW_POPUPS, false));

        if (root.has(KEY_FM_DEFAULT_FOLDER)) ed.putString(KEY_FM_DEFAULT_FOLDER, root.optString(KEY_FM_DEFAULT_FOLDER, "root"));
        if (root.has(KEY_FM_GRID_VIEW)) ed.putBoolean(KEY_FM_GRID_VIEW, root.optBoolean(KEY_FM_GRID_VIEW, false));
        if (root.has(KEY_FM_SHOW_HIDDEN)) ed.putBoolean(KEY_FM_SHOW_HIDDEN, root.optBoolean(KEY_FM_SHOW_HIDDEN, false));
        if (root.has(KEY_FM_SORT_MODE)) ed.putInt(KEY_FM_SORT_MODE, root.optInt(KEY_FM_SORT_MODE, 0));
        if (root.has(KEY_FM_FILE_PREVIEW)) ed.putBoolean(KEY_FM_FILE_PREVIEW, root.optBoolean(KEY_FM_FILE_PREVIEW, true));

        if (root.has(KEY_NOTIF_CENTER_ENABLED)) ed.putBoolean(KEY_NOTIF_CENTER_ENABLED, root.optBoolean(KEY_NOTIF_CENTER_ENABLED, true));
        if (root.has(KEY_NOTIF_POPUP_ENABLED)) ed.putBoolean(KEY_NOTIF_POPUP_ENABLED, root.optBoolean(KEY_NOTIF_POPUP_ENABLED, true));
        if (root.has(KEY_NOTIF_APP_BRIDGE)) ed.putBoolean(KEY_NOTIF_APP_BRIDGE, root.optBoolean(KEY_NOTIF_APP_BRIDGE, true));
        if (root.has(KEY_NOTIF_BADGE_ENABLED)) ed.putBoolean(KEY_NOTIF_BADGE_ENABLED, root.optBoolean(KEY_NOTIF_BADGE_ENABLED, true));
        if (root.has(KEY_NOTIF_SOUND_ENABLED)) ed.putBoolean(KEY_NOTIF_SOUND_ENABLED, root.optBoolean(KEY_NOTIF_SOUND_ENABLED, true));
        if (root.has(KEY_BACKGROUND_LOADING)) ed.putBoolean(KEY_BACKGROUND_LOADING, root.optBoolean(KEY_BACKGROUND_LOADING, true));
        if (root.has(KEY_AI_NAME)) ed.putString(KEY_AI_NAME, root.optString(KEY_AI_NAME, "HyperDesk AI"));
        if (root.has(KEY_AI_LANGUAGE)) ed.putString(KEY_AI_LANGUAGE, root.optString(KEY_AI_LANGUAGE, "id"));
        if (root.has(KEY_AI_THEME_MODE)) ed.putInt(KEY_AI_THEME_MODE, root.optInt(KEY_AI_THEME_MODE, 0));
        if (root.has(KEY_AI_PROVIDER)) ed.putString(KEY_AI_PROVIDER, root.optString(KEY_AI_PROVIDER, AiApiClient.PROVIDER_OPENAI));
        if (root.has(KEY_AI_ENDPOINT)) ed.putString(KEY_AI_ENDPOINT, root.optString(KEY_AI_ENDPOINT, AiApiClient.ENDPOINT_OPENAI));
        if (root.has(KEY_AI_MODEL)) ed.putString(KEY_AI_MODEL, root.optString(KEY_AI_MODEL, "gpt-4o-mini"));
        if (root.has(KEY_AI_VOICE_ENABLED)) ed.putBoolean(KEY_AI_VOICE_ENABLED, root.optBoolean(KEY_AI_VOICE_ENABLED, true));
        if (root.has(KEY_AI_AUTO_SPEAK)) ed.putBoolean(KEY_AI_AUTO_SPEAK, root.optBoolean(KEY_AI_AUTO_SPEAK, false));
        if (root.has(KEY_AI_VOICE_PROFILE)) ed.putString(KEY_AI_VOICE_PROFILE, root.optString(KEY_AI_VOICE_PROFILE, AiVoiceController.VOICE_BALANCED));

        ed.apply();
        return true;
    }
}
