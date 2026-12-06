package com.ina.gtms.security.authz.config;

import com.ina.gtms.security.authz.model.UserAuthzData;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class DynamicAuthorizationConfig {

    @Bean
    public RedisTemplate<String, UserAuthzData> userAuthzRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, UserAuthzData> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new Jackson2JsonRedisSerializer<>(UserAuthzData.class));
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new Jackson2JsonRedisSerializer<>(UserAuthzData.class));
        template.afterPropertiesSet();
        return template;
    }
}

