package com.codeWithBishwash.scan_and_dine.config;

import org.springframework.core.io.ClassPathResource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.script.RedisScript;

@Configuration
public class RedisScriptConfig {

    @Bean
    public RedisScript<Long> incrementAndExpireScript() {
        return RedisScript.of(new ClassPathResource("rate_limit.lua"), Long.class);
    }
}