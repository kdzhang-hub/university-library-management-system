package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.common.WriteGuard;
import org.university.library.dto.BasicDtos;
import org.university.library.entity.Publisher;
import org.university.library.service.PublisherService;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/publishers")
@RequiredArgsConstructor
public class PublisherController {
    private final PublisherService publisherService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<PageVO<Publisher>> list(@RequestParam(defaultValue = "1") long pageNo,
                                          @RequestParam(defaultValue = "10") long pageSize) {
        Page<Publisher> page = publisherService.page(new Page<>(pageNo, pageSize));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "出版社维护", summary = "新增出版社")
    public Result<Void> create(@Valid @RequestBody BasicDtos.PublisherRequest request) {
        Publisher publisher = toEntity(request);
        WriteGuard.requireSuccess(publisherService.save(publisher), "出版社新增失败");
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "出版社维护", summary = "修改出版社")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BasicDtos.PublisherRequest request) {
        Publisher publisher = toEntity(request);
        publisher.setPublisherId(id);
        WriteGuard.requireSuccess(publisherService.updateById(publisher), "出版社不存在或更新失败");
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('BOOK_MANAGE')")
    @OperationLog(type = "出版社维护", summary = "删除出版社")
    public Result<Void> delete(@PathVariable Long id) {
        WriteGuard.requireSuccess(publisherService.removeById(id), "出版社不存在或删除失败");
        return Result.ok();
    }

    @GetMapping("/book/{isbn}/contact")
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<Map<String, Object>> contactByIsbn(@PathVariable String isbn) {
        return Result.ok(publisherService.contactByIsbn(isbn));
    }

    private Publisher toEntity(BasicDtos.PublisherRequest request) {
        Publisher publisher = new Publisher();
        publisher.setPublisherName(request.publisherName());
        publisher.setOrderNo(request.orderNo());
        publisher.setPhone(request.phone());
        publisher.setPostalCode(request.postalCode());
        publisher.setAddress(request.address());
        return publisher;
    }
}
