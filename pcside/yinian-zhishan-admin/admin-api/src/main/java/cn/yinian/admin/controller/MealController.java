package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.ElderMealRecord;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.ExportService;
import cn.yinian.admin.service.MealRecordService;
import cn.yinian.admin.util.ExcelUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/meal")
@RequiredArgsConstructor
public class MealController {

    private final MealRecordService service;
    private final ExportService exportService;

    @GetMapping
    @RequirePerm("elder:meal:query")
    public R<PageResult<ElderMealRecord>> page(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) Long elderId,
                                               @RequestParam(required = false) String from,
                                               @RequestParam(required = false) String to) {
        return R.ok(service.page(page, size, elderId, parseDate(from), parseDate(to)));
    }

    @PostMapping
    @RequirePerm("elder:meal:query")
    @OpLog(module = "用餐记录", action = "新增", targetType = "elder_meal_record")
    public R<Long> create(@RequestBody ElderMealRecord r) {
        return R.ok(service.create(r));
    }

    @PutMapping("/{id}")
    @RequirePerm("elder:meal:query")
    @OpLog(module = "用餐记录", action = "编辑", targetType = "elder_meal_record")
    public R<Void> update(@PathVariable Long id, @RequestBody ElderMealRecord r) {
        service.update(id, r);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("elder:meal:query")
    @OpLog(module = "用餐记录", action = "删除", targetType = "elder_meal_record")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    @GetMapping("/template")
    @RequirePerm("elder:meal:query")
    public ResponseEntity<byte[]> template() throws Exception {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" +
                        java.net.URLEncoder.encode("用餐记录导入模板.xlsx", java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20"))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(service.templateBytes());
    }

    @PostMapping("/import")
    @RequirePerm("elder:meal:query")
    @OpLog(module = "用餐记录", action = "批量导入", targetType = "elder_meal_record")
    public R<Integer> importXlsx(@RequestParam("file") MultipartFile file) throws Exception {
        return R.ok(service.importXlsx(file.getBytes()));
    }

    @GetMapping("/export")
    @RequirePerm("elder:meal:query")
    public void export(HttpServletResponse resp,
                       @RequestParam(required = false) Long elderId,
                       @RequestParam(required = false) String from,
                       @RequestParam(required = false) String to) throws Exception {
        LocalDateTime f = parseDate(from) == null ? null : parseDate(from).atStartOfDay();
        LocalDateTime t = parseDate(to) == null ? null : parseDate(to).atTime(23, 59, 59);
        byte[] bytes = exportService.exportMeals(elderId, f, t);
        ExcelUtil.download(resp, ExcelUtil.fileName("用餐记录"), bytes);
    }

    private LocalDate parseDate(String s) {
        return (s == null || s.isBlank()) ? null : LocalDate.parse(s.trim().substring(0, Math.min(10, s.length())));
    }
}
