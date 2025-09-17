// src/main/java/com/example/toll_plaza_system/config/WebSecurityConfig.java
package com.example.toll_plaza_system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.rememberme.JdbcTokenRepositoryImpl;
import org.springframework.security.web.authentication.rememberme.PersistentTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import javax.sql.DataSource;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class WebSecurityConfig {

    @Autowired
    private CustomAuthenticationSuccessHandler successHandler;
    
    @Autowired
    private RoleBasedLoginFilter roleBasedLoginFilter;
    
    @Autowired
    private UserDetailsService userDetailsService;
    
    @Autowired
    private DataSource dataSource;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
    
    @Bean
    public PersistentTokenRepository persistentTokenRepository() {
        JdbcTokenRepositoryImpl tokenRepository = new JdbcTokenRepositoryImpl();
        tokenRepository.setDataSource(dataSource);
        
        // Create the table if it doesn't exist
        tokenRepository.setCreateTableOnStartup(true);
        
        return tokenRepository;
    }
    
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
        .csrf(csrf -> csrf
            .disable() // Disable CSRF for development
            // Alternatively, you can ignore CSRF for H2 console only:
            // .ignoringRequestMatchers("/h2-console/**")
        )
        .headers(headers -> headers
            .frameOptions(frameOptions -> frameOptions
                .sameOrigin() // Allow frames from same origin for H2 console
                // Alternatively, you can disable frame options completely:
                // .disable()
            )
        )
        .httpBasic(httpBasic -> httpBasic.realmName("Toll Plaza System"))
        .authorizeHttpRequests(authz -> authz
            // Static web content and assets
            .requestMatchers("/", "/index.html", "/home", "/css/**", "/js/**", "/images/**", "/static/**", "/*.html").permitAll()
            // Public API endpoints
            .requestMatchers("/api", "/api/info", "/api/test/health", "/api/test/**", "/h2-console/**").permitAll()
            // Authentication API endpoints
            .requestMatchers("/api/auth/**").permitAll()
            // Authentication pages and endpoints
            .requestMatchers("/login", "/user-login", "/user-login.html", "/signup", "/register", "/user-register", "/user-register.html").permitAll()
            // System information endpoints
            .requestMatchers("/system-info", "/health").permitAll()
            .requestMatchers("/admin-login", "/admin-login.html", "/admin/login").permitAll()
            // Admin authentication API endpoint (must be public for login)
            .requestMatchers("/admin/api/authenticate").permitAll()
            // Payment webhooks
            .requestMatchers("/api/payments/stripe/webhook").permitAll()
            .requestMatchers("/api/webhooks/razorpay/webhook").permitAll()
            // Wallet test endpoints (for development/testing)
            .requestMatchers("/api/wallet/test/**").permitAll()
            // Navigation pages (for SEO/bookmarking)
            .requestMatchers("/features", "/pricing", "/about", "/contact").permitAll()
            // Test endpoints (for development/testing without authentication)
            .requestMatchers("/api/transactions/me-test", "/api/transactions").permitAll()
            // User authenticated endpoints - require authentication
            .requestMatchers("/dashboard", "/dashboard/**", "/user/**").authenticated()
            .requestMatchers("/api/transactions/me").authenticated()
            // Admin-only endpoints
            .requestMatchers("/api/transactions/export.csv").hasRole("ADMIN")
            .requestMatchers("/admin/**").hasRole("ADMIN") 
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            // All other requests require authentication
            .anyRequest().authenticated()
        )
        .formLogin(form -> form
            .loginPage("/login")
            .loginProcessingUrl("/login")
            .successHandler(successHandler)
            .failureUrl("/login?error=true")
            .usernameParameter("username")
            .passwordParameter("password")
            .permitAll()
        )
        .logout(logout -> logout
            .logoutUrl("/logout")
            .logoutSuccessUrl("/login?logout=true")
            .invalidateHttpSession(true)
            .deleteCookies("JSESSIONID", "remember-me")
            .clearAuthentication(true)
            .permitAll()
        )
        .rememberMe(rememberMe -> rememberMe
            .key("toll-plaza-remember-me")
            .tokenRepository(persistentTokenRepository())
            .userDetailsService(userDetailsService)
            .tokenValiditySeconds(86400 * 7) // 7 days
            .rememberMeParameter("remember-me")
        )
        .sessionManagement(session -> session
            .sessionCreationPolicy(org.springframework.security.config.http.SessionCreationPolicy.IF_REQUIRED)
            .sessionFixation().changeSessionId() // Prevent session fixation attacks
            .maximumSessions(3) // Allow up to 3 concurrent sessions per user
            .maxSessionsPreventsLogin(false) // Don't prevent login, just expire oldest session
            .sessionRegistry(sessionRegistry())
        )
        .exceptionHandling(exceptions -> exceptions
            .accessDeniedPage("/access-denied")
            .authenticationEntryPoint((request, response, authException) -> {
                response.sendRedirect("/login");
            })
        )
        .addFilterBefore(roleBasedLoginFilter, UsernamePasswordAuthenticationFilter.class);
    
        return http.build();
    }
}

