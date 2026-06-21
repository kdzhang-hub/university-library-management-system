package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.BizException;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.entity.Role;
import org.university.library.service.RoleService;
import org.university.library.vo.PageVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController {
    private final RoleService roleService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    public Result<PageVO<Role>> list(@RequestParam(defaultValue = "1") long pageNo,
                                     @RequestParam(defaultValue = "10") long pageSize) {
        Page<Role> page = roleService.page(new Page<>(pageNo, pageSize));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    /**
     * 新增角色 — 校验 roleName 非空且 permissionList 为合法 JSON 数组。
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    @OperationLog(type = "权限变更", summary = "新增角色")
    public Result<Void> create(@Valid @RequestBody RoleCreateRequest request) {
        Role role = new Role();
        role.setRoleName(request.roleName());
        role.setPermissionList(request.permissionList());
        role.setRoleId(null);
        WriteGuard.requireSuccess(roleService.save(role), "角色新增失败");
        return Result.ok();
    }

    public record RoleCreateRequest(
            @NotBlank(message = "角色名称不能为空")
            @Size(min = 1, max = 50, message = "角色名称长度 1-50")
            String roleName,
            @NotBlank(message = "权限列表不能为空")
            String permissionList
    ) {
        /**
         * 构造时自动校验 JSON 格式，非法 JSON 直接拒绝。
         */
        public RoleCreateRequest {
            try {
                List<String> parsed = new ObjectMapper().readValue(permissionList, new TypeReference<List<String>>() {});
                if (parsed.isEmpty()) {
                    throw new BizException("权限列表不能为空数组");
                }
            } catch (BizException e) {
                throw e;
            } catch (Exception e) {
                throw new BizException("权限列表必须是合法的 JSON 字符串数组，例如 [\"BOOK_MANAGE\",\"READER_MANAGE\"]");
            }
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    @OperationLog(type = "权限变更", summary = "修改角色权限")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RoleCreateRequest request) {
        Role role = new Role();
        role.setRoleId(id);
        role.setRoleName(request.roleName());
        role.setPermissionList(request.permissionList());
        WriteGuard.requireSuccess(roleService.updateById(role), "角色不存在或更新失败");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    @OperationLog(type = "权限变更", summary = "删除角色")
    public Result<Void> delete(@PathVariable Long id) {
        WriteGuard.requireSuccess(roleService.removeById(id), "角色不存在或删除失败");
        return Result.ok();
    }
}
