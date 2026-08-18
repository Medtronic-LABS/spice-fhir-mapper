package com.mdtlabs.coreplatform.fhirmapper.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * Redis template for {@code DistrictPartitionResolver}'s facility-to-district-code cache
 * (UHIS-1882/UHIS-1883). Kept local to fhir-mapper (mirrors common-service's {@code RedisConfig}
 * per-purpose-bean style) rather than adding to the shared module, since this cache is specific
 * to fhir-mapper's write path. Reuses the {@link RedisConnectionFactory} common-service already
 * registers.
 */
@Configuration
public class DistrictPartitionRedisConfig {

    @Bean
    RedisTemplate<String, String> districtPartitionRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, String> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.afterPropertiesSet();
        return template;
    }
}
