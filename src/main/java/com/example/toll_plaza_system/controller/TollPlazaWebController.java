package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.entity.TollPlaza;
import com.example.toll_plaza_system.exception.TollPlazaNotFoundException;
import com.example.toll_plaza_system.service.TollPlazaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Web Controller for Thymeleaf-based UI
 * This handles HTML page rendering (separate from REST API controller)
 */
@Controller
@RequestMapping("/toll-plazas")
public class TollPlazaWebController {
    
    private final TollPlazaService tollPlazaService;
    
    @Autowired
    public TollPlazaWebController(TollPlazaService tollPlazaService) {
        this.tollPlazaService = tollPlazaService;
    }
    
    /**
     * Display all toll plazas with search functionality
     * URL: /toll-plazas or /toll-plazas?search=keyword
     */
    @GetMapping
    public String getAllTollPlazas(Model model, 
                                  @RequestParam(required = false) String search,
                                  @RequestParam(required = false) String error) {
        try {
            List<TollPlaza> tollPlazas;
            
            if (search != null && !search.trim().isEmpty()) {
                // First try searching by name
                tollPlazas = tollPlazaService.searchByName(search);
                
                // If no results found by name, try searching by location
                if (tollPlazas.isEmpty()) {
                    tollPlazas = tollPlazaService.searchByLocation(search);
                }
                
                model.addAttribute("searchTerm", search);
            } else {
                // Get all active toll plazas by default
                tollPlazas = tollPlazaService.getActiveTollPlazas();
            }
            
            model.addAttribute("tollPlazas", tollPlazas);
            
            // Add error message if present
            if ("notfound".equals(error)) {
                model.addAttribute("errorMessage", "Toll plaza not found!");
            }
            
            return "toll-plazas/list"; // Returns templates/toll-plazas/list.html
            
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error loading toll plazas: " + e.getMessage());
            model.addAttribute("tollPlazas", List.of()); // Empty list
            return "toll-plazas/list";
        }
    }
    
    /**
     * Display single toll plaza details
     * URL: /toll-plazas/{id}
     */
    @GetMapping("/{id}")
    public String getTollPlazaDetails(@PathVariable Long id, 
                                    Model model, 
                                    RedirectAttributes redirectAttributes) {
        try {
            TollPlaza tollPlaza = tollPlazaService.getTollPlazaById(id);
            model.addAttribute("tollPlaza", tollPlaza);
            return "toll-plazas/details"; // Returns templates/toll-plazas/details.html
            
        } catch (TollPlazaNotFoundException e) {
            redirectAttributes.addAttribute("error", "notfound");
            return "redirect:/toll-plazas";
            
        } catch (Exception e) {
            redirectAttributes.addAttribute("error", "general");
            redirectAttributes.addFlashAttribute("errorMessage", "Error loading toll plaza details");
            return "redirect:/toll-plazas";
        }
    }
    
    /**
     * Dashboard page with statistics
     * URL: /toll-plazas/dashboard
     */
    @GetMapping("/dashboard")
    public String getDashboard(Model model) {
        try {
            long totalCount = tollPlazaService.getTotalCount();
            long activeCount = tollPlazaService.getActiveCount();
            long inactiveCount = totalCount - activeCount;
            
            // Get recent toll plazas for display
            List<TollPlaza> recentTollPlazas = tollPlazaService.getActiveTollPlazas();
            // Limit to first 5 for dashboard
            if (recentTollPlazas.size() > 5) {
                recentTollPlazas = recentTollPlazas.subList(0, 5);
            }
            
            model.addAttribute("totalCount", totalCount);
            model.addAttribute("activeCount", activeCount);
            model.addAttribute("inactiveCount", inactiveCount);
            model.addAttribute("recentTollPlazas", recentTollPlazas);
            
            return "toll-plazas/dashboard"; // Returns templates/toll-plazas/dashboard.html
            
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error loading dashboard data");
            model.addAttribute("totalCount", 0L);
            model.addAttribute("activeCount", 0L);
            model.addAttribute("inactiveCount", 0L);
            model.addAttribute("recentTollPlazas", List.of());
            return "toll-plazas/dashboard";
        }
    }
    
    /**
     * Search results page (alternative endpoint for cleaner URLs)
     * URL: /toll-plazas/search?q=keyword&type=name|location
     */
    @GetMapping("/search")
    public String searchTollPlazas(@RequestParam String q,
                                  @RequestParam(defaultValue = "name") String type,
                                  Model model) {
        try {
            List<TollPlaza> tollPlazas;
            
            if ("location".equals(type)) {
                tollPlazas = tollPlazaService.searchByLocation(q);
            } else {
                tollPlazas = tollPlazaService.searchByName(q);
            }
            
            model.addAttribute("tollPlazas", tollPlazas);
            model.addAttribute("searchTerm", q);
            model.addAttribute("searchType", type);
            
            return "toll-plazas/list";
            
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error performing search: " + e.getMessage());
            model.addAttribute("tollPlazas", List.of());
            return "toll-plazas/list";
        }
    }
    
    /**
     * Home page redirect
     * URL: / or /home
     */
    @GetMapping({"/", "/home"})
    public String home() {
        return "redirect:/toll-plazas";
    }
    
    /**
     * Handle 404 errors for this controller
     */
    @ExceptionHandler(TollPlazaNotFoundException.class)
    public String handleTollPlazaNotFound(TollPlazaNotFoundException ex, 
                                        RedirectAttributes redirectAttributes) {
        redirectAttributes.addAttribute("error", "notfound");
        return "redirect:/toll-plazas";
    }
    
    /**
     * Handle general exceptions for this controller
     */
    @ExceptionHandler(Exception.class)
    public String handleGeneralException(Exception ex, 
                                       Model model) {
        model.addAttribute("errorMessage", "An unexpected error occurred: " + ex.getMessage());
        model.addAttribute("tollPlazas", List.of());
        return "toll-plazas/list";
    }
}