package com.aazid.hyperdesk;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.settings.SettingsCategory;
import com.aazid.hyperdesk.settings.SettingsPagesRenderer;
import com.aazid.hyperdesk.settings.SettingsUiBuilder;
import com.aazid.hyperdesk.utils.BackupHelper;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.IconCache;
import com.aazid.hyperdesk.utils.LocaleHelper;
import com.aazid.hyperdesk.utils.ThemeHelper;

public class SettingsActivity extends AppCompatActivity implements SettingsPagesRenderer.SettingsHost {

    public static final String EXTRA_CATEGORY = "extra_settings_category";
    public static final String EXTRA_FOCUS_AI = "extra_focus_ai";
    private static final String STATE_CATEGORY = "selected_category";
    private static final String STATE_PREVIEW_THEME = "preview_theme_mode";
    private static final String STATE_PENDING_LANG = "pending_language";

    private ConfigManager config;
    private AppManager appManager;
    private SettingsUiBuilder uiBuilder;
    private SettingsPagesRenderer pagesRenderer;

    private LinearLayout settingsMainSplit;
    private LinearLayout settingsSidebar;
    private LinearLayout settingsNavList;
    private LinearLayout settingsNavFooter;
    private View settingsMobileBar;
    private TextView tvMobileTitle;
    private FrameLayout settingsDrawerOverlay;
    private FrameLayout settingsDrawerHost;
    private ImageButton btnSidebarCloseDrawer;

    private ImageView ivSidebarAvatar;
    private TextView tvSidebarUserName;
    private TextView tvSidebarDeviceName;
    private EditText etSearch;
    private ImageButton btnClearSearch;

    private TextView tvBreadcrumb;
    private TextView tvPageTitle;
    private TextView tvPageDesc;
    private ScrollView contentScroll;
    private LinearLayout contentContainer;

    private SettingsCategory currentCategory = SettingsCategory.HOME;
    private int previewThemeMode = 0;
    private String pendingLanguageCode = LocaleHelper.LANG_SYSTEM;
    private String currentSearchQuery = "";
    private AppEntry pendingIconApp;
    private boolean focusAiPending = false;

    private final ActivityResultLauncher<String> wallpaperPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    persistReadPermission(uri);
                    config.setWallpaperUri(uri.toString());
                    Toast.makeText(this, "Custom wallpaper applied", Toast.LENGTH_SHORT).show();
                    rerenderCurrentPage();
                }
            }
    );

    private final ActivityResultLauncher<String> avatarPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    persistReadPermission(uri);
                    config.setUserAvatarUri(uri.toString());
                    Toast.makeText(this, "Profile picture updated", Toast.LENGTH_SHORT).show();
                    refreshSidebar();
                    rerenderCurrentPage();
                }
            }
    );

    private final ActivityResultLauncher<String> customAppIconPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && pendingIconApp != null) {
                    persistReadPermission(uri);
                    config.setCustomIconUri(pendingIconApp.getUniqueKey(), uri.toString());
                    Toast.makeText(this, "Updated icon for " + pendingIconApp.label, Toast.LENGTH_SHORT).show();
                    pendingIconApp = null;
                    rerenderCurrentPage();
                }
            }
    );

    private final ActivityResultLauncher<Intent> exportBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    boolean ok = BackupHelper.exportToUri(this, uri, config);
                    Toast.makeText(this, ok ? "Backup exported" : "Export failed", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<Intent> importBackupLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    boolean ok = BackupHelper.importFromUri(this, uri, config);
                    Toast.makeText(this, ok ? "Backup imported" : "Invalid backup file", Toast.LENGTH_SHORT).show();
                    if (ok) {
                        LocaleHelper.applyLanguage(config);
                        ThemeHelper.applyNightMode(config);
                        recreate();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        config = new ConfigManager(this);
        LocaleHelper.applyLanguage(config);
        ThemeHelper.applyNightMode(config);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        if (savedInstanceState != null) {
            String catName = savedInstanceState.getString(STATE_CATEGORY, SettingsCategory.HOME.name());
            try {
                currentCategory = SettingsCategory.valueOf(catName);
            } catch (IllegalArgumentException ignored) {
                currentCategory = SettingsCategory.HOME;
            }
            previewThemeMode = savedInstanceState.getInt(STATE_PREVIEW_THEME, config.getThemeMode());
            pendingLanguageCode = savedInstanceState.getString(STATE_PENDING_LANG, config.getLanguageCode());
        } else {
            String extraCat = getIntent() != null ? getIntent().getStringExtra(EXTRA_CATEGORY) : null;
            if (extraCat != null && !extraCat.isEmpty()) {
                try {
                    currentCategory = SettingsCategory.valueOf(extraCat);
                } catch (IllegalArgumentException ignored) {
                    currentCategory = SettingsCategory.HOME;
                }
            }
            previewThemeMode = config.getThemeMode();
            pendingLanguageCode = config.getLanguageCode();
            focusAiPending = getIntent() != null && getIntent().getBooleanExtra(EXTRA_FOCUS_AI, false);
        }

        appManager = new AppManager(this);
        uiBuilder = new SettingsUiBuilder(this, config);
        pagesRenderer = new SettingsPagesRenderer(this, config, appManager, uiBuilder, this);

        bindViews();
        bindEvents();
        updateResponsiveLayout();
        refreshSidebar();
        renderCurrentView();

        appManager.loadInstalledAppsAsync(apps -> {
            if (currentCategory == SettingsCategory.APPS && currentSearchQuery.isEmpty()) {
                rerenderCurrentPage();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (settingsDrawerOverlay.getVisibility() == View.VISIBLE) {
                    closeDrawer();
                } else if (!currentSearchQuery.isEmpty()) {
                    etSearch.setText("");
                } else if (currentCategory != SettingsCategory.HOME) {
                    navigateTo(SettingsCategory.HOME);
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CATEGORY, currentCategory.name());
        outState.putInt(STATE_PREVIEW_THEME, previewThemeMode);
        outState.putString(STATE_PENDING_LANG, pendingLanguageCode);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateResponsiveLayout();
    }

    private void bindViews() {
        settingsMainSplit = findViewById(R.id.settingsMainSplit);
        settingsSidebar = findViewById(R.id.settingsSidebar);
        settingsNavList = findViewById(R.id.settingsNavList);
        settingsNavFooter = findViewById(R.id.settingsNavFooter);
        settingsMobileBar = findViewById(R.id.settingsMobileBar);
        tvMobileTitle = findViewById(R.id.tvMobileTitle);
        settingsDrawerOverlay = findViewById(R.id.settingsDrawerOverlay);
        settingsDrawerHost = findViewById(R.id.settingsDrawerHost);
        btnSidebarCloseDrawer = findViewById(R.id.btnSidebarCloseDrawer);

        ivSidebarAvatar = findViewById(R.id.ivSidebarAvatar);
        tvSidebarUserName = findViewById(R.id.tvSidebarUserName);
        tvSidebarDeviceName = findViewById(R.id.tvSidebarDeviceName);
        etSearch = findViewById(R.id.etSettingsSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);

        tvBreadcrumb = findViewById(R.id.tvSettingsBreadcrumb);
        tvPageTitle = findViewById(R.id.tvSettingsPageTitle);
        tvPageDesc = findViewById(R.id.tvSettingsPageDesc);
        contentScroll = findViewById(R.id.settingsContentScroll);
        contentContainer = findViewById(R.id.settingsContentContainer);
    }

    private void bindEvents() {
        findViewById(R.id.btnSidebarBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnMobileBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnMobileDrawer).setOnClickListener(v -> openDrawer());
        findViewById(R.id.btnMobileSearch).setOnClickListener(v -> {
            openDrawer();
            etSearch.requestFocus();
        });
        findViewById(R.id.settingsDrawerScrim).setOnClickListener(v -> closeDrawer());
        btnSidebarCloseDrawer.setOnClickListener(v -> closeDrawer());

        findViewById(R.id.btnSidebarProfile).setOnClickListener(v -> navigateTo(SettingsCategory.PROFILE));

        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().trim();
                btnClearSearch.setVisibility(currentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                renderCurrentView();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private boolean isCompactScreen() {
        int sw = getResources().getConfiguration().screenWidthDp;
        return sw > 0 && sw < 600;
    }

    private void updateResponsiveLayout() {
        boolean compact = isCompactScreen();
        ViewGroup curParent = (ViewGroup) settingsSidebar.getParent();
        if (compact) {
            if (curParent != settingsDrawerHost) {
                if (curParent != null) curParent.removeView(settingsSidebar);
                settingsDrawerHost.addView(settingsSidebar, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
            settingsMobileBar.setVisibility(View.VISIBLE);
            btnSidebarCloseDrawer.setVisibility(View.VISIBLE);
            closeDrawer();
        } else {
            if (curParent != settingsMainSplit) {
                if (curParent != null) curParent.removeView(settingsSidebar);
                settingsMainSplit.addView(settingsSidebar, 0, new LinearLayout.LayoutParams(
                        dp(276), ViewGroup.LayoutParams.MATCH_PARENT));
            }
            settingsMobileBar.setVisibility(View.GONE);
            btnSidebarCloseDrawer.setVisibility(View.GONE);
            settingsDrawerOverlay.setVisibility(View.GONE);
        }
    }

    private void openDrawer() {
        if (isCompactScreen()) {
            settingsDrawerOverlay.setVisibility(View.VISIBLE);
        }
    }

    private void closeDrawer() {
        settingsDrawerOverlay.setVisibility(View.GONE);
    }

    @Override
    public void refreshSidebar() {
        tvSidebarUserName.setText(config.getUserName());
        tvSidebarDeviceName.setText(config.getDeviceName());
        String avatarUri = config.getUserAvatarUri();
        Bitmap bmp = (avatarUri != null && !avatarUri.isEmpty())
                ? IconCache.loadBitmapFromUri(this, avatarUri, 128) : null;
        if (bmp != null) {
            ivSidebarAvatar.setImageBitmap(bmp);
        } else {
            ivSidebarAvatar.setImageResource(R.drawable.ic_user_avatar);
        }

        settingsNavList.removeAllViews();
        for (SettingsCategory cat : SettingsCategory.getMainNavCategories()) {
            settingsNavList.addView(createNavItemView(cat));
        }
        settingsNavFooter.removeAllViews();
        settingsNavFooter.addView(createNavItemView(SettingsCategory.ABOUT));
    }

    private View createNavItemView(SettingsCategory cat) {
        boolean selected = (cat == currentCategory) && currentSearchQuery.isEmpty();
        int accent = ThemeHelper.getAccentColor(this, config);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), dp(8), dp(10), dp(8));
        row.setClickable(true);
        row.setFocusable(true);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.bottomMargin = dp(2);
        row.setLayoutParams(rLp);
        if (selected) {
            row.setBackgroundResource(R.drawable.bg_win11_nav_active);
        } else {
            row.setBackgroundResource(R.drawable.bg_desktop_item_selector);
        }

        View pill = new View(this);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(dp(3), dp(18));
        pLp.setMarginEnd(dp(10));
        pill.setLayoutParams(pLp);
        if (selected) {
            pill.setBackground(ThemeHelper.createRoundedSolidDrawable(accent, accent, 0, dp(2)));
            pill.setVisibility(View.VISIBLE);
        } else {
            pill.setVisibility(View.INVISIBLE);
        }
        row.addView(pill);

        ImageView icon = new ImageView(this);
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        iLp.setMarginEnd(dp(10));
        icon.setLayoutParams(iLp);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageResource(cat.iconRes);
        row.addView(icon);

        TextView label = new TextView(this);
        label.setText(cat.titleRes);
        label.setTextSize(13f);
        label.setSingleLine(true);
        label.setTextColor(getResources().getColor(R.color.art_text_primary));
        if (selected) label.setTypeface(null, android.graphics.Typeface.BOLD);
        row.addView(label);

        row.setOnClickListener(v -> navigateTo(cat));
        return row;
    }

    private void renderCurrentView() {
        if (!currentSearchQuery.isEmpty()) {
            tvBreadcrumb.setText(getString(R.string.settings_title) + " > " + getString(R.string.settings_search_results_title));
            tvPageTitle.setText(R.string.settings_search_results_title);
            tvPageDesc.setText(R.string.settings_search_results_desc);
            tvMobileTitle.setText(R.string.settings_search_results_title);
            pagesRenderer.renderSearchResults(contentContainer, currentSearchQuery);
        } else {
            String catTitle = getString(currentCategory.titleRes);
            tvBreadcrumb.setText(currentCategory == SettingsCategory.HOME
                    ? getString(R.string.settings_title)
                    : (getString(R.string.settings_title) + " > " + catTitle));
            tvPageTitle.setText(catTitle);
            tvPageDesc.setText(currentCategory.descRes);
            tvMobileTitle.setText(catTitle);
            pagesRenderer.renderCategory(contentContainer, currentCategory);
        }
        refreshSidebar();
        contentScroll.post(() -> {
            if (focusAiPending && currentCategory == SettingsCategory.APPS && currentSearchQuery.isEmpty()) {
                View anchor = contentContainer.findViewById(R.id.art_ai_settings_anchor);
                if (anchor != null) {
                    focusAiPending = false;
                    contentScroll.smoothScrollTo(0, anchor.getTop());
                    return;
                }
            }
            contentScroll.scrollTo(0, 0);
        });
    }

    @Override
    public void navigateTo(SettingsCategory category) {
        this.currentCategory = category;
        if (!currentSearchQuery.isEmpty()) {
            currentSearchQuery = "";
            etSearch.setText("");
            return;
        }
        closeDrawer();
        if (!config.isReduceAnimations() && !config.isLowRamMode(this)) {
            contentContainer.setAlpha(0.3f);
            renderCurrentView();
            contentContainer.animate().alpha(1f).setDuration(140).start();
        } else {
            renderCurrentView();
        }
    }

    @Override
    public void rerenderCurrentPage() {
        renderCurrentView();
    }

    @Override
    public void recreateUi() {
        recreate();
    }

    @Override
    public void pickProfileAvatar() {
        avatarPicker.launch("image/*");
    }

    @Override
    public void pickCustomWallpaper() {
        wallpaperPicker.launch("image/*");
    }

    @Override
    public void pickCustomAppIcon(AppEntry app) {
        this.pendingIconApp = app;
        customAppIconPicker.launch("image/*");
    }

    @Override
    public void launchExportBackup() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "hyperdesk_backup.json");
        exportBackupLauncher.launch(intent);
    }

    @Override
    public void launchImportBackup() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        importBackupLauncher.launch(intent);
    }

    @Override
    public int getPreviewThemeMode() {
        return previewThemeMode;
    }

    @Override
    public void setPreviewThemeMode(int mode) {
        this.previewThemeMode = mode;
    }

    @Override
    public String getPendingLanguageCode() {
        return pendingLanguageCode;
    }

    @Override
    public void setPendingLanguageCode(String code) {
        this.pendingLanguageCode = code;
    }

    private void persistReadPermission(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
