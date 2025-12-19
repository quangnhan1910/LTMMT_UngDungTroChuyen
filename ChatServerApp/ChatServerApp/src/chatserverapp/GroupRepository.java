package chatserverapp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class GroupRepository {

    // Inner class để lưu thông tin group
    public static class GroupInfo {
        public int groupId;
        public String groupName;
        public String createdBy;
        public boolean isAdmin; // User hiện tại có phải admin không
    }

    // Tạo group mới
    public static int createGroup(String groupName, String creatorUsername, List<String> memberUsernames) {
        String sql = """
                INSERT INTO groups(group_name, created_by_user_id)
                SELECT ?, u.user_id
                FROM users u
                WHERE u.username = ?;
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, 
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, groupName);
            ps.setString(2, creatorUsername);
            ps.executeUpdate();

            // Lấy group_id vừa insert
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                int groupId = rs.getInt(1);
                
                // Add creator làm admin
                addMember(groupId, creatorUsername, "admin");
                
                // Add các members khác
                for (String username : memberUsernames) {
                    if (!username.equals(creatorUsername)) {
                        addMember(groupId, username, "member");
                    }
                }
                
                return groupId;
            }
        } catch (Exception ex) {
            System.out.println("Create group error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1;
    }

    // Thêm member vào group
    public static boolean addMember(int groupId, String username, String role) {
        String sql = """
                INSERT INTO group_members(group_id, user_id, role)
                SELECT ?, u.user_id, ?
                FROM users u
                WHERE u.username = ?
                ON DUPLICATE KEY UPDATE role = VALUES(role);
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ps.setString(2, role);
            ps.setString(3, username);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Add member error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    // Xóa member khỏi group
    public static boolean removeMember(int groupId, String username) {
        String sql = """
                DELETE gm FROM group_members gm
                JOIN users u ON gm.user_id = u.user_id
                WHERE gm.group_id = ? AND u.username = ?;
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ps.setString(2, username);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Remove member error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    // Kiểm tra user có phải member của group không
    public static boolean isMember(int groupId, String username) {
        String sql = """
                SELECT COUNT(*) 
                FROM group_members gm
                JOIN users u ON gm.user_id = u.user_id
                WHERE gm.group_id = ? AND u.username = ?
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ps.setString(2, username);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (Exception ex) {
            System.out.println("Check member error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return false;
    }

    // Kiểm tra user có phải admin không
    public static boolean isAdmin(int groupId, String username) {
        String sql = """
                SELECT gm.role 
                FROM group_members gm
                JOIN users u ON gm.user_id = u.user_id
                WHERE gm.group_id = ? AND u.username = ?
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ps.setString(2, username);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                String role = rs.getString("role");
                return "admin".equals(role);
            }
        } catch (Exception ex) {
            System.out.println("Check admin error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return false;
    }

    // Kiểm tra user có phải creator không
    public static boolean isCreator(int groupId, String username) {
        String sql = """
                SELECT g.created_by_user_id = u.user_id as is_creator
                FROM groups g
                JOIN users u ON u.username = ?
                WHERE g.group_id = ?
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ps.setInt(2, groupId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return rs.getBoolean("is_creator");
            }
        } catch (Exception ex) {
            System.out.println("Check creator error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return false;
    }

    // Lấy danh sách groups của user
    public static List<GroupInfo> getUserGroups(String username) {
        List<GroupInfo> groups = new ArrayList<>();
        String sql = """
                SELECT g.group_id, g.group_name, u.username as created_by, gm.role
                FROM groups g
                JOIN group_members gm ON g.group_id = gm.group_id
                JOIN users u_member ON gm.user_id = u_member.user_id
                JOIN users u ON g.created_by_user_id = u.user_id
                WHERE u_member.username = ?
                ORDER BY g.group_name
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                GroupInfo info = new GroupInfo();
                info.groupId = rs.getInt("group_id");
                info.groupName = rs.getString("group_name");
                info.createdBy = rs.getString("created_by");
                String role = rs.getString("role");
                info.isAdmin = "admin".equals(role);
                groups.add(info);
            }
        } catch (Exception ex) {
            System.out.println("Get user groups error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return groups;
    }

    // Lấy danh sách members trong group
    public static List<String> getGroupMembers(int groupId) {
        List<String> members = new ArrayList<>();
        String sql = """
                SELECT u.username
                FROM group_members gm
                JOIN users u ON gm.user_id = u.user_id
                WHERE gm.group_id = ?
                ORDER BY u.username
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                members.add(rs.getString("username"));
            }
        } catch (Exception ex) {
            System.out.println("Get group members error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return members;
    }

    // Lưu group message
    public static int saveGroupMessage(int groupId, String fromUser, String content) {
        return saveGroupMessageWithFile(groupId, fromUser, content, null);
    }

    public static int saveGroupMessageWithFile(int groupId, String fromUser, 
                                              String content, Integer fileId) {
        String sql = """
                INSERT INTO group_messages(group_id, from_user_id, content, file_id)
                SELECT ?, u.user_id, ?, ?
                FROM users u
                WHERE u.username = ?;
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, 
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, groupId);
            ps.setString(2, content);
            if (fileId != null) {
                ps.setInt(3, fileId);
            } else {
                ps.setNull(3, java.sql.Types.INTEGER);
            }
            ps.setString(4, fromUser);
            ps.executeUpdate();

            // Lấy message_id vừa insert
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (Exception ex) {
            System.out.println("Save group message error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1;
    }

    // Load group history
    public static List<String> loadGroupHistory(int groupId) {
        List<String> messages = new ArrayList<>();
        String sql = """
                SELECT 
                    gm.message_id,
                    u.username as from_user,
                    gm.content,
                    gm.created_at,
                    gm.file_id,
                    f.file_name,
                    f.file_type,
                    f.file_path
                FROM group_messages gm
                JOIN users u ON gm.from_user_id = u.user_id
                LEFT JOIN files f ON gm.file_id = f.file_id
                WHERE gm.group_id = ?
                AND (gm.is_deleted IS NULL OR gm.is_deleted = FALSE)
                ORDER BY gm.created_at ASC
                LIMIT 100
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                int messageId = rs.getInt("message_id");
                String fromUser = rs.getString("from_user");
                if (fromUser != null) {
                    fromUser = fromUser.trim();
                }
                String content = rs.getString("content");
                java.sql.Timestamp createdAt = rs.getTimestamp("created_at");
                Integer fileId = rs.getObject("file_id", Integer.class);

                // Format timestamp
                String timeStr = MessageRepository.formatShortTime(createdAt);

                if (fileId != null) {
                    // Tin nhắn có file
                    String fileName = rs.getString("file_name");
                    String fileType = rs.getString("file_type");
                    String filePath = rs.getString("file_path");

                    // Format: "fromUser: content|FILE|fileName|fileType|filePath|MSG_ID|messageId|TIMESTAMP|timeStr"
                    String message = fromUser + ": " + (content != null ? content : "") + 
                                   "|FILE|" + fileName + "|" + fileType + "|" + filePath + 
                                   "|MSG_ID|" + messageId + "|TIMESTAMP|" + timeStr;
                    messages.add(message);
                } else {
                    // Tin nhắn text thông thường
                    // Format: "fromUser: content|MSG_ID|messageId|TIMESTAMP|timeStr"
                    String message = fromUser + ": " + (content != null ? content : "") + 
                                   "|MSG_ID|" + messageId + "|TIMESTAMP|" + timeStr;
                    messages.add(message);
                }
            }
        } catch (Exception ex) {
            System.out.println("Load group history error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return messages;
    }

    // Xóa group (chỉ creator mới được xóa)
    public static boolean deleteGroup(int groupId, String username) {
        // Kiểm tra xem user có phải creator không
        if (!isCreator(groupId, username)) {
            return false;
        }

        // Xóa group (CASCADE sẽ tự động xóa group_members và group_messages)
        String sql = "DELETE FROM groups WHERE group_id = ?";

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, groupId);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Delete group error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }

    // Tìm kiếm messages trong group
    public static List<MessageRepository.MessageSearchResult> searchGroupMessages(
            int groupId, String keyword) {
        List<MessageRepository.MessageSearchResult> results = new ArrayList<>();
        String sql = """
                SELECT 
                    gm.message_id,
                    u.username as from_user,
                    gm.content,
                    gm.created_at,
                    f.file_name,
                    CASE WHEN f.file_id IS NOT NULL THEN 1 ELSE 0 END as has_file
                FROM group_messages gm
                JOIN users u ON gm.from_user_id = u.user_id
                LEFT JOIN files f ON gm.file_id = f.file_id
                WHERE gm.group_id = ?
                AND (gm.is_deleted IS NULL OR gm.is_deleted = FALSE)
                AND (LOWER(gm.content) LIKE LOWER(?) 
                     OR (f.file_name IS NOT NULL AND LOWER(f.file_name) LIKE LOWER(?)))
                ORDER BY gm.created_at DESC
                LIMIT 50
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String searchPattern = "%" + keyword + "%";
            ps.setInt(1, groupId);
            ps.setString(2, searchPattern);
            ps.setString(3, searchPattern);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                MessageRepository.MessageSearchResult result = 
                    new MessageRepository.MessageSearchResult();
                result.msgId = rs.getInt("message_id");
                result.fromUser = rs.getString("from_user");
                result.content = rs.getString("content");
                result.timestamp = MessageRepository.formatShortTime(
                    rs.getTimestamp("created_at"));
                result.fileName = rs.getString("file_name");
                result.hasFile = rs.getInt("has_file") == 1;
                results.add(result);
            }
        } catch (Exception ex) {
            System.out.println("Search group messages error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return results;
    }
    
    // ========== RECALL & FORWARD GROUP MESSAGES ==========
    
    // Xóa group message (soft delete)
    public static boolean deleteGroupMessage(int messageId, String username) {
        // Kiểm tra user có phải là người gửi message không
        String sql = """
                UPDATE group_messages gm
                JOIN users u ON gm.from_user_id = u.user_id
                SET gm.is_deleted = TRUE
                WHERE gm.message_id = ? AND u.username = ?;
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, messageId);
            ps.setString(2, username);
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Delete group message error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
    
    // Lấy thông tin group message để forward
    public static GroupMessageInfo getGroupMessageInfo(int messageId) {
        String sql = """
                SELECT 
                    gm.message_id,
                    gm.group_id,
                    u.username as from_user,
                    gm.content,
                    gm.file_id,
                    f.file_name,
                    f.file_type,
                    f.file_path
                FROM group_messages gm
                JOIN users u ON gm.from_user_id = u.user_id
                LEFT JOIN files f ON gm.file_id = f.file_id
                WHERE gm.message_id = ?
                AND (gm.is_deleted IS NULL OR gm.is_deleted = FALSE)
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, messageId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                GroupMessageInfo info = new GroupMessageInfo();
                info.messageId = rs.getInt("message_id");
                info.groupId = rs.getInt("group_id");
                info.fromUser = rs.getString("from_user");
                info.content = rs.getString("content");
                info.fileId = rs.getObject("file_id", Integer.class);
                info.fileName = rs.getString("file_name");
                info.fileType = rs.getString("file_type");
                info.filePath = rs.getString("file_path");
                info.hasFile = (info.fileId != null);
                return info;
            }
        } catch (Exception ex) {
            System.out.println("Get group message info error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return null;
    }
    
    // Inner class để lưu thông tin group message
    public static class GroupMessageInfo {
        public int messageId;
        public int groupId;
        public String fromUser;
        public String content;
        public Integer fileId;
        public String fileName;
        public String fileType;
        public String filePath;
        public boolean hasFile;
    }
    
    // Lấy groupId từ messageId (để broadcast recall notification)
    public static int getGroupIdFromMessage(int messageId) {
        String sql = "SELECT group_id FROM group_messages WHERE message_id = ?";
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, messageId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("group_id");
            }
        } catch (Exception ex) {
            System.out.println("Get groupId from message error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1;
    }
}

