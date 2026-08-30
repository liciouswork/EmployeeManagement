package com.example.employeemanagement.schedulers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

@Component
@RequiredArgsConstructor
@Slf4j
public class RefDataCacheEvictionScheduler {

    private final CacheManager cacheManager;

    // Periodic cache eviction every 15 minutes
    @Scheduled(fixedRate = 15 * 60 * 1000)
    public void evictRefDataCaches() {
        evict("departmentByCode");
        evict("titleByKey");
        log.info("Ref-data caches evicted on schedule");
    }

    private void evict(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }
}