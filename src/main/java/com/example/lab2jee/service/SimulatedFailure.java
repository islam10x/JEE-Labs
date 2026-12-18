package com.example.lab2jee.service;

// checked exception, only used by the rollback demo
public class SimulatedFailure extends Exception {
    public SimulatedFailure(String message) {
        super(message);
    }
}
