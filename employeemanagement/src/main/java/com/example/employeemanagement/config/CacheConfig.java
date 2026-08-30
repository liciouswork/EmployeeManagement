package com.example.employeemanagement.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {
    // No explicit CacheManager bean needed — Spring Boot autoconfigures a
    // JCacheCacheManager because it finds ehcache's JSR-107 provider on the
    // classpath plus spring.cache.jcache.config pointing at the XML above.
}
