package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.services.implementations.OrderNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    @ResponseStatus(NOT_FOUND)
    public Map<String, String> handleOrderNotFound(OrderNotFoundException exception) {
        return Map.of("error", exception.getMessage());
    }
}
