package com.example.toll_plaza_system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import com.tollplaza.management.entity.Administrator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "support_tickets")
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(name = "ticket_number", unique = true, nullable = false, length = 20)
    private String ticketNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotBlank(message = "Problem category is required")
    @Column(name = "problem_category", nullable = false, length = 50)
    private String problemCategory;

    @NotBlank(message = "Problem title is required")
    @Size(max = 200, message = "Problem title cannot exceed 200 characters")
    @Column(name = "problem_title", nullable = false, length = 200)
    private String problemTitle;

    @NotBlank(message = "Problem description is required")
    @Size(max = 2000, message = "Problem description cannot exceed 2000 characters")
    @Column(name = "problem_description", nullable = false, length = 2000)
    private String problemDescription;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "toll_plaza_id")
    private TollPlaza tollPlaza;

    @Column(name = "transaction_id", length = 100)
    private String transactionId;

    @Column(name = "amount_involved", precision = 12, scale = 2)
    private BigDecimal amountInvolved;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false)
    private TicketPriority priority = TicketPriority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TicketStatus status = TicketStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_admin_id")
    private Administrator assignedAdmin;

    @Column(name = "admin_notes", length = 1000)
    private String adminNotes;

    @Column(name = "resolution_description", length = 1000)
    private String resolutionDescription;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(mappedBy = "supportTicket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<TicketResponse> responses;

    @OneToMany(mappedBy = "supportTicket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<TicketAttachment> attachments;

    // Enums
    public enum TicketPriority {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    public enum TicketStatus {
        OPEN, IN_PROGRESS, PENDING_USER_RESPONSE, RESOLVED, CLOSED, CANCELLED
    }

    // Helper methods
    public boolean isActive() {
        return status == TicketStatus.OPEN || 
               status == TicketStatus.IN_PROGRESS || 
               status == TicketStatus.PENDING_USER_RESPONSE;
    }

    public boolean isClosed() {
        return status == TicketStatus.RESOLVED || 
               status == TicketStatus.CLOSED || 
               status == TicketStatus.CANCELLED;
    }

    public String getStatusDisplayName() {
        switch (status) {
            case OPEN: return "Open";
            case IN_PROGRESS: return "In Progress";
            case PENDING_USER_RESPONSE: return "Pending Your Response";
            case RESOLVED: return "Resolved";
            case CLOSED: return "Closed";
            case CANCELLED: return "Cancelled";
            default: return status.name();
        }
    }

    public String getPriorityDisplayName() {
        switch (priority) {
            case LOW: return "Low";
            case MEDIUM: return "Medium";
            case HIGH: return "High";
            case CRITICAL: return "Critical";
            default: return priority.name();
        }
    }

    public String getStatusBadgeClass() {
        switch (status) {
            case OPEN: return "badge-primary";
            case IN_PROGRESS: return "badge-warning";
            case PENDING_USER_RESPONSE: return "badge-info";
            case RESOLVED: return "badge-success";
            case CLOSED: return "badge-secondary";
            case CANCELLED: return "badge-danger";
            default: return "badge-secondary";
        }
    }

    public String getPriorityBadgeClass() {
        switch (priority) {
            case LOW: return "badge-secondary";
            case MEDIUM: return "badge-info";
            case HIGH: return "badge-warning";
            case CRITICAL: return "badge-danger";
            default: return "badge-secondary";
        }
    }
    
    // Constructors
    public SupportTicket() {}
    
    public SupportTicket(String ticketNumber, User user, String problemCategory, String problemTitle) {
        this.ticketNumber = ticketNumber;
        this.user = user;
        this.problemCategory = problemCategory;
        this.problemTitle = problemTitle;
    }
    
    // Getters and Setters
    public Long getTicketId() { return ticketId; }
    public void setTicketId(Long ticketId) { this.ticketId = ticketId; }
    
    public String getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(String ticketNumber) { this.ticketNumber = ticketNumber; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    
    public String getProblemCategory() { return problemCategory; }
    public void setProblemCategory(String problemCategory) { this.problemCategory = problemCategory; }
    
    public String getProblemTitle() { return problemTitle; }
    public void setProblemTitle(String problemTitle) { this.problemTitle = problemTitle; }
    
    public String getProblemDescription() { return problemDescription; }
    public void setProblemDescription(String problemDescription) { this.problemDescription = problemDescription; }
    
    public TollPlaza getTollPlaza() { return tollPlaza; }
    public void setTollPlaza(TollPlaza tollPlaza) { this.tollPlaza = tollPlaza; }
    
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    
    public BigDecimal getAmountInvolved() { return amountInvolved; }
    public void setAmountInvolved(BigDecimal amountInvolved) { this.amountInvolved = amountInvolved; }
    
    public TicketPriority getPriority() { return priority; }
    public void setPriority(TicketPriority priority) { this.priority = priority; }
    
    public TicketStatus getStatus() { return status; }
    public void setStatus(TicketStatus status) { this.status = status; }
    
    public Administrator getAssignedAdmin() { return assignedAdmin; }
    public void setAssignedAdmin(Administrator assignedAdmin) { this.assignedAdmin = assignedAdmin; }
    
    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }
    
    public String getResolutionDescription() { return resolutionDescription; }
    public void setResolutionDescription(String resolutionDescription) { this.resolutionDescription = resolutionDescription; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    
    public List<TicketResponse> getResponses() { return responses; }
    public void setResponses(List<TicketResponse> responses) { this.responses = responses; }
    
    public List<TicketAttachment> getAttachments() { return attachments; }
    public void setAttachments(List<TicketAttachment> attachments) { this.attachments = attachments; }
}
