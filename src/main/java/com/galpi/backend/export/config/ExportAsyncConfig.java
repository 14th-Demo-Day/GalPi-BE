package com.galpi.backend.export.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 내보내기 전용 스레드풀. 문서 생성은 메모리를 쓰므로 동시에 2개까지만 돌린다 (EC2 1GB 기준).
 */
@Configuration
@EnableAsync
public class ExportAsyncConfig {

    public static final String EXECUTOR = "exportExecutor";

    @Bean(name = EXECUTOR)
    public ThreadPoolTaskExecutor exportExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("export-");
        executor.initialize();
        return executor;
    }
}