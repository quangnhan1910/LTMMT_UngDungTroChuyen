package chatclientapp;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

public class MessageBubble extends JPanel {
    
    private static final int ARC_WIDTH = 20;
    private static final int ARC_HEIGHT = 20;
    private static final int MAX_WIDTH = 400;
    private static final int HORIZONTAL_PADDING = 15;
    private static final int VERTICAL_PADDING = 10;
    
    private final String message;
    private final boolean isMyMessage;
    private JLabel messageLabel;
    private final Integer msgId;
    private String currentKeyword = null; // Keyword đang highlight
    
    // Interface để callback actions
    public interface MessageActionListener {
        void onRecallMessage(int msgId);
        void onForwardMessage(int msgId);
    }
    
    // Constructor cũ (backward compatibility)
    public MessageBubble(String message, boolean isMyMessage) {
        this(message, isMyMessage, null, null);
    }
    
    // Constructor mới với msgId và actionListener
    public MessageBubble(String message, boolean isMyMessage, Integer msgId, 
                        MessageActionListener actionListener) {
        this.message = message;
        this.isMyMessage = isMyMessage;
        this.msgId = msgId;
        
        setOpaque(false);
        setLayout(new java.awt.BorderLayout());
        
        // Tạo label cho text với width constraint và word-break để wrap đúng cách
        Font font = new Font("Segoe UI", Font.PLAIN, 14);
        int contentWidth = MAX_WIDTH - HORIZONTAL_PADDING * 2;
        String formattedText = formatTextWithLineBreaks(message, contentWidth, font);
        messageLabel = new JLabel("<html><body style='width:" + contentWidth + "px; margin:0; padding:0;'><div style='word-wrap: break-word; word-break: break-word; overflow-wrap: break-word;'>" 
                + formattedText + "</div></body></html>");
        messageLabel.setFont(font);
        messageLabel.setForeground(isMyMessage ? Color.WHITE : Color.BLACK);
        messageLabel.setBorder(new EmptyBorder(VERTICAL_PADDING, HORIZONTAL_PADDING, VERTICAL_PADDING, HORIZONTAL_PADDING));
        messageLabel.setVerticalAlignment(SwingConstants.TOP);
        
        add(messageLabel, java.awt.BorderLayout.CENTER);
        
        // Set alignment: tin nhắn của mình bên phải, đối phương bên trái
        if (isMyMessage) {
            setAlignmentX(RIGHT_ALIGNMENT);
        } else {
            setAlignmentX(LEFT_ALIGNMENT);
        }
    }
    
    private String escapeHtml(String text) {
        if (text == null) return "";
        // Lưu ý: KHÔNG replace \n ở đây vì sẽ được xử lý riêng trong formatTextWithLineBreaks
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
    
    private String formatTextWithLineBreaks(String text, int maxWidth, Font font) {
        if (text == null || text.isEmpty()) {
            return escapeHtml(text);
        }
        
        BufferedImage img = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = img.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FontMetrics fm = g2d.getFontMetrics(font);
        g2d.dispose();
        
        StringBuilder result = new StringBuilder();
        StringBuilder currentLine = new StringBuilder();
        int currentLineWidth = 0;
        
        for (char c : text.toCharArray()) {
            if (c == '\n') {
                if (currentLine.length() > 0) {
                    result.append(escapeHtml(currentLine.toString()));
                    currentLine.setLength(0);
                }
                result.append("<br>");
                currentLineWidth = 0;
            } else {
                int charWidth = fm.charWidth(c);
                if (currentLineWidth + charWidth > maxWidth && currentLine.length() > 0) {
                    result.append(escapeHtml(currentLine.toString()));
                    result.append("<br>");
                    currentLine.setLength(0);
                    currentLineWidth = 0;
                }
                currentLine.append(c);
                currentLineWidth += charWidth;
            }
        }
        
        if (currentLine.length() > 0) {
            result.append(escapeHtml(currentLine.toString()));
        }
        
        return result.toString();
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        int width = getWidth();
        int height = getHeight();
        
        Color bubbleColor;
        if (isMyMessage) {
            bubbleColor = new Color(138, 43, 226);
        } else {
            bubbleColor = new Color(240, 240, 240);
        }
        
        g2.setColor(bubbleColor);
        g2.fillRoundRect(0, 0, width, height, ARC_WIDTH, ARC_HEIGHT);
        
        g2.dispose();
    }
    
    @Override
    public Dimension getPreferredSize() {
        int availableWidth = MAX_WIDTH - HORIZONTAL_PADDING * 2;
        
        JLabel tempLabel = new JLabel("<html><div>" + escapeHtml(message) + "</div></html>");
        tempLabel.setFont(messageLabel.getFont());
        Dimension tempSize = tempLabel.getPreferredSize();
        
        int actualTextWidth = tempSize.width;
        int bubbleWidth;
        
        if (actualTextWidth > availableWidth) {
            messageLabel.setSize(new Dimension(availableWidth, Integer.MAX_VALUE));
        } else {
            messageLabel.setSize(new Dimension(actualTextWidth, Integer.MAX_VALUE));
        }
        
        Dimension labelSize = messageLabel.getPreferredSize();
        
        if (actualTextWidth <= availableWidth) {
            bubbleWidth = actualTextWidth + HORIZONTAL_PADDING * 2;
            if (bubbleWidth < 60) {
                bubbleWidth = 60;
            }
        } else {
            bubbleWidth = MAX_WIDTH;
        }
        
        int bubbleHeight = labelSize.height + VERTICAL_PADDING * 2;
        
        return new Dimension(bubbleWidth, bubbleHeight);
    }
    
    @Override
    public Dimension getMaximumSize() {
        Dimension pref = getPreferredSize();
        return new Dimension(MAX_WIDTH, pref.height);
    }
    
    @Override
    public Dimension getMinimumSize() {
        return new Dimension(50, 30);
    }
    
    // Getter cho msgId
    public Integer getMessageId() {
        return msgId;
    }
    
    // Highlight keyword trong message
    public void highlightText(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            // Bỏ highlight
            if (currentKeyword != null) {
                currentKeyword = null;
                updateMessageLabel(message);
            }
            return;
        }
        
        currentKeyword = keyword.trim();
        String highlightedText = highlightKeywordInText(message, currentKeyword);
        updateMessageLabel(highlightedText);
    }
    
    // Bỏ highlight
    public void clearHighlight() {
        if (currentKeyword != null) {
            currentKeyword = null;
            updateMessageLabel(message);
        }
    }
    
    // Update message label với text mới
    private void updateMessageLabel(String text) {
        Font font = new Font("Segoe UI", Font.PLAIN, 14);
        int contentWidth = MAX_WIDTH - HORIZONTAL_PADDING * 2;
        
        // Nếu text đã có <span> tags (đã được highlight), escape HTML nhưng giữ <span> tags
        // Nếu không, format line breaks như bình thường
        String formattedText;
        if (text.contains("<span")) {
            // Text đã có HTML tags, escape HTML nhưng preserve <span> tags
            // Thay \n thành <br> trước khi escape (vì escapeHtmlPreservingSpan không xử lý \n)
            formattedText = escapeHtmlPreservingSpan(text.replace("\n", "<br>"));
        } else {
            // Format line breaks và escape HTML
            formattedText = formatTextWithLineBreaks(text, contentWidth, font);
        }
        
        String htmlText = "<html><body style='width:" + contentWidth + "px; margin:0; padding:0;'><div style='word-wrap: break-word; word-break: break-word; overflow-wrap: break-word;'>" 
                + formattedText + "</div></body></html>";
        
        messageLabel.setText(htmlText);
        revalidate();
        repaint();
    }
    
    // Escape HTML nhưng giữ nguyên <span> tags (cho highlight)
    private String escapeHtmlPreservingSpan(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        
        // Sử dụng regex để tách text thành các phần: text thường và <span>...</span>
        // Pattern: <span style='...'>...</span> (non-greedy để match đúng)
        // Lưu ý: cần match cả single quotes và double quotes trong style attribute
        java.util.regex.Pattern spanPattern = java.util.regex.Pattern.compile(
            "(<span[^>]*>.*?</span>)", 
            java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.DOTALL
        );
        
        java.util.regex.Matcher matcher = spanPattern.matcher(text);
        StringBuilder result = new StringBuilder();
        int lastEnd = 0;
        boolean foundSpan = false;
        
        while (matcher.find()) {
            foundSpan = true;
            // Text trước span tag - escape HTML (nhưng giữ <br> tags)
            String before = text.substring(lastEnd, matcher.start());
            if (!before.isEmpty()) {
                // Escape HTML nhưng giữ <br> tags
                before = escapeHtmlButKeepBr(before);
                result.append(before);
            }
            
            // Span tag - giữ nguyên (không escape)
            // Lấy toàn bộ match bao gồm cả opening và closing tags
            String spanTag = matcher.group(1);
            result.append(spanTag);
            
            lastEnd = matcher.end();
        }
        
        // Text sau span tag cuối cùng - escape HTML (nhưng giữ <br> tags)
        if (lastEnd < text.length()) {
            String after = text.substring(lastEnd);
            if (!after.isEmpty()) {
                // Escape HTML nhưng giữ <br> tags
                after = escapeHtmlButKeepBr(after);
                result.append(after);
            }
        }
        
        // Nếu không có span tag nào được tìm thấy, escape toàn bộ text (nhưng giữ <br>)
        if (!foundSpan) {
            return escapeHtmlButKeepBr(text);
        }
        
        return result.toString();
    }
    
    // Escape HTML nhưng giữ nguyên <br> tags
    private String escapeHtmlButKeepBr(String text) {
        if (text == null) return "";
        // Tạm thời thay <br> bằng placeholder
        text = text.replace("<br>", "___BR_TAG___");
        // Escape HTML
        text = escapeHtml(text);
        // Khôi phục <br>
        text = text.replace("___BR_TAG___", "<br>");
        return text;
    }
    
    // Highlight keyword trong text (case-insensitive)
    private String highlightKeywordInText(String text, String keyword) {
        if (text == null || text.isEmpty() || keyword == null || keyword.isEmpty()) {
            return text;
        }
        
        // Tìm và thay thế (case-insensitive) trong text gốc
        // Sử dụng <span> thay vì <mark> để đảm bảo JLabel render đúng
        try {
            String pattern = "(?i)" + java.util.regex.Pattern.quote(keyword);
            String replacement = "<span style='background-color: yellow; color: black;'>$0</span>";
            
            // Thay thế trong original text
            return text.replaceAll(pattern, replacement);
        } catch (Exception e) {
            // Nếu có lỗi regex, trả về text gốc
            return text;
        }
    }
}
