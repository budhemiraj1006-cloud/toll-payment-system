package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.TicketAttachment;
import com.example.toll_plaza_system.repository.TicketAttachmentRepository;
import com.example.toll_plaza_system.service.FileUploadService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.security.Principal;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;
import org.springframework.beans.factory.annotation.Autowired;

@Controller
@RequestMapping("/api/attachments")
public class FileAttachmentController {

    private static final Logger logger = Logger.getLogger(FileAttachmentController.class.getName());
    
    @Autowired
    private FileUploadService fileUploadService;
    @Autowired
    private TicketAttachmentRepository ticketAttachmentRepository;

    // Upload file for support ticket
    @PostMapping("/upload")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> uploadFile(@RequestParam("file") MultipartFile file,
                                                         Principal principal) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Validate file
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "Please select a file to upload");
                return ResponseEntity.badRequest().body(response);
            }

            // Store file temporarily (will be associated with ticket later)
            String storedFilename = fileUploadService.storeFile(file, "support-attachments");
            
            response.put("success", true);
            response.put("filename", file.getOriginalFilename());
            response.put("storedFilename", storedFilename);
            response.put("size", file.getSize());
            response.put("contentType", file.getContentType());
            response.put("message", "File uploaded successfully");
            
            return ResponseEntity.ok(response);
            
        } catch (IOException e) {
            logger.severe("Error uploading file for user: " + principal.getName() + " - " + e.getMessage());
            response.put("success", false);
            response.put("message", "Failed to upload file: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Download attachment
    @GetMapping("/download/{attachmentId}")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long attachmentId,
                                               Principal principal) {
        try {
            TicketAttachment attachment = ticketAttachmentRepository.findById(attachmentId)
                .orElse(null);
                
            if (attachment == null || attachment.isDeleted()) {
                return ResponseEntity.notFound().build();
            }

            // Check if user has access to this attachment
            if (!hasAccessToAttachment(attachment, principal)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            // Get file path
            Path filePath = fileUploadService.getFilePathAsPath("support-attachments", 
                attachment.getStoredFilename());
            
            Resource resource = new UrlResource(filePath.toUri());
            
            if (!resource.exists() || !resource.isReadable()) {
                logger.warning("File not found or not readable: " + filePath);
                return ResponseEntity.notFound().build();
            }

            // Determine content type
            String contentType = attachment.getContentType();
            if (contentType == null || contentType.isEmpty()) {
                contentType = "application/octet-stream";
            }

            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment; filename=\"" + attachment.getOriginalFilename() + "\"")
                .body(resource);
                
        } catch (MalformedURLException e) {
            logger.severe("Error downloading attachment " + attachmentId + " - " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // View image attachment (for inline display)
    @GetMapping("/view/{attachmentId}")
    public ResponseEntity<Resource> viewFile(@PathVariable Long attachmentId,
                                           Principal principal) {
        try {
            TicketAttachment attachment = ticketAttachmentRepository.findById(attachmentId)
                .orElse(null);
                
            if (attachment == null || attachment.isDeleted()) {
                return ResponseEntity.notFound().build();
            }

            // Check if user has access to this attachment
            if (!hasAccessToAttachment(attachment, principal)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            // Only allow viewing of images
            if (!attachment.isImage()) {
                return ResponseEntity.badRequest().build();
            }

            // Get file path
            Path filePath = fileUploadService.getFilePathAsPath("support-attachments", 
                attachment.getStoredFilename());
            
            Resource resource = new UrlResource(filePath.toUri());
            
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }

            // Determine content type
            String contentType = attachment.getContentType();
            if (contentType == null || contentType.isEmpty()) {
                contentType = "image/jpeg"; // fallback
            }

            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CACHE_CONTROL, "max-age=3600")
                .body(resource);
                
        } catch (MalformedURLException e) {
            logger.severe("Error viewing attachment " + attachmentId + " - " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Delete attachment (soft delete)
    @DeleteMapping("/{attachmentId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deleteAttachment(@PathVariable Long attachmentId,
                                                              Principal principal) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            TicketAttachment attachment = ticketAttachmentRepository.findById(attachmentId)
                .orElse(null);
                
            if (attachment == null || attachment.isDeleted()) {
                response.put("success", false);
                response.put("message", "Attachment not found");
                return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
            }

            // Check if user has access to delete this attachment
            if (!hasDeleteAccessToAttachment(attachment, principal)) {
                response.put("success", false);
                response.put("message", "Access denied");
                return new ResponseEntity<>(response, HttpStatus.FORBIDDEN);
            }

            // Soft delete the attachment
            attachment.setDeleted(true);
            ticketAttachmentRepository.save(attachment);
            
            response.put("success", true);
            response.put("message", "Attachment deleted successfully");
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            logger.severe("Error deleting attachment " + attachmentId + " - " + e.getMessage());
            response.put("success", false);
            response.put("message", "Failed to delete attachment");
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Get attachment info
    @GetMapping("/{attachmentId}/info")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getAttachmentInfo(@PathVariable Long attachmentId,
                                                               Principal principal) {
        try {
            TicketAttachment attachment = ticketAttachmentRepository.findById(attachmentId)
                .orElse(null);
                
            if (attachment == null || attachment.isDeleted()) {
                return ResponseEntity.notFound().build();
            }

            // Check if user has access to this attachment
            if (!hasAccessToAttachment(attachment, principal)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }

            Map<String, Object> info = new HashMap<>();
            info.put("id", attachment.getAttachmentId());
            info.put("originalFilename", attachment.getOriginalFilename());
            info.put("contentType", attachment.getContentType());
            info.put("fileSize", attachment.getFileSize());
            info.put("formattedFileSize", attachment.getFormattedFileSize());
            info.put("isImage", attachment.isImage());
            info.put("fileExtension", attachment.getFileExtension());
            info.put("uploaderName", attachment.getUploaderName());
            info.put("uploaderType", attachment.getUploaderType());
            info.put("uploadedAt", attachment.getUploadedAt());
            
            return ResponseEntity.ok(info);
            
        } catch (Exception e) {
            logger.severe("Error getting attachment info " + attachmentId + " - " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // Private helper methods
    private boolean hasAccessToAttachment(TicketAttachment attachment, Principal principal) {
        // Users can access attachments from their own tickets
        if (attachment.getSupportTicket().getUser().getUsername().equals(principal.getName())) {
            return true;
        }
        
        // Admins can access all attachments
        // Note: This is a simplified check. In a real system, you'd verify admin role properly
        return isAdmin(principal);
    }

    private boolean hasDeleteAccessToAttachment(TicketAttachment attachment, Principal principal) {
        // Users can only delete their own uploaded attachments from active tickets
        if (attachment.getUploadedByUser() != null && 
            attachment.getUploadedByUser().getUsername().equals(principal.getName()) &&
            attachment.getSupportTicket().isActive()) {
            return true;
        }
        
        // Admins can delete any attachment
        return isAdmin(principal);
    }

    private boolean isAdmin(Principal principal) {
        // This is a simplified check. In a real system, you'd check the user's roles properly
        // For now, we'll assume admin emails are in the administrators table
        return principal.getName().contains("@") && 
               ticketAttachmentRepository.findById(1L).isPresent(); // Placeholder check
    }
}