package com.naveensaini.api_gateway.config;

import com.naveensaini.api_gateway.filter.AuthenticationFilter;
import com.naveensaini.api_gateway.filter.RateLimitFilter;
import com.naveensaini.api_gateway.filter.ResponseCacheFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private AuthenticationFilter authenticationFilter;

    @Autowired
    private ResponseCacheFilter responseCacheFilter;

    @Bean
    public RouteLocator customRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("user-service", r -> r
                        .path("/api/users/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(responseCacheFilter)
                                .filter(rateLimitFilter)
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("userServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/users")))
                        .uri("http://localhost:8081"))

                .route("order-service", r -> r
                        .path("/api/orders/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(responseCacheFilter)
                                .filter(rateLimitFilter)
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("orderServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/orders")))
                        .uri("http://localhost:8082"))

                .route("product-service", r -> r
                        .path("/api/products/**")
                        .filters(f -> f
                                .stripPrefix(1)
                                .filter(responseCacheFilter)
                                .filter(rateLimitFilter)
                                .filter(authenticationFilter)
                                .circuitBreaker(config -> config
                                        .setName("productServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/products")))
                        .uri("http://localhost:8083"))

                .build();
    }
}