package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;

import com.aazid.hyperdesk.AppManager;
import com.aazid.hyperdesk.R;
import com.aazid.hyperdesk.apps.BuiltInAppFactory;
import com.aazid.hyperdesk.model.AppEntry;
import com.aazid.hyperdesk.settings.SettingsCategory;
import com.aazid.hyperdesk.utils.ConfigManager;

/**
 * Floating-window wrapper view for HyperDesk AI Assistant inside WindowManager.
 */
public class AiAssistantView {

    public static View create(Context context, String initialPrompt, BuiltInAppFactory.AppHostBridge bridge) {
        View view = LayoutInflater.from(context).inflate(R.layout.panel_ai_assistant, null, false);
        ConfigManager config = new ConfigManager(context);
        AppManager appManager = new AppManager(context);

        final AiCommandExecutor.CommandHost commandHost = new AiCommandExecutor.CommandHost() {
            @Override
            public boolean openBuiltinApp(String builtinKey) {
                if (bridge == null) return false;
                if ("settings".equals(builtinKey)) {
                    bridge.openSettingsCategory(SettingsCategory.HOME.name());
                    return true;
                }
                if (BuiltInAppFactory.isSupportedBuiltin(builtinKey)) {
                    bridge.openBuiltInApp(builtinKey);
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
                return appManager.launchExternalApp(entry.packageName, entry.activityName, "preset:" + presetKey);
            }

            @Override
            public boolean openInstalledApp(AppEntry entry) {
                if (entry == null) return false;
                if (entry.isBuiltin) return openBuiltinApp(entry.builtinKey);
                if (entry.isExternalPreset) {
                    appManager.ensurePresetResolved(entry);
                    if (!entry.isResolvedExternal()) return false;
                }
                return appManager.launchExternalApp(entry.packageName, entry.activityName, entry.getUniqueKey());
            }

            @Override
            public boolean openSettingsCategory(SettingsCategory category, boolean focusAiSection) {
                if (bridge == null) return false;
                String catName = category != null ? category.name() : SettingsCategory.HOME.name();
                if (focusAiSection) {
                    bridge.openSettingsCategory(catName + ":AI");
                } else {
                    bridge.openSettingsCategory(catName);
                }
                return true;
            }

            @Override
            public boolean returnToDesktop() {
                if (bridge == null) return false;
                for (com.aazid.hyperdesk.model.WindowInfo win : bridge.getOpenWindows()) {
                    if (win != null && !win.isMinimized) {
                        bridge.minimizeWindow(win);
                    }
                }
                return true;
            }

            @Override
            public boolean openWallpaperPicker() {
                if (bridge == null) return false;
                bridge.openSettingsCategory(SettingsCategory.DESKTOP.name());
                return true;
            }

            @Override
            public int toggleOrSetDarkMode(int targetMode) {
                int current = config.getThemeMode();
                int next = (targetMode == 1 || targetMode == 2) ? targetMode : (current == 2 ? 1 : 2);
                config.setThemeMode(next);
                return next;
            }

            @Override
            public void clearChatMessages() {
                // Handled directly by AiAssistantController
            }
        };

        AiAssistantController controller = new AiAssistantController(
                context,
                view,
                config,
                appManager,
                new AiAssistantController.HostBridge() {
                    @Override
                    public AiCommandExecutor.CommandHost getCommandHost() {
                        return commandHost;
                    }

                    @Override
                    public void requestClosePanel() {
                        // WindowManager provides the titlebar close control
                    }

                    @Override
                    public void requestPopoutToWindow(String draftText) {
                        // Already inside a floating window
                    }

                    @Override
                    public void requestOpenAiSettings() {
                        if (bridge != null) {
                            bridge.openSettingsCategory(SettingsCategory.APPS.name() + ":AI");
                        }
                    }

                    @Override
                    public void requestMicPermissionAndListen(Runnable onGranted) {
                        // Trigger mic permission via floating prompt or Desktop overlay
                        android.widget.Toast.makeText(context, R.string.ai_mic_permission_needed,
                                android.widget.Toast.LENGTH_SHORT).show();
                        if (bridge != null) {
                            bridge.openBuiltInApp("hyperdesk_ai_voice");
                        }
                    }

                    @Override
                    public void launchFallbackSpeechIntent(Intent intent) {
                        if (intent == null) return;
                        try {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            context.startActivity(intent);
                        } catch (Exception ignored) {
                        }
                    }
                },
                false,
                false
        );

        if (initialPrompt != null && !initialPrompt.trim().isEmpty()) {
            controller.submitExternalPrompt(initialPrompt, false);
        }

        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View v) {
                controller.refreshThemeAndConfig();
            }

            @Override
            public void onViewDetachedFromWindow(View v) {
                controller.onDestroy();
            }
        });

        return view;
    }
}
