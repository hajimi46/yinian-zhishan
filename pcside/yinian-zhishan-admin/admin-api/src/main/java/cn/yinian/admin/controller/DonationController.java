package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.Donation;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.DonationService;
import cn.yinian.admin.service.ExportService;
import cn.yinian.admin.util.ExcelUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/donation")
@RequiredArgsConstructor
public class DonationController {

    private final DonationService service;
    private final ExportService exportService;

    @GetMapping
    @RequirePerm("donation:list:query")
    public R<PageResult<Donation>> page(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "20") int size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam(required = false) String donorType,
                                        @RequestParam(required = false) String auditStatus,
                                        @RequestParam(required = false) String itemKeyword,
                                        @RequestParam(required = false) String from,
                                        @RequestParam(required = false) String to,
                                        @RequestParam(required = false) BigDecimal minAmount,
                                        @RequestParam(required = false) BigDecimal maxAmount) {
        return R.ok(service.page(page, size, keyword, donorType, auditStatus, itemKeyword,
                parseDt(from, false), parseDt(to, true), minAmount, maxAmount));
    }

    @GetMapping("/{id}")
    @RequirePerm("donation:list:query")
    public R<Donation> detail(@PathVariable Long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    @RequirePerm("donation:edit:create")
    @OpLog(module = "捐赠信息", action = "登记", targetType = "donation")
    public R<Long> create(@RequestBody Donation d) {
        return R.ok(service.create(d));
    }

    @PutMapping("/{id}")
    @RequirePerm("donation:edit:update")
    @OpLog(module = "捐赠信息", action = "编辑", targetType = "donation")
    public R<Void> update(@PathVariable Long id, @RequestBody Donation d) {
        service.update(id, d);
        return R.ok();
    }

    @PostMapping("/{id}/audit")
    @RequirePerm("donation:audit:approve")
    @OpLog(module = "捐赠信息", action = "审核", targetType = "donation")
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, String> body) {
        service.audit(id, body.get("action"), body.get("reason"));
        return R.ok();
    }

    @PostMapping("/{id}/revoke")
    @RequirePerm("donation:audit:approve")
    @OpLog(module = "捐赠信息", action = "撤销审核", targetType = "donation")
    public R<Void> revoke(@PathVariable Long id) {
        service.revoke(id);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("donation:edit:update")
    @OpLog(module = "捐赠信息", action = "删除", targetType = "donation")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }

    @GetMapping("/export")
    @RequirePerm("donation:list:export")
    public void export(HttpServletResponse resp,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(required = false) String donorType,
                       @RequestParam(required = false) String auditStatus,
                       @RequestParam(required = false) String itemKeyword,
                       @RequestParam(required = false) String from,
                       @RequestParam(required = false) String to,
                       @RequestParam(required = false) BigDecimal minAmount,
                       @RequestParam(required = false) BigDecimal maxAmount) throws Exception {
        byte[] bytes = exportService.exportDonations(keyword, donorType, auditStatus, itemKeyword,
                parseDt(from, false), parseDt(to, true), minAmount, maxAmount);
        ExcelUtil.download(resp, ExcelUtil.fileName("捐赠信息"), bytes);
    }

    private LocalDateTime parseDt(String s, boolean endOfDay) {
        if (s == null || s.isBlank()) return null;
        String d = s.trim().substring(0, Math.min(10, s.trim().length()));
        return endOfDay ? LocalDateTime.parse(d + "T23:59:59") : LocalDateTime.parse(d + "T00:00:00");
    }
}
