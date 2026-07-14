package com.lightmall.gateway.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 网关统一响应处理器
 *
 * <p>当 JWT 校验失败时,返回统一格式的 JSON 错误响应。</p>
 */
public class GatewayResponseHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 返回 401 未授权响应
     */
    public static Mono<Void> writeUnauthorized(ServerWebExchange exchange, String message) {
        return writeResponse(exchange, HttpStatus.UNAUTHORIZED, 401, message);
    }

    /**
     * 返回 429 限流响应
     */
    public static Mono<Void> writeTooManyRequests(ServerWebExchange exchange, String message) {
        return writeResponse(exchange, HttpStatus.TOO_MANY_REQUESTS, 429, message);
    }

    /**
     * 写入统一 JSON 响应
     */
    private static Mono<Void> writeResponse(ServerWebExchange exchange, HttpStatus httpStatus,
                                            int code, String message) {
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

        exchange.getResponse().setStatusCode(httpStatus);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = json.getBytes();
        return exchange.getResponse().writeWith(
                Mono.just(exchange.getResponse().bufferFactory().wrap(bytes)));
    }
}
