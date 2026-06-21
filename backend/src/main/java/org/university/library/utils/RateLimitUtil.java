package org.university.library.utils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 简易内存限流工具——基于滑动窗口计数。
 * 生产环境建议使用 Bucket4j 或 Resilience4j 替代。
 */
public final class RateLimitUtil {
    private RateLimitUtil() {}

    private static final ConcurrentHashMap<String, SlidingWindow> STORE = new ConcurrentHashMap<>();

    /**
     * 检查是否允许请求。
     *
     * @param key        限流键（如 IP 或 IP+接口路径）
     * @param maxRequests 窗口内最大请求数
     * @param windowMs    窗口时长（毫秒）
     * @return true 表示允许，false 表示超限
     */
    public static boolean tryAcquire(String key, int maxRequests, long windowMs) {
        long now = System.currentTimeMillis();
        SlidingWindow window = STORE.compute(key, (k, v) -> {
            if (v == null || now > v.windowStart + windowMs) {
                return new SlidingWindow(now, new AtomicInteger(1));
            }
            v.count.incrementAndGet();
            return v;
        });
        return window.count.get() <= maxRequests;
    }

    /** 清理所有窗口记录（可用于定时任务）。 */
    public static void cleanExpired(long windowMs) {
        long now = System.currentTimeMillis();
        STORE.entrySet().removeIf(e -> now > e.getValue().windowStart + windowMs);
    }

    private record SlidingWindow(long windowStart, AtomicInteger count) {
    }
}
