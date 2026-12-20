package cn.yinian.admin.util;

import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用 xlsx 导出/导入工具（Apache POI）。
 * xlsx 本质是 zip+xml，天然 UTF-8，中文不乱码；文件名按 RFC5987 编码。
 */
public final class ExcelUtil {

    private ExcelUtil() {}

    /** 一列的定义：表头 + 取值器 */
    public record Column(String header, java.util.function.Function<Object, Object> getter) {}

    public static Column col(String header, java.util.function.Function<Object, Object> getter) {
        return new Column(header, getter);
    }

    /** 导出：headers 与 rows 字段顺序一致，返回字节数组 */
    public static byte[] export(List<String> headers, List<List<Object>> rows) throws IOException {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("数据");
            // 表头样式
            CellStyle headStyle = wb.createCellStyle();
            Font headFont = wb.createFont();
            headFont.setBold(true);
            headFont.setColor(IndexedColors.WHITE.getIndex());
            headStyle.setFont(headFont);
            headStyle.setFillForegroundColor(IndexedColors.ORANGE.getIndex());
            headStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headStyle.setAlignment(HorizontalAlignment.CENTER);
            Row h = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell c = h.createCell(i);
                c.setCellValue(headers.get(i));
                c.setCellStyle(headStyle);
            }
            // 数据行
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<Object> values = rows.get(r);
                for (int c = 0; c < values.size(); c++) {
                    setValue(row.createCell(c), values.get(c));
                }
            }
            for (int i = 0; i < headers.size(); i++) {
                sheet.setColumnWidth(i, Math.min(255 * 30, Math.max(255 * 12, headers.get(i).length() * 512)));
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private static void setValue(Cell cell, Object v) {
        if (v == null) { cell.setCellValue(""); return; }
        if (v instanceof Number n) cell.setCellValue(n.doubleValue());
        else if (v instanceof LocalDateTime dt) cell.setCellValue(dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        else if (v instanceof LocalDate d) cell.setCellValue(d.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
        else if (v instanceof Boolean b) cell.setCellValue(b ? "是" : "否");
        else cell.setCellValue(String.valueOf(v));
    }

    /** 直接写 HTTP 响应：xlsx 下载 */
    public static void download(HttpServletResponse resp, String fileName, byte[] bytes) throws IOException {
        String enc = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + enc);
        resp.setContentLength(bytes.length);
        resp.getOutputStream().write(bytes);
        resp.flushBuffer();
    }

    /** 带时间戳的文件名 */
    public static String fileName(String prefix) {
        return prefix + "_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".xlsx";
    }

    /** 读取导入的 xlsx：返回行数据（每个单元格为字符串），第一行为表头 */
    public static List<Map<String, String>> readSheet(byte[] bytes) throws IOException {
        List<Map<String, String>> result = new ArrayList<>();
        try (Workbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheetAt(0);
            int first = sheet.getFirstRowNum();
            Row head = sheet.getRow(first);
            if (head == null) return result;
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < head.getLastCellNum(); i++) {
                headers.add(cellText(head.getCell(i)));
            }
            for (int r = first + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                Map<String, String> map = new LinkedHashMap<>();
                boolean empty = true;
                for (int i = 0; i < headers.size(); i++) {
                    String v = cellText(row.getCell(i));
                    if (!v.isBlank()) empty = false;
                    map.put(headers.get(i), v);
                }
                if (!empty) result.add(map);
            }
        }
        return result;
    }

    private static String cellText(Cell c) {
        if (c == null) return "";
        return switch (c.getCellType()) {
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(c)) {
                    java.util.Date d = c.getDateCellValue();
                    yield new java.text.SimpleDateFormat("yyyy-MM-dd").format(d);
                }
                double d = c.getNumericCellValue();
                yield d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
            }
            case BOOLEAN -> c.getBooleanCellValue() ? "是" : "否";
            case FORMULA -> {
                try { yield String.valueOf(c.getStringCellValue()); }
                catch (Exception e) { yield String.valueOf(c.getNumericCellValue()); }
            }
            default -> c.getStringCellValue() == null ? "" : c.getStringCellValue().trim();
        };
    }
}
