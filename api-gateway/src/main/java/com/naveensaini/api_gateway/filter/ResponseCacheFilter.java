package com.naveensaini.api_gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Gateway filter to cache HTTP responses for improved performance
 */
@Component
public class ResponseCacheFilter implements GatewayFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(ResponseCacheFilter.class);

    private final Map<String, CachedResponse> cache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION_MS = 5 * 60 * 1000; // 5 minutes

    private final AtomicLong cacheHits = new AtomicLong(0);
    private final AtomicLong cacheMisses = new AtomicLong(0);
    private final AtomicLong totalRequests = new AtomicLong(0);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String cacheKey = generateCacheKey(exchange);
        totalRequests.incrementAndGet();

        log.debug("Processing request: {} {}", exchange.getRequest().getMethod(), cacheKey);

        // Only cache GET requests
        if (!HttpMethod.GET.equals(exchange.getRequest().getMethod())) {
            log.debug("Skipping cache for non-GET request: {}", exchange.getRequest().getMethod());
            return chain.filter(exchange);
        }

        // Check cache
        CachedResponse cached = cache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            cacheHits.incrementAndGet();
            log.info("CACHE HIT: {} | Total Hits: {} | Hit Rate: {}%", cacheKey, cacheHits.get(), String.format("%.2f", getHitRate()));
            return writeCachedResponse(exchange, cached);
        }

        if (cached != null && cached.isExpired()) {
            log.debug("Cache entry expired for: {}", cacheKey);
            cache.remove(cacheKey);
        }

        cacheMisses.incrementAndGet();
        log.info("CACHE MISS: {} | Total Misses: {} | Cache Size: {}", cacheKey, cacheMisses.get(), cache.size());

        // Capture and cache response
        return cacheResponse(exchange, chain, cacheKey);
    }

    private String generateCacheKey(ServerWebExchange exchange) {
        String path = exchange.getRequest().getURI().getPath();
        String query = exchange.getRequest().getURI().getQuery();
        return path + (query != null ? "?" + query : "");
    }

    private Mono<Void> writeCachedResponse(ServerWebExchange exchange, CachedResponse cached) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().setContentType(cached.contentType);
        response.getHeaders().add("X-Cache", "HIT");

        log.debug("Serving cached response for: {} | Size: {} bytes | Content-Type: {}", generateCacheKey(exchange), cached.content.length, cached.contentType);

        DataBufferFactory bufferFactory = response.bufferFactory();
        DataBuffer buffer = bufferFactory.wrap(cached.content);

        return response.writeWith(Mono.just(buffer));
    }

    private Mono<Void> cacheResponse(ServerWebExchange exchange, GatewayFilterChain chain, String cacheKey) {
        ServerHttpResponse originalResponse = exchange.getResponse();
        DataBufferFactory bufferFactory = originalResponse.bufferFactory();

        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
            @Override
            @NonNull
            public Mono<Void> writeWith(@NonNull org.reactivestreams.Publisher<? extends DataBuffer> body) {
                if (getStatusCode() != null && getStatusCode().equals(HttpStatus.OK)) {
                    Flux<DataBuffer> flux = Flux.from(body);

                    return flux.collectList().flatMap(dataBuffers -> {
                        // Combine all data buffers
                        DataBuffer joinedBuffer = bufferFactory.join(dataBuffers);

                        // Extract content
                        byte[] content = new byte[joinedBuffer.readableByteCount()];
                        joinedBuffer.read(content);
                        DataBufferUtils.release(joinedBuffer);

                        // Cache the response
                        CachedResponse cached = new CachedResponse(content, getHeaders().getContentType(), System.currentTimeMillis() + CACHE_DURATION_MS);
                        cache.put(cacheKey, cached);

                        log.info("Response CACHED: {} | Size: {} bytes | Cache Size: {} | Content-Type: {}", cacheKey, content.length, cache.size(), getHeaders().getContentType());

                        // Add cache header
                        getHeaders().add("X-Cache", "MISS");

                        // Write the original response
                        DataBuffer buffer = bufferFactory.wrap(content);
                        return getDelegate().writeWith(Mono.just(buffer));
                    });
                }

                return getDelegate().writeWith(body);
            }
        };

        return chain.filter(exchange.mutate().response(decoratedResponse).build());
    }

    /**
     * Inner class to store cached response data
     */
    private record CachedResponse(byte[] content, MediaType contentType, long expiryTime) {

        public boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    /**
     * Clear the cache manually if needed
     */
    public void clearCache() {
        int size = cache.size();
        cache.clear();
        log.info("Cache cleared. Removed {} entries", size);
        logCacheStats();
    }

    /**
     * Remove expired entries from cache
     */
    public void cleanupExpiredEntries() {
        int beforeSize = cache.size();
        cache.entrySet().removeIf(entry -> entry.getValue().isExpired());
        int removedCount = beforeSize - cache.size();
        log.info("Cache cleanup completed. Removed {} expired entries. Current size: {}", removedCount, cache.size());
    }

    /**
     * Get cache hit rate percentage
     */
    private double getHitRate() {
        long total = totalRequests.get();
        if (total == 0) return 0.0;
        return (cacheHits.get() * 100.0) / total;
    }

    /**
     * Log cache statistics
     */
    public void logCacheStats() {
        log.info("=== Cache Statistics ===");
        log.info("Total Requests: {}", totalRequests.get());
        log.info("Cache Hits: {}", cacheHits.get());
        log.info("Cache Misses: {}", cacheMisses.get());
        log.info("Hit Rate: {}%", String.format("%.2f", getHitRate()));
        log.info("Current Cache Size: {}", cache.size());
        log.info("=======================");
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}