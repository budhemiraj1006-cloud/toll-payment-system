package com.example.toll_plaza_system.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RoleBasedLoginFilter extends OncePerRequestFilter {

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        
        // Only process login POST requests, avoid redirect loops
        if (!"/login".equals(request.getRequestURI()) || !"POST".equals(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        
        // Skip if this is already a redirect from our filter (avoid loops)
        if (request.getParameter("error") != null || request.getParameter("message") != null) {
            filterChain.doFilter(request, response);
            return;
        }

        String username = request.getParameter("username");
        String loginMode = request.getParameter("loginMode");
        
        // Only validate if we have both username and loginMode
        if (username != null && !username.trim().isEmpty() && loginMode != null) {
            try {
                // Load user details to check role
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                boolean isAdmin = userDetails.getAuthorities().stream()
                    .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
                
                // Check role-based access control
                System.out.println("DEBUG: User " + username + " attempting login with mode: " + loginMode + ", isAdmin: " + isAdmin);
                
                // Enforce role-based login restrictions
                if ("admin".equals(loginMode) && !isAdmin) {
                    // Regular user trying admin login - redirect back to main page with error
                    response.sendRedirect(request.getContextPath() + "/?error=true&mode=user&message=Admin+access+required.+Please+use+User+Login.");
                    return;
                }
                
                if ("user".equals(loginMode) && isAdmin) {
                    // Admin trying user login - suggest admin login
                    response.sendRedirect(request.getContextPath() + "/?error=true&mode=admin&message=Admin+account+detected.+Please+use+Admin+Login.");
                    return;
                }
                
            } catch (UsernameNotFoundException e) {
                // User doesn't exist - let normal authentication handle this
                // No need to redirect, just continue with normal authentication flow
            }
        }
        
        filterChain.doFilter(request, response);
    }
}
