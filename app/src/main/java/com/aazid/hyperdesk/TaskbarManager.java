package com.aazid.hyperdesk;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.DragEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.model.WindowInfo;
import com.aazid.hyperdesk.service.HyperDeskNotificationListenerService;
import com.aazid.hyperdesk.utils.ClipboardHelper;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.SystemTrayHelper;
import com.aazid.hyperdesk.utils.ThemeHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TaskbarManager {
    public interface TaskbarCallback {
        void onToggleStartMenu();
        void onToggleAiAssistant();
        void onOpenSearch();
        void onOpenAppDrawer();
        void onToggleWorkspaces();
        void onOpenWindowSwitcher();
        void onToggleQuickSettings();
        void onToggleNotifications();
        void onLaunchAppKey(String uniqueKey);
        void onOpenTaskbarSettings();
    }

    private static class DragPayload {
        final String appKey;
        final View sourceView;
        boolean exitedSource = false;
        boolean reordered = false;

        DragPayload(String appKey, View sourceView) {
            this.appKey = appKey;
            this.sourceView = sourceView;
        }
    }

    private static class RenderedItem {
        final String appKey;
        final String label;
        final boolean isPinned;
        final WindowInfo runningWindow;

        RenderedItem(String appKey, String label, boolean isPinned, WindowInfo runningWindow) {
            this.appKey = appKey;
            this.label = label;
            this.isPinned = isPinned;
            this.runningWindow = runningWindow;
        }
    }

    private final Context context;
    private final ConfigManager config;
    private final AppManager appManager;
    private final WindowManager windowManager;
    private final TaskbarCallback callback;

    private final View taskbarRoot;
    private final View leftControls;
    private final View dockRegion;
    private final View leftSpacer;
    private final View rightSpacer;
    private final HorizontalScrollView dockScroll;
    private final LinearLayout appsContainer;
    private final ImageButton btnOverflow;

    private final ImageButton btnStart;
    private final ImageButton btnAi;
    private final View btnSearch;
    private final TextView tvSearchLabel;
    private final ImageButton btnAppDrawer;
    private final ImageButton btnWorkspaces;
    private final ImageButton btnWindowSwitcher;
    private final TextView tvWorkspaceIndicator;

    private final View trayContainer;
    private final ImageButton btnClipboard;
    private final View btnQuickSettings;
    private final View btnNotifications;
    private final ImageView ivWifi;
    private final ImageView ivBluetooth;
    private final ImageView ivVolume;
    private final ImageView ivBattery;
    private final TextView tvBattery;
    private final TextView tvClock;
    private final TextView tvDate;
    private final TextView tvNotifBadge;
    private final ImageButton btnShowDesktop;

    private final List<RenderedItem> renderedItems = new ArrayList<>();

    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Runnable clockRunnable = new Runnable() {
        @Override
        public void run() {
            updateSystemTray();
            clockHandler.postDelayed(this, 15000);
        }
    };

    public TaskbarManager(Context context, View taskbarRoot, AppManager appManager,
                          WindowManager windowManager, TaskbarCallback callback) {
        this.context = context;
        this.config = new ConfigManager(context);
        this.appManager = appManager;
        this.windowManager = windowManager;
        this.callback = callback;
        this.taskbarRoot = taskbarRoot;

        this.leftControls = taskbarRoot.findViewById(R.id.taskbarLeftControls);
        this.dockRegion = taskbarRoot.findViewById(R.id.taskbarDockRegion);
        this.leftSpacer = taskbarRoot.findViewById(R.id.taskbarLeftSpacer);
        this.rightSpacer = taskbarRoot.findViewById(R.id.taskbarRightSpacer);
        this.dockScroll = taskbarRoot.findViewById(R.id.taskbarDockScroll);
        this.appsContainer = taskbarRoot.findViewById(R.id.taskbarAppsContainer);
        this.btnOverflow = taskbarRoot.findViewById(R.id.btnTaskbarOverflow);

        this.btnStart = taskbarRoot.findViewById(R.id.btnStart);
        this.btnAi = taskbarRoot.findViewById(R.id.btnTaskbarAi);
        this.btnSearch = taskbarRoot.findViewById(R.id.btnTaskbarSearch);
        this.tvSearchLabel = taskbarRoot.findViewById(R.id.tvTaskbarSearchLabel);
        this.btnAppDrawer = taskbarRoot.findViewById(R.id.btnAppDrawer);
        this.btnWorkspaces = taskbarRoot.findViewById(R.id.btnWorkspaces);
        this.btnWindowSwitcher = taskbarRoot.findViewById(R.id.btnWindowSwitcher);
        this.tvWorkspaceIndicator = taskbarRoot.findViewById(R.id.tvWorkspaceIndicator);

        this.trayContainer = taskbarRoot.findViewById(R.id.systemTrayContainer);
        this.btnClipboard = taskbarRoot.findViewById(R.id.btnTrayClipboard);
        this.btnQuickSettings = taskbarRoot.findViewById(R.id.btnQuickSettings);
        this.btnNotifications = taskbarRoot.findViewById(R.id.btnNotificationCenter);
        this.ivWifi = taskbarRoot.findViewById(R.id.ivTrayWifi);
        this.ivBluetooth = taskbarRoot.findViewById(R.id.ivTrayBluetooth);
        this.ivVolume = taskbarRoot.findViewById(R.id.ivTrayVolume);
        this.ivBattery = taskbarRoot.findViewById(R.id.ivTrayBattery);
        this.tvBattery = taskbarRoot.findViewById(R.id.tvTrayBattery);
        this.tvClock = taskbarRoot.findViewById(R.id.tvTrayClock);
        this.tvDate = taskbarRoot.findViewById(R.id.tvTrayDate);
        this.tvNotifBadge = taskbarRoot.findViewById(R.id.tvNotificationBadge);
        this.btnShowDesktop = taskbarRoot.findViewById(R.id.btnShowDesktop);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            taskbarRoot.setClipToOutline(true);
        }

        if (btnStart != null) {
            btnStart.setOnClickListener(v -> callback.onToggleStartMenu());
        }
        if (btnAi != null) {
            btnAi.setOnClickListener(v -> callback.onToggleAiAssistant());
        }
        if (btnSearch != null) {
            btnSearch.setOnClickListener(v -> callback.onOpenSearch());
        }
        if (btnAppDrawer != null) {
            btnAppDrawer.setOnClickListener(v -> callback.onOpenAppDrawer());
        }
        if (btnWorkspaces != null) {
            btnWorkspaces.setOnClickListener(v -> callback.onToggleWorkspaces());
        }
        if (tvWorkspaceIndicator != null) {
            tvWorkspaceIndicator.setOnClickListener(v -> callback.onToggleWorkspaces());
        }
        if (btnWindowSwitcher != null) {
            btnWindowSwitcher.setOnClickListener(v -> callback.onOpenWindowSwitcher());
        }
        if (btnOverflow != null) {
            btnOverflow.setOnClickListener(this::showOverflowAppsMenu);
        }
        if (btnQuickSettings != null) {
            btnQuickSettings.setOnClickListener(v -> callback.onToggleQuickSettings());
        }
        if (btnNotifications != null) {
            btnNotifications.setOnClickListener(v -> callback.onToggleNotifications());
        }
        if (btnClipboard != null) {
            btnClipboard.setOnClickListener(v -> showClipboardHistoryDialog());
        }
        if (btnShowDesktop != null) {
            btnShowDesktop.setOnClickListener(v -> windowManager.toggleShowDesktop());
        }

        setupBackgroundMenus();
        setupResponsiveLayoutObservers();

        applyAlignment();
        updateResponsiveDensity();
        updateWorkspaceIndicator();
        refreshTaskbarApps();
        updateSystemTray();
    }

    private void setupBackgroundMenus() {
        View.OnLongClickListener bgLong = v -> {
            showTaskbarBackgroundMenu(v);
            return true;
        };
        View.OnGenericMotionListener bgRight = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                    && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                showTaskbarBackgroundMenu(v);
                return true;
            }
            return false;
        };
        taskbarRoot.setOnLongClickListener(bgLong);
        taskbarRoot.setOnGenericMotionListener(bgRight);
        if (dockRegion != null) {
            dockRegion.setOnLongClickListener(bgLong);
            dockRegion.setOnGenericMotionListener(bgRight);
        }
        if (appsContainer != null) {
            appsContainer.setOnDragListener((v, event) -> {
                if (event.getAction() == DragEvent.ACTION_DRAG_STARTED) {
                    return true;
                }
                return event.getAction() == DragEvent.ACTION_DROP && false;
            });
        }
    }

    private void setupResponsiveLayoutObservers() {
        View.OnLayoutChangeListener layoutWatcher = (v, left, top, right, bottom, oldL, oldT, oldR, oldB) -> {
            if ((right - left) != (oldR - oldL)) {
                updateResponsiveDensity();
                updateDockCenteringAndOverflow();
            }
        };
        taskbarRoot.addOnLayoutChangeListener(layoutWatcher);
        if (dockRegion != null) {
            dockRegion.addOnLayoutChangeListener((v, left, top, right, bottom, oldL, oldT, oldR, oldB) ->
                    dockRegion.post(this::updateDockCenteringAndOverflow));
        }
        if (appsContainer != null) {
            appsContainer.addOnLayoutChangeListener((v, left, top, right, bottom, oldL, oldT, oldR, oldB) -> {
                if (dockRegion != null) {
                    dockRegion.post(this::updateDockCenteringAndOverflow);
                }
            });
        }
    }

    public void updateResponsiveDensity() {
        float density = context.getResources().getDisplayMetrics().density;
        Configuration cfg = context.getResources().getConfiguration();
        int widthDp = taskbarRoot.getWidth() > 0
                ? Math.round(taskbarRoot.getWidth() / density)
                : (cfg.screenWidthDp > 0 ? cfg.screenWidthDp : 360);

        boolean ultraCompact = widthDp < 410;
        boolean compact = widthDp < 540;

        if (tvSearchLabel != null) {
            tvSearchLabel.setVisibility(compact ? View.GONE : View.VISIBLE);
        }
        if (btnWorkspaces != null) {
            btnWorkspaces.setVisibility(ultraCompact ? View.GONE : View.VISIBLE);
        }
        if (tvWorkspaceIndicator != null) {
            tvWorkspaceIndicator.setVisibility(ultraCompact ? View.GONE : View.VISIBLE);
        }
        if (btnClipboard != null) {
            btnClipboard.setVisibility(compact ? View.GONE : View.VISIBLE);
        }
        if (tvBattery != null) {
            tvBattery.setVisibility((ultraCompact || !config.isTaskbarShowBattery()) ? View.GONE : View.VISIBLE);
        }
        if (tvDate != null) {
            tvDate.setVisibility((compact || !config.isTaskbarShowClock()) ? View.GONE : View.VISIBLE);
        }
        if (btnShowDesktop != null) {
            btnShowDesktop.setVisibility(ultraCompact ? View.GONE : View.VISIBLE);
        }
    }

    private void updateDockCenteringAndOverflow() {
        if (dockRegion == null || dockScroll == null || appsContainer == null) return;
        int regionW = dockRegion.getWidth();
        if (regionW <= 0) return;

        appsContainer.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(Math.max(1, dockRegion.getHeight()), View.MeasureSpec.EXACTLY));
        int appsW = appsContainer.getMeasuredWidth();
        boolean overflows = appsW > (regionW - dp(6));

        if (btnOverflow != null) {
            int targetVis = overflows ? View.VISIBLE : View.GONE;
            if (btnOverflow.getVisibility() != targetVis) {
                btnOverflow.setVisibility(targetVis);
            }
        }

        boolean centered = config.isTaskbarCentered() && !overflows;
        if (leftSpacer != null) {
            int targetLeftVis = centered ? View.VISIBLE : View.GONE;
            if (leftSpacer.getVisibility() != targetLeftVis) {
                leftSpacer.setVisibility(targetLeftVis);
            }
        }
        if (rightSpacer != null) {
            int targetRightVis = overflows ? View.GONE : View.VISIBLE;
            if (rightSpacer.getVisibility() != targetRightVis) {
                rightSpacer.setVisibility(targetRightVis);
            }
        }

        if (dockScroll.getLayoutParams() instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dockScroll.getLayoutParams();
            int targetWidth = overflows ? 0 : ViewGroup.LayoutParams.WRAP_CONTENT;
            float targetWeight = overflows ? 1f : 0f;
            if (lp.width != targetWidth || lp.weight != targetWeight) {
                lp.width = targetWidth;
                lp.weight = targetWeight;
                dockScroll.setLayoutParams(lp);
            }
        }
    }

    public void updateWorkspaceIndicator() {
        if (tvWorkspaceIndicator != null) {
            tvWorkspaceIndicator.setText("D" + (config.getActiveWorkspace() + 1));
        }
    }

    public void startUpdates() {
        clockHandler.removeCallbacks(clockRunnable);
        clockHandler.post(clockRunnable);
    }

    public void stopUpdates() {
        clockHandler.removeCallbacks(clockRunnable);
    }

    public void applyAlignment() {
        int sizeMode = config.getTaskbarSizeMode();
        int heightDp = sizeMode == 0 ? 44 : (sizeMode == 2 ? 60 : 52);
        int heightPx = dp(heightDp);

        taskbarRoot.setMinimumHeight(heightPx);
        View[] bands = new View[]{leftControls, dockRegion, trayContainer};
        for (View band : bands) {
            if (band != null && band.getLayoutParams() != null) {
                band.getLayoutParams().height = heightPx;
                band.requestLayout();
            }
        }

        boolean transparent = config.isTaskbarTransparent() && config.isTransparencyEnabled();
        if (transparent) {
            taskbarRoot.setBackgroundResource(R.drawable.bg_taskbar);
        } else {
            int solidBg = context.getResources().getColor(R.color.art_taskbar_solid_bg);
            int border = context.getResources().getColor(R.color.art_taskbar_border);
            taskbarRoot.setBackground(ThemeHelper.createRoundedSolidDrawable(
                    solidBg, border, dp(1), dp(18)));
        }

        if (btnSearch != null) {
            btnSearch.setVisibility(config.isTaskbarShowSearch() ? View.VISIBLE : View.GONE);
        }
        if (btnWindowSwitcher != null) {
            btnWindowSwitcher.setVisibility(config.isWindowSwitchingEnabled() ? View.VISIBLE : View.GONE);
        }
        updateResponsiveDensity();
        updateDockCenteringAndOverflow();
        updateSystemTray();
    }

    public void updateSystemTray() {
        Date now = new Date();
        boolean showClock = config.isTaskbarShowClock();
        if (tvClock != null) {
            tvClock.setVisibility(showClock ? View.VISIBLE : View.GONE);
            tvClock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(now));
        }
        if (tvDate != null) {
            tvDate.setText(new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(now));
        }

        boolean showWifi = config.isTaskbarShowWifi();
        boolean wifiOn = SystemTrayHelper.isWifiConnected(context);
        if (ivWifi != null) {
            ivWifi.setVisibility(showWifi ? View.VISIBLE : View.GONE);
            ivWifi.setImageResource(wifiOn ? R.drawable.ic_wifi : R.drawable.ic_wifi_off);
            ivWifi.setAlpha(wifiOn ? 1.0f : 0.6f);
        }

        boolean btOn = SystemTrayHelper.isBluetoothEnabled(context);
        if (ivBluetooth != null) {
            ivBluetooth.setVisibility(View.VISIBLE);
            ivBluetooth.setAlpha(btOn ? 1.0f : 0.45f);
        }

        int volumePct = SystemTrayHelper.getVolumePercent(context);
        if (ivVolume != null) {
            ivVolume.setVisibility(View.VISIBLE);
            ivVolume.setAlpha(volumePct <= 0 ? 0.45f : 1.0f);
        }

        boolean showBat = config.isTaskbarShowBattery();
        int battery = SystemTrayHelper.getBatteryLevel(context);
        boolean charging = SystemTrayHelper.isBatteryCharging(context);
        if (ivBattery != null) ivBattery.setVisibility(showBat ? View.VISIBLE : View.GONE);
        if (tvBattery != null) {
            tvBattery.setText(charging ? (battery + "%+") : (battery + "%"));
        }

        if (btnQuickSettings != null) {
            btnQuickSettings.setVisibility(View.VISIBLE);
        }

        boolean showNotifs = config.isTaskbarShowNotifications() && config.isNotifCenterEnabled();
        if (btnNotifications != null) {
            btnNotifications.setVisibility((showClock || showNotifs) ? View.VISIBLE : View.GONE);
        }
        int notifCount = HyperDeskNotificationListenerService.getNotifications().size();
        if (tvNotifBadge != null) {
            if (showNotifs && config.isNotifBadgeEnabled() && notifCount > 0) {
                tvNotifBadge.setVisibility(View.VISIBLE);
                tvNotifBadge.setText(notifCount > 9 ? "9+" : String.valueOf(notifCount));
            } else {
                tvNotifBadge.setVisibility(View.GONE);
            }
        }

        updateResponsiveDensity();
    }

    public void refreshTaskbarApps() {
        appsContainer.removeAllViews();
        renderedItems.clear();

        List<String> pinned = config.getPinnedApps();
        List<WindowInfo> running = windowManager.getWindows();
        List<String> recents = config.isTaskbarShowRecentApps()
                ? config.getRecentApps()
                : Collections.emptyList();

        Set<String> seenCanonical = new LinkedHashSet<>();
        int pinnedCount = 0;

        for (String key : pinned) {
            if (key == null || key.isEmpty()) continue;
            if (!appManager.isAppAvailable(key)) continue;
            String canon = appManager.resolveCanonicalPackageKey(key);
            if (!seenCanonical.add(canon)) continue;

            WindowInfo match = findRunningMatch(running, key, canon);
            addTaskbarIcon(key, match, true, false);
            pinnedCount++;
        }

        List<RenderedItem> dynamicExtras = new ArrayList<>();
        for (WindowInfo win : running) {
            if (win == null || win.appKey == null || win.appKey.isEmpty()) continue;
            String canon = appManager.resolveCanonicalPackageKey(win.appKey);
            if (!seenCanonical.add(canon)) continue;
            dynamicExtras.add(new RenderedItem(win.appKey, win.title, false, win));
        }

        int recentAdded = 0;
        for (String rKey : recents) {
            if (recentAdded >= 3) break;
            if (rKey == null || rKey.isEmpty()) continue;
            if (!appManager.isAppAvailable(rKey)) continue;
            String canon = appManager.resolveCanonicalPackageKey(rKey);
            if (!seenCanonical.add(canon)) continue;

            AppEntry app = appManager.findByKey(rKey);
            String label = app != null ? app.label : "Recent App";
            dynamicExtras.add(new RenderedItem(rKey, label, false, null));
            recentAdded++;
        }

        if (!dynamicExtras.isEmpty()) {
            if (pinnedCount > 0) {
                addTaskbarSectionDivider();
            }
            for (RenderedItem extra : dynamicExtras) {
                addTaskbarIcon(extra.appKey, extra.runningWindow, false, extra.runningWindow == null);
            }
        }

        if (dockRegion != null) {
            dockRegion.post(this::updateDockCenteringAndOverflow);
        }
    }

    private void addTaskbarSectionDivider() {
        View divider = new View(context);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(1), dp(20));
        lp.setMargins(dp(4), 0, dp(4), 0);
        divider.setLayoutParams(lp);
        divider.setBackgroundColor(context.getResources().getColor(R.color.art_divider));
        appsContainer.addView(divider);
    }

    private WindowInfo findRunningMatch(List<WindowInfo> running, String key, String canonicalKey) {
        for (WindowInfo w : running) {
            if (w != null && key.equals(w.appKey)) return w;
        }
        if (canonicalKey != null && !canonicalKey.isEmpty()) {
            for (WindowInfo w : running) {
                if (w != null && w.appKey != null
                        && canonicalKey.equals(appManager.resolveCanonicalPackageKey(w.appKey))) {
                    return w;
                }
            }
        }
        return null;
    }

    private void addTaskbarIcon(String appKey, WindowInfo runningWindow, boolean isPinned, boolean isRecentIdle) {
        View itemView = LayoutInflater.from(context).inflate(R.layout.item_taskbar_app, appsContainer, false);
        ImageView iv = itemView.findViewById(R.id.ivTaskbarAppIcon);
        View dot = itemView.findViewById(R.id.viewTaskbarRunningDot);

        int sizeMode = config.getTaskbarSizeMode();
        int itemSizeDp = sizeMode == 0 ? 36 : (sizeMode == 2 ? 44 : 40);
        int iconSizeDp = sizeMode == 0 ? 22 : (sizeMode == 2 ? 26 : 24);
        if (itemView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) itemView.getLayoutParams();
            lp.width = dp(itemSizeDp);
            lp.height = dp(itemSizeDp);
            itemView.setLayoutParams(lp);
        }
        if (iv.getLayoutParams() != null) {
            iv.getLayoutParams().width = dp(iconSizeDp);
            iv.getLayoutParams().height = dp(iconSizeDp);
        }

        appManager.bindIconByKey(iv, appKey);
        iv.setAlpha(isRecentIdle ? 0.82f : 1.0f);

        AppEntry entry = appManager.findByKey(appKey);
        String label = runningWindow != null ? runningWindow.title : (entry != null ? entry.label : "App");
        renderedItems.add(new RenderedItem(appKey, label, isPinned, runningWindow));

        WindowInfo active = windowManager.getActiveWindow();
        int accent = ThemeHelper.getAccentColor(context, config);
        int secondary = context.getResources().getColor(R.color.art_text_secondary);

        if (runningWindow != null) {
            boolean isActive = (runningWindow == active && !runningWindow.isMinimized);
            itemView.setBackgroundResource(isActive
                    ? R.drawable.bg_taskbar_app_active
                    : R.drawable.bg_desktop_item_selector);
            dot.setVisibility(View.VISIBLE);
            dot.setAlpha(runningWindow.isMinimized ? 0.55f : 1.0f);
            GradientDrawable pill = new GradientDrawable();
            pill.setShape(GradientDrawable.RECTANGLE);
            pill.setCornerRadius(dp(2));
            pill.setColor(isActive ? accent : Color.argb(190, Color.red(secondary), Color.green(secondary), Color.blue(secondary)));
            dot.setBackground(pill);

            ViewGroup.LayoutParams dotLp = dot.getLayoutParams();
            dotLp.width = dp(isActive ? 16 : 8);
            dot.setLayoutParams(dotLp);
        } else {
            itemView.setBackgroundResource(R.drawable.bg_desktop_item_selector);
            dot.setVisibility(View.INVISIBLE);
        }

        itemView.setOnClickListener(v -> {
            if (runningWindow != null) {
                windowManager.toggleOrFocusByKey(runningWindow.appKey);
            } else {
                callback.onLaunchAppKey(appKey);
            }
        });

        itemView.setOnLongClickListener(v -> {
            if (isPinned && config.getPinnedApps().size() > 1) {
                DragPayload payload = new DragPayload(appKey, v);
                ClipData clip = ClipData.newPlainText("hyperdesk_pin", appKey);
                View.DragShadowBuilder shadow = new View.DragShadowBuilder(v);
                v.setAlpha(0.35f);
                boolean started;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    started = v.startDragAndDrop(clip, shadow, payload, 0);
                } else {
                    started = startLegacyDrag(v, clip, shadow, payload);
                }
                if (!started) {
                    v.setAlpha(1.0f);
                    showTaskbarAppMenu(v, appKey, runningWindow, isPinned);
                }
            } else {
                showTaskbarAppMenu(v, appKey, runningWindow, isPinned);
            }
            return true;
        });

        if (isPinned) {
            itemView.setOnDragListener((v, event) -> {
                Object local = event.getLocalState();
                if (!(local instanceof DragPayload)) return false;
                DragPayload payload = (DragPayload) local;
                switch (event.getAction()) {
                    case DragEvent.ACTION_DRAG_STARTED:
                        return true;
                    case DragEvent.ACTION_DRAG_ENTERED:
                        if (!appKey.equals(payload.appKey)) {
                            payload.exitedSource = true;
                            v.setBackgroundResource(R.drawable.bg_taskbar_app_active);
                        }
                        return true;
                    case DragEvent.ACTION_DRAG_EXITED:
                        if (appKey.equals(payload.appKey)) {
                            payload.exitedSource = true;
                        } else {
                            WindowInfo curActive = windowManager.getActiveWindow();
                            boolean curAct = runningWindow != null && runningWindow == curActive && !runningWindow.isMinimized;
                            v.setBackgroundResource(curAct
                                    ? R.drawable.bg_taskbar_app_active
                                    : R.drawable.bg_desktop_item_selector);
                        }
                        return true;
                    case DragEvent.ACTION_DROP:
                        if (appKey.equals(payload.appKey)) {
                            return false;
                        }
                        List<String> pins = config.getPinnedApps();
                        int fromIdx = pins.indexOf(payload.appKey);
                        int toIdx = pins.indexOf(appKey);
                        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                            config.movePinnedApp(fromIdx, toIdx);
                            payload.reordered = true;
                            refreshTaskbarApps();
                            return true;
                        }
                        return false;
                    case DragEvent.ACTION_DRAG_ENDED:
                        if (payload.sourceView == v) {
                            v.setAlpha(1.0f);
                            if (!payload.reordered && !payload.exitedSource && !event.getResult()) {
                                v.post(() -> showTaskbarAppMenu(v, appKey, runningWindow, true));
                            }
                        } else {
                            WindowInfo curActive = windowManager.getActiveWindow();
                            boolean curAct = runningWindow != null && runningWindow == curActive && !runningWindow.isMinimized;
                            v.setBackgroundResource(curAct
                                    ? R.drawable.bg_taskbar_app_active
                                    : R.drawable.bg_desktop_item_selector);
                        }
                        return true;
                }
                return false;
            });
        }

        itemView.setOnGenericMotionListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                    && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                showTaskbarAppMenu(v, appKey, runningWindow, isPinned);
                return true;
            }
            return false;
        });

        appsContainer.addView(itemView);
    }

    @SuppressWarnings("deprecation")
    private boolean startLegacyDrag(View v, ClipData clip, View.DragShadowBuilder shadow, Object localState) {
        return v.startDrag(clip, shadow, localState, 0);
    }

    private void showTaskbarAppMenu(View anchor, String appKey, WindowInfo runningWindow, boolean isPinned) {
        PopupMenu menu = new PopupMenu(context, anchor);
        AppEntry app = appManager.findByKey(appKey);
        if (app != null && app.isExternalPreset) {
            appManager.ensurePresetResolved(app);
        }
        String label = runningWindow != null ? runningWindow.title : (app != null ? app.label : "App");

        if (runningWindow == null) {
            menu.getMenu().add(0, 1, 0, "Open " + label);
        } else {
            menu.getMenu().add(0, 1, 0, runningWindow.isMinimized ? "Restore " + label : "Minimize " + label);
            menu.getMenu().add(0, 4, 1, "Snap Left");
            menu.getMenu().add(0, 5, 2, "Snap Right");
        }

        if (isPinned) {
            List<String> pins = config.getPinnedApps();
            int idx = pins.indexOf(appKey);
            if (idx > 0) {
                menu.getMenu().add(0, 6, 3, context.getString(R.string.taskbar_move_left));
            }
            if (idx >= 0 && idx < pins.size() - 1) {
                menu.getMenu().add(0, 7, 4, context.getString(R.string.taskbar_move_right));
            }
        }

        if (appKey != null && !appKey.startsWith("webapp:")) {
            menu.getMenu().add(0, 2, 5, isPinned
                    ? context.getString(R.string.taskbar_unpin)
                    : context.getString(R.string.taskbar_pin));
        }

        if (isPinned || (runningWindow == null && config.getRecentApps().contains(appKey))) {
            menu.getMenu().add(0, 8, 6, context.getString(R.string.taskbar_remove_shortcut));
        }

        if (app != null && app.isResolvedExternal()) {
            menu.getMenu().add(0, 9, 7, "App Info");
        }

        if (runningWindow != null) {
            menu.getMenu().add(0, 3, 8, "Close Window");
        }

        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                if (runningWindow != null) {
                    windowManager.toggleOrFocusByKey(runningWindow.appKey);
                } else {
                    callback.onLaunchAppKey(appKey);
                }
            } else if (id == 2) {
                config.togglePinnedApp(appKey);
                refreshTaskbarApps();
            } else if (id == 3 && runningWindow != null) {
                windowManager.closeWindow(runningWindow);
            } else if (id == 4 && runningWindow != null) {
                windowManager.snapLeft(runningWindow);
            } else if (id == 5 && runningWindow != null) {
                windowManager.snapRight(runningWindow);
            } else if (id == 6) {
                config.movePinnedAppStep(appKey, -1);
                refreshTaskbarApps();
            } else if (id == 7) {
                config.movePinnedAppStep(appKey, 1);
                refreshTaskbarApps();
            } else if (id == 8) {
                config.removeTaskbarShortcut(appKey);
                refreshTaskbarApps();
            } else if (id == 9 && app != null && app.isResolvedExternal()) {
                appManager.openAppInfo(app.packageName);
            }
            return true;
        });
        menu.show();
    }

    private void showOverflowAppsMenu(View anchor) {
        if (renderedItems.isEmpty()) return;
        PopupMenu menu = new PopupMenu(context, anchor);
        WindowInfo active = windowManager.getActiveWindow();
        for (int i = 0; i < renderedItems.size(); i++) {
            RenderedItem item = renderedItems.get(i);
            String tag = "";
            if (item.runningWindow != null) {
                tag = item.runningWindow == active && !item.runningWindow.isMinimized
                        ? " · Active"
                        : " · Running";
            } else if (!item.isPinned) {
                tag = " · Recent";
            }
            menu.getMenu().add(0, i, i, item.label + tag);
        }
        menu.setOnMenuItemClickListener(mi -> {
            int idx = mi.getItemId();
            if (idx >= 0 && idx < renderedItems.size()) {
                RenderedItem picked = renderedItems.get(idx);
                if (picked.runningWindow != null) {
                    windowManager.toggleOrFocusByKey(picked.runningWindow.appKey);
                } else {
                    callback.onLaunchAppKey(picked.appKey);
                }
            }
            return true;
        });
        menu.show();
    }

    private void showTaskbarBackgroundMenu(View anchor) {
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.getMenu().add(0, 1, 0, R.string.taskbar_settings);
        menu.getMenu().add(0, 2, 1, R.string.taskbar_restore_default);
        menu.getMenu().add(0, 3, 2, (config.isTaskbarAutoAddNewApps() ? "✓ " : "")
                + context.getString(R.string.lbl_taskbar_auto_add_new));
        menu.getMenu().add(0, 4, 3, "Task Manager");
        menu.getMenu().add(0, 5, 4, "Show Desktop");
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    callback.onOpenTaskbarSettings();
                    break;
                case 2:
                    restoreDefaultTaskbar();
                    break;
                case 3:
                    boolean next = !config.isTaskbarAutoAddNewApps();
                    config.setTaskbarAutoAddNewApps(next);
                    Toast.makeText(context,
                            context.getString(R.string.lbl_taskbar_auto_add_new) + ": "
                                    + (next ? context.getString(R.string.lbl_enabled) : context.getString(R.string.lbl_disabled)),
                            Toast.LENGTH_SHORT).show();
                    break;
                case 4:
                    callback.onLaunchAppKey("builtin:task_manager");
                    break;
                case 5:
                    windowManager.toggleShowDesktop();
                    break;
            }
            return true;
        });
        menu.show();
    }

    public void restoreDefaultTaskbar() {
        List<String> defaults = appManager.buildVerifiedDefaultTaskbarPins();
        config.restoreDefaultTaskbar(defaults);
        refreshTaskbarApps();
        Toast.makeText(context, R.string.taskbar_default_restored, Toast.LENGTH_SHORT).show();
    }

    public void showClipboardHistoryDialog() {
        List<String> history = ClipboardHelper.getInstance().getTextHistory();
        if (history.isEmpty()) {
            String cur = ClipboardHelper.getInstance().getCurrentClipboardText(context);
            if (!cur.isEmpty()) history = ClipboardHelper.getInstance().getTextHistory();
        }
        if (history.isEmpty()) {
            Toast.makeText(context, "Clipboard history is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] items = history.toArray(new String[0]);
        new AlertDialog.Builder(context)
                .setTitle("Clipboard History")
                .setItems(items, (d, which) -> {
                    ClipboardHelper.getInstance().copyText(context, items[which]);
                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private int dp(int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
