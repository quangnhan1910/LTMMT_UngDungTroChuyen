package chatserverapp;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatServer {

    private final int port;
    private final ServerLogListener logListener;

    private ServerSocket serverSocket;
    private boolean isRunning;

    // username -> ClientHandler
    private final Map<String, ClientHandler> onlineClientMap =
            Collections.synchronizedMap(new HashMap<>());

    public ChatServer(int port, ServerLogListener logListener) {
        this.port = port;
        this.logListener = logListener;
    }

    private void log(String msg) {
        if (logListener != null) {
            logListener.onLog(msg);
        }
        System.out.println(msg);   // vẫn log ra console
    }

    public void startServer() {
        try {
            serverSocket = new ServerSocket(port);
            isRunning = true;
            log("Server đang lắng nghe ở port " + port);

            while (isRunning) {
                Socket clientSocket = serverSocket.accept();
                log("Client kết nối: " + clientSocket);

                ClientHandler handler = new ClientHandler(this, clientSocket);
                Thread t = new Thread(handler);
                t.start();
            }
        } catch (IOException e) {
            if (isRunning) {
                log("Lỗi Server: " + e.getMessage());
            } else {
                log("Server đã dừng.");
            }
        } finally {
            log("Thoát vòng lặp server.");
        }
    }

    public void stopServer() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close(); // làm cho accept() ném exception và thoát vòng lặp
            }
        } catch (IOException e) {
            log("Lỗi khi đóng serverSocket: " + e.getMessage());
        }
    }

    // ==== các hàm quản lý online & gửi tin như trước ====

    public void addOnlineClient(String username, ClientHandler handler) {
        onlineClientMap.put(username, handler);
        broadcastUserList(); // Gửi danh sách tất cả users với trạng thái
        log("User online: " + username);
    }

    public void removeOnlineClient(String username) {
        onlineClientMap.remove(username);
        broadcastUserList(); // Gửi danh sách tất cả users với trạng thái
        log("User offline: " + username);
    }

    private void broadcastOnlineList() {
        broadcastUserList();
    }

    // Gửi danh sách tất cả users với trạng thái online/offline
    public void broadcastUserList() {
        List<String> allUsers = chatserverapp.UserRepository.getAllUsernames();
        StringBuilder sb = new StringBuilder("USER_LIST|");
        
        synchronized (onlineClientMap) {
            boolean first = true;
            for (String username : allUsers) {
                if (!first) sb.append(",");
                boolean isOnline = onlineClientMap.containsKey(username);
                sb.append(username).append(":").append(isOnline ? "online" : "offline");
                first = false;
            }
        }
        broadcastToAll(sb.toString());
    }

    // Gửi danh sách users cho một client cụ thể
    public void sendUserListToClient(ClientHandler handler) {
        List<String> allUsers = chatserverapp.UserRepository.getAllUsernames();
        StringBuilder sb = new StringBuilder("USER_LIST|");
        
        synchronized (onlineClientMap) {
            boolean first = true;
            for (String username : allUsers) {
                if (!first) sb.append(",");
                boolean isOnline = onlineClientMap.containsKey(username);
                sb.append(username).append(":").append(isOnline ? "online" : "offline");
                first = false;
            }
        }
        handler.sendLine(sb.toString());
    }

    public void sendPrivateMessage(String fromUser, String toUser, String content, String timestamp) {
        sendPrivateMessage(fromUser, toUser, content, timestamp, -1);
    }
    
    public void sendPrivateMessage(String fromUser, String toUser, String content, String timestamp, int msgId) {
        // Format: "DM|fromUser|content|MSG_ID|msgId|TIMESTAMP|timeStr"
        String msg = "DM|" + fromUser + "|" + content + 
                    "|MSG_ID|" + msgId + "|TIMESTAMP|" + timestamp;
        
        // Gửi cho receiver - KIỂM TRA BLOCK
        ClientHandler receiver = onlineClientMap.get(toUser);
        if (receiver != null) {
            // Kiểm tra receiver có chặn sender không?
            if (!UserRepository.isBlocked(toUser, fromUser)) {
                receiver.sendLine(msg);
            }
            // Nếu bị chặn, không gửi cho receiver (nhưng vẫn gửi echo cho sender)
        }
        
        // Gửi cho sender (echo back với msgId) - LUÔN GỬI
        ClientHandler sender = onlineClientMap.get(fromUser);
        if (sender != null) {
            sender.sendLine(msg);
        }
    }
    
    public void sendFileMessage(String fromUser, String toUser, String content,
                               String fileName, String fileType, String filePath) {
        sendFileMessage(fromUser, toUser, content, fileName, fileType, filePath, "", -1);
    }
    
    public void sendFileMessage(String fromUser, String toUser, String content,
                               String fileName, String fileType, String filePath, 
                               String timestamp, int msgId) {
        // Format: "DM_WITH_FILE|fromUser|content|fileName|fileType|filePath|MSG_ID|msgId|TIMESTAMP|timeStr"
        String msg = "DM_WITH_FILE|" + fromUser + "|" + content + "|" + 
                    fileName + "|" + fileType + "|" + filePath + 
                    "|MSG_ID|" + msgId + "|TIMESTAMP|" + timestamp;
        
        // Gửi cho người nhận - KIỂM TRA BLOCK
        ClientHandler receiver = onlineClientMap.get(toUser);
        if (receiver != null) {
            // Kiểm tra receiver có chặn sender không?
            if (!UserRepository.isBlocked(toUser, fromUser)) {
                receiver.sendLine(msg);
            }
            // Nếu bị chặn, không gửi cho receiver (nhưng vẫn gửi echo cho sender)
        }
        
        // Gửi cho người gửi (để hiển thị trong chat của họ) - LUÔN GỬI
        ClientHandler sender = onlineClientMap.get(fromUser);
        if (sender != null) {
            sender.sendLine(msg);
        }
    }

    public void broadcastToAll(String line) {
        synchronized (onlineClientMap) {
            for (ClientHandler handler : onlineClientMap.values()) {
                handler.sendLine(line);
            }
        }
    }

    // Cho ClientHandler gọi log
    public void logFromHandler(String msg) {
        log(msg);
    }
    
    // Gửi typing indicator
    public void sendTypingIndicator(String fromUser, String toUser, boolean isTyping) {
        ClientHandler receiver = onlineClientMap.get(toUser);
        if (receiver != null) {
            String status = isTyping ? "typing" : "stopped";
            String msg = "TYPING_INDICATOR|" + fromUser + "|" + status;
            receiver.sendLine(msg);
        }
    }
    
    // Gửi notification khi message bị thu hồi
    public void sendRecallNotification(int msgId, String fromUser, String toUser) {
        String cmd = "MESSAGE_RECALLED|" + msgId;
        System.out.println("====SERVER LOG==== sendRecallNotification: msgId=" + msgId + ", fromUser=" + fromUser + ", toUser=" + toUser);
        
        // Gửi cho cả 2 users
        synchronized (onlineClientMap) {
            ClientHandler fromHandler = onlineClientMap.get(fromUser);
            ClientHandler toHandler = onlineClientMap.get(toUser);
            
            if (fromHandler != null) {
                System.out.println("====SERVER LOG==== Sending MESSAGE_RECALLED to fromUser: " + fromUser);
                fromHandler.sendLine(cmd);
            } else {
                System.out.println("====SERVER LOG==== fromHandler is NULL for: " + fromUser);
            }
            
            if (toHandler != null) {
                System.out.println("====SERVER LOG==== Sending MESSAGE_RECALLED to toUser: " + toUser);
                toHandler.sendLine(cmd);
            } else {
                System.out.println("====SERVER LOG==== toHandler is NULL for: " + toUser);
            }
        }
    }
    
    // Gửi notification khi group message bị thu hồi
    public void sendGroupRecallNotification(int messageId, int groupId) {
        String cmd = "GROUP_MESSAGE_RECALLED|" + messageId;
        System.out.println("====SERVER LOG==== sendGroupRecallNotification: messageId=" + messageId + ", groupId=" + groupId);
        
        // Lấy danh sách members trong group
        List<String> members = chatserverapp.GroupRepository.getGroupMembers(groupId);
        
        // Broadcast đến tất cả members
        synchronized (onlineClientMap) {
            for (String member : members) {
                ClientHandler handler = onlineClientMap.get(member);
                if (handler != null) {
                    System.out.println("====SERVER LOG==== Sending GROUP_MESSAGE_RECALLED to member: " + member);
                    handler.sendLine(cmd);
                }
            }
        }
    }
    
    // ========== GROUP CHAT METHODS ==========
    
    // Gửi group message đến tất cả members
    public void sendGroupMessage(int groupId, String fromUser, String content, 
                                 String timestamp, int messageId) {
        // Format: "GROUP_MESSAGE|groupId|fromUser|content|MSG_ID|messageId|TIMESTAMP|timestamp"
        String msg = "GROUP_MESSAGE|" + groupId + "|" + fromUser + "|" + content + 
                    "|MSG_ID|" + messageId + "|TIMESTAMP|" + timestamp;
        
        // Lấy danh sách members
        List<String> members = chatserverapp.GroupRepository.getGroupMembers(groupId);
        
        // Broadcast đến tất cả members
        synchronized (onlineClientMap) {
            for (String member : members) {
                ClientHandler handler = onlineClientMap.get(member);
                if (handler != null) {
                    handler.sendLine(msg);
                }
            }
        }
    }
    
    // Gửi group file message đến tất cả members
    public void sendGroupFileMessage(int groupId, String fromUser, String content,
                                     String fileName, String fileType, String filePath,
                                     String timestamp, int messageId) {
        // Format: "GROUP_FILE_MESSAGE|groupId|fromUser|content|fileName|fileType|filePath|MSG_ID|messageId|TIMESTAMP|timestamp"
        String msg = "GROUP_FILE_MESSAGE|" + groupId + "|" + fromUser + "|" + content + "|" +
                    fileName + "|" + fileType + "|" + filePath + 
                    "|MSG_ID|" + messageId + "|TIMESTAMP|" + timestamp;
        
        // Lấy danh sách members
        List<String> members = chatserverapp.GroupRepository.getGroupMembers(groupId);
        
        // Broadcast đến tất cả members
        synchronized (onlineClientMap) {
            for (String member : members) {
                ClientHandler handler = onlineClientMap.get(member);
                if (handler != null) {
                    handler.sendLine(msg);
                }
            }
        }
    }
    
    // Gửi groups list cho một client
    public void sendGroupsListToClient(String username) {
        ClientHandler handler = onlineClientMap.get(username);
        if (handler != null) {
            List<chatserverapp.GroupRepository.GroupInfo> groups = 
                chatserverapp.GroupRepository.getUserGroups(username);
            
            // Format: "GROUPS_LIST|groupId1:groupName1:isAdmin1|groupId2:groupName2:isAdmin2|..."
            StringBuilder sb = new StringBuilder("GROUPS_LIST");
            for (chatserverapp.GroupRepository.GroupInfo group : groups) {
                sb.append("|").append(group.groupId)
                  .append(":").append(group.groupName)
                  .append(":").append(group.isAdmin ? "1" : "0");
            }
            
            handler.sendLine(sb.toString());
        }
    }
    
    // Gửi message cho một client cụ thể
    public void sendToClient(String username, String message) {
        ClientHandler handler = onlineClientMap.get(username);
        if (handler != null) {
            handler.sendLine(message);
        }
    }
    
}
