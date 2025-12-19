package chatserverapp;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Base64;

public class FileRepository {
    // Lấy đường dẫn tuyệt đối của thư mục uploads
    private static String getUploadDir() {
        // Lấy đường dẫn của project (nơi chứa src/)
        String projectPath = System.getProperty("user.dir");
        // Nếu đang chạy từ build/classes/, quay về project root
        if (projectPath.endsWith("build") || projectPath.endsWith("build\\classes") || 
            projectPath.endsWith("build/classes")) {
            File currentDir = new File(projectPath);
            projectPath = currentDir.getParentFile().getParent();
        }
        String uploadPath = projectPath + File.separator + "uploads" + File.separator;
        // Tạo thư mục nếu chưa có
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
            System.out.println("Đã tạo thư mục uploads: " + uploadPath);
        }
        return uploadPath;
    }
    
    // Lưu file vào thư mục uploads
    public static String saveFile(String username, String fileName, 
                                  long fileSize, String fileType, 
                                  String base64Data) {
        try {
            String uploadDir = getUploadDir();
            
            // Tạo tên file unique (timestamp + original name)
            String uniqueFileName = System.currentTimeMillis() + "_" + fileName;
            String absolutePath = uploadDir + uniqueFileName;
            
            // Decode base64 và lưu file
            byte[] fileData = Base64.getDecoder().decode(base64Data);
            try (FileOutputStream fos = new FileOutputStream(absolutePath)) {
                fos.write(fileData);
            }
            
            // Trả về đường dẫn tương đối để lưu vào database
            return "uploads/" + uniqueFileName;
        } catch (Exception ex) {
            System.out.println("Lưu file lỗi: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        }
    }
    
    // Lấy đường dẫn tuyệt đối từ đường dẫn tương đối
    public static String getAbsolutePath(String relativePath) {
        String projectPath = System.getProperty("user.dir");
        // Nếu đang chạy từ build/classes/, quay về project root
        if (projectPath.endsWith("build") || projectPath.endsWith("build\\classes") || 
            projectPath.endsWith("build/classes")) {
            File currentDir = new File(projectPath);
            projectPath = currentDir.getParentFile().getParent();
        }
        return projectPath + File.separator + relativePath.replace("/", File.separator);
    }
    
    // Lưu thông tin file vào database
    public static int saveFileInfo(String username, String fileName, 
                                   String filePath, long fileSize, 
                                   String fileType) {
        String sql = """
            INSERT INTO files(file_name, file_path, file_size, file_type, uploaded_by_user_id)
            SELECT ?, ?, ?, ?, u.user_id
            FROM users u
            WHERE u.username = ?;
            """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, 
                 PreparedStatement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, fileName);
            ps.setString(2, filePath);
            ps.setLong(3, fileSize);
            ps.setString(4, fileType);
            ps.setString(5, username);
            
            ps.executeUpdate();
            
            // Lấy file_id vừa tạo
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception ex) {
            System.out.println("Lưu thông tin file lỗi: " + ex.getMessage());
            ex.printStackTrace();
        }
        return -1;
    }
    
    // Lấy thông tin file từ file_id
    public static FileInfo getFileInfo(int fileId) {
        String sql = """
            SELECT file_name, file_path, file_size, file_type
            FROM files
            WHERE file_id = ?;
            """;

        try (Connection conn = DbConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, fileId);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new FileInfo(
                        rs.getString("file_name"),
                        rs.getString("file_path"),
                        rs.getLong("file_size"),
                        rs.getString("file_type")
                    );
                }
            }
        } catch (Exception ex) {
            System.out.println("Lấy thông tin file lỗi: " + ex.getMessage());
        }
        return null;
    }
    
    // Class để chứa thông tin file
    public static class FileInfo {
        public final String fileName;
        public final String filePath;
        public final long fileSize;
        public final String fileType;
        
        public FileInfo(String fileName, String filePath, long fileSize, String fileType) {
            this.fileName = fileName;
            this.filePath = filePath;
            this.fileSize = fileSize;
            this.fileType = fileType;
        }
    }
}

