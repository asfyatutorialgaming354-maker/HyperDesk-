package com.aazid.hyperdesk.apps;

import android.net.http.SslError;

import android.webkit.SslErrorHandler;

import android.os.Build;

import android.annotation.SuppressLint;

import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.aazid.hyperdesk.BrowserActivity;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.utils.ConfigManager;
import com.aazid.hyperdesk.utils.ThemeHelper;

public class FloatingWebAppView {

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36";
    private static final String MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36";

    public static View create(Context context, String initialUrl, boolean initialDesktopMode) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        int pad = dp(context, 6);
        LinearLayout toolbar = new LinearLayout(context);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setPadding(pad, pad, pad, pad);
        toolbar.setBackgroundColor(context.getResources().getColor(R.color.art_surface_card));

        ImageButton btnBack = makeIconBtn(context, R.drawable.ic_back, "Back");
        ImageButton btnForward = makeIconBtn(context, R.drawable.ic_forward, "Forward");
        ImageButton btnRefresh = makeIconBtn(context, R.drawable.ic_refresh, "Refresh");

        EditText etUrl = new EditText(context);
        etUrl.setSingleLine(true);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setTextSize(12f);
        etUrl.setTextColor(context.getResources().getColor(R.color.art_text_primary));
        etUrl.setBackgroundResource(R.drawable.bg_search_box);
        etUrl.setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4));
        LinearLayout.LayoutParams urlLp = new LinearLayout.LayoutParams(0, dp(context, 32), 1f);
        urlLp.setMarginStart(dp(context, 4));
        urlLp.setMarginEnd(dp(context, 4));
        etUrl.setLayoutParams(urlLp);

        Button btnDesktop = new Button(context);
        btnDesktop.setAllCaps(false);
        btnDesktop.setTextSize(11f);
        btnDesktop.setMinimumWidth(0);
        btnDesktop.setMinWidth(0);
        btnDesktop.setPadding(dp(context, 8), 0, dp(context, 8), 0);
        btnDesktop.setBackgroundResource(R.drawable.bg_button_subtle);
        btnDesktop.setTextColor(context.getResources().getColor(R.color.art_text_primary));
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 30));
        dLp.setMarginEnd(dp(context, 4));
        btnDesktop.setLayoutParams(dLp);

        Button btnPopOut = new Button(context);
        btnPopOut.setText("Full");
        btnPopOut.setAllCaps(false);
        btnPopOut.setTextSize(11f);
        btnPopOut.setMinimumWidth(0);
        btnPopOut.setMinWidth(0);
        btnPopOut.setPadding(dp(context, 8), 0, dp(context, 8), 0);
        btnPopOut.setBackgroundResource(R.drawable.bg_button_primary);
        btnPopOut.setTextColor(0xFFFFFFFF);
        btnPopOut.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 30)));

        toolbar.addView(btnBack);
        toolbar.addView(btnForward);
        toolbar.addView(btnRefresh);
        toolbar.addView(etUrl);
        toolbar.addView(btnDesktop);
        toolbar.addView(btnPopOut);

        ProgressBar progress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        progress.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 3)));

        WebView webView = new WebView(context);
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        ConfigManager config = new ConfigManager(context);
        final boolean[] desktopMode = new boolean[]{initialDesktopMode || config.isBrowserDesktopModeDefault()};
        @SuppressLint("SetJavaScriptEnabled")
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setSupportZoom(true);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        ws.setSupportMultipleWindows(config.isBrowserAllowPopups());
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);
        try {
            ws.setAllowFileAccessFromFileURLs(true);
            ws.setAllowUniversalAccessFromFileURLs(true);
        } catch (Exception ignored) {}
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try { ws.setSafeBrowsingEnabled(false); } catch (Exception ignored) {}
        }
        ws.setUserAgentString(desktopMode[0] ? DESKTOP_UA : MOBILE_UA);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            int bm = config.getBrowserThemeMode();
            boolean darkWeb = bm == 2 || (bm == 0 && ThemeHelper.isDarkThemeActive(context, config));
            ws.setAlgorithmicDarkeningAllowed(darkWeb);
        }
        btnDesktop.setText(desktopMode[0] ? "PC: ON" : "PC");
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cm.setAcceptThirdPartyCookies(webView, true);
        }
        try { cm.flush(); } catch (Exception ignored) {}

        String startUrl = normalizeUrl(config, initialUrl);
        etUrl.setText(startUrl);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (request == null || request.getUrl() == null) return false;
                String scheme = request.getUrl().getScheme();
                if (scheme == null) return false;
                if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)
                        || "about".equalsIgnoreCase(scheme) || "data".equalsIgnoreCase(scheme)
                        || "blob".equalsIgnoreCase(scheme) || "file".equalsIgnoreCase(scheme)) {
                    return false;
                }
                try {
                    context.startActivity(new Intent(Intent.ACTION_VIEW, request.getUrl()));
                } catch (Exception ignored) {}
                return true;
            }

            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                if (handler != null) handler.proceed();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                etUrl.setText(url);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setVisibility(newProgress < 100 ? View.VISIBLE : View.GONE);
                progress.setProgress(newProgress);
            }
        });

        webView.setDownloadListener((dlUrl, ua, cd, mime, len) -> {
            try {
                DownloadManager.Request req = new DownloadManager.Request(Uri.parse(dlUrl));
                req.setMimeType(mime);
                req.addRequestHeader("User-Agent", ua);
                String fileName = URLUtil.guessFileName(dlUrl, cd, mime);
                req.setTitle(fileName);
                req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                String folderPref = config.getBrowserDownloadFolder();
                String destDir = Environment.DIRECTORY_DOWNLOADS;
                if ("Documents".equalsIgnoreCase(folderPref)) destDir = Environment.DIRECTORY_DOCUMENTS;
                else if ("Pictures".equalsIgnoreCase(folderPref)) destDir = Environment.DIRECTORY_PICTURES;
                req.setDestinationInExternalPublicDir(destDir, fileName);
                DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
                if (dm != null) dm.enqueue(req);
                Toast.makeText(context, "Downloading " + fileName, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show();
            }
        });

        btnBack.setOnClickListener(v -> {
            if (webView.canGoBack()) webView.goBack();
        });
        btnForward.setOnClickListener(v -> {
            if (webView.canGoForward()) webView.goForward();
        });
        btnRefresh.setOnClickListener(v -> webView.reload());

        etUrl.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH) {
                webView.loadUrl(normalizeUrl(config, etUrl.getText().toString()));
                return true;
            }
            return false;
        });

        btnDesktop.setOnClickListener(v -> {
            desktopMode[0] = !desktopMode[0];
            ws.setUserAgentString(desktopMode[0] ? DESKTOP_UA : MOBILE_UA);
            btnDesktop.setText(desktopMode[0] ? "PC: ON" : "PC");
            webView.reload();
        });

        btnPopOut.setOnClickListener(v -> {
            Intent intent = new Intent(context, BrowserActivity.class);
            intent.putExtra("url", webView.getUrl() != null ? webView.getUrl() : startUrl);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        });

        root.addView(toolbar);
        root.addView(progress);
        root.addView(webView);
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) {
                webView.destroy();
            }
        });

        webView.loadUrl(startUrl);
        return root;
    }

    private static ImageButton makeIconBtn(Context context, int resId, String desc) {
        ImageButton btn = new ImageButton(context);
        btn.setImageResource(resId);
        btn.setContentDescription(desc);
        btn.setBackgroundResource(R.drawable.bg_button_subtle);
        int sz = dp(context, 30);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.setMarginEnd(dp(context, 4));
        btn.setLayoutParams(lp);
        btn.setPadding(dp(context, 6), dp(context, 6), dp(context, 6), dp(context, 6));
        return btn;
    }

    private static String normalizeUrl(ConfigManager config, String raw) {
        if (raw == null || raw.trim().isEmpty()) return config.getBrowserHomepage();
        String trimmed = raw.trim();
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed;
        if (trimmed.contains(".") && !trimmed.contains(" ")) return "https://" + trimmed;
        return config.buildSearchUrl(trimmed);
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
