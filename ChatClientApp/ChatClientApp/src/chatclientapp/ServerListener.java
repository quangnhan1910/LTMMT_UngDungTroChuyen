package chatclientapp;

import java.io.BufferedReader;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class ServerListener extends Thread {

    private final ChatClient chatClient;
    private final FrmLogin loginFrame;

    private FrmChat chatFrame;  // sẽ tạo sau khi LOGIN thành công
    private String[] pendingOnlineUsers;  // lưu danh sách online nếu chatFrame chưa sẵn sàng
    private java.util.Map<String, Boolean> pendingUserStatusMap;  // lưu danh sách users với status nếu chatFrame chưa sẵn sàng

    public ServerListener(ChatClient chatClient, FrmLogin loginFrame) {
        this.chatClient = chatClient;
        this.loginFrame = loginFrame;
    }

    @Override
    public void run() {
        try {
            BufferedReader reader = chatClient.getServerReader();
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("Server -> " + line);
                handleServerLine(line);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleServerLine(String line) {
        // Split không giới hạn để xử lý HISTORY đúng cách
        String[] parts = line.split("\\|", -1);
        String cmd = parts[0];

        switch (cmd) {
            case "OK":
                handleOk(parts);
                break;
            case "ERROR":
                handleError(parts);
                break;
            case "DM":
                handleDm(parts);
                break;
            case "DM_WITH_FILE":
                handleDmWithFile(parts);
                break;
            case "FILE_DOWNLOAD_START":
                handleFileDownloadStart(parts);
                break;
            case "FILE_DOWNLOAD_CHUNK":
                handleFileDownloadChunk(parts);
                break;
            case "FILE_DOWNLOAD_END":
                handleFileDownloadEnd(parts);
                break;
            case "ONLINE_LIST":
                handleOnlineList(parts);
                break;
            case "USER_LIST":
                handleUserList(parts);
                break;
            case "HISTORY":
                handleHistory(parts);
                break;
            case "TYPING_INDICATOR":
                handleTypingIndicator(parts);
                break;
            case "MESSAGE_RECALLED":
                handleMessageRecalled(parts);
                break;
            case "GROUP_MESSAGE_RECALLED":
                handleGroupMessageRecalled(parts);
                break;
            case "GROUP_MEMBERS":
                handleGroupMembers(parts);
                break;
            case "BLOCKED_USERS":
                handleBlockedUsers(parts);
                break;
            case "SEARCH_RESULTS":
                handleSearchResults(parts);
                break;
            case "GROUPS_LIST":
                handleGroupsList(parts);
                break;
            case "GROUP_MESSAGE":
                handleGroupMessage(parts);
                break;
            case "GROUP_FILE_MESSAGE":
                handleGroupFileMessage(parts);
                break;
            case "GROUP_HISTORY":
                handleGroupHistory(parts);
                break;
            case "MEMBER_LEFT":
                handleMemberLeft(parts);
                break;
            case "MEMBER_ADDED":
                handleMemberAdded(parts);
                break;
            case "MEMBER_REMOVED":
                handleMemberRemoved(parts);
                break;
            case "GROUP_DELETED":
                handleGroupDeleted(parts);
                break;
            case "USER_TYPING_GROUP":
                handleUserTypingGroup(parts);
                break;
            case "USER_TYPING_GROUP_STOP":
                handleUserTypingGroupStop(parts);
                break;
            case "SEARCH_GROUP_RESULTS":
                handleSearchGroupResults(parts);
                break;
        }
    }

    private void handleOk(String[] parts) {
        if (parts.length < 2) return;

        String action = parts[1];

        if ("REGISTER".equals(action)) {
            SwingUtilities.invokeLater(() ->
                    loginFrame.showStatus("Đăng ký thành công, hãy đăng nhập."));
        } else if ("LOGIN".equals(action)) {
            // lưu username
            chatClient.setCurrentUsername(loginFrame.getInputUsername());

            SwingUtilities.invokeLater(() -> {
                loginFrame.showStatus("Đăng nhập thành công.");
                chatFrame = new FrmChat(chatClient);
                chatFrame.setVisible(true);
                
                // Nếu có danh sách online đang chờ, cập nhật ngay
                if (pendingOnlineUsers != null) {
                    chatFrame.setOnlineUsers(pendingOnlineUsers);
                    pendingOnlineUsers = null;
                }
                
                // Nếu có danh sách users với status đang chờ, cập nhật ngay
                if (pendingUserStatusMap != null) {
                    chatFrame.setAllUsersWithStatus(pendingUserStatusMap);
                    pendingUserStatusMap = null;
                }
                
                // Request blocked users list
                chatClient.sendLine("GET_BLOCKED_USERS");
                
                loginFrame.dispose();
            });
        } else if ("BLOCK_USER".equals(action) || "UNBLOCK_USER".equals(action)) {
            // Refresh user list và blocked users
            chatClient.sendLine("GET_BLOCKED_USERS");
            chatClient.sendLine("GET_ALL_USERS");
            
            // Nếu có pending group message, retry sau khi unblock
            if (chatFrame != null && "UNBLOCK_USER".equals(action)) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.retryGroupMessageAfterUnblock();
                });
            }
        } else if (action.startsWith("CREATE_GROUP")) {
            // Format: OK|CREATE_GROUP|groupId|groupName
            if (parts.length >= 4) {
                try {
                    int groupId = Integer.parseInt(parts[2]);
                    String groupName = parts[3];
                    SwingUtilities.invokeLater(() -> {
                        if (chatFrame != null) {
                            JOptionPane.showMessageDialog(chatFrame, 
                                "Đã tạo nhóm \"" + groupName + "\" thành công!", 
                                "Thông báo", 
                                JOptionPane.INFORMATION_MESSAGE);
                            // Request groups list để refresh
                            chatClient.sendLine("GET_GROUPS");
                        }
                    });
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        } else if (action.startsWith("LEAVE_GROUP")) {
            // Format: OK|LEAVE_GROUP|groupId
            if (parts.length >= 3) {
                try {
                    int groupId = Integer.parseInt(parts[2]);
                    SwingUtilities.invokeLater(() -> {
                        if (chatFrame != null) {
                            chatFrame.removeGroupFromList(groupId);
                        }
                    });
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        } else if (action.startsWith("DELETE_GROUP")) {
            // Format: OK|DELETE_GROUP|groupId
            if (parts.length >= 3) {
                try {
                    int groupId = Integer.parseInt(parts[2]);
                    SwingUtilities.invokeLater(() -> {
                        if (chatFrame != null) {
                            chatFrame.onGroupDeleted(groupId);
                        }
                    });
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        } else if (action.startsWith("ADD_MEMBER")) {
            // Format: OK|ADD_MEMBER|groupId|username
            if (parts.length >= 4) {
                try {
                    int groupId = Integer.parseInt(parts[2]);
                    String username = parts[3];
                    SwingUtilities.invokeLater(() -> {
                        if (chatFrame != null) {
                            chatFrame.onMemberAddedToGroup(groupId, username);
                        }
                    });
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        } else if (action.startsWith("REMOVE_MEMBER")) {
            // Format: OK|REMOVE_MEMBER|groupId|username
            if (parts.length >= 4) {
                try {
                    int groupId = Integer.parseInt(parts[2]);
                    String username = parts[3];
                    SwingUtilities.invokeLater(() -> {
                        if (chatFrame != null) {
                            chatFrame.onMemberRemovedFromGroup(groupId, username);
                        }
                    });
                } catch (NumberFormatException e) {
                    // Ignore
                }
            }
        }
    }

    private void handleError(String[] parts) {
        String reason = (parts.length >= 2) ? parts[1] : "Lỗi không xác định";
        String message = (parts.length >= 3) ? parts[2] : reason;

        SwingUtilities.invokeLater(() -> {
            if (chatFrame != null && "BLOCKED".equals(reason)) {
                // Hiển thị dialog khi bị chặn
                JOptionPane.showMessageDialog(
                    chatFrame,
                    message,
                    "Thông báo",
                    JOptionPane.WARNING_MESSAGE
                );
            } else if (loginFrame != null) {
                switch (reason) {
                    case "USERNAME_EXISTS":
                        loginFrame.showStatus("Tên đăng nhập đã tồn tại!");
                        break;
                    case "LOGIN_FAIL":
                        loginFrame.showStatus("Đăng nhập thất bại!");
                        break;
                    default:
                        loginFrame.showStatus("ERROR: " + reason);
                }
            }
        });
    }

    private void handleDm(String[] parts) {
        if (parts.length < 3) return;
        String fromUser = parts[1];
        String content = parts[2];
        Integer msgId = null;
        String timestamp = null;
        
        System.out.println("====CLIENT LOG==== handleDm: fromUser='" + fromUser + "', content (BEFORE decrypt)='" + (content != null && content.length() > 100 ? content.substring(0, 100) + "..." : content) + "', parts.length=" + parts.length);
        
        // Parse: "DM|fromUser|content|MSG_ID|msgId|TIMESTAMP|timeStr"
        int idx = 3;
        while (idx < parts.length - 1) {
            if ("MSG_ID".equals(parts[idx]) && idx + 1 < parts.length) {
                try {
                    msgId = Integer.parseInt(parts[idx + 1]);
                    System.out.println("====CLIENT LOG==== handleDm: parsed msgId=" + msgId);
                } catch (NumberFormatException e) {
                    // Ignore
                }
                idx += 2;
            } else if ("TIMESTAMP".equals(parts[idx]) && idx + 1 < parts.length) {
                timestamp = parts[idx + 1];
                System.out.println("====CLIENT LOG==== handleDm: parsed timestamp='" + timestamp + "'");
                idx += 2;
            } else {
                idx++;
            }
        }

        // Decrypt content nếu cần
        String originalContent = content;
        content = chatClient.decryptContentIfNeeded(content);
        System.out.println("====CLIENT LOG==== handleDm: content (AFTER decrypt)='" + (content != null && content.length() > 100 ? content.substring(0, 100) + "..." : content) + "'");

        if (chatFrame != null) {
            final String ts = timestamp;
            final Integer mId = msgId;
            final String decryptedContent = content;
            SwingUtilities.invokeLater(() -> {
                // Ẩn typing indicator TRƯỚC khi append message (tránh race condition với layout)
                chatFrame.showTypingIndicator(fromUser, false);
                String messageText = fromUser + ": " + decryptedContent;
                System.out.println("====CLIENT LOG==== handleDm: calling appendMessage with text='" + (messageText.length() > 100 ? messageText.substring(0, 100) + "..." : messageText) + "'");
                chatFrame.appendMessage(messageText, ts, mId);
            });
        }
    }

    private void handleOnlineList(String[] parts) {
        if (parts.length < 2) return;
        String listStr = parts[1];
        final String[] users = listStr.isEmpty() ? new String[0] : listStr.split(",");

        if (chatFrame != null) {
            // ChatFrame đã sẵn sàng, cập nhật ngay
            SwingUtilities.invokeLater(() ->
                    chatFrame.setOnlineUsers(users));
        } else {
            // ChatFrame chưa sẵn sàng, lưu lại để cập nhật sau
            pendingOnlineUsers = users;
        }
    }

    private void handleUserList(String[] parts) {
        if (parts.length < 2) return;
        String listStr = parts[1];
        
        // Parse: "user1:online,user2:offline,user3:online" (có thể có dấu cách sau dấu phẩy)
        java.util.Map<String, Boolean> userStatusMap = new java.util.HashMap<>();
        if (!listStr.isEmpty()) {
            String[] entries = listStr.split(",");
            for (String entry : entries) {
                entry = entry.trim(); // Bỏ dấu cách thừa
                String[] userStatus = entry.split(":", 2);
                if (userStatus.length == 2) {
                    String username = userStatus[0].trim();
                    String status = userStatus[1].trim();
                    boolean isOnline = "online".equals(status);
                    userStatusMap.put(username, isOnline);
                }
            }
        }

        if (chatFrame != null) {
            // ChatFrame đã sẵn sàng, cập nhật ngay
            SwingUtilities.invokeLater(() ->
                    chatFrame.setAllUsersWithStatus(userStatusMap));
        } else {
            // ChatFrame chưa sẵn sàng, lưu lại để cập nhật sau
            pendingUserStatusMap = userStatusMap;
        }
    }

    private void handleDmWithFile(String[] parts) {
        if (parts.length < 6) return;
        String fromUser = parts[1];
        String content = parts[2];
        String fileName = parts[3];
        String fileType = parts[4];
        String filePath = parts[5]; // Server path
        Integer msgId = null;
        String timestamp = null;
        
        // Parse: "DM_WITH_FILE|fromUser|content|fileName|fileType|filePath|MSG_ID|msgId|TIMESTAMP|timeStr"
        int idx = 6;
        while (idx < parts.length - 1) {
            if ("MSG_ID".equals(parts[idx]) && idx + 1 < parts.length) {
                try {
                    msgId = Integer.parseInt(parts[idx + 1]);
                } catch (NumberFormatException e) {
                    // Ignore
                }
                idx += 2;
            } else if ("TIMESTAMP".equals(parts[idx]) && idx + 1 < parts.length) {
                timestamp = parts[idx + 1];
                idx += 2;
            } else {
                idx++;
            }
        }

        // Decrypt content (caption) nếu cần
        content = chatClient.decryptContentIfNeeded(content);

        if (chatFrame != null) {
            // Kiểm tra file đã có local chưa
            String localPath = FileDownloader.getLocalPath(filePath, fileName);
            
            if (localPath == null) {
                // Chưa có, request download từ server
                requestFileDownload(filePath, fileName);
            }
            
            final Integer mId = msgId;
            final String ts = timestamp;
            final String decryptedContent = content;
            SwingUtilities.invokeLater(() -> {
                // Ẩn typing indicator TRƯỚC khi append file message
                chatFrame.showTypingIndicator(fromUser, false);
                chatFrame.appendFileMessage(fromUser, decryptedContent, fileName, fileType, 
                                           localPath != null ? localPath : filePath, ts, mId);
            });
        }
    }
    
    private void requestFileDownload(String serverPath, String fileName) {
        // Gửi request download file
        chatClient.sendLine("GET_FILE|" + serverPath);
    }
    
    private void handleFileDownloadStart(String[] parts) {
        String logMsg = "====CLIENT LOG==== handleFileDownloadStart called, parts.length=" + parts.length;
        System.out.println(logMsg);
        System.err.println(logMsg); // In ra error stream để dễ thấy
        
        if (parts.length < 4) {
            System.out.println("FILE_DOWNLOAD_START: không đủ tham số");
            System.err.println("FILE_DOWNLOAD_START: không đủ tham số");
            return;
        }
        String filePath = parts[1];
        String fileName = parts[2];
        int totalChunks = Integer.parseInt(parts[3]);
        
        String msg = "FILE_DOWNLOAD_START: " + filePath + ", fileName: " + fileName + ", chunks: " + totalChunks;
        System.out.println(msg);
        System.err.println(msg);
        
        FileDownloader.startDownload(filePath, fileName, totalChunks);
    }
    
    private void handleFileDownloadChunk(String[] parts) {
        if (parts.length < 4) {
            System.out.println("FILE_DOWNLOAD_CHUNK: không đủ tham số");
            return;
        }
        String filePath = parts[1];
        int chunkIndex = Integer.parseInt(parts[2]);
        String chunk = parts[3];
        
        // Giải mã chunk nếu cần (chunk có thể đã được mã hóa bởi server)
        String decryptedChunk = chatClient.decryptFileChunkIfNeeded(chunk);
        
        FileDownloader.receiveChunk(filePath, chunkIndex, decryptedChunk);
    }
    
    private void handleFileDownloadEnd(String[] parts) {
        String logMsg = "====CLIENT LOG==== handleFileDownloadEnd called, parts.length=" + parts.length;
        System.out.println(logMsg);
        System.err.println(logMsg);
        
        if (parts.length < 2) {
            System.out.println("FILE_DOWNLOAD_END: không đủ tham số");
            System.err.println("FILE_DOWNLOAD_END: không đủ tham số");
            return;
        }
        String filePath = parts[1];
        
        String msg1 = "FILE_DOWNLOAD_END: " + filePath;
        System.out.println(msg1);
        System.err.println(msg1);
        
        String localPath = FileDownloader.finishDownload(filePath);
        
        String msg2 = "File downloaded to: " + localPath;
        System.out.println(msg2);
        System.err.println(msg2);
        
        if (localPath != null && chatFrame != null) {
            // File đã download xong, cập nhật lại UI
            String msg3 = "Updating UI with localPath: " + localPath;
            System.out.println(msg3);
            System.err.println(msg3);
            SwingUtilities.invokeLater(() -> {
                chatFrame.updateFilePath(filePath, localPath);
            });
        } else {
            String msg3 = "localPath is null or chatFrame is null - localPath=" + localPath + ", chatFrame=" + chatFrame;
            System.out.println(msg3);
            System.err.println(msg3);
        }
    }

    private void handleHistory(String[] parts) {
        if (parts.length < 3) return;
        String otherUser = parts[1];
        
        // Trim username để đảm bảo nhất quán
        if (otherUser != null) {
            otherUser = otherUser.trim();
        }
        
        // Ghép lại toàn bộ phần message (từ parts[2] trở đi) thành 1 chuỗi
        StringBuilder fullHistory = new StringBuilder();
        for (int i = 2; i < parts.length; i++) {
            if (i > 2) fullHistory.append("|");
            fullHistory.append(parts[i]);
        }
        
        // Parse lại thành các message riêng biệt
        // Mỗi message bắt đầu bằng "username: " (có thể có FILE info theo sau)
        java.util.List<String> messages = parseHistoryMessages(fullHistory.toString());

        System.out.println("====CLIENT LOG==== Parsed " + messages.size() + " messages from history for user: " + otherUser);
        
        if (chatFrame != null) {
            final String trimmedOtherUser = otherUser;
            SwingUtilities.invokeLater(() ->
                    chatFrame.loadChatHistory(trimmedOtherUser, messages));
        }
    }
    
    private java.util.List<String> parseHistoryMessages(String fullHistory) {
        java.util.List<String> messages = new java.util.ArrayList<>();
        
        if (fullHistory == null || fullHistory.isEmpty()) {
            return messages;
        }
        
        // Tìm tất cả vị trí bắt đầu của message (pattern: "|username: " hoặc đầu chuỗi với "username: ")
        java.util.List<Integer> messageStarts = new java.util.ArrayList<>();
        messageStarts.add(0); // Message đầu tiên bắt đầu từ vị trí 0
        
        // Tìm các vị trí "|username: " (sử dụng regex đơn giản)
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("\\|([a-zA-Z0-9_]+: )");
        java.util.regex.Matcher matcher = pattern.matcher(fullHistory);
        
        while (matcher.find()) {
            messageStarts.add(matcher.start() + 1); // +1 để bỏ qua dấu |
        }
        
        // Tách từng message và decrypt content nếu cần
        for (int i = 0; i < messageStarts.size(); i++) {
            int start = messageStarts.get(i);
            int end = (i + 1 < messageStarts.size()) ? messageStarts.get(i + 1) - 1 : fullHistory.length();
            
            String message = fullHistory.substring(start, end);
            if (!message.trim().isEmpty()) {
                // Decrypt content trong message nếu cần
                // Format: "username: content" hoặc "username: content|FILE|..."
                int colonIndex = message.indexOf(": ");
                if (colonIndex > 0) {
                    String username = message.substring(0, colonIndex);
                    String rest = message.substring(colonIndex + 2);
                    
                    // Tìm vị trí "|FILE|" hoặc "|MSG_ID|" hoặc "|TIMESTAMP|" để biết phần content
                    int contentEnd = rest.length();
                    int fileIndex = rest.indexOf("|FILE|");
                    int msgIdIndex = rest.indexOf("|MSG_ID|");
                    int timestampIndex = rest.indexOf("|TIMESTAMP|");
                    
                    if (fileIndex >= 0) contentEnd = Math.min(contentEnd, fileIndex);
                    if (msgIdIndex >= 0) contentEnd = Math.min(contentEnd, msgIdIndex);
                    if (timestampIndex >= 0) contentEnd = Math.min(contentEnd, timestampIndex);
                    
                    String content = rest.substring(0, contentEnd);
                    String suffix = rest.substring(contentEnd);
                    
                    // Decrypt content
                    content = chatClient.decryptContentIfNeeded(content);
                    
                    // Ghép lại message
                    message = username + ": " + content + suffix;
                }
                
                messages.add(message);
                System.out.println("====CLIENT LOG==== Parsed message: " + (message.length() > 100 ? message.substring(0, 100) + "..." : message));
            }
        }
        
        return messages;
    }
    
    private void handleTypingIndicator(String[] parts) {
        if (parts.length < 3) return;
        String fromUser = parts[1];
        String status = parts[2]; // "typing" hoặc "stopped"
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() ->
                chatFrame.showTypingIndicator(fromUser, "typing".equals(status)));
        }
    }
    
    private void handleMessageRecalled(String[] parts) {
        System.out.println("====CLIENT LOG==== handleMessageRecalled called, parts length: " + parts.length);
        if (parts.length < 2) {
            System.out.println("====CLIENT LOG==== Not enough parts in MESSAGE_RECALLED");
            return;
        }
        
        try {
            int msgId = Integer.parseInt(parts[1]);
            System.out.println("====CLIENT LOG==== Parsed msgId from MESSAGE_RECALLED: " + msgId);
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    System.out.println("====CLIENT LOG==== Calling chatFrame.removeMessage(" + msgId + ")");
                    chatFrame.removeMessage(msgId);
                });
            } else {
                System.out.println("====CLIENT LOG==== chatFrame is NULL, cannot remove message");
            }
        } catch (NumberFormatException e) {
            System.out.println("====CLIENT LOG==== NumberFormatException parsing msgId: " + e.getMessage());
        }
    }
    
    private void handleGroupMessageRecalled(String[] parts) {
        System.out.println("====CLIENT LOG==== handleGroupMessageRecalled called, parts length: " + parts.length);
        if (parts.length < 2) {
            System.out.println("====CLIENT LOG==== Not enough parts in GROUP_MESSAGE_RECALLED");
            return;
        }
        
        try {
            int messageId = Integer.parseInt(parts[1]);
            System.out.println("====CLIENT LOG==== Parsed messageId from GROUP_MESSAGE_RECALLED: " + messageId);
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    System.out.println("====CLIENT LOG==== Calling chatFrame.removeMessage(" + messageId + ")");
                    chatFrame.removeMessage(messageId);
                });
            } else {
                System.out.println("====CLIENT LOG==== chatFrame is NULL, cannot remove message");
            }
        } catch (NumberFormatException e) {
            System.out.println("====CLIENT LOG==== NumberFormatException parsing messageId: " + e.getMessage());
        }
    }
    
    private void handleGroupMembers(String[] parts) {
        // Format: GROUP_MEMBERS|groupId|member1|member2|...
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            java.util.List<String> members = new java.util.ArrayList<>();
            
            for (int i = 2; i < parts.length; i++) {
                members.add(parts[i]);
            }
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.onGroupMembersReceived(groupId, members);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleBlockedUsers(String[] parts) {
        if (parts.length < 2) return;
        
        String listStr = parts[1];
        java.util.List<String> blockedList = new java.util.ArrayList<>();
        if (!listStr.isEmpty()) {
            String[] users = listStr.split(",");
            for (String user : users) {
                user = user.trim();
                if (!user.isEmpty()) {
                    blockedList.add(user);
                }
            }
        }
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() -> {
                chatFrame.setBlockedUsers(blockedList);
            });
        }
    }
    
    private void handleSearchResults(String[] parts) {
        if (parts.length < 2) return;
        
        // Format: "SEARCH_RESULTS|otherUser|msgId1|fromUser1|content1|timestamp1|fileName1|hasFile1|..."
        String otherUser = parts[1];
        
        java.util.List<FrmChat.SearchResult> results = new java.util.ArrayList<>();
        
        // Parse từ index 2 (bỏ qua "SEARCH_RESULTS" và "otherUser")
        for (int i = 2; i < parts.length; i += 6) {
            if (i + 5 >= parts.length) break;
            
            try {
                FrmChat.SearchResult result = new FrmChat.SearchResult();
                result.msgId = Integer.parseInt(parts[i]);
                result.fromUser = parts[i + 1];
                result.content = parts[i + 2];
                result.timestamp = parts[i + 3];
                result.fileName = parts[i + 4].isEmpty() ? null : parts[i + 4];
                result.hasFile = "1".equals(parts[i + 5]);
                
                // Decrypt content nếu cần
                result.content = chatClient.decryptContentIfNeeded(result.content);
                
                results.add(result);
            } catch (NumberFormatException e) {
                // Skip invalid entry
            }
        }
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() -> {
                chatFrame.setSearchResults(results);
            });
        }
    }
    
    // ========== GROUP CHAT HANDLERS ==========
    
    private void handleGroupsList(String[] parts) {
        if (parts.length < 2) return;
        
        // Format: "GROUPS_LIST|groupId1:groupName1:isAdmin1|groupId2:groupName2:isAdmin2|..."
        java.util.List<FrmChat.GroupInfo> groups = new java.util.ArrayList<>();
        
        for (int i = 1; i < parts.length; i++) {
            String groupInfo = parts[i];
            if (groupInfo.isEmpty()) continue;
            
            String[] info = groupInfo.split(":");
            if (info.length >= 3) {
                try {
                    FrmChat.GroupInfo group = new FrmChat.GroupInfo();
                    group.groupId = Integer.parseInt(info[0]);
                    group.groupName = info[1];
                    group.isAdmin = "1".equals(info[2]);
                    groups.add(group);
                } catch (NumberFormatException e) {
                    // Skip invalid entry
                }
            }
        }
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() -> {
                chatFrame.setGroupsList(groups);
            });
        }
    }
    
    private void handleGroupMessage(String[] parts) {
        if (parts.length < 4) return;
        
        int groupId = Integer.parseInt(parts[1]);
        String fromUser = parts[2];
        String content = parts[3];
        Integer messageId = null;
        String timestamp = null;
        
        // Parse: "GROUP_MESSAGE|groupId|fromUser|content|MSG_ID|messageId|TIMESTAMP|timestamp"
        int idx = 4;
        while (idx < parts.length - 1) {
            if ("MSG_ID".equals(parts[idx]) && idx + 1 < parts.length) {
                try {
                    messageId = Integer.parseInt(parts[idx + 1]);
                } catch (NumberFormatException e) {
                    // Ignore
                }
                idx += 2;
            } else if ("TIMESTAMP".equals(parts[idx]) && idx + 1 < parts.length) {
                timestamp = parts[idx + 1];
                idx += 2;
            } else {
                idx++;
            }
        }
        
        // Decrypt content nếu cần
        content = chatClient.decryptContentIfNeeded(content);
        
        if (chatFrame != null) {
            final Integer mId = messageId;
            final String ts = timestamp;
            final String decryptedContent = content;
            SwingUtilities.invokeLater(() -> {
                // Ẩn typing indicator
                chatFrame.showGroupTypingIndicator(groupId, fromUser, false);
                chatFrame.appendGroupMessage(groupId, fromUser, decryptedContent, ts, mId);
            });
        }
    }
    
    private void handleGroupFileMessage(String[] parts) {
        if (parts.length < 7) return;
        
        int groupId = Integer.parseInt(parts[1]);
        String fromUser = parts[2];
        String content = parts[3];
        String fileName = parts[4];
        String fileType = parts[5];
        String filePath = parts[6];
        Integer messageId = null;
        String timestamp = null;
        
        // Parse: "GROUP_FILE_MESSAGE|groupId|fromUser|content|fileName|fileType|filePath|MSG_ID|messageId|TIMESTAMP|timestamp"
        int idx = 7;
        while (idx < parts.length - 1) {
            if ("MSG_ID".equals(parts[idx]) && idx + 1 < parts.length) {
                try {
                    messageId = Integer.parseInt(parts[idx + 1]);
                } catch (NumberFormatException e) {
                    // Ignore
                }
                idx += 2;
            } else if ("TIMESTAMP".equals(parts[idx]) && idx + 1 < parts.length) {
                timestamp = parts[idx + 1];
                idx += 2;
            } else {
                idx++;
            }
        }
        
        // Decrypt content (caption) nếu cần
        content = chatClient.decryptContentIfNeeded(content);
        
        if (chatFrame != null) {
            // Kiểm tra file đã có local chưa
            String localPath = FileDownloader.getLocalPath(filePath, fileName);
            
            if (localPath == null) {
                // Chưa có, request download
                requestFileDownload(filePath, fileName);
            }
            
            final Integer mId = messageId;
            final String ts = timestamp;
            final String decryptedContent = content;
            SwingUtilities.invokeLater(() -> {
                // Ẩn typing indicator
                chatFrame.showGroupTypingIndicator(groupId, fromUser, false);
                chatFrame.appendGroupFileMessage(groupId, fromUser, decryptedContent, fileName, fileType,
                                                localPath != null ? localPath : filePath, ts, mId);
            });
        }
    }
    
    private void handleGroupHistory(String[] parts) {
        if (parts.length < 3) return;
        
        int groupId = Integer.parseInt(parts[1]);
        
        // Ghép lại toàn bộ phần message
        StringBuilder fullHistory = new StringBuilder();
        for (int i = 2; i < parts.length; i++) {
            if (i > 2) fullHistory.append("|");
            fullHistory.append(parts[i]);
        }
        
        // Parse thành các message riêng biệt (đã decrypt content trong parseHistoryMessages)
        java.util.List<String> messages = parseHistoryMessages(fullHistory.toString());
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() -> {
                chatFrame.loadGroupHistory(groupId, messages);
            });
        }
    }
    
    private void handleMemberLeft(String[] parts) {
        // Format: MEMBER_LEFT|groupId|username
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            String username = parts[2];
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.onMemberLeftGroup(groupId, username);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleMemberAdded(String[] parts) {
        // Format: MEMBER_ADDED|groupId|username
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            String username = parts[2];
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.onMemberAddedToGroup(groupId, username);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleMemberRemoved(String[] parts) {
        // Format: MEMBER_REMOVED|groupId|username
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            String username = parts[2];
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.onMemberRemovedFromGroup(groupId, username);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleGroupDeleted(String[] parts) {
        // Format: GROUP_DELETED|groupId
        if (parts.length < 2) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.onGroupDeleted(groupId);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleUserTypingGroup(String[] parts) {
        // Format: USER_TYPING_GROUP|groupId|username
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            String username = parts[2];
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.showGroupTypingIndicator(groupId, username, true);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleUserTypingGroupStop(String[] parts) {
        // Format: USER_TYPING_GROUP_STOP|groupId|username
        if (parts.length < 3) return;
        
        try {
            int groupId = Integer.parseInt(parts[1]);
            String username = parts[2];
            
            if (chatFrame != null) {
                SwingUtilities.invokeLater(() -> {
                    chatFrame.showGroupTypingIndicator(groupId, username, false);
                });
            }
        } catch (NumberFormatException e) {
            // Ignore
        }
    }
    
    private void handleSearchGroupResults(String[] parts) {
        if (parts.length < 2) return;
        
        // Format: "SEARCH_GROUP_RESULTS|groupId|msgId1|fromUser1|content1|timestamp1|fileName1|hasFile1|..."
        int groupId = Integer.parseInt(parts[1]);
        
        java.util.List<FrmChat.SearchResult> results = new java.util.ArrayList<>();
        
        // Parse từ index 2 (bỏ qua "SEARCH_GROUP_RESULTS" và "groupId")
        for (int i = 2; i < parts.length; i += 6) {
            if (i + 5 >= parts.length) break;
            
            try {
                FrmChat.SearchResult result = new FrmChat.SearchResult();
                result.msgId = Integer.parseInt(parts[i]);
                result.fromUser = parts[i + 1];
                result.content = parts[i + 2];
                result.timestamp = parts[i + 3];
                result.fileName = parts[i + 4].isEmpty() ? null : parts[i + 4];
                result.hasFile = "1".equals(parts[i + 5]);
                
                // Decrypt content nếu cần
                result.content = chatClient.decryptContentIfNeeded(result.content);
                
                results.add(result);
            } catch (NumberFormatException e) {
                // Skip invalid entry
            }
        }
        
        if (chatFrame != null) {
            SwingUtilities.invokeLater(() -> {
                chatFrame.setSearchResults(results);
            });
        }
    }
}
