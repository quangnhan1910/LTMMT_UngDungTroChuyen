package chatserverapp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {

    public static boolean register(String username, String password) {
        String sql = "INSERT INTO users(username, password_hash) VALUES(?, ?)";

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // Hash password bằng BCrypt trước khi lưu vào database
            String hashedPassword = PasswordHash.hashPassword(password);

            ps.setString(1, username);
            ps.setString(2, hashedPassword); // Lưu password đã hash
            ps.executeUpdate();
            return true;
        } catch (Exception ex) {
            System.out.println("Register error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    public static boolean checkLogin(String username, String password) {
        // Lấy password_hash từ database
        String sql = "SELECT password_hash FROM users WHERE username = ?";

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            
            if (!rs.next()) {
                // User không tồn tại
                System.out.println("Login: User '" + username + "' not found");
                return false;
            }
            
            String storedPasswordHash = rs.getString("password_hash");
            System.out.println("Login: User '" + username + "', stored hash: " + 
                (storedPasswordHash != null && storedPasswordHash.length() > 50 ? 
                 storedPasswordHash.substring(0, 50) + "..." : storedPasswordHash));
            
            // Kiểm tra xem password_hash có phải là BCrypt hash không
            if (storedPasswordHash != null && (storedPasswordHash.startsWith("$2a$") || 
                                               storedPasswordHash.startsWith("$2b$") || 
                                               storedPasswordHash.startsWith("$2y$"))) {
                // Password đã được hash bằng BCrypt
                System.out.println("Login: BCrypt hash detected for '" + username + "'");
                boolean match = PasswordHash.checkPassword(password, storedPasswordHash);
                if (match) {
                    System.out.println("Login: Password match - Login SUCCESS");
                } else {
                    System.out.println("Login: Password mismatch - Login FAILED");
                }
                return match;
            } else {
                // Password là plain text hoặc format cũ (backward compatibility)
                System.out.println("Login: Plain text or old format password for '" + username + "', stored: '" + storedPasswordHash + "', input: '" + password + "'");
                boolean match = password.equals(storedPasswordHash);
                System.out.println("Login: Password match: " + match);
                
                // Nếu đăng nhập thành công với plain text, tự động hash lại bằng BCrypt
                if (match) {
                    System.out.println("Login: Auto re-hashing password for '" + username + "' with BCrypt...");
                    reHashPassword(username, password);
                }
                
                return match;
            }
        } catch (Exception ex) {
            System.out.println("Login error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    // Lấy danh sách tất cả users
    public static List<String> getAllUsernames() {
        List<String> usernames = new ArrayList<>();
        String sql = "SELECT username FROM users ORDER BY username";

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                usernames.add(rs.getString("username"));
            }
        } catch (Exception ex) {
            System.out.println("Get all users error: " + ex.getMessage());
        }
        return usernames;
    }
    
    // Kiểm tra user A có chặn user B không
    public static boolean isBlocked(String blockerUsername, String blockedUsername) {
        String sql = """
                SELECT COUNT(*) 
                FROM blocked_users bu
                JOIN users u1 ON bu.blocker_user_id = u1.user_id
                JOIN users u2 ON bu.blocked_user_id = u2.user_id
                WHERE u1.username = ? AND u2.username = ?
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, blockerUsername);
            ps.setString(2, blockedUsername);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception ex) {
            System.out.println("Check blocked error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return false;
    }
    
    // Chặn user
    public static boolean blockUser(String blockerUsername, String blockedUsername) {
        // Không cho phép chặn chính mình
        if (blockerUsername.equals(blockedUsername)) {
            return false;
        }
        
        String sql = """
                INSERT INTO blocked_users (blocker_user_id, blocked_user_id)
                SELECT u1.user_id, u2.user_id
                FROM users u1, users u2
                WHERE u1.username = ? AND u2.username = ?
                ON DUPLICATE KEY UPDATE blocker_user_id = blocker_user_id
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, blockerUsername);
            ps.setString(2, blockedUsername);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Block user error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
    
    // Gỡ chặn user
    public static boolean unblockUser(String blockerUsername, String blockedUsername) {
        String sql = """
                DELETE bu FROM blocked_users bu
                JOIN users u1 ON bu.blocker_user_id = u1.user_id
                JOIN users u2 ON bu.blocked_user_id = u2.user_id
                WHERE u1.username = ? AND u2.username = ?
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, blockerUsername);
            ps.setString(2, blockedUsername);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Unblock user error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
    
    // Lấy danh sách user bị chặn bởi currentUser
    public static List<String> getBlockedUsers(String blockerUsername) {
        List<String> blockedUsernames = new ArrayList<>();
        String sql = """
                SELECT u2.username
                FROM blocked_users bu
                JOIN users u1 ON bu.blocker_user_id = u1.user_id
                JOIN users u2 ON bu.blocked_user_id = u2.user_id
                WHERE u1.username = ?
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, blockerUsername);
            ResultSet rs = ps.executeQuery();
            
            while (rs.next()) {
                blockedUsernames.add(rs.getString("username"));
            }
        } catch (Exception ex) {
            System.out.println("Get blocked users error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return blockedUsernames;
    }
    
    // Re-hash password bằng BCrypt (dùng khi password là plain text hoặc format cũ)
    public static boolean reHashPassword(String username, String plainPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE username = ?";
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            // Hash password bằng BCrypt
            String hashedPassword = PasswordHash.hashPassword(plainPassword);
            
            ps.setString(1, hashedPassword);
            ps.setString(2, username);
            int rowsAffected = ps.executeUpdate();
            
            if (rowsAffected > 0) {
                System.out.println("Re-hashed password for user '" + username + "' with BCrypt");
                return true;
            } else {
                System.out.println("User '" + username + "' not found for re-hashing");
                return false;
            }
        } catch (Exception ex) {
            System.out.println("Re-hash password error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
    
    // Method helper để reset password về plain text (dùng khi cần migrate)
    // CHỈ DÙNG TRONG TRƯỜNG HỢP ĐẶC BIỆT - KHÔNG AN TOÀN
    public static boolean resetPasswordToPlainText(String username, String plainPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE username = ?";
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, plainPassword); // Lưu plain text tạm thời
            ps.setString(2, username);
            int rowsAffected = ps.executeUpdate();
            
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Reset password error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
}
