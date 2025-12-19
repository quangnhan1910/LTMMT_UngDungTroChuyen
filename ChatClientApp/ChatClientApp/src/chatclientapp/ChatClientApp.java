package chatclientapp;

import javax.swing.SwingUtilities;

public class ChatClientApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FrmLogin frm = new FrmLogin();
            frm.setVisible(true);
        });
    }
}
