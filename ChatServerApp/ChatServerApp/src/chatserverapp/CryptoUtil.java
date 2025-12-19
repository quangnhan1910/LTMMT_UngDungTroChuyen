/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package chatserverapp;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class CryptoUtil {
    // ✅ TÊN MÃ HOÁ: AES-128-GCM (Java: AES/GCM/NoPadding)
    private static final String TRANSFORM = "AES/GCM/NoPadding";
    private static final int IV_LEN = 12;        // IV 12 bytes cho GCM
    private static final int TAG_LEN_BITS = 128; // tag 16 bytes

    // Lấy key 16 bytes (AES-128) từ "passphrase phòng chat"
    public static SecretKey keyFromPassphrase(String passphrase) {
        try {
            byte[] full = MessageDigest.getInstance("SHA-256")
                    .digest(passphrase.getBytes(StandardCharsets.UTF_8));
            byte[] k16 = new byte[16];
            System.arraycopy(full, 0, k16, 0, 16);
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
        byte[] iv = b64d(parts[1]);
        byte[] ct = b64d(parts[2]);

        Cipher c = Cipher.getInstance(TRANSFORM);
        c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));

        byte[] pt = c.doFinal(ct);
        return new String(pt, StandardCharsets.UTF_8);
    }

    private static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
    private static byte[] b64d(String s) { return Base64.getDecoder().decode(s); }
}
