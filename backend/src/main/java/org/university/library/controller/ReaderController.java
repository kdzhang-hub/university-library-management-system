package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.BizException;
import org.university.library.common.Result;
import org.university.library.dto.ReaderDtos;
import org.university.library.entity.Reader;
import org.university.library.service.ReaderService;
import org.university.library.utils.SecurityUtil;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/readers")
@RequiredArgsConstructor
public class ReaderController {
    private final ReaderService readerService;

    @GetMapping
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    public Result<PageVO<Reader>> list(@RequestParam(defaultValue = "1") long pageNo,
                                       @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String keyword,
                                       @RequestParam(required = false) String department,
                                       @RequestParam(required = false) String status) {
        Page<Reader> page = readerService.search(pageNo, pageSize, keyword, department, status);
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @OperationLog(type = "读者办证", summary = "读者办证")
    public Result<Void> create(@Valid @RequestBody ReaderDtos.ReaderCreateRequest request) {
        readerService.createReader(request);
        return Result.ok();
    }

    @PutMapping("/{readerId}")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @OperationLog(type = "读者信息修改", summary = "修改读者信息")
    public Result<Void> update(@PathVariable String readerId, @Valid @RequestBody ReaderDtos.ReaderUpdateRequest request) {
        readerService.updateReader(readerId, request);
        return Result.ok();
    }

    @PostMapping("/{readerId}/loss")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @OperationLog(type = "挂失", summary = "读者挂失")
    public Result<Void> loss(@PathVariable String readerId) {
        readerService.markLoss(readerId);
        return Result.ok();
    }

    @PostMapping("/{readerId}/unlock")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @OperationLog(type = "解挂", summary = "读者解挂")
    public Result<Void> unlock(@PathVariable String readerId) {
        readerService.unlock(readerId);
        return Result.ok();
    }

    @PostMapping("/{readerId}/cancel")
    @PreAuthorize("hasAuthority('READER_MANAGE')")
    @OperationLog(type = "注销", summary = "读者注销")
    public Result<Void> cancel(@PathVariable String readerId) {
        readerService.cancel(readerId);
        return Result.ok();
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyAuthority('READER_MANAGE','PROFILE_VIEW')")
    public Result<Reader> me() {
        String cardNo = SecurityUtil.currentReaderCardNo();
        if (!StringUtils.hasText(cardNo)) {
            throw new BizException(403, "当前账户未关联读者");
        }
        return Result.ok(readerService.getById(cardNo));
    }

    @PutMapping("/me/phone")
    @PreAuthorize("hasAuthority('PROFILE_VIEW')")
    public Result<Void> updateSelfPhone(@Valid @RequestBody ReaderDtos.SelfPhoneRequest request) {
        readerService.updateSelfPhone(request);
        return Result.ok();
    }
}
