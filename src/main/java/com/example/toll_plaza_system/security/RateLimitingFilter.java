package com.example.toll_plaza_system.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Rate limiting filter to protect against abuse and DDoS attacks
 */
@Component
public class RateLimitingFilter implements Filter {
    
    private static final Logger logger = LoggerFactory.getLogger(RateLimitingFilter.class);
    
    @Value("${app.rate.limit.requests.per.minute:60}")
    private int requestsPerMinute;
    
    @Value("${app.rate.limit.burst.size:10}")
    private int burstSize;
    
    // In-memory store for rate limiting (use Redis in production cluster)
    private final ConcurrentHashMap<String, RateLimitInfo> rateLimitStore = new ConcurrentHashMap<>();
    
    // Cleanup interval - remove old entries every 5 minutes
    private final long CLEANUP_INTERVAL = 5 * 60 * 1000; // 5 minutes
    private volatile long lastCleanup = System.currentTimeMillis();
    
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        logger.info("Rate limiting filter initialized: {} requests per minute", requestsPerMinute);
    }
    
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        // Skip rate limiting for certain endpoints
        if (shouldSkipRateLimit(httpRequest.getRequestURI())) {
            chain.doFilter(request, response);
            return;
        }
        
        String clientId = getClientIdentifier(httpRequest);
        
        if (isRateLimited(clientId)) {
            handleRateLimitExceeded(httpResponse, clientId);
            return;
        }
        
        // Clean up old entries periodically
        performPeriodicCleanup();
        
        chain.doFilter(request, response);
    }
    
    private String getClientIdentifier(HttpServletRequest request) {
        // Try to get client IP, considering proxy headers
        String clientIP = getClientIP(request);
        
        // For authenticated requests, also consider user ID
        String userInfo = "";
        if (request.getRemoteUser() != null) {
            userInfo = "_user_" + request.getRemoteUser();
        }
        
        return clientIP + userInfo;
    }
    
    private String getClientIP(HttpServletRequest request) {
        String[] headers = {
            "X-Forwarded-For",
            "X-Real-IP",
            "CF-Connecting-IP", // Cloudflare
            "X-Cluster-Client-IP"
        };
        
        for (String header : headers) {
            String ip = request.getHeader(header);
            if (ip != null && !ip.isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
                // Handle comma-separated IPs (X-Forwarded-For can contain multiple IPs)
                return ip.split(",")[0].trim();
            }
        }
        
        return request.getRemoteAddr();
    }
    
    private boolean shouldSkipRateLimit(String requestURI) {
        // Skip rate limiting for static resources and health checks
        return requestURI.startsWith("/css/") ||
               requestURI.startsWith("/js/") ||
               requestURI.startsWith("/images/") ||
               requestURI.startsWith("/favicon.ico") ||
               requestURI.equals("/actuator/health");
    }
    
    private boolean isRateLimited(String clientId) {
        long currentTime = System.currentTimeMillis();
        long windowStart = currentTime - 60000; // 1 minute window
        
        RateLimitInfo rateLimitInfo = rateLimitStore.computeIfAbsent(clientId, 
            k -> new RateLimitInfo());
        
        synchronized (rateLimitInfo) {
            // Remove requests outside the current window
            rateLimitInfo.requests.removeIf(timestamp -> timestamp < windowStart);
            
            // Check if rate limit exceeded
            if (rateLimitInfo.requests.size() >= requestsPerMinute) {
                rateLimitInfo.blockedRequests.incrementAndGet();
                rateLimitInfo.lastBlocked.set(currentTime);
                
                logger.warn("Rate limit exceeded for client: {}, requests in window: {}", 
                           clientId, rateLimitInfo.requests.size());
                return true;
            }
            
            // Add current request
            rateLimitInfo.requests.add(currentTime);
            rateLimitInfo.totalRequests.incrementAndGet();
            rateLimitInfo.lastRequest.set(currentTime);
            
            return false;
        }
    }
    
    private void handleRateLimitExceeded(HttpServletResponse response, String clientId) 
            throws IOException {
        
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType("application/json");
        response.setHeader("Retry-After", "60"); // Retry after 60 seconds
        response.setHeader("X-RateLimit-Limit", String.valueOf(requestsPerMinute));
        response.setHeader("X-RateLimit-Remaining", "0");
        response.setHeader("X-RateLimit-Reset", String.valueOf(System.currentTimeMillis() + 60000));
        
        String errorResponse = "{\n" +
            "  \"error\": \"Rate limit exceeded\",\n" +
            "  \"message\": \"Too many requests. Please try again later.\",\n" +
            "  \"limit\": " + requestsPerMinute + ",\n" +
            "  \"window\": \"1 minute\",\n" +
            "  \"retry_after\": 60\n" +
            "}";
        
        response.getWriter().write(errorResponse);
        
        logger.warn("Rate limit exceeded response sent to client: {}", clientId);
    }
    
    private void performPeriodicCleanup() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastCleanup > CLEANUP_INTERVAL) {
            lastCleanup = currentTime;
            
            // Remove entries older than 10 minutes
            long cutoff = currentTime - (10 * 60 * 1000);
            
            rateLimitStore.entrySet().removeIf(entry -> {
                RateLimitInfo info = entry.getValue();
                return info.lastRequest.get() < cutoff;
            });
            
            logger.debug("Rate limit store cleanup completed. Active entries: {}", 
                        rateLimitStore.size());
        }
    }
    
    @Override
    public void destroy() {
        rateLimitStore.clear();
        logger.info("Rate limiting filter destroyed");
    }
    
    /**
     * Rate limit information for each client
     */
    private static class RateLimitInfo {
        private final java.util.List<Long> requests = new java.util.ArrayList<>();
        private final AtomicInteger totalRequests = new AtomicInteger(0);
        private final AtomicInteger blockedRequests = new AtomicInteger(0);
        private final AtomicLong lastRequest = new AtomicLong(System.currentTimeMillis());
        private final AtomicLong lastBlocked = new AtomicLong(0);
    }
}
