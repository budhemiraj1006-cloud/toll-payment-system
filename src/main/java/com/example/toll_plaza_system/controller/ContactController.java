package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.dto.ContactFormDto;
import com.example.toll_plaza_system.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.util.Map;

/**
 * Controller for handling contact form submissions
 */
@Controller
@RequestMapping("/contact")
public class ContactController {
    
    private static final Logger logger = LoggerFactory.getLogger(ContactController.class);
    
    @Autowired
    private EmailService emailService;
    
    /**
     * Handle contact form submission
     */
    @PostMapping("/submit")
    public String submitContactForm(@Valid @ModelAttribute ContactFormDto contactForm,
                                   BindingResult bindingResult,
                                   RedirectAttributes redirectAttributes,
                                   Model model) {
        
        logger.info("📧 Contact form submission received from: {} ({})", 
                   contactForm.getFullName(), contactForm.getEmail());
        
        // Check for validation errors
        if (bindingResult.hasErrors()) {
            logger.warn("❌ Contact form validation failed: {}", bindingResult.getAllErrors());
            redirectAttributes.addFlashAttribute("contactError", 
                "Please correct the errors in your form and try again.");
            return "redirect:/#contact";
        }
        
        try {
            // Send email to support team
            boolean emailSent = emailService.sendContactFormEmail(
                contactForm.getFullName(),
                contactForm.getEmail(),
                contactForm.getPhoneNumber(),
                contactForm.getMessage()
            );
            
            if (emailSent) {
                // Send auto-reply to the user
                emailService.sendContactFormAutoReply(
                    contactForm.getFullName(),
                    contactForm.getEmail()
                );
                
                logger.info("✅ Contact form processed successfully for: {}", contactForm.getEmail());
                redirectAttributes.addFlashAttribute("contactSuccess", 
                    "Thank you for your message! We have received your inquiry and will get back to you within 24 hours.");
                    
            } else {
                logger.warn("⚠️ Failed to send contact form email for: {}", contactForm.getEmail());
                redirectAttributes.addFlashAttribute("contactError", 
                    "Sorry, there was a technical issue sending your message. Please try again or contact us directly at digitaltollpaymentsystem@gmail.com");
            }
            
        } catch (Exception e) {
            logger.error("❌ Error processing contact form for: {}", contactForm.getEmail(), e);
            redirectAttributes.addFlashAttribute("contactError", 
                "Sorry, there was an unexpected error. Please try again or contact us at +91-8591769594");
        }
        
        return "redirect:/#contact";
    }
    
    /**
     * Handle AJAX contact form submission
     */
    @PostMapping("/submit-ajax")
    @ResponseBody
    public ResponseEntity<?> submitContactFormAjax(@Valid @RequestBody ContactFormDto contactForm,
                                                   BindingResult bindingResult) {
        
        logger.info("📧 AJAX contact form submission received from: {} ({})", 
                   contactForm.getFullName(), contactForm.getEmail());
        
        // Check for validation errors
        if (bindingResult.hasErrors()) {
            logger.warn("❌ AJAX contact form validation failed: {}", bindingResult.getAllErrors());
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Please correct the errors in your form and try again.",
                "errors", bindingResult.getAllErrors()
            ));
        }
        
        try {
            // Send email to support team
            boolean emailSent = emailService.sendContactFormEmail(
                contactForm.getFullName(),
                contactForm.getEmail(),
                contactForm.getPhoneNumber(),
                contactForm.getMessage()
            );
            
            if (emailSent) {
                // Send auto-reply to the user
                emailService.sendContactFormAutoReply(
                    contactForm.getFullName(),
                    contactForm.getEmail()
                );
                
                logger.info("✅ AJAX contact form processed successfully for: {}", contactForm.getEmail());
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Thank you for your message! We have received your inquiry and will get back to you within 24 hours."
                ));
                
            } else {
                logger.warn("⚠️ Failed to send AJAX contact form email for: {}", contactForm.getEmail());
                return ResponseEntity.status(500).body(Map.of(
                    "success", false,
                    "message", "Sorry, there was a technical issue sending your message. Please try again or contact us directly at digitaltollpaymentsystem@gmail.com"
                ));
            }
            
        } catch (Exception e) {
            logger.error("❌ Error processing AJAX contact form for: {}", contactForm.getEmail(), e);
            return ResponseEntity.status(500).body(Map.of(
                "success", false,
                "message", "Sorry, there was an unexpected error. Please try again or contact us at +91-8591769594"
            ));
        }
    }
}