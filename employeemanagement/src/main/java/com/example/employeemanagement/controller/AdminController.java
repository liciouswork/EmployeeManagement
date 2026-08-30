package com.example.employeemanagement.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/admin/cache")
@RequiredArgsConstructor
public class AdminController {

    private final CacheManager cacheManager;

    // Evict all managed caches
    @DeleteMapping
    public ResponseEntity<Map<String, Object>> evictAllCaches() {
        cacheManager.getCacheNames().forEach(name -> {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        });
        return ResponseEntity.ok(Map.of(
                "message", "caches evicted",
                "caches", cacheManager.getCacheNames()
        ));
    }

    // Evict a single named cache
    @DeleteMapping("/{cacheName}")
    public ResponseEntity<Map<String, Object>> evictCache(@PathVariable String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return ResponseEntity.notFound().build();
        }
        cache.clear();
        return ResponseEntity.ok(Map.of(
                "message", "cache evicted",
                "cache", cacheName
        ));
    }
}
