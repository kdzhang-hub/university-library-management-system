package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.dto.BasicDtos;
import org.university.library.entity.Category;
import org.university.library.service.CategoryService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<PageVO<Category>> list(@RequestParam(defaultValue = "1") long pageNo,
                                         @RequestParam(defaultValue = "10") long pageSize) {
        Page<Category> page = categoryService.page(new Page<>(pageNo, pageSize));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "类别维护", summary = "新增图书类别")
    public Result<Void> create(@Valid @RequestBody BasicDtos.CategoryRequest request) {
        Category item = toEntity(request);
        WriteGuard.requireSuccess(categoryService.save(item), "类别新增失败");
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "类别维护", summary = "修改图书类别")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BasicDtos.CategoryRequest request) {
        Category item = toEntity(request);
        item.setCategoryId(id);
        WriteGuard.requireSuccess(categoryService.updateById(item), "类别不存在或更新失败");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "类别维护", summary = "删除图书类别")
    public Result<Void> delete(@PathVariable Long id) {
        WriteGuard.requireSuccess(categoryService.removeById(id), "类别不存在或删除失败");
        return Result.ok();
    }

    private Category toEntity(BasicDtos.CategoryRequest request) {
        Category item = new Category();
        item.setCategoryName(request.categoryName());
        item.setDefaultBorrowDays(request.defaultBorrowDays());
        return item;
    }
}
