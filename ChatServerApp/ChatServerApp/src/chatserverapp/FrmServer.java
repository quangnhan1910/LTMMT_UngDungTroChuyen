package chatserverapp;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import javax.swing.*;

public class FrmServer extends JFrame implements ServerLogListener {

    private JTextField txtPort;
    private JButton btnStart;
    private JButton btnStop;
    private JTextArea txtLog;

    private ChatServer chatServer;
    private Thread serverThread;

    public FrmServer() {
        setTitle("Chat Server");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 400);
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        // ===== Thanh trên: Port + Start/Stop =====
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));

        top.add(new JLabel("Port:"));
        txtPort = new JTextField("5000", 6);
        top.add(txtPort);

        btnStart = new JButton("Start Server");
        btnStop = new JButton("Stop Server");
        btnStop.setEnabled(false);

        top.add(btnStart);
        top.add(btnStop);

        add(top, BorderLayout.NORTH);

        // ===== Khu Log =====
        txtLog = new JTextArea();
        txtLog.setEditable(false);
        JScrollPane scroll = new JScrollPane(txtLog);
        add(scroll, BorderLayout.CENTER);

        // ===== Sự kiện =====
        btnStart.addActionListener(this::onStartClicked);
        btnStop.addActionListener(this::onStopClicked);
    }

    private void onStartClicked(ActionEvent e) {
        int port;
        try {
            port = Integer.parseInt(txtPort.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Port phải là số nguyên!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            return;
        }

        btnStart.setEnabled(false);
        btnStop.setEnabled(true);
        appendLog("Đang khởi động server...");

        chatServer = new ChatServer(port, this);

        serverThread = new Thread(() -> {
            chatServer.startServer();
        });
        serverThread.start();
    }

    private void onStopClicked(ActionEvent e) {
        if (chatServer != null) {
            chatServer.stopServer();
            appendLog("Đã gửi lệnh dừng server.");
        }
        btnStart.setEnabled(true);
        btnStop.setEnabled(false);
    }

    // ==== Implement ServerLogListener ====
    @Override
    public void onLog(String message) {
        appendLog(message);
    }

    private void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            txtLog.append(message + "\n");
            txtLog.setCaretPosition(txtLog.getDocument().getLength());
        });
    }
}
