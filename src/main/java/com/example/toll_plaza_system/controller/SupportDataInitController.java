package com.example.toll_plaza_system.controller;

import com.example.toll_plaza_system.service.SupportTicketInitializationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;

@Controller
@RequestMapping("/admin/support")
public class SupportDataInitController {

    @Autowired
    private SupportTicketInitializationService supportTicketInitializationService;

    /**
     * Initialize sample support ticket data - for development and testing only
     */
    @GetMapping("/init-data")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> initializeSampleData() {
        Map<String, Object> response = new HashMap<>();
        try {
            supportTicketInitializationService.initializeSampleSupportTickets();
            response.put("success", true);
            response.put("message", "Sample support ticket data initialized successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }
}