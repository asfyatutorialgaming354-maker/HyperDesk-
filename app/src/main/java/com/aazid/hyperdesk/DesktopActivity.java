package com.aazid.hyperdesk;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.aazid.hyperdesk.ai.AiAssistantController;
import com.aazid.hyperdesk.ai.AiCommandExecutor;
import com.aazid.hyperdesk.apps.BuiltInAppFactory;
import com.aazid.hyperdesk.apps.FloatingWebAppView;
import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.model.DesktopItem;
import com.aazid.hyperdesk.model.NotificationEntry;
import com.aazid.hyperdesk.model.WebAppEntry;
import com.aazid.hyperdesk.model.WindowInfo;
import com.aazid.hyperdesk.service.HyperDeskNotificationListenerService;
import com.aazid.hyperdesk.settings.SettingsCategory;
import com.aazid.hyperdesk.utils.ClipboardHelper;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.DisplayProfileHelper;
import com.aazid.hyperdesk.utils.IconCache;
import com.aazid.hyperdesk.crash.CrashHandler;
import com.aazid.hyperdesk.utils.LocaleHelper;
import com.aazid.hyperdesk.utils.ReceiverCompat;
import com.aazid.hyperdesk.utils.RecycleBinManager;
import com.aazid.hyperdesk.utils.SystemTrayHelper;
import com.aazid.hyperdesk.utils.ThemeHelper;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class DesktopActivity extends AppCompatActivity implements
        HyperDeskNotificationListenerService.Listener {

    public static final String ACTION_ASK_ARTDROID_AI = "com.aazid.hyperdesk.ACTION_ASK_ARTDROID_AI";
    public static final String EXTRA_AI_PROMPT = "extra_ai_prompt";
    public static final String EXTRA_AI_AUTO_SEND = "extra_ai_auto_send";

    public interface SafFolderCallback {
        void onSafTreeSelected(Uri uri);
    }

    private ConfigManager config;
    private AppManager appManager;
    private WindowManager windowManager;
    private TaskbarManager taskbarManager;
    private StartMenuManager startMenuManager;
    private AiAssistantController aiAssistantController;

    private View desktopRoot;
    private View topStatusBar;
    private View taskbarContainer;
    private ImageView ivWallpaper;
    private FrameLayout desktopGridLayer;
    private FrameLayout windowContainerLayer;
    private View startMenuPanel;
    private View quickSettingsPanel;
    private View notificationPanel;
    private View aiAssistantPanel;
    private LinearLayout workspaceBar;
    private LinearLayout altTabOverlay;
    private LinearLayout altTabList;
    private Runnable pendingMicAction;

    private TextView tvTopWorkspace;
    private TextView tvTopNotifCount;
    private TextView tvTopStatusClock;
    private ImageView ivTopWifi;
    private TextView tvTopBattery;

    private RecyclerView rvNotifications;
    private TextView tvNotificationsEmpty;
    private NotificationAdapter notificationAdapter;

    private final List<DesktopItem> desktopItems = new ArrayList<>();
    private DesktopItem selectedDesktopItem;
    private AppEntry pendingCustomIconApp;
    private DesktopItem pendingCustomIconDesktopItem;
    private SafFolderCallback activeSafCallback;
    private int altTabIndex = 0;
    private int lastGridW = -1;
    private int lastGridH = -1;
    private Insets latestSystemInsets = Insets.NONE;

    private final Handler widgetHandler = new Handler(Looper.getMainLooper());
    private final Runnable widgetTicker = new Runnable() {
        @Override
        public void run() {
            refreshSystemWidgets();
            updateTopStatusBar();
            widgetHandler.postDelayed(this, 10000);
        }
    };

    private final BroadcastReceiver systemReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (taskbarManager != null) taskbarManager.updateSystemTray();
            updateTopStatusBar();
        }
    };

    private final BroadcastReceiver volumeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (taskbarManager != null) taskbarManager.updateSystemTray();
            updateTopStatusBar();
        }
    };

    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean networkCallbackRegistered = false;

    private void registerNetworkCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || networkCallbackRegistered) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            if (networkCallback == null) {
                networkCallback = new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        runOnUiThread(() -> {
                            if (taskbarManager != null) taskbarManager.updateSystemTray();
                            updateTopStatusBar();
                        });
                    }

                    @Override
                    public void onLost(@NonNull Network network) {
                        runOnUiThread(() -> {
                            if (taskbarManager != null) taskbarManager.updateSystemTray();
                            updateTopStatusBar();
                        });
                    }
                };
            }
            cm.registerDefaultNetworkCallback(networkCallback);
            networkCallbackRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    private void unregisterNetworkCallback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N || !networkCallbackRegistered || networkCallback == null) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                cm.unregisterNetworkCallback(networkCallback);
            }
        } catch (Throwable ignored) {
        } finally {
            networkCallbackRegistered = false;
        }
    }

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || appManager == null) return;
            Uri data = intent.getData();
            String pkg = data != null ? data.getSchemeSpecificPart() : null;
            if (pkg != null && !pkg.isEmpty()) {
                appManager.invalidatePackage(pkg);
            }
            reconcilePackagesAndRefresh();
        }
    };

    private void reconcilePackagesAndRefresh() {
        if (appManager == null) return;
        appManager.reconcileInstalledAppsAsync(true, (addedApps, changed) -> {
            if (startMenuManager != null) startMenuManager.refresh();
            if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
            if (changed) {
                renderDesktopItems();
            }
            if (addedApps != null && !addedApps.isEmpty() && config.isTaskbarAutoAddNewApps()) {
                String msg = addedApps.size() == 1
                        ? (addedApps.get(0).label + " added to HyperDesk")
                        : (addedApps.size() + " new apps detected");
                Toast.makeText(DesktopActivity.this, msg, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private final ActivityResultLauncher<Intent> safTreeLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        final int takeFlags = result.getData().getFlags()
                                & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        try {
                            getContentResolver().takePersistableUriPermission(uri, takeFlags);
                        } catch (Exception ignored) {
                        }
                        if (activeSafCallback != null) {
                            activeSafCallback.onSafTreeSelected(uri);
                        }
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> iconPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }
                    if (pendingCustomIconApp != null) {
                        config.setCustomIconUri(pendingCustomIconApp.getUniqueKey(), uri.toString());
                        pendingCustomIconApp = null;
                        startMenuManager.refresh();
                        taskbarManager.refreshTaskbarApps();
                    } else if (pendingCustomIconDesktopItem != null) {
                        pendingCustomIconDesktopItem.customIconUri = uri.toString();
                        config.saveDesktopItems(desktopItems);
                        pendingCustomIconDesktopItem = null;
                        renderDesktopItems();
                    }
                    Toast.makeText(this, "Shortcut icon updated", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<String> micPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
                if (granted && pendingMicAction != null) {
                    Runnable action = pendingMicAction;
                    pendingMicAction = null;
                    action.run();
                } else {
                    pendingMicAction = null;
                    if (!granted) {
                        Toast.makeText(this, R.string.ai_mic_permission_needed, Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> speechFallbackLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches = result.getData()
                            .getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty() && aiAssistantController != null) {
                        aiAssistantController.onVoiceTranscriptFromActivity(matches.get(0));
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> wallpaperPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception ignored) {
                    }
                    config.setWallpaperUri(uri.toString());
                    ThemeHelper.applyWallpaper(this, ivWallpaper, config);
                    Toast.makeText(this, "Wallpaper updated", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        CrashHandler.install(getApplicationContext());
        config = new ConfigManager(this);
        LocaleHelper.applyLanguage(config);
        ThemeHelper.applyNightMode(config);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_desktop);

        desktopRoot = findViewById(R.id.desktopRoot);
        topStatusBar = findViewById(R.id.topStatusBar);
        ivWallpaper = findViewById(R.id.ivWallpaper);
        desktopGridLayer = findViewById(R.id.desktopGridLayer);
        windowContainerLayer = findViewById(R.id.windowContainerLayer);
        View snapPreview = findViewById(R.id.snapPreviewOverlay);
        startMenuPanel = findViewById(R.id.startMenuPanel);
        quickSettingsPanel = findViewById(R.id.quickSettingsPanel);
        notificationPanel = findViewById(R.id.notificationPanel);
        aiAssistantPanel = findViewById(R.id.aiAssistantPanel);
        workspaceBar = findViewById(R.id.workspaceBar);
        altTabOverlay = findViewById(R.id.altTabOverlay);
        altTabList = findViewById(R.id.altTabList);
        taskbarContainer = findViewById(R.id.taskbarContainer);

        tvTopWorkspace = findViewById(R.id.tvTopWorkspace);
        tvTopNotifCount = findViewById(R.id.tvTopNotifCount);
        tvTopStatusClock = findViewById(R.id.tvTopStatusClock);
        ivTopWifi = findViewById(R.id.ivTopWifi);
        tvTopBattery = findViewById(R.id.tvTopBattery);

        setupWindowInsetsAndResponsiveLayout();
        setupTopStatusBar();

        appManager = new AppManager(this);
        if (!config.isTaskbarInitialized()) {
            appManager.initializeTaskbarOnFirstLaunch();
        }
        windowManager = new WindowManager(this, windowContainerLayer, snapPreview);
        windowManager.addListener(() -> {
            if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
            updateTaskbarAutoHideState();
        });
        applyDisplayAndShellSettings();

        taskbarManager = new TaskbarManager(this, taskbarContainer, appManager, windowManager,
                new TaskbarManager.TaskbarCallback() {
                    @Override public void onToggleStartMenu() {
                        if (startMenuPanel.getVisibility() != View.VISIBLE) {
                            startMenuManager.openDefault();
                        }
                        toggleOverlay(startMenuPanel);
                    }
                    @Override public void onOpenSearch() {
                        openStartSearch();
                    }
                    @Override public void onOpenAppDrawer() {
                        startMenuManager.openAllApps();
                        closeAllOverlaysExcept(startMenuPanel);
                        showOverlayAnimated(startMenuPanel);
                    }
                    @Override public void onToggleWorkspaces() {
                        renderWorkspaceBar();
                        toggleOverlay(workspaceBar);
                    }
                    @Override public void onOpenWindowSwitcher() {
                        closeAllOverlaysExcept(null);
                        showInteractiveWindowSwitcher();
                    }
                    @Override public void onToggleQuickSettings() {
                        refreshQuickSettingsPanel();
                        toggleOverlay(quickSettingsPanel);
                    }
                    @Override public void onToggleNotifications() {
                        refreshNotificationsPanel();
                        toggleOverlay(notificationPanel);
                    }
                    @Override public void onToggleAiAssistant() {
                        if (aiAssistantPanel != null) {
                            if (aiAssistantController != null) {
                                aiAssistantController.refreshThemeAndConfig();
                            }
                            toggleOverlay(aiAssistantPanel);
                        }
                    }
                    @Override public void onLaunchAppKey(String uniqueKey) {
                        launchByUniqueKey(uniqueKey);
                    }
                    @Override public void onOpenTaskbarSettings() {
                        Intent i = new Intent(DesktopActivity.this, SettingsActivity.class);
                        i.putExtra(SettingsActivity.EXTRA_CATEGORY, SettingsCategory.TASKBAR.name());
                        startActivity(i);
                    }
                });

        startMenuManager = new StartMenuManager(this, startMenuPanel, appManager,
                new StartMenuManager.StartMenuCallback() {
                    @Override public void onLaunchApp(AppEntry app) { launchAppEntry(app); }
                    @Override public void onAddToDesktop(AppEntry app) { addAppShortcutToDesktop(app); }
                    @Override public void onPinToggle(AppEntry app) {
                        config.togglePinnedApp(app.getUniqueKey());
                        taskbarManager.refreshTaskbarApps();
                    }
                    @Override public void onChangeIconRequest(AppEntry app) {
                        pendingCustomIconApp = app;
                        pendingCustomIconDesktopItem = null;
                        iconPickerLauncher.launch("image/*");
                    }
                    @Override public void onOpenSettings() {
                        startActivity(new Intent(DesktopActivity.this, SettingsActivity.class));
                    }
                    @Override public void onOpenAiAssistant() {
                        openAiAssistantOverlayWithPrompt(null, false);
                    }
                    @Override public void onOpenRecentFile(String filePath) {
                        openFilePathInBuiltInOrExternal(filePath);
                    }
                    @Override public void onSearchWeb(String query) {
                        String url = config.buildSearchUrl(query);
                        if (config.isWebAppFloatingDefault()) {
                            openWebAppFloating("Search: " + query, url, true);
                        } else {
                            Intent browser = new Intent(DesktopActivity.this, BrowserActivity.class);
                            browser.putExtra("url", url);
                            startActivity(browser);
                        }
                    }
                    @Override public void onCloseStartMenu() { hideOverlayAnimated(startMenuPanel); }
                    @Override public void onRestartLauncher() { recreate(); }
                    @Override public void onAppCustomizationChanged() {
                        taskbarManager.refreshTaskbarApps();
                        renderDesktopItems();
                    }
                });

        setupAiAssistant();
        setupDesktopInteractions();
        setupQuickSettingsControls();
        setupNotificationsPanel();
        setupFloatingPanelDragging();
        handleIncomingAiIntent(getIntent());

        desktopItems.clear();
        desktopItems.addAll(config.loadDesktopItems());
        deduplicateDesktopItems();
        desktopGridLayer.post(() -> {
            applyResponsivePanelSizes();
            renderDesktopItems();
        });

        appManager.loadInstalledAppsAsync(apps -> {
            startMenuManager.refresh();
            taskbarManager.refreshTaskbarApps();
            renderDesktopItems();
        });

        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REPLACED);
        pkgFilter.addDataScheme("package");
        ReceiverCompat.registerProtectedSystemReceiver(this, packageReceiver, pkgFilter);
        appManager.registerPackageMonitor(this::reconcilePackagesAndRefresh);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (anyOverlayVisible()) {
                    closeAllOverlaysExcept(null);
                    return;
                }
                WindowInfo active = windowManager.getActiveWindow();
                if (active != null && !active.isMinimized) {
                    windowManager.minimizeWindow(active);
                }
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingAiIntent(intent);
    }

    private void handleIncomingAiIntent(Intent intent) {
        if (intent == null) return;
        if (ACTION_ASK_ARTDROID_AI.equals(intent.getAction())) {
            String prompt = intent.getStringExtra(EXTRA_AI_PROMPT);
            boolean autoSend = intent.getBooleanExtra(EXTRA_AI_AUTO_SEND, false);
            openAiAssistantOverlayWithPrompt(prompt, autoSend);
            intent.setAction(null);
        }
    }

    private void openAiAssistantOverlayWithPrompt(String prompt, boolean autoSend) {
        if (aiAssistantPanel == null) return;
        closeAllOverlaysExcept(aiAssistantPanel);
        if (aiAssistantController != null) {
            aiAssistantController.refreshThemeAndConfig();
        }
        showOverlayAnimated(aiAssistantPanel);
        if (aiAssistantController != null && prompt != null && !prompt.trim().isEmpty()) {
            aiAssistantController.submitExternalPrompt(prompt, autoSend);
        }
    }

    private void setupAiAssistant() {
        if (aiAssistantPanel == null) return;
        final AiCommandExecutor.CommandHost commandHost = new AiCommandExecutor.CommandHost() {
            @Override
            public boolean openBuiltinApp(String builtinKey) {
                if ("settings".equals(builtinKey)) {
                    return openSettingsCategory(SettingsCategory.HOME, false);
                }
                if ("hyperdesk_ai".equals(builtinKey)) {
                    openAiAssistantOverlayWithPrompt(null, false);
                    return true;
                }
                if (BuiltInAppFactory.isSupportedBuiltin(builtinKey)) {
                    launchBuiltInApp(builtinKey, null);
                    return true;
                }
                return false;
            }

            @Override
            public boolean openExternalPreset(String presetKey) {
                if (presetKey == null || presetKey.isEmpty()) return false;
                AppEntry entry = appManager.findByKey("preset:" + presetKey);
                if (entry == null) entry = AppEntry.externalPreset(presetKey, presetKey);
                appManager.ensurePresetResolved(entry);
                if (!entry.isResolvedExternal()) return false;
                boolean ok = appManager.launchExternalApp(entry.packageName, entry.activityName, "preset:" + presetKey);
                if (ok) {
                    config.recordRecentApp(entry.getUniqueKey());
                    if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
                }
                return ok;
            }

            @Override
            public boolean openInstalledApp(AppEntry entry) {
                if (entry == null) return false;
                if (entry.isBuiltin) return openBuiltinApp(entry.builtinKey);
                if (entry.isExternalPreset) {
                    appManager.ensurePresetResolved(entry);
                    if (!entry.isResolvedExternal()) return false;
                }
                boolean ok = appManager.launchExternalApp(entry.packageName, entry.activityName, entry.getUniqueKey());
                if (ok) {
                    config.recordRecentApp(entry.getUniqueKey());
                    if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
                }
                return ok;
            }

            @Override
            public boolean openSettingsCategory(SettingsCategory category, boolean focusAiSection) {
                Intent i = new Intent(DesktopActivity.this, SettingsActivity.class);
                i.putExtra(SettingsActivity.EXTRA_CATEGORY,
                        (category != null ? category : SettingsCategory.HOME).name());
                if (focusAiSection) {
                    i.putExtra(SettingsActivity.EXTRA_FOCUS_AI, true);
                }
                startActivity(i);
                return true;
            }

            @Override
            public boolean returnToDesktop() {
                closeAllOverlaysExcept(null);
                if (windowManager != null) {
                    for (WindowInfo w : new ArrayList<>(windowManager.getWindows())) {
                        if (w != null && !w.isMinimized) {
                            windowManager.minimizeWindow(w);
                        }
                    }
                }
                return true;
            }

            @Override
            public boolean openWallpaperPicker() {
                wallpaperPickerLauncher.launch("image/*");
                return true;
            }

            @Override
            public int toggleOrSetDarkMode(int targetMode) {
                int current = config.getThemeMode();
                int next = (targetMode == 1 || targetMode == 2) ? targetMode : (current == 2 ? 1 : 2);
                config.setThemeMode(next);
                ThemeHelper.applyNightMode(config);
                recreate();
                return next;
            }

            @Override
            public void clearChatMessages() {
                // Handled directly by AiAssistantController
            }
        };

        aiAssistantController = new AiAssistantController(
                this,
                aiAssistantPanel,
                config,
                appManager,
                new AiAssistantController.HostBridge() {
                    @Override
                    public AiCommandExecutor.CommandHost getCommandHost() {
                        return commandHost;
                    }

                    @Override
                    public void requestClosePanel() {
                        hideOverlayAnimated(aiAssistantPanel);
                    }

                    @Override
                    public void requestPopoutToWindow(String draftText) {
                        hideOverlayAnimated(aiAssistantPanel);
                        openAiFloatingWindow(draftText);
                    }

                    @Override
                    public void requestOpenAiSettings() {
                        Intent i = new Intent(DesktopActivity.this, SettingsActivity.class);
                        i.putExtra(SettingsActivity.EXTRA_CATEGORY, SettingsCategory.APPS.name());
                        i.putExtra(SettingsActivity.EXTRA_FOCUS_AI, true);
                        startActivity(i);
                    }

                    @Override
                    public void requestMicPermissionAndListen(Runnable onGranted) {
                        if (ContextCompat.checkSelfPermission(DesktopActivity.this, Manifest.permission.RECORD_AUDIO)
                                == PackageManager.PERMISSION_GRANTED) {
                            if (onGranted != null) onGranted.run();
                        } else {
                            pendingMicAction = onGranted;
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
                        }
                    }

                    @Override
                    public void launchFallbackSpeechIntent(Intent intent) {
                        if (intent == null) return;
                        try {
                            speechFallbackLauncher.launch(intent);
                        } catch (Exception ignored) {
                            Toast.makeText(DesktopActivity.this, R.string.ai_voice_unavailable_toast, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                true,
                true
        );
    }

    private void openAiFloatingWindow(String draftPrompt) {
        if (windowManager == null) return;
        for (WindowInfo existing : new ArrayList<>(windowManager.getWindows())) {
            if ("builtin:hyperdesk_ai".equals(existing.appKey)) {
                windowManager.closeWindow(existing);
                break;
            }
        }
        View content = BuiltInAppFactory.createView(this, "hyperdesk_ai", draftPrompt, createAppHostBridge());
        windowManager.openWindow("builtin:hyperdesk_ai", BuiltInAppFactory.getTitleForKey("hyperdesk_ai"),
                appManager.getBuiltinIconRes("hyperdesk_ai"), content);
        config.incrementLaunchCount("builtin:hyperdesk_ai");
        config.recordRecentApp("builtin:hyperdesk_ai");
        if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
    }

    private void openStartSearch() {
        startMenuManager.openDefault();
        closeAllOverlaysExcept(startMenuPanel);
        showOverlayAnimated(startMenuPanel);
        startMenuManager.focusSearch();
    }

    private void setupWindowInsetsAndResponsiveLayout() {
        ViewCompat.setOnApplyWindowInsetsListener(desktopRoot, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            latestSystemInsets = insets;
            applySystemInsetsToBars();
            desktopRoot.post(() -> {
                applyResponsivePanelSizes();
                if (windowManager != null) windowManager.reclampWindowsToContainer();
                renderDesktopItems();
            });
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(desktopRoot);

        desktopGridLayer.addOnLayoutChangeListener((v, left, top, right, bottom, oldL, oldT, oldR, oldB) -> {
            int w = right - left;
            int h = bottom - top;
            if (w > 0 && h > 0 && (w != lastGridW || h != lastGridH)) {
                lastGridW = w;
                lastGridH = h;
                applyResponsivePanelSizes();
                if (windowManager != null) windowManager.reclampWindowsToContainer();
                desktopGridLayer.post(this::renderDesktopItems);
            }
        });
    }

    private void setupTopStatusBar() {
        if (tvTopWorkspace != null) {
            tvTopWorkspace.setOnClickListener(v -> {
                renderWorkspaceBar();
                toggleOverlay(workspaceBar);
            });
        }
        View notifChip = findViewById(R.id.btnTopNotifChip);
        if (notifChip != null) {
            notifChip.setOnClickListener(v -> {
                refreshNotificationsPanel();
                toggleOverlay(notificationPanel);
            });
        }
        View sysStatus = findViewById(R.id.btnTopSystemStatus);
        if (sysStatus != null) {
            sysStatus.setOnClickListener(v -> {
                refreshQuickSettingsPanel();
                toggleOverlay(quickSettingsPanel);
            });
        }
        updateTopStatusBar();
    }

    private void updateTopStatusBar() {
        if (tvTopWorkspace != null) {
            tvTopWorkspace.setText("D" + (config.getActiveWorkspace() + 1));
        }
        if (tvTopStatusClock != null) {
            tvTopStatusClock.setText(new SimpleDateFormat("HH:mm · EEE, MMM d", Locale.getDefault()).format(new Date()));
        }
        if (tvTopNotifCount != null) {
            int count = HyperDeskNotificationListenerService.getNotifications().size();
            tvTopNotifCount.setText(String.valueOf(count));
        }
        if (ivTopWifi != null) {
            boolean wifiOn = SystemTrayHelper.isWifiConnected(this);
            ivTopWifi.setImageResource(wifiOn ? R.drawable.ic_wifi : R.drawable.ic_wifi_off);
        }
        if (tvTopBattery != null) {
            int bat = SystemTrayHelper.getBatteryLevel(this);
            boolean chg = SystemTrayHelper.isBatteryCharging(this);
            tvTopBattery.setText(chg ? (bat + "%+") : (bat + "%"));
        }
    }

    private void applyResponsivePanelSizes() {
        if (desktopRoot == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int rootW = desktopRoot.getWidth() > 0 ? desktopRoot.getWidth() : dm.widthPixels;
        int rootH = desktopRoot.getHeight() > 0 ? desktopRoot.getHeight() : dm.heightPixels;
        int topH = topStatusBar != null ? topStatusBar.getHeight() : dp(34);
        int barH = taskbarContainer != null ? taskbarContainer.getHeight() : dp(52);

        int availW = Math.max(dp(260), rootW - dp(24));
        int availH = Math.max(dp(220), rootH - topH - barH - dp(24));

        if (startMenuPanel != null && startMenuPanel.getLayoutParams() != null) {
            ViewGroup.LayoutParams lp = startMenuPanel.getLayoutParams();
            lp.width = Math.min(dp(440), availW);
            lp.height = Math.min(dp(520), availH);
            startMenuPanel.setLayoutParams(lp);
            startMenuPanel.setTranslationX(0f);
            startMenuPanel.setTranslationY(0f);
        }
        if (quickSettingsPanel != null && quickSettingsPanel.getLayoutParams() != null) {
            ViewGroup.LayoutParams lp = quickSettingsPanel.getLayoutParams();
            lp.width = Math.min(dp(340), availW);
            quickSettingsPanel.setLayoutParams(lp);
            quickSettingsPanel.setTranslationX(0f);
            quickSettingsPanel.setTranslationY(0f);
        }
        if (notificationPanel != null && notificationPanel.getLayoutParams() != null) {
            ViewGroup.LayoutParams lp = notificationPanel.getLayoutParams();
            lp.width = Math.min(dp(360), availW);
            lp.height = Math.min(dp(440), availH);
            notificationPanel.setLayoutParams(lp);
            notificationPanel.setTranslationX(0f);
            notificationPanel.setTranslationY(0f);
        }
        if (aiAssistantPanel != null && aiAssistantPanel.getLayoutParams() != null) {
            ViewGroup.LayoutParams lp = aiAssistantPanel.getLayoutParams();
            lp.width = Math.min(dp(400), availW);
            lp.height = Math.min(dp(540), availH);
            aiAssistantPanel.setLayoutParams(lp);
            aiAssistantPanel.setTranslationX(0f);
            aiAssistantPanel.setTranslationY(0f);
        }
    }

    private void setupFloatingPanelDragging() {
        bindPanelDrag(startMenuPanel.findViewById(R.id.startMenuDragHeader), startMenuPanel);
        bindPanelDrag(quickSettingsPanel.findViewById(R.id.quickSettingsDragHeader), quickSettingsPanel);
        bindPanelDrag(notificationPanel.findViewById(R.id.notificationsDragHeader), notificationPanel);
        if (aiAssistantPanel != null) {
            bindPanelDrag(aiAssistantPanel.findViewById(R.id.aiPanelDragHeader), aiAssistantPanel);
        }
    }

    private void bindPanelDrag(View handle, View panel) {
        if (handle == null || panel == null) return;
        final float[] startRaw = new float[2];
        final float[] startTrans = new float[2];
        handle.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startRaw[0] = event.getRawX();
                    startRaw[1] = event.getRawY();
                    startTrans[0] = panel.getTranslationX();
                    startTrans[1] = panel.getTranslationY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - startRaw[0];
                    float dy = event.getRawY() - startRaw[1];
                    int minTop = topStatusBar != null ? topStatusBar.getBottom() + dp(4) : dp(36);
                    int maxBottom = taskbarContainer != null ? taskbarContainer.getTop() - dp(4) : desktopRoot.getHeight() - dp(56);
                    float nextTx = startTrans[0] + dx;
                    float nextTy = startTrans[1] + dy;

                    float newLeft = panel.getLeft() + nextTx;
                    float newRight = panel.getRight() + nextTx;
                    if (newLeft < dp(8)) nextTx += (dp(8) - newLeft);
                    if (newRight > desktopRoot.getWidth() - dp(8)) nextTx -= (newRight - (desktopRoot.getWidth() - dp(8)));

                    float newTop = panel.getTop() + nextTy;
                    float newBottom = panel.getBottom() + nextTy;
                    if (newTop < minTop) nextTy += (minTop - newTop);
                    if (newBottom > maxBottom) nextTy -= (newBottom - maxBottom);

                    panel.setTranslationX(nextTx);
                    panel.setTranslationY(nextTy);
                    return true;
            }
            return false;
        });
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (taskbarManager != null) taskbarManager.updateResponsiveDensity();
        if (startMenuManager != null) startMenuManager.refresh();
        desktopRoot.post(() -> {
            applyResponsivePanelSizes();
            if (windowManager != null) windowManager.reclampWindowsToContainer();
            renderDesktopItems();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyDisplayAndShellSettings();
        ThemeHelper.applyWallpaper(this, ivWallpaper, config);
        taskbarManager.applyAlignment();
        taskbarManager.updateResponsiveDensity();
        taskbarManager.updateWorkspaceIndicator();
        taskbarManager.refreshTaskbarApps();
        startMenuManager.refresh();
        if (aiAssistantController != null) {
            aiAssistantController.refreshThemeAndConfig();
        }
        if (windowManager != null) {
            windowManager.reapplyAppearanceToOpenWindows();
        }
        taskbarManager.startUpdates();
        desktopItems.clear();
        desktopItems.addAll(config.loadDesktopItems());
        deduplicateDesktopItems();
        applyResponsivePanelSizes();
        renderDesktopItems();
        updateTopStatusBar();
        updateTaskbarAutoHideState();
        widgetHandler.post(widgetTicker);
        HyperDeskNotificationListenerService.addListener(this);
        reconcilePackagesAndRefresh();

        IntentFilter sysFilter = new IntentFilter();
        sysFilter.addAction(Intent.ACTION_BATTERY_CHANGED);
        sysFilter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
        ReceiverCompat.registerProtectedSystemReceiver(this, systemReceiver, sysFilter);

        IntentFilter volFilter = new IntentFilter();
        volFilter.addAction("android.media.VOLUME_CHANGED_ACTION");
        ReceiverCompat.registerExternalReceiver(this, volumeReceiver, volFilter);

        registerNetworkCallback();
    }

    @Override
    protected void onPause() {
        super.onPause();
        taskbarManager.stopUpdates();
        widgetHandler.removeCallbacks(widgetTicker);
        HyperDeskNotificationListenerService.removeListener(this);
        ReceiverCompat.unregisterSafely(this, systemReceiver);
        ReceiverCompat.unregisterSafely(this, volumeReceiver);
        unregisterNetworkCallback();
        config.saveDesktopItems(desktopItems);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ReceiverCompat.unregisterSafely(this, packageReceiver);
        ReceiverCompat.unregisterSafely(this, systemReceiver);
        ReceiverCompat.unregisterSafely(this, volumeReceiver);
        unregisterNetworkCallback();
        if (appManager != null) {
            appManager.unregisterPackageMonitor();
        }
        if (aiAssistantController != null) {
            aiAssistantController.onDestroy();
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_MODERATE && appManager != null) {
            appManager.trimMemory();
        }
    }

    @Override
    public void onNotificationsChanged() {
        runOnUiThread(() -> {
            if (taskbarManager != null) taskbarManager.updateSystemTray();
            updateTopStatusBar();
            refreshNotificationsPanel();
        });
    }

    public void requestSafTree(SafFolderCallback callback) {
        this.activeSafCallback = callback;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        safTreeLauncher.launch(intent);
    }

    public void openWebAppFloating(String title, String url, boolean desktopMode) {
        String safeTitle = (title == null || title.trim().isEmpty()) ? "Web App" : title.trim();
        String safeUrl = (url == null || url.trim().isEmpty()) ? "https://www.google.com" : url.trim();
        View webContent = FloatingWebAppView.create(this, safeUrl, desktopMode);
        windowManager.openWindow("webapp:" + safeUrl, safeTitle, R.drawable.ic_webapp, webContent);
        config.incrementLaunchCount("webapp:" + safeUrl);
    }

    private BuiltInAppFactory.AppHostBridge createAppHostBridge() {
        return new BuiltInAppFactory.AppHostBridge() {
            @Override
            public void openFileInViewer(String viewerKey, String path) {
                launchBuiltInApp(viewerKey, path);
            }
            @Override
            public void openBuiltInApp(String appKey) {
                launchBuiltInApp(appKey, null);
            }
            @Override
            public void openFolderInExplorer(String folderCategory) {
                launchBuiltInApp("file_explorer", folderCategory);
            }
            @Override
            public void openSettingsCategory(String categoryName) {
                Intent i = new Intent(DesktopActivity.this, SettingsActivity.class);
                if (categoryName != null && !categoryName.isEmpty()) {
                    if (categoryName.endsWith(":AI")) {
                        String cat = categoryName.substring(0, categoryName.length() - 3);
                        i.putExtra(SettingsActivity.EXTRA_CATEGORY, cat);
                        i.putExtra(SettingsActivity.EXTRA_FOCUS_AI, true);
                    } else {
                        i.putExtra(SettingsActivity.EXTRA_CATEGORY, categoryName);
                    }
                }
                startActivity(i);
            }
            @Override
            public void openAiWithPrompt(String prompt) {
                openAiAssistantOverlayWithPrompt(prompt, false);
            }
            @Override
            public void refreshDesktop() {
                desktopItems.clear();
                desktopItems.addAll(config.loadDesktopItems());
                deduplicateDesktopItems();
                renderDesktopItems();
            }
            @Override
            public void requestSafFolder(SafFolderCallback cb) {
                requestSafTree(cb);
            }
            @Override
            public void applyWallpaperChanged() {
                ThemeHelper.applyWallpaper(DesktopActivity.this, ivWallpaper, config);
            }
            @Override
            public void openWebAppFloating(String title, String url, boolean desktopMode) {
                DesktopActivity.this.openWebAppFloating(title, url, desktopMode);
            }
            @Override
            public void addWebAppToDesktop(WebAppEntry entry) {
                if (entry == null) return;
                int ws = config.getActiveWorkspace();
                for (DesktopItem existing : desktopItems) {
                    if (existing.workspaceIndex == ws && DesktopItem.TYPE_WEB.equals(existing.type)
                            && entry.url.equalsIgnoreCase(existing.url)) {
                        Toast.makeText(DesktopActivity.this, entry.name + " is already on this Desktop", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }
                int[] cell = findNextFreeCell(ws);
                DesktopItem item = DesktopItem.createWeb(entry.name, entry.url, cell[0], cell[1], ws);
                item.openFloating = entry.openFloating;
                desktopItems.add(item);
                config.saveDesktopItems(desktopItems);
                renderDesktopItems();
            }
            @Override
            public List<WindowInfo> getOpenWindows() {
                return windowManager != null ? windowManager.getWindows() : java.util.Collections.emptyList();
            }
            @Override
            public void focusWindow(WindowInfo win) {
                if (windowManager != null && win != null) windowManager.focusWindow(win);
            }
            @Override
            public void minimizeWindow(WindowInfo win) {
                if (windowManager != null && win != null) windowManager.minimizeWindow(win);
            }
            @Override
            public void closeWindow(WindowInfo win) {
                if (windowManager != null && win != null) windowManager.closeWindow(win);
            }
            @Override
            public void addWindowChangeListener(WindowManager.WindowChangeListener listener) {
                if (windowManager != null) windowManager.addListener(listener);
            }
            @Override
            public void removeWindowChangeListener(WindowManager.WindowChangeListener listener) {
                if (windowManager != null) windowManager.removeListener(listener);
            }
        };
    }

    public void launchBuiltInApp(String key, String initialFilePath) {
        if ("hyperdesk_ai_voice".equals(key)) {
            openAiAssistantOverlayWithPrompt(null, false);
            if (aiAssistantController != null) {
                aiAssistantController.triggerVoiceInput();
            }
            return;
        }
        if ("hyperdesk_ai".equals(key)) {
            if (!config.isFloatingWindowEnabled()) {
                openAiAssistantOverlayWithPrompt(initialFilePath, false);
                config.incrementLaunchCount("builtin:hyperdesk_ai");
                config.recordRecentApp("builtin:hyperdesk_ai");
                if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
                return;
            }
            if (initialFilePath != null && !initialFilePath.isEmpty()) {
                openAiFloatingWindow(initialFilePath);
                return;
            }
        }
        if ("settings".equals(key)) {
            config.recordRecentApp("builtin:settings");
            if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        if ("browser".equals(key) && (!config.isFloatingWindowEnabled() || !config.isWebAppFloatingDefault())) {
            Intent browser = new Intent(this, BrowserActivity.class);
            if (initialFilePath != null && !initialFilePath.isEmpty()) {
                browser.putExtra("url", initialFilePath);
            }
            startActivity(browser);
            config.incrementLaunchCount("builtin:browser");
            config.recordRecentApp("builtin:browser");
            if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
            return;
        }
        if ("file_explorer".equals(key) && initialFilePath != null && !initialFilePath.isEmpty()) {
            for (WindowInfo existing : windowManager.getWindows()) {
                if ("builtin:file_explorer".equals(existing.appKey)) {
                    windowManager.closeWindow(existing);
                    break;
                }
            }
        }
        View content = BuiltInAppFactory.createView(this, key, initialFilePath, createAppHostBridge());
        String title = BuiltInAppFactory.getTitleForKey(key);
        int iconRes = appManager.getBuiltinIconRes(key);
        windowManager.openWindow("builtin:" + key, title, iconRes, content);
        config.incrementLaunchCount("builtin:" + key);
        config.recordRecentApp("builtin:" + key);
        if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
    }

    public void openFilePathInBuiltInOrExternal(String path) {
        if (path == null) return;
        String lower = path.toLowerCase(Locale.US);
        config.addRecentFile(path);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
            launchBuiltInApp("photos", path);
        } else if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".m4a") || lower.endsWith(".ogg")) {
            launchBuiltInApp("music", path);
        } else if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")) {
            launchBuiltInApp("video", path);
        } else if (lower.endsWith(".pdf")) {
            launchBuiltInApp("pdf", path);
        } else if (lower.endsWith(".txt") || lower.endsWith(".md") || lower.endsWith(".json") || lower.endsWith(".xml") || lower.endsWith(".java") || lower.endsWith(".log")) {
            launchBuiltInApp("text_editor", path);
        } else {
            new FileManager(this).openExternalFile(new File(path));
        }
    }

    private void launchAppEntry(AppEntry app) {
        if (app == null) return;
        if (app.isBuiltin) {
            launchBuiltInApp(app.builtinKey, null);
        } else {
            if (app.isExternalPreset) {
                appManager.ensurePresetResolved(app);
                if (!app.isResolvedExternal()) {
                    Toast.makeText(this, getString(R.string.app_not_installed_msg, app.label), Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            final String uniqueKey = app.getUniqueKey();
            Runnable performLaunch = () -> {
                boolean ok = appManager.launchExternalApp(
                        app.packageName,
                        app.activityName,
                        app.isExternalPreset ? uniqueKey : null);
                if (ok) {
                    config.recordRecentApp(uniqueKey);
                    if (taskbarManager != null) taskbarManager.refreshTaskbarApps();
                } else {
                    Toast.makeText(this,
                            app.isExternalPreset
                                    ? getString(R.string.app_not_installed_msg, app.label)
                                    : ("Unable to launch " + app.label),
                            Toast.LENGTH_SHORT).show();
                }
            };
            if (config.isConfirmExternalLaunch()) {
                new AlertDialog.Builder(this)
                        .setTitle(app.label)
                        .setMessage(getString(R.string.settings_confirm_external_msg, app.label))
                        .setPositiveButton(R.string.open, (d, w) -> performLaunch.run())
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            } else {
                performLaunch.run();
            }
        }
    }

    private void launchByUniqueKey(String uniqueKey) {
        if (uniqueKey == null) return;
        if (uniqueKey.startsWith("builtin:")) {
            launchBuiltInApp(uniqueKey.substring("builtin:".length()), null);
            return;
        }
        AppEntry app = appManager.findByKey(uniqueKey);
        if (app == null && uniqueKey.startsWith("preset:")) {
            String pk = uniqueKey.substring("preset:".length());
            app = AppEntry.externalPreset(pk, pk);
        }
        if (app != null) {
            launchAppEntry(app);
        }
    }

    private void setupDesktopInteractions() {
        desktopGridLayer.setOnClickListener(v -> {
            closeAllOverlaysExcept(null);
            if (config.isTaskbarAutoHide() && taskbarContainer != null) {
                taskbarContainer.setVisibility(
                        taskbarContainer.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });
        desktopGridLayer.setOnLongClickListener(v -> {
            if (config.isDesktopContextMenuEnabled()) {
                showDesktopContextMenu(v);
            }
            return true;
        });
        desktopGridLayer.setOnGenericMotionListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                    && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                if (config.isDesktopContextMenuEnabled()) {
                    showDesktopContextMenu(v);
                }
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_SCROLL && windowManager.getActiveWindow() == null) {
                float vScroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
                int c = config.getWorkspaceCount();
                if (c > 1 && Math.abs(vScroll) > 0.1f) {
                    int next = vScroll < 0
                            ? (config.getActiveWorkspace() + 1) % c
                            : (config.getActiveWorkspace() - 1 + c) % c;
                    config.setActiveWorkspace(next);
                    taskbarManager.updateWorkspaceIndicator();
                    updateTopStatusBar();
                    renderDesktopItems();
                    return true;
                }
            }
            return false;
        });
    }

    private void showDesktopContextMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, R.string.menu_new_folder);
        menu.getMenu().add(0, 2, 1, R.string.menu_new_text_doc);
        menu.getMenu().add(0, 3, 2, R.string.menu_new_webapp);
        menu.getMenu().add(0, 4, 3, R.string.menu_add_widget_system);
        menu.getMenu().add(0, 5, 4, R.string.menu_add_widget_note);
        menu.getMenu().add(0, 6, 5, R.string.menu_add_widget_tools);
        menu.getMenu().add(0, 7, 6, R.string.menu_paste_shortcut);
        menu.getMenu().add(0, 8, 7, R.string.menu_refresh_desktop);
        menu.getMenu().add(0, 9, 8, R.string.menu_personalize);
        menu.getMenu().add(0, 10, 9, R.string.menu_system_info);
        menu.getMenu().add(0, 11, 10, R.string.menu_display_settings);
        menu.setOnMenuItemClickListener(item -> {
            int ws = config.getActiveWorkspace();
            int[] free;
            switch (item.getItemId()) {
                case 1:
                    promptCreateFolder(ws);
                    break;
                case 2:
                    launchBuiltInApp("notes", null);
                    break;
                case 3:
                    promptCreateWebAppShortcut(ws);
                    break;
                case 4:
                    free = findNextFreeWidgetBlock(ws, 3, 2);
                    desktopItems.add(DesktopItem.createSystemWidget(free[0], free[1], ws));
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                    break;
                case 5:
                    free = findNextFreeWidgetBlock(ws, 3, 2);
                    desktopItems.add(DesktopItem.createNoteWidget("Tap to write a quick note…", free[0], free[1], ws));
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                    break;
                case 6:
                    free = findNextFreeWidgetBlock(ws, 3, 2);
                    desktopItems.add(DesktopItem.createToolsWidget(free[0], free[1], ws));
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                    break;
                case 7:
                    pasteCopiedDesktopShortcut();
                    break;
                case 8:
                    renderDesktopItems();
                    appManager.loadInstalledAppsAsync(a -> startMenuManager.refresh());
                    break;
                case 9:
                    startActivity(new Intent(this, SettingsActivity.class));
                    break;
                case 10:
                    launchBuiltInApp("system_info", null);
                    break;
                case 11:
                    SystemTrayHelper.openAndroidSettings(this, Settings.ACTION_DISPLAY_SETTINGS);
                    break;
            }
            return true;
        });
        menu.show();
    }

    private void promptCreateWebAppShortcut(int workspace) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(40, 20, 40, 8);
        EditText etName = new EditText(this);
        etName.setHint("Web App Name (e.g. Wikipedia)");
        EditText etUrl = new EditText(this);
        etUrl.setHint("URL (e.g. https://wikipedia.org)");
        form.addView(etName);
        form.addView(etUrl);

        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_new_webapp)
                .setView(form)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String url = etUrl.getText().toString().trim();
                    if (url.isEmpty()) return;
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "https://" + url;
                    }
                    if (name.isEmpty()) name = url;
                    int[] cell = findNextFreeCell(workspace);
                    DesktopItem item = DesktopItem.createWeb(name, url, cell[0], cell[1], workspace);
                    item.openFloating = true;
                    desktopItems.add(item);
                    config.saveDesktopItems(desktopItems);

                    List<WebAppEntry> webApps = config.getWebApps();
                    webApps.add(new WebAppEntry(name, url, true, true));
                    config.saveWebApps(webApps);
                    renderDesktopItems();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void promptCreateFolder(int workspace) {
        EditText input = new EditText(this);
        input.setHint("Folder name");
        new AlertDialog.Builder(this)
                .setTitle("New Desktop Folder")
                .setView(input)
                .setPositiveButton("Create", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) name = "New Folder";
                    int[] cell = findNextFreeCell(workspace);
                    desktopItems.add(DesktopItem.createFolder(name, cell[0], cell[1], workspace));
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pasteCopiedDesktopShortcut() {
        DesktopItem copied = ClipboardHelper.getInstance().getCopiedDesktopItem();
        if (copied == null) {
            Toast.makeText(this, "No desktop shortcut copied", Toast.LENGTH_SHORT).show();
            return;
        }
        int ws = config.getActiveWorkspace();
        int[] cell = findNextFreeCell(ws);
        DesktopItem clone = new DesktopItem();
        clone.type = copied.type;
        clone.title = copied.title + " - Copy";
        clone.packageName = copied.packageName;
        clone.activityName = copied.activityName;
        clone.builtinKey = copied.builtinKey;
        clone.presetKey = copied.presetKey;
        clone.url = copied.url;
        clone.customIconUri = copied.customIconUri;
        clone.gridCol = cell[0];
        clone.gridRow = cell[1];
        clone.workspaceIndex = ws;
        desktopItems.add(clone);
        config.saveDesktopItems(desktopItems);
        renderDesktopItems();
    }

    public void addAppShortcutToDesktop(AppEntry app) {
        if (app == null) return;
        int ws = config.getActiveWorkspace();
        String targetKey = app.getUniqueKey();
        for (DesktopItem existing : desktopItems) {
            if (existing.workspaceIndex == ws && targetKey.equals(existing.getShortcutDedupeKey())) {
                Toast.makeText(this, app.label + " is already on this Desktop", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        int[] cell = findNextFreeCell(ws);
        DesktopItem item;
        if (app.isBuiltin) {
            item = DesktopItem.createBuiltin(app.label, app.builtinKey, cell[0], cell[1], ws);
        } else if (app.isExternalPreset) {
            item = DesktopItem.createPreset(app.label, app.presetKey, cell[0], cell[1], ws);
        } else {
            item = DesktopItem.createApp(app.label, app.packageName, app.activityName, cell[0], cell[1], ws);
        }
        desktopItems.add(item);
        config.saveDesktopItems(desktopItems);
        renderDesktopItems();
    }

    private void deduplicateDesktopItems() {
        Set<String> seenKeys = new HashSet<>();
        boolean changed = false;
        Iterator<DesktopItem> it = desktopItems.iterator();
        while (it.hasNext()) {
            DesktopItem item = it.next();
            String key = item.getShortcutDedupeKey();
            if (key != null && (item.title == null || !item.title.endsWith(" - Copy"))) {
                String scoped = item.workspaceIndex + ":" + key;
                if (seenKeys.contains(scoped)) {
                    it.remove();
                    changed = true;
                } else {
                    seenKeys.add(scoped);
                }
            }
        }
        if (changed) {
            config.saveDesktopItems(desktopItems);
        }
    }

    private int[] computeGridMetrics(int cellW, int cellH) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int padH = desktopGridLayer.getPaddingLeft() + desktopGridLayer.getPaddingRight();
        int padV = desktopGridLayer.getPaddingTop() + desktopGridLayer.getPaddingBottom();
        int gridW = desktopGridLayer.getWidth() > 0 ? (desktopGridLayer.getWidth() - padH) : Math.max(cellW * 3, dm.widthPixels - dp(24));
        int gridH = desktopGridLayer.getHeight() > 0 ? (desktopGridLayer.getHeight() - padV) : Math.max(cellH * 4, dm.heightPixels - dp(120));
        int cols = Math.max(3, gridW / cellW);
        int rows = Math.max(4, gridH / cellH);
        return new int[]{cols, rows, gridW, gridH};
    }

    private boolean[][] buildOccupancyMap(int workspace, int cols, int rows, DesktopItem ignoreItem) {
        boolean[][] occupied = new boolean[cols][rows];
        for (DesktopItem item : desktopItems) {
            if (item.workspaceIndex != workspace || item == ignoreItem) continue;
            int spanC = item.getEffectiveColSpan(cols);
            int spanR = item.getEffectiveRowSpan(rows);
            int startC = Math.max(0, Math.min(cols - spanC, item.gridCol));
            int startR = Math.max(0, Math.min(rows - spanR, item.gridRow));
            markBlock(occupied, startC, startR, spanC, spanR);
        }
        return occupied;
    }

    private boolean isBlockFree(boolean[][] occupied, int col, int row, int spanC, int spanR) {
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

    private void markBlock(boolean[][] occupied, int col, int row, int spanC, int spanR) {
        int cols = occupied.length;
        int rows = occupied[0].length;
        for (int c = Math.max(0, col); c < Math.min(cols, col + spanC); c++) {
            for (int r = Math.max(0, row); r < Math.min(rows, row + spanR); r++) {
                occupied[c][r] = true;
            }
        }
    }

    private int[] findNextFreeCell(int workspace) {
        int cellW = DisplayProfileHelper.getScaledCellWidthPx(this, config);
        int cellH = DisplayProfileHelper.getScaledCellHeightPx(this, config);
        int[] m = computeGridMetrics(cellW, cellH);
        boolean[][] occupied = buildOccupancyMap(workspace, m[0], m[1], null);
        for (int col = 0; col < m[0]; col++) {
            for (int row = 0; row < m[1]; row++) {
                if (!occupied[col][row]) return new int[]{col, row};
            }
        }
        return new int[]{0, 0};
    }

    private int[] findNextFreeWidgetBlock(int workspace, int reqSpanC, int reqSpanR) {
        int cellW = DisplayProfileHelper.getScaledCellWidthPx(this, config);
        int cellH = DisplayProfileHelper.getScaledCellHeightPx(this, config);
        int[] m = computeGridMetrics(cellW, cellH);
        int cols = m[0];
        int rows = m[1];
        int spanC = Math.min(cols, Math.max(2, reqSpanC));
        int spanR = Math.min(rows, Math.max(2, reqSpanR));
        boolean[][] occupied = buildOccupancyMap(workspace, cols, rows, null);

        for (int c = Math.max(0, cols - spanC); c >= 0; c--) {
            for (int r = 0; r <= rows - spanR; r++) {
                if (isBlockFree(occupied, c, r, spanC, spanR)) return new int[]{c, r};
            }
        }
        for (int c = 0; c <= cols - 2; c++) {
            for (int r = 0; r <= rows - 2; r++) {
                if (isBlockFree(occupied, c, r, 2, 2)) return new int[]{c, r};
            }
        }
        return new int[]{0, 0};
    }

    private void resolveWorkspaceGridCollisions(int ws, int cols, int rows) {
        boolean[][] occupied = new boolean[cols][rows];
        boolean adjusted = false;

        // First reserve widgets
        for (DesktopItem item : desktopItems) {
            if (item.workspaceIndex != ws || !item.isWidget()) continue;
            int spanC = item.getEffectiveColSpan(cols);
            int spanR = item.getEffectiveRowSpan(rows);
            int clampedC = Math.max(0, Math.min(cols - spanC, item.gridCol));
            int clampedR = Math.max(0, Math.min(rows - spanR, item.gridRow));
            if (clampedC != item.gridCol || clampedR != item.gridRow) {
                item.gridCol = clampedC;
                item.gridRow = clampedR;
                adjusted = true;
            }
            if (isBlockFree(occupied, item.gridCol, item.gridRow, spanC, spanR)) {
                markBlock(occupied, item.gridCol, item.gridRow, spanC, spanR);
            } else {
                boolean placed = false;
                for (int c = 0; c <= cols - spanC && !placed; c++) {
                    for (int r = 0; r <= rows - spanR; r++) {
                        if (isBlockFree(occupied, c, r, spanC, spanR)) {
                            item.gridCol = c;
                            item.gridRow = r;
                            markBlock(occupied, c, r, spanC, spanR);
                            placed = true;
                            adjusted = true;
                            break;
                        }
                    }
                }
                if (!placed) {
                    markBlock(occupied, item.gridCol, item.gridRow, spanC, spanR);
                }
            }
        }

        // Next place icons/folders/web shortcuts column-major without overlap
        for (DesktopItem item : desktopItems) {
            if (item.workspaceIndex != ws || item.isWidget()) continue;
            int clampedC = Math.max(0, Math.min(cols - 1, item.gridCol));
            int clampedR = Math.max(0, Math.min(rows - 1, item.gridRow));
            if (clampedC != item.gridCol || clampedR != item.gridRow) {
                item.gridCol = clampedC;
                item.gridRow = clampedR;
                adjusted = true;
            }
            if (!occupied[item.gridCol][item.gridRow]) {
                occupied[item.gridCol][item.gridRow] = true;
            } else {
                boolean placed = false;
                for (int c = 0; c < cols && !placed; c++) {
                    for (int r = 0; r < rows; r++) {
                        if (!occupied[c][r]) {
                            item.gridCol = c;
                            item.gridRow = r;
                            occupied[c][r] = true;
                            placed = true;
                            adjusted = true;
                            break;
                        }
                    }
                }
            }
        }

        if (adjusted) {
            config.saveDesktopItems(desktopItems);
        }
    }

    private void autoArrangeWorkspaceItems(int ws, int cols, int rows, boolean showWidgets) {
        boolean[][] occupied = new boolean[cols][rows];
        boolean changed = false;
        if (showWidgets) {
            for (DesktopItem item : desktopItems) {
                if (item.workspaceIndex != ws || !item.isWidget()) continue;
                int spanC = item.getEffectiveColSpan(cols);
                int spanR = item.getEffectiveRowSpan(rows);
                int c = Math.max(0, Math.min(cols - spanC, item.gridCol));
                int r = Math.max(0, Math.min(rows - spanR, item.gridRow));
                if (c != item.gridCol || r != item.gridRow) {
                    item.gridCol = c;
                    item.gridRow = r;
                    changed = true;
                }
                markBlock(occupied, c, r, spanC, spanR);
            }
        }
        for (DesktopItem item : desktopItems) {
            if (item.workspaceIndex != ws || item.isWidget()) continue;
            boolean placed = false;
            for (int c = 0; c < cols && !placed; c++) {
                for (int r = 0; r < rows; r++) {
                    if (!occupied[c][r]) {
                        if (item.gridCol != c || item.gridRow != r) {
                            item.gridCol = c;
                            item.gridRow = r;
                            changed = true;
                        }
                        occupied[c][r] = true;
                        placed = true;
                        break;
                    }
                }
            }
        }
        if (changed) {
            config.saveDesktopItems(desktopItems);
        }
    }

    private void renderDesktopItems() {
        if (desktopGridLayer == null) return;
        desktopGridLayer.removeAllViews();
        int ws = config.getActiveWorkspace();
        int cellW = DisplayProfileHelper.getScaledCellWidthPx(this, config);
        int cellH = DisplayProfileHelper.getScaledCellHeightPx(this, config);
        int iconPx = DisplayProfileHelper.getScaledIconSizePx(this, config);
        float labelSp = DisplayProfileHelper.getScaledLabelSp(this, config);

        int[] gridMetrics = computeGridMetrics(cellW, cellH);
        int cols = gridMetrics[0];
        int rows = gridMetrics[1];
        boolean showIcons = config.isShowDesktopIcons();
        boolean showWidgets = config.isShowDesktopWidgets();
        boolean showLabels = config.isShowDesktopLabels();

        if (config.isAutoArrangeDesktop()) {
            autoArrangeWorkspaceItems(ws, cols, rows, showWidgets);
        } else {
            resolveWorkspaceGridCollisions(ws, cols, rows);
        }

        for (DesktopItem item : desktopItems) {
            if (item.workspaceIndex != ws) continue;
            if (item.isWidget()) {
                if (!showWidgets) continue;
                if (DesktopItem.TYPE_WIDGET_SYSTEM.equals(item.type)) {
                    View widgetView = LayoutInflater.from(this).inflate(R.layout.item_widget_system, desktopGridLayer, false);
                    placeWidgetOnGrid(widgetView, item, cellW, cellH, cols, rows);
                    desktopGridLayer.addView(widgetView);
                    continue;
                }
                if (DesktopItem.TYPE_WIDGET_NOTE.equals(item.type)) {
                    View noteView = LayoutInflater.from(this).inflate(R.layout.item_widget_note, desktopGridLayer, false);
                    TextView tvNote = noteView.findViewById(R.id.tvStickyNoteContent);
                    tvNote.setText(item.noteText != null && !item.noteText.isEmpty() ? item.noteText : "Tap to edit note…");
                    placeWidgetOnGrid(noteView, item, cellW, cellH, cols, rows);
                    noteView.setOnClickListener(v -> promptEditStickyNote(item, tvNote));
                    desktopGridLayer.addView(noteView);
                    continue;
                }
                if (DesktopItem.TYPE_WIDGET_TOOLS.equals(item.type)) {
                    View toolsView = LayoutInflater.from(this).inflate(R.layout.item_widget_tools, desktopGridLayer, false);
                    toolsView.findViewById(R.id.btnWidgetFiles).setOnClickListener(v -> launchBuiltInApp("file_explorer", null));
                    toolsView.findViewById(R.id.btnWidgetBrowser).setOnClickListener(v -> launchBuiltInApp("browser", null));
                    toolsView.findViewById(R.id.btnWidgetSettings).setOnClickListener(v -> launchBuiltInApp("settings", null));
                    toolsView.findViewById(R.id.btnWidgetSearch).setOnClickListener(v -> openStartSearch());
                    placeWidgetOnGrid(toolsView, item, cellW, cellH, cols, rows);
                    desktopGridLayer.addView(toolsView);
                    continue;
                }
            }

            if (!showIcons) continue;

            View iconView = LayoutInflater.from(this).inflate(R.layout.item_desktop_icon, desktopGridLayer, false);
            ImageView iv = iconView.findViewById(R.id.ivDesktopIcon);
            TextView tvLabel = iconView.findViewById(R.id.tvDesktopLabel);
            TextView tvBadge = iconView.findViewById(R.id.tvDesktopBadge);

            ViewGroup.LayoutParams ivLp = iv.getLayoutParams();
            ivLp.width = iconPx;
            ivLp.height = iconPx;
            iv.setLayoutParams(ivLp);

            if ((item.title == null || item.title.trim().isEmpty()) && DesktopItem.TYPE_APP.equals(item.type)) {
                AppEntry found = appManager.findByKey(item.packageName + "/" + item.activityName);
                tvLabel.setText(found != null ? found.label : item.packageName);
            } else {
                tvLabel.setText(item.title);
            }
            tvLabel.setTextSize(labelSp);
            tvLabel.setVisibility(showLabels ? View.VISIBLE : View.GONE);
            bindDesktopItemIcon(iv, tvBadge, item);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(cellW, cellH);
            lp.leftMargin = item.gridCol * cellW;
            lp.topMargin = item.gridRow * cellH;
            iconView.setLayoutParams(lp);

            bindDraggableGridItem(iconView, item, cellW, cellH, cols, rows);
            iconView.setOnClickListener(v -> {
                closeAllOverlaysExcept(null);
                selectedDesktopItem = item;
                openDesktopItem(item);
            });
            iconView.setOnLongClickListener(v -> {
                if (!config.isDesktopContextMenuEnabled()) return true;
                selectedDesktopItem = item;
                showShortcutContextMenu(v, item);
                return true;
            });
            iconView.setOnGenericMotionListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                        && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                    if (config.isDesktopContextMenuEnabled()) {
                        selectedDesktopItem = item;
                        showShortcutContextMenu(v, item);
                    }
                    return true;
                }
                return false;
            });

            desktopGridLayer.addView(iconView);
        }
        refreshSystemWidgets();
    }

    private void placeWidgetOnGrid(View widgetView, DesktopItem item, int cellW, int cellH, int cols, int rows) {
        int spanC = item.getEffectiveColSpan(cols);
        int spanR = item.getEffectiveRowSpan(rows);
        int widgetW = Math.max(dp(168), spanC * cellW - dp(8));
        int maxWidgetH = Math.max(dp(120), spanR * cellH - dp(8));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                widgetW, DesktopItem.TYPE_WIDGET_NOTE.equals(item.type) ? maxWidgetH : ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = item.gridCol * cellW + dp(4);
        lp.topMargin = item.gridRow * cellH + dp(4);
        widgetView.setLayoutParams(lp);

        bindDraggableGridItem(widgetView, item, cellW, cellH, cols, rows);
        widgetView.setOnLongClickListener(v -> {
            showShortcutContextMenu(v, item);
            return true;
        });
        widgetView.setOnGenericMotionListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                    && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                showShortcutContextMenu(v, item);
                return true;
            }
            return false;
        });
    }

    private void promptEditStickyNote(DesktopItem item, TextView tvTarget) {
        EditText input = new EditText(this);
        input.setMinLines(4);
        input.setText(item.noteText != null ? item.noteText : "");
        new AlertDialog.Builder(this)
                .setTitle("Sticky Note Widget")
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    item.noteText = input.getText().toString();
                    tvTarget.setText(item.noteText.isEmpty() ? "Tap to edit note…" : item.noteText);
                    config.saveDesktopItems(desktopItems);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void bindDesktopItemIcon(ImageView iv, TextView tvBadge, DesktopItem item) {
        if (iv == null || item == null) return;
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAdjustViewBounds(true);
        iv.setTag(R.id.art_icon_tag, null);

        if (tvBadge != null) {
            tvBadge.setVisibility(View.GONE);
        }
        if (item.customIconUri != null && !item.customIconUri.isEmpty()) {
            Bitmap bmp = IconCache.loadBitmapFromUri(this, item.customIconUri, 256);
            if (bmp != null) {
                iv.setImageBitmap(bmp);
                return;
            }
        }
        if (DesktopItem.TYPE_FOLDER.equals(item.type)) {
            iv.setImageResource(R.drawable.ic_folder);
        } else if (DesktopItem.TYPE_WEB.equals(item.type)) {
            iv.setImageResource(R.drawable.ic_webapp);
        } else if (DesktopItem.TYPE_BUILTIN.equals(item.type)) {
            iv.setImageResource(appManager.getBuiltinIconRes(item.builtinKey));
        } else if (DesktopItem.TYPE_PRESET.equals(item.type)) {
            String key = "preset:" + item.presetKey;
            appManager.bindIconByKey(iv, key);
            AppEntry preset = appManager.findByKey(key);
            if (tvBadge != null && config.isNotifBadgeEnabled()
                    && preset != null && preset.isResolvedExternal()) {
                int count = HyperDeskNotificationListenerService.getBadgeCount(preset.packageName);
                if (count > 0) {
                    tvBadge.setVisibility(View.VISIBLE);
                    tvBadge.setText(String.valueOf(count));
                }
            }
        } else {
            AppEntry app = appManager.findByKey(item.packageName + "/" + item.activityName);
            if (app == null) {
                app = new AppEntry(item.title, item.packageName, item.activityName);
            }
            appManager.bindAppIcon(iv, app);
            if (tvBadge != null && config.isNotifBadgeEnabled()) {
                int count = HyperDeskNotificationListenerService.getBadgeCount(item.packageName);
                if (count > 0) {
                    tvBadge.setVisibility(View.VISIBLE);
                    tvBadge.setText(String.valueOf(count));
                }
            }
        }
    }

    private void bindDraggableGridItem(View view, DesktopItem item, int cellW, int cellH, int cols, int rows) {
        final float[] downPos = new float[2];
        final int[] startMargin = new int[2];
        final boolean[] dragging = new boolean[]{false};
        int spanC = item.getEffectiveColSpan(cols);
        int spanR = item.getEffectiveRowSpan(rows);

        view.setOnTouchListener((v, event) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) v.getLayoutParams();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downPos[0] = event.getRawX();
                    downPos[1] = event.getRawY();
                    startMargin[0] = lp.leftMargin;
                    startMargin[1] = lp.topMargin;
                    dragging[0] = false;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - downPos[0];
                    float dy = event.getRawY() - downPos[1];
                    if (Math.abs(dx) > 18 || Math.abs(dy) > 18) {
                        dragging[0] = true;
                        int gridInnerW = Math.max(cellW, desktopGridLayer.getWidth()
                                - desktopGridLayer.getPaddingLeft() - desktopGridLayer.getPaddingRight());
                        int gridInnerH = Math.max(cellH, desktopGridLayer.getHeight()
                                - desktopGridLayer.getPaddingTop() - desktopGridLayer.getPaddingBottom());
                        int viewW = v.getWidth() > 0 ? v.getWidth() : cellW * spanC;
                        int viewH = v.getHeight() > 0 ? v.getHeight() : cellH * spanR;
                        int maxLeft = Math.max(0, gridInnerW - viewW);
                        int maxTop = Math.max(0, gridInnerH - viewH);
                        lp.leftMargin = Math.max(0, Math.min(maxLeft, startMargin[0] + (int) dx));
                        lp.topMargin = Math.max(0, Math.min(maxTop, startMargin[1] + (int) dy));
                        v.setLayoutParams(lp);
                        return true;
                    }
                    return false;
                case MotionEvent.ACTION_UP:
                    if (dragging[0]) {
                        int maxCol = Math.max(0, cols - spanC);
                        int maxRow = Math.max(0, rows - spanR);
                        int targetCol = Math.max(0, Math.min(maxCol, Math.round(lp.leftMargin / (float) cellW)));
                        int targetRow = Math.max(0, Math.min(maxRow, Math.round(lp.topMargin / (float) cellH)));

                        int ws = item.workspaceIndex;
                        boolean[][] occupied = buildOccupancyMap(ws, cols, rows, item);
                        if (isBlockFree(occupied, targetCol, targetRow, spanC, spanR)) {
                            item.gridCol = targetCol;
                            item.gridRow = targetRow;
                        } else if (!item.isWidget()) {
                            // Swap if dropped onto another 1x1 shortcut, otherwise snap to nearest free cell
                            DesktopItem occupant = findShortcutAt(ws, targetCol, targetRow, item);
                            if (occupant != null && !occupant.isWidget()) {
                                occupant.gridCol = item.gridCol;
                                occupant.gridRow = item.gridRow;
                                item.gridCol = targetCol;
                                item.gridRow = targetRow;
                            } else {
                                int[] free = findNearestFreeCell(occupied, targetCol, targetRow, spanC, spanR);
                                item.gridCol = free[0];
                                item.gridRow = free[1];
                            }
                        } else {
                            int[] free = findNearestFreeCell(occupied, targetCol, targetRow, spanC, spanR);
                            item.gridCol = free[0];
                            item.gridRow = free[1];
                        }
                        config.saveDesktopItems(desktopItems);
                        renderDesktopItems();
                        return true;
                    }
                    return false;
            }
            return false;
        });
    }

    private DesktopItem findShortcutAt(int ws, int col, int row, DesktopItem exclude) {
        for (DesktopItem d : desktopItems) {
            if (d.workspaceIndex == ws && d != exclude && !d.isWidget()
                    && d.gridCol == col && d.gridRow == row) {
                return d;
            }
        }
        return null;
    }

    private int[] findNearestFreeCell(boolean[][] occupied, int targetCol, int targetRow, int spanC, int spanR) {
        int cols = occupied.length;
        int rows = occupied[0].length;
        int bestC = Math.max(0, Math.min(cols - spanC, targetCol));
        int bestR = Math.max(0, Math.min(rows - spanR, targetRow));
        int bestDist = Integer.MAX_VALUE;
        for (int c = 0; c <= cols - spanC; c++) {
            for (int r = 0; r <= rows - spanR; r++) {
                if (isBlockFree(occupied, c, r, spanC, spanR)) {
                    int dist = Math.abs(c - targetCol) + Math.abs(r - targetRow);
                    if (dist < bestDist) {
                        bestDist = dist;
                        bestC = c;
                        bestR = r;
                    }
                }
            }
        }
        return new int[]{bestC, bestR};
    }

    private void openDesktopItem(DesktopItem item) {
        if (DesktopItem.TYPE_BUILTIN.equals(item.type)) {
            launchBuiltInApp(item.builtinKey, null);
        } else if (DesktopItem.TYPE_PRESET.equals(item.type)) {
            launchByUniqueKey("preset:" + item.presetKey);
        } else if (DesktopItem.TYPE_APP.equals(item.type)) {
            if (config.isConfirmExternalLaunch()) {
                new AlertDialog.Builder(this)
                        .setTitle(item.title)
                        .setMessage(getString(R.string.settings_confirm_external_msg, item.title))
                        .setPositiveButton(R.string.open, (d, w) -> appManager.launchExternalApp(item.packageName, item.activityName))
                        .setNegativeButton(R.string.cancel, null)
                        .show();
            } else {
                appManager.launchExternalApp(item.packageName, item.activityName);
            }
        } else if (DesktopItem.TYPE_WEB.equals(item.type)) {
            if (item.openFloating && config.isWebAppFloatingDefault()) {
                openWebAppFloating(item.title, item.url, true);
            } else {
                Intent browser = new Intent(this, BrowserActivity.class);
                browser.putExtra("url", item.url);
                startActivity(browser);
            }
        } else if (DesktopItem.TYPE_FOLDER.equals(item.type)) {
            openFolderDialog(item);
        }
    }

    private void openFolderDialog(DesktopItem folder) {
        LinearLayout listLayout = new LinearLayout(this);
        listLayout.setOrientation(LinearLayout.VERTICAL);
        listLayout.setPadding(32, 24, 32, 12);

        if (folder.children.isEmpty()) {
            TextView tv = new TextView(this);
            tv.setText("Folder is empty. Tap 'Add App' below to place shortcuts inside.");
            listLayout.addView(tv);
        } else {
            for (DesktopItem child : folder.children) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(12, 14, 12, 14);

                ImageView ivChild = new ImageView(this);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(30), dp(30));
                ivLp.setMarginEnd(dp(12));
                ivChild.setLayoutParams(ivLp);
                ivChild.setScaleType(ImageView.ScaleType.FIT_CENTER);
                ivChild.setAdjustViewBounds(true);
                bindDesktopItemIcon(ivChild, null, child);
                row.addView(ivChild);

                TextView tvTitle = new TextView(this);
                tvTitle.setText(child.title);
                tvTitle.setTextSize(15f);
                tvTitle.setTextColor(getResources().getColor(R.color.art_text_primary));
                row.addView(tvTitle);

                row.setOnClickListener(v -> openDesktopItem(child));
                listLayout.addView(row);
            }
        }

        new AlertDialog.Builder(this)
                .setTitle(folder.title)
                .setView(listLayout)
                .setPositiveButton("Add App", (d, w) -> showPickAppIntoFolderDialog(folder))
                .setNegativeButton("Close", null)
                .show();
    }

    private void showPickAppIntoFolderDialog(DesktopItem folder) {
        List<AppEntry> apps = appManager.getCachedApps();
        ArrayAdapter<AppEntry> pickerAdapter = new ArrayAdapter<AppEntry>(this, android.R.layout.simple_list_item_1, apps) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                LinearLayout row;
                ImageView iv;
                TextView tv;
                if (convertView instanceof LinearLayout && convertView.getTag() instanceof TextView) {
                    row = (LinearLayout) convertView;
                    iv = (ImageView) row.getChildAt(0);
                    tv = (TextView) row.getTag();
                } else {
                    row = new LinearLayout(getContext());
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(18), dp(10), dp(18), dp(10));

                    iv = new ImageView(getContext());
                    LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(32), dp(32));
                    ivLp.setMarginEnd(dp(14));
                    iv.setLayoutParams(ivLp);
                    iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    iv.setAdjustViewBounds(true);
                    row.addView(iv);

                    tv = new TextView(getContext());
                    tv.setTextSize(15f);
                    tv.setTextColor(getResources().getColor(R.color.art_text_primary));
                    row.addView(tv);
                    row.setTag(tv);
                }
                AppEntry item = getItem(position);
                if (item != null) {
                    tv.setText(item.label);
                    appManager.bindAppIcon(iv, item);
                }
                return row;
            }
        };

        new AlertDialog.Builder(this)
                .setTitle("Add App to " + folder.title)
                .setAdapter(pickerAdapter, (d, which) -> {
                    AppEntry picked = apps.get(which);
                    DesktopItem child;
                    if (picked.isBuiltin) {
                        child = DesktopItem.createBuiltin(picked.label, picked.builtinKey, 0, 0, folder.workspaceIndex);
                    } else if (picked.isExternalPreset) {
                        child = DesktopItem.createPreset(picked.label, picked.presetKey, 0, 0, folder.workspaceIndex);
                    } else {
                        child = DesktopItem.createApp(picked.label, picked.packageName, picked.activityName, 0, 0, folder.workspaceIndex);
                    }
                    folder.children.add(child);
                    config.saveDesktopItems(desktopItems);
                    openFolderDialog(folder);
                })
                .show();
    }

    private void showShortcutContextMenu(View anchor, DesktopItem item) {
        AppEntry resolvedPreset = DesktopItem.TYPE_PRESET.equals(item.type)
                ? appManager.findByKey("preset:" + item.presetKey)
                : null;
        if (resolvedPreset != null) {
            appManager.ensurePresetResolved(resolvedPreset);
        }
        String externalPkg = DesktopItem.TYPE_APP.equals(item.type)
                ? item.packageName
                : (resolvedPreset != null && resolvedPreset.isResolvedExternal() ? resolvedPreset.packageName : "");

        PopupMenu menu = new PopupMenu(this, anchor);
        if (item.isWidget()) {
            menu.getMenu().add(0, 10, 0, "Resize Widget…");
            if (DesktopItem.TYPE_WIDGET_NOTE.equals(item.type)) {
                menu.getMenu().add(0, 11, 1, "Edit Note");
            }
            menu.getMenu().add(0, 5, 2, "Remove Widget");
        } else {
            menu.getMenu().add(0, 1, 0, R.string.open);
            if (DesktopItem.TYPE_WEB.equals(item.type)) {
                menu.getMenu().add(0, 8, 1, "Open in Full Browser");
            }
            menu.getMenu().add(0, 2, 2, R.string.rename);
            menu.getMenu().add(0, 3, 3, "Copy Shortcut (Ctrl+C)");
            menu.getMenu().add(0, 4, 4, "Change Icon");
            if (item.customIconUri != null && !item.customIconUri.isEmpty()) {
                menu.getMenu().add(0, 9, 5, "Reset Default Icon");
            }
            menu.getMenu().add(0, 5, 6, R.string.move_to_recycle_bin);
            if (externalPkg != null && !externalPkg.isEmpty()) {
                menu.getMenu().add(0, 6, 7, "App Info");
                menu.getMenu().add(0, 7, 8, "Uninstall App");
            }
        }
        menu.setOnMenuItemClickListener(mi -> {
            switch (mi.getItemId()) {
                case 1:
                    openDesktopItem(item);
                    break;
                case 2:
                    promptRenameDesktopItem(item);
                    break;
                case 3:
                    ClipboardHelper.getInstance().setCopiedDesktopItem(item);
                    Toast.makeText(this, "Copied " + item.title, Toast.LENGTH_SHORT).show();
                    break;
                case 4:
                    pendingCustomIconDesktopItem = item;
                    pendingCustomIconApp = null;
                    iconPickerLauncher.launch("image/*");
                    break;
                case 5:
                    if (!item.isWidget()) {
                        RecycleBinManager.moveDesktopItemToTrash(this, item);
                    }
                    desktopItems.remove(item);
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                    break;
                case 6:
                    if (externalPkg != null && !externalPkg.isEmpty()) {
                        appManager.openAppInfo(externalPkg);
                    }
                    break;
                case 7:
                    if (externalPkg != null && !externalPkg.isEmpty()) {
                        appManager.uninstallApp(externalPkg);
                    }
                    break;
                case 8:
                    Intent browser = new Intent(this, BrowserActivity.class);
                    browser.putExtra("url", item.url);
                    startActivity(browser);
                    break;
                case 9:
                    item.customIconUri = "";
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                    break;
                case 10:
                    promptResizeWidget(item);
                    break;
                case 11:
                    renderDesktopItems();
                    break;
            }
            return true;
        });
        menu.show();
    }

    private void promptResizeWidget(DesktopItem widget) {
        String[] labels = new String[]{"Compact (2x2)", "Standard (3x2)", "Wide (4x2)", "Tall (3x3)"};
        int[][] spans = new int[][]{{2, 2}, {3, 2}, {4, 2}, {3, 3}};
        new AlertDialog.Builder(this)
                .setTitle("Resize " + widget.title)
                .setItems(labels, (d, which) -> {
                    widget.spanCols = spans[which][0];
                    widget.spanRows = spans[which][1];
                    config.saveDesktopItems(desktopItems);
                    renderDesktopItems();
                })
                .show();
    }

    private void promptRenameDesktopItem(DesktopItem item) {
        EditText input = new EditText(this);
        input.setText(item.title);
        new AlertDialog.Builder(this)
                .setTitle("Rename Shortcut")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        item.title = name;
                        config.saveDesktopItems(desktopItems);
                        renderDesktopItems();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void refreshSystemWidgets() {
        for (int i = 0; i < desktopGridLayer.getChildCount(); i++) {
            View child = desktopGridLayer.getChildAt(i);
            TextView tvClock = child.findViewById(R.id.tvWidgetClock);
            if (tvClock != null) {
                TextView tvDate = child.findViewById(R.id.tvWidgetDate);
                TextView tvRam = child.findViewById(R.id.tvWidgetRam);
                ProgressBar pbRam = child.findViewById(R.id.pbWidgetRam);
                TextView tvStorage = child.findViewById(R.id.tvWidgetStorage);
                TextView tvBattery = child.findViewById(R.id.tvWidgetBattery);
                TextView tvDevice = child.findViewById(R.id.tvWidgetDevice);
                Date now = new Date();
                tvClock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
                tvDate.setText(new SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(now));
                tvRam.setText(SystemTrayHelper.getRamSummary(this));
                if (pbRam != null) {
                    pbRam.setProgress(SystemTrayHelper.getRamUsagePercent(this));
                }
                tvStorage.setText(SystemTrayHelper.getStorageSummary());
                int bat = SystemTrayHelper.getBatteryLevel(this);
                boolean chg = SystemTrayHelper.isBatteryCharging(this);
                tvBattery.setText(chg ? (bat + "%+") : (bat + "%"));
                if (tvDevice != null) {
                    tvDevice.setText(Build.MANUFACTURER + " " + Build.MODEL);
                }
            }
        }
    }

    private void setupQuickSettingsControls() {
        View btnClose = quickSettingsPanel.findViewById(R.id.btnCloseQuickSettings);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> hideOverlayAnimated(quickSettingsPanel));
        }

        View tileWifi = quickSettingsPanel.findViewById(R.id.tileWifi);
        View tileBt = quickSettingsPanel.findViewById(R.id.tileBluetooth);
        View tileTheme = quickSettingsPanel.findViewById(R.id.tileThemeMode);
        View tileLowRam = quickSettingsPanel.findViewById(R.id.tileLowRam);
        SeekBar sbBrightness = quickSettingsPanel.findViewById(R.id.sbBrightness);
        SeekBar sbVolume = quickSettingsPanel.findViewById(R.id.sbVolume);
        Button btnAndroidSettings = quickSettingsPanel.findViewById(R.id.btnQuickAndroidSettings);

        tileWifi.setOnClickListener(v -> SystemTrayHelper.toggleOrOpenWifi(this));
        tileBt.setOnClickListener(v -> SystemTrayHelper.openBluetoothSettings(this));
        tileTheme.setOnClickListener(v -> {
            int next = (config.getThemeMode() == 2) ? 1 : 2;
            config.setThemeMode(next);
            ThemeHelper.applyNightMode(config);
            recreate();
        });
        tileLowRam.setOnClickListener(v -> {
            boolean next = !config.isLowRamMode(this);
            config.setLowRamMode(next);
            if (next) appManager.trimMemory();
            refreshQuickSettingsPanel();
            Toast.makeText(this, "Low RAM Mode: " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        });

        sbBrightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) SystemTrayHelper.setScreenBrightness(DesktopActivity.this, progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(DesktopActivity.this)) {
                    SystemTrayHelper.requestWriteSettingsPermission(DesktopActivity.this);
                }
            }
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        sbVolume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) SystemTrayHelper.setVolumePercent(DesktopActivity.this, progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnAndroidSettings.setOnClickListener(v -> {
            closeAllOverlaysExcept(null);
            SystemTrayHelper.openAndroidSettings(this, Settings.ACTION_SETTINGS);
        });
    }

    private void refreshQuickSettingsPanel() {
        TextView tvWifi = quickSettingsPanel.findViewById(R.id.tvTileWifiStatus);
        TextView tvBt = quickSettingsPanel.findViewById(R.id.tvTileBtStatus);
        TextView tvTheme = quickSettingsPanel.findViewById(R.id.tvTileTheme);
        TextView tvLowRam = quickSettingsPanel.findViewById(R.id.tvTileLowRam);
        TextView tvBat = quickSettingsPanel.findViewById(R.id.tvQuickBatteryDetail);
        SeekBar sbBrightness = quickSettingsPanel.findViewById(R.id.sbBrightness);
        SeekBar sbVolume = quickSettingsPanel.findViewById(R.id.sbVolume);

        tvWifi.setText(SystemTrayHelper.isWifiConnected(this) ? "Connected" : "Tap to configure");
        tvBt.setText(SystemTrayHelper.isBluetoothEnabled(this) ? "Enabled" : "Tap for settings");
        tvTheme.setText(config.getThemeMode() == 2 ? "Dark Mode: ON" : "Light Mode: ON");
        tvLowRam.setText(config.isLowRamMode(this) ? "Low RAM: ON" : "Low RAM: OFF");
        tvBat.setText("Battery: " + SystemTrayHelper.getBatteryLevel(this) + "%"
                + (SystemTrayHelper.isBatteryCharging(this) ? " (Charging)" : ""));
        sbBrightness.setProgress(SystemTrayHelper.getScreenBrightness(this));
        sbVolume.setProgress(SystemTrayHelper.getVolumePercent(this));
    }

    private void setupNotificationsPanel() {
        rvNotifications = notificationPanel.findViewById(R.id.rvNotifications);
        tvNotificationsEmpty = notificationPanel.findViewById(R.id.tvNotificationsEmpty);
        notificationAdapter = new NotificationAdapter();
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        rvNotifications.setAdapter(notificationAdapter);

        View btnClose = notificationPanel.findViewById(R.id.btnCloseNotifications);
        if (btnClose != null) {
            btnClose.setOnClickListener(v -> hideOverlayAnimated(notificationPanel));
        }

        View btnSummarizeAi = notificationPanel.findViewById(R.id.btnSummarizeNotificationsAi);
        if (btnSummarizeAi != null) {
            btnSummarizeAi.setOnClickListener(v -> {
                List<NotificationEntry> list = HyperDeskNotificationListenerService.getNotifications();
                boolean en = "en".equalsIgnoreCase(config.getAiLanguage());
                if (list.isEmpty()) {
                    Toast.makeText(this,
                            en ? "No notifications to summarize right now." : "Belum ada notifikasi untuk diringkas.",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                StringBuilder sb = new StringBuilder(en
                        ? "Please summarize and prioritize my current Android notifications:\n"
                        : "Tolong ringkas dan prioritaskan daftar notifikasi Android saya berikut ini:\n");
                int cap = Math.min(8, list.size());
                for (int i = 0; i < cap; i++) {
                    NotificationEntry n = list.get(i);
                    sb.append("- ").append(n.appName).append(": ").append(n.title);
                    if (n.body != null && !n.body.trim().isEmpty()) {
                        sb.append(" — ").append(n.body.trim());
                    }
                    sb.append("\n");
                }
                openAiAssistantOverlayWithPrompt(sb.toString().trim(), false);
            });
        }

        notificationPanel.findViewById(R.id.btnClearNotifications).setOnClickListener(v -> {
            HyperDeskNotificationListenerService.clearAllNotifications();
            refreshNotificationsPanel();
            updateTopStatusBar();
            if (taskbarManager != null) taskbarManager.updateSystemTray();
        });
        notificationPanel.findViewById(R.id.btnEnableNotificationAccess).setOnClickListener(v -> {
            SystemTrayHelper.openAndroidSettings(this, "android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        });
    }

    private void refreshNotificationsPanel() {
        List<NotificationEntry> list = HyperDeskNotificationListenerService.getNotifications();
        notificationAdapter.submit(list);
        tvNotificationsEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void renderWorkspaceBar() {
        workspaceBar.removeAllViews();
        int count = config.getWorkspaceCount();
        int active = config.getActiveWorkspace();
        for (int i = 0; i < count; i++) {
            final int idx = i;
            Button btn = new Button(this);
            btn.setText(config.getWorkspaceName(i));
            btn.setAllCaps(false);
            btn.setTextSize(12f);
            btn.setBackgroundResource(i == active ? R.drawable.bg_button_primary : R.drawable.bg_button_subtle);
            btn.setTextColor(i == active ? 0xFFFFFFFF : getResources().getColor(R.color.art_text_primary));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
            lp.setMarginEnd(dp(8));
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> {
                config.setActiveWorkspace(idx);
                hideOverlayAnimated(workspaceBar);
                taskbarManager.updateWorkspaceIndicator();
                updateTopStatusBar();
                renderDesktopItems();
            });
            btn.setOnLongClickListener(v -> {
                showWorkspaceOptionsDialog(idx, count);
                return true;
            });
            workspaceBar.addView(btn);
        }
        Button addBtn = new Button(this);
        addBtn.setText("+ New Desktop");
        addBtn.setAllCaps(false);
        addBtn.setTextSize(12f);
        addBtn.setBackgroundResource(R.drawable.bg_button_subtle);
        addBtn.setTextColor(getResources().getColor(R.color.art_text_primary));
        addBtn.setOnClickListener(v -> {
            config.setWorkspaceCount(count + 1);
            config.setActiveWorkspace(count);
            taskbarManager.updateWorkspaceIndicator();
            updateTopStatusBar();
            renderWorkspaceBar();
            renderDesktopItems();
        });
        workspaceBar.addView(addBtn);
    }

    private void showWorkspaceOptionsDialog(int idx, int count) {
        String[] actions = count > 1
                ? new String[]{"Rename Workspace", "Delete Workspace"}
                : new String[]{"Rename Workspace"};
        new AlertDialog.Builder(this)
                .setTitle(config.getWorkspaceName(idx))
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        EditText input = new EditText(this);
                        input.setText(config.getWorkspaceName(idx));
                        new AlertDialog.Builder(this)
                                .setTitle("Rename Workspace")
                                .setView(input)
                                .setPositiveButton(R.string.save, (d2, w2) -> {
                                    config.setWorkspaceName(idx, input.getText().toString().trim());
                                    renderWorkspaceBar();
                                })
                                .setNegativeButton(R.string.cancel, null)
                                .show();
                    } else if (which == 1 && count > 1) {
                        for (DesktopItem item : desktopItems) {
                            if (item.workspaceIndex == idx) item.workspaceIndex = 0;
                            else if (item.workspaceIndex > idx) item.workspaceIndex--;
                        }
                        config.saveDesktopItems(desktopItems);
                        config.setWorkspaceCount(count - 1);
                        config.setActiveWorkspace(Math.max(0, Math.min(config.getActiveWorkspace(), count - 2)));
                        taskbarManager.updateWorkspaceIndicator();
                        updateTopStatusBar();
                        renderWorkspaceBar();
                        renderDesktopItems();
                    }
                })
                .show();
    }

    private void showInteractiveWindowSwitcher() {
        List<WindowInfo> wins = windowManager.getWindows();
        if (wins.isEmpty()) {
            Toast.makeText(this, R.string.no_open_windows, Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(28, 16, 28, 8);

        AlertDialog[] dialogRef = new AlertDialog[1];
        for (WindowInfo w : wins) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(12, 12, 12, 12);

            ImageView ivWin = new ImageView(this);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(24), dp(24));
            ivLp.setMarginEnd(dp(10));
            ivWin.setLayoutParams(ivLp);
            ivWin.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivWin.setAdjustViewBounds(true);
            if (w.appKey != null && !w.appKey.isEmpty()) {
                appManager.bindIconByKey(ivWin, w.appKey);
            } else {
                ivWin.setImageResource(w.iconResId);
            }
            row.addView(ivWin);

            TextView tv = new TextView(this);
            String state = w.isMinimized ? " [Minimized]" : (w == windowManager.getActiveWindow() ? " [Active]" : "");
            tv.setText(w.title + state);
            tv.setTextSize(13f);
            tv.setTextColor(getResources().getColor(R.color.art_text_primary));
            LinearLayout.LayoutParams tvLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(tvLp);
            tv.setOnClickListener(v -> {
                windowManager.focusWindow(w);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            });
            row.addView(tv);

            Button btnLeft = new Button(this);
            btnLeft.setText("L");
            btnLeft.setAllCaps(false);
            btnLeft.setOnClickListener(v -> {
                windowManager.snapLeft(w);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            });
            row.addView(btnLeft);

            Button btnRight = new Button(this);
            btnRight.setText("R");
            btnRight.setAllCaps(false);
            btnRight.setOnClickListener(v -> {
                windowManager.snapRight(w);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            });
            row.addView(btnRight);

            Button btnClose = new Button(this);
            btnClose.setText("X");
            btnClose.setAllCaps(false);
            btnClose.setOnClickListener(v -> {
                windowManager.closeWindow(w);
                if (dialogRef[0] != null) dialogRef[0].dismiss();
            });
            row.addView(btnClose);

            list.addView(row);
        }

        dialogRef[0] = new AlertDialog.Builder(this)
                .setTitle(R.string.window_switcher_title)
                .setView(list)
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void applyDisplayAndShellSettings() {
        int orient = config.getScreenOrientationMode();
        int reqOrient = orient == 1
                ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                : (orient == 2 ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (getRequestedOrientation() != reqOrient) {
            setRequestedOrientation(reqOrient);
        }

        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            if (config.isFullscreenMode()) {
                controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsetsCompat.Type.systemBars());
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars());
            }
        }

        View notifChip = findViewById(R.id.btnTopNotifChip);
        if (notifChip != null) {
            notifChip.setVisibility(config.isNotifCenterEnabled() ? View.VISIBLE : View.GONE);
        }

        boolean topTaskbar = "top".equals(config.getTaskbarPosition());
        if (taskbarContainer != null && desktopGridLayer != null && windowContainerLayer != null) {
            View snapOverlay = findViewById(R.id.snapPreviewOverlay);
            View workspaceScroll = findViewById(R.id.workspaceBarScroll);

            android.widget.RelativeLayout.LayoutParams tbLp =
                    (android.widget.RelativeLayout.LayoutParams) taskbarContainer.getLayoutParams();
            if (topTaskbar) {
                tbLp.removeRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM);
                tbLp.addRule(android.widget.RelativeLayout.BELOW, R.id.topStatusBar);
            } else {
                tbLp.removeRule(android.widget.RelativeLayout.BELOW);
                tbLp.addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM);
            }
            taskbarContainer.setLayoutParams(tbLp);

            View[] fillLayers = new View[]{desktopGridLayer, windowContainerLayer, snapOverlay};
            for (View layer : fillLayers) {
                if (layer == null) continue;
                android.widget.RelativeLayout.LayoutParams lp =
                        (android.widget.RelativeLayout.LayoutParams) layer.getLayoutParams();
                if (topTaskbar) {
                    lp.removeRule(android.widget.RelativeLayout.ABOVE);
                    lp.addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM);
                    lp.addRule(android.widget.RelativeLayout.BELOW, R.id.taskbarContainer);
                } else {
                    lp.removeRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM);
                    lp.addRule(android.widget.RelativeLayout.ABOVE, R.id.taskbarContainer);
                    lp.addRule(android.widget.RelativeLayout.BELOW, R.id.topStatusBar);
                }
                layer.setLayoutParams(lp);
            }

            View[] popPanels = new View[]{workspaceScroll, startMenuPanel, quickSettingsPanel, notificationPanel, aiAssistantPanel};
            for (View panel : popPanels) {
                if (panel == null) continue;
                android.widget.RelativeLayout.LayoutParams lp =
                        (android.widget.RelativeLayout.LayoutParams) panel.getLayoutParams();
                if (topTaskbar) {
                    lp.removeRule(android.widget.RelativeLayout.ABOVE);
                    lp.addRule(android.widget.RelativeLayout.BELOW, R.id.taskbarContainer);
                    lp.topMargin = dp(10);
                    lp.bottomMargin = dp(10);
                } else {
                    lp.removeRule(android.widget.RelativeLayout.BELOW);
                    lp.addRule(android.widget.RelativeLayout.ABOVE, R.id.taskbarContainer);
                    lp.topMargin = dp(10);
                    lp.bottomMargin = dp(10);
                }
                panel.setLayoutParams(lp);
            }
        }
        applySystemInsetsToBars();
        updateTaskbarAutoHideState();
    }

    private void applySystemInsetsToBars() {
        Insets insets = latestSystemInsets != null ? latestSystemInsets : Insets.NONE;
        boolean topTaskbar = config != null && "top".equals(config.getTaskbarPosition());
        if (topStatusBar != null) {
            topStatusBar.setPadding(
                    dp(12) + insets.left,
                    dp(4) + insets.top,
                    dp(12) + insets.right,
                    dp(4));
        }
        if (taskbarContainer != null) {
            if (taskbarContainer.getLayoutParams() instanceof android.widget.RelativeLayout.LayoutParams) {
                android.widget.RelativeLayout.LayoutParams lp =
                        (android.widget.RelativeLayout.LayoutParams) taskbarContainer.getLayoutParams();
                lp.leftMargin = dp(10) + insets.left;
                lp.rightMargin = dp(10) + insets.right;
                lp.topMargin = topTaskbar ? dp(6) : 0;
                lp.bottomMargin = topTaskbar ? dp(4) : dp(8) + insets.bottom;
                taskbarContainer.setLayoutParams(lp);
            }
            taskbarContainer.setPadding(dp(8), 0, dp(8), 0);
        }
        if (desktopGridLayer != null) {
            desktopGridLayer.setPadding(
                    dp(12) + insets.left,
                    dp(12),
                    dp(12) + insets.right,
                    dp(12) + (topTaskbar ? insets.bottom : 0));
        }
    }

    private void updateTaskbarAutoHideState() {
        if (taskbarContainer == null || config == null) return;
        if (!config.isTaskbarAutoHide()) {
            taskbarContainer.setVisibility(View.VISIBLE);
            return;
        }
        boolean overlayOpen = anyOverlayVisible();
        WindowInfo active = windowManager != null ? windowManager.getActiveWindow() : null;
        boolean hasOpenWindow = active != null && !active.isMinimized;
        taskbarContainer.setVisibility((!hasOpenWindow || overlayOpen) ? View.VISIBLE : View.GONE);
    }

    private void showOverlayAnimated(View target) {
        if (target == null) return;
        target.animate().cancel();
        target.setTranslationX(0f);
        boolean animDisabled = config.isReduceAnimations() || config.isLowRamMode(this)
                || (target == startMenuPanel && !config.isStartMenuAnimation());
        if (animDisabled) {
            target.setAlpha(1f);
            target.setTranslationY(0f);
            target.setVisibility(View.VISIBLE);
            updateTaskbarAutoHideState();
            return;
        }
        target.setAlpha(0f);
        target.setTranslationY(dp(12));
        target.setVisibility(View.VISIBLE);
        target.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(160)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        updateTaskbarAutoHideState();
    }

    private void hideOverlayAnimated(View target) {
        if (target == null || target.getVisibility() != View.VISIBLE) return;
        target.animate().cancel();
        boolean animDisabled = config.isReduceAnimations() || config.isLowRamMode(this)
                || (target == startMenuPanel && !config.isStartMenuAnimation());
        if (animDisabled) {
            target.setVisibility(View.GONE);
            target.setAlpha(1f);
            target.setTranslationY(0f);
            updateTaskbarAutoHideState();
            return;
        }
        target.animate()
                .alpha(0f)
                .translationY(dp(10))
                .setDuration(110)
                .withEndAction(() -> {
                    target.setVisibility(View.GONE);
                    target.setAlpha(1f);
                    target.setTranslationY(0f);
                    updateTaskbarAutoHideState();
                })
                .start();
    }

    private void toggleOverlay(View target) {
        boolean show = target.getVisibility() != View.VISIBLE;
        closeAllOverlaysExcept(show ? target : null);
        if (show) {
            if (target == startMenuPanel) {
                startMenuManager.refresh();
            }
            showOverlayAnimated(target);
        } else {
            hideOverlayAnimated(target);
        }
    }

    private void closeAllOverlaysExcept(View keep) {
        if (keep != startMenuPanel) hideOverlayAnimated(startMenuPanel);
        if (keep != quickSettingsPanel) hideOverlayAnimated(quickSettingsPanel);
        if (keep != notificationPanel) hideOverlayAnimated(notificationPanel);
        if (keep != aiAssistantPanel) hideOverlayAnimated(aiAssistantPanel);
        if (keep != workspaceBar) hideOverlayAnimated(workspaceBar);
        if (keep != altTabOverlay) hideOverlayAnimated(altTabOverlay);
    }

    private boolean anyOverlayVisible() {
        return startMenuPanel.getVisibility() == View.VISIBLE
                || quickSettingsPanel.getVisibility() == View.VISIBLE
                || notificationPanel.getVisibility() == View.VISIBLE
                || (aiAssistantPanel != null && aiAssistantPanel.getVisibility() == View.VISIBLE)
                || workspaceBar.getVisibility() == View.VISIBLE
                || altTabOverlay.getVisibility() == View.VISIBLE;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            int code = event.getKeyCode();
            if (code == KeyEvent.KEYCODE_META_LEFT || code == KeyEvent.KEYCODE_META_RIGHT) {
                toggleOverlay(startMenuPanel);
                return true;
            }
            if (code == KeyEvent.KEYCODE_ESCAPE) {
                if (anyOverlayVisible()) {
                    closeAllOverlaysExcept(null);
                    return true;
                }
            }
            if (code == KeyEvent.KEYCODE_F5) {
                renderDesktopItems();
                appManager.loadInstalledAppsAsync(a -> startMenuManager.refresh());
                return true;
            }
            if (event.isAltPressed() && code == KeyEvent.KEYCODE_TAB) {
                cycleAltTabSwitcher();
                return true;
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_W) {
                WindowInfo active = windowManager.getActiveWindow();
                if (active != null) {
                    windowManager.closeWindow(active);
                    return true;
                }
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_M) {
                WindowInfo active = windowManager.getActiveWindow();
                if (active != null) {
                    windowManager.minimizeWindow(active);
                    return true;
                }
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_C) {
                if (selectedDesktopItem != null) {
                    ClipboardHelper.getInstance().setCopiedDesktopItem(selectedDesktopItem);
                    Toast.makeText(this, "Copied " + selectedDesktopItem.title, Toast.LENGTH_SHORT).show();
                    return true;
                }
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_V) {
                if (ClipboardHelper.getInstance().getCopiedDesktopItem() != null) {
                    pasteCopiedDesktopShortcut();
                    return true;
                }
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_SPACE) {
                openStartSearch();
                return true;
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                int next = (config.getActiveWorkspace() + 1) % config.getWorkspaceCount();
                config.setActiveWorkspace(next);
                taskbarManager.updateWorkspaceIndicator();
                updateTopStatusBar();
                renderDesktopItems();
                return true;
            }
            if (event.isCtrlPressed() && code == KeyEvent.KEYCODE_DPAD_LEFT) {
                int c = config.getWorkspaceCount();
                int prev = (config.getActiveWorkspace() - 1 + c) % c;
                config.setActiveWorkspace(prev);
                taskbarManager.updateWorkspaceIndicator();
                updateTopStatusBar();
                renderDesktopItems();
                return true;
            }
            if (code == KeyEvent.KEYCODE_ENTER && !anyOverlayVisible() && selectedDesktopItem != null
                    && windowManager.getActiveWindow() == null) {
                openDesktopItem(selectedDesktopItem);
                return true;
            }
        } else if (event.getAction() == KeyEvent.ACTION_UP) {
            if ((event.getKeyCode() == KeyEvent.KEYCODE_ALT_LEFT || event.getKeyCode() == KeyEvent.KEYCODE_ALT_RIGHT)
                    && altTabOverlay.getVisibility() == View.VISIBLE) {
                List<WindowInfo> wins = windowManager.getWindows();
                if (!wins.isEmpty() && altTabIndex < wins.size()) {
                    windowManager.focusWindow(wins.get(altTabIndex));
                }
                hideOverlayAnimated(altTabOverlay);
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void cycleAltTabSwitcher() {
        List<WindowInfo> wins = windowManager.getWindows();
        if (wins.isEmpty()) {
            Toast.makeText(this, R.string.no_open_windows, Toast.LENGTH_SHORT).show();
            return;
        }
        altTabIndex = (altTabIndex + 1) % wins.size();
        altTabList.removeAllViews();
        for (int i = 0; i < wins.size(); i++) {
            WindowInfo w = wins.get(i);
            boolean activeItem = (i == altTabIndex);
            LinearLayout itemRow = new LinearLayout(this);
            itemRow.setOrientation(LinearLayout.HORIZONTAL);
            itemRow.setGravity(Gravity.CENTER_VERTICAL);
            itemRow.setPadding(dp(12), 0, dp(12), 0);
            itemRow.setBackgroundResource(activeItem ? R.drawable.bg_button_primary : R.drawable.bg_button_subtle);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
            lp.setMarginEnd(dp(8));
            itemRow.setLayoutParams(lp);

            ImageView ivWin = new ImageView(this);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(22), dp(22));
            ivLp.setMarginEnd(dp(8));
            ivWin.setLayoutParams(ivLp);
            ivWin.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivWin.setAdjustViewBounds(true);
            if (w.appKey != null && !w.appKey.isEmpty()) {
                appManager.bindIconByKey(ivWin, w.appKey);
            } else {
                ivWin.setImageResource(w.iconResId);
            }
            itemRow.addView(ivWin);

            TextView tvWin = new TextView(this);
            tvWin.setText(w.title);
            tvWin.setTextSize(13f);
            tvWin.setTextColor(activeItem ? 0xFFFFFFFF : getResources().getColor(R.color.art_text_primary));
            itemRow.addView(tvWin);

            itemRow.setOnClickListener(v -> {
                windowManager.focusWindow(w);
                hideOverlayAnimated(altTabOverlay);
            });
            altTabList.addView(itemRow);
        }
        altTabOverlay.setVisibility(View.VISIBLE);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {
        private final List<NotificationEntry> items = new ArrayList<>();

        void submit(List<NotificationEntry> data) {
            items.clear();
            items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            NotificationEntry n = items.get(pos);
            h.tvApp.setText(n.appName);
            h.tvTitle.setText(n.title);
            h.tvBody.setText(n.body);
            h.tvTime.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(n.timestamp)));
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvApp, tvTime, tvTitle, tvBody;
            VH(@NonNull View v) {
                super(v);
                tvApp = v.findViewById(R.id.tvNotifApp);
                tvTime = v.findViewById(R.id.tvNotifTime);
                tvTitle = v.findViewById(R.id.tvNotifTitle);
                tvBody = v.findViewById(R.id.tvNotifBody);
            }
        }
    }
}
