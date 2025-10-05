package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.PasswordResetToken;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.PasswordResetTokenRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

@Service
@Transactional
public class PasswordResetService {
    
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    
    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    
    public PasswordResetService(PasswordResetTokenRepository tokenRepository,
                               UserRepository userRepository,
                               EmailService emailService,
                               PasswordEncoder passwordEncoder) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }
    
    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;
    
    private static final int MAX_REQUESTS_PER_HOUR = 3;
    private static final int MAX_REQUESTS_PER_IP_PER_HOUR = 10;
    private static final int TOKEN_LENGTH = 32;
    
    /**
     * Process forgot password request
     */
    public ForgotPasswordResult processForgotPasswordRequest(String email, String ipAddress, String userAgent) {
        log.info("Processing forgot password request for email: {}", email);
        
        // Check rate limits
        if (isRateLimited(email, ipAddress)) {
            log.warn("Rate limit exceeded for email: {} from IP: {}", email, ipAddress);
            return ForgotPasswordResult.rateLimitExceeded();
        }
        
        // Find user by email
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isEmpty()) {
            log.warn("User not found for email: {}", email);
            // For security, don't reveal if email exists or not
            return ForgotPasswordResult.emailSent();
        }
        
        User user = userOptional.get();
        
        // Check if user account is enabled
        if (!user.isEnabled()) {
            log.warn("Attempted password reset for disabled user: {}", email);
            return ForgotPasswordResult.accountDisabled();
        }
        
        // Generate secure token
        String token = generateSecureToken();
        
        // Create password reset token
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setToken(token);
        resetToken.setEmail(email);
        resetToken.setUserId(user.getId());
        resetToken.setIpAddress(ipAddress);
        resetToken.setUserAgent(userAgent);
        
        // Save token
        tokenRepository.save(resetToken);
        
        // Send password reset email
        log.info("📧 About to send password reset email for user: {}", email);
        try {
            log.info("📧 Calling sendPasswordResetEmail method...");
            sendPasswordResetEmail(user, token);
            log.info("✅ Password reset email sent successfully for user: {}", email);
            return ForgotPasswordResult.emailSent();
        } catch (Exception e) {
            log.error("❌ Failed to send password reset email for user: {}", email, e);
            log.error("❌ Exception details: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            return ForgotPasswordResult.emailFailed();
        }
    }
    
    /**
     * Validate password reset token
     */
    public TokenValidationResult validateResetToken(String token) {
        Optional<PasswordResetToken> tokenOptional = tokenRepository.findByToken(token);
        
        if (tokenOptional.isEmpty()) {
            log.warn("Invalid password reset token: {}", token);
            return TokenValidationResult.invalid();
        }
        
        PasswordResetToken resetToken = tokenOptional.get();
        
        if (!resetToken.isValid()) {
            log.warn("Expired or used password reset token: {}", token);
            return TokenValidationResult.expired();
        }
        
        // Find user
        Optional<User> userOptional = userRepository.findById(resetToken.getUserId());
        if (userOptional.isEmpty()) {
            log.warn("User not found for password reset token: {}", token);
            return TokenValidationResult.userNotFound();
        }
        
        User user = userOptional.get();
        if (!user.isEnabled()) {
            log.warn("User account disabled for password reset token: {}", token);
            return TokenValidationResult.accountDisabled();
        }
        
        return TokenValidationResult.valid(resetToken, user);
    }
    
    /**
     * Reset user password with token
     */
    public PasswordResetResult resetPassword(String token, String newPassword) {
        log.info("Processing password reset with token: {}", token);
        
        // Validate token
        TokenValidationResult validation = validateResetToken(token);
        if (!validation.isValid()) {
            return PasswordResetResult.fromValidation(validation);
        }
        
        PasswordResetToken resetToken = validation.getToken();
        User user = validation.getUser();
        
        try {
            // Update user password
            String hashedPassword = passwordEncoder.encode(newPassword);
            user.setPassword(hashedPassword);
            userRepository.save(user);
            
            // Mark token as used
            resetToken.markAsUsed();
            tokenRepository.save(resetToken);
            
            // Mark all other tokens for this user as used (security)
            tokenRepository.markAllTokensUsedForUser(user.getId(), LocalDateTime.now());
            
            // Send confirmation email
            try {
                sendPasswordResetConfirmationEmail(user);
            } catch (Exception e) {
                log.warn("Failed to send password reset confirmation email", e);
                // Don't fail the password reset if confirmation email fails
            }
            
            log.info("Password reset successful for user: {}", user.getEmail());
            return PasswordResetResult.success();
            
        } catch (Exception e) {
            log.error("Failed to reset password for user: {}", user.getEmail(), e);
            return PasswordResetResult.failed();
        }
    }
    
    /**
     * Check if request is rate limited
     */
    private boolean isRateLimited(String email, String ipAddress) {
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
        
        // Check email rate limit
        long emailCount = tokenRepository.countRecentTokensForEmail(email, oneHourAgo);
        if (emailCount >= MAX_REQUESTS_PER_HOUR) {
            return true;
        }
        
        // Check IP rate limit
        if (ipAddress != null) {
            long ipCount = tokenRepository.countRecentTokensForIpAddress(ipAddress, oneHourAgo);
            if (ipCount >= MAX_REQUESTS_PER_IP_PER_HOUR) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Generate secure random token
     */
    private String generateSecureToken() {
        byte[] tokenBytes = new byte[TOKEN_LENGTH];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }
    
    /**
     * Send password reset email
     */
    private void sendPasswordResetEmail(User user, String token) {
        log.info("📧 sendPasswordResetEmail called for user: {}", user.getEmail());
        String resetUrl = baseUrl + "/password-reset/reset?token=" + token;
        String subject = "Reset Your Password - Smart Toll Plaza System";
        
        log.info("📧 Reset URL generated: {}", resetUrl);
        log.info("📧 Building HTML email template...");
        String htmlContent = buildPasswordResetEmailTemplate(user, resetUrl, token);
        
        log.info("📧 Calling EmailService.sendHtmlEmail...");
        emailService.sendHtmlEmail(user.getEmail(), subject, htmlContent);
        log.info("📧 EmailService.sendHtmlEmail call completed");
    }
    
    /**
     * Send password reset confirmation email
     */
    private void sendPasswordResetConfirmationEmail(User user) {
        String subject = "Password Reset Successful - Smart Toll Plaza System";
        String htmlContent = buildPasswordResetConfirmationEmailTemplate(user);
        
        emailService.sendEmail(user.getEmail(), subject, htmlContent);
    }
    
    /**
     * Build password reset email HTML template
     */
    private String buildPasswordResetEmailTemplate(User user, String resetUrl, String token) {
        Optional<PasswordResetToken> tokenEntity = tokenRepository.findByToken(token);
        long expiryMinutes = tokenEntity.map(PasswordResetToken::getRemainingMinutes).orElse(60L);
        
        return String.format("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Reset Your Password</title>
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f4f4f4; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .email-card { background: white; border-radius: 10px; padding: 30px; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { text-align: center; margin-bottom: 30px; }
                    .logo { font-size: 24px; font-weight: bold; color: #2563eb; margin-bottom: 10px; }
                    .title { font-size: 28px; color: #1f2937; margin-bottom: 10px; }
                    .subtitle { color: #6b7280; font-size: 16px; }
                    .content { margin: 30px 0; }
                    .reset-button { display: inline-block; background: #2563eb; color: white; text-decoration: none; padding: 12px 30px; border-radius: 8px; font-weight: bold; margin: 20px 0; }
                    .reset-button:hover { background: #1d4ed8; }
                    .info-box { background: #f8fafc; border-left: 4px solid #2563eb; padding: 15px; margin: 20px 0; }
                    .warning-box { background: #fef3e2; border-left: 4px solid #f59e0b; padding: 15px; margin: 20px 0; }
                    .footer { margin-top: 40px; padding-top: 20px; border-top: 1px solid #e5e7eb; color: #6b7280; font-size: 14px; text-align: center; }
                    .security-note { font-size: 12px; color: #6b7280; margin-top: 20px; }
                    @media (max-width: 600px) { .container { padding: 10px; } .email-card { padding: 20px; } }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="email-card">
                        <div class="header">
                            <div class="logo">🚗 Smart Toll Plaza System</div>
                            <h1 class="title">Password Reset Request</h1>
                            <p class="subtitle">We received a request to reset your password</p>
                        </div>
                        
                        <div class="content">
                            <p>Hello <strong>%s</strong>,</p>
                            
                            <p>Someone requested a password reset for your Smart Toll Plaza System account. If this was you, click the button below to reset your password:</p>
                            
                            <div style="text-align: center; margin: 30px 0;">
                                <a href="%s" class="reset-button">Reset My Password</a>
                            </div>
                            
                            <div class="info-box">
                                <strong>⏰ This link expires in %d minutes</strong><br>
                                For your security, this password reset link will expire automatically.
                            </div>
                            
                            <div class="warning-box">
                                <strong>🚨 Security Notice</strong><br>
                                If you didn't request this password reset, please ignore this email. Your password will remain unchanged and your account is secure.
                            </div>
                            
                            <h3>Alternative Method:</h3>
                            <p>If the button above doesn't work, copy and paste this link into your browser:</p>
                            <p style="background: #f8fafc; padding: 10px; border-radius: 5px; font-family: monospace; word-break: break-all; font-size: 14px;">%s</p>
                            
                            <div class="security-note">
                                <p><strong>Security Tips:</strong></p>
                                <ul>
                                    <li>Choose a strong password with at least 8 characters</li>
                                    <li>Use a combination of letters, numbers, and symbols</li>
                                    <li>Don't reuse passwords from other accounts</li>
                                    <li>Consider using a password manager</li>
                                </ul>
                            </div>
                        </div>
                        
                        <div class="footer">
                            <p><strong>Smart Toll Plaza System</strong><br>
                            Digital Payment Solutions for Modern Transportation</p>
                            
                            <p>If you need help, contact our support team:<br>
                            📧 <a href="mailto:digitaltollpaymentsystem@gmail.com">digitaltollpaymentsystem@gmail.com</a></p>
                            
                            <p style="font-size: 11px; margin-top: 20px;">
                                This email was sent to %s. This is an automated message, please do not reply to this email.
                            </p>
                        </div>
                    </div>
                </div>
            </body>
            </html>
            """, 
            user.getFullName() != null ? user.getFullName() : user.getUsername(),
            resetUrl,
            expiryMinutes,
            resetUrl,
            user.getEmail()
        );
    }
    
    /**
     * Build password reset confirmation email template
     */
    private String buildPasswordResetConfirmationEmailTemplate(User user) {
        return String.format("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Password Reset Successful</title>
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 0; background-color: #f4f4f4; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .email-card { background: white; border-radius: 10px; padding: 30px; box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1); }
                    .header { text-align: center; margin-bottom: 30px; }
                    .logo { font-size: 24px; font-weight: bold; color: #059669; margin-bottom: 10px; }
                    .title { font-size: 28px; color: #1f2937; margin-bottom: 10px; }
                    .subtitle { color: #6b7280; font-size: 16px; }
                    .success-icon { font-size: 48px; margin: 20px 0; }
                    .content { margin: 30px 0; }
                    .success-box { background: #ecfdf5; border-left: 4px solid #059669; padding: 15px; margin: 20px 0; }
                    .login-button { display: inline-block; background: #059669; color: white; text-decoration: none; padding: 12px 30px; border-radius: 8px; font-weight: bold; margin: 20px 0; }
                    .footer { margin-top: 40px; padding-top: 20px; border-top: 1px solid #e5e7eb; color: #6b7280; font-size: 14px; text-align: center; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="email-card">
                        <div class="header">
                            <div class="logo">🚗 Smart Toll Plaza System</div>
                            <div class="success-icon">✅</div>
                            <h1 class="title">Password Reset Successful</h1>
                            <p class="subtitle">Your password has been updated successfully</p>
                        </div>
                        
                        <div class="content">
                            <p>Hello <strong>%s</strong>,</p>
                            
                            <div class="success-box">
                                <strong>🎉 Success!</strong><br>
                                Your password has been reset successfully. You can now log in with your new password.
                            </div>
                            
                            <p>Your account is secure and you can now access all features of the Smart Toll Plaza System.</p>
                            
                            <div style="text-align: center; margin: 30px 0;">
                                <a href="%s/login" class="login-button">Login Now</a>
                            </div>
                            
                            <p><strong>Security Reminder:</strong></p>
                            <ul>
                                <li>Keep your password confidential</li>
                                <li>Log out when using shared devices</li>
                                <li>Contact support if you notice any suspicious activity</li>
                            </ul>
                        </div>
                        
                        <div class="footer">
                            <p><strong>Smart Toll Plaza System</strong><br>
                            Digital Payment Solutions for Modern Transportation</p>
                            
                            <p>If you need help, contact our support team:<br>
                            📧 <a href="mailto:digitaltollpaymentsystem@gmail.com">digitaltollpaymentsystem@gmail.com</a></p>
                            
                            <p style="font-size: 11px; margin-top: 20px;">
                                This email was sent to %s at %s. This is an automated message, please do not reply to this email.
                            </p>
                        </div>
                    </div>
                </div>
            </body>
            </html>
            """,
            user.getFullName() != null ? user.getFullName() : user.getUsername(),
            baseUrl,
            user.getEmail(),
            LocalDateTime.now().toString()
        );
    }
    
    /**
     * Cleanup expired tokens (can be called by scheduled task)
     */
    @Transactional
    public void cleanupExpiredTokens() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime weekAgo = now.minusWeeks(1);
        
        // Delete expired tokens
        tokenRepository.deleteExpiredTokens(now);
        
        // Delete old used tokens (older than 1 week)
        tokenRepository.deleteOldUsedTokens(weekAgo);
        
        log.info("Cleanup completed for password reset tokens");
    }
    
    // Result classes
    
    public static class ForgotPasswordResult {
        private final boolean success;
        private final String message;
        private final ForgotPasswordStatus status;
        
        private ForgotPasswordResult(boolean success, String message, ForgotPasswordStatus status) {
            this.success = success;
            this.message = message;
            this.status = status;
        }
        
        public static ForgotPasswordResult emailSent() {
            return new ForgotPasswordResult(true, "If your email is registered, you'll receive a password reset link shortly.", ForgotPasswordStatus.EMAIL_SENT);
        }
        
        public static ForgotPasswordResult rateLimitExceeded() {
            return new ForgotPasswordResult(false, "Too many password reset requests. Please try again later.", ForgotPasswordStatus.RATE_LIMITED);
        }
        
        public static ForgotPasswordResult accountDisabled() {
            return new ForgotPasswordResult(false, "Account is disabled.", ForgotPasswordStatus.ACCOUNT_DISABLED);
        }
        
        public static ForgotPasswordResult emailFailed() {
            return new ForgotPasswordResult(false, "Failed to send password reset email. Please try again.", ForgotPasswordStatus.EMAIL_FAILED);
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public ForgotPasswordStatus getStatus() { return status; }
        
        public enum ForgotPasswordStatus {
            EMAIL_SENT, RATE_LIMITED, ACCOUNT_DISABLED, EMAIL_FAILED
        }
    }
    
    public static class TokenValidationResult {
        private final boolean valid;
        private final String message;
        private final PasswordResetToken token;
        private final User user;
        
        private TokenValidationResult(boolean valid, String message, PasswordResetToken token, User user) {
            this.valid = valid;
            this.message = message;
            this.token = token;
            this.user = user;
        }
        
        public static TokenValidationResult valid(PasswordResetToken token, User user) {
            return new TokenValidationResult(true, "Token is valid", token, user);
        }
        
        public static TokenValidationResult invalid() {
            return new TokenValidationResult(false, "Invalid reset token", null, null);
        }
        
        public static TokenValidationResult expired() {
            return new TokenValidationResult(false, "Reset token has expired", null, null);
        }
        
        public static TokenValidationResult userNotFound() {
            return new TokenValidationResult(false, "User not found", null, null);
        }
        
        public static TokenValidationResult accountDisabled() {
            return new TokenValidationResult(false, "Account is disabled", null, null);
        }
        
        public boolean isValid() { return valid; }
        public String getMessage() { return message; }
        public PasswordResetToken getToken() { return token; }
        public User getUser() { return user; }
    }
    
    public static class PasswordResetResult {
        private final boolean success;
        private final String message;
        
        private PasswordResetResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
        
        public static PasswordResetResult success() {
            return new PasswordResetResult(true, "Password reset successfully");
        }
        
        public static PasswordResetResult failed() {
            return new PasswordResetResult(false, "Failed to reset password");
        }
        
        public static PasswordResetResult fromValidation(TokenValidationResult validation) {
            return new PasswordResetResult(false, validation.getMessage());
        }
        
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
    }
}