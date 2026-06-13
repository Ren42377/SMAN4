package id.web.bimasoft.sman4kotabengkuluv55;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import com.google.android.gms.ads.identifier.AdvertisingIdClient;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * Utilitas verifikasi lisensi via Supabase RPC.
 * Credentials di-obfuscate dengan XOR encoding agar tidak plaintext di APK.
 * Device binding memakai GAID agar tidak berubah saat signing key app berubah.
 */
public final class LicenseChecker {

    private static final String TAG = "SVC";
    private static final String PREF_FILE = "x_cfg";
    private static final String PREF_KEY = "x_data";
    private static final String PREF_INSTALL_ID = "x_install_id";
    private static final String CACHE_SEED = "license_cache_v2";
    private static final String ZERO_GAID = "00000000-0000-0000-0000-000000000000";

    // ================================================================
    // XOR MASK — dipakai untuk decode string ter-obfuscate
    // ================================================================
    private static final int[] M = {
        0x4A, 0x7B, 0x2C, 0x5D, 0x1E, 0x6F, 0x3A, 0x0B,
        0x5C, 0x3D, 0x6E, 0x1F, 0x48, 0x79, 0x2A, 0x5B
    };

    // ================================================================
    // SUPABASE CREDENTIALS — XOR-ENCODED
    // ================================================================
    // PETUNJUK PENGGANTIAN:
    //   1. Buka online Java compiler (misal: https://www.jdoodle.com/online-java-compiler)
    //   2. Jalankan method main() di bawah class ini, atau panggil:
    //        System.out.println(encode("https://PROJECT_ID.supabase.co"));
    //        System.out.println(encode("eyJhbGciOi....anon_key_kamu"));
    //   3. Salin output-nya, ganti isi array _U dan _K di bawah ini.
    // ================================================================

    // Supabase Project URL (XOR-encoded)
    private static final int[] _U = {
        0x22, 0x0F, 0x58, 0x2D, 0x6D, 0x55, 0x15, 0x24,
        0x35, 0x57, 0x0B, 0x66, 0x26, 0x1D, 0x42, 0x2C,
        0x2F, 0x0C, 0x55, 0x2A, 0x73, 0x18, 0x58, 0x66,
        0x2C, 0x4B, 0x00, 0x7B, 0x66, 0x0A, 0x5F, 0x2B,
        0x2B, 0x19, 0x4D, 0x2E, 0x7B, 0x41, 0x59, 0x64
    };

    // Supabase Anon Key (XOR-encoded)
    private static final int[] _K = {
        0x2F, 0x02, 0x66, 0x35, 0x7C, 0x28, 0x59, 0x62,
        0x13, 0x54, 0x24, 0x56, 0x1D, 0x03, 0x63, 0x6A,
        0x04, 0x12, 0x65, 0x2E, 0x57, 0x01, 0x68, 0x3E,
        0x3F, 0x7E, 0x27, 0x29, 0x01, 0x12, 0x5A, 0x03,
        0x1C, 0x38, 0x66, 0x64, 0x30, 0x0A, 0x43, 0x41,
        0x2C, 0x5E, 0x5D, 0x52, 0x21, 0x36, 0x43, 0x11,
        0x30, 0x1F, 0x74, 0x1F, 0x76, 0x36, 0x57, 0x4D,
        0x26, 0x67, 0x3D, 0x56, 0x3B, 0x30, 0x44, 0x11,
        0x26, 0x21, 0x45, 0x14, 0x28, 0x26, 0x57, 0x67,
        0x2D, 0x67, 0x36, 0x73, 0x3D, 0x23, 0x6D, 0x33,
        0x79, 0x21, 0x74, 0x39, 0x2B, 0x0B, 0x08, 0x3A,
        0x6F, 0x64, 0x03, 0x2E, 0x3F, 0x1D, 0x47, 0x6E,
        0x21, 0x32, 0x45, 0x2A, 0x77, 0x0C, 0x57, 0x32,
        0x2F, 0x67, 0x3D, 0x56, 0x7E, 0x30, 0x47, 0x1D,
        0x3F, 0x19, 0x1E, 0x69, 0x77, 0x23, 0x79, 0x41,
        0x2C, 0x64, 0x36, 0x4E, 0x21, 0x36, 0x40, 0x1E,
        0x79, 0x35, 0x56, 0x3A, 0x2D, 0x20, 0x7E, 0x52,
        0x6C, 0x70, 0x04, 0x4E, 0x3B, 0x30, 0x47, 0x0D,
        0x7E, 0x18, 0x6F, 0x14, 0x28, 0x22, 0x50, 0x4A,
        0x69, 0x73, 0x2A, 0x52, 0x7A, 0x34, 0x40, 0x0A,
        0x33, 0x35, 0x64, 0x6D, 0x30, 0x15, 0x69, 0x4A,
        0x28, 0x5F, 0x08, 0x26, 0x07, 0x31, 0x70, 0x6D,
        0x15, 0x56, 0x6B, 0x0A, 0x27, 0x01, 0x50, 0x51,
        0x2C, 0x6D, 0x25, 0x47, 0x70, 0x0B, 0x4D, 0x2F,
        0x7C, 0x0D, 0x75, 0x33, 0x33, 0x0E, 0x77, 0x51,
        0x25, 0x6B, 0x25, 0x66, 0x3A, 0x29, 0x1A, 0x16
    };

    // RPC endpoint path (XOR-encoded)
    // Decodes to "/rest/v1/rpc/verify_license"
    private static final int[] _P = {
        0x65, 0x09, 0x49, 0x2E, 0x6A, 0x40, 0x4C, 0x3A,
        0x73, 0x4F, 0x1E, 0x7C, 0x67, 0x0F, 0x4F, 0x29,
        0x23, 0x1D, 0x55, 0x02, 0x72, 0x06, 0x59, 0x6E,
        0x32, 0x4E, 0x0B
    };

    // ================================================================
    // DECODE — ubah array XOR kembali ke string
    // ================================================================
    private static String d(int[] enc) {
        char[] c = new char[enc.length];
        for (int i = 0; i < enc.length; i++) {
            c[i] = (char) (enc[i] ^ M[i % M.length]);
        }
        return new String(c);
    }

    static String getSupabaseBaseUrl() {
        return d(_U);
    }

    static String getSupabaseAnonKey() {
        return d(_K);
    }

    // ================================================================
    // ENCODE HELPER
    // ================================================================
    // Cara pakai:
    //   Buka online Java compiler, buat class dengan method main:
    //
    //     public static void main(String[] args) {
    //         int[] M = {0x4A,0x7B,0x2C,0x5D,0x1E,0x6F,0x3A,0x0B,
    //                    0x5C,0x3D,0x6E,0x1F,0x48,0x79,0x2A,0x5B};
    //         String url = "https://xxxxx.supabase.co";   // ganti
    //         String key = "eyJhbGciOi.....";             // ganti
    //         System.out.println("_U = " + encode(url, M));
    //         System.out.println("_K = " + encode(key, M));
    //     }
    //
    //     static String encode(String s, int[] mask) {
    //         StringBuilder sb = new StringBuilder("{ ");
    //         for (int i = 0; i < s.length(); i++) {
    //             sb.append(String.format("0x%02X", s.charAt(i) ^ mask[i % mask.length]));
    //             if (i < s.length() - 1) sb.append(", ");
    //             if ((i + 1) % 8 == 0) sb.append("\n  ");
    //         }
    //         sb.append(" }");
    //         return sb.toString();
    //     }
    //
    // Salin output ke array _U dan _K di atas.
    // ================================================================

    // ================================================================
    // CALLBACK INTERFACE
    // ================================================================
    public interface OnLicenseResult {
        /** Lisensi valid / berhasil diaktivasi */
        void onSuccess();
        /** Gagal — errorType: "invalid_key", "device_mismatch", "network_error" */
        void onFailure(String errorType);
    }

    public interface OnLicenseLookupResult {
        void onFound(String licenseKey);
        void onNotFound();
        void onFailure(String errorType);
    }

    // ================================================================
    // PUBLIC API
    // ================================================================

    /** Cek apakah lisensi sudah terverifikasi dari cache lokal terenkripsi */
    public static boolean isLicensed(Context ctx) {
        return getCachedLicense(ctx) != null;
    }

    /** Ambil license key yang tersimpan di cache (jika ada) */
    public static String getCachedLicense(Context ctx) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
            String encrypted = sp.getString(PREF_KEY, null);
            if (encrypted == null) return null;

            String decrypted = decrypt(encrypted, CACHE_SEED);
            if (decrypted != null && decrypted.startsWith("v:")) {
                return decrypted.substring(2);
            }
        } catch (Exception e) {
            Log.e(TAG, "Cache read failed", e);
        }
        return null;
    }

    /** Hapus cache lisensi (untuk fitur revoke) */
    public static void clearLicense(Context ctx) {
        ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
           .edit().remove(PREF_KEY).apply();
    }

    /** Simpan status lisensi ke cache lokal terenkripsi */
    private static void saveLicense(Context ctx, String licenseKey) {
        try {
            String plain = "v:" + licenseKey;
            String encrypted = encrypt(plain, CACHE_SEED);
            ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
               .edit().putString(PREF_KEY, encrypted).apply();
        } catch (Exception e) {
            Log.e(TAG, "Save failed", e);
        }
    }

    /** Ambil device binding ID untuk backend lisensi. Prioritas utama adalah GAID. */
    public static String getDeviceId(Context ctx) {
        String gaid = getAdvertisingId(ctx);
        if (gaid != null) {
            return gaid;
        }
        return getOrCreateInstallId(ctx);
    }

    private static String getAdvertisingId(Context ctx) {
        try {
            AdvertisingIdClient.Info info = AdvertisingIdClient.getAdvertisingIdInfo(ctx.getApplicationContext());
            if (info != null) {
                String gaid = info.getId();
                if (gaid != null && !gaid.trim().isEmpty() && !ZERO_GAID.equals(gaid)) {
                    return gaid.trim();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "GAID unavailable: " + e.getClass().getSimpleName());
        }
        return null;
    }

    /** Verifikasi cache license ke Supabase tanpa mengikat ulang device */
    public static void verify(Context ctx, String licenseKey, OnLicenseResult callback) {
        requestLicense(ctx, licenseKey, "verify_license", false, callback);
    }

    /** Aktivasi manual license key dan izinkan binding device jika license belum dipakai */
    public static void activate(Context ctx, String licenseKey, OnLicenseResult callback) {
        requestLicense(ctx, licenseKey, "activate_license", true, callback);
    }

    private static void requestLicense(Context ctx, String licenseKey, String rpcName, boolean saveOnSuccess, OnLicenseResult callback) {
        final String baseUrl = d(_U);
        final String apiKey = d(_K);
        final String rpcPath = d(_P).replace("verify_license", rpcName);
        final Context appCtx = ctx.getApplicationContext();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                final String deviceId = getDeviceId(appCtx);
                String fullUrl = baseUrl + rpcPath;
                Log.d(TAG, "Connecting to: " + fullUrl);

                URL url = new URL(fullUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("apikey", apiKey);
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                JSONObject body = new JSONObject();
                body.put("p_license_key", licenseKey.trim());
                body.put("p_device_id", deviceId);

                String bodyStr = body.toString();
                Log.d(TAG, "Request body: " + bodyStr);

                OutputStream os = conn.getOutputStream();
                os.write(bodyStr.getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();

                int code = conn.getResponseCode();
                Log.d(TAG, "HTTP status: " + code);

                // Baca response — handle null stream dengan aman
                java.io.InputStream stream = (code >= 200 && code < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                if (stream == null) {
                    Log.e(TAG, "Response stream null, HTTP " + code);
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                String responseStr = response.toString().trim();
                Log.d(TAG, "Response: " + responseStr);

                if (responseStr.isEmpty()) {
                    Log.e(TAG, "Empty response, HTTP " + code);
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                JSONObject result = new JSONObject(responseStr);
                boolean success = result.optBoolean("success", false);

                if (success) {
                    if (saveOnSuccess) {
                        saveLicense(appCtx, licenseKey.trim());
                    }
                    mainHandler.post(callback::onSuccess);
                } else {
                    String error = result.optString("error", "unknown");
                    Log.w(TAG, "License rejected: " + error);
                    mainHandler.post(() -> callback.onFailure(error));
                }
            } catch (Exception e) {
                Log.e(TAG, "Verify exception: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("network_error"));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    public static void findLicenseByDevice(Context ctx, OnLicenseLookupResult callback) {
        final String baseUrl = d(_U);
        final String apiKey = d(_K);
        final String rpcPath = d(_P).replace("verify_license", "find_license_by_device");
        final Context appCtx = ctx.getApplicationContext();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler mainHandler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                final String deviceId = getAdvertisingId(appCtx);
                if (deviceId == null) {
                    mainHandler.post(callback::onNotFound);
                    return;
                }
                URL url = new URL(baseUrl + rpcPath);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("apikey", apiKey);
                conn.setRequestProperty("Authorization", "Bearer " + apiKey);
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                JSONObject body = new JSONObject();
                body.put("p_device_id", deviceId);

                OutputStream os = conn.getOutputStream();
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                os.flush();
                os.close();

                int code = conn.getResponseCode();
                java.io.InputStream stream = (code >= 200 && code < 300)
                        ? conn.getInputStream()
                        : conn.getErrorStream();

                if (stream == null) {
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                String responseStr = response.toString().trim();
                if (responseStr.isEmpty()) {
                    mainHandler.post(() -> callback.onFailure("network_error"));
                    return;
                }

                JSONObject result = new JSONObject(responseStr);
                if (result.optBoolean("success", false)) {
                    String foundKey = result.optString("license_key", "").trim();
                    if (!foundKey.isEmpty()) {
                        saveLicense(appCtx, foundKey);
                        mainHandler.post(() -> callback.onFound(foundKey));
                    } else {
                        mainHandler.post(callback::onNotFound);
                    }
                    return;
                }

                String error = result.optString("error", "not_found");
                if ("not_found".equals(error)) {
                    mainHandler.post(callback::onNotFound);
                } else {
                    mainHandler.post(() -> callback.onFailure(error));
                }
            } catch (Exception e) {
                Log.e(TAG, "Lookup exception: " + e.getClass().getSimpleName() + " - " + e.getMessage());
                mainHandler.post(() -> callback.onFailure("network_error"));
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private static String getOrCreateInstallId(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
        String existing = sp.getString(PREF_INSTALL_ID, null);
        if (existing != null && !existing.trim().isEmpty()) {
            return existing;
        }
        String created = UUID.randomUUID().toString();
        sp.edit().putString(PREF_INSTALL_ID, created).apply();
        return created;
    }

    // ================================================================
    // AES ENCRYPTION — untuk cache lokal
    // ================================================================

    private static SecretKeySpec deriveKey(String seed) throws Exception {
        byte[] salted = (seed + d(new int[]{0x39, 0x16, 0x5D, 0x05}))
            .getBytes(StandardCharsets.UTF_8);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] hash = md.digest(salted);
        byte[] key = new byte[16];
        System.arraycopy(hash, 0, key, 0, 16);
        return new SecretKeySpec(key, "AES");
    }

    private static String encrypt(String plaintext, String seed) throws Exception {
        SecretKeySpec keySpec = deriveKey(seed);
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(encrypted, Base64.NO_WRAP);
    }

    private static String decrypt(String ciphertext, String seed) throws Exception {
        SecretKeySpec keySpec = deriveKey(seed);
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decrypted = cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP));
        return new String(decrypted, StandardCharsets.UTF_8);
    }
}
