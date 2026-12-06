package com.aazid.hyperdesk;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.aazid.hyperdesk.apps.BuiltInAppFactory;
import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.service.HyperDeskNotificationListenerService;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.IconCache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppManager {
    public interface AppsLoadedCallback {
        void onAppsLoaded(List<AppEntry> apps);
    }

    public interface ReconcileCallback {
        void onReconciled(List<AppEntry> addedApps, boolean changed);
    }

    private static final String[] CHROME_PACKAGES = {
            "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary"
    };
    private static final String[] GOOGLE_SEARCH_PACKAGES = {
            "com.google.android.googlequicksearchbox"
    };
    private static final String[] CAMERA_PACKAGES = {
            "com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera",
            "com.sec.android.app.camera", "com.oplus.camera", "com.oneplus.camera",
            "com.miui.camera", "com.huawei.camera", "com.sonyericsson.android.camera",
            "com.motorola.camera3", "com.asus.camera"
    };
    private static final String[] GALLERY_PACKAGES = {
            "com.google.android.apps.photos", "com.miui.gallery", "com.sec.android.gallery3d",
            "com.android.gallery3d", "com.coloros.gallery3d", "com.oplus.gallery",
            "com.vivo.gallery", "com.simplemobiletools.gallery.pro", "org.fossify.gallery"
    };

    private final Context context;
    private final ConfigManager config;
    private final IconCache iconCache;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<AppEntry> cachedApps = new ArrayList<>();
    private final Map<String, String> apkLabelCache = new ConcurrentHashMap<>();
    private LauncherApps.Callback launcherCallback;

    public AppManager(Context context) {
        this.context = context.getApplicationContext();
        this.config = new ConfigManager(this.context);
        this.iconCache = IconCache.getInstance(this.context);
    }

    /**
     * Builds the pure 22-app HyperDroid-style default catalog without needing Context,
     * replacing the old HyperDesk default apps list completely.
     */
    public static List<AppEntry> buildHyperDroidDefaultCatalog() {
        List<AppEntry> list = new ArrayList<>();
        // System Apps
        list.add(AppEntry.builtin("This PC", "this_pc"));
        list.add(AppEntry.builtin("File Explorer", "file_explorer"));
        list.add(AppEntry.builtin("Settings", "settings"));
        list.add(AppEntry.builtin("Control Panel", "control_panel"));
        list.add(AppEntry.builtin("Recycle Bin", "recycle_bin"));
        list.add(AppEntry.builtin("App Installer", "app_installer"));
        // Internet Apps
        list.add(AppEntry.externalPreset("Google Chrome", "chrome"));
        list.add(AppEntry.builtin("Browser", "browser"));
        list.add(AppEntry.externalPreset("Google Search", "google_search"));
        // Multimedia Apps
        list.add(AppEntry.builtin("Photos", "photos"));
        list.add(AppEntry.builtin("Music", "music"));
        list.add(AppEntry.builtin("Video Player", "video"));
        list.add(AppEntry.externalPreset("Camera", "camera"));
        // Productivity Apps
        list.add(AppEntry.builtin("Calculator", "calculator"));
        list.add(AppEntry.builtin("Calendar", "calendar"));
        list.add(AppEntry.builtin("Clock", "clock"));
        list.add(AppEntry.builtin("Notes", "notes"));
        list.add(AppEntry.builtin("File Manager", "file_manager"));
        // System Utilities
        list.add(AppEntry.builtin("Task Manager", "task_manager"));
        list.add(AppEntry.builtin("System Information", "system_info"));
        list.add(AppEntry.builtin("Downloads", "downloads"));
        list.add(AppEntry.externalPreset("Gallery", "gallery"));
        return list;
    }

    public List<AppEntry> getBuiltinApps() {
        List<AppEntry> list = buildHyperDroidDefaultCatalog();
        list.add(AppEntry.builtin("HyperDesk AI", "hyperdesk_ai"));
        PackageManager pm = context.getPackageManager();
        for (AppEntry e : list) {
            e.originalLabel = e.label;
            if (e.isExternalPreset) {
                resolveExternalPreset(e, pm);
            }
            String custom = config.getCustomAppLabel(e.getUniqueKey());
            if (!custom.isEmpty()) e.label = custom;
            e.launchCount = config.getLaunchCount(e.getUniqueKey());
            if (e.isExternalPreset && e.packageName != null && !e.packageName.isEmpty()) {
                e.notificationCount = HyperDeskNotificationListenerService.getBadgeCount(e.packageName);
            }
        }
        return list;
    }

    public void ensurePresetResolved(AppEntry entry) {
        if (entry != null && entry.isExternalPreset && (entry.packageName == null || entry.packageName.isEmpty())) {
            resolveExternalPreset(entry, context.getPackageManager());
        }
    }

    private void resolveExternalPreset(AppEntry preset, PackageManager pm) {
        if (preset == null || !preset.isExternalPreset || pm == null) return;
        String key = preset.presetKey;
        if ("chrome".equals(key)) {
            resolveFromCandidatePackages(preset, pm, CHROME_PACKAGES);
        } else if ("google_search".equals(key)) {
            resolveFromCandidatePackages(preset, pm, GOOGLE_SEARCH_PACKAGES);
            if (preset.packageName.isEmpty()) {
                Intent webSearch = new Intent(Intent.ACTION_WEB_SEARCH);
                resolveFromIntent(preset, pm, webSearch);
            }
        } else if ("camera".equals(key)) {
            Intent camIntent = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
            resolveFromIntent(preset, pm, camIntent);
            if (preset.packageName.isEmpty()) {
                resolveFromIntent(preset, pm, new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
            }
            if (preset.packageName.isEmpty()) {
                resolveFromCandidatePackages(preset, pm, CAMERA_PACKAGES);
            }
        } else if ("gallery".equals(key)) {
            Intent galIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY);
            resolveFromIntent(preset, pm, galIntent);
            if (preset.packageName.isEmpty()) {
                resolveFromCandidatePackages(preset, pm, GALLERY_PACKAGES);
            }
        }
    }

    private void populateAppMetadata(AppEntry target, PackageManager pm, String pkg) {
        if (target == null || pm == null || pkg == null || pkg.isEmpty()) return;
        try {
            if (target.applicationInfo == null) {
                target.applicationInfo = pm.getApplicationInfo(pkg, 0);
            }
            if (target.applicationInfo != null) {
                CharSequence realLabel = pm.getApplicationLabel(target.applicationInfo);
                if (realLabel != null && !realLabel.toString().trim().isEmpty()) {
                    target.label = realLabel.toString().trim();
                    target.originalLabel = target.label;
                }
                target.isSystemApp = (target.applicationInfo.flags
                        & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
            }
            PackageInfo pi = pm.getPackageInfo(pkg, 0);
            if (pi != null) {
                target.firstInstallTime = pi.firstInstallTime;
            }
        } catch (Exception ignored) {
        }
    }

    private void resolveFromCandidatePackages(AppEntry target, PackageManager pm, String[] packages) {
        for (String pkg : packages) {
            try {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null && launch.getComponent() != null) {
                    target.packageName = launch.getComponent().getPackageName();
                    target.activityName = launch.getComponent().getClassName();
                    target.applicationInfo = pm.getApplicationInfo(target.packageName, 0);
                    populateAppMetadata(target, pm, target.packageName);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void resolveFromIntent(AppEntry target, PackageManager pm, Intent intent) {
        try {
            ResolveInfo preferred = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY);
            if (preferred != null && preferred.activityInfo != null
                    && !context.getPackageName().equals(preferred.activityInfo.packageName)
                    && !"android".equals(preferred.activityInfo.packageName)) {
                String pkg = preferred.activityInfo.packageName;
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null && launch.getComponent() != null) {
                    target.packageName = launch.getComponent().getPackageName();
                    target.activityName = launch.getComponent().getClassName();
                    target.applicationInfo = preferred.activityInfo.applicationInfo;
                    populateAppMetadata(target, pm, target.packageName);
                    return;
                }
            }
            List<ResolveInfo> matches = pm.queryIntentActivities(intent, 0);
            if (matches != null) {
                for (ResolveInfo ri : matches) {
                    if (ri == null || ri.activityInfo == null) continue;
                    String pkg = ri.activityInfo.packageName;
                    if (context.getPackageName().equals(pkg) || "android".equals(pkg)) continue;
                    Intent launch = pm.getLaunchIntentForPackage(pkg);
                    if (launch != null && launch.getComponent() != null) {
                        target.packageName = launch.getComponent().getPackageName();
                        target.activityName = launch.getComponent().getClassName();
                        target.applicationInfo = ri.activityInfo.applicationInfo;
                        populateAppMetadata(target, pm, target.packageName);
                        return;
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public List<AppEntry> scanInstalledAppsSync() {
        List<AppEntry> defaults = getBuiltinApps();
        List<AppEntry> result = new ArrayList<>(defaults);
        Set<String> seenKeys = new HashSet<>();
        Set<String> seenPackages = new HashSet<>();
        for (AppEntry def : defaults) {
            if (def.isExternalPreset && def.packageName != null && !def.packageName.isEmpty()) {
                seenKeys.add(def.packageName + "/" + def.activityName);
                seenPackages.add(def.packageName);
            }
        }

        PackageManager pm = context.getPackageManager();
        Map<String, PackageInfo> packageInfoCache = new HashMap<>();
        try {
            List<PackageInfo> installed = pm.getInstalledPackages(0);
            if (installed != null) {
                for (PackageInfo pi : installed) {
                    if (pi != null && pi.packageName != null) {
                        packageInfoCache.put(pi.packageName, pi);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                LauncherApps launcherApps = (LauncherApps) context.getSystemService(Context.LAUNCHER_APPS_SERVICE);
                if (launcherApps != null) {
                    List<LauncherActivityInfo> activities = launcherApps.getActivityList(null, Process.myUserHandle());
                    if (activities != null) {
                        for (LauncherActivityInfo lai : activities) {
                            if (lai == null || lai.getComponentName() == null) continue;
                            String pkg = lai.getComponentName().getPackageName();
                            String act = lai.getComponentName().getClassName();
                            if (context.getPackageName().equals(pkg)) continue;
                            String compKey = pkg + "/" + act;
                            if (seenKeys.contains(compKey) || seenPackages.contains(pkg)) continue;
                            if (pm.getLaunchIntentForPackage(pkg) == null) continue;

                            ApplicationInfo appInfo = lai.getApplicationInfo();
                            String appName = null;
                            if (appInfo != null) {
                                CharSequence cs = pm.getApplicationLabel(appInfo);
                                if (cs != null) appName = cs.toString().trim();
                            }
                            if (appName == null || appName.isEmpty()) {
                                CharSequence lcs = lai.getLabel();
                                appName = lcs != null ? lcs.toString().trim() : pkg;
                            }

                            AppEntry entry = new AppEntry(appName, pkg, act);
                            entry.applicationInfo = appInfo;
                            entry.originalLabel = appName;
                            if (appInfo != null) {
                                entry.isSystemApp = (appInfo.flags
                                        & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
                            }
                            PackageInfo pi = packageInfoCache.get(pkg);
                            if (pi != null) {
                                entry.firstInstallTime = pi.firstInstallTime;
                            }
                            String custom = config.getCustomAppLabel(entry.getUniqueKey());
                            if (!custom.isEmpty()) entry.label = custom;
                            entry.launchCount = config.getLaunchCount(entry.getUniqueKey());
                            entry.notificationCount = HyperDeskNotificationListenerService.getBadgeCount(pkg);
                            if (seenKeys.add(entry.getUniqueKey())) {
                                seenPackages.add(pkg);
                                result.add(entry);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> infos = pm.queryIntentActivities(mainIntent, 0);
        if (infos != null) {
            for (ResolveInfo ri : infos) {
                if (ri == null || ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                String act = ri.activityInfo.name;
                if (context.getPackageName().equals(pkg)) continue;
                String uniqueKey = pkg + "/" + act;
                if (seenKeys.contains(uniqueKey) || seenPackages.contains(pkg)) continue;
                if (pm.getLaunchIntentForPackage(pkg) == null) continue;

                ApplicationInfo appInfo = ri.activityInfo.applicationInfo;
                String appName = null;
                if (appInfo != null) {
                    CharSequence cs = pm.getApplicationLabel(appInfo);
                    if (cs != null) appName = cs.toString().trim();
                }
                if (appName == null || appName.isEmpty()) {
                    CharSequence rcs = ri.loadLabel(pm);
                    appName = rcs != null ? rcs.toString().trim() : pkg;
                }

                AppEntry entry = new AppEntry(appName, pkg, act);
                entry.applicationInfo = appInfo;
                entry.originalLabel = appName;
                if (appInfo != null) {
                    entry.isSystemApp = (appInfo.flags
                            & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
                }
                PackageInfo pi = packageInfoCache.get(pkg);
                if (pi != null) {
                    entry.firstInstallTime = pi.firstInstallTime;
                }
                String custom = config.getCustomAppLabel(uniqueKey);
                if (!custom.isEmpty()) entry.label = custom;
                entry.launchCount = config.getLaunchCount(uniqueKey);
                entry.notificationCount = HyperDeskNotificationListenerService.getBadgeCount(pkg);
                if (seenKeys.add(uniqueKey)) {
                    seenPackages.add(pkg);
                    result.add(entry);
                }
            }
        }

        Collections.sort(result, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });

        synchronized (cachedApps) {
            cachedApps.clear();
            cachedApps.addAll(result);
        }
        return result;
    }

    public void loadInstalledAppsAsync(AppsLoadedCallback callback) {
        executor.execute(() -> {
            List<AppEntry> result = scanInstalledAppsSync();
            mainHandler.post(() -> {
                if (callback != null) callback.onAppsLoaded(new ArrayList<>(result));
            });
        });
    }

    public List<AppEntry> getCachedApps() {
        synchronized (cachedApps) {
            if (cachedApps.isEmpty()) {
                return getBuiltinApps();
            }
            return new ArrayList<>(cachedApps);
        }
    }

    public boolean isAppAvailable(String uniqueKey) {
        if (uniqueKey == null || uniqueKey.trim().isEmpty()) return false;
        if (uniqueKey.startsWith("builtin:")) {
            return BuiltInAppFactory.isSupportedBuiltin(uniqueKey.substring("builtin:".length()));
        }
        if (uniqueKey.startsWith("webapp:")) {
            return true;
        }
        PackageManager pm = context.getPackageManager();
        if (uniqueKey.startsWith("preset:")) {
            AppEntry entry = findByKey(uniqueKey);
            if (entry == null) {
                String pk = uniqueKey.substring("preset:".length());
                entry = AppEntry.externalPreset(pk, pk);
            }
            ensurePresetResolved(entry);
            return entry.isResolvedExternal() && pm.getLaunchIntentForPackage(entry.packageName) != null;
        }
        int slash = uniqueKey.indexOf('/');
        String pkg = slash >= 0 ? uniqueKey.substring(0, slash) : uniqueKey;
        if (pkg.isEmpty() || context.getPackageName().equals(pkg)) return false;
        try {
            return pm.getLaunchIntentForPackage(pkg) != null;
        } catch (Exception e) {
            return false;
        }
    }

    public String resolveCanonicalPackageKey(String uniqueKey) {
        if (uniqueKey == null || uniqueKey.isEmpty()) return "";
        if (uniqueKey.startsWith("builtin:") || uniqueKey.startsWith("webapp:")) {
            return uniqueKey;
        }
        if (uniqueKey.startsWith("preset:")) {
            AppEntry entry = findByKey(uniqueKey);
            if (entry == null) {
                String pk = uniqueKey.substring("preset:".length());
                entry = AppEntry.externalPreset(pk, pk);
            }
            ensurePresetResolved(entry);
            if (entry.isResolvedExternal()) {
                return "pkg:" + entry.packageName;
            }
            return uniqueKey;
        }
        int slash = uniqueKey.indexOf('/');
        String pkg = slash >= 0 ? uniqueKey.substring(0, slash) : uniqueKey;
        return !pkg.isEmpty() ? ("pkg:" + pkg) : uniqueKey;
    }

    public List<String> buildVerifiedDefaultTaskbarPins() {
        List<String> defaults = ConfigManager.getDefaultPinnedAppKeys();
        List<String> verified = new ArrayList<>();
        Set<String> seenCanonical = new LinkedHashSet<>();
        for (String key : defaults) {
            if (!isAppAvailable(key)) continue;
            String canonical = resolveCanonicalPackageKey(key);
            if (seenCanonical.add(canonical)) {
                verified.add(key);
            }
        }
        return verified;
    }

    public void initializeTaskbarOnFirstLaunch() {
        scanInstalledAppsSync();
        Set<String> currentPkgs = collectLaunchableExternalPackages();

        if (!config.isTaskbarInitialized()) {
            List<String> verified = buildVerifiedDefaultTaskbarPins();
            if (config.hasSavedPinnedApps()) {
                Set<String> seenCanonical = new LinkedHashSet<>();
                List<String> merged = new ArrayList<>();
                for (String key : verified) {
                    String canon = resolveCanonicalPackageKey(key);
                    if (seenCanonical.add(canon)) {
                        merged.add(key);
                    }
                }
                for (String existing : config.getPinnedApps()) {
                    if (!isAppAvailable(existing)) continue;
                    String canon = resolveCanonicalPackageKey(existing);
                    if (seenCanonical.add(canon)) {
                        merged.add(existing);
                    }
                }
                config.savePinnedApps(merged);
            } else {
                config.savePinnedApps(verified);
            }
            config.saveKnownPackages(currentPkgs);
            config.setTaskbarInitialized(true);
        } else if (!config.hasKnownPackages()) {
            config.saveKnownPackages(currentPkgs);
        }

        if (config.isBackgroundIconPreload()) {
            preloadPinnedIconsAsync();
        }
    }

    public List<AppEntry> reconcileInstalledApps(boolean autoAddNew) {
        List<AppEntry> scanned = scanInstalledAppsSync();
        Set<String> currentPkgs = new HashSet<>();
        Map<String, AppEntry> pkgToEntry = new HashMap<>();
        for (AppEntry e : scanned) {
            if (e.isResolvedExternal() && !context.getPackageName().equals(e.packageName)) {
                currentPkgs.add(e.packageName);
                if (!pkgToEntry.containsKey(e.packageName)) {
                    pkgToEntry.put(e.packageName, e);
                }
            }
        }

        if (!config.hasKnownPackages()) {
            config.saveKnownPackages(currentPkgs);
            return Collections.emptyList();
        }

        Set<String> prevKnown = config.getKnownPackages();
        Set<String> removedPkgs = new HashSet<>(prevKnown);
        removedPkgs.removeAll(currentPkgs);

        if (!removedPkgs.isEmpty()) {
            List<String> pinned = config.getPinnedApps();
            boolean pinnedChanged = false;
            List<String> nextPinned = new ArrayList<>();
            for (String k : pinned) {
                int slash = k.indexOf('/');
                String kPkg = slash >= 0 ? k.substring(0, slash) : "";
                if (!kPkg.isEmpty() && removedPkgs.contains(kPkg)) {
                    pinnedChanged = true;
                } else {
                    nextPinned.add(k);
                }
            }
            if (pinnedChanged) {
                config.savePinnedApps(nextPinned);
            }

            List<String> recents = config.getRecentApps();
            boolean recentsChanged = false;
            List<String> nextRecents = new ArrayList<>();
            for (String k : recents) {
                int slash = k.indexOf('/');
                String kPkg = slash >= 0 ? k.substring(0, slash) : "";
                if (!kPkg.isEmpty() && removedPkgs.contains(kPkg)) {
                    recentsChanged = true;
                } else {
                    nextRecents.add(k);
                }
            }
            if (recentsChanged) {
                config.saveRecentApps(nextRecents);
            }

            for (String pkg : removedPkgs) {
                invalidatePackage(pkg);
            }
        }

        Set<String> addedPkgs = new HashSet<>(currentPkgs);
        addedPkgs.removeAll(prevKnown);

        List<AppEntry> addedEntries = new ArrayList<>();
        if (!addedPkgs.isEmpty()) {
            PackageManager pm = context.getPackageManager();
            List<String> pinned = config.getPinnedApps();
            Set<String> existingCanonical = new LinkedHashSet<>();
            for (String pk : pinned) {
                existingCanonical.add(resolveCanonicalPackageKey(pk));
            }
            boolean pinnedChanged = false;

            for (String pkg : addedPkgs) {
                if (pm.getLaunchIntentForPackage(pkg) == null) continue;
                AppEntry entry = pkgToEntry.get(pkg);
                if (entry == null) continue;
                addedEntries.add(entry);
                if (autoAddNew && config.isTaskbarAutoAddNewApps()) {
                    String canon = resolveCanonicalPackageKey(entry.getUniqueKey());
                    if (existingCanonical.add(canon)) {
                        pinned.add(entry.getUniqueKey());
                        pinnedChanged = true;
                    }
                }
            }
            if (pinnedChanged) {
                config.savePinnedApps(pinned);
            }
        }

        config.saveKnownPackages(currentPkgs);
        return addedEntries;
    }

    public void reconcileInstalledAppsAsync(boolean autoAddNew, ReconcileCallback callback) {
        executor.execute(() -> {
            Set<String> prevKnown = config.getKnownPackages();
            List<AppEntry> added = reconcileInstalledApps(autoAddNew);
            Set<String> nowKnown = config.getKnownPackages();
            boolean changed = !prevKnown.equals(nowKnown) || !added.isEmpty();
            mainHandler.post(() -> {
                if (callback != null) callback.onReconciled(added, changed);
            });
        });
    }

    private Set<String> collectLaunchableExternalPackages() {
        Set<String> pkgs = new HashSet<>();
        for (AppEntry e : getCachedApps()) {
            if (e.isResolvedExternal() && !context.getPackageName().equals(e.packageName)) {
                pkgs.add(e.packageName);
            }
        }
        return pkgs;
    }

    public void preloadPinnedIconsAsync() {
        executor.execute(() -> {
            for (String key : config.getPinnedApps()) {
                if (key == null || key.startsWith("builtin:") || key.startsWith("webapp:")) continue;
                AppEntry app = findByKey(key);
                if (app != null && iconCache.getDrawable(context, key) == null) {
                    Drawable d = resolveOriginalDrawable(app);
                    if (d != null) {
                        iconCache.putDrawable(key, d);
                    }
                }
            }
        });
    }

    public void registerPackageMonitor(Runnable onChanged) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return;
        unregisterPackageMonitor();
        try {
            LauncherApps launcherApps = (LauncherApps) context.getSystemService(Context.LAUNCHER_APPS_SERVICE);
            if (launcherApps == null) return;
            launcherCallback = new LauncherApps.Callback() {
                @Override
                public void onPackageRemoved(String packageName, android.os.UserHandle user) {
                    invalidatePackage(packageName);
                    if (onChanged != null) mainHandler.post(onChanged);
                }

                @Override
                public void onPackageAdded(String packageName, android.os.UserHandle user) {
                    invalidatePackage(packageName);
                    if (onChanged != null) mainHandler.post(onChanged);
                }

                @Override
                public void onPackageChanged(String packageName, android.os.UserHandle user) {
                    invalidatePackage(packageName);
                    if (onChanged != null) mainHandler.post(onChanged);
                }

                @Override
                public void onPackagesAvailable(String[] packageNames, android.os.UserHandle user, boolean replacing) {
                    if (packageNames != null) {
                        for (String p : packageNames) invalidatePackage(p);
                    }
                    if (onChanged != null) mainHandler.post(onChanged);
                }

                @Override
                public void onPackagesUnavailable(String[] packageNames, android.os.UserHandle user, boolean replacing) {
                    if (packageNames != null) {
                        for (String p : packageNames) invalidatePackage(p);
                    }
                    if (onChanged != null) mainHandler.post(onChanged);
                }
            };
            launcherApps.registerCallback(launcherCallback, mainHandler);
        } catch (Exception ignored) {
        }
    }

    public void unregisterPackageMonitor() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP || launcherCallback == null) return;
        try {
            LauncherApps launcherApps = (LauncherApps) context.getSystemService(Context.LAUNCHER_APPS_SERVICE);
            if (launcherApps != null) {
                launcherApps.unregisterCallback(launcherCallback);
            }
        } catch (Exception ignored) {
        }
        launcherCallback = null;
    }

    public List<AppEntry> searchApps(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        List<AppEntry> all = getCachedApps();
        if (q.isEmpty()) return all;
        List<AppEntry> filtered = new ArrayList<>();
        for (AppEntry app : all) {
            if (app.label.toLowerCase(Locale.US).contains(q)
                    || (app.packageName != null && app.packageName.toLowerCase(Locale.US).contains(q))
                    || (app.presetKey != null && app.presetKey.toLowerCase(Locale.US).contains(q))) {
                filtered.add(app);
            }
        }
        return filtered;
    }

    public List<AppEntry> getRecommendedApps() {
        List<AppEntry> all = getCachedApps();
        for (AppEntry app : all) {
            app.launchCount = config.getLaunchCount(app.getUniqueKey());
        }
        Collections.sort(all, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return Integer.compare(b.launchCount, a.launchCount);
            }
        });
        return all.subList(0, Math.min(6, all.size()));
    }

    public AppEntry findByKey(String uniqueKey) {
        if (uniqueKey == null) return null;
        for (AppEntry app : getCachedApps()) {
            if (uniqueKey.equals(app.getUniqueKey())) {
                return app;
            }
        }
        if (uniqueKey.startsWith("preset:")) {
            String pk = uniqueKey.substring("preset:".length());
            for (AppEntry app : getBuiltinApps()) {
                if (pk.equals(app.presetKey)) return app;
            }
        }
        return null;
    }

    public int getBuiltinIconRes(String builtinKey) {
        if ("this_pc".equals(builtinKey)) return R.drawable.ic_this_pc;
        if ("file_explorer".equals(builtinKey)) return R.drawable.ic_file_explorer;
        if ("settings".equals(builtinKey)) return R.drawable.ic_app_settings;
        if ("control_panel".equals(builtinKey)) return R.drawable.ic_control_panel;
        if ("recycle_bin".equals(builtinKey)) return R.drawable.ic_recycle_bin;
        if ("app_installer".equals(builtinKey)) return R.drawable.ic_app_installer;
        if ("browser".equals(builtinKey)) return R.drawable.ic_browser;
        if ("photos".equals(builtinKey)) return R.drawable.ic_photos;
        if ("music".equals(builtinKey)) return R.drawable.ic_music;
        if ("video".equals(builtinKey)) return R.drawable.ic_video;
        if ("calculator".equals(builtinKey)) return R.drawable.ic_calculator;
        if ("calendar".equals(builtinKey)) return R.drawable.ic_calendar;
        if ("clock".equals(builtinKey)) return R.drawable.ic_clock;
        if ("notes".equals(builtinKey)) return R.drawable.ic_notes;
        if ("file_manager".equals(builtinKey)) return R.drawable.ic_file_manager;
        if ("task_manager".equals(builtinKey)) return R.drawable.ic_task_manager;
        if ("system_info".equals(builtinKey)) return R.drawable.ic_system_info;
        if ("downloads".equals(builtinKey)) return R.drawable.ic_downloads_app;
        if ("hyperdesk_ai".equals(builtinKey)) return R.drawable.ic_hyperdesk_ai;
        if ("pdf".equals(builtinKey)) return R.drawable.ic_pdf;
        if ("text_editor".equals(builtinKey)) return R.drawable.ic_text_editor;
        return R.drawable.ic_folder;
    }

    public int getPresetFallbackIconRes(String presetKey) {
        if ("chrome".equals(presetKey)) return R.drawable.ic_chrome_fallback;
        if ("google_search".equals(presetKey)) return R.drawable.ic_google_search_fallback;
        if ("camera".equals(presetKey)) return R.drawable.ic_camera_fallback;
        if ("gallery".equals(presetKey)) return R.drawable.ic_gallery_fallback;
        return R.drawable.ic_folder;
    }

    public Drawable resolveOriginalDrawable(AppEntry app) {
        if (app == null) return null;
        PackageManager pm = context.getPackageManager();

        if (app.isBuiltin) {
            return ContextCompat.getDrawable(context, getBuiltinIconRes(app.builtinKey));
        }

        if (app.isExternalPreset) {
            ensurePresetResolved(app);
            if (app.packageName == null || app.packageName.isEmpty()) {
                return ContextCompat.getDrawable(context, getPresetFallbackIconRes(app.presetKey));
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && app.packageName != null && !app.packageName.isEmpty()) {
            try {
                LauncherApps launcherApps = (LauncherApps) context.getSystemService(Context.LAUNCHER_APPS_SERVICE);
                if (launcherApps != null) {
                    List<LauncherActivityInfo> list = launcherApps.getActivityList(app.packageName, Process.myUserHandle());
                    if (list != null) {
                        for (LauncherActivityInfo lai : list) {
                            if (lai == null || lai.getComponentName() == null) continue;
                            if (app.activityName == null || app.activityName.isEmpty()
                                    || app.activityName.equals(lai.getComponentName().getClassName())) {
                                ApplicationInfo laiInfo = lai.getApplicationInfo();
                                if (app.applicationInfo == null && laiInfo != null) {
                                    app.applicationInfo = laiInfo;
                                }
                                Drawable appIcon = (laiInfo != null) ? pm.getApplicationIcon(laiInfo) : null;
                                if (appIcon != null) return appIcon;
                                Drawable badged = lai.getBadgedIcon(0);
                                if (badged != null) return badged;
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        try {
            ApplicationInfo appInfo = app.applicationInfo;
            if (appInfo == null && app.packageName != null && !app.packageName.isEmpty()) {
                appInfo = pm.getApplicationInfo(app.packageName, 0);
                app.applicationInfo = appInfo;
            }
            if (appInfo != null) {
                Drawable appIcon = pm.getApplicationIcon(appInfo);
                if (appIcon != null) return appIcon;
            }
        } catch (Exception ignored) {
        }

        if (app.packageName != null && !app.packageName.isEmpty()) {
            try {
                if (app.activityName != null && !app.activityName.isEmpty()) {
                    Intent intent = new Intent(Intent.ACTION_MAIN);
                    intent.addCategory(Intent.CATEGORY_LAUNCHER);
                    intent.setComponent(new ComponentName(app.packageName, app.activityName));
                    ResolveInfo ri = pm.resolveActivity(intent, 0);
                    if (ri != null) {
                        Drawable d = ri.loadIcon(pm);
                        if (d != null) return d;
                    }
                }
                Drawable d = pm.getApplicationIcon(app.packageName);
                if (d != null) return d;
            } catch (Exception ignored) {
            }
        }

        if (app.isExternalPreset) {
            return ContextCompat.getDrawable(context, getPresetFallbackIconRes(app.presetKey));
        }
        return pm.getDefaultActivityIcon();
    }

    public void bindAppIcon(ImageView target, AppEntry app) {
        if (target == null || app == null) return;
        target.setScaleType(ImageView.ScaleType.FIT_CENTER);
        target.setAdjustViewBounds(true);

        String requestKey = app.getUniqueKey();
        target.setTag(R.id.art_icon_tag, requestKey);

        String customUri = config.getCustomIconUri(requestKey);
        if (!customUri.isEmpty()) {
            Bitmap cachedCustom = iconCache.get("custom:" + customUri);
            if (cachedCustom != null) {
                target.setImageBitmap(cachedCustom);
                return;
            }
            target.setImageDrawable(null);
            executor.execute(() -> {
                Bitmap bmp = IconCache.loadBitmapFromUri(context, customUri, 256);
                if (bmp != null) {
                    iconCache.put("custom:" + customUri, bmp);
                    mainHandler.post(() -> {
                        if (requestKey.equals(target.getTag(R.id.art_icon_tag))) {
                            target.setImageBitmap(bmp);
                        }
                    });
                }
            });
            return;
        }

        if (app.isBuiltin) {
            target.setImageResource(getBuiltinIconRes(app.builtinKey));
            return;
        }

        Drawable cached = iconCache.getDrawable(context, requestKey);
        if (cached != null) {
            target.setImageDrawable(cached);
            return;
        }

        if (app.isExternalPreset) {
            target.setImageResource(getPresetFallbackIconRes(app.presetKey));
        } else {
            target.setImageDrawable(null);
        }

        executor.execute(() -> {
            Drawable d = resolveOriginalDrawable(app);
            if (d != null) {
                iconCache.putDrawable(requestKey, d);
                mainHandler.post(() -> {
                    if (requestKey.equals(target.getTag(R.id.art_icon_tag))) {
                        Drawable fresh = iconCache.getDrawable(context, requestKey);
                        target.setImageDrawable(fresh != null ? fresh : d);
                    }
                });
            }
        });
    }

    public void bindIconByKey(ImageView target, String uniqueKey) {
        if (target == null || uniqueKey == null) return;
        target.setScaleType(ImageView.ScaleType.FIT_CENTER);
        target.setAdjustViewBounds(true);

        if (uniqueKey.startsWith("builtin:")) {
            String builtinKey = uniqueKey.substring("builtin:".length());
            target.setTag(R.id.art_icon_tag, uniqueKey);
            target.setImageResource(getBuiltinIconRes(builtinKey));
            return;
        }
        if (uniqueKey.startsWith("webapp:")) {
            target.setTag(R.id.art_icon_tag, uniqueKey);
            target.setImageResource(R.drawable.ic_webapp);
            return;
        }

        AppEntry found = findByKey(uniqueKey);
        if (found != null) {
            bindAppIcon(target, found);
            return;
        }

        if (uniqueKey.startsWith("preset:")) {
            String presetKey = uniqueKey.substring("preset:".length());
            AppEntry preset = AppEntry.externalPreset(presetKey, presetKey);
            bindAppIcon(target, preset);
            return;
        }

        int slash = uniqueKey.indexOf('/');
        String pkg = slash >= 0 ? uniqueKey.substring(0, slash) : uniqueKey;
        String act = slash >= 0 ? uniqueKey.substring(slash + 1) : "";
        AppEntry fallback = new AppEntry(pkg, pkg, act);
        bindAppIcon(target, fallback);
    }

    public void bindApkFileIcon(ImageView target, TextView metaTarget, String apkPath, String fallbackMeta) {
        if (target == null) return;
        target.setScaleType(ImageView.ScaleType.FIT_CENTER);
        target.setAdjustViewBounds(true);

        if (apkPath == null || apkPath.isEmpty()) {
            target.setTag(R.id.art_icon_tag, null);
            target.setImageResource(R.drawable.ic_apk);
            return;
        }

        String tagKey = "apk:" + apkPath;
        target.setTag(R.id.art_icon_tag, tagKey);
        if (metaTarget != null) {
            metaTarget.setTag(R.id.art_icon_tag, tagKey);
        }

        Drawable cached = iconCache.getDrawable(context, tagKey);
        if (cached != null) {
            target.setImageDrawable(cached);
            String cachedAppName = apkLabelCache.get(apkPath);
            if (metaTarget != null && cachedAppName != null && !cachedAppName.isEmpty()) {
                metaTarget.setText(fallbackMeta != null && !fallbackMeta.isEmpty()
                        ? (cachedAppName + " · " + fallbackMeta)
                        : cachedAppName);
            }
            return;
        }

        target.setImageResource(R.drawable.ic_apk);
        executor.execute(() -> {
            try {
                PackageManager pm = context.getPackageManager();
                PackageInfo pkgInfo = pm.getPackageArchiveInfo(apkPath, 0);
                if (pkgInfo != null && pkgInfo.applicationInfo != null) {
                    pkgInfo.applicationInfo.sourceDir = apkPath;
                    pkgInfo.applicationInfo.publicSourceDir = apkPath;
                    Drawable apkIcon = pm.getApplicationIcon(pkgInfo.applicationInfo);
                    CharSequence labelCs = pm.getApplicationLabel(pkgInfo.applicationInfo);
                    String appLabel = labelCs != null ? labelCs.toString().trim() : "";

                    if (apkIcon != null) {
                        iconCache.putDrawable(tagKey, apkIcon);
                    }
                    if (!appLabel.isEmpty()) {
                        apkLabelCache.put(apkPath, appLabel);
                    }

                    mainHandler.post(() -> {
                        if (tagKey.equals(target.getTag(R.id.art_icon_tag))) {
                            Drawable fresh = iconCache.getDrawable(context, tagKey);
                            if (fresh != null) {
                                target.setImageDrawable(fresh);
                            } else if (apkIcon != null) {
                                target.setImageDrawable(apkIcon);
                            }
                        }
                        if (metaTarget != null && !appLabel.isEmpty()
                                && tagKey.equals(metaTarget.getTag(R.id.art_icon_tag))) {
                            metaTarget.setText(fallbackMeta != null && !fallbackMeta.isEmpty()
                                    ? (appLabel + " · " + fallbackMeta)
                                    : appLabel);
                        }
                    });
                }
            } catch (Exception ignored) {
            }
        });
    }

    public void invalidatePackage(String packageName) {
        if (packageName == null || packageName.isEmpty()) return;
        iconCache.removeByPackage(packageName);
    }

    public boolean launchExternalApp(String packageName, String activityName) {
        return launchExternalApp(packageName, activityName, null);
    }

    public boolean launchExternalApp(String packageName, String activityName, String countKeyOverride) {
        if (packageName == null || packageName.isEmpty()) return false;
        try {
            Intent intent;
            if (activityName != null && !activityName.isEmpty()) {
                intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_LAUNCHER);
                intent.setComponent(new ComponentName(packageName, activityName));
            } else {
                intent = context.getPackageManager().getLaunchIntentForPackage(packageName);
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                String statKey = (countKeyOverride != null && !countKeyOverride.isEmpty())
                        ? countKeyOverride
                        : (packageName + "/" + (activityName != null ? activityName : ""));
                config.incrementLaunchCount(statKey);
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public void openAppInfo(String packageName) {
        if (packageName == null || packageName.isEmpty()) return;
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.parse("package:" + packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    public void uninstallApp(String packageName) {
        if (packageName == null || packageName.isEmpty()) return;
        try {
            Intent intent = new Intent(Intent.ACTION_DELETE);
            intent.setData(Uri.parse("package:" + packageName));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    public void trimMemory() {
        iconCache.clear();
        apkLabelCache.clear();
    }
}
