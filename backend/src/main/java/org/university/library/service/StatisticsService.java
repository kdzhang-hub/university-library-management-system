package org.university.library.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface StatisticsService {
    List<Map<String, Object>> bookInventory();

    Page<Map<String, Object>> borrowDetails(long pageNo, long pageSize, String readerCardNo, String isbn, String status, LocalDate startDate, LocalDate endDate);

    List<Map<String, Object>> overdueUnreturned(LocalDate startDate, LocalDate endDate);

    List<Map<String, Object>> categoryStats(LocalDate startDate, LocalDate endDate);

    List<Map<String, Object>> readerStats(LocalDate startDate, LocalDate endDate);

    List<Map<String, Object>> departmentStats(LocalDate startDate, LocalDate endDate);

    /** 导出分类统计 Excel，返回 Base64 data URL */
    String exportCategoryExcel(LocalDate startDate, LocalDate endDate);

    /** 导出读者统计 Excel，返回 Base64 data URL */
    String exportReaderExcel(LocalDate startDate, LocalDate endDate);

    /** 导出单位统计 Excel，返回 Base64 data URL */
    String exportDepartmentExcel(LocalDate startDate, LocalDate endDate);
}
