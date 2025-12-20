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
        System.out.println("====CLIENT LOG==== CryptoUtil.encrypt: plain='" + plain + "', length=" + plain.length() + ", bytes=" + java.util.Arrays.toString(plain.getBytes(StandardCharsets.UTF_8)));
        
        byte[] iv = new byte[IV_LEN];
        new SecureRandom().nextBytes(iv);

        Cipher c = Cipher.getInstance(TRANSFORM);
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));

        byte[] plainBytes = plain.getBytes(StandardCharsets.UTF_8);
        System.out.println("====CLIENT LOG==== CryptoUtil.encrypt: plainBytes length=" + plainBytes.length);
        
        byte[] ct = c.doFinal(plainBytes);
        String result = "ENC:" + b64(iv) + ":" + b64(ct);
        System.out.println("====CLIENT LOG==== CryptoUtil.encrypt: result='" + result.substring(0, Math.min(50, result.length())) + "...'");
        return result;
    }

    public static String decryptIfNeeded(String payload, SecretKey key) throws Exception {
        if (payload == null) return null;
        if (!payload.startsWith("ENC:")) {
            System.out.println("====CLIENT LOG==== decryptIfNeeded: Not encrypted (no ENC: prefix), returning as-is");
            return payload;
        }

        String[] parts = payload.split(":", 3);
        // Validate format: phải có đủ 3 phần (ENC, IV, ciphertext)
        if (parts.length < 3 || parts[1].isEmpty() || parts[2].isEmpty()) {
            System.out.println("====CLIENT LOG==== decryptIfNeeded: Invalid format, parts.length=" + parts.length);
            // Format không đúng, trả về nguyên bản (có thể là plaintext)
            return payload;
        }

        try {
            System.out.println("====CLIENT LOG==== decryptIfNeeded: parts[1] (IV base64)='" + parts[1] + "', parts[2] (ciphertext base64)='" + (parts[2].length() > 100 ? parts[2].substring(0, 100) + "..." : parts[2]) + "'");
            
            byte[] iv = b64d(parts[1]);
            byte[] ct = b64d(parts[2]);
            
            System.out.println("====CLIENT LOG==== decryptIfNeeded: IV length=" + iv.length + ", ciphertext length=" + ct.length);
            
            // Validate IV length
            if (iv.length != IV_LEN) {
                System.out.println("====CLIENT LOG==== decryptIfNeeded: Invalid IV length, expected " + IV_LEN + ", got " + iv.length);
                return payload; // IV không đúng độ dài
            }

            Cipher c = Cipher.getInstance(TRANSFORM);
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LEN_BITS, iv));
            byte[] pt = c.doFinal(ct);

            System.out.println("====CLIENT LOG==== decryptIfNeeded: Plaintext bytes length=" + pt.length + ", bytes=" + java.util.Arrays.toString(pt));
            
            // Đảm bảo dùng UTF-8 encoding khi convert bytes sang String
            String result = new String(pt, StandardCharsets.UTF_8);
            
            // Kiểm tra nếu result có ký tự replacement character
            if (result.contains("\uFFFD")) {
                System.out.println("====CLIENT LOG==== decryptIfNeeded: WARNING - Result contains replacement character (U+FFFD)!");
                // Thử decode lại với CharsetDecoder để xem có lỗi không
                java.nio.charset.CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();
                try {
                    java.nio.CharBuffer charBuffer = decoder.decode(java.nio.ByteBuffer.wrap(pt));
                    result = charBuffer.toString();
                    System.out.println("====CLIENT LOG==== decryptIfNeeded: Re-decoded with CharsetDecoder, result='" + result + "'");
                } catch (java.nio.charset.CharacterCodingException e) {
                    System.out.println("====CLIENT LOG==== decryptIfNeeded: CharacterCodingException: " + e.getMessage());
                }
            }
            
            System.out.println("====CLIENT LOG==== decryptIfNeeded: Decryption successful, result length=" + result.length() + ", result='" + result + "', result bytes=" + java.util.Arrays.toString(result.getBytes(StandardCharsets.UTF_8)));
            
            return result;
        } catch (Exception e) {
            System.out.println("====CLIENT LOG==== decryptIfNeeded: Decryption EXCEPTION - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            // Lỗi decrypt (có thể do key sai, format sai, hoặc corrupt data)
            // Trả về nguyên bản để caller quyết định
            throw e;
        }
    }

    private static String b64(byte[] b) { return Base64.getEncoder().encodeToString(b); }
    private static byte[] b64d(String s) { return Base64.getDecoder().decode(s); }
}
