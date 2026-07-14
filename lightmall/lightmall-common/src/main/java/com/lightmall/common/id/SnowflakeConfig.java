package com.lightmall.common.id;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 雪花 ID 配置
 *
 * <p>application.yml:</p>
 * <pre>
 * lightmall:
 *   snowflake:
 *     worker-id: 1   # 0~1023
 * </pre>
 */
@Configuration
public class SnowflakeConfig {

    @Value("${lightmall.snowflake.worker-id:1}")
    private Long workerId;

    @Bean
    public SnowflakeIdWorker snowflakeIdWorker() {
        return new SnowflakeIdWorker(workerId);
    }
}
