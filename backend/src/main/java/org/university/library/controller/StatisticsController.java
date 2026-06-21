package org.university.library.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.common.Result;
import org.university.library.service.StatisticsService;
import org.university.library.utils.SecurityUtil;
import org.university.library.vo.PageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {
    private final StatisticsService statisticsService;

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyAuthority('BOOK_QUERY','BOOK_MANAGE')")
    public Result<List<Map<String, Object>>> inventory() {
        return Result.ok(statisticsService.bookInventory());
    }

    @GetMapping("/borrows")
    @PreAuthorize("hasAnyAuthority('BORROW_QUERY','BORROW_MANAGE')")
    public Result<PageVO<Map<String, Object>>> borrowDetails(
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String readerCardNo,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        if (SecurityUtil.hasRoleName("读者")) {
            readerCardNo = SecurityUtil.currentReaderCardNo();
        }
        Page<Map<String, Object>> page = statisticsService.borrowDetails(pageNo, pageSize, readerCardNo, isbn, status, startDate, endDate);
        return Result.ok(new PageVO<>(page.getTotal(), page.getCurrent(), page.getSize(), page.getRecords()));
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAnyAuthority('BORROW_QUERY','BORROW_MANAGE')")
    public Result<List<Map<String, Object>>> overdue(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(filterReaderRows(statisticsService.overdueUnreturned(startDate, endDate)));
    }

    @GetMapping("/category")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<List<Map<String, Object>>> category(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(statisticsService.categoryStats(startDate, endDate));
    }

    @GetMapping("/reader")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<List<Map<String, Object>>> reader(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(statisticsService.readerStats(startDate, endDate));
    }

    @GetMapping("/department")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<List<Map<String, Object>>> department(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(statisticsService.departmentStats(startDate, endDate));
    }

    @GetMapping("/category/export")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<Map<String, String>> exportCategory(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(Map.of("base64", statisticsService.exportCategoryExcel(startDate, endDate)));
    }

    @GetMapping("/reader/export")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<Map<String, String>> exportReader(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(Map.of("base64", statisticsService.exportReaderExcel(startDate, endDate)));
    }

    @GetMapping("/department/export")
    @PreAuthorize("hasAuthority('BORROW_MANAGE')")
    public Result<Map<String, String>> exportDepartment(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return Result.ok(Map.of("base64", statisticsService.exportDepartmentExcel(startDate, endDate)));
    }

    private List<Map<String, Object>> filterReaderRows(List<Map<String, Object>> rows) {
        if (!SecurityUtil.hasRoleName("读者")) {
            return rows;
        }
        String currentReaderCardNo = SecurityUtil.currentReaderCardNo();
        return rows.stream()
                .filter(row -> currentReaderCardNo != null && currentReaderCardNo.equals(String.valueOf(readerCardValue(row))))
                .toList();
    }

    private Object readerCardValue(Map<String, Object> row) {
        Object value = row.get("reader_card_no");
        if (value == null) {
            value = row.get("readerCardNo");
        }
        if (value == null) {
            value = row.get("READER_CARD_NO");
        }
        return value;
    }
}
