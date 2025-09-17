package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.dto.ProfileDTO;
import com.example.toll_plaza_system.dto.ProfileUpdateDTO;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class UserProfileService {
    
    private static final Logger logger = LoggerFactory.getLogger(UserProfileService.class);
    
    @Autowired
    private UserRepository userRepository;
    
    @Value("${app.upload.dir:${user.home}/toll-plaza-uploads}")
    private String uploadDir;
    
    @Value("${app.upload.profile-photos:profile-photos}")
    private String profilePhotosDir;
    
    // Allowed image file extensions
    private static final List<String> ALLOWED_EXTENSIONS = Arrays.asList("jpg", "jpeg", "png", "gif");
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB
    
    /**
     * Get current user's profile
     */
    public ProfileDTO getCurrentUserProfile() {
        User user = getCurrentUser();
        return convertToProfileDTO(user);
    }
    
    /**
     * Update current user's profile
     */
    public ProfileDTO updateProfile(ProfileUpdateDTO profileUpdateDTO) {
        User user = getCurrentUser();
        
        // Update user fields
        user.setFullName(profileUpdateDTO.getFullName());
        user.setEmail(profileUpdateDTO.getEmail());
        user.setPhoneNumber(profileUpdateDTO.getPhoneNumber());
        user.setCurrentAddress(profileUpdateDTO.getCurrentAddress());
        user.setCurrentCity(profileUpdateDTO.getCurrentCity());
        user.setCurrentState(profileUpdateDTO.getCurrentState());
        user.setLatitude(profileUpdateDTO.getLatitude());
        user.setLongitude(profileUpdateDTO.getLongitude());
        
        User savedUser = userRepository.save(user);
        logger.info("Profile updated for user: {}", savedUser.getUsername());
        
        return convertToProfileDTO(savedUser);
    }
    
    /**
     * Upload profile photo
     */
    public ProfileDTO uploadProfilePhoto(MultipartFile file) throws IOException {
        User user = getCurrentUser();
        
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload");
        }
        
        // Validate file size
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File size must be less than 5MB");
        }
        
        // Validate file extension
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new IllegalArgumentException("Invalid file name");
        }
        
        String extension = getFileExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Only JPG, JPEG, PNG, and GIF files are allowed");
        }
        
        // Create upload directory if it doesn't exist
        Path uploadPath = Paths.get(uploadDir, profilePhotosDir);
        Files.createDirectories(uploadPath);
        
        // Generate unique filename
        String filename = user.getId() + "_" + UUID.randomUUID().toString() + "." + extension;
        Path filePath = uploadPath.resolve(filename);
        
        // Delete old profile photo if exists
        if (user.getProfilePhotoPath() != null && !user.getProfilePhotoPath().isEmpty()) {
            deleteOldProfilePhoto(user.getProfilePhotoPath());
        }
        
        // Save the file
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        
        // Update user profile photo path (store relative path)
        String relativePath = profilePhotosDir + "/" + filename;
        user.setProfilePhotoPath(relativePath);
        
        User savedUser = userRepository.save(user);
        logger.info("Profile photo uploaded for user: {}", savedUser.getUsername());
        
        return convertToProfileDTO(savedUser);
    }
    
    /**
     * Delete profile photo
     */
    public ProfileDTO deleteProfilePhoto() {
        User user = getCurrentUser();
        
        if (user.getProfilePhotoPath() != null && !user.getProfilePhotoPath().isEmpty()) {
            deleteOldProfilePhoto(user.getProfilePhotoPath());
            user.setProfilePhotoPath(null);
            
            User savedUser = userRepository.save(user);
            logger.info("Profile photo deleted for user: {}", savedUser.getUsername());
            
            return convertToProfileDTO(savedUser);
        }
        
        return convertToProfileDTO(user);
    }
    
    /**
     * Deactivate user account (soft delete)
     */
    public void deactivateAccount() {
        User user = getCurrentUser();
        user.setEnabled(false);
        
        userRepository.save(user);
        logger.info("Account deactivated for user: {}", user.getUsername());
    }
    
    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        
        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isEmpty()) {
            throw new IllegalStateException("Current user not found");
        }
        
        return userOptional.get();
    }
    
    /**
     * Convert User entity to ProfileDTO
     */
    private ProfileDTO convertToProfileDTO(User user) {
        return new ProfileDTO(
            user.getId(),
            user.getUsername(),
            user.getEmail(),
            user.getFullName(),
            user.getPhoneNumber(),
            user.getCurrentAddress(),
            user.getCurrentCity(),
            user.getCurrentState(),
            user.getProfilePhotoPath(),
            user.getWalletBalance(),
            user.isEnabled(),
            user.getLatitude(),
            user.getLongitude()
        );
    }
    
    /**
     * Get file extension from filename
     */
    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1);
    }
    
    /**
     * Delete old profile photo file
     */
    private void deleteOldProfilePhoto(String photoPath) {
        try {
            Path oldFilePath = Paths.get(uploadDir, photoPath);
            if (Files.exists(oldFilePath)) {
                Files.delete(oldFilePath);
                logger.info("Old profile photo deleted: {}", photoPath);
            }
        } catch (IOException e) {
            logger.warn("Failed to delete old profile photo: {}", photoPath, e);
        }
    }
    
    /**
     * Check if email is already taken by another user
     */
    public boolean isEmailTakenByAnotherUser(String email) {
        User currentUser = getCurrentUser();
        Optional<User> existingUser = userRepository.findByEmail(email);
        
        return existingUser.isPresent() && !existingUser.get().getId().equals(currentUser.getId());
    }
}
