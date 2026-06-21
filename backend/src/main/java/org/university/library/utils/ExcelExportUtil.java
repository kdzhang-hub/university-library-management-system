package org.university.library.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Excel 导出工具类 — 将统计数据导出为 XLSX 的 Base64 字符串。
 */
public final class ExcelExportUtil {
    private ExcelExportUtil() {
    }

    /**
     * 将 List&lt;Map&gt; 导出为 XLSX，返回 Base64 编码的 data URL。
     *
     * @param sheetName 工作表名称
     * @param headers   表头（按顺序）
     * @param keys      每列对应的 Map key（与 headers 一一对应）
     * @param rows      数据行
     * @return Base64 data URL 字符串
     */
    public static String exportToBase64(String sheetName,
                                         String[] headers,
                                         String[] keys,
                                         List<Map<String, Object>> rows) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            // 表头行
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.autoSizeColumn(i);
            }

            // 数据行
            int rowIdx = 1;
            for (Map<String, Object> row : rows) {
                Row dataRow = sheet.createRow(rowIdx++);
                for (int i = 0; i < keys.length; i++) {
                    Cell cell = dataRow.createCell(i);
                    cell.setCellStyle(dataStyle);
                    Object value = row.get(keys[i]);
                    if (value == null) {
                        cell.setCellValue("");
                    } else if (value instanceof Number num) {
                        cell.setCellValue(num.doubleValue());
                    } else if (value instanceof LocalDate date) {
                        cell.setCellValue(date.format(DateTimeFormatter.ISO_LOCAL_DATE));
                    } else if (value instanceof LocalDateTime dt) {
                        cell.setCellValue(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                    } else {
                        cell.setCellValue(value.toString());
                    }
                }
            }

            // 自动调整列宽（限制最大宽度）
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                int width = sheet.getColumnWidth(i);
                if (width > 15000) {
                    sheet.setColumnWidth(i, 15000);
                } else if (width < 3000) {
                    sheet.setColumnWidth(i, 3000);
                }
            }

            try (ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                workbook.write(bos);
                return "data:application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;base64," +
                        Base64.getEncoder().encodeToString(bos.toByteArray());
            }
        } catch (IOException e) {
            throw new IllegalStateException("导出 Excel 失败", e);
        }
    }

    private static CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private static CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
}
