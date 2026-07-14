package com.lightmall.common.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Jackson 全局配置
 *
 * <p>将超出 JavaScript 安全整数范围(Number.MAX_SAFE_INTEGER = 2^53 - 1)的 Long 值
 * 序列化为 String,避免前端 JS 解析时精度丢失。</p>
 *
 * <p>雪花 ID 是 19 位数字,远超 JS 的 16 位安全范围,
 * 不处理会导致前端拿到的 ID 与后端不一致(如 2070937821627146241 → 2070937821627146240)。</p>
 */
@Configuration
public class JacksonConfig {

    private static final long JS_MAX_SAFE_INTEGER = 9007199254740991L;

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer longSafeJsonCustomizer() {
        return builder -> {
            builder.serializerByType(Long.class, new LongSafeSerializer());
            builder.serializerByType(Long.TYPE, new LongSafeSerializer());
        };
    }

    /**
     * Long 安全序列化器
     *
     * <p>超过 JS 安全范围的 Long 序列化为 String,其他保持数字。</p>
     */
    public static class LongSafeSerializer extends JsonSerializer<Long> {
        @Override
        public void serialize(Long value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
            } else if (value > JS_MAX_SAFE_INTEGER || value < -JS_MAX_SAFE_INTEGER) {
                gen.writeString(value.toString());
            } else {
                gen.writeNumber(value);
            }
        }
    }
}
