package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.PaymentStatus;
import com.example.toll_plaza_system.entity.QRPaymentSession;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.service.QRCodeService;
import com.example.toll_plaza_system.service.StripeQRPaymentService;
import com.example.toll_plaza_system.service.UserService;
import com.google.zxing.WriterException;
import com.stripe.exception.StripeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/qr-payment")
public class QRPaymentController {

    private static final Logger logger = LoggerFactory.getLogger(QRPaymentController.class);

    @Autowired
    private StripeQRPaymentService stripeQRPaymentService;

    @Autowired
    private UserService userService;

    /**
     * Show QR payment page
     */
    @GetMapping
    public String showQRPaymentPage(@RequestParam(required = false) String amount,
                                  @RequestParam(required = false) String description,
                                  Model model,
                                  HttpSession session) {
        User currentUser = getCurrentUser(session);
        if (currentUser == null) {
            return "redirect:/login";
        }

        // Set default values if not provided
        if (amount == null || amount.trim().isEmpty()) {
            amount = "100.00"; // Default amount
        }
        if (description == null || description.trim().isEmpty()) {
            description = "Toll Payment";
        }

        model.addAttribute("user", currentUser);
        model.addAttribute("amount", amount);
        model.addAttribute("description", description);
        
        return "qr-payment/create";
    }

    /**
     * Create a new QR payment session
     */
    @PostMapping("/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createQRPayment(@RequestParam String amount,
                                                              @RequestParam(required = false) String description,
                                                              HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User currentUser = getCurrentUser(session);
            if (currentUser == null) {
                response.put("success", false);
                response.put("message", "Please login to continue");
                return ResponseEntity.ok(response);
            }

            BigDecimal paymentAmount = new BigDecimal(amount);
            if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {
                response.put("success", false);
                response.put("message", "Invalid payment amount");
                return ResponseEntity.ok(response);
            }

            // Create QR payment session
            QRPaymentSession qrSession = stripeQRPaymentService.createQRPaymentSession(
                currentUser, paymentAmount, description
            );

            response.put("success", true);
            response.put("sessionId", qrSession.getSessionId());
            response.put("qrCodeData", qrSession.getQrCodeData());
            response.put("paymentUrl", qrSession.getPaymentUrl());
            response.put("amount", qrSession.getAmount());
            response.put("description", qrSession.getDescription());
            
            logger.info("Created QR payment session {} for user {}", 
                       qrSession.getSessionId(), currentUser.getId());

        } catch (StripeException e) {
            logger.error("Stripe error creating QR payment: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Payment service error. Please try again.");
        } catch (WriterException | IOException e) {
            logger.error("QR code generation error: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "QR code generation failed. Please try again.");
        } catch (Exception e) {
            logger.error("Unexpected error creating QR payment: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "An unexpected error occurred. Please try again.");
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Get QR payment session details
     */
    @GetMapping("/session/{sessionId}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getPaymentSession(@PathVariable String sessionId,
                                                                HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User currentUser = getCurrentUser(session);
            if (currentUser == null) {
                response.put("success", false);
                response.put("message", "Please login to continue");
                return ResponseEntity.ok(response);
            }

            QRPaymentSession qrSession = stripeQRPaymentService.getPaymentSession(sessionId);
            if (qrSession == null || !qrSession.getUser().getId().equals(currentUser.getId())) {
                response.put("success", false);
                response.put("message", "Payment session not found");
                return ResponseEntity.ok(response);
            }

            response.put("success", true);
            response.put("sessionId", qrSession.getSessionId());
            response.put("status", qrSession.getStatus().toString());
            response.put("amount", qrSession.getAmount());
            response.put("description", qrSession.getDescription());
            response.put("createdAt", qrSession.getCreatedAt().toString());
            
            if (qrSession.getPaidAt() != null) {
                response.put("paidAt", qrSession.getPaidAt().toString());
            }

        } catch (Exception e) {
            logger.error("Error retrieving payment session {}: {}", sessionId, e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Error retrieving payment session");
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Handle successful payment redirect from Stripe
     */
    @GetMapping("/success")
    public String handlePaymentSuccess(@RequestParam("session_id") String stripeSessionId,
                                     Model model) {
        try {
            QRPaymentSession qrSession = stripeQRPaymentService.processSuccessfulPayment(stripeSessionId);
            
            if (qrSession != null) {
                model.addAttribute("session", qrSession);
                model.addAttribute("success", true);
                model.addAttribute("message", "Payment completed successfully!");
                
                logger.info("Payment success for QR session {} (Stripe: {})", 
                           qrSession.getSessionId(), stripeSessionId);
            } else {
                model.addAttribute("success", false);
                model.addAttribute("message", "Payment session not found");
            }

        } catch (Exception e) {
            logger.error("Error processing successful payment: {}", e.getMessage(), e);
            model.addAttribute("success", false);
            model.addAttribute("message", "Error processing payment");
        }

        return "qr-payment/result";
    }

    /**
     * Handle cancelled payment redirect from Stripe
     */
    @GetMapping("/cancel")
    public String handlePaymentCancel(@RequestParam("session_id") String sessionId,
                                    Model model) {
        try {
            QRPaymentSession qrSession = stripeQRPaymentService.processCancelledPayment(sessionId);
            
            if (qrSession != null) {
                model.addAttribute("session", qrSession);
                model.addAttribute("success", false);
                model.addAttribute("message", "Payment was cancelled");
                
                logger.info("Payment cancelled for QR session {}", sessionId);
            } else {
                model.addAttribute("success", false);
                model.addAttribute("message", "Payment session not found");
            }

        } catch (Exception e) {
            logger.error("Error processing cancelled payment: {}", e.getMessage(), e);
            model.addAttribute("success", false);
            model.addAttribute("message", "Error processing payment cancellation");
        }

        return "qr-payment/result";
    }

    /**
     * Get user's QR payment history
     */
    @GetMapping("/history")
    public String getPaymentHistory(Model model, HttpSession session) {
        User currentUser = getCurrentUser(session);
        if (currentUser == null) {
            return "redirect:/login";
        }

        List<QRPaymentSession> recentSessions = stripeQRPaymentService.getUserRecentSessions(currentUser, 20);
        
        model.addAttribute("user", currentUser);
        model.addAttribute("paymentSessions", recentSessions);
        
        return "qr-payment/history";
    }

    /**
     * Get user's recent QR payment sessions (AJAX endpoint)
     */
    @GetMapping("/api/recent")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRecentPayments(@RequestParam(defaultValue = "10") int limit,
                                                                HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            User currentUser = getCurrentUser(session);
            if (currentUser == null) {
                response.put("success", false);
                response.put("message", "Please login to continue");
                return ResponseEntity.ok(response);
            }

            List<QRPaymentSession> recentSessions = stripeQRPaymentService.getUserRecentSessions(currentUser, limit);
            
            response.put("success", true);
            response.put("sessions", recentSessions);

        } catch (Exception e) {
            logger.error("Error retrieving recent payments: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "Error retrieving payment history");
        }

        return ResponseEntity.ok(response);
    }

    /**
     * Get current user from session
     */
    private User getCurrentUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId != null) {
            return userService.getUserById(userId).orElse(null);
        }
        return null;
    }
}
