package chatclientapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileNameExtensionFilter;

public class FrmChat extends JFrame {

    private final ChatClient chatClient;

    private JList<String> lstUsers;
    private DefaultListModel<String> userListModel;
    private Map<String, Boolean> userStatusMap; // username -> isOnline
    
    // --- [MỚI] Map lưu trạng thái chưa đọc (Key: Username/GroupName, Value: true nếu có tin mới) ---
    private Map<String, Boolean> unreadMap = new java.util.HashMap<>();
    
    private String currentSelectedUser; // User đang được chọn để chat
    private java.util.Set<String> blockedUsers = new java.util.HashSet<>(); // Usernames bị chặn
    private JButton btnBlockUnblock; // Button Block/Unblock
    
    // Group chat variables
    private Integer currentSelectedGroupId = null; // Group đang được chọn để chat
    private boolean isGroupChat = false; // Flag để phân biệt DM vs Group
    private java.util.Map<String, Integer> groupNameToIdMap = new java.util.HashMap<>(); // Map groupName -> groupId
    private java.util.Map<Integer, Boolean> groupAdminMap = new java.util.HashMap<>(); // Map groupId -> isAdmin
    private JButton btnCreateGroup; // Button "Tạo nhóm"
    private JButton btnEncryption; // Button bật/tắt mã hóa
    
    // Request tracking để tránh race condition khi load history
    private long historyRequestCounter = 0; // Counter để track history request
    private long currentHistoryRequestId = -1; // ID của history request hiện tại
    
    // Search components
    private JPanel pnlSearchBar; // Panel chứa search bar
    private JTextField txtSearch;
    private JButton btnSearchPrev; // ↑
    private JButton btnSearchNext; // ↓
    private JButton btnSearchClose; // ✖
    private java.util.List<SearchResult> searchResults = new java.util.ArrayList<>(); // Kết quả tìm kiếm
    private int currentSearchIndex = -1; // Index của kết quả hiện tại
    private javax.swing.Timer searchDebounceTimer; // Timer để debounce search
    private String currentSearchKeyword = null; // Keyword đang search
    
    // Inner class cho search result
    public static class SearchResult {
        public int msgId;
        public String fromUser;
        public String content;
        public String timestamp;
        public String fileName;
        public boolean hasFile;
    }
    private String pendingUnblockUser = null; // User đang chờ unblock để gửi message
    private String pendingMessage = null; // Message đang chờ gửi sau khi unblock

    private JPanel pnlMessages; // Panel chứa các tin nhắn
    private JScrollPane scrollChat;
    private JTextField txtMessage;
    private JButton btnSend;
    private JButton btnAttach; // Icon đính kèm file
    private JButton btnEmoji; // Icon emoji picker
    
    // Typing indicator
    private JLabel typingIndicatorLabel;
    private JPanel typingIndicatorWrapper; // Wrapper panel chứa typing indicator
    private javax.swing.Timer typingTimer;
    private boolean isCurrentlyTyping = false; // Flag để track trạng thái typing
    private String lastDisplayedTimestamp = null; // Timestamp cuối cùng đã hiển thị (string)
    private Long lastDisplayedTimestampMillis = null; // Timestamp cuối cùng đã hiển thị (milliseconds)
    
    // MessageActionListener để xử lý recall và forward
    private MessageBubble.MessageActionListener messageActionListener = 
        new MessageBubble.MessageActionListener() {
            @Override
            public void onRecallMessage(int msgId) {
                // Confirm trước khi thu hồi
                int confirm = JOptionPane.showConfirmDialog(
                    FrmChat.this,
                    "Bạn có chắc muốn thu hồi tin nhắn này?",
                    "Thu hồi tin nhắn",
                    JOptionPane.YES_NO_OPTION
                );
                
                if (confirm == JOptionPane.YES_OPTION) {
                    // Kiểm tra xem đang chat với group hay user
                    if (isGroupChat && currentSelectedGroupId != null) {
                        // Recall group message
                        chatClient.sendLine("RECALL_GROUP_MESSAGE|" + msgId);
                    } else {
                        // Recall DM message
                        chatClient.sendLine("RECALL_MESSAGE|" + msgId);
                    }
                }
            }
            
            @Override
            public void onForwardMessage(int msgId) {
                // Kiểm tra xem đang chat với group hay user
                if (isGroupChat && currentSelectedGroupId != null) {
                    // Forward group message
                    showForwardGroupDialog(msgId);
                } else {
                    // Forward DM message
                    showForwardDialog(msgId);
                }
            }
        };

    public FrmChat(ChatClient chatClient) {
        this.chatClient = chatClient;

        setTitle("Chat - " + chatClient.getCurrentUsername());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 450);
        setLocationRelativeTo(null);

        initUI();
    }

    // --- [MỚI] Class Renderer tùy chỉnh để đổi màu ---
    class UnreadAwareRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            
            String displayText = value.toString();
            String key = null;

            // Xác định Key là User hay Group
            if (displayText.contains("[👥]")) {
                key = extractGroupName(displayText);
            } else {
                key = extractUsername(displayText);
            }

            // Logic: Nếu có tin chưa đọc (true) VÀ KHÔNG đang được chọn -> VÀNG
            if (key != null && unreadMap.getOrDefault(key, false) && !isSelected) {
                c.setBackground(Color.YELLOW);
                c.setForeground(Color.BLACK);
            } else if (!isSelected) {
                // Trả về mặc định
                c.setBackground(Color.WHITE);
                c.setForeground(Color.BLACK);
            }
            
            return c;
        }
    }

    private void initUI() {
        // Danh sách user (bên trái)
        userListModel = new DefaultListModel<>();
        lstUsers = new JList<>(userListModel);
        
        // --- [MỚI] Áp dụng Renderer ---
        lstUsers.setCellRenderer(new UnreadAwareRenderer());
        
        lstUsers.addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (!e.getValueIsAdjusting()) {
                    String selected = lstUsers.getSelectedValue();
                    if (selected != null) {
                        // --- [MỚI] Xử lý đánh dấu ĐÃ ĐỌC khi click vào ---
                        String key;
                        if (selected.contains("[👥]")) {
                            key = extractGroupName(selected);
                        } else {
                            key = extractUsername(selected);
                        }
                        
                        if (key != null) {
                            // Xóa trạng thái chưa đọc
                            unreadMap.put(key, false);
                            // Vẽ lại list để mất màu vàng
                            lstUsers.repaint();
                        }
                        // ------------------------------------------------

                        // Kiểm tra xem có phải group không
                        if (selected.contains("[👥]")) {
                            // Là group
                            String groupName = extractGroupName(selected);
                            Integer groupId = groupNameToIdMap.get(groupName);
                            
                            if (groupId != null) {
                                // Clear messages NGAY LẬP TỨC khi chuyển chat
                                clearMessages();
                                filePathToBubble.clear();
                                lastDisplayedTimestamp = null;
                                lastDisplayedTimestampMillis = null;
                                typingIndicatorLabel = null;
                                typingIndicatorWrapper = null;
                                
                                // Tăng request counter và lưu ID
                                historyRequestCounter++;
                                currentHistoryRequestId = historyRequestCounter;
                                
                                currentSelectedGroupId = groupId;
                                currentSelectedUser = null;
                                isGroupChat = true;
                                
                                // Reset typing state
                                stopTyping();
                                
                                // Clear message input field
                                txtMessage.setText("");
                                
                                // Load group history
                                chatClient.sendLine("LOAD_GROUP_HISTORY|" + groupId);
                                
                                // Clear search
                                if (pnlSearchBar.isVisible()) {
                                    closeSearchBar();
                                }
                                
                                // Disable Block/Unblock button cho group
                                btnBlockUnblock.setEnabled(false);
                                
                                // Update title
                                setTitle("Chat - Group: " + groupName);
                            }
                        } else {
                            // Là user (DM)
                            String username = extractUsername(selected);
                            
                            // Clear messages NGAY LẬP TỨC khi chuyển chat
                            clearMessages();
                            filePathToBubble.clear();
                            lastDisplayedTimestamp = null;
                            lastDisplayedTimestampMillis = null;
                            typingIndicatorLabel = null;
                            typingIndicatorWrapper = null;
                            
                            // Tăng request counter và lưu ID
                            historyRequestCounter++;
                            currentHistoryRequestId = historyRequestCounter;
                            
                            currentSelectedUser = username;
                            currentSelectedGroupId = null;
                            isGroupChat = false;
                            
                            // Reset typing state
                            stopTyping();
                            
                            // Clear message input field
                            txtMessage.setText("");
                            
                            // Load history
                            chatClient.sendLine("LOAD_HISTORY|" + username);
                            
                            // Clear search
                            if (pnlSearchBar.isVisible()) {
                                closeSearchBar();
                            }
                            
                            // Cập nhật button Block/Unblock
                            updateBlockUnblockButton(username);
                            
                            // Update title
                            setTitle("Chat - " + chatClient.getCurrentUsername());
                        }
                    }
                }
            }
        });
        
        // Thêm MouseListener để xử lý right-click context menu cho groups
        lstUsers.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                // Chỉ xử lý right-click
                if (SwingUtilities.isRightMouseButton(e)) {
                    int index = lstUsers.locationToIndex(e.getPoint());
                    if (index >= 0) {
                        String selected = userListModel.getElementAt(index);
                        
                        // Kiểm tra xem có phải group không
                        if (selected != null && selected.contains("[👥]")) {
                            String groupName = extractGroupName(selected);
                            Integer groupId = groupNameToIdMap.get(groupName);
                            
                            if (groupId != null) {
                                boolean isAdmin = groupAdminMap.getOrDefault(groupId, false);
                                showGroupContextMenu(e.getX(), e.getY(), groupId, groupName, isAdmin);
                            }
                        }
                    }
                }
            }
        });
        
        // Panel chứa user list và buttons
        JPanel pnlUserList = new JPanel(new BorderLayout());
        JScrollPane scrollUsers = new JScrollPane(lstUsers);
        scrollUsers.setPreferredSize(new Dimension(180, 0));
        pnlUserList.add(scrollUsers, BorderLayout.CENTER);
        
        // Panel chứa buttons
        JPanel pnlButtons = new JPanel();
        pnlButtons.setLayout(new BoxLayout(pnlButtons, BoxLayout.Y_AXIS));
        
        // Button "Tạo nhóm"
        btnCreateGroup = new JButton("Tạo nhóm");
        btnCreateGroup.setPreferredSize(new Dimension(180, 30));
        btnCreateGroup.setMaximumSize(new Dimension(180, 30));
        btnCreateGroup.addActionListener(e -> onCreateGroupClicked());
        pnlButtons.add(btnCreateGroup);
        
        // Button Block/Unblock
        btnBlockUnblock = new JButton("Chặn");
        btnBlockUnblock.setPreferredSize(new Dimension(180, 30));
        btnBlockUnblock.setMaximumSize(new Dimension(180, 30));
        btnBlockUnblock.setEnabled(false); // Disable ban đầu
        btnBlockUnblock.addActionListener(e -> onBlockUnblockClicked());
        pnlButtons.add(btnBlockUnblock);
        
        // Button Encryption (bật/tắt mã hóa)
        btnEncryption = new JButton("🔒 Mã hóa: TẮT");
        btnEncryption.setPreferredSize(new Dimension(180, 30));
        btnEncryption.setMaximumSize(new Dimension(180, 30));
        btnEncryption.setForeground(Color.GRAY);
        btnEncryption.addActionListener(e -> onEncryptionToggleClicked());
        pnlButtons.add(btnEncryption);
        
        // Cập nhật trạng thái button encryption ban đầu
        updateEncryptionButton();
        
        pnlUserList.add(pnlButtons, BorderLayout.SOUTH);
        
        add(pnlUserList, BorderLayout.WEST);

        // Khu chat (bên phải) - Panel chứa các tin nhắn với cuộn dọc
        pnlMessages = new JPanel();
        pnlMessages.setLayout(new BoxLayout(pnlMessages, BoxLayout.Y_AXIS));
        pnlMessages.setBackground(new Color(245, 245, 245));
        pnlMessages.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        scrollChat = new JScrollPane(pnlMessages);
        scrollChat.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollChat.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollChat.getVerticalScrollBar().setUnitIncrement(16);
        scrollChat.setBorder(null);
        
        // Search bar (ẩn ban đầu)
        pnlSearchBar = createSearchBar();
        pnlSearchBar.setVisible(false);

        txtMessage = new JTextField();
        btnSend = new JButton("Gửi");
        
        // Icon emoji picker - Tạo icon emoji từ hình ảnh
        ImageIcon emojiIcon = createEmojiIcon("\uD83D\uDE0A", 20); // 😊
        btnEmoji = new JButton(emojiIcon != null ? emojiIcon : new JButton("☺").getIcon());
        if (emojiIcon == null) {
            btnEmoji.setText("☺");
            btnEmoji.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        }
        btnEmoji.setToolTipText("Chọn emoji");
        btnEmoji.setPreferredSize(new Dimension(50, 30));
        btnEmoji.setFocusPainted(false);
        btnEmoji.addActionListener(this::onEmojiClicked);
        
        // Icon đính kèm file - Tạo icon từ hình ảnh
        ImageIcon attachIcon = createEmojiIcon("\uD83D\uDCCE", 18); // 📎
        btnAttach = new JButton(attachIcon != null ? attachIcon : new JButton("+").getIcon());
        if (attachIcon == null) {
            btnAttach.setText("+");
            btnAttach.setFont(new Font("Arial", Font.BOLD, 20));
        }
        btnAttach.setToolTipText("Đính kèm file");
        btnAttach.setPreferredSize(new Dimension(50, 30));
        btnAttach.setFocusPainted(false);
        btnAttach.addActionListener(this::onAttachClicked);

        // Panel chứa emoji và attach buttons
        JPanel pnlLeftButtons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));
        pnlLeftButtons.add(btnEmoji);
        pnlLeftButtons.add(btnAttach);
        
        JPanel pnlBottom = new JPanel(new BorderLayout(5, 5));
        pnlBottom.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        pnlBottom.add(pnlLeftButtons, BorderLayout.WEST);
        pnlBottom.add(txtMessage, BorderLayout.CENTER);
        pnlBottom.add(btnSend, BorderLayout.EAST);

        JPanel pnlRight = new JPanel(new BorderLayout());
        pnlRight.add(pnlSearchBar, BorderLayout.NORTH); // Search bar ở top
        pnlRight.add(scrollChat, BorderLayout.CENTER);
        pnlRight.add(pnlBottom, BorderLayout.SOUTH);

        add(pnlRight, BorderLayout.CENTER);
        
        // Keyboard shortcuts cho search
        setupSearchKeyboardShortcuts();

        // Sự kiện
        btnSend.addActionListener(this::onSendClicked);
        txtMessage.addActionListener(this::onSendClicked);
        
        // Typing indicator listener
        // Dùng keyReleased thay vì keyTyped để đảm bảo text đã được update
        txtMessage.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                // KHÔNG xử lý nếu là Enter key (vì Enter sẽ trigger send message)
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                    return;
                }
                
                // KHÔNG xử lý các phím đặc biệt (Shift, Ctrl, Alt, etc.)
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_SHIFT ||
                    e.getKeyCode() == java.awt.event.KeyEvent.VK_CONTROL ||
                    e.getKeyCode() == java.awt.event.KeyEvent.VK_ALT) {
                    return;
                }
                
                handleTyping();
            }
        });
    }

    private void onSendClicked(ActionEvent e) {
        String content = txtMessage.getText().trim();
        if (content.isEmpty()) return;
        
        // Kiểm tra xem đang chat với group hay user
        if (isGroupChat && currentSelectedGroupId != null) {
            // Kiểm tra block/unblock trong group trước khi gửi
            checkBlockedMembersInGroup(currentSelectedGroupId, content);
            return;
        }
        
        // Gửi DM (Direct Message)
        String toUser = null;
        
        // Ưu tiên dùng currentSelectedUser (đã được set khi chọn user)
        if (currentSelectedUser != null && !currentSelectedUser.isEmpty()) {
            toUser = currentSelectedUser;
        } else {
            // Fallback: lấy từ selected value trong list
            String selected = lstUsers.getSelectedValue();
            if (selected == null || selected.isEmpty()) {
                showSystemMessage("Hãy chọn 1 user bên trái để gửi.");
                return;
            }
            // Kiểm tra không phải group
            if (selected.contains("[👥]")) {
                showSystemMessage("Hãy chọn 1 user bên trái để gửi.");
                return;
            }
            toUser = extractUsername(selected);
            currentSelectedUser = toUser; // Lưu lại để dùng lần sau
        }
        
        // Kiểm tra nếu đã chặn user này
        if (blockedUsers.contains(toUser)) {
            Object[] options = {"Gỡ chặn", "Huỷ"};
            int choice = JOptionPane.showOptionDialog(
                this,
                "Bạn đã chặn đối phương. Bạn có muốn gỡ chặn để gửi tin nhắn?",
                "Thông báo",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[1]
            );
            
            if (choice == 0) { // Gỡ chặn
                // Lưu user và message để gửi lại sau khi unblock thành công
                pendingUnblockUser = toUser;
                pendingMessage = content;
                chatClient.sendLine("UNBLOCK_USER|" + toUser);
                // Đợi server xác nhận unblock, sau đó tự động gửi message
                return;
            } else { // Huỷ
                return; // Không làm gì
            }
        }

        // Stop typing indicator TRƯỚC khi gửi và hiển thị tin nhắn
        stopTyping();
        
        // Encrypt content nếu bật encryption
        String encryptedContent = chatClient.encryptContentIfNeeded(content);
        if (encryptedContent == null) {
            // Lỗi encrypt, không gửi và báo lỗi
            JOptionPane.showMessageDialog(this, 
                "Lỗi khi mã hóa tin nhắn. Vui lòng thử lại.", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // gửi lên server
        String line = "SEND_DM|" + toUser + "|" + encryptedContent;
        chatClient.sendLine(line);

        // KHÔNG hiển thị ngay - đợi server echo back với msgId
        txtMessage.setText("");
    }

    // ==== các hàm để ServerListener gọi ====

    public void appendMessage(String text) {
        appendMessage(text, null, null);
    }
    
    public void appendMessage(String text, String timestamp) {
        appendMessage(text, timestamp, null);
    }
    
    public void appendMessage(String text, String timestamp, Integer msgId) {
        // --- [MỚI] Logic đánh dấu chưa đọc cho DM ---
        // Parse tên người gửi
        String senderName = null;
        if (!text.startsWith("Me -> ")) {
            int colonIndex = text.indexOf(": ");
            if (colonIndex > 0) {
                senderName = text.substring(0, colonIndex).trim();
            }
        }
        
        // Nếu tin nhắn đến từ người KHÁC (senderName) và mình không đang chat với họ (hoặc đang chat group)
        if (senderName != null && !senderName.equals(chatClient.getCurrentUsername())) {
            if (isGroupChat || !senderName.equals(currentSelectedUser)) {
                unreadMap.put(senderName, true);
                lstUsers.repaint(); // Cập nhật JList ngay
            }
        }
        // --------------------------------------------

        // CHỈ hiển thị nếu đang chat với user (DM), KHÔNG hiển thị nếu đang chat với group
        if (isGroupChat) {
            return; // Đang chat với group, không hiển thị DM messages
        }
        
        // Parse format: "fromUser: content" hoặc "Me -> toUser: content"
        String currentUser = chatClient.getCurrentUsername();
        boolean isMyMessage = false;
        String content = text;
        String fromUser = null;
        
        if (text.startsWith("Me -> ")) {
            // Tin nhắn của mình: "Me -> toUser: content"
            int colonIndex = text.indexOf(": ", 6);
            if (colonIndex > 0) {
                content = text.substring(colonIndex + 2);
                isMyMessage = true;
            }
        } else {
            // Tin nhắn từ server: "fromUser: content"
            int colonIndex = text.indexOf(": ");
            if (colonIndex > 0) {
                fromUser = text.substring(0, colonIndex).trim(); // Trim để tránh whitespace
                content = text.substring(colonIndex + 2);
                // So sánh fromUser với currentUser để xác định tin nhắn của mình
                // Đảm bảo so sánh chính xác (case-sensitive)
                isMyMessage = fromUser.equals(currentUser);
            } else {
                // Fallback: hiển thị toàn bộ text (coi như tin nhắn của đối phương)
                isMyMessage = false;
            }
        }
        
        // CHỈ hiển thị tin nhắn nếu:
        // 1. Là tin nhắn của chính mình gửi đi (luôn hiển thị), HOẶC
        // 2. Đang chat với user gửi tin nhắn (currentSelectedUser != null && currentSelectedUser.equals(fromUser))
        if (!isMyMessage) {
            // Tin nhắn từ người khác - chỉ hiển thị nếu đang chat với họ
            if (currentSelectedUser == null || !currentSelectedUser.equals(fromUser)) {
                return; // Không hiển thị - chỉ đánh dấu unread (đã làm ở trên)
            }
        }
        
        // Hiển thị timestamp nếu cách nhau > 30 phút
        if (timestamp != null && shouldShowTimestamp(timestamp)) {
            showTimestamp(timestamp);
            lastDisplayedTimestamp = timestamp;
            lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
        }
        
        addMessage(content, isMyMessage, null, null, null, msgId);
    }
    
    // Thêm tin nhắn với file (từ server)
    public void appendFileMessage(String fromUser, String content, 
                                  String fileName, String fileType, String filePath) {
        appendFileMessage(fromUser, content, fileName, fileType, filePath, null, null);
    }
    
    public void appendFileMessage(String fromUser, String content, 
                                  String fileName, String fileType, String filePath,
                                  String timestamp, Integer msgId) {
        
        // --- [MỚI] Logic đánh dấu chưa đọc cho File DM ---
        String currentUser = chatClient.getCurrentUsername();
        if (fromUser != null && !fromUser.equals(currentUser)) {
            if (isGroupChat || !fromUser.equals(currentSelectedUser)) {
                unreadMap.put(fromUser, true);
                lstUsers.repaint();
            }
        }
        // ------------------------------------------------

        // CHỈ hiển thị nếu đang chat với user (DM), KHÔNG hiển thị nếu đang chat với group
        if (isGroupChat) {
            return; // Đang chat với group, không hiển thị DM file messages
        }
        
        // So sánh chính xác (case-sensitive) để xác định tin nhắn của mình
        // Trim để tránh whitespace issues
        String trimmedFromUser = fromUser != null ? fromUser.trim() : null;
        boolean isMyMessage = trimmedFromUser != null && trimmedFromUser.equals(currentUser);
        
        // CHỈ hiển thị tin nhắn nếu:
        // 1. Là tin nhắn của chính mình gửi đi (luôn hiển thị), HOẶC
        // 2. Đang chat với user gửi tin nhắn (currentSelectedUser != null && currentSelectedUser.equals(trimmedFromUser))
        if (!isMyMessage) {
            // Tin nhắn từ người khác - chỉ hiển thị nếu đang chat với họ
            if (currentSelectedUser == null || !currentSelectedUser.equals(trimmedFromUser)) {
                return; // Không hiển thị - chỉ đánh dấu unread (đã làm ở trên)
            }
        }
        
        String actualPath = filePath;
        
        // Kiểm tra file đã có local chưa (cả file của mình và người khác)
        if (filePath != null && filePath.startsWith("uploads/")) {
            String localPath = FileDownloader.getLocalPath(filePath, fileName);
            if (localPath == null) {
                // Chưa có, sẽ request download (đã được gọi trong ServerListener)
                // Tạm thời dùng server path để hiển thị placeholder
            } else {
                // Đã có local, dùng local path
                actualPath = localPath;
            }
        }
        
        // Hiển thị timestamp nếu cách nhau > 30 phút
        if (timestamp != null && shouldShowTimestamp(timestamp)) {
            showTimestamp(timestamp);
            lastDisplayedTimestamp = timestamp;
            lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
        }
        
        // Hiển thị file component (KHÔNG hiển thị content text)
        addMessage("", isMyMessage, fileName, fileType, actualPath, msgId);
    }
    
    // Cập nhật file path sau khi download xong
    public void updateFilePath(String serverPath, String localPath) {
        SwingUtilities.invokeLater(() -> {
            JPanel bubble = filePathToBubble.get(serverPath);
            if (bubble != null) {
                if (bubble instanceof ImageMessageBubble) {
                    ((ImageMessageBubble) bubble).updatePath(localPath);
                } else if (bubble instanceof FileMessageBubble) {
                    ((FileMessageBubble) bubble).updatePath(localPath);
                }
                
                // Xóa khỏi map sau khi update
                filePathToBubble.remove(serverPath);
                
                pnlMessages.revalidate();
                pnlMessages.repaint();
                
                // Scroll to bottom sau khi file được update
                SwingUtilities.invokeLater(() -> {
                    JScrollBar vertical = scrollChat.getVerticalScrollBar();
                    vertical.setValue(vertical.getMaximum());
                });
            } else {
                // Tìm trong tất cả components
                for (java.awt.Component comp : pnlMessages.getComponents()) {
                    if (comp instanceof JPanel) {
                        JPanel wrapper = (JPanel) comp;
                        for (java.awt.Component child : wrapper.getComponents()) {
                            if (child instanceof ImageMessageBubble) {
                                ImageMessageBubble imgBubble = (ImageMessageBubble) child;
                                // Update nếu path khớp (có thể là server path)
                                imgBubble.updatePath(localPath);
                                pnlMessages.revalidate();
                                pnlMessages.repaint();
                                return;
                            } else if (child instanceof FileMessageBubble) {
                                FileMessageBubble fileBubble = (FileMessageBubble) child;
                                fileBubble.updatePath(localPath);
                                pnlMessages.revalidate();
                                pnlMessages.repaint();
                                return;
                            }
                        }
                    }
                }
            }
        });
    }
    
    // Thêm một tin nhắn vào panel
    private void addMessage(String content, boolean isMyMessage) {
        addMessage(content, isMyMessage, null, null, null, null);
    }
    
    // Map để lưu serverPath -> bubble component
    private java.util.Map<String, JPanel> filePathToBubble = new java.util.HashMap<>();
    
    // Thêm tin nhắn với file
    private void addMessage(String content, boolean isMyMessage, 
                           String fileName, String fileType, String filePath) {
        addMessage(content, isMyMessage, fileName, fileType, filePath, null);
    }
    
    // Thêm tin nhắn với file và msgId
    private void addMessage(String content, boolean isMyMessage, 
                           String fileName, String fileType, String filePath, Integer msgId) {
        JPanel bubble;
        
        // Nếu có file, hiển thị component file/image thay vì text
        if (filePath != null && fileName != null && fileType != null) {
            if (isImageFile(fileType)) {
                // Hiển thị hình ảnh
                bubble = new ImageMessageBubble(filePath, isMyMessage, msgId, messageActionListener);
                // Lưu mapping nếu là server path (chưa download) để update sau
                if (filePath.startsWith("uploads/")) {
                    filePathToBubble.put(filePath, bubble);
                }
            } else {
                // Hiển thị file (icon + tên)
                bubble = new FileMessageBubble(fileName, fileType, isMyMessage, filePath, msgId, messageActionListener);
                // Lưu mapping nếu là server path (chưa download) để update sau
                if (filePath.startsWith("uploads/")) {
                    filePathToBubble.put(filePath, bubble);
                }
            }
        } else {
            // Hiển thị text thông thường (không có file)
            bubble = new MessageBubble(content, isMyMessage, msgId, messageActionListener);
        }
        
        // Tạo wrapper panel để căn chỉnh: tin nhắn của mình bên phải, đối phương bên trái
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        
        // Tạo container với hover buttons nếu có msgId
        if (msgId != null && messageActionListener != null) {
            JPanel messageContainer = new JPanel();
            messageContainer.setLayout(new BoxLayout(messageContainer, BoxLayout.X_AXIS));
            messageContainer.setOpaque(false);
            
            // Panel chứa buttons
            JPanel buttonPanel = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));
            buttonPanel.setOpaque(false);
            buttonPanel.setVisible(false);
            
            // Button Chuyển tiếp (hiện cho tất cả tin nhắn)
            JButton btnForward = createActionButton(">", "Chuyển tiếp", new Color(138, 43, 226));
            btnForward.addActionListener(e -> messageActionListener.onForwardMessage(msgId));
            buttonPanel.add(btnForward);
            
            // Button Thu hồi (chỉ cho tin nhắn của mình)
            if (isMyMessage) {
                JButton btnRecall = createActionButton("X", "Thu hồi", new Color(220, 53, 69));
                btnRecall.addActionListener(e -> messageActionListener.onRecallMessage(msgId));
                buttonPanel.add(btnRecall);
            }
            
            // Add bubble và buttons vào container
            if (isMyMessage) {
                // Tin nhắn của mình: buttons ở bên phải bubble
                messageContainer.add(Box.createHorizontalGlue());
                messageContainer.add(bubble);
                messageContainer.add(Box.createHorizontalStrut(5));
                messageContainer.add(buttonPanel);
            } else {
                // Tin nhắn đối phương: buttons ở bên phải bubble
                messageContainer.add(bubble);
                messageContainer.add(Box.createHorizontalStrut(5));
                messageContainer.add(buttonPanel);
                messageContainer.add(Box.createHorizontalGlue());
            }
            
            // Mouse listener để show/hide buttons
            java.awt.event.MouseAdapter hoverListener = new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    buttonPanel.setVisible(true);
                    messageContainer.revalidate();
                    messageContainer.repaint();
                }
                
                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    // Ẩn buttons khi rời khỏi container
                    java.awt.Point point = e.getPoint();
                    java.awt.Component source = (java.awt.Component) e.getSource();
                    
                    // Convert point to container coordinates
                    point = javax.swing.SwingUtilities.convertPoint(source, point, messageContainer);
                    
                    // Kiểm tra nếu mouse thực sự ra ngoài container
                    if (!messageContainer.contains(point)) {
                        buttonPanel.setVisible(false);
                        messageContainer.revalidate();
                        messageContainer.repaint();
                    }
                }
            };
            
            // Add listener cho bubble, buttonPanel và messageContainer
            bubble.addMouseListener(hoverListener);
            buttonPanel.addMouseListener(hoverListener);
            messageContainer.addMouseListener(hoverListener);
            
            wrapper.add(messageContainer, BorderLayout.CENTER);
        } else {
            // Không có msgId, chỉ add bubble thôi
            if (isMyMessage) {
                wrapper.add(bubble, BorderLayout.EAST);
            } else {
                wrapper.add(bubble, BorderLayout.WEST);
            }
        }
        
        pnlMessages.add(wrapper);
        pnlMessages.revalidate();
        pnlMessages.repaint();
        
        // Auto scroll to bottom
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollChat.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }
    
    // Hiển thị tin nhắn hệ thống
    private void showSystemMessage(String message) {
        JLabel systemLabel = new JLabel("<html><i>" + message + "</i></html>");
        systemLabel.setForeground(Color.GRAY);
        systemLabel.setHorizontalAlignment(SwingConstants.CENTER);
        systemLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(systemLabel, BorderLayout.CENTER);
        
        pnlMessages.add(wrapper);
        pnlMessages.revalidate();
        pnlMessages.repaint();
        
        SwingUtilities.invokeLater(() -> {
            JScrollBar vertical = scrollChat.getVerticalScrollBar();
            vertical.setValue(vertical.getMaximum());
        });
    }
    
    // Xóa tất cả tin nhắn
    private void clearMessages() {
        pnlMessages.removeAll();
        pnlMessages.revalidate();
        pnlMessages.repaint();
    }

    // Giữ lại để tương thích với code cũ (ONLINE_LIST)
    public void setOnlineUsers(String[] users) {
        // Không dùng nữa, dùng setAllUsersWithStatus thay thế
    }

    // Hiển thị tất cả users với indicator online/offline
    public void setAllUsersWithStatus(Map<String, Boolean> userStatusMap) {
        this.userStatusMap = userStatusMap;
        
        // Lưu lại selection hiện tại
        String savedSelection = lstUsers.getSelectedValue();
        
        userListModel.clear();
        
        String currentUser = chatClient.getCurrentUsername();
        for (Map.Entry<String, Boolean> entry : userStatusMap.entrySet()) {
            String username = entry.getKey();
            boolean isOnline = entry.getValue();
            
            // Không hiển thị chính mình
            if (username.equals(currentUser)) continue;
            
            // Format: "username [online]" hoặc "username [offline]"
            String displayText = username + " [" + (isOnline ? "online" : "offline") + "]";
            
            // Thêm indicator [blocked] nếu bị chặn
            if (blockedUsers.contains(username)) {
                displayText += " [blocked]";
            }
            
            userListModel.addElement(displayText);
        }
        
        // Yêu cầu groups list từ server
        chatClient.sendLine("GET_GROUPS");
        
        // Khôi phục selection nếu có
        if (savedSelection != null) {
            for (int i = 0; i < userListModel.getSize(); i++) {
                if (userListModel.getElementAt(i).equals(savedSelection)) {
                    lstUsers.setSelectedIndex(i);
                    break;
                }
            }
        }
    }

    // Load lịch sử chat
    public void loadChatHistory(String otherUser, List<String> messages) {
        // Chỉ load nếu:
        // 1. Đang chọn đúng user này
        // 2. Không phải group chat (đang ở chế độ DM)
        // 3. Request này là request mới nhất (tránh race condition khi chuyển nhanh)
        // 4. currentSelectedGroupId phải null (đảm bảo không đang chat với group)
        if (otherUser != null && otherUser.equals(currentSelectedUser) && 
            !isGroupChat && currentSelectedGroupId == null &&
            currentHistoryRequestId == historyRequestCounter) {
            // Messages đã được clear khi chuyển chat, không cần clear lại
            // Nhưng vẫn reset các state khác
            filePathToBubble.clear(); // Clear mapping
            lastDisplayedTimestamp = null; // Reset timestamp
            lastDisplayedTimestampMillis = null; // Reset timestamp milliseconds
            typingIndicatorLabel = null; // Reset typing indicator
            typingIndicatorWrapper = null; // Reset typing indicator wrapper
            
            String currentUser = chatClient.getCurrentUsername();
            for (String msg : messages) {
                // Parse MSG_ID từ format: "fromUser: content|MSG_ID|123|TIMESTAMP|timeStr"
                Integer msgId = null;
                if (msg.contains("|MSG_ID|")) {
                    int msgIdIndex = msg.indexOf("|MSG_ID|");
                    int nextPipeIndex = msg.indexOf("|", msgIdIndex + 8); // 8 = length of "|MSG_ID|"
                    if (nextPipeIndex > 0) {
                        try {
                            String msgIdStr = msg.substring(msgIdIndex + 8, nextPipeIndex);
                            msgId = Integer.parseInt(msgIdStr);
                            // Bỏ phần MSG_ID khỏi msg
                            msg = msg.substring(0, msgIdIndex) + msg.substring(nextPipeIndex);
                        } catch (NumberFormatException e) {
                            // Ignore
                        }
                    }
                }
                
                // Parse timestamp từ format: "fromUser: content|TIMESTAMP|timeStr"
                String timestamp = null;
                if (msg.contains("|TIMESTAMP|")) {
                    int timeIndex = msg.lastIndexOf("|TIMESTAMP|");
                    timestamp = msg.substring(timeIndex + 11); // 11 = length of "|TIMESTAMP|"
                    msg = msg.substring(0, timeIndex); // Bỏ phần timestamp
                }
                
                // Hiển thị timestamp nếu cách nhau > 30 phút
                if (timestamp != null && shouldShowTimestamp(timestamp)) {
                    showTimestamp(timestamp);
                    lastDisplayedTimestamp = timestamp;
                    lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
                }
                
                // Format: "fromUser: content" hoặc "fromUser: content|FILE|fileName|fileType|filePath"
                int colonIndex = msg.indexOf(": ");
                if (colonIndex > 0) {
                    String fromUser = msg.substring(0, colonIndex).trim(); // Trim để tránh whitespace
                    String rest = msg.substring(colonIndex + 2);
                    // So sánh chính xác (case-sensitive) để xác định tin nhắn của mình
                    boolean isMyMessage = fromUser.equals(currentUser);
                    
                    // Kiểm tra có file không
                    if (rest.contains("|FILE|")) {
                        String[] parts = rest.split("\\|", -1); // Split không giới hạn
                        if (parts.length >= 5) {
                            String content = parts[0];
                            String fileName = parts[2];
                            String fileType = parts[3];
                            String serverPath = parts[4]; // Lấy đầy đủ serverPath
                            
                            // Kiểm tra file đã có local chưa (cả file của mình và người khác)
                            String actualPath = serverPath;
                            if (serverPath != null && serverPath.startsWith("uploads/")) {
                                String localPath = FileDownloader.getLocalPath(serverPath, fileName);
                                if (localPath != null) {
                                    // Đã có local, dùng local path
                                    actualPath = localPath;
                                } else {
                                    // Chưa có local, request download (cả file của mình và người khác)
                                    // Hiển thị với server path trước (sẽ tự động download)
                                    requestFileDownload(serverPath, fileName);
                                }
                            }
                            
                            // Hiển thị message với file (KHÔNG hiển thị content text, chỉ hiển thị file component)
                            // Content text như "Đã gửi file: ..." sẽ không được hiển thị
                            addMessage("", isMyMessage, fileName, fileType, actualPath, msgId);
                        } else {
                            // Không đủ thông tin file, hiển thị như text thông thường
                            addMessage(rest, isMyMessage, null, null, null, msgId);
                        }
                    } else {
                        addMessage(rest, isMyMessage, null, null, null, msgId);
                    }
                }
            }
            
            // Auto scroll to bottom - đảm bảo scroll sau khi tất cả components đã được render
            pnlMessages.revalidate();
            pnlMessages.repaint();
            
            // Scroll ngay lập tức lần đầu
            SwingUtilities.invokeLater(() -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
            
            // Scroll lần 2 sau 200ms để chắc chắn (sau khi layout hoàn tất)
            javax.swing.Timer scrollTimer = new javax.swing.Timer(200, evt -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
            scrollTimer.setRepeats(false);
            scrollTimer.start();
        }
    }
    
    // Request download file (dùng cho lịch sử)
    private void requestFileDownload(String serverPath, String fileName) {
        // Gửi request download file
        chatClient.sendLine("GET_FILE|" + serverPath);
    }

    // Lấy username từ display text (bỏ phần indicator)
    private String extractUsername(String displayText) {
        // Format: "username [online]" hoặc "username [offline]"
        int bracketIndex = displayText.indexOf(" [");
        if (bracketIndex > 0) {
            return displayText.substring(0, bracketIndex);
        }
        return displayText;
    }
    
    // Extract group name từ display text
    // Format: "[👥] Deadline" hoặc "[👥] Deadline [admin]"
    private String extractGroupName(String displayText) {
        if (displayText == null || !displayText.contains("[👥]")) {
            return null;
        }
        
        // Bỏ "[👥] " prefix
        String groupName = displayText.replaceFirst("\\[👥\\]\\s*", "");
        
        // Bỏ "[admin]" suffix nếu có
        groupName = groupName.replaceFirst("\\s*\\[admin\\]$", "");
        
        return groupName.trim();
    }
    
    // ==== Xử lý đính kèm file ====
    
    private void onAttachClicked(ActionEvent e) {
        // Kiểm tra xem đang chat với group hay user
        if (isGroupChat && currentSelectedGroupId != null) {
            // Gửi file trong group
            JFileChooser fileChooser = new JFileChooser();
            
            FileNameExtensionFilter filter = new FileNameExtensionFilter(
                "Files (Projects, Documents, Images)", 
                "java", "jar", "zip", "rar", "doc", "docx", "pdf", 
                "txt", "jpg", "jpeg", "png"
            );
            fileChooser.setFileFilter(filter);
            fileChooser.setMultiSelectionEnabled(false);
            
            int result = fileChooser.showOpenDialog(this);
            if (result == JFileChooser.APPROVE_OPTION) {
                File selectedFile = fileChooser.getSelectedFile();
                handleGroupFileSelection(selectedFile, currentSelectedGroupId);
            }
            return;
        }
        
        // Gửi file trong DM
        String selected = lstUsers.getSelectedValue();
        if (selected == null || selected.isEmpty() || selected.contains("[👥]")) {
            showSystemMessage("Hãy chọn 1 user bên trái để gửi file.");
            return;
        }
        
        // Mở file chooser
        JFileChooser fileChooser = new JFileChooser();
        
        // Filter các loại file được phép
        FileNameExtensionFilter filter = new FileNameExtensionFilter(
            "Files (Projects, Documents, Images)", 
            "java", "jar", "zip", "rar", "doc", "docx", "pdf", 
            "txt", "jpg", "jpeg", "png"
        );
        fileChooser.setFileFilter(filter);
        fileChooser.setMultiSelectionEnabled(false);
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            handleFileSelection(selectedFile);
        }
    }
    
    private void handleFileSelection(File file) {
        // Kiểm tra kích thước file (100MB)
        long fileSize = file.length();
        long maxSize = 100 * 1024 * 1024; // 100MB
        
        if (fileSize > maxSize) {
            JOptionPane.showMessageDialog(this, 
                "File quá lớn! Tối đa 100MB", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (fileSize == 0) {
            JOptionPane.showMessageDialog(this, 
                "File rỗng!", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Hiển thị thông báo đang gửi
        String fileName = file.getName();
        String fileType = getFileType(fileName);
        boolean isImage = isImageFile(fileType);
        
        // Gửi file lên server (chunked base64)
        sendFileToServer(file, fileName, fileType, isImage);
    }
    
    private String getFileType(String fileName) {
        String extension = "";
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot > 0 && lastDot < fileName.length() - 1) {
            extension = fileName.substring(lastDot + 1).toLowerCase();
        }
        
        // Map extension to MIME type
        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "pdf":
                return "application/pdf";
            case "doc":
                return "application/msword";
            case "docx":
                return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "txt":
                return "text/plain";
            case "java":
                return "text/x-java-source";
            case "jar":
                return "application/java-archive";
            case "zip":
                return "application/zip";
            case "rar":
                return "application/x-rar-compressed";
            default:
                return "application/octet-stream";
        }
    }
    
    private boolean isImageFile(String fileType) {
        if (fileType == null) return false;
        return fileType.startsWith("image/");
    }
    
    // Helper method tạo ImageIcon từ Unicode symbol (cho search buttons)
    private ImageIcon createUnicodeIcon(String symbol, int size) {
        try {
            BufferedImage image = new BufferedImage(
                size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            
            // Bật anti-aliasing
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                             RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            
            // Thử các font hỗ trợ Unicode symbols
            Font symbolFont = null;
            String[] fontNames = {"Arial Unicode MS", "Segoe UI Symbol", "Lucida Sans Unicode", "Arial"};
            for (String fontName : fontNames) {
                Font testFont = new Font(fontName, Font.BOLD, size - 2);
                if (testFont.canDisplayUpTo(symbol) == -1) {
                    symbolFont = testFont;
                    break;
                }
            }
            
            if (symbolFont != null) {
                g.setFont(symbolFont);
                g.setColor(Color.BLACK);
                // Căn giữa
                java.awt.FontMetrics fm = g.getFontMetrics();
                int x = (size - fm.stringWidth(symbol)) / 2;
                int y = (size - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(symbol, x, y);
            } else {
                // Fallback: vẽ text với font mặc định
                g.setFont(new Font("Arial", Font.BOLD, size - 2));
                g.setColor(Color.BLACK);
                java.awt.FontMetrics fm = g.getFontMetrics();
                int x = (size - fm.stringWidth(symbol)) / 2;
                int y = (size - fm.getHeight()) / 2 + fm.getAscent();
                g.drawString(symbol, x, y);
            }
            
            g.dispose();
            return new ImageIcon(image);
        } catch (Exception e) {
            return null;
        }
    }
    
    // ==== Xử lý Emoji Picker ====
    
    // Helper method tạo ImageIcon từ emoji text (cho button chính)
    private ImageIcon createEmojiIcon(String emoji, int size) {
        try {
            BufferedImage image = new BufferedImage(
                size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            
            // Bật anti-aliasing
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                             RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            
            // Thử các font emoji
            Font emojiFont = null;
            String[] fontNames = {"Segoe UI Emoji", "Apple Color Emoji", "Noto Color Emoji"};
            for (String fontName : fontNames) {
                Font testFont = new Font(fontName, Font.PLAIN, size - 4);
                if (testFont.canDisplayUpTo(emoji) == -1) {
                    emojiFont = testFont;
                    break;
                }
            }
            
            if (emojiFont != null) {
                g.setFont(emojiFont);
                // SET MÀU ĐEN cho emoji
                g.setColor(Color.BLACK);
                // Căn giữa
                java.awt.FontMetrics fm = g.getFontMetrics();
                int x = (size - fm.stringWidth(emoji)) / 2;
                int y = ((size - fm.getHeight()) / 2) + fm.getAscent();
                g.drawString(emoji, Math.max(0, x), y);
                g.dispose();
                return new ImageIcon(image);
            }
            
            g.dispose();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }
    
    // Helper method tạo ImageIcon từ emoji text (cho dialog emoji)
    private ImageIcon createEmojiButtonIcon(String emoji, int size) {
        try {
            BufferedImage image = new BufferedImage(
                size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            
            // Bật anti-aliasing cho hiển thị mượt mà hơn
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                             RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                             RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_RENDERING,
                             RenderingHints.VALUE_RENDER_QUALITY);
            
            // Vẽ background trắng để emoji đen hiển thị rõ
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, size, size);
            
            // Thử các font emoji theo thứ tự ưu tiên
            Font emojiFont = null;
            String[] fontNames = {"Segoe UI Emoji", "Apple Color Emoji", "Noto Color Emoji", "Android Emoji"};
            for (String fontName : fontNames) {
                Font testFont = new Font(fontName, Font.PLAIN, size - 6);
                // Kiểm tra font có thể hiển thị emoji không
                if (testFont.canDisplayUpTo(emoji) == -1) {
                    emojiFont = testFont;
                    break;
                }
            }
            
            if (emojiFont != null) {
                g.setFont(emojiFont);
                // SET MÀU ĐEN cho emoji
                g.setColor(Color.BLACK);
                // Căn giữa emoji trong icon
                java.awt.FontMetrics fm = g.getFontMetrics();
                int x = (size - fm.stringWidth(emoji)) / 2;
                int y = ((size - fm.getHeight()) / 2) + fm.getAscent();
                g.drawString(emoji, Math.max(0, x), y);
                g.dispose();
                return new ImageIcon(image);
            }
            
            g.dispose();
        } catch (Exception ex) {
            // Silent fail - sẽ dùng text fallback
        }
        return null;
    }
    
    // Helper method kiểm tra font hỗ trợ emoji
    private boolean isEmojiFontAvailable() {
        String[] fontNames = java.awt.GraphicsEnvironment
                .getLocalGraphicsEnvironment()
                .getAvailableFontFamilyNames();
        
        for (String fontName : fontNames) {
            if (fontName.equals("Segoe UI Emoji") || 
                fontName.equals("Apple Color Emoji") || 
                fontName.equals("Noto Color Emoji")) {
                return true;
            }
        }
        return false;
    }
    
    private void onEmojiClicked(ActionEvent e) {
        // Danh sách emoji phân theo nhóm với fallback text
        String[][] emojiData = {
            // Mặt cười - Smileys
            {"😊", ":)"}, {"😂", "XD"}, {"😍", ":D"}, {"🥰", ":*"}, {"😘", ":-*"}, {"😎", "B)"}, {"🤗", "(:"}, {"😇", "O:)"},
            {"🙂", ":)"}, {"😉", ";)"}, {"😆", "^_^"}, {"😁", ":D"}, {"😄", ":D"}, {"😃", ":D"}, {"😀", ":D"}, {"🤣", "LOL"},
            
            // Cảm xúc - Emotions
            {"🤔", "??"}, {"😐", ":|"}, {"😑", "-_-"}, {"😶", "..."}, {"🙄", "-.-"}, {"😏", ":]"}, {"😒", "=_="}, {"😌", "^^"},
            {"😔", ":("}, {"😢", ":'("}, {"😭", "T_T"}, {"😞", "):"},{"😓", ":')"}, {"😰", "D:"}, {"😨", "O_O"}, {"😱", "!!!"},
            
            // Cảm xúc mạnh - Strong emotions  
            {"😡", ">:("}, {"😠", ">:("}, {"🤬", "#$%"}, {"😤", "hmph"}, {"😈", ">:)"}, {"👿", ">:]"}, {"💀", "x_x"}, {"☠️", "X_X"},
            
            // Tình yêu & Trái tim - Love & Hearts
            {"❤️", "<3"}, {"💕", "<3"}, {"💖", "<3"}, {"💗", "<3"}, {"💓", "<3"}, {"💞", "<3"}, {"💘", "<3"}, {"💝", "<3"},
            {"💌", "<3"}, {"💟", "<3"}, {"❣️", "<3"}, {"💔", "</3"}, {"🧡", "<3"}, {"💛", "<3"}, {"💚", "<3"}, {"💙", "<3"},
            
            // Cử chỉ - Gestures
            {"👍", "+1"}, {"👎", "-1"}, {"👌", "OK"}, {"✌️", "V"}, {"🤞", "X"}, {"🤟", "\\m/"}, {"🤘", "\\m/"}, {"👏", "!!"},
            {"🙌", "!!"}, {"👐", "()"}, {"🤲", "()"}, {"🙏", "^^"}, {"✋", "Hi"}, {"🤚", "Hi"}, {"👋", "Hi"}, {"🤙", "~"},
            
            // Cử chỉ tay - Hand gestures
            {"💪", "!"}, {"🦾", "!"}, {"✍️", "~"}, {"🤳", "[]"}, {"💅", "~"}, {"🦵", "|"}, {"🦶", "v"}, {"👂", "C"},
            
            // Mặt đặc biệt - Special faces
            {"🤐", ":-X"}, {"🤢", "X_X"}, {"🤮", "X_X"}, {"🤧", "*A*"}, {"😷", ":-#"}, {"🤒", ":-#"}, {"🤕", ":-#"}, {"🥴", "@_@"},
            
            // Động vật - Animals
            {"🐶", "dog"}, {"🐱", "cat"}, {"🐭", "rat"}, {"🐹", "ham"}, {"🐰", "bun"}, {"🦊", "fox"}, {"🐻", "bear"}, {"🐼", "pan"},
            {"🐨", "koa"}, {"🐯", "tig"}, {"🦁", "lion"}, {"🐮", "cow"}, {"🐷", "pig"}, {"🐸", "frog"}, {"🐵", "monk"}, {"🐔", "chic"},
            
            // Biểu tượng - Symbols
            {"🎉", "!!!"}, {"🎊", "!!!"}, {"🎈", "o"}, {"🎁", "[]"}, {"🏆", "cup"}, {"🎯", "o"}, {"🎲", "[]"}, {"🎮", "[]"},
            {"🎸", "/"}, {"🎵", "♪"}, {"🎶", "♫"}, {"🎤", "|"}, {"🎧", "=_="}, {"🎬", "[]"}, {"🎨", "~"}, {"🎭", "8)"},
            
            // Thiên nhiên - Nature
            {"🌟", "*"}, {"⭐", "*"}, {"✨", "*"}, {"💫", "*"}, {"⚡", "/"}, {"☀️", "O"}, {"🌙", "C"}, {"🌈", "~"},
            {"🌸", "@"}, {"🌺", "@"}, {"🌻", "@"}, {"🌷", "I"}, {"🌹", "@"}, {"🍀", "&"}, {"🌿", "Y"}, {"🍃", "~"},
            
            // Thức ăn - Food
            {"🍕", "o"}, {"🍔", "="}, {"🍟", "||"}, {"🌭", "="}, {"🍿", "o"}, {"🧃", "U"}, {"🥤", "U"}, {"☕", "c"},
            {"🍰", "^"}, {"🎂", "^"}, {"🍪", "o"}, {"🍩", "o"}, {"🍦", "v"}, {"🍨", "v"}, {"🍧", "v"}, {"🥧", "o"},
            
            // Đồ vật - Objects  
            {"📱", "[]"}, {"💻", "PC"}, {"⌨️", "[]"}, {"🖱️", "o"}, {"🖥️", "[]"}, {"📷", "[]"}, {"📹", "[]"}, {"🎥", "[]"},
            {"📞", "C"}, {"☎️", "C"}, {"📺", "[]"}, {"📻", "[]"}, {"⏰", "o"}, {"⏱️", "o"}, {"⏲️", "o"}, {"🕰️", "o"},
            
            // Giao thông - Transport
            {"🚗", "[]"}, {"🚕", "[]"}, {"🚙", "[]"}, {"🚌", "[]"}, {"🚎", "[]"}, {"🏎️", "[]"}, {"🚓", "[]"}, {"🚑", "[]"},
            {"✈️", ">"}, {"🚀", "^"}, {"🚁", "^"}, {"⛵", ">"}, {"🚢", "[]"}, {"🚂", "[]"}, {"🚆", "[]"}, {"🚇", "[]"},
            
            // Công việc - Work & Study
            {"📝", "~"}, {"📄", "[]"}, {"📃", "[]"}, {"📋", "[]"}, {"📊", "[]"}, {"📈", "/"}, {"📉", "\\"}, {"🗂️", "[]"},
            {"📚", "||"}, {"📖", "[]"}, {"📕", "[]"}, {"📗", "[]"}, {"📘", "[]"}, {"📙", "[]"}, {"📓", "[]"}, {"📔", "[]"},
            
            // Các ký hiệu - Misc Symbols
            {"💯", "100"}, {"💢", "!!"}, {"💬", "..."}, {"💭", "..."}, {"🗨️", "..."}, {"🗯️", "!!!"}, {"💤", "zzz"}, {"💥", "*"},
            {"✔️", "v"}, {"✅", "v"}, {"❌", "X"}, {"❎", "X"}, {"⭕", "O"}, {"🔴", "o"}, {"🔵", "o"}, {"🟢", "o"}
        };
        
        // Tạo panel chính với BoxLayout để sắp xếp theo dòng
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Thử lấy font hỗ trợ emoji
        Font emojiFont = null;
        String[] fontNames = {"Segoe UI Emoji", "Apple Color Emoji", "Noto Color Emoji", "Dialog"};
        for (String fontName : fontNames) {
            Font testFont = new Font(fontName, Font.PLAIN, 20);
            if (testFont.getFamily().equals(fontName) || fontName.equals("Dialog")) {
                emojiFont = testFont;
                break;
            }
        }
        
        // Tạo grid panel để chứa các button
        JPanel emojiPanel = new JPanel(new GridLayout(0, 8, 3, 3)); // 8 cột, tự động tính số dòng
        
        for (String[] emojiPair : emojiData) {
            String emoji = emojiPair[0];
            String fallback = emojiPair[1];
            
            //Tạo ImageIcon từ emoji để hiển thị màu
            ImageIcon emojiIcon = createEmojiButtonIcon(emoji, 32);
            JButton emojiBtn;
            
            if (emojiIcon != null) {
                // Dùng icon nếu có thể render
                emojiBtn = new JButton(emojiIcon);
            } else {
                // Nếu không thể render icon, dùng text
                emojiBtn = new JButton(emoji);
                if (emojiFont != null) {
                    emojiBtn.setFont(emojiFont);
                } else {
                    emojiBtn.setText(fallback);
                    emojiBtn.setFont(new Font("Arial", Font.BOLD, 12));
                }
            }
            
            emojiBtn.setPreferredSize(new Dimension(45, 45));
            emojiBtn.setMinimumSize(new Dimension(45, 45));
            emojiBtn.setMaximumSize(new Dimension(45, 45));
            emojiBtn.setFocusPainted(false);
            emojiBtn.setMargin(new java.awt.Insets(2, 2, 2, 2));
            emojiBtn.setContentAreaFilled(true);
            emojiBtn.setBorderPainted(true);
            // Set background trắng để emoji đen hiển thị rõ
            emojiBtn.setBackground(Color.WHITE);
            emojiBtn.setOpaque(true);
            
            // Lưu emoji gốc để chèn vào text
            final String emojiToInsert = emoji;
            emojiBtn.addActionListener(ev -> {
                // Chèn emoji vào vị trí cursor
                int caretPos = txtMessage.getCaretPosition();
                String text = txtMessage.getText();
                String newText = text.substring(0, caretPos) + emojiToInsert + text.substring(caretPos);
                txtMessage.setText(newText);
                txtMessage.setCaretPosition(caretPos + emojiToInsert.length());
                txtMessage.requestFocus();
            });
            emojiPanel.add(emojiBtn);
        }
        
        mainPanel.add(emojiPanel);
        
        // Thêm JScrollPane để có thể cuộn
        JScrollPane scrollPane = new JScrollPane(mainPanel);
        scrollPane.setPreferredSize(new Dimension(420, 400)); // Kích thước cố định
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        
        // Hiển thị trong dialog
        JDialog emojiDialog = new JDialog(this, "Chọn Emoji", false);
        emojiDialog.add(scrollPane);
        emojiDialog.pack();
        
        // Tính toán vị trí để dialog xuất hiện PHÍA TRÊN input field (không che)
        java.awt.Point inputLocationOnScreen = txtMessage.getLocationOnScreen();
        java.awt.Point parentLocationOnScreen = this.getLocationOnScreen();
        java.awt.Dimension dialogSize = emojiDialog.getSize();
        java.awt.Dimension inputSize = txtMessage.getSize();
        
        // Chuyển đổi tọa độ từ screen coordinates sang relative to parent window
        int inputX = inputLocationOnScreen.x - parentLocationOnScreen.x;
        int inputY = inputLocationOnScreen.y - parentLocationOnScreen.y;
        
        // Đặt dialog ở vị trí: phía trên input field, căn trái với input field
        int x = inputX;
        int y = inputY - dialogSize.height - 5; // 5px khoảng cách
        
        // Nếu dialog vượt quá màn hình phía trên, đặt ở vị trí khác
        if (y < 0) {
            // Đặt ở phía trên bên phải của input field
            x = inputX + inputSize.width - dialogSize.width;
            y = inputY - dialogSize.height - 5;
            
            // Nếu vẫn vượt quá, đặt ở phía dưới bên phải (không che input field)
            if (y < 0) {
                x = inputX + inputSize.width - dialogSize.width;
                y = inputY + inputSize.height + 5;
            }
        }
        
        emojiDialog.setLocation(x, y);
        emojiDialog.setVisible(true);
    }
    
    private void sendFileToServer(File file, String fileName, String fileType, boolean isImage) {
        try {
            String toUser = extractUsername(lstUsers.getSelectedValue());
            
            // Kiểm tra nếu đã chặn user này
            if (blockedUsers.contains(toUser)) {
                Object[] options = {"Gỡ chặn", "Huỷ"};
                int choice = JOptionPane.showOptionDialog(
                    this,
                    "Bạn đã chặn đối phương. Bạn có muốn gỡ chặn để gửi file?",
                    "Thông báo",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE,
                    null,
                    options,
                    options[1]
                );
                
                if (choice == 0) { // Gỡ chặn
                    chatClient.sendLine("UNBLOCK_USER|" + toUser);
                    // Đợi server xác nhận unblock, sau đó user có thể gửi lại
                    return;
                } else { // Huỷ
                    return; // Không làm gì
                }
            }
            
            // Đọc file và encode base64
            byte[] fileData = Files.readAllBytes(file.toPath());
            String base64Data = Base64.getEncoder().encodeToString(fileData);
            
            // Chia thành chunks (1MB mỗi chunk)
            int chunkSize = 1024 * 1024; // 1MB
            int totalChunks = (int) Math.ceil((double) base64Data.length() / chunkSize);
            
            // Gửi thông tin file trước
            chatClient.sendLine("SEND_FILE_START|" + toUser + "|" + fileName + 
                              "|" + file.length() + "|" + fileType + "|" + totalChunks);
            
            // Gửi từng chunk (mã hóa nếu bật encryption)
            for (int i = 0; i < totalChunks; i++) {
                int start = i * chunkSize;
                int end = Math.min(start + chunkSize, base64Data.length());
                String chunk = base64Data.substring(start, end);
                
                // Mã hóa chunk nếu bật encryption
                String encryptedChunk = chatClient.encryptFileChunkIfNeeded(chunk);
                if (encryptedChunk == null) {
                    JOptionPane.showMessageDialog(this, 
                        "Lỗi mã hóa file chunk " + i + ". File không được gửi.", 
                        "Lỗi", 
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                chatClient.sendLine("SEND_FILE_CHUNK|" + toUser + "|" + i + "|" + encryptedChunk);
                
                // Delay nhỏ để tránh overwhelm server
                Thread.sleep(10);
            }
            
            // Gửi signal kết thúc
            chatClient.sendLine("SEND_FILE_END|" + toUser);
            
            // Hiển thị thông báo
            String message = isImage ? "Đã gửi hình ảnh: " + fileName : "Đã gửi file: " + fileName;
            showSystemMessage(message);
            
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Lỗi khi gửi file: " + ex.getMessage(), 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
    
    // Xử lý gửi file trong group
    private void handleGroupFileSelection(File file, int groupId) {
        // Kiểm tra kích thước file (100MB)
        long fileSize = file.length();
        long maxSize = 100 * 1024 * 1024; // 100MB
        
        if (fileSize > maxSize) {
            JOptionPane.showMessageDialog(this, 
                "File quá lớn! Tối đa 100MB", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (fileSize == 0) {
            JOptionPane.showMessageDialog(this, 
                "File rỗng!", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Hiển thị thông báo đang gửi
        String fileName = file.getName();
        String fileType = getFileType(fileName);
        boolean isImage = isImageFile(fileType);
        
        // Gửi file lên server (chunked base64)
        sendGroupFileToServer(file, fileName, fileType, isImage, groupId);
    }
    
    private void sendGroupFileToServer(File file, String fileName, String fileType, boolean isImage, int groupId) {
        try {
            // Đọc file và encode base64
            byte[] fileData = Files.readAllBytes(file.toPath());
            String base64Data = Base64.getEncoder().encodeToString(fileData);
            
            // Chia thành chunks (1MB mỗi chunk)
            int chunkSize = 1024 * 1024; // 1MB
            int totalChunks = (int) Math.ceil((double) base64Data.length() / chunkSize);
            
            // Gửi thông tin file trước (format: SEND_GROUP_FILE_START|groupId|fileName|fileSize|fileType|totalChunks)
            chatClient.sendLine("SEND_GROUP_FILE_START|" + groupId + "|" + fileName + 
                              "|" + file.length() + "|" + fileType + "|" + totalChunks);
            
            // Gửi từng chunk (mã hóa nếu bật encryption)
            // Format: SEND_GROUP_FILE_CHUNK|groupId|chunkIndex|chunk
            for (int i = 0; i < totalChunks; i++) {
                int start = i * chunkSize;
                int end = Math.min(start + chunkSize, base64Data.length());
                String chunk = base64Data.substring(start, end);
                
                // Mã hóa chunk nếu bật encryption
                String encryptedChunk = chatClient.encryptFileChunkIfNeeded(chunk);
                if (encryptedChunk == null) {
                    JOptionPane.showMessageDialog(this, 
                        "Lỗi mã hóa file chunk " + i + ". File không được gửi.", 
                        "Lỗi", 
                        JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                chatClient.sendLine("SEND_GROUP_FILE_CHUNK|" + groupId + "|" + i + "|" + encryptedChunk);
                
                // Delay nhỏ để tránh overwhelm server
                Thread.sleep(10);
            }
            
            // Gửi signal kết thúc (format: SEND_GROUP_FILE_END|groupId)
            chatClient.sendLine("SEND_GROUP_FILE_END|" + groupId);
            
            // Hiển thị thông báo
            String message = isImage ? "Đã gửi hình ảnh: " + fileName : "Đã gửi file: " + fileName;
            showSystemMessage(message);
            
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Lỗi khi gửi file: " + ex.getMessage(), 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
        }
    }
    
    // ==== Xử lý Typing Indicator ====
    // (Methods đã được di chuyển xuống phần GROUP CHAT METHODS để support cả DM và Group)
    
    // ==== Xử lý Timestamp Display ====
    
    // Helper method để parse timestamp từ format "HH:mm E" (ví dụ "15:00 T5")
    // Trả về milliseconds của timestamp đó (tính từ 00:00 của ngày hiện tại)
    private Long parseTimestampToMillis(String timeStr) {
        if (timeStr == null || timeStr.isEmpty()) return null;
        
        try {
            // Format: "HH:mm E" (ví dụ: "15:00 T5")
            String[] parts = timeStr.split(" ");
            if (parts.length < 2) return null;
            
            String timePart = parts[0]; // "15:00"
            String[] timeComponents = timePart.split(":");
            if (timeComponents.length < 2) return null;
            
            int hour = Integer.parseInt(timeComponents[0]);
            int minute = Integer.parseInt(timeComponents[1]);
            
            // Tính milliseconds từ 00:00 của ngày hiện tại
            // Đơn giản hóa: chỉ tính số phút từ 00:00
            long minutesFromMidnight = hour * 60 + minute;
            return minutesFromMidnight * 60 * 1000; // Convert to milliseconds
        } catch (Exception ex) {
            return null;
        }
    }
    
    // Kiểm tra xem có nên hiển thị timestamp không (cách nhau > 30 phút)
    private boolean shouldShowTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isEmpty()) return false;
        
        // Nếu chưa có timestamp nào được hiển thị, hiển thị luôn (tin nhắn đầu tiên)
        if (lastDisplayedTimestampMillis == null) {
            return true;
        }
        
        // Parse timestamp hiện tại
        Long currentTimestampMillis = parseTimestampToMillis(timestamp);
        if (currentTimestampMillis == null) return false;
        
        // Tính khoảng cách thời gian (milliseconds)
        long diffMillis = currentTimestampMillis - lastDisplayedTimestampMillis;
        
        // Xử lý trường hợp qua ngày (ví dụ: 23:30 -> 00:15)
        // Nếu timestamp hiện tại < timestamp trước, có thể là ngày hôm sau
        if (diffMillis < 0) {
            // Tính từ timestamp trước đến 24:00, rồi từ 00:00 đến timestamp hiện tại
            long minutesInDay = 24 * 60;
            long minutesFromMidnight = currentTimestampMillis / (60 * 1000);
            long minutesToMidnight = (minutesInDay * 60 * 1000) - lastDisplayedTimestampMillis;
            diffMillis = minutesToMidnight + (minutesFromMidnight * 60 * 1000);
        }
        
        // 30 phút = 30 * 60 * 1000 = 1800000 milliseconds
        long thirtyMinutesMillis = 30 * 60 * 1000;
        
        // Chỉ hiển thị nếu cách nhau > 30 phút
        return diffMillis > thirtyMinutesMillis;
    }
    
    private void showTimestamp(String timeStr) {
        JLabel timeLabel = new JLabel(timeStr);
        timeLabel.setForeground(Color.GRAY);
        timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        timeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        timeLabel.setBorder(BorderFactory.createEmptyBorder(8, 10, 3, 10));
        
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(timeLabel, BorderLayout.CENTER);
        
        pnlMessages.add(wrapper);
        pnlMessages.revalidate();
        pnlMessages.repaint();
    }
    
    // Tạo action button cho hover
    private JButton createActionButton(String text, String tooltip, Color bgColor) {
        JButton btn = new JButton(text);
        btn.setPreferredSize(new Dimension(30, 30));
        btn.setMinimumSize(new Dimension(30, 30));
        btn.setMaximumSize(new Dimension(30, 30));
        btn.setFont(new Font("Arial", Font.BOLD, 16));
        btn.setBackground(bgColor);
        btn.setForeground(Color.WHITE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(true);
        btn.setOpaque(true);
        btn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        btn.setToolTipText(tooltip);
        btn.setMargin(new java.awt.Insets(0, 0, 0, 0));
        
        // Hover effect
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            Color originalColor = bgColor;
            
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                btn.setBackground(originalColor.brighter());
            }
            
            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                btn.setBackground(originalColor);
            }
        });
        
        return btn;
    }
    
    // Hiển thị dialog chọn user để forward message (DM)
    private void showForwardDialog(int msgId) {
        String currentUser = chatClient.getCurrentUsername();
        java.util.List<String> availableUsers = new java.util.ArrayList<>();
        
        // Lấy danh sách users (trừ current user và groups)
        for (int i = 0; i < userListModel.getSize(); i++) {
            String userEntry = userListModel.getElementAt(i);
            if (userEntry.contains("[👥]")) continue; // Bỏ qua groups
            
            String username = extractUsername(userEntry);
            if (!username.equals(currentUser)) {
                availableUsers.add(username);
            }
        }
        
        if (availableUsers.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Không có user nào để chuyển tiếp", 
                "Thông báo", 
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Tạo dialog chọn user
        String selectedUser = (String) JOptionPane.showInputDialog(
            this,
            "Chọn user để chuyển tiếp:",
            "Chuyển tiếp tin nhắn",
            JOptionPane.QUESTION_MESSAGE,
            null,
            availableUsers.toArray(),
            availableUsers.get(0)
        );
        
        if (selectedUser != null) {
            // Gửi command FORWARD_MESSAGE
            chatClient.sendLine("FORWARD_MESSAGE|" + msgId + "|" + selectedUser);
            JOptionPane.showMessageDialog(this, 
                "Đã chuyển tiếp tin nhắn đến " + selectedUser, 
                "Thành công", 
                JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    // Hiển thị dialog chọn user/group để forward group message
    private void showForwardGroupDialog(int msgId) {
        String currentUser = chatClient.getCurrentUsername();
        java.util.List<String> availableTargets = new java.util.ArrayList<>();
        java.util.List<String> targetTypes = new java.util.ArrayList<>(); // "USER" hoặc "GROUP"
        
        // Lấy danh sách users (trừ current user)
        for (int i = 0; i < userListModel.getSize(); i++) {
            String userEntry = userListModel.getElementAt(i);
            if (userEntry.contains("[👥]")) {
                // Là group - bỏ qua group hiện tại
                String groupName = extractGroupName(userEntry);
                Integer groupId = groupNameToIdMap.get(groupName);
                if (groupId != null && !groupId.equals(currentSelectedGroupId)) {
                    availableTargets.add("[👥] " + groupName);
                    targetTypes.add("GROUP");
                }
            } else {
                // Là user
                String username = extractUsername(userEntry);
                if (!username.equals(currentUser)) {
                    availableTargets.add(username);
                    targetTypes.add("USER");
                }
            }
        }
        
        if (availableTargets.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Không có user hoặc group nào để chuyển tiếp", 
                "Thông báo", 
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Tạo dialog chọn target
        String selectedTarget = (String) JOptionPane.showInputDialog(
            this,
            "Chọn user hoặc group để chuyển tiếp:",
            "Chuyển tiếp tin nhắn",
            JOptionPane.QUESTION_MESSAGE,
            null,
            availableTargets.toArray(),
            availableTargets.get(0)
        );
        
        if (selectedTarget != null) {
            // Tìm index của selected target
            int index = availableTargets.indexOf(selectedTarget);
            if (index >= 0 && index < targetTypes.size()) {
                String targetType = targetTypes.get(index);
                
                if ("GROUP".equals(targetType)) {
                    // Forward đến group khác
                    String groupName = selectedTarget.replaceFirst("\\[👥\\]\\s*", "");
                    Integer targetGroupId = groupNameToIdMap.get(groupName);
                    if (targetGroupId != null) {
                        chatClient.sendLine("FORWARD_GROUP_MESSAGE|" + msgId + "|" + targetGroupId + "|GROUP");
                        JOptionPane.showMessageDialog(this, 
                            "Đã chuyển tiếp tin nhắn đến nhóm " + groupName, 
                            "Thành công", 
                            JOptionPane.INFORMATION_MESSAGE);
                    }
                } else {
                    // Forward đến user (DM)
                    String username = selectedTarget;
                    chatClient.sendLine("FORWARD_GROUP_MESSAGE|" + msgId + "|" + username + "|USER");
                    JOptionPane.showMessageDialog(this, 
                        "Đã chuyển tiếp tin nhắn đến " + username, 
                        "Thành công", 
                        JOptionPane.INFORMATION_MESSAGE);
                }
            }
        }
    }
    
    // Xóa message khỏi UI khi bị thu hồi
    public void removeMessage(int msgId) {
        for (java.awt.Component comp : pnlMessages.getComponents()) {
            if (comp instanceof JPanel) {
                JPanel wrapper = (JPanel) comp;
                
                // Check xem wrapper có chứa bubble với msgId này không
                if (hasBubbleWithMsgId(wrapper, msgId)) {
                    pnlMessages.remove(wrapper);
                    pnlMessages.revalidate();
                    pnlMessages.repaint();
                    return;
                }
            }
        }
    }
    
    // Helper: duyệt đệ quy để tìm bubble với msgId
    private boolean hasBubbleWithMsgId(java.awt.Container container, int msgId) {
        for (java.awt.Component child : container.getComponents()) {
            Integer childMsgId = null;
            
            // Check nếu child là bubble
            if (child instanceof MessageBubble) {
                childMsgId = ((MessageBubble) child).getMessageId();
            } else if (child instanceof ImageMessageBubble) {
                childMsgId = ((ImageMessageBubble) child).getMessageId();
            } else if (child instanceof FileMessageBubble) {
                childMsgId = ((FileMessageBubble) child).getMessageId();
            }
            
            if (childMsgId != null && childMsgId == msgId) {
                return true;
            }
            
            // Nếu child là container, duyệt đệ quy
            if (child instanceof java.awt.Container) {
                if (hasBubbleWithMsgId((java.awt.Container) child, msgId)) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    // Cập nhật button Block/Unblock dựa trên user được chọn
    private void updateBlockUnblockButton(String username) {
        if (username == null || username.equals(chatClient.getCurrentUsername())) {
            btnBlockUnblock.setEnabled(false);
            btnBlockUnblock.setText("Chặn");
            return;
        }
        
        btnBlockUnblock.setEnabled(true);
        if (blockedUsers.contains(username)) {
            btnBlockUnblock.setText("Gỡ chặn");
        } else {
            btnBlockUnblock.setText("Chặn");
        }
    }
    
    // Xử lý click button Block/Unblock
    private void onEncryptionToggleClicked() {
        boolean currentState = chatClient.isEncryptEnabled();
        boolean newState = !currentState;
        
        chatClient.setEncryptEnabled(newState);
        updateEncryptionButton();
        
        String message = newState 
            ? "Đã bật mã hóa. Tin nhắn sẽ được mã hóa trước khi gửi." 
            : "Đã tắt mã hóa. Tin nhắn sẽ được gửi dạng plaintext.";
        
        JOptionPane.showMessageDialog(this, 
            message, 
            "Thông báo", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void updateEncryptionButton() {
        boolean isEnabled = chatClient.isEncryptEnabled();
        if (isEnabled) {
            btnEncryption.setText("🔒 Mã hóa: BẬT");
            btnEncryption.setForeground(new Color(0, 150, 0)); // Màu xanh lá
        } else {
            btnEncryption.setText("🔒 Mã hóa: TẮT");
            btnEncryption.setForeground(Color.GRAY);
        }
    }
    
    private void onBlockUnblockClicked() {
        String selected = lstUsers.getSelectedValue();
        if (selected == null) return;
        
        String username = extractUsername(selected);
        if (username == null || username.equals(chatClient.getCurrentUsername())) {
            return;
        }
        
        if (blockedUsers.contains(username)) {
            // Unblock
            int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc muốn gỡ chặn " + username + "?",
                "Gỡ chặn user",
                JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                chatClient.sendLine("UNBLOCK_USER|" + username);
            }
        } else {
            // Block
            int confirm = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc muốn chặn " + username + "?",
                "Chặn user",
                JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                chatClient.sendLine("BLOCK_USER|" + username);
            }
        }
    }
    
    // Cập nhật danh sách blocked users từ server
    public void setBlockedUsers(List<String> blockedList) {
        blockedUsers.clear();
        blockedUsers.addAll(blockedList);
        
        // Lưu lại user đang selected trước khi refresh
        String savedSelectedUser = currentSelectedUser;
        
        // Refresh UI
        refreshUserList();
        
        // Khôi phục selection sau khi refresh (nếu có)
        if (savedSelectedUser != null) {
            // Đảm bảo currentSelectedUser được giữ lại
            currentSelectedUser = savedSelectedUser;
            
            // Tìm lại user trong list và select
            for (int i = 0; i < userListModel.getSize(); i++) {
                String item = userListModel.getElementAt(i);
                String username = extractUsername(item);
                if (username.equals(savedSelectedUser)) {
                    // Tạm thời disable listener để tránh trigger event không mong muốn
                    lstUsers.setSelectedIndex(i);
                    // Đảm bảo currentSelectedUser được set lại
                    currentSelectedUser = savedSelectedUser;
                    break;
                }
            }
        }
        
        // Cập nhật button ngay lập tức
        if (currentSelectedUser != null) {
            updateBlockUnblockButton(currentSelectedUser);
        }
        
        // Nếu có pending message sau khi unblock, tự động gửi
        // CHỈ gửi nếu đang chat với user đó (tránh gửi nhầm khi đã chuyển sang user khác)
        if (pendingUnblockUser != null && pendingMessage != null) {
            // Kiểm tra xem user đã được unblock chưa
            if (!blockedUsers.contains(pendingUnblockUser)) {
                // Kiểm tra xem có đang chat với user này không
                if (pendingUnblockUser.equals(currentSelectedUser) && !isGroupChat) {
                    // User đã được unblock và đang chat với user này, gửi message
                    String toUser = pendingUnblockUser;
                    String content = pendingMessage;
                    
                    // Clear pending
                    pendingUnblockUser = null;
                    pendingMessage = null;
                    
                    // Clear text field
                    txtMessage.setText("");
                    
                    // Encrypt content nếu bật encryption
                    String encryptedContent = chatClient.encryptContentIfNeeded(content);
                    if (encryptedContent == null) {
                        // Lỗi encrypt, bỏ qua (không báo lỗi vì đây là auto-retry)
                        return;
                    }
                    
                    // Gửi message
                    stopTyping();
                    chatClient.sendLine("SEND_DM|" + toUser + "|" + encryptedContent);
                } else {
                    // Đã chuyển sang user/group khác, chỉ clear pending (không gửi)
                    pendingUnblockUser = null;
                    pendingMessage = null;
                }
            }
        }
    }
    
    // Tạo search bar
    private JPanel createSearchBar() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Color.GRAY),
            BorderFactory.createEmptyBorder(5, 10, 5, 10)
        ));
        panel.setBackground(Color.WHITE);
        
        // Search text field
        txtSearch = new JTextField();
        txtSearch.setToolTipText("Tìm kiếm tin nhắn (Ctrl+F: Mở/Đóng, Enter: Tìm, Esc: Đóng)");
        txtSearch.setPreferredSize(new Dimension(200, 25));
        txtSearch.addActionListener(e -> performSearch());
        
        // Document listener để debounce search
        txtSearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                scheduleSearch();
            }
            
            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                scheduleSearch();
            }
            
            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                scheduleSearch();
            }
        });
        
        // Buttons với icon từ Unicode (tương tự emoji button)
        ImageIcon prevIcon = createUnicodeIcon("↑", 16);
        btnSearchPrev = new JButton(prevIcon != null ? prevIcon : null);
        if (prevIcon == null) {
            btnSearchPrev.setText("↑");
            btnSearchPrev.setFont(new Font("Arial Unicode MS", Font.BOLD, 16));
        }
        btnSearchPrev.setToolTipText("Kết quả trước (Shift+F3)");
        btnSearchPrev.setPreferredSize(new Dimension(30, 25));
        btnSearchPrev.setFocusPainted(false);
        btnSearchPrev.setEnabled(false);
        btnSearchPrev.addActionListener(e -> navigateSearchResult(-1));
        
        ImageIcon nextIcon = createUnicodeIcon("↓", 16);
        btnSearchNext = new JButton(nextIcon != null ? nextIcon : null);
        if (nextIcon == null) {
            btnSearchNext.setText("↓");
            btnSearchNext.setFont(new Font("Arial Unicode MS", Font.BOLD, 16));
        }
        btnSearchNext.setToolTipText("Kết quả tiếp (F3)");
        btnSearchNext.setPreferredSize(new Dimension(30, 25));
        btnSearchNext.setFocusPainted(false);
        btnSearchNext.setEnabled(false);
        btnSearchNext.addActionListener(e -> navigateSearchResult(1));
        
        ImageIcon closeIcon = createUnicodeIcon("✖", 14);
        btnSearchClose = new JButton(closeIcon != null ? closeIcon : null);
        if (closeIcon == null) {
            btnSearchClose.setText("✖");
            btnSearchClose.setFont(new Font("Arial Unicode MS", Font.BOLD, 14));
        }
        btnSearchClose.setToolTipText("Đóng (Esc)");
        btnSearchClose.setPreferredSize(new Dimension(30, 25));
        btnSearchClose.setFocusPainted(false);
        btnSearchClose.addActionListener(e -> closeSearchBar());
        
        // Label hiển thị phím tắt
        JLabel lblShortcuts = new JLabel("<html><small>Ctrl+F: Mở/Đóng | Enter: Tìm | Esc: Đóng</small></html>");
        lblShortcuts.setForeground(Color.GRAY);
        lblShortcuts.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        
        // Panel chứa buttons
        JPanel pnlButtons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));
        pnlButtons.add(btnSearchPrev);
        pnlButtons.add(btnSearchNext);
        pnlButtons.add(btnSearchClose);
        
        // Panel chứa search field và buttons
        JPanel pnlSearchControls = new JPanel(new BorderLayout(5, 0));
        pnlSearchControls.add(txtSearch, BorderLayout.CENTER);
        pnlSearchControls.add(pnlButtons, BorderLayout.EAST);
        
        panel.add(pnlSearchControls, BorderLayout.CENTER);
        panel.add(lblShortcuts, BorderLayout.SOUTH);
        
        return panel;
    }
    
    // Setup keyboard shortcuts cho search
    private void setupSearchKeyboardShortcuts() {
        // Ctrl+F: Toggle search bar
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F, 
                java.awt.event.InputEvent.CTRL_DOWN_MASK), "toggleSearch");
        getRootPane().getActionMap().put("toggleSearch", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                toggleSearchBar();
            }
        });
        
        // Esc: Đóng search bar
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), "closeSearch");
        getRootPane().getActionMap().put("closeSearch", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (pnlSearchBar.isVisible()) {
                    closeSearchBar();
                }
            }
        });
        
        // F3: Next result
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F3, 0), "searchNext");
        getRootPane().getActionMap().put("searchNext", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (pnlSearchBar.isVisible() && btnSearchNext.isEnabled()) {
                    navigateSearchResult(1);
                }
            }
        });
        
        // Shift+F3: Previous result
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F3, 
                java.awt.event.InputEvent.SHIFT_DOWN_MASK), "searchPrev");
        getRootPane().getActionMap().put("searchPrev", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (pnlSearchBar.isVisible() && btnSearchPrev.isEnabled()) {
                    navigateSearchResult(-1);
                }
            }
        });
    }
    
    // Toggle search bar
    private void toggleSearchBar() {
        if (pnlSearchBar.isVisible()) {
            closeSearchBar();
        } else {
            openSearchBar();
        }
    }
    
    // Mở search bar
    private void openSearchBar() {
        pnlSearchBar.setVisible(true);
        txtSearch.requestFocus();
        revalidate();
        repaint();
    }
    
    // Đóng search bar
    private void closeSearchBar() {
        pnlSearchBar.setVisible(false);
        txtSearch.setText("");
        clearSearchResults();
        revalidate();
        repaint();
    }
    
    // Schedule search với debounce
    private void scheduleSearch() {
        if (searchDebounceTimer != null) {
            searchDebounceTimer.stop();
        }
        
        searchDebounceTimer = new javax.swing.Timer(500, e -> {
            performSearch();
        });
        searchDebounceTimer.setRepeats(false);
        searchDebounceTimer.start();
    }
    
    // Thực hiện search
    private void performSearch() {
        String keyword = txtSearch.getText().trim();
        
        if (keyword.isEmpty()) {
            clearSearchResults();
            return;
        }
        
        // Kiểm tra xem đang chat với group hay user
        if (isGroupChat && currentSelectedGroupId != null) {
            // Search trong group
            chatClient.sendLine("SEARCH_GROUP_MESSAGES|" + currentSelectedGroupId + "|" + keyword);
            return;
        }
        
        if (currentSelectedUser == null || currentSelectedUser.isEmpty()) {
            return;
        }
        
        // Search trong DM
        chatClient.sendLine("SEARCH_MESSAGES|" + currentSelectedUser + "|" + keyword);
    }
    
    // Clear search results
    private void clearSearchResults() {
        // Tạo NEW empty list (không clear list có thể đang được share)
        searchResults = new java.util.ArrayList<>();
        currentSearchIndex = -1;
        currentSearchKeyword = null;
        btnSearchPrev.setEnabled(false);
        btnSearchNext.setEnabled(false);
        
        // Bỏ highlight tất cả messages
        for (java.awt.Component comp : pnlMessages.getComponents()) {
            if (comp instanceof JPanel) {
                JPanel wrapper = (JPanel) comp;
                clearHighlightInContainer(wrapper);
            }
        }
    }
    
    // Clear highlight trong container
    private void clearHighlightInContainer(java.awt.Container container) {
        for (java.awt.Component child : container.getComponents()) {
            if (child instanceof MessageBubble) {
                ((MessageBubble) child).clearHighlight();
            } else if (child instanceof java.awt.Container) {
                clearHighlightInContainer((java.awt.Container) child);
            }
        }
    }
    
    // Navigate search result
    private void navigateSearchResult(int direction) {
        if (searchResults.isEmpty()) return;
        
        // Lọc chỉ TEXT messages (MessageBubble) để navigate
        java.util.List<SearchResult> textResults = new java.util.ArrayList<>();
        for (SearchResult result : searchResults) {
            if (!result.hasFile) {
                textResults.add(result);
            }
        }
        
        // Nếu không có text messages, dùng tất cả results
        if (textResults.isEmpty()) {
            textResults = searchResults;
        }
        
        if (textResults.isEmpty()) return;
        
        // Tìm index hiện tại trong textResults
        int currentTextIndex = -1;
        if (currentSearchIndex >= 0 && currentSearchIndex < searchResults.size()) {
            SearchResult currentResult = searchResults.get(currentSearchIndex);
            for (int i = 0; i < textResults.size(); i++) {
                if (textResults.get(i).msgId == currentResult.msgId) {
                    currentTextIndex = i;
                    break;
                }
            }
        }
        
        // Navigate với wrap-around
        if (currentTextIndex < 0) {
            // Chưa có index, bắt đầu từ đầu hoặc cuối
            currentTextIndex = (direction > 0) ? 0 : textResults.size() - 1;
        } else {
            currentTextIndex += direction;
        }
        
        // Wrap around
        if (currentTextIndex < 0) {
            currentTextIndex = textResults.size() - 1;
        } else if (currentTextIndex >= textResults.size()) {
            currentTextIndex = 0;
        }
        
        // Tìm lại index trong searchResults gốc
        SearchResult targetResult = textResults.get(currentTextIndex);
        for (int i = 0; i < searchResults.size(); i++) {
            if (searchResults.get(i).msgId == targetResult.msgId) {
                currentSearchIndex = i;
                break;
            }
        }
        
        // Scroll đến message
        scrollToSearchResult(currentSearchIndex);
        
        // Update buttons
        updateSearchNavigationButtons();
    }
    
    // Scroll đến search result
    private void scrollToSearchResult(int index) {
        if (index < 0 || index >= searchResults.size()) return;
        
        SearchResult result = searchResults.get(index);
        
        // Tìm wrapper panel chứa message bubble với msgId này
        JPanel targetWrapper = null;
        for (java.awt.Component comp : pnlMessages.getComponents()) {
            if (comp instanceof JPanel) {
                JPanel wrapper = (JPanel) comp;
                java.awt.Component bubble = findBubbleInContainer(wrapper, result.msgId);
                if (bubble != null) {
                    targetWrapper = wrapper;
                    break;
                }
            }
        }
        
        if (targetWrapper == null) {
            // Không tìm thấy - có thể UI chưa render, thử lại 1 lần sau 100ms
            final int retryIndex = index;
            SwingUtilities.invokeLater(() -> {
                javax.swing.Timer retryTimer = new javax.swing.Timer(100, e -> {
                    scrollToSearchResult(retryIndex);
                });
                retryTimer.setRepeats(false);
                retryTimer.start();
            });
            return;
        }
        
        // Scroll đến wrapper panel - đơn giản, ổn định
        final JPanel finalWrapper = targetWrapper;
        SwingUtilities.invokeLater(() -> {
            // Đảm bảo layout đã hoàn tất
            finalWrapper.validate();
            pnlMessages.validate();
            
            // Lấy bounds của wrapper trong coordinates của pnlMessages
            java.awt.Rectangle wrapperBounds = finalWrapper.getBounds();
            java.awt.Point wrapperLocation = SwingUtilities.convertPoint(
                finalWrapper.getParent(), wrapperBounds.getLocation(), pnlMessages);
            
            // Tạo rectangle để scroll vào view
            java.awt.Rectangle scrollRect = new java.awt.Rectangle(
                wrapperLocation.x, wrapperLocation.y, 
                wrapperBounds.width, wrapperBounds.height);
            
            // Sử dụng scrollRectToVisible - đơn giản và ổn định
            pnlMessages.scrollRectToVisible(scrollRect);
            
            // Repaint để đảm bảo highlight được hiển thị
            pnlMessages.repaint();
        });
    }
    
    // Tìm bubble trong container
    private java.awt.Component findBubbleInContainer(java.awt.Container container, int msgId) {
        for (java.awt.Component child : container.getComponents()) {
            Integer childMsgId = null;
            
            if (child instanceof MessageBubble) {
                childMsgId = ((MessageBubble) child).getMessageId();
            } else if (child instanceof ImageMessageBubble) {
                childMsgId = ((ImageMessageBubble) child).getMessageId();
            } else if (child instanceof FileMessageBubble) {
                childMsgId = ((FileMessageBubble) child).getMessageId();
            }
            
            if (childMsgId != null && childMsgId == msgId) {
                return child;
            }
            
            if (child instanceof java.awt.Container) {
                java.awt.Component found = findBubbleInContainer((java.awt.Container) child, msgId);
                if (found != null) return found;
            }
        }
        return null;
    }
    
    // Update search navigation buttons
    private void updateSearchNavigationButtons() {
        boolean hasResults = !searchResults.isEmpty();
        btnSearchPrev.setEnabled(hasResults);
        btnSearchNext.setEnabled(hasResults);
    }
    
    // Nhận search results từ server và highlight
    public void setSearchResults(java.util.List<SearchResult> results) {
        // Clear highlight cũ và reset state
        clearSearchResults();
        
        // Tạo NEW list từ results (không dùng trực tiếp list có thể đang được share)
        searchResults = new java.util.ArrayList<>(results);
        currentSearchKeyword = txtSearch.getText().trim();
        
        if (searchResults.isEmpty()) {
            updateSearchNavigationButtons();
            return;
        }
        
        // Lọc TEXT messages để tìm kết quả đầu tiên (ưu tiên text messages)
        int firstTextIndex = -1;
        for (int i = 0; i < searchResults.size(); i++) {
            if (!searchResults.get(i).hasFile) {
                firstTextIndex = i;
                break;
            }
        }
        
        // Nếu không có text message, dùng index 0
        if (firstTextIndex < 0) {
            firstTextIndex = 0;
        }
        
        currentSearchIndex = firstTextIndex;
        
        // Highlight tất cả TEXT messages (chỉ MessageBubble)
        for (SearchResult result : searchResults) {
            if (!result.hasFile) {
                highlightMessage(result.msgId, currentSearchKeyword);
            }
        }
        
        // Auto-scroll đến kết quả đầu tiên sau khi highlight được render
        SwingUtilities.invokeLater(() -> {
            scrollToSearchResult(currentSearchIndex);
            updateSearchNavigationButtons();
        });
    }
    
    // Highlight message với keyword
    private void highlightMessage(int msgId, String keyword) {
        for (java.awt.Component comp : pnlMessages.getComponents()) {
            if (comp instanceof JPanel) {
                JPanel wrapper = (JPanel) comp;
                highlightMessageInContainer(wrapper, msgId, keyword);
            }
        }
    }
    
    // Highlight message trong container
    private void highlightMessageInContainer(java.awt.Container container, int msgId, String keyword) {
        for (java.awt.Component child : container.getComponents()) {
            Integer childMsgId = null;
            
            if (child instanceof MessageBubble) {
                childMsgId = ((MessageBubble) child).getMessageId();
                if (childMsgId != null && childMsgId == msgId) {
                    ((MessageBubble) child).highlightText(keyword);
                    return;
                }
            } else if (child instanceof ImageMessageBubble) {
                childMsgId = ((ImageMessageBubble) child).getMessageId();
            } else if (child instanceof FileMessageBubble) {
                childMsgId = ((FileMessageBubble) child).getMessageId();
            }
            
            if (child instanceof java.awt.Container) {
                highlightMessageInContainer((java.awt.Container) child, msgId, keyword);
            }
        }
    }
    
    // Refresh user list để hiển thị [blocked] indicator
    private void refreshUserList() {
        // Không clear toàn bộ, chỉ update indicator [blocked] cho các items hiện có
        if (userListModel != null && userStatusMap != null) {
            String currentUser = chatClient.getCurrentUsername();
            for (int i = 0; i < userListModel.getSize(); i++) {
                String item = userListModel.getElementAt(i);
                
                // Bỏ qua groups
                if (item.contains("[👥]")) continue;
                
                String username = extractUsername(item);
                
                if (username.equals(currentUser)) continue;
                
                // Lấy status từ map
                Boolean isOnline = userStatusMap.get(username);
                if (isOnline == null) continue;
                
                // Tạo lại display text với indicator [blocked]
                String displayText = username + " [" + (isOnline ? "online" : "offline") + "]";
                if (blockedUsers.contains(username)) {
                    displayText += " [blocked]";
                }
                
                // Update item nếu khác
                if (!item.equals(displayText)) {
                    userListModel.setElementAt(displayText, i);
                }
            }
        }
    }
    
    // ========== GROUP CHAT METHODS ==========
    
    // Tạo group mới
    private void onCreateGroupClicked() {
        // Dialog để chọn users và nhập tên nhóm
        String currentUser = chatClient.getCurrentUsername();
        java.util.List<String> availableUsers = new java.util.ArrayList<>();
        
        // Lấy danh sách users (trừ current user và groups)
        for (int i = 0; i < userListModel.getSize(); i++) {
            String userEntry = userListModel.getElementAt(i);
            if (userEntry.contains("[👥]")) continue; // Bỏ qua groups
            
            String username = extractUsername(userEntry);
            if (!username.equals(currentUser)) {
                availableUsers.add(username);
            }
        }
        
        if (availableUsers.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Không có user nào để thêm vào nhóm", 
                "Thông báo", 
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Dialog chọn users (multi-select)
        JList<String> userList = new JList<>(availableUsers.toArray(new String[0]));
        userList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane scrollPane = new JScrollPane(userList);
        scrollPane.setPreferredSize(new Dimension(300, 200));
        
        // Text field để nhập tên nhóm
        JTextField txtGroupName = new JTextField(20);
        
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.add(new JLabel("Tên nhóm:"), BorderLayout.NORTH);
        panel.add(txtGroupName, BorderLayout.CENTER);
        panel.add(new JLabel("Chọn thành viên:"), BorderLayout.SOUTH);
        
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.add(panel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        
        int result = JOptionPane.showConfirmDialog(
            this,
            mainPanel,
            "Tạo nhóm mới",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );
        
        if (result == JOptionPane.OK_OPTION) {
            String groupName = txtGroupName.getText().trim();
            if (groupName.isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "Vui lòng nhập tên nhóm", 
                    "Lỗi", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            java.util.List<String> selectedUsers = userList.getSelectedValuesList();
            if (selectedUsers.isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "Vui lòng chọn ít nhất 1 thành viên", 
                    "Lỗi", 
                    JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Format: "user1,user2,user3"
            String membersStr = String.join(",", selectedUsers);
            
            // Gửi command đến server
            chatClient.sendLine("CREATE_GROUP|" + groupName + "|" + membersStr);
        }
    }
    
    // Hiển thị context menu khi right-click vào group
    private void showGroupContextMenu(int x, int y, Integer groupId, String groupName, boolean isAdmin) {
        JPopupMenu contextMenu = new JPopupMenu();
        
        // Menu item: "Thêm thành viên"
        JMenuItem menuAddMember = new JMenuItem("Thêm thành viên");
        menuAddMember.addActionListener(e -> onAddMemberClicked(groupId, groupName));
        contextMenu.add(menuAddMember);
        
        // Separator
        contextMenu.addSeparator();
        
        // Menu item: "Rời nhóm"
        JMenuItem menuLeaveGroup = new JMenuItem("Rời nhóm");
        menuLeaveGroup.addActionListener(e -> onLeaveGroupClicked(groupId, groupName));
        contextMenu.add(menuLeaveGroup);
        
        // Menu item: "Xóa nhóm" (chỉ admin/creator)
        if (isAdmin) {
            contextMenu.addSeparator();
            JMenuItem menuDeleteGroup = new JMenuItem("Xóa nhóm");
            menuDeleteGroup.setForeground(Color.RED); // Màu đỏ để cảnh báo
            menuDeleteGroup.addActionListener(e -> onDeleteGroupClicked(groupId, groupName));
            contextMenu.add(menuDeleteGroup);
        }
        
        // Hiển thị context menu tại vị trí click
        contextMenu.show(lstUsers, x, y);
    }
    
    // Xử lý "Thêm thành viên"
    private void onAddMemberClicked(Integer groupId, String groupName) {
        String currentUser = chatClient.getCurrentUsername();
        java.util.List<String> availableUsers = new java.util.ArrayList<>();
        
        // Lấy danh sách users (trừ current user và groups)
        for (int i = 0; i < userListModel.getSize(); i++) {
            String userEntry = userListModel.getElementAt(i);
            if (userEntry.contains("[👥]")) continue; // Bỏ qua groups
            
            String username = extractUsername(userEntry);
            if (!username.equals(currentUser)) {
                // TODO: Kiểm tra user đã là member chưa (query server)
                // Tạm thời add tất cả
                availableUsers.add(username);
            }
        }
        
        if (availableUsers.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "Không có user nào để thêm", 
                "Thông báo", 
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // Dialog chọn user
        String selectedUser = (String) JOptionPane.showInputDialog(
            this,
            "Chọn user để thêm vào nhóm:",
            "Thêm thành viên - " + groupName,
            JOptionPane.QUESTION_MESSAGE,
            null,
            availableUsers.toArray(),
            availableUsers.get(0)
        );
        
        if (selectedUser != null && !selectedUser.isEmpty()) {
            // Gửi command đến server
            chatClient.sendLine("ADD_MEMBER|" + groupId + "|" + selectedUser);
        }
    }
    
    // Xử lý "Rời nhóm"
    private void onLeaveGroupClicked(Integer groupId, String groupName) {
        // Confirm trước khi rời
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Bạn có chắc muốn rời nhóm \"" + groupName + "\"?",
            "Rời nhóm",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            String currentUser = chatClient.getCurrentUsername();
            
            // Hiển thị system message trong chat area ngay lập tức
            // (chỉ hiển thị nếu đang chat với group này)
            if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId)) {
                showSystemMessage(currentUser + " đã rời khỏi nhóm");
            }
            
            // Gửi command đến server
            chatClient.sendLine("LEAVE_GROUP|" + groupId);
            
            // KHÔNG clear chat area - giữ nguyên messages
        }
    }
    
    // Xử lý "Xóa nhóm" (chỉ admin/creator)
    private void onDeleteGroupClicked(Integer groupId, String groupName) {
        // Confirm với cảnh báo
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Bạn có chắc muốn XÓA nhóm \"" + groupName + "\"?\n" +
            "Tất cả tin nhắn và thành viên sẽ bị xóa vĩnh viễn!",
            "Xóa nhóm",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.ERROR_MESSAGE
        );
        
        if (confirm == JOptionPane.YES_OPTION) {
            // Gửi command đến server
            chatClient.sendLine("DELETE_GROUP|" + groupId);
            
            // Nếu đang chat với group này, clear chat area
            if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId)) {
                clearMessages();
                currentSelectedGroupId = null;
                isGroupChat = false;
                setTitle("Chat - " + chatClient.getCurrentUsername());
            }
        }
    }
    
    // Kiểm tra xem có đang chat với group này không
    public boolean isCurrentGroupChat(Integer groupId) {
        return isGroupChat && 
               currentSelectedGroupId != null && 
               currentSelectedGroupId.equals(groupId);
    }
    
    // Method để ServerListener gọi khi có member rời nhóm
    public void onMemberLeftGroup(int groupId, String username) {
        // Hiển thị system message cho tất cả members đang chat với group này
        if (isCurrentGroupChat(groupId)) {
            showSystemMessage(username + " đã rời khỏi nhóm");
        }
    }
    
    // Kiểm tra blocked members trong group trước khi gửi message
    private void checkBlockedMembersInGroup(int groupId, String content) {
        // Lấy danh sách members từ group (request từ server)
        chatClient.sendLine("GET_GROUP_MEMBERS|" + groupId);
        
        // Lưu message để gửi sau khi kiểm tra
        pendingGroupMessage = content;
        pendingGroupId = groupId;
    }
    
    // Biến tạm để lưu group message đang chờ gửi
    private String pendingGroupMessage = null;
    private Integer pendingGroupId = null;
    
    // Method để ServerListener gọi khi nhận danh sách members của group
    public void onGroupMembersReceived(int groupId, java.util.List<String> members) {
        // Kiểm tra xem có pending message cho group này không
        if (pendingGroupMessage == null || pendingGroupId == null || !pendingGroupId.equals(groupId)) {
            return; // Không có pending message cho group này
        }
        
        // Kiểm tra xem có member nào bị chặn không
        java.util.List<String> blockedMembers = new java.util.ArrayList<>();
        for (String member : members) {
            if (blockedUsers.contains(member)) {
                blockedMembers.add(member);
            }
        }
        
        // Nếu có member bị chặn, hiển thị dialog
        if (!blockedMembers.isEmpty()) {
            String blockedList = String.join(", ", blockedMembers);
            Object[] options = {"Gỡ chặn", "Gửi"};
            int choice = JOptionPane.showOptionDialog(
                this,
                "Trong group có tài khoản bạn chặn (" + blockedList + "), vẫn tiếp tục?",
                "Thông báo",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[1] // Default là "Gửi"
            );
            
            if (choice == 0) { // Gỡ chặn
                // Gỡ chặn tất cả blocked members
                for (String blockedMember : blockedMembers) {
                    chatClient.sendLine("UNBLOCK_USER|" + blockedMember);
                }
                // Lưu lại để gửi message sau khi unblock thành công
                // (sẽ được xử lý trong handleOk khi nhận OK|UNBLOCK_USER)
                pendingUnblockUser = blockedMembers.get(0); // Lưu user đầu tiên để track
                // pendingGroupMessage và pendingGroupId đã được set
            } else { // Gửi
                // Gửi message bình thường (blocked user vẫn nhận được)
                sendGroupMessageNow(pendingGroupId, pendingGroupMessage);
                pendingGroupMessage = null;
                pendingGroupId = null;
            }
        } else {
            // Không có member bị chặn, gửi message ngay
            sendGroupMessageNow(pendingGroupId, pendingGroupMessage);
            pendingGroupMessage = null;
            pendingGroupId = null;
        }
    }
    
    // Helper method để gửi group message
    private void sendGroupMessageNow(int groupId, String content) {
        stopTyping();
        
        // Encrypt content nếu bật encryption
        String encryptedContent = chatClient.encryptContentIfNeeded(content);
        if (encryptedContent == null) {
            // Lỗi encrypt, không gửi và báo lỗi
            JOptionPane.showMessageDialog(this, 
                "Lỗi khi mã hóa tin nhắn. Vui lòng thử lại.", 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        chatClient.sendLine("SEND_GROUP_MESSAGE|" + groupId + "|" + encryptedContent);
        txtMessage.setText("");
    }
    
    // Retry group message sau khi unblock
    public void retryGroupMessageAfterUnblock() {
        if (pendingGroupMessage != null && pendingGroupId != null) {
            // Request lại danh sách members để kiểm tra
            chatClient.sendLine("GET_GROUP_MEMBERS|" + pendingGroupId);
        }
    }
    
    // Method để ServerListener gọi khi có member được thêm vào nhóm
    public void onMemberAddedToGroup(int groupId, String username) {
        // Chỉ hiển thị nếu đang chat với group này
        if (isCurrentGroupChat(groupId)) {
            showSystemMessage(username + " đã được thêm vào nhóm");
        }
    }
    
    // Method để ServerListener gọi khi có member bị xóa khỏi nhóm
    public void onMemberRemovedFromGroup(int groupId, String username) {
        // Chỉ hiển thị nếu đang chat với group này
        if (isCurrentGroupChat(groupId)) {
            showSystemMessage(username + " đã bị xóa khỏi nhóm");
        }
    }
    
    // Method để ServerListener gọi khi group bị xóa
    public void onGroupDeleted(int groupId) {
        // Remove group khỏi list
        removeGroupFromList(groupId);
        
        // Nếu đang chat với group này, clear chat area
        if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId)) {
            clearMessages();
            currentSelectedGroupId = null;
            isGroupChat = false;
            setTitle("Chat - " + chatClient.getCurrentUsername());
        }
    }
    
    // Remove group khỏi list sau khi rời/xóa thành công
    public void removeGroupFromList(int groupId) {
        // Tìm và remove group khỏi userListModel
        String groupName = getGroupNameById(groupId);
        if (groupName != null) {
            String displayText = "[👥] " + groupName;
            
            // Kiểm tra xem có [admin] suffix không
            for (int i = 0; i < userListModel.getSize(); i++) {
                String item = userListModel.getElementAt(i);
                if (item.startsWith(displayText)) {
                    userListModel.remove(i);
                    break;
                }
            }
            
            // Clear map
            groupNameToIdMap.remove(groupName);
            groupAdminMap.remove(groupId);
        }
    }
    
    // Helper: Lấy groupName từ groupId
    private String getGroupNameById(int groupId) {
        for (Map.Entry<String, Integer> entry : groupNameToIdMap.entrySet()) {
            if (entry.getValue().equals(groupId)) {
                return entry.getKey();
            }
        }
        return null;
    }
    
    // Set groups list từ server
    public void setGroupsList(java.util.List<GroupInfo> groups) {
        groupNameToIdMap.clear();
        groupAdminMap.clear();
        
        for (GroupInfo group : groups) {
            groupNameToIdMap.put(group.groupName, group.groupId);
            groupAdminMap.put(group.groupId, group.isAdmin);
        }
        
        // Refresh user list để hiển thị groups
        refreshUserListWithGroups(groups);
    }
    
    // Inner class để lưu group info
    public static class GroupInfo {
        public int groupId;
        public String groupName;
        public boolean isAdmin;
    }
    
    // Refresh user list để hiển thị groups
    private void refreshUserListWithGroups(java.util.List<GroupInfo> groups) {
        // Lưu lại selection hiện tại
        String savedSelection = lstUsers.getSelectedValue();
        
        // Clear và rebuild list
        userListModel.clear();
        
        String currentUser = chatClient.getCurrentUsername();
        
        // Add users
        if (userStatusMap != null) {
            for (Map.Entry<String, Boolean> entry : userStatusMap.entrySet()) {
                String username = entry.getKey();
                boolean isOnline = entry.getValue();
                
                // Không hiển thị chính mình
                if (username.equals(currentUser)) continue;
                
                // Format: "username [online]" hoặc "username [offline]"
                String displayText = username + " [" + (isOnline ? "online" : "offline") + "]";
                
                // Thêm indicator [blocked] nếu bị chặn
                if (blockedUsers.contains(username)) {
                    displayText += " [blocked]";
                }
                
                userListModel.addElement(displayText);
            }
        }
        
        // Add groups
        for (GroupInfo group : groups) {
            String displayText = "[👥] " + group.groupName;
            if (group.isAdmin) {
                displayText += " [admin]";
            }
            userListModel.addElement(displayText);
        }
        
        // Khôi phục selection nếu có
        if (savedSelection != null) {
            for (int i = 0; i < userListModel.getSize(); i++) {
                if (userListModel.getElementAt(i).equals(savedSelection)) {
                    lstUsers.setSelectedIndex(i);
                    break;
                }
            }
        }
    }
    
    // Load group history
    public void loadGroupHistory(int groupId, List<String> messages) {
        // Chỉ load nếu:
        // 1. Đang chọn đúng group này
        // 2. Đang ở chế độ group chat (không phải DM)
        // 3. Request này là request mới nhất (tránh race condition khi chuyển nhanh)
        // 4. currentSelectedUser phải null (đảm bảo không đang chat với user)
        if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId) && 
            isGroupChat && currentSelectedUser == null &&
            currentHistoryRequestId == historyRequestCounter) {
            // Messages đã được clear khi chuyển chat, không cần clear lại
            // Nhưng vẫn reset các state khác
            filePathToBubble.clear(); // Clear mapping
            lastDisplayedTimestamp = null; // Reset timestamp
            lastDisplayedTimestampMillis = null; // Reset timestamp milliseconds
            typingIndicatorLabel = null; // Reset typing indicator
            typingIndicatorWrapper = null; // Reset typing indicator wrapper
            
            String currentUser = chatClient.getCurrentUsername();
            for (String msg : messages) {
                // Parse MSG_ID từ format: "fromUser: content|MSG_ID|123|TIMESTAMP|timeStr"
                Integer msgId = null;
                if (msg.contains("|MSG_ID|")) {
                    int msgIdIndex = msg.indexOf("|MSG_ID|");
                    int nextPipeIndex = msg.indexOf("|", msgIdIndex + 8);
                    if (nextPipeIndex > 0) {
                        try {
                            String msgIdStr = msg.substring(msgIdIndex + 8, nextPipeIndex);
                            msgId = Integer.parseInt(msgIdStr);
                            msg = msg.substring(0, msgIdIndex) + msg.substring(nextPipeIndex);
                        } catch (NumberFormatException ex) {
                            // Ignore
                        }
                    }
                }
                
                // Parse timestamp
                String timestamp = null;
                if (msg.contains("|TIMESTAMP|")) {
                    int timeIndex = msg.lastIndexOf("|TIMESTAMP|");
                    timestamp = msg.substring(timeIndex + 11);
                    msg = msg.substring(0, timeIndex);
                }
                
                // Hiển thị timestamp nếu cách nhau > 30 phút
                if (timestamp != null && shouldShowTimestamp(timestamp)) {
                    showTimestamp(timestamp);
                    lastDisplayedTimestamp = timestamp;
                    lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
                }
                
                // Parse message
                int colonIndex = msg.indexOf(": ");
                if (colonIndex > 0) {
                    String fromUser = msg.substring(0, colonIndex).trim();
                    String rest = msg.substring(colonIndex + 2);
                    boolean isMyMessage = fromUser.equals(currentUser);
                    
                    // Kiểm tra có file không
                    if (rest.contains("|FILE|")) {
                        String[] parts = rest.split("\\|", -1);
                        if (parts.length >= 5) {
                            String content = parts[0];
                            String fileName = parts[2];
                            String fileType = parts[3];
                            String serverPath = parts[4];
                            
                            // Kiểm tra file đã có local chưa
                            String actualPath = serverPath;
                            if (serverPath != null && serverPath.startsWith("uploads/")) {
                                String localPath = FileDownloader.getLocalPath(serverPath, fileName);
                                if (localPath != null) {
                                    actualPath = localPath;
                                } else {
                                    requestFileDownload(serverPath, fileName);
                                }
                            }
                            
                            // Hiển thị message với file
                            addMessage("", isMyMessage, fileName, fileType, actualPath, msgId);
                        } else {
                            addMessage(rest, isMyMessage, null, null, null, msgId);
                        }
                    } else {
                        addMessage(rest, isMyMessage, null, null, null, msgId);
                    }
                }
            }
            
            // Auto scroll to bottom
            pnlMessages.revalidate();
            pnlMessages.repaint();
            
            SwingUtilities.invokeLater(() -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
            
            // Scroll lần 2 sau 200ms
            javax.swing.Timer scrollTimer = new javax.swing.Timer(200, evt -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
            scrollTimer.setRepeats(false);
            scrollTimer.start();
        }
    }
    
    // Append group message
    public void appendGroupMessage(int groupId, String fromUser, String content, 
                                   String timestamp, Integer messageId) {
        
        // --- [MỚI] Logic đánh dấu chưa đọc cho Group ---
        // Nếu KHÔNG đang chat với group này -> đánh dấu vàng
        if (!isCurrentGroupChat(groupId)) {
            String groupName = getGroupNameById(groupId);
            if (groupName != null) {
                unreadMap.put(groupName, true);
                lstUsers.repaint();
            }
        }
        // -----------------------------------------------

        // Chỉ hiển thị nếu đang chat với group này VÀ đang ở chế độ group chat
        // VÀ không đang chat với user (đảm bảo không bị trộn lẫn)
        if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId) && 
            isGroupChat && currentSelectedUser == null) {
            // Hiển thị timestamp nếu cách nhau > 30 phút
            if (timestamp != null && shouldShowTimestamp(timestamp)) {
                showTimestamp(timestamp);
                lastDisplayedTimestamp = timestamp;
                lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
            }
            
            String currentUser = chatClient.getCurrentUsername();
            boolean isMyMessage = fromUser.equals(currentUser);
            
            addMessage(content, isMyMessage, null, null, null, messageId);
        }
    }
    
    // Append group file message
    public void appendGroupFileMessage(int groupId, String fromUser, String content,
                                       String fileName, String fileType, String filePath,
                                       String timestamp, Integer messageId) {
        
        // --- [MỚI] Logic đánh dấu chưa đọc cho Group File ---
        if (!isCurrentGroupChat(groupId)) {
            String groupName = getGroupNameById(groupId);
            if (groupName != null) {
                unreadMap.put(groupName, true);
                lstUsers.repaint();
            }
            return;
        }
        // ----------------------------------------------------

        // Chỉ hiển thị nếu đang chat với group này VÀ đang ở chế độ group chat
        // VÀ không đang chat với user (đảm bảo không bị trộn lẫn)
        if (currentSelectedGroupId != null && currentSelectedGroupId.equals(groupId) && 
            isGroupChat && currentSelectedUser == null) {
            // Hiển thị timestamp nếu cách nhau > 30 phút
            if (timestamp != null && shouldShowTimestamp(timestamp)) {
                showTimestamp(timestamp);
                lastDisplayedTimestamp = timestamp;
                lastDisplayedTimestampMillis = parseTimestampToMillis(timestamp);
            }
            
            String currentUser = chatClient.getCurrentUsername();
            boolean isMyMessage = fromUser.equals(currentUser);
            String actualPath = filePath;
            
            // Kiểm tra file đã có local chưa
            if (filePath != null && filePath.startsWith("uploads/")) {
                String localPath = FileDownloader.getLocalPath(filePath, fileName);
                if (localPath == null) {
                    // Chưa có, sẽ request download
                } else {
                    actualPath = localPath;
                }
            }
            
            // Hiển thị file component
            addMessage("", isMyMessage, fileName, fileType, actualPath, messageId);
        }
    }
    
    // Cập nhật handleTyping để support group
    private void handleTyping() {
        // KHÔNG gửi typing indicator nếu text field rỗng
        String currentText = txtMessage.getText();
        if (currentText == null || currentText.trim().isEmpty()) {
            return;
        }
        
        // Kiểm tra xem đang chat với group hay user
        if (isGroupChat && currentSelectedGroupId != null) {
            // Gửi typing indicator cho group
            if (!isCurrentlyTyping) {
                chatClient.sendLine("TYPING_START_GROUP|" + currentSelectedGroupId);
                isCurrentlyTyping = true;
            }
            return;
        }
        
        // Gửi typing indicator cho DM
        String selected = lstUsers.getSelectedValue();
        if (selected == null || selected.isEmpty()) return;
        
        // Kiểm tra không phải group
        if (selected.contains("[👥]")) return;
        
        String toUser = extractUsername(selected);
        
        // Chỉ gửi TYPING_START nếu chưa đang typing (tránh spam)
        if (!isCurrentlyTyping) {
            chatClient.sendLine("TYPING_START|" + toUser);
            isCurrentlyTyping = true;
        }
    }
    
    // Cập nhật stopTyping để support group
    private void stopTyping() {
        if (isCurrentlyTyping) {
            if (isGroupChat && currentSelectedGroupId != null) {
                chatClient.sendLine("TYPING_STOP_GROUP|" + currentSelectedGroupId);
            } else {
                String selected = lstUsers.getSelectedValue();
                if (selected != null && !selected.contains("[👥]")) {
                    String toUser = extractUsername(selected);
                    chatClient.sendLine("TYPING_STOP|" + toUser);
                }
            }
            isCurrentlyTyping = false;
        }
        
        if (typingTimer != null) {
            typingTimer.stop();
            typingTimer = null;
        }
    }
    
    // Cập nhật showTypingIndicator để support group
    public void showTypingIndicator(String username, boolean isTyping) {
        // Nếu đang chat với group, không hiển thị typing indicator cho DM
        if (isGroupChat) {
            return;
        }
        
        // Chỉ hiển thị nếu đang chat với user này
        if (!username.equals(currentSelectedUser)) {
            return;
        }
        
        if (isTyping) {
            // LUÔN LUÔN remove typing indicator cũ (nếu có) trước khi tạo mới
            if (typingIndicatorWrapper != null && typingIndicatorWrapper.getParent() != null) {
                pnlMessages.remove(typingIndicatorWrapper);
            }
            
            // Tạo mới hoàn toàn
            typingIndicatorLabel = new JLabel("Đang soạn tin...");
            typingIndicatorLabel.setForeground(Color.GRAY);
            typingIndicatorLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            typingIndicatorLabel.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
            
            typingIndicatorWrapper = new JPanel(new BorderLayout());
            typingIndicatorWrapper.setOpaque(false);
            typingIndicatorWrapper.add(typingIndicatorLabel, BorderLayout.WEST);
            
            // Thêm vào CUỐI pnlMessages
            pnlMessages.add(typingIndicatorWrapper);
            
            pnlMessages.revalidate();
            pnlMessages.repaint();
            
            // Auto scroll xuống cuối
            SwingUtilities.invokeLater(() -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
        } else {
            // REMOVE typing indicator khỏi pnlMessages
            if (typingIndicatorWrapper != null && typingIndicatorWrapper.getParent() != null) {
                pnlMessages.remove(typingIndicatorWrapper);
                pnlMessages.revalidate();
                pnlMessages.repaint();
            }
            
            // Set null để giải phóng references
            typingIndicatorLabel = null;
            typingIndicatorWrapper = null;
        }
    }
    
    // Show typing indicator cho group
    public void showGroupTypingIndicator(int groupId, String username, boolean isTyping) {
        // Chỉ hiển thị nếu đang chat với group này
        if (!isCurrentGroupChat(groupId)) {
            return;
        }
        
        if (isTyping) {
            // Remove typing indicator cũ
            if (typingIndicatorWrapper != null && typingIndicatorWrapper.getParent() != null) {
                pnlMessages.remove(typingIndicatorWrapper);
            }
            
            // Tạo mới
            typingIndicatorLabel = new JLabel(username + " đang soạn tin...");
            typingIndicatorLabel.setForeground(Color.GRAY);
            typingIndicatorLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
            typingIndicatorLabel.setBorder(BorderFactory.createEmptyBorder(5, 15, 5, 15));
            
            typingIndicatorWrapper = new JPanel(new BorderLayout());
            typingIndicatorWrapper.setOpaque(false);
            typingIndicatorWrapper.add(typingIndicatorLabel, BorderLayout.WEST);
            
            // Thêm vào CUỐI pnlMessages
            pnlMessages.add(typingIndicatorWrapper);
            
            pnlMessages.revalidate();
            pnlMessages.repaint();
            
            // Auto scroll xuống cuối
            SwingUtilities.invokeLater(() -> {
                JScrollBar vertical = scrollChat.getVerticalScrollBar();
                vertical.setValue(vertical.getMaximum());
            });
        } else {
            // Remove typing indicator
            if (typingIndicatorWrapper != null && typingIndicatorWrapper.getParent() != null) {
                pnlMessages.remove(typingIndicatorWrapper);
                pnlMessages.revalidate();
                pnlMessages.repaint();
            }
            
            typingIndicatorLabel = null;
            typingIndicatorWrapper = null;
        }
    }
}