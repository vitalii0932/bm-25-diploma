package com.searchengine.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Configures a dedicated thread pool for background parse jobs.
 *
 * <p>We keep the pool small (2 core, 4 max) — crawling is I/O-bound and
 * submitting too many parallel HTTP requests to the same host can trigger
 * rate-limiting.  Increase {@code maxPoolSize} if you want higher throughput.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "parserExecutor")
    public Executor parserExecutor() {
        ThreadPoolTaskExecutor exec = new ThreadPoolTaskExecutor();
        exec.setCorePoolSize(2);
        exec.setMaxPoolSize(4);
        exec.setQueueCapacity(50);
        exec.setThreadNamePrefix("parser-");
        exec.setWaitForTasksToCompleteOnShutdown(false); // don't block shutdown
        exec.initialize();
        return exec;
    }
}
