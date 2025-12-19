package chatclientapp;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class CryptoUtil {
    // ✅ AES-128-GCM
    private static final String TRANSFORM = "AES/GCM/NoPadding";
    private static final int IV_LEN = 12;
    private static final int TAG_LEN_BITS = 128;

    public static SecretKey keyFromPassphrase(String passphrase) {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-256")
                    .digest(passphrase.getBytes(StandardCharsets.UTF_8));
            byte[] k16 = new byte[16];
            System.arraycopy(sha, 0, k16, 0, 16);
            return new SecretKeySpec(k16, "AES");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String encrypt(String plain, SecretKey key) throws Exception {
        byte[] iv = new byte[IV_LEN];
        new SecureRandom().nextBytes(iv);

        Cipher c = Cipher.getInstance(TRANSFORM);
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));

        byte[] ct = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return "ENC:" + b64(iv) + ":" + b64(ct);
    }

    public static String decryptIfNeeded(String payload, SecretKey key) throws Exception {
        if (payload == null) return null;
        if (!payload.startsWith("ENC:")) return payload;

        String[] parts = payload.split(":", 3);
        // Validate format: phải có đủ 3 phần (ENC, IV, ciphertext)
        if (parts.length < 3 || parts[1].isEmpty() || parts[2].isEmpty()) {
            // Format không đúng, trả về nguyên bản (có thể là plaintext)
            return payload;
        }

        try {
            byte[] iv = b64d(parts[1]);
            byte[] ct = b64d(parts[2]);
            
            // Validate IV length
            if (iv.length != IV_LEN) {
                return payload; // IV không đúng độ dài
            }

            Cipher c = Cipher.getInstance(TRANSFORM);
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));
            byte[] pt = c.doFinal(ct);

            return new String(pt, StandardCharsets.UTF_8);
        } catch (Exception e) {
            // Lỗi decrypt (có thể do key sai, format sai, hoặc corrupt data)
            // Trả về nguyên bản để caller quyết định
            throw e;
        }
    }

    private static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
    private static byte[] b64d(String s) { return Base64.getDecoder().decode(s); }
}
