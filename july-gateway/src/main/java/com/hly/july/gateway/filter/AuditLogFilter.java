package com.hly.july.gateway.filter;

import cn.hutool.json.JSONObject;
import com.hly.july.common.db.utils.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;
import java.net.InetSocketAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 审计日志过滤器。
 * 记录每次请求的路径、来源IP、耗时和响应状态，利用 RedisUtils 的 list 操作异步写入审计数据。
 * Ordered 值大于 AuthFilter，保证在认证过滤器之后执行，不阻塞主请求链。
 *
 * @author Linyuan Hou
 * @date 2026/6/13
 */
@Component
@Slf4j
public class AuditLogFilter implements GlobalFilter, Ordered {

    private static final String AUDIT_REDIS_KEY = "gateway:audit:log";
    private static final String START_TIME_ATTR = "auditStartTime";
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private RedisUtils redisUtils;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        exchange.getAttributes().put(START_TIME_ATTR, startTime);

        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        String ip = resolveClientIp(request);

        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long duration = System.currentTimeMillis() - startTime;
            ServerHttpResponse response = exchange.getResponse();
            HttpStatusCode statusCode = response.getStatusCode();
            int status = statusCode != null ? statusCode.value() : -1;

            JSONObject auditLog = new JSONObject();
            auditLog.set("path", path);
            auditLog.set("ip", ip);
            auditLog.set("duration", duration);
            auditLog.set("status", status);
            auditLog.set("timestamp", LocalDateTime.now().format(FORMATTER));

            log.info("Audit log: {}", auditLog);

            // 异步写入 Redis list，lSet 内部 rightPush，不阻塞主请求链
            try {
                redisUtils.lSet(AUDIT_REDIS_KEY, auditLog.toString());
            } catch (Exception e) {
                log.error("Failed to write audit log to Redis: {}", e.getMessage());
            }
        }));
    }

    @Override
    public int getOrder() {
        // AuthFilter order = 0，本过滤器在其之后执行
        return 1;
    }

    /**
     * 解析客户端真实 IP，兼容反向代理场景
     */
    private String resolveClientIp(ServerHttpRequest request) {
        String ip = request.getHeaders().getFirst("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) {
            return ip.split(",")[0].trim();
        }
        ip = request.getHeaders().getFirst("X-Real-IP");
        if (ip != null && !ip.isEmpty()) {
            return ip;
        }
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }
}
