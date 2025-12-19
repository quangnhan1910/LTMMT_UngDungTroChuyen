package chatclientapp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

public class ImageMessageBubble extends JPanel {
    
    private static final int ARC_WIDTH = 20;
    private static final int ARC_HEIGHT = 20;
    private static final int MAX_IMAGE_WIDTH = 300;
    private static final int MAX_IMAGE_HEIGHT = 400;
    private static final int PADDING = 5;
    
    private String imagePath;
    private final boolean isMyMessage;
    private final Integer msgId;
    private ImageIcon imageIcon;
    private JLabel imageLabel;
    private JLabel placeholderLabel;
    
    // Constructor cũ (backward compatibility)
    public ImageMessageBubble(String imagePath, boolean isMyMessage) {
        this(imagePath, isMyMessage, null, null);
    }
    
    // Constructor mới với msgId và actionListener
    public ImageMessageBubble(String imagePath, boolean isMyMessage, Integer msgId,
                             MessageBubble.MessageActionListener actionListener) {
        this.imagePath = imagePath;
        this.isMyMessage = isMyMessage;
        this.msgId = msgId;
        
        setOpaque(false);
        setLayout(new BorderLayout());
        
        // Load và resize hình ảnh
        loadAndResizeImage();
        
        if (imageIcon != null) {
            imageLabel = new JLabel(imageIcon);
            imageLabel.setBorder(new EmptyBorder(PADDING, PADDING, PADDING, PADDING));
            add(imageLabel, BorderLayout.CENTER);
        } else {
            // Hiển thị placeholder nếu không load được
            placeholderLabel = new JLabel("📷 Hình ảnh");
            placeholderLabel.setForeground(isMyMessage ? Color.WHITE : Color.BLACK);
            placeholderLabel.setHorizontalAlignment(JLabel.CENTER);
            placeholderLabel.setBorder(new EmptyBorder(20, 20, 20, 20));
            add(placeholderLabel, BorderLayout.CENTER);
        }
        
        // Cursor pointer khi hover
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Click để xem full size
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                showFullSizeImage();
            }
        });
    }
    
    private void loadAndResizeImage() {
        try {
            File imageFile = new File(imagePath);
            if (!imageFile.exists()) {
                return;
            }
            
            BufferedImage originalImage = ImageIO.read(imageFile);
            if (originalImage == null) return;
            
            int originalWidth = originalImage.getWidth();
            int originalHeight = originalImage.getHeight();
            
            double widthRatio = (double) MAX_IMAGE_WIDTH / originalWidth;
            double heightRatio = (double) MAX_IMAGE_HEIGHT / originalHeight;
            double ratio = Math.min(widthRatio, heightRatio);
            
            if (ratio < 1.0) {
                int newWidth = (int) (originalWidth * ratio);
                int newHeight = (int) (originalHeight * ratio);
                
                Image scaledImage = originalImage.getScaledInstance(
                    newWidth, newHeight, Image.SCALE_SMOOTH);
                
                imageIcon = new ImageIcon(scaledImage);
            } else {
                imageIcon = new ImageIcon(originalImage);
            }
            
        } catch (IOException ex) {
            System.out.println("Lỗi load hình ảnh: " + ex.getMessage());
        }
    }
    
    public void updatePath(String newPath) {
        System.out.println("====CLIENT LOG==== ImageMessageBubble.updatePath: " + imagePath + " -> " + newPath);
        this.imagePath = newPath;
        
        removeAll();
        
        loadAndResizeImage();
        
        if (imageIcon != null) {
            System.out.println("ImageIcon loaded successfully, size: " + imageIcon.getIconWidth() + "x" + imageIcon.getIconHeight());
            
            imageLabel = new JLabel(imageIcon);
            imageLabel.setBorder(new EmptyBorder(PADDING, PADDING, PADDING, PADDING));
            add(imageLabel, BorderLayout.CENTER);
            
            placeholderLabel = null;
        } else {
            System.out.println("ImageIcon is null after loading");
            
            placeholderLabel = new JLabel("📷 Hình ảnh (Đang tải...)");
            placeholderLabel.setForeground(isMyMessage ? Color.WHITE : Color.BLACK);
            placeholderLabel.setHorizontalAlignment(JLabel.CENTER);
            placeholderLabel.setBorder(new EmptyBorder(20, 20, 20, 20));
            add(placeholderLabel, BorderLayout.CENTER);
        }
        
        revalidate();
        repaint();
        
        if (getParent() != null) {
            getParent().revalidate();
            getParent().repaint();
        }
        
        System.out.println("ImageMessageBubble updated");
    }
    
    private void showFullSizeImage() {
        try {
            File imageFile = new File(imagePath);
            if (imageFile.exists()) {
                java.awt.Desktop.getDesktop().open(imageFile);
            } else {
                JOptionPane.showMessageDialog(this, 
                    "Hình ảnh chưa được tải về. Vui lòng đợi...", 
                    "Thông báo", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            try {
                BufferedImage img = ImageIO.read(new File(imagePath));
                if (img != null) {
                    JLabel fullImageLabel = new JLabel(new ImageIcon(img));
                    JOptionPane.showMessageDialog(this, fullImageLabel, 
                        "Hình ảnh", JOptionPane.PLAIN_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, 
                        "Hình ảnh chưa được tải về. Vui lòng đợi...", 
                        "Thông báo", 
                        JOptionPane.INFORMATION_MESSAGE);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, 
                    "Hình ảnh chưa được tải về. Vui lòng đợi...", 
                    "Thông báo", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
        }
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
        if (imageIcon != null) {
            int width = imageIcon.getIconWidth() + PADDING * 2;
            int height = imageIcon.getIconHeight() + PADDING * 2;
            return new Dimension(width, height);
        }
        return new Dimension(200, 200);
    }
    
    // Getter cho msgId
    public Integer getMessageId() {
        return msgId;
    }
}
