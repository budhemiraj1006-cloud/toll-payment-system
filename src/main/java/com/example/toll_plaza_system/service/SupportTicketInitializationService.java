package com.example.toll_plaza_system.service;

import com.example.toll_plaza_system.entity.SupportTicket;
import com.example.toll_plaza_system.entity.TicketResponse;
import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.repository.SupportTicketRepository;
import com.example.toll_plaza_system.repository.TicketResponseRepository;
import com.example.toll_plaza_system.repository.TollPlazaRepository;
import com.example.toll_plaza_system.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SupportTicketInitializationService {

    @Autowired
    private SupportTicketRepository supportTicketRepository;

    @Autowired
    private TicketResponseRepository ticketResponseRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TollPlazaRepository tollPlazaRepository;

    @Transactional
    public void initializeSampleSupportTickets() {
        System.out.println("🎫 Initializing sample support tickets...");
        
        // Check if tickets already exist
        long existingCount = supportTicketRepository.count();
        if (existingCount > 0) {
            System.out.println("    ⚠️ Support tickets already exist (" + existingCount + "), skipping creation.");
            return;
        }

        // Get users and toll plazas
        List<User> users = userRepository.findAll();
        List<TollPlaza> plazas = tollPlazaRepository.findAll();
        
        if (users.size() < 2) {
            System.out.println("    ❌ Not enough users to create support tickets.");
            return;
        }

        User user1 = users.get(1); // John Doe or second user
        User user2 = users.size() > 2 ? users.get(2) : users.get(1); // Jane Smith or fallback
        User user3 = users.size() > 3 ? users.get(3) : users.get(1); // Mike Johnson or fallback

        try {
            // Ticket 1: Payment Failure - High Priority - OPEN
            SupportTicket ticket1 = new SupportTicket();
            ticket1.setTicketNumber("TPS000001");
            ticket1.setUser(user1);
            ticket1.setProblemCategory("payment_failure");
            ticket1.setProblemTitle("Payment deducted but toll gate didn't open");
            ticket1.setProblemDescription("I was charged Rs. 145 for Mumbai-Pune Expressway toll but the gate didn't open. The transaction shows as successful in my bank statement but I had to pay again at the toll plaza. Please refund the duplicate charge.");
            ticket1.setTransactionId("TXN_001_DUPLICATE");
            ticket1.setAmountInvolved(new BigDecimal("145.00"));
            ticket1.setPriority(SupportTicket.TicketPriority.HIGH);
            ticket1.setStatus(SupportTicket.TicketStatus.OPEN);
            if (!plazas.isEmpty()) {
                ticket1.setTollPlaza(plazas.get(0));
            }
            supportTicketRepository.save(ticket1);

            // Ticket 2: Wallet Issues - Medium Priority - IN_PROGRESS
            SupportTicket ticket2 = new SupportTicket();
            ticket2.setTicketNumber("TPS000002");
            ticket2.setUser(user2);
            ticket2.setProblemCategory("wallet_issues");
            ticket2.setProblemTitle("Wallet balance not updated after recharge");
            ticket2.setProblemDescription("I added Rs. 1000 to my wallet 2 hours ago but the balance is still showing as Rs. 50. The money has been debited from my bank account. Transaction ID: WALLET_RECHARGE_001");
            ticket2.setTransactionId("WALLET_RECHARGE_001");
            ticket2.setAmountInvolved(new BigDecimal("1000.00"));
            ticket2.setPriority(SupportTicket.TicketPriority.MEDIUM);
            ticket2.setStatus(SupportTicket.TicketStatus.IN_PROGRESS);
            ticket2.setAdminNotes("Under investigation by payments team");
            supportTicketRepository.save(ticket2);

            // Add response to ticket2
            TicketResponse response1 = new TicketResponse();
            response1.setSupportTicket(ticket2);
            response1.setResponseMessage("Thank you for reporting this issue. We have identified a delay in wallet recharge processing. Our technical team is working on it and your wallet will be updated within the next 2 hours.");
            response1.setResponseType(TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response1);

            // Ticket 3: Transaction Discrepancy - Medium Priority - PENDING_USER_RESPONSE
            SupportTicket ticket3 = new SupportTicket();
            ticket3.setTicketNumber("TPS000003");
            ticket3.setUser(user3);
            ticket3.setProblemCategory("transaction_discrepancy");
            ticket3.setProblemTitle("Charged wrong amount for motorcycle");
            ticket3.setProblemDescription("I was charged Rs. 135 for my motorcycle at Khalapur toll plaza but the rate should be Rs. 55 for motorcycles. Please correct the charges.");
            ticket3.setTransactionId("TXN_MC_WRONG_RATE");
            ticket3.setAmountInvolved(new BigDecimal("135.00"));
            ticket3.setPriority(SupportTicket.TicketPriority.MEDIUM);
            ticket3.setStatus(SupportTicket.TicketStatus.PENDING_USER_RESPONSE);
            if (plazas.size() > 1) {
                ticket3.setTollPlaza(plazas.get(1));
            }
            supportTicketRepository.save(ticket3);

            // Add admin response to ticket3
            TicketResponse response2 = new TicketResponse();
            response2.setSupportTicket(ticket3);
            response2.setResponseMessage("Thank you for contacting us. We have reviewed your transaction and it appears there might have been a vehicle type misclassification. Could you please confirm your vehicle registration number and attach a photo of your motorcycle for verification?");
            response2.setResponseType(TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response2);

            // Ticket 4: Account Problems - Medium Priority - RESOLVED
            SupportTicket ticket4 = new SupportTicket();
            ticket4.setTicketNumber("TPS000004");
            ticket4.setUser(user1);
            ticket4.setProblemCategory("account_problems");
            ticket4.setProblemTitle("Unable to login to my account");
            ticket4.setProblemDescription("I forgot my password and the reset email is not coming to my inbox. I have checked spam folder as well. Please help me reset my password.");
            ticket4.setPriority(SupportTicket.TicketPriority.MEDIUM);
            ticket4.setStatus(SupportTicket.TicketStatus.RESOLVED);
            ticket4.setResolvedAt(LocalDateTime.now().minusDays(1));
            ticket4.setResolutionDescription("Password reset link sent to alternate email address provided by user");
            supportTicketRepository.save(ticket4);

            // Ticket 5: Technical Problems - High Priority - OPEN
            SupportTicket ticket5 = new SupportTicket();
            ticket5.setTicketNumber("TPS000005");
            ticket5.setUser(user2);
            ticket5.setProblemCategory("technical_problems");
            ticket5.setProblemTitle("App crashes when trying to pay toll");
            ticket5.setProblemDescription("The mobile app crashes every time I try to make a payment. This has been happening since yesterday. I have tried restarting the app and my phone but the problem persists. Phone: iPhone 13, iOS 16.4");
            ticket5.setPriority(SupportTicket.TicketPriority.HIGH);
            ticket5.setStatus(SupportTicket.TicketStatus.OPEN);
            supportTicketRepository.save(ticket5);

            // Ticket 6: General Inquiry - Low Priority - CLOSED
            SupportTicket ticket6 = new SupportTicket();
            ticket6.setTicketNumber("TPS000006");
            ticket6.setUser(user3);
            ticket6.setProblemCategory("general_inquiry");
            ticket6.setProblemTitle("How to get monthly pass for frequent travel?");
            ticket6.setProblemDescription("I travel from Mumbai to Pune daily for work. Are there any monthly passes or discounted rates available for frequent travelers? What are the requirements and how do I apply?");
            ticket6.setPriority(SupportTicket.TicketPriority.LOW);
            ticket6.setStatus(SupportTicket.TicketStatus.CLOSED);
            ticket6.setClosedAt(LocalDateTime.now().minusDays(2));
            supportTicketRepository.save(ticket6);

            // Add response to closed inquiry
            TicketResponse response3 = new TicketResponse();
            response3.setSupportTicket(ticket6);
            response3.setResponseMessage("Thank you for your inquiry. We currently offer a 15% discount for users with our Premium membership. You can apply for a monthly pass through our website under 'Membership Plans'. The monthly pass costs Rs. 2500 and provides unlimited travel on Mumbai-Pune Expressway.");
            response3.setResponseType(TicketResponse.ResponseType.ADMIN_RESPONSE);
            ticketResponseRepository.save(response3);

            long createdTickets = supportTicketRepository.count();
            long createdResponses = ticketResponseRepository.count();
            
            System.out.println("    ✓ Created " + createdTickets + " sample support tickets");
            System.out.println("    ✓ Created " + createdResponses + " ticket responses");
            System.out.println("      - Open tickets: 3");
            System.out.println("      - In Progress tickets: 1");
            System.out.println("      - Pending User Response tickets: 1");
            System.out.println("      - Resolved tickets: 1");
            System.out.println("      - Closed tickets: 1");

        } catch (Exception e) {
            System.err.println("    ❌ Error creating sample support tickets: " + e.getMessage());
            e.printStackTrace();
        }
    }
}