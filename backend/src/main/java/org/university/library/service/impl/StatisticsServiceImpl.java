package org.university.library.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.university.library.mapper.StatisticsMapper;
import org.university.library.service.StatisticsService;
import org.university.library.utils.ExcelExportUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {
    private final StatisticsMapper statisticsMapper;

    @Override
    public List<Map<String, Object>> bookInventory() {
        return statisticsMapper.bookInventory();
    }

    @Override
    public Page<Map<String, Object>> borrowDetails(long pageNo, long pageSize, String readerCardNo, String isbn, String status, LocalDate startDate, LocalDate endDate) {
        Page<Map<String, Object>> page = new Page<>(pageNo, pageSize);
        List<Map<String, Object>> records = statisticsMapper.borrowDetails(page, readerCardNo, isbn, status, startDate, endDate);
        page.setRecords(records);
        page.setTotal(page.getTotal()); // MyBatis-Plus 分页插件自动填充 total
        return page;
    }

    @Override
    public List<Map<String, Object>> overdueUnreturned(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.overdueUnreturned(startDate, endDate);
    }

    @Override
    public List<Map<String, Object>> categoryStats(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.categoryStats(startDate, endDate);
    }

    @Override
    public List<Map<String, Object>> readerStats(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.readerStats(startDate, endDate);
    }

    @Override
    public List<Map<String, Object>> departmentStats(LocalDate startDate, LocalDate endDate) {
        return statisticsMapper.departmentStats(startDate, endDate);
    }

    @Override
    public String exportCategoryExcel(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rows = categoryStats(startDate, endDate);
        return ExcelExportUtil.exportToBase64(
                "图书类别统计",
                new String[]{"类别编号", "类别名称", "借阅总次数", "当前被借数量"},
                new String[]{"category_id", "category_name", "borrow_total", "current_borrowed"},
                rows
        );
    }

    @Override
    public String exportReaderExcel(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rows = readerStats(startDate, endDate);
        return ExcelExportUtil.exportToBase64(
                "读者借阅统计",
                new String[]{"借书证号", "姓名", "单位", "借阅总次数", "当前借书数量", "累计罚款金额"},
                new String[]{"reader_card_no", "reader_name", "department", "borrow_total", "current_borrowed", "fine_total"},
                rows
        );
    }

    @Override
    public String exportDepartmentExcel(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> rows = departmentStats(startDate, endDate);
        return ExcelExportUtil.exportToBase64(
                "单位借阅统计",
                new String[]{"单位", "借阅总次数"},
                new String[]{"department", "borrow_total"},
                rows
        );
    }
}
