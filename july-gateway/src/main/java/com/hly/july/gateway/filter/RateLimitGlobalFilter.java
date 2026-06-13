package com.hly.july.gateway.filter;

import com.hly.july.common.core.result.ResultCode;
import com.hly.july.common.db.utils.RedisUtils;
import com.hly.july.gateway.util.WebUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;
import java.net.InetSocketAddress;

/**
 * IP级滑动窗口限流全局过滤器
 * 基于Redis计数器实现固定窗口限流，每个IP每分钟最多60次请求
 *
 * @author Linyuan Hou
 * @date 2021/3/24
 */
@Component
@Slf4j
public class RateLimitGlobalFilter implements GlobalFilter, Ordered {

    private static final long MAX_REQUESTS_PER_WINDOW = 60;
    private static final long WINDOW_SIZE_SECONDS = 60;
    private static final String RATE_LIMIT_KEY_PREFIX = "rate_limit:";
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    @Resource
    private RedisUtils redisUtils;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        String ip = getClientIp(request);
        log.info("RateLimitGlobalFilter request from IP: {}", ip);

        long windowId = System.currentTimeMillis() / (WINDOW_SIZE_SECONDS * 1000);
        String key = RATE_LIMIT_KEY_PREFIX + ip + ":" + windowId;

        long count = redisUtils.stringIncr(key, 1);
        if (count == 1) {
            redisUtils.expire(key, WINDOW_SIZE_SECONDS);
        }

        if (count > MAX_REQUESTS_PER_WINDOW) {
            log.warn("Rate limit exceeded for IP: {}, count: {}", ip, count);
            return WebUtils.writeFailedToResponse(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
        }

        return chain.filter(exchange);
    }

    /**
     * 获取客户端真实IP，优先从X-Forwarded-For获取，降级使用RemoteAddress
     */
    private String getClientIp(ServerHttpRequest request) {
        HttpHeaders headers = request.getHeaders();
        String xForwardedFor = headers.getFirst(X_FORWARDED_FOR);
        if (StringUtils.isNotBlank(xForwardedFor)) {
            // X-Forwarded-For可能包含多个IP，取第一个（最原始的客户端IP）
            return xForwardedFor.split(",")[0].trim();
        }

        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress != null && remoteAddress.getAddress() != null) {
            return remoteAddress.getAddress().getHostAddress();
        }

        return "unknown";
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
