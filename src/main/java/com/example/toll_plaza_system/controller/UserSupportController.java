package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.*;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.service.SupportTicketService;
import com.example.toll_plaza_system.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.logging.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/user/support")
public class UserSupportController {

    private static final Logger logger = Logger.getLogger(UserSupportController.class.getName());

    @Autowired
    private SupportTicketService supportTicketService;
    @Autowired
    private UserService userService;
    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    // Support dashboard
    @GetMapping
    public String supportDashboard(Model model, Principal principal) {
        try {
            // Check if principal is null
            if (principal == null) {
                logger.severe("Principal is null in supportDashboard endpoint - user not authenticated");
                return "redirect:/login?error=authentication_required";
            }
            
            String username = principal.getName();
            if (username == null || username.trim().isEmpty()) {
                logger.severe("Username is null or empty from principal in supportDashboard");
                return "redirect:/login?error=invalid_session";
            }
            
            User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
            
            // Get user ticket statistics
            Map<String, Object> stats = supportTicketService.getUserDashboardStatistics(user);
            model.addAttribute("ticketStats", stats);
            
            // Get recent tickets
            Pageable pageable = PageRequest.of(0, 5);
            Page<SupportTicket> recentTickets = supportTicketService.getUserTickets(user, pageable);
            model.addAttribute("recentTickets", recentTickets.getContent());
            
            return "user/support/dashboard";
            
        } catch (Exception e) {
            logger.severe("Error in supportDashboard endpoint: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("errorMessage", "Unable to load support dashboard. Please try again.");
            return "redirect:/user/dashboard";
        }
    }

    // Show help page with FAQ
    @GetMapping("/help")
    public String helpPage(Model model) {
        // Add FAQ data
        model.addAttribute("faqs", getFaqData());
        return "user/support/help";
    }

    // Create new ticket form
    @GetMapping("/create")
    public String createTicketForm(Model model) {
        model.addAttribute("ticketRequest", new SupportTicketService.CreateTicketRequest());
        model.addAttribute("tollPlazas", tollPlazaRepository.findByIsActiveTrueOrderByNameAsc());
        model.addAttribute("categories", getProblemCategories());
        return "user/support/create-ticket";
    }

    // Submit new ticket
    @PostMapping("/create")
    public String createTicket(@Valid @ModelAttribute("ticketRequest") SupportTicketService.CreateTicketRequest request,
                              BindingResult bindingResult,
                              @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                              Principal principal,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        
        if (bindingResult.hasErrors()) {
            model.addAttribute("tollPlazas", tollPlazaRepository.findByIsActiveTrueOrderByNameAsc());
            model.addAttribute("categories", getProblemCategories());
            return "user/support/create-ticket";
        }

        try {
            User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + principal.getName()));
            request.setAttachments(attachments);
            
            SupportTicket ticket = supportTicketService.createTicket(request, user);
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Support ticket created successfully! Ticket Number: " + ticket.getTicketNumber());
            return "redirect:/user/support/ticket/" + ticket.getTicketId();
            
        } catch (Exception e) {
            logger.severe("Error creating support ticket for user: " + principal.getName() + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to create support ticket. Please try again.");
            return "redirect:/user/support/create";
        }
    }

    // View my tickets
    @GetMapping("/tickets")
    public String myTickets(@RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "10") int size,
                           @RequestParam(required = false) String search,
                           @RequestParam(required = false) String status,
                           Principal principal,
                           Model model) {
        
        try {
            // Check if principal is null
            if (principal == null) {
                logger.severe("Principal is null in myTickets endpoint - user not authenticated");
                return "redirect:/login?error=authentication_required";
            }
            
            String username = principal.getName();
            if (username == null || username.trim().isEmpty()) {
                logger.severe("Username is null or empty from principal");
                return "redirect:/login?error=invalid_session";
            }
            
            logger.info("Accessing tickets for user: " + username);
            
            User user = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
            
            Pageable pageable = PageRequest.of(page, size);
            
            Page<SupportTicket> tickets;
            if (search != null && !search.trim().isEmpty()) {
                tickets = supportTicketService.searchUserTickets(user, search, pageable);
                model.addAttribute("search", search);
            } else {
                tickets = supportTicketService.getUserTickets(user, pageable);
            }
            
            model.addAttribute("tickets", tickets);
            model.addAttribute("currentPage", page);
            model.addAttribute("totalPages", tickets.getTotalPages());
            model.addAttribute("totalElements", tickets.getTotalElements());
            
            logger.info("Successfully loaded " + tickets.getTotalElements() + " tickets for user: " + username);
            return "user/support/tickets";
            
        } catch (Exception e) {
            logger.severe("Error in myTickets endpoint: " + e.getMessage());
            e.printStackTrace();
            model.addAttribute("errorMessage", "Unable to load your tickets. Please try again.");
            return "user/support/dashboard";
        }
    }

    // View specific ticket
    @GetMapping("/ticket/{ticketId}")
    public String viewTicket(@PathVariable Long ticketId,
                           Principal principal,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        
        try {
            User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + principal.getName()));
            
            // First check if ticket exists at all
            SupportTicket ticket;
            try {
                ticket = supportTicketService.findTicketById(ticketId);
            } catch (jakarta.persistence.EntityNotFoundException e) {
                logger.warning("Ticket with ID " + ticketId + " not found for user: " + principal.getName());
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Support ticket #" + ticketId + " not found. Please check your ticket list.");
                return "redirect:/user/support";
            }
            
            // Verify user owns this ticket
            if (!ticket.getUser().getId().equals(user.getId())) {
                logger.warning("User " + principal.getName() + " attempted to access ticket " + ticketId + " owned by another user");
                redirectAttributes.addFlashAttribute("errorMessage", "Access denied. You can only view your own tickets.");
                return "redirect:/user/support";
            }
            
            // Get responses (excluding internal notes)
            List<TicketResponse> responses = supportTicketService.getTicketResponses(ticketId, false);
            
            // Get attachments
            List<TicketAttachment> attachments = supportTicketService.getTicketAttachments(ticketId);
            
            model.addAttribute("ticket", ticket);
            model.addAttribute("responses", responses);
            model.addAttribute("attachments", attachments);
            model.addAttribute("canRespond", ticket.isActive());
            
            return "user/support/ticket-details";
            
        } catch (Exception e) {
            logger.severe("Unexpected error viewing ticket " + ticketId + " for user: " + principal.getName() + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "An unexpected error occurred. Please try again or create a new support ticket if the problem persists.");
            return "redirect:/user/support";
        }
    }

    // Add response to ticket
    @PostMapping("/ticket/{ticketId}/respond")
    public String respondToTicket(@PathVariable Long ticketId,
                                 @RequestParam String responseMessage,
                                 @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        
        try {
            User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + principal.getName()));
            SupportTicket ticket = supportTicketService.findTicketById(ticketId);
            
            // Verify user owns this ticket
            if (!ticket.getUser().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Access denied.");
                return "redirect:/user/support/tickets";
            }
            
            // Verify ticket can receive responses
            if (!ticket.isActive()) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "Cannot add response to a closed ticket.");
                return "redirect:/user/support/ticket/" + ticketId;
            }
            
            supportTicketService.addResponse(ticketId, responseMessage, 
                TicketResponse.ResponseType.USER_RESPONSE, user, null, attachments, false);
            
            redirectAttributes.addFlashAttribute("successMessage", "Response added successfully.");
            return "redirect:/user/support/ticket/" + ticketId;
            
        } catch (Exception e) {
            logger.severe("Error adding response to ticket " + ticketId + " for user: " + principal.getName() + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to add response. Please try again.");
            return "redirect:/user/support/ticket/" + ticketId;
        }
    }

    // Close ticket (user can close their own tickets)
    @PostMapping("/ticket/{ticketId}/close")
    public String closeTicket(@PathVariable Long ticketId,
                             Principal principal,
                             RedirectAttributes redirectAttributes) {
        
        try {
            User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + principal.getName()));
            SupportTicket ticket = supportTicketService.findTicketById(ticketId);
            
            // Verify user owns this ticket
            if (!ticket.getUser().getId().equals(user.getId())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Access denied.");
                return "redirect:/user/support/tickets";
            }
            
            // Update ticket status to closed
            supportTicketService.updateTicketStatus(ticketId, SupportTicket.TicketStatus.CLOSED, 
                null, "Closed by user");
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Ticket closed successfully.");
            return "redirect:/user/support/ticket/" + ticketId;
            
        } catch (Exception e) {
            logger.severe("Error closing ticket " + ticketId + " for user: " + principal.getName() + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to close ticket. Please try again.");
            return "redirect:/user/support/ticket/" + ticketId;
        }
    }

    // AJAX: Get ticket statistics for dashboard
    @GetMapping("/api/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTicketStats(Principal principal) {
        try {
            User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + principal.getName()));
            Map<String, Object> stats = supportTicketService.getUserDashboardStatistics(user);
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            logger.severe("Error getting ticket stats for user: " + principal.getName() + " - " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    // Private helper methods
    private List<Map<String, String>> getProblemCategories() {
        return Arrays.asList(
            Map.of("value", "payment_failure", "label", "Payment Failure"),
            Map.of("value", "wallet_issues", "label", "Wallet Balance Issues"),
            Map.of("value", "transaction_discrepancy", "label", "Transaction Discrepancies"),
            Map.of("value", "account_problems", "label", "Account Problems"),
            Map.of("value", "toll_plaza_issues", "label", "Toll Plaza Issues"),
            Map.of("value", "technical_problems", "label", "Technical Problems"),
            Map.of("value", "billing_inquiry", "label", "Billing Inquiry"),
            Map.of("value", "feature_request", "label", "Feature Request"),
            Map.of("value", "general_inquiry", "label", "General Inquiry"),
            Map.of("value", "other", "label", "Other")
        );
    }

    private List<Map<String, Object>> getFaqData() {
        return Arrays.asList(
            Map.of(
                "category", "Payment Issues",
                "questions", Arrays.asList(
                    Map.of(
                        "question", "My payment failed but amount was deducted. What should I do?",
                        "answer", "If your payment failed but the amount was deducted from your account, please create a support ticket with your transaction ID and payment details. We will investigate and process a refund if the payment was indeed unsuccessful."
                    ),
                    Map.of(
                        "question", "Why is my payment not going through?",
                        "answer", "Payment failures can occur due to insufficient balance, network issues, or bank restrictions. Please check your account balance, ensure stable internet connectivity, and contact your bank if the issue persists."
                    )
                )
            ),
            Map.of(
                "category", "Wallet Issues",
                "questions", Arrays.asList(
                    Map.of(
                        "question", "How do I add money to my wallet?",
                        "answer", "You can add money to your wallet by going to the 'Wallet' section in your dashboard and selecting 'Add Money'. Choose your preferred payment method and enter the amount you want to add."
                    ),
                    Map.of(
                        "question", "My wallet balance is not updating after payment.",
                        "answer", "Wallet balance updates may take a few minutes to reflect. If your balance hasn't updated after 10 minutes, please create a support ticket with your payment reference number."
                    )
                )
            ),
            Map.of(
                "category", "Account Problems",
                "questions", Arrays.asList(
                    Map.of(
                        "question", "I forgot my password. How can I reset it?",
                        "answer", "Click on 'Forgot Password' on the login page and enter your registered email address. You will receive a password reset link via email."
                    ),
                    Map.of(
                        "question", "How do I update my profile information?",
                        "answer", "Go to your profile section in the dashboard and click 'Edit Profile'. You can update your personal information, contact details, and preferences."
                    )
                )
            ),
            Map.of(
                "category", "Transaction Issues",
                "questions", Arrays.asList(
                    Map.of(
                        "question", "I don't see my recent transaction in history.",
                        "answer", "Transaction history may take a few minutes to update. If you still don't see your transaction after 15 minutes, please create a support ticket with the transaction details."
                    ),
                    Map.of(
                        "question", "How do I get a receipt for my toll payment?",
                        "answer", "You can download receipts from your transaction history. Go to 'Transactions' in your dashboard and click the 'Download Receipt' button next to the transaction."
                    )
                )
            )
        );
    }
}