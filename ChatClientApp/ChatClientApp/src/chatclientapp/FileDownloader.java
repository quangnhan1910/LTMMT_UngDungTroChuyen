package chatclientapp;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class FileDownloader {
    private static final String DOWNLOAD_DIR = "downloads/";
    private static final Map<String, StringBuilder> fileChunks = new HashMap<>();
    private static final Map<String, FileDownloadInfo> fileDownloads = new HashMap<>();
    
    private static class FileDownloadInfo {
        String fileName;
        int totalChunks;
        int receivedChunks;
        
        FileDownloadInfo(String fileName, int totalChunks) {
            this.fileName = fileName;
            this.totalChunks = totalChunks;
            this.receivedChunks = 0;
        }
    }
    
    // Bắt đầu download file
    public static void startDownload(String filePath, String fileName, int totalChunks) {
        String fileKey = filePath;
        fileChunks.put(fileKey, new StringBuilder());
        fileDownloads.put(fileKey, new FileDownloadInfo(fileName, totalChunks));
    }
    
    // Nhận chunk
    public static void receiveChunk(String filePath, int chunkIndex, String chunk) {
        String fileKey = filePath;
        if (fileChunks.containsKey(fileKey)) {
            fileChunks.get(fileKey).append(chunk);
            FileDownloadInfo info = fileDownloads.get(fileKey);
            if (info != null) {
                info.receivedChunks++;
            }
        }
    }
    
    // Hoàn thành download và lưu file
    public static String finishDownload(String filePath) {
        String fileKey = filePath;
        
        if (!fileChunks.containsKey(fileKey) || !fileDownloads.containsKey(fileKey)) {
            return null;
        }
        
        FileDownloadInfo info = fileDownloads.get(fileKey);
        if (info.receivedChunks != info.totalChunks) {
            // Chưa nhận đủ chunks
            fileChunks.remove(fileKey);
            fileDownloads.remove(fileKey);
            return null;
        }
        
        // Ghép tất cả chunks
        String fullBase64 = fileChunks.get(fileKey).toString();
        fileChunks.remove(fileKey);
        fileDownloads.remove(fileKey);
        
        try {
            // Tạo thư mục downloads nếu chưa có
            File downloadDir = new File(DOWNLOAD_DIR);
            if (!downloadDir.exists()) {
                downloadDir.mkdirs();
            }
            
            // Tạo tên file local (lấy tên từ server path)
            String localFileName = info.fileName;
            if (localFileName == null || localFileName.isEmpty()) {
                // Lấy tên từ filePath nếu không có fileName
                int lastSlash = filePath.lastIndexOf('/');
                if (lastSlash >= 0) {
                    localFileName = filePath.substring(lastSlash + 1);
                } else {
                    localFileName = "file_" + System.currentTimeMillis();
                }
            }
            
            String localPath = DOWNLOAD_DIR + localFileName;
            
            // Decode base64 và lưu file
            byte[] fileData = Base64.getDecoder().decode(fullBase64);
            try (FileOutputStream fos = new FileOutputStream(localPath)) {
                fos.write(fileData);
            }
            
            return localPath;
            
        } catch (Exception ex) {
            System.out.println("Lỗi lưu file: " + ex.getMessage());
            ex.printStackTrace();
            return null;
        }
    }
    
    // Kiểm tra file đã được download chưa
    public static String getLocalPath(String serverPath, String fileName) {
        // Kiểm tra xem file đã có trong downloads chưa
        String localFileName = fileName;
        if (localFileName == null || localFileName.isEmpty()) {
            int lastSlash = serverPath.lastIndexOf('/');
            if (lastSlash >= 0) {
                localFileName = serverPath.substring(lastSlash + 1);
            } else {
                return null;
            }
        }
        
        String localPath = DOWNLOAD_DIR + localFileName;
        File localFile = new File(localPath);
        if (localFile.exists()) {
            return localPath;
        }
        
        return null;
    }
}

