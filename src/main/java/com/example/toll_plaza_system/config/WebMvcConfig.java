package com.example.toll_plaza_system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC Configuration for Toll Plaza Management System
 * 
 * This configuration ensures that:
 * 1. Static resources (CSS, JS, Images) are served correctly
 * 2. HTML pages are accessible via friendly URLs
 * 3. Default route serves the main landing page
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    /**
     * Configure static resource handling
     * Maps static resources to appropriate paths
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve static resources (CSS, JS, Images, HTML files)
        registry.addResourceHandler("/static/**")
                .addResourceLocations("classpath:/static/")
                .setCachePeriod(31556926); // Cache for 1 year for performance

        // Serve CSS files
        registry.addResourceHandler("/css/**")
                .addResourceLocations("classpath:/static/css/")
                .setCachePeriod(31556926);

        // Serve JavaScript files
        registry.addResourceHandler("/js/**")
                .addResourceLocations("classpath:/static/js/")
                .setCachePeriod(31556926);

        // Serve image files
        registry.addResourceHandler("/images/**")
                .addResourceLocations("classpath:/static/images/")
                .setCachePeriod(31556926);

        // Serve HTML files directly
        registry.addResourceHandler("/*.html")
                .addResourceLocations("classpath:/static/")
                .setCachePeriod(0); // Don't cache HTML for development

        // Add favicon and other root-level assets
        registry.addResourceHandler("/favicon.ico")
                .addResourceLocations("classpath:/static/images/")
                .setCachePeriod(31556926);
    }

    /**
     * Configure view controllers for friendly URLs
     * Maps URLs to static HTML pages without needing separate controller methods
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Main landing page
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/home").setViewName("forward:/index.html");
        
        // Authentication pages - redirect to main website with login modal
        registry.addViewController("/login").setViewName("redirect:/?login=true");
        registry.addViewController("/user-login").setViewName("redirect:/?login=true");
        registry.addViewController("/admin-login").setViewName("redirect:/?login=true");
        registry.addViewController("/admin/login").setViewName("redirect:/?login=true");
        
        // Additional pages (for future development)
        registry.addViewController("/features").setViewName("forward:/index.html#features");
        registry.addViewController("/pricing").setViewName("forward:/index.html#pricing");
        registry.addViewController("/about").setViewName("forward:/index.html#about");
        registry.addViewController("/contact").setViewName("forward:/index.html#contact");
    }
}
