package chatserverapp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {

    private static final String URL = "jdbc:mysql://localhost:3306/chatappdb?useUnicode=true&characterEncoding=UTF-8";
    private static final String USER = "root";      // đổi nếu bạn dùng user khác
    private static final String PASSWORD = "";      // nếu có mật khẩu thì điền vào

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
