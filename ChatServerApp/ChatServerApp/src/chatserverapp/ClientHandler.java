package chatserverapp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.SecretKey;

public class ClientHandler implements Runnable {

    private final ChatServer server;
    private final Socket clientSocket;
    private BufferedReader inputReader;
    private PrintWriter outputWriter;
    private String currentUsername;
    
    // Encryption key (dùng cùng passphrase với client: "room-1-secret")
    private static final SecretKey chatKey = CryptoUtil.keyFromPassphrase("room-1-secret");

    public ClientHandler(ChatServer server, Socket clientSocket) {
        this.server = server;
        this.clientSocket = clientSocket;
    }

    @Override
    public void run() {
        try {
            inputReader = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream(), "UTF-8"));
            outputWriter = new PrintWriter(clientSocket.getOutputStream(), true);

            String line;
            while ((line = inputReader.readLine()) != null) {
                server.logFromHandler("Nhận từ client: " + line);
                handleCommand(line);
            }
        } catch (IOException e) {
            server.logFromHandler("Client ngắt kết nối: " + currentUsername);
        } finally {
            if (currentUsername != null) {
                server.removeOnlineClient(currentUsername);
            }
            try { clientSocket.close(); } catch (IOException ignored) {}
        }
    }

    private void handleCommand(String line) {
        // Split không giới hạn để xử lý file chunks
        String[] parts = line.split("\\|", -1);
        String cmd = parts[0];

        switch (cmd) {
            case "REGISTER":
                handleRegister(parts);
                break;
            case "LOGIN":
                handleLogin(parts);
                break;
            case "SEND_DM":
                handleSendDm(parts);
                break;
            case "SEND_FILE_START":
                handleSendFileStart(parts);
                break;
            case "SEND_FILE_CHUNK":
                handleSendFileChunk(parts);
                break;
            case "SEND_FILE_END":
                handleSendFileEnd(parts);
                break;
            case "GET_FILE":
                handleGetFile(parts);
                break;
            case "GET_ALL_USERS":
                handleGetAllUsers();
                break;
            case "LOAD_HISTORY":
                handleLoadHistory(parts);
                break;
            case "TYPING_START":
                handleTypingStart(parts);
                break;
            case "TYPING_STOP":
                handleTypingStop(parts);
                break;
            case "RECALL_MESSAGE":
                handleRecallMessage(parts);
                break;
            case "FORWARD_MESSAGE":
                handleForwardMessage(parts);
                break;
            case "RECALL_GROUP_MESSAGE":
                handleRecallGroupMessage(parts);
                break;
            case "FORWARD_GROUP_MESSAGE":
                handleForwardGroupMessage(parts);
                break;
            case "BLOCK_USER":
                handleBlockUser(parts);
                break;
            case "UNBLOCK_USER":
                handleUnblockUser(parts);
                break;
            case "GET_BLOCKED_USERS":
                handleGetBlockedUsers();
                break;
            case "SEARCH_MESSAGES":
                handleSearchMessages(parts);
                break;
            case "CREATE_GROUP":
                handleCreateGroup(parts);
                break;
            case "GET_GROUPS":
                handleGetGroups();
                break;
            case "SEND_GROUP_MESSAGE":
                handleSendGroupMessage(parts);
                break;
            case "LOAD_GROUP_HISTORY":
                handleLoadGroupHistory(parts);
                break;
            case "ADD_MEMBER":
                handleAddMember(parts);
                break;
            case "REMOVE_MEMBER":
                handleRemoveMember(parts);
                break;
            case "LEAVE_GROUP":
                handleLeaveGroup(parts);
                break;
            case "DELETE_GROUP":
                handleDeleteGroup(parts);
                break;
            case "TYPING_START_GROUP":
                handleTypingStartGroup(parts);
                break;
            case "TYPING_STOP_GROUP":
                handleTypingStopGroup(parts);
                break;
            case "SEARCH_GROUP_MESSAGES":
                handleSearchGroupMessages(parts);
                break;
            case "GET_GROUP_MEMBERS":
                handleGetGroupMembers(parts);
                break;
            case "SEND_GROUP_FILE_START":
                handleSendGroupFileStart(parts);
                break;
            case "SEND_GROUP_FILE_CHUNK":
                handleSendGroupFileChunk(parts);
                break;
            case "SEND_GROUP_FILE_END":
                handleSendGroupFileEnd(parts);
                break;
            default:
                sendLine("ERROR|Unknown command");
        }
    }
    
    // Lưu trữ file chunks đang nhận
    private java.util.Map<String, StringBuilder> fileChunks = new java.util.HashMap<>();
    private java.util.Map<String, FileUploadInfo> fileUploads = new java.util.HashMap<>();
    
    // Lưu trữ group file chunks đang nhận
    private java.util.Map<String, StringBuilder> groupFileChunks = new java.util.HashMap<>();
    private java.util.Map<String, GroupFileUploadInfo> groupFileUploads = new java.util.HashMap<>();
    
    private static class FileUploadInfo {
        String toUser;
        String fileName;
        long fileSize;
        String fileType;
        int totalChunks;
        int receivedChunks;
        boolean isEncrypted; // Flag để track xem chunks có được mã hóa không
        
        FileUploadInfo(String toUser, String fileName, long fileSize, String fileType, int totalChunks) {
            this.toUser = toUser;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.fileType = fileType;
            this.totalChunks = totalChunks;
            this.receivedChunks = 0;
            this.isEncrypted = false; // Mặc định false, sẽ được set khi nhận chunk đầu tiên
        }
    }
    
    private static class GroupFileUploadInfo {
        int groupId;
        String fileName;
        long fileSize;
        String fileType;
        int totalChunks;
        int receivedChunks;
        boolean isEncrypted; // Flag để track xem chunks có được mã hóa không
        
        GroupFileUploadInfo(int groupId, String fileName, long fileSize, String fileType, int totalChunks) {
            this.groupId = groupId;
            this.fileName = fileName;
            this.fileSize = fileSize;
            this.fileType = fileType;
            this.totalChunks = totalChunks;
            this.receivedChunks = 0;
            this.isEncrypted = false; // Mặc định false, sẽ được set khi nhận chunk đầu tiên
        }
    }

    private void handleRegister(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|REGISTER sai tham số");
            return;
        }
        String username = parts[1];
        String password = parts[2];

        boolean ok = UserRepository.register(username, password);
        if (ok) sendLine("OK|REGISTER");
        else sendLine("ERROR|USERNAME_EXISTS");
    }

    private void handleLogin(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|LOGIN sai tham số");
            return;
        }
        String username = parts[1];
        String password = parts[2];

        boolean ok = UserRepository.checkLogin(username, password);
        if (ok) {
            currentUsername = username;
            server.addOnlineClient(username, this);
            sendLine("OK|LOGIN");
            // Gửi danh sách tất cả users ngay sau khi login
            server.sendUserListToClient(this);
        } else {
            sendLine("ERROR|LOGIN_FAIL");
        }
    }

    private void handleSendDm(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|SEND_DM sai tham số");
            return;
        }
        String toUser = parts[1];
        String content = parts[2];

        // Kiểm tra block: currentUser có bị toUser chặn không?
        if (UserRepository.isBlocked(toUser, currentUsername)) {
            sendLine("ERROR|BLOCKED|Bạn đã bị đối phương chặn");
            return;
        }
        
        // Kiểm tra block: currentUser có chặn toUser không?
        if (UserRepository.isBlocked(currentUsername, toUser)) {
            sendLine("ERROR|BLOCKED|Bạn đã chặn đối phương");
            return;
        }

        System.out.println("====SERVER LOG==== handleSendDm: fromUser='" + currentUsername + "', toUser='" + toUser + "', content length=" + (content != null ? content.length() : 0) + ", content='" + (content != null && content.length() > 100 ? content.substring(0, 100) + "..." : content) + "'");
        
        // Save message và lấy msgId
        int msgId = MessageRepository.saveDmMessage(currentUsername, toUser, content);
        
        // Lấy timestamp hiện tại và format
        java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
        String timeStr = formatShortTime(sentAt);
        
        System.out.println("====SERVER LOG==== handleSendDm: sending message, msgId=" + msgId + ", content length=" + (content != null ? content.length() : 0));
        
        // Gửi message với msgId
        server.sendPrivateMessage(currentUsername, toUser, content, timeStr, msgId);
    }

    private void handleGetAllUsers() {
        // Gửi danh sách tất cả users với trạng thái
        server.sendUserListToClient(this);
    }

    private void handleLoadHistory(String[] parts) {
        if (currentUsername == null) {
            sendLine("ERROR|Chưa đăng nhập");
            return;
        }
        if (parts.length < 2) {
            sendLine("ERROR|LOAD_HISTORY sai tham số");
            return;
        }
        String otherUser = parts[1];
        
        // Trim username để đảm bảo nhất quán
        if (otherUser != null) {
            otherUser = otherUser.trim();
        }
        String trimmedCurrentUser = currentUsername.trim();
        
        System.out.println("====SERVER LOG==== Loading history between: " + trimmedCurrentUser + " and " + otherUser);
        List<String> history = MessageRepository.loadChatHistory(trimmedCurrentUser, otherUser);
        System.out.println("====SERVER LOG==== Found " + history.size() + " messages in history");
        
        StringBuilder sb = new StringBuilder("HISTORY|").append(otherUser);
        for (String msg : history) {
            sb.append("|").append(msg);
        }
        sendLine(sb.toString());
    }

    private void handleSendFileStart(String[] parts) {
        if (parts.length < 6) {
            sendLine("ERROR|SEND_FILE_START sai tham số");
            return;
        }
        
        String toUser = parts[1];
        String fileName = parts[2];
        long fileSize = Long.parseLong(parts[3]);
        String fileType = parts[4];
        int totalChunks = Integer.parseInt(parts[5]);
        
        String fileKey = currentUsername + "_" + toUser + "_" + fileName;
        
        // Khởi tạo storage cho file chunks
        fileChunks.put(fileKey, new StringBuilder());
        fileUploads.put(fileKey, new FileUploadInfo(toUser, fileName, fileSize, fileType, totalChunks));
        
        server.logFromHandler("Bắt đầu nhận file: " + fileName + " từ " + currentUsername);
    }
    
    private void handleSendFileChunk(String[] parts) {
        if (parts.length < 4) {
            sendLine("ERROR|SEND_FILE_CHUNK sai tham số");
            return;
        }
        
        String toUser = parts[1];
        int chunkIndex = Integer.parseInt(parts[2]);
        String chunk = parts[3];
        
        // Tìm file key dựa trên toUser
        String fileKey = null;
        for (java.util.Map.Entry<String, FileUploadInfo> entry : fileUploads.entrySet()) {
            if (entry.getValue().toUser.equals(toUser) && 
                entry.getKey().startsWith(currentUsername + "_")) {
                fileKey = entry.getKey();
                break;
            }
        }
        
        if (fileKey != null && fileChunks.containsKey(fileKey)) {
            FileUploadInfo info = fileUploads.get(fileKey);
            
            // Kiểm tra chunk đầu tiên để xác định trạng thái encryption
            if (info != null && info.receivedChunks == 0) {
                // Chunk đầu tiên: kiểm tra xem có được mã hóa không
                info.isEncrypted = chunk.startsWith("ENC:");
            }
            
            // Giải mã chunk nếu đã được mã hóa
            String decryptedChunk;
            if (info != null && info.isEncrypted) {
                decryptedChunk = decryptFileChunkIfNeeded(chunk);
                if (decryptedChunk == null) {
                    server.logFromHandler("Lỗi giải mã file chunk " + chunkIndex);
                    return;
                }
            } else {
                // Chunk không được mã hóa, dùng nguyên bản
                decryptedChunk = chunk;
            }
            
            fileChunks.get(fileKey).append(decryptedChunk);
            if (info != null) {
                info.receivedChunks++;
            }
        }
    }
    
    private void handleSendFileEnd(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|SEND_FILE_END sai tham số");
            return;
        }
        
        String toUser = parts[1];
        
        // Kiểm tra block: currentUser có bị toUser chặn không?
        if (UserRepository.isBlocked(toUser, currentUsername)) {
            sendLine("ERROR|BLOCKED|Bạn đã bị đối phương chặn");
            return;
        }
        
        // Kiểm tra block: currentUser có chặn toUser không?
        if (UserRepository.isBlocked(currentUsername, toUser)) {
            sendLine("ERROR|BLOCKED|Bạn đã chặn đối phương");
            return;
        }
        
        // Tìm file key dựa trên toUser
        String fileKey = null;
        for (java.util.Map.Entry<String, FileUploadInfo> entry : fileUploads.entrySet()) {
            if (entry.getValue().toUser.equals(toUser) && 
                entry.getKey().startsWith(currentUsername + "_")) {
                fileKey = entry.getKey();
                break;
            }
        }
        
        if (fileKey == null || !fileChunks.containsKey(fileKey)) {
            sendLine("ERROR|Không tìm thấy file upload");
            return;
        }
        
        FileUploadInfo info = fileUploads.get(fileKey);
        if (info == null) {
            sendLine("ERROR|Thông tin file không hợp lệ");
            return;
        }
        
        // Kiểm tra đã nhận đủ chunks chưa
        if (info.receivedChunks != info.totalChunks) {
            sendLine("ERROR|Chưa nhận đủ chunks: " + info.receivedChunks + "/" + info.totalChunks);
            fileChunks.remove(fileKey);
            fileUploads.remove(fileKey);
            return;
        }
        
        // Ghép tất cả chunks
        String fullBase64 = fileChunks.get(fileKey).toString();
        fileChunks.remove(fileKey);
        fileUploads.remove(fileKey);
        
        try {
            // Lưu file
            String savedPath = FileRepository.saveFile(
                currentUsername, info.fileName, info.fileSize, info.fileType, fullBase64
            );
            
            if (savedPath == null) {
                sendLine("ERROR|Lưu file thất bại");
                return;
            }
            
            // Lưu thông tin vào database
            int fileId = FileRepository.saveFileInfo(
                currentUsername, info.fileName, savedPath, info.fileSize, info.fileType
            );
            
            if (fileId == -1) {
                sendLine("ERROR|Lưu thông tin file thất bại");
                return;
            }
            
            // Lưu message với file_id và lấy msgId
            String content = "Đã gửi file: " + info.fileName;
            // Mã hóa content chỉ nếu file chunks đã được mã hóa
            String finalContent = content;
            if (info.isEncrypted) {
                String encryptedContent = encryptContentIfNeeded(content);
                if (encryptedContent == null) {
                    sendLine("ERROR|Lỗi mã hóa message content");
                    return;
                }
                finalContent = encryptedContent;
            }
            int msgId = MessageRepository.saveDmMessageWithFile(currentUsername, toUser, finalContent, fileId);
            
            // Lấy timestamp
            java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
            String timeStr = formatShortTime(sentAt);
            
            // Gửi thông báo cho cả 2 client với msgId
            server.sendFileMessage(currentUsername, toUser, content, 
                                 info.fileName, info.fileType, savedPath, timeStr, msgId);
            
            sendLine("OK|FILE_SENT");
            
        } catch (Exception ex) {
            server.logFromHandler("Lỗi xử lý file: " + ex.getMessage());
            ex.printStackTrace();
            sendLine("ERROR|" + ex.getMessage());
        }
    }

    private void handleGetFile(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|GET_FILE sai tham số");
            return;
        }
        
        String filePath = parts[1]; // Đây là đường dẫn tương đối từ DB: "uploads/..."
        server.logFromHandler("Nhận yêu cầu GET_FILE: " + filePath);
        
        try {
            // Chuyển đường dẫn tương đối thành tuyệt đối
            String absolutePath = FileRepository.getAbsolutePath(filePath);
            java.io.File file = new java.io.File(absolutePath);
            
            server.logFromHandler("File absolute path: " + file.getAbsolutePath());
            server.logFromHandler("File exists: " + file.exists());
            
            if (!file.exists()) {
                server.logFromHandler("File không tồn tại: " + absolutePath);
                sendLine("ERROR|File không tồn tại: " + filePath);
                return;
            }
            
            // Đọc file và encode base64
            byte[] fileData = java.nio.file.Files.readAllBytes(file.toPath());
            String base64Data = java.util.Base64.getEncoder().encodeToString(fileData);
            
            server.logFromHandler("File size: " + fileData.length + " bytes, Base64 length: " + base64Data.length());
            
            // Chia thành chunks (1MB mỗi chunk)
            int chunkSize = 1024 * 1024;
            int totalChunks = (int) Math.ceil((double) base64Data.length() / chunkSize);
            
            String fileName = file.getName();
            
            server.logFromHandler("Sending FILE_DOWNLOAD_START: " + fileName + ", chunks: " + totalChunks);
            
            // Gửi thông tin file
            sendLine("FILE_DOWNLOAD_START|" + filePath + "|" + fileName + "|" + totalChunks);
            
            // Gửi từng chunk (plaintext - client sẽ tự mã hóa nếu cần)
            // Server không mã hóa chunks khi gửi file vì không biết client có bật encryption hay không
            for (int i = 0; i < totalChunks; i++) {
                int start = i * chunkSize;
                int end = Math.min(start + chunkSize, base64Data.length());
                String chunk = base64Data.substring(start, end);
                
                sendLine("FILE_DOWNLOAD_CHUNK|" + filePath + "|" + i + "|" + chunk);
                
                // Delay nhỏ để tránh buffer overflow
                Thread.sleep(10);
            }
            
            server.logFromHandler("Sending FILE_DOWNLOAD_END: " + filePath);
            
            // Gửi signal kết thúc
            sendLine("FILE_DOWNLOAD_END|" + filePath);
            
            server.logFromHandler("File download completed: " + fileName);
            
        } catch (Exception ex) {
            server.logFromHandler("Lỗi gửi file: " + ex.getMessage());
            ex.printStackTrace();
            sendLine("ERROR|" + ex.getMessage());
        }
    }

    public void sendLine(String line) {
        outputWriter.println(line);
    }
    
    private void handleTypingStart(String[] parts) {
        if (parts.length < 2) return;
        String toUser = parts[1];
        server.sendTypingIndicator(currentUsername, toUser, true);
    }
    
    private void handleTypingStop(String[] parts) {
        if (parts.length < 2) return;
        String toUser = parts[1];
        server.sendTypingIndicator(currentUsername, toUser, false);
    }
    
    // Helper method để format timestamp ngắn gọn (copy từ MessageRepository)
    private static String formatShortTime(java.sql.Timestamp timestamp) {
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
    
    private void handleRecallMessage(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|RECALL_MESSAGE sai tham số");
            return;
        }
        
        try {
            int msgId = Integer.parseInt(parts[1]);
            server.logFromHandler("====SERVER LOG==== Recall request from " + currentUsername + " for msgId: " + msgId);
            
            // Delete message (soft delete)
            boolean deleted = MessageRepository.deleteMessage(msgId, currentUsername);
            server.logFromHandler("====SERVER LOG==== deleteMessage returned: " + deleted);
            
            if (deleted) {
                // Gửi notification cho cả 2 users
                String otherUser = MessageRepository.getOtherUser(msgId, currentUsername);
                server.logFromHandler("====SERVER LOG==== getOtherUser returned: " + otherUser);
                
                if (otherUser != null) {
                    server.sendRecallNotification(msgId, currentUsername, otherUser);
                    server.logFromHandler("====SERVER LOG==== sendRecallNotification called for " + currentUsername + " and " + otherUser);
                }
                sendLine("OK|RECALL_MESSAGE");
            } else {
                server.logFromHandler("====SERVER LOG==== Delete failed - no permission or msgId not found");
                sendLine("ERROR|Không có quyền thu hồi tin nhắn này");
            }
        } catch (NumberFormatException e) {
            server.logFromHandler("====SERVER LOG==== NumberFormatException: " + e.getMessage());
            sendLine("ERROR|RECALL_MESSAGE sai định dạng");
        }
    }
    
    private void handleForwardMessage(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|FORWARD_MESSAGE sai tham số");
            return;
        }
        
        try {
            int msgId = Integer.parseInt(parts[1]);
            String toUser = parts[2];
            
            // Lấy thông tin message gốc
            MessageRepository.MessageInfo msgInfo = MessageRepository.getMessageInfo(msgId);
            if (msgInfo == null) {
                sendLine("ERROR|Không tìm thấy tin nhắn");
                return;
            }
            
            // Gửi lại cho toUser
            if (msgInfo.hasFile) {
                // Gửi message với file và lấy msgId
                int newMsgId = MessageRepository.saveDmMessageWithFile(currentUsername, toUser, msgInfo.content, msgInfo.fileId);
                
                // Lấy timestamp hiện tại
                java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                String timeStr = formatShortTime(sentAt);
                
                // Gửi thông báo đến toUser với msgId
                server.sendFileMessage(currentUsername, toUser, msgInfo.content, 
                    msgInfo.fileName, msgInfo.fileType, msgInfo.filePath, timeStr, newMsgId);
            } else {
                // Gửi message thông thường và lấy msgId
                int newMsgId = MessageRepository.saveDmMessage(currentUsername, toUser, msgInfo.content);
                
                java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                String timeStr = formatShortTime(sentAt);
                
                server.sendPrivateMessage(currentUsername, toUser, msgInfo.content, timeStr, newMsgId);
            }
            
            sendLine("OK|FORWARD_MESSAGE");
        } catch (NumberFormatException e) {
            sendLine("ERROR|FORWARD_MESSAGE sai định dạng");
        }
    }
    
    // ========== GROUP RECALL & FORWARD HANDLERS ==========
    
    private void handleRecallGroupMessage(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|RECALL_GROUP_MESSAGE sai tham số");
            return;
        }
        
        try {
            int messageId = Integer.parseInt(parts[1]);
            server.logFromHandler("====SERVER LOG==== Recall group message request from " + currentUsername + " for messageId: " + messageId);
            
            // Delete group message (soft delete)
            boolean deleted = GroupRepository.deleteGroupMessage(messageId, currentUsername);
            server.logFromHandler("====SERVER LOG==== deleteGroupMessage returned: " + deleted);
            
            if (deleted) {
                // Lấy groupId để broadcast
                int groupId = GroupRepository.getGroupIdFromMessage(messageId);
                if (groupId > 0) {
                    // Broadcast recall notification đến tất cả members trong group
                    server.sendGroupRecallNotification(messageId, groupId);
                    server.logFromHandler("====SERVER LOG==== sendGroupRecallNotification called for groupId: " + groupId);
                }
                sendLine("OK|RECALL_GROUP_MESSAGE");
            } else {
                server.logFromHandler("====SERVER LOG==== Delete group message failed - no permission or messageId not found");
                sendLine("ERROR|Không có quyền thu hồi tin nhắn này");
            }
        } catch (NumberFormatException e) {
            server.logFromHandler("====SERVER LOG==== NumberFormatException: " + e.getMessage());
            sendLine("ERROR|RECALL_GROUP_MESSAGE sai định dạng");
        }
    }
    
    private void handleForwardGroupMessage(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|FORWARD_GROUP_MESSAGE sai tham số");
            return;
        }
        
        try {
            int messageId = Integer.parseInt(parts[1]);
            String toTarget = parts[2]; // Có thể là username (DM) hoặc groupId (Group)
            boolean isGroupTarget = parts.length >= 4 && "GROUP".equals(parts[3]);
            
            server.logFromHandler("====SERVER LOG==== handleForwardGroupMessage: messageId=" + messageId + 
                                 ", toTarget=" + toTarget + ", isGroupTarget=" + isGroupTarget + 
                                 ", parts.length=" + parts.length + ", parts[3]=" + 
                                 (parts.length >= 4 ? parts[3] : "N/A"));
            
            // Lấy thông tin group message gốc
            GroupRepository.GroupMessageInfo msgInfo = GroupRepository.getGroupMessageInfo(messageId);
            if (msgInfo == null) {
                sendLine("ERROR|Không tìm thấy tin nhắn");
                return;
            }
            
            if (isGroupTarget) {
                server.logFromHandler("====SERVER LOG==== Forwarding to GROUP: targetGroupId=" + toTarget);
                // Forward đến group khác
                int targetGroupId = Integer.parseInt(toTarget);
                
                // Kiểm tra user có phải member của target group không
                if (!GroupRepository.isMember(targetGroupId, currentUsername)) {
                    sendLine("ERROR|Bạn không phải thành viên của nhóm này");
                    return;
                }
                
                // Gửi message đến target group
                if (msgInfo.hasFile) {
                    int newMessageId = GroupRepository.saveGroupMessageWithFile(
                        targetGroupId, currentUsername, msgInfo.content, msgInfo.fileId);
                    
                    java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                    String timeStr = formatShortTime(sentAt);
                    
                    server.sendGroupFileMessage(targetGroupId, currentUsername, msgInfo.content,
                                              msgInfo.fileName, msgInfo.fileType, msgInfo.filePath,
                                              timeStr, newMessageId);
                } else {
                    int newMessageId = GroupRepository.saveGroupMessage(
                        targetGroupId, currentUsername, msgInfo.content);
                    
                    java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                    String timeStr = formatShortTime(sentAt);
                    
                    server.sendGroupMessage(targetGroupId, currentUsername, msgInfo.content, 
                                           timeStr, newMessageId);
                }
            } else {
                // Forward đến user (DM)
                String toUser = toTarget;
                server.logFromHandler("====SERVER LOG==== Forwarding to USER (DM): toUser=" + toUser);
                
                // Kiểm tra block
                if (UserRepository.isBlocked(toUser, currentUsername)) {
                    sendLine("ERROR|BLOCKED|Bạn đã bị đối phương chặn");
                    return;
                }
                if (UserRepository.isBlocked(currentUsername, toUser)) {
                    sendLine("ERROR|BLOCKED|Bạn đã chặn đối phương");
                    return;
                }
                
                // Gửi message đến user (DM) - KHÔNG broadcast vào group
                if (msgInfo.hasFile) {
                    int newMsgId = MessageRepository.saveDmMessageWithFile(
                        currentUsername, toUser, msgInfo.content, msgInfo.fileId);
                    
                    java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                    String timeStr = formatShortTime(sentAt);
                    
                    server.logFromHandler("====SERVER LOG==== Sending DM file message to " + toUser + 
                                         ", msgId=" + newMsgId);
                    server.sendFileMessage(currentUsername, toUser, msgInfo.content,
                                          msgInfo.fileName, msgInfo.fileType, msgInfo.filePath,
                                          timeStr, newMsgId);
                } else {
                    int newMsgId = MessageRepository.saveDmMessage(
                        currentUsername, toUser, msgInfo.content);
                    
                    java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
                    String timeStr = formatShortTime(sentAt);
                    
                    server.logFromHandler("====SERVER LOG==== Sending DM text message to " + toUser + 
                                         ", msgId=" + newMsgId);
                    server.sendPrivateMessage(currentUsername, toUser, msgInfo.content, timeStr, newMsgId);
                }
            }
            
            sendLine("OK|FORWARD_GROUP_MESSAGE");
        } catch (NumberFormatException e) {
            sendLine("ERROR|FORWARD_GROUP_MESSAGE sai định dạng");
        }
    }
    
    private void handleBlockUser(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|BLOCK_USER sai tham số");
            return;
        }
        
        String blockedUsername = parts[1];
        
        if (UserRepository.blockUser(currentUsername, blockedUsername)) {
            sendLine("OK|BLOCK_USER");
        } else {
            sendLine("ERROR|Không thể chặn user này");
        }
    }
    
    private void handleUnblockUser(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|UNBLOCK_USER sai tham số");
            return;
        }
        
        String blockedUsername = parts[1];
        
        if (UserRepository.unblockUser(currentUsername, blockedUsername)) {
            sendLine("OK|UNBLOCK_USER");
        } else {
            sendLine("ERROR|Không thể gỡ chặn user này");
        }
    }
    
    private void handleGetBlockedUsers() {
        List<String> blockedUsers = UserRepository.getBlockedUsers(currentUsername);
        String listStr = String.join(",", blockedUsers);
        sendLine("BLOCKED_USERS|" + listStr);
    }
    
    private void handleSearchMessages(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|SEARCH_MESSAGES sai tham số");
            return;
        }
        
        String otherUser = parts[1];
        String keyword = parts[2];
        
        // Tìm kiếm messages
        List<MessageRepository.MessageSearchResult> results = 
            MessageRepository.searchMessages(currentUsername, otherUser, keyword);
        
        // Format response: "SEARCH_RESULTS|otherUser|msgId1|fromUser1|content1|timestamp1|fileName1|hasFile1|..."
        StringBuilder sb = new StringBuilder("SEARCH_RESULTS|").append(otherUser);
        for (MessageRepository.MessageSearchResult result : results) {
            sb.append("|").append(result.msgId);
            sb.append("|").append(result.fromUser);
            sb.append("|").append(result.content != null ? result.content : "");
            sb.append("|").append(result.timestamp != null ? result.timestamp : "");
            sb.append("|").append(result.fileName != null ? result.fileName : "");
            sb.append("|").append(result.hasFile ? "1" : "0");
        }
        
        sendLine(sb.toString());
    }
    
    // ========== GROUP CHAT HANDLERS ==========
    
    private void handleCreateGroup(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|CREATE_GROUP sai tham số");
            return;
        }
        
        String groupName = parts[1];
        String membersStr = parts[2]; // Format: "user1,user2,user3"
        
        // Parse members
        List<String> memberUsernames = new ArrayList<>();
        if (membersStr != null && !membersStr.trim().isEmpty()) {
            String[] members = membersStr.split(",");
            for (String member : members) {
                String trimmed = member.trim();
                if (!trimmed.isEmpty() && !trimmed.equals(currentUsername)) {
                    memberUsernames.add(trimmed);
                }
            }
        }
        
        // Tạo group
        int groupId = GroupRepository.createGroup(groupName, currentUsername, memberUsernames);
        
        if (groupId > 0) {
            sendLine("OK|CREATE_GROUP|" + groupId + "|" + groupName);
            
            // Broadcast GROUPS_LIST đến tất cả members
            List<String> allMembers = GroupRepository.getGroupMembers(groupId);
            for (String member : allMembers) {
                server.sendGroupsListToClient(member);
            }
        } else {
            sendLine("ERROR|Không thể tạo nhóm");
        }
    }
    
    private void handleGetGroups() {
        List<GroupRepository.GroupInfo> groups = GroupRepository.getUserGroups(currentUsername);
        
        // Format: "GROUPS_LIST|groupId1:groupName1:isAdmin1|groupId2:groupName2:isAdmin2|..."
        StringBuilder sb = new StringBuilder("GROUPS_LIST");
        for (GroupRepository.GroupInfo group : groups) {
            sb.append("|").append(group.groupId)
              .append(":").append(group.groupName)
              .append(":").append(group.isAdmin ? "1" : "0");
        }
        
        sendLine(sb.toString());
    }
    
    private void handleSendGroupMessage(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|SEND_GROUP_MESSAGE sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        String content = parts[2];
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        // Lưu message và lấy messageId
        int messageId = GroupRepository.saveGroupMessage(groupId, currentUsername, content);
        
        // Lấy timestamp
        java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
        String timeStr = formatShortTime(sentAt);
        
        // Broadcast đến tất cả members
        server.sendGroupMessage(groupId, currentUsername, content, timeStr, messageId);
    }
    
    private void handleLoadGroupHistory(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|LOAD_GROUP_HISTORY sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        List<String> history = GroupRepository.loadGroupHistory(groupId);
        StringBuilder sb = new StringBuilder("GROUP_HISTORY|").append(groupId);
        for (String msg : history) {
            sb.append("|").append(msg);
        }
        sendLine(sb.toString());
    }
    
    private void handleAddMember(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|ADD_MEMBER sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        String username = parts[2];
        
        // Kiểm tra user có phải admin không
        if (!GroupRepository.isAdmin(groupId, currentUsername)) {
            sendLine("ERROR|Chỉ admin mới có thể thêm thành viên");
            return;
        }
        
        // Thêm member
        if (GroupRepository.addMember(groupId, username, "member")) {
            sendLine("OK|ADD_MEMBER|" + groupId + "|" + username);
            
            // Broadcast đến tất cả members
            List<String> allMembers = GroupRepository.getGroupMembers(groupId);
            String broadcastMsg = "MEMBER_ADDED|" + groupId + "|" + username;
            for (String member : allMembers) {
                server.sendToClient(member, broadcastMsg);
            }
            
            // Gửi GROUPS_LIST cho user mới được thêm
            server.sendGroupsListToClient(username);
        } else {
            sendLine("ERROR|Không thể thêm thành viên");
        }
    }
    
    private void handleRemoveMember(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|REMOVE_MEMBER sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        String username = parts[2];
        
        // Kiểm tra user có phải admin không
        if (!GroupRepository.isAdmin(groupId, currentUsername)) {
            sendLine("ERROR|Chỉ admin mới có thể xóa thành viên");
            return;
        }
        
        // Không cho phép xóa chính mình
        if (username.equals(currentUsername)) {
            sendLine("ERROR|Không thể xóa chính mình, hãy dùng LEAVE_GROUP");
            return;
        }
        
        // Xóa member
        if (GroupRepository.removeMember(groupId, username)) {
            sendLine("OK|REMOVE_MEMBER|" + groupId + "|" + username);
            
            // Broadcast đến tất cả members còn lại
            List<String> remainingMembers = GroupRepository.getGroupMembers(groupId);
            String broadcastMsg = "MEMBER_REMOVED|" + groupId + "|" + username;
            for (String member : remainingMembers) {
                server.sendToClient(member, broadcastMsg);
            }
        } else {
            sendLine("ERROR|Không thể xóa thành viên");
        }
    }
    
    private void handleLeaveGroup(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|LEAVE_GROUP sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có trong group không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        // Remove member
        if (GroupRepository.removeMember(groupId, currentUsername)) {
            // Lấy danh sách members còn lại TRƯỚC khi gửi OK
            List<String> remainingMembers = GroupRepository.getGroupMembers(groupId);
            
            sendLine("OK|LEAVE_GROUP|" + groupId);
            
            // Gửi GROUPS_LIST mới cho user vừa rời (để remove group khỏi list)
            server.sendGroupsListToClient(currentUsername);
            
            // Broadcast đến TẤT CẢ members còn lại
            String broadcastMsg = "MEMBER_LEFT|" + groupId + "|" + currentUsername;
            for (String member : remainingMembers) {
                server.sendToClient(member, broadcastMsg);
            }
            
            // Nếu không còn member nào, group sẽ tự động biến mất khi refresh groups list
            // (Không cần xóa group vì có thể có messages lịch sử)
        } else {
            sendLine("ERROR|Không thể rời nhóm");
        }
    }
    
    private void handleDeleteGroup(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|DELETE_GROUP sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có phải creator không
        if (!GroupRepository.isCreator(groupId, currentUsername)) {
            sendLine("ERROR|Chỉ người tạo nhóm mới có thể xóa nhóm");
            return;
        }
        
        // Lấy danh sách members trước khi xóa
        List<String> allMembers = GroupRepository.getGroupMembers(groupId);
        
        // Xóa group
        if (GroupRepository.deleteGroup(groupId, currentUsername)) {
            sendLine("OK|DELETE_GROUP|" + groupId);
            
            // Broadcast đến tất cả members
            String broadcastMsg = "GROUP_DELETED|" + groupId;
            for (String member : allMembers) {
                server.sendToClient(member, broadcastMsg);
                // Gửi GROUPS_LIST mới
                server.sendGroupsListToClient(member);
            }
        } else {
            sendLine("ERROR|Không thể xóa nhóm");
        }
    }
    
    private void handleTypingStartGroup(String[] parts) {
        if (parts.length < 2) return;
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            return;
        }
        
        // Broadcast đến tất cả members khác
        List<String> members = GroupRepository.getGroupMembers(groupId);
        for (String member : members) {
            if (!member.equals(currentUsername)) {
                server.sendToClient(member, "USER_TYPING_GROUP|" + groupId + "|" + currentUsername);
            }
        }
    }
    
    private void handleTypingStopGroup(String[] parts) {
        if (parts.length < 2) return;
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            return;
        }
        
        // Broadcast đến tất cả members khác
        List<String> members = GroupRepository.getGroupMembers(groupId);
        for (String member : members) {
            if (!member.equals(currentUsername)) {
                server.sendToClient(member, "USER_TYPING_GROUP_STOP|" + groupId + "|" + currentUsername);
            }
        }
    }
    
    private void handleSearchGroupMessages(String[] parts) {
        if (parts.length < 3) {
            sendLine("ERROR|SEARCH_GROUP_MESSAGES sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        String keyword = parts[2];
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        // Tìm kiếm messages
        List<MessageRepository.MessageSearchResult> results = 
            GroupRepository.searchGroupMessages(groupId, keyword);
        
        // Format response: "SEARCH_GROUP_RESULTS|groupId|msgId1|fromUser1|content1|timestamp1|fileName1|hasFile1|..."
        StringBuilder sb = new StringBuilder("SEARCH_GROUP_RESULTS|").append(groupId);
        for (MessageRepository.MessageSearchResult result : results) {
            sb.append("|").append(result.msgId);
            sb.append("|").append(result.fromUser);
            sb.append("|").append(result.content != null ? result.content : "");
            sb.append("|").append(result.timestamp != null ? result.timestamp : "");
            sb.append("|").append(result.fileName != null ? result.fileName : "");
            sb.append("|").append(result.hasFile ? "1" : "0");
        }
        
        sendLine(sb.toString());
    }
    
    private void handleGetGroupMembers(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|GET_GROUP_MEMBERS sai tham số");
            return;
        }
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            
            // Kiểm tra user có phải member không
            if (!GroupRepository.isMember(groupId, currentUsername)) {
                sendLine("ERROR|Bạn không phải thành viên của nhóm này");
                return;
            }
            
            // Lấy danh sách members
            List<String> members = GroupRepository.getGroupMembers(groupId);
            
            // Format: "GROUP_MEMBERS|groupId|member1|member2|..."
            StringBuilder sb = new StringBuilder("GROUP_MEMBERS|").append(groupId);
            for (String member : members) {
                sb.append("|").append(member);
            }
            
            sendLine(sb.toString());
        } catch (NumberFormatException e) {
            sendLine("ERROR|GET_GROUP_MEMBERS sai định dạng");
        }
    }
    
    // ========== GROUP FILE TRANSFER HANDLERS ==========
    
    private void handleSendGroupFileStart(String[] parts) {
        if (parts.length < 6) {
            sendLine("ERROR|SEND_GROUP_FILE_START sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        String fileName = parts[2];
        long fileSize = Long.parseLong(parts[3]);
        String fileType = parts[4];
        int totalChunks = Integer.parseInt(parts[5]);
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        String fileKey = currentUsername + "_GROUP_" + groupId + "_" + fileName;
        
        // Khởi tạo storage cho file chunks
        groupFileChunks.put(fileKey, new StringBuilder());
        groupFileUploads.put(fileKey, new GroupFileUploadInfo(groupId, fileName, fileSize, fileType, totalChunks));
        
        server.logFromHandler("Bắt đầu nhận file group: " + fileName + " từ " + currentUsername + " trong group " + groupId);
    }
    
    private void handleSendGroupFileChunk(String[] parts) {
        if (parts.length < 4) {
            sendLine("ERROR|SEND_GROUP_FILE_CHUNK sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        int chunkIndex = Integer.parseInt(parts[2]);
        String chunk = parts[3];
        
        // Tìm file key dựa trên groupId
        String fileKey = null;
        for (java.util.Map.Entry<String, GroupFileUploadInfo> entry : groupFileUploads.entrySet()) {
            if (entry.getValue().groupId == groupId && 
                entry.getKey().startsWith(currentUsername + "_GROUP_")) {
                fileKey = entry.getKey();
                break;
            }
        }
        
        if (fileKey != null && groupFileChunks.containsKey(fileKey)) {
            GroupFileUploadInfo info = groupFileUploads.get(fileKey);
            
            // Kiểm tra chunk đầu tiên để xác định trạng thái encryption
            if (info != null && info.receivedChunks == 0) {
                // Chunk đầu tiên: kiểm tra xem có được mã hóa không
                info.isEncrypted = chunk.startsWith("ENC:");
            }
            
            // Giải mã chunk nếu đã được mã hóa
            String decryptedChunk;
            if (info != null && info.isEncrypted) {
                decryptedChunk = decryptFileChunkIfNeeded(chunk);
                if (decryptedChunk == null) {
                    server.logFromHandler("Lỗi giải mã group file chunk " + chunkIndex);
                    return;
                }
            } else {
                // Chunk không được mã hóa, dùng nguyên bản
                decryptedChunk = chunk;
            }
            
            groupFileChunks.get(fileKey).append(decryptedChunk);
            if (info != null) {
                info.receivedChunks++;
            }
        }
    }
    
    private void handleSendGroupFileEnd(String[] parts) {
        if (parts.length < 2) {
            sendLine("ERROR|SEND_GROUP_FILE_END sai tham số");
            return;
        }
        
        int groupId = Integer.parseInt(parts[1]);
        
        // Kiểm tra user có phải member không
        if (!GroupRepository.isMember(groupId, currentUsername)) {
            sendLine("ERROR|Bạn không phải thành viên của nhóm này");
            return;
        }
        
        // Tìm file key dựa trên groupId
        String fileKey = null;
        for (java.util.Map.Entry<String, GroupFileUploadInfo> entry : groupFileUploads.entrySet()) {
            if (entry.getValue().groupId == groupId && 
                entry.getKey().startsWith(currentUsername + "_GROUP_")) {
                fileKey = entry.getKey();
                break;
            }
        }
        
        if (fileKey == null || !groupFileChunks.containsKey(fileKey)) {
            sendLine("ERROR|Không tìm thấy file upload");
            return;
        }
        
        GroupFileUploadInfo info = groupFileUploads.get(fileKey);
        if (info == null) {
            sendLine("ERROR|Thông tin file không hợp lệ");
            return;
        }
        
        // Kiểm tra đã nhận đủ chunks chưa
        if (info.receivedChunks != info.totalChunks) {
            sendLine("ERROR|Chưa nhận đủ chunks: " + info.receivedChunks + "/" + info.totalChunks);
            groupFileChunks.remove(fileKey);
            groupFileUploads.remove(fileKey);
            return;
        }
        
        // Ghép tất cả chunks
        String fullBase64 = groupFileChunks.get(fileKey).toString();
        groupFileChunks.remove(fileKey);
        groupFileUploads.remove(fileKey);
        
        try {
            // Lưu file
            String savedPath = FileRepository.saveFile(
                currentUsername, info.fileName, info.fileSize, info.fileType, fullBase64
            );
            
            if (savedPath == null) {
                sendLine("ERROR|Lưu file thất bại");
                return;
            }
            
            // Lưu thông tin vào database
            int fileId = FileRepository.saveFileInfo(
                currentUsername, info.fileName, savedPath, info.fileSize, info.fileType
            );
            
            if (fileId == -1) {
                sendLine("ERROR|Lưu thông tin file thất bại");
                return;
            }
            
            // Lưu group message với file_id và lấy messageId
            String content = "Đã gửi file: " + info.fileName;
            // Mã hóa content chỉ nếu file chunks đã được mã hóa
            String finalContent = content;
            if (info.isEncrypted) {
                String encryptedContent = encryptContentIfNeeded(content);
                if (encryptedContent == null) {
                    sendLine("ERROR|Lỗi mã hóa message content");
                    return;
                }
                finalContent = encryptedContent;
            }
            int messageId = GroupRepository.saveGroupMessageWithFile(groupId, currentUsername, finalContent, fileId);
            
            // Lấy timestamp
            java.sql.Timestamp sentAt = new java.sql.Timestamp(System.currentTimeMillis());
            String timeStr = formatShortTime(sentAt);
            
            // Broadcast đến tất cả members với messageId
            server.sendGroupFileMessage(groupId, currentUsername, content, 
                                      info.fileName, info.fileType, savedPath, timeStr, messageId);
            
            sendLine("OK|GROUP_FILE_SENT");
            
        } catch (Exception ex) {
            server.logFromHandler("Lỗi xử lý group file: " + ex.getMessage());
            ex.printStackTrace();
            sendLine("ERROR|" + ex.getMessage());
        }
    }
    
    // ========== FILE ENCRYPTION HELPERS ==========
    
    // Helper: encrypt file chunk (base64 string) nếu cần
    private String encryptFileChunkIfNeeded(String chunk) {
        if (chunk == null) return null;
        try {
            return CryptoUtil.encrypt(chunk, chatKey);
        } catch (Exception e) {
            server.logFromHandler("Lỗi mã hóa file chunk: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    // Helper: decrypt file chunk nếu cần
    private String decryptFileChunkIfNeeded(String chunk) {
        if (chunk == null) return null;
        try {
            return CryptoUtil.decryptIfNeeded(chunk, chatKey);
        } catch (Exception e) {
            server.logFromHandler("Lỗi giải mã file chunk: " + e.getMessage());
            e.printStackTrace();
            // Nếu lỗi decrypt, trả về nguyên bản (có thể là plaintext hoặc corrupt)
            return chunk;
        }
    }
    
    // ========== MESSAGE CONTENT ENCRYPTION HELPERS ==========
    
    // Helper: encrypt message content nếu cần (cho file message content)
    private String encryptContentIfNeeded(String content) {
        if (content == null) return null;
        // Luôn mã hóa content (vì client cũng luôn mã hóa)
        try {
            return CryptoUtil.encrypt(content, chatKey);
        } catch (Exception e) {
            server.logFromHandler("Lỗi mã hóa message content: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
