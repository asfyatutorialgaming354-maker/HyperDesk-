package com.aazid.hyperdesk;

import android.content.Intent;
import android.os.Bundle;
import android.util.DisplayMetrics;

import androidx.appcompat.app.AppCompatActivity;

import com.aazid.hyperdesk.crash.CrashHandler;
import com.aazid.hyperdesk.model.DesktopItem;
import com.aazid.hyperdesk.service.HyperDeskNotificationListenerService;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.DisplayProfileHelper;
import com.aazid.hyperdesk.utils.LocaleHelper;
import com.aazid.hyperdesk.utils.ThemeHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        CrashHandler.install(getApplicationContext());
        ConfigManager cfg = new ConfigManager(this);
        LocaleHelper.applyLanguage(cfg);
        ThemeHelper.applyNightMode(cfg);
        super.onCreate(savedInstanceState);

        ensureInitialDesktopSetup(cfg);
        if (!cfg.isTaskbarInitialized()) {
            new AppManager(this).initializeTaskbarOnFirstLaunch();
        }

        Intent intent = new Intent(this, DesktopActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Intent desktopIntent = new Intent(this, DesktopActivity.class);
        desktopIntent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(desktopIntent);
        overridePendingTransition(0, 0);
    }

    private void ensureInitialDesktopSetup(ConfigManager cfg) {
        boolean freshInstall = !cfg.isInitialized();
        boolean needsUpgrade = !freshInstall && cfg.getAppCatalogVersion() < ConfigManager.CURRENT_CATALOG_VERSION;
        if (!freshInstall && !needsUpgrade) return;

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int cellW = DisplayProfileHelper.getScaledCellWidthPx(this, cfg);
        int cellH = DisplayProfileHelper.getScaledCellHeightPx(this, cfg);
        int availW = Math.max(cellW * 3, dm.widthPixels - Math.round(24 * dm.density));
        int availH = Math.max(cellH * 4, dm.heightPixels - Math.round(120 * dm.density));
        int cols = Math.max(3, availW / cellW);
        int rows = Math.max(4, availH / cellH);

        boolean[][] occupied = new boolean[cols][rows];
        List<DesktopItem> items = new ArrayList<>();

        if (needsUpgrade) {
            List<DesktopItem> preserved = cfg.stripLegacyDefaultItems(cfg.loadDesktopItems());
            items.addAll(preserved);
            for (DesktopItem existing : preserved) {
                if (existing.workspaceIndex != 0) continue;
                int sc = existing.getEffectiveColSpan(cols);
                int sr = existing.getEffectiveRowSpan(rows);
                int c = Math.max(0, Math.min(cols - sc, existing.gridCol));
                int r = Math.max(0, Math.min(rows - sr, existing.gridRow));
                markBlock(occupied, c, r, sc, sr);
            }
            cfg.migratePinnedAppsForHyperDroid();
        } else {
            // Place System Monitor & Quick Tools widgets on the right side (or bottom on compact portrait) without overlap
            int widgetSpanC = Math.min(3, Math.max(2, cols));
            int widgetSpanR = 2;
            int widgetCol = Math.max(0, cols - widgetSpanC);
            int sysRow = 0;
            int toolsRow = (rows >= 4) ? 2 : 0;

            DesktopItem sysWidget = DesktopItem.createSystemWidget(widgetCol, sysRow, 0);
            sysWidget.spanCols = widgetSpanC;
            sysWidget.spanRows = widgetSpanR;
            if (cols >= 5 || rows >= 5) {
                if (cols < 5) {
                    sysWidget.gridCol = 0;
                    sysWidget.gridRow = Math.max(0, rows - 2);
                }
                items.add(sysWidget);
                markBlock(occupied, sysWidget.gridCol, sysWidget.gridRow, sysWidget.spanCols, sysWidget.spanRows);
            }

            if (cols >= 5 && rows >= 4) {
                DesktopItem toolsWidget = DesktopItem.createToolsWidget(widgetCol, toolsRow, 0);
                toolsWidget.spanCols = widgetSpanC;
                toolsWidget.spanRows = widgetSpanR;
                items.add(toolsWidget);
                markBlock(occupied, toolsWidget.gridCol, toolsWidget.gridRow, toolsWidget.spanCols, toolsWidget.spanRows);
            } else if (rows >= 6 && cols >= 4) {
                DesktopItem toolsWidget = DesktopItem.createToolsWidget(Math.max(0, cols - 2), Math.max(0, rows - 2), 0);
                toolsWidget.spanCols = 2;
                toolsWidget.spanRows = 2;
                if (isBlockFree(occupied, toolsWidget.gridCol, toolsWidget.gridRow, 2, 2)) {
                    items.add(toolsWidget);
                    markBlock(occupied, toolsWidget.gridCol, toolsWidget.gridRow, 2, 2);
                }
            }
        }

        Set<String> existingKeys = new HashSet<>();
        for (DesktopItem d : items) {
            String dk = d.getShortcutDedupeKey();
            if (dk != null) existingKeys.add(dk);
        }

        List<DesktopItem> hyperShortcuts = new ArrayList<>(buildHyperDroidDesktopShortcuts());
        hyperShortcuts.add(DesktopItem.createBuiltin("HyperDesk AI", "hyperdesk_ai", 0, 0, 0));
        boolean[][] ws1Occupied = new boolean[cols][rows];
        for (DesktopItem d : items) {
            if (d.workspaceIndex == 1) {
                markBlock(ws1Occupied, d.gridCol, d.gridRow,
                        d.getEffectiveColSpan(cols), d.getEffectiveRowSpan(rows));
            }
        }

        for (DesktopItem shortcut : hyperShortcuts) {
            String dk = shortcut.getShortcutDedupeKey();
            if (dk != null && existingKeys.contains(dk)) continue;
            int[] free = findFirstFreeCellColumnMajor(occupied, cols, rows);
            if (free != null) {
                shortcut.workspaceIndex = 0;
                shortcut.gridCol = free[0];
                shortcut.gridRow = free[1];
                occupied[free[0]][free[1]] = true;
                items.add(shortcut);
            } else {
                int[] ws1Free = findFirstFreeCellColumnMajor(ws1Occupied, cols, rows);
                if (ws1Free != null) {
                    shortcut.workspaceIndex = 1;
                    shortcut.gridCol = ws1Free[0];
                    shortcut.gridRow = ws1Free[1];
                    ws1Occupied[ws1Free[0]][ws1Free[1]] = true;
                    items.add(shortcut);
                }
            }
        }

        cfg.saveDesktopItems(items);
        cfg.setInitialized(true);
        cfg.setAppCatalogVersion(ConfigManager.CURRENT_CATALOG_VERSION);
        if (freshInstall) {
            HyperDeskNotificationListenerService.postInternalNotification(
                    "Welcome to HyperDesk PC Launcher",
                    "Explore HyperDroid-style apps on your Desktop, Start Menu, and Floating Windows."
            );
        }
    }

    public static List<DesktopItem> buildHyperDroidDesktopShortcuts() {
        List<DesktopItem> list = new ArrayList<>();
        list.add(DesktopItem.createBuiltin("This PC", "this_pc", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Recycle Bin", "recycle_bin", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("File Explorer", "file_explorer", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Control Panel", "control_panel", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Settings", "settings", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("App Installer", "app_installer", 0, 0, 0));
        list.add(DesktopItem.createPreset("Google Chrome", "chrome", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Browser", "browser", 0, 0, 0));
        list.add(DesktopItem.createPreset("Google Search", "google_search", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Photos", "photos", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Music", "music", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Video Player", "video", 0, 0, 0));
        list.add(DesktopItem.createPreset("Camera", "camera", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Calculator", "calculator", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Calendar", "calendar", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Clock", "clock", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Notes", "notes", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("File Manager", "file_manager", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Task Manager", "task_manager", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("System Information", "system_info", 0, 0, 0));
        list.add(DesktopItem.createBuiltin("Downloads", "downloads", 0, 0, 0));
        list.add(DesktopItem.createPreset("Gallery", "gallery", 0, 0, 0));
        return list;
    }

    private static void markBlock(boolean[][] occupied, int col, int row, int spanC, int spanR) {
        int cols = occupied.length;
        int rows = occupied[0].length;
        for (int c = Math.max(0, col); c < Math.min(cols, col + spanC); c++) {
            for (int r = Math.max(0, row); r < Math.min(rows, row + spanR); r++) {
                occupied[c][r] = true;
            }
        }
    }

    private static boolean isBlockFree(boolean[][] occupied, int col, int row, int spanC, int spanR) {
        int cols = occupied.length;
        int rows = occupied[0].length;
        if (col < 0 || row < 0 || col + spanC > cols || row + spanR > rows) return false;
        for (int c = col; c < col + spanC; c++) {
            for (int r = row; r < row + spanR; r++) {
                if (occupied[c][r]) return false;
            }
        }
        return true;
    }

    private static int[] findFirstFreeCellColumnMajor(boolean[][] occupied, int cols, int rows) {
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r < rows; r++) {
                if (!occupied[c][r]) return new int[]{c, r};
            }
        }
        return null;
    }
}
