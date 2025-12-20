package chatserverapp;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class MessageRepository {

    public static int saveDmMessage(String fromUser, String toUser, String content) {
        return saveDmMessageWithFile(fromUser, toUser, content, null);
    }
    
    public static int saveDmMessageWithFile(String fromUser, String toUser, 
                                            String content, Integer fileId) {
        String sql = """
                INSERT INTO dm_messages(from_user_id, to_user_id, content, file_id)
                SELECT u1.user_id, u2.user_id, ?, ?
                FROM users u1, users u2
                WHERE u1.username = ? AND u2.username = ?;
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, 
                     java.sql.Statement.RETURN_GENERATED_KEYS)) {

            System.out.println("====SERVER LOG==== saveDmMessage: fromUser='" + fromUser + "', toUser='" + toUser + "', content length=" + (content != null ? content.length() : 0) + ", content='" + (content != null && content.length() > 100 ? content.substring(0, 100) + "..." : content) + "'");
            
            // Đảm bảo auto-commit được bật (mặc định là true)
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
            
            ps.setString(1, content);
            if (fileId != null) {
                ps.setInt(2, fileId);
            } else {
                ps.setNull(2, java.sql.Types.INTEGER);
            }
            ps.setString(3, fromUser);
            ps.setString(4, toUser);
            int rowsAffected = ps.executeUpdate();
            System.out.println("====SERVER LOG==== saveDmMessage: executeUpdate returned " + rowsAffected + " rows affected");
            
            // Lấy msg_id vừa insert
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                int msgId = rs.getInt(1);
                System.out.println("====SERVER LOG==== saveDmMessage: Successfully saved message with msgId=" + msgId);
                return msgId;
            } else {
                System.out.println("====SERVER LOG==== saveDmMessage: WARNING - No generated key returned!");
            }
        } catch (Exception ex) {
            System.out.println("====SERVER LOG==== Lưu tin nhắn lỗi: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1; // Trả về -1 nếu lỗi
    }

    // Load lịch sử chat giữa 2 user
    public static List<String> loadChatHistory(String user1, String user2) {
        List<String> messages = new ArrayList<>();
        
        // Trim usernames để đảm bảo so sánh chính xác
        if (user1 != null) {
            user1 = user1.trim();
        }
        if (user2 != null) {
            user2 = user2.trim();
        }
        
        System.out.println("====SERVER LOG==== MessageRepository.loadChatHistory: user1='" + user1 + "', user2='" + user2 + "'");
        
        String sql = """
                SELECT 
                    dm.msg_id,
                    u_from.username as from_user,
                    u_to.username as to_user,
                    dm.content,
                    dm.sent_at,
                    dm.file_id,
                    f.file_name,
                    f.file_type,
                    f.file_path
                FROM dm_messages dm
                JOIN users u_from ON dm.from_user_id = u_from.user_id
                JOIN users u_to ON dm.to_user_id = u_to.user_id
                LEFT JOIN files f ON dm.file_id = f.file_id
                WHERE ((TRIM(u_from.username) = ? AND TRIM(u_to.username) = ?)
                   OR (TRIM(u_from.username) = ? AND TRIM(u_to.username) = ?))
                AND (dm.is_deleted IS NULL OR dm.is_deleted = FALSE)
                ORDER BY dm.sent_at ASC, dm.msg_id ASC
                LIMIT 100
                """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, user1);
            ps.setString(2, user2);
            ps.setString(3, user2);
            ps.setString(4, user1);

            ResultSet rs = ps.executeQuery();
            int count = 0;
            while (rs.next()) {
                count++;
                int msgId = rs.getInt("msg_id");
                String fromUser = rs.getString("from_user");
                if (fromUser != null) {
                    fromUser = fromUser.trim(); // Trim để loại bỏ whitespace
                }
                String content = rs.getString("content");
                java.sql.Timestamp sentAt = rs.getTimestamp("sent_at");
                System.out.println("====SERVER LOG==== loadChatHistory: [" + count + "] msgId=" + msgId + ", fromUser='" + fromUser + "', sentAt=" + sentAt + ", content length=" + (content != null ? content.length() : 0) + ", content='" + (content != null && content.length() > 100 ? content.substring(0, 100) + "..." : content) + "'");
                
                Integer fileId = rs.getObject("file_id", Integer.class);
                
                // Format timestamp ngắn gọn
                String timeStr = formatShortTime(sentAt);
                
                if (fileId != null) {
                    // Tin nhắn có file
                    String fileName = rs.getString("file_name");
                    String fileType = rs.getString("file_type");
                    String filePath = rs.getString("file_path");
                    // Format: "fromUser: content|FILE|fileName|fileType|filePath|MSG_ID|msgId|TIMESTAMP|timeStr"
                    messages.add(fromUser + ": " + content + "|FILE|" + 
                               fileName + "|" + fileType + "|" + filePath + 
                               "|MSG_ID|" + msgId + "|TIMESTAMP|" + timeStr);
                } else {
                    // Tin nhắn thông thường: "fromUser: content|MSG_ID|msgId|TIMESTAMP|timeStr"
                    messages.add(fromUser + ": " + content + "|MSG_ID|" + msgId + "|TIMESTAMP|" + timeStr);
                }
            }
            System.out.println("====SERVER LOG==== MessageRepository.loadChatHistory: Loaded " + count + " messages total");
        } catch (Exception ex) {
            System.out.println("====SERVER LOG==== Load chat history error: " + ex.getMessage());
            ex.printStackTrace();
        }
        System.out.println("====SERVER LOG==== MessageRepository.loadChatHistory: Returning " + messages.size() + " messages");
        return messages;
    }
    
    // Helper method để format timestamp ngắn gọn
    public static String formatShortTime(java.sql.Timestamp timestamp) {
        if (timestamp == null) return "";
        
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTime(timestamp);
        
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        int minute = cal.get(java.util.Calendar.MINUTE);
        
        // Lấy thứ trong tuần (1=CN, 2=T2, ..., 7=T7)
        int dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK);
        String dayStr = getDayShortName(dayOfWeek);
        
        return String.format("%02d:%02d %s", hour, minute, dayStr);
    }
    
    private static String getDayShortName(int dayOfWeek) {
        switch (dayOfWeek) {
            case 1: return "CN"; // Chủ nhật
            case 2: return "T2";
            case 3: return "T3";
            case 4: return "T4";
            case 5: return "T5";
            case 6: return "T6";
            case 7: return "T7";
            default: return "";
        }
    }
    
    // Thu hồi tin nhắn (soft delete)
    public static boolean deleteMessage(int msgId, String currentUsername) {
        String sql = """
                UPDATE dm_messages 
                SET is_deleted = TRUE 
                WHERE msg_id = ? 
                AND from_user_id = (SELECT user_id FROM users WHERE username = ?)
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, msgId);
            ps.setString(2, currentUsername);
            
            System.out.println("====SERVER LOG==== Executing deleteMessage SQL for msgId=" + msgId + ", username=" + currentUsername);
            int rowsAffected = ps.executeUpdate();
            System.out.println("====SERVER LOG==== rowsAffected: " + rowsAffected);
            return rowsAffected > 0;
        } catch (Exception ex) {
            System.out.println("Delete message error: " + ex.getMessage());
            ex.printStackTrace();
            return false;
        }
    }
    
    // Lấy thông tin message để forward
    public static MessageInfo getMessageInfo(int msgId) {
        String sql = """
                SELECT 
                    dm.content,
                    dm.file_id,
                    f.file_name,
                    f.file_type,
                    f.file_path,
                    u_from.username as from_user
                FROM dm_messages dm
                JOIN users u_from ON dm.from_user_id = u_from.user_id
                LEFT JOIN files f ON dm.file_id = f.file_id
                WHERE dm.msg_id = ? 
                AND (dm.is_deleted IS NULL OR dm.is_deleted = FALSE)
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, msgId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                MessageInfo info = new MessageInfo();
                info.content = rs.getString("content");
                info.fileId = rs.getObject("file_id", Integer.class);
                info.fileName = rs.getString("file_name");
                info.fileType = rs.getString("file_type");
                info.filePath = rs.getString("file_path");
                info.fromUser = rs.getString("from_user");
                info.hasFile = (info.fileId != null);
                return info;
            }
        } catch (Exception ex) {
            System.out.println("Get message info error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return null;
    }
    
    // Lấy user còn lại trong conversation
    public static String getOtherUser(int msgId, String currentUsername) {
        System.out.println("====SERVER LOG==== getOtherUser called for msgId=" + msgId + ", currentUsername=" + currentUsername);
        String sql = """
                SELECT 
                    CASE 
                        WHEN u_from.username = ? THEN u_to.username
                        ELSE u_from.username
                    END as other_user
                FROM dm_messages dm
                JOIN users u_from ON dm.from_user_id = u_from.user_id
                JOIN users u_to ON dm.to_user_id = u_to.user_id
                WHERE dm.msg_id = ?
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, currentUsername);
            ps.setInt(2, msgId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                String otherUser = rs.getString("other_user");
                System.out.println("====SERVER LOG==== getOtherUser found: " + otherUser);
                return otherUser;
            } else {
                System.out.println("====SERVER LOG==== getOtherUser - no result found");
            }
        } catch (Exception ex) {
            System.out.println("Get other user error: " + ex.getMessage());
            ex.printStackTrace();
        }
        return null;
    }
    
    // Inner class để lưu message info
    public static class MessageInfo {
        public String content;
        public Integer fileId;
        public String fileName;
        public String fileType;
        public String filePath;
        public String fromUser;
        public boolean hasFile;
    }
    
    // Inner class cho kết quả search
    public static class MessageSearchResult {
        public int msgId;
        public String fromUser;
        public String content;
        public String timestamp;
        public String fileName; // null nếu không có file
        public boolean hasFile;
    }
    
    // Tìm kiếm messages trong conversation giữa 2 users
    public static List<MessageSearchResult> searchMessages(String user1, String user2, String keyword) {
        List<MessageSearchResult> results = new ArrayList<>();
        
        if (keyword == null || keyword.trim().isEmpty()) {
            return results;
        }
        
        String searchPattern = "%" + keyword.trim() + "%";
        
        // SQL tối ưu: Tìm trong content và file_name (case-insensitive)
        // Sử dụng LOWER() để case-insensitive search
        // LIMIT 50 để tối ưu performance
        String sql = """
                SELECT 
                    dm.msg_id,
                    u_from.username as from_user,
                    dm.content,
                    dm.sent_at,
                    f.file_name
                FROM dm_messages dm
                JOIN users u_from ON dm.from_user_id = u_from.user_id
                JOIN users u_to ON dm.to_user_id = u_to.user_id
                LEFT JOIN files f ON dm.file_id = f.file_id
                WHERE ((u_from.username = ? AND u_to.username = ?)
                   OR (u_from.username = ? AND u_to.username = ?))
                AND (dm.is_deleted IS NULL OR dm.is_deleted = FALSE)
                AND (LOWER(dm.content) LIKE LOWER(?)
                     OR (f.file_name IS NOT NULL AND LOWER(f.file_name) LIKE LOWER(?)))
                ORDER BY dm.sent_at ASC
                LIMIT 50
                """;
        
        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, user1);
            ps.setString(2, user2);
            ps.setString(3, user2);
            ps.setString(4, user1);
            ps.setString(5, searchPattern);
            ps.setString(6, searchPattern);
            
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                MessageSearchResult result = new MessageSearchResult();
                result.msgId = rs.getInt("msg_id");
                result.fromUser = rs.getString("from_user");
                if (result.fromUser != null) {
                    result.fromUser = result.fromUser.trim();
                }
                result.content = rs.getString("content");
                java.sql.Timestamp sentAt = rs.getTimestamp("sent_at");
                result.timestamp = formatShortTime(sentAt);
                result.fileName = rs.getString("file_name");
                result.hasFile = (result.fileName != null);
                
                results.add(result);
            }
        } catch (Exception ex) {
            System.out.println("Search messages error: " + ex.getMessage());
            ex.printStackTrace();
        }
        
        return results;
    }
}
