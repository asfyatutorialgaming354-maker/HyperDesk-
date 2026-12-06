package com.aazid.hyperdesk.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class RecycleBinEntry {
    public static final String KIND_DESKTOP = "desktop";
    public static final String KIND_FILE = "file";

    public String id;
    public String kind;
    public String title;
    public String originalPath;
    public String trashedPath;
    public long sizeBytes;
    public long deletedAtMs;
    public String desktopItemJson;

    public RecycleBinEntry() {
        this.id = UUID.randomUUID().toString();
        this.deletedAtMs = System.currentTimeMillis();
    }

    public static RecycleBinEntry fromDesktopItem(DesktopItem item) throws JSONException {
        RecycleBinEntry entry = new RecycleBinEntry();
        entry.kind = KIND_DESKTOP;
        entry.title = item.title != null && !item.title.isEmpty() ? item.title : "Shortcut";
        entry.originalPath = "Desktop " + (item.workspaceIndex + 1);
        entry.trashedPath = "";
        entry.sizeBytes = 0;
        entry.desktopItemJson = item.toJson().toString();
        return entry;
    }

    public static RecycleBinEntry fromLocalFile(String title, String originalPath, String trashedPath, long sizeBytes) {
        RecycleBinEntry entry = new RecycleBinEntry();
        entry.kind = KIND_FILE;
        entry.title = title != null && !title.isEmpty() ? title : "File";
        entry.originalPath = originalPath != null ? originalPath : "";
        entry.trashedPath = trashedPath != null ? trashedPath : "";
        entry.sizeBytes = Math.max(0L, sizeBytes);
        entry.desktopItemJson = "";
        return entry;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("kind", kind);
        obj.put("title", title != null ? title : "");
        obj.put("originalPath", originalPath != null ? originalPath : "");
        obj.put("trashedPath", trashedPath != null ? trashedPath : "");
        obj.put("sizeBytes", sizeBytes);
        obj.put("deletedAtMs", deletedAtMs);
        obj.put("desktopItemJson", desktopItemJson != null ? desktopItemJson : "");
        return obj;
    }

    public static RecycleBinEntry fromJson(JSONObject obj) {
        RecycleBinEntry entry = new RecycleBinEntry();
        entry.id = obj.optString("id", UUID.randomUUID().toString());
        entry.kind = obj.optString("kind", KIND_DESKTOP);
        entry.title = obj.optString("title", "Item");
        entry.originalPath = obj.optString("originalPath", "");
        entry.trashedPath = obj.optString("trashedPath", "");
        entry.sizeBytes = obj.optLong("sizeBytes", 0L);
        entry.deletedAtMs = obj.optLong("deletedAtMs", System.currentTimeMillis());
        entry.desktopItemJson = obj.optString("desktopItemJson", "");
        return entry;
    }
}
