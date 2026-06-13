package com.hly.july.gateway.filter;

import com.hly.july.common.db.utils.RedisUtils;
import com.hly.july.common.core.result.ResultCode;
import com.hly.july.gateway.util.WebUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.annotation.Resource;

/**
 * 基于 RedisUtils 计数器的 IP 级滑动窗口限流过滤器。
 * <p>
 * 采用滑动窗口计数法（sliding window counter）：仅依赖 Redis 的 INCR 计数器，
 * 维护当前窗口与上一窗口两个计数，按当前窗口已流逝比例对上一窗口加权，
 * 从而在不使用 ZSET 日志的前提下近似实现滑动窗口，平滑掉固定窗口的临界突刺。
 * <p>
 * 排序参考 {@code AuthFilter}（order = 0），本过滤器 order = -1，先于认证过滤器执行，
 * 在认证开销之前拦截超额流量；不改变原有认证过滤流程。
 * 超过阈值时通过 {@link WebUtils} 写回 {@link ResultCode#TOKEN_ACCESS_FORBIDDEN}，
 * 保持响应式 Mono 链式风格。
 *
 * @author Linyuan Hou
 */
@Component
@Slf4j
public class RateLimitGlobalFilter implements GlobalFilter, Ordered {

    private static final String RATE_LIMIT_KEY_PREFIX = "gateway:rate_limit:";

    @Resource
    private RedisUtils redisUtils;

    /**
     * 单个滑动窗口内允许的最大请求数。
     */
    @Value("${gateway.rate-limit.threshold:100}")
    private long threshold;

    /**
     * 滑动窗口大小（秒）。
     */
    @Value("${gateway.rate-limit.window-seconds:60}")
    private long windowSeconds;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        String ip = resolveClientIp(request);

        try {
            long windowMillis = windowSeconds * 1000L;
            long now = System.currentTimeMillis();
            long currentWindow = now / windowMillis;
            long elapsedInWindow = now % windowMillis;

            String currentKey = RATE_LIMIT_KEY_PREFIX + ip + ":" + currentWindow;
            String previousKey = RATE_LIMIT_KEY_PREFIX + ip + ":" + (currentWindow - 1);

            long currentCount = redisUtils.stringIncr(currentKey, 1);
            if (currentCount == 1) {
                // 首次进入当前窗口时设置过期：保留两个窗口周期，确保上一窗口计数在重叠期内可用
                redisUtils.expire(currentKey, windowSeconds * 2);
            }

            long previousCount = parseCount(redisUtils.get(previousKey));
            double previousWeight = (double) (windowMillis - elapsedInWindow) / windowMillis;
            double estimatedCount = previousCount * previousWeight + currentCount;

            log.info("Gateway RateLimitGlobalFilter, ip:{}, estimated:{}, threshold:{}, current:{}, previous:{}",
                    ip, estimatedCount, threshold, currentCount, previousCount);

            if (estimatedCount > threshold) {
                log.warn("Gateway RateLimitGlobalFilter rejected, ip:{}, estimated:{} exceeds threshold:{}",
                        ip, estimatedCount, threshold);
                return WebUtils.writeFailedToResponse(response, ResultCode.TOKEN_ACCESS_FORBIDDEN);
            }
        } catch (Exception e) {
            // 失败放行：Redis 异常时不阻断流量，避免限流组件影响主链路可用性
            log.error("Gateway RateLimitGlobalFilter error, ip:{}, e:{}", ip, e.getMessage());
        }

        return chain.filter(exchange);
    }

    /**
     * 解析客户端真实 IP：优先取 X-Forwarded-For 首段，其次取连接远端地址。
     */
    private String resolveClientIp(ServerHttpRequest request) {
        String forwardedFor = request.getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.isNotBlank(forwardedFor)) {
            return forwardedFor.split(",")[0].trim();
        }
        if (request.getRemoteAddress() != null && request.getRemoteAddress().getAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }

    private long parseCount(Object value) {
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    @Override
    public int getOrder() {
        // 先于 AuthFilter（order = 0）执行，在认证之前完成限流；不改变认证过滤器排序
        return -1;
    }
}
