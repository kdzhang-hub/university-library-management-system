package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.dto.BasicDtos;
import org.university.library.entity.Location;
import org.university.library.service.LocationService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<PageVO<Location>> list(@RequestParam(defaultValue = "1") long pageNo,
                                         @RequestParam(defaultValue = "10") long pageSize) {
        Page<Location> page = locationService.page(new Page<>(pageNo, pageSize));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "位置维护", summary = "新增藏书位置")
    public Result<Void> create(@Valid @RequestBody BasicDtos.LocationRequest request) {
        Location item = toEntity(request);
        WriteGuard.requireSuccess(locationService.save(item), "书架位置新增失败");
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "位置维护", summary = "修改藏书位置")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BasicDtos.LocationRequest request) {
        Location item = toEntity(request);
        item.setLocationId(id);
        WriteGuard.requireSuccess(locationService.updateById(item), "书架位置不存在或更新失败");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "位置维护", summary = "删除藏书位置")
    public Result<Void> delete(@PathVariable Long id) {
        WriteGuard.requireSuccess(locationService.removeById(id), "书架位置不存在或删除失败");
        return Result.ok();
    }

    private Location toEntity(BasicDtos.LocationRequest request) {
        Location item = new Location();
        item.setAreaName(request.areaName());
        item.setShelfNo(request.shelfNo());
        item.setLayerDesc(request.layerDesc());
        return item;
    }
}
