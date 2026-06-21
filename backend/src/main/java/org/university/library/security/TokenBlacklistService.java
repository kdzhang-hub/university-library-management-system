package org.university.library.security;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

/**
 * JWT Token 黑名单——将已登出或需要撤销的 Token 存储在此，配合 JwtAuthenticationFilter 拦截。
 *
 * <p><b>生产环境注意事项：</b></p>
 * <ul>
 *   <li>当前为内存存储实现，重启后黑名单丢失，仅适用于单实例开发和测试环境。</li>
 *   <li>生产环境请替换为 Redis（推荐）：使用 Redis String 类型，Key = "token:blacklist:{token}"，
 *       Value = "1"，TTL = Token 剩余有效时间（秒）。</li>
 *   <li>多实例部署时必须使用共享 Redis，否则一个实例登出的 Token 在其他实例上仍然有效。</li>
 * </ul>
 *
 * <p>示例 Redis 实现：</p>
 * <pre>{@code
 *   stringRedisTemplate.opsForValue().set(
 *       "token:blacklist:" + token, "1",
 *       Duration.ofMillis(expiresAtMs - System.currentTimeMillis()));
 * }</pre>
 */
@Slf4j
@Service
public class TokenBlacklistService {
    /** token -> 过期时间戳（毫秒） */
    private final ConcurrentHashMap<String, Long> blacklist = new ConcurrentHashMap<>();

    /**
     * 将 Token 加入黑名单，expiresAt 过期后自动失效（无需手动删除）。
     */
    public void blacklist(String token, long expiresAtMs) {
        blacklist.put(token, expiresAtMs);
        log.debug("Token 已加入黑名单，过期时间：{}", expiresAtMs);
    }

    /**
     * 检查 Token 是否在黑名单中且未过期。
     */
    public boolean isBlacklisted(String token) {
        Long expiresAt = blacklist.get(token);
        if (expiresAt == null) {
            return false;
        }
        if (System.currentTimeMillis() > expiresAt) {
            blacklist.remove(token);
            return false;
        }
        return true;
    }

    /**
     * 定时清理过期条目，每 10 分钟执行一次。
     */
    @PostConstruct
    public void scheduleCleanup() {
        Thread cleanup = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(10 * 60 * 1000L);
                    long now = System.currentTimeMillis();
                    blacklist.entrySet().removeIf(e -> now > e.getValue());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "token-blacklist-cleanup");
        cleanup.setDaemon(true);
        cleanup.start();
    }
}
