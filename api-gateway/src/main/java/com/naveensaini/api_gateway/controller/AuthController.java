package com.naveensaini.api_gateway.controller;

import com.naveensaini.api_gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/login")
    public Mono<Map<String, String>> login(@RequestBody Map<String, String> credentials) {
        String username = credentials.get("username");
        String password = credentials.get("password");

        // Simple validation (in real app, check database)
        if ("admin".equals(username) && "password".equals(password)) {
            String token = jwtUtil.generateToken(username);
            return Mono.just(Map.of(
                    "token", token,
                    "username", username,
                    "message", "Login successful"
            ));
        }

        return Mono.just(Map.of(
                "error", "Invalid credentials"
        ));
    }

    @GetMapping("/validate")
    public Mono<Map<String, String>> validate(@RequestHeader("Authorization") String authHeader) {
        if (authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            if (jwtUtil.validateToken(token)) {
                String username = jwtUtil.extractUsername(token);
                return Mono.just(Map.of(
                        "valid", "true",
                        "username", username
                ));
            }
        }
        return Mono.just(Map.of("valid", "false"));
    }
}