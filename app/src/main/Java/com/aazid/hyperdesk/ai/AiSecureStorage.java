package com.aazid.hyperdesk.ai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.RequiresApi;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores sensitive AI API credentials locally inside private app storage,
 * using Android Keystore AES/GCM encryption on Android 6.0+ (API 23+).
 * Credentials are never hardcoded, never logged, and excluded from JSON backups.
 */
public class AiSecureStorage {
    private static final String PREF_SECRETS = "hyperdesk_ai_secrets";
    private static final String KEY_ENC_API_KEY = "ai_api_key_enc";
    private static final String KEY_ENC_IV = "ai_api_key_iv";
    private static final String KEY_LEGACY_API_KEY = "ai_api_key_priv";
    private static final String KEYSTORE_ALIAS = "hyperdesk_ai_master_key";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private final SharedPreferences prefs;

    public AiSecureStorage(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_SECRETS, Context.MODE_PRIVATE);
    }

    public boolean saveApiKey(String rawKey) {
        String clean = rawKey != null ? rawKey.trim() : "";
        if (clean.isEmpty()) {
            clearApiKey();
            return true;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                SecretKey secretKey = getOrCreateKeystoreKey();
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.ENCRYPT_MODE, secretKey);
                byte[] iv = cipher.getIV();
                byte[] encrypted = cipher.doFinal(clean.getBytes(StandardCharsets.UTF_8));
                prefs.edit()
                        .putString(KEY_ENC_API_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                        .putString(KEY_ENC_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                        .remove(KEY_LEGACY_API_KEY)
                        .apply();
                return true;
            } catch (Exception ignored) {
                // Fall back to private storage below if hardware keystore is unavailable on device
            }
        }
        prefs.edit()
                .putString(KEY_LEGACY_API_KEY, clean)
                .remove(KEY_ENC_API_KEY)
                .remove(KEY_ENC_IV)
                .apply();
        return true;
    }

    public String getApiKey() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String encB64 = prefs.getString(KEY_ENC_API_KEY, "");
            String ivB64 = prefs.getString(KEY_ENC_IV, "");
            if (!encB64.isEmpty() && !ivB64.isEmpty()) {
                try {
                    SecretKey secretKey = getOrCreateKeystoreKey();
                    byte[] iv = Base64.decode(ivB64, Base64.NO_WRAP);
                    byte[] encrypted = Base64.decode(encB64, Base64.NO_WRAP);
                    Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(128, iv));
                    byte[] decrypted = cipher.doFinal(encrypted);
                    return new String(decrypted, StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                    return "";
                }
            }
        }
        return prefs.getString(KEY_LEGACY_API_KEY, "");
    }

    public boolean hasApiKey() {
        String key = getApiKey();
        return key != null && !key.trim().isEmpty();
    }

    public String getMaskedApiKey() {
        String key = getApiKey();
        if (key == null || key.trim().isEmpty()) return "";
        String trimmed = key.trim();
        if (trimmed.length() <= 8) return "••••••••";
        return trimmed.substring(0, 4) + "••••••••" + trimmed.substring(trimmed.length() - 4);
    }

    public void clearApiKey() {
        prefs.edit()
                .remove(KEY_ENC_API_KEY)
                .remove(KEY_ENC_IV)
                .remove(KEY_LEGACY_API_KEY)
                .apply();
    }

    @RequiresApi(api = Build.VERSION_CODES.M)
    private SecretKey getOrCreateKeystoreKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEYSTORE_ALIAS)) {
            KeyStore.Entry entry = ks.getEntry(KEYSTORE_ALIAS, null);
            if (entry instanceof KeyStore.SecretKeyEntry) {
                return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
            }
        }
        KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        keyGenerator.init(spec);
        return keyGenerator.generateKey();
    }
}
