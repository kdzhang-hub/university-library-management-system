package org.university.library.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.university.library.aop.OperationLog;
import org.university.library.common.BizException;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.dto.SysConfigDtos;
import org.university.library.entity.SysConfig;
import org.university.library.service.SysConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/configs")
@RequiredArgsConstructor
public class SysConfigController {
    private final SysConfigService sysConfigService;

    @GetMapping
    @PreAuthorize("hasAuthority('CONFIG_MANAGE')")
    public Result<List<SysConfig>> list() {
        return Result.ok(sysConfigService.list());
    }

    @PutMapping("/{configKey}")
    @PreAuthorize("hasAuthority('CONFIG_MANAGE')")
    @OperationLog(type = "系统参数修改", summary = "修改系统参数")
    public Result<Void> update(@PathVariable String configKey, @Valid @RequestBody SysConfigDtos.SysConfigRequest request) {
        SysConfig config = sysConfigService.getOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, configKey));
        if (config == null) {
            throw new BizException("系统参数不存在");
        }
        config.setConfigName(request.configName());
        // 不允许通过接口修改配置键名，防止关键配置（如 login_failed_limit）被改名导致功能失效
        // config.setConfigKey(request.configKey());
        config.setConfigValue(request.configValue());
        config.setConfigDesc(request.configDesc());
        WriteGuard.requireSuccess(sysConfigService.updateById(config), "系统参数不存在或更新失败");
        return Result.ok();
    }
}
