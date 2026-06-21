package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.dto.UserDtos;
import org.university.library.entity.User;
import org.university.library.service.UserService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public Result<PageVO<User>> list(@RequestParam(defaultValue = "1") long pageNo,
                                     @RequestParam(defaultValue = "10") long pageSize,
                                     @RequestParam(required = false) String username,
                                     @RequestParam(required = false) Long roleId,
                                     @RequestParam(required = false) String status) {
        Page<User> page = userService.search(pageNo, pageSize, username, roleId, status);
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @OperationLog(type = "权限变更", summary = "新增用户")
    public Result<Void> create(@Valid @RequestBody UserDtos.UserCreateRequest request) {
        userService.createUser(request);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @OperationLog(type = "权限变更", summary = "修改用户")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UserDtos.UserUpdateRequest request) {
        userService.updateUser(id, request);
        return Result.ok();
    }

    @PostMapping("/{id}/disable")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @OperationLog(type = "权限变更", summary = "禁用用户")
    public Result<Void> disable(@PathVariable Long id) {
        userService.disable(id);
        return Result.ok();
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @OperationLog(type = "权限变更", summary = "重置用户密码")
    public Result<Map<String, String>> resetPassword(@PathVariable Long id) {
        return Result.ok(Map.of("temporaryPassword", userService.resetPassword(id)));
    }
}
