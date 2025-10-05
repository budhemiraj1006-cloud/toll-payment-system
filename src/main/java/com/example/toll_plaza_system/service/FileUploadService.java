package com.example.toll_plaza_system.service;

import java.util.logging.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class FileUploadService {

    private static final Logger logger = Logger.getLogger(FileUploadService.class.getName());

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Value("${app.upload.max-file-size:10485760}") // 10MB default
    private long maxFileSize;

    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList(
        "jpg", "jpeg", "png", "gif", "bmp", // Images
        "pdf", // Documents
        "doc", "docx", "xls", "xlsx", "ppt", "pptx", // Office
        "txt", "rtf", // Text files
        "zip", "rar", "7z" // Archives
    );

    public String storeFile(MultipartFile file, String subDirectory) throws IOException {
        // Validate file
        validateFile(file);

        // Create directory structure
        Path uploadPath = createDirectoryStructure(subDirectory);

        // Generate unique filename
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String uniqueFilename = generateUniqueFilename(extension);

        // Store file
        Path targetPath = uploadPath.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        logger.info("Successfully stored file: " + originalFilename + " as " + uniqueFilename);
        return uniqueFilename;
    }

    public String getFilePath(String subDirectory, String filename) {
        return Paths.get(uploadDir, subDirectory, filename).toString();
    }

    public Path getFilePathAsPath(String subDirectory, String filename) {
        return Paths.get(uploadDir, subDirectory, filename);
    }

    public boolean deleteFile(String subDirectory, String filename) {
        try {
            Path filePath = Paths.get(uploadDir, subDirectory, filename);
            Files.deleteIfExists(filePath);
            logger.info("Successfully deleted file: " + filename);
            return true;
        } catch (IOException e) {
            logger.severe("Failed to delete file: " + filename + " - " + e.getMessage());
            return false;
        }
    }

    private void validateFile(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("File is empty");
        }

        if (file.getSize() > maxFileSize) {
            throw new IOException("File size exceeds maximum allowed size of " + (maxFileSize / 1024 / 1024) + "MB");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || filename.trim().isEmpty()) {
            throw new IOException("Invalid filename");
        }

        String extension = getFileExtension(filename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IOException("File type not allowed. Allowed types: " + String.join(", ", ALLOWED_EXTENSIONS));
        }

        // Check for malicious content (basic check)
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new IOException("Invalid filename contains path traversal characters");
        }
    }

    private Path createDirectoryStructure(String subDirectory) throws IOException {
        LocalDateTime now = LocalDateTime.now();
        String yearMonth = now.format(DateTimeFormatter.ofPattern("yyyy/MM"));
        
        Path uploadPath = Paths.get(uploadDir, subDirectory, yearMonth);
        Files.createDirectories(uploadPath);
        
        return uploadPath;
    }

    private String generateUniqueFilename(String extension) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        return timestamp + "_" + uuid + "." + extension;
    }

    private String getFileExtension(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return "";
        }
        
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex + 1);
        }
        return "";
    }
}