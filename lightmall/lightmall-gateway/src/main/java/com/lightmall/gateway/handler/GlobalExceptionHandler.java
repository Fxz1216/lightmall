package com.lightmall.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 网关全局异常处理器
 *
 * <p>捕获 Gateway 内部异常(如路由找不到、连接超时等),返回统一 JSON 格式。</p>
 * <p>优先级 -1,确保比默认的 DefaultErrorWebExceptionHandler 先执行。</p>
 */
@Slf4j
@Component
@Order(-1)
public class GlobalExceptionHandler implements ErrorWebExceptionHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus httpStatus;
        int code;
        String message;

        if (ex instanceof ResponseStatusException rse) {
            httpStatus = HttpStatus.valueOf(rse.getStatusCode().value());
            code = rse.getStatusCode().value();
            message = rse.getReason() != null ? rse.getReason() : "请求异常";
        } else {
            httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;
            code = 500;
            message = "网关内部错误: " + ex.getMessage();
            log.error("[GATEWAY-ERROR] path={} error={}",
                    exchange.getRequest().getURI().getPath(), ex.getMessage(), ex);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("message", message);
        result.put("data", null);
        result.put("timestamp", System.currentTimeMillis());
        result.put("path", exchange.getRequest().getURI().getPath());

        String json;
        try {
            json = OBJECT_MAPPER.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            json = "{\"code\":" + code + ",\"message\":\"" + message + "\"}";
        }

        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes());
        return response.writeWith(Mono.just(buffer));
    }
}
