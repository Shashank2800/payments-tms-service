package com.ina.gtms.config;

import com.ina.gtms.bulkjob.model.BulkJobStatus;
import io.netty.resolver.DefaultAddressResolverGroup;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class CommonConfig {

    @Bean
    public ExecutorService securityContextExecutor() {

        ExecutorService executorService =
                Executors.newFixedThreadPool(10);

        return new DelegatingSecurityContextExecutorService(
                executorService
        );
    }


    @Bean
    public WebClient.Builder webClient() {

        HttpClient httpClient = HttpClient.create()
                .resolver(DefaultAddressResolverGroup.INSTANCE);

        return WebClient.builder()
                .clientConnector(
                        new ReactorClientHttpConnector(httpClient));
    }

    @Bean
    public RedisTemplate<String, BulkJobStatus> bulkJobRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, BulkJobStatus> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new Jackson2JsonRedisSerializer<>(BulkJobStatus.class));
        template.afterPropertiesSet();
        return template;
    }

    @Bean("bulkExecutor")
    public Executor bulkExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("bulk-worker-");
        executor.initialize();
        return executor;
    }

}
