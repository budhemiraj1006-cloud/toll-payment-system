package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.*;
import com.tollplaza.management.entity.Administrator;
import com.tollplaza.management.repository.AdministratorRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.service.SupportTicketService;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.logging.Logger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/admin/support")
public class AdminSupportController {

    private static final Logger logger = Logger.getLogger(AdminSupportController.class.getName());

    @Autowired
    private SupportTicketService supportTicketService;
    @Autowired
    private AdministratorRepository administratorRepository;
    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    // Support dashboard
    @GetMapping
    public String supportDashboard(Model model) {
        // Get ticket statistics
        Map<String, Object> stats = supportTicketService.getDashboardStatistics();
        model.addAttribute("ticketStats", stats);
        
        // Get recent tickets
        Pageable pageable = PageRequest.of(0, 10);
        Page<SupportTicket> recentTickets = supportTicketService.searchTickets("", pageable);
        model.addAttribute("recentTickets", recentTickets.getContent());
        
        return "admin/support/dashboard";
    }

    // View all tickets
    @GetMapping("/tickets")
    public String viewTickets(@RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "15") int size,
                             @RequestParam(required = false) String search,
                             @RequestParam(required = false) String status,
                             @RequestParam(required = false) String priority,
                             @RequestParam(required = false) String category,
                             Model model) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<SupportTicket> tickets;
        
        if (search != null && !search.trim().isEmpty()) {
            tickets = supportTicketService.searchTickets(search, pageable);
            model.addAttribute("search", search);
        } else {
            tickets = supportTicketService.searchTickets("", pageable);
        }
        
        model.addAttribute("tickets", tickets);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", tickets.getTotalPages());
        model.addAttribute("totalElements", tickets.getTotalElements());
        model.addAttribute("statuses", getTicketStatuses());
        model.addAttribute("priorities", getTicketPriorities());
        model.addAttribute("categories", getProblemCategories());
        
        return "admin/support/tickets";
    }

    // View specific ticket
    @GetMapping("/ticket/{ticketId}")
    public String viewTicket(@PathVariable Long ticketId,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        
        try {
            SupportTicket ticket = supportTicketService.findTicketById(ticketId);
            
            // Get all responses (including internal notes)
            List<TicketResponse> responses = supportTicketService.getTicketResponses(ticketId, true);
            
            // Get attachments
            List<TicketAttachment> attachments = supportTicketService.getTicketAttachments(ticketId);
            
            model.addAttribute("ticket", ticket);
            model.addAttribute("responses", responses);
            model.addAttribute("attachments", attachments);
            model.addAttribute("statuses", getTicketStatuses());
            model.addAttribute("priorities", getTicketPriorities());
            model.addAttribute("administrators", administratorRepository.findByIsActiveTrueOrderByNameAsc());
            
            return "admin/support/ticket-details";
            
        } catch (Exception e) {
            logger.severe("Error viewing ticket " + ticketId + " for admin - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Ticket not found.");
            return "redirect:/admin/support/tickets";
        }
    }

    // Update ticket status
    @PostMapping("/ticket/{ticketId}/status")
    public String updateTicketStatus(@PathVariable Long ticketId,
                                   @RequestParam SupportTicket.TicketStatus status,
                                   @RequestParam(required = false) Long assignedAdminId,
                                   @RequestParam(required = false) String adminNotes,
                                   Principal principal,
                                   RedirectAttributes redirectAttributes) {
        
        try {
            Administrator admin = getAdminFromPrincipal(principal);
            
            // Get assigned admin if specified
            Administrator assignedAdmin = admin;
            if (assignedAdminId != null && !assignedAdminId.equals(admin.getAdminId())) {
                assignedAdmin = administratorRepository.findById(assignedAdminId)
                    .orElse(admin);
            }
            
            supportTicketService.updateTicketStatus(ticketId, status, assignedAdmin, adminNotes);
            
            redirectAttributes.addFlashAttribute("successMessage", "Ticket status updated successfully.");
            return "redirect:/admin/support/ticket/" + ticketId;
            
        } catch (Exception e) {
            logger.severe("Error updating ticket status for ticket " + ticketId + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to update ticket status. Please try again.");
            return "redirect:/admin/support/ticket/" + ticketId;
        }
    }

    // Add admin response
    @PostMapping("/ticket/{ticketId}/respond")
    public String respondToTicket(@PathVariable Long ticketId,
                                 @RequestParam String responseMessage,
                                 @RequestParam(value = "isInternalNote", defaultValue = "false") boolean isInternalNote,
                                 @RequestParam(value = "attachments", required = false) List<MultipartFile> attachments,
                                 Principal principal,
                                 RedirectAttributes redirectAttributes) {
        
        try {
            Administrator admin = getAdminFromPrincipal(principal);
            
            TicketResponse.ResponseType responseType = isInternalNote ? 
                TicketResponse.ResponseType.INTERNAL_NOTE : 
                TicketResponse.ResponseType.ADMIN_RESPONSE;
            
            supportTicketService.addResponse(ticketId, responseMessage, responseType, 
                null, admin, attachments, isInternalNote);
            
            String message = isInternalNote ? "Internal note added successfully." : "Response added successfully.";
            redirectAttributes.addFlashAttribute("successMessage", message);
            return "redirect:/admin/support/ticket/" + ticketId;
            
        } catch (Exception e) {
            logger.severe("Error adding response to ticket " + ticketId + " by admin - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to add response. Please try again.");
            return "redirect:/admin/support/ticket/" + ticketId;
        }
    }

    // Assign ticket to admin
    @PostMapping("/ticket/{ticketId}/assign")
    public String assignTicket(@PathVariable Long ticketId,
                              @RequestParam Long adminId,
                              Principal principal,
                              RedirectAttributes redirectAttributes) {
        
        try {
            Administrator currentAdmin = getAdminFromPrincipal(principal);
            Administrator assignedAdmin = administratorRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Administrator not found"));
            
            SupportTicket ticket = supportTicketService.findTicketById(ticketId);
            supportTicketService.updateTicketStatus(ticketId, ticket.getStatus(), 
                assignedAdmin, "Ticket assigned to " + assignedAdmin.getName());
            
            redirectAttributes.addFlashAttribute("successMessage", 
                "Ticket assigned to " + assignedAdmin.getName() + " successfully.");
            return "redirect:/admin/support/ticket/" + ticketId;
            
        } catch (Exception e) {
            logger.severe("Error assigning ticket " + ticketId + " to admin - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to assign ticket. Please try again.");
            return "redirect:/admin/support/ticket/" + ticketId;
        }
    }

    // Bulk actions
    @PostMapping("/tickets/bulk-action")
    public String bulkAction(@RequestParam("action") String action,
                           @RequestParam("ticketIds") List<Long> ticketIds,
                           @RequestParam(value = "bulkStatus", required = false) SupportTicket.TicketStatus bulkStatus,
                           @RequestParam(value = "bulkAssignedAdmin", required = false) Long bulkAssignedAdmin,
                           Principal principal,
                           RedirectAttributes redirectAttributes) {
        
        try {
            Administrator admin = getAdminFromPrincipal(principal);
            
            switch (action) {
                case "update_status":
                    if (bulkStatus != null) {
                        for (Long ticketId : ticketIds) {
                            supportTicketService.updateTicketStatus(ticketId, bulkStatus, admin, 
                                "Bulk status update");
                        }
                        redirectAttributes.addFlashAttribute("successMessage", 
                            ticketIds.size() + " tickets updated successfully.");
                    }
                    break;
                    
                case "assign":
                    if (bulkAssignedAdmin != null) {
                        Administrator assignedAdmin = administratorRepository.findById(bulkAssignedAdmin)
                            .orElse(admin);
                        for (Long ticketId : ticketIds) {
                            SupportTicket ticket = supportTicketService.findTicketById(ticketId);
                            supportTicketService.updateTicketStatus(ticketId, ticket.getStatus(), 
                                assignedAdmin, "Bulk assignment");
                        }
                        redirectAttributes.addFlashAttribute("successMessage", 
                            ticketIds.size() + " tickets assigned successfully.");
                    }
                    break;
            }
            
        } catch (Exception e) {
            logger.severe("Error performing bulk action: " + action + " - " + e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", 
                "Failed to perform bulk action. Please try again.");
        }
        
        return "redirect:/admin/support/tickets";
    }

    // AJAX: Get ticket statistics
    @GetMapping("/api/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getTicketStats() {
        try {
            Map<String, Object> stats = supportTicketService.getDashboardStatistics();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            logger.severe("Error getting admin ticket stats - " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    // AJAX: Search tickets
    @GetMapping("/api/tickets/search")
    @ResponseBody
    public ResponseEntity<Page<SupportTicket>> searchTickets(@RequestParam String query,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "10") int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<SupportTicket> tickets = supportTicketService.searchTickets(query, pageable);
            return ResponseEntity.ok(tickets);
        } catch (Exception e) {
            logger.severe("Error searching tickets - " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    // Private helper methods
    private Administrator getAdminFromPrincipal(Principal principal) {
        return administratorRepository.findByEmail(principal.getName())
            .orElseThrow(() -> new RuntimeException("Administrator not found: " + principal.getName()));
    }

    private List<Map<String, String>> getTicketStatuses() {
        return Arrays.asList(
            Map.of("value", "OPEN", "label", "Open"),
            Map.of("value", "IN_PROGRESS", "label", "In Progress"),
            Map.of("value", "PENDING_USER_RESPONSE", "label", "Pending User Response"),
            Map.of("value", "RESOLVED", "label", "Resolved"),
            Map.of("value", "CLOSED", "label", "Closed"),
            Map.of("value", "CANCELLED", "label", "Cancelled")
        );
    }

    private List<Map<String, String>> getTicketPriorities() {
        return Arrays.asList(
            Map.of("value", "LOW", "label", "Low"),
            Map.of("value", "MEDIUM", "label", "Medium"),
            Map.of("value", "HIGH", "label", "High"),
            Map.of("value", "CRITICAL", "label", "Critical")
        );
    }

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
}