package com.aazid.hyperdesk.ai;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

import com.aazid.hyperdesk.AppManager;
import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.settings.SettingsCategory;
import com.aazid.hyperdesk.utils.ConfigManager;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Interprets quick slash commands (/help, /settings, /apps, /device, /clear, /theme, /time, /about)
 * and safe natural-language HyperDesk system controls. Always reports honest execution outcomes.
 */
public class AiCommandExecutor {

    public interface CommandHost {
        boolean openBuiltinApp(String builtinKey);
        boolean openExternalPreset(String presetKey);
        boolean openInstalledApp(AppEntry entry);
        boolean openSettingsCategory(SettingsCategory category, boolean focusAiSection);
        boolean returnToDesktop();
        boolean openWallpaperPicker();
        int toggleOrSetDarkMode(int targetMode); // -1 = toggle, 1 = light, 2 = dark; returns resulting mode or -1 on fail
        void clearChatMessages();
    }

    public static class CommandOutcome {
        public final boolean handled;
        public final boolean clearTriggered;
        public final String responseText;
        public final boolean shouldSpeak;

        public CommandOutcome(boolean handled, boolean clearTriggered, String responseText, boolean shouldSpeak) {
            this.handled = handled;
            this.clearTriggered = clearTriggered;
            this.responseText = responseText != null ? responseText : "";
            this.shouldSpeak = shouldSpeak;
        }

        public static CommandOutcome notHandled() {
            return new CommandOutcome(false, false, "", false);
        }

        public static CommandOutcome ok(String text) {
            return new CommandOutcome(true, false, text, true);
        }

        public static CommandOutcome cleared(String text) {
            return new CommandOutcome(true, true, text, false);
        }
    }

    public static CommandOutcome tryExecute(Context context,
                                            ConfigManager config,
                                            AppManager appManager,
                                            CommandHost host,
                                            String rawInput) {
        if (rawInput == null) return CommandOutcome.notHandled();
        String trimmed = rawInput.trim();
        if (trimmed.isEmpty()) return CommandOutcome.notHandled();

        String lang = config != null ? config.getAiLanguage() : "id";
        boolean en = "en".equalsIgnoreCase(lang);
        String lower = trimmed.toLowerCase(Locale.US);

        if (lower.startsWith("/")) {
            return handleSlashCommand(context, config, appManager, host, lower, en);
        }

        return handleNaturalSystemCommand(context, config, appManager, host, lower, en);
    }

    private static CommandOutcome handleSlashCommand(Context context,
                                                     ConfigManager config,
                                                     AppManager appManager,
                                                     CommandHost host,
                                                     String lower,
                                                     boolean en) {
        if ("/help".equals(lower) || "/?".equals(lower)) {
            return CommandOutcome.ok(buildHelpText(en));
        }
        if ("/clear".equals(lower)) {
            if (host != null) {
                host.clearChatMessages();
            }
            return CommandOutcome.cleared(en
                    ? "Chat cleared. Start typing or tap the mic to ask anything."
                    : "Riwayat chat dibersihkan. Ketik pertanyaan atau ketuk mikrofon untuk berbicara.");
        }
        if ("/time".equals(lower)) {
            String now = DateFormat.getDateTimeInstance(DateFormat.FULL, DateFormat.MEDIUM, Locale.getDefault()).format(new Date());
            return CommandOutcome.ok((en ? "Current device time: " : "Waktu perangkat saat ini: ") + now);
        }
        if ("/about".equals(lower)) {
            String aiName = config != null ? config.getAiName() : "HyperDesk AI";
            return CommandOutcome.ok(en
                    ? aiName + " — Built-in futuristic desktop assistant by AlfaDesk Team for HyperDesk OS on Android."
                    : aiName + " — Asisten virtual futuristik bawaan oleh AlfaDesk Team untuk launcher desktop HyperDesk di Android.");
        }
        if ("/device".equals(lower)) {
            return CommandOutcome.ok(buildDeviceInfoReport(context, config, en));
        }
        if ("/apps".equals(lower)) {
            return CommandOutcome.ok(buildAppsListReport(appManager, en));
        }
        if ("/settings".equals(lower) || lower.startsWith("/settings ")) {
            if (lower.contains("ai") || lower.contains("api")) {
                boolean opened = host != null && host.openSettingsCategory(SettingsCategory.APPS, true);
                return CommandOutcome.ok(opened
                        ? (en ? "Opened HyperDesk AI Settings." : "Membuka Pengaturan HyperDesk AI.")
                        : (en ? "Failed to open HyperDesk AI Settings." : "Gagal membuka Pengaturan HyperDesk AI."));
            }
            boolean opened = host != null && host.openSettingsCategory(SettingsCategory.HOME, false);
            return CommandOutcome.ok(opened
                    ? (en ? "Opened HyperDesk Settings." : "Membuka Pengaturan HyperDesk.")
                    : (en ? "Failed to open Settings." : "Gagal membuka Pengaturan."));
        }
        if ("/theme".equals(lower) || lower.startsWith("/theme ")) {
            int target = -1;
            if (lower.contains("dark") || lower.contains("gelap")) target = 2;
            else if (lower.contains("light") || lower.contains("terang")) target = 1;
            int res = host != null ? host.toggleOrSetDarkMode(target) : -1;
            if (res == 2) {
                return CommandOutcome.ok(en ? "Switched HyperDesk theme to Dark Mode." : "Tema HyperDesk diubah ke Mode Gelap.");
            } else if (res == 1) {
                return CommandOutcome.ok(en ? "Switched HyperDesk theme to Light Mode." : "Tema HyperDesk diubah ke Mode Terang.");
            }
            return CommandOutcome.ok(en ? "Could not change HyperDesk theme from this context." : "Gagal mengubah tema HyperDesk dari konteks ini.");
        }
        return CommandOutcome.notHandled();
    }

    private static CommandOutcome handleNaturalSystemCommand(Context context,
                                                             ConfigManager config,
                                                             AppManager appManager,
                                                             CommandHost host,
                                                             String lower,
                                                             boolean en) {
        if (host == null) return CommandOutcome.notHandled();

        // Return to desktop
        if (matchesAny(lower, "kembali ke desktop", "ke desktop", "tampilkan desktop", "back to desktop", "go to desktop", "show desktop", "minimize all")) {
            boolean ok = host.returnToDesktop();
            return CommandOutcome.ok(ok
                    ? (en ? "Returned to HyperDesk Desktop." : "Kembali ke Desktop HyperDesk.")
                    : (en ? "Unable to switch to Desktop right now." : "Tidak dapat kembali ke Desktop saat ini."));
        }

        // Change wallpaper via official picker
        if (matchesAny(lower, "ganti wallpaper", "ubah wallpaper", "pilih wallpaper", "change wallpaper", "pick wallpaper", "set wallpaper")) {
            boolean ok = host.openWallpaperPicker();
            return CommandOutcome.ok(ok
                    ? (en ? "Opened the wallpaper picker. Choose an image to apply." : "Membuka pemilih wallpaper. Silakan pilih gambar yang diinginkan.")
                    : (en ? "Could not open wallpaper picker from here. Open Settings > Desktop to change wallpaper." : "Pemilih wallpaper gagal dibuka. Anda dapat membukanya lewat Settings > Desktop."));
        }

        // Dark / Light mode toggle
        if (matchesAny(lower, "aktifkan dark mode", "mode gelap", "nyalakan dark mode", "enable dark mode", "dark mode hyperdesk", "switch to dark mode")) {
            int res = host.toggleOrSetDarkMode(2);
            return CommandOutcome.ok(res == 2
                    ? (en ? "HyperDesk Dark Mode activated." : "Dark Mode HyperDesk diaktifkan.")
                    : (en ? "Failed to enable Dark Mode." : "Gagal mengaktifkan Dark Mode."));
        }
        if (matchesAny(lower, "aktifkan light mode", "mode terang", "matikan dark mode", "enable light mode", "light mode hyperdesk", "switch to light mode")) {
            int res = host.toggleOrSetDarkMode(1);
            return CommandOutcome.ok(res == 1
                    ? (en ? "HyperDesk Light Mode activated." : "Light Mode HyperDesk diaktifkan.")
                    : (en ? "Failed to enable Light Mode." : "Gagal mengaktifkan Light Mode."));
        }

        // Device info
        if (matchesAny(lower, "info perangkat", "informasi perangkat", "spesifikasi hp", "cek ram", "device info", "system information")) {
            return CommandOutcome.ok(buildDeviceInfoReport(context, config, en));
        }

        // Specific settings pages
        if (matchesAny(lower, "pengaturan ai", "setting ai", "konfigurasi ai", "api key", "ai settings")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.APPS, true);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened HyperDesk AI & API Settings." : "Membuka halaman Pengaturan & API HyperDesk AI.")
                    : (en ? "Failed to open AI Settings." : "Gagal membuka Pengaturan AI."));
        }
        if (matchesAny(lower, "pengaturan taskbar", "setting taskbar", "taskbar settings")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.TASKBAR, false);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Taskbar Settings." : "Membuka Pengaturan Taskbar.")
                    : (en ? "Failed to open Taskbar Settings." : "Gagal membuka Pengaturan Taskbar."));
        }
        if (matchesAny(lower, "pengaturan tema", "pengaturan tampilan", "appearance settings", "theme settings")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.APPEARANCE, false);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Appearance Settings." : "Membuka Pengaturan Tampilan.")
                    : (en ? "Failed to open Appearance Settings." : "Gagal membuka Pengaturan Tampilan."));
        }
        if (matchesAny(lower, "pengaturan bahasa", "language settings", "ganti bahasa")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.LANGUAGE, false);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Language Settings." : "Membuka Pengaturan Bahasa.")
                    : (en ? "Failed to open Language Settings." : "Gagal membuka Pengaturan Bahasa."));
        }
        if (matchesAny(lower, "pengaturan notifikasi", "notification settings")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.NOTIFICATIONS, false);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Notification Settings." : "Membuka Pengaturan Notifikasi.")
                    : (en ? "Failed to open Notification Settings." : "Gagal membuka Pengaturan Notifikasi."));
        }

        // Open commands: "buka <target>" or "open <target>"
        String target = extractOpenTarget(lower);
        if (target != null && !target.isEmpty()) {
            return executeOpenTarget(appManager, host, target, en);
        }

        return CommandOutcome.notHandled();
    }

    private static CommandOutcome executeOpenTarget(AppManager appManager,
                                                    CommandHost host,
                                                    String target,
                                                    boolean en) {
        if (matchesAny(target, "settings", "pengaturan", "setelan")) {
            boolean ok = host.openSettingsCategory(SettingsCategory.HOME, false);
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Settings." : "Membuka Settings.")
                    : (en ? "Failed to open Settings." : "Gagal membuka Settings."));
        }
        if (matchesAny(target, "file manager", "berkas", "manajer file", "files")) {
            boolean ok = host.openBuiltinApp("file_manager");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened File Manager." : "Membuka File Manager.")
                    : (en ? "Failed to open File Manager." : "Gagal membuka File Manager."));
        }
        if (matchesAny(target, "file explorer", "explorer")) {
            boolean ok = host.openBuiltinApp("file_explorer");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened File Explorer." : "Membuka File Explorer.")
                    : (en ? "Failed to open File Explorer." : "Gagal membuka File Explorer."));
        }
        if (matchesAny(target, "browser", "peramban", "internet")) {
            boolean ok = host.openBuiltinApp("browser");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened HyperDesk Browser." : "Membuka Browser.")
                    : (en ? "Failed to open Browser." : "Gagal membuka Browser."));
        }
        if (matchesAny(target, "gallery", "galeri")) {
            boolean ok = host.openExternalPreset("gallery");
            if (!ok) {
                ok = host.openBuiltinApp("photos");
            }
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Gallery." : "Membuka Gallery.")
                    : (en ? "No Gallery app is installed or available to open." : "Aplikasi Gallery tidak ditemukan atau gagal dibuka."));
        }
        if (matchesAny(target, "photos", "foto")) {
            boolean ok = host.openBuiltinApp("photos");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Photos." : "Membuka Photos.")
                    : (en ? "Failed to open Photos." : "Gagal membuka Photos."));
        }
        if (matchesAny(target, "notes", "catatan")) {
            boolean ok = host.openBuiltinApp("notes");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Notes." : "Membuka Notes.")
                    : (en ? "Failed to open Notes." : "Gagal membuka Notes."));
        }
        if (matchesAny(target, "calculator", "kalkulator")) {
            boolean ok = host.openBuiltinApp("calculator");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Calculator." : "Membuka Calculator.")
                    : (en ? "Failed to open Calculator." : "Gagal membuka Calculator."));
        }
        if (matchesAny(target, "calendar", "kalender")) {
            boolean ok = host.openBuiltinApp("calendar");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Calendar." : "Membuka Calendar.")
                    : (en ? "Failed to open Calendar." : "Gagal membuka Calendar."));
        }
        if (matchesAny(target, "clock", "jam")) {
            boolean ok = host.openBuiltinApp("clock");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Clock." : "Membuka Clock.")
                    : (en ? "Failed to open Clock." : "Gagal membuka Clock."));
        }
        if (matchesAny(target, "music", "musik")) {
            boolean ok = host.openBuiltinApp("music");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Music." : "Membuka Music.")
                    : (en ? "Failed to open Music." : "Gagal membuka Music."));
        }
        if (matchesAny(target, "this pc", "komputer")) {
            boolean ok = host.openBuiltinApp("this_pc");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened This PC." : "Membuka This PC.")
                    : (en ? "Failed to open This PC." : "Gagal membuka This PC."));
        }
        if (matchesAny(target, "task manager")) {
            boolean ok = host.openBuiltinApp("task_manager");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Task Manager." : "Membuka Task Manager.")
                    : (en ? "Failed to open Task Manager." : "Gagal membuka Task Manager."));
        }
        if (matchesAny(target, "system information", "system info")) {
            boolean ok = host.openBuiltinApp("system_info");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened System Information." : "Membuka System Information.")
                    : (en ? "Failed to open System Information." : "Gagal membuka System Information."));
        }
        if (matchesAny(target, "downloads", "unduhan")) {
            boolean ok = host.openBuiltinApp("downloads");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Downloads." : "Membuka Downloads.")
                    : (en ? "Failed to open Downloads." : "Gagal membuka Downloads."));
        }
        if (matchesAny(target, "recycle bin", "tong sampah", "sampah")) {
            boolean ok = host.openBuiltinApp("recycle_bin");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Recycle Bin." : "Membuka Recycle Bin.")
                    : (en ? "Failed to open Recycle Bin." : "Gagal membuka Recycle Bin."));
        }
        if (matchesAny(target, "control panel", "panel kontrol")) {
            boolean ok = host.openBuiltinApp("control_panel");
            return CommandOutcome.ok(ok
                    ? (en ? "Opened Control Panel." : "Membuka Control Panel.")
                    : (en ? "Failed to open Control Panel." : "Gagal membuka Control Panel."));
        }

        // Try installed Android / cached apps dynamically
        if (appManager != null) {
            AppEntry match = findBestMatchingApp(appManager.getCachedApps(), target);
            if (match != null) {
                boolean ok = host.openInstalledApp(match);
                return CommandOutcome.ok(ok
                        ? ((en ? "Launched " : "Membuka aplikasi ") + match.label + ".")
                        : ((en ? "Failed to launch " : "Gagal membuka ") + match.label + "."));
            }
        }

        return CommandOutcome.ok(en
                ? "I could not find an installed app matching \"" + target + "\"."
                : "Aplikasi yang cocok dengan \"" + target + "\" tidak ditemukan di perangkat.");
    }

    public static AppEntry findBestMatchingApp(List<AppEntry> apps, String query) {
        if (apps == null || query == null) return null;
        String q = query.trim().toLowerCase(Locale.US);
        if (q.isEmpty()) return null;

        AppEntry partialMatch = null;
        for (AppEntry entry : apps) {
            if (entry == null || entry.label == null) continue;
            if ("builtin:hyperdesk_ai".equals(entry.getUniqueKey())) continue;
            String labelLower = entry.label.trim().toLowerCase(Locale.US);
            if (labelLower.equals(q)) {
                return entry;
            }
            if (partialMatch == null && labelLower.contains(q)) {
                partialMatch = entry;
            }
        }
        return partialMatch;
    }

    public static String extractOpenTarget(String lower) {
        if (lower == null) return "";
        String[] prefixes = {"tolong buka aplikasi ", "tolong buka ", "buka aplikasi ", "bukakan ", "buka ", "please open ", "open app ", "launch ", "open "};
        for (String prefix : prefixes) {
            if (lower.startsWith(prefix)) {
                return lower.substring(prefix.length()).trim();
            }
        }
        return "";
    }

    private static boolean matchesAny(String input, String... candidates) {
        for (String c : candidates) {
            if (input.equals(c) || input.contains(c)) return true;
        }
        return false;
    }

    public static String buildHelpText(boolean en) {
        if (en) {
            return "HyperDesk AI Quick Commands:\n"
                    + "• /help — Show available commands\n"
                    + "• /settings — Open HyperDesk Settings (/settings ai for AI API)\n"
                    + "• /apps — List detected installed & built-in apps\n"
                    + "• /device — Show real device hardware & OS info\n"
                    + "• /theme — Toggle Dark/Light Mode (/theme dark, /theme light)\n"
                    + "• /time — Show current device date & time\n"
                    + "• /about — About HyperDesk AI & AlfaDesk Team\n"
                    + "• /clear — Clear current chat messages\n\n"
                    + "System controls you can also ask:\n"
                    + "\"Open Settings\", \"Open File Manager\", \"Open Browser\", \"Open Gallery\", \"Change wallpaper\", \"Go to desktop\", \"Enable dark mode\".";
        }
        return "Perintah Cepat HyperDesk AI:\n"
                + "• /help — Tampilkan daftar perintah\n"
                + "• /settings — Buka Pengaturan (/settings ai untuk API AI)\n"
                + "• /apps — Daftar aplikasi terpasang & bawaan\n"
                + "• /device — Informasi perangkat & sistem Android\n"
                + "• /theme — Ganti Mode Gelap/Terang (/theme dark, /theme light)\n"
                + "• /time — Tampilkan waktu & tanggal perangkat\n"
                + "• /about — Tentang HyperDesk AI & AlfaDesk Team\n"
                + "• /clear — Bersihkan isi chat saat ini\n\n"
                + "Contoh perintah sistem yang diizinkan:\n"
                + "\"Buka Settings\", \"Buka File Manager\", \"Buka Browser\", \"Buka Gallery\", \"Ganti wallpaper\", \"Kembali ke Desktop\", \"Aktifkan Dark Mode\".";
    }

    public static String buildDeviceInfoReport(Context context, ConfigManager config, boolean en) {
        String brand = Build.MANUFACTURER != null ? Build.MANUFACTURER : "Android";
        String model = Build.MODEL != null ? Build.MODEL : "Device";
        String androidVer = Build.VERSION.RELEASE != null ? Build.VERSION.RELEASE : "?";
        int sdk = Build.VERSION.SDK_INT;
        String ramInfo = "";
        if (context != null) {
            try {
                ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                    am.getMemoryInfo(mi);
                    long availMb = mi.availMem / (1024L * 1024L);
                    long totalMb = mi.totalMem / (1024L * 1024L);
                    ramInfo = availMb + " MB / " + totalMb + " MB";
                }
            } catch (Exception ignored) {
            }
        }
        String themeStr = (config != null && config.getThemeMode() == 2)
                ? (en ? "Dark" : "Gelap")
                : (config != null && config.getThemeMode() == 1 ? (en ? "Light" : "Terang") : "System");
        if (en) {
            return "Device Information:\n"
                    + "• Device: " + brand + " " + model + "\n"
                    + "• Android: " + androidVer + " (API " + sdk + ")\n"
                    + (ramInfo.isEmpty() ? "" : "• Memory (Avail/Total): " + ramInfo + "\n")
                    + "• HyperDesk Theme: " + themeStr;
        }
        return "Informasi Perangkat:\n"
                + "• Perangkat: " + brand + " " + model + "\n"
                + "• Android: " + androidVer + " (API " + sdk + ")\n"
                + (ramInfo.isEmpty() ? "" : "• RAM (Tersedia/Total): " + ramInfo + "\n")
                + "• Tema HyperDesk: " + themeStr;
    }

    private static String buildAppsListReport(AppManager appManager, boolean en) {
        if (appManager == null) {
            return en ? "App scanner unavailable." : "Pemindai aplikasi tidak tersedia.";
        }
        List<AppEntry> apps = appManager.getCachedApps();
        StringBuilder sb = new StringBuilder();
        sb.append(en ? "Detected apps (" : "Aplikasi terdeteksi (").append(apps.size()).append("):\n");
        int count = Math.min(24, apps.size());
        for (int i = 0; i < count; i++) {
            AppEntry e = apps.get(i);
            sb.append("• ").append(e.label).append(e.isBuiltin ? " [HyperDesk]" : "").append("\n");
        }
        if (apps.size() > count) {
            sb.append(en ? "...and " : "...dan ").append(apps.size() - count).append(en ? " more in Start Menu." : " lainnya di Start Menu.");
        }
        return sb.toString().trim();
    }
}
