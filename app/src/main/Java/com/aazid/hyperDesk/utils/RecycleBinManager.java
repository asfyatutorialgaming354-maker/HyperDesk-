package com.aazid.hyperdesk.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.aazid.hyperdesk.FileManager;
import com.aazid.hyperdesk.model.DesktopItem;
import com.aazid.hyperdesk.model.RecycleBinEntry;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class RecycleBinManager {
    private static final String PREF_NAME = "hyperdesk_recycle_bin_v1";
    private static final String KEY_ENTRIES = "entries_json";

    private static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static File getTrashDir(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), "recycle_bin");
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    public static synchronized List<RecycleBinEntry> getEntries(Context context) {
        List<RecycleBinEntry> out = new ArrayList<>();
        String raw = getPrefs(context).getString(KEY_ENTRIES, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null) {
                    out.add(RecycleBinEntry.fromJson(obj));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static synchronized void saveEntries(Context context, List<RecycleBinEntry> entries) {
        JSONArray arr = new JSONArray();
        for (RecycleBinEntry e : entries) {
            try {
                arr.put(e.toJson());
            } catch (Exception ignored) {
            }
        }
        getPrefs(context).edit().putString(KEY_ENTRIES, arr.toString()).apply();
    }

    public static synchronized boolean moveDesktopItemToTrash(Context context, DesktopItem item) {
        if (item == null) return false;
        try {
            RecycleBinEntry entry = RecycleBinEntry.fromDesktopItem(item);
            List<RecycleBinEntry> list = getEntries(context);
            list.add(0, entry);
            saveEntries(context, list);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static synchronized boolean moveFileToTrash(Context context, File file) {
        if (file == null || !file.exists()) return false;
        File trashDir = getTrashDir(context);
        long size = computeSize(file);
        String stagedName = System.currentTimeMillis() + "_" + file.getName();
        File staged = new File(trashDir, stagedName);
        boolean copied = false;
        try {
            if (file.renameTo(staged)) {
                copied = true;
            } else {
                copyRecursive(file, staged);
                FileManager fm = new FileManager(context);
                copied = fm.deleteRecursive(file);
                if (!copied && staged.exists()) {
                    fm.deleteRecursive(staged);
                }
            }
        } catch (Exception ignored) {
            copied = false;
        }
        if (!copied) return false;

        RecycleBinEntry entry = RecycleBinEntry.fromLocalFile(
                file.getName(), file.getAbsolutePath(), staged.getAbsolutePath(), size);
        List<RecycleBinEntry> list = getEntries(context);
        list.add(0, entry);
        saveEntries(context, list);
        return true;
    }

    public static synchronized boolean restoreEntry(Context context, RecycleBinEntry entry) {
        if (entry == null) return false;
        boolean ok = false;
        if (RecycleBinEntry.KIND_DESKTOP.equals(entry.kind)) {
            try {
                DesktopItem item = DesktopItem.fromJson(new JSONObject(entry.desktopItemJson));
                ConfigManager cfg = new ConfigManager(context);
                List<DesktopItem> desktop = cfg.loadDesktopItems();
                desktop.add(item);
                cfg.saveDesktopItems(desktop);
                ok = true;
            } catch (Exception ignored) {
                ok = false;
            }
        } else if (RecycleBinEntry.KIND_FILE.equals(entry.kind)) {
            File staged = new File(entry.trashedPath);
            File target = new File(entry.originalPath);
            if (staged.exists()) {
                File parent = target.getParentFile();
                if (parent != null && !parent.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    parent.mkdirs();
                }
                if (target.exists()) {
                    target = new File(parent, "Restored_" + target.getName());
                }
                try {
                    if (staged.renameTo(target)) {
                        ok = true;
                    } else {
                        copyRecursive(staged, target);
                        new FileManager(context).deleteRecursive(staged);
                        ok = true;
                    }
                } catch (Exception ignored) {
                    ok = false;
                }
            } else {
                ok = true;
            }
        }
        if (ok) {
            removeEntryRecord(context, entry.id);
        }
        return ok;
    }

    public static synchronized void deleteForever(Context context, RecycleBinEntry entry) {
        if (entry == null) return;
        if (RecycleBinEntry.KIND_FILE.equals(entry.kind) && entry.trashedPath != null && !entry.trashedPath.isEmpty()) {
            File f = new File(entry.trashedPath);
            if (f.exists()) {
                new FileManager(context).deleteRecursive(f);
            }
        }
        removeEntryRecord(context, entry.id);
    }

    public static synchronized void emptyAll(Context context) {
        List<RecycleBinEntry> entries = getEntries(context);
        FileManager fm = new FileManager(context);
        for (RecycleBinEntry e : entries) {
            if (RecycleBinEntry.KIND_FILE.equals(e.kind) && e.trashedPath != null && !e.trashedPath.isEmpty()) {
                File f = new File(e.trashedPath);
                if (f.exists()) fm.deleteRecursive(f);
            }
        }
        File trashDir = getTrashDir(context);
        File[] leftovers = trashDir.listFiles();
        if (leftovers != null) {
            for (File f : leftovers) fm.deleteRecursive(f);
        }
        saveEntries(context, new ArrayList<>());
    }

    public static long getTotalSizeBytes(List<RecycleBinEntry> entries) {
        long total = 0L;
        if (entries != null) {
            for (RecycleBinEntry e : entries) {
                total += Math.max(0L, e.sizeBytes);
            }
        }
        return total;
    }

    private static void removeEntryRecord(Context context, String id) {
        List<RecycleBinEntry> list = getEntries(context);
        Iterator<RecycleBinEntry> it = list.iterator();
        while (it.hasNext()) {
            if (id.equals(it.next().id)) {
                it.remove();
                break;
            }
        }
        saveEntries(context, list);
    }

    private static long computeSize(File f) {
        if (f == null || !f.exists()) return 0L;
        if (!f.isDirectory()) return f.length();
        long sum = 0L;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) sum += computeSize(c);
        }
        return sum;
    }

    private static void copyRecursive(File src, File dst) throws IOException {
        if (src.isDirectory()) {
            if (!dst.exists() && !dst.mkdirs()) {
                throw new IOException("Cannot create dir " + dst);
            }
            File[] children = src.listFiles();
            if (children != null) {
                for (File c : children) {
                    copyRecursive(c, new File(dst, c.getName()));
                }
            }
            return;
        }
        try (FileInputStream in = new FileInputStream(src);
             FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        }
    }
}
