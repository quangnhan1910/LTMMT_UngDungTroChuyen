package chatclientapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileSystemView;

public class FileMessageBubble extends JPanel {
    
    private static final int ARC_WIDTH = 20;
    private static final int ARC_HEIGHT = 20;
    private static final int MAX_WIDTH = 300;
    private static final int HORIZONTAL_PADDING = 15;
    private static final int VERTICAL_PADDING = 10;
    
    private final String fileName;
    private final String fileType;
    private final boolean isMyMessage;
    private final Integer msgId;
    private String filePath;
    
    // Constructor cũ (backward compatibility)
    public FileMessageBubble(String fileName, String fileType, 
                            boolean isMyMessage, String filePath) {
        this(fileName, fileType, isMyMessage, filePath, null, null);
    }
    
    // Constructor mới với msgId và actionListener
    public FileMessageBubble(String fileName, String fileType, 
                            boolean isMyMessage, String filePath, Integer msgId,
                            MessageBubble.MessageActionListener actionListener) {
        this.fileName = fileName;
        this.fileType = fileType;
        this.isMyMessage = isMyMessage;
        this.filePath = filePath;
        this.msgId = msgId;
        
        setOpaque(false);
        setLayout(new BorderLayout(10, 5));
        
        // Icon file (bên trái)
        Icon fileIcon = getFileIcon();
        JLabel iconLabel = new JLabel(fileIcon);
        iconLabel.setBorder(new EmptyBorder(VERTICAL_PADDING, HORIZONTAL_PADDING, 
                                           VERTICAL_PADDING, 0));
        
        // Tên file (bên phải)
        JLabel nameLabel = new JLabel("<html><div style='word-wrap: break-word;'>" 
                + escapeHtml(fileName) + "</div></html>");
        nameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        nameLabel.setForeground(isMyMessage ? Color.WHITE : Color.BLACK);
        nameLabel.setBorder(new EmptyBorder(VERTICAL_PADDING, 0, 
                                           VERTICAL_PADDING, HORIZONTAL_PADDING));
        
        // Panel chứa icon và tên
        JPanel contentPanel = new JPanel(new BorderLayout(10, 0));
        contentPanel.setOpaque(false);
        contentPanel.add(iconLabel, BorderLayout.WEST);
        contentPanel.add(nameLabel, BorderLayout.CENTER);
        
        add(contentPanel, BorderLayout.CENTER);
        
        // Cursor pointer khi hover
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Click để mở file
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openFile();
            }
        });
    }
    
    private Icon getFileIcon() {
        try {
            FileSystemView fsv = FileSystemView.getFileSystemView();
            File tempFile = new File(fileName);
            Icon icon = fsv.getSystemIcon(tempFile);
            
            if (icon != null) {
                return icon;
            }
        } catch (Exception ex) {
            // Fallback
        }
        
        return new ImageIcon();
    }
    
    public void updatePath(String newPath) {
        this.filePath = newPath;
    }
    
    private void openFile() {
        try {
            if (filePath != null) {
                File file = new File(filePath);
                if (file.exists()) {
                    java.awt.Desktop.getDesktop().open(file);
                    return;
                }
            }
            
            JOptionPane.showMessageDialog(this, 
                "File chưa được tải về. Vui lòng đợi...", 
                "Thông báo", 
                JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, 
                "Không thể mở file: " + ex.getMessage(), 
                "Lỗi", 
                JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;");
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, 
                           RenderingHints.VALUE_ANTIALIAS_ON);
        
        int width = getWidth();
        int height = getHeight();
        
        Color bubbleColor = isMyMessage ? 
            new Color(138, 43, 226) : new Color(240, 240, 240);
        
        g2.setColor(bubbleColor);
        g2.fillRoundRect(0, 0, width, height, ARC_WIDTH, ARC_HEIGHT);
        
        g2.dispose();
    }
    
    @Override
    public Dimension getPreferredSize() {
        Dimension contentSize = super.getPreferredSize();
        int width = Math.min(contentSize.width + HORIZONTAL_PADDING * 2, MAX_WIDTH);
        int height = contentSize.height + VERTICAL_PADDING * 2;
        return new Dimension(width, height);
    }
    
    // Getter cho msgId
    public Integer getMessageId() {
        return msgId;
    }
}
