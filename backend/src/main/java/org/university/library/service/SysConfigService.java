package org.university.library.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.university.library.entity.SysConfig;

import java.math.BigDecimal;

public interface SysConfigService extends IService<SysConfig> {
    String value(String key, String defaultValue);

    Integer intValue(String key, Integer defaultValue);

    BigDecimal decimalValue(String key, BigDecimal defaultValue);
}
