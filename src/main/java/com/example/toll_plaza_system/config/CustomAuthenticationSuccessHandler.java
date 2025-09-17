package com.example.toll_plaza_system.config;

import java.io.IOException;
import java.util.Collection;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        boolean isAdmin = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        // Debug output
        System.out.println("DEBUG: Authentication successful for user: " + authentication.getName());
        System.out.println("DEBUG: User authorities: " + authorities);
        System.out.println("DEBUG: Is admin: " + isAdmin);
        
        // Simple role-based redirection - no additional validation here
        // The RoleBasedLoginFilter already handled the role validation
        if (isAdmin) {
            System.out.println("DEBUG: Redirecting admin user to /admin/dashboard");
            response.sendRedirect(request.getContextPath() + "/admin/dashboard");
        } else {
            System.out.println("DEBUG: Redirecting regular user to /dashboard");
            response.sendRedirect(request.getContextPath() + "/dashboard");
        }
    }
}


