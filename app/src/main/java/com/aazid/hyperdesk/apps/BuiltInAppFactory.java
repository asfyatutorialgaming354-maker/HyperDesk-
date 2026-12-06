package com.aazid.hyperdesk.apps;

import android.content.Context;
import android.view.View;

import com.aazid.hyperdesk.DesktopActivity;
import com.aazid.hyperdesk.WindowManager;
import com.aazid.hyperdesk.ai.AiAssistantView;
import com.aazid.hyperdesk.model.WebAppEntry;
import com.aazid.hyperdesk.model.WindowInfo;

import java.util.Collections;
import java.util.List;

public class BuiltInAppFactory {

    public interface AppHostBridge {
        void openFileInViewer(String viewerKey, String path);
        void openBuiltInApp(String key);
        void openFolderInExplorer(String folderCategory);
        void openSettingsCategory(String categoryName);
        void openAiWithPrompt(String prompt);
        void refreshDesktop();
        void requestSafFolder(DesktopActivity.SafFolderCallback cb);
        void applyWallpaperChanged();
        void openWebAppFloating(String title, String url, boolean desktopMode);
        void addWebAppToDesktop(WebAppEntry entry);
        List<WindowInfo> getOpenWindows();
        void focusWindow(WindowInfo win);
        void minimizeWindow(WindowInfo win);
        void closeWindow(WindowInfo win);
        void addWindowChangeListener(WindowManager.WindowChangeListener listener);
        void removeWindowChangeListener(WindowManager.WindowChangeListener listener);
    }

    public static String getTitleForKey(String key) {
        if ("this_pc".equals(key)) return "This PC";
        if ("file_explorer".equals(key)) return "File Explorer";
        if ("file_manager".equals(key)) return "File Manager";
        if ("control_panel".equals(key)) return "Control Panel";
        if ("recycle_bin".equals(key)) return "Recycle Bin";
        if ("app_installer".equals(key)) return "App Installer";
        if ("browser".equals(key)) return "Browser";
        if ("photos".equals(key)) return "Photos";
        if ("music".equals(key)) return "Music";
        if ("video".equals(key)) return "Video Player";
        if ("calculator".equals(key)) return "Calculator";
        if ("calendar".equals(key)) return "Calendar";
        if ("clock".equals(key)) return "Clock";
        if ("notes".equals(key)) return "Notes";
        if ("task_manager".equals(key)) return "Task Manager";
        if ("system_info".equals(key)) return "System Information";
        if ("downloads".equals(key)) return "Downloads";
        if ("settings".equals(key)) return "Settings";
        if ("hyperdesk_ai".equals(key)) return "HyperDesk AI";
        if ("pdf".equals(key)) return "PDF Viewer";
        if ("text_editor".equals(key)) return "Text Editor";
        return "HyperDesk App";
    }

    public static boolean isSupportedBuiltin(String key) {
        if (key == null || key.isEmpty()) return false;
        return "this_pc".equals(key)
                || "file_explorer".equals(key)
                || "file_manager".equals(key)
                || "control_panel".equals(key)
                || "recycle_bin".equals(key)
                || "app_installer".equals(key)
                || "browser".equals(key)
                || "photos".equals(key)
                || "music".equals(key)
                || "video".equals(key)
                || "calculator".equals(key)
                || "calendar".equals(key)
                || "clock".equals(key)
                || "notes".equals(key)
                || "task_manager".equals(key)
                || "system_info".equals(key)
                || "downloads".equals(key)
                || "settings".equals(key)
                || "hyperdesk_ai".equals(key)
                || "pdf".equals(key)
                || "text_editor".equals(key);
    }

    public static View createView(Context context, String key, String initialFilePath, AppHostBridge bridge) {
        if ("this_pc".equals(key)) {
            return ThisPcView.create(context, bridge);
        } else if ("file_explorer".equals(key)) {
            return FileManagerView.createForFolder(context, bridge,
                    initialFilePath != null && !initialFilePath.isEmpty() ? initialFilePath : "root");
        } else if ("file_manager".equals(key)) {
            return FileManagerView.create(context, bridge);
        } else if ("downloads".equals(key)) {
            return FileManagerView.createForFolder(context, bridge, "downloads");
        } else if ("control_panel".equals(key)) {
            return ControlPanelView.create(context, bridge);
        } else if ("recycle_bin".equals(key)) {
            return RecycleBinView.create(context, bridge);
        } else if ("app_installer".equals(key)) {
            return AppInstallerView.create(context, bridge);
        } else if ("task_manager".equals(key)) {
            return TaskManagerView.create(context, bridge);
        } else if ("browser".equals(key)) {
            return FloatingWebAppView.create(context, initialFilePath, false);
        } else if ("calculator".equals(key)) {
            return CalculatorView.create(context);
        } else if ("notes".equals(key)) {
            return NotesView.create(context);
        } else if ("calendar".equals(key)) {
            return CalendarView.create(context);
        } else if ("clock".equals(key)) {
            return ClockView.create(context);
        } else if ("system_info".equals(key)) {
            return SystemInfoView.create(context);
        } else if ("hyperdesk_ai".equals(key)) {
            return AiAssistantView.create(context, initialFilePath, bridge);
        } else if ("photos".equals(key)) {
            return MediaViewerView.create(context, MediaViewerView.Mode.PHOTOS, initialFilePath, bridge);
        } else if ("music".equals(key)) {
            return MediaViewerView.create(context, MediaViewerView.Mode.MUSIC, initialFilePath, bridge);
        } else if ("video".equals(key)) {
            return MediaViewerView.create(context, MediaViewerView.Mode.VIDEO, initialFilePath, bridge);
        } else if ("pdf".equals(key)) {
            return MediaViewerView.create(context, MediaViewerView.Mode.PDF, initialFilePath, bridge);
        } else {
            return MediaViewerView.create(context, MediaViewerView.Mode.TEXT_EDITOR, initialFilePath, bridge);
        }
    }

    public static List<WindowInfo> safeWindows(AppHostBridge bridge) {
        return bridge != null ? bridge.getOpenWindows() : Collections.emptyList();
    }
}
