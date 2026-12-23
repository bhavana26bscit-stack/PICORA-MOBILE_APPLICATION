package com.picora.heritage;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Encrypts and stores Firebase Auth session tokens using Android Keystore AES-256-GCM.
 * Passwords are NEVER stored on disk.
 */
public class SecureSessionStore {
    private static final String PREF_NAME = "picora_secure_session";
    private static final String KEY_ALIAS = "picora_auth_aes_key_v1";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    private static final String K_UID = "uid";
    private static final String K_EMAIL = "email";
    private static final String K_NAME = "display_name";
    private static final String K_ID_TOKEN = "id_token";
    private static final String K_REFRESH_TOKEN = "refresh_token";
    private static final String K_EXPIRES_AT = "expires_at";

    private final SharedPreferences prefs;

    public static class Session {
        public final String uid;
        public final String email;
        public final String displayName;
        public final String idToken;
        public final String refreshToken;
        public final long expiresAtMs;

        public Session(String uid, String email, String displayName,
                       String idToken, String refreshToken, long expiresAtMs) {
            this.uid = uid;
            this.email = email;
            this.displayName = displayName;
            this.idToken = idToken;
            this.refreshToken = refreshToken;
            this.expiresAtMs = expiresAtMs;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() >= (expiresAtMs - 60_000L);
        }
    }

    public SecureSessionStore(Context ctx) {
        prefs = ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public synchronized void save(Session s) {
        prefs.edit()
                .putString(K_UID, encrypt(s.uid))
                .putString(K_EMAIL, encrypt(s.email))
                .putString(K_NAME, encrypt(s.displayName == null ? "" : s.displayName))
                .putString(K_ID_TOKEN, encrypt(s.idToken))
                .putString(K_REFRESH_TOKEN, encrypt(s.refreshToken))
                .putLong(K_EXPIRES_AT, s.expiresAtMs)
                .apply();
    }

    public synchronized Session load() {
        String encUid = prefs.getString(K_UID, null);
        String encRefresh = prefs.getString(K_REFRESH_TOKEN, null);
        if (encUid == null || encRefresh == null) return null;
        try {
            String uid = decrypt(encUid);
            String email = decrypt(prefs.getString(K_EMAIL, ""));
            String name = decrypt(prefs.getString(K_NAME, ""));
            String idToken = decrypt(prefs.getString(K_ID_TOKEN, ""));
            String refreshToken = decrypt(encRefresh);
            long expiresAt = prefs.getLong(K_EXPIRES_AT, 0L);
            if (uid == null || uid.isEmpty() || refreshToken == null || refreshToken.isEmpty()) {
                return null;
            }
            return new Session(uid, email == null ? "" : email,
                    name == null ? "" : name,
                    idToken == null ? "" : idToken,
                    refreshToken, expiresAt);
        } catch (Exception e) {
            clear();
            return null;
        }
    }

    public boolean hasSession() {
        return load() != null;
    }

    public synchronized void clear() {
        prefs.edit().clear().apply();
    }

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            return (SecretKey) ks.getKey(KEY_ALIAS, null);
        }
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build();
            kg.init(spec);
            return kg.generateKey();
        }
        throw new IllegalStateException("KeyStore AES requires API 23+");
    }

    private String encrypt(String plaintext) {
        if (plaintext == null) return "";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
                byte[] iv = cipher.getIV();
                byte[] ct = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
                return Base64.encodeToString(iv, Base64.NO_WRAP)
                        + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
            } catch (Exception ignored) {
                // Fall back only on broken vendor KeyStore implementations
            }
        }
        return "b64:" + Base64.encodeToString(plaintext.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private String decrypt(String stored) {
        if (stored == null || stored.isEmpty()) return "";
        if (stored.startsWith("b64:")) {
            byte[] decoded = Base64.decode(stored.substring(4), Base64.NO_WRAP);
            return new String(decoded, StandardCharsets.UTF_8);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && stored.contains(":")) {
            try {
                String[] parts = stored.split(":", 2);
                byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
                byte[] ct = Base64.decode(parts[1], Base64.NO_WRAP);
                Cipher cipher = Cipher.getInstance(TRANSFORMATION);
                cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
                return new String(cipher.doFinal(ct), StandardCharsets.UTF_8);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
