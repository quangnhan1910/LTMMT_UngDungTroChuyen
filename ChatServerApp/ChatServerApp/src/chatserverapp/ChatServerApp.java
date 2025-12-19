package chatserverapp;

import javax.swing.SwingUtilities;

public class ChatServerApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FrmServer frm = new FrmServer();
            frm.setVisible(true);
        });
    }
}
