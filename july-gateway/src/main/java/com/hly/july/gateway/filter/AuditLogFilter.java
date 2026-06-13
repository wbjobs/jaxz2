package com.hly.july.gateway.filter;

import cn.hutool.json.JSONObject;
import com.hly.july.common.core.util.DateUtils;
import com.hly.july.common.db.utils.RedisUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import javax.annotation.Resource;
import java.net.InetSocketAddress;

/**
 * 审计日志过滤器：记录每次请求的路径、来源IP、耗时和响应状态，
 * 并利用 {@link RedisUtils} 的 list 操作异步写入审计数据。
 * <p>
 * Ordered 值为 1，大于 {@link AuthFilter}(0)，因此在 AuthFilter 之后执行；
 * 审计写入在下游链路完成后(.then)进行，并 offload 到 boundedElastic 线程，
 * 不阻塞 WebFlux 主请求链，保持响应式 {@code Mono<Void>} 链式调用风格。
 *
 * @author Linyuan Hou
 */
@Component
@Slf4j
public class AuditLogFilter implements GlobalFilter, Ordered {

    /** 审计日志在 Redis 中的 list key */
    private static final String AUDIT_LOG_KEY = "gateway:audit:log";

    /** 取真实来源IP时优先解析的代理头 */
    private static final String X_FORWARDED_FOR = "X-Forwarded-For";

    @Resource
    private RedisUtils redisUtils;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long startTime = System.currentTimeMillis();
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().toString();
        String sourceIp = resolveSourceIp(request);

        // 在下游链路完成后再记录审计：此时响应状态已可获取；整体保持 Mono<Void> 链式风格。
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long duration = System.currentTimeMillis() - startTime;
            int status = resolveStatus(exchange);

            JSONObject audit = new JSONObject();
            audit.set("path", path);
            audit.set("sourceIp", sourceIp);
            audit.set("durationMs", duration);
            audit.set("status", status);
            audit.set("timestamp", DateUtils.getCurrentDateTime().toString());

            writeAuditAsync(audit);
        }));
    }

    /**
     * 利用 RedisUtils 的 list 操作异步写入审计数据。
     * 通过 boundedElastic 调度器 offload 阻塞式 Redis 调用，fire-and-forget，
     * 既不阻塞 reactor 主线程，也不延迟主请求链的响应。
     *
     * @param audit 审计数据
     */
    private void writeAuditAsync(JSONObject audit) {
        Mono.fromRunnable(() -> redisUtils.lSet(AUDIT_LOG_KEY, audit.toString()))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(
                        unused -> { },
                        e -> log.error("Gateway AuditLogFilter async write failed:{}", e.getMessage())
                );
    }

    /**
     * 解析来源IP：优先取 X-Forwarded-For 首段（网关后真实客户端IP），回退到 remoteAddress。
     *
     * @param request 请求
     * @return 来源IP，无法解析时返回 "unknown"
     */
    private String resolveSourceIp(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst(X_FORWARDED_FOR);
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        InetSocketAddress remoteAddress = request.getRemoteAddress();
        if (remoteAddress == null || remoteAddress.getAddress() == null) {
            return "unknown";
        }
        return remoteAddress.getAddress().getHostAddress();
    }

    /**
     * 解析响应状态码，未设置时返回 0。
     *
     * @param exchange 当前请求上下文
     * @return 响应状态码
     */
    private int resolveStatus(ServerWebExchange exchange) {
        HttpStatus status = exchange.getResponse().getStatusCode();
        return status == null ? 0 : status.value();
    }

    @Override
    public int getOrder() {
        // 大于 AuthFilter(0)，在 AuthFilter 之后执行
        return 1;
    }
}
