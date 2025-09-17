package com.example.toll_plaza_system.config;

import com.example.toll_plaza_system.security.ApiKeyAuthenticationFilter;
import com.example.toll_plaza_system.security.RateLimitingFilter;
import com.example.toll_plaza_system.security.SecurityHeadersFilter;
import com.example.toll_plaza_system.security.CustomAuthenticationEntryPoint;
import com.example.toll_plaza_system.security.CustomAccessDeniedHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.List;

/**
 * Production Security Configuration
 * Implements comprehensive security measures for production deployment
 */
@Configuration
@EnableWebSecurity
@Profile("production")
public class ProductionSecurityConfig {

    @Value("${app.cors.allowed-origins:}")
    private String[] allowedOrigins;

    @Value("${app.security.api-key.header:X-API-Key}")
    private String apiKeyHeader;

    @Value("${app.security.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${app.security.csrf.enabled:false}")
    private boolean csrfEnabled;

    /**
     * Main security filter chain for production
     */
    @Bean
    public SecurityFilterChain productionSecurityFilterChain(HttpSecurity http) throws Exception {
        http
            // Disable CSRF for API endpoints but enable for web forms
            .csrf(csrf -> {
                if (!csrfEnabled) {
                    csrf.disable();
                } else {
                    csrf.ignoringRequestMatchers("/api/**", "/webhooks/**");
                }
            })

            // CORS configuration
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // Session management - stateless for APIs
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

            // Security headers
            .headers(headers -> headers
                .addHeaderWriter((request, response) -> {
                    response.setHeader("X-Content-Type-Options", "nosniff");
                    response.setHeader("X-Frame-Options", "DENY");
                    response.setHeader("X-XSS-Protection", "1; mode=block");
                    response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains; preload");
                    response.setHeader("Content-Security-Policy", 
                        "default-src 'self'; " +
                        "script-src 'self' 'unsafe-inline' https://checkout.razorpay.com https://js.stripe.com; " +
                        "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; " +
                        "font-src 'self' https://fonts.gstatic.com; " +
                        "img-src 'self' data: https:; " +
                        "connect-src 'self' https://api.razorpay.com https://api.stripe.com; " +
                        "frame-src https://api.razorpay.com https://js.stripe.com");
                })
            )

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers("/", "/home", "/login", "/register", "/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .requestMatchers("/api/public/**", "/actuator/health").permitAll()
                
                // Webhook endpoints (secured by signature verification)
                .requestMatchers("/api/webhooks/**").permitAll()
                
                // API endpoints require authentication
                .requestMatchers("/api/**").authenticated()
                
                // User dashboard requires authentication
                .requestMatchers("/user/**").hasRole("USER")
                
                // Admin endpoints require admin role
                .requestMatchers("/admin/**").hasRole("ADMIN")
                
                // All other requests require authentication
                .anyRequest().authenticated()
            )

            // Custom authentication entry point
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint(customAuthenticationEntryPoint())
                .accessDeniedHandler(customAccessDeniedHandler())
            )

            // Add custom security filters
            .addFilterBefore(securityHeadersFilter(), UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(apiKeyAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        // Add rate limiting filter if enabled
        if (rateLimitEnabled) {
            http.addFilterAfter(rateLimitingFilter(), ApiKeyAuthenticationFilter.class);
        }

        return http.build();
    }

    /**
     * Password encoder for production
     */
    @Bean
    public PasswordEncoder productionPasswordEncoder() {
        // Use BCrypt with strength 12 for production
        return new BCryptPasswordEncoder(12);
    }

    /**
     * CORS configuration for production
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Set allowed origins from configuration
        if (allowedOrigins.length > 0) {
            configuration.setAllowedOriginPatterns(Arrays.asList(allowedOrigins));
        } else {
            // Default to secure origins only
            configuration.setAllowedOriginPatterns(Arrays.asList("https://*.yourdomain.com"));
        }
        
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
            "Content-Type", "Authorization", "X-Requested-With", "X-API-Key", "X-CSRF-TOKEN"
        ));
        configuration.setExposedHeaders(Arrays.asList("X-Total-Count", "X-Page-Count"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L); // Cache preflight for 1 hour
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        source.registerCorsConfiguration("/webhooks/**", configuration);
        
        return source;
    }

    /**
     * Security headers filter
     */
    @Bean
    public SecurityHeadersFilter securityHeadersFilter() {
        return new SecurityHeadersFilter();
    }

    /**
     * API key authentication filter
     */
    @Bean
    public ApiKeyAuthenticationFilter apiKeyAuthenticationFilter() {
        return new ApiKeyAuthenticationFilter();
    }

    /**
     * Rate limiting filter
     */
    @Bean
    public RateLimitingFilter rateLimitingFilter() {
        return new RateLimitingFilter();
    }

    /**
     * Custom authentication entry point
     */
    @Bean
    public CustomAuthenticationEntryPoint customAuthenticationEntryPoint() {
        return new CustomAuthenticationEntryPoint();
    }

    /**
     * Custom access denied handler
     */
    @Bean
    public CustomAccessDeniedHandler customAccessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }
}
