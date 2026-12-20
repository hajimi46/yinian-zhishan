package cn.yinian.admin.controller;

import cn.yinian.admin.common.OpLog;
import cn.yinian.admin.common.PageResult;
import cn.yinian.admin.common.R;
import cn.yinian.admin.entity.ActivitySignup;
import cn.yinian.admin.security.RequirePerm;
import cn.yinian.admin.service.SignupService;
import cn.yinian.admin.service.ExportService;
import cn.yinian.admin.util.ExcelUtil;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/signup")
@RequiredArgsConstructor
public class SignupController {

    private final SignupService service;
    private final ExportService exportService;

    @GetMapping
    @RequirePerm("activity:signup:query")
    public R<PageResult<ActivitySignup>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long activityId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return R.ok(service.page(page, size, activityId, status, keyword));
    }

    @GetMapping("/activity/{activityId}")
    @RequirePerm("activity:signup:query")
    public R<List<ActivitySignup>> byActivity(@PathVariable Long activityId) {
        return R.ok(service.listByActivity(activityId));
    }

    /** 管理端代报名（停用的志愿者/企业会被后端拒绝）。 */
    @PostMapping
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "代报名", targetType = "activity_signup")
    public R<Long> create(@RequestBody Map<String, Object> body) {
        Number aid = (Number) body.get("activityId");
        Number tid = (Number) body.get("targetId");
        return R.ok(service.create(
                aid == null ? null : aid.longValue(),
                (String) body.get("userType"),
                tid == null ? null : tid.longValue(),
                (String) body.get("name"),
                (String) body.get("phone")));
    }

    @GetMapping("/activity/{activityId}/overview")
    @RequirePerm("activity:signup:query")
    public R<Map<String, Object>> overview(@PathVariable Long activityId) {
        return R.ok(service.overview(activityId));
    }

    @GetMapping("/export")
    @RequirePerm("activity:signup:query")
    public void export(HttpServletResponse resp, @RequestParam Long activityId) throws Exception {
        byte[] bytes = exportService.exportSignups(activityId);
        ExcelUtil.download(resp, ExcelUtil.fileName("报名名单"), bytes);
    }

    @PostMapping("/{id}/arrival")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "标记到场", targetType = "activity_signup")
    public R<Void> markArrival(@PathVariable Long id, @RequestBody Map<String, String> body) {
        service.markArrival(id, body.get("arriveStatus"));
        return R.ok();
    }

    @PostMapping("/batch/arrival")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "批量标记到场", targetType = "activity_signup")
    public R<Integer> batchArrival(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Long> ids = ((List<Number>) body.get("ids")).stream().map(Number::longValue).toList();
        return R.ok(service.batchMarkArrival(ids, (String) body.get("arriveStatus")));
    }

    @PostMapping("/{id}/service-minutes")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "补录服务时长", targetType = "activity_signup")
    public R<Void> setMinutes(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Number m = (Number) body.get("minutes");
        service.setServiceMinutes(id, m == null ? 0 : m.intValue(), (String) body.get("remark"));
        return R.ok();
    }

    @PostMapping("/batch/service-minutes")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "批量补录时长", targetType = "activity_signup")
    public R<Integer> batchMinutes(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Long> ids = ((List<Number>) body.get("ids")).stream().map(Number::longValue).toList();
        Number m = (Number) body.get("minutes");
        return R.ok(service.batchSetServiceMinutes(ids, m == null ? 0 : m.intValue()));
    }

    @PostMapping("/{id}/cancel")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "取消报名并候补转正", targetType = "activity_signup")
    public R<Boolean> cancelAndPromote(@PathVariable Long id) {
        return R.ok(service.cancelAndPromote(id));
    }

    @PostMapping("/{id}/promote")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "候补转正", targetType = "activity_signup")
    public R<Void> promote(@PathVariable Long id) {
        service.promote(id);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    @RequirePerm("activity:signup:verify")
    @OpLog(module = "报名名单", action = "删除报名", targetType = "activity_signup")
    public R<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return R.ok();
    }
}
