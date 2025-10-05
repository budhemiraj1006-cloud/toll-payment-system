package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.service.PasswordResetService;
import com.example.toll_plaza_system.service.PasswordResetService.ForgotPasswordResult;
import com.example.toll_plaza_system.service.PasswordResetService.TokenValidationResult;
import com.example.toll_plaza_system.service.PasswordResetService.PasswordResetResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/password-reset")
public class ForgotPasswordController {
    
    private static final Logger log = LoggerFactory.getLogger(ForgotPasswordController.class);
    
    private final PasswordResetService passwordResetService;
    
    public ForgotPasswordController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }
    
    // DTOs for form handling
    
    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        private String email;
        
        // Getters and setters
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
    }
    
    public static class ResetPasswordRequest {
        @NotBlank(message = "Token is required")
        private String token;
        
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be between 8 and 100 characters")
        private String newPassword;
        
        @NotBlank(message = "Password confirmation is required")
        private String confirmPassword;
        
        // Getters and setters
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
        
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
        
        public String getConfirmPassword() { return confirmPassword; }
        public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    }
    
    // Web pages
    
    /**
     * Display forgot password form
     */
    @GetMapping("/forgot")
    public String showForgotPasswordForm(Model model) {
        model.addAttribute("forgotPasswordRequest", new ForgotPasswordRequest());
        model.addAttribute("pageTitle", "Forgot Password");
        model.addAttribute("currentYear", LocalDateTime.now().getYear());
        return "auth/forgot-password";
    }
    
    /**
     * Process forgot password form submission
     */
    @PostMapping("/forgot")
    public String processForgotPassword(
            @Valid @ModelAttribute ForgotPasswordRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        log.info("Processing forgot password request for email: {}", request.getEmail());
        
        // Check for validation errors
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Forgot Password");
            model.addAttribute("currentYear", LocalDateTime.now().getYear());
            return "auth/forgot-password";
        }
        
        // Get client information
        String ipAddress = getClientIpAddress(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        
        // Process the request
        ForgotPasswordResult result = passwordResetService.processForgotPasswordRequest(
            request.getEmail(), ipAddress, userAgent);
        
        if (result.isSuccess()) {
            redirectAttributes.addFlashAttribute("successMessage", result.getMessage());
            log.info("Forgot password request processed successfully for email: {}", request.getEmail());
        } else {
            switch (result.getStatus()) {
                case RATE_LIMITED:
                    model.addAttribute("errorMessage", result.getMessage());
                    model.addAttribute("pageTitle", "Forgot Password");
                    model.addAttribute("currentYear", LocalDateTime.now().getYear());
                    return "auth/forgot-password";
                    
                case ACCOUNT_DISABLED:
                    redirectAttributes.addFlashAttribute("errorMessage", "Your account is disabled. Please contact support.");
                    return "redirect:/login";
                    
                default:
                    model.addAttribute("errorMessage", result.getMessage());
                    model.addAttribute("pageTitle", "Forgot Password");
                    model.addAttribute("currentYear", LocalDateTime.now().getYear());
                    return "auth/forgot-password";
            }
        }
        
        return "redirect:/password-reset/forgot?sent=true";
    }
    
    /**
     * Display password reset form
     */
    @GetMapping("/reset")
    public String showResetPasswordForm(
            @RequestParam("token") String token,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        log.info("Displaying reset password form for token: {}", token);
        
        // Validate token
        TokenValidationResult validation = passwordResetService.validateResetToken(token);
        if (!validation.isValid()) {
            log.warn("Invalid reset token provided: {}", token);
            redirectAttributes.addFlashAttribute("errorMessage", validation.getMessage());
            return "redirect:/login";
        }
        
        // Create form object
        ResetPasswordRequest resetRequest = new ResetPasswordRequest();
        resetRequest.setToken(token);
        
        model.addAttribute("resetPasswordRequest", resetRequest);
        model.addAttribute("pageTitle", "Reset Password");
        model.addAttribute("currentYear", LocalDateTime.now().getYear());
        model.addAttribute("user", validation.getUser());
        model.addAttribute("tokenExpiry", validation.getToken().getExpiresAt()
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")));
        
        return "auth/reset-password";
    }
    
    /**
     * Process password reset form submission
     */
    @PostMapping("/reset")
    public String processPasswordReset(
            @Valid @ModelAttribute ResetPasswordRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        
        log.info("Processing password reset for token: {}", request.getToken());
        
        // Check password confirmation
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "error.confirmPassword", 
                "Password confirmation does not match");
        }
        
        // Check for validation errors
        if (bindingResult.hasErrors()) {
            // Re-validate token for display
            TokenValidationResult validation = passwordResetService.validateResetToken(request.getToken());
            if (!validation.isValid()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Reset token is no longer valid");
                return "redirect:/login";
            }
            
            model.addAttribute("pageTitle", "Reset Password");
            model.addAttribute("currentYear", LocalDateTime.now().getYear());
            model.addAttribute("user", validation.getUser());
            model.addAttribute("tokenExpiry", validation.getToken().getExpiresAt()
                .format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")));
            return "auth/reset-password";
        }
        
        // Process password reset
        PasswordResetResult result = passwordResetService.resetPassword(
            request.getToken(), request.getNewPassword());
        
        if (result.isSuccess()) {
            redirectAttributes.addFlashAttribute("successMessage", 
                "Your password has been reset successfully. Please login with your new password.");
            log.info("Password reset successful for token: {}", request.getToken());
            return "redirect:/login";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", result.getMessage());
            return "redirect:/login";
        }
    }
    
    // API endpoints for AJAX requests
    
    /**
     * API endpoint to initiate forgot password (for AJAX calls)
     */
    @PostMapping("/api/forgot")
    @ResponseBody
    public ResponseEntity<ApiResponse> forgotPasswordApi(
            @RequestBody @Valid ForgotPasswordRequest request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest) {
        
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Please provide a valid email address", null));
        }
        
        String ipAddress = getClientIpAddress(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        
        ForgotPasswordResult result = passwordResetService.processForgotPasswordRequest(
            request.getEmail(), ipAddress, userAgent);
        
        if (result.isSuccess()) {
            return ResponseEntity.ok(new ApiResponse(true, result.getMessage(), null));
        } else {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, result.getMessage(), result.getStatus().name()));
        }
    }
    
    /**
     * API endpoint to validate reset token (for AJAX calls)
     */
    @GetMapping("/api/validate/{token}")
    @ResponseBody
    public ResponseEntity<ApiResponse> validateTokenApi(@PathVariable String token) {
        
        TokenValidationResult validation = passwordResetService.validateResetToken(token);
        
        if (validation.isValid()) {
            return ResponseEntity.ok(new ApiResponse(true, "Token is valid", 
                new TokenInfo(validation.getUser().getEmail(), 
                             validation.getToken().getExpiresAt().toString())));
        } else {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, validation.getMessage(), null));
        }
    }
    
    /**
     * API endpoint to reset password (for AJAX calls)
     */
    @PostMapping("/api/reset")
    @ResponseBody
    public ResponseEntity<ApiResponse> resetPasswordApi(@RequestBody @Valid ResetPasswordRequest request,
                                                       BindingResult bindingResult) {
        
        if (bindingResult.hasErrors()) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Please check your input", null));
        }
        
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, "Password confirmation does not match", null));
        }
        
        PasswordResetResult result = passwordResetService.resetPassword(
            request.getToken(), request.getNewPassword());
        
        if (result.isSuccess()) {
            return ResponseEntity.ok(new ApiResponse(true, result.getMessage(), null));
        } else {
            return ResponseEntity.badRequest()
                .body(new ApiResponse(false, result.getMessage(), null));
        }
    }
    
    // Utility methods
    
    /**
     * Get client IP address from request
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }
        
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }
        
        return request.getRemoteAddr();
    }
    
    // Response DTOs
    
    public static class ApiResponse {
        private final boolean success;
        private final String message;
        private final Object data;
        
        public ApiResponse(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Object getData() { return data; }
    }
    
    public static class TokenInfo {
        private final String email;
        private final String expiresAt;
        
        public TokenInfo(String email, String expiresAt) {
            this.email = email;
            this.expiresAt = expiresAt;
        }
        
        public String getEmail() { return email; }
        public String getExpiresAt() { return expiresAt; }
    }
}