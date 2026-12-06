package com.aazid.hyperdesk;

import android.content.Context;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import com.aazid.hyperdesk.model.WindowInfo;
import com.aazid.hyperdesk.utils.ConfigManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class WindowManager {
    public interface WindowChangeListener {
        void onWindowsChanged();
    }

    private final Context context;
    private final FrameLayout container;
    private final View snapPreview;
    private final ConfigManager config;
    private final List<WindowInfo> windows = new ArrayList<>();
    private final List<WindowChangeListener> listeners = new ArrayList<>();
    private final Set<String> showDesktopSavedIds = new HashSet<>();
    private WindowInfo activeWindow;

    public WindowManager(Context context, FrameLayout container, View snapPreview) {
        this.context = context;
        this.container = container;
        this.snapPreview = snapPreview;
        this.config = new ConfigManager(context);
    }

    public void addListener(WindowChangeListener l) {
        if (l != null && !listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(WindowChangeListener l) {
        listeners.remove(l);
    }

    private void notifyChanged() {
        for (WindowChangeListener l : listeners) {
            l.onWindowsChanged();
        }
    }

    public List<WindowInfo> getWindows() {
        return new ArrayList<>(windows);
    }

    public WindowInfo getActiveWindow() {
        return activeWindow;
    }

    private int getAvailableWidth() {
        int cw = container.getWidth();
        if (cw > 0) return cw;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        return Math.max(dp(300), dm.widthPixels);
    }

    private int getAvailableHeight() {
        int ch = container.getHeight();
        if (ch > 0) return ch;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        return Math.max(dp(260), dm.heightPixels - dp(92));
    }

    public WindowInfo openWindow(String appKey, String title, int iconResId, View contentView) {
        for (WindowInfo existing : windows) {
            if (appKey != null && appKey.equals(existing.appKey)) {
                restoreAndFocus(existing);
                return existing;
            }
        }

        View winRoot = LayoutInflater.from(context).inflate(R.layout.view_floating_window, container, false);
        boolean rounded = config.isRoundedCornersEnabled();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            winRoot.setClipToOutline(rounded);
        }
        boolean dark = com.aazid.hyperdesk.utils.ThemeHelper.isDarkThemeActive(context, config);
        int cardBg = context.getResources().getColor(R.color.art_surface_card);
        int borderColor = context.getResources().getColor(R.color.art_border);
        if (config.isWindowTransparencyEnabled() && config.isTransparencyEnabled()) {
            cardBg = dark ? 0xEB202836 : 0xF2FFFFFF;
        }
        winRoot.setBackground(com.aazid.hyperdesk.utils.ThemeHelper.createRoundedSolidDrawable(
                cardBg, borderColor, dp(1), rounded ? dp(12) : 0f));

        ImageView ivIcon = winRoot.findViewById(R.id.ivWindowIcon);
        TextView tvTitle = winRoot.findViewById(R.id.tvWindowTitle);
        FrameLayout contentHost = winRoot.findViewById(R.id.windowContentContainer);
        View titleBar = winRoot.findViewById(R.id.windowTitleBar);
        View resizeGrip = winRoot.findViewById(R.id.windowResizeGrip);

        ImageButton btnSnapLeft = winRoot.findViewById(R.id.btnWindowSnapLeft);
        ImageButton btnSnapRight = winRoot.findViewById(R.id.btnWindowSnapRight);
        ImageButton btnMin = winRoot.findViewById(R.id.btnWindowMinimize);
        ImageButton btnMax = winRoot.findViewById(R.id.btnWindowMaximize);
        ImageButton btnClose = winRoot.findViewById(R.id.btnWindowClose);

        boolean snapEnabled = config.isSnapLayoutEnabled();
        btnSnapLeft.setVisibility(snapEnabled ? View.VISIBLE : View.GONE);
        btnSnapRight.setVisibility(snapEnabled ? View.VISIBLE : View.GONE);

        ivIcon.setImageResource(iconResId);
        tvTitle.setText(title);
        contentHost.addView(contentView);

        int parentW = getAvailableWidth();
        int parentH = getAvailableHeight();
        int sizePref = config.getDefaultWindowSize();
        boolean startMaximized = !config.isFloatingWindowEnabled() || sizePref == 3;

        float widthRatio = parentW < dp(500) ? 0.92f : 0.72f;
        float heightRatio = parentH < dp(420) ? 0.86f : 0.78f;
        int maxWCap = dp(580);
        int maxHCap = dp(460);
        if (sizePref == 0) {
            widthRatio = parentW < dp(500) ? 0.82f : 0.56f;
            heightRatio = parentH < dp(420) ? 0.72f : 0.64f;
            maxWCap = dp(440);
            maxHCap = dp(360);
        } else if (sizePref == 2) {
            widthRatio = parentW < dp(500) ? 0.96f : 0.86f;
            heightRatio = parentH < dp(420) ? 0.92f : 0.88f;
            maxWCap = dp(760);
            maxHCap = dp(600);
        }

        int w = Math.min(parentW, Math.min(maxWCap, Math.max(dp(260), (int) (parentW * widthRatio))));
        int h = Math.min(parentH, Math.min(maxHCap, Math.max(dp(220), (int) (parentH * heightRatio))));

        int offset = (windows.size() % 5) * dp(18);
        int maxX = Math.max(0, parentW - w);
        int maxY = Math.max(0, parentH - h);
        int x = Math.max(0, Math.min(maxX, (parentW - w) / 2 + offset - dp(16)));
        int y = Math.max(0, Math.min(maxY, (parentH - h) / 2 + offset - dp(12)));

        int[] remembered = config.getSavedWindowBounds(appKey);
        if (!startMaximized && remembered != null && remembered[2] >= dp(240) && remembered[3] >= dp(200)) {
            w = Math.min(parentW, remembered[2]);
            h = Math.min(parentH, remembered[3]);
            x = Math.max(0, Math.min(Math.max(0, parentW - w), remembered[0]));
            y = Math.max(0, Math.min(Math.max(0, parentH - h), remembered[1]));
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                startMaximized ? parentW : w,
                startMaximized ? parentH : h);
        lp.leftMargin = startMaximized ? 0 : x;
        lp.topMargin = startMaximized ? 0 : y;
        winRoot.setLayoutParams(lp);

        WindowInfo info = new WindowInfo(UUID.randomUUID().toString(), appKey, title, iconResId, winRoot);
        info.savedX = x;
        info.savedY = y;
        info.savedWidth = w;
        info.savedHeight = h;
        info.isMaximized = startMaximized;

        winRoot.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                focusWindow(info);
            }
            return false;
        });

        setupTitleBarDrag(titleBar, info);
        setupResizeGrip(resizeGrip, info);

        btnMin.setOnClickListener(v -> minimizeWindow(info));
        btnMax.setOnClickListener(v -> toggleMaximize(info));
        btnSnapLeft.setOnClickListener(v -> snapLeft(info));
        btnSnapRight.setOnClickListener(v -> snapRight(info));
        btnClose.setOnClickListener(v -> closeWindow(info));

        container.addView(winRoot);
        windows.add(info);
        showDesktopSavedIds.clear();
        focusWindow(info);

        if (config.isWindowAnimationEnabled() && !config.isReduceAnimations() && !config.isLowRamMode(context)) {
            winRoot.setAlpha(0f);
            winRoot.setScaleX(0.96f);
            winRoot.setScaleY(0.96f);
            winRoot.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(150).start();
        }

        notifyChanged();
        return info;
    }

    private void setupTitleBarDrag(View titleBar, WindowInfo info) {
        final float[] startRaw = new float[2];
        final int[] startMargin = new int[2];
        titleBar.setOnTouchListener((v, event) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    focusWindow(info);
                    startRaw[0] = event.getRawX();
                    startRaw[1] = event.getRawY();
                    startMargin[0] = lp.leftMargin;
                    startMargin[1] = lp.topMargin;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (info.isMaximized || info.snapState != 0) {
                        info.isMaximized = false;
                        info.snapState = 0;
                        lp.width = Math.min(getAvailableWidth(), Math.max(dp(240), info.savedWidth));
                        lp.height = Math.min(getAvailableHeight(), Math.max(dp(200), info.savedHeight));
                    }
                    int containerW = getAvailableWidth();
                    int containerH = getAvailableHeight();
                    int curW = lp.width > 0 ? lp.width : info.windowRootView.getWidth();
                    int curH = lp.height > 0 ? lp.height : info.windowRootView.getHeight();
                    int maxX = Math.max(0, containerW - curW);
                    int maxY = Math.max(0, containerH - curH);

                    int dx = (int) (event.getRawX() - startRaw[0]);
                    int dy = (int) (event.getRawY() - startRaw[1]);
                    lp.leftMargin = Math.max(0, Math.min(maxX, startMargin[0] + dx));
                    lp.topMargin = Math.max(0, Math.min(maxY, startMargin[1] + dy));
                    info.windowRootView.setLayoutParams(lp);
                    if (config.isSnapLayoutEnabled()) {
                        showSnapPreviewIfEdge(event.getRawX());
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    hideSnapPreview();
                    int cw = container.getWidth();
                    if (config.isSnapLayoutEnabled() && cw > 0) {
                        int[] loc = new int[2];
                        container.getLocationOnScreen(loc);
                        float localX = event.getRawX() - loc[0];
                        if (localX < dp(24)) {
                            snapLeft(info);
                            return true;
                        } else if (localX > cw - dp(24)) {
                            snapRight(info);
                            return true;
                        }
                    }
                    info.savedX = lp.leftMargin;
                    info.savedY = lp.topMargin;
                    config.saveWindowBounds(info.appKey, info.savedX, info.savedY, info.savedWidth, info.savedHeight);
                    return true;
            }
            return false;
        });
    }

    private void setupResizeGrip(View grip, WindowInfo info) {
        final float[] startRaw = new float[2];
        final int[] startSize = new int[2];
        grip.setOnTouchListener((v, event) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    focusWindow(info);
                    startRaw[0] = event.getRawX();
                    startRaw[1] = event.getRawY();
                    startSize[0] = lp.width > 0 ? lp.width : info.windowRootView.getWidth();
                    startSize[1] = lp.height > 0 ? lp.height : info.windowRootView.getHeight();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    info.isMaximized = false;
                    info.snapState = 0;
                    int containerW = getAvailableWidth();
                    int containerH = getAvailableHeight();
                    int availW = Math.max(dp(200), containerW - Math.max(0, lp.leftMargin));
                    int availH = Math.max(dp(180), containerH - Math.max(0, lp.topMargin));
                    int minW = Math.min(dp(240), availW);
                    int minH = Math.min(dp(200), availH);

                    int nw = startSize[0] + (int) (event.getRawX() - startRaw[0]);
                    int nh = startSize[1] + (int) (event.getRawY() - startRaw[1]);
                    lp.width = Math.max(minW, Math.min(availW, nw));
                    lp.height = Math.max(minH, Math.min(availH, nh));
                    info.savedWidth = lp.width;
                    info.savedHeight = lp.height;
                    info.windowRootView.setLayoutParams(lp);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    config.saveWindowBounds(info.appKey, info.savedX, info.savedY, info.savedWidth, info.savedHeight);
                    return true;
            }
            return false;
        });
    }

    private void showSnapPreviewIfEdge(float rawX) {
        if (snapPreview == null || container.getWidth() <= 0) return;
        int w = container.getWidth();
        int[] loc = new int[2];
        container.getLocationOnScreen(loc);
        float localX = rawX - loc[0];
        if (localX < dp(24)) {
            snapPreview.setVisibility(View.VISIBLE);
            snapPreview.setX(0);
            snapPreview.getLayoutParams().width = w / 2;
            snapPreview.requestLayout();
        } else if (localX > w - dp(24)) {
            snapPreview.setVisibility(View.VISIBLE);
            snapPreview.setX(w / 2f);
            snapPreview.getLayoutParams().width = w / 2;
            snapPreview.requestLayout();
        } else {
            hideSnapPreview();
        }
    }

    private void hideSnapPreview() {
        if (snapPreview != null) snapPreview.setVisibility(View.GONE);
    }

    public void focusWindow(WindowInfo info) {
        if (info == null) return;
        info.isMinimized = false;
        info.windowRootView.setVisibility(View.VISIBLE);
        info.windowRootView.bringToFront();
        activeWindow = info;
        updateWindowElevations();
        notifyChanged();
    }

    private void updateWindowElevations() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return;
        boolean shadow = config.isWindowShadowEnabled();
        for (WindowInfo w : windows) {
            if (w.windowRootView != null) {
                if (!shadow) {
                    w.windowRootView.setElevation(0f);
                } else {
                    w.windowRootView.setElevation(w == activeWindow ? dp(14) : dp(6));
                }
            }
        }
    }

    public void reapplyAppearanceToOpenWindows() {
        boolean rounded = config.isRoundedCornersEnabled();
        boolean dark = com.aazid.hyperdesk.utils.ThemeHelper.isDarkThemeActive(context, config);
        int cardBg = context.getResources().getColor(R.color.art_surface_card);
        int borderColor = context.getResources().getColor(R.color.art_border);
        if (config.isWindowTransparencyEnabled() && config.isTransparencyEnabled()) {
            cardBg = dark ? 0xEB202836 : 0xF2FFFFFF;
        }
        boolean snapEnabled = config.isSnapLayoutEnabled();
        for (WindowInfo w : windows) {
            if (w.windowRootView == null) continue;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                w.windowRootView.setClipToOutline(rounded);
            }
            w.windowRootView.setBackground(com.aazid.hyperdesk.utils.ThemeHelper.createRoundedSolidDrawable(
                    cardBg, borderColor, dp(1), rounded ? dp(12) : 0f));
            View snapL = w.windowRootView.findViewById(R.id.btnWindowSnapLeft);
            View snapR = w.windowRootView.findViewById(R.id.btnWindowSnapRight);
            if (snapL != null) snapL.setVisibility(snapEnabled ? View.VISIBLE : View.GONE);
            if (snapR != null) snapR.setVisibility(snapEnabled ? View.VISIBLE : View.GONE);
        }
        updateWindowElevations();
    }

    public void restoreAndFocus(WindowInfo info) {
        focusWindow(info);
    }

    public void minimizeWindow(WindowInfo info) {
        info.isMinimized = true;
        info.windowRootView.setVisibility(View.GONE);
        if (activeWindow == info) {
            activeWindow = findTopVisibleWindow();
            updateWindowElevations();
        }
        notifyChanged();
    }

    private WindowInfo findTopVisibleWindow() {
        for (int i = windows.size() - 1; i >= 0; i--) {
            WindowInfo w = windows.get(i);
            if (!w.isMinimized) return w;
        }
        return null;
    }

    public void toggleShowDesktop() {
        boolean anyVisible = false;
        for (WindowInfo w : windows) {
            if (!w.isMinimized) {
                anyVisible = true;
                break;
            }
        }
        if (anyVisible) {
            showDesktopSavedIds.clear();
            for (WindowInfo w : windows) {
                if (!w.isMinimized) {
                    showDesktopSavedIds.add(w.id);
                    w.isMinimized = true;
                    w.windowRootView.setVisibility(View.GONE);
                }
            }
            activeWindow = null;
        } else if (!showDesktopSavedIds.isEmpty()) {
            WindowInfo lastRestored = null;
            for (WindowInfo w : windows) {
                if (showDesktopSavedIds.contains(w.id)) {
                    w.isMinimized = false;
                    w.windowRootView.setVisibility(View.VISIBLE);
                    w.windowRootView.bringToFront();
                    lastRestored = w;
                }
            }
            showDesktopSavedIds.clear();
            activeWindow = lastRestored;
            updateWindowElevations();
        }
        notifyChanged();
    }

    public void toggleMaximize(WindowInfo info) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
        int maxW = getAvailableWidth();
        int maxH = getAvailableHeight();
        if (info.isMaximized) {
            info.isMaximized = false;
            info.snapState = 0;
            lp.width = Math.min(maxW, Math.max(dp(240), info.savedWidth));
            lp.height = Math.min(maxH, Math.max(dp(200), info.savedHeight));
            lp.leftMargin = Math.max(0, Math.min(Math.max(0, maxW - lp.width), info.savedX));
            lp.topMargin = Math.max(0, Math.min(Math.max(0, maxH - lp.height), info.savedY));
        } else {
            if (info.snapState == 0) {
                info.savedX = lp.leftMargin;
                info.savedY = lp.topMargin;
                info.savedWidth = lp.width;
                info.savedHeight = lp.height;
            }
            info.isMaximized = true;
            info.snapState = 0;
            lp.leftMargin = 0;
            lp.topMargin = 0;
            lp.width = maxW;
            lp.height = maxH;
        }
        info.windowRootView.setLayoutParams(lp);
        focusWindow(info);
    }

    public void snapLeft(WindowInfo info) {
        int maxW = getAvailableWidth();
        int maxH = getAvailableHeight();
        int half = Math.min(maxW, Math.max(Math.min(dp(180), maxW), maxW / 2));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
        info.isMaximized = false;
        info.snapState = 1;
        lp.leftMargin = 0;
        lp.topMargin = 0;
        lp.width = half;
        lp.height = maxH;
        info.windowRootView.setLayoutParams(lp);
        focusWindow(info);
    }

    public void snapRight(WindowInfo info) {
        int maxW = getAvailableWidth();
        int maxH = getAvailableHeight();
        int half = Math.min(maxW, Math.max(Math.min(dp(180), maxW), maxW / 2));
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
        info.isMaximized = false;
        info.snapState = 2;
        lp.leftMargin = Math.max(0, maxW - half);
        lp.topMargin = 0;
        lp.width = half;
        lp.height = maxH;
        info.windowRootView.setLayoutParams(lp);
        focusWindow(info);
    }

    public void reclampWindowsToContainer() {
        int maxW = container.getWidth();
        int maxH = container.getHeight();
        if (maxW <= 0 || maxH <= 0) return;
        for (WindowInfo info : windows) {
            if (info.windowRootView == null) continue;
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) info.windowRootView.getLayoutParams();
            if (info.isMaximized) {
                lp.leftMargin = 0;
                lp.topMargin = 0;
                lp.width = maxW;
                lp.height = maxH;
            } else if (info.snapState == 1) {
                int half = Math.min(maxW, Math.max(Math.min(dp(180), maxW), maxW / 2));
                lp.leftMargin = 0;
                lp.topMargin = 0;
                lp.width = half;
                lp.height = maxH;
            } else if (info.snapState == 2) {
                int half = Math.min(maxW, Math.max(Math.min(dp(180), maxW), maxW / 2));
                lp.leftMargin = Math.max(0, maxW - half);
                lp.topMargin = 0;
                lp.width = half;
                lp.height = maxH;
            } else {
                int curW = lp.width > 0 ? lp.width : dp(300);
                int curH = lp.height > 0 ? lp.height : dp(260);
                lp.width = Math.min(maxW, Math.max(Math.min(dp(240), maxW), curW));
                lp.height = Math.min(maxH, Math.max(Math.min(dp(200), maxH), curH));
                lp.leftMargin = Math.max(0, Math.min(Math.max(0, maxW - lp.width), lp.leftMargin));
                lp.topMargin = Math.max(0, Math.min(Math.max(0, maxH - lp.height), lp.topMargin));
                info.savedX = lp.leftMargin;
                info.savedY = lp.topMargin;
                info.savedWidth = lp.width;
                info.savedHeight = lp.height;
            }
            info.windowRootView.setLayoutParams(lp);
        }
    }

    public void closeWindow(WindowInfo info) {
        if (info != null && !info.isMaximized && info.snapState == 0) {
            config.saveWindowBounds(info.appKey, info.savedX, info.savedY, info.savedWidth, info.savedHeight);
        }
        container.removeView(info.windowRootView);
        windows.remove(info);
        showDesktopSavedIds.remove(info.id);
        if (activeWindow == info) {
            activeWindow = findTopVisibleWindow();
            updateWindowElevations();
        }
        notifyChanged();
    }

    public void toggleOrFocusByKey(String appKey) {
        for (WindowInfo w : windows) {
            if (appKey.equals(w.appKey)) {
                if (w.isMinimized || activeWindow != w) {
                    focusWindow(w);
                } else {
                    minimizeWindow(w);
                }
                return;
            }
        }
    }

    private int dp(int v) {
        return Math.round(v * context.getResources().getDisplayMetrics().density);
    }
}
