package com.picora.heritage;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

/**
 * Real Firebase Authentication client using Google Identity Toolkit REST API over HTTPS.
 * Supports Sign In, Sign Up (with display name), Forgot Password email, and Token Refresh.
 * The Web API key is injected from gitignored firebase.properties or google-services.json.
 */
public class FirebaseAuthService {
    private static final String BASE_IDENTITY = "https://identitytoolkit.googleapis.com/v1/accounts:";
    private static final String BASE_TOKEN = "https://securetoken.googleapis.com/v1/token";
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface AuthCallback {
        void onSuccess(SecureSessionStore.Session session);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess(String message);
        void onError(String message);
    }

    public static boolean isConfigured() {
        String key = BuildConfig.FIREBASE_WEB_API_KEY;
        return key != null && !key.trim().isEmpty() && !key.startsWith("YOUR_");
    }

    public static String validateName(String raw, String lang) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) return Strings.get(lang, "err_name_empty");
        if (trimmed.length() < 2) return Strings.get(lang, "err_name_short");
        return null;
    }

    public static String validateEmail(String raw, String lang) {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.isEmpty()) return Strings.get(lang, "err_email_empty");
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) return Strings.get(lang, "err_email_invalid");
        return null;
    }

    public static String validatePassword(String raw, String lang) {
        String val = raw == null ? "" : raw;
        if (val.isEmpty()) return Strings.get(lang, "err_password_empty");
        if (val.length() < 8) return Strings.get(lang, "err_password_short");
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < val.length(); i++) {
            char ch = val.charAt(i);
            if (Character.isLetter(ch)) hasLetter = true;
            if (Character.isDigit(ch)) hasDigit = true;
        }
        if (!hasLetter || !hasDigit) return Strings.get(lang, "err_password_weak");
        return null;
    }

    public static String validateConfirmPassword(String confirm, String password, String lang) {
        String c = confirm == null ? "" : confirm;
        if (c.isEmpty()) return Strings.get(lang, "err_confirm_empty");
        if (!c.equals(password == null ? "" : password)) return Strings.get(lang, "err_confirm_mismatch");
        return null;
    }

    public static void signIn(Context ctx, String email, String password, String lang, AuthCallback cb) {
        if (!isConfigured()) {
            cb.onError(Strings.get(lang, "err_firebase_missing"));
            return;
        }
        if (!HeritageRepository.isOnline(ctx)) {
            cb.onError(Strings.get(lang, "err_auth_offline"));
            return;
        }
        final Context appCtx = ctx.getApplicationContext();
        EXEC.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email.trim());
                body.put("password", password);
                body.put("returnSecureToken", true);

                String url = BASE_IDENTITY + "signInWithPassword?key=" + enc(BuildConfig.FIREBASE_WEB_API_KEY);
                HttpResult res = postJson(url, body.toString());
                JSONObject json = new JSONObject(res.body);
                if (res.code >= 200 && res.code < 300) {
                    SecureSessionStore.Session s = parseAuthSession(json, email.trim(), "");
                    new SecureSessionStore(appCtx).save(s);
                    MAIN.post(() -> cb.onSuccess(s));
                } else {
                    String msg = mapFirebaseError(json, lang);
                    MAIN.post(() -> cb.onError(msg));
                }
            } catch (Exception e) {
                MAIN.post(() -> cb.onError(Strings.get(lang, "err_auth_network")));
            }
        });
    }

    public static void signUp(Context ctx, String fullName, String email, String password,
                              String lang, AuthCallback cb) {
        if (!isConfigured()) {
            cb.onError(Strings.get(lang, "err_firebase_missing"));
            return;
        }
        if (!HeritageRepository.isOnline(ctx)) {
            cb.onError(Strings.get(lang, "err_auth_offline"));
            return;
        }
        final Context appCtx = ctx.getApplicationContext();
        EXEC.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email.trim());
                body.put("password", password);
                body.put("returnSecureToken", true);

                String url = BASE_IDENTITY + "signUp?key=" + enc(BuildConfig.FIREBASE_WEB_API_KEY);
                HttpResult res = postJson(url, body.toString());
                JSONObject json = new JSONObject(res.body);
                if (res.code >= 200 && res.code < 300) {
                    String idToken = json.optString("idToken", "");
                    String cleanName = fullName.trim();
                    // Best-effort update displayName in Firebase profile
                    try {
                        JSONObject prof = new JSONObject();
                        prof.put("idToken", idToken);
                        prof.put("displayName", cleanName);
                        prof.put("returnSecureToken", false);
                        postJson(BASE_IDENTITY + "update?key=" + enc(BuildConfig.FIREBASE_WEB_API_KEY),
                                prof.toString());
                    } catch (Exception ignored) {
                    }
                    SecureSessionStore.Session s = parseAuthSession(json, email.trim(), cleanName);
                    new SecureSessionStore(appCtx).save(s);
                    MAIN.post(() -> cb.onSuccess(s));
                } else {
                    String msg = mapFirebaseError(json, lang);
                    MAIN.post(() -> cb.onError(msg));
                }
            } catch (Exception e) {
                MAIN.post(() -> cb.onError(Strings.get(lang, "err_auth_network")));
            }
        });
    }

    public static void sendPasswordReset(Context ctx, String email, String lang, SimpleCallback cb) {
        if (!isConfigured()) {
            cb.onError(Strings.get(lang, "err_firebase_missing"));
            return;
        }
        if (!HeritageRepository.isOnline(ctx)) {
            cb.onError(Strings.get(lang, "err_auth_offline"));
            return;
        }
        EXEC.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("requestType", "PASSWORD_RESET");
                body.put("email", email.trim());

                String url = BASE_IDENTITY + "sendOobCode?key=" + enc(BuildConfig.FIREBASE_WEB_API_KEY);
                HttpResult res = postJson(url, body.toString());
                if (res.code >= 200 && res.code < 300) {
                    MAIN.post(() -> cb.onSuccess(Strings.get(lang, "reset_sent_msg")));
                } else {
                    JSONObject json = new JSONObject(res.body);
                    String msg = mapFirebaseError(json, lang);
                    MAIN.post(() -> cb.onError(msg));
                }
            } catch (Exception e) {
                MAIN.post(() -> cb.onError(Strings.get(lang, "err_auth_network")));
            }
        });
    }

    public static void refreshSessionIfNeeded(Context ctx, AuthCallback cb) {
        SecureSessionStore store = new SecureSessionStore(ctx);
        SecureSessionStore.Session current = store.load();
        if (current == null) {
            cb.onError("No session");
            return;
        }
        if (!current.isExpired() || !isConfigured() || !HeritageRepository.isOnline(ctx)) {
            // Keep valid cached session so offline heritage learning continues smoothly.
            cb.onSuccess(current);
            return;
        }
        final Context appCtx = ctx.getApplicationContext();
        EXEC.execute(() -> {
            try {
                String form = "grant_type=refresh_token&refresh_token=" + enc(current.refreshToken);
                String url = BASE_TOKEN + "?key=" + enc(BuildConfig.FIREBASE_WEB_API_KEY);
                HttpResult res = postRaw(url, "application/x-www-form-urlencoded", form);
                if (res.code >= 200 && res.code < 300) {
                    JSONObject json = new JSONObject(res.body);
                    long expiresIn = json.optLong("expires_in", 3600L);
                    SecureSessionStore.Session refreshed = new SecureSessionStore.Session(
                            json.optString("user_id", current.uid),
                            current.email,
                            current.displayName,
                            json.optString("id_token", current.idToken),
                            json.optString("refresh_token", current.refreshToken),
                            System.currentTimeMillis() + expiresIn * 1000L
                    );
                    new SecureSessionStore(appCtx).save(refreshed);
                    MAIN.post(() -> cb.onSuccess(refreshed));
                } else if (res.code == 400 || res.code == 401) {
                    new SecureSessionStore(appCtx).clear();
                    MAIN.post(() -> cb.onError("Session expired"));
                } else {
                    MAIN.post(() -> cb.onSuccess(current));
                }
            } catch (Exception e) {
                MAIN.post(() -> cb.onSuccess(current));
            }
        });
    }

    public static void signOut(Context ctx) {
        new SecureSessionStore(ctx).clear();
    }

    private static SecureSessionStore.Session parseAuthSession(JSONObject json, String fallbackEmail, String fallbackName) {
        long expiresIn = Long.parseLong(json.optString("expiresIn", "3600"));
        String name = json.optString("displayName", "");
        if (name.isEmpty()) name = fallbackName;
        return new SecureSessionStore.Session(
                json.optString("localId", ""),
                json.optString("email", fallbackEmail),
                name,
                json.optString("idToken", ""),
                json.optString("refreshToken", ""),
                System.currentTimeMillis() + expiresIn * 1000L
        );
    }

    private static String mapFirebaseError(JSONObject json, String lang) {
        String code = "";
        JSONObject err = json.optJSONObject("error");
        if (err != null) code = err.optString("message", "");
        if (code.contains("INVALID_LOGIN_CREDENTIALS")
                || code.contains("INVALID_PASSWORD")
                || code.contains("EMAIL_NOT_FOUND")) {
            return Strings.get(lang, "err_fb_invalid_creds");
        }
        if (code.contains("EMAIL_EXISTS")) {
            return Strings.get(lang, "err_fb_email_exists");
        }
        if (code.contains("WEAK_PASSWORD")) {
            return Strings.get(lang, "err_password_weak");
        }
        if (code.contains("INVALID_EMAIL")) {
            return Strings.get(lang, "err_email_invalid");
        }
        if (code.contains("USER_DISABLED")) {
            return Strings.get(lang, "err_fb_disabled");
        }
        if (code.contains("TOO_MANY_ATTEMPTS")) {
            return Strings.get(lang, "err_fb_too_many");
        }
        if (code.contains("OPERATION_NOT_ALLOWED")) {
            return Strings.get(lang, "err_fb_disabled_method");
        }
        if (code.contains("API_KEY_INVALID") || code.contains("API key")) {
            return Strings.get(lang, "err_firebase_missing");
        }
        return Strings.get(lang, "err_auth_generic");
    }

    private static String enc(String v) throws Exception {
        return URLEncoder.encode(v, "UTF-8");
    }

    private static class HttpResult {
        final int code;
        final String body;
        HttpResult(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private static HttpResult postJson(String urlStr, String jsonBody) throws Exception {
        return postRaw(urlStr, "application/json; charset=UTF-8", jsonBody);
    }

    private static HttpResult postRaw(String urlStr, String contentType, String payload) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", contentType);
        byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
        conn.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
        }
        conn.disconnect();
        return new HttpResult(code, sb.toString());
    }
}
