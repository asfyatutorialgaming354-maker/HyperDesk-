package com.aazid.hyperdesk;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.SystemTrayHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class StartMenuManager {
    public interface StartMenuCallback {
        void onLaunchApp(AppEntry app);
        void onAddToDesktop(AppEntry app);
        void onPinToggle(AppEntry app);
        void onChangeIconRequest(AppEntry app);
        void onOpenSettings();
        void onOpenAiAssistant();
        void onOpenRecentFile(String filePath);
        void onSearchWeb(String query);
        void onCloseStartMenu();
        void onRestartLauncher();
        void onAppCustomizationChanged();
    }

    private final Context context;
    private final View rootView;
    private final AppManager appManager;
    private final ConfigManager config;
    private final StartMenuCallback callback;

    private final EditText etSearch;
    private final TextView tvSectionTitle;
    private final Button btnToggleAllApps;
    private final View pinnedContainer;
    private final RecyclerView rvPinned;
    private final RecyclerView rvRecommended;
    private final RecyclerView rvAllApps;
    private final TextView tvUserName;
    private final TextView tvUserSubtitle;
    private final TextView tvFooterInfo;

    private boolean showingAllApps = false;
    private final AppGridAdapter pinnedAdapter;
    private final AppGridAdapter allAppsAdapter;
    private final RecommendedAdapter recommendedAdapter;

    public StartMenuManager(Context context, View rootView, AppManager appManager, StartMenuCallback callback) {
        this.context = context;
        this.rootView = rootView;
        this.appManager = appManager;
        this.config = new ConfigManager(context);
        this.callback = callback;

        this.etSearch = rootView.findViewById(R.id.etStartSearch);
        this.tvSectionTitle = rootView.findViewById(R.id.tvStartSectionTitle);
        this.btnToggleAllApps = rootView.findViewById(R.id.btnToggleAllApps);
        this.pinnedContainer = rootView.findViewById(R.id.startPinnedContainer);
        this.rvPinned = rootView.findViewById(R.id.rvStartPinned);
        this.rvRecommended = rootView.findViewById(R.id.rvStartRecommended);
        this.rvAllApps = rootView.findViewById(R.id.rvStartAllApps);
        this.tvUserName = rootView.findViewById(R.id.tvStartUserName);
        this.tvUserSubtitle = rootView.findViewById(R.id.tvStartUserSubtitle);
        this.tvFooterInfo = rootView.findViewById(R.id.tvStartFooterInfo);

        View btnProfile = rootView.findViewById(R.id.btnStartProfile);
        ImageButton btnClose = rootView.findViewById(R.id.btnCloseStartMenu);
        ImageButton btnSettings = rootView.findViewById(R.id.btnStartSettings);
        ImageButton btnPower = rootView.findViewById(R.id.btnStartPower);

        this.pinnedAdapter = new AppGridAdapter();
        this.allAppsAdapter = new AppGridAdapter();
        this.recommendedAdapter = new RecommendedAdapter();

        int spans = computeGridSpanCount();
        rvPinned.setLayoutManager(new GridLayoutManager(context, spans));
        rvPinned.setAdapter(pinnedAdapter);

        rvAllApps.setLayoutManager(new GridLayoutManager(context, spans));
        rvAllApps.setAdapter(allAppsAdapter);

        rvRecommended.setLayoutManager(new LinearLayoutManager(context));
        rvRecommended.setAdapter(recommendedAdapter);

        btnToggleAllApps.setOnClickListener(v -> {
            showingAllApps = !showingAllApps;
            updateViewMode();
        });

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> callback.onCloseStartMenu());
        }

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim();
                if (q.isEmpty()) {
                    updateViewMode();
                } else {
                    pinnedContainer.setVisibility(View.GONE);
                    rvAllApps.setVisibility(View.VISIBLE);
                    tvSectionTitle.setText("Search Results");
                    allAppsAdapter.submitList(appManager.searchApps(q));
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                String q = etSearch.getText().toString().trim();
                List<AppEntry> matches = appManager.searchApps(q);
                if (!matches.isEmpty()) {
                    callback.onLaunchApp(matches.get(0));
                    callback.onCloseStartMenu();
                } else if (!q.isEmpty() && config.isStartSearchSuggestions()) {
                    callback.onSearchWeb(q);
                    callback.onCloseStartMenu();
                }
                return true;
            }
            return false;
        });

        View btnAi = rootView.findViewById(R.id.btnStartAi);
        if (btnAi != null) {
            btnAi.setOnClickListener(v -> {
                callback.onCloseStartMenu();
                callback.onOpenAiAssistant();
            });
        }
        btnProfile.setOnClickListener(v -> showEditProfileDialog());
        btnSettings.setOnClickListener(v -> {
            callback.onCloseStartMenu();
            callback.onOpenSettings();
        });
        btnPower.setOnClickListener(this::showPowerMenu);

        refresh();
    }

    private int computeGridSpanCount() {
        Configuration cfg = context.getResources().getConfiguration();
        int base = cfg.screenWidthDp >= 600 ? 5 : 4;
        if (config != null && config.getStartMenuLayout() == 1) {
            return Math.min(6, base + 1);
        }
        return base;
    }

    public void focusSearch() {
        etSearch.requestFocus();
    }

    public void openDefault() {
        showingAllApps = false;
        if (!etSearch.getText().toString().isEmpty()) {
            etSearch.setText("");
        }
        refresh();
    }

    public void openAllApps() {
        showingAllApps = true;
        if (!etSearch.getText().toString().isEmpty()) {
            etSearch.setText("");
        }
        refresh();
    }

    public void refresh() {
        View btnProfile = rootView.findViewById(R.id.btnStartProfile);
        if (btnProfile != null) {
            btnProfile.setVisibility(config.isShowProfileInStart() ? View.VISIBLE : View.INVISIBLE);
        }
        ImageView ivAvatar = rootView.findViewById(R.id.ivStartUserAvatar);
        if (ivAvatar != null) {
            String avatarUri = config.getUserAvatarUri();
            android.graphics.Bitmap bmp = (avatarUri != null && !avatarUri.isEmpty())
                    ? com.aazid.hyperdesk.utils.IconCache.loadBitmapFromUri(context, avatarUri, 128)
                    : null;
            if (bmp != null) {
                ivAvatar.setImageBitmap(bmp);
            } else {
                ivAvatar.setImageResource(R.drawable.ic_user_avatar);
            }
        }
        ImageButton btnPower = rootView.findViewById(R.id.btnStartPower);
        if (btnPower != null) {
            btnPower.setVisibility(config.isStartShowPowerMenu() ? View.VISIBLE : View.GONE);
        }

        tvUserName.setText(config.getUserName());
        if (tvUserSubtitle != null) {
            boolean isDefault = SystemTrayHelper.isHyperDeskDefaultLauncher(context);
            if (config.isShowDeviceName()) {
                tvUserSubtitle.setText(config.getDeviceName() + (isDefault ? " · Default" : ""));
            } else {
                tvUserSubtitle.setText(isDefault ? "Default Desktop Launcher" : "HyperDesk Workspace");
            }
        }
        int spans = computeGridSpanCount();
        if (rvPinned.getLayoutManager() instanceof GridLayoutManager) {
            ((GridLayoutManager) rvPinned.getLayoutManager()).setSpanCount(spans);
        }
        if (rvAllApps.getLayoutManager() instanceof GridLayoutManager) {
            ((GridLayoutManager) rvAllApps.getLayoutManager()).setSpanCount(spans);
        }

        int layoutMode = config.getStartMenuLayout();
        boolean showRec = config.isStartShowRecommended() && layoutMode != 2;
        if (rvRecommended != null) {
            rvRecommended.setVisibility(showRec ? View.VISIBLE : View.GONE);
        }
        View recParent = rvRecommended != null ? (View) rvRecommended.getParent() : null;
        if (recParent instanceof android.widget.LinearLayout) {
            android.widget.LinearLayout ll = (android.widget.LinearLayout) recParent;
            for (int i = 0; i < ll.getChildCount(); i++) {
                View c = ll.getChildAt(i);
                if (c instanceof TextView) {
                    c.setVisibility(showRec ? View.VISIBLE : View.GONE);
                }
            }
        }

        List<AppEntry> pinned = new ArrayList<>();
        for (String key : config.getPinnedApps()) {
            if (!appManager.isAppAvailable(key)) continue;
            AppEntry app = appManager.findByKey(key);
            if (app != null) pinned.add(app);
        }
        List<AppEntry> all = appManager.getCachedApps();
        pinnedAdapter.submitList(pinned);
        allAppsAdapter.submitList(all);
        recommendedAdapter.refresh();
        if (tvFooterInfo != null) {
            tvFooterInfo.setText(all.size() + " apps · " + pinned.size() + " pinned");
        }
        updateViewMode();
    }

    private void updateViewMode() {
        if (showingAllApps) {
            pinnedContainer.setVisibility(View.GONE);
            rvAllApps.setVisibility(View.VISIBLE);
            tvSectionTitle.setText(R.string.start_all_apps);
            btnToggleAllApps.setText(R.string.start_back);
        } else {
            pinnedContainer.setVisibility(View.VISIBLE);
            rvAllApps.setVisibility(View.GONE);
            tvSectionTitle.setText(R.string.start_pinned);
            btnToggleAllApps.setText(R.string.start_all_apps);
        }
    }

    private void showEditProfileDialog() {
        EditText input = new EditText(context);
        input.setText(config.getUserName());
        new AlertDialog.Builder(context)
                .setTitle("User Profile Name")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        config.setUserName(name);
                        tvUserName.setText(name);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPowerMenu(View anchor) {
        PopupMenu popup = new PopupMenu(context, anchor);
        popup.getMenu().add(0, 1, 0, "Restart HyperDesk Launcher");
        popup.getMenu().add(0, 2, 1, "System Home Settings");
        popup.getMenu().add(0, 3, 2, "Sleep / Return to System");
        popup.setOnMenuItemClickListener(item -> {
            callback.onCloseStartMenu();
            if (item.getItemId() == 1) {
                callback.onRestartLauncher();
            } else if (item.getItemId() == 2) {
                SystemTrayHelper.openAndroidSettings(context, android.provider.Settings.ACTION_HOME_SETTINGS);
            } else if (item.getItemId() == 3) {
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(home);
            }
            return true;
        });
        popup.show();
    }

    private void showAppContextMenu(View anchor, AppEntry app) {
        PopupMenu menu = new PopupMenu(context, anchor);
        menu.getMenu().add(0, 1, 0, R.string.open);
        menu.getMenu().add(0, 2, 1, "Add to Desktop");
        boolean pinned = config.getPinnedApps().contains(app.getUniqueKey());
        menu.getMenu().add(0, 3, 2, pinned ? "Unpin from Start & Taskbar" : "Pin to Start & Taskbar");
        menu.getMenu().add(0, 4, 3, "Change Shortcut Icon");
        menu.getMenu().add(0, 7, 4, "Rename Shortcut");
        menu.getMenu().add(0, 8, 5, "Reset Icon & Name");
        if (app.isResolvedExternal()) {
            menu.getMenu().add(0, 5, 6, "Application Info");
            menu.getMenu().add(0, 6, 7, "Uninstall");
        }
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    callback.onLaunchApp(app);
                    callback.onCloseStartMenu();
                    break;
                case 2:
                    callback.onAddToDesktop(app);
                    Toast.makeText(context, "Added " + app.label + " to Desktop", Toast.LENGTH_SHORT).show();
                    break;
                case 3:
                    callback.onPinToggle(app);
                    refresh();
                    break;
                case 4:
                    callback.onChangeIconRequest(app);
                    break;
                case 5:
                    if (app.isResolvedExternal()) appManager.openAppInfo(app.packageName);
                    break;
                case 6:
                    if (app.isResolvedExternal()) appManager.uninstallApp(app.packageName);
                    break;
                case 7:
                    promptRenameApp(app);
                    break;
                case 8:
                    config.setCustomIconUri(app.getUniqueKey(), "");
                    config.setCustomAppLabel(app.getUniqueKey(), "");
                    if (app.originalLabel != null && !app.originalLabel.isEmpty()) {
                        app.label = app.originalLabel;
                    }
                    refresh();
                    callback.onAppCustomizationChanged();
                    Toast.makeText(context, "Shortcut restored to default", Toast.LENGTH_SHORT).show();
                    break;
            }
            return true;
        });
        menu.show();
    }

    private void promptRenameApp(AppEntry app) {
        EditText input = new EditText(context);
        input.setText(app.label);
        new AlertDialog.Builder(context)
                .setTitle("Rename Shortcut")
                .setView(input)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String name = input.getText().toString().trim();
                    config.setCustomAppLabel(app.getUniqueKey(), name);
                    app.label = name.isEmpty() ? app.label : name;
                    refresh();
                    callback.onAppCustomizationChanged();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private class AppGridAdapter extends RecyclerView.Adapter<AppGridAdapter.VH> {
        private final List<AppEntry> items = new ArrayList<>();

        void submitList(List<AppEntry> data) {
            items.clear();
            items.addAll(data);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app_grid, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            AppEntry app = items.get(pos);
            h.tvLabel.setText(app.label);
            h.ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            h.ivIcon.setAdjustViewBounds(true);
            appManager.bindAppIcon(h.ivIcon, app);
            if (config.isNotifBadgeEnabled() && app.notificationCount > 0) {
                h.tvBadge.setVisibility(View.VISIBLE);
                h.tvBadge.setText(String.valueOf(app.notificationCount));
            } else {
                h.tvBadge.setVisibility(View.GONE);
            }
            h.itemView.setOnClickListener(v -> {
                callback.onLaunchApp(app);
                callback.onCloseStartMenu();
            });
            h.itemView.setOnLongClickListener(v -> {
                showAppContextMenu(v, app);
                return true;
            });
            h.itemView.setOnGenericMotionListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_BUTTON_PRESS
                        && event.getButtonState() == MotionEvent.BUTTON_SECONDARY) {
                    showAppContextMenu(v, app);
                    return true;
                }
                return false;
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvLabel;
            TextView tvBadge;
            VH(@NonNull View v) {
                super(v);
                ivIcon = v.findViewById(R.id.ivAppIcon);
                tvLabel = v.findViewById(R.id.tvAppLabel);
                tvBadge = v.findViewById(R.id.tvAppBadge);
            }
        }
    }

    private class RecommendedAdapter extends RecyclerView.Adapter<RecommendedAdapter.VH> {
        private final List<RecommendedRow> rows = new ArrayList<>();

        void refresh() {
            rows.clear();
            if (config.isStartShowRecent()) {
                for (String path : config.getRecentFiles()) {
                    rows.add(new RecommendedRow(new File(path).getName(), "Recent file · " + path, null, path));
                }
            }
            if (config.isStartShowRecommended()) {
                for (AppEntry app : appManager.getRecommendedApps()) {
                    if (rows.size() >= 8) break;
                    String sub = app.isBuiltin
                            ? "HyperDesk system app"
                            : (app.isExternalPreset ? "Android default app" : "Frequently used");
                    rows.add(new RecommendedRow(app.label, sub, app, null));
                }
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_file_entry, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            RecommendedRow row = rows.get(pos);
            h.tvName.setText(row.title);
            h.tvMeta.setText(row.subtitle);
            h.ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            h.ivIcon.setAdjustViewBounds(true);
            h.ivIcon.setTag(R.id.art_icon_tag, null);
            h.tvMeta.setTag(R.id.art_icon_tag, null);

            if (row.app != null) {
                appManager.bindAppIcon(h.ivIcon, row.app);
                h.itemView.setOnClickListener(v -> {
                    callback.onLaunchApp(row.app);
                    callback.onCloseStartMenu();
                });
            } else {
                String lower = row.filePath != null ? row.filePath.toLowerCase(Locale.US) : "";
                if (lower.endsWith(".apk")) {
                    appManager.bindApkFileIcon(h.ivIcon, h.tvMeta, row.filePath, "APK · " + row.filePath);
                } else if (lower.endsWith(".pdf")) {
                    h.ivIcon.setImageResource(R.drawable.ic_pdf);
                } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
                    h.ivIcon.setImageResource(R.drawable.ic_photos);
                } else if (lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".m4a") || lower.endsWith(".ogg")) {
                    h.ivIcon.setImageResource(R.drawable.ic_music);
                } else if (lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".webm")) {
                    h.ivIcon.setImageResource(R.drawable.ic_video);
                } else {
                    h.ivIcon.setImageResource(R.drawable.ic_text_editor);
                }
                h.itemView.setOnClickListener(v -> {
                    callback.onOpenRecentFile(row.filePath);
                    callback.onCloseStartMenu();
                });
            }
        }

        @Override
        public int getItemCount() { return rows.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvName;
            TextView tvMeta;
            VH(@NonNull View v) {
                super(v);
                ivIcon = v.findViewById(R.id.ivFileIcon);
                tvName = v.findViewById(R.id.tvFileName);
                tvMeta = v.findViewById(R.id.tvFileMeta);
            }
        }
    }

    private static class RecommendedRow {
        String title;
        String subtitle;
        AppEntry app;
        String filePath;
        RecommendedRow(String t, String s, AppEntry a, String f) {
            title = t; subtitle = s; app = a; filePath = f;
        }
    }
}
