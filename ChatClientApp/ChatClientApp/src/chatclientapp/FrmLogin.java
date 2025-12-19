package chatclientapp;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import javax.swing.*;

public class FrmLogin extends JFrame {

    // ==== UI control ====
    JTextField txtHost;
    JTextField txtPort;
    JTextField txtUsername;
    JPasswordField txtPassword;
    JButton btnLogin;
    JButton btnRegister;
    JLabel lblStatus;

    // ==== logic ====
    private ChatClient chatClient;
    private ServerListener serverListener;

    public FrmLogin() {
        setTitle("Chat Client - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 260);
        setLocationRelativeTo(null);

        initUI();
    }

    private void initUI() {
        // Panel nhập thông tin
        JPanel pnlCenter = new JPanel(new GridLayout(5, 2, 5, 5));

        pnlCenter.add(new JLabel("Host:"));
        txtHost = new JTextField("localhost");
        pnlCenter.add(txtHost);

        pnlCenter.add(new JLabel("Port:"));
        txtPort = new JTextField("5000");
        pnlCenter.add(txtPort);

        pnlCenter.add(new JLabel("Username:"));
        txtUsername = new JTextField();
        pnlCenter.add(txtUsername);

        pnlCenter.add(new JLabel("Password:"));
        txtPassword = new JPasswordField();
        pnlCenter.add(txtPassword);

        pnlCenter.add(new JLabel("")); // trống
        pnlCenter.add(new JLabel("")); // trống

        add(pnlCenter, BorderLayout.CENTER);

        // Panel button
        JPanel pnlButtons = new JPanel();
        btnLogin = new JButton("Đăng nhập");
        btnRegister = new JButton("Đăng ký");
        pnlButtons.add(btnLogin);
        pnlButtons.add(btnRegister);
        add(pnlButtons, BorderLayout.SOUTH);

        // Status
        lblStatus = new JLabel(" ");
        add(lblStatus, BorderLayout.NORTH);

        // Sự kiện
        btnLogin.addActionListener(this::onLoginClicked);
        btnRegister.addActionListener(this::onRegisterClicked);
    }

    // getter để ServerListener dùng
    public String getInputUsername() {
        return txtUsername.getText().trim();
    }

    private boolean ensureConnected() {
        if (chatClient != null) return true;

        String host = txtHost.getText().trim();
        int port = Integer.parseInt(txtPort.getText().trim());

        chatClient = new ChatClient();
        boolean ok = chatClient.connect(host, port);
        if (!ok) {
            lblStatus.setText("Không kết nối được server!");
            chatClient = null;
            return false;
        }

        // Tạo ServerListener (1 lần) sau khi connect
        serverListener = new ServerListener(chatClient, this);
        serverListener.start();

        return true;
    }

    private void onLoginClicked(ActionEvent e) {
        if (!ensureConnected()) return;

        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Nhập đủ Username & Password");
            return;
        }

        String line = "LOGIN|" + username + "|" + password;
        chatClient.sendLine(line);
    }

    private void onRegisterClicked(ActionEvent e) {
        if (!ensureConnected()) return;

        String username = txtUsername.getText().trim();
        String password = new String(txtPassword.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            lblStatus.setText("Nhập đủ Username & Password");
            return;
        }

        String line = "REGISTER|" + username + "|" + password;
        chatClient.sendLine(line);
    }

    // ==== được ServerListener gọi ====
    public void showStatus(String text) {
        lblStatus.setText(text);
    }

    public void openChatWindow(ChatClient client) {
        FrmChat frm = new FrmChat(client);
        frm.setVisible(true);
        this.dispose(); // đóng form login
    }
}
