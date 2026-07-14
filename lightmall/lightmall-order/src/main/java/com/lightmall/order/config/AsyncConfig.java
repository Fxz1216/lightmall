package com.lightmall.order.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务配置
 *
 * <p>为下单后的异步副作用(发站内信、加积分等)提供独立线程池,避免阻塞下单主流程,
 * 同时防止无界队列拖垮系统。</p>
 *
 * <p>拒绝策略选用 {@code CallerRunsPolicy}:队列满时由调用线程执行,起到天然限流作用,
 * 不丢任务也不抛异常。</p>
 */
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    /** 核心线程数 */
    private static final int CORE = 10;
    /** 最大线程数 */
    private static final int MAX = 50;
    /** 队列容量 */
    private static final int QUEUE = 500;

    @Bean("orderAsyncExecutor")
    public Executor orderAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(CORE);
        executor.setMaxPoolSize(MAX);
        executor.setQueueCapacity(QUEUE);
        executor.setKeepAliveSeconds(60);
        executor.setThreadNamePrefix("order-async-");
        // 队列满时由调用线程执行,自然限流
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    @Override
    public Executor getAsyncExecutor() {
        return orderAsyncExecutor();
    }
}
