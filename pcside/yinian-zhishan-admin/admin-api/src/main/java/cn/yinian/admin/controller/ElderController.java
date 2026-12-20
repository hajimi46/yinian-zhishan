package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.Elder;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.ElderService;
import cn.yinian.admin.service.ExportService;
import cn.yinian.admin.util.ExcelUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/elder")
@RequiredArgsConstructor
public class ElderController {

    private final ElderService service;
    private final ExportService exportService;

    @GetMapping
    @RequirePerm("elder:list:query")
    public R<PageResult<Elder>> page(@RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "20") int size,
                                     @RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) String community,
                                     @RequestParam(required = false) String ageRange,
                                     @RequestParam(required = false) String status) {
        return R.ok(service.page(page, size, keyword, community, ageRange, status));
    }

    @GetMapping("/{id}")
    @RequirePerm("elder:list:query")
    public R<Elder> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    @RequirePerm("elder:edit:create")
    @OpLog(module = "用餐老人", action = "新增", targetType = "elder")
    public R<Long> create(@RequestBody Elder e) {
        return R.ok(service.create(e));
    }

    @PutMapping("/{id}")
    @RequirePerm("elder:edit:update")
    @OpLog(module = "用餐老人", action = "编辑", targetType = "elder")
    public R<Void> update(@PathVariable Long id, @RequestBody Elder e) {
        service.update(id, e);
        return R.ok();
    }

    @PostMapping("/{id}/status")
    @RequirePerm("elder:edit:update")
    @OpLog(module = "用餐老人", action = "启用停用", targetType = "elder")
    public R<Void> setStatus(@PathVariable Long id, @RequestParam String status) {
        service.setStatus(id, status);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("elder:edit:update")
    @OpLog(module = "用餐老人", action = "删除", targetType = "elder")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    @GetMapping("/export")
    @RequirePerm("elder:list:export")
    public void export(HttpServletResponse resp,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String community,
                       @RequestParam(required = false) String ageRange,
                       @RequestParam(required = false) String status) throws Exception {
        byte[] bytes = exportService.exportElders(keyword, community, ageRange, status);
        ExcelUtil.download(resp, ExcelUtil.fileName("用餐老人"), bytes);
    }
}
