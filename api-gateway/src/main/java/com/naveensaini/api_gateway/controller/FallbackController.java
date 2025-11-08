package com.naveensaini.api_gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/users")
    public Mono<ResponseEntity<Map<String, Object>>> userServiceFallback() {
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "User Service is temporarily unavailable",
                        "message", "Please try again later",
                        "timestamp", LocalDateTime.now().toString(),
                        "service", "user-service"
                )));
    }

    @GetMapping("/orders")
    public Mono<ResponseEntity<Map<String, Object>>> orderServiceFallback() {
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Order Service is temporarily unavailable",
                        "message", "Please try again later",
                        "timestamp", LocalDateTime.now().toString(),
                        "service", "order-service"
                )));
    }

    @GetMapping("/products")
    public Mono<ResponseEntity<Map<String, Object>>> productServiceFallback() {
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "error", "Product Service is temporarily unavailable",
                        "message", "Please try again later",
                        "timestamp", LocalDateTime.now().toString(),
                        "service", "product-service"
                )));
    }
}