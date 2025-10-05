package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.*;
import com.example.toll_plaza_system.repository.*;
import com.tollplaza.management.entity.Administrator;
import com.tollplaza.management.repository.AdministratorRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

@Service
@Transactional
public class SupportTicketService {
    
    private static final Logger logger = Logger.getLogger(SupportTicketService.class.getName());

    @Autowired
    private SupportTicketRepository supportTicketRepository;
    @Autowired
    private TicketResponseRepository ticketResponseRepository;
    @Autowired
    private TicketAttachmentRepository ticketAttachmentRepository;
    @Autowired
    private TollPlazaRepository tollPlazaRepository;
    @Autowired
    private AdministratorRepository administratorRepository;
    @Autowired
    private FileUploadService fileUploadService;
    @Autowired
    private EmailNotificationService emailNotificationService;

    // Create new support ticket
    public SupportTicket createTicket(CreateTicketRequest request, User user) {
        logger.info("Creating new support ticket for user: " + user.getEmail());

        SupportTicket ticket = new SupportTicket();
        ticket.setTicketNumber(generateTicketNumber());
        ticket.setUser(user);
        ticket.setProblemCategory(request.getProblemCategory());
        ticket.setProblemTitle(request.getProblemTitle());
        ticket.setProblemDescription(request.getProblemDescription());
        ticket.setTransactionId(request.getTransactionId());
        ticket.setAmountInvolved(request.getAmountInvolved());
        
        // Set toll plaza if provided
        if (request.getTollPlazaId() != null) {
            Optional<TollPlaza> tollPlaza = tollPlazaRepository.findById(request.getTollPlazaId());
            tollPlaza.ifPresent(ticket::setTollPlaza);
        }

        // Set priority based on category
        ticket.setPriority(determinePriority(request.getProblemCategory()));
        ticket.setStatus(SupportTicket.TicketStatus.OPEN);

        SupportTicket savedTicket = supportTicketRepository.save(ticket);

        // Handle file attachments if any
        if (request.getAttachments() != null && !request.getAttachments().isEmpty()) {
            handleAttachments(savedTicket, null, request.getAttachments(), user, null);
        }

        // Send email notification
        try {
            emailNotificationService.sendTicketCreatedNotification(savedTicket);
        } catch (Exception e) {
            logger.warning("Failed to send ticket creation notification for ticket: " + savedTicket.getTicketNumber());
        }

        logger.info("Created support ticket: " + savedTicket.getTicketNumber());
        return savedTicket;
    }

    // Add response to ticket
    public TicketResponse addResponse(Long ticketId, String responseMessage, 
                                     TicketResponse.ResponseType responseType,
                                     User user, Administrator admin,
                                     List<MultipartFile> attachments,
                                     boolean isInternalNote) {
        
        SupportTicket ticket = findTicketById(ticketId);
        
        TicketResponse response = new TicketResponse();
        response.setSupportTicket(ticket);
        response.setResponseMessage(responseMessage);
        response.setResponseType(responseType);
        response.setUser(user);
        response.setAdmin(admin);
        response.setInternalNote(isInternalNote);

        TicketResponse savedResponse = ticketResponseRepository.save(response);

        // Handle file attachments
        if (attachments != null && !attachments.isEmpty()) {
            handleAttachments(ticket, savedResponse, attachments, user, admin);
        }

        // Update ticket status if needed
        updateTicketStatus(ticket, responseType);

        // Send email notification
        try {
            if (!isInternalNote) {
                if (responseType == TicketResponse.ResponseType.ADMIN_RESPONSE) {
                    emailNotificationService.sendAdminResponseNotification(ticket, savedResponse);
                } else if (responseType == TicketResponse.ResponseType.USER_RESPONSE) {
                    emailNotificationService.sendUserResponseNotification(ticket, savedResponse);
                }
            }
        } catch (Exception e) {
            logger.warning("Failed to send response notification for ticket: " + ticket.getTicketNumber());
        }

        return savedResponse;
    }

    // Update ticket status
    public SupportTicket updateTicketStatus(Long ticketId, SupportTicket.TicketStatus newStatus, 
                                           Administrator admin, String adminNotes) {
        SupportTicket ticket = findTicketById(ticketId);
        SupportTicket.TicketStatus oldStatus = ticket.getStatus();
        
        ticket.setStatus(newStatus);
        ticket.setAssignedAdmin(admin);
        ticket.setAdminNotes(adminNotes);

        // Set resolved/closed timestamps
        if (newStatus == SupportTicket.TicketStatus.RESOLVED && oldStatus != SupportTicket.TicketStatus.RESOLVED) {
            ticket.setResolvedAt(LocalDateTime.now());
        }
        if (newStatus == SupportTicket.TicketStatus.CLOSED && oldStatus != SupportTicket.TicketStatus.CLOSED) {
            ticket.setClosedAt(LocalDateTime.now());
        }

        SupportTicket updatedTicket = supportTicketRepository.save(ticket);

        // Add system update response
        if (oldStatus != newStatus) {
            addSystemUpdateResponse(updatedTicket, oldStatus, newStatus, admin);
        }

        // Send status update notification
        try {
            emailNotificationService.sendStatusUpdateNotification(updatedTicket, oldStatus, newStatus);
        } catch (Exception e) {
            logger.warning("Failed to send status update notification for ticket: " + ticket.getTicketNumber());
        }

        return updatedTicket;
    }

    // Get ticket by ID
    @Transactional(readOnly = true)
    public SupportTicket findTicketById(Long ticketId) {
        return supportTicketRepository.findById(ticketId)
            .orElseThrow(() -> new EntityNotFoundException("Support ticket not found with ID: " + ticketId));
    }

    // Get ticket by ticket number
    @Transactional(readOnly = true)
    public SupportTicket findTicketByNumber(String ticketNumber) {
        return supportTicketRepository.findByTicketNumber(ticketNumber)
            .orElseThrow(() -> new EntityNotFoundException("Support ticket not found with number: " + ticketNumber));
    }

    // Get user tickets
    @Transactional(readOnly = true)
    public Page<SupportTicket> getUserTickets(User user, Pageable pageable) {
        return supportTicketRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    // Search tickets (exclude test users)
    @Transactional(readOnly = true)
    public Page<SupportTicket> searchTickets(String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return supportTicketRepository.findAllRealUserTickets(pageable);
        }
        return supportTicketRepository.searchByKeyword(keyword, pageable);
    }

    // Search user tickets
    @Transactional(readOnly = true)
    public Page<SupportTicket> searchUserTickets(User user, String keyword, Pageable pageable) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return supportTicketRepository.findByUserOrderByCreatedAtDesc(user, pageable);
        }
        return supportTicketRepository.searchUserTicketsByKeyword(user, keyword, pageable);
    }

    // Get ticket responses
    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketResponses(Long ticketId, boolean includeInternal) {
        SupportTicket ticket = findTicketById(ticketId);
        if (includeInternal) {
            return ticketResponseRepository.findBySupportTicketOrderByCreatedAtAsc(ticket);
        } else {
            return ticketResponseRepository.findPublicResponsesByTicket(ticket);
        }
    }

    // Get ticket attachments
    @Transactional(readOnly = true)
    public List<TicketAttachment> getTicketAttachments(Long ticketId) {
        SupportTicket ticket = findTicketById(ticketId);
        return ticketAttachmentRepository.findAllAttachmentsByTicket(ticket);
    }

    // Get dashboard statistics
    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStatistics() {
        Object[] stats = supportTicketRepository.getTicketStatistics();
        Map<String, Object> result = new HashMap<>();
        
        if (stats != null && stats.length >= 4) {
            result.put("openCount", ((Number) stats[0]).longValue());
            result.put("inProgressCount", ((Number) stats[1]).longValue());
            result.put("pendingCount", ((Number) stats[2]).longValue());
            result.put("resolvedCount", ((Number) stats[3]).longValue());
        } else {
            result.put("openCount", 0L);
            result.put("inProgressCount", 0L);
            result.put("pendingCount", 0L);
            result.put("resolvedCount", 0L);
        }

        result.put("totalActiveCount", supportTicketRepository.countActiveTickets());
        
        // Calculate today's date range
        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDay = today.atTime(LocalTime.MAX);
        result.put("todayCount", supportTicketRepository.countTicketsInDateRange(startOfDay, endOfDay));
        
        return result;
    }

    // Get user dashboard statistics
    @Transactional(readOnly = true)
    public Map<String, Object> getUserDashboardStatistics(User user) {
        Object[] stats = supportTicketRepository.getUserTicketStatistics(user);
        Map<String, Object> result = new HashMap<>();
        
        if (stats != null && stats.length >= 4) {
            result.put("openCount", ((Number) stats[0]).longValue());
            result.put("inProgressCount", ((Number) stats[1]).longValue());
            result.put("pendingCount", ((Number) stats[2]).longValue());
            result.put("resolvedCount", ((Number) stats[3]).longValue());
        } else {
            result.put("openCount", 0L);
            result.put("inProgressCount", 0L);
            result.put("pendingCount", 0L);
            result.put("resolvedCount", 0L);
        }

        result.put("totalCount", supportTicketRepository.countByUser(user));
        
        return result;
    }

    // Private helper methods

    private String generateTicketNumber() {
        Integer maxNumber = supportTicketRepository.getMaxTicketNumber();
        int nextNumber = (maxNumber != null ? maxNumber : 0) + 1;
        return String.format("TPS%06d", nextNumber);
    }

    private SupportTicket.TicketPriority determinePriority(String category) {
        switch (category.toLowerCase()) {
            case "payment_failure":
            case "account_locked":
                return SupportTicket.TicketPriority.HIGH;
            case "transaction_discrepancy":
            case "wallet_issues":
                return SupportTicket.TicketPriority.MEDIUM;
            case "general_inquiry":
            case "feature_request":
                return SupportTicket.TicketPriority.LOW;
            default:
                return SupportTicket.TicketPriority.MEDIUM;
        }
    }

    private void updateTicketStatus(SupportTicket ticket, TicketResponse.ResponseType responseType) {
        if (responseType == TicketResponse.ResponseType.ADMIN_RESPONSE && 
            ticket.getStatus() == SupportTicket.TicketStatus.OPEN) {
            ticket.setStatus(SupportTicket.TicketStatus.IN_PROGRESS);
            supportTicketRepository.save(ticket);
        } else if (responseType == TicketResponse.ResponseType.USER_RESPONSE &&
                   ticket.getStatus() == SupportTicket.TicketStatus.PENDING_USER_RESPONSE) {
            ticket.setStatus(SupportTicket.TicketStatus.IN_PROGRESS);
            supportTicketRepository.save(ticket);
        }
    }

    private void addSystemUpdateResponse(SupportTicket ticket, SupportTicket.TicketStatus oldStatus, 
                                        SupportTicket.TicketStatus newStatus, Administrator admin) {
        String message = String.format("Ticket status changed from %s to %s", 
                                      oldStatus.name(), newStatus.name());
        
        TicketResponse systemResponse = new TicketResponse();
        systemResponse.setSupportTicket(ticket);
        systemResponse.setResponseMessage(message);
        systemResponse.setResponseType(TicketResponse.ResponseType.SYSTEM_UPDATE);
        systemResponse.setAdmin(admin);
        
        ticketResponseRepository.save(systemResponse);
    }

    private void handleAttachments(SupportTicket ticket, TicketResponse response, 
                                  List<MultipartFile> attachments, User user, Administrator admin) {
        for (MultipartFile file : attachments) {
            try {
                String storedFilename = fileUploadService.storeFile(file, "support-attachments");
                
                TicketAttachment attachment = new TicketAttachment();
                attachment.setSupportTicket(ticket);
                attachment.setTicketResponse(response);
                attachment.setOriginalFilename(file.getOriginalFilename());
                attachment.setStoredFilename(storedFilename);
                attachment.setFilePath(fileUploadService.getFilePath("support-attachments", storedFilename));
                attachment.setContentType(file.getContentType());
                attachment.setFileSize(file.getSize());
                attachment.setUploadedByUser(user);
                attachment.setUploadedByAdmin(admin);

                ticketAttachmentRepository.save(attachment);
            } catch (Exception e) {
                logger.severe("Failed to upload attachment for ticket: " + ticket.getTicketNumber() + " - " + e.getMessage());
            }
        }
    }

    // DTO classes
    public static class CreateTicketRequest {
        private String problemCategory;
        private String problemTitle;
        private String problemDescription;
        private Long tollPlazaId;
        private String transactionId;
        private BigDecimal amountInvolved;
        private List<MultipartFile> attachments;

        // Getters and setters
        public String getProblemCategory() { return problemCategory; }
        public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }

        public String getProblemTitle() { return problemTitle; }
        public void setProblemTitle(String problemTitle) { this.problemTitle = problemTitle; }

        public String getProblemDescription() { return problemDescription; }
        public void setProblemDescription(String problemDescription) { this.problemDescription = problemDescription; }

        public Long getTollPlazaId() { return tollPlazaId; }
        public void setTollPlazaId(Long tollPlazaId) { this.tollPlazaId = tollPlazaId; }

        public String getTransactionId() { return transactionId; }
        public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

        public BigDecimal getAmountInvolved() { return amountInvolved; }
        public void setAmountInvolved(BigDecimal amountInvolved) { this.amountInvolved = amountInvolved; }

        public List<MultipartFile> getAttachments() { return attachments; }
        public void setAttachments(List<MultipartFile> attachments) { this.attachments = attachments; }
    }
}