package com.aazid.hyperdesk.crash;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import androidx.annotation.NonNull;

import com.aazid.hyperdesk.BuildConfig;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/**
 * Global UncaughtExceptionHandler for HyperDesk OS.
 * Captures unhandled exceptions on both UI and background threads, persists the full
 * diagnostic report synchronously, and launches CrashActivity in an isolated :crash process.
 */
public final class CrashHandler implements Thread.UncaughtExceptionHandler {

    private static final String TAG = "HyperDeskCrashHandler";
    public static final String PREFS_CRASH = "hyperdesk_crash_catcher";
    public static final String KEY_LAST_REPORT = "last_crash_report";
    public static final String KEY_LAST_SUMMARY = "last_crash_summary";
    public static final String KEY_LAST_HINT = "last_crash_hint";
    public static final String KEY_LAST_TIME = "last_crash_timestamp";
    public static final String KEY_CRASH_STREAK = "crash_streak_count";

    public static final String EXTRA_CRASH_REPORT = "extra_crash_report";
    public static final String EXTRA_CRASH_SUMMARY = "extra_crash_summary";
    public static final String EXTRA_CRASH_HINT = "extra_crash_hint";
    public static final String EXTRA_CRASH_LOOP = "extra_crash_loop";

    private static volatile boolean installed = false;
    private final Context appContext;
    private final Thread.UncaughtExceptionHandler previousHandler;

    private CrashHandler(Context context, Thread.UncaughtExceptionHandler previousHandler) {
        this.appContext = context.getApplicationContext();
        this.previousHandler = previousHandler;
    }

    public static synchronized void install(Context context) {
        if (installed || context == null) return;
        Thread.UncaughtExceptionHandler current = Thread.getDefaultUncaughtExceptionHandler();
        if (!(current instanceof CrashHandler)) {
            Thread.setDefaultUncaughtExceptionHandler(new CrashHandler(context, current));
        }
        installed = true;
    }

    @Override
    public void uncaughtException(@NonNull Thread thread, @NonNull Throwable throwable) {
        try {
            handleUncaughtException(thread, throwable);
        } catch (Throwable fatal) {
            Log.e(TAG, "Error inside CrashHandler", fatal);
            if (previousHandler != null) {
                previousHandler.uncaughtException(thread, throwable);
            }
        }
    }

    private void handleUncaughtException(Thread thread, Throwable throwable) {
        long now = System.currentTimeMillis();
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_CRASH, Context.MODE_PRIVATE);
        long prevTime = prefs.getLong(KEY_LAST_TIME, 0L);
        int prevStreak = prefs.getInt(KEY_CRASH_STREAK, 0);
        int streak = (now - prevTime < 6000L) ? (prevStreak + 1) : 1;
        boolean crashLoop = streak >= 3;

        Throwable root = getRootCause(throwable);
        String summary = root.getClass().getSimpleName()
                + (root.getMessage() != null && !root.getMessage().trim().isEmpty()
                ? (": " + root.getMessage().trim())
                : "");
        String hint = buildDiagnosisHint(throwable, root);
        String fullReport = buildDiagnosticReport(appContext, thread, throwable, root, hint);

        prefs.edit()
                .putString(KEY_LAST_REPORT, fullReport)
                .putString(KEY_LAST_SUMMARY, summary)
                .putString(KEY_LAST_HINT, hint)
                .putLong(KEY_LAST_TIME, now)
                .putInt(KEY_CRASH_STREAK, streak)
                .commit();

        writeCrashFile(appContext, fullReport);

        Intent crashIntent = new Intent(appContext, CrashActivity.class);
        crashIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        crashIntent.putExtra(EXTRA_CRASH_REPORT, fullReport);
        crashIntent.putExtra(EXTRA_CRASH_SUMMARY, summary);
        crashIntent.putExtra(EXTRA_CRASH_HINT, hint);
        crashIntent.putExtra(EXTRA_CRASH_LOOP, crashLoop);
        appContext.startActivity(crashIntent);

        try {
            Thread.sleep(180);
        } catch (InterruptedException ignored) {
        }

        Process.killProcess(Process.myPid());
        System.exit(10);
    }

    public static void resetCrashStreak(Context context) {
        if (context == null) return;
        context.getSharedPreferences(PREFS_CRASH, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_CRASH_STREAK, 0)
                .apply();
    }

    private static Throwable getRootCause(Throwable t) {
        Throwable cur = t;
        int depth = 0;
        while (cur.getCause() != null && cur.getCause() != cur && depth < 16) {
            cur = cur.getCause();
            depth++;
        }
        return cur;
    }

    private static String buildDiagnosisHint(Throwable top, Throwable root) {
        String combined = (top.getClass().getName() + " " + root.getClass().getName()
                + " " + String.valueOf(root.getMessage())).toLowerCase(Locale.US);

        if (combined.contains("receiver_exported") || combined.contains("receiver_not_exported")
                || combined.contains("registerreceiver")) {
            return "Terdeteksi pembatasan BroadcastReceiver Android 14/15. Gunakan Safe Mode atau kirim log ini untuk pengecekan receiver spesifik OEM.";
        }
        if (combined.contains("securityexception") || combined.contains("permission")) {
            return "Izin sistem Android ditolak oleh OS/ROM (SecurityException). Periksa izin All Files Access, Modify System Settings, atau Overlay.";
        }
        if (combined.contains("windowmanager") || combined.contains("badtokenexception")) {
            return "Token jendela/overlay tidak valid saat transisi tampilan. Restart HyperDesk atau gunakan Safe Mode.";
        }
        if (combined.contains("outofmemoryerror")) {
            return "Memori grafis/RAM penuh. Gunakan tombol Safe Mode untuk mereset cache & tata letak widget.";
        }
        if (combined.contains("nullpointerexception")) {
            return "Referensi objek kosong (NullPointerException). Salin log di bawah ini untuk perbaikan langsung.";
        }
        return "Terjadi pengecualian tidak tertangani (Uncaught Exception). Anda dapat menyalin log ini atau me-restart HyperDesk OS.";
    }

    private static String buildDiagnosticReport(
            Context context,
            Thread thread,
            Throwable throwable,
            Throwable root,
            String hint) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(new Date());
        String ramInfo = "Unknown";
        try {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                long availMb = mi.availMem / (1024 * 1024);
                long totalMb = mi.totalMem / (1024 * 1024);
                ramInfo = availMb + " MB free / " + totalMb + " MB total";
            }
        } catch (Throwable ignored) {
        }

        StringBuilder sb = new StringBuilder();
        sb.append("==================================================\n");
        sb.append("HYPERDESK OS — AUTOMATIC CRASH DIAGNOSTIC REPORT\n");
        sb.append("==================================================\n");
        sb.append("Timestamp      : ").append(timestamp).append("\n");
        sb.append("App Version    : ").append(BuildConfig.VERSION_NAME)
                .append(" (code ").append(BuildConfig.VERSION_CODE).append(")\n");
        sb.append("Package        : ").append(BuildConfig.APPLICATION_ID).append("\n");
        sb.append("Android OS     : Android ").append(Build.VERSION.RELEASE)
                .append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Device         : ").append(Build.MANUFACTURER).append(" ")
                .append(Build.MODEL).append(" (").append(Build.DEVICE).append(")\n");
        sb.append("Supported ABIs : ").append(Arrays.toString(Build.SUPPORTED_ABIS)).append("\n");
        sb.append("Memory Status  : ").append(ramInfo).append("\n");
        sb.append("Crashed Thread : ").append(thread.getName())
                .append(" (id=").append(thread.getId()).append(")\n");
        sb.append("Exception      : ").append(throwable.getClass().getName()).append("\n");
        sb.append("Root Cause     : ").append(root.getClass().getName())
                .append(": ").append(root.getMessage()).append("\n");
        sb.append("Diagnosis Hint : ").append(hint).append("\n");
        sb.append("--------------------------------------------------\n");
        sb.append("STACK TRACE:\n");
        sb.append("--------------------------------------------------\n");
        sb.append(Log.getStackTraceString(throwable));
        return sb.toString();
    }

    private static void writeCrashFile(Context context, String report) {
        try {
            File out = new File(context.getFilesDir(), "last_crash_report.txt");
            try (FileOutputStream fos = new FileOutputStream(out, false)) {
                fos.write(report.getBytes(StandardCharsets.UTF_8));
                fos.flush();
            }
        } catch (Throwable ignored) {
        }
    }
}
