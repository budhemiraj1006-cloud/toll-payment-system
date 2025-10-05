package com.example.toll_plaza_system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.CreationTimestamp;
import com.tollplaza.management.entity.Administrator;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "ticket_responses")
public class TicketResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "response_id")
    private Long responseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket supportTicket;

    @NotBlank(message = "Response message is required")
    @Size(max = 2000, message = "Response message cannot exceed 2000 characters")
    @Column(name = "response_message", nullable = false, length = 2000)
    private String responseMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "response_type", nullable = false)
    private ResponseType responseType;

    // For admin responses
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_id")
    private Administrator admin;

    // For user responses
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "is_internal_note")
    private boolean isInternalNote = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "ticketResponse", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<TicketAttachment> attachments;

    // Enum for response types
    public enum ResponseType {
        USER_RESPONSE, ADMIN_RESPONSE, SYSTEM_UPDATE, INTERNAL_NOTE
    }

    // Helper methods
    public String getResponseTypeName() {
        switch (responseType) {
            case USER_RESPONSE: return "User Response";
            case ADMIN_RESPONSE: return "Admin Response";
            case SYSTEM_UPDATE: return "System Update";
            case INTERNAL_NOTE: return "Internal Note";
            default: return responseType.name();
        }
    }

    public String getResponderName() {
        switch (responseType) {
            case USER_RESPONSE:
                return user != null ? user.getFullName() : "User";
            case ADMIN_RESPONSE:
                return admin != null ? admin.getName() : "Admin";
            case SYSTEM_UPDATE:
                return "System";
            case INTERNAL_NOTE:
                return admin != null ? admin.getName() + " (Internal)" : "Admin (Internal)";
            default:
                return "Unknown";
        }
    }

    public String getResponseIcon() {
        switch (responseType) {
            case USER_RESPONSE: return "fas fa-user";
            case ADMIN_RESPONSE: return "fas fa-user-shield";
            case SYSTEM_UPDATE: return "fas fa-cog";
            case INTERNAL_NOTE: return "fas fa-sticky-note";
            default: return "fas fa-comment";
        }
    }

    public String getResponseBadgeClass() {
        switch (responseType) {
            case USER_RESPONSE: return "badge-primary";
            case ADMIN_RESPONSE: return "badge-success";
            case SYSTEM_UPDATE: return "badge-info";
            case INTERNAL_NOTE: return "badge-warning";
            default: return "badge-secondary";
        }
    }
    
    // Constructors
    public TicketResponse() {}
    
    public TicketResponse(SupportTicket supportTicket, String responseMessage, ResponseType responseType) {
        this.supportTicket = supportTicket;
        this.responseMessage = responseMessage;
        this.responseType = responseType;
    }
    
    // Getters and Setters
    public Long getResponseId() { return responseId; }
    public void setResponseId(Long responseId) { this.responseId = responseId; }
    
    public SupportTicket getSupportTicket() { return supportTicket; }
    public void setSupportTicket(SupportTicket supportTicket) { this.supportTicket = supportTicket; }
    
    public String getResponseMessage() { return responseMessage; }
    public void setResponseMessage(String responseMessage) { this.responseMessage = responseMessage; }
    
    public ResponseType getResponseType() { return responseType; }
    public void setResponseType(ResponseType responseType) { this.responseType = responseType; }
    
    public Administrator getAdmin() { return admin; }
    public void setAdmin(Administrator admin) { this.admin = admin; }
    
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    
    public boolean isInternalNote() { return isInternalNote; }
    public void setInternalNote(boolean internalNote) { this.isInternalNote = internalNote; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public List<TicketAttachment> getAttachments() { return attachments; }
    public void setAttachments(List<TicketAttachment> attachments) { this.attachments = attachments; }
}
