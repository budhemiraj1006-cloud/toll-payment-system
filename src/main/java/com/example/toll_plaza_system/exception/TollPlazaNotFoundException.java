// src/main/java/com/example/toll_plaza_system/exception/TollPlazaNotFoundException.java
package com.example.toll_plaza_system.exception;

public class TollPlazaNotFoundException extends RuntimeException {
    public TollPlazaNotFoundException(String message) {
        super(message);
    }
    
    public TollPlazaNotFoundException(Long id) {
        super("Toll Plaza not found with id: " + id);
    }
}