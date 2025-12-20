package chatclientapp;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

public class ChatClient {

    private Socket serverSocket;
    private BufferedReader serverReader;
    private PrintWriter serverWriter;

    private String currentUsername;

    // ====== Encryption (AES-128-GCM) ======
    private boolean encryptEnabled = true; // Mặc định bật mã hóa
    private SecretKey chatKey = CryptoUtil.keyFromPassphrase("room-1-secret"); // đổi theo ý bạn

    public void setEncryptEnabled(boolean enabled) {
        this.encryptEnabled = enabled;
    }

    public boolean isEncryptEnabled() {
        return encryptEnabled;
    }

    // cho phép set "mật mã phòng chat" (dùng để dẫn xuất key, KHÔNG phải mật khẩu đăng nhập)
    public void setChatPassphrase(String passphrase) {
        this.chatKey = CryptoUtil.keyFromPassphrase(passphrase);
    }

    public boolean connect(String host, int port) {
        try {
            serverSocket = new Socket(host, port);

            serverReader = new BufferedReader(
                    new InputStreamReader(serverSocket.getInputStream(), StandardCharsets.UTF_8));

            // đảm bảo writer cũng UTF-8 (tránh lỗi ký tự)
            serverWriter = new PrintWriter(
                    new OutputStreamWriter(serverSocket.getOutputStream(), StandardCharsets.UTF_8),
                    true
            );

            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    // Gửi line (protocol luôn plaintext, không encrypt ở đây)
    public void sendLine(String line) {
        if (serverWriter == null) return;
        serverWriter.println(line);
    }
    
    // Helper: encrypt content nếu bật encryption
    public String encryptContentIfNeeded(String content) {
        System.out.println("====CLIENT LOG==== encryptContentIfNeeded: content='" + content + "', length=" + (content != null ? content.length() : 0) + ", encryptEnabled=" + encryptEnabled);
        if (!encryptEnabled || content == null) return content;
        try {
            String encrypted = CryptoUtil.encrypt(content, chatKey);
            System.out.println("====CLIENT LOG==== encryptContentIfNeeded: encrypted length=" + (encrypted != null ? encrypted.length() : 0));
            return encrypted;
        } catch (Exception e) {
            System.out.println("====CLIENT LOG==== encryptContentIfNeeded: EXCEPTION - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            // Nếu lỗi encrypt, trả về null để caller biết và không gửi
            return null;
        }
    }
    
    // Helper: decrypt content nếu cần
    public String decryptContentIfNeeded(String content) {
        if (content == null) return null;
        try {
            String decrypted = CryptoUtil.decryptIfNeeded(content, chatKey);
            System.out.println("====CLIENT LOG==== decryptContentIfNeeded: SUCCESS, decrypted length=" + (decrypted != null ? decrypted.length() : 0) + ", content='" + (decrypted != null && decrypted.length() > 50 ? decrypted.substring(0, 50) + "..." : decrypted) + "'");
            return decrypted;
        } catch (Exception e) {
            System.out.println("====CLIENT LOG==== decryptContentIfNeeded: EXCEPTION - " + e.getClass().getSimpleName() + ": " + e.getMessage());
            e.printStackTrace();
            // Nếu lỗi decrypt, trả về nguyên bản (có thể là plaintext hoặc corrupt)
            System.out.println("====CLIENT LOG==== decryptContentIfNeeded: Returning original content due to exception");
            return content;
        }
    }
    
    // Helper: encrypt file chunk (base64 string) nếu bật encryption
    public String encryptFileChunkIfNeeded(String chunk) {
        if (!encryptEnabled || chunk == null) return chunk;
        try {
            return CryptoUtil.encrypt(chunk, chatKey);
        } catch (Exception e) {
            e.printStackTrace();
            // Nếu lỗi encrypt, trả về null để caller biết và không gửi
            return null;
        }
    }
    
    // Helper: decrypt file chunk nếu cần
    public String decryptFileChunkIfNeeded(String chunk) {
        if (chunk == null) return null;
        try {
            return CryptoUtil.decryptIfNeeded(chunk, chatKey);
        } catch (Exception e) {
            e.printStackTrace();
            // Nếu lỗi decrypt, trả về nguyên bản (có thể là plaintext hoặc corrupt)
            return chunk;
        }
    }
    
    // Getter cho chatKey (để ServerListener dùng)
    public SecretKey getChatKey() {
        return chatKey;
    }

    public BufferedReader getServerReader() {
        return serverReader;
    }

    public void setCurrentUsername(String username) {
        System.out.println("====CLIENT LOG==== ChatClient.setCurrentUsername: setting to '" + username + "' (old value was '" + this.currentUsername + "')");
        this.currentUsername = username;
    }

    public String getCurrentUsername() {
        System.out.println("====CLIENT LOG==== ChatClient.getCurrentUsername: returning '" + this.currentUsername + "'");
        return currentUsername;
    }
}
