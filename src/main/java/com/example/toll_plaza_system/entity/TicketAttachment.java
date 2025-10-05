package com.example.toll_plaza_system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.CreationTimestamp;
import com.tollplaza.management.entity.Administrator;

import java.time.LocalDateTime;

@Entity
@Table(name = "ticket_attachments")
public class TicketAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attachment_id")
    private Long attachmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket supportTicket;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "response_id")
    private TicketResponse ticketResponse;

    @NotBlank(message = "Original filename is required")
    @Size(max = 255, message = "Filename cannot exceed 255 characters")
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @NotBlank(message = "Stored filename is required")
    @Size(max = 255, message = "Stored filename cannot exceed 255 characters")
    @Column(name = "stored_filename", nullable = false, length = 255)
    private String storedFilename;

    @NotBlank(message = "File path is required")
    @Size(max = 500, message = "File path cannot exceed 500 characters")
    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Size(max = 100, message = "Content type cannot exceed 100 characters")
    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_user_id")
    private User uploadedByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_admin_id")
    private Administrator uploadedByAdmin;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    @Column(name = "is_deleted")
    private boolean isDeleted = false;

    // Helper methods
    public String getFormattedFileSize() {
        if (fileSize == null) {
            return "Unknown";
        }
        
        double size = fileSize.doubleValue();
        if (size < 1024) {
            return String.format("%.0f B", size);
        } else if (size < 1024 * 1024) {
            return String.format("%.1f KB", size / 1024);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.1f MB", size / (1024 * 1024));
        } else {
            return String.format("%.1f GB", size / (1024 * 1024 * 1024));
        }
    }

    public String getFileExtension() {
        if (originalFilename == null) {
            return "";
        }
        int lastDotIndex = originalFilename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < originalFilename.length() - 1) {
            return originalFilename.substring(lastDotIndex + 1).toLowerCase();
        }
        return "";
    }

    public String getFileIconClass() {
        String extension = getFileExtension();
        switch (extension) {
            case "pdf":
                return "fas fa-file-pdf text-danger";
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "bmp":
                return "fas fa-file-image text-primary";
            case "doc":
            case "docx":
                return "fas fa-file-word text-primary";
            case "xls":
            case "xlsx":
                return "fas fa-file-excel text-success";
            case "txt":
                return "fas fa-file-alt text-secondary";
            case "zip":
            case "rar":
            case "7z":
                return "fas fa-file-archive text-warning";
            default:
                return "fas fa-file text-secondary";
        }
    }

    public boolean isImage() {
        String extension = getFileExtension();
        return extension.equals("jpg") || extension.equals("jpeg") || 
               extension.equals("png") || extension.equals("gif") || 
               extension.equals("bmp");
    }

    public String getUploaderName() {
        if (uploadedByUser != null) {
            return uploadedByUser.getFullName();
        } else if (uploadedByAdmin != null) {
            return uploadedByAdmin.getName();
        }
        return "Unknown";
    }

    public String getUploaderType() {
        if (uploadedByUser != null) {
            return "User";
        } else if (uploadedByAdmin != null) {
            return "Admin";
        }
        return "Unknown";
    }
    
    // Constructors
    public TicketAttachment() {}
    
    public TicketAttachment(SupportTicket supportTicket, String originalFilename, String storedFilename) {
        this.supportTicket = supportTicket;
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
    }
    
    // Getters and Setters
    public Long getAttachmentId() { return attachmentId; }
    public void setAttachmentId(Long attachmentId) { this.attachmentId = attachmentId; }
    
    public SupportTicket getSupportTicket() { return supportTicket; }
    public void setSupportTicket(SupportTicket supportTicket) { this.supportTicket = supportTicket; }
    
    public TicketResponse getTicketResponse() { return ticketResponse; }
    public void setTicketResponse(TicketResponse ticketResponse) { this.ticketResponse = ticketResponse; }
    
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    
    public String getStoredFilename() { return storedFilename; }
    public void setStoredFilename(String storedFilename) { this.storedFilename = storedFilename; }
    
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    
    public User getUploadedByUser() { return uploadedByUser; }
    public void setUploadedByUser(User uploadedByUser) { this.uploadedByUser = uploadedByUser; }
    
    public Administrator getUploadedByAdmin() { return uploadedByAdmin; }
    public void setUploadedByAdmin(Administrator uploadedByAdmin) { this.uploadedByAdmin = uploadedByAdmin; }
    
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    
    public boolean isDeleted() { return isDeleted; }
    public void setDeleted(boolean deleted) { this.isDeleted = deleted; }
}
