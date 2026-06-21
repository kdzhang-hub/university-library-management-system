package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.aop.OperationLog;
import org.university.library.common.Result;
import org.university.library.dto.FineDtos;
import org.university.library.service.FineService;
import org.university.library.utils.SecurityUtil;
import org.university.library.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/fines")
@RequiredArgsConstructor
public class FineController {
    private final FineService fineService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('FINE_MANAGE','BORROW_QUERY','PROFILE_VIEW')")
    public Result<PageVO<Map<String, Object>>> list(@RequestParam(defaultValue = "1") long pageNo,
                                                     @RequestParam(defaultValue = "10") long pageSize,
                                                     @RequestParam(required = false) String readerCardNo,
                                                     @RequestParam(required = false) String paymentStatus) {
        if (SecurityUtil.hasRoleName("读者")) {
            readerCardNo = SecurityUtil.currentReaderCardNo();
        }
        Page<Map<String, Object>> page = fineService.search(pageNo, pageSize, readerCardNo, paymentStatus);
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @GetMapping("/unpaid")
    @PreAuthorize("hasAnyAuthority('FINE_MANAGE','BORROW_QUERY','PROFILE_VIEW')")
    public Result<List<Map<String, Object>>> unpaid(@RequestParam(required = false) String readerCardNo) {
        if (SecurityUtil.hasRoleName("读者")) {
            readerCardNo = SecurityUtil.currentReaderCardNo();
        }
        return Result.ok(fineService.unpaid(readerCardNo));
    }

    @PostMapping("/{fineId}/pay")
    @PreAuthorize("hasAuthority('FINE_MANAGE')")
    @OperationLog(type = "罚款收缴", summary = "罚款收缴")
    public Result<Void> pay(@PathVariable Long fineId, @Valid @RequestBody FineDtos.PayFineRequest request) {
        fineService.pay(fineId, request);
        return Result.ok();
    }
}
