package com.aazid.hyperdesk.model;

import android.content.pm.ApplicationInfo;

public class AppEntry {
    public String label;
    public String originalLabel;
    public String packageName;
    public String activityName;
    public ApplicationInfo applicationInfo;
    public boolean isBuiltin;
    public String builtinKey;
    public boolean isExternalPreset;
    public String presetKey;
    public int launchCount;
    public int notificationCount;
    public boolean isSystemApp;
    public long firstInstallTime;

    public AppEntry(String label, String packageName, String activityName) {
        this.label = label;
        this.originalLabel = label;
        this.packageName = packageName != null ? packageName : "";
        this.activityName = activityName != null ? activityName : "";
        this.isBuiltin = false;
        this.isExternalPreset = false;
        this.isSystemApp = false;
        this.firstInstallTime = 0L;
    }

    public static AppEntry builtin(String label, String builtinKey) {
        AppEntry entry = new AppEntry(label, "com.aazid.hyperdesk", builtinKey);
        entry.isBuiltin = true;
        entry.builtinKey = builtinKey;
        return entry;
    }

    public static AppEntry externalPreset(String label, String presetKey) {
        AppEntry entry = new AppEntry(label, "", "");
        entry.isExternalPreset = true;
        entry.presetKey = presetKey;
        return entry;
    }

    public boolean isResolvedExternal() {
        return packageName != null && !packageName.isEmpty() && !isBuiltin;
    }

    public String getUniqueKey() {
        if (isBuiltin) return "builtin:" + builtinKey;
        if (isExternalPreset) return "preset:" + presetKey;
        return packageName + "/" + activityName;
    }
}
