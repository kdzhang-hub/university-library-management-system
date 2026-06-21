package org.university.library.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.university.library.entity.SysConfig;
import org.university.library.mapper.SysConfigMapper;
import org.university.library.service.SysConfigService;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {
    /** 本地缓存：configKey -> configValue，每 5 分钟自动刷新 */
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();
    private volatile long lastRefreshTime = 0;
    private static final long CACHE_TTL_MS = 5 * 60 * 1000;

    @PostConstruct
    void initCache() {
        refreshCacheInternal();
    }

    private void refreshIfNeeded() {
        if (System.currentTimeMillis() - lastRefreshTime > CACHE_TTL_MS) {
            synchronized (this) {
                if (System.currentTimeMillis() - lastRefreshTime > CACHE_TTL_MS) {
                    refreshCacheInternal();
                }
            }
        }
    }

    private void refreshCacheInternal() {
        try {
            list().forEach(c -> cache.put(c.getConfigKey(), c.getConfigValue()));
            lastRefreshTime = System.currentTimeMillis();
        } catch (Exception e) {
            log.warn("刷新系统配置缓存失败", e);
        }
    }

    /** 强制刷新缓存（配置更新后由 Controller 调用） */
    public void refreshCache() {
        synchronized (this) {
            refreshCacheInternal();
        }
    }

    @Override
    public String value(String key, String defaultValue) {
        refreshIfNeeded();
        String cached = cache.get(key);
        if (cached != null) return cached;
        // 缓存未命中时查数据库（可能是新增的配置）
        SysConfig config = baseMapper.selectByKey(key);
        if (config != null) {
            cache.put(key, config.getConfigValue());
            return config.getConfigValue();
        }
        return defaultValue;
    }

    @Override
    public boolean updateById(SysConfig entity) {
        boolean result = super.updateById(entity);
        if (result) refreshCache();
        return result;
    }

    @Override
    public Integer intValue(String key, Integer defaultValue) {
        try {
            return Integer.valueOf(value(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            log.warn("系统配置 {} 的值无法解析为整数，使用默认值 {}", key, defaultValue);
            return defaultValue;
        }
    }

    @Override
    public BigDecimal decimalValue(String key, BigDecimal defaultValue) {
        try {
            return new BigDecimal(value(key, defaultValue.toPlainString()));
        } catch (NumberFormatException e) {
            log.warn("系统配置 {} 的值无法解析为小数，使用默认值 {}", key, defaultValue);
            return defaultValue;
        }
    }
}
