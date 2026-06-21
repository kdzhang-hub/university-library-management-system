package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.dto.BasicDtos;
import org.university.library.entity.ReaderType;
import org.university.library.service.ReaderTypeService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reader-types")
@RequiredArgsConstructor
public class ReaderTypeController {
    private final ReaderTypeService readerTypeService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('CONFIG_MANAGE','READER_MANAGE','BORROW_MANAGE','PROFILE_VIEW')")
    public Result<PageVO<ReaderType>> list(@RequestParam(defaultValue = "1") long pageNo,
                                           @RequestParam(defaultValue = "10") long pageSize) {
        Page<ReaderType> page = readerTypeService.page(new Page<>(pageNo, pageSize));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('CONFIG_MANAGE')")
    @OperationLog(type = "读者类型维护", summary = "新增读者类型")
    public Result<Void> create(@Valid @RequestBody BasicDtos.ReaderTypeRequest request) {
        ReaderType item = toEntity(request);
        WriteGuard.requireSuccess(readerTypeService.save(item), "读者类型新增失败");
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('CONFIG_MANAGE')")
    @OperationLog(type = "读者类型维护", summary = "修改读者类型")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BasicDtos.ReaderTypeRequest request) {
        ReaderType item = toEntity(request);
        item.setReaderTypeId(id);
        WriteGuard.requireSuccess(readerTypeService.updateById(item), "读者类型不存在或更新失败");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('CONFIG_MANAGE')")
    @OperationLog(type = "读者类型维护", summary = "删除读者类型")
    public Result<Void> delete(@PathVariable Long id) {
        WriteGuard.requireSuccess(readerTypeService.removeById(id), "读者类型不存在或删除失败");
        return Result.ok();
    }

    private ReaderType toEntity(BasicDtos.ReaderTypeRequest request) {
        ReaderType item = new ReaderType();
        item.setTypeName(request.typeName());
        item.setMaxBorrowCount(request.maxBorrowCount());
        item.setBorrowDays(request.borrowDays());
        item.setValidYears(request.validYears());
        return item;
    }
}
