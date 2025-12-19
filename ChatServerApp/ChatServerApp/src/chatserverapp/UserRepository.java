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

            ps.setString(1, username);
            ps.setString(2, password); // demo: lưu plain (báo cáo ghi: có thể dùng hash)
            ps.executeUpdate();
            return true;
        } catch (Exception ex) {
            System.out.println("Register error: " + ex.getMessage());
            return false;
        }
    }

    public static boolean checkLogin(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password_hash = ?";

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (Exception ex) {
            System.out.println("Login error: " + ex.getMessage());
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
}
