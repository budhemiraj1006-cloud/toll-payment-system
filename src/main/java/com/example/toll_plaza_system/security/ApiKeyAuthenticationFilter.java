package com.example.toll_plaza_system.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

/**
 * API Key Authentication Filter for securing API endpoints
 */
@Component
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(ApiKeyAuthenticationFilter.class);

    @Value("${app.security.api-key.header:X-API-Key}")
    private String apiKeyHeader;

    @Value("${app.security.api-key.value:}")
    private String apiKeyValue;

    public ApiKeyAuthenticationFilter() {
        // Default constructor for Spring dependency injection
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                    FilterChain filterChain) throws ServletException, IOException {
        
        String requestURI = request.getRequestURI();
        
        // Skip API key authentication for non-API endpoints
        if (!requestURI.startsWith("/api/") || requestURI.startsWith("/api/public/")) {
            filterChain.doFilter(request, response);
            return;
        }
        
        String apiKey = request.getHeader(apiKeyHeader);
        
        if (apiKey != null && !apiKey.isEmpty() && apiKey.equals(apiKeyValue)) {
            // Create authentication token for valid API key
            UsernamePasswordAuthenticationToken authToken = 
                new UsernamePasswordAuthenticationToken("api-client", null, 
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_API")));
            
            SecurityContextHolder.getContext().setAuthentication(authToken);
            logger.debug("API key authentication successful for request: {}", requestURI);
        }
        
        filterChain.doFilter(request, response);
    }
}
