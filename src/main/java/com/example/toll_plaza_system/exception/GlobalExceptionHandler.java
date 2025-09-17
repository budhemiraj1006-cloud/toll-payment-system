package com.example.toll_plaza_system.exception;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * Global Exception Handler that supports both REST API and Web UI
 * Handles exceptions for both @RestController and @Controller
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handle TollPlazaNotFoundException for both API and Web requests
     */
    @ExceptionHandler(TollPlazaNotFoundException.class)
    public Object handleTollPlazaNotFound(TollPlazaNotFoundException ex, HttpServletRequest request) {
        
        // Check if it's an API request (JSON response expected)
        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.NOT_FOUND.value());
            response.put("error", "Not Found");
            response.put("message", ex.getMessage());
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.NOT_FOUND);
        }
        
        // Web request - return error page
        ModelAndView modelAndView = new ModelAndView("error/404");
        modelAndView.addObject("errorMessage", ex.getMessage());
        modelAndView.addObject("timestamp", LocalDateTime.now());
        return modelAndView;
    }

    /**
     * Handle validation exceptions for both API and Web requests
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidationExceptions(MethodArgumentNotValidException ex, HttpServletRequest request) {
        
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });

        // Check if it's an API request
        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.BAD_REQUEST.value());
            response.put("error", "Validation Failed");
            response.put("message", "Invalid input provided");
            response.put("validationErrors", fieldErrors);
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        // Web request - return to form with errors
        ModelAndView modelAndView = new ModelAndView("error/validation-error");
        modelAndView.addObject("validationErrors", fieldErrors);
        modelAndView.addObject("errorMessage", "Please correct the following errors:");
        modelAndView.addObject("timestamp", LocalDateTime.now());
        return modelAndView;
    }

    /**
     * Handle constraint violation exceptions
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Object handleConstraintViolationException(ConstraintViolationException ex, HttpServletRequest request) {
        
        Map<String, String> errors = new HashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String fieldName = violation.getPropertyPath().toString();
            String errorMessage = violation.getMessage();
            errors.put(fieldName, errorMessage);
        });

        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.BAD_REQUEST.value());
            response.put("error", "Constraint Violation");
            response.put("message", "Validation constraints violated");
            response.put("validationErrors", errors);
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        ModelAndView modelAndView = new ModelAndView("error/validation-error");
        modelAndView.addObject("validationErrors", errors);
        modelAndView.addObject("errorMessage", "Please correct the following constraint violations:");
        return modelAndView;
    }

    /**
     * Handle IllegalArgumentException
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleIllegalArgumentException(IllegalArgumentException ex, HttpServletRequest request) {
        
        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.BAD_REQUEST.value());
            response.put("error", "Bad Request");
            response.put("message", ex.getMessage());
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
        }

        ModelAndView modelAndView = new ModelAndView("error/400");
        modelAndView.addObject("errorMessage", ex.getMessage());
        modelAndView.addObject("timestamp", LocalDateTime.now());
        return modelAndView;
    }

    /**
     * Handle RuntimeException (general runtime exceptions)
     */
    @ExceptionHandler(RuntimeException.class)
    public Object handleRuntimeException(RuntimeException ex, HttpServletRequest request) {
        
        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            response.put("error", "Internal Server Error");
            response.put("message", "An unexpected error occurred");
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

        ModelAndView modelAndView = new ModelAndView("error/500");
        modelAndView.addObject("errorMessage", "An unexpected error occurred. Please try again later.");
        modelAndView.addObject("timestamp", LocalDateTime.now());
        return modelAndView;
    }

    /**
     * Handle general Exception (catch-all)
     */
    @ExceptionHandler(Exception.class)
    public Object handleGeneralException(Exception ex, HttpServletRequest request) {
        
        if (isApiRequest(request)) {
            Map<String, Object> response = new HashMap<>();
            response.put("timestamp", LocalDateTime.now());
            response.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
            response.put("error", "Internal Server Error");
            response.put("message", "An unexpected error occurred");
            response.put("path", request.getRequestURI());
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }

        ModelAndView modelAndView = new ModelAndView("error/500");
        modelAndView.addObject("errorMessage", "An unexpected error occurred. Please try again later.");
        modelAndView.addObject("timestamp", LocalDateTime.now());
        return modelAndView;
    }

    /**
     * Utility method to determine if the request is an API request
     * Based on URL pattern and Accept header
     */
    private boolean isApiRequest(HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        String acceptHeader = request.getHeader("Accept");
        
        // Check if it's an API endpoint (starts with /api/)
        if (requestURI.startsWith("/api/")) {
            return true;
        }
        
        // Check if client accepts JSON
        if (acceptHeader != null && acceptHeader.contains("application/json")) {
            return true;
        }
        
        // Check for AJAX requests
        String xRequestedWith = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equals(xRequestedWith)) {
            return true;
        }
        
        return false;
    }
}