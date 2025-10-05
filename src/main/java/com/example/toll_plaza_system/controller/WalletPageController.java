package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.User;
import com.example.toll_plaza_system.entity.WalletTransaction;
import com.example.toll_plaza_system.repository.UserRepository;
import com.example.toll_plaza_system.repository.WalletTransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/user")
public class WalletPageController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WalletTransactionRepository walletTransactionRepository;

    /**
     * Get current authenticated user
     */
    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            return null;
        }
        String username = auth.getName();
        return userRepository.findByUsername(username).orElse(null);
    }

    /**
     * Serve the wallet management page
     */
    @GetMapping("/wallet")
    @PreAuthorize("isAuthenticated()")
    public String walletPage(Model model) {
        try {
            User user = getCurrentUser();
            if (user == null) {
                return "redirect:/login?error=authentication_required";
            }

            // Get wallet balance
            BigDecimal walletBalance = user.getWalletBalance() != null ? user.getWalletBalance() : BigDecimal.ZERO;
            model.addAttribute("walletBalance", walletBalance);
            model.addAttribute("user", user);

            // Get recent wallet transactions (last 10)
            Pageable pageable = PageRequest.of(0, 10);
            List<WalletTransaction> recentTransactions = walletTransactionRepository
                    .findByUserOrderByCreatedAtDesc(user, pageable).getContent();
            model.addAttribute("recentTransactions", recentTransactions);

            // Calculate some statistics
            long totalTransactions = walletTransactionRepository.countByUserAndStatus(
                    user, WalletTransaction.WalletTransactionStatus.COMPLETED);
            model.addAttribute("totalTransactions", totalTransactions);

            BigDecimal totalTopUps = walletTransactionRepository.getTotalCredits(user);
            if (totalTopUps == null) totalTopUps = BigDecimal.ZERO;
            model.addAttribute("totalTopUps", totalTopUps);

            return "user/wallet";

        } catch (Exception e) {
            model.addAttribute("error", "Failed to load wallet information: " + e.getMessage());
            return "user/wallet";
        }
    }
}