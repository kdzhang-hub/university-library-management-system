package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.dto.BorrowDtos;
import org.university.library.entity.Borrow;
import org.university.library.service.BorrowService;
import org.university.library.utils.SecurityUtil;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
public class BorrowController {
    private final BorrowService borrowService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('BORROW_QUERY','BORROW_MANAGE')")
    public Result<PageVO<Borrow>> list(@RequestParam(defaultValue = "1") long pageNo,
                                       @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String readerCardNo,
                                       @RequestParam(required = false) String isbn,
                                       @RequestParam(required = false) String status,
                                       @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
                                       @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        if (SecurityUtil.hasRoleName("读者")) {
            readerCardNo = SecurityUtil.currentReaderCardNo();
        }
        Page<Borrow> page = borrowService.search(pageNo, pageSize,
                new BorrowDtos.BorrowQuery(readerCardNo, isbn, status, startDate, endDate));
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    @OperationLog(type = "借书", summary = "借书登记")
    public Result<Map<String, Long>> borrow(@Valid @RequestBody BorrowDtos.BorrowRequest request) {
        Long borrowId = borrowService.borrowBook(request);
        return Result.ok(Map.of("borrowId", borrowId));
    }

    @PostMapping("/{borrowId}/return")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    @OperationLog(type = "还书", summary = "还书登记")
    public Result<Void> returnBook(@PathVariable Long borrowId, @RequestBody(required = false) BorrowDtos.ReturnRequest request) {
        borrowService.returnBook(borrowId, request == null ? null : request.returnDate());
        return Result.ok();
    }

    @PostMapping("/{borrowId}/renew")
    @PreAuthorize("hasAnyAuthority('BORROW_QUERY','BORROW_MANAGE')")
    @OperationLog(type = "续借", summary = "续借处理")
    public Result<Void> renew(@PathVariable Long borrowId) {
        borrowService.renew(borrowId);
        return Result.ok();
    }
}
