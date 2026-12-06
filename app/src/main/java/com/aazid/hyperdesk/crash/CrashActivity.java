package com.aazid.hyperdesk.crash;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.aazid.hyperdesk.BuildConfig;
import com.aazid.hyperdesk.MainActivity;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.utils.ConfigManager;

/**
 * Isolated crash recovery screen (:crash process) that catches fatal runtime errors
 * automatically and offers stack trace inspection, clipboard copy, share, restart, and safe-mode reset.
 */
public class CrashActivity extends AppCompatActivity {

    private String fullReport = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crash);

        TextView tvDeviceBadge = findViewById(R.id.tvCrashDeviceBadge);
        TextView tvLoopBanner = findViewById(R.id.tvCrashLoopBanner);
        TextView tvExceptionSummary = findViewById(R.id.tvCrashExceptionSummary);
        TextView tvDiagnosisHint = findViewById(R.id.tvCrashDiagnosisHint);
        TextView tvStackTrace = findViewById(R.id.tvCrashStackTrace);

        Button btnCopy = findViewById(R.id.btnCrashCopy);
        Button btnShare = findViewById(R.id.btnCrashShare);
        Button btnRestart = findViewById(R.id.btnCrashRestart);
        Button btnSafeMode = findViewById(R.id.btnCrashSafeMode);

        SharedPreferences prefs = getSharedPreferences(CrashHandler.PREFS_CRASH, MODE_PRIVATE);

        Intent intent = getIntent();
        String summary = intent != null ? intent.getStringExtra(CrashHandler.EXTRA_CRASH_SUMMARY) : null;
        String hint = intent != null ? intent.getStringExtra(CrashHandler.EXTRA_CRASH_HINT) : null;
        fullReport = intent != null ? intent.getStringExtra(CrashHandler.EXTRA_CRASH_REPORT) : null;
        boolean crashLoop = intent != null && intent.getBooleanExtra(CrashHandler.EXTRA_CRASH_LOOP, false);

        if (summary == null || summary.isEmpty()) {
            summary = prefs.getString(CrashHandler.KEY_LAST_SUMMARY, "Unknown RuntimeException");
        }
        if (hint == null || hint.isEmpty()) {
            hint = prefs.getString(CrashHandler.KEY_LAST_HINT,
                    "HyperDesk OS menangkap error sistem secara otomatis.");
        }
        if (fullReport == null || fullReport.isEmpty()) {
            fullReport = prefs.getString(CrashHandler.KEY_LAST_REPORT, "No stack trace recorded.");
        }

        tvDeviceBadge.setText("v" + BuildConfig.VERSION_NAME
                + " · Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")");
        tvLoopBanner.setVisibility(crashLoop ? View.VISIBLE : View.GONE);
        tvExceptionSummary.setText(summary);
        tvDiagnosisHint.setText(hint);
        tvStackTrace.setText(fullReport);

        btnCopy.setOnClickListener(v -> copyReportToClipboard());
        btnShare.setOnClickListener(v -> shareReport());
        btnRestart.setOnClickListener(v -> restartHyperDesk(false));
        btnSafeMode.setOnClickListener(v -> restartHyperDesk(true));
    }

    private void copyReportToClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("HyperDesk Crash Log", fullReport));
                Toast.makeText(this, "Log crash berhasil disalin ke Clipboard", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Gagal menyalin log", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareReport() {
        try {
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "HyperDesk OS Crash Log");
            sendIntent.putExtra(Intent.EXTRA_TEXT, fullReport);
            startActivity(Intent.createChooser(sendIntent, "Bagikan Log Crash HyperDesk"));
        } catch (Throwable t) {
            copyReportToClipboard();
        }
    }

    private void restartHyperDesk(boolean safeModeReset) {
        CrashHandler.resetCrashStreak(this);
        if (safeModeReset) {
            try {
                ConfigManager cfg = new ConfigManager(this);
                cfg.setInitialized(false);
                cfg.setTaskbarInitialized(false);
            } catch (Throwable ignored) {
            }
            Toast.makeText(this, "Safe Mode: Tata letak desktop direset, memulai ulang...", Toast.LENGTH_SHORT).show();
        }

        Intent restartIntent = new Intent(this, MainActivity.class);
        restartIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(restartIntent);
        finish();
        Process.killProcess(Process.myPid());
    }
}
